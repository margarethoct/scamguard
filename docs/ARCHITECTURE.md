# System architecture

[System diagram for slides](diagrams/system-architecture.svg) · [Data model](DATABASE.md) · [Application flows](APPLICATION_FLOW.md)

```mermaid
flowchart LR
    UI["Activities + Fragments / XML"] --> VM["ViewModels / StateFlow"]
    VM --> Rules["LocalAnalysis · HybridRisk"]
    VM --> Local["ScanRepository · PreferenceRepository"]
    Local --> Room["Room · scan-history.db"]
    Local --> Prefs["DataStore · preferences"]
    UI --> QR["CameraX / Photo Picker · ML Kit"]
    VM --> Net["HealthRepository · SecurityRepository / Retrofit + OkHttp"]
    Net --> API["Express REST API · /api/v1"]
    API --> Gate["Validation · size/rate limits"]
    Gate --> G["Safe Browsing v5 · SHA-256 prefixes"]
    Gate --> R["IANA bootstrap / RDAP · registrable domain"]
    VM --> B["BreachRepository / OkHttp"]
    B --> P["Pwned Passwords · 5-char SHA-1 prefix"]
```

## Android MVVM

`MainActivity` handles startup, onboarding and bottom navigation. `DetailActivity` hosts tools, results, guides and saved scans. `ConnectionActivity` handles backend diagnostics and `ShareReceiverActivity` validates incoming plain text. XML and View Binding render Views. Fragments collect ViewModel state with lifecycle-aware coroutines. `ScanModel` handles analysis/history, `ExternalCheckModel` handles online state and attempts, `PreferencesModel` wraps preferences, `ConnectionViewModel` tracks health, and `QrModel` coordinates decoded results. `LocalAnalysis`, `HybridRisk`, `IncomingText` and `ShareSummary` hold domain logic. Raw tool data used for navigation stays in memory. Room and DataStore back the local repositories.

`SecurityRepository` uses Retrofit and OkHttp to validate backend results and map network failures to states. `HealthRepository` uses the same HTTP stack for health. The separate `BreachRepository` sends the prefix directly from Android with OkHttp. CameraX uses the fragment's lifecycle, analyzes live frames with ML Kit, and releases use cases on exit or when a valid result is found. Gallery decoding uses the same on-device decoder.

## Backend modular monolith

`server.ts` binds to loopback and handles shutdown. `app.ts` wires Express security headers, rate limiting, body limits, JSON parsing, allowlisted route logging and error mapping. `routes/` orchestrates requests. `validation.ts` validates the URL or domain and derives canonical hash expressions. `providers/` holds Safe Browsing v5, IANA/RDAP and restricted HTTPS transport. The app uses in-memory caches for hash-prefix lookups and the IANA bootstrap. Backend persistence is absent.

## Data boundaries

URL checks send a user-approved URL with its query to Express. Android strips the fragment. The backend derives the four-byte SHA-256 prefixes for Google and the registrable domain for RDAP. It does not fetch the submitted site. Direct password checks send a five-character prefix and compare the suffix on-device. Room stores assessment summaries only. Debug HTTP is scoped to the emulator host. The release configuration requires HTTPS. [Security controls](SECURITY.md) · [Privacy policy](PRIVACY_POLICY.md)

When the backend, provider or internet connection is unavailable, the local assessment remains visible. Hybrid coverage and provider status explain the missing inputs. Users can still analyze local input and decode a QR without network access.

## Distribution deployment

A signed release uses the Cloudflare public HTTPS route. A Wrangler adapter passes requests into the existing Express app. Workers edge bindings apply per-client limits before Express, and a SQLite Durable Object enforces a shared provider budget across locations. Workerd-compatible protobuf wire decoding avoids runtime evaluation. The debug app continues to use local Express and the original DNS-pinned transport. [Cloud deployment](DEPLOYMENT.md)

## On-device classifier update

Message analysis runs on Dispatchers.Default through `ScanModel` using `MessageAnalysis`, contextual rules, and the lazily loaded `MessageClassifier`. The classifier uses packaged integer weights. It opens no network connection. Room 2→3 adds fields for password breach status/count and the message analysis method. Password rows contain no original password, derived hash material or password indicators. [Model and evaluation](AI_MESSAGE_ANALYZER.md)
