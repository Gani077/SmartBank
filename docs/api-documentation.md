# Planned REST endpoints

Prefix `/api/v1`. Not implemented. Customers must be authenticated and authorized for resources; admins have explicit admin permissions.

| Method | Path | Access / purpose |
|---|---|---|
| POST | /auth/register | Public; CUSTOMER only |
| POST | /auth/login | Public; authenticate either role |
| GET/PATCH | /users/me | Own profile |
| POST | /accounts | Customer; open demo account |
| GET | /accounts/me | Customer; own account |
| POST | /transactions/deposit | Customer; own active account |
| POST | /transactions/withdraw | Customer; own active account |
| POST | /transactions/transfer | Customer; own sender, valid recipient |
| GET | /transactions | Customer; own paginated history |
| GET | /transactions/{reference} | Authorized receipt |
| POST/GET | /beneficiaries | Customer; own list |
| DELETE | /beneficiaries/{id} | Customer; own beneficiary |
| GET | /dashboard | Customer; own statistics |
| GET | /admin/customers | Admin; paginated search |
| GET | /admin/accounts | Admin; paginated list |
| GET | /admin/transactions | Admin; paginated list |
| PATCH | /admin/accounts/{id}/status | Admin; audit status change |
| GET | /admin/dashboard | Admin; overall statistics |
| GET | /reports/summary | Authorized role-scoped reports |
| POST | /assistant/chat | Authenticated; public FAQ only |
| GET | /statements/pdf | Conditional; own statement |

Use request DTOs and response DTOs, not raw entities. Mutation requests carry amount, relevant recipient and request key, never a new balance or user role. Use meaningful 400/401/403/404/409 errors; return safe messages. Logout clears in-memory access token; issued tokens remain valid until expiry unless revocation is implemented. Refresh tokens are a separate learning lab initially. Final API contracts and Postman collections will be built incrementally.
