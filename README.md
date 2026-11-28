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

- `composeApp/` — Android application module (shared UI in `commonMain`)
- `core/*`, `feature/counter/`, `build-logic/`, `iosApp/` — module-tree
  placeholders (Section 4 of the plan); wired in later phases
- `docs/` — guides, plans and release notes (index: [docs/README.md](docs/README.md))
