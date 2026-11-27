# Changelog

All notable changes to Prana are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/) and the project uses
[Semantic Versioning](https://semver.org/). Release notes are generated from
[Conventional Commits](https://www.conventionalcommits.org/) by the release
workflow.

## [Unreleased]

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

[Unreleased]: https://github.com/shiva-vashi/Prana-App/commits/main
