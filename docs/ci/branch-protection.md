# Branch Protection (manual, one-time)

CI runs automatically, but **blocking merges on red** requires a repository
setting that can't live in the repo. Configure it once on GitHub after pushing.

## Required settings for `main`

GitHub → **Settings → Branches → Add branch ruleset** (or *Branch protection
rule*) for `main`:

- ✅ **Require a pull request before merging** (no direct pushes to `main`)
- ✅ **Require status checks to pass before merging**, and select:
  - `verify` (the job in [`.github/workflows/pr.yml`](../../.github/workflows/pr.yml))
- ✅ **Require branches to be up to date before merging**
- ✅ **Do not allow bypassing the above settings** (applies to admins too)

Equivalent via the GitHub CLI:

```bash
gh api -X PUT repos/<owner>/<repo>/branches/main/protection \
  -H "Accept: application/vnd.github+json" \
  -f 'required_status_checks[strict]=true' \
  -f 'required_status_checks[contexts][]=verify' \
  -f 'enforce_admins=true' \
  -f 'required_pull_request_reviews[required_approving_review_count]=1' \
  -f 'restrictions=' 
```

> The status-check context name is the **job id** (`verify`). It appears in the
> checks list only after the workflow has run at least once, so open one PR
> first, then add the check to the rule.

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
