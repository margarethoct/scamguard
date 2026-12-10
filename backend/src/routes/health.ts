import { Router } from "express";

export function healthRouter(safeBrowsingConfigured: () => boolean) {
  const router = Router();
  router.get("/health", (_req, res) => {
    res.status(200).json({
      service: "scamguard",
      status: "ok",
      providers: { safeBrowsing: safeBrowsingConfigured() ? "CONFIGURED" : "NOT_CONFIGURED", rdap: "CONFIGURED" }
    });
  });
  return router;
}
