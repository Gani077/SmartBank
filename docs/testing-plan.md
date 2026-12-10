# Acceptance and testing plan

All tests below are **planned, not executed**. Record actual result, evidence and date during implementation.

| ID | Test scenario | Expected result |
|---|---|---|
| T01 | Register unique customer; duplicate normalized email | Created; duplicate rejected; stored password hash |
| T02 | Correct/incorrect login, missing/expired token | Valid login; invalid requests rejected |
| T03 | Customer requests admin endpoint or another customer's receipt | Denied; no data leakage |
| T04 | Open second savings account | Rejected; still one account |
| T05 | Deposit 100.00 into zero-balance active account | 100.00 balance and one receipt |
| T06 | Zero, negative, malformed or excessive precision amount | Rejected; unchanged balance |
| T07 | Withdraw beyond balance | Rejected; unchanged balance and history |
| T08 | Transfer 200 from 1000 to 500 | Balances 800 and 700; one transaction; total 1500 |
| T09 | Same, nonexistent or inactive recipient; inactive sender | Rejected; no balance changes |
| T10 | Force failure after first transfer update | Both balances and history roll back |
| T11 | Concurrent withdrawals exceeding available balance together | No negative balance; only valid operations committed |
| T12 | Retry identical key; reuse key with different request | Original receipt; conflict for changed payload |
| T13 | Opposite-direction transfers concurrently | Consistent balances; no unhandled deadlock; transaction count correct |
| T14 | Add duplicate beneficiary or delete another user's beneficiary | Rejected |
| T15 | Filter history by date/type/reference | Correct authorized, paginated results |
| T16 | Admin deactivates account | Status changed and audit recorded; money operations blocked |
| T17 | Customer/admin dashboard totals | Correct totals, transfer counted once in admin stats |
| T18 | AI absent/timeout; question requests private data or transfer | FAQ fallback; no private access or execution |
| T19 | Frontend form, route guard, loading and error states | Correct behavior; backend still enforces permissions |
| T20 | Deployed application smoke test | HTTPS, correct API origin, persistent data, no leaked secrets |

Use JUnit/Mockito for business rules, MockMvc for controllers/security, actual MySQL integration tests for transactional and locking semantics, frontend component tests and a live smoke test. Coverage is evidence, not a substitute for correctness.
