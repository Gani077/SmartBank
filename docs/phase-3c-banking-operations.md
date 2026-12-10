# Phase 3C — Core banking operations (0.4.0-SNAPSHOT)

Source update only; run the build and live checks on the Windows machine. Uses existing V1–V5 schema unchanged. Do not reset the database. This is a simulation, not a real banking system.

## Contracts

All endpoints below require CUSTOMER bearer token. Caller ID is obtained from JWT subject; role rechecked against DB. Amount is exact DECIMAL(15,2), positive, at most 2 decimal places, maximum 9999999999999.99. Requests use an ASCII requestKey (1–64 letters, digits, underscore, hyphen; normalized lowercase), optional description (max 255, stripped, blank becomes null). Transaction responses include referenceId, sourceAccountId, destinationAccountId, transactionType, amount, currency, status, description, createdAt UTC. Identical retry returns same receipt (HTTP 200), not another balance update. Changed payload with same key returns 409.

| Method | Path after /api/v1 | Body | Success |
|---|---|---|---|
| POST | /accounts | none | 201 |
| GET | /accounts/me | none | 200 |
| POST | /transactions/deposit | amount, requestKey, optional description | 200 |
| POST | /transactions/withdraw | amount, requestKey, optional description | 200 |
| POST | /transactions/transfer | amount, requestKey, destinationAccountNumber, optional description | 200 |
| GET | /transactions?page=0&size=20 | none | 200 |
| GET | /transactions/{reference} | none | 200 |

Account number is SB followed by 18 uppercase hexadecimal characters; database uniqueness is authoritative. One SAVINGS account per customer. History is visible only when caller owns source or destination; receipt for unrelated customer returns 404. Page size 1–100; newest first, then ID descending. Insufficient funds, inactive account, max balance, changed retry payload and duplicate account return 409. No public balance editing or arbitrary source account input.

## Consistency

Write methods use @Transactional and READ_COMMITTED. Lock initiating user row to serialize concurrent requests and idempotency checks for that customer; then lock involved account rows by ascending PK to avoid opposite-direction lock cycles. Validate all affected accounts, ownership, balance and capacity before changes. JPA dirty checking and the transaction insert commit atomically; runtime failures roll back. Database uniqueness remains a final guard. Do not delete accounts in the application. Future admin deactivation must acquire the same account row lock. Random account-number collision handling, retry policy for transient DB failures and a fault-injection rollback test are deferred. Never accept a new balance from the client.

## Local validation

Use same PowerShell session, keeping DB password and a freshly generated JWT secret. Run mvn.cmd -ntp clean verify. Expected 21 test methods (13 previous + 8 banking). Banking tests use real MySQL and random isolated fixture users; cleanup deletes only fixture-initiated transactions and those users/accounts. Do not run against production or while manually operating fixture accounts. Live Postman check uses two fictional accounts; with initially zero balances deposit 1000, repeat same key, withdraw 250, transfer 150, expected sender 600 and recipient 150. Re-login resets run key, so repeat deposit before re-login. Avoid sharing access tokens. Do not manually clear tables.

## Scope decisions

Core account and transaction APIs, basic paginated history and receipt implemented. Beneficiary CRUD, date/type filters, dashboards, admin status changes and production security are follow-up work. No migration or extra Maven dependencies. API validation still generic for malformed field input; bank business errors carry controlled messages. Tests not executed in generation environment (Maven and MySQL unavailable).
