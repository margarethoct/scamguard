# Local persistence

[ER diagram for slides](diagrams/database.svg) · [Room schema files](../android/app/schemas/com.scamguard.app.data.ScanDatabase/)

Room opens `scan-history.db` at schema version **2**. There is one entity, `scans`, and there are no foreign keys or relationships.

| Column | SQLite type | Meaning |
| --- | --- | --- |
| id | INTEGER, PK, auto-generated | Row identifier |
| createdAt | INTEGER, required | Epoch milliseconds |
| type | TEXT, required | URL, MESSAGE or DOMAIN for app-saved rows |
| risk | TEXT, required | Risk enum name |
| score | INTEGER, required | Local index |
| indicators | TEXT, required | Comma-separated signal enum names |
| starred | INTEGER, required | Boolean star |
| reputation | TEXT, required | Status, default NOT_PERFORMED |
| rdap | TEXT, required | Status, default NOT_PERFORMED |
| completeness | TEXT, required | Coverage, default LOCAL_ONLY |
| threats | TEXT, required | Sanitized provider threat names, default empty |
| combined | INTEGER, nullable | Hybrid index when available |

Indexes cover `createdAt` and the composite `type, risk, createdAt`. `ScanDao` inserts, observes descending by time and ID, retrieves by ID, updates star or provider metadata, deletes a row or clears all rows. `ScanRepository` guards writes with a mutex and checks the history setting before writes. It excludes password assessments. Existing rows remain visible after saving is turned off. They can be removed individually or using the confirmed clear-all action. Room migration 1→2 adds five columns and preserves pre-existing rows. A device test verifies the migration.

**DataStore** uses the preferences store named `preferences`. The keys are `welcomed` (boolean, false), `appearance` (SYSTEM, LIGHT, DARK, defaults to SYSTEM), and `save_history` (boolean, true). Settings affect subsequent app starts and writes. History stores summaries without original URLs, messages, password material or full provider records. Both stores have backup exclusions. See [privacy](PRIVACY_POLICY.md).

## Schema 3

The 0.2.0 release adds `breachStatus TEXT NOT NULL DEFAULT 'NOT_PERFORMED'`, nullable `breachCount INTEGER`, and `messageMethod TEXT NOT NULL DEFAULT 'LEGACY'`. Room migrates in place from 2→3. A password analysis saves its type, strength index (stored as its inverse like existing score fields), classification, timestamp and an empty indicators field. Pwned Passwords updates status and count on the same row if history remains enabled. Recommendations are generic UI text. Prior rows keep their metadata and receive the new defaults. DataStore is unchanged.
