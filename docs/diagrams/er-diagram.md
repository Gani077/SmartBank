# Entity relationship diagram

```mermaid
erDiagram
    USERS ||--o| ACCOUNTS : owns
    USERS ||--o{ TRANSACTIONS : initiates
    ACCOUNTS o|--o{ TRANSACTIONS : source
    ACCOUNTS o|--o{ TRANSACTIONS : destination
    USERS ||--o{ BENEFICIARIES : saves
    ACCOUNTS ||--o{ BENEFICIARIES : recipient
    USERS ||--o{ AUDIT_LOGS : performs
    ACCOUNTS o|--o{ AUDIT_LOGS : targets
    USERS {
        bigint id PK
        string email UK
        string password_hash
        string role
    }
    ACCOUNTS {
        bigint id PK
        bigint user_id FK,UK
        string account_number UK
        decimal balance
        string status
    }
    TRANSACTIONS {
        bigint id PK
        bigint initiated_by FK
        bigint source_account_id FK
        bigint destination_account_id FK
        string reference_id UK
        string transaction_type
        decimal amount
        string request_key
        string status
    }
    BENEFICIARIES {
        bigint id PK
        bigint user_id FK
        bigint beneficiary_account_id FK
        string nickname
    }
    AUDIT_LOGS {
        bigint id PK
        bigint actor_user_id FK
        bigint target_account_id FK
        string action
    }
```

Key fields only; complete proposed fields and constraints are in database-design.md. Source and destination are nullable depending on transaction type.
