# Architecture

One deployable Spring Boot backend (modular monolith), one React frontend and one MySQL database. See diagrams. Separation of responsibilities is logical; microservices are an isolated learning exercise.

React form → Axios HTTPS JSON → Spring Security → Controller → Service → Repository (JPA/Hibernate) → MySQL → response DTO → React state and UI.

Controllers handle HTTP, DTOs define input/output, services own business logic and transaction boundaries, repositories handle persistence, security establishes identity and enforces access. AI service receives only validated public FAQ queries and public knowledge; never inject private account data, expose tools for money movement, or log secret-bearing prompts. Fallback is independent of external AI.

## Planned folder structure

```text
SmartBank/
  README.md
  .gitignore
  .env.example
  compose.yaml
  .github/workflows/ci.yml
  backend/
    pom.xml
    mvnw
    mvnw.cmd
    .mvn/wrapper/
    Dockerfile
    src/main/java/com/smartbank/
      SmartBankApplication.java
      config/ security/ controller/ service/ repository/
      entity/ dto/request/ dto/response/ enums/ exception/
      mapper/ util/ ai/
    src/main/resources/
      application.yml
      application-dev.yml
      application-prod.yml
      logback-spring.xml
      db/migration/
      knowledge/
    src/test/java/com/smartbank/
      service/ controller/ security/ integration/
    src/test/resources/
  frontend/
    package.json
    package-lock.json
    tsconfig.json
    vite.config.ts
    Dockerfile
    index.html
    .env.example
    public/
    src/
      main.tsx
      App.tsx
      assets/ components/ layouts/ services/ context/ hooks/
      routes/ types/ utils/ styles/ tests/
      pages/auth/ pages/customer/ pages/admin/ pages/assistant/
  database/
    sample-data.sql
    practice-queries.sql
  postman/
  learning-labs/
    core-java/ modern-java/ dsa/ sql/ junit5/ javascript/
    redux/ microservices/ jenkins/ kubernetes/ spring-ai/ mcp/
  docs/
    diagrams/ screenshots/
    syllabus-coverage.xlsx
    requirements.md
    architecture.md
    database-design.md
    api-documentation.md
    progress-tracker.md
    roadmap.md
```

Folders and files above are a target structure, not a claim that they already exist. Create them only when needed.

## Local and public strategy

Local intended ports: frontend 5173, backend 8080, MySQL 3306. Configure DB URL/credentials, signing secret, allowed origins and AI key on backend using environment variables; frontend receives only public API base URL. Keep secrets, local IDE caches, dependencies and build output out of Git. Public hosting options and budget must be rechecked before deployment; no providers or URLs have been provisioned. Use HTTPS, persistent hosted MySQL and a reproducible CI build; do not use ephemeral backend disk for database storage.
