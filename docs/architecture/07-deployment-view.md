---
title: 7. Deployment view
last_updated: 2026-12-05
---

# 7. Deployment view

[Docs](../README.md) › Architecture › Deployment view

Prana runs entirely on the phone. There is no server. "Deployment" means building
a signed package and getting it onto devices.

```mermaid
flowchart LR
    dev([Developer]) -- push / PR --> gh[GitHub repo]
    gh -- pull_request --> pr[PR workflow: lint, detekt, tests, screenshots, debug APK]
    dev -- git tag v* --> rel[Release workflow]
    rel -- signed Prana.apk + .aab --> ghr[GitHub Releases]
    ghr -- download --> android[Android phone]
    mac([Mac with Xcode]) -- Run, free Apple ID --> iphone[iPhone, 7-day profile]
    gh -- docs/ --> pages[GitHub Pages: privacy policy, g.html]
```

## Environments

| Environment | Package | Signing | How |
| --- | --- | --- | --- |
| Debug (Android) | `com.shivavashi.prana.dev` | Debug key | `./gradlew assembleDebug` |
| Release (Android) | `com.shivavashi.prana` | Upload keystore (`keystore.properties`) | Release workflow on a `v*` tag |
| Local release smoke test | `com.shivavashi.prana` | Falls back to debug key | `./gradlew assembleRelease` without `keystore.properties` |
| iOS | Xcode `iosApp` target | Personal Team (`Signing.local.xcconfig`) | Run from Xcode on a Mac |

Debug and release use different application IDs, so both can be installed side by side.

## CI/CD

| Workflow | Trigger | Steps |
| --- | --- | --- |
| [`pr.yml`](../../.github/workflows/pr.yml) | PR to `main`, manual | gitleaks, ktlint, Detekt, unit tests + Kover (90% line gate), Roborazzi verify, Android Lint, debug APK |
| [`release.yml`](../../.github/workflows/release.yml) | Tag `v*`, manual | Full gate, decode keystore from secrets, build APK + AAB (`versionCode` = run number), notes from git log, publish release |

To make these checks block merges into `main`, set them as required checks:
[branch protection](../ci/branch-protection.md).

Details: [deployment guide](../operations/deployment.md).
