# Application flows

[Flowchart for slides](diagrams/application-flow.svg) · [User guide](USER_GUIDE.md)

```mermaid
flowchart TD
  Launch["Splash → read preferences"] --> Done{"Onboarding completed?"}
  Done -->|No| Intro["Introduction → Next / Get started or Skip"]
  Done -->|Yes| Home["Dashboard / Home"]
  Intro --> Home
  Home --> Local["URL · Message · Password · Domain"]
  Home --> QR["Camera or image QR"]
  Home --> Tabs["History · Learn · Settings"]
  Share["Android ACTION_SEND text/plain"] --> Review["Validate → review shared text"]
  Review --> Local
  QR --> ReviewQR["Decode on device → review URL or message"]
  ReviewQR --> Local
  Local --> Result["Local assessment / domain review"]
  Result --> Choice{"Optional online check?"}
  Choice -->|URL / domain consent| Backend["Backend → Safe Browsing + RDAP or RDAP only"]
  Choice -->|Password consent| Breach["Direct prefix lookup → local suffix match"]
  Choice -->|Offline / declined| Summary["Local result stays visible"]
  Backend --> Summary
  Breach --> Summary
  Summary --> Hist["Eligible summary saved when History enabled"]
```

- **Launch and navigation.** The splash waits for preferences. First launch shows two introductory steps. Dashboard shortcuts and the Home, History, Learn, Settings tabs lead to the relevant screens.
- **URL.** Enter an HTTP(S) URL and choose **Analyze on device**. Review the local signals. **Check online reputation** shows the consent dialog. A valid provider response shows coverage, reputation, domain registration and the hybrid index when calculable. On failure the local result stays visible. Online attempts are limited to two per result.
- **Messages.** Paste synthetic text. Local rules display signals and expose up to 12 distinct supported links. Selecting one starts an independent URL review.
- **QR.** Start camera after granting permission or choose a picture in the Android picker. For live scanning a valid result stops the camera. Invalid or denied camera states keep image selection available. Image decoding supports multiple distinct QR payloads. Review the decoded URL or message before scanning. The app does not open a decoded site.
- **Password.** Analyze on device or generate a 24-character value. For a breach check, select **Analyze and check known breaches** and consent. The app derives the prefix locally, checks the returned suffixes, and clears input on leaving. Password assessments do not enter History.
- **Domain.** Enter a hostname and review it locally. **Look up domain** requests registration after consent. The screen can show dates, registrar, domain status and nameservers, or an unavailable status.
- **History.** Search by displayed metadata, filter and sort; open a record by its ID and optionally star or delete it. Clear-all requires confirmation. Turning off saving affects future writes.
- **Sharing.** Share plain text from another app to ScamGuard. Invalid inputs are rejected and valid URLs or messages are reviewed in-app. Use the results screen to preview a sanitized summary and open Android Sharesheet.
- **Offline and preferences.** Local analysis, on-device QR, education, theme controls and saved records work offline. Settings controls appearance, history and backend health diagnostics.
