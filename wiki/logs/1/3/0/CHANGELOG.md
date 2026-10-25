# Changelog — 1.3.0

**Released:** 2026-10-25

*MCMembership gains an `agents` block naming the model and OpenRouter key its AI agent work
runs on, and by default shares whatever MCAgents is configured with.*

## Added

- **`agents.model` / `agents.token`** in every `config.yml`, both `global`. `global`
  resolves at runtime from MCAgents' own `agents.model` and `agents.token`; any other value
  is used as written, the model lower-cased (#33).
- **`bukkit/config/AgentsSettings`** — reads the block (#33).
- **`bukkit/agents/MCAgentsGlobal`** — resolves `global` through the `getAgentsModel()` /
  `getAgentsToken()` getters MCAgents 6.2.0 added, by reflection, falling back to the
  provider's `getDefaultModel()` / `getServerApiKey()` on an older MCAgents and resolving
  blank without one (#33).
- **`AbstractMCMembershipPlugin#getAgentsSettings()`, `#getAgentsModel()` and
  `#getAgentsToken()`**, and one startup log line naming the model — never the key (#33).
- **Tests** — `AgentsSettingsTest` and `MCAgentsGlobalTest` (`bukkit`) (#33).
- **`wiki/information/configuration.md`** documents the block; `architecture.md` describes
  the new binding (#33).
- **`.agents/memory/tasks/agents-config.md`** — the task record for this release (#32).
