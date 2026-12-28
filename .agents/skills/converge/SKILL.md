---
name: converge
description: "Read-only post-implementation gap audit of the current codebase against a Notion UniCine task or requirement (RF-*/RNF-*/RN-*/RC-*). Classifies gaps as missing, partial, contradicts, or unrequested, grades severity, cites evidence, and proposes follow-up tasks for Tareas Proyecto Cine. Use after implementing a task, before closing it or opening a PR, or when asked whether the implementation satisfies the requirement. Not a diff review (use code-review), a security audit (use security-review), or an implementation command."
license: MIT
metadata:
  source: github/spec-kit
  upstream_path: docs/reference/agentic-sdd.md (converge flow)
  upstream_version: v1.5.1
  adapted_for: UniCine (Notion requirement/task as source of intent; Spanish report; Notion follow-up tasks)
---

# Converge (UniCine adaptation)

Post-implementation audit that answers one question: **does the current code satisfy the task or requirement's acceptance criteria?** It evaluates the present state of the code, not a diff or git history.

Adapted from GitHub Spec Kit's `/speckit.converge` idea (MIT, v1.5.1). The source of intent is the Notion task/requirement instead of `.specify/` artifacts, and follow-up work goes to **Tareas Proyecto Cine** instead of `tasks.md`.

## Scope guard

- Default mode is **read-only**: do not edit code, tests, configuration, or Notion pages.
- Do not mark tasks completed or change status. Completion evidence belongs to `notion-task-refiner`.
- Use `code-review` for a diff since a fixed point (Standards + Spec axes); use `converge` for "does the codebase as it stands satisfy the spec?".
- Use `security-review` for vulnerability auditing, `council` for architecture decisions, and `bug-fix` for reported defects.
- One report per run. Do not loop autonomously; re-run only after the approved follow-up tasks are implemented.

## Process

### 1. Load the source of intent

Ask for or locate the Notion task URL/ID or requirement ID (`RF-*`, `RNF-*`, `RN-*`, `RC-*`):

- Tasks live in **Documentacion Proyecto Cine / Tareas Proyecto Cine**.
- Requirements live in **Documentacion Proyecto Cine / 0. Requerimientos / Requerimientos UniCine**.

Fetch the page from Notion and extract, with citations:

- the outcome and scope;
- acceptance criteria;
- explicit exclusions and non-goals;
- dependencies/assumptions and verification commands;
- linked requirement IDs.

If both task and requirement exist, the requirement governs required behavior and the task governs the implementation slice. If Notion is unavailable, ask the user to paste the text or provide a file path. **Never infer requirements from the code.**

If there are no acceptance criteria, stop and report that convergence cannot be assessed; refine the task first with `notion-task-refiner`.

### 2. Build the verification checklist

Turn the acceptance criteria, scope boundaries, and contract into a numbered checklist of `MUST` and `SHOULD` items. Include, when the task touches them:

- observable behavior on success and failure paths;
- validation/status codes/contract shape;
- authorization/ownership and sensitive data handling;
- persistence, ordering, pagination, idempotency, or concurrency constraints;
- verification commands and tests.

### 3. Inspect the current implementation

Review the present codebase (not just the latest diff). Use `graphify query`, `graphify path`, or `graphify explain` for cross-module relationships, then confirm in source.

For each checklist item, inspect the relevant code, tests, configuration, and docs. Run the task's focused tests or verification commands when feasible and record the exact command and result. If a command cannot run, mark that item **Unverified** with the reason instead of assuming it passes.

### 4. Classify gaps

Assign every checklist item one state: `satisfied`, `missing`, `partial`, `contradicts`, `unrequested`, or `unverified`.

- **missing**: the required behavior or artifact is absent.
- **partial**: present but incomplete for the criterion (for example only the happy path or one role is covered).
- **contradicts**: the code conflicts with the requirement or an explicit governing constraint.
- **unrequested**: behavior or scope added beyond the task/spec. Only flag work attributable to this implementation; do not flag unrelated legacy code.
- **unverified**: plausible but no evidence or runnable verification.

Grade each gap `Critical`, `High`, `Medium`, or `Low`:

- `Critical`: blocks the outcome, violates authorization/security, or risks data loss.
- `High`: required behavior or contract is missing/broken.
- `Medium`: incomplete error/edge path or test gap affecting required behavior.
- `Low`: clarity, documentation, or minor polish outside the blocking path.

Cite evidence as `path:line` or symbol and quote the requirement/criterion line it maps to.

### 5. Decide and report

- **✅ Convergido**: every `MUST` item is satisfied or has a documented, user-accepted residual; no `Critical`/`High` gaps remain.
- **⚠️ Brechas encontradas**: anything else. Propose follow-up tasks but do not create them yet.

Write the report in Spanish with this structure:

```markdown
## Veredicto
✅ Convergido | ⚠️ Brechas encontradas

## Criterios evaluados
| # | Criterio (fuente) | Estado | Evidencia |
|---|---|---|---|

## Brechas
| Tipo | Severidad | Criterio | Evidencia | Trabajo faltante |
|---|---|---|---|---|

## Tareas propuestas para Notion
- <one bounded outcome per gap, or "ninguna">

## Verificación ejecutada
- `<command>` → <result>

## Límites
- <unverified items, conflicts, or accepted residuals>
```

Keep the checklist table even when converged; it is the evidence. Never pick a different source of truth when code and Notion conflict: report the conflict.

### 6. Optional follow-up tasks

Only after explicit user approval, create the proposed follow-up tasks in Notion using `notion-task-refiner` in `apply` mode (fetch the schema, batch small, verify created pages, link them in the report). No deletions, no changes to completed pages, no task marked complete from this skill.

## Typical loop

`implement → converge → (approved follow-up tasks) → implement → converge`

Each pass should reduce the open gaps. If a gap is disputed or out of scope, record it as a conflict/assumption for the user instead of expanding scope silently.
