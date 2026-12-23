---
title: Pending items
last_updated: 2026-12-23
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
  - `:core:analytics` holds only `CrashReporter`, with no real vendor behind it (crash reports are in `:feature:crash`).
    Removing the module also means moving the `AppLogger` binding back to `commonModule` and updating
    `settings.gradle.kts`, `build.gradle.kts`, `composeApp/build.gradle.kts` and the architecture pages.
  - `groupMemberEntity.baseline` is always 0. Removing it needs a migration, and
    backup files contain it, so files made before the change must still restore.
  - `docs/plan/implementation-plan.md` describes the first design. Mark it as
    history or remove it.
  - **Done when:** the technical debt list in
    [Risks](../architecture/11-risks.md) matches the code, and all checks pass.
- [ ] **The last smoke checks.** `deployments/emulator/smoke-test.ps1` covers the new
  features, except for this, which needs an emulator in a certain state:
  - Install over a version from before these features: the counts are still there, and
    Sankalpa and Lotus open. Over a build with a japa sankalpa, it is now one action.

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
  - Silence: the bell with the app open, with the phone locked and on silent, and reminders still coming
  - Lotus: how the pond and its summary look, pinching and dragging, a section clearing, and Reduce Motion
- [ ] **On an Android phone, with the release build.** Everything so far ran on
  emulators. Install over the current release and check that the counts are still
  there, then try the volume keys, vibration and reminders overnight,
  including a repeating one: see how late they come, and that none comes at night.
  Make a backup first if the installed version has one.
  - Eyes-closed counting: how the pulse at 27, 54 and 81 feels next to the tap and
    the long pulse at 108, and its TalkBack actions.
  - Breathe: whether the pulses can be followed with eyes closed.
  - Silence: how the bell sounds, whether it is on time with the phone locked, and only vibrates on silent.
    Whether the pulse for a tapped thought can be felt with eyes closed.

## 3. To release

- [x] **Second CI run.** All jobs passed twice in a row on `8edd389`
  ([first](https://github.com/shiva-vashi/Prana-App/actions/runs/51010835660),
  [second](https://github.com/shiva-vashi/Prana-App/actions/runs/51012461405)).
- [ ] **Pull request** from `improvements` to `main`. It needs no approval, but a
  passing `verify`.
- [ ] **Decide which checks block a merge.** The `ios` and `e2e` jobs aren't
  required yet.
- [x] **Raise the version.** `appVersionName` is now `1.1.0`.
- [x] **Tell users about Android 12.** It is in the changelog and in the Play
  [release notes](../release/google-play/store-listing.md#release-notes-max-500).
- [x] **Texts Google Play asks for.** The health note is in the store text and on the About page, and the privacy
  policy says how long data is kept and how it is protected.
- [ ] **Publish on Google Play.** Follow the
  [guide](../release/google-play/publish-to-google-play.md), and settle two things first: the signing key, and whether
  Google wants an organization account (Step 1).
- [x] **Point the app at Google Play.** On Android, Share Prana and Check for updates open the Play
  page. The iOS app has no store page and still opens GitHub. **Don't run App Release for users
  before the listing is live**, or both links lead to a missing page.
- [ ] **Switch the rest to Google Play**, once the listing is live and not before:
  - The download links in `docs/g.html` and `README.md`.
  - App Release stops publishing `Prana.apk` and the `.aab` on GitHub, and Code Release's notes
    stop pointing there.

## 4. Later

- [x] Japa master page and group page: built, see the
  [design](japa-master-and-group-view.md).
- [ ] Scripture reader and panchang.
- [ ] iOS status bar icons ignore the in-app theme
  ([known issue](../architecture/11-risks.md#known-issues)).
- [x] Hindi and Telugu, in the app and the store listing.
- [ ] A native speaker reads the Hindi and Telugu texts, the health note above all. Do this before the release.
- [ ] More languages. Ask before starting one.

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
