---
name: 0004 One Permission Node per AI Tool
description: Every MCAgents tool names a permission node so MCAgents lists it only for players who may use it.
tags:
  - agents/decision
date: 2026-11-12
status: accepted
related:
  - "[Add an AI Tool](../skills/add-ai-tool/SKILL.md)"
  - "[[reflection-integration]]"
---

# 0004 One Permission Node per AI Tool

## Context

MCAgents 6.9.0 offers a player only the tools they are OP for or hold the node of.

## Decision

Each tool returns a permission node, and every node is declared in the engine, spigotmc, papermc and foliamc `plugin.yml`.

## Consequences

A new tool needs its node declared in every platform `plugin.yml`. Older MCAgents versions never ask for the node and keep working.

## Evidence

- [[2026-11-12-tool-permissions]]
- [Add an AI Tool](../skills/add-ai-tool/SKILL.md)
