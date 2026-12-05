---
name: Add an AI Tool
description: Add a read-only MCAgents AI tool to the tools module and register it with its permission node.
tags:
  - agents/skill
  - area/tools
related:
  - "[[reflection-integration]]"
  - "[[module-boundaries]]"
updated: 2026-12-05
---

# Add an AI Tool

The tools are pure Java and reach MCAgents only through a reflective proxy; the binding
is described in [[reflection-integration|Reflection Integration]].

## When to Use

- Adding a read-only MCAgents tool to the `tools` module.

## Steps

1. **Write the tool.** Create `tools/src/main/java/io/github/mcnaberius/tools/{Name}Tool.java`
   extending `AbstractMembershipTool`, modelled on `CheckMyMembershipTool`. Supply
   `getName()` (snake_case), `getDescription()`, `getParametersJsonSchema()` and
   `answer(...)`; override `validate(...)` when an argument is required. The base already
   rejects a caller who is not an online player, sets the `membership` category and words
   the not-ready and no-account cases. Never take a player or account argument: a tool
   answers about the caller's own account only.
2. **Need other data?** If the answer needs more than `MembershipToolPort.memberships`,
   add the method to `MembershipToolPort` and implement it in
   `bukkit/agents/BukkitMembershipToolPort`, keeping the lookup off the server thread.
3. **Register it.** Add the tool to the list in
   `AbstractMCMembershipPlugin.registerAgentTools()`.
4. **Permission node.** The default node is `PluginTool.PERMISSION_PREFIX` plus the tool
   name. Declare it under `permissions:` and as a child of
   `mcnaberius.mcmembership.tool.*` in all four `plugin.yml` files (`platforms/engine`,
   `spigotmc`, `papermc`, `foliamc`).
5. **Test.** Cover the answers in `tools/src/test/java/.../MembershipToolsTest.java` and add
   the tool to the expected list in `MCAgentsToolRegistrarTest`.
6. **Docs.** Add the tool to the tool, error and permission tables in
   `wiki/information/ai-tools.md`, to the `tools` row of
   `wiki/information/architecture.md`, and to the `tools/` row
   of [[repository-map|Repository Map]].

## Related

- [[reflection-integration|Reflection Integration]]
- [[module-boundaries|Module Boundaries]]
