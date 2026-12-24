---
title: Testing guide
last_updated: 2026-12-23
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

`deployments/emulator/smoke-test.ps1` replaces the manual emulator pass. It
starts the `prana_pixel` emulator if needed, builds and installs the debug app,
then opens Home, and taps through the Japa list,
counter, row and sort menus, global settings, More
(reminders, privacy, about, licences) and a group with its Insights, and then through
the Settings page, Breathe, Silence, Sankalpa, Lotus, the reminders' choices, Home's shortcuts
and the home screen widget. After each step it
reads the screen and checks the expected texts.

| Where | What |
| --- | --- |
| `smoke-test.ps1` | The only one to run: finds the emulator, builds, installs, runs the steps and puts everything back |
| `smoke/*.ps1` | What the steps are made of: `device` (the emulator and adb), `reader`, `screen`, `app` (with its data), `actions`, `backup`, `counts`, `reminders`, `shortcuts`, `widget` |
| `smoke/steps/*.ps1` | The steps, one file for each part, and `shared.ps1` for what several parts use |

The files in `smoke/` do nothing by themselves; the script loads them before it touches the emulator.

```powershell
.\deployments\emulator\smoke-test.ps1
```

- `-SkipBuild` reuses the last debug APK.
- `-Part` runs only some parts, each on its own data: `Core`, `Settings`, `Breathe`,
  `Silence`, `Sankalpa`, `Lotus`, `Reminders`, `Shortcuts`,
  `Widget`. To run only those your change touches:

  ```powershell
  .\deployments\emulator\smoke-test.ps1 -SkipBuild -Part Breathe, Lotus
  ```

- `ScreenReader.java`, next to the script, reads the screen in about 0.1 seconds, where
  `uiautomator dump` takes 2, because it stays running. It also does the taps. The script builds it with `javac`
  (from `JAVA_HOME`, or else the PATH) and the newest SDK platform and build tools, into
  `deployments/emulator/out/reader/`, and runs it on the emulator. Nothing is installed.
- It turns the emulator's animations off, except while Breathe runs, and sets them back at the
  end, also after Ctrl+C. A run that was killed leaves them off: check them in Developer options.
- Most steps take about half a second. When they take several, the emulator is the slow part: close its window and start
  it again with `emulator -avd prana_pixel -no-snapshot-load`, because its graphics get slower after hours of use. Run
  nothing heavy beside the test, such as Gradle. On a slow emulator a Back pressed right after a dialog closed can have
  no effect, and the step fails with the old page still open.
- It talks only to the emulator (`emulator-NNNN` running `prana_pixel`), never
  to a phone, and finds adb through `sdk.dir` in `local.properties`.
- Each step prints PASS or FAIL. A failure lists the missing texts and what is
  on screen, saves a screenshot to `deployments/emulator/out/` (gitignored) and
  skips the rest. The crash log (`logcat -b crash`) must be empty at the end.
  The script exits 1 on any failure.
- It sets up its own data, so it doesn't matter what is in the debug app: it puts the app's data aside, starts every
  part with an empty app, and puts the data back at the end, also after a failed step or Ctrl+C. The data waits in
  `before-smoke.tar` in the app's own folder. If the run was killed, the next one says so and puts it back. Until then
  the app holds test data, and what you add to it is lost.
- `type` taps a field, waits until the keyboard is fully open (keys sent
  earlier can be lost), clears the field and types, and tries again (up to 3
  times) if the field doesn't hold exactly the typed text. It leaves the
  keyboard open unless it covers part of the dialog (read from
  `dumpsys window`); then it presses Back to hide it. A Back
  sent while the keyboard is still opening closes the dialog too, so the step
  then checks the field is still on screen and fails if it isn't.
- **Reminders:** it adds a reminder, allows notifications, turns repeating on and off, checks the
  alarm is set, fires it with the app open, which must show nothing, then with the app left, reads the
  notification and taps it to open the app,
  then removes the reminder and checks the alarm is gone. Each run first takes
  the debug app's notification permission back, so that the app asks for it.
  - Only the system may fire the alarm, so that step briefly runs adb as root.
    This works on the `google_apis` image the setup scripts install, not on a
    Play Store image.
  - It doesn't check that Android fires the alarm at the chosen time.
- **Malas and Insights:** it sets the count to 107, adds one and checks that a
  mala completes, then opens the count's Insights from the counter.
- **Icons:** on Home, the counter, the Japa list and its sort menu, a new sankalpa, the Breathe page and the page to choose shortcuts it
  checks that the controls have their names, and that no character such as "⚙" is read out for their icons.
- **Reset:** it resets that count from its row menu and brings the 108 back with Undo.
- **Volume keys and screen:** it turns "Count with volume keys" on, presses the
  real volume keys on the counter, and checks in `dumpsys window` that the app
  keeps the screen on there and lets go after leaving. It leaves "Keep screen on
  while counting" on and "Count with volume keys" off, their defaults.
- **Eyes closed:** it opens the dark mode, taps, presses volume up, swipes left,
  and leaves once by holding and once with Back. Vibrations can't be checked there.
- **Back up and restore:** it saves a backup through Android's file picker, adds
  one japa, restores the backup and checks that the old count is back. It then
  damages the file and checks that it is refused. The run deletes the file it made and no other.
  - The picker must be showing Downloads. It opens in the folder last used.
- **Settings page:** it changes the click sound and the theme, checks in a screenshot that the page, the cards and the
  switches have their colours in the light theme and at night, starts the app again, and
  checks that the ⚙ on the Japa page shows the same. Then it puts the defaults back and
  opens each link.
- **Breathe:** it checks the lengths it accepts, pauses and resumes, leaves the app and
  comes back to a pause, chants an Om through A, U, M and the rest with 21 seconds in all, checks
  that the choices are remembered, tries a box breath with 6 seconds for each side, and lets
  a half-minute session end by itself. Then it backs up, changes the choices, deletes a count and restores, and
  checks that the choices and Home's shortcut to the last count come back.
- **Sankalpa:** one with two actions, one of them removed and added again: the lengths it accepts, a reminder for it, a day ticked
  and unticked, a backup, ending it and restoring it.
- **Lotus:** it looks at a section up close, checks that the summary names only the colours, and 108 japa grow the pond. Correcting them to 0 takes them
  out again. It edits the total to
  10,692 and then 10,800, which clears the red section into a yellow flower, told only once.
  Then it goes back to the recorded japa, which stays when the count is deleted.
- **Reminder choices:** it turns off the day the alarm is due and checks in `dumpsys alarm`
  that it moves to the next one, then tries its own interval and hours.
- **Not covered:** a completed sankalpa, a missed day, ticking yesterday and a lamp in the pond need days to
  pass, so only unit tests cover them.
- **Group reset:** it finishes a count in the group, checks that it is locked and that a higher goal unlocks it,
  resets the group and checks that it can be counted again.
- **Widget:** it chooses the widget's buttons, checks them on the launcher, opens a section, Reminders and the last count
  from there, and takes a shortcut away in the app to see it leave the widget. It puts the pond on Home and checks that its
  section leaves the widget and that the widget's page says why. It also drags a section to the front.
  Last it drags the widget's edges on the launcher: at one cell its two buttons must be above each other, at two cells
  beside each other. Then the widget gets its old size back. Before these changes it saves a backup; at the end it also
  changes the order on Home, restores the backup, and checks that the widget's buttons, the order of its sections and
  that of Home's shortcuts come back. That a widget added after a restore gets the buttons left over is only in the
  unit tests. Larger grids and a turned phone are only in the unit tests.
  Add the debug app's widget to the launcher's first page by hand once; without it this part fails and says so.
- **Shortcuts:** it touches and holds one, checks that the groups start closed, opens and closes one, changes the
  order with the arrows and by dragging, adds up to the limit of five, opens one, and hides and shows the row in Settings.
- **Home's shortcuts:** every part starts with the first ones, as in a new app. The widget's size is put back at the end.
- **Groups from the counter:** it makes a group from the counter's settings, closes the app the way the system does while
  its form is open, and checks that the form comes back with what was typed. Then the counter shows the group, until the
  count is taken out of it.
- **Silence:** it refuses 0 minutes, starts a sitting, taps for a thought and ends early. It changes the form with the
  − and + buttons and a note, closes the app the way the system does, and checks that the form comes back. It saves the
  form, checks that the next sitting starts with an empty one and discards that, and deletes the saved sitting in the
  insights. The bell is only in the unit tests.
- To add a check, add a row to its part's file in `deployments/emulator/smoke/steps/`: an action (`tap`, `back`, `key`, `type`,
  `fill` for a field on a page, `menuFor`, `switch`, `run`, `none`) and the texts expected afterwards (`=` for an exact
  match, otherwise a substring). `Absent`, `Checked`, `Unchecked`, `Enabled` and `Disabled`
  take labels too, and `Timeout` gives a slow step more seconds.

## Instrumented end-to-end tests

`androidApp/src/androidTest/kotlin/com/shivavashi/prana/AppEndToEndTest.kt`
drives the real debug app on a device with `createAndroidComposeRule` on
`MainActivity`. Each test opens Japa from Home first, states its expected
results in comments and covers one flow: Home with its tiles, the lotus and a breathing session, the
list screen (empty state, then list and Sort), a new count
incremented to 1, the counter settings dialog, the row menu with delete and
undo, malas (107 beads, then one tap for the first mala) with the count's
Insights, eyes-closed counting (its gestures, and leaving by holding and by system
back), the sort menu, global settings (the defaults hint, exactly, with no
backslash), More with Privacy, About and Licences, the Reminders page
(off on a new install), and a group with target
1,000 (`0 / 1,000 japa`, its menu, Insights `0% done · 1,000 to go`, then
delete with Keep counts).

Start the `prana_pixel` emulator, then run them against it only. Set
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

Excluded from the number, because there is nothing of ours to test:

- SQLDelight-generated code (`*Queries`, `*Entity`, `PranaDatabase`, `PranaDatabaseImpl`)
- Compose-generated resources (`pranaapp.*.generated.resources` and
  `com.shivavashi.prana.*generated.resources`)
- `MainActivity` and `PranaApplication` (OS entry points)
- `:core:testing` (test fakes)

Exclusions live in the root `build.gradle.kts`. App-module unit tests run on the
debug variant only, since its Compose UI tests need the debug test manifest.

## What to test where

| Layer | Approach |
| --- | --- |
| Model (`GroupProgress`, `GroupShare`, `vowProgress`, `CountChange`) | Plain unit tests on pure functions |
| Use cases | Use `FakeCountsRepository`, `FakeGroupsRepository` and the other fakes from `:core:testing` |
| Repositories | Real SQLDelight schema on an in-memory JDBC SQLite driver |
| ViewModels | Fakes + a test dispatcher; collect `state` as an open page does (`launchIn`), then assert on it after each intent. `Readers` from `:core:testing` tells whether a closed page still reads. For what comes back after the system closed the app, make a second ViewModel with the same `SavedStateHandle`, or use `StateRestorationTester` for a composable |
| Screens and dialogs | Robolectric Compose tests (`CounterScreensTest`, `ListDialogsTest`, `CounterDialogsTest`, `GroupInsightsTest`, `CountInsightsTest`, `MoreScreensTest`, `ReminderTest`, `SettingsScreenTest`, `DesignSystemTest`, `PranaIconsTest`, `ControlsTest`, `ColorTest` (easy to read in both themes), `BreathScreenTest`, `SankalpaScreensTest`, `LotusScreensTest`, `SilenceScreensTest`) |
| A page with two ViewModels | The page's host with both ViewModels over fakes, for what they do together: closing a dialog and saving, one message for the errors of both (`CounterPageTest`, `SilencePageTest`) |
| Whole app | `AppNavigationTest`: real Koin graph and SQLite, driven through navigation from Home |
| Look | Roborazzi screenshots (`CounterScreenshotsTest`, `BreathScreenshotsTest`, `SankalpaScreenshotsTest`, `LotusScreenshotsTest`, `SilenceScreenshotsTest`) |

## Conventions

- Test names describe behavior: `` `adjust never goes below zero` ``.
- Cover the error path: make the fake return `Outcome.Failure` and assert the UI error.
- Screenshot failures write `*_actual.png` and `*_compare.png` (gitignored). Re-record only for intended UI changes.

Your full test-writing standard: `D:\Prompts\Coding\unit-tests.prompt.md`.
