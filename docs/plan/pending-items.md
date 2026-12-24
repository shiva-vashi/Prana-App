---
title: Pending items
last_updated: 2026-12-23
---

# Pending items

[Docs](../README.md) › Plan › Pending items

What is left from the December 2026 improvements. Most of the work is in `main`, up to `e3d23fe`
([pull request 27](https://github.com/shiva-vashi/Prana-App/pull/27)). What came after it, from `c31f068` on (the split smoke
test, the startup profile and these documents), is only on the `improvements` branch. None of it is in a release yet. Tick an item off
in the commit that finishes it, and delete this file when nothing is left.

## 1. To build

- [x] **Startup profile, by hand.** `androidApp/src/main/baseline-prof.txt` now covers Home, on which the app opens, and
  every rule matches a method in the release build. Cold starts on the emulator were no clearly faster than before: they
  vary by more than any difference. They weren't measured on a phone.
- [ ] **Startup profile, generated.** **Decision needed:** it would cover far more than rules written by hand, but needs
  two new build-only packages, the `androidx.baselineprofile` plugin and `androidx.benchmark:benchmark-macro-junit4`.
- [x] **Clean up unused code and old docs.** The first designs are marked as history, and the technical debt list in
  [Risks](../architecture/11-risks.md) matches the code.
- [ ] **The last smoke checks.** `deployments/emulator/smoke-test.ps1` covers the new
  features, except for this, which needs an emulator in a certain state:
  - Install over a version from before these features: the counts are still there, and
    Sankalpa and Lotus open. Over a build with a japa sankalpa, it is now one action.
- [ ] **The database upgrade on Android 12.** The migration that rebuilds two tables (`21.sqm`) was tried only on an
  Android 17 emulator. Android 12 has an older SQLite: install over an older version there, and check the counts and groups.
- [ ] **New screenshots.** Those in `docs/screenshots`, which the README shows, and those of the Google Play listing still
  have the old text characters and emoji as icons, such as "⚙" and "📿", instead of the drawn ones, and the look from before the restyle.
- [ ] **Automated tests on iOS.** There are none. Put off, because the iOS app isn't urgent.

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
- [x] **Pull request** from `improvements` to `main`: merged, up to `1534692`.
- [x] **Pull request for the cleanup after it:**
  [pull request 27](https://github.com/shiva-vashi/Prana-App/pull/27), merged, up to `e3d23fe`.
- [ ] **Pull request for the rest**, from `c31f068` on. It needs no approval, but passing `static`, `tests`, `lint` and `e2e` checks.
- [ ] **Decide whether `ios` blocks a merge.** `e2e` now does; the `ios` job isn't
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
