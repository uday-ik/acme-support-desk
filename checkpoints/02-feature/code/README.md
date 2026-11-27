# support-desk

Backend API for the Acme customer support desk (tickets, agents, SLA tracking).

## Run

    ./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run

Serves on http://localhost:8080 (e.g. `/api/tickets`, `/api/agents`).
Also `GET /api/tickets/overdue`: active tickets past their SLA deadline, most overdue first (ACME-142).
Uses an in-memory DB that is re-seeded with demo data on each start.

## Test

    ./mvnw test                   # Windows: .\mvnw.cmd test

Requires JDK 21. Maven is downloaded by the wrapper on first run.

## Docs

- `docs/ONBOARDING.md`: map of the codebase (components, architecture, request flow, ticket lifecycle)
- `docs/ROSETTA.md`: the Java/Spring constructs used here, with Python/FastAPI equivalents
- `CLAUDE.md`: conventions and guardrails for AI coding agents
- `specs/<ticket>/`: the spec and task list each change was built from

Owner: platform-team@acme.example
