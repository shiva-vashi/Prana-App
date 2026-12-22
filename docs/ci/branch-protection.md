# Branch Protection (manual, one-time)

CI runs automatically, but **blocking merges on red** requires a repository
setting that can't live in the repo. Configure it once on GitHub after pushing.

## Required settings for `main`

GitHub → **Settings → Branches → Add branch ruleset** (or *Branch protection
rule*) for `main`:

- ✅ **Require a pull request before merging** (no direct pushes to `main`), with
  0 required approvals while there is only one maintainer
- ✅ **Require status checks to pass before merging**, and select:
  - `verify` (the job in [`.github/workflows/pr.yml`](../../.github/workflows/pr.yml))
  - `review / Dependency Review` (the shared Dependency Review workflow,
    [`.github/workflows/dependency-review.yml`](../../.github/workflows/dependency-review.yml))
- ✅ **Require branches to be up to date before merging**
- ✅ **Do not allow bypassing the above settings** (applies to admins too)

Equivalent via the GitHub CLI:

```bash
gh api -X PUT repos/<owner>/<repo>/branches/main/protection \
  -H "Accept: application/vnd.github+json" \
  -f 'required_status_checks[strict]=true' \
  -f 'required_status_checks[contexts][]=verify' \
  -f 'required_status_checks[contexts][]=review / Dependency Review' \
  -f 'enforce_admins=true' \
  -f 'required_pull_request_reviews[required_approving_review_count]=0' \
  -f 'restrictions=' 
```

> The status-check context name is the **job id** (`verify`). A check from a
> shared workflow is named `<caller job id> / <shared job name>`
> (`review / Dependency Review`). A check appears in the list only after it has
> run at least once, so open one PR first, then add it to the rule.
>
> Don't require `lint / actionlint`: Workflow Lint runs only when a PR changes
> `.github/workflows/`, and a required check that never runs blocks the merge.

## The iOS build

`pr.yml` also has an `ios` job: an unsigned Simulator build of the `iosApp`
scheme on a macOS runner, which compiles the shared Kotlin code and the Swift
app. It runs no tests. It isn't a required check; add `ios` to the list above
if a broken iOS build should block merges.

## The end-to-end tests

The `e2e` job in `pr.yml` runs the instrumented tests on an API 37.2 (Android 17) emulator.
It isn't a required check. Add `e2e` to the list above if a failure should block merges;
the cost is that an emulator that fails to start then blocks them too.

## What the check enforces

The `verify` job (`pr.yml`) fails — and therefore blocks merge — on any of:

| Gate | Task |
| --- | --- |
| Formatting | `ktlintCheck` |
| Static analysis | `detekt` |
| Tests | `test` |
| Coverage report | `koverXmlReport` |
| Android Lint | `:androidApp:lintDebug` |
| Compiles + shrinks config | `assembleDebug` |

Coverage **thresholds** (gating at a %) and the Koin DI `verify` check are wired
in later phases (3 and 5) and will be added to this job then.

## Hardening (later)

- Pin each GitHub Action to a commit SHA instead of a tag (Section 12/13).
- Enable Dependabot/Renovate for action and dependency updates.
- Add secret scanning (gitleaks) as an additional required check (Phase 6).
