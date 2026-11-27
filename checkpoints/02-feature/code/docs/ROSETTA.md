# Rosetta stone: this Java/Spring codebase in Python/FastAPI terms

Written for an engineer who knows Python + FastAPI and is new to Java + Spring Boot.
Every row points at a real file in this repo.

## The language

| Java (in this repo) | What it means | Python equivalent |
|---|---|---|
| `package com.acme.supportdesk.ticket;` | The folder path *is* the module name | `from supportdesk.ticket import ...` |
| `public record TicketResponse(Long id, ...)` (`ticket/dto/TicketResponse.java`) | Immutable data class; getters are `id()` not `getId()` | `@dataclass(frozen=True)` / Pydantic `BaseModel` |
| `public enum TicketStatus { OPEN, ... }` with methods | Enums can carry methods and fields | `class TicketStatus(Enum)` with methods |
| `private final TicketRepository tickets;` | Field set once in the constructor, never reassigned | `self.tickets` that you promise not to rebind |
| `Long`, `Instant`, `List<Ticket>` | Static types, checked at compile time; `<T>` = generics | type hints, but enforced *before* running |
| `Optional<Ticket>` + `.orElseThrow(...)` | "Maybe a value": no nulls returned from `findById` | `ticket or raise NotFound(...)` |
| `stream().map(this::toResponse).toList()` | Lazy pipeline over a collection | `[to_response(t) for t in tickets]` |
| `switch (priority) { case P1 -> ... }` (`sla/SlaPolicy.java`) | Exhaustive switch expression. Adding a new enum value breaks compilation until handled | `match priority:` |
| `"""text block"""` (`TicketControllerTest.java`) | Multi-line string | `"""..."""` |

## The framework (Spring Boot)

| Spring (in this repo) | What it does | FastAPI equivalent |
|---|---|---|
| `@SpringBootApplication` + `main()` (`SupportDeskApplication.java`) | Entry point: scans `com.acme.supportdesk.**` and wires everything | `app = FastAPI()` + `uvicorn main:app` |
| `@RestController @RequestMapping("/api/tickets")` | A class of HTTP handlers under one prefix | `router = APIRouter(prefix="/api/tickets")` |
| `@GetMapping("/{id}")` + `@PathVariable Long id` | Route + path parameter, converted to `Long` | `@router.get("/{id}") def get(id: int)` |
| `@RequestParam(required = false) TicketStatus status` | Optional query param, parsed into the enum | `status: TicketStatus \| None = None` |
| `@Valid @RequestBody CreateTicketRequest` + `@NotBlank`, `@Email` | Parse JSON body and validate it before the method runs (400 on failure) | Pydantic model parameter + `Field(...)` constraints |
| `@Service`, `@Component`, `@Configuration` | "Spring, create one instance of this and manage it" (a *bean*) | a module-level singleton |
| Constructor parameters (e.g. `TicketService(TicketRepository, ..., Clock)`) | **Dependency injection**: Spring passes the beans in automatically | `Depends(get_repo)` |
| `@Bean Clock clock()` (`common/ClockConfig.java`) | A factory that registers a bean everybody can inject | a dependency provider function |
| `@RestControllerAdvice` + `@ExceptionHandler` (`common/ApiExceptionHandler.java`) | Global exception → HTTP response mapping | `@app.exception_handler(NotFound)` |
| `@Transactional` | Wraps the method in a DB transaction; commits or rolls back | `with session.begin():` |
| `@Profile("!test")` (`common/DemoDataLoader.java`) | Only create this bean when the *test* profile is NOT active | `if os.environ["ENV"] != "test":` |
| `application.properties` | Configuration | `.env` / `settings.py` |

## The database layer (JPA / Spring Data)

| Spring Data (in this repo) | What it does | Python equivalent |
|---|---|---|
| `@Entity class Ticket` with `@Id`, `@Column` | Maps the class to a table; Hibernate creates the table at startup | SQLAlchemy model |
| `@ManyToOne Agent assignee` | Foreign key to the AGENT table, loaded as an object | `relationship("Agent")` |
| `interface TicketRepository extends JpaRepository<Ticket, Long>` | **There is no implementation file.** Spring generates it at startup | a generated DAO / `session.query(Ticket)` |
| `findByStatusInOrderByCreatedAtAsc(statuses)` | The query is **derived from the method name** → `WHERE status IN (...) ORDER BY created_at` | `query.filter(Ticket.status.in_(s)).order_by(...)` |
| H2 in-memory DB | A real SQL DB that lives in RAM; wiped on restart | SQLite `:memory:` |

## Build & test

| Java | Python |
|---|---|
| `pom.xml` (dependencies + build) | `pyproject.toml` / `requirements.txt` |
| `./mvnw` (Maven wrapper: downloads Maven itself) | `pip` + a pinned tool version |
| `src/main/java` vs `src/test/java` | `app/` vs `tests/` |
| JUnit 5 `@Test` + AssertJ `assertThat(x).isEqualTo(y)` | pytest + `assert x == y` |
| `@SpringBootTest` | `TestClient(app)` with the whole app wired up |
| `MockMvc` (`TicketControllerTest.java`) | `TestClient(app).get("/api/...")` |
| `@Import(TestClockConfig.class)` + `@Primary` bean | `app.dependency_overrides[get_clock] = fake_clock` |
| `@Transactional` on a test class | each test rolled back → clean DB per test |
