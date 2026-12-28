## graphify

This project has a graphify knowledge graph at graphify-out/.

Rules:
- Before answering architecture or codebase questions, read graphify-out/GRAPH_REPORT.md for god nodes and community structure
- If graphify-out/wiki/index.md exists, navigate it instead of reading raw files
- For cross-module "how does X relate to Y" questions, prefer `graphify query "<question>"`, `graphify path "<A>" "<B>"`, or `graphify explain "<concept>"` over grep — these traverse the graph's EXTRACTED + INFERRED edges instead of scanning files
- After modifying code files in this session, run `graphify update .` to keep the graph current (AST-only, no API cost)

## safety-backup

Before modifying any files in this repository, always create a safety backup of the current working tree:

- Inspect the repository state with `git status --short` and `git diff --stat`
- If there are uncommitted changes (staged, unstaged, or untracked), stash them with:
  `git stash push -m "pre-opencode-backup: <timestamp>"`
  - **WARNING:** Do NOT use `--include-untracked` by default, as it stashes untracked files (like image folders, data directories) and removes them from the working tree. Only use `--include-untracked` if the user explicitly requests it or if the untracked files are safe to stash.
  - **ALWAYS** update the agent's todo (using `todowrite` tool) when working on image-related tasks, either during or after completing the work. Ensure image upload progress and folder status are documented in the task tracking.
- If a stash from an earlier backup in this session already exists, create a new one instead of overwriting
- Verify the working tree is clean before proceeding with any modifications
- **NEVER** delete or remove user files without explicit permission. Do not assume a file is "temporary" or "disposable" just because it was created during a test or session. Always ask the user before deleting any file they own.
- After completing the requested changes, summarize what was modified and remind the user how to revert:
  - `git stash list` to view backups
  - `git stash pop` to restore the previous state
  - `git checkout stash@{0} -- <file>` to restore a specific file

## git-commits

All commit messages must be written in English, following the convention defined in `SPEC.md` section 7.

- Format: `<type>(<optional scope>): <imperative description>`
- Allowed types: `feat`, `fix`, `test`, `refactor`, `chore`, `docs`, `style`, `perf`, `build`, `ci`
- Do not mix Spanish and English in commit messages.
- Commits must be made manually by the user (`/auto-commits` disabled).
- The assistant can suggest the right moment and a concrete commit message, but must not run `git commit`, `git push`, or any other git mutation without explicit user approval.

Example:
```
feat(coupon): add CuponServicio with extended queries and tests
```

## requerimientos

La fuente canónica de requerimientos vive en Notion: `Documentacion Proyecto Cine / 0. Requerimientos / Requerimientos UniCine`.

- Antes de revisar, planear o modificar comportamiento, identifica los IDs `RF-*`, `RNF-*`, `RN-*` o `RC-*` afectados.
- Si el comportamiento no tiene requerimiento, crea una propuesta en estado `Propuesto` antes de implementar.
- Un requerimiento `Must` debe estar `Aprobado` para iniciar y `Verificado` para cerrar; los `Should` y `Could` son advisory.
- Todo cambio de comportamiento actualiza la evidencia (endpoint, test, ruta) y el estado del requerimiento.
- No dupliques reglas de negocio en tareas, README o comentarios: enlaza el ID.
- Si Notion y el código entran en conflicto, repórtalo; no elijas en silencio.

## skills-configuration

This project uses a hybrid skill setup: global skills for universal tooling and project-local skills for stack-specific tasks.

### Global Skills (in `~/.agents/skills/`)

Available across all projects:

- `find-skills` — Discover and install new skills
- `documentation-writer` — Technical documentation authoring
- `docker-expert` — Containerization and deployment
- `git-workflow` — Branching strategies and collaborative patterns
- `security-review` — Vulnerability auditing and OWASP checks
- `grill-me` — Stress-test plans and designs via questioning
- `napkin` — Visual whiteboard collaboration
- `council` — Read-only multi-perspective review for architecture, risk, and rollout decisions
- `context7-mcp` — Current documentation for libraries, frameworks, SDKs, and APIs
- `skill-inspector` — Security review of agent skills with NVIDIA SkillSpector before installation (APPROVE/CAUTION/REJECT)
- `humanizer` — Remove AI-writing patterns from prose without changing its meaning
- `watch` — Watch videos from local files or URLs (yt-dlp/ffmpeg frames + captions transcript, local engine, no uploads by default)
- `archify` — Validated interactive diagrams/explainers as standalone HTML (installed global with CAUTION verdict after SkillSpector scan; set `ARCHIFY_UPDATE_CHECK_DISABLED=1` to disable its update-check network call)

### Project-Local Skills (in `.agents/skills/`)

Available only when working in this repository. Resolved by OpenCode from the project `.agents/skills/` directory.

**Java / Spring Boot:**
- `java-spring-boot` — Spring Boot REST APIs, Security, Data, Actuator

**Angular Stack:**
- `angular-component`, `angular-developer`, `angular-di`, `angular-directives`, `angular-forms`, `angular-http`, `angular-routing`, `angular-signals`, `angular-testing`, `angular-tooling`

**HyperFrames Stack:**
- `hyperframes`, `hyperframes-cli`, `hyperframes-registry`, `remotion-to-hyperframes`, `website-to-hyperframes`

**Frontend & Animation:**
- `animejs`, `css-animations`, `frontend-design`, `gsap`, `lottie`, `tailwind`, `three`, `waapi`
- `notion-task-refiner` — Audit, split, estimate, and synchronize UniCine engineering tasks in Notion
- `impeccable` — Refine existing UIs (critique, audit, polish, animate, harden); create-from-scratch stays in `frontend-design`
- `ui-ux-pro-max` — Searchable design data: styles, palettes, font pairings, UX guidelines, charts (includes `angular.csv` stack data)

**Code Review:**
- `code-review` — Two-axis diff review since a fixed point: Standards (repo standards + smell baseline) and Spec (Notion `RF-*`/`RNF-*`/`RN-*`/`RC-*` requirement or linked spec) via parallel fresh sub-agents. Adapted from `mattpocock/skills` (MIT).

**Communication:**
- `i-have-adhd` — Explain actionably in Spanish on every turn (see `## communication`). Adapted from `ayghri/i-have-adhd` (MIT).

### Supporting Skills (in `.agents/skills/`)

- `clean-code` — Apply readable names, small responsibilities, explicit error handling, and testable design to code-facing tasks; includes surgical scope and goal-driven execution (Karpathy guidelines) and the subordinate Ponytail reuse ladder (clean-code section 11)
- `converge` — Read-only post-implementation gap audit of current code against a Notion task/requirement acceptance criteria; classifies gaps (`missing`, `partial`, `contradicts`, `unrequested`) and proposes follow-up tasks for Tareas Proyecto Cine. Adapted from GitHub Spec Kit's converge flow (MIT).
- `bug-fix` — Assess, make a scoped fix with regression test, and verify reported defects with evidence and an explicit `verified | partial | failed` verdict. Adapted from GitHub Spec Kit's bug-fixing extension (MIT).

### Task Refinement Policy

- Use `notion-task-refiner` in audit-first mode for backlog or Notion task changes.
- Use `council` for dependency order, security, financial integrations, external services, deployment, and disputed scope; council members are read-only unless explicitly authorized.
- Use `clean-code` when refining implementation tasks and acceptance criteria for Java or frontend code.
- Use `code-review` before a manual commit to check a diff against repo standards (Standards) and the linked Notion requirement/spec (Spec); report conflicts instead of resolving them silently.
- Use `converge` after implementing a task and before marking it complete or opening a PR; unresolved Critical/High gaps become follow-up Notion tasks only with approval.
- Use `bug-fix` for reported defects; require a regression test and an explicit `verified | partial | failed` verdict before claiming the bug is fixed.
- Use Context7 for current library/framework/API documentation, Exa for broad source discovery, and Firecrawl for reading known source pages.
- Preserve completed Notion tasks. Do not mark tasks complete from prose alone; require code, test, and commit evidence.
- Require explicit user approval before bulk Notion mutations, schema changes, or task deletion.

### Compatibility

Global skills are symlinked to `~/.claude/skills/` for Claude Code and OpenClaw compatibility. Project-local skills are resolved by OpenCode from `.agents/skills/`.

## communication

Explain in Spanish, ordered and easy to follow (skill `i-have-adhd`, adapted from `ayghri/i-have-adhd` MIT). It is a default preference, not a hard mandate: an explicit user request in the turn (table, graphic, no steps, shorter/longer, or "modo normal") overrides it for that reply.

- Lead with the core idea or next action. No "Buena pregunta" / "Vamos a ver" openers, no "Quedo atento" closers.
- Explanations: short but complete text, core idea first; headings when there are several decisions; tables for comparisons, inventories, commits/tests/states; numbered lists for sequences the user follows. At most one graphic, only when a flow, sequence, or dependencies are hard to show in text; not necessarily Mermaid (a chronological table may be clearer).
- Execution progress by milestones: plan at the start (max 3-5 items), then update only on phase change, blocker, or close. Do not narrate `paso X/Y` every turn or every tool call; the tool execution and todowrite already show progress.
- Estimates in concrete units ("15 min", "una tarde"), never "un poco".
- Errors matter-of-fact: cause + fix with `file:line`.
- Exception (user requirement): closing summaries are DETAILED but structured — headers per block, files with `ruta:linea`, commits, test counts, Notion states.
- When technical trouble occurred during the work (failing tests, wrong hypotheses, environment issues), closing summaries include a `Problemas técnicos` section (síntoma + causa raíz + solución) and it is recorded inline in the Bitácora entry. When nothing went wrong, omit the section entirely.

## execution-discipline

When running shell commands (tests, builds, runners, or any long-running process):
- Monitor the output actively; do not let a command hang indefinitely.
- If the command runs much longer than expected, produces no useful progress, or is clearly not doing what the user asked, **cancel it**, inspect the logs, and report the situation before retrying.
- Avoid repeatedly retrying the same failing approach without diagnosing the root cause.
- Prefer focused, verifiable commands over broad or speculative ones.

## code-organization

- Keep each method focused on one main responsibility and one level of abstraction.
- Extract validation, mapping, persistence, and business-rule details into small private helpers when a public method combines them.
- Use descriptive method names in Spanish, following the naming rules in `SPEC.md`.
- Add comments above classes or methods when they explain a non-obvious responsibility, business rule, external integration, or technical constraint. Do not add comments that merely repeat the code.
- Open code sections with `// SECTION: Nombre` and close every section with its own `// !SECTION` before the next section or class closing brace.
- Do not use comment separators made of repeated `=` characters.
- Write section names and explanatory comments with normal capitalization, such as `Crud base` or `Metodos de negocio`, never as all-uppercase phrases.
