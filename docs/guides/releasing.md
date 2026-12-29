---
title: Releasing and configuration
last_updated: 2026-12-29
---

# Releasing and configuration

[Docs](../README.md) › Releasing and configuration

Prana runs entirely on the phone; there is no server. "Deployment" means building a signed package and getting it onto devices.

```mermaid
flowchart LR
    dev([Developer]) -- push / PR --> gh[GitHub repo]
    gh -- pull_request --> pr[PR workflow: lint, detekt, tests, screenshots, debug APK, emulator tests, iOS build]
    dev -- Run workflow --> rel[App Release workflow]
    rel -- signed .aab, uploaded by hand --> play[Google Play]
    dev -- Run workflow --> code[Code Release workflow]
    code -- source code only --> ghr[GitHub Releases]
    play -- install --> android[Android phone]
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

| Workflow | Trigger | What it does |
| --- | --- | --- |
| [`pr.yml`](../../.github/workflows/pr.yml) | PR or push to `main`, manual | `static` (gitleaks, ktlint, Detekt), `tests` (unit tests, 90% coverage, screenshots), `lint` (Android Lint, debug APK), `e2e` (emulator), `ios` (Simulator build) |
| [`app-release.yml`](../../.github/workflows/app-release.yml) | Manual | Full gate, signed `.aab` for Google Play, `v*` tag, GitHub release with the `.aab` attached |
| [`code-release.yml`](../../.github/workflows/code-release.yml) | Manual | Full gate, `code-v*` tag, source-code-only release |
| [`record-screenshots.yml`](../../.github/workflows/record-screenshots.yml) | Manual | Re-records the screenshot baselines on Linux and commits them |
| [`actionlint.yml`](../../.github/workflows/actionlint.yml) (shared) | Workflow changes | Lints the workflow files |
| [`dependency-review.yml`](../../.github/workflows/dependency-review.yml) (shared) | PR to `main` | Fails on a new dependency with a high or critical vulnerability |
| [`pr-body.yml`](../../.github/workflows/pr-body.yml) (shared) | Other checks start or finish | Fills the PR body and its list of checks |

*(shared)* workflows call [`shiva-vashi/shared-workflows`](https://github.com/shiva-vashi/shared-workflows), pinned at `@v1`.

A ruleset lets changes into `main` only through a pull request with `static`, `tests`, `lint`, `e2e` and
`review / Dependency Review` passed. The one for `stage` asks for the same, except Dependency Review. The `ios` job
doesn't block a merge.

## Build configuration

| File | Purpose | Committed |
| --- | --- | --- |
| `gradle/libs.versions.toml` | All library versions, SDK levels, and `appVersionName` / `appVersionCode` | Yes |
| `gradle.properties` | Gradle JVM args, caching, configuration cache, AndroidX | Yes |
| `local.properties` | `sdk.dir` for the Android SDK | No |
| `config/detekt/detekt.yml` | Detekt rules | Yes |
| `androidApp/proguard-rules.pro` | R8 keep rules for release | Yes |

### Version overrides

| Property | Effect |
| --- | --- |
| `-PversionCode=<n>` | Overrides `appVersionCode`; App Release passes its run number plus 1000 |

### Build types

| Type | Launcher name | Application ID | Minify | Signing |
| --- | --- | --- | --- | --- |
| `debug` | prana-debug | `com.shivavashi.prana.dev` | No | Debug key |
| `release` | Prana | `com.shivavashi.prana` | R8 + resource shrinking | `keystore.properties`, else debug key (APK only; a bundle needs the real key) |

## Secrets and personal files (gitignored)

| File | Used by | Contents |
| --- | --- | --- |
| `keystore.properties` | Release signing | `storeFile`, `storePassword`, `keyAlias`, `keyPassword` |
| `secrets.json` | `deployments/phone/phone.ps1` | Phone name, USB serial, IP, pair port/code, connect port. Template: `secrets.example.json` |
| `iosApp/Signing.local.xcconfig` | Xcode signing | `DEVELOPMENT_TEAM = <team ID>` |

## CI secrets (GitHub repository secrets)

| Secret | Purpose |
| --- | --- |
| `KEYSTORE_BASE64` | Base64 of the upload keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |

## In-app settings (stored in `counterSettingsEntity`)

Changed under More → Settings, or with the ⚙ on the Japa page. The list sort is changed on that page only, and
Shortcuts on Home only under Settings.

| Setting | Default | Per-count override |
| --- | --- | --- |
| Default view | Big Plus | Yes |
| Click sound | On | Yes |
| Haptics | On | Yes |
| Keep screen on while counting | On | — |
| List sort | Started, newest first | — |
| Theme | Follow system | — |
| Shortcuts on Home | On | — |
| Show eyes-closed button | On | — |

Reminders (More → Reminders) are stored apart, in `reminderEntity`, because they
belong to the phone. They are not in backup files. There are none at first, and 8 at most.

| Setting of a new reminder | Default |
| --- | --- |
| Time | 6:00 AM offered, in the phone's current time zone |
| Days | Every day |
| Repeat during the day | Off; when turned on, every hour until 9:00 PM (or 11:59 PM after a later start) |
| For | Any japa |

Breathe, Silence, Home's shortcuts and the widget have no entry under Settings. They start with these, and then
keep what the user chose last:

| Choice | Default |
| --- | --- |
| Breathe: rhythm | Even breath (4 seconds in, 4 out) |
| Breathe: session | 3 minutes |
| Breathe: each side of a box breath | 4 seconds |
| Breathe: whole Om | 14 seconds, after 4 to breathe in and before 4 to rest |
| Silence: length | 10 minutes; later, the length of the last sitting |
| Shortcuts chosen for Home | Last count, Silence insights, Reminders |
| Buttons on a new Android widget | Japa, Breathe, Silence |

The global Click sound and Haptics settings apply to every button in the app.
On the counter, the count's own setting (or the global default) applies to the
counting buttons and eyes-closed counting instead.

## Code release

A code release publishes the source code only. It builds and signs no app, so it is
separate from releasing Prana to users. Use it for small fixes that don't need a new
app version.

### Run it

1. Add the changes to `CHANGELOG.md` and merge them into the branch to release.
2. Open **Actions → Code Release → Run workflow**
   ([workflow](../../.github/workflows/code-release.yml)) and fill in:

   | Input | What to enter |
   | --- | --- |
   | Use workflow from | The branch to release and tag: `main` or `stage`. It must contain this workflow file |
   | Version | For example `1.0.1`, without a leading `v`. A suffix such as `1.0.1-a` is allowed, also for a stable release |
   | Release type | `stable` (only from `main`) or `prerelease` (from `main` or `stage`) |
   | Title, notes | Optional |
   | Generate notes | Adds GitHub's list of merged pull requests |
   | Draft | Saves the release without publishing it |

### What it does

- Runs the full quality gate.
- Creates the tag `code-v<version>`, for example `code-v1.0.1`. App releases use
  `v<version>`, so one version can have both.
- Publishes a release titled `v<version> (source)` with the source zip and tarball.
  It is never marked *latest*, so app download links keep pointing at the newest app.

## Routine tasks

| Task | When | How |
| --- | --- | --- |
| Dependency updates | Every two months | Dependabot opens one pull request with all of them (`.github/dependabot.yml`). Merge it when its checks pass |
| Re-sign iOS dev build | Every 7 days | Run from Xcode |
| Check keystore backup | Each release | Confirm the offline copy opens |
| Review GitHub Pages | After editing `privacy-policy.md` or `g.html` | Open the live pages |

## Playbooks

### App Release workflow fails

1. Open the failed step in Actions.
2. **Quality gate** failed: reproduce locally with the same Gradle command and fix.
3. **Check the signing secrets** failed: add the four secrets (see [configuration](#ci-secrets-github-repository-secrets)).
4. Run **App Release** again. It creates the tag only when it publishes, so a
   failed run leaves no tag to clean up.

### Users report "Couldn't save"

1. Ask for the Android version, phone model and free storage.
2. Reproduce on a debug build; read `adb logcat`.
3. Fix, add a regression test, and release.

### Shared group link doesn't open the app

1. Check `https://shiva-vashi.github.io/Prana-App/g.html` loads.
2. Check the link has `n` and a positive `t`.
3. Workaround: paste the link into the New group dialog.

### Keystore lost

Updates can't install over the existing app. Create a new key, publish a new
release, and tell users to uninstall and reinstall (their data is lost). Prevent it
with backups.

Publishing on Google Play has its own [guide](../release/google-play/publish-to-google-play.md).
