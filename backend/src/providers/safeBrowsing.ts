import { decodeHashResponse } from "./safeBrowsingWire.js";
import { urlHashes } from "../validation.js";
import { bounded, checkedStatus, jsonGet, object, ProviderError, type JsonGet } from "./transport.js";

const supported = new Set(["MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION"]);
type Match = { hash: string; threats: string[] };
type Entry = { expires: number; matches: Match[] };

export class SafeBrowsing {
  private readonly cache = new Map<string, Entry>();
  constructor(private readonly key?: string, private readonly get: JsonGet = jsonGet) {}
  get configured() { return Boolean(this.key); }

  async check(url: URL) {
    if (!this.key) return { status: "NOT_CONFIGURED", threats: [] };
    const hashes = urlHashes(url);
    const full = new Set(hashes.map(hash => hash.toString("base64")));
    const prefixes = [...new Set(hashes.map(hash => hash.subarray(0, 4).toString("base64")))];
    const missing = prefixes.filter(prefix => (this.cache.get(prefix)?.expires ?? 0) <= Date.now());
    const cached = prefixes.filter(prefix => !missing.includes(prefix)).flatMap(prefix => this.cache.get(prefix)!.matches);
    try {
      const fresh = missing.length ? await bounded(signal => this.lookup(missing, signal)) : [];
      const threats = [...new Set([...cached, ...fresh].filter(match => full.has(match.hash)).flatMap(match => match.threats))];
      return { status: threats.length ? "THREAT_FOUND" : "NO_MATCH", threats };
    } catch (error) {
      const threats = [...new Set(cached.filter(match => full.has(match.hash)).flatMap(match => match.threats))];
      return { status: threats.length ? "THREAT_FOUND" : (error as ProviderError).status, threats };
    }
  }

  private async lookup(prefixes: string[], signal: AbortSignal): Promise<Match[]> {
    const url = new URL("https://safebrowsing.googleapis.com/v5/hashes:search");
    prefixes.forEach(prefix => url.searchParams.append("hashPrefixes", prefix));
    const reply = await this.get(url, signal, { "X-Goog-Api-Key": this.key!, Accept: "application/x-protobuf" });
    if ([400, 401, 403].includes(reply.status)) throw new ProviderError("AUTH_ERROR");
    checkedStatus(reply.status);
    const body = object(Buffer.isBuffer(reply.body) ? decodeHashResponse(reply.body) : reply.body);
    const duration = typeof body?.cacheDuration === "string" && /^(\d{1,12})(\.\d{1,9})?s$/.test(body.cacheDuration)
      ? Number(body.cacheDuration.slice(0, -1)) : undefined;
    const rows = body?.fullHashes ?? [];
    if (duration === undefined || !Array.isArray(rows)) throw new ProviderError("INVALID_RESPONSE");
    const matches = rows.map(row => {
      const item = object(row);
      const canonical = item?.fullHash;
      if (typeof canonical !== "string" || !/^[A-Za-z0-9+/]{43}=$/.test(canonical) ||
        !Array.isArray(item?.fullHashDetails) || !prefixes.includes(Buffer.from(canonical, "base64").subarray(0, 4).toString("base64"))) {
        throw new ProviderError("INVALID_RESPONSE");
      }
      const threats = item.fullHashDetails.flatMap(detail => {
        const parsed = object(detail);
        const attrs = parsed?.attributes ?? [];
        return typeof parsed?.threatType === "string" && supported.has(parsed.threatType) &&
          Array.isArray(attrs) && attrs.length === 0 ? [parsed.threatType] : [];
      });
      return { hash: canonical, threats };
    });
    const now = Date.now();
    for (const prefix of prefixes) {
      const prefixMatches = matches.filter(match =>
        Buffer.from(match.hash, "base64").subarray(0, 4).toString("base64") === prefix);
      const maxAge = prefixMatches.some(match => match.threats.length > 0) ? 1800 : 86400;
      this.cache.delete(prefix);
      this.cache.set(prefix, { expires: now + Math.min(duration, maxAge) * 1000, matches: prefixMatches });
    }
    while (this.cache.size > 1024) this.cache.delete(this.cache.keys().next().value!);
    return matches;
  }
}
