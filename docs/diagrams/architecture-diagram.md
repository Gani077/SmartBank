# Application architecture

```mermaid
flowchart TD
    U[Customer / Admin] --> R[React + TypeScript UI]
    R <-->|HTTPS JSON / Axios| S[Spring Security / JWT]
    S --> C[REST Controllers / DTOs]
    C --> B[Business Services / authorization / transactions]
    B --> J[Spring Data JPA / Hibernate]
    J <--> D[(MySQL)]
    B --> A[SmartAssist service]
    F[Public FAQ documents] --> A
    A <--> M[Optional external AI model via Spring AI]
    A --> Q[Offline FAQ fallback]
```

SmartAssist has no access to transaction execution tools or private account repositories.
