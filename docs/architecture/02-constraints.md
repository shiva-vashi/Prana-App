---
title: 2. Constraints
last_updated: 2026-12-22
---

# 2. Constraints

[Docs](../README.md) › Architecture › Constraints

## Technical

| Constraint | Detail |
| --- | --- |
| Language | Kotlin 2.5.0, JVM target 17 |
| UI | Compose Multiplatform 1.7.3, Material 3 |
| Android | compileSdk 37.2, targetSdk 37, minSdk 31, AGP 9.5.3 (Gradle 9.9) |
| iOS | Built on a Mac with Xcode; signed with a free Apple ID (7-day profile) |
| Storage | SQLite through SQLDelight 2.0.2; one local file, `prana.db` |
| Network | None. The manifest requests no internet permission. |
| Versions | All versions live in `gradle/libs.versions.toml` (single source of truth) |

## Organizational

- One maintainer; work goes to `main`, optionally through pull requests.
- Releases are tag-driven (`v*`) and published on GitHub Releases until the Google Play listing is live. After that the Android app is on Google Play only.
- Secrets (keystore, `secrets.json`, `Signing.local.xcconfig`) are gitignored.

## Conventions

- Module convention plugins: every module applies one `prana.*` plugin from `build-logic`.
- Style: ktlint (official Kotlin style) and Detekt (`config/detekt/detekt.yml`).
- Commits follow [Conventional Commits](https://www.conventionalcommits.org/).
- Changelog follows [Keep a Changelog](https://keepachangelog.com/) and SemVer.
- Package root: `com.shivavashi.prana`.
