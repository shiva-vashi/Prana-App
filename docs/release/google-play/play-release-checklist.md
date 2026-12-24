# Release Checklist

Gate every release on this list. Cutting a release is: bump the
version and run the [App Release workflow](../../../.github/workflows/app-release.yml),
which does the rest.

## Cutting a release

1. Ensure `main` is green and releasable (trunk-based; `main` is always shippable).
2. Bump `appVersionName` in [`gradle/libs.versions.toml`](../../../gradle/libs.versions.toml)
   following SemVer. `versionCode` is the App Release run number plus 1000, set automatically.
3. Update [`CHANGELOG.md`](../../../CHANGELOG.md) (move items out of *Unreleased*).
4. Merge that into `main` through a pull request, then run **Actions → App Release → Run workflow** with the version.
   Under **Use workflow from**, choose `main` (or `stage` for a pre-release). Tick **draft** until the Play listing is live.
5. App Release runs the full gate, builds the signed `.aab`, creates the
   `v*` tag, and publishes a GitHub Release with notes from `CHANGELOG.md` and the `.aab` attached.
   A draft gets its tag only when you publish it.

## Pre-release gate (enforced by CI, verify before widening rollout)

- [ ] CI green on the tagged commit (build, tests, lint, coverage, screenshots)
- [ ] `appVersionName` bumped; `versionCode` monotonic (App Release run number + 1000)
- [ ] Changelog updated
- [ ] Release `.aab` built with R8 and signed with the upload key
- [ ] Smoke-tested on a physical device (install, core flow, no crash)
- [ ] Play Data Safety form, health apps declaration and store listing current (see `play-publishing.md`)
- [ ] Rolled out to the internal track first, then staged to production

## Rollout discipline

Use Play's staged rollout (10% → 50% → 100%), watching the crash-free rate
before widening. Keep the ability to halt. The App Bundle holds the R8 mapping, so
Play shows readable crash reports without an upload.

## Secrets (GitHub Actions encrypted secrets — never in VCS)

| Secret | Purpose |
| --- | --- |
| `KEYSTORE_BASE64` | base64 of the upload keystore (`base64 -w0 upload.jks`) |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | upload key alias |
| `KEY_PASSWORD` | key password |
| `PLAY_SERVICE_ACCOUNT_JSON` | Play publisher service account (when automating upload) |
