# acme-support-desk

The practice repo for **Part B** of *AI-Assisted Coding with Claude Code* (FDE program, Week 1):
**landing in an existing codebase.**

## The scenario

You've just been forward-deployed to **Acme**. Their support team runs a ticketing backend written in
**Java 21 + Spring Boot**. You may never have written Java. It has about 25 source files, a three-line
README and nobody free to walk you through it. The support lead has filed ticket **ACME-142**: *show which
tickets have breached their SLA*. It's due today.

You are not here to learn Java. You are here to practise a process that works in **any** language, with
Claude Code doing the heavy reading:

**Orient → Translate → Map → Codify → Spec → Build → Verify**

Think of it like driving abroad: if you can drive, you can drive a rental in another country. The wheel
may be on the other side, but the rules of the road are the same.

Part A of the session (building your own app from scratch, in Python) lives in the **fde-interview-coach** repo.

## What the service does

A REST API for Acme's support desk. Customer problems become **tickets** with a **priority** (P1–P3). Tickets
move through a lifecycle (OPEN → IN_PROGRESS → RESOLVED → CLOSED), can be assigned to support **agents**,
and each one has an **SLA deadline** set by its priority (P1 = 4 h, P2 = 24 h, P3 = 72 h). Data lives in an
in-memory H2 database that is filled with demo tickets every time the app starts.

| Endpoint | What it does |
|---|---|
| `GET /api/tickets[?status=OPEN]` | List tickets |
| `GET /api/tickets/{id}` | One ticket (404 if missing) |
| `POST /api/tickets` | Create a ticket (400 with field errors if invalid) |
| `PATCH /api/tickets/{id}/status` | Move it through the lifecycle (409 on an illegal move) |
| `PUT /api/tickets/{id}/assignee` | Assign an agent (409 if the agent is inactive) |
| `GET /api/agents`, `GET /api/agents/{id}` | Support agents |
| `GET /api/tickets/overdue` | **Doesn't exist yet. That's ticket ACME-142, your job in M8.** Today it returns 400 |

## Prerequisites (do these before class: about 10 minutes)

1. **JDK 21** ([Temurin](https://adoptium.net)). Check with `java -version`. No Maven install is needed:
   the repo's Maven wrapper (`mvnw`) downloads it.
2. **Claude Code**: `claude --version`.
3. **Warm the Maven cache once.** The first build downloads about 100 MB, too slow to do live in class:
   ```bash
   cd checkpoints/00-start/code
   ./mvnw test           # Windows: .\mvnw.cmd test
   ```
   You should see `Tests run: 11, Failures: 0` and `BUILD SUCCESS`.
4. Optional: the VS Code extension **Markdown Preview Mermaid Support**, to see the diagrams you'll generate.

## Quick start (in class)

From the root of this repo, make your working copy:

```bash
cp -r checkpoints/00-start/code my-acme                       # macOS/Linux
Copy-Item -Recurse checkpoints\00-start\code my-acme          # Windows (PowerShell)
```

Then **open `my-acme/` as its own folder in VS Code** and start a fresh Claude Code session there. Claude
should see only the client's code, nothing else. `my-acme/` is gitignored.

Give it its own git history so you can see and undo changes:
```bash
cd my-acme
git init
git add -A
git commit -m "Client code as received"
```

## What to do

**[TASKS.md](TASKS.md)** has every task in order: the goal, the prompt to give Claude Code, what you should
see, how to check it yourself, and the checkpoint with the answer.

| Module | Task | Checkpoint (the answer) | Tests |
|---|---|---|---|
| **M6 · Orient & Translate** | Understand what it is and how to run it; build a Java → Python Rosetta stone | starts from `00-start` | 11 |
| **M7 · Map & Codify** | Subagents map each package into `docs/ONBOARDING.md` with diagrams; `CLAUDE.md` captures the conventions | `01-mapped` | 11 |
| **M8 · Spec → Feature** | Turn ACME-142 into `specs/ACME-142/spec.md` + `tasks.md`, build it task by task, verify every criterion | `02-feature` | 17 |

After class, the Week 1 assignment is in its own repo, **[quickbasket-assignment](https://github.com/uday-ik/quickbasket-assignment)**: a different
client codebase (also Java + Spring Boot) that you understand with the same habits, then answer questions about.

## What a good solution gets right

ACME-142 has three traps. A solution that falls into one can still look fine, so check for all three:

1. **Reuse the rule, don't reinvent it.** SLA hours already live in `SlaPolicy`. Hard-coding 4 / 24 / 72
   again breaks acceptance criterion 3. (Think of it like using the shop's own price list instead of writing
   your own copy that drifts out of date.)
2. **"Open" means two statuses.** Active = `TicketStatus.ACTIVE` (OPEN or IN_PROGRESS). The 50-hour-old
   RESOLVED ticket ("Invoices PDF has wrong VAT number") must never appear.
3. **Never grab the system time.** "Now" comes from the injected `Clock`. `Instant.now()` makes the feature
   impossible to test.

Plus one surprise: `GET /api/tickets/overdue` currently returns **400**, because Spring reads "overdue" as
the `{id}` of `GET /api/tickets/{id}`. The new endpoint must be mapped explicitly.

## Check your solution against the answer key

```bash
# from my-acme/
./mvnw test                     # after M8: about 17 tests (answer key: 17), Failures: 0   (Windows: .\mvnw.cmd test)
./mvnw spring-boot:run          # then open http://localhost:8080/api/tickets/overdue
```
The demo data gives exactly **three** overdue tickets, most overdue first: id 5 "How do I rotate my API key?"
(P3, ~8 h over), id 3 "CSV export missing the last row" (P2, ~6 h), id 1 "Checkout page returns 500 for EU
customers" (P1, ~2 h). See exactly how your work differs from the reference:
```bash
diff -r my-acme/src checkpoints/02-feature/code/src
diff my-acme/specs/ACME-142/spec.md checkpoints/02-feature/code/specs/ACME-142/spec.md
```
Your spec will be worded differently. Compare the **substance**: the same criteria, the same reuse, the
same risks.

## Fell behind?

Copy a checkpoint over your working copy and carry on:
```bash
cp -r checkpoints/01-mapped/code/. my-acme/                         # macOS/Linux
Copy-Item -Recurse -Force checkpoints\01-mapped\code\* my-acme\      # Windows (PowerShell)
```
See [checkpoints/README.md](checkpoints/README.md) for what each checkpoint contains.

## Troubleshooting

| Problem | Fix |
|---|---|
| `java` not recognised, or the wrong version | Install JDK 21 and open a new terminal; check `JAVA_HOME` points at it |
| `mvnw test` sits downloading for minutes | First run only (~100 MB). Do the warm-up before class |
| `./mvnw: Permission denied` (macOS/Linux) | `chmod +x mvnw` |
| Port 8080 in use | `./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081` |
| Tests pass on their own but fail together | The shared test clock (`MutableClock`) isn't reset. Mirror the `@BeforeEach resetClock()` in the existing tests |
| Mermaid diagrams show as code | Install the Mermaid preview extension, or paste the block into https://mermaid.live |
