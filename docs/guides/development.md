---
title: Development guide
last_updated: 2026-12-11
---

# Development guide

[Docs](../README.md) › Guides › Development

## Daily workflow

1. Branch from `main` (for example `feat/reader-bookmarks`).
2. Make the change; keep logic in `commonMain` unless it is platform-specific.
3. Run the local gate:

   ```powershell
   .\gradlew.bat ktlintFormat ktlintCheck detekt test verifyRoborazziAndroidHostTest
   ```

4. Update `CHANGELOG.md` under `[Unreleased]` and any affected doc.
5. Commit with a Conventional Commit message (`feat:`, `fix:`, `docs:` …) and open a PR.

## Where code goes

| You are adding… | Put it in |
| --- | --- |
| A data class or enum | `:core:model` |
| A repository method | Interface in `:core:domain`, implementation in `:core:data`, fake in `:core:testing` |
| A table or query | `core/database/src/commonMain/sqldelight/.../*.sq` |
| Business rule | A use case in `:core:domain` |
| A screen | Contract, ViewModel and screen in a `:feature:*` module |
| A platform API | `expect` in `commonMain`, `actual` in `androidMain` and `iosMain` |

## Adding a feature module

1. Create `feature/<name>/build.gradle.kts` with `plugins { id("prana.kmp.feature") }`.
2. Add `include(":feature:<name>")` to `settings.gradle.kts`.
3. Add a Koin module and a `NavGraphBuilder.<name>Section()` extension.
4. In `:composeApp`, add the dependency, append the Koin module to `appModules`, and call the section in `AppNavHost`.
5. Mirror the counter's tests: ViewModel tests with fakes, a screen test and screenshots.

## Adding a screen (MVI)

1. `FooContract.kt`: `data class FooState`, `sealed interface FooIntent`.
2. `FooViewModel`: `StateFlow<FooState>` and `fun onIntent(intent: FooIntent)`. Map `Outcome.Failure` to `UiError`.
3. `FooScreen(state, onIntent)`: stateless composable.
4. Register the ViewModel in the feature's Koin module and add a `@Serializable` route.

## Changing the database

SQLDelight generates code from `.sq` files on build. Users already have data, so
every schema change needs two edits: the new shape in the `.sq` file, and the next
numbered migration (`8.sqm` after `7.sqm`) in the same folder. Then add a case to
`PranaDatabaseSchemaTest` and raise the schema version it expects. See [risks](../architecture/11-risks.md).

## Code review checklist

- Layers respected (features do not import `:core:data`).
- Writes return `Outcome`; failures reach the UI.
- Tests added or updated; screenshots re-recorded on purpose only.
- Changelog and docs updated.
