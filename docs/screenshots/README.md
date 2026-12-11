# ScamGuard screenshot index

These are actual Pixel 7 emulator captures. The final screenshot set reuses verified QA screens for onboarding and themes and adds the current tool and result screens. The historical Phase 2 set is preserved separately.

| Screen | Capture |
| --- | --- |
| Splash | [Splash screen](phase-7/splash.png) |
| Onboarding | [First-launch introduction](phase-7/onboarding.png) |
| Security Dashboard / Light | [Light Dashboard](phase-7/light-dashboard.png) |
| URL Scanner | [URL Scanner](phase-7/url-scanner.png) |
| Hybrid Analysis Result | [Hybrid result from example.org](phase-7/hybrid-result.png) |
| Message Analyzer | [Message input](phase-7/message-analyzer.png) |
| QR Code Scanner | [QR Scanner](phase-7/qr-scanner.png) · [Live virtual camera decode](phase-7/qr-live-result.png) |
| Image-Based QR Scanner | [Actual decoding with a controlled picker result](phase-7/image-based-qr.png) |
| Password Analyzer | [Password tools](phase-7/password-analyzer.png) |
| Password Breach Check | [Provider response for the public fixture](phase-7/password-breach.png) |
| Domain Inspector | [Domain input](phase-7/domain-inspector.png) |
| Scan History | [Saved assessment summaries](phase-7/scan-history.png) |
| Scan History Detail | [Saved URL assessment](phase-7/scan-history-detail.png) |
| Security Education | [Learn screen](phase-7/security-education.png) |
| Settings | [Settings](phase-7/settings.png) |
| Dark Mode | [Dark Dashboard](phase-7/dark-dashboard.png) |
| Offline | [Offline dashboard](phase-7/offline.png) |
| Android Share Intent | [Review shared text](phase-7/android-share-intent.png) |

The image-based QR screenshot was taken in Espresso after the real decoder consumed a synthetic image. Espresso supplied the picker result. For safe reproduction, use the [QR fixture](../evidence/qr-camera-fixture.png) containing an example.org address. Phase 6 hybrid and theme evidence comes from the same app source used in the final debug APK.

## Release 0.2.0

Signed release on Pixel 7 with synthetic inputs. The two inconclusive screens use identical text. Password History uses a generic title and strength score. The saved-detail picture uses a controlled breach count from the test.

| Screen | Capture |
| --- | --- |
| Inconclusive message result | [Light](v0.2.0/inconclusive-light.png) · [Dark](v0.2.0/inconclusive-dark.png) |
| Investment solicitation | [High Risk](v0.2.0/investment.png) |
| Direct threat | [Potential Safety Threat](v0.2.0/safety-threat.png) |
| Password summary | [History](v0.2.0/password-history.png) · [Saved detail](v0.2.0/password-history-detail.png) |
