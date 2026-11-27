# checkpoints/

Each `<step>/code/` is the **complete, runnable service at the end of that step**: use it to check your
work, or copy it over `my-acme/` if you fall behind.

| Folder | Module | What this step adds | `./mvnw test` |
|---|---|---|---|
| `00-start` | Start of M6 | The client's code as handed to you: a three-line README, `tickets/ACME-142.md`, tests green | 11 passed |
| `01-mapped` | End of M6 + M7 | `docs/ROSETTA.md` (Java → Python), `docs/ONBOARDING.md` (component table + architecture, request-sequence and lifecycle diagrams), `CLAUDE.md` (conventions + spec-first guardrail). No Java changed | 11 passed |
| `02-feature` | End of M8 | `specs/ACME-142/` (`spec.md`, `tasks.md`), `GET /api/tickets/overdue` (`OverdueTicketResponse`, `TicketService.findOverdue()`), `OverdueTicketsTest` (6 tests) | 17 passed |

Each `code/README.md` is the **client's own** short README, kept as a real client repo would have it. The
course context is in the repo's root `README.md` and `TASKS.md`.

## Catch up

```bash
cp -r checkpoints/<folder>/code/. my-acme/                       # macOS/Linux
Copy-Item -Recurse -Force checkpoints\<folder>\code\* my-acme\    # Windows (PowerShell)
```

## See exactly what a step changed

```bash
diff -r checkpoints/01-mapped/code checkpoints/02-feature/code
```
