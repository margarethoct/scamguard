import { Router } from "express";
import { SafeBrowsing } from "../providers/safeBrowsing.js";
import { Rdap } from "../providers/rdap.js";
import { registrableDomain, singleString, validUrl } from "../validation.js";

export type Services = { reputation: Pick<SafeBrowsing, "check" | "configured">; rdap: Pick<Rdap, "inspect">;
  reserveLookup?: () => Promise<"RATE_LIMITED" | "UNAVAILABLE" | undefined> };

export function securityRouter(services: Services) {
  const router = Router();
  router.post("/scan/url", async (req, res) => {
    if (!req.is("application/json")) { res.status(415).json({ error: "UNSUPPORTED_MEDIA_TYPE" }); return; }
    const url = validUrl(singleString(req.body, "url"));
    if (!url) { res.status(400).json({ error: "INVALID_URL" }); return; }
    const capacity = await services.reserveLookup?.();
    if (capacity) {
      res.json({ data: { reputation: { status: capacity, threats: [] }, rdap: { status: capacity },
        checkedAt: new Date().toISOString() } });
      return;
    }
    const domain = registrableDomain(url.hostname);
    const [reputation, rdap] = await Promise.all([
      services.reputation.check(url),
      domain ? services.rdap.inspect(domain) : Promise.resolve({ status: "UNSUPPORTED" })
    ]);
    res.json({ data: { reputation, rdap, checkedAt: new Date().toISOString() } });
  });
  router.post("/inspect/domain", async (req, res) => {
    if (!req.is("application/json")) { res.status(415).json({ error: "UNSUPPORTED_MEDIA_TYPE" }); return; }
    const domain = registrableDomain(singleString(req.body, "domain"));
    if (!domain) { res.status(400).json({ error: "INVALID_DOMAIN" }); return; }
    const capacity = await services.reserveLookup?.();
    const rdap = capacity ? { status: capacity } : await services.rdap.inspect(domain);
    res.json({ data: { rdap, checkedAt: new Date().toISOString() } });
  });
  return router;
}
