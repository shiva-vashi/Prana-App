<p align="center">
  <img src="docs/release/google-play/play-icon-512.png" width="112" alt="Prana app icon">
</p>

<h1 align="center">Prana</h1>

<p align="center">
  A free, open-source japa (mantra) counter for Android and iOS.<br>
  No ads, no account, your counts stay on your phone.
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/github/license/shiva-vashi/Prana-App" alt="MIT license"></a>
  <a href="https://github.com/shiva-vashi/Prana-App/actions/workflows/pr.yml"><img src="https://github.com/shiva-vashi/Prana-App/actions/workflows/pr.yml/badge.svg?branch=main" alt="CI"></a>
  <img src="https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin Multiplatform">
  <img src="https://img.shields.io/badge/Compose-Multiplatform-4285F4?logo=jetpackcompose&logoColor=white" alt="Compose Multiplatform">
  <img src="https://img.shields.io/badge/platform-Android%20%7C%20iOS-3DDC84" alt="Android and iOS">
  <a href="https://github.com/shiva-vashi/Prana-App/stargazers"><img src="https://img.shields.io/github/stars/shiva-vashi/Prana-App?style=social" alt="GitHub stars"></a>
</p>

<p align="center">
  <img src="docs/screenshots/home/home.png" width="150" alt="Home page with a row of shortcuts and a tile for each section">
  <img src="docs/screenshots/japa/list.png" width="150" alt="Japa list with a group and two counts">
  <img src="docs/screenshots/japa/counter_dark.png" width="150" alt="Counter with the big + pad and malas, dark theme">
  <img src="docs/screenshots/japa/eyes_closed.png" width="150" alt="Counting with eyes closed: a black screen with a hint to tap anywhere">
  <img src="docs/screenshots/sankalpa/sankalpa.png" width="150" alt="A sankalpa on day 12 of 40, with its daily actions to tick">
</p>
<p align="center">
  <img src="docs/screenshots/lotus/pond_full.png" width="150" alt="The lotus pond: red, yellow, blue and violet lotuses on clear water, with koi between them">
  <img src="docs/screenshots/silence/running.png" width="150" alt="A silence counting down on a near-black screen">
  <img src="docs/screenshots/silence/form.png" width="150" alt="After the bell: when thoughts came on a ring of beads, how many thoughts came and how often you tried to regain calm">
  <img src="docs/screenshots/silence/insights.png" width="150" alt="Silence insights: thoughts per 10 minutes over 360 days, with streaks">
  <img src="docs/screenshots/breathe/running.png" width="150" alt="Breathing timer with its guiding circle">
</p>
<p align="center">
  <img src="docs/screenshots/widget/small.png" width="250" alt="The widget at a small size: nine buttons in three rows">
  <img src="docs/screenshots/widget/wide.png" width="250" alt="The widget across the screen: its buttons in two rows">
  <img src="docs/screenshots/widget/large.png" width="250" alt="The widget at a large size, with room for the full names">
</p>

## Features

- **Home page** with a tile for each section, today's japa, the sankalpa actions left, and up to 5 shortcuts of your choice
- **Japa counter** with large tap targets, classic and big +/- layouts
- **Malas of 108** shown as you count, with a stronger vibration for each one
- **Easier counting:** the screen stays on, and on Android the volume keys can
  count (off by default)
- **Count with eyes closed:** a dark full screen where you tap anywhere, with a
  pulse at each quarter of a mala
- **Multiple counts and groups** to track different mantras side by side
- **Insights** on your practice over time: per group, and per count with streaks
  and your best day
- **Sankalpa:** choose what to do every day and tick it off, for 21, 40, 108 or any number of days up to a year
- **Lotus pond:** every mala is a red lotus, and 100 lotuses become one of the next colour: yellow, blue and violet; zoom in, or read the summary
- **Breath and Om timer** with a guiding circle: even, box or Om breathing for
  3, 5, 10 or your own number of minutes
- **Silence:** sit until the bell, tap when a thought comes, then see when they
  came on a ring of beads, and your calm over 30, 90 or 360 days
- **Reminders** at the times and on the days you choose, once or every so many minutes, for japa or a sankalpa
- **Crash reports** that stay on the phone unless you send them
- **Android widget** that opens the sections you choose, and the shortcuts you have on Home, with one tap
- **In English, Hindi and Telugu**
- **Light and dark themes**, and every setting on one page under More
- **Backup and restore** to a file you choose, with no permission or account
- **Offline and private:** everything is stored locally with SQLDelight

Coming next: a scripture reader and a regional calendar (panchang).

## Download

Grab the latest `Prana.apk` from
**[Releases](https://github.com/shiva-vashi/Prana-App/releases/latest)**, or
build it yourself (see [Getting started](#getting-started)).
Step-by-step: [install on your phone](docs/setup/install-on-phone.md).

On iPhone, there's no App Store build yet: install it from Xcode with a free
Apple ID, see [install on your iPhone](docs/setup/install-on-iphone.md).

## Why this repo is worth a look for developers

Prana is built on **Kotlin Multiplatform + Compose Multiplatform**. The same
shared UI and logic run on Android and on iPhone; only small platform pieces
(database driver, sharing, reminders) are written per platform.

The foundation is a modular KMP architecture with the Japa Counter vertical
slice, a full test pyramid (unit, Roborazzi screenshot, instrumented
end-to-end and an emulator smoke test), a 90% coverage gate, CI, an
R8-hardened signed release, and **App Release** / **Code Release** workflows
started from GitHub Actions. A new section is a new `:feature:*` module plus
one Home tile and one route, as `:feature:lotus` did.

## Getting started

Windows:

```powershell
pwsh -ExecutionPolicy Bypass -File .\deployments\setup\setup.ps1
```

macOS (Android and iOS):

```sh
./deployments/setup/setup.sh
```

Full instructions: [docs/setup/setup.md](docs/setup/setup.md) (Windows) and
[docs/setup/macos-setup.md](docs/setup/macos-setup.md) (macOS).

## Documentation

All guides are listed in **[docs/README.md](docs/README.md)**. The most used:

| Doc | What |
| --- | --- |
| [docs/setup/setup.md](docs/setup/setup.md) | Windows: toolchain install, build, run on device/emulator |
| [docs/setup/macos-setup.md](docs/setup/macos-setup.md) | macOS: Xcode, JDK, build, run on the iOS Simulator or iPhone |
| [docs/setup/install-on-phone.md](docs/setup/install-on-phone.md) | Install the app on your own Android phone (USB or Wi-Fi) |
| [docs/setup/install-on-iphone.md](docs/setup/install-on-iphone.md) | Install the app on your own iPhone with a free Apple ID |
| [docs/guides/testing.md](docs/guides/testing.md) | Running and writing tests |
| [CHANGELOG.md](CHANGELOG.md) | Release history (SemVer, Conventional Commits) |

## Project layout

| Path | What |
| --- | --- |
| `androidApp/` | Android app shell: `MainActivity`, `PranaApplication`, manifest, icons, signing and build types |
| `composeApp/` | Shared app library: iOS entry point, Home page, navigation, DI graph |
| `feature/counter/` | Japa counter: count list, counter, groups, insights |
| `feature/reminder/` | Reminders page (talks to the phone through `ReminderController`) |
| `feature/settings/` | More, Settings, About, Privacy and Licences pages |
| `feature/backup/` | Back up to a file and restore from it |
| `feature/breath/` | Breath and Om timer |
| `feature/silence/` | Timed silence with its form and insights |
| `feature/sankalpa/` | Sankalpas: vows of daily actions |
| `feature/lotus/` | The lotus pond that grows with japa |
| `feature/crash/` | Crash reports that the user can read, send or delete |
| `feature/widget/` | Android home screen widget with shortcuts |
| `feature/shortcuts/` | The shortcuts on Home and the page to choose them |
| `core/model`, `core/domain` | Data classes, repository interfaces, use cases |
| `core/data`, `core/database` | SQLDelight schema and repository implementations |
| `core/common`, `core/designsystem`, `core/testing` | Errors, dispatchers and logging, theme, test fakes |
| `build-logic/` | Gradle convention plugins (`prana.*`) |
| `iosApp/` | Xcode project that hosts the shared app on iPhone |
| `deployments/` | Setup scripts, phone-install script and the emulator smoke test |
| `docs/` | Architecture, guides, reference, operations, README screenshots (index: [docs/README.md](docs/README.md)) |

Architecture overview: [docs/architecture/05-building-blocks.md](docs/architecture/05-building-blocks.md).

## Contributing

Contributions are welcome, from bug reports and translations to new features.
See [CONTRIBUTING.md](CONTRIBUTING.md). If Prana is useful to you, a ⭐ helps
others find it.

## License

[MIT](LICENSE)
