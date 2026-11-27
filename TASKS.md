# Tasks · Part B · Land in an existing codebase

Every task in this repo, in order. For each one: the goal, a plain-language way to think about it, the
prompt to give Claude Code, what you should see, how to check it yourself, and the checkpoint that holds
the answer.

- Work in **`my-acme/`** (see [Local setup](README.md#local-setup-step-by-step)), opened as its **own** folder in
  VS Code, with a fresh Claude Code session started there.
- Prompts are written to be pasted as they are. Claude's wording will differ from run to run; the checks
  tell you whether you got there.
- Commands are shown as `./mvnw …`. On Windows use `.\mvnw.cmd …`.
- **Stuck?** Copy the checkpoint over `my-acme/` (see [README](README.md#fell-behind)) and carry on.

**The idea behind all of it:** every codebase has the same six things, whatever the language. Think of a
restaurant:

| In a restaurant | In a codebase | Here, in Acme |
|---|---|---|
| The front door | **Entry point** | `SupportDeskApplication.main()` |
| An order's path from table to kitchen and back | **Request path** | Controller → Service → Repository → database |
| The menu and the ingredients | **Data model** | `Ticket`, `Agent`, `Priority`, `TicketStatus` |
| The recipes | **Business rules** | `SlaPolicy`, the status lifecycle, "no inactive agents" |
| The chef tasting before a plate goes out | **Tests** | JUnit + MockMvc, with a controllable clock |
| The house style of plating | **Conventions** | Thin controllers, DTO records, the injected `Clock` |

Find those six and you can work in a language you've never written.

---

## M6 · Orient & Translate (20 min): understand before you touch

### 6.1 Orient (in Plan Mode)
**Goal:** know what the app is and how to run it, with no risk of changing anything.
**Think of it like** your first day at a new office: find the entrance, the kitchen and who to ask before you
rearrange the desks.

Press **Shift+Tab twice** for Plan Mode (Claude can read, not edit). Then:
```
I've just been handed this repository and I don't know Java or Spring. Before we change
anything: what does this application do, in plain English? How do I build it, run it and
run its tests? Where is the entry point? Keep it to one screen.
```
**Then run the tests yourself:** `./mvnw test` → `Tests run: 11, Failures: 0`, `BUILD SUCCESS`.
A green baseline before you touch anything means any red later is yours.

### 6.2 The language-agnostic view
```
Explain this codebase in terms of the six things every codebase has: entry point, request
path, data model, business rules, tests, and conventions. For each one, name the files and
explain it in language-neutral terms, as if I only knew Python.
```
**You should see:** the six things, roughly as in the restaurant table above, each pointing at real files.

### 6.3 Translate
**Goal:** a cheat sheet that maps every Java/Spring construct in this repo onto something you know.
**Think of it like** a phrasebook for a country you're visiting: you don't need the whole language, just the
phrases you'll actually meet.
```
I know Python and FastAPI well. Build me a Rosetta stone for THIS repo: a table of every Java
and Spring construct it actually uses (annotations, records, Optional, streams, dependency
injection, Spring Data repositories, the test setup), each with a one-line meaning, its
closest Python/FastAPI equivalent, and a file in this repo where it appears. Save it as
docs/ROSETTA.md.
```
(Leave Plan Mode, or approve the plan, so Claude can write the file.) Then:
```
TicketRepository is an interface with no implementation anywhere. Where does the code that
runs findByStatusInOrderByCreatedAtAsc actually come from?
```
**You should see:** Spring Data **generates** the implementation at startup from the method name:
`findByStatusIn…OrderByCreatedAtAsc` becomes `WHERE status IN (…) ORDER BY created_at`.

**Check it yourself:** `docs/ROSETTA.md` exists and every row names a real file. You can say, in one sentence,
what the app does and where a request comes in.

**Answer:** `checkpoints/01-mapped/code/docs/ROSETTA.md`

---

## M7 · Map & Codify (20 min): draw the map, then write the rules

### 7.1 Map the codebase with subagents
**Goal:** a one-page map of the whole system, with diagrams.
**Think of it like** four colleagues each reading one chapter and briefing you; then you draw the plot together.
```
Use subagents in parallel, one per package under src/main/java/com/acme/supportdesk (ticket,
agent, sla, common), to summarise each package: its classes, what each is responsible for,
and what it depends on. Then combine their findings into docs/ONBOARDING.md with: a
one-paragraph summary of the app; a components table; a Mermaid flowchart of how the
controllers, services, repositories, SlaPolicy, Clock and the database connect; and a
Mermaid state diagram of the ticket lifecycle.
```

### 7.2 Trace one request end to end
```
Now trace one request end to end: POST /api/tickets. List every class and method it passes
through, in order, including validation and error handling, and add it to docs/ONBOARDING.md
as a Mermaid sequence diagram. Show only this codebase's own classes, not framework internals.
```
Open the preview (**Ctrl+Shift+V** in VS Code) to see the diagrams drawn.

### 7.3 Verify one arrow
**Think of it like** a map from a stranger: check one street sign before you trust the rest.
```
Show me the exact line that makes TicketService → SlaPolicy true.
```
**You should see:** a line in `TicketService` that calls `slaPolicy.deadlineFor(...)`. If Claude can't point at
a real line, the arrow is wrong: ask it to fix the diagram.

### 7.4 Codify the client's conventions
**Goal:** Claude follows *their* style from now on, not its own.
**Think of it like** learning the local customs before you visit someone's home.

Type `/init` (Claude drafts a `CLAUDE.md` by scanning the repo), then:
```
Review that CLAUDE.md against what we learned. Make sure the Conventions section captures the
patterns this codebase actually uses: constructor injection, thin controllers, services
returning DTO records, the injected Clock (never Instant.now()), SLA rules only in SlaPolicy,
TicketStatus.ACTIVE, how exceptions map to HTTP codes, and how the tests are set up. Add two
guardrails: always find and mirror the closest existing example before writing new code, and
for any ticket, write specs/<ticket>/spec.md and tasks.md and get my approval before any code. Keep the whole file under 80 lines.
```

**Check it yourself:** `docs/ONBOARDING.md` has three diagrams (architecture flowchart, POST sequence, ticket
lifecycle) that render in the preview; `CLAUDE.md` lists the conventions and both guardrails; `./mvnw test`
still shows 11 passing (no Java changed).

**Answer:** `checkpoints/01-mapped/code` (`docs/ONBOARDING.md`, `docs/ROSETTA.md`, `CLAUDE.md`)

---

## M8 · Spec → Feature (30 min): turn the ticket into Claude's language, then build

Read `tickets/ACME-142.md` first. A ticket is written for people; a **spec** is written so an agent can build
it without guessing.
**Think of it like** "make me a birthday cake" versus the bakery's order form: size, flavour, message, pickup
time, allergies. The baker builds from the form, and you check the cake against it at pickup.

### 8.1 Write the spec (no code yet)
```
Read tickets/ACME-142.md. Don't write any code yet. Turn the ticket into a spec you could
build from without asking me anything. Write specs/ACME-142/spec.md with: the goal in one
line; the API contract (path, response fields, ordering, empty case); each acceptance
criterion rewritten as a testable Given/When/Then; the existing code you will REUSE and must
not duplicate; the constraints from CLAUDE.md that apply; risks; and what is out of scope.
Then write specs/ACME-142/tasks.md: small ordered tasks, each naming the files it touches and
the criterion it satisfies. Keep spec.md short enough to review in two minutes.
```
**You should see:** two new files, `specs/ACME-142/spec.md` and `specs/ACME-142/tasks.md`, and **no change
under `src/`** (`git status` confirms it).

### 8.2 Review the spec against the three traps
Read the spec's Reuse and Risks sections. It should say all of these. If one is missing, tell Claude in
plain English and have it **fix the spec, not the code**:
1. Deadlines come from `SlaPolicy.deadlineFor(priority, createdAt)`, with no hard-coded 4 / 24 / 72.
2. Only `TicketStatus.ACTIVE` tickets count, so the 50-hour-old RESOLVED ticket never appears.
3. "Now" is the injected `Clock` (`clock.instant()`), never `Instant.now()`.
4. Bonus risk: today `/api/tickets/overdue` returns **400** because it matches `/{id}`.

### 8.3 Build it, task by task
**Think of it like** reading a contract before you sign: see each diff before it lands.
```
Implement task 1 from specs/ACME-142/tasks.md only. Mirror the closest existing pattern and
show me the diff before applying.
```
```
Good. Do the remaining tasks one at a time. Put the tests in a new OverdueTicketsTest that
copies the setup of TicketServiceTest exactly, one test per acceptance criterion. After each
task, run the tests and tick the task off in tasks.md.
```

### 8.4 Verify against the spec
```
Verify the implementation against specs/ACME-142/spec.md. For every acceptance criterion,
name the test that proves it and show its result. Then run the full test suite and tell me
anything in the spec that is not yet covered.
```

**Check it yourself:**
- `./mvnw test` → `Tests run: 17, Failures: 0` in the answer key (11 existing + 6 new). Yours may have one or
  two more; what matters is at least one test per acceptance criterion and **all green**.
- `./mvnw spring-boot:run`, then open http://localhost:8080/api/tickets/overdue. You get **three** tickets, most
  overdue first:

  | id | title | priority | about |
  |---|---|---|---|
  | 5 | How do I rotate my API key? | P3 | 8 h overdue |
  | 3 | CSV export missing the last row | P2 | 6 h overdue |
  | 1 | Checkout page returns 500 for EU customers | P1 | 2 h overdue |

  The RESOLVED "Invoices PDF has wrong VAT number" (50 h old) and the CLOSED gateway outage are **not** there.
- `grep -rn "Instant.now()" src/main` finds only the warning comment in `common/ClockConfig.java`, and no
  4 / 24 / 72 appears outside `SlaPolicy`.

### 8.5 Prove you understand it, then commit
```
Quiz me. Ask me five questions about the change we just made: why it reuses SlaPolicy, why it
uses Clock, what happens to a RESOLVED ticket, how the test controls time, and how a request
reaches findOverdue. Ask one at a time and wait for my answer before telling me if I'm right.
```
```
Draft a commit message for ACME-142 that summarises the change against the spec.
```

**Answer:** `checkpoints/02-feature/code`: `specs/ACME-142/` (compare the substance, not the wording),
`ticket/dto/OverdueTicketResponse.java`, `TicketService.findOverdue()`, the `/overdue` mapping in
`TicketController`, and `OverdueTicketsTest`.

**If tests pass alone but fail together:** the test clock (`MutableClock`) is shared between test classes.
Every test class resets it in `@BeforeEach resetClock()`; your new test class must do the same.

---

## After class

There is no homework in this repo. The Week 1 assignment lives in its own repo,
**[quickbasket-assignment](https://github.com/uday-ik/quickbasket-assignment)**: QuickBasket, a grocery-delivery company's order service. You use M6 and
M7's habits (orient, translate, map, check one arrow) to understand it, then answer questions and six customer
case files. You don't change any code.
