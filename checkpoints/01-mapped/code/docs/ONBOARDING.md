# support-desk: onboarding map

*A language-agnostic map of this codebase: what it is, how a request flows, where the rules live.
Diagrams are Mermaid. They render on GitHub, or in VS Code with the "Markdown Preview Mermaid Support" extension.*

## 1. What it is, in one paragraph
A REST API for Acme's customer-support team. Customers' problems become **tickets** with a
**priority** (P1–P3). Tickets move through a **lifecycle** (OPEN → IN_PROGRESS → RESOLVED → CLOSED),
can be **assigned** to support **agents**, and each has an **SLA deadline** derived from its
priority. Java 21 + Spring Boot 4, data in an in-memory H2 database seeded with demo data on startup.

## 2. The six things every codebase has

| | Where it is here |
|---|---|
| **Entry point** | `SupportDeskApplication.main()`. Spring scans `com.acme.supportdesk.**` and wires all beans |
| **Request path** | `*Controller` → `*Service` → `*Repository` → H2. Errors go through `ApiExceptionHandler` |
| **Data model** | `Ticket`, `Agent` (JPA entities); `Priority`, `TicketStatus` (enums) |
| **Business rules** | `TicketStatus.canMoveTo` (lifecycle), `SlaPolicy` (deadlines), `TicketService.assign` (no inactive agents) |
| **Tests** | `src/test/java`: service tests, HTTP tests (MockMvc), and a pure unit test for `SlaPolicy` |
| **Conventions** | Constructor injection · services return DTOs · injected `Clock` for "now" · `BusinessRuleException` → 409, `NotFoundException` → 404 |

## 3. Components

| Package | Files | Responsibility |
|---|---|---|
| `ticket` | `Ticket`, `TicketStatus`, `Priority`, `TicketRepository`, `TicketService`, `TicketController` | The core: CRUD, lifecycle, assignment |
| `ticket.dto` | `TicketResponse`, `CreateTicketRequest`, `StatusUpdateRequest`, `AssignRequest` | The API's JSON shapes (records) + validation |
| `agent` (+ `dto`) | `Agent`, `AgentRepository`, `AgentService`, `AgentController`, `AgentResponse` | Read-only list of support agents |
| `sla` | `SlaPolicy` | P1 = 4h, P2 = 24h, P3 = 72h; `deadlineFor(priority, createdAt)` |
| `common` | `ClockConfig`, `ApiExceptionHandler`, `ApiError`, `NotFoundException`, `BusinessRuleException`, `DemoDataLoader` | Cross-cutting: time, errors, seed data |

## 4. Architecture

```mermaid
flowchart LR
    Client([HTTP client]) --> TC[TicketController<br/>/api/tickets]
    Client --> AC[AgentController<br/>/api/agents]
    TC --> TS[TicketService]
    AC --> AS[AgentService]
    TS --> TR[(TicketRepository)]
    TS --> AR[(AgentRepository)]
    AS --> AR
    TS --> SLA[SlaPolicy]
    TS --> CLK[Clock<br/>ClockConfig]
    TR --> DB[(H2 in-memory)]
    AR --> DB
    TC -. exceptions .-> EH[ApiExceptionHandler]
    AC -. exceptions .-> EH
    DL[DemoDataLoader<br/>not in tests] --> TR
    DL --> AR
```

## 5. One request, end to end: `POST /api/tickets`

```mermaid
sequenceDiagram
    participant C as Client
    participant TC as TicketController
    participant V as Bean Validation
    participant TS as TicketService
    participant CL as Clock
    participant R as TicketRepository
    participant S as SlaPolicy
    C->>TC: POST /api/tickets {title, description, customerEmail, priority}
    TC->>V: @Valid CreateTicketRequest
    alt invalid
        V-->>C: 400 {details: ["title: must not be blank", ...]}
    end
    TC->>TS: create(request)
    TS->>CL: instant()
    TS->>R: save(new Ticket(..., createdAt = now))
    R-->>TS: Ticket (id assigned)
    TS->>S: deadlineFor(priority, createdAt)
    TS-->>TC: TicketResponse (incl. slaDeadline)
    TC-->>C: 201 Created, Location: /api/tickets/{id}
```

## 6. Ticket lifecycle

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> IN_PROGRESS
    IN_PROGRESS --> OPEN
    OPEN --> RESOLVED
    IN_PROGRESS --> RESOLVED
    RESOLVED --> OPEN: reopen
    OPEN --> CLOSED
    IN_PROGRESS --> CLOSED
    RESOLVED --> CLOSED
    CLOSED --> [*]
    note right of OPEN: OPEN + IN_PROGRESS = "active"<br/>(TicketStatus.ACTIVE) - counts against SLA
```

## 7. API surface

| Method | Path | Body | Returns |
|---|---|---|---|
| GET | `/api/tickets[?status=OPEN]` | — | `TicketResponse[]` |
| GET | `/api/tickets/{id}` | — | `TicketResponse` / 404 |
| POST | `/api/tickets` | `CreateTicketRequest` | 201 + `TicketResponse` / 400 |
| PATCH | `/api/tickets/{id}/status` | `{"status": "RESOLVED"}` | `TicketResponse` / 409 on illegal move |
| PUT | `/api/tickets/{id}/assignee` | `{"agentId": 2}` | `TicketResponse` / 404 / 409 if agent inactive |
| GET | `/api/agents`, `/api/agents/{id}` | — | `AgentResponse[]` / `AgentResponse` |

## 8. Glossary
- **SLA deadline**: `createdAt + SlaPolicy.targetFor(priority)`. Already exposed on every `TicketResponse`.
- **Active ticket**: status in `TicketStatus.ACTIVE` (OPEN, IN_PROGRESS).
- **Bean**: an object Spring creates and injects (anything annotated `@Service`, `@Component`, `@Bean`...).
- **DTO**: the record the API returns/accepts; entities never leave the service layer.

## 9. Gotchas for newcomers
- `TicketRepository` has **no implementation file**: Spring Data generates it from the method names.
- Never call `Instant.now()`. Inject `Clock`. Tests replace it with `MutableClock` via `TestClockConfig`.
- Tests run under the `test` profile, so `DemoDataLoader` is off and the DB starts empty.
- `GET /api/tickets/overdue` currently returns **400**: Spring tries to parse `overdue` as `{id}`.
