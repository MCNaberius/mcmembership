---
name: Readable End Times and Give New Title
description: Release 5.1.0, end times for people and a reward tool that makes a missing title.
tags:
  - agents/history
date: 2027-01-02
---

# Readable End Times and Give New Title

- `EndTime` in `tools` writes every end time in the time zone of the server, for the command, the menu and the AI tools.
- `give_new_title` gives a title and makes it when it is missing, through `MCMembershipProvider#findOrCreateTitle`. The AI of another plugin, such as MCAchievement, gets no title tools, so a reward with `give_title` failed when nobody had made the title.
