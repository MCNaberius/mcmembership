---
name: 0002 Adopt the MCEngine Convention Plugin
description: The root build applies the shared io.github.mcengine.build-logic Gradle plugin instead of copying build logic.
tags:
  - agents/decision
date: 2026-11-08
status: accepted
related:
  - "[[gradle-build]]"
---

# 0002 Adopt the MCEngine Convention Plugin

## Context

The root `build.gradle` copied build logic that other plugin repositories also carried.

## Decision

Apply `io.github.mcengine.build-logic` in the root `build.gradle`. It supplies repository, POM metadata, toolchain, Shadow and publishing configuration.

## Consequences

`settings.gradle` resolves the plugin from GitHub Packages, so even `./gradlew build` needs `GITHUB_ACTOR` and `GITHUB_TOKEN`.

## Evidence

- [[gradle-build]]
- [[2026-11-08-gradle-plugin-adoption]]
