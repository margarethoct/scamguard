import { bounded, checkedStatus, jsonGet, object, ProviderError, safeTarget, type JsonGet } from "./transport.js";

function list(value: unknown): unknown[] { return Array.isArray(value) ? value : []; }
function label(value: unknown): string | null {
  return typeof value === "string" && value.length <= 256 && !/[\p{C}]/u.test(value) ? value : null;
}

export function parseDomain(payload: unknown, domain: string) {
  const body = object(payload);
  if (body?.objectClassName !== "domain" || typeof body.ldhName !== "string" ||
    body.ldhName.toLowerCase().replace(/\.$/, "") !== domain) throw new ProviderError("INVALID_RESPONSE");
  const event = (...actions: string[]) => {
    for (const row of list(body.events)) {
      const item = object(row);
      if (item && actions.includes(String(item.eventAction)) && typeof item.eventDate === "string") {
        const date = Date.parse(item.eventDate);
        if (Number.isFinite(date)) return new Date(date).toISOString();
      }
    }
    return null;
  };
  const registration = event("registration");
  const ageDays = registration ? Math.max(0, Math.floor((Date.now() - Date.parse(registration)) / 86_400_000)) : null;
  const registrarEntity = list(body.entities).map(object).find(entity => list(entity?.roles).includes("registrar"));
  const registrarName = list(list(registrarEntity?.vcardArray)[1]).find(row => Array.isArray(row) && row[0] === "fn");
  return {
    domain, registration, ageDays, expiration: event("expiration"), updated: event("last changed", "last update of RDAP database"),
    registrar: Array.isArray(registrarName) ? label(registrarName[3]) : null,
    statuses: list(body.status).map(label).filter(Boolean).slice(0, 24),
    nameservers: list(body.nameservers).map(item => label(object(item)?.ldhName)).filter(Boolean).slice(0, 24)
  };
}

export class Rdap {
  private registry?: { expires: number; services: Map<string, URL[]> };
  constructor(private readonly get: JsonGet = jsonGet) {}

  async inspect(domain: string) {
    try {
      return await bounded(async signal => {
        const services = await this.services(signal);
        const targets = services.get(domain.split(".").at(-1)!);
        if (!targets?.length) return { status: "UNSUPPORTED" };
        let lastError: unknown;
        for (const target of targets.slice(0, 2)) {
          const url = new URL(target.toString());
          url.pathname = url.pathname.replace(/\/?$/, "/") + "domain/" + encodeURIComponent(domain);
          try {
            const reply = await this.get(url, signal);
            if (reply.status === 404) return { status: "NOT_FOUND", source: url.hostname };
            checkedStatus(reply.status);
            return { status: "AVAILABLE", source: url.hostname, registration: parseDomain(reply.body, domain) };
          } catch (error) {
            if (signal.aborted || error instanceof ProviderError &&
                ["RATE_LIMITED","INVALID_RESPONSE"].includes(error.status)) throw error;
            lastError = error;
          }
        }
        throw lastError;
      });
    } catch (error) {
      return { status: (error as ProviderError).status };
    }
  }

  private async services(signal: AbortSignal) {
    if (this.registry && this.registry.expires > Date.now()) return this.registry.services;
    const reply = await this.get(new URL("https://data.iana.org/rdap/dns.json"), signal);
    checkedStatus(reply.status);
    const rows = object(reply.body)?.services;
    if (!Array.isArray(rows)) throw new ProviderError("INVALID_RESPONSE");
    const services = new Map<string, URL[]>();
    for (const row of rows) {
      if (!Array.isArray(row)) continue;
      const targets = list(row[1]).flatMap(item => {
        if (typeof item !== "string") return [];
        try {
          const target = new URL(item);
          return safeTarget(target) && !target.search ? [target] : [];
        } catch { return []; }
      });
      for (const tld of list(row[0])) {
        if (typeof tld === "string" && /^[a-z0-9-]{2,63}$/.test(tld)) services.set(tld, targets);
      }
    }
    if (!services.size) throw new ProviderError("INVALID_RESPONSE");
    this.registry = { expires: Date.now() + 3_600_000, services };
    return services;
  }
}
