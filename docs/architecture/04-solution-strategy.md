---
title: 4. Solution strategy
last_updated: 2026-12-23
---

# 4. Solution strategy

[Docs](../README.md) › Architecture › Solution strategy

| Quality goal | Approach |
| --- | --- |
| Privacy | Local-first SQLite; no network library; no analytics; crash reports stay on the phone unless the user emails them |
| Reliability | Repository writes run in transactions and return `Outcome`; failures become a visible `UiError` |
| Maintainability | Clean layered modules (model → domain → data → feature → app) with Koin DI |
| Portability | KMP `commonMain` for logic and UI; `expect`/`actual` only for drivers, dispatchers, share and feedback |
| Responsiveness | Reactive SQLDelight `Flow`s on an IO dispatcher; UI renders a single `StateFlow` |

## Key technology choices

- **Kotlin Multiplatform + Compose Multiplatform** — one codebase for Android and iOS UI.
- **SQLDelight** — typed SQL, reactive queries, native drivers on both platforms.
- **Koin** — lightweight DI that works in common code.
- **Navigation Compose (JetBrains)** — type-safe `@Serializable` routes.
- **MVI-style presentation** — each screen has a `Contract` (State + Intent), a ViewModel with `onIntent`, and a stateless screen.
- **Gradle convention plugins** — module setup lives in `build-logic`, not in each module.

See the [decision records](09-decisions.md) for the reasoning. The original
[implementation plan](../plan/implementation-plan.md) has the full design; code
comments that cite "Section N" refer to its sections.
