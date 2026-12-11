# ScamGuard

![Android 8.0 and later](https://img.shields.io/badge/Android-API%2026%2B-2563EB)
![Kotlin and XML](https://img.shields.io/badge/Client-Kotlin%20%2B%20XML-0F172A)
![Node.js 20.19+](https://img.shields.io/badge/Backend-Node.js%2020.19%2B-0F172A)

ScamGuard is a native Android app that helps users assess suspicious links, messages, QR codes, passwords, and domains. Phishing often combines a convincing message with a link that hides its destination. The project aims to make those signals visible, keep core checks available offline, and let users choose when to consult external services.

ScamGuard supports digital security risk assessment. It cannot guarantee safety. Its index is a heuristic and a provider may miss a new threat. Verify sensitive requests through a trusted channel.

## Features

- **Dashboard and education** with saved scan activity and practical security guidance.
- **URL Scanner** with local signals and optional Safe Browsing v5 and RDAP checks.
- **Message Analyzer** with bilingual contextual rules, a bundled on-device classifier, separate intimidation alerts, and links the user can review individually.
- **QR Scanner** with CameraX preview and image selection. ML Kit decodes on the device and presents the text for review.
- **Password Analyzer** with a local assessment, a 24-character generator, and an optional Pwned Passwords lookup.
- **Domain Inspector** with optional RDAP registration lookup, including explicit unavailable states.
- **Private scan history** with opt-out, search, filters, stars, and deletion. Android sharing accepts plain text and can send a sanitized result summary.
- **Light, dark, and system themes** and local analysis when network services are unavailable.

## Screenshots

| Dashboard | Hybrid result | Dark mode |
| --- | --- | --- |
| ![Dashboard](docs/evidence/light-dashboard.png) | ![Hybrid result for example.org](docs/evidence/hybrid-result.png) | ![Dark mode dashboard](docs/evidence/dark-dashboard.png) |

[Application screenshot index](docs/screenshots/README.md)

## Stack and layout

Kotlin, XML and View Binding are used for the Android UI. AndroidX ViewModels expose state to Activities and Fragments. CameraX and bundled ML Kit power QR scanning. Room and DataStore handle local persistence. Retrofit and OkHttp make network requests. The backend is a TypeScript and Express modular monolith. JUnit, Espresso, and the Node test runner cover the application and backend.

| Path | Contents |
| --- | --- |
| `android/app/src/main/` | Android UI, domain rules, repositories and resources |
| `android/app/{schemas,src/test,src/androidTest}/` | Room schema snapshots, JVM tests and device tests |
| `backend/src/` | Express middleware, routes, validation and provider clients |
| `backend/tests/` | HTTP, provider and server lifecycle tests |
| `docs/` | Architecture, user guides, screenshots, QA and academic material |

The Android app handles input and local scoring. With consent it sends a URL or domain to the backend, which retrieves only the related provider data. Pwned Passwords is contacted directly from the app using a hash prefix. [System architecture](docs/ARCHITECTURE.md) · [API contract](docs/API.md)

## Run locally

Requirements are Node.js 20.19+, an Android Studio setup with SDK 37 and a Pixel 7 emulator, and a compatible JDK for the checked-in Gradle wrapper. Java source compatibility is 17. The build environment is recorded in the [installation guide](docs/INSTALLATION.md).

```sh
cd backend
npm ci
npm run build
npm start
```

The server listens on `127.0.0.1:3000`. Copy `.env.example` to `.env` only if you need local configuration. `PORT` defaults to 3000. Set `GOOGLE_SAFE_BROWSING_API_KEY` in the ignored backend file to enable Google reputation checks. Use a key restricted to Safe Browsing. Local tools and RDAP can run without it.

Open `android/` in Android Studio, sync Gradle, select Pixel 7, and run the debug variant. The Android emulator reaches the Mac at `http://10.0.2.2:3000/`. Allow local network access if Android asks. Check backend status from Settings. The signed release APK uses the Cloudflare Workers HTTPS backend by default. The debug variant keeps the local development address. [Deployment and distribution](docs/DEPLOYMENT.md)

## Testing, security, and limitations

The final QA baseline includes 28 Android JVM cases, 18 Android device cases, and 17 backend cases. Targeted reruns verified the updated consent dialog and live hybrid flow. The final lint result was 0 errors and 63 reviewed warnings. [QA report](docs/QA_REPORT.md) · [Evidence](docs/evidence/README.md)

Passwords are processed locally. When History is enabled, only a generic strength and breach summary can be saved. An explicit Pwned Passwords check sends a five-character SHA-1 prefix. An optional online URL check sends the URL, including any query, to the backend. Avoid private links. Provider requests use HTTPS, and the backend keeps the Google key server-side. [Security](docs/SECURITY.md) · [Privacy](docs/PRIVACY_POLICY.md)

Live camera QR was verified with a Pixel 7 virtual camera. Physical camera and torch, full TalkBack focus order and audio, backup restore on Android 8–11, and production TLS deployment remain unverified. Provider availability, quota, and data coverage can affect online results.

## Academic project

Built for **Pemrograman Berbasis Perangkat Bergerak**. See the [academic mapping](docs/ACADEMIC_REQUIREMENTS.md), [presentation materials](docs/PRESENTATION_MATERIALS.md), [demo guide](docs/DEMO_GUIDE.md), [project handover](docs/PROJECT_HANDOVER.md), and [final deliverables](docs/DELIVERABLES.md).

[On-device model and evaluation](docs/AI_MESSAGE_ANALYZER.md)
