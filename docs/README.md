# Prana docs

## Public pages (served by GitHub Pages)

These two files are live on **https://shiva-vashi.github.io/Prana-App/**. Keep them at the top of `docs/`, because their web addresses are built into the app.

| File | Live at | What |
|---|---|---|
| [privacy-policy.md](privacy-policy.md) | [/Prana-App/](https://shiva-vashi.github.io/Prana-App/) | Privacy policy. Keep in sync with the in-app copy in `AppInfo.kt`. |
| [g.html](g.html) | [/Prana-App/g.html](https://shiva-vashi.github.io/Prana-App/g.html) | Page shared group links open; it hands the group to the app. |

Nothing else in `docs/` is published to the site ([_config.yml](_config.yml)).

## Setup

| Doc | What |
|---|---|
| [setup/setup.md](setup/setup.md) | Windows: install the toolchain, build, run on an emulator |
| [setup/macos-setup.md](setup/macos-setup.md) | macOS: Xcode, JDK, build, run on the iOS Simulator or iPhone |
| [setup/install-on-phone.md](setup/install-on-phone.md) | Put the app on your own phone over USB or Wi-Fi |
| [setup/install-on-iphone.md](setup/install-on-iphone.md) | Put the app on your own iPhone with a free Apple ID (re-run every 7 days) |

## Release

| Doc | What |
|---|---|
| [release/release-on-github.md](release/release-on-github.md) | **How Prana is released:** signed `Prana.apk` on GitHub Releases. Starts with a first-time checklist (key, secrets, `v1.0.0`) |
| [release/google-play/](release/google-play/) | Google Play: guide, checklist, store listing, icon. **On hold.** |

## Plans and design notes

| Doc | What |
|---|---|
| [plan/implementation-plan.md](plan/implementation-plan.md) | Original architecture and engineering plan |
| [plan/counter-redesign.md](plan/counter-redesign.md) | Multiple japa counts, list page, views |
| [plan/count-groups.md](plan/count-groups.md) | Groups with shared targets and dates |
| [plan/japa-master-and-group-view.md](plan/japa-master-and-group-view.md) | Master page (groups + ungrouped counts) and group page (Active / Completed). **Design** |
| [plan/ios.md](plan/ios.md) | Run Prana on your own iPhone (free Apple ID, built on the Mac). **Plan** |

## CI

| Doc | What |
|---|---|
| [ci/branch-protection.md](ci/branch-protection.md) | Required checks for `main` (if you use pull requests) |
