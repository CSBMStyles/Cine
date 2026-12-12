---
name: clean-code
description: "This skill embodies the principles of \"Clean Code\" by Robert C. Martin (Uncle Bob). Use it to transform \"code that works\" into \"code that is clean.\""
risk: safe
source: "ClawForge (https://github.com/jackjin1997/ClawForge)"
date_added: "2026-02-27"
---

# Clean Code Skill

This skill embodies the principles of "Clean Code" by Robert C. Martin (Uncle Bob). Use it to transform "code that works" into "code that is clean."

## 🧠 Core Philosophy
> "Code is clean if it can be read, and enhanced by a developer other than its original author." — Grady Booch

## When to Use
Use this skill when:
- **Writing new code**: To ensure high quality from the start.
- **Reviewing Pull Requests**: To provide constructive, principle-based feedback.
- **Refactoring legacy code**: To identify and remove code smells.
- **Improving team standards**: To align on industry-standard best practices.

## 1. Meaningful Names
- **Use Intention-Revealing Names**: `elapsedTimeInDays` instead of `d`.
- **Avoid Disinformation**: Don't use `accountList` if it's actually a `Map`.
- **Make Meaningful Distinctions**: Avoid `ProductData` vs `ProductInfo`.
- **Use Pronounceable/Searchable Names**: Avoid `genymdhms`.
- **Class Names**: Use nouns (`Customer`, `WikiPage`). Avoid `Manager`, `Data`.
- **Method Names**: Use verbs (`postPayment`, `deletePage`).

## 2. Functions
- **Small!**: Functions should be shorter than you think.
- **Do One Thing**: A function should do only one thing, and do it well.
- **One Level of Abstraction**: Don't mix high-level business logic with low-level details (like regex).
- **Descriptive Names**: `isPasswordValid` is better than `check`.
- **Arguments**: 0 is ideal, 1-2 is okay, 3+ requires a very strong justification.
- **No Side Effects**: Functions shouldn't secretly change global state.

## 3. Comments
- **Don't Comment Bad Code—Rewrite It**: Most comments are a sign of failure to express ourselves in code.
- **Explain Yourself in Code**: 
  ```python
  # Check if employee is eligible for full benefits
  if employee.flags & HOURLY and employee.age > 65:
  ```
  vs
  ```python
  if employee.isEligibleForFullBenefits():
  ```
- **Good Comments**: Legal, Informative (regex intent), Clarification (external libraries), TODOs.
- **Bad Comments**: Mumbling, Redundant, Misleading, Mandated, Noise, Position Markers.

## 4. Formatting
- **The Newspaper Metaphor**: High-level concepts at the top, details at the bottom.
- **Vertical Density**: Related lines should be close to each other.
- **Distance**: Variables should be declared near their usage.
- **Indentation**: Essential for structural readability.

## 5. Objects and Data Structures
- **Data Abstraction**: Hide the implementation behind interfaces.
- **The Law of Demeter**: A module should not know about the innards of the objects it manipulates. Avoid `a.getB().getC().doSomething()`.
- **Data Transfer Objects (DTO)**: Classes with public variables and no functions.

## 6. Error Handling
- **Use Exceptions instead of Return Codes**: Keeps logic clean.
- **Write Try-Catch-Finally First**: Defines the scope of the operation.
- **Don't Return Null**: It forces the caller to check for null every time.
- **Don't Pass Null**: Leads to `NullPointerException`.

## 7. Unit Tests
- **The Three Laws of TDD**:
  1. Don't write production code until you have a failing unit test.
  2. Don't write more of a unit test than is sufficient to fail.
  3. Don't write more production code than is sufficient to pass the failing test.
- **F.I.R.S.T. Principles**: Fast, Independent, Repeatable, Self-Validating, Timely.

## 8. Classes
- **Small!**: Classes should have a single responsibility (SRP).
- **The Stepdown Rule**: We want the code to read like a top-down narrative.

## 9. Smells and Heuristics
- **Rigidity**: Hard to change.
- **Fragility**: Breaks in many places.
- **Immobility**: Hard to reuse.
- **Viscosity**: Hard to do the right thing.
- **Needless Complexity/Repetition**.

## 10. Surgical Scope and Goal-Driven Execution
Derived from the Karpathy guidelines. Scope limits *unrelated* changes; it never removes safeguards required inside the requested change itself (validation, error handling, security, accessibility).

- **Think before coding**: State assumptions explicitly. If the request is ambiguous, ask or present the interpretations instead of silently picking one; when sources conflict (e.g. Notion requirement vs. code), report the conflict rather than deciding silently.
- **Simplicity first**: No features, abstractions, or configurability beyond what was asked. No error handling for impossible scenarios. If 200 lines could be 50, rewrite it. Test: would a senior engineer call this overcomplicated?
- **Surgical changes**: Touch only what the request requires. Do not "improve" adjacent code, comments, or formatting, and do not refactor things that are not broken; mention unrelated dead code instead of deleting it. Remove only the imports/variables/functions your own change made unused. Test: every changed line should trace directly to the user's request (in this project, ideally to its `RF-*`/`RN-*` id).
- **Goal-driven execution**: Convert the imperative task into a verifiable goal before writing production code: "fix the bug" becomes "a test reproduces it, then passes"; "add validation" becomes "tests for invalid inputs pass". For multi-step tasks, state a brief plan where each step names its verification check.

## 🛠️ Implementation Checklist
- [ ] Is this function smaller than 20 lines?
- [ ] Does this function do exactly one thing?
- [ ] Are all names searchable and intention-revealing?
- [ ] Have I avoided comments by making the code clearer?
- [ ] Am I passing too many arguments?
- [ ] Is there a failing test for this change?
- [ ] Does every changed line trace directly to the request (RF-*/RN-* id in this project when applicable)?
- [ ] Was a verifiable goal (failing test or command) defined before writing production code?

## 11. Reuse Ladder (Ponytail-inspired, subordinate)
Apply only after reading the code the change touches and tracing the real flow: lazy about the solution, never about reading. This ladder decides *where to reuse*; `solidifier` decides backend structure; sections 1-9 above decide how the code reads. Stop at the first rung that holds:

1. **Does this need to exist?** Never use this rung to override an explicit user request or an approved `Must` requirement.
2. **Already in this codebase?** Reuse the existing component, service, helper, or pattern before creating a parallel one.
3. **Standard library / language built-in?** Prefer it over hand-rolled equivalents.
4. **Native platform feature?** Use what the browser/framework already provides (e.g. a native `<input type="date">`, CSS/WAAPI animation) before adding a library.
5. **Already-installed dependency?** Use it before adding a new one.
6. **One line / small expression?** Only when readability (sections 1-2) does not suffer; never golf code at the expense of clear names.
7. **Only then the minimum new code that works**, plus one small test when the logic has a branch, loop, parser, money, or security implications (see section 10).

Guardrails: the rungs never cut trust-boundary validation, data-loss handling, security, accessibility, or error handling that the task requires. At the end of a task, report what was reused instead of built, and what was skipped or not checked, with any risk the user should know.

## Limitations
- Use this skill only when the task clearly matches the scope described above.
- Do not treat the output as a substitute for environment-specific validation, testing, or expert review.
- Stop and ask for clarification if required inputs, permissions, safety boundaries, or success criteria are missing.
