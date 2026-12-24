---
title: Runbook
last_updated: 2026-12-23
---

# Runbook

[Docs](../README.md) › Operations › Runbook

Prana has no servers, so there is nothing to monitor at runtime. Operations cover
the release pipeline, signing and user-reported problems.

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
3. **Check the signing secrets** failed: add the four secrets (see [configuration](../reference/configuration.md#ci-secrets-github-repository-secrets)).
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
