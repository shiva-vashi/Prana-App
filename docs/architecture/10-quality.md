---
title: 10. Quality requirements
last_updated: 2026-12-23
---

# 10. Quality requirements

[Docs](../README.md) › Architecture › Quality

## Quality tree (ISO 25010)

```mermaid
flowchart LR
    Q[Quality] --> S[Security]
    Q --> R[Reliability]
    Q --> M[Maintainability]
    Q --> P[Portability]
    Q --> E[Performance efficiency]
    S --> S1[No data leaves the device]
    R --> R1[No lost taps]
    R --> R2[Undo for deletes]
    M --> M1[Feature isolation]
    M --> M2[Automated quality gate]
    P --> P1[Shared Android and iOS code]
    E --> E1[Instant counter response]
```

## Scenarios

| Attribute | Scenario | Expected response |
| --- | --- | --- |
| Reliability | Storage write fails during a tap | Snackbar error; count is unchanged; no crash |
| Reliability | User deletes a count, then taps Undo | Count, memberships and daily history return |
| Security | App is inspected for network use | No internet permission in the manifest |
| Maintainability | Developer adds `:feature:reader` | No changes inside `:feature:counter` |
| Performance | Rapid tapping | Each tap is one transactional write, off the main thread |

## Testing strategy

| Level | Tool | Where |
| --- | --- | --- |
| Model / use case | kotlin.test, coroutines-test | `core/domain/src/androidHostTest` |
| Repository + SQL | SQLDelight JDBC driver | `core/data/src/androidHostTest`, `core/database/src/androidHostTest` |
| ViewModel | Fakes from `:core:testing`, coroutines-test | `feature/counter/.../CounterViewModelsTest.kt` and the like in each feature |
| Compose UI | Robolectric | `CounterScreensTest.kt` and the like in each feature |
| Screenshot | Roborazzi | `*ScreenshotsTest.kt` in the counter, breath, silence, sankalpa and lotus features |
| End to end | Instrumented Compose tests on an emulator (API 37.2 in CI) | `androidApp/src/androidTest/.../AppEndToEndTest.kt` |
| Smoke test | Script that drives the debug app on an emulator, run by hand | `deployments/emulator/smoke-test.ps1` |
| DI graph | koin-test | `composeApp/.../AppModulesTest.kt` |
| Coverage | Kover, merged at the root; build fails below 90% lines | `./gradlew :koverVerify` |

How to run them: [testing guide](../guides/testing.md).
