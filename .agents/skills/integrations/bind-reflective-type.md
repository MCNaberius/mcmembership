---
name: Bind a Reflective Type
description: Reach a new MCAgents or server flavour type by runtime reflection without adding it to the build.
---

# Bind a Reflective Type

Why these types stay off the compile classpath, and the degrade-to-empty contract a
binding must keep, are in [`reflection-integration.md`](../../rules/reflection-integration.md).

## Steps

1. Confirm the type cannot be reached through an existing `api` contract.
2. Bind it by string, inside the class that owns that surface
   (`MCAgentsToolRegistrar`, `MCAgentsToolAdapter`, `MCAgentsGlobal`, or `ServerPlatform`
   in `MCMembershipEnginePlugin`), never scattered through call sites.
3. Give it a degrade-to-empty fallback and a single log line.
4. Cover it with a test (`MCAgentsToolRegistrarTest`, `MCAgentsGlobalTest`, or the
   platform structure tests).
5. State the binding in [`repository-map.md`](../../wiki/context/repository-map.md) and
   [`architecture.md`](../../../wiki/information/architecture.md).
