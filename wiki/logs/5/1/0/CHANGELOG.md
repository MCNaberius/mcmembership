# Changelog: 5.1.0

**Released:** 2027-01-02

End times are easy to read, and a reward can give a title that does not exist yet.

## Added

- AI tool `give_new_title` gives a player a title and makes it first when it does not exist. It is also a reward for other plugins, such as MCAchievement. Operators only (`mcnaberius.mcmembership.tool.give_new_title`).
- `MCMembershipProvider#findOrCreateTitle` for other plugins.

## Changed

- An end time reads like `until 2 Jan 2027, 12:37 ICT (5 minutes left)`, in the time zone of the server, in the command, the menu and the answers of the AI tools.

## Upgrading

Stop the server, replace the jar and start it.
