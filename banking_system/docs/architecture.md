# Architecture

```mermaid
flowchart LR
  B[Browser] --> FE[React static site]
  FE -->|REST + JWT| API[Spring Boot modular monolith]
  API --> DB[(PostgreSQL)]
  subgraph API modules
    AUTH[auth] --- ACC[account] --- TX[transaction + fraud]
    LOAN[loan] --- STAFF[staff] --- NOTE[notification] --- AUD[audit]
  end
```

- Money uses `NUMERIC(19,4)` and Java `BigDecimal`; account balance changes are recorded in the ledger.
- Transfers lock account rows in ascending ID order and use a caller-provided idempotency key.
- Security uses BCrypt, stateless JWTs, role checks, and user IDs taken from the authenticated token.
- Audit writes use a separate transaction so rejected operations can still be recorded.
- PostgreSQL schema changes are managed by Flyway.

## API

The OpenAPI UI is available at `/swagger-ui.html`. Primary modules are authentication, accounts, transactions, loans, staff, notifications, and audit.

## Local topology

Docker Compose starts PostgreSQL, the Spring Boot API, and the React static site. The API listens on port `8080`, the UI on `5173`, and PostgreSQL on `5432`.