---
title: Testing guide
last_updated: 2026-12-05
---

# Testing guide

[Docs](../README.md) › Guides › Testing

## Run tests

| What | Command |
| --- | --- |
| All unit tests | `.\gradlew.bat test` |
| One module | `.\gradlew.bat :core:data:testDebugUnitTest` |
| Merged coverage report | `.\gradlew.bat :koverHtmlReport` → `build/reports/kover/html/index.html` |
| Coverage gate (90% lines) | `.\gradlew.bat :koverVerify` |
| Verify screenshots | `.\gradlew.bat verifyRoborazziDebug` |
| Re-record screenshots | `.\gradlew.bat recordRoborazziDebug` |
| Lint and static analysis | `.\gradlew.bat ktlintCheck detekt :composeApp:lintDebug` |

Reports land in each module's `build/reports/`.

## Coverage

The root project merges coverage from every module, so code that one module's
tests exercise in another counts. The build fails below **90% line coverage**
(`:koverVerify`, run in the PR and Release workflows).

Excluded from the number, because there is nothing of ours to test:

- SQLDelight-generated code (`*Queries`, `*Entity`, `PranaDatabase`, `PranaDatabaseImpl`)
- Compose-generated resources (`pranaapp.*.generated.resources`)
- `MainActivity` and `PranaApplication` (OS entry points)
- `:core:testing` (test fakes)

Exclusions live in the root `build.gradle.kts`. App-module unit tests run on the
debug variant only, since its Compose UI tests need the debug test manifest.

## What to test where

| Layer | Approach |
| --- | --- |
| Model (`GroupProgress`, `GroupShare`) | Plain unit tests on pure functions |
| Use cases | Use `FakeCountsRepository` / `FakeGroupsRepository` from `:core:testing` |
| Repositories | Real SQLDelight schema on an in-memory JDBC SQLite driver |
| ViewModels | Fakes + a test dispatcher; assert on `state` after each intent |
| Screens and dialogs | Robolectric Compose tests (`CounterScreensTest`, `ListDialogsTest`, `CounterDialogsTest`, `GroupInsightsTest`, `MoreScreensTest`) |
| Whole app | `AppNavigationTest`: real Koin graph and SQLite, driven through navigation |
| Look | Roborazzi screenshots (`CounterScreenshotsTest`) |

## Conventions

- Test names describe behavior: `` `adjust never goes below zero` ``.
- Cover the error path: make the fake return `Outcome.Failure` and assert the UI error.
- Screenshot failures write `*_actual.png` and `*_compare.png` (gitignored). Re-record only for intended UI changes.

Your full test-writing standard: `D:\Prompts\Coding\unit-tests.prompt.md`.
