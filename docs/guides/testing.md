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
| Coverage report | `.\gradlew.bat koverXmlReport` (HTML: `koverHtmlReport`) |
| Verify screenshots | `.\gradlew.bat verifyRoborazziDebug` |
| Re-record screenshots | `.\gradlew.bat recordRoborazziDebug` |
| Lint and static analysis | `.\gradlew.bat ktlintCheck detekt :composeApp:lintDebug` |

Reports land in each module's `build/reports/`.

## What to test where

| Layer | Approach |
| --- | --- |
| Model (`GroupProgress`, `GroupShare`) | Plain unit tests on pure functions |
| Use cases | Use `FakeCountsRepository` / `FakeGroupsRepository` from `:core:testing` |
| Repositories | Real SQLDelight schema on an in-memory JDBC SQLite driver |
| ViewModels | Fakes + a test dispatcher; assert on `state` after each intent |
| Screens | Robolectric Compose tests (`CounterScreensTest`) |
| Look | Roborazzi screenshots (`CounterScreenshotsTest`) |

## Conventions

- Test names describe behavior: `` `adjust never goes below zero` ``.
- Cover the error path: make the fake return `Outcome.Failure` and assert the UI error.
- Screenshot failures write `*_actual.png` and `*_compare.png` (gitignored). Re-record only for intended UI changes.

Your full test-writing standard: `D:\Prompts\Coding\unit-tests.prompt.md`.
