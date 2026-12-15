# Smart Banking System

One-click demo login as Customer, Cashier, or Manager. All records are synthetic; the demo database resets nightly when `DEMO_MODE=true`.

Live project: https://bank-web-b27c.onrender.com/home

The server may take up to 1 minute to start.

## Features

| Role | Capabilities |
| --- | --- |
| Customer | Open accounts, view balances and history, transfer, deposit/withdraw (simulated), request loans, and view notifications |
| Cashier | Look up customer accounts, assist with transactions, and view their staff profile |
| Manager | Approve/reject loans, manage staff promotions, and view the audit log |
| AI assistant | Ask questions in natural language about banking information and get role-aware answers and links to relevant pages |

## AI assistant

The Gemini-powered assistant can answer questions about a customer's own accounts, balances, transaction history, loans, and fixed deposits; estimate loan EMIs; and provide loan rates. Cashiers and managers can use staff-specific help, while managers can ask about pending loans and staff counts. Access to banking information is restricted by the signed-in user's role and ownership.

The assistant can open relevant pages, but it does not initiate transfers, submit loan requests, create or redeem fixed deposits, or approve loans. Do not enter passwords or sensitive personal information in chat. To enable Gemini-powered replies locally, set `GEMINI_API_KEY` in the root `.env` file; without a key, AI-generated replies are unavailable.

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

For a fast development loop, start only `db` with Docker Compose, then run `.\backend\mvnw.cmd -f backend\pom.xml spring-boot:run` from this directory and `npm run dev` from `frontend`. The backend loads the root `.env` when present; restart it after changing the file. The API docs are at `http://localhost:8080/swagger-ui.html`.

GitHub Actions builds and verifies the backend and frontend.