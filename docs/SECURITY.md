# Security and privacy controls

| Boundary | Implemented behavior |
| --- | --- |
| API credentials | Backend loads the Safe Browsing key from its runtime environment or ignored `backend/.env`. Restrict the key to Safe Browsing. Keep the local file owner-readable and writable only. Runtime sends the key in the provider header. |
| Android permissions | Internet and connectivity state support online features and offline status. Camera permission is runtime, with optional hardware and a system image picker. Debug on Android API 37+ may request local network permission. |
| Transport | Release rejects cleartext and accepts an HTTPS origin only. Debug cleartext is limited to the emulator host. OkHttp uses standard TLS and hostname verification. |
| Input and intents | Tools limit length and validate formats. `ShareReceiverActivity` accepts ACTION_SEND text/plain, validates input and clears payload extras. Internal detail screens are kept private. The preview requires user action. Outbound summaries omit raw inputs. |
| Passwords | Only generic summaries are saved when History is enabled. Input is cleared on leaving, masked by default, and sensitive input uses screen-capture protection. Pwned Passwords uses local SHA-1, sends a five-character range prefix with padding, and compares suffix locally. |
| Backup | Backup is disabled in the manifest. Older backup and Android 12+ extraction policies exclude databases and DataStore. |
| Backend | Strict JSON shape, size and validation limits, controlled 4xx/5xx JSON, rate limiter, no-store and defensive response headers. Structured logs contain an allowlisted route label, status and elapsed time. |
| Outbound requests | The backend does not open submitted sites. Provider transport rejects redirects and nonpublic addresses, restricts HTTPS targets and validates and pins DNS answers for the connection. |
| Dependencies | Phase 6 npm audit reported zero advisories. OSV returned none for 135 resolved Maven runtime modules reviewed. This was a point-in-time check. |

See [privacy policy](PRIVACY_POLICY.md) for data handling and [QA evidence](evidence/final-build-and-apk.txt) for inspection of both variants, including the absence of the active key in APK and Git. Report a security issue privately to the project maintainer without including secrets or real scan input.

## Cloud release

The release defaults to Workers HTTPS and excludes the debug local network permission. Cloudflare holds the Safe Browsing key as a Worker secret. Edge throttling is per client and per location. The shared global cap is stored as counters in a Durable Object. The Worker opens only fixed or IANA-provided destinations, checks for public DNS answers and rejects redirects. Its fetch connection is managed by Cloudflare. Invocation logging is disabled in the Worker configuration. The APK certificate verifies with v2/v3 signing. The encrypted keystore and its Keychain passphrase are stored outside Git and the distribution folder.

Model weights are bundled and loaded locally without a network dependency. Password history stores a strength category and index, timestamp and optional breach status/count. The app does not save password-derived indicators, fragments or hashes. A completed lookup updates the same row.
