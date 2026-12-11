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
  <img src="feature/counter/screenshots/counts_list_light.png" width="220" alt="Count list, light theme">
  <img src="feature/counter/screenshots/counter_light.png" width="220" alt="Counter, light theme">
  <img src="feature/counter/screenshots/counter_dark.png" width="220" alt="Counter, dark theme">
</p>

## Features

- **Japa counter** with large tap targets, classic and big +/- layouts
- **Multiple counts and groups** to track different mantras side by side
- **Insights** on your practice over time
- **Light and dark themes**
- **Offline and private:** everything is stored locally with SQLDelight

Coming next: a scripture reader and a regional calendar (panchang).

## Download

Grab the latest `Prana.apk` from
**[Releases](https://github.com/shiva-vashi/Prana-App/releases/latest)**, or
build it yourself (see [Getting started](#getting-started)).
Step-by-step: [install on your phone](docs/setup/install-on-phone.md).

## Why this repo is worth a look for developers

Prana is an Android-first app built on **Kotlin Multiplatform + Compose
Multiplatform**, structured so iOS and desktop can be added later without a
rewrite.

The enterprise foundation is complete (Phases 0–7): a modular KMP architecture
with the Japa Counter vertical slice, full test pyramid, CI, R8-hardened signed
release, and a tag-driven release pipeline. Adding the reader or panchang module
is now just repeating the counter's pattern in a new `:feature:*` module.

## Getting started

```powershell
pwsh -ExecutionPolicy Bypass -File .\deployments\setup\setup.ps1
```

Full instructions: [docs/setup/setup.md](docs/setup/setup.md).

## Documentation

All guides are listed in **[docs/README.md](docs/README.md)**. The most used:

| Doc | What |
| --- | --- |
| [docs/setup/setup.md](docs/setup/setup.md) | Toolchain install, build, run on device/emulator |
| [docs/setup/install-on-phone.md](docs/setup/install-on-phone.md) | Install the app on your own phone (USB or Wi-Fi) |
| [docs/release/release-on-github.md](docs/release/release-on-github.md) | Publish Prana.apk on GitHub Releases |
| [CHANGELOG.md](CHANGELOG.md) | Release history (SemVer, Conventional Commits) |

## Project layout

| Path | What |
| --- | --- |
| `androidApp/` | Android app shell: `MainActivity`, `PranaApplication`, manifest, icons, signing and build types |
| `composeApp/` | Shared app library: iOS entry point, navigation, DI graph, More pages |
| `feature/counter/` | Japa counter: count list, counter, groups, insights |
| `core/model`, `core/domain` | Data classes, repository interfaces, use cases |
| `core/data`, `core/database` | SQLDelight schema and repository implementations |
| `core/common`, `core/designsystem`, `core/analytics`, `core/testing` | Errors and dispatchers, theme, no-op analytics, test fakes |
| `build-logic/` | Gradle convention plugins (`prana.*`) |
| `iosApp/` | Xcode project that hosts the shared app on iPhone |
| `deployments/` | Setup and phone-install scripts |
| `docs/` | Architecture, guides, reference, operations (index: [docs/README.md](docs/README.md)) |

Architecture overview: [docs/architecture/05-building-blocks.md](docs/architecture/05-building-blocks.md).

## Contributing

Contributions are welcome, from bug reports and translations to new features.
See [CONTRIBUTING.md](CONTRIBUTING.md). If Prana is useful to you, a ⭐ helps
others find it.

## License

[MIT](LICENSE)
