# Prana

An Android-first devotional app (japa counter · reader · regional calendar)
built on **Kotlin Multiplatform + Compose Multiplatform**, structured so iOS and
desktop can be added later without a rewrite.

Currently at **Phase 0 (scaffold)** — a themed blank screen proving the skeleton
builds and launches.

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
| [docs/adr/](docs/adr/) | Architecture Decision Records |

## Project layout

- `composeApp/` — Android application module (shared UI in `commonMain`)
- `core/*`, `feature/counter/`, `build-logic/`, `iosApp/` — module-tree
  placeholders (Section 4 of the plan); wired in later phases
- `docs/` — plan, setup guide, ADRs
