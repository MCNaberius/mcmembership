---
name: 2026-10-27 Central Backend
description: Record of the database.type central backend, memberships kept on the central server (MCEngine/server-expressjs) through the shared central_server block, in io.github.mcnaberius.mcmembership.common.central.
tags:
  - agents/history
  - area/common
date: 2026-10-27
---

# 2026-10-27 Central Backend

*Opened on project version 1.4.0; closed on 1.5.0.*

## Goal

Every plugin on the network can keep its data on one central server, chosen with
`database.type: "central"` and a top-level `central_server` block of the same shape everywhere.
MCMembership's memberships are its data, so they move there too and every server on the network
sees the same memberships without holding database credentials.

## Objective

* `database.type: central` selects `MCMembershipCentral`, an `IMembershipDatabase` over the
  server's `/api/mcmembership` routes (MCEngine/server-expressjs 0.1.0).
* `central_server.{url, token, timeout_seconds}` in all four platform `config.yml` copies.
* `./gradlew build` passes, including a test against a local HTTP stub; the chain merges in
  order and Publish/Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Package | `io.github.mcnaberius.mcmembership.common.central`, the `io.github.{org}.{repo}.common.central` form requested for every plugin, even though this repository's other packages are `io.github.mcnaberius.common`. |
| Where the settings live | The top-level `central_server` block, not `database.central`, because it is shared by every plugin on the network. |
| `initialize()` | Nothing to do: the central server owns and migrates its tables. |
| A permanent membership | Sent as `"ended_time": null`; the client serializes nulls because the server requires the key. |
| Version | `1.5.0`: a new backend, no break. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Central backend | `feat/central-backend` | #38 |
| 2 | Release 1.5.0 | `release/1.5.0` | #39 |
