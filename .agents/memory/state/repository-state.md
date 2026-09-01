---
name: memory-state-repository-state
description: MCMembership's known state after the agent instruction system was set up — what exists, what does not, and the next obvious step.
---

# Repository State

*Last updated: the `docs/agents-setup` branch, on project version 1.1.0.*

## What this repository is

MCMembership — a Gradle multi-module Java 25 plugin for SpigotMC, PaperMC, and Folia, group
`io.github.mcnaberius`, remote `MCNaberius/mcmembership`, default branch `master`, MIT
licensed to MCNaberius (2026). Version `1.1.0`, unchanged by the setup.

## The stack, as verified

* Seven modules: `api`, `common`, `bukkit`, `platforms/{spigotmc,papermc,foliamc,engine}`.
* `./gradlew build` passes end to end: 7 test classes across `common`, `bukkit`, the three
  platform modules and the engine, then the shaded `MCMembership-1.1.0.jar` exported to the
  root `build/` directory. No credentials were needed.
* Java 25 toolchain provisioned by the build; configuration cache, parallel execution and
  the build cache all on.
* MCIdentity and the server flavour are bound by runtime reflection, never compiled
  against.

## What the instruction system now contains

* **Mode B — consumer.** `AGENTS.md` carries the `lxagents-agents-base` bootstrap; the
  shared set is resolved over the connector and nothing shared is vendored here.
* `.agents/rules/` — `repository`, `module-boundaries`, `reflection-integration`,
  `build-and-test`, `publishing`.
* `.agents/wiki/` — `context/repository-map`, `sop/adding-a-platform`,
  `sop/adding-a-database-backend`, `domain/membership-model`.
* `.agents/index/` — six indexes, root router with an **empty override table**.
* `wiki/` — restructured into `information/` and `environments/`; `wiki/logs/1/1/0/`
  carries the first changelog.
* No overrides are declared, and no local file's `name` collides with a shared one.

## What is not built

* No CI: there is no `.github/` directory, so nothing runs tests on push. The pre-commit
  checks in `.agents/rules/build-and-test.md` are manual.
* No `wiki/logs/` history before `1.1.0` — the tree starts at the current version.
* The version catalog at `gradle/libs.versions.toml` is barely used; module dependencies
  are declared inline in each `build.gradle`.

## Next obvious step

Push `docs/agents-setup` and decide whether it merges into `master`. After that, every
request follows `{shared}/planning/task-workflow.md` from task 1 — the task record is
written before the work, not after.
