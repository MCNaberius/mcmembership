# Changelog — 1.5.0

**Released:** 2026-10-27

*Memberships can live on the central server, shared by every server on the network.*

## Added

- **`database.type: central`** (#38) — `MCMembershipCentral`, in
  `io.github.mcnaberius.mcmembership.common.central`, keeps every membership on
  [`MCEngine/server-expressjs`](https://github.com/MCEngine/server-expressjs) under
  `/api/mcmembership`. It reads the top-level `central_server` block (`url`, `token`,
  `timeout_seconds`) that every plugin on the network shares.
- `central_server` in every platform `config.yml` (#38).
- `MCMembershipCentralTest`, against a local HTTP stub (#38).

## Requires

- MCEngine/server-expressjs 0.1.0 or later for `database.type: central`, with
  `SERVER_API_TOKEN` set. Every other backend is unchanged.
