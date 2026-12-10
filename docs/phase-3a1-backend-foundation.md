# Phase 3A.1 — Backend foundation

## Scope and status

Source code generated for the first permanent SmartBank REST API. This is not a disposable test project. The existing Phase 1 requirements, architecture, roadmap and syllabus mapping remain intact. The Java Foundation Bridge now runs separately as TR2 preparation. No banking operations, database connection, JWT, frontend or deployment exist yet. Local-only access is intentional until security is implemented.

## Windows instructions

1. Extract the ZIP contents directly into `G:\SmartBank`. The archive starts with `backend/`, not a nested SmartBank folder. Preserve the existing README and docs.
2. In CMD: `cd /d G:\SmartBank\backend` then `mvn clean verify`. The first run downloads Maven dependencies; internet access is needed. Expected: three tests, zero failures/errors, BUILD SUCCESS. Actual results must be recorded from CMD.
3. Start the application: `mvn spring-boot:run`. Keep CMD open.
4. Open `http://127.0.0.1:8080/api/v1/status` in a browser, or in a second CMD run `curl.exe -i http://127.0.0.1:8080/api/v1/status`. Expected HTTP 200 and JSON `{"application":"SmartBank","status":"UP","mode":"SIMULATION"}` (order/spacing can vary). This proves HTTP liveness only.
5. Optionally import `postman/SmartBank-Phase3A1.postman_collection.json` into Postman and send the status request. This checks the real API, not a temporary server.
6. Stop the application using Ctrl+C in its CMD window when finished.

If port 8080 is busy, do not kill unknown processes. In the same CMD use `set SERVER_PORT=8081` and then `mvn spring-boot:run`, and use 8081 in the URL. `set SERVER_PORT=` clears the temporary override. Tests use a random port. If dependency resolution fails, share the full Maven error rather than changing versions or reinstalling tools.

Eclipse import (optional, later): File > Import > Maven > Existing Maven Projects; root directory `G:\SmartBank\backend`. No new Eclipse project or code typing is needed.

## Implementation

- `pom.xml`: Maven build, Spring Boot 4.1.3, Java 21, web MVC, test dependencies.
- `SmartBankApplication`: starts Spring Boot and component scanning.
- `StatusController`: maps GET `/api/v1/status`; no authentication necessary for this non-sensitive endpoint.
- `StatusResponse`: Java record used as the API response DTO; Spring serializes it as JSON.
- `application.yml`: loopback-only bind, port 8080 (override with SERVER_PORT), safe error defaults.
- `StatusControllerTest`: starts a real embedded server on a random port and checks 200 JSON, 404 for unknown route, 405 for POST on GET-only endpoint.

No business service is needed for a constant liveness response. Service and repository layers will be introduced with actual business logic and persistence. No credentials are stored. Maven Wrapper is deferred because the existing Maven installation is verified.

## Interview notes

- Spring Boot auto-configures the application using dependencies on the classpath and starts an embedded web server.
- `@RestController` marks a controller whose return values become HTTP response bodies; `@GetMapping` maps a GET request.
- A DTO separates API representations from persistence objects. A record is a concise immutable data carrier for these string components.
- Maven manages dependencies, compilation, testing and packaging. `verify` runs tests and lifecycle checks; `spring-boot:run` launches the application.
- The status route checks that the application can answer HTTP, not that MySQL or business functions are ready.

## Evidence and next gate

Archive integrity, POM XML parsing, YAML parsing, Postman JSON parsing and standalone DTO compilation are checked during packaging. Full Maven compilation and tests are NOT executed in the generation environment: Maven is absent and Maven Central DNS is unavailable. Windows build and HTTP results are pending. Phase 3A.2 will add MySQL schema migrations and connection configuration after this gate.

Version decision: Spring Boot 4.1.3 is a released version supporting Java 21; Spring AI 2.0.x documents compatibility with Boot 4.1.x. Recheck dependency support before public deployment. References: https://spring.io/blog/2026/11/20/spring-boot-4-1-3-available-now/ ; https://docs.spring.io/spring-boot/4.1/system-requirements.html ; https://docs.spring.io/spring-ai/reference/2.0/getting-started.html .
