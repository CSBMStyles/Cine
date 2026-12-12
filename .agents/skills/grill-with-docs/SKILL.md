---
name: grill-with-docs
description: Manual companion to grill-me: a relentless interview to sharpen an existing plan or design that also records decisions as docs (ADRs and glossary) as we go. Use after brainstorming has framed intent, when grill-me findings should be documented; not an automatic alternative trigger to grill-me.
disable-model-invocation: true
---

Run the relentless interview one question at a time (same protocol as the global `grill-me` skill: walk the decision tree, resolve dependencies branch by branch, explore the codebase instead of asking when the code can answer). Phase order: `brainstorming` frames intent -> this skill stress-tests the concrete plan/design -> `council` only if competing alternatives remain. As decisions settle, record them as ADR entries and glossary terms in the project's documentation.
