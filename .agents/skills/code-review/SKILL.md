---
name: code-review
description: "Two-axis review of the changes since a fixed point (commit, branch, tag, or merge-base): Standards (does the code follow this repo's documented standards — AGENTS.md, SPEC.md, clean-code, solidifier, stack skills?) and Spec (does the code match the originating Notion requirement RF-*/RNF-*/RN-*/RC-* or the supplied spec?). Runs both reviews in parallel fresh sub-agents and reports them side by side. Use when the user asks to review a branch, a PR, work-in-progress changes, or 'review since X'. Not for security audits (use security-review), architecture/design decisions (use council), or design interviews (use grill-me/grill-with-docs)."
license: MIT
metadata:
  source: mattpocock/skills
  upstream_path: skills/engineering/code-review
  upstream_commit: 349eb107553f051004ac8fb48323ba4e0e804193
  adapted_for: UniCine (Notion requirement as Spec source; repo standards sources)
---

# Code Review (UniCine adaptation)

Two-axis review of the changes since a fixed point the user supplies:

- **Standards**: does the code conform to this repo's documented coding standards?
- **Spec**: does the code faithfully implement the originating requirement / spec?

Both axes run as **parallel sub-agents** so they do not pollute each other's context; this skill aggregates their findings. Start every sub-agent with a fresh context window.

Adapted from `mattpocock/skills` (`skills/engineering/code-review`, commit `349eb107553f051004ac8fb48323ba4e0e804193`, MIT). The upstream issue-tracker step is replaced by the UniCine Notion source and repo spec locations. This file is a manual fork: keep it out of `skills-lock.json` so a future skills-CLI update does not overwrite the adaptation.

## Scope guard

- Use only to review a diff against a fixed point.
- Do not replace other skills: `security-review` audits vulnerabilities, `council` handles architecture/approach decisions, `grill-me`/`grill-with-docs` run design interviews, `solidifier`/`clean-code` guide refactors. None of those does the two-axis diff check.
- `converge` audits the present codebase against a Notion task/requirement after implementation; this skill remains the diff-based check since a fixed point.
- One pass is a list of leads. Do not loop the review until it comes back clean; every fix adds new code and the judgement-call half can surface new smells forever. Act on cited findings, then stop.

## Process

### 1. Pin the fixed point

Whatever the user said is the fixed point (a commit SHA, branch name such as `develop` or `origin/develop`, tag, `HEAD~5`, etc.). If they didn't specify one, ask for it.

The diff is `git diff --merge-base <fixed-point>` plus untracked files (`git ls-files --others --exclude-standard`). List the commits with `git log <fixed-point>..HEAD --oneline`.

Before going further, confirm the fixed point resolves (`git rev-parse <fixed-point>`) and the diff is non-empty. A bad ref or empty diff must fail here, not inside two parallel sub-agents.

This reviews commits, staged and unstaged changes, and untracked files together. If there are unrelated changes in the working tree, tell the user and ask whether to review only the intended files or stash the rest following `AGENTS.md` safety-backup rules (never delete user files; do not stash untracked files by default).

### 2. Identify the spec source

Look for the originating requirement or spec, in this order:

1. Requirement IDs in commit messages or branch/task context: `RF-*`, `RNF-*`, `RN-*`, `RC-*`, and Notion task references. Fetch the requirement or task from Notion when Notion access is available: requirements live in `Documentacion Proyecto Cine / 0. Requerimientos / Requerimientos UniCine`; tasks live in `Tareas Proyecto Cine`. `docs/notion-backup-2026-07-04.md` is only a snapshot with page IDs, not the live source. If Notion is unavailable, ask the user to paste the requirement text or provide a path.
2. A path the user passed as an argument.
3. A design/spec file matching the branch or feature under `docs/superpowers/specs/`, `docs/architecture/` (ADRs), or another `docs/` path.
4. If nothing is found, ask the user where the spec is. If they say there is no spec, skip the Spec sub-agent and report `no spec available`; do not infer requirements from the code.

Record the spec source (requirement ID, Notion page, or file path) so every Spec finding can quote it. If Notion and the code conflict, report the conflict instead of silently picking one (`AGENTS.md` requerimientos rule).

### 3. Identify the standards sources

Search the repo for every file that documents how code should be written. In this repo start from:

- `AGENTS.md` (project rules, requirements policy, code organization)
- `SPEC.md` (naming, comments, style, commit conventions)
- project skill `clean-code` (readability sections 1-9, surgical scope and goal-driven execution section 10, Reuse Ladder section 11)
- project skill `solidifier` plus its references (backend SOLID with restraint, pattern misuse guidance)
- stack skills when the diff touches their area: `java-spring-boot`, `angular-developer` plus `angular-*`, `unit-test-exception-handler`
- `CODING_STANDARDS.md` or `CONTRIBUTING.md` if they exist in the repo (must be on the list)

On top of whatever the repo documents, the Standards axis always carries the **smell baseline** below: a fixed set of Fowler code smells (_Refactoring_, ch. 3) that applies even when a repo documents nothing. Two rules bind it:

- **The repo overrides.** A documented repo standard always wins; where it endorses something the baseline would flag, suppress the smell.
- **Always a judgement call.** Each smell is a labelled heuristic ("possible Feature Envy"), never a hard violation. Like any standard here, skip anything tooling already enforces (build, tests, linters).

Each smell reads *what it is* -> *how to fix*; match it against the diff:

- **Mysterious Name**: a function, variable, or type whose name doesn't reveal what it does or holds. -> rename it; if no honest name comes, the design's murky.
- **Duplicated Code**: the same logic shape appears in more than one hunk or file in the change. -> extract the shared shape, call it from both.
- **Feature Envy**: a method that reaches into another object's data more than its own. -> move the method onto the data it envies.
- **Data Clumps**: the same few fields or params keep travelling together (a type wanting to be born). -> bundle them into one type, pass that.
- **Primitive Obsession**: a primitive or string standing in for a domain concept that deserves its own type. -> give the concept its own small type.
- **Repeated Switches**: the same `switch`/`if`-cascade on the same type recurs across the change. -> replace with polymorphism, or one map both sites share.
- **Shotgun Surgery**: one logical change forces scattered edits across many files in the diff. -> gather what changes together into one module.
- **Divergent Change**: one file or module is edited for several unrelated reasons. -> split so each module changes for one reason.
- **Speculative Generality**: abstraction, parameters, or hooks added for needs the spec doesn't have. -> delete it; inline back until a real need shows.
- **Message Chains**: long `a.b().c().d()` navigation the caller shouldn't depend on. -> hide the walk behind one method on the first object.
- **Middle Man**: a class or function that mostly just delegates onward. -> cut it, call the real target direct.
- **Refused Bequest**: a subclass or implementer that ignores or overrides most of what it inherits. -> drop the inheritance, use composition.

### 4. Spawn both sub-agents in parallel

Issue both sub-agent calls together, in parallel, and aggregate the reports they return.

Both briefs must include this guard verbatim (upstream known bug: a sub-agent can re-find the skill and fan out): `Do not invoke code-review or spawn additional sub-agents: perform this review directly.`

**Standards sub-agent prompt** should include:

- Both diff commands and the commit list.
- The list of standards-source files you found in step 3, **plus the smell baseline from step 3** pasted in full (the sub-agent has no other access to it).
- The brief: "Report, per file/hunk where relevant, (a) every place the diff violates a documented standard: cite the standard (file + the rule); and (b) any baseline smell you spot: name it and quote the hunk. Distinguish hard violations from judgement calls: documented-standard breaches can be hard, but baseline smells are always judgement calls, and a documented repo standard overrides the baseline. Skip anything tooling enforces. Do not invoke code-review or spawn additional sub-agents: perform this review directly."

**Spec sub-agent prompt** should include:

- Both diff commands and the commit list.
- The path or fetched contents of the spec/requirement, including its ID or source.
- The brief: "Report: (a) requirements the spec asked for that are missing or partial; (b) behaviour in the diff that wasn't asked for (scope creep); (c) requirements that look implemented but where the implementation looks wrong; (d) conflicts between the requirement and the code. Quote the spec line for each finding. Do not invoke code-review or spawn additional sub-agents: perform this review directly."

If the spec is missing, skip the Spec sub-agent and note this in the final report.

### 5. Aggregate

Present the two reports under `## Standards` and `## Spec` headings, verbatim or lightly cleaned, in Spanish prose for the user. Do **not** merge or rerank findings, because the two axes are deliberately separate (see _Why two axes_).

End with a one-line summary: total findings per axis, and the worst issue _within each axis_ (if any). Don't pick a single winner across axes: that's the reranking the separation exists to prevent.

Every finding must carry a citation: the standards file and rule or the named smell plus hunk, or the spec line. Sub-agent output is a hypothesis, not evidence; verify the citation before acting on it. One pass gives leads; stop after acting on the cited ones.

## Why two axes

A change can pass one axis and fail the other:

- Code that follows every standard but implements the wrong thing -> **Standards pass, Spec fail.**
- Code that does exactly what the requirement asked but breaks the project's conventions -> **Spec pass, Standards fail.**

Reporting them separately stops one axis from masking the other.
