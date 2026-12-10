import { isIP } from "node:net";
import { domainToASCII } from "node:url";
import { getDomain } from "tldts";
import { createHash } from "node:crypto";

export function validUrl(input: unknown): URL | undefined {
  if (typeof input !== "string" || input.length > 2048 || !/^https?:\/\/[^/\\]/i.test(input) ||
    /[\s\\\u0000-\u001f\u007f]/u.test(input)) return;
  try {
    const url = new URL(input);
    if (!url.hostname || url.username || url.password) return;
    if (!url.hostname.startsWith("[") && !normalizeHost(url.hostname)) return;
    return url;
  } catch { return; }
}

function normalizeHost(input: string): string | undefined {
  const host = domainToASCII(input.replace(/\.+$/, "")).toLowerCase();
  if (!host || host.length > 253 || !host.split(".").every(label =>
    /^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$/.test(label))) return;
  return host;
}

export function registrableDomain(input: unknown): string | undefined {
  if (typeof input !== "string" || input.length > 253 || /[\s/\\@:#?%]/u.test(input)) return;
  const host = normalizeHost(input);
  return host && !isIP(host) ? getDomain(host, { allowPrivateDomains: false }) ?? undefined : undefined;
}

function canonicalBytes(value: string): string {
  let bytes = Buffer.from(value).toString("latin1");
  for (;;) {
    const decoded = bytes.replace(/%([0-9a-f]{2})/gi, (_, part: string) => String.fromCharCode(parseInt(part, 16)));
    if (decoded === bytes) return bytes;
    bytes = decoded;
  }
}

function escapeBytes(value: string): string {
  return value.replace(/[\x00-\x20\x7f-\xff#%]/g, char =>
    "%" + char.charCodeAt(0).toString(16).padStart(2, "0").toUpperCase());
}

export function urlHashes(url: URL): Buffer[] {
  const host = url.hostname.replace(/^\.+|\.+$/g, "").replace(/\.{2,}/g, ".");
  const labels = host.split(".");
  const start = Math.max(1, labels.length - 5);
  const hosts = [host];
  if (!host.startsWith("[") && !isIP(host)) {
    for (let i = start; i < labels.length - 1; i++) hosts.push(labels.slice(i).join("."));
  }
  const raw = canonicalBytes(url.pathname);
  const segments: string[] = [];
  for (const segment of raw.split("/")) {
    if (segment === "..") segments.pop();
    else if (segment && segment !== ".") segments.push(escapeBytes(segment));
  }
  const path = "/" + segments.join("/") + (segments.length && /(?:\/|\/\.{1,2})$/.test(raw) ? "/" : "");
  const paths = new Set([path, "/"]);
  if (url.search) paths.add(path + "?" + escapeBytes(canonicalBytes(url.search.slice(1))));
  for (let i = 1; i <= Math.min(3, segments.length - (path.endsWith("/") ? 0 : 1)); i++) paths.add("/" + segments.slice(0, i).join("/") + "/");
  return hosts.flatMap(name => Array.from(paths, part => createHash("sha256").update(name + part).digest()));
}

export function singleString(body: unknown, field: string): string | undefined {
  if (typeof body !== "object" || body === null || Array.isArray(body) || Object.keys(body).length !== 1) return;
  const value: unknown = (body as Record<string, unknown>)[field];
  if (typeof value === "string") return value.trim();
}
