---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the repository.
tags:
  - agents/state
updated: 2026-12-25
---

# Known Issues

- The `agents` settings are read and exposed through `MCMembershipProvider`, but MCMembership itself sends no prompt with them. Evidence: `getAgentsModel()` and `getAgentsToken()` have no caller in this repository.
