# SmartBank

**Educational digital banking simulation — not a real financial service.** A portfolio project using Java 21, Spring Boot, Spring Security, JWT, JPA/Hibernate, Flyway, MySQL, React and TypeScript. PostgreSQL is an optional deployment target with separate migrations; the local default remains MySQL.

## Features

- Customer sign-up, BCrypt password hashing, login and 15-minute JWT sessions.
- One simulated savings account per customer; deposit, withdrawal, transfer, idempotent retry, decimal precision and transaction history.
- Customer dashboard, beneficiary CRUD, date/type/reference filters, printable receipt, profile update and daily/monthly charts.
- Administrator dashboard, paginated customers/accounts/transactions, freeze/unfreeze under the same account lock as transactions, audit log and reports.
- Offline application FAQ (rule-based; no LLM or external API required).
- Responsive React/TypeScript UI; same-origin deployment through Spring Boot; Docker, Compose, CI and cloud deployment configuration.

## Start on Windows

Prerequisites: Java 21, Maven, Node 22.16+ and the local MySQL database/user already configured. Stop any older SmartBank process on port 8080. Extract this archive into the existing project root, preserving files not overwritten. Do not reset the database.

```powershell
Set-Location 'G:\SmartBank'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\run-local.ps1
```

The script prompts for missing DB/JWT configuration, optionally provisions a new admin, builds/tests the UI, runs Maven verification, and starts the JAR. It uses temporary environment variables (no secrets in source). Once `Started SmartBankApplication` appears, browse `http://127.0.0.1:8080`. No manual Postman sequence is necessary. The script uses the existing local MySQL database; tests create and clean uniquely named fixtures, not real customer records. Do not use against production. For an isolated run use Compose or a separate test database.

## Deploy

See [deployment guide](docs/DEPLOYMENT.md) for GitHub, Render and Neon. The same Docker image serves both UI and API, avoiding CORS and separate hosting. The free hosting option uses a fresh PostgreSQL database; local MySQL data stays local. Do not upload any database export or secrets. Hosting quotas and cold starts apply. CI must pass before publishing the demo link.

## Status and boundaries

The earlier 0.4.0 backend passed 21 automated tests and live banking checks on the developer's machine. This 1.0.0 release candidate adds four backend integration tests (25 expected total) and three frontend utility tests (passed in the generation environment). Java source parsing and TypeScript syntax checks passed. Full Maven compilation, npm dependency installation/Vite bundle, Docker builds, new integration tests and live deployment have **not** been executed here; see [release verification](docs/RELEASE-VERIFICATION.md). Do not treat the release as production ready.

All accounts and funds are fictional. Do not enter personal information or reuse passwords. External model/Spring AI integration, server-generated PDF statements, RAG, refresh/revocation, fault-injection rollback tests and production-grade security/monitoring remain outside this release candidate. Browser print supports saving an individual receipt as PDF. The FAQ is deliberately deterministic and costs nothing to run.
