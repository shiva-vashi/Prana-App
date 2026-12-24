---
title: Contributing
last_updated: 2026-12-23
---

# Contributing to Prana

By taking part you agree to the shiva-vashi
[Code of Conduct](https://github.com/shiva-vashi/.github/blob/main/CODE_OF_CONDUCT.md).
Report security problems privately as described in the
[security policy](https://github.com/shiva-vashi/.github/blob/main/SECURITY.md),
not in a public issue.

## Set up

Follow [docs/guides/getting-started.md](docs/guides/getting-started.md). One
command installs the toolchain and builds the app.

## Make a change

1. Branch from `main`.
2. Follow the module and MVI patterns in the [development guide](docs/guides/development.md).
3. Add or update tests ([testing guide](docs/guides/testing.md)).
4. Run the checks of the required `static`, `tests` and `lint` jobs (for `e2e`, see the [testing guide](docs/guides/testing.md)):

   ```powershell
   .\gradlew.bat ktlintCheck detekt testAndroidHostTest :androidApp:testDebugUnitTest verifyRoborazziAndroidHostTest :koverVerify :androidApp:lintDebug
   ```

5. Add a line under `[Unreleased]` in [CHANGELOG.md](CHANGELOG.md) and update any doc whose behavior changed, including its `last_updated` date.

## Pull requests

- Use a [Conventional Commit](https://www.conventionalcommits.org/) title: `feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `chore:`.
- Keep PRs focused; explain the why.
- All PR checks must pass (required checks):
  `static`, `tests`, `lint`, `e2e` and `review / Dependency Review`.

## Coding standards

- Kotlin official style, enforced by ktlint; Detekt rules in `config/detekt/detekt.yml`.
- No magic numbers: give a number a name that says what it is for, or use a clearer API such as `kotlin.time`. Detekt
  checks this everywhere except in tests, `:core:testing`, `:core:designsystem`, `:composeApp` and the lotus pond's
  `*Drawing.kt` files. If a rule needs an exclude, name the module or file, never a whole source set such as `commonMain`.
- Logic in `commonMain`; `expect`/`actual` only for platform APIs.
- Writes return `Outcome`; never swallow errors.
- Never commit secrets: `keystore.properties`, `*.jks`, `secrets.json`, `Signing.local.xcconfig`.

## Privacy

Prana is fully offline. Changes that add network access, analytics or accounts
need a design discussion and a privacy policy update first.
