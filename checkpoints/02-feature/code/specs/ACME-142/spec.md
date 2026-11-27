# Spec · ACME-142 · Overdue (SLA-breached) tickets

Source: `tickets/ACME-142.md`. Status: **Approved**. Tasks: `tasks.md`.

## Goal
Give the support lead one call that lists every active ticket past its SLA deadline, most overdue first.

## API contract
`GET /api/tickets/overdue` → `200 OK`, JSON array of `OverdueTicketResponse`:

| Field | Type | Meaning |
|---|---|---|
| `id` | number | Ticket id |
| `title` | string | Ticket title |
| `priority` | `P1` \| `P2` \| `P3` | |
| `status` | `OPEN` \| `IN_PROGRESS` | Only active statuses can appear |
| `assigneeName` | string \| null | Null when unassigned |
| `slaDeadline` | ISO-8601 instant | `createdAt + SLA target` |
| `hoursOverdue` | number | Whole hours past the deadline (rounded down) |

- **Ordering:** largest `hoursOverdue` first (equivalently, earliest deadline first).
- **Empty case:** no overdue tickets → `200 OK` with `[]`.

## Acceptance criteria (testable)
| # | Given | When | Then | Test |
|---|---|---|---|---|
| AC1 | An OPEN or IN_PROGRESS ticket whose deadline is before "now" | I call the endpoint | It is in the list | `ac1_activeTicketPastItsDeadlineIsOverdue` |
| AC2 | RESOLVED and CLOSED tickets, however old | I call the endpoint | None of them are in the list | `ac2_resolvedAndClosedTicketsAreNeverOverdue` |
| AC3 | A P1 ticket created 5h ago and a P3 ticket created 5h ago | I call the endpoint | Only the P1 is overdue: deadlines come from `SlaPolicy` | `ac3_deadlinesComeFromSlaPolicy` |
| AC4 | Several overdue tickets | I call the endpoint | They are sorted by `hoursOverdue`, largest first | `ac4_mostOverdueFirst` |
| AC5 | No overdue tickets | I call `GET /api/tickets/overdue` | `200 OK` and `[]` | `ac5_noOverdueTicketsReturnsEmptyList` |
| AC6 | Any change | I run `./mvnw test` | All new tests pass and all 11 existing tests stay green | full suite |
| — | One overdue ticket | I call the endpoint over HTTP | The response has exactly the fields above | `endpointReturnsTheFieldsTheSupportLeadAskedFor` |

## Reuse (do not duplicate)
- **SLA targets:** `SlaPolicy.deadlineFor(priority, createdAt)`. No 4 / 24 / 72 anywhere else.
- **"Active":** `TicketStatus.ACTIVE` (OPEN, IN_PROGRESS). Don't list statuses by hand.
- **Query:** `TicketRepository.findByStatusInOrderByCreatedAtAsc(TicketStatus.ACTIVE)` already exists.
- **"Now":** the injected `Clock` (`clock.instant()`), never `Instant.now()`.
- **Pattern to mirror:** `TicketService.list()` → `TicketController.list()` (thin controller, service returns DTO records).
- **Test setup to mirror:** `TicketServiceTest` (`@SpringBootTest @ActiveProfiles("test") @Import(TestClockConfig.class) @Transactional`, `@BeforeEach resetClock()`).

## Constraints (from CLAUDE.md)
Constructor injection; entities never leave the service layer; DTOs are records in `ticket/dto/`;
no new frameworks or packages; every change keeps `./mvnw test` green.

## Risks
- **Route clash:** today `GET /api/tickets/overdue` returns **400** because Spring matches it to `GET /{id}`
  and fails to parse "overdue" as a number. The new mapping must be explicit (`@GetMapping("/overdue")`),
  and a test must hit it over HTTP.
- **Shared test clock:** `MutableClock` is a singleton across test classes. Reset it in `@BeforeEach`,
  or time leaks between tests.
- **Rounding:** `hoursOverdue` uses whole hours (`Duration.toHours()`, rounds down). 2h59m → 2.

## Out of scope
Pagination, filtering by priority or assignee, notifications, persisting "overdue" as a status, and changing
any existing endpoint.
