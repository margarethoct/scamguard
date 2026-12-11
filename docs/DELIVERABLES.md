# Final deliverables

The local output folder is `outputs/ScamGuard-Final/` in the task workspace. Its `MANIFEST.md` maps each included file to its original path.

| Item | Source |
| --- | --- |
| Debug APK | `android/app/build/outputs/apk/debug/app-debug.apk`, SHA-256 `c244baf85bdd2059894b194c7688062dde766c4c49d14292024badf27ca1d456` |
| Application screenshots | [Final screenshot index](screenshots/README.md) |
| Slide-ready diagrams | [Architecture](diagrams/system-architecture.svg), [application flow](diagrams/application-flow.svg), [database](diagrams/database.svg) |
| Quality evidence | [QA report](QA_REPORT.md) and [evidence](evidence/README.md) |
| Academic material | [Academic mapping](ACADEMIC_REQUIREMENTS.md), [presentation material](PRESENTATION_MATERIALS.md), and [demo guide](DEMO_GUIDE.md) |
| Developer and user documentation | [Installation](INSTALLATION.md), [user guide](USER_GUIDE.md), [handover](PROJECT_HANDOVER.md) |

The APK is signed with the Android debug certificate. The emulator debug base URL points to the local backend and is needed for live URL and domain provider checks. Local tools can run without the server. Release is unsigned and outside this package. Source lives in the private GitHub repository.

## Phase 8 distribution

The initial signed cloud release (0.1.0) used `outputs/ScamGuard-Distribution/`. Its historical checksums and verification are documented in the QA evidence. The Phase 7 folder remains the local development and academic handover archive. [Installation](INSTALLATION.md)

## Release 0.2.0

`outputs/ScamGuard-0.2.0-Distribution/` contains the 0.2.0 signed APK, checksum, Indonesian update instructions and a release summary. This is the signed rollback copy for 0.2.1. See [verification](QA_REPORT.md#release-020--pembaruan-uat).

## Release 0.2.1

`outputs/ScamGuard-0.2.1-Distribution/` includes `ScamGuard-v0.2.1-release.apk`, the SHA-256 checksum, and release notes. The installed version and build appear in Settings → About & privacy. [Release verification](QA_REPORT.md#release-021--investigasi-uat-fisik)
