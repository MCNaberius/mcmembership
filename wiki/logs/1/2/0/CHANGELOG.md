# Changelog — 1.2.0

**Released:** 2026-10-25

*MCMembership exposes a player's own memberships to MCAgents as two read-only AI tools,
builds against the Minecraft 26.3 server APIs, and publishes only when a `release/{version}`
pull request merges.*

## Added

- **`tools` module** (`include 'tools'`, depends on `api` only, shaded into the universal
  jar, not published) — two read-only MCAgents AI tools for normal players:
  `get_my_memberships` (the caller's active memberships, each with its expiry and time left)
  and `check_my_membership` (whether the caller's account holds one `type`, and when it
  expires). Both fail closed for anything but an online player and never take a player or
  account argument.
- **`tools/MCAgentsToolAdapter`** — builds the MCAgents `AITool` proxy from MCAgents' own
  classloader against a local `PluginTool` mirror, so the build needs no MCAgents artifact.
- **`bukkit/agents/MCAgentsToolRegistrar`** and **`BukkitMembershipToolPort`** — register
  the tools on enable through the same account source and provider as `/membership`; one
  info line when MCAgents is absent, one warning when it cannot be bound.
- **Tests** — `MembershipToolsTest` (`tools`) and `MCAgentsToolRegistrarTest` (`bukkit`).
- **`wiki/information/ai-tools.md`** — the human page for the tools; the README features,
  `wiki/environments/setup.md` and `wiki/information/requirements.md` name MCAgents as an
  optional soft dependency.

## Changed

- **Minecraft 26.3 server APIs.** `bukkit` and every `platforms/*` module compile against
  `spigot-api 26.3-R0.1-SNAPSHOT`, `paper-api 26.3.build.+` and `folia-api 26.3.build.5-alpha`
  — Folia has no stable 26.3 build yet.
- **Every `plugin.yml`** is now `softdepend: [MCIdentity, MCAgents]`; the four platform
  structure tests assert that line.
- **`.github/workflows/publish.yml`** runs only when a pull request from a
  `release/{version}` branch merges into `master`, instead of on every push to `master`;
  `workflow_dispatch` stays as the retry. **`release.yml`** follows Publish runs on
  `release/**` and `master`. The logic lives in `MCEngine/actions` (MCEngine/actions#3).
  What a maintainer does about it: cut a release by merging a `release/{version}` branch —
  an ordinary merge to `master` no longer publishes.

## Fixed

- **`.github/workflows/release.yml`** grants `packages: read`, which the shared Release
  build requests to resolve plugin libraries from GitHub Packages; without it the run
  failed to start.
