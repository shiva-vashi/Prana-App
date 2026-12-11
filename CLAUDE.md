# Instructions for Claude

## Running the app on devices

- **Emulator first, always.** Before anything goes to a phone, install it on the
  `prana_pixel` emulator, launch it, check for crashes (`adb logcat -b crash`)
  and walk the screens the change touches.
- **Phones get the release build only.** Build with
  `.\gradlew.bat :androidApp:assembleRelease` and install
  `androidApp/build/outputs/apk/release/androidApp-release.apk`
  (package `com.shivavashi.prana`). Never install the debug build
  (`com.shivavashi.prana.dev`) on a phone.
- The user's phone is paired for wireless debugging; find its connect port with
  `adb mdns services`.
