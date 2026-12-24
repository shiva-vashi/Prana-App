---
title: Code release
last_updated: 2026-12-23
---

# Code release

[Docs](../README.md) › Release › Code release

A code release publishes the source code only. It builds and signs no app, so it is
separate from releasing Prana to users. Use it for small fixes that don't need a new
app version.

## Run it

1. Add the changes to `CHANGELOG.md` and merge them into the branch to release.
2. Open **Actions → Code Release → Run workflow**
   ([workflow](../../.github/workflows/code-release.yml)) and fill in:

   | Input | What to enter |
   | --- | --- |
   | Use workflow from | The branch to release and tag: `main` or `stage`. It must contain this workflow file |
   | Version | For example `1.0.1`, without a leading `v`. A suffix such as `1.0.1-a` is allowed, also for a stable release |
   | Release type | `stable` (only from `main`) or `prerelease` (from `main` or `stage`) |
   | Title, notes | Optional |
   | Generate notes | Adds GitHub's list of merged pull requests |
   | Draft | Saves the release without publishing it |

## What it does

- Runs the full quality gate.
- Creates the tag `code-v<version>`, for example `code-v1.0.1`. App releases use
  `v<version>`, so one version can have both.
- Publishes a release titled `v<version> (source)` with the source zip and tarball.
  It is never marked *latest*, so app download links keep pointing at the newest app.
