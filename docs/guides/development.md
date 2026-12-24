---
title: Development guide
last_updated: 2026-12-24
---

# Development guide

[Docs](../README.md) › Guides › Development

## Daily workflow

1. Branch from `main` (for example `feat/reader-bookmarks`).
2. Make the change; keep logic in `commonMain` unless it is platform-specific.
3. Run the local gate:

   ```powershell
   .\gradlew.bat ktlintFormat ktlintCheck detekt testAndroidHostTest :androidApp:testDebugUnitTest verifyRoborazziAndroidHostTest :koverVerify :androidApp:lintDebug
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
| A screen | State, Intents, ViewModel and screen in a `:feature:*` module |
| A UI piece that several features use | `:core:designsystem`, with its texts |
| A platform API | `expect` in `commonMain`, `actual` in `androidMain` and `iosMain` |

## Adding a feature module

1. Create `feature/<name>/build.gradle.kts` with `plugins { id("prana.kmp.feature") }`.
2. Add `include(":feature:<name>")` to `settings.gradle.kts` and the module to the Kover list in the root `build.gradle.kts`.
3. Add a Koin module and a `NavGraphBuilder.<name>Section()` extension.
4. In `:composeApp`, add the dependency, append the Koin module to `appModules`, call the section in `AppNavHost`, and add a `HomeTile` for it in `homeTiles` so it shows on Home.
   Features never depend on each other: a way to another feature, or a piece of it, is a parameter that `AppNavHost` fills in, as in `settingsSection`.
5. Mirror the counter's tests: ViewModel tests with fakes, a screen test and screenshots.

## Adding a screen (MVI)

1. `data class FooState` and `sealed interface FooIntent`, next to the ViewModel, or in a `FooContract.kt` when they are long.
2. `FooViewModel`: `StateFlow<FooState>` and `fun onIntent(intent: FooIntent)`. Keep an `Outcome.Failure` in the state, so the screen can show it.
   Share the state with `WhilePageIsOpen` and save what the user types, as in [Presentation pattern](architecture.md#presentation-pattern).
3. `FooScreen(state, onIntent)`: stateless composable.
4. Register the ViewModel in the feature's Koin module and add a `@Serializable` route.

## User-facing text

Every string a user can see or hear (labels, dialogs, snackbars, content
descriptions, share text, the privacy policy) lives in the feature's
`src/commonMain/composeResources/values/strings.xml`, never as a literal in Kotlin.
The build generates `Res.string.<name>` keys from it, so a typo in a key fails the
build.

- **In a composable:** `stringResource(Res.string.name)`, or
  `stringResource(Res.string.name, arg)` for `%1$s` placeholders. Use
  `pluralStringResource(Res.plurals.name, n, ...)` for counts ("1 day" / "3 days").
- **In a snackbar:** give the resource to `MessageEffect`. With arguments, or in another suspend block:
  `getString(Res.string.name)`.
- **In a ViewModel:** don't build text. Put a typed value in state (for example
  `ListNotice.GroupExists(name)`) and let the screen turn it into a string.
- **Inside `semantics { }` or click lambdas:** these aren't composable. Read the
  string into a `val` first, then use it inside the lambda.
- **Placeholders:** use `%1$s` and pass already-formatted values (`formatCount(n)`,
  `"42%"`). Don't use `%%` or `%d`.
- **Apostrophes and quotes:** write them plainly (`doesn't`). Compose resources don't
  unescape `\'` the way Android's own resources do, so a backslash shows on screen.
- **Not translated:** test tags, log messages, URLs, the app
  name and library names stay in Kotlin (`AppInfo`, `TestTags`).
- **Privacy policy:** its text is in the `strings.xml` of `:feature:settings` (`privacy_*`). Keep it in sync with
  [privacy-policy.md](../privacy-policy.md).

The app is in English, Hindi (`values-hi`) and Telugu (`values-te`). A new or changed text goes in all three.
`TranslationsTest` fails when a translation is missing or loses a placeholder. Only the text of the privacy policy stays
in English; a text without a translation falls back to English.

To add a language:

1. Create `values-<code>/strings.xml` in every module that has `values/strings.xml`, with the same names. That includes
   the month names of `:core:designsystem` and the two sets of short day names of `:feature:reminder`.
2. Add its code to `localeFilters` in `androidApp/build.gradle.kts`, to `res/xml/locales_config.xml`, to
   `CFBundleLocalizations` in `iosApp/Info.plist` and to `TranslationsTest`.
3. Add its own name to `more_language_sub` in every language.
4. Look at every page in it on the emulator, and have a native speaker read it.

## Changing the database

SQLDelight generates code from `.sq` files on build. Users already have data, so
every schema change needs two edits: the new shape in the `.sq` file, and the next
numbered migration (`23.sqm` after `22.sqm`) in the same folder. Then add a case to
`PranaDatabaseSchemaTest` and raise the schema version it expects. See [risks](architecture.md#risks).

## Adding to Home, the shortcuts and the widget

- **Home tile:** add the route and one `HomeTile` in `AppNavHost`. Its `status`, such as today's japa, replaces its subtitle.
- **Shortcut to a page:** add an `AppShortcut` to its feature's `ShortcutSource`, or write a source and bind it:
  `singleOf(::MyShortcuts) bind ShortcutSource::class`. Its icon must be one of `PageIcons`, because the widget saves the icon's name.
  A new kind of the user's own things, with ids from the database, also needs a `ShortcutTarget`.
- **Widget section:** add it to `Shortcut` in the order of Home's tiles, with its `homeShortcutId`, its icon and label in
  `ShortcutsWidget.kt` and its route in `AppNavHost`.

`AppNavigationTest` fails when one of these is missing or doesn't match Home.

## Public interfaces

The code is the reference; its KDoc says what each function does.

| What | Where |
| --- | --- |
| Repository interfaces and use cases | `:core:domain`. Every write returns `Outcome<T>` |
| Shared UI pieces, icons, formatting, phone controls | `:core:designsystem`. Look here before you build a new one |
| A feature's entry point | `NavGraphBuilder.<name>Section(…)` in the feature module |
| What only the platform can do | `ReminderController`, `SilenceAlarm`, `BackupFilePicker`, `PlatformActions` |

```kotlin
val outcome = renameCount(id, "Gayatri 108")
if (outcome is Outcome.Failure) _state.update { it.copy(error = outcome.error.toUiError()) }
```

`TodayProvider` gives the date once. Pages that stay open use `CurrentDay`, a flow that moves on at midnight.

## Code review checklist

- Layers respected (features do not import `:core:data` or other features).
- Writes return `Outcome`; failures reach the UI.
- No user-facing string literals in Kotlin; new text goes in `strings.xml`.
- Tests added or updated; screenshots re-recorded on purpose only.
- Changelog and docs updated.
