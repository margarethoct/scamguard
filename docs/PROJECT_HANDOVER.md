# Project handover

ScamGuard 0.1.0 is an educational Android project for mobile digital risk assessment. Phases 1–6 delivered and verified the foundation, UI, local tools, Android integrations, backend APIs, and QA. Phase 7 packages documentation and demo evidence. The application binary uses the verified Phase 6 Android app source. The private branch is [`main`](https://github.com/margarethoct/scamguard/tree/main).

## Source map

- `android/app/src/main/java/com/scamguard/app/ui/` contains Activities, Fragments, UI models, and ViewModels.
- `android/app/src/main/java/com/scamguard/app/domain/` contains local/hybrid scoring, input handling, and share summaries.
- `android/app/src/main/java/com/scamguard/app/data/` contains local and remote repositories, CameraX decoder integration via `QrDecoder`, Room and DataStore.
- `android/app/schemas/` contains the versioned Room schema. Resources and backup/network XML are in `android/app/src/main/res/`.
- `backend/src/` contains server boot, Express middleware, routes, validation, and provider transport.
- `android/app/src/test/`, `android/app/src/androidTest/`, and `backend/tests/` contain automated checks.

## Run, build and test

Backend: from `backend/`, run `npm ci`, `npm run build`, `npm start`. Local health is `http://127.0.0.1:3000/api/v1/health`. Optional vars in ignored `.env` are `PORT` and `GOOGLE_SAFE_BROWSING_API_KEY`. Debug emulator uses `http://10.0.2.2:3000/`. Release allows a validated HTTPS origin via the Gradle property `scamguardApiBaseUrl`.

```sh
cd android
export JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
```

Run device tests with Pixel 7 active, and backend running for the connectivity scenario. Find the separate live opt-in flags and offline procedure in [QA](QA_REPORT.md) and its device evidence. From backend, run `npm test`. Safe Browsing v5, RDAP and Pwned Passwords were verified live on public fixtures. Credentials and production configuration are deployment inputs.

## Artifacts and limitations

APK source location is `android/app/build/outputs/apk/debug/app-debug.apk`. The deliverables folder contains `ScamGuard-final-debug.apk` plus supporting diagrams and evidence. SHA-256 is `c244baf85bdd2059894b194c7688062dde766c4c49d14292024badf27ca1d456`. The development APK needs the local server for hybrid checks, while password breach lookup uses its public HTTPS provider. The release APK verified in Phase 6 is unsigned. Physical camera/torch, full TalkBack/audio, legacy backup restore, production TLS and wider device coverage remain open.

Relevant commits include `1b8d4de` for live Safe Browsing v5, `0f76a2c` for Android backup privacy, `12cbc90` for the consent-dialog test `a8d3f02` for final Phase 6 evidence, and `1540893` for the test-only screenshot capture. Phase 7 documentation and evidence commits follow that baseline on the same branch.

[Architecture](ARCHITECTURE.md) · [API](API.md) · [Installation](INSTALLATION.md) · [Presentation materials](PRESENTATION_MATERIALS.md) · [Progress](PROGRESS.md) · [Final deliverables](DELIVERABLES.md)

## Phase 8 distribution

The current signed APK is `outputs/ScamGuard-0.2.1-Distribution/ScamGuard-v0.2.1-release.apk`. The 0.2.0 folder holds the rollback copy. The package includes a checksum and Indonesian guides. The Worker uses `https://scamguard.scamguard-app.workers.dev/` and the branch preserves the Phase 7 debug package. Use `./gradlew :app:assembleRelease` with Android Studio's JBR. Align and sign with Android Build Tools `zipalign -P 16` and `apksigner` using the same release key for updates. The owner-only PKCS#12 keystore is at `~/.scamguard-signing/release.p12`. Its passphrase is stored in macOS Keychain. Protect both when migrating to another Mac.

For device tests, select the release target with `-PscamguardTestBuildType=release`, sign the matching test APK, and use a separate test device. The opt-in `verifyDomain` argument lets the online test use `example.com`. The release tests do not request debug-only local network access. [Deployment](DEPLOYMENT.md) · [QA](QA_REPORT.md)

Version 0.2.0 uses the same package and release signer. Training and the held-out replay are under `tools/message-model/`. Room schema 3 adds generic breach status/count and message method. The current and previous signed release packages are separate. [Model card](AI_MESSAGE_ANALYZER.md)
