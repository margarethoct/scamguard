# Cloudflare deployment

Phase 8 uses a Worker with a public HTTPS `workers.dev` address and a separate local Android debug configuration. The Cloudflare account must be on Workers Free. An isolate can be started or evicted by Cloudflare. The application does not schedule keep-alives or depend on a manually running process.

Cloudflare documents 100,000 Worker requests per UTC day, 10 ms CPU per request, 128 MB memory, 50 subrequests per invocation, and six simultaneous outgoing connections. SQLite-backed Durable Objects are available on Free and have separate limits. Review current quotas before changes. [Limits](https://developers.cloudflare.com/workers/platform/limits/) · [Pricing](https://developers.cloudflare.com/workers/platform/pricing/) · [Express adapter](https://developers.cloudflare.com/workers/tutorials/deploy-an-express-app/)

Wrangler requires Node.js 22.19 or later. Local Express runs separately. The Worker reuses Express routes and the Safe Browsing and RDAP clients. Provider HTTPS connections reject redirects and reject nonpublic DNS results before fetch. Cloudflare manages the actual fetch connection. Unlike the local Node transport, the Worker does not pin an IP for fetch. Destinations are fixed Google and IANA endpoints or HTTPS registry endpoints published by IANA. A submitted link never becomes an outbound destination.

The edge limits each client to 120 API requests and 12 scan or inspection requests per minute per location. A SQLite Durable Object limits provider work account-wide within this deployment to 20 accepted lookups per UTC minute and 400 per UTC day. It stores only time buckets and counts. If capacity is reached or the binding fails, lookup responses report RATE_LIMITED or UNAVAILABLE. Direct password checks from Android do not use Worker resources. Host or provider outage and quota exhaustion remain possible.

## Status

Wrangler dry run and local Worker verification passed for health, public sample RDAP, input and body limits, edge HTTP 429, and the shared quota. Node backend tests passed 17/17. The public endpoint, Worker secret, deployed CPU metrics, and signed distribution APK await Cloudflare authorization and live verification. No production artifact is linked from this page yet.
