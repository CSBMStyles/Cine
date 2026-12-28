---
name: bug-fix
description: "Structured bug-fix workflow for UniCine: assess the symptom and root cause with evidence, make a surgical fix with a regression test, verify the original symptom, and finish with an explicit verdict verified | partial | failed. Use when asked to fix a reported defect, regression, or unexpected behavior. Not for feature work, refactors, or security audits (use security-review)."
license: MIT
metadata:
  source: github/spec-kit
  upstream_path: docs/reference/agentic-bugfix.md (bug-fixing extension)
  upstream_version: v1.5.1
  adapted_for: UniCine (AGENTS/SPEC rules, graphify, Notion evidence, Spanish report)
---

# Bug Fix (UniCine adaptation)

Adapted from GitHub Spec Kit's bug-fixing extension (MIT, v1.5.1): **assess → fix → test**, with a recorded verdict. Keep the artifacts in the conversation and codebase instead of `.specify/bugs/`; if a durable record is needed, use the Notion task/bitácora entry.

## Scope guard

- One bug per run. If you find independent defects, report them and split follow-up tasks instead of mixing them into one fix.
- Do not mix refactors, features, or broad cleanup into the fix; note opportunities as follow-up.
- Do not claim a fix without evidence. `failed` and `partial` are valid, honest outcomes.
- If the bug is a security vulnerability, also follow `security-review`; do not publish exploit details in public channels.
- Before editing any repository file, follow the safety-backup rule in `AGENTS.md`.

## Phase 1: Assess (before editing)

1. Restate the symptom precisely: expected behavior vs actual behavior, reproduction steps, environment/profile, commit or branch, and impact.
2. Try to reproduce it, or identify the smallest failing test/scenario that captures it.
3. Locate the root cause using the code, tests, logs, and `graphify query`/`path`/`explain` when cross-module relationships matter. Name the cause with evidence (`path:line` or symbol).
4. If the root cause is not confirmed, list the top hypotheses, the evidence for/against each, and the cheapest check to confirm them. Do not patch by guesswork; ask for missing reproduction details if needed.
5. State the scope: files/boundaries to touch, non-goals, regression test to add, and the verification command(s). Check whether a requirement ID or Notion task defines the expected behavior; if the code and requirement conflict, report the conflict instead of silently choosing.

Report the diagnosis briefly to the user in Spanish before changing code when the bug is non-trivial or the scope is uncertain.

## Phase 2: Fix

- Make the smallest change that addresses the root cause, following `AGENTS.md`, `SPEC.md`, and `clean-code`.
- Add or update an automated regression test that captures the reported symptom. When feasible, verify it fails without the fix and passes with it.
- Cover the relevant boundary or error path, not only the nominal case.
- Update documentation only if the fix changes a public contract or documented behavior.

## Phase 3: Verify

- Run the focused test(s) first, then the relevant broader test suite or build command.
- Re-run the original reproduction and record the exact command and outcome.
- If Java/TypeScript code changed, run `graphify update .` per `AGENTS.md`.
- Check for regressions in adjacent behavior and for leaked secrets/unsafe input handling when relevant.

Assign the final verdict:

- `verified`: the original symptom no longer reproduces, the regression test passes, and the relevant suite passes.
- `partial`: the symptom is reduced or only part of the reported scenario is fixed; state explicitly what remains unresolved and why.
- `failed`: the symptom persists, a regression was introduced, or verification could not be completed.

## Phase 4: Report

Respond in Spanish with:

```markdown
## Diagnóstico
- Síntoma: ...
- Causa raíz: `path:line` ...
- Alcance: ...

## Cambio
- `path:line` — <what changed>
- Test de regresión: `path` ...

## Verificación
- `<command>` → <result>
- Reproducción original: <before/after>

## Veredicto
`verified | partial | failed`

## Riesgos y seguimiento
- ...
```

When the fix belongs to a Notion task or Bitácora entry and the user authorizes syncing, append the evidence using `notion-task-refiner` rules. Never mark a task completed without code, test, and commit evidence; commits and push remain manual.
