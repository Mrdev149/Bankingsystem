# ADR 0001: Deploy a modular monolith

Status: accepted

## Context

- Free hosting sleeps when idle, and chained sleeping services make a first request slow.
- A transfer must debit and credit atomically; splitting that path across services introduces distributed consistency work.
- A recruiter should be able to try the application without provisioning several services.

## Decision

- The live application is a modular monolith: one Spring Boot service, one database, and clear domain package boundaries.
- Services communicate through module services; the transfer and ledger write remain in one database transaction.
- A microservices implementation is a later milestone and is intentionally outside Parts 1–4.

## Consequences

- The demo has a simple, reliable transfer path and one deployment target for the API.
- Future service extraction will require an outbox for notifications and an idempotent loan-disbursement workflow.
- The frontend consumes a REST API and does not depend on the monolith's internal packages.