---
title: Pending items
last_updated: 2026-12-24
---

# Pending items

[Docs](../README.md) › Pending items

What is left to do for version 1.1.0 and later. Delete an item in the commit that finishes it.

## 1. To build

- [ ] **Startup profile, generated.** **Decision needed:** it would cover far more than rules written by hand, but needs
  two new build-only packages, the `androidx.baselineprofile` plugin and `androidx.benchmark:benchmark-macro-junit4`.
- [ ] **The last smoke checks.** `deployments/emulator/smoke-test.ps1` covers the new
  features, except for this, which needs an emulator in a certain state:
  - Install over a version from before these features: the counts are still there, and
    Sankalpa and Lotus open. Over a build with a japa sankalpa, it is now one action.
- [ ] **The database upgrade on Android 12.** The migration that rebuilds two tables (`21.sqm`) was tried only on an
  Android 17 emulator. Android 12 has an older SQLite: install over an older version there, and check the counts and groups.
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
    the pulse at 27, 54 and 81 differs from a tap, its VoiceOver actions, and that
    locking the phone ends it
  - Breathe: the pulse at each phase, the screen staying on, and Reduce Motion
  - Sankalpa: sharing a completed one
  - Silence: the bell with the app open, with the phone locked and on silent, and reminders still coming
  - Lotus: how the pond and its summary look, pinching and dragging, a section clearing, and Reduce Motion
- [ ] **On an Android phone, with the release build.** Everything so far ran on
  emulators. Install over the current release and check that the counts are still
  there, then try vibration and reminders overnight,
  including a repeating one: see how late they come, and that none comes at night.
  Make a backup first if the installed version has one.
  - Eyes-closed counting: how the pulse at 27, 54 and 81 feels next to the tap and
    the long pulse at 108, and its TalkBack actions.
  - Breathe: whether the pulses can be followed with eyes closed.
  - Silence: how the bell sounds, whether it is on time with the phone locked, and only vibrates on silent.
    Whether the pulse for a tapped thought can be felt with eyes closed.

## 3. To release

- [ ] **Decide whether `ios` blocks a merge.** `e2e` now does; the `ios` job isn't
  required yet.
- [ ] **Build the release again.** The `v1.1.0` draft on GitHub was built before counting with the volume keys was removed,
  so its `.aab` and notes still have it. Don't upload it. Merge `stage` into `main`, delete the draft and run App Release.
- [ ] **Check the live privacy policy** after that merge: it should say 24 December 2026 and not name the volume keys.
- [ ] **Publish on Google Play.** Follow the
  [guide](../release/google-play/publish-to-google-play.md), and settle two things first: the signing key, and whether
  Google wants an organization account (Step 1). **Don't release to users before the listing is live**: Share Prana and
  Check for updates already open the Play page.
- [ ] **Add the Google Play link** to `docs/g.html` and `README.md`, once the listing is live and not before.

## 4. Later

- [ ] Scripture reader and panchang.
- [ ] iOS status bar icons ignore the in-app theme
  ([known issue](architecture.md#known-issues)).
- [ ] A native speaker reads the Hindi and Telugu texts, the health note above all. Do this before the release.
- [ ] More languages. Ask before starting one.
