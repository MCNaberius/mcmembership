---
name: Reflection Integration
description: How MCAgents and the server flavour are bound by runtime reflection, never compiled against, and why every reflective miss degrades to empty.
---

# Reflection Integration

Two things this plugin uses are never on its compile classpath: the **MCAgents** plugin and
the **server flavour** it runs on. Both are resolved at runtime by reflection. That is a
deliberate choice, not an accident to clean up. MCIdentity is not read at all; see
[`../wiki/domain/membership-model.md`](../wiki/domain/membership-model.md).

## MCAgents

* MCAgents is optional and declared in `softdepend` in every `plugin.yml`, so it loads
  first when installed without being required.
* `bukkit/agents/MCAgentsToolRegistrar` binds `getProvider()`, the provider's
  `registerTool(AITool)` and `registerCategory(String, String)` by name.
* `tools/MCAgentsToolAdapter` proxies `io.github.mcpaimon.mcagents.tools.AITool` (named by
  string in `AI_TOOL_CLASS`) and reads `accountType()` and `accountUuid()` off the caller's
  account.
* `bukkit/agents/MCAgentsGlobal` resolves `global` in the `agents` config block on every
  call: a per-modality getter on the MCAgents plugin, then MCAgents' own `config.yml`, and
  for `text` `getAgentsModel()` or the provider's `getDefaultModel()` on older releases.
  The token comes from `getAgentsToken()` or the provider's `getServerApiKey()`.
* Never add an MCAgents artifact to the build. One jar then runs against any compatible
  MCAgents release.

## Platform detection

* `ServerPlatform` in `MCMembershipEnginePlugin` probes marker classes with
  `Class.forName`, ordered most specific first because each flavour is a superset of the
  next: Folia, then Paper, then Spigot as the fallback.
* A flavour matches when any one of its markers resolves. Paper carries several markers
  because servers move and remove them (`com.destroystokyo.paper.PaperConfig` disappeared
  in 1.19). Add a marker alongside the existing ones; do not replace a set.
* The engine compiles against `folia-api` alone. A marker is referenced by name as a
  string, never imported.

## The failure contract

Every reflective path degrades to an empty result. A missing, renamed or incompatible type
logs once and leaves that capability unavailable: the AI tools do not register, `global`
resolves to blank, and detection falls back to Spigot. It never throws out of enable and
never stops the plugin from loading. If a case seems to need a hard failure, raise it
rather than implementing it.

## Testing a reflective binding

The compiler cannot check reflection, so tests do: `MCAgentsToolRegistrarTest`,
`MCAgentsGlobalTest` and the per-platform structure tests. A change to a bound name, a
marker class or a method signature ships with the test that would have caught the break.

## When you must name a new type

1. Confirm it cannot be reached through an existing `api` contract.
2. Bind it by string, inside the class that owns that surface, never scattered through
   call sites.
3. Give it a degrade-to-empty fallback and a single log line.
4. Cover it with a test, and state the binding in
   [`../wiki/context/repository-map.md`](../wiki/context/repository-map.md) and
   [`../../wiki/information/architecture.md`](../../wiki/information/architecture.md).
