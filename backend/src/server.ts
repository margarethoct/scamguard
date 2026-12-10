import { createApp } from "./app.js";
import { readPort } from "./config.js";

const port = readPort();
const server = createApp(120, undefined, event => console.log(JSON.stringify(event))).listen(port, "127.0.0.1", () => {
  console.log(JSON.stringify({ event: "listening", host: "127.0.0.1", port }));
});
server.requestTimeout = 15_000;
server.headersTimeout = 10_000;
server.on("error", (err: NodeJS.ErrnoException) => {
  console.error(JSON.stringify({ event: "listen_failed", code: err.code }));
  process.exitCode = 1;
});
for (const signal of ["SIGINT", "SIGTERM"]) {
  process.once(signal, () => {
    const deadline = setTimeout(() => server.closeAllConnections(), 10_000);
    deadline.unref();
    server.close(() => clearTimeout(deadline));
  });
}
