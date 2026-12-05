---
name: 0006 Publish Three Libraries and One Jar
description: Only api, common and bukkit publish to GitHub Packages, and platforms/engine ships the single distributed jar.
tags:
  - agents/decision
date: 2026-09-01
status: accepted
related:
  - "[[publishing]]"
  - "[[module-boundaries]]"
---

# 0006 Publish Three Libraries and One Jar

## Context

Other plugins compile against MCMembership, while server operators install one jar.

## Decision

Publish `api`, `common` and `bukkit` only. Shade every shared module once into the engine jar, with `tools` and the platform modules not published.

## Consequences

Publishing a platform module or `tools` would ship a second copy of shared classes to consumers.

## Evidence

- [[publishing]]
- [[module-boundaries]]
