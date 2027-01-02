# Changelog: 5.1.1

**Released:** 2027-01-02

A reward gives its title, also when it was written as players read it.

## Fixed

- The title of a command, an AI tool, a reward or the API may be written as `zombie_slayer` or `Zombie Slayer`. Before, a reward of MCAchievement or MCQuest that said `Zombie Slayer` gave nothing.

An achievement that was unlocked already does not give its reward again. Run `/mcachievement reward retry <player> <id>` for it.

## Upgrading

Stop the server, replace the jar and start it.
