---
name: reflection-integration
description: MCIdentity and the server flavours are bound by runtime reflection, never compiled against — the contract, the failure mode, and how to change it.
---

# Reflection Integration

Two things this plugin uses are never on its compile classpath: the **MCIdentity** plugin
and the **server flavour** it is running against. Both are resolved at runtime by
reflection. That is a deliberate architectural choice, not an accident to clean up.

## MCIdentity

* `MCIdentityBridge` in `bukkit` resolves the MCIdentity plugin's provider and its
  equip/unequip events through that plugin's own classloader. `softdepend: [MCIdentity]` in
  every `plugin.yml` guarantees it is loaded first **when it is installed**, without
  requiring it to be installed.
* **MCIdentity is optional.** Its absence is not a failure: it selects the player account
  binding, chosen once in `AbstractMCMembershipPlugin.bindAccountSource()` — account type
  `player` keyed by the player UUID, instead of `identity` keyed by the identity UUID. A
  missing core is therefore never logged as an error; only an installed core that cannot be
  bound is, and that falls back to the same player binding. Never restore a hard
  `depend: [MCIdentity]`: it stops a server without MCIdentity loading the plugin at all,
  before any of this runs. Four platform structure tests assert the descriptors stay soft.
* The rest of the codebase sees only the platform-free `IdentitySource` and
  `IdentityBindingListener` contracts from `api`, and reads which account to use off
  `MembershipAccountSource`. Nothing outside the bridge may name an MCIdentity type, in any
  form, and nothing may switch over account types —
  [`../wiki/domain/membership-model.md`](../wiki/domain/membership-model.md).
* **Never add an MCIdentity artifact to the build.** Doing so reintroduces the GitHub
  Packages credential requirement at compile time and pins the plugin to one MCIdentity
  release; today one jar runs against any compatible release and `./gradlew build` needs no
  credentials.

## Platform detection

* The engine probes marker classes with `Class.forName`, ordered most-specific first,
  because each flavour is a superset of the next: Folia → Paper → Spigot (the fallback when
  nothing more specific matches).
* **A flavour matches when any one of its markers resolves.** Paper carries several markers
  precisely because servers move and remove them — `com.destroystokyo.paper.PaperConfig`
  disappeared in 1.19. When adding a marker, add it alongside the existing ones; do not
  replace a set with a single class.
* The engine compiles against `folia-api` alone. A new marker is referenced by name as a
  string, never imported.

## The failure contract

**Every reflective path degrades to an empty result.** A missing, renamed, or incompatible
type logs once at enable time and leaves that capability unavailable — identity lookups
return empty and memberships fall back to the player binding, detection falls back to
Spigot. It never throws out of enable and never prevents the plugin from loading. A change that turns a reflective miss into a hard failure
breaks this contract; if you believe a case genuinely must be fatal, raise it rather than
implementing it.

## Testing a reflective binding

Reflection cannot be checked by the compiler, so it is checked by tests:
`MCIdentityBridgeTest` and the per-platform structure tests exist for exactly this reason.
A change to a bound name, a marker class, or a method signature ships with the test that
would have caught the break — see [`build-and-test.md`](build-and-test.md).

## When you must name a new type

1. Confirm it cannot be reached through an existing `api` contract.
2. Bind it by string, inside the bridge or the detector that owns that surface — never
   scattered through call sites.
3. Give it a degrade-to-empty fallback and a single log line.
4. Cover it with a test, and state the new binding in
   [`../wiki/context/repository-map.md`](../wiki/context/repository-map.md) and
   [`../../wiki/information/architecture.md`](../../wiki/information/architecture.md).
