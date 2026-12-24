# Instructions for Claude

## Running the app on devices

- **Nothing goes to the user's phone unless they explicitly ask for it.** No installs, files, settings
  or other adb commands that change it, not even the release build after the emulator check passes. Finished work
  is not a request, and one request covers that one time only. If in doubt, ask.
- **Emulator first, always.** Before anything goes to a phone, install it on the
  `prana_pixel` emulator, launch it, check for crashes (`adb logcat -b crash`)
  and walk the screens the change touches.
- **Pin every install to the emulator.** The phone stays paired over wireless
  debugging, so an install with no target can land on it. Before any install,
  boot `prana_pixel`, wait for `sys.boot_completed`, run `adb devices` and
  confirm the `emulator-XXXX` serial. Then target it explicitly:
  `$env:ANDROID_SERIAL = "emulator-5554"` for Gradle, `adb -s emulator-5554`
  for adb. If no emulator serial is listed, stop: don't install.
- **Phones get the release build only.** Build with
  `.\gradlew.bat :androidApp:assembleRelease` and install
  `androidApp/build/outputs/apk/release/androidApp-release.apk`
  (package `com.shivavashi.prana`). Never install the debug build
  (`com.shivavashi.prana.dev`) on a phone.
- The user's phone is paired for wireless debugging; find its connect port with
  `adb mdns services`.

## Smoke tests

- **Every UX change comes with smoke test steps.** When you change what the user sees or does,
  add or update the steps for it in `deployments/emulator/smoke/steps/`, in the same piece of
  work, and update `docs/guides/testing.md` to match.
- **Always start with a fresh emulator.** Every smoke test closes the emulator and starts it again with
  `-no-snapshot-load`. `smoke-test.ps1` does this itself: don't take it out or work around it.
- **Always show the run in the Terminal panel**, so the user can follow each step. Never run a smoke test hidden in the
  background.
- Run only the parts your change touches, on the emulator:
  `.\deployments\emulator\smoke-test.ps1 -Part Shortcuts, Widget`.
