---
title: 7. Deployment view
last_updated: 2026-12-11
---

# 7. Deployment view

[Docs](../README.md) › Architecture › Deployment view

Prana runs entirely on the phone. There is no server. "Deployment" means building
a signed package and getting it onto devices.

```mermaid
flowchart LR
    dev([Developer]) -- push / PR --> gh[GitHub repo]
    gh -- pull_request --> pr[PR workflow: lint, detekt, tests, screenshots, debug APK]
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
| Local release smoke test | `com.shivavashi.prana` | Falls back to debug key | `./gradlew assembleRelease` without `keystore.properties` |
| iOS | Xcode `iosApp` target | Personal Team (`Signing.local.xcconfig`) | Run from Xcode on a Mac |

Debug and release use different application IDs, so both can be installed side by side.

## CI/CD

| Workflow | Trigger | Steps |
| --- | --- | --- |
| [`pr.yml`](../../.github/workflows/pr.yml) | PR to `main`, manual | gitleaks, ktlint, Detekt, unit tests + Kover (90% line gate), Roborazzi verify, Android Lint, debug APK |
| [`app-release.yml`](../../.github/workflows/app-release.yml) | Manual (version, stable/prerelease) | Validate version, full gate, decode keystore from secrets, build APK + AAB, create `v*` tag, notes from `CHANGELOG.md`, publish release |
| [`code-release.yml`](../../.github/workflows/code-release.yml) | Manual (version, stable/prerelease) | Validate version (refused if `v<version>` exists), full gate, create `code-v*` tag, notes from `CHANGELOG.md` (+ optional GitHub notes), publish a source-code-only release titled `v<version> (source)` (not marked latest) |

To make these checks block merges into `main`, set them as required checks:
[branch protection](../ci/branch-protection.md).

Details: [deployment guide](../operations/deployment.md).
