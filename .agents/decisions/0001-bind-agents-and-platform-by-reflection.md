---
name: 0001 Bind MCAgents and the Server Flavour by Reflection
description: MCAgents and the server flavour are bound by runtime reflection and never appear on a compile classpath.
tags:
  - agents/decision
date: 2026-09-01
status: accepted
related:
  - "[[reflection-integration]]"
  - "[[module-boundaries]]"
---

# 0001 Bind MCAgents and the Server Flavour by Reflection

## Context

MCMembership must run on SpigotMC, PaperMC and Folia from one jar, and MCAgents is optional. The three server APIs share one Gradle capability and cannot share a classpath.

## Decision

Resolve MCAgents and the platform marker classes at runtime with reflection. Every reflective miss degrades to an empty result and never stops enable.

## Consequences

No MCAgents artifact is on the build. A new bound type follows [Bind a Reflective Type](../skills/bind-reflective-type/SKILL.md) and ships with a test.

## Evidence

- [[reflection-integration]]
- [[2026-09-01-mcidentity-optional]]
