---
name: 0008 One API File
description: MCMembershipProvider in common is the whole API of MCMembership, only delegates, and is found through Bukkit's ServicesManager.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[module-boundaries]]"
  - "[[membership-model]]"
---

# 0008 One API File

## Context

The API was spread over `MCMembershipProvider` (with the cache inside) and two getters on the plugin class, `getProvider()` and `getAccountSource()`. A consumer had to compile against `bukkit` to reach it.

## Decision

`common/.../MCMembershipProvider` is the only place an API function is declared and documented. A function guards at most once, delegates and returns. The cache is `MembershipCache`, writes are `MembershipChanges`, and `MembershipAccountSource` stays in `api` as a contract. The plugin registers the provider with `ServicesManager` and unregisters it before it closes the database. The command, listener and AI tools call it.

## Consequences

- Other plugins need `api` and `common` only.
- `getProvider()`, `getAccountSource()`, `pruneExpired()` and `shutdown()` are gone. This breaks consumers, so the next release is a major one.
- `MCMembershipProviderTest` fails when work is put into the provider.
