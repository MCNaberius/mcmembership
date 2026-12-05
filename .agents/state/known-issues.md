---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the repository.
tags:
  - agents/state
updated: 2026-12-05
---

# Known Issues

## Dependency versions are declared inline ^inline-dependency-versions

- **Where:** `gradle/libs.versions.toml`, `*/build.gradle`
- **Symptom:** The version catalog lists only `commons-math3` and `guava`. No `build.gradle` references either entry. Module dependency versions are declared inline in each `build.gradle`.
- **Workaround:** Follow the file being edited; do not convert one module in isolation.
- **Evidence:** [[repository-conventions]]
