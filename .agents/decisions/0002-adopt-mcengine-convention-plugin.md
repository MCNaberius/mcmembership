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

The plugin came from GitHub Packages first. Since 0.3.0 it comes from the Gradle Plugin Portal, with no login, and it also replaces the module build files.

## Evidence

- [[gradle-build]]
- [[2026-11-08-gradle-plugin-adoption]]
- [[2026-12-22-optimize-plugin]]
