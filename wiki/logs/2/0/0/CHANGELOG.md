# Changelog — 2.0.0

**Released:** 2026-11-14

A major release. MCIdentity 5.0.0 moved from identities to profession wearing: one
character per player UUID, wearing one profession at a time. MCMembership no longer reads
MCIdentity, and every membership is keyed to the player account.

## Changed

- Every membership is keyed `account_type = player`, `account_uuid` = the player UUID; the
  cache is warmed on join and evicted on quit (#50).
- `MembershipAccountBinder` always binds `MembershipAccountSource.players()` (#50).
- The AI tools answer `Error: Memberships are not ready yet.` and
  `You have no player account yet, ...` instead of the identity wording (#50).
- Every platform `plugin.yml` declares `softdepend: [MCAgents]`; MCIdentity is no longer
  listed (#50).

## Removed

- `MCMembershipIdentityListener`, the `api.identity` package (`IdentitySource`,
  `IdentityBindingListener`), the `bukkit.identity` package (`MCIdentityBridge`,
  `MCIdentityEvents`, `LookupFailureLog`), `MembershipAccountSource.identities` and
  `AccountTypes.IDENTITY` (#50).

## Upgrading

Drop in the new jar. Memberships stored under `identity` are not migrated; nothing is in
production. Third-party plugins that used `AccountTypes.IDENTITY` read the account type from
`getAccountSource().accountType()` instead.
