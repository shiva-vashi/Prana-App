---
title: Configuration
last_updated: 2026-12-23
---

# Configuration

[Docs](../README.md) › Reference › Configuration

Prana has no runtime server config or feature flags. Configuration is build-time
and per-developer.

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
| Count with volume keys (Android only) | Off | — |
| List sort | Started, newest first | — |
| Theme | Follow system | — |
| Shortcuts on Home | On | — |

Reminders (More → Reminders) are stored apart, in `reminderEntity`, because they
belong to the phone. They are not in backup files. There are none at first, and 8 at most.

| Setting of a new reminder | Default |
| --- | --- |
| Time | 6:00 AM offered, in the phone's current time zone |
| Days | Every day |
| Repeat during the day | Off; when turned on, every hour until 9:00 PM (or 11:59 PM after a later start) |
| For | Any japa |

The global Click sound and Haptics settings apply to every button in the app.
On the counter, the count's own setting (or the global default) applies to the
counting buttons, volume keys and eyes-closed counting instead.
