import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import { once } from "node:events";
import type { AddressInfo } from "node:net";
import { test } from "node:test";
import { setTimeout as sleep } from "node:timers/promises";
import { createApp } from "../src/app.js";
import { registrationsFixture } from "./fixtures.js";
import { Rdap, parseDomain } from "../src/providers/rdap.js";
import { SafeBrowsing } from "../src/providers/safeBrowsing.js";
import { bounded, publicAddress, safeTarget, type JsonGet } from "../src/providers/transport.js";
import { registrableDomain, urlHashes, validUrl } from "../src/validation.js";

test("URL validation rejects schemes, credentials and malformed authorities", () => {
  for (const url of ["file:///etc", "https://fixture@example.org", "https:///example.org", "https://a\\b.org", "http://:80"]) {
    assert.equal(validUrl(url), undefined);
  }
  assert.equal(validUrl("https://bücher.de")?.hostname, "xn--bcher-kva.de");
});

test("registrable domain is normalized with the public suffix list", () => {
  assert.equal(registrableDomain("shop.example.co.uk."), "example.co.uk");
  assert.equal(registrableDomain("bücher.de"), "xn--bcher-kva.de");
  assert.equal(registrableDomain("127.0.0.1"), undefined);
  assert.equal(registrableDomain("https://example.org?token=x"), undefined);
  assert.equal(registrableDomain("co.uk"), undefined);
});

test("hash expressions include normalized path and query and exclude fragment", () => {
  const url = validUrl("https://a.example.org/a//b/%252e%252e/c?x=%2523#secret")!;
  const expected = ["a.example.org/a/c?x=%23", "example.org/a/", "example.org/a/c", "example.org/"];
  const actual = urlHashes(url).map(hash => hash.toString("hex"));
  expected.forEach(value => assert.ok(actual.includes(createHash("sha256").update(value).digest("hex")), value));
  assert.deepEqual(actual, urlHashes(validUrl(url.href.replace("#secret", "#different"))!).map(value => value.toString("hex")));
  assert.equal(new Set(urlHashes(validUrl("https://a.b.c.d.e.f.g.example.org/a/b/c/d/e/f?x=y")!)
    .map(value => value.toString("hex"))).size, 30);
});

test("reputation sends only 4-byte prefixes, matches full hash and caches misses and hits", async () => {
  const url = validUrl("https://example.org/private?q=fixture")!;
  let hits = 0;
  const request: JsonGet = async target => {
    hits++;
    assert.equal(target.hostname, "safebrowsing.googleapis.com");
    assert.doesNotMatch(target.href, /example|fixture|\/private/);
    assert.ok(target.searchParams.getAll("hashPrefixes").every(prefix => Buffer.from(prefix, "base64").length === 4));
    return { status: 200, body: { cacheDuration: "60s", fullHashes: [{
      fullHash: urlHashes(url)[0].toString("base64"),
      fullHashDetails: [{ threatType: "SOCIAL_ENGINEERING" }, { threatType: "MALWARE", attributes: ["FRAME_ONLY"] }]
    }] } };
  };
  const client = new SafeBrowsing("test-fixture", request);
  assert.deepEqual(await client.check(url), { status: "THREAT_FOUND", threats: ["SOCIAL_ENGINEERING"] });
  assert.equal((await client.check(url)).status, "THREAT_FOUND");
  assert.equal(hits, 1);
});

test("reputation never returns a clean match status for missing key, quota, auth or malformed response", async () => {
  const url = validUrl("https://example.org")!;
  assert.equal((await new SafeBrowsing().check(url)).status, "NOT_CONFIGURED");
  const outcomes = [[403, "AUTH_ERROR"], [429, "RATE_LIMITED"], [500, "UNAVAILABLE"], [200, "INVALID_RESPONSE"]] as const;
  for (const [status, expected] of outcomes) {
    assert.equal((await new SafeBrowsing("test-fixture", async () => ({ status, body: {} })).check(url)).status, expected);
  }
});

test("prefix collision does not produce a threat and negative responses are cached", async () => {
  const url = validUrl("https://example.org/a")!;
  const collision = Buffer.alloc(32);
  urlHashes(url)[0].copy(collision, 0, 0, 4);
  let calls = 0;
  const api = new SafeBrowsing("test-fixture", async () => {
    calls++;
    return { status: 200, body: { cacheDuration: "5s", fullHashes: [{
      fullHash: collision.toString("base64"), fullHashDetails: [{ threatType: "MALWARE" }]
    }] } };
  });
  assert.equal((await api.check(url)).status, "NO_MATCH");
  assert.equal((await api.check(url)).status, "NO_MATCH");
  assert.equal(calls, 1);
});

test("provider deadlines expire even when the response stalls", async () => {
  await assert.rejects(bounded(async () => sleep(30), 5), /TIMEOUT/);
});

test("outbound public address policy blocks internal and reserved networks", () => {
  for (const address of ["127.0.0.1", "10.0.0.1", "169.254.169.254", "192.168.1.1", "::1", "fc00::1", "::ffff:127.0.0.1", "2001:db8::1"]) {
    assert.equal(publicAddress(address), false, address);
  }
  assert.equal(publicAddress("93.184.216.34"), true);
  assert.equal(publicAddress("2606:4700::1111"), true);
  for (const url of ["http://example.org", "https://example.org:8443", "https://127.0.0.1", "https://user@example.org", "https://localhost"]) {
    assert.equal(safeTarget(new URL(url)), false, url);
  }
});

test("RDAP parser excludes contacts and handles missing fields", () => {
  const result = parseDomain(registrationsFixture, "example.org");
  assert.equal(result.registrar, "Example Registrar");
  assert.equal(result.expiration, null);
  assert.equal(result.registration, "2000-01-01T00:00:00.000Z");
  assert.ok(result.ageDays! > 0);
  assert.doesNotMatch(JSON.stringify(result), /fixture-contact/);
  assert.throws(() => parseDomain(registrationsFixture, "different.org"), /INVALID_RESPONSE/);
});

test("RDAP uses only bootstrap HTTPS authority and rejects redirected responses", async () => {
  const seen: string[] = [];
  const client = new Rdap(async url => {
    seen.push(url.href);
    if (url.hostname === "data.iana.org") return { status: 200, body: {
      services: [[["org"], ["https://rdap.example.org/service/", "http://private.test"]]]
    } };
    return { status: 302, body: { location: "https://internal.test" } };
  });
  assert.equal((await client.inspect("example.org")).status, "UNAVAILABLE");
  assert.equal((await client.inspect("example.xyz")).status, "UNSUPPORTED");
  assert.deepEqual(seen, ["https://data.iana.org/rdap/dns.json", "https://rdap.example.org/service/domain/example.org"]);
});

test("real HTTP routes separate provider status from request errors and redact raw input", async t => {
  const rdap = new Rdap(async url => url.hostname === "data.iana.org" ? {
    status: 200, body: { services: [[["org"], ["https://rdap.example.org/"]]] }
  } : { status: 200, body: registrationsFixture });
  const events: unknown[] = [];
  const app = createApp(120, { reputation: new SafeBrowsing(), rdap }, event => events.push(event));
  const server = app.listen(0, "127.0.0.1");
  await once(server, "listening");
  t.after(() => new Promise<void>(resolve => server.close(() => resolve())));
  const base = "http://127.0.0.1:" + (server.address() as AddressInfo).port + "/api/v1";
  const post = async (route: string, body: unknown) => fetch(base + route, {
    method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify(body)
  });
  const response = await post("/scan/url", { url: "https://foo.example.org/?q=fixture-secret" });
  assert.equal(response.status, 200);
  const result = await response.json();
  assert.equal(result.data.reputation.status, "NOT_CONFIGURED");
  assert.equal(result.data.rdap.registration.domain, "example.org");
  assert.doesNotMatch(JSON.stringify(result), /fixture-secret|foo.example/);
  assert.match(JSON.stringify(events), /scan_url/);
  assert.doesNotMatch(JSON.stringify(events), /fixture-secret|foo.example/);
  assert.equal((await post("/inspect/domain", { domain: "example.org" })).status, 200);
  assert.deepEqual(await (await post("/inspect/domain", { domain: "a", unexpected: true })).json(), { error: "INVALID_DOMAIN" });
  assert.equal((await post("/scan/url", { url: "x".repeat(20_000) })).status, 413);
  const malformed = await fetch(base + "/scan/url", {
    method: "POST", headers: { "content-type": "application/json" }, body: "{bad"
  });
  assert.deepEqual(await malformed.json(), { error: "INVALID_JSON" });
});

test("protobuf response preserves full-hash matching and cache duration", async () => {
  const url = validUrl("https://example.org/")!;
  const fullHash = urlHashes(url)[0];
  const match = Buffer.concat([Buffer.from([10, 32]), fullHash, Buffer.from([18, 2, 8, 2])]);
  const duration = Buffer.from([18, 2, 8, 60]);
  const encoded = Buffer.concat([Buffer.from([10, match.length]), match, duration]);
  const client = new SafeBrowsing("test-fixture", async (_url, _signal, headers) => {
    assert.equal(headers?.Accept, "application/x-protobuf");
    return { status: 200, body: encoded };
  });
  assert.deepEqual(await client.check(url), { status: "THREAT_FOUND", threats: ["SOCIAL_ENGINEERING"] });
  assert.equal((await new SafeBrowsing("test-fixture", async () => ({
    status: 200, body: duration
  })).check(url)).status, "NO_MATCH");
  assert.equal((await new SafeBrowsing("test-fixture", async () => ({
    status: 200, body: Buffer.from([18, 2, 8])
  })).check(url)).status, "INVALID_RESPONSE");
});
