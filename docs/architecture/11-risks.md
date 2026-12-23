---
title: 11. Risks and technical debt
last_updated: 2026-12-23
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
| Detekt is an alpha version, because its stable one doesn't fit the next Gradle versions | An upgrade can change or break its checks, not the app | Pin the version in the catalog; upgrade deliberately |

## Technical debt

- There is no crash reporting vendor. We hear of a crash only if the user sends its report, and never of native crashes or freezes.
- iOS has no automated tests. CI only builds it (the `ios` job in `pr.yml`), so
  how it behaves is checked by hand on a Mac or iPhone.
- The startup profile, `androidApp/src/main/baseline-prof.txt`, is written by hand, so a renamed class drops out of it
  without a warning. Generating it needs two new packages ([pending items](../plan/pending-items.md)).

## Known issues

| Issue | Detail | Source |
| --- | --- | --- |
| iOS status bar ignores the in-app theme | Status bar icons follow the phone's light/dark setting; `App`'s `onDarkThemeChange` isn't used on iOS yet | [iOS plan](../plan/ios.md) |
| Screenshot checks differ by OS | Anti-aliasing differs by about 0.01% of pixels between Linux, Windows and macOS; verification allows 0.1%, so baselines from any OS pass | [iOS plan](../plan/ios.md) |

## Planned

| Item | Status | Design |
| --- | --- | --- |
| Reader and panchang features | Not started | New `:feature:*` modules, see the [development guide](../guides/development.md#adding-a-feature-module) |
