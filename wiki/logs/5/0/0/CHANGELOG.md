# Changelog: 5.0.0

**Released:** 2027-01-02

Titles are now real things you make, not free text. No title exists until someone makes one.

## Added

- `/membership titles` lists every title, for everyone.
- For operators, each with its own permission: `/membership title create|rename|display|texture|delete|holders`, `/membership list <player>`, `/membership grant <player> <title> [duration]` and `/membership revoke <player> <title>`.
- AI tools for all of these. `give_title` is in the `reward` category, so another plugin can give a title as a reward.
- Renaming a title keeps its holders.
- Ended memberships are archived, and the log records titles made, renamed, changed and deleted, and memberships that ended.

## Changed

- Only an existing title can be given, also by other plugins. `revokeMembership` of the API now answers whether the account held it.
- The `types` texture settings are gone. A title has its own texture; `default_texture` is used for one without.
- Needs MCLibs 0.16.0 or newer.

## Upgrading

1. Stop the server and back up the database.
2. Drop the tables `memberships` and `archived_memberships` of MCMembership (with MongoDB, the collections). Their rows are not carried over, and the plugin does not start with the old tables.
3. With `database.type: central`, update the central server to 1.9.0 or newer first. It drops the old membership rows itself.
4. Update MCLibs to 0.16.0, replace the jar, start the server and make your titles.
