# CLAUDE.md: Acme support-desk

## What this is
Customer-support ticketing API for Acme (tickets, agents, SLA deadlines). Customer-owned code:
follow its existing patterns; don't introduce new frameworks or restructure packages.
The map of the codebase is in docs/ONBOARDING.md. Java→Python translations are in docs/ROSETTA.md. Specs for tickets live in specs/<ticket>/.

## Stack
- Java 21, Spring Boot 4 (Web MVC, Data JPA, Validation), H2 in-memory DB
- Maven via the wrapper. Never assume a global `mvn` is installed.
- Tests: JUnit 5, AssertJ, Spring MockMvc

## Commands
- Test:  `./mvnw test`   (Windows: `.\mvnw.cmd test`)
- Run:   `./mvnw spring-boot:run`  → http://localhost:8080/api/tickets
- One test class: `./mvnw test -Dtest=TicketServiceTest`

## Layout
`com.acme.supportdesk.<feature>/`: one package per feature (`ticket`, `agent`, `sla`), cross-cutting code in `common`.
Request path: `*Controller` → `*Service` → `*Repository` (Spring Data interface; no impl file).

## Conventions (inferred from the code, so keep them)
- **Constructor injection** with `private final` fields. No `@Autowired` on fields in main code.
- **Controllers are thin**: they call one service method and return its result.
- **Services return DTOs** (`record` types in `<feature>/dto/`). Entities never leave the service layer.
- **Time:** never call `Instant.now()` / `LocalDateTime.now()`. Inject `java.time.Clock`.
  In tests, use `@Import(TestClockConfig.class)` and `MutableClock` to pin or `advance()` time.
- **SLA rules live only in `SlaPolicy`.** Don't hard-code hours anywhere else.
- **"Active" ticket** = `TicketStatus.ACTIVE` (OPEN, IN_PROGRESS). Use it rather than listing statuses.
- **Errors:** throw `NotFoundException` (404) or `BusinessRuleException` (409). `ApiExceptionHandler` maps them.
- **Tests:** `@SpringBootTest @ActiveProfiles("test") @Import(TestClockConfig.class) @Transactional`.
  Service behaviour goes in `TicketServiceTest`, HTTP behaviour in `TicketControllerTest` (MockMvc).

## Guardrails for you, the agent
- Explain unfamiliar Java/Spring constructs in Python/FastAPI terms when I ask.
- Show me a plan before changes that touch more than one file, and the diff before applying.
- Find the closest existing example and mirror it before writing anything new.
- For any ticket, write `specs/<ticket>/spec.md` and `tasks.md` first and get my approval before any code.
  Then build one task at a time and verify every acceptance criterion against the spec.
- Run `./mvnw test` after every change; all tests must stay green.
