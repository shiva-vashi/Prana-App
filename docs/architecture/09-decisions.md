---
title: 9. Architecture decisions
last_updated: 2026-12-23
---

# 9. Architecture decisions

[Docs](../README.md) › Architecture › Decisions

## ADR-001: Kotlin Multiplatform with Compose Multiplatform

- **Status:** Accepted
- **Source:** [implementation plan](../plan/implementation-plan.md), [iOS plan](../plan/ios.md)
- **Context:** The app is Android-first, but iOS and desktop should be possible without a rewrite.
- **Decision:** Write logic and UI in KMP `commonMain` with Compose Multiplatform.
- **Consequences:** iOS needed only a Swift shell and a few `actual`s.

## ADR-002: Fully offline, no network permission

- **Status:** Accepted
- **Context:** Devotional practice is personal; users should not have to trust a server.
- **Decision:** Store everything locally. Ship no analytics or crash vendor.
- **Consequences:** No sync between devices. Moving to another phone takes a backup file that the user saves and restores. Group links carry a group's definition, not its counts. We hear of a crash only if the user sends its report.

## ADR-003: SQLDelight for storage

- **Status:** Accepted
- **Context:** Need typed queries, transactions and reactive reads on both platforms.
- **Decision:** SQLDelight 2 with Android and native drivers.
- **Consequences:** Schema is plain SQL in `core/database/src/commonMain/sqldelight`. Every schema change ships as a numbered migration (`1.sqm`–`21.sqm` so far).

## ADR-004: Layered modules with convention plugins

- **Status:** Accepted
- **Context:** New features (reader, panchang) should not tangle with the counter.
- **Decision:** Split into `:core:*` and `:feature:*` modules. Features depend only on domain interfaces. Shared Gradle setup lives in `build-logic`.
- **Consequences:** More modules to navigate, but a new feature is a copy of `:feature:counter`'s shape.

## ADR-005: Outcome instead of exceptions across layers

- **Status:** Accepted
- **Context:** Silent failures would lose taps.
- **Decision:** Repositories return `Outcome`; ViewModels always surface failures.
- **Consequences:** Slightly more boilerplate at call sites.

## ADR-006: Groups count each member's full total

- **Status:** Accepted (supersedes an earlier baseline design)
- **Source:** [count-groups.md](../plan/count-groups.md)
- **Context:** The first design counted only japa done after a count joined a group.
- **Decision:** A group counts each member's whole total. Migration `21.sqm` removed `groupMemberEntity.baseline`, which was always 0.
- **Consequences:** Adding a count to a group immediately raises the group's progress.

## ADR-007: Release on GitHub; Google Play on hold

- **Status:** Superseded by ADR-008
- **Context:** Play publishing needs extra setup and review.
- **Decision:** Tag-driven releases publish `Prana.apk` on GitHub Releases. The AAB is built too, ready for Play.
- **Consequences:** Users sideload and allow "Install unknown apps".

## ADR-008: Release the Android app on Google Play only

- **Status:** Accepted, not live yet
- **Context:** Prana 1.0.0 went out as an APK on GitHub Releases. The app is moving to Google Play.
- **Decision:** Once the Play listing is live, Google Play is the only place to get the Android app. GitHub gets source-code-only releases ([Code Release](../release/code-release.md)).
- **Consequences:** Until then GitHub stays the download page. The Android app already links to its Play page, so it must not be released to users before the listing is live. The group share page, README and App Release workflow switch then ([pending items](../plan/pending-items.md)). People with the GitHub app can update from Play only if Play signs with the same key.

More background: [implementation plan](../plan/implementation-plan.md), [counter redesign](../plan/counter-redesign.md) (multiple named counts), [count groups](../plan/count-groups.md), [iOS plan](../plan/ios.md).
