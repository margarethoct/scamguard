# Backend and provider APIs

Root on the Mac is `http://127.0.0.1:3000/api/v1`. Android debug uses `http://10.0.2.2:3000/` and resolves the same REST paths. The release uses `https://scamguard.scamguard-app.workers.dev/` by default. Maintainers can override it via the Gradle property `scamguardApiBaseUrl` for a different validated HTTPS origin. Cloudflare applies per-client limits at the edge and a shared lookup budget. Error 429 can occur at the edge; exhaustion of provider capacity appears in the provider result as RATE_LIMITED. [Cloud architecture and limits](DEPLOYMENT.md)

| Method and path | Request | HTTP 200 |
| --- | --- | --- |
| GET `/health` | No body | `service`, `status`, `providers.safeBrowsing`, `providers.rdap` |
| POST `/scan/url` | JSON with exactly `url` | `data.reputation`, `data.rdap`, `data.checkedAt` |
| POST `/inspect/domain` | JSON with exactly `domain` | `data.rdap`, `data.checkedAt` |

URL input accepts HTTP(S) and up to 2,048 characters. Backend validation rejects whitespace, controls and URL credentials. The domain endpoint expects a hostname, up to 253 characters, with a registrable domain. POST requests require `application/json` and bodies are limited to 16 KiB. The repository has no pre-existing OpenAPI specification. The contract here describes the implemented routes.

```sh
curl -fsS http://127.0.0.1:3000/api/v1/health
curl -fsS http://127.0.0.1:3000/api/v1/scan/url \
  -H 'Content-Type: application/json' -d '{"url":"https://example.org/"}'
curl -fsS http://127.0.0.1:3000/api/v1/inspect/domain \
  -H 'Content-Type: application/json' -d '{"domain":"example.org"}'
```

Example shape with an unconfigured reputation provider and a registry without coverage. Timestamp is illustrative.

```json
{
  "data": {
    "reputation": {"status":"NOT_CONFIGURED","threats":[]},
    "rdap": {"status":"UNSUPPORTED"},
    "checkedAt":"2026-01-01T12:00:00.000Z"
  }
}
```

Health returns `{"service":"scamguard","status":"ok","providers":{"safeBrowsing":"NOT_CONFIGURED","rdap":"CONFIGURED"}}` without a key. `CONFIGURED` describes configuration, not live authorization. RDAP evidence varies by hostname and time. An available response adds `source` and `registration` with `domain`, `registration`, `expiration`, `updated`, `ageDays`, `registrar`, `statuses`, and `nameservers`. Missing scalar fields can be null and lists can be empty.

| HTTP status | JSON `error` |
| --- | --- |
| 400 | INVALID_URL, INVALID_DOMAIN or INVALID_JSON |
| 404 | NOT_FOUND |
| 413 | BODY_TOO_LARGE |
| 415 | UNSUPPORTED_MEDIA_TYPE |
| 429 | RATE_LIMITED |
| 500 | INTERNAL_ERROR |

The backend applies 120 requests per minute per IP at `/api/v1`, emits standard rate-limit headers and uses `Cache-Control: no-store`. Provider outcomes stay inside HTTP 200 for a valid request, including timeout, upstream rate limit, authorization, unavailable, or invalid-response states. Android maps failed transport and malformed responses to explicit states. Backend provider budgets are 6.5 seconds each, Android health and breach calls use eight seconds, and hybrid API calls use nine seconds. App online retry is user-triggered and limited to two attempts for a result.

- **Safe Browsing v5.** Backend sends four-byte SHA-256 prefixes to `hashes:search`; it matches full hashes locally and returns THREAT_FOUND, NO_MATCH, NOT_CONFIGURED, AUTH_ERROR, TIMEOUT, RATE_LIMITED, UNAVAILABLE or INVALID_RESPONSE. Only supported threat types are displayed. [Provider reference](https://developers.google.com/safe-browsing/reference/rest/v5/hashes/search)
- **RDAP.** IANA bootstrap selects the registry for the registrable domain. Status includes AVAILABLE, UNSUPPORTED, NOT_FOUND or a provider failure. [IANA bootstrap](https://www.iana.org/assignments/rdap-dns)
- **Pwned Passwords.** Direct Android HTTPS range request with five-character SHA-1 prefix and `Add-Padding: true`. Client compares the suffix and ignores padding hits with zero counts. There is no backend password endpoint. [Provider reference](https://haveibeenpwned.com/API/v3#PwnedPasswords)
