---
name: add-platform
description: Support a new server flavour with a detection marker and, when it needs one, a scheduler in the engine module.
metadata:
  tags: agents/skill area/platforms
  related: "module-boundaries reflection-integration"
  updated: "2026-12-22"
---

# Add a Platform

One jar runs on every server, so a flavour is a detection marker and a scheduler choice in
`platforms/engine`, not a module.

## When to Use

- A new server flavour must be supported, or a detection marker changes.

## Steps

1. Add a constant to `ServerPlatform` in `MCMembershipEnginePlugin`, positioned by
   specificity, most specific first, with one or more marker class names. Keep the existing
   markers of a flavour and add new ones beside them.
2. Map the flavour to its scheduler in `createScheduler()`. A flavour that runs the classic
   Bukkit scheduler reuses `BukkitPlatformScheduler`; another one needs its own
   `PlatformScheduler` in `platforms/engine`.
3. Update `testDetectionOrder` in `MCMembershipEnginePluginStructureTest`.
4. Run `./gradlew build`.
5. Update [[repository-map|Repository Map]], `wiki/information/architecture.md` and the
   server list in `README.md` in the same commit.

## Related

- [[module-boundaries|Module Boundaries]]
- [[reflection-integration|Reflection Integration]]
