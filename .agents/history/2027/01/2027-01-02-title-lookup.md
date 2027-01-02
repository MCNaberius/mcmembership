---
name: Title Lookup as People Write It
description: Release 5.1.1, a title is found by its display name too, so stored rewards work.
tags:
  - agents/history
date: 2027-01-02
---

# Title Lookup as People Write It

- `Titles#find` reads `Zombie Slayer` as `zombie_slayer`, and falls back to a display name that one title alone has. Giving, revoking and every other lookup goes through it.
- Cause: MCAchievement stored the reward `give_title` with the title `Zombie Slayer`, as the AI wrote it. The lookup only ignored the case, so each unlock failed with "No title is named 'zombie slayer'".
- `TitleRewardTest` runs such a reward.
