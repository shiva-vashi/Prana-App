## What and why

<!-- What does this change, and why is it needed? Link the issue it fixes, e.g. "Fixes #12". -->

## How it was tested

<!-- Tests added or updated, and what you checked by hand (device, emulator, screenshots). -->

## Screenshots

<!-- For UI changes: before and after. Delete this section otherwise. -->

## Checklist

- [ ] PR title follows [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `docs:`, ...)
- [ ] Ran the local gate: `.\gradlew.bat ktlintCheck detekt testAndroidHostTest :androidApp:testDebugUnitTest verifyRoborazziAndroidHostTest :koverVerify :androidApp:lintDebug`
- [ ] Added or updated tests
- [ ] Added a line under `[Unreleased]` in `CHANGELOG.md`
- [ ] Updated any doc whose behavior changed, including its `last_updated` date

## Checks

<!-- pr-body:checks:start -->
<!-- pr-body:checks:end -->
