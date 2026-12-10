# SmartBank — Banking Management System

![Java 21](https://img.shields.io/badge/Java-21-ED8B00)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.3-6DB33F)
![React](https://img.shields.io/badge/React-TypeScript-087EA4)
![Database](https://img.shields.io/badge/Database-MySQL%20%7C%20PostgreSQL-4169E1)
![Docker](https://img.shields.io/badge/Deployment-Docker-2496ED)

**[Live application](https://smartbank-gve7.onrender.com)** · [Source code](https://github.com/Gani077/SmartBank) · [Deployment guide](docs/DEPLOYMENT.md)

SmartBank is a full-stack educational banking simulation that demonstrates REST API development, relational database design, authentication, transactional business logic, responsive interfaces and cloud deployment. It provides separate customer and administrator workspaces for managing fictional banking activity.

> **Simulation only:** No real money, bank accounts, payment gateways or UPI integrations are involved. Use fictional data and a unique demo password. The free hosted instance can take a minute or longer to wake up after inactivity.

## Features

| Customer workspace | Administrator workspace |
| --- | --- |
| Registration, login and profile updates | Role-restricted administration dashboard |
| Savings account creation and balance enquiry | Customer search and account monitoring |
| Simulated deposits, withdrawals and transfers | Account freeze/unfreeze |
| Add, view and remove beneficiaries | Filterable transaction monitoring |
| Paginated and filterable transaction history | Audit logs and aggregate reports |
| Printable transaction receipts | Daily and monthly transaction trends |
| Dashboard charts and rule-based FAQ assistant | Pagination for administrative records |

## Technology stack

| Layer | Technologies |
| --- | --- |
| Frontend | React, TypeScript, Vite, CSS |
| Backend | Java 21, Spring Boot 4.1.3, Spring Web |
| Authentication | Spring Security, JWT, BCrypt |
| Persistence | Spring Data JPA, Hibernate, JDBC |
| Databases | MySQL 8.4 (local), Neon PostgreSQL (cloud) |
| Schema management | Flyway |
| Testing | JUnit, Spring Boot Test, Node.js test runner |
| Build and deployment | Maven, npm, Docker, Docker Compose, GitHub Actions, Render |

## System architecture

```mermaid
flowchart TD
    U[Customer / Administrator] -->|HTTPS| R[Render web service]
    subgraph APP[Single Docker container]
        UI[React and TypeScript UI]
        API[Spring Boot REST controllers]
        SEC[Spring Security and JWT]
        SVC[Business services]
        DATA[JPA repositories and JDBC]
        UI -->|Same-origin API requests| SEC
        SEC --> API
        API --> SVC
        SVC --> DATA
    end
    R --> UI
    DATA -->|TLS JDBC| DB[(Neon PostgreSQL)]
    G[GitHub repository] -->|Docker build and auto-deploy| R
    G --> CI[GitHub Actions CI]
```

The production React bundle is served by Spring Boot, so the UI and API share one origin. Local development uses MySQL; cloud deployment uses a separate PostgreSQL database. Flyway maintains versioned migrations for both engines.

## Core engineering concepts

- **Authentication and authorization:** BCrypt password hashing, signed JWT access tokens with a 15-minute lifetime and customer/admin role restrictions.
- **Transaction integrity:** `BigDecimal` monetary calculations, transactional service operations, pessimistic account locking and idempotency keys for safe retries.
- **Data validation:** request DTOs, Bean Validation, balance checks, account status checks and resource ownership enforcement.
- **Database design:** relational tables, primary/foreign keys, uniqueness constraints and schema migrations.
- **Deployment:** multi-stage Docker builds, environment-based configuration, HTTPS and automated deployment from GitHub.

## Database overview

| Table | Responsibility |
| --- | --- |
| `users` | Customer and administrator identities |
| `accounts` | Simulated savings accounts, balances and status |
| `transactions` | Deposit, withdrawal and transfer records |
| `beneficiaries` | Customer-owned saved recipients |
| `audit_logs` | Administrative activity records |

## Try the live demo

1. Open the [SmartBank website](https://smartbank-gve7.onrender.com).
2. Register with a fictional email address and a unique demo password.
3. Sign in and open a savings account.
4. Add simulated funds using Deposit and explore the dashboard and transaction history.
5. To try transfers, use a second fictional customer account with an active savings account.

The cloud database is independent of local development data. Administrator credentials are private and are not distributed in this repository.

## Run locally (Windows)

### Prerequisites

- Java 21 and Maven 3.9+
- Node.js 22.16+ and npm
- MySQL 8.4 with a database and application user
- Git

Clone the repository:

```powershell
git clone https://github.com/Gani077/SmartBank.git
cd SmartBank
```

In a local MySQL administration session, create the development database and a restricted application user if they do not already exist. Replace the password placeholder with your own private password before executing.

```sql
CREATE DATABASE IF NOT EXISTS smartbank_db CHARACTER SET utf8mb4;
CREATE USER 'smartbank_user'@'localhost' IDENTIFIED BY 'REPLACE_WITH_PRIVATE_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
ON smartbank_db.* TO 'smartbank_user'@'localhost';
```

Run the included startup script from the repository root:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\run-local.ps1
```

The script prompts for the database password, generates a JWT signing secret when needed, optionally provisions an administrator, builds the frontend, runs the automated tests and starts the backend. Use a new fictional admin email and a private password of 16–72 printable ASCII characters without spaces if provisioning an administrator.

Open `http://127.0.0.1:8080` after startup. Use `Ctrl+C` to stop the application. The test suite uses a configured development database; never point it at a production database.

### Environment configuration

| Variable | Purpose |
| --- | --- |
| `SMARTBANK_DB_URL` | JDBC database URL |
| `SMARTBANK_DB_USER` | Database username |
| `SMARTBANK_DB_PASSWORD` | Private database password |
| `SMARTBANK_JWT_SECRET` | Base64-encoded signing key (at least 32 random bytes) |
| `SMARTBANK_MIGRATION_LOCATIONS` | MySQL or PostgreSQL migration directory |
| `SMARTBANK_ADMIN_EMAIL` | Optional administrator email |
| `SMARTBANK_ADMIN_PASSWORD` | Optional private bootstrap password |
| `SMARTBANK_PUBLIC_DEMO` | Enables basic per-instance login/registration rate limits |
| `SERVER_ADDRESS` | Server bind address |
| `PORT` | Hosting platform port, when supplied |

Never commit real secrets or database exports. See [deployment configuration](docs/DEPLOYMENT.md) for details.

## Selected REST API endpoints

All routes below use the `/api/v1` prefix. Customer and administrator resources require appropriate authorization.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/status` | Application health |
| POST | `/auth/register` | Customer registration |
| POST | `/auth/login` | Authentication |
| GET | `/users/me` | Current user profile |
| POST | `/accounts` | Open savings account |
| GET | `/accounts/me` | Own account details |
| POST | `/transactions/deposit` | Simulated deposit |
| POST | `/transactions/withdraw` | Simulated withdrawal |
| POST | `/transactions/transfer` | Simulated transfer |
| GET | `/transactions` | Paginated transaction history |
| GET | `/transactions/{reference}` | Authorized transaction receipt |
| GET | `/beneficiaries` | Saved beneficiaries |
| GET | `/reports/summary` | Customer summary |
| GET | `/admin/summary` | Administrator summary |
| PATCH | `/admin/accounts/{id}/status` | Change account status |
| GET | `/admin/audit` | Administrative audit history |
| POST | `/faq` | Rule-based application FAQ |

## Repository structure

```text
SmartBank/
├── backend/                # Spring Boot source, tests and database migrations
├── frontend/               # React, TypeScript and Vite
├── docs/                   # Architecture, database and deployment documentation
├── postman/                # API collections from development milestones
├── scripts/                # Windows local startup automation
├── .github/workflows/      # CI for frontend, MySQL and PostgreSQL
├── Dockerfile              # Multi-stage application build
├── compose.yaml            # Local container configuration
├── render.yaml             # Cloud service configuration
└── README.md
```

## Testing and deployment status

| Verification | Result |
| --- | --- |
| Local backend automated tests | 25 passed |
| Frontend utility tests | 3 passed locally and during Render build |
| TypeScript and Vite production build | Successful |
| Frontend npm audit | 0 vulnerabilities reported after Vite upgrade to 7.3.8 |
| Local MySQL integration and customer dashboard | Verified |
| Render Docker build and startup | Successful (10 December 2026) |
| Neon PostgreSQL connectivity | Successful at cloud startup |
| Cloud Flyway migrations | All 5 applied successfully |
| GitHub Actions workflow | Configured; latest run result not documented |
| Cloud customer/admin end-to-end verification | Pending |

The backend tests passed locally; the Render Docker packaging step skips backend test execution. GitHub Actions includes separate frontend, MySQL and PostgreSQL jobs.

## Limitations and future improvements

SmartBank is a portfolio demonstration, not production banking software. The FAQ assistant is deterministic and does not use a generative AI model. Receipt printing uses the browser, rather than server-side PDF generation. Future work includes refresh-token rotation and revocation, stronger rate limiting, concurrency and fault-injection testing, production observability and expanded end-to-end tests.

## Author

**Ganesh** · [GitHub profile](https://github.com/Gani077)

Built as a Java full-stack learning and software engineering portfolio project with AI-assisted development.
