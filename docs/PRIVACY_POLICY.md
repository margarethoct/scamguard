# ScamGuard privacy notice

This project is an educational Android app. This notice describes the implemented debug and local deployment behavior.

| Action | Data processed and recipient |
| --- | --- |
| Local tools | Android processes URLs, messages, domain input, QR frames or selected images, and password input on-device. Camera and images are used to decode and review text. |
| Online URL check | On consent, the backend receives the input URL with any query and without its fragment. Google receives SHA-256 prefixes. RDAP receives the registrable domain. Avoid sending URLs with private tokens or identifiers. |
| Domain lookup | On consent, the backend derives the registrable domain and consults the authoritative RDAP registry found via IANA. |
| Password breach check | On consent, Pwned Passwords receives a five-character SHA-1 prefix through HTTPS. Android matches the suffix locally. Password and full hash stay on-device. |
| History | Room stores timestamp, scan type, score and indicators, stars, provider status, coverage and threat categories. Password summaries are saved only with History enabled. Original passwords, fragments, and every part of the hash are excluded. Original URLs and messages are excluded. |
| Preferences | DataStore persists onboarding completion, theme and history preference. |
| Sharing | The sender chooses what text arrives from Android. ScamGuard previews it locally. When you choose to share a result, the receiving app gets the displayed sanitized summary. |
| Backend operations | Temporary provider cache stays in memory. The backend records route label, HTTP status and duration. The app does not implement a backend database or user account. |

Turn off **Save scan history** to prevent future writes. Delete individual entries or use **Clear all history** with confirmation to remove existing summaries. The app's backup exclusions cover Room and DataStore. Provider services can receive ordinary network metadata and apply their own policies. This document makes no compliance certification. See [security](SECURITY.md) for transport and backup details.

The distribution APK sends approved online URL and domain checks to the backend hosted on Cloudflare Workers. Cloudflare processes network requests. The shared provider budget stores time buckets and counts, without storing the submitted URLs or passwords. The debug app still uses the local host. Provider and network availability remain variable.

Message content is processed solely on the Android device by rules and a bundled model. History can store message indicator enum values and the analysis method. Password summaries include strength and the available breach status/count when history is enabled. No password or hash material is stored.
