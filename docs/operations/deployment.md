---
title: Deployment
last_updated: 2026-12-11
---

# Deployment

[Docs](../README.md) › Operations › Deployment

Prana ships as a signed APK on GitHub Releases. The full first-time walkthrough is
[release/release-on-github.md](../release/release-on-github.md); this page is the
short version.

## Prerequisites (once)

1. An upload keystore, backed up offline.
2. Repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

## Release steps

1. Make sure `main` is green. To make red checks block merges, see
   [branch protection](../ci/branch-protection.md).
2. Bump `appVersionName` in `gradle/libs.versions.toml`.
3. Move `[Unreleased]` items in `CHANGELOG.md` under the new version and date.
4. Commit and push.
5. Run **Actions → App Release → Run workflow** with the version. It checks the
   version, runs the gate, creates the `v1.0.1` tag and publishes `Prana.apk` and the `.aab`.

For a source-code-only release (no app, never marked latest), run
**Actions → Code Release** instead with the same inputs. It tags `code-v<version>`
and is refused for a version that already has an app release.

## Verify

- The release page lists `Prana.apk`.
- `https://github.com/shiva-vashi/Prana-App/releases/latest/download/Prana.apk` downloads it.
- Install over the previous version on a phone: counts are kept.

## Rollback

Android cannot downgrade over an installed newer version without uninstalling,
which deletes data. So roll **forward**:

1. Fix or revert on `main`.
2. Bump the version and run **App Release** again.
3. If a release is badly broken, mark it as a pre-release or delete it on GitHub so
   `latest` points back to the previous one, until the fix ships.

## iOS

No store release. Build and run from Xcode on a Mac: [install-on-iphone.md](../setup/install-on-iphone.md).

## Google Play

On hold. When it resumes:

- [publish-to-google-play.md](../release/google-play/publish-to-google-play.md): first-time walkthrough
- [play-publishing.md](../release/google-play/play-publishing.md): technical reference
- [play-release-checklist.md](../release/google-play/play-release-checklist.md): per-release gate (overlaps the steps above, plus Play-specific checks)
- [store-listing.md](../release/google-play/store-listing.md): listing text
