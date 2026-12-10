# Cloudflare deployment

Phase 8 uses [ScamGuard on workers.dev](https://scamguard.scamguard-app.workers.dev/api/v1/health) and a separate local Android debug configuration. The Cloudflare account must be on Workers Free. An isolate can be started or evicted by Cloudflare. The application does not schedule keep-alives or depend on a manually running process.

Cloudflare documents 100,000 Worker requests per UTC day, 10 ms CPU per request, 128 MB memory, 50 subrequests per invocation, and six simultaneous outgoing connections. SQLite-backed Durable Objects are available on Free and have separate limits. Review current quotas before changes. [Limits](https://developers.cloudflare.com/workers/platform/limits/) · [Pricing](https://developers.cloudflare.com/workers/platform/pricing/) · [Express adapter](https://developers.cloudflare.com/workers/tutorials/deploy-an-express-app/)

Wrangler requires Node.js 22.19 or later. Local Express runs separately. The Worker reuses Express routes and the Safe Browsing and RDAP clients. Provider HTTPS connections reject redirects and reject nonpublic DNS results before fetch. Cloudflare manages the actual fetch connection. Unlike the local Node transport, the Worker does not pin an IP for fetch. Destinations are fixed Google and IANA endpoints or HTTPS registry endpoints published by IANA. A submitted link never becomes an outbound destination.

The edge limits each client to 120 API requests and 12 scan or inspection requests per minute per location. A SQLite Durable Object limits provider work account-wide within this deployment to 20 accepted lookups per UTC minute and 400 per UTC day. It stores only time buckets and counts. If capacity is reached or the binding fails, lookup responses report RATE_LIMITED or UNAVAILABLE. Direct password checks from Android do not use Worker resources. Host or provider outage and quota exhaustion remain possible.

## Operations

- Worker name `scamguard`, source `backend/worker/`, configuration `backend/wrangler.jsonc`. From `backend/`, run `npm ci` using Node.js 22.19+ and run `npx wrangler deploy` with an authorized Workers Free account.
- Manage `GOOGLE_SAFE_BROWSING_API_KEY` through Workers Secrets. Supply it via standard input from trusted local storage. Keep values out of command arguments, logs, APKs and Git. RDAP requires no key. Pwned Passwords uses HTTPS directly from Android.
- The current account had no active paid subscriptions before deploying. The Worker uses Free and SQLite-backed Durable Objects. No custom domain or billing activation was needed.
- `GET /api/v1/health` shows configuration. Use a safe fixture such as `https://example.com/` to verify a live provider lookup. The .org registry returned a temporary rate limit during testing. The app accurately displays unavailable or rate-limited provider coverage.
- Google Safe Browsing is for noncommercial use. A positive cache entry expires at the earlier of the provider TTL or 30 minutes. Nonmatch cache entries use the provider TTL capped at 24 hours. The app shows the provider's attribution and limitations when warning about a match. [Google terms](https://developers.google.com/safe-browsing/terms)
- Distribution is a signed sideload APK for Android 8.0+. Release uses the cloud endpoint by default. Debug stays on emulator loopback. A test installation on a separate Pixel 7 preserved the primary emulator's debug APK and data. Debug and release use different certificates. A device with the debug variant must remove it before installing the release for the same package ID, which also removes its local app data.

See [QA](QA_REPORT.md), [release handover](PROJECT_HANDOVER.md) and the [installation guide](INSTALLATION.md).

## Verification

Release and cloud results are recorded in [Phase 8 evidence](evidence/phase-8-verification.txt). The shared quota returned RATE_LIMITED live after 20 admitted lookups in one UTC minute. The location-scoped limiter returned 429 in local workerd verification. The bounded public probe did not reproduce that edge status. The early analytics sample recorded no invocation errors. Some CPU quantiles exceeded the nominal limit, which Cloudflare documents can happen without errors due to rollover. [Workers metrics](https://developers.cloudflare.com/workers/observability/metrics-and-analytics/)
