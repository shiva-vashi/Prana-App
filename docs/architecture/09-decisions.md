---
title: 9. Architecture decisions
last_updated: 2026-12-05
---

# 9. Architecture decisions

[Docs](../README.md) › Architecture › Decisions

## ADR-001: Kotlin Multiplatform with Compose Multiplatform

- **Status:** Accepted
- **Source:** [implementation plan](../plan/implementation-plan.md), [iOS plan](../plan/ios.md)
- **Context:** The app is Android-first, but iOS and desktop should be possible without a rewrite.
- **Decision:** Write logic and UI in KMP `commonMain` with Compose Multiplatform.
- **Consequences:** iOS needed only a Swift shell and a few `actual`s. Some libraries (navigation) are on alpha versions.

## ADR-002: Fully offline, no network permission

- **Status:** Accepted
- **Context:** Devotional practice is personal; users should not have to trust a server.
- **Decision:** Store everything locally. Ship no analytics or crash vendor.
- **Consequences:** No backup or sync between devices. Sharing works only through links that carry group definitions, not counts.

## ADR-003: SQLDelight for storage

- **Status:** Accepted
- **Context:** Need typed queries, transactions and reactive reads on both platforms.
- **Decision:** SQLDelight 2 with Android and native drivers.
- **Consequences:** Schema is plain SQL in `core/database/src/commonMain/sqldelight`. Every schema change ships as a numbered migration (`1.sqm`–`7.sqm` so far).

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
- **Decision:** A group counts each member's whole total. `groupMemberEntity.baseline` stays in the schema and is 0.
- **Consequences:** Adding a count to a group immediately raises the group's progress.

## ADR-007: Release on GitHub; Google Play on hold

- **Status:** Accepted
- **Context:** Play publishing needs extra setup and review.
- **Decision:** Tag-driven releases publish `Prana.apk` on GitHub Releases. The AAB is built too, ready for Play.
- **Consequences:** Users sideload and allow "Install unknown apps".

More background: [implementation plan](../plan/implementation-plan.md), [counter redesign](../plan/counter-redesign.md) (multiple named counts), [count groups](../plan/count-groups.md), [iOS plan](../plan/ios.md).
