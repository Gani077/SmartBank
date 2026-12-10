# Database design

MySQL, database `smartbank_db`, InnoDB. All IDs BIGINT primary keys unless stated otherwise. Proposed logical schema; SQL migrations will be written and tested later. Demo INR only.

| Table | Fields and constraints |
|---|---|
| users | id; full_name VARCHAR(100) NOT NULL; email VARCHAR(150) NOT NULL UNIQUE; password_hash VARCHAR(255) NOT NULL; role VARCHAR(20) NOT NULL (CUSTOMER/ADMIN); created_at, updated_at DATETIME NOT NULL |
| accounts | id; user_id BIGINT NOT NULL UNIQUE FK users; account_number VARCHAR(20) NOT NULL UNIQUE; account_type VARCHAR(20) NOT NULL (SAVINGS); balance DECIMAL(15,2) NOT NULL DEFAULT 0 CHECK >= 0; status VARCHAR(20) NOT NULL (ACTIVE/INACTIVE); created_at DATETIME NOT NULL |
| transactions | id; reference_id VARCHAR(50) NOT NULL UNIQUE; initiated_by BIGINT NOT NULL FK users; source_account_id BIGINT nullable FK accounts; destination_account_id BIGINT nullable FK accounts; transaction_type VARCHAR(20) NOT NULL; amount DECIMAL(15,2) NOT NULL CHECK > 0; status VARCHAR(20) NOT NULL (SUCCESS initially); description VARCHAR(255) nullable; request_key VARCHAR(64) NOT NULL; created_at DATETIME NOT NULL; UNIQUE(initiated_by, request_key) |
| beneficiaries | id; user_id BIGINT NOT NULL FK users; beneficiary_account_id BIGINT NOT NULL FK accounts; nickname VARCHAR(100) NOT NULL; created_at DATETIME NOT NULL; UNIQUE(user_id, beneficiary_account_id) |
| audit_logs | id; actor_user_id BIGINT NOT NULL FK users; target_account_id BIGINT nullable FK accounts; action VARCHAR(100) NOT NULL; created_at DATETIME NOT NULL |

Users have 0..1 accounts; users have many transactions initiated, beneficiaries and audit events. Each transaction can have a source and/or destination account; an account has many sent/received transactions. Each beneficiary refers to one account and belongs to one user. Account-related audit entries refer to one account. Preserve financial history; use deactivation, not hard deletion of accounts. Use restrictive foreign key deletion behavior for referenced financial records.

| Type | Source | Destination |
|---|---|---|
| DEPOSIT | null | own account |
| WITHDRAWAL | own account | null |
| TRANSFER | own account | another account |

Enforce these shapes with service checks and database constraints where possible. One committed transfer creates one transaction row; both parties' histories find it via source/destination IDs. Deposit/withdrawal totals count only the corresponding types; incoming/outgoing transfers are separate. Admin counts a transfer once. Use UTC timestamps in storage and an explicit reporting timezone (Asia/Kolkata for demo).

## Transaction algorithm

Authenticate; validate request shape and positive amount with at most two decimal places; open database transaction; lock affected account rows in ascending ID order; check ownership/status/funds and balance range; update balance(s) and insert transaction record; commit; return receipt. On failure roll back. Deactivation must coordinate with the same row locks. Never accept a replacement balance from the client.

Idempotency: same initiating user + request key + identical normalized request returns the original receipt; key reuse with different payload returns conflict. Resolve concurrent duplicate-key conflicts after rollback in a separate read/transaction. Plan tests for parallel requests and database failures. Reject amounts or resulting balances outside DECIMAL(15,2) capacity. Java uses BigDecimal, not floating-point money arithmetic.

Indexes proposed: source_account_id + created_at; destination_account_id + created_at; created_at for admin date reports; unique keys above. Verify with EXPLAIN during SQL lessons. Failed attempts are not successful transaction history. Audit administrative status changes atomically with their update.
