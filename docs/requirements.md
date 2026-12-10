# Requirements

Baseline approved 9 December 2026. Implementation not started.

## Problem and objective

Provide a safe environment to learn digital banking workflows, data consistency, access control and full-stack development without real money or external banking integrations.

## Functional scope

| ID | Requirement | Priority |
|---|---|---|
| FR-01 | Customer registration with unique normalized email and hashed password | Core |
| FR-02 | Login, short-lived signed JWT, logout by clearing frontend token | Core |
| FR-03 | Server-side role and resource ownership authorization; securely provisioned admin | Core |
| FR-04 | View/update permitted own profile fields | Core |
| FR-05 | Open at most one demo savings account per customer; unique account number; initial zero balance | Core |
| FR-06 | Display own account details, balance and status | Core |
| FR-07 | Deposit positive demo funds into own active account | Core |
| FR-08 | Withdraw positive demo funds only when sufficient balance exists | Core |
| FR-09 | Transfer between distinct active demo accounts atomically; sender owned by caller | Core |
| FR-10 | Record successful transactions with unique reference, amount, type, date and status | Core |
| FR-11 | Display authorized printable receipt | Core |
| FR-12 | Add/list/delete own beneficiaries, use them for transfers | Core |
| FR-13 | Paginated history; filter date/type and search reference | Core |
| FR-14 | Customer dashboard with balance, deposits, withdrawals, recent activity and chart | Core |
| FR-15 | Admin dashboard, customer search, account and transaction lists | Core |
| FR-16 | Admin activates/deactivates accounts; audit action | Core |
| FR-17 | Daily/monthly statistics and chart | Core |
| FR-18 | Spring AI assistant answers application FAQ only | Core (external model contingent on provider) |
| FR-19 | Offline FAQ works without AI credentials or provider | Core |
| FR-20 | Download PDF statement; vector RAG demonstration | Conditional |

## Permissions and boundaries

CUSTOMER can use own profile, account, history, beneficiaries and reports. ADMIN can manage account status and inspect demo data, not edit balances or see password hashes; both can use FAQ. No public ADMIN registration. Backend checks resource ownership on every customer operation. Account status controls money-changing operations; history remains available to its owner. No actual bank details, payment gateways, identity documents or autonomous transaction tools. Password reset is not part of the initial core scope: FAQ must state this truthfully.

## Non-functional requirements

- Security: validated short-lived tokens, password hashing, least privilege, HTTPS in deployment, specific CORS origins, no committed secrets, safe logging, input limits and rate limiting for public demo endpoints.
- Data consistency: exact decimals, non-negative balances, atomic changes and transaction records, consistent locking, idempotent transaction retries.
- Maintainability: clear layers, DTO boundaries, centralized exception handling, migrations and documentation.
- Usability: responsive blue/white/grey interface, accessible form labels and meaningful errors.
- Performance: pagination and targeted indexes; no unbounded transaction queries. Measure actual performance rather than claim an SLA.
- Reliability: independent offline FAQ fallback; avoid making banking operations depend on AI.
- Verification: unit, controller, real MySQL integration, frontend and deployment checks. No fabricated results.
