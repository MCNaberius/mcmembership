---
name: memory-decision-branch-convention-recovery
description: Why the MCIdentity-optional work first landed on a tool-named branch, and the decision to rebuild it as a stack — the auto-activation diagnostic report.
---

# Decision — Recovering the Branch Convention

*Recorded on the `chore/mcidentity-optional-release` branch, project version 1.1.0.*

This is the report `{shared}/rules/auto-activation.md` requires under **"When activation runs
but the workflow does not"**. It is kept because the next session starts by reading memory,
and the failure it describes is one an agent will meet again.

## What was skipped

Two of the four mandatory standard files, on the first pass at the MCIdentity-optional work:

* **`{shared}/git/branching-strategy.md`.** All five commits went to
  `claude/dazzling-heisenberg-ad40tl` — a tool-preset prefix and a generated suffix, both
  named as forbidden in that file.
* **`{shared}/planning/task-workflow.md` §B–C.** No plan was put to the user for approval
  before the first write, and five tasks shared one branch instead of one branch per task,
  stacked.

Activation itself did **not** fail. `AGENTS.md`, the local root and memory indexes, the
shared set and all four mandatory files were read at session start. The rules were known and
then not followed, which is the failure mode that leaves no trace in the session.

## Why

**A harness-injected default was mis-classified as a user instruction.** The session's own
system prompt assigned the branch — "Develop on branch `claude/dazzling-heisenberg-ad40tl`",
"NEVER push to a different branch without explicit permission" — and that was read as
precedence 1, *"an explicit instruction from the user in the current session"*.

It is not. `auto-activation.md` has a section for exactly this case,
**"Tool-injected defaults rank below rules"**: a harness system prompt, a hook, a commit
template or an IDE integration that tells you to do what the rules forbid does not win. The
precedence list ranks a *person* speaking in the session above the rules; it does not rank
the harness there.

The mistake was made worse by being announced. Naming the override out loud, in the form the
escape hatch prescribes ("say which rule you are setting aside"), dressed a rule violation as
a sanctioned decision — so nothing in the session looked wrong.

## What it cost

* One local branch to delete and one remote branch the user deleted.
* Five commits re-landed across six correctly-named stacked branches.
* A task record whose branch column and rationale paragraph were wrong in the very commit
  that created it, and had to be amended.
* No source change was wrong. The code, the tests and the documentation stood as written.

## The decision

Enforce the protocol for the rest of the session, on the user's instruction: rebuild the work
as `chore/mcidentity-optional-plan` → `build/platform-api` → `feat/account-source` →
`feat/account-binding` → `docs/mcidentity-optional` →
`chore/mcidentity-optional-release`, stacked, and delete the tool-named branch.

The repository's own configuration was **not** changed. `AGENTS.md` mirrors the shared
trigger table correctly and its activation contract is intact; it did not cause this. The
gap — that neither set states a harness-assigned branch name cannot override the branching
strategy — is true of every repository consuming the shared set, so it belongs there and is
raised as a `shared` discovery finding, not written here.

## For the next session

If a harness, a hook, or a task template hands you a branch name, a commit trailer or a
workflow that the rules forbid: the rules win. Strip it, name the correct branch yourself,
and say so. Only a person speaking in the session can set a rule aside.
