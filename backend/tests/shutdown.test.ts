import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { once } from "node:events";
import { createServer, type AddressInfo } from "node:net";
import { test } from "node:test";

test("backend handles SIGTERM after serving a health request", { timeout: 10_000 }, async t => {
  const probe = createServer().listen(0, "127.0.0.1");
  await once(probe, "listening");
  const { port } = probe.address() as AddressInfo;
  await new Promise<void>((resolve, reject) => probe.close(error => error ? reject(error) : resolve()));

  const child = spawn(process.execPath, ["dist/src/server.js"], {
    env: { ...process.env, PORT: String(port), GOOGLE_SAFE_BROWSING_API_KEY: "" },
    stdio: ["ignore", "pipe", "ignore"]
  });
  const exit = once(child, "exit");
  t.after(() => { if (child.exitCode == null && child.signalCode == null) child.kill("SIGKILL"); });
  let output = "";
  await Promise.race([
    new Promise<void>(resolve => child.stdout.on("data", chunk => {
      output += chunk.toString();
      if (output.includes('"event":"listening"')) resolve();
    })),
    exit.then(() => { throw new Error("Server exited before listening"); })
  ]);
  const response = await fetch("http://127.0.0.1:" + port + "/api/v1/health");
  assert.equal(response.status, 200);
  await response.json();
  assert.equal(child.kill("SIGTERM"), true);
  assert.deepEqual(await exit, [0, null]);
});
