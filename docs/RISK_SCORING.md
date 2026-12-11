# Risk scoring

`LocalAnalysis.kt` computes the sum of distinct triggered indicators, capped at 100. Scores 0–24 are Low, 25–54 Medium, and 55–100 High. A message with no indicators and a domain-only result are Inconclusive. The index describes rules that fired and has no statistical calibration.

## Local URL

| Signal | Points | Trigger |
| --- | ---: | --- |
| HTTP | 15 | Unencrypted scheme |
| STRUCTURE | 20 | User info, nonstandard port, encoded path, length over 120, or single-label non-IP host |
| IP | 25 | IPv4, IPv6 or numeric-style host |
| SHORTENER | 20 | Known shortening domain or its subdomain |
| IDN | 20 | Punycode label |
| SUBDOMAINS | 15 | At least five labels on a non-IP host |
| BRAND | 35 | Tracked brand label in an unexpected hostname |
| URL_KEYWORDS | 15 | Account, login, payment, verification or related words in host, path or query |

Validation requires an HTTP(S) URL with authority and up to 2,048 characters. It checks hostname and port syntax. Local structure can flag URL user info which the backend rejects. Example `http://example.org/login` scores 15 + 15 = **30 Medium**, without visiting the URL.

## Message and password

Message rules cover urgency (15), prize (20), account blocking (20), OTP request (40), password/PIN request (40), transfer demand (30), secrecy/pressure (20), claimed institution (15), request for personal/financial information (25), and a link with local URL score ≥20 (25). Up to 12 distinct links are extracted. Example `Segera kirim kode verifikasi` triggers urgency and OTP for **55 High**.

Password rules add 35 for fewer than 15 Unicode code points, 65 for a common-password pattern, 30 for repeated characters/blocks, 25 for obvious sequences of at least four recognized characters, and 10 for limited character variety on passwords shorter than 20. The local index estimates weakness. The result screen displays estimated strength as 100 minus that index and labels it Weak, Fair or Strong from the risk class. The breach lookup is reported separately and does not change the index. For a safe public demonstration, the fixture `password` scores 100 after capping the short and common signals alone. Do not use an account password.

## Hybrid

| Reputation | Combined index | Classification |
| --- | --- | --- |
| THREAT_FOUND | `max(local, 95)` | High |
| NO_MATCH | local | Local thresholds |
| Unavailable, failed or not performed | absent | High if local ≥55, otherwise Inconclusive |

Coverage is COMPLETE when a usable reputation response and RDAP AVAILABLE are both present. Either usable source alone gives PARTIAL. With neither, coverage is LOCAL_ONLY. RDAP age and registration fields are context and add no points. Example `https://example.org/` scored 0 locally and remained 0 Low when live Google returned NO_MATCH. A hypothetical reputation match with local 30 gives 95 High.

Legitimate brands, translated terms and URL structures can trigger false positives. Novel requests, shortened destinations, unlisted phishing URLs and unsupported language can produce false negatives. Verify important requests independently, even with a low index.

## Message analysis 0.2.0

The contextual rules add investment solicitation (20), exceptional returns (40), conditional payment (30), relationship-linked payment (35), and blackmail (40). A job fee label and intimidation count as contextual indicators with zero additional fraud points. Negated or educational clauses are excluded where recognized. The classifier can add one 25-point solicitation indicator when there is a relevant cue and the rule score is below 25. URL, password and hybrid URL score thresholds are unchanged. Inconclusive and safety-only results omit the fraud index. A threat is handled as a safety concern regardless of fraud score. [Full model and evaluation](AI_MESSAGE_ANALYZER.md)
