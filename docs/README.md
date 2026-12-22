# Prana docs

## Public pages (served by GitHub Pages)

These two files are live on **https://shiva-vashi.github.io/Prana-App/**. Keep them at the top of `docs/`, because their web addresses are built into the app.

| File | Live at | What |
|---|---|---|
| [privacy-policy.md](privacy-policy.md) | [/Prana-App/](https://shiva-vashi.github.io/Prana-App/) | Privacy policy. Keep in sync with the in-app copy in `AppInfo.kt`. |
| [g.html](g.html) | [/Prana-App/g.html](https://shiva-vashi.github.io/Prana-App/g.html) | Page shared group links open; it hands the group to the app. |

Nothing else in `docs/` is published to the site ([_config.yml](_config.yml)).

## Architecture (arc42)

| Doc | What |
|---|---|
| [01 Introduction](architecture/01-introduction.md) | Purpose, features, quality goals, stakeholders |
| [02 Constraints](architecture/02-constraints.md) | Technical and organizational constraints, conventions |
| [03 Context](architecture/03-context.md) | System context diagram, external interfaces |
| [04 Solution strategy](architecture/04-solution-strategy.md) | Key technology choices |
| [05 Building blocks](architecture/05-building-blocks.md) | Containers, module graph, components |
| [06 Runtime view](architecture/06-runtime-view.md) | Counting, errors, completion, group import |
| [07 Deployment view](architecture/07-deployment-view.md) | Environments, CI/CD |
| [08 Cross-cutting](architecture/08-cross-cutting.md) | Errors, DI, MVI, platform code, privacy |
| [09 Decisions](architecture/09-decisions.md) | Architecture decision records |
| [10 Quality](architecture/10-quality.md) | Quality scenarios, testing strategy |
| [11 Risks](architecture/11-risks.md) | Risks and technical debt |
| [12 Glossary](architecture/12-glossary.md) | Terms |

## Guides

| Doc | What |
|---|---|
| [guides/getting-started.md](guides/getting-started.md) | From clone to running app |
| [guides/development.md](guides/development.md) | Workflow, where code goes, adding features and screens |
| [guides/testing.md](guides/testing.md) | Running and writing tests |
| [guides/troubleshooting.md](guides/troubleshooting.md) | Common problems and fixes |

## Reference

| Doc | What |
|---|---|
| [reference/data-models.md](reference/data-models.md) | Database schema, domain models, group link format |
| [reference/configuration.md](reference/configuration.md) | Build config, secrets, in-app settings |
| [reference/module-interfaces.md](reference/module-interfaces.md) | Repositories, use cases, feature entry point |

## Operations

| Doc | What |
|---|---|
| [operations/deployment.md](operations/deployment.md) | Release steps, verify, roll forward |
| [operations/runbook.md](operations/runbook.md) | Routine tasks and playbooks |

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
| [plan/pending-items.md](plan/pending-items.md) | What is left to build, check and release. **Open items** |
| [plan/implementation-plan.md](plan/implementation-plan.md) | Original architecture and engineering plan |
| [plan/counter-redesign.md](plan/counter-redesign.md) | Multiple japa counts, list page, views |
| [plan/count-groups.md](plan/count-groups.md) | Groups with shared targets and dates |
| [plan/japa-master-and-group-view.md](plan/japa-master-and-group-view.md) | Master page (groups + ungrouped counts) and group page (Active / Completed). **Design** |
| [plan/ios.md](plan/ios.md) | Run Prana on your own iPhone (free Apple ID, built on the Mac). **Plan** |

## CI

| Doc | What |
|---|---|
| [ci/branch-protection.md](ci/branch-protection.md) | Required checks for `main` (if you use pull requests) |
