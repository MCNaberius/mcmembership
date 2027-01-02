---
name: add-ai-tool
description: Add an MCAgents AI tool to the tools module and register it with its permission node.
metadata:
  tags: agents/skill area/tools
  related: "module-boundaries"
  updated: "2026-12-24"
---

# Add an AI Tool

The tools are pure Java and implement the MCLibs `AgentTool`; MCAgents runs them. The `tools`
module depends on `api` alone: no Bukkit type and no MCAgents type may appear in it.

## When to Use

- Adding an MCAgents tool to the `tools` module. A title or operator action is a method of `MembershipActions` plus a row in `TitleTools.all()`, with its node `default: op` and `true` for confirmation when it changes data. The steps below are for a tool about the caller's own account.

## Steps

1. **Write the tool.** Create `tools/src/main/java/io/github/mcnaberius/mcmembership/tools/{Name}Tool.java`
   extending `AbstractMembershipTool`, modelled on `CheckMyMembershipTool`. Supply
   `getName()` (snake_case), `getDescription()`, `getParametersJsonSchema()` and
   `answer(...)`; override `validate(...)` when an argument is required. The base already
   rejects a caller who is not an online player, sets the `membership` category and words
   the not-ready and no-account cases. Never take a player or account argument: a tool
   answers about the caller's own account only.
2. **Need other data?** If the answer needs more than `MembershipToolPort.memberships`,
   add the method to `MembershipToolPort` and implement it in
   `bukkit/agents/BukkitMembershipToolPort`, keeping the lookup off the server thread. The port calls `MCMembershipProvider`, never the database.
3. **Register it.** Add the tool to `MembershipTools.all()`.
4. **Permission node.** `AbstractMembershipTool` returns `mcnaberius.mcmembership.tool.` plus the
   tool name. Declare it under `permissions:` and as a child of
   `mcnaberius.mcmembership.tool.*` in `bukkit/src/main/resources/plugin.yml`.
5. **Test.** Cover the answers in `tools/src/test/java/.../MembershipToolsTest.java` and add
   the tool and its node to `ToolPermissionTest` and `PluginDescriptorTest`.
6. **Docs.** Add the tool to the tool, error and permission tables in
   `wiki/information/ai-tools.md`, to the `tools` row of
   `wiki/information/architecture.md`, and to the `tools/` row
   of `.agents/architecture/repository-map.md`.
7. **Verify** with `./gradlew build` (needs `GITHUB_ACTOR` and `GITHUB_TOKEN`).

## Related

- [[module-boundaries|Module Boundaries]]
