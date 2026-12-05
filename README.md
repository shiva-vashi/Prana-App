# Prana

An Android-first devotional app (japa counter · reader · regional calendar)
built on **Kotlin Multiplatform + Compose Multiplatform**, structured so iOS and
desktop can be added later without a rewrite.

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
| `composeApp/` | App module: Android and iOS entry points, navigation, DI graph, More pages |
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

See [CONTRIBUTING.md](CONTRIBUTING.md).
