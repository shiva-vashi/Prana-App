---
title: Testing guide
last_updated: 2026-12-29
---

# Testing guide

[Docs](../README.md) › Guides › Testing

## Run tests

| What | Command |
| --- | --- |
| All unit tests | `.\gradlew.bat testAndroidHostTest :androidApp:testDebugUnitTest` |
| One module | `.\gradlew.bat :core:data:testAndroidHostTest` |
| Merged coverage report | `.\gradlew.bat :koverHtmlReport` → `build/reports/kover/html/index.html` |
| Coverage gate (90% lines) | `.\gradlew.bat :koverVerify` |
| Verify screenshots | `.\gradlew.bat verifyRoborazziAndroidHostTest` |
| Re-record screenshots (local preview only) | `.\gradlew.bat recordRoborazziAndroidHostTest` |
| Instrumented tests (emulator) | `$env:ANDROID_SERIAL = "emulator-5554"; .\gradlew.bat :androidApp:connectedDebugAndroidTest` |
| Lint and static analysis | `.\gradlew.bat ktlintCheck detekt :androidApp:lintDebug` |

Plain `test` runs only the tests of `:androidApp`: the shared modules have `testAndroidHostTest` instead.
In CI `koverXmlReport` runs those of every module.

Reports land in each module's `build/reports/`.

## iOS

There are no iOS tests. CI's `ios` job builds the app for the Simulator. The
shared Kotlin code also compiles on Windows and Linux, which catches most iOS
mistakes before pushing (linking and the Swift app still need macOS):

```bash
./gradlew compileKotlinIosSimulatorArm64 compileKotlinIosArm64
```

## Emulator smoke test

`deployments/emulator/smoke-test.ps1` starts the `prana_pixel` emulator afresh, builds and installs the debug app, taps
through it and checks the texts on screen after each step. It talks only to the emulator, never to a phone.

```powershell
.\deployments\emulator\smoke-test.ps1
```

`-SkipBuild` reuses the last debug APK. `-Part` runs only the parts your change touches, each on its own data:

```powershell
.\deployments\emulator\smoke-test.ps1 -SkipBuild -Part Breathe, Lotus
```

| Part | Covers |
| --- | --- |
| `Backups` | The two files in `smoke/backups/`: `test-data.json` has data of every kind, and `empty.json` clears it all again |
| `Cleanup` | Japa insights with a deleted count in them, restoring that count, erasing only the silences, erasing everything |
| `Core` | Home, the Japa list, its row and sort menus, the counter, malas, a number of eight digits, Insights, reset with Undo, Undo going away by itself, screen kept on, eyes-closed counting and that locking the phone ends it, hiding its button, groups and their reset, a group made from the counter (its form survives the system closing the app), global settings, More, a reminder that fires and is removed, backup and restore, a damaged backup |
| `Links` | A group from a shared link, asked for once also when the app is reopened from Recents, also with a full stop after it, its percentage in Insights, reaching its target, a count that locks once its counter is left for the group's page |
| `Settings` | Click sound and theme, colours in light and dark, that the ⚙ on the Japa page shows the same, and each link |
| `Breathe` | Lengths, pause and resume, leaving the app, an Om, a box breath, a session that ends by itself, choices kept, also through a backup |
| `Silence` | Lengths, a tapped thought, ending early, the form (it survives the system closing the app), deleting a sitting, tapping the bell's notification, which stops the vibration and opens the form |
| `Sankalpa` | Actions, lengths, the two pages of the form, the three tabs, opening and closing a card, editing one and leaving that without saving, a reminder, ticking and unticking, backup, ending and removing with Undo, restoring; one every week, one every month, one that starts tomorrow and is removed before that, one by a date, a number added by hand until it is complete, and a number that counts japa, also after an edit to another unit and back |
| `Lotus` | A section up close, the summary, growing, correcting to 0, editing the total, a section clearing, a colour from the summary's shortcut |
| `Reminders` | Days, interval and hours, Save and Cancel, removing with Undo; the alarm is checked in `dumpsys alarm` |
| `Shortcuts` | Groups that open and close, order by dragging, taking one away by its tick, the limit of five, opening one, hiding the row; Deleted counts, Clean up data, and Breathe with the last rhythm |
| `Widget` | Choosing and ordering buttons, Home's shortcuts between sections, opening pages from the launcher, sections left out for Home's shortcuts, resizing, backup and restore |

**Not covered**, only in unit tests: undoing a reset after the count locked, the longest chart, a sankalpa on its later first day, a last day that passes while the form is open, a missed day, ticking yesterday, results kept through an edit, a lamp in the pond, the pond's edge on a turned phone, larger widget
grids, a turned phone, and a widget added after a restore. Vibrations other than the bell's, its sound, and whether Android fires
an alarm at the chosen time, aren't checked at all.

### What to know

- **A fresh emulator every time:** the script closes `prana_pixel` if it is running and starts it with `-no-snapshot-load`,
  because one that has run for a while gets slow and steps then fail for no reason.
- **The debug app's data on the emulator is cleared** and not put back. For something to look at, restore `test-data.json`
  in the app.
- **The backup files** in `deployments/emulator/smoke/backups/` must have everything a backup can hold. When the format
  changes, `SmokeBackupsTest` fails until both are updated. Reminders aren't in backups; each part clears them itself.
- **Animations** are off during a run. A killed run leaves them off: check them in Developer options.
- **Widget** adds the debug app's widget to the launcher if it isn't there. The launcher's first page needs room for it.
- **Backups:** these steps need Android's file picker to show Downloads. It opens in the folder last used.
- **Reminders** briefly run adb as root. That works on the `google_apis` image the setup scripts install, not on a Play Store image.
  The `Reminders` part takes the "Alarms & reminders" permission away, so the note about late reminders shows, and puts it back at
  the end. A killed run leaves it off: `adb -s emulator-5554 shell appops set --uid com.shivavashi.prana.dev SCHEDULE_EXACT_ALARM default`.
- **Slow steps** usually mean a busy computer: run nothing heavy beside the test. On a slow emulator a Back right after a dialog closed can have no effect.
- **A failure** lists the missing texts and what is on screen, saves a screenshot to `deployments/emulator/out/` (gitignored),
  skips the rest and exits 1. The crash log must be empty at the end.
- **How long it took:** the last lines have the start, the end and the duration, with the emulator's start and the build, also
  after a failed step. A run that can't start, such as when the build fails, or that is stopped with Ctrl+C has none.

### Adding a step

Add a row to the part's file in `deployments/emulator/smoke/steps/`: an action (`tap`, `back`, `key`, `type`, `fill` for a field
on a page, `menuFor`, `switch`, `run`, `none`) and the texts expected afterwards (`=` for an exact match, otherwise a
substring). `Absent`, `Checked`, `Unchecked`, `Enabled` and `Disabled` take labels too, and `Timeout` gives a slow step more
seconds. `steps/shared.ps1` has what several parts use; the other files in `smoke/` are the helpers, which do nothing by themselves.

## Instrumented end-to-end tests

`androidApp/src/androidTest/kotlin/com/shivavashi/prana/AppEndToEndTest.kt`
drives the real debug app through its main flows, one for each test, starting from Home.

[Start the `prana_pixel` emulator](setup-windows.md#35-start-the-emulator), then run them against it only. Set
`ANDROID_SERIAL` so a paired phone is never used:

```powershell
$env:ANDROID_SERIAL = "emulator-5554"; .\gradlew.bat :androidApp:connectedDebugAndroidTest
```

- One test: add
  `"-Pandroid.testInstrumentationRunnerArguments.class=com.shivavashi.prana.AppEndToEndTest#<test>"`.
- Every test starts from a clean install: the AndroidX Test Orchestrator runs
  each test in its own process with `clearPackageData`, so the tests need no
  existing data. This also wipes the debug app's data on the emulator.
- The report lands in `androidApp/build/reports/androidTests/connected/`.
- Use `menuItem(...)` for dropdown items: it matches only text inside the open
  popup, not the same text elsewhere (for example the row's swipe "Delete").
- CI runs them too: the `e2e` job in `.github/workflows/pr.yml` starts an
  emulator on API 37.2 (Android 17, the target). When it fails, its report and logs are
  attached to the run as `e2e-reports`. API 31, the oldest supported version,
  isn't tested in CI.

## Screenshot baselines

CI verifies screenshots on Linux. Text anti-aliasing differs slightly between Linux,
Windows and macOS (about 0.01% of pixels), so the comparison allows up to 0.1% of
pixels to differ (`CHANGE_THRESHOLD` in `CounterScreenshotsTest`). Baselines from any
OS therefore verify on any other, while a real UI change still fails.

To update baselines after an intended UI change, run the **Record screenshots**
workflow (`.github/workflows/record-screenshots.yml`) from the Actions tab on your
branch. It records on Ubuntu, commits the PNGs back to the branch, and re-runs the
PR workflow on that commit so the required `tests` check updates.

## Coverage

The root project merges coverage from every module, so code that one module's
tests exercise in another counts. The build fails below **90% line coverage**
(`:koverVerify`, run in the PR, App Release and Code Release workflows).

Coverage is about 99% of lines. Measure it together with `verifyRoborazziAndroidHostTest`, as CI does: without the
screenshots, some drawing code never runs and the number comes out lower.

Generated code (SQLDelight and Compose resources), `MainActivity`, `PranaApplication` and `:core:testing` are left out.

Exclusions live in the root `build.gradle.kts`. App-module unit tests run on the
debug variant only, since its Compose UI tests need the debug test manifest.

## What to test where

| Layer | Approach |
| --- | --- |
| Model (`GroupProgress`, `GroupShare`, `vowProgress`, `CountChange`) | Plain unit tests on pure functions |
| Use cases | Use `FakeCountsRepository`, `FakeGroupsRepository` and the other fakes from `:core:testing` |
| Repositories | Real SQLDelight schema on an in-memory JDBC SQLite driver |
| ViewModels | Fakes + a test dispatcher; collect `state` as an open page does (`launchIn`), then assert on it after each intent. `Readers` from `:core:testing` tells whether a closed page still reads. For what comes back after the system closed the app, make a second ViewModel with the same `SavedStateHandle`, or use `StateRestorationTester` for a composable |
| Screens and dialogs | Robolectric Compose tests (`*ScreenTest`, `*ScreensTest`, `*DialogsTest` and the like) |
| A page with two ViewModels | The page's host with both ViewModels over fakes, for what they do together: closing a dialog and saving, one message for the errors of both (`CounterPageTest`, `SilencePageTest`) |
| Whole app | `AppNavigationTest`: real Koin graph and SQLite, driven through navigation from Home |
| Look | Roborazzi screenshots (`*ScreenshotsTest`) |

## Conventions

- Test names describe behavior: `` `adjust never goes below zero` ``.
- Cover the error path: make the fake return `Outcome.Failure` and assert the UI error.
- Screenshot failures write `*_actual.png` and `*_compare.png` (gitignored). Re-record only for intended UI changes.

Your full test-writing standard: `D:\Prompts\Coding\unit-tests.prompt.md`.
