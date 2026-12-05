---
name: 0003 Key Accounts by Account Type and UUID
description: Memberships are keyed by the pair of account type and account UUID, and the account type namespace stays open.
tags:
  - agents/decision
date: 2026-09-01
status: accepted
related:
  - "[[membership-model]]"
---

# 0003 Key Accounts by Account Type and UUID

## Context

Plugins other than MCMembership may store memberships for their own kinds of account, for example a clan.

## Decision

Carry `(accountType, accountUuid)` in every cache key, query and API parameter. Never switch over known account types.

## Consequences

Code that assumes `"player"` is the only type is a defect.

## Evidence

- [[membership-model]]
- [[2026-09-01-mcidentity-optional]]
