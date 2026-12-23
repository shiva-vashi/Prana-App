# KMP + Compose Multiplatform — Barebones Enterprise App: Implementation Plan

> **History.** The design as it was written, kept because other pages link to it. The code has moved on:
> [Building blocks](../architecture/05-building-blocks.md) says how it is now.

Nov 27, 2026 · Owner: @veerendra hari Masina

> Target: an Android-first app (devotional reader / japa counter / regional calendar) built on Kotlin Multiplatform + Compose Multiplatform, structured so iOS and desktop are added later with no rewrite. Minimal feature surface, complete enterprise foundation.

## 1. Scope & Definition

## 1. Scope & Definition

**"Barebone but enterprise-grade" means a thin feature surface on a complete foundation.** You build exactly one real feature, but every cross-cutting concern a large team would demand — architecture, DI, testing, CI/CD, security, observability, release discipline — is wired in from commit one. The point is not to ship many features; it is to prove the skeleton is production-shaped so feature work later is pure addition, never refactor.

**The one vertical slice: a Japa Counter.** It is the simplest feature that still touches every layer end-to-end: tap to increment → MVI intent → use case → repository → local database write → state flows back → UI recomposes; plus a reset and a per-day history read. If the architecture holds for the counter, it holds for the reader and the panchang modules you add next.

**In scope (the foundation):**

- Android app running from a shared KMP/Compose Multiplatform codebase, structured for iOS/desktop later with no UI rewrite.
- One feature (Japa Counter) implemented through all layers with full test coverage.
- All infrastructure: modularization, DI, navigation, local persistence, error model, logging, theming, CI/CD, quality gates, crash/analytics abstraction, signing, release pipeline.

**Explicit non-goals (deliberately deferred):**

- No backend, auth, or network sync in the slice (local-first; a `Ktor` client is scaffolded but unused until needed).
- No iOS/desktop targets *built* yet — the code is structured for them, but you ship Android first.
- No second feature. Reader and panchang modules are proven out by copying the slice's pattern, not built here.
- No remote config / feature-flag service, no A/B testing, no paid analytics vendor.

## 2. Enterprise Standards This Plan Must Satisfy

## 2. Enterprise Standards This Plan Must Satisfy

This is the master checklist. Every item is cross-checked in Section 18. If a row here has no home in the plan, the plan is incomplete.

| # | Standard | Category | Non-negotiable? |
| --- | --- | --- | --- |
| 1 | Layered architecture with enforced dependency rule | Architecture | Yes |
| 2 | Modularization (feature/core module split) | Architecture | Yes |
| 3 | Unidirectional data flow / MVI state management | Architecture | Yes |
| 4 | Dependency injection, no manual singletons | Architecture | Yes |
| 5 | Type-safe navigation, decoupled from features | Architecture | Yes |
| 6 | Local-first persistence with a repository boundary | Data | Yes |
| 7 | DTO / entity / domain model separation + mappers | Data | Yes |
| 8 | Explicit error model (no swallowed exceptions) | Reliability | Yes |
| 9 | Structured, leveled logging | Observability | Yes |
| 10 | Crash reporting behind a vendor-neutral interface | Observability | Yes |
| 11 | Analytics behind a vendor-neutral interface | Observability | Recommended |
| 12 | Test pyramid: unit + integration + UI + screenshot | Quality | Yes |
| 13 | Static analysis (Detekt, ktlint, Android Lint) | Quality | Yes |
| 14 | Code coverage measured and gated | Quality | Recommended |
| 15 | Version catalog + convention (build-logic) plugins | Build | Yes |
| 16 | Build variants/flavors + reproducible builds | Build | Yes |
| 17 | CI on every PR (build, test, lint) | CI/CD | Yes |
| 18 | Automated, signed release pipeline | CI/CD | Yes |
| 19 | Secrets never in VCS; secure local storage | Security | Yes |
| 20 | R8/ProGuard shrink + obfuscate for release | Security | Yes |
| 21 | Dependency vulnerability + license scanning | Security | Recommended |
| 22 | Accessibility (TalkBack, touch targets, contrast) | UX | Yes |
| 23 | Internationalization + locale/regional-calendar ready | UX | Yes |
| 24 | Design system / theming (Material 3, light+dark) | UX | Yes |
| 25 | Semantic versioning + changelog + release checklist | Process | Yes |
| 26 | Documentation: README, ADRs, module docs | Process | Recommended |
| 27 | Data privacy / minimization (local-first, consent) | Compliance | Yes |

## 3. Target Architecture

## 3. Target Architecture

&#91;embedded content: clean architecture, 3 layers with the dependency rule\]

The rule is enforced by module boundaries (Section 4): `:domain` has no dependency on `:data` or `:ui`, so the compiler rejects a violation. Add a feature by adding a use case plus a screen; the domain core and everything beneath it stays untouched. On KMP, every layer lives in `commonMain`; only platform specifics (database driver, secure storage, crash SDK) drop into `androidMain` via `expect`/`actual`, which is exactly what lets iOS slot in later with no rewrite of logic or UI.

## 4. Module Structure

## 4. Module Structure

Multi-module Gradle, so the dependency rule is compiler-enforced and build caching is per-module. Start with this tree; each feature added later is one new `:feature:*` module that depends only on `:core:*`, never on another feature.

```
root/
  settings.gradle.kts              # declares every module + version-catalog repos
  build.gradle.kts                 # root plugins, nothing app-specific
  gradle/libs.versions.toml        # the single source of truth for versions
  build-logic/                     # convention plugins (see Section 10)
    convention/                    #   e.g. kmp.library, kmp.feature, android.app
  composeApp/                      # Android application module (entry point)
    src/androidMain                #   Activity, Application, DI start, manifest
    src/commonMain                 #   App composable, root navigation host
  core/
    model/                         # domain models (pure Kotlin, no deps)
    domain/                        # use cases + repository INTERFACES
    data/                          # repository impls + mappers + data sources
    database/                      # SQLDelight schema, DAO, driver (expect/actual)
    datastore/                     # typed preferences wrapper
    network/                       # Ktor client (scaffolded, unused in slice)
    common/                        # Result type, dispatchers, error model
    designsystem/                  # Material 3 theme, tokens, shared components
    ui/                            # shared UI utilities (previews, modifiers)
    testing/                       # test doubles, fixtures, coroutine test rules
    analytics/                     # vendor-neutral analytics + crash interfaces
  feature/
    counter/                       # THE vertical slice: UI + ViewModel + wiring
  iosApp/                          # thin Swift shell (added when iOS starts)
```

**Dependency directions (enforced):** `:feature:counter` -> `:core:domain`, `:core:designsystem`, `:core:common`. `:core:data` -> `:core:domain`, `:core:database`, `:core:datastore`, `:core:network`. `:core:domain` -> `:core:model` only. `:composeApp` -> every feature + the DI graph. No feature depends on another feature; cross-feature reuse goes through a `:core` module.

**Why this split:** parallel builds and caching, a hard wall around the domain, and feature isolation so two people (or future-you six months apart) never collide. It is the Now in Android structure trimmed to what a solo/small team actually maintains.

## 5. Tech Stack & Decisions

## 5. Tech Stack & Decisions

Every choice below is permissively licensed (Apache 2.0 or MIT) and safe for a commercial product. Pin the latest stable of each in `libs.versions.toml` at scaffold time; the versions shown are indicative as of late 2026.

| Concern | Choice | License | Why this one |
| --- | --- | --- | --- |
| Language | Kotlin 2.x | Apache 2.0 | One language across all targets |
| Shared UI | Compose Multiplatform 1.8+ | Apache 2.0 | iOS stable since May 2025; same UI code on Android now |
| DI | Koin 4.x | Apache 2.0 | KMP-native, runtime, no annotation processor; simplest for small teams |
| Local DB | SQLDelight 2.x | Apache 2.0 | True KMP, compile-time-checked SQL, type-safe; local-first fit |
| Preferences | AndroidX DataStore (multiplatform) | Apache 2.0 | Typed, async, replaces SharedPreferences |
| Networking | Ktor client 3.x | Apache 2.0 | KMP HTTP; scaffolded for later sync |
| Serialization | kotlinx.serialization | Apache 2.0 | Multiplatform JSON, compiler-backed |
| Async | kotlinx.coroutines + Flow | Apache 2.0 | Standard concurrency + reactive state |
| Date/time | kotlinx-datetime | Apache 2.0 | Multiplatform; essential for a panchang/calendar app |
| Navigation | Compose Multiplatform Navigation | Apache 2.0 | Type-safe routes, KMP-ready |
| Build | Gradle (Kotlin DSL) + version catalog | Apache 2.0 | Convention plugins, reproducible |
| Lint | Detekt + ktlint + Android Lint | Apache 2.0 / MIT | Static analysis + formatting |
| Unit test | Kotlin Test + Turbine + MockK | Apache 2.0 / MIT | Flow assertions + mocking |
| UI test | Compose UI test + Roborazzi (screenshots) | Apache 2.0 | Interaction + visual regression |
| CI/CD | GitHub Actions | proprietary (free tier) | Standard, free for this scale |
| Crash/analytics | Interface in `:core:analytics` | n/a | No vendor lock-in; see Section 15 |

**Decisions worth stating explicitly:**

1. **SQLDelight over Room.** Room now has KMP support, but SQLDelight is more mature cross-platform and gives compile-time SQL checking. If you prefer Room's API, it is a valid swap — just commit to one and record it as an ADR.
2. **Koin over Dagger/Hilt.** Hilt is Android-only and does not cross to KMP. Koin is the pragmatic KMP default. The cost: DI errors surface at runtime, not compile time — mitigated by a Koin module-verification test in CI.
3. **Shared UI (not native-per-platform).** For a content/counter app the UI is not platform-exotic, so sharing Compose UI maximizes reuse. Keep a `:core:designsystem` seam so a native iOS "hero" screen is possible later without touching features.

## 6. Cross-Cutting Concerns

## 6. Cross-Cutting Concerns

**Dependency injection (Koin).** Each module exposes one Koin module (`counterModule`, `dataModule`, ...). The app aggregates them at startup. A CI test calls Koin's `checkModules()`/`verify()` so a missing binding fails the build, not the user's device. ViewModels are resolved via Koin, never constructed by hand.

**Navigation.** One `NavHost` in `:composeApp`, type-safe routes defined as `@Serializable` objects. Features expose a `NavGraphBuilder` extension and never reference each other's routes directly — navigation between features is mediated by the app module. Deep links are declared centrally.

**Error model.** No raw exceptions cross a layer boundary. Define a sealed `AppError` (e.g. `Storage`, `Network`, `Validation`, `Unknown`) in `:core:common` and a `Result<T>`-style wrapper (`Outcome<T>`). Use cases return `Outcome`; the data layer maps exceptions to `AppError` at the boundary; the ViewModel maps `AppError` to user-facing UI state. Nothing is silently caught and dropped.

**Logging.** A `Logger` interface in `:core:common` with leveled methods (`debug`/`info`/`warn`/`error`), an Android `Logcat` implementation (debug builds) and a no-op or crash-reporter-backed implementation (release). No `println`, no `Log.d` scattered in features — inject the logger. Never log PII or user content.

**Configuration / BuildConfig.** Environment values (base URL, flavor name, flags) come from a typed `AppConfig` provided via DI, sourced from Gradle `buildConfigField` per variant. No magic strings in code; no secrets in config (Section 13).

**Threading.** A `DispatcherProvider` abstraction (`io`/`default`/`main`) injected everywhere, so tests swap in a test dispatcher. Use cases are `suspend`; the UI collects `StateFlow`. Repositories expose `Flow` for observable data (the counter's live total).

## 7. The Vertical Slice

## 7. The Vertical Slice

The Japa Counter, built through every layer. This is the reference pattern every later feature copies. Behaviour: show today's count, increment on tap, reset with confirm, and keep a per-day history.

**`:core:model`**

- `JapaSession(date: LocalDate, count: Int)` — immutable domain model.

**`:core:domain`**

- `CounterRepository` (interface): `observeToday(): Flow<JapaSession>`, `increment(): Outcome<Unit>`, `reset(): Outcome<Unit>`, `observeHistory(): Flow<List<JapaSession>>`.
- Use cases, one action each: `IncrementCountUseCase`, `ResetCountUseCase`, `ObserveTodayUseCase`, `ObserveHistoryUseCase`.

**`:core:database` + `:core:data`**

- SQLDelight table `JapaSessionEntity(date TEXT PRIMARY KEY, count INTEGER)` with generated queries.
- `CounterRepositoryImpl` implements the interface, maps `Entity <-> JapaSession`, wraps DB exceptions into `AppError.Storage`, exposes `Flow` from SQLDelight's query flow.

**`:feature:counter` (presentation, MVI)**

- `CounterState(todayCount: Int, history: List<JapaSession>, isLoading: Boolean, error: UiError?)` — immutable.
- `CounterIntent`: `Increment`, `Reset`, `ConfirmReset`, `DismissError`.
- `CounterViewModel`: holds `StateFlow<CounterState>`, receives intents, calls use cases, reduces results into new state. No business logic in the composable.
- `CounterScreen(state, onIntent)` — stateless composable; a stateful wrapper wires it to the ViewModel via Koin.

**Flow of one tap:** `CounterScreen` emits `Increment` -> `CounterViewModel` calls `IncrementCountUseCase` -> `CounterRepositoryImpl.increment()` writes to SQLDelight -> the `observeToday` Flow emits the new total -> ViewModel reduces it into `CounterState` -> Compose recomposes. Pure unidirectional loop, no shortcuts.

**Acceptance:** tapping increments and survives app restart (persisted); reset asks for confirmation; history shows prior days; every class above has a test (Section 9). When this slice is green end-to-end with tests and passes CI, the skeleton is proven.

## 8. Data Layer Design (Local-First)

## 8. Data Layer Design (Local-First)

**Local-first means the device database is the source of truth.** The UI only ever reads from and writes to the local store; any future server sync reconciles into that store in the background. The app is fully functional offline because offline is the default, not a fallback.

**Three model types, never mixed:**

- **Entity** — the SQLDelight row shape, owned by `:core:database`. Storage-specific.
- **Domain model** — the clean Kotlin type in `:core:model` the rest of the app uses.
- **DTO** — the wire shape for network, owned by `:core:network`. Unused in the slice but the seam exists.

Mappers (`Entity.toDomain()`, `Dto.toDomain()`) live in `:core:data`. A storage or wire change never leaks past the repository.

**Repository boundary.** Interfaces live in `:core:domain`; implementations in `:core:data`. The repository is the only thing that knows SQLDelight, DataStore, or Ktor exist. It exposes `Flow` for observable reads (so the UI updates reactively) and `suspend` functions returning `Outcome` for writes.

**Persistence split:**

- **SQLDelight** — structured/relational data (sessions, readings, calendar entries). Reactive queries via `asFlow()`.
- **DataStore** — small key-value preferences (theme, selected deity, last-opened tab). Never business data.
- **Driver via expect/actual** — `AndroidSqliteDriver` in `androidMain`, `NativeSqliteDriver` in `iosMain` later. The common code is driver-agnostic.

**Migrations from day one.** SQLDelight `.sq` schema versioning + a migration test that verifies upgrades from each prior schema. Shipping a DB with no migration strategy is a guaranteed enterprise failure; wire it before the first release, not after the first crash.

**Data integrity.** Writes that must not partially apply run in a SQLDelight `transaction {}`. Regional-calendar data that ships with the app is bundled as a read-only asset and loaded on first run, versioned alongside the schema.

## 9. Testing Strategy

## 9. Testing Strategy

The test pyramid: many fast tests low down, few slow tests up top. Every layer of the slice is tested, and the suite runs in CI on every PR.

| Layer | What is tested | Tools | Where it runs | Target |
| --- | --- | --- | --- | --- |
| Domain / use cases | Logic in isolation, pure functions | Kotlin Test | `commonTest`, JVM | \~100% |
| ViewModel / MVI | Intent -> state transitions, error mapping | Kotlin Test, Turbine, fake repo | `commonTest`, JVM | High |
| Repository / mappers | Entity<->Domain, error wrapping, Flow emissions | Kotlin Test + in-memory SQLDelight driver | `commonTest`/`androidTest` | High |
| DB migrations | Each schema upgrade path | SQLDelight migration test | JVM | Every migration |
| DI graph | All bindings resolve | Koin `verify()` | JVM | Pass/fail |
| UI behaviour | Tap increments, reset confirms, error shows | Compose UI test | `androidTest` / instrumented | Key flows |
| Visual regression | Screens match baseline in light + dark | Roborazzi screenshots | JVM (Robolectric) | Key screens |

**Principles:**

- **Test behaviour, not implementation.** Assert what the user/caller observes (state, output), not internal method calls. This is the Now in Android approach: fakes that implement the real interface, not mocks that assert call sequences.
- **Fakes over mocks** for repositories and data sources — a `FakeCounterRepository` in `:core:testing` reused across every test that needs one.
- **Deterministic.** Inject the test dispatcher and a fixed clock; no real time, no real I/O, no flakiness.
- **Screenshot tests are the a11y and theming safety net** — they catch contrast and layout regressions in both themes automatically.

**Coverage.** Measure with Kover; gate domain + data at a real threshold (e.g. 80%). Do not chase 100% on UI glue — coverage is a smoke detector, not a scoreboard.

## 10. Build & Tooling

## 10. Build & Tooling

**Version catalog (`gradle/libs.versions.toml`).** The single source of truth for every dependency and plugin version. No version literals in any `build.gradle.kts`. This alone prevents the most common enterprise rot: drifting, mismatched versions across modules.

**Convention plugins (`build-logic/`).** Shared Gradle logic lives in precompiled convention plugins so module build files stay \~5 lines each. Define at least:

- `kmp.library` — applies the KMP plugin, common targets, shared compiler flags (JVM 17, warnings-as-errors where sane).
- `kmp.feature` — `kmp.library` + Compose + the DI and testing deps a feature always needs.
- `android.application` — the app module: SDK versions, signing, variants, R8.
- `quality` — wires Detekt, ktlint, Kover into every module uniformly.

A new module then reads: `plugins { id("kmp.feature") }` and nothing else. This is what makes the app "implemented very easily" — adding a module is one line, not copied boilerplate.

**Build variants / flavors:**

- Build types: `debug` (no shrink, debuggable, `.dev` app id suffix) and `release` (R8, signed, shrunk).
- Flavors (optional but recommended): `dev` and `prod` to isolate config (e.g. analytics on/off, different app id). Keeps test installs off production data.

**Signing.** Debug uses the standard debug keystore. Release signing config reads the keystore path and passwords from environment variables / `~/.gradle/gradle.properties` (never committed) or the CI secret store. The upload key is backed up offline; for Play, enroll in Play App Signing.

**Reproducibility.** Pin the Gradle wrapper version, the AGP/Kotlin versions, and JDK (17) in CI. A build on CI and a build on your machine produce the same artifact.

**Toolchain.** Gradle JVM toolchain pinned to 17 so no one's local JDK drift breaks the build.

## 11. Quality Gates

## 11. Quality Gates

Gates are automated and enforced in CI — a human reviewer should never be the first to catch a formatting or style issue. Nothing merges red.

| Gate | Tool | Enforced where | Fails build on |
| --- | --- | --- | --- |
| Formatting | ktlint (or Detekt formatting) | pre-commit hook + CI | Any unformatted file |
| Static analysis | Detekt (with a tuned ruleset) | CI on every PR | New violations above baseline |
| Android lint | Android Lint | CI on `:composeApp` | Errors (warnings tracked) |
| Coverage | Kover | CI | Below threshold on domain/data |
| DI integrity | Koin verify test | CI | Unresolved binding |
| Tests | full test suite | CI | Any failing test |

**Setup notes:**

- Generate a **Detekt baseline** once so existing code does not block you, then fail only on *new* violations. Tighten the ruleset over time.
- Run formatting + Detekt in a **pre-commit hook** (e.g. a git hook installed by a Gradle task) so issues are caught before CI even runs — faster feedback, cheaper CI.
- Keep one shared Detekt + ktlint config at the root, applied to all modules by the `quality` convention plugin, so rules never diverge per module.
- **Branch protection** on `main`: required status checks = build, test, lint, coverage. No direct pushes; no merge while red.

The principle: quality is a property of the pipeline, not of anyone's discipline on a given day.

## 12. CI/CD Pipeline

## 12. CI/CD Pipeline

GitHub Actions, two workflows: **PR** (fast feedback) and **Release** (tag-triggered).

**PR workflow (on every pull request):**

1. Checkout + set up JDK 17 + Gradle cache (actions/cache or gradle/actions).
2. `ktlintCheck` / Detekt — fail fast on style.
3. `:core` + `:feature` unit tests (`commonTest`, JVM) + Kover coverage.
4. Koin `verify` test.
5. Roborazzi screenshot verification.
6. Android Lint on `:composeApp`.
7. Assemble `debug` APK (proves it compiles and shrinks config is valid).
8. Upload reports (test, coverage, lint, screenshot diffs) as artifacts.

All required as branch-protection checks. Target: under \~10 minutes with caching.

**Release workflow (on a `v*` git tag):**

1. Everything in the PR workflow, plus:
2. Decode signing keystore from a CI secret; assemble `release` App Bundle (`.aab`) with R8.
3. Run instrumented tests on an emulator (or a device-farm action) for the key flows.
4. Generate the changelog from Conventional Commits.
5. Upload the signed `.aab` to the Play Console internal/closed track via a publisher action (or attach to a GitHub Release for manual upload at first).

**Secrets** (keystore, passwords, Play service account, analytics keys) live only in GitHub Actions encrypted secrets — never in the repo. See Section 13.

**Caching + concurrency:** cache Gradle + Konan (KMP native) directories; cancel superseded runs on the same branch to save minutes. Pin action versions by SHA for supply-chain safety.

**Start simple:** the PR workflow is the must-have on day one. The full release automation can land in Phase 6 — before the first real release, not after.

## 13. Security & Privacy

## 13. Security & Privacy

**Secrets.** Nothing sensitive in version control, ever. Keystores, signing passwords, API keys, Play service accounts live in CI encrypted secrets and local `gradle.properties` outside the repo. Add a `.gitignore` for `*.keystore`, `*.jks`, `local.properties`, `secrets.*`. Add a secret-scanning check (e.g. gitleaks) to CI so an accidental commit is caught.

**Code hardening (release).** R8 enabled: shrink, optimize, and obfuscate. Maintain `proguard-rules.pro` with keep rules for serialization and reflection-using libs. Strip logging in release via R8 rules. This is both size and a reverse-engineering speed bump.

**Secure local storage.** The counter data is not sensitive, but build the seam now: an encrypted-storage abstraction so anything sensitive later (tokens, personal notes) uses platform keystore-backed encryption (`EncryptedSharedPreferences` / SQLCipher on Android; Keychain on iOS) via `expect`/`actual`. Never hand-roll crypto.

**Network (when added).** HTTPS only, TLS, and certificate/public-key pinning for any first-party API. Configure Ktor's client with a sane timeout and no cleartext traffic (`usesCleartextTraffic=false` in the manifest).

**Dependency + supply chain.** Enable Dependabot/Renovate for version PRs. Add an OWASP dependency-check (or GitHub's dependency scanning) and a license check in CI so a copyleft dependency can't slip into a commercial build unnoticed. Pin CI actions by commit SHA.

**Privacy / data minimization.** Local-first is your biggest privacy asset: data stays on device by default. Collect nothing you don't need. Analytics (Section 15) is opt-in or anonymous, declared in a privacy policy, and gated behind consent. Complete the Play Data Safety form truthfully. For a devotional app, treat usage data as sensitive-by-association and keep it on-device unless the user explicitly enables sync.

**Permissions.** Request the minimum; none for the counter slice. Each new permission is justified in code review.

## 14. Accessibility & Internationalization

## 14. Accessibility & Internationalization

**Accessibility (built in, not retrofitted):**

- Every interactive composable has a `contentDescription` / semantics; decorative elements are explicitly marked null.
- Touch targets at least 48x48 dp; the counter's tap area is generous by design.
- Respect system font scaling — use `sp`, never hard-coded text sizes; test at 200% scale.
- Color contrast meets WCAG AA in both themes; never convey state by color alone (the reset/confirm uses text + icon, not just red).
- Full TalkBack pass on the slice; the live count announces changes via a live-region semantic.
- Screenshot tests double as a theming/contrast guard.

**Internationalization (critical for this app):**

- No hard-coded user-facing strings. Use Compose Multiplatform resources (`stringResource`) with a shared `strings.xml`-equivalent per locale.
- Plan for Indic scripts from day one: Telugu, Sanskrit/Devanagari, Hindi, Tamil, etc. Bundle and test the fonts; verify complex-script shaping and line breaking render correctly in Compose.
- Externalize number formatting, dates, and plurals through locale-aware APIs; do not string-concatenate.
- Support RTL layout (`LocalLayoutDirection`) even if no RTL language ships first — the seam is cheap now, expensive later.

**Regional calendar / panchang specifics:**

- Calendar math (tithi, nakshatra, regional variants) lives in `:core:domain` as pure, unit-tested logic — never in the UI.
- Model locale + region + calendar-system as explicit inputs, not device defaults, since users often want a calendar for a region they are not physically in.
- Use `kotlinx-datetime` with explicit time zones; store dates as unambiguous ISO strings. Panchang calculations are notoriously timezone- and location-sensitive — make that an explicit, tested boundary, not an assumption.

## 15. Observability

## 15. Observability

**Everything behind an interface in `:core:analytics` — zero vendor lock-in.** Features depend only on your abstractions, never on a vendor SDK. Swapping Firebase for something else is then a one-module change.

- `CrashReporter` interface: `recordException(throwable, context)`, `log(message)`, `setKey(k, v)`. Implementations: a no-op for debug, a real one (Firebase Crashlytics / Sentry) wired only in release via DI.
- `AnalyticsTracker` interface: `track(event: AnalyticsEvent)` with a sealed, typed event hierarchy — no stringly-typed event names sprinkled across features. Events are defined once and reviewed.
- The `Logger` (Section 6) routes `error`-level logs into the crash reporter's non-fatal log in release.

**Privacy-respecting by construction:**

- Analytics is opt-in (or anonymous) and gated behind consent; the interface makes it trivial to supply a no-op implementation when the user declines.
- Never attach user content, counts, or PII to events — only coarse, non-identifying signals (screen viewed, feature used).
- A `DebugAnalyticsTracker` that just logs events lets you verify instrumentation locally without any vendor.

**What to actually measure (keep it minimal):** app start success, crash-free sessions, and a handful of funnel events (opened counter, completed a session). Resist the urge to track everything; every event is a privacy liability and a maintenance cost.

**Performance observability:** add a Baseline Profile (Section tie-in: Phase 6) and track cold-start time. Macrobenchmark is optional for a barebone app but the baseline profile is a cheap, large startup win worth taking early.

## 16. Release Management

## 16. Release Management

**Versioning.** Semantic versioning `MAJOR.MINOR.PATCH` for the user-facing `versionName`; a monotonically increasing integer `versionCode` derived from CI (e.g. build number or commit count). Both set in one place and read from the version catalog / Gradle, never hand-edited per module.

**Branching (keep it light).** Trunk-based: short-lived feature branches off `main`, PR + green CI to merge, `main` always releasable. Releases are cut by tagging `main`. Avoid heavy GitFlow for a solo/small team — it is overhead you will not maintain.

**Commits + changelog.** Conventional Commits (`feat:`, `fix:`, `chore:`...) so the changelog and the next version bump can be generated automatically from history.

**Release checklist (gate before every release):**

- [ ] CI green on the tagged commit (build, tests, lint, coverage)
- [ ] `versionName` + `versionCode` bumped
- [ ] Changelog updated
- [ ] Release `.aab` built with R8 and signed
- [ ] Smoke-tested on a physical device (install, core flow, no crash)
- [ ] Play Data Safety + store listing current
- [ ] Crash reporter symbols/mapping file uploaded for this version
- [ ] Rolled out to internal track first, then staged rollout to production

**Rollout discipline.** Use Play's staged rollout (e.g. 10% -> 50% -> 100%) watching the crash-free rate before widening. Keep the ability to halt a rollout. Upload the R8 mapping file every release or your crash reports are unreadable.

## 17. Phased Implementation Roadmap

## 17. Phased Implementation Roadmap

Build in this order. Each phase has a clear deliverable and an acceptance bar; do not start a phase until the previous one's bar is met. This ordering front-loads the foundation so no phase ever forces a refactor of an earlier one.

| Phase | Deliverable | Acceptance bar |
| --- | --- | --- |
| 0. Scaffold | Project from the official KMP wizard; Git repo; `.gitignore`; version catalog; empty module tree (Section 4) | `:composeApp` builds and launches a blank Android screen |
| 1. Build backbone | `build-logic` convention plugins; module build files reduced to one `plugins {}` line each | Every module applies its convention plugin; clean build is green |
| 2. Quality + CI | Detekt, ktlint, Kover wired via `quality` plugin; GitHub Actions PR workflow; branch protection | A PR runs build+lint+test and blocks merge when red |
| 3. Core plumbing | `:core:common` (error model, Result, dispatchers, Logger); DI bootstrap with Koin; theming in `:core:designsystem` | Koin `verify` test passes; app shows themed empty screen in light+dark |
| 4. Data layer | `:core:database` (SQLDelight + driver), `:core:data`, repository interface in `:core:domain`; migrations + tests | Repository reads/writes the counter table; migration test passes |
| 5. Vertical slice | `:feature:counter` full MVI slice; navigation host; all unit + ViewModel + UI + screenshot tests | Counter increments, persists across restart, resets with confirm; all tests green in CI |
| 6. Hardening | R8 + ProGuard rules; signing config; crash/analytics interfaces + release impls; baseline profile; secret scanning | Signed release `.aab` builds in CI; crash-free smoke test on device |
| 7. Release | Release workflow (tag -> signed `.aab`); changelog automation; Play internal track; Data Safety form | App installs from the internal track and runs clean |

**After Phase 7 the barebone is done** and genuinely enterprise-shaped. Adding the reader or panchang module is then just repeating Phase 5's pattern in a new `:feature:*` module — every other phase is already paid for, once.

**Suggested effort shape (solo):** Phases 0-3 are the heaviest (the foundation); 4-5 are the satisfying part where the feature appears; 6-7 are discipline, not difficulty. Do not skip 2 and 6 to "get to the feature faster" — that is exactly how the enterprise properties get lost.

## 18. Enterprise Standards Traceability Matrix

## 18. Enterprise Standards Traceability Matrix

The cross-check: every standard from Section 2, mapped to where the plan satisfies it and which phase delivers it. If a row were blank, the plan would have a hole. None are blank.

| # | Standard | Where addressed | Phase |
| --- | --- | --- | --- |
| 1 | Layered architecture + dependency rule | S3, S4 | 1, 3 |
| 2 | Modularization | S4 | 0, 1 |
| 3 | MVI / unidirectional flow | S6, S7 | 5 |
| 4 | Dependency injection | S5, S6 | 3 |
| 5 | Type-safe navigation | S6 | 5 |
| 6 | Local-first persistence + repository boundary | S8 | 4 |
| 7 | DTO/entity/domain separation + mappers | S8 | 4 |
| 8 | Explicit error model | S6 | 3 |
| 9 | Structured logging | S6 | 3 |
| 10 | Crash reporting (vendor-neutral) | S15 | 6 |
| 11 | Analytics (vendor-neutral) | S15 | 6 |
| 12 | Test pyramid | S9 | 2, 5 |
| 13 | Static analysis | S11 | 2 |
| 14 | Coverage gated | S9, S11 | 2 |
| 15 | Version catalog + convention plugins | S10 | 1 |
| 16 | Build variants + reproducible builds | S10 | 1, 6 |
| 17 | CI on every PR | S12 | 2 |
| 18 | Automated signed release | S12, S16 | 6, 7 |
| 19 | Secrets management + secure storage | S13 | 2, 6 |
| 20 | R8/ProGuard | S13 | 6 |
| 21 | Dependency + license scanning | S13 | 2 |
| 22 | Accessibility | S14 | 5 |
| 23 | Internationalization + regional calendar | S14 | 3, 5 |
| 24 | Design system / theming | S5, S14 | 3 |
| 25 | SemVer + changelog + release checklist | S16 | 7 |
| 26 | Documentation (README, ADRs) | S19 note + below | ongoing |
| 27 | Data privacy / minimization | S13, S15 | ongoing |

**Three cross-check passes (as requested):**

- **Pass 1 — coverage:** every one of the 27 standards maps to at least one section. No gaps.
- **Pass 2 — phase reachability:** every standard is delivered by a concrete phase in Section 17, so nothing is aspirational-only.
- **Pass 3 — the usual enterprise omissions, checked explicitly:** DB migrations (S8 ✔), DI graph verification in CI (S9/S12 ✔), R8 mapping-file upload (S16 ✔), accessibility + contrast as automated tests not manual hope (S9/S14 ✔), secrets scanning not just `.gitignore` (S13 ✔), staged rollout with a halt (S16 ✔). These are the items most "enterprise" starter plans quietly skip; each is named here.

**One documented gap:** formal ADRs (standard 26) are a lightweight habit, not a phase — keep a `docs/adr/` folder and write a short record each time you make a decision like "SQLDelight over Room." Flagged honestly rather than pretended complete.

## 19. Honest Reality Check — Right-Sizing

## 19. Honest Reality Check — Right-Sizing

You asked for enterprise standards and this plan delivers them. But "enterprise" exists to coordinate large teams and de-risk high-stakes systems. For a solo-built, local-first devotional app, some of it is genuine insurance and some is ceremony that will quietly cost you weeks. The honest split:

**Worth every hour (do not cut):**

- The layered/modular architecture and the dependency rule — this is what makes the KMP-to-cross-platform bet pay off instead of becoming a rewrite.
- DB migrations, signing, R8, the PR CI workflow, secrets hygiene. Skipping any of these creates a failure that is expensive *after* you have users.
- Accessibility and i18n seams — near-free now, painful to retrofit, and i18n is core to your actual product.

**Right-sized, not gold-plated (build the seam, defer the depth):**

- Crash/analytics: build the interfaces now, wire a real vendor only when you have users whose crashes you need to see. An unused Crashlytics integration is just risk.
- Screenshot tests, coverage gates: valuable, but tune the thresholds low enough that they help rather than nag a team of one.
- Flavors, device-farm instrumented tests: nice, not day-one.

**Be honest about the real risk here — it is not under-engineering.** For a solo developer the far more likely failure mode is spending two months perfecting convention plugins, CI matrices, and abstraction seams for an app that has zero users and whose core value (accurate panchang, a calm reading experience) is still unproven. This entire foundation is worth building *if* you are committed to shipping and maintaining a real product over years. If you are still validating whether the app is worth building, this plan is premature: cut to Phases 0, 3, 4, 5 (architecture + the feature), ship something people touch, and add 1, 2, 6, 7 once the app has earned them.

The discipline that matters most is not in this document — it is shipping Phase 5 to a real user before you have polished Phase 2 to perfection. Build the foundation, but let the feature, not the scaffolding, be the thing you fall in love with.

## 20. Definition of Done

## 20. Definition of Done

The barebone is complete when every box below is checked. This is the binary acceptance test for the whole scaffold.

- [ ] Repo builds clean from a fresh clone with one command (`./gradlew assembleDebug`)
- [ ] Module tree matches Section 4; dependency rule holds (a violation fails compilation)
- [ ] Every module applies a convention plugin; no version literals outside the catalog
- [ ] Japa Counter works: increment, persist across restart, reset-with-confirm, history
- [ ] Counter is implemented through all layers with MVI; no logic in composables
- [ ] Unit, ViewModel, repository, migration, UI, and screenshot tests all present and green
- [ ] Koin `verify` test passes
- [ ] Detekt, ktlint, Android Lint, and coverage all pass in CI
- [ ] PR workflow blocks merge on any red check; `main` is protected
- [ ] Release `.aab` builds signed, with R8, in CI from a tag
- [ ] No secrets in the repo; secret scanning active
- [ ] Accessibility pass on the slice (TalkBack, 48dp targets, AA contrast, font scaling)
- [ ] All strings externalized; at least one non-English locale renders (Indic script verified)
- [ ] Light + dark themes correct
- [ ] Crash + analytics interfaces exist with debug no-op and release implementations
- [ ] README explains setup; `docs/adr/` holds the key decisions
- [ ] App installs from Play internal track and runs clean on a physical device

When all seventeen are true, you have a barebone app that a demanding enterprise reviewer would accept as production-shaped — and a template you can clone for every feature after.
