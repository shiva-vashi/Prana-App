---
title: Pending items
last_updated: 2026-12-22
---

# Pending items

[Docs](../README.md) › Plan › Pending items

What is left from the December 2026 improvements. The work is on the
`improvements` branch and isn't in `main` or any release yet. Tick an item off
in the commit that finishes it, and delete this file when nothing is left.

## 1. To build

- [ ] **Startup profile.** `androidApp/src/main/baseline-prof.txt` names classes
  that have moved or are gone, so much of it does nothing.
  - **Decision needed:** a generated profile needs two new build-only packages,
    the `androidx.baselineprofile` plugin and
    `androidx.benchmark:benchmark-macro-junit4`. Without them, the names can only
    be corrected by hand.
  - **Done when:** every rule matches a class in the release build, and startup
    is measured before and after.
- [ ] **Clean up unused code and old docs.**
  - `:core:analytics` and `AppError.Network` have no real use. Removing the module
    also means updating `settings.gradle.kts`, `build.gradle.kts`,
    `composeApp/build.gradle.kts` and the architecture pages.
  - `groupMemberEntity.baseline` is always 0. Removing it needs a migration, and
    backup files contain it, so files made before the change must still restore.
  - `docs/plan/implementation-plan.md` describes the first design. Mark it as
    history or remove it.
  - **Done when:** the technical debt list in
    [Risks](../architecture/11-risks.md) matches the code, and all checks pass.
- [ ] **Smoke test steps for the new features.** `deployments/emulator/smoke-test.ps1`
  doesn't cover these yet, and hasn't been run in full since they were added.
  Eyes-closed counting and a plain reminder have their steps already.

  | Page | Steps | Expect |
  | --- | --- | --- |
  | Home | Open the app; scroll to the last tile | `Japa`, `Sankalpa`, `Breathe`, `Lotus`, `Gita widget`, `More` |
  | Breathe, choosing | Tap `Breathe` | `Even breath`, `Box breath`, `Om chant`, `3 min`, `5 min`, `10 min`, "If you feel dizzy…" |
  | Breathe, own length | `Minutes` = 7; then 0 or 61 | No length button is chosen and `Start` works; "Enter a number from 1 to 60." and `Start` is off |
  | Settings page | More → `Settings`; turn `Click sound` off, choose `Night`; go back and open the ⚙ on the Japa page | Every change is kept without a Save button; the ⚙ dialog shows the same values |
  | Settings, links | On that page tap `Reminders`, `Gita widget`, `Back up and restore` | Each opens its page, and Back returns to `Settings` |
  | Breathe, running | Tap `Start`, wait 5 s | `Breathe in`, then `Breathe out`; "… left"; the screen stays on (`dumpsys window`) |
  | Breathe, pausing | Tap `Pause`, then `Resume` | `Paused`; the time left doesn't move until `Resume` |
  | Breathe, background | While running, press Home and come back | `Paused` |
  | Breathe, Om | `Stop`, tap `Om chant`, `Start`, wait 5 s | `Chant Om` |
  | Breathe, end | Let a 3 minute session finish (slow, so maybe leave it out) | `Session complete`, `Done` |
  | Sankalpa, empty | Tap `Sankalpa` with no vows | "A sankalpa is a vow…", `New sankalpa` |
  | Sankalpa, no counts | Tap `New sankalpa` with no open count | "Make a count on the Japa page first…" |
  | Sankalpa, making | Choose a count, `Japa every day` = 2, `21 days`, an intention, `Begin today` | `Day 1 of 21`, the intention, `Today: 0 / 2`, `Kept: 0 · Missed: 0` |
  | Sankalpa, own length | `Days` = 33; then 0 or 366 | No length button is chosen; "Enter a number from 1 to 365." and `Begin today` is off |
  | Sankalpa, goal too small | Choose a count with a small goal | "This count locks at its goal…"; `Begin today` is off |
  | Sankalpa, counting | `Count now`, tap `+` twice, Back | `Today: 2 / 2, kept ✓`, `Kept: 1 · Missed: 0` |
  | Sankalpa, deleted count | Delete the count, open Sankalpa | "This count was deleted…", no `Count now` |
  | Sankalpa, ending | `End early`, `Cancel`; again, confirm | Asks first; then under `Past`: `Ended` |
  | Sankalpa, removing | `Remove`, confirm | The vow is gone |
  | Sankalpa, group | `New sankalpa`, choose a group under "Or a group…", `Begin today`, then `Count now` | "A group: japa on any of its counts adds up."; the group's page opens |
  | Sankalpa, group adds up | Add part of the amount on each of two of its counts | `Today: 108 / 108, kept ✓` |
  | Sankalpa, group deleted | Delete the group, keeping its counts | The dialog says its sankalpa ends; under `Past`: `Ended`, with the days kept |
  | Lotus, source | `Grows with: All japa`, choose a count, then a group; leave and come back | The petals are those of the choice, and it is remembered |
  | Lotus, source deleted | Delete the chosen count or group | `Grows with: All japa` |
  | Lotus, growing | Tap `Lotus`; add 108 to a count and look again | `Petals: n of 108` goes up by one, "Next petal…", `Your pond` |
  | Lotus, deleted count | Delete that count | The petals stay |
  | Reminders, days | Tap Saturday and Sunday off | The alarm in `dumpsys alarm` skips the weekend |
  | Reminders, own interval | `Every` 45 `min`; then 5 | "Times a day: 21, only from 6:00 AM to 9:00 PM"; "Choose from 10 minutes to 12 hours." |
  | Reminders, hours | `Until` before the first time | "Choose a time after 6:00 AM." and nothing changes |
  | Reminders, sankalpa | `For: Any japa`, choose the sankalpa, fire the alarm; do today's japa and fire it again | "Your sankalpa today", then no notification |
  | Reminders, sankalpa over | End the sankalpa | "This reminder doesn't come any more…", and its alarm sets no next one |
  | Backup | Back up, end a vow, restore | The vow is active again and the lotus has the same petals |
  | Upgrade | Install over a version from before these features | The counts are still there; Sankalpa and Lotus open |

  - A completed vow, a missed day and a golden flower need days to pass, so the smoke
    test can only reach them by changing the emulator's clock. Unit tests cover them.

## 2. To check by hand

- [ ] **On an iPhone.** CI only builds the iOS app; none of this has been run there:
  - back up to a file, restore it, and try a damaged file
  - reminders: allow and deny the permission, and see them arrive on the chosen days, repeating
    within their hours, and still coming after a day without opening the app
  - the screen stays on while counting, and can switch off again after leaving
  - the vibration for a tap, a full mala and a reached goal
  - malas, count Insights and the counter title
  - eyes-closed counting: the gestures, the swipe from the left edge to leave, how
    the pulse at 27, 54 and 81 differs from a tap, and its VoiceOver actions
  - Breathe: the pulse at each phase, the screen staying on, and Reduce Motion
  - Sankalpa: sharing a completed one
  - Lotus: how the flower and the pond look
- [ ] **On an Android phone, with the release build.** Everything so far ran on
  emulators. Install over the current release and check that the counts are still
  there, then try the volume keys, vibration and reminders overnight,
  including a repeating one: see how late they come, and that none comes at night.
  Make a backup first if the installed version has one.
  - Eyes-closed counting: how the pulse at 27, 54 and 81 feels next to the tap and
    the long pulse at 108, and its TalkBack actions.
  - Breathe: whether the pulses can be followed with eyes closed.

## 3. To release

- [x] **Second CI run.** All jobs passed twice in a row on `8edd389`
  ([first](https://github.com/shiva-vashi/Prana-App/actions/runs/51010835660),
  [second](https://github.com/shiva-vashi/Prana-App/actions/runs/51012461405)).
- [ ] **Pull request** from `improvements` to `main`. It needs one approval and a
  passing `verify`.
- [ ] **Decide which checks block a merge.** The `ios` and `e2e` jobs aren't
  required yet. See [branch protection](../ci/branch-protection.md).
- [ ] **Raise the version.** `appVersionName` is still `1.0.0`, which is already
  released. The App Release workflow refuses a version that doesn't match it.
- [ ] **Tell users about Android 12.** The app now needs Android 12 or newer.
  Phones on Android 7 to 11 get no more updates, so say it in the release notes.

## 4. Later

- [ ] Japa master page and group page:
  [designed, not built](japa-master-and-group-view.md).
- [ ] Scripture reader and panchang.
- [ ] iOS status bar icons ignore the in-app theme
  ([known issue](../architecture/11-risks.md#known-issues)).
- [ ] Other languages. **On hold by choice**, so don't start this without asking.

## Already done

| Improvement | Commit |
| --- | --- |
| Group reset unlocks finished counts | `abb4722` |
| Target SDK 36 for Google Play | `3a324ec` |
| Correct day after a time zone change | `2a90aff` |
| Back up and restore | `6fb0f51` |
| Malas, screen stays on, volume keys | `eeeaefa` |
| Insights for each count | `e40871f` |
| Full title on the counter | `05aade6` |
| Daily reminder | `d15c7c8` |
| iOS build in CI | `97e446b`, `311772b` |
| End-to-end tests in CI | `e60d83b`, `a772fe4`, `06401ac`, `708403e` |
| Android 12 or newer | `8edd389` |
