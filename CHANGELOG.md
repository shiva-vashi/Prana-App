# Changelog

All notable changes to Prana are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/) and the project uses
[Semantic Versioning](https://semver.org/). Release notes are generated from
[Conventional Commits](https://www.conventionalcommits.org/) by the release
workflow.

## [Unreleased]

### Fixed
- Going back from a page no longer leaves a blank white screen: back never
  pops the Japa list (the start page) off the navigation stack.

### Added
- README: app icon, badges, screenshots, feature list, download section and
  license section; MIT license.
- GitHub issue templates: bug report and feature request forms; blank issues
  point to the contributing guide.
- Pull request template, `SECURITY.md`, `CODE_OF_CONDUCT.md` (Contributor
  Covenant 2.1), and Dependabot (Gradle and GitHub Actions, one grouped PR
  every two months).

### Changed
- The PR workflow also runs on pushes to `main`, so `main` shows a build and
  test status and the README CI badge tracks `main`.
- Coverage gate: merged Kover report across all modules; `:koverVerify` fails the
  PR and Release workflows below 90% line coverage. Generated code, test fakes
  and OS entry points are excluded.
- Tests for every list and counter dialog, list and group menus, sorting, the
  Completed section, snackbars, group insights, the More/Privacy/Licences pages,
  group use cases, `Outcome`, the loggers and analytics.
- `Record screenshots` workflow: re-records Roborazzi baselines on Linux and
  commits them, so they match the OS that verifies them in CI.

### Changed
- CI runs the gitleaks CLI directly (no licence needed for organization repos)
  and installs only `platform-tools` in `setup-android`.
- `:composeApp` unit tests run on the debug variant only.

### Added
- Documentation set: arc42 architecture pages (`docs/architecture/`), guides,
  reference and operations pages, and `CONTRIBUTING.md`.

### Changed
- README project layout now describes the real modules; docs index links the new pages.
- Existing setup, release, CI and plan docs are linked from the new pages in place.
  The iOS known gaps and the unbuilt master-page design are listed under risks.
- `docs/setup/setup.md` no longer describes the Phase 0 scaffold.
- Code reorganized with no change in behavior: the `JapaCount`/`JapaGroup` models are now
  `Count`/`CountGroup` (database tables unchanged, so saved data is kept). `:feature:counter`
  is split into `list`, `detail`, `groups`, `insights`, `more`, `common` and `navigation`
  packages, and the More / About / Privacy / Licences screens moved there from `:composeApp`.
  Large screen files are split into smaller ones. Sharing now uses one platform implementation
  (`PlatformActions`). Removed the empty `core/network`, `core/datastore` and `core/ui` folders.

## [1.0.0] - 2026-11-27

First public release.

### Added
- Named japa counts with optional goals; Big Plus, Big Minus (counts down
  from the goal, past zero) and Classic views; type a count directly.
- Sort by count, start date or title; rename, reset and delete with undo.
- Groups: shared targets across counts with optional target date, days left
  and daily pace; counts can be in several groups; Completed section.
- Click sound and haptics, per count or as defaults; night mode.
- More page: send feedback, rate, share, privacy policy, about, licences.
- App icon.

### Privacy
- Fully offline: no internet permission, no analytics, no accounts.


### Added
- KMP + Compose Multiplatform enterprise foundation (Phases 0–7):
  modularized architecture with a compiler-enforced dependency rule,
  `build-logic` convention plugins, Detekt/ktlint/Kover quality gates, GitHub
  Actions CI, Koin DI, SQLDelight local-first persistence, Material 3 theming,
  and a full test pyramid (unit, ViewModel, repository, UI, screenshot).
- **Japa Counter** vertical slice: increment, persist across restart,
  reset-with-confirm, and per-day history.
- Release hardening: R8/ProGuard, signed App Bundle, vendor-neutral
  crash/analytics interfaces, baseline profile, and secret scanning.

[Unreleased]: https://github.com/shiva-vashi/Prana-App/compare/v1.0.0...main
[1.0.0]: https://github.com/shiva-vashi/Prana-App/releases/tag/v1.0.0
