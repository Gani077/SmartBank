# Phase 3B — Authentication and authorization (0.3.0-SNAPSHOT)

Prerequisite: Phase 3A.2 successfully built and MySQL schema v5 exists. No new SQL migration required. Do not edit existing Flyway files.

## Local setup (Windows PowerShell 5.1)
Stop the running backend using Ctrl+C. Extract this update to G:\SmartBank, replacing the five updated files. Keep MySQL running, Docker stopped. Use the existing PowerShell session if it still holds SMARTBANK_DB_PASSWORD. Otherwise prompt securely:

```powershell
Set-Location 'G:\SmartBank\backend'
$secret = Read-Host 'SmartBank app-user MySQL password' -AsSecureString
$env:SMARTBANK_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
Remove-Variable secret
```
Generate a fresh 32-byte cryptographic signing key (local session only):
```powershell
$key = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($key)
$rng.Dispose()
$env:SMARTBANK_JWT_SECRET = [Convert]::ToBase64String($key)
[Array]::Clear($key, 0, $key.Length)
Remove-Variable key,rng
mvn.cmd -ntp clean verify
```
Expected 13 tests (6 regression, 7 authentication), zero failures/errors/skips. These tests run against the existing local development database; HTTP-created test users have unique addresses and are deleted in finally blocks. Do not run against production. If interrupted, a test user may remain. Unknown anonymous endpoint now returns 401 instead of 404 (deny-by-default). Keep both env vars in the same session. Start `java -jar target\smartbank-backend-0.3.0-SNAPSHOT.jar`. Never print or share the secrets. Regenerating the JWT secret invalidates old tokens.

## API contracts
- POST `/api/v1/auth/register`: fullName, email, password (12–72 characters, maximum 72 UTF-8 bytes); returns 201 with id, fullName, email, role CUSTOMER; 400 invalid, 409 duplicate. No public admin registration.
- POST `/api/v1/auth/login`: email/password; returns accessToken, tokenType Bearer, expiresIn 900 seconds, user; 401 wrong credentials.
- GET `/api/v1/users/me`: Authorization: Bearer <token>; returns own profile only.
- GET `/api/v1/admin/access`: admin-only role probe, not banking functionality. Customer gets 403.
- Existing two health endpoints remain public locally. Unknown paths denied by default. Later phases must explicitly authorize their endpoints.

## Postman
Import the collection. Set fullName/email/password locally to fictional demo credentials, do not publish/export populated values. Register then login; login test saves accessToken as collection variable locally. Request me and admin probe. Clear saved token/password when finished. Do not share tokens or real credentials. No production admin provisioning in this release.

## Security decisions and scope
BCrypt cost 12; only hash persisted. Email normalized to lowercase; database uniqueness is final enforcement. HS256 signed JWT with issuer, audience, role, subject=user ID and 15-minute expiration; Spring Security verifies signature and claims; stateless bearer authentication, no cookies. CSRF disabled for this bearer-only API. No refresh tokens, token revocation, email verification, rate limiting, production TLS or production admin provisioning yet. Role changes are reflected after token expiry; future production deployment must address these limitations. Only fictional data, educational simulation. Accounts and transactions are not implemented here.

References: https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html ; https://docs.spring.io/spring-security/reference/api/java/org/springframework/security/oauth2/jwt/NimbusJwtEncoder.html
