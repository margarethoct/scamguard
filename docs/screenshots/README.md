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

## Release 0.2.1 distribution verification

These captures came from the signed APK installed directly from its distribution folder on the isolated Pixel 7 upgrade emulator. Password values are synthetic and do not appear on these screens.

| Check | Capture |
| --- | --- |
| Installed release and build | [About](v0.2.1/about-version.png) |
| Password history | [Generic History entry](v0.2.1/password-history.png) · [Saved detail](v0.2.1/password-detail.png) |
| Inconclusive message result | [Light](v0.2.1/inconclusive-light.png) · [Dark](v0.2.1/inconclusive-dark.png) |
| Reported examples | [Deposit](v0.2.1/deposit.png) · [Shortened slang](v0.2.1/slang.png) · [Threat](v0.2.1/threat.png) · [OTP demand](v0.2.1/otp.png) · [OTP prevention](v0.2.1/prevention.png) |
| Classifier contribution | [Offline learned indicator](v0.2.1/offline-learned.png) |
| Exact 0.2.0 distribution APK after upgrade | [Password History](v0.2.1/retained-0.2.0/password-history.png) · [Light](v0.2.1/retained-0.2.0/inconclusive-light.png) · [Dark](v0.2.1/retained-0.2.0/inconclusive-dark.png) · [Classifier](v0.2.1/retained-0.2.0/learned.png) |

[Password History from the separate fresh-install emulator](v0.2.1/fresh-password-history.png) records the generic summary after the first dummy password scan.
