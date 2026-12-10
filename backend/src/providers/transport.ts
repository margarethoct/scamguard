import { lookup } from "node:dns/promises";
import https from "node:https";
import ipaddr from "ipaddr.js";

export type ProviderFailure = "TIMEOUT" | "RATE_LIMITED" | "UNAVAILABLE" | "INVALID_RESPONSE" | "AUTH_ERROR";
export class ProviderError extends Error {
  constructor(readonly status: ProviderFailure) { super(status); }
}

export function publicAddress(address: string): boolean {
  try {
    const parsed = ipaddr.process(address);
    if (parsed.range() !== "unicast") return false;
    if (parsed.kind() === "ipv6") {
      const v6 = parsed as ipaddr.IPv6;
      return v6.match(ipaddr.IPv6.parse("2000::"), 3) && !v6.match(ipaddr.IPv6.parse("2001::"), 23) &&
        !v6.match(ipaddr.IPv6.parse("2001:db8::"), 32) && !v6.match(ipaddr.IPv6.parse("2002::"), 16) &&
        !v6.match(ipaddr.IPv6.parse("3fff::"), 20);
    }
    return true;
  } catch { return false; }
}

export function safeTarget(url: URL): boolean {
  return url.protocol === "https:" && !url.port && !url.username && !url.password && !url.hash &&
    /^(?:[a-z0-9-]+\.)+[a-z][a-z0-9-]*$/i.test(url.hostname);
}

export type JsonReply = { status: number; body?: unknown };
export type JsonGet = (url: URL, signal: AbortSignal, headers?: Record<string, string>) => Promise<JsonReply>;

export const jsonGet: JsonGet = async (url, signal, headers = {}) => {
  if (!safeTarget(url)) throw new ProviderError("UNAVAILABLE");
  const addresses = await lookup(url.hostname, { all: true });
  if (!addresses.length || !addresses.every(entry => publicAddress(entry.address)) || signal.aborted) {
    throw new ProviderError(signal.aborted ? "TIMEOUT" : "UNAVAILABLE");
  }
  const selected = addresses.find(entry => entry.family === 4) ?? addresses[0];
  return new Promise((resolve, reject) => {
    const req = https.get(url, {
      signal, agent: false, family: selected.family,
      headers: { Accept: "application/rdap+json, application/json", ...headers },
      lookup: (_name, _options, callback) => callback(null, selected.address, selected.family)
    }, response => {
      const status = response.statusCode ?? 502;
      // Redirects are rejected, including same-origin redirects.
      if (status !== 200) {
        response.destroy();
        resolve({ status });
        return;
      }
      const chunks: Buffer[] = [];
      let size = 0;
      response.on("data", (chunk: Buffer) => {
        size += chunk.length;
        if (size > 1_048_576) {
          reject(new ProviderError("INVALID_RESPONSE"));
          response.destroy();
        } else chunks.push(chunk);
      });
      response.on("error", reject);
      response.on("end", () => {
        try {
          const payload = Buffer.concat(chunks);
          const contentType = response.headers["content-type"]?.split(";")[0].trim();
          const expectsProto = headers.Accept === "application/x-protobuf";
          const isProto = contentType === "application/x-protobuf" || contentType === "application/protobuf";
          const body: unknown = expectsProto && isProto ? payload : JSON.parse(payload.toString("utf8"));
          resolve({ status, body });
        }
        catch { reject(new ProviderError("INVALID_RESPONSE")); }
      });
    });
    req.on("error", reject);
  });
};

export function object(value: unknown): Record<string, unknown> | undefined {
  return value !== null && typeof value === "object" && !Array.isArray(value) ?
    value as Record<string, unknown> : undefined;
}

export function checkedStatus(status: number) {
  if (status === 429) throw new ProviderError("RATE_LIMITED");
  if (status !== 200) throw new ProviderError("UNAVAILABLE");
}

export async function bounded<T>(run: (signal: AbortSignal) => Promise<T>, timeoutMs = 6500): Promise<T> {
  const signal = AbortSignal.timeout(timeoutMs);
  let notify: () => void = () => {};
  try {
    const timeout = new Promise<never>((_, reject) => {
      notify = () => reject(new ProviderError("TIMEOUT"));
      signal.addEventListener("abort", notify, { once: true });
    });
    return await Promise.race([run(signal), timeout]);
  } catch (error) {
    if (signal.aborted) throw new ProviderError("TIMEOUT");
    throw error instanceof ProviderError ? error : new ProviderError("UNAVAILABLE");
  } finally {
    signal.removeEventListener("abort", notify);
  }
}
