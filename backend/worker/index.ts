import { DurableObject, env } from "cloudflare:workers";
import { httpServerHandler } from "cloudflare:node";
import { createApp } from "../src/app.js";
import { Rdap } from "../src/providers/rdap.js";
import { SafeBrowsing } from "../src/providers/safeBrowsing.js";
import { workerGet } from "./transport.js";

type Counters = { day: number; daily: number; minute: number; minuteCount: number };

export class ProviderQuota extends DurableObject {
  async fetch() {
    const now = Date.now();
    const minute = Math.floor(now / 60_000);
    const day = Math.floor(now / 86_400_000);
    const allowed = await this.ctx.storage.transaction(async (txn) => {
      const prior = await txn.get<Counters>("counts");
      const daily = prior?.day === day ? prior.daily : 0;
      const minuteCount = prior?.minute === minute ? prior.minuteCount : 0;
      if (daily >= 400 || minuteCount >= 20) return false;
      await txn.put("counts", { day, daily: daily + 1, minute, minuteCount: minuteCount + 1 });
      return true;
    });
    return new Response(null, { status: allowed ? 204 : 429 });
  }
}

async function reserveLookup() {
  try {
    const quota = env.PROVIDER_QUOTA.getByName("shared-provider-budget");
    const result = await quota.fetch("https://quota.internal/", { signal: AbortSignal.timeout(1200) });
    if (result.status === 204) return;
    return result.status === 429 ? "RATE_LIMITED" as const : "UNAVAILABLE" as const;
  } catch {
    return "UNAVAILABLE" as const;
  }
}

const app = createApp(null, {
  reputation: new SafeBrowsing(env.GOOGLE_SAFE_BROWSING_API_KEY, workerGet),
  rdap: new Rdap(workerGet),
  reserveLookup
});
app.listen(3000);
const expressHandler = httpServerHandler({ port: 3000 });

function error(status: number, code: string) {
  const headers = new Headers({
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff",
    "X-Frame-Options": "DENY",
    "Referrer-Policy": "no-referrer",
    "Content-Security-Policy": "default-src 'none'; frame-ancestors 'none'"
  });
  if (status === 429) headers.set("Retry-After", "60");
  return Response.json({ error: code }, { status, headers });
}

export default {
  async fetch(request: Request, bindings: typeof env, context: ExecutionContext) {
    const path = new URL(request.url).pathname.toLowerCase();
    if (path === "/api/v1" || path.startsWith("/api/v1/")) {
      const key = request.headers.get("CF-Connecting-IP") ?? "unknown";
      const lookup = request.method === "POST" && /^\/api\/v1\/(?:scan\/url|inspect\/domain)\/?$/.test(path);
      try {
        if (!(await bindings.CLIENT_LIMIT.limit({ key })).success ||
            (lookup && !(await bindings.LOOKUP_LIMIT.limit({ key })).success)) {
          return error(429, "RATE_LIMITED");
        }
      } catch {
        return error(503, "UNAVAILABLE");
      }
    }
    return expressHandler.fetch(request, bindings, context);
  }
};
