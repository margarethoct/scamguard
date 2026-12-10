import assert from "node:assert/strict";
import { once } from "node:events";
import { test, type TestContext } from "node:test";
import type { AddressInfo } from "node:net";
import { createApp } from "../src/app.js";
import { readPort } from "../src/config.js";

async function endpoint(t: TestContext, limit?: number) {
  const server = createApp(limit).listen(0, "127.0.0.1");
  await once(server, "listening");
  t.after(() => new Promise<void>((resolve, reject) =>
    server.close(err => err ? reject(err) : resolve())));
  return "http://127.0.0.1:" + (server.address() as AddressInfo).port + "/api/v1";
}

test("health returns the expected service and status without caching", async t => {
  const res = await fetch(await endpoint(t) + "/health");
  assert.equal(res.status, 200);
  assert.equal(res.headers.get("cache-control"), "no-store");
  const health = await res.json();
  assert.equal(health.service, "scamguard");
  assert.equal(health.status, "ok");
  assert.equal(health.providers.rdap, "CONFIGURED");
});
test("unknown routes return a JSON error", async t => {
  const res = await fetch(await endpoint(t) + "/missing");
  assert.equal(res.status, 404);
  assert.deepEqual(await res.json(), { error: "NOT_FOUND" });
});
test("repeated requests are throttled", async t => {
  const url = await endpoint(t, 1) + "/health";
  assert.equal((await fetch(url)).status, 200);
  const res = await fetch(url);
  assert.equal(res.status, 429);
  assert.deepEqual(await res.json(), { error: "RATE_LIMITED" });
});
test("port permits valid values and rejects ambiguous configuration", () => {
  assert.equal(readPort("3000"), 3000);
  for (const bad of ["", "0", "-1", "3000abc", "65536", "12.5"]) {
    assert.throws(() => readPort(bad));
  }
});
