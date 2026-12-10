import express, { type ErrorRequestHandler } from "express";
import { rateLimit } from "express-rate-limit";
import { securityRouter, type Services } from "./routes/security.js";
import { SafeBrowsing } from "./providers/safeBrowsing.js";
import { Rdap } from "./providers/rdap.js";
import { healthRouter } from "./routes/health.js";
import { readSafeBrowsingKey } from "./config.js";

const routes = new Map([
  ["GET /api/v1/health", "health"],
  ["POST /api/v1/scan/url", "scan_url"],
  ["POST /api/v1/inspect/domain", "inspect_domain"]
]);
type RequestEvent = { event: "request"; route: string; status: number; durationMs: number };

export function createApp(limit: number | null = 120, services: Services = {
  reputation: new SafeBrowsing(readSafeBrowsingKey()),
  rdap: new Rdap()
}, report?: (event: RequestEvent) => void) {
  const app = express();
  app.disable("x-powered-by");
  app.use((req, res, next) => {
    if (report) {
      const route = routes.get(req.method + " " + req.path) ?? "other";
      const start = performance.now();
      res.once("finish", () => report({ event: "request", route, status: res.statusCode,
        durationMs: Math.round(performance.now() - start) }));
    }
    res.set("Cache-Control", "no-store");
    res.set("X-Content-Type-Options", "nosniff");
    res.set("X-Frame-Options", "DENY");
    res.set("Referrer-Policy", "no-referrer");
    res.set("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
    next();
  });
  if (limit !== null) app.use("/api/v1", rateLimit({
    windowMs: 60_000, limit, standardHeaders: "draft-7", legacyHeaders: false,
    message: { error: "RATE_LIMITED" }
  }));
  app.use("/api/v1", healthRouter(() => services.reputation.configured));
  app.use("/api/v1", express.json({ limit: "16kb", inflate: false }), securityRouter(services));
  app.use((_req, res) => { res.status(404).json({ error: "NOT_FOUND" }); });
  const handleError: ErrorRequestHandler = (error, _req, res, next) => {
    if (res.headersSent) { next(error); return; }
    const status = error.type === "entity.too.large" ? 413 :
      error.type === "entity.parse.failed" ? 400 : error.status === 415 ? 415 : 500;
    const code = status === 413 ? "BODY_TOO_LARGE" : status === 400 ? "INVALID_JSON" :
      status === 415 ? "UNSUPPORTED_MEDIA_TYPE" : "INTERNAL_ERROR";
    if (status === 500) console.error(JSON.stringify({ event: "request_failed", status }));
    res.status(status).json({ error: code });
  };
  app.use(handleError);
  return app;
}
