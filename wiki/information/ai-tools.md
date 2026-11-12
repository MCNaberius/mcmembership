# AI Tools (MCAgents)

When [MCAgents](https://github.com/MCPaimon/mcagents) is installed, MCMembership registers
two read-only AI tools with it, so a player can ask the AI about their own memberships in
plain language — "am I still VIP?", "when does my membership run out?".

MCAgents is **optional**. It is declared `softdepend`, so it loads first when it is there,
and MCMembership runs exactly the same without it. Without MCAgents the server log shows one
info line and the tools are simply absent; if MCAgents is installed but cannot be bound, one
warning is logged and the plugin carries on without the tools.

## Who can use them

Normal players. No permission or OP status is needed, because the tools only read, and only
ever report the **calling player's own** account. Neither tool takes a player or account
argument, so one player cannot look up another player's memberships.

The caller must be an online, in-game player. A call from the console, the server, or any
other non-player caller is refused with:

```
Error: Membership tools are only available to an in-game player.
```

"Your account" means the same account `/membership` shows: your active identity when
MCIdentity is installed, your player account when it is not.

## The tools

| Tool | Arguments | Returns |
|---|---|---|
| `get_my_memberships` | none | Every active membership on your account, one per line, each with its expiry time (UTC) and the time left, or `permanent (never expires)`. |
| `check_my_membership` | `type` (string, required), for example `vip` | Whether your account currently holds that membership type (matched case-insensitively) and, if so, when it expires. If it does not, the answer lists the types you do hold. |

Both tools are listed under the MCAgents category `membership`, which MCMembership adds when
MCAgents supports registering categories.

Example answer from `get_my_memberships`:

```
Active memberships on your identity account (2):
- champion: permanent (never expires)
- vip: expires 2026-10-31T15:00:00Z (in 6d 3h)
```

## Other answers

| Situation | Answer |
|---|---|
| The account system is still starting up | `Error: The identity system is not ready yet. Try again in a moment.` |
| MCIdentity is installed and no identity is equipped | `You have no active identity, so you have no memberships right now. ...` |
| The membership lookup failed | `Error: Could not load your memberships. Try again later.` |
| `check_my_membership` called without `type` | `Error: Missing 'type'. ...` |

Expired memberships are never reported, even if the cache has not pruned them yet.

## How it is built

The tools live in the pure-Java `tools` module and are shaded into the universal jar. They are
bound to MCAgents by reflection, so building MCMembership needs no MCAgents artifact. The
module layout is described in [Architecture](architecture.md).

## Permissions

Every tool has a permission node. MCAgents 6.9.0 and later only offer a player the
tools they are OP for or hold the node of, so nobody spends tokens on a tool they cannot
use, and they check the node again when the tool runs. The server caller is never
restricted. Older MCAgents versions ignore the nodes.

| Tool | Node | Default |
|---|---|---|
| `get_my_memberships` | `mcnaberius.mcmembership.tool.get_my_memberships` | `true` |
| `check_my_membership` | `mcnaberius.mcmembership.tool.check_my_membership` | `true` |

`mcnaberius.mcmembership.tool.*` grants every tool with a `true` default; deny one node to hide that tool from a player.
