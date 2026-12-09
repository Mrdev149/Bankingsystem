# Demo Bank: React + Spring Boot

One-click demo login as Customer, Cashier, or Manager. All records are synthetic; the demo database resets nightly when `DEMO_MODE=true`.

## Features

| Role | Capabilities |
| --- | --- |
| Customer | Open accounts, view balances and history, transfer, deposit/withdraw (simulated), request loans, and view notifications |
| Cashier | Look up customer accounts, assist with transactions, and view their staff profile |
| Manager | Approve/reject loans, manage staff promotions, and view the audit log |

## Technical highlights

- Double-entry entries for transfers, `BigDecimal` money, and a PostgreSQL ledger
- Pessimistic account locking in stable order and idempotency keys for financial requests
- JWT authentication with role-based access and ownership checks
- Fraud limits, audit trail, Flyway migrations, OpenAPI docs, and a cold-start-aware frontend

## Run locally

From this directory, copy `.env.example` to `.env` if you want to change local settings, then run:

```text
docker compose up --build
```

Open `http://localhost:5173`. Demo users are also available as `demo_customer`, `demo_cashier`, and `demo_manager`, all with password `Demo@1234`. Seeded account numbers are `100000000001`, `100000000002`, and `100000000003`.

For a fast development loop, start only `db` with Docker Compose, then run `.\mvnw.cmd -f monolith\pom.xml spring-boot:run` from this directory and `npm run dev` from `frontend`. The API docs are at `http://localhost:8080/swagger-ui.html`.

## Deployment

The Render blueprint describes a Spring Boot API and static frontend; PostgreSQL connection values are supplied from Neon as separate environment variables. Set `VITE_API_URL` on the static site and `CORS_ORIGINS` on the API after the first deployment. See [`docs/architecture.md`](docs/architecture.md) and [`docs/adr/0001-monolith-live-microservices-in-repo.md`](docs/adr/0001-monolith-live-microservices-in-repo.md).

GitHub Actions builds and verifies the backend and frontend. The optional keep-warm workflow uses the `API_URL` repository variable as a backup to an uptime monitor.

## Trade-offs and phase 2

This is a demo, not a real bank: there is no KYC, real payment processing, card storage, or production-grade security review. Phase 2 candidates include payment-token integration, invoices/subscriptions/refunds, WebSockets, and stronger deployment/security hardening. The later microservices blueprint is intentionally not implemented in this Part 1–4 milestone.