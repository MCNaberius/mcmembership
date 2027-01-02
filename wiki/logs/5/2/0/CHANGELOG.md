# Changelog: 5.2.0

**Released:** 2027-01-02

## Added

- MCMembership remembers every time a player gets a title: when, from whom, until when, when it ended and why. Players see their own with `/membership history`. Operators use `/membership received <player> [title]` and `/membership title history <title>`.
- AI tools `get_my_title_history`, `get_player_title_history` and `get_title_history`.
- `membershipHistory` and `membershipCounts` for other plugins.
- The log entry of a given title says who gave it and its display name.

## Changed

- The history replaces the archive of ended memberships, which is no longer read. It starts with this version.
- Needs MCLibs 0.18.0. With `database.type: central` it needs server-axum 1.15.0.

## Upgrading

Stop the server, replace the jar and start it.
