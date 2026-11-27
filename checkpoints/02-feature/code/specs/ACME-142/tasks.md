# Tasks · ACME-142

Build in order. One task at a time: show the diff, apply, run `./mvnw test`, tick it off.

- [x] **T1 · Response shape.** Add `ticket/dto/OverdueTicketResponse` (record: id, title, priority, status,
      assigneeName, slaDeadline, hoursOverdue) with a static `from(ticket, deadline, hours)`.
      Mirror `TicketResponse`. *Satisfies:* API contract.
- [x] **T2 · Service.** Add `TicketService.findOverdue()`: load `findByStatusInOrderByCreatedAtAsc(TicketStatus.ACTIVE)`,
      keep tickets whose `slaPolicy.deadlineFor(...)` is before `clock.instant()`, sort by deadline ascending,
      map to the DTO with `Duration.between(deadline, now).toHours()`. *Satisfies:* AC1, AC2, AC3, AC4.
- [x] **T3 · Endpoint.** Add `@GetMapping("/overdue")` to `TicketController`, calling only `findOverdue()`.
      Place it above `/{id}`. *Satisfies:* contract, AC5, route-clash risk.
- [x] **T4 · Tests.** New `OverdueTicketsTest`, setup copied from `TicketServiceTest` (incl. `@BeforeEach resetClock()`):
      one test per AC1–AC5 plus one HTTP test for the response fields. *Satisfies:* AC1–AC5.
- [x] **T5 · Verify.** Full suite green (17 tests). Run the app; `GET /api/tickets/overdue` returns the
      3 overdue demo tickets and not the resolved one. *Satisfies:* AC6.
