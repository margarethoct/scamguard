import express, { type ErrorRequestHandler } from "express";
import { rateLimit } from "express-rate-limit";
import { healthRouter } from "./routes/health.js";

export function createApp(limit = 120) {
  const app = express();
  app.disable("x-powered-by");
  app.use((_req, res, next) => {
    res.set("Cache-Control", "no-store");
    res.set("X-Content-Type-Options", "nosniff");
    next();
  });
  app.use("/api/v1", rateLimit({
    windowMs: 60_000, limit, standardHeaders: "draft-7", legacyHeaders: false,
    message: { error: "RATE_LIMITED" }
  }), healthRouter);
  app.use((_req, res) => { res.status(404).json({ error: "NOT_FOUND" }); });
  const handleError: ErrorRequestHandler = (_err, _req, res, _next) => {
    console.error(JSON.stringify({ event: "request_failed" }));
    res.status(500).json({ error: "INTERNAL_ERROR" });
  };
  app.use(handleError);
  return app;
}
