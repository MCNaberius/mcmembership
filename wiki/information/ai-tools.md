# AI Tools (MCAgents)

When [MCAgents](https://github.com/MCPaimon/mcagents) is installed, MCMembership registers
AI tools with it. A player can ask about their own memberships — "am I still VIP?" — and an operator can manage titles
in plain language — "make a title vip and give it to Steve for 30 days".

MCAgents is **optional**. It is declared `softdepend`, so it loads first when it is there,
and MCMembership runs exactly the same without it. Without MCAgents the server log shows one
info line and the tools are simply absent. The tools need MCAgents 9.0.0 or newer.

## Who can use them

Every player may use `get_my_memberships`, `check_my_membership` and `list_titles`. The first two only ever report the
**calling player's own** account and take no player argument; they are refused to a caller who is not an online player:

```
Error: Membership tools are only available to an in-game player.
```

The other tools are for operators.

## The tools

| Tool | Arguments | Returns |
|---|---|---|
| `get_my_memberships` | none | Every active membership on your account, one per line, each with when it ends in the time zone of the server and the time left, or `permanent`. |
| `check_my_membership` | `type` (string, required), for example `vip` | Whether your account currently holds that membership type (matched case-insensitively) and, if so, when it expires. If it does not, the answer lists the types you do hold. |

| Tool | Arguments | Does | Confirmed |
|---|---|---|---|
| `list_titles` | none | Lists every title. | no |
| `create_title` | `name`, `display_name?`, `texture?` | Makes a title. | yes |
| `rename_title` | `name`, `new_name` | Renames it; holders keep it. | yes |
| `set_title_display_name` | `name`, `display_name` | Changes what players read. | yes |
| `set_title_texture` | `name`, `texture?` | Changes the head. | yes |
| `delete_title` | `name` | Deletes a title nobody holds. | yes |
| `list_title_holders` | `name` | Lists who holds it. | no |
| `get_player_memberships` | `player` | Lists the titles of a player. | no |
| `get_my_title_history` | none | How often and when you got each title. Everyone has it. | no |
| `get_player_title_history` | `player`, `title?` | How often and when a player got titles, from whom, and how each ended. | no |
| `get_title_history` | `name` | Who got a title, how often and when. | no |
| `give_title` | `player`, `title`, `duration?` | Gives an existing title. | yes |
| `give_new_title` | `player`, `title`, `display_name?`, `duration?` | Gives a title and makes it first when it does not exist. | yes |
| `revoke_title` | `player`, `title` | Takes it away. | yes |

All tools are listed under the MCAgents category `membership`. `give_title` and `give_new_title` are also in the category `reward`:
another plugin may store the call with `{player}` as the player and run it later as the server, to give a title as a reward.

Example answer from `get_my_memberships`:

```
Active memberships on your player account (2):
- champion: permanent
- vip: until 31 Oct 2026, 22:00 ICT (6 days 3 hours left)
```

## Other answers

| Situation | Answer |
|---|---|
| The account system is still starting up | `Error: Memberships are not ready yet. Try again in a moment.` |
| The account binding resolves no account for you | `You have no player account yet, so you have no memberships right now.` |
| The membership lookup failed | `Error: Could not load your memberships. Try again later.` |
| `check_my_membership` called without `type` | `Error: Missing 'type'. ...` |

Expired memberships are never reported, even if they are not taken away yet.

## How it is built

The tools live in the pure-Java `tools` module and are shaded into the universal jar. They
implement the tool contract of the MCLibs plugin, which MCAgents runs, so building
MCMembership needs no MCAgents artifact. The module layout is described in
[Architecture](architecture.md).

## Permissions

Every tool has a permission node. MCAgents only offers a player the
tools they are OP for or hold the node of, so nobody spends tokens on a tool they cannot
use, and it checks the node again when the tool runs. The server caller is never
restricted.

| Tool | Node | Default |
|---|---|---|
| `get_my_memberships`, `check_my_membership`, `list_titles` | `mcnaberius.mcmembership.tool.` plus the name | `true` |
| every other tool | `mcnaberius.mcmembership.tool.` plus the name | `op` |

`mcnaberius.mcmembership.tool.*` (default `op`) grants every tool.
