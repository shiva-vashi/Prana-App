---
title: 7. Deployment view
last_updated: 2026-12-23
---

# 7. Deployment view

[Docs](../README.md) › Architecture › Deployment view

Prana runs entirely on the phone. There is no server. "Deployment" means building
a signed package and getting it onto devices.

```mermaid
flowchart LR
    dev([Developer]) -- push / PR --> gh[GitHub repo]
    gh -- pull_request --> pr[PR workflow: lint, detekt, tests, screenshots, debug APK, emulator tests, iOS build]
    dev -- Run workflow --> rel[App Release workflow]
    rel -- signed Prana.apk + .aab --> ghr[GitHub Releases]
    dev -- Run workflow --> code[Code Release workflow]
    code -- source code only --> ghr
    ghr -- download --> android[Android phone]
    mac([Mac with Xcode]) -- Run, free Apple ID --> iphone[iPhone, 7-day profile]
    gh -- docs/ --> pages[GitHub Pages: privacy policy, g.html]
```

## Environments

| Environment | Package | Signing | How |
| --- | --- | --- | --- |
| Debug (Android) | `com.shivavashi.prana.dev` | Debug key | `./gradlew assembleDebug` |
| Release (Android) | `com.shivavashi.prana` | Upload keystore (`keystore.properties`) | App Release workflow (manual) |
| Local release smoke test | `com.shivavashi.prana` | Falls back to debug key (`bundleRelease` stops instead) | `./gradlew assembleRelease` without `keystore.properties` |
| iOS | Xcode `iosApp` target | Personal Team (`Signing.local.xcconfig`) | Run from Xcode on a Mac |

Debug and release use different application IDs, so both can be installed side by side.

## CI/CD

| Workflow | Trigger | Steps |
| --- | --- | --- |
| [`pr.yml`](../../.github/workflows/pr.yml) | PR to `main`, push to `main`, manual | Jobs that run in parallel. `static`: gitleaks, ktlint, Detekt. `tests`: unit tests + Kover (90% line gate), Roborazzi verify. `lint`: Android Lint, debug APK. `e2e`: instrumented tests on an emulator. `ios`: the app built for the iOS Simulator |
| [`app-release.yml`](../../.github/workflows/app-release.yml) | Manual (version, stable/prerelease) | Validate version, full gate, decode keystore from secrets, build APK + AAB, create `v*` tag, notes from `CHANGELOG.md`, publish release |
| [`code-release.yml`](../../.github/workflows/code-release.yml) | Manual (version, stable/prerelease) | Validate version, full gate, create `code-v*` tag, notes from `CHANGELOG.md` (+ optional GitHub notes), publish a source-code-only release titled `v<version> (source)` (not marked latest) |
| [`record-screenshots.yml`](../../.github/workflows/record-screenshots.yml) | Manual | Re-record Roborazzi baselines on Linux, commit them, re-run the PR workflow |
| [`actionlint.yml`](../../.github/workflows/actionlint.yml) (shared) | Push or PR that changes `.github/workflows/**` | actionlint with shellcheck on the workflow files (`lint / actionlint`) |
| [`dependency-review.yml`](../../.github/workflows/dependency-review.yml) (shared) | PR to `main` | Fails a PR that adds a dependency with a high or critical vulnerability (`review / Dependency Review`) |
| [`pr-body.yml`](../../.github/workflows/pr-body.yml) (shared) | When PR, Workflow Lint or Dependency Review starts or finishes | Fills the PR body from the template and new `CHANGELOG.md` entries, and keeps its list of checks current; runs only once it is on `main` |

Workflows marked *(shared)* are short callers of
[`shiva-vashi/shared-workflows`](https://github.com/shiva-vashi/shared-workflows), pinned at `@v1`.
The build, test and release workflows stay in this repository: the shared ones are for Python projects.

A ruleset on GitHub lets changes into `main` only through a pull request, with `static`, `tests`,
`lint` and `review / Dependency Review` passed. The `e2e` and `ios` jobs don't block a merge.
