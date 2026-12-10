# Release candidate 1.0.0 — verification and limitations

## Evidence

| Area | Evidence |
|---|---|
| 0.4.0 backend | User ran Maven on Windows: 21 tests, 0 failures/errors/skips; live deposit, withdrawal, idempotency, transfer, reconciliation, receipt/history and security tests passed. |
| New Java source | All 35 Java files parsed with Java 21 syntax parser; no syntax diagnostics. This is NOT dependency resolution, compilation or runtime verification. |
| New frontend | Three Node utility tests passed. TypeScript transpilation parser reported zero syntax diagnostics. React type-check and Vite bundle NOT run because npm packages are not installed and network access is unavailable in the generation environment. |
| New integration tests | Four additional backend test methods written, 25 total expected. Maven is not installed in generation environment and MySQL/PostgreSQL services are unavailable. |
| Packaging | ZIP, JSON, YAML, XML checked; original five MySQL migration files preserved byte-for-byte. PostgreSQL migration versions generated separately. |
| Deployment | Docker/Compose, GitHub Actions and Render configuration supplied. None executed here; no repository or public URL created. |

## Release changes

New customer profile update, beneficiary add/list/delete, report summary and date/type/reference filters, UTC daily and monthly charts; admin bootstrapped via environment, customer/account/transaction monitoring and freeze/unfreeze with transactional audit trail. React UI integrated same-origin; password/token in memory only, no external analytics. Public-demo rate limit applies to registration/login (global per-instance, not distributed or IP-based). Existing banking APIs and MySQL schema retained. New cloud database is PostgreSQL, not a replacement of local MySQL.

## Deferred / limits

- External Spring AI / LLM integration and vector RAG are not implemented. The free offline FAQ uses rules, not generative AI, and does not access banking data.
- Individual receipts can be printed or saved as PDF via browser; dedicated PDF statements are not implemented.
- Existing test coverage is not an exhaustive security or banking correctness audit. Fault-induced rollback, reverse-direction transfer stress, full frontend E2E, load/memory, cloud compatibility and penetration tests remain to be verified. Frontend retry key persists within the active form only; review history before retrying after navigating away, refreshing, losing a session or an uncertain network result.
- JWT refresh/revocation and password reset are not implemented. Public registration/login throttling is basic and not protection against distributed abuse. Use only fictional credentials and data. Never publish admin credentials, secrets or database dumps.
- The admin bootstrap will not promote an existing customer or silently reset an existing admin password. To change a local/admin password, use an explicitly designed recovery procedure rather than editing hash manually; not part of this release.
- The local script runs integration tests against the existing development DB; tests clean fixture users/rows by ID, not all records. Use a disposable database for CI and do not point tests at public or production databases.
- Original milestone documents and training workbooks are historical. They are preserved for continuity; this file and the README supersede earlier status statements.
