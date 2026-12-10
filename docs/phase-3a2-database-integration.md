# Phase 3A.2 — MySQL foundation

## Scope
Phase 3A.1 passed the user's Windows Maven build (3 tests), JAR startup and live status request. The database and app login were reported created and connected in Workbench. This patch preserves Java 21, Spring Boot 4.1.3, all existing routes and the loopback bind. It adds MySQL Connector/J, JPA/Hibernate, Flyway, five schema migrations, an initial user entity/repository, a database connectivity endpoint, and three additional integration tests. Version advances to 0.2.0-SNAPSHOT. No authentication, banking operations, real money, or frontend yet. Other entities and business rules are implemented later. Foreign keys default to restrictive deletion; transaction source/destination shape and ownership will be enforced in the service layer, not by this migration.

## Install on Windows
1. Stop the old Java process with Ctrl+C if still running. Keep the MySQL84 service running. Close Docker; no extra tools needed.
2. Extract the ZIP directly into `G:\SmartBank`, merging directories and replacing the existing `backend/pom.xml`, `backend/src/main/resources/application.yml`, and `backend/src/test/java/com/smartbank/controller/StatusControllerTest.java`. No other existing files are replaced. Do not delete the backend or previous docs.
3. Open Windows PowerShell (not CMD). Run:

```powershell
Set-Location 'G:\SmartBank\backend'
$secret = Read-Host 'SmartBank app-user MySQL password' -AsSecureString
$env:SMARTBANK_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
Remove-Variable secret
mvn.cmd -ntp clean verify
```

Use the password for `smartbank_user`, never root. The prompt masks typing. The password is temporarily available as a process environment variable and inherited by Maven and Java; it is not a persistent secret store. Never print it, put it in source, or share screenshots showing credentials. The default DB user and URL match the local setup; no .env file is needed. Tests intentionally use the actual local SmartBank development database, not production. Flyway creates the tables automatically at startup, including during tests. Expect six tests, zero failures/errors/skips. One JPA insert/read test is rolled back; an auto-increment gap may remain. The migration history and tables persist. No seed users are created.

4. In the same PowerShell window after a successful build:

```powershell
java -jar target\smartbank-backend-0.2.0-SNAPSHOT.jar
```

5. In a second CMD window:

```cmd
curl.exe -i http://localhost:8080/api/v1/status
curl.exe -i http://localhost:8080/api/v1/status/database
```

Expected: both HTTP 200. First JSON remains unchanged. Second JSON: `{"database":"UP"}`. The latter checks a simple DB query; not a complete banking health check.

6. In Workbench app-user connection, execute `USE smartbank_db; SHOW TABLES; SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;`. Expect the five application tables plus history and five successful migrations. No manual CREATE TABLE needed.
7. Stop Java with Ctrl+C when done. In the same PowerShell run `Remove-Item Env:SMARTBANK_DB_PASSWORD` or close the shell. Stop if any build/migration error occurs. Share relevant error lines with credentials redacted. Do not run Flyway clean, repair, baseline, DROP, or manually edit a successfully applied migration; MySQL DDL can persist even when a migration fails. Diagnose first. New schema changes use new migration versions.

## Interview notes
- JDBC driver establishes the connection; HikariCP pools connections; JPA defines ORM contracts; Hibernate implements JPA; Spring Data JPA provides repositories.
- Flyway records ordered migrations; Hibernate validates the mapped user table rather than creating or dropping tables. The other tables are verified for existence; their ORM mappings are future work.
- Application SQL uses a database-scoped user, not root. The current local user has schema DDL grants for migrations. Separate migration/runtime credentials and restricted runtime permissions are required before production deployment.
- Money uses DECIMAL(15,2) in MySQL and will use BigDecimal in Java. Database constraints complement service validation; they do not replace authorization, concurrency control or transaction logic.
- UTC is used for JDBC session timestamps and test data. Later reporting uses explicit timezone conversion.

## Verification limitations
POM XML, application YAML, Postman JSON, ZIP contents, and source structure were inspected locally. Maven and MySQL are absent in the generation runtime; full compilation, migration execution and six integration tests must be verified on the user's laptop. No claim of runtime success for Phase 3A.2 is made.

Reference: https://docs.spring.io/spring-boot/how-to/data-initialization.html
