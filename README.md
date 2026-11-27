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

| Doc | What |
| --- | --- |
| [docs/setup/setup.md](docs/setup/setup.md) | Toolchain install, build, run on device/emulator |
| [docs/plan/implementation-plan.md](docs/plan/implementation-plan.md) | Full KMP enterprise implementation plan (20 sections, 7 phases) |
| [docs/ci/branch-protection.md](docs/ci/branch-protection.md) | Required status checks for `main` |
| [docs/release/release-checklist.md](docs/release/release-checklist.md) | Cutting a release, rollout discipline |
| [docs/release/play-publishing.md](docs/release/play-publishing.md) | Upload key, Play internal track, Data Safety |
| [CHANGELOG.md](CHANGELOG.md) | Release history (SemVer, Conventional Commits) |
| [docs/adr/](docs/adr/) | Architecture Decision Records |

## Project layout

- `composeApp/` — Android application module (shared UI in `commonMain`)
- `core/*`, `feature/counter/`, `build-logic/`, `iosApp/` — module-tree
  placeholders (Section 4 of the plan); wired in later phases
- `docs/` — plan, setup guide, ADRs
