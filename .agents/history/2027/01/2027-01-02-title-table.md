---
name: Title Table
description: Record of the title table, the title commands and AI tools, released as 5.0.0.
tags:
  - agents/history
date: 2027-01-02
related:
  - "[[membership-model]]"
  - "[[2027-01-01-code-defaults]]"
---

# Title Table

An AI asked to create the title "vip" answered that it existed, with no row in the database: there was no title table, and it read `types.vip` of the settings.

- `membership_titles` holds titles; a membership holds the `title_id`. The `types` settings are gone, and nothing is seeded or migrated.
- `Titles` holds the rules, `BukkitMembershipActions` serves both the `/membership` subcommands and the AI tools. `give_title` is in the `reward` category of MCLibs 0.16.0.
- Ended memberships are archived on the prune timer, so each end is logged once.
- `tool.*` became `default: op`: with `true` it would have given every player the operator tools.
- Breaking: the tables, `Membership` (new `titleId`), `IMembershipDatabase` and `revokeMembership` (now `Boolean`).
- The central routes are in server-axum 1.9.0.
- Built and tested on Java 21 against the Paper 1.21 API, not with `./gradlew build`. MySQL, PostgreSQL, MongoDB and a live server were not run.
