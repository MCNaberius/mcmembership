---
name: 0005 Reference the Shared accounts Table
description: Every membership account is registered in a shared accounts table that both membership tables reference by foreign key.
tags:
  - agents/decision
date: 2026-11-14
status: accepted
related:
  - "[[membership-model]]"
---

# 0005 Reference the Shared accounts Table

## Context

Plugins keyed by `account_type` and `account_uuid` keep one shared `accounts` table so a table created first by any of them serves all.

## Decision

Create `accounts` with the shared statement, register an account before writing a membership for it, and reference it from `memberships` and `archived_memberships`. Every `plugin.yml` soft depends on MCMultiverse and MCRealm. Released as 2.1.0.

## Consequences

The schema changed and the API did not. The statement now comes from MCLibs, which every plugin that shares the table uses. The central backend is untouched.

## Evidence

- [[2026-11-14-shared-accounts]]
- [[membership-model]]
