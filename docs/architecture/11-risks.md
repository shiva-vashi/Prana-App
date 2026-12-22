---
title: 11. Risks and technical debt
last_updated: 2026-12-22
---

# 11. Risks and technical debt

[Docs](../README.md) › Architecture › Risks

## Risks

| Risk | Impact | Mitigation |
| --- | --- | --- |
| No sync; backup is manual | Losing or resetting the phone loses counts changed since the last backup | More → Back up and restore saves and restores a file (no network needed) |
| Schema change without migration | App update crashes or wipes data | Every change gets the next numbered `.sqm` migration; `PranaDatabaseSchemaTest` checks the schema |
| Lost upload keystore | Cannot ship updates that install over the old app | Keep an offline backup of the keystore and passwords |
| iOS free provisioning | App stops opening after 7 days | Re-run from Xcode weekly; paid account if wider iOS use is needed |
| Alpha navigation library | Breaking changes on upgrade | Pin the version in the catalog; upgrade deliberately |

## Technical debt

- `groupMemberEntity.baseline` is unused (always 0), kept from an earlier design.
- `AnalyticsTracker` and `CrashReporter` have no real vendor, and nothing sends analytics events yet.
- `japaGroupEntity.collapsed` is only stored and backed up; nothing sets it any more. Removing it needs a migration,
  and backup files contain it.
- iOS has no automated tests. CI only builds it (the `ios` job in `pr.yml`), so
  how it behaves is checked by hand on a Mac or iPhone.

## Known issues

| Issue | Detail | Source |
| --- | --- | --- |
| iOS status bar ignores the in-app theme | Status bar icons follow the phone's light/dark setting; `App`'s `onDarkThemeChange` isn't used on iOS yet | [iOS plan](../plan/ios.md) |
| Screenshot checks differ by OS | Anti-aliasing differs by about 0.01% of pixels between Linux, Windows and macOS; verification allows 0.1%, so baselines from any OS pass | [iOS plan](../plan/ios.md) |

## Planned

| Item | Status | Design |
| --- | --- | --- |
| Japa master page and group page (Active / Completed) | Designed, not built | [japa-master-and-group-view.md](../plan/japa-master-and-group-view.md) |
| Reader and panchang features | Not started | New `:feature:*` modules, see the [development guide](../guides/development.md#adding-a-feature-module) |
