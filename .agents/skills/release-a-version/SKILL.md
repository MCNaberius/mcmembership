---
name: release-a-version
description: Cut a mcmembership release through a release/{version} branch, the project-version bump and a changelog under wiki/logs.
metadata:
  tags: agents/skill area/release
  related: "release-workflows gradle-build publishing"
  updated: "2026-12-24"
---

# Release a Version

Publish a new `MCMembership` version by merging a `release/{version}` pull request into `master`.

## When to Use

- A set of merged changes is ready to ship as a new SemVer version.

## Prerequisites

- `project-version` in `gradle.properties` is still the previous version. Change it only with the owner's approval. It is the only version carrier.
- No tag `v{version}` exists yet. The shared Publish workflow stops when it does.

## Steps

1. Branch from `master` as `release/{version}`, using the new `{Major}.{Minor}.{Patch}`.
2. Set `project-version={version}` in `gradle.properties`.
3. Add `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`, following the layout of the existing logs such as `wiki/logs/3/0/1/CHANGELOG.md`. The Release workflow uses it as the release notes.
4. Run `./gradlew build` (needs `GITHUB_ACTOR` and `GITHUB_TOKEN`).
   Also set the version in `wiki/information/api.md` and in the `compileOnly` lines of `skills/*/SKILL.md`.
5. Open a pull request into `master` and merge it. Publish then publishes the libraries and tags `v{version}`, and Release attaches the jar. An ordinary merge publishes nothing.

## Verification

- Tag `v{version}` exists and the GitHub release carries `MCMembership-{version}.jar`.

## Troubleshooting

> [!failure] Publish did not tag
> The head branch name must start with `release/` and `{version}` must equal `project-version`. Retry with the `workflow_dispatch` trigger of Publish.

## Related

- [[release-workflows|Release Workflows]]
- [[gradle-build|Gradle Build and Test]]
