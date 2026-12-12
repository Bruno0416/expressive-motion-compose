# CI/CD and branching

## Current state: GitHub Actions suspended

Every job of every workflow is gated by the repository variable `CI_ENABLED` and is **skipped**
until it is `true`. While CI is suspended, `scripts/preflight.sh` is the gate: run it on the exact
commit you promote and keep its summary as evidence. Re-enabling: [reenable-ci.md](reenable-ci.md).

**A skipped job is never evidence.** A green check mark on a run whose jobs were all skipped proves
nothing; only a job that ran and passed, or a local preflight on the same commit, counts.

## Local-first

1. Develop on a short-lived branch; run `scripts/preflight.sh` before every push.
2. Never push to test CI ("experimental pushes"); reproduce and fix CI failures locally first.
3. Instrumented tests and benchmarks need a device: `scripts/preflight.sh --device` and
   `./gradlew :benchmarks:connectedBenchmarkAndroidTest` (see [performance.md](performance.md)).

## Branching model

```mermaid
flowchart LR
    f["feature/* or fix/*"] -- "PR (draft until preflight passes)" --> c[candidate]
    c -- "promotion PR" --> m[main]
    m -- "release workflow (manual)" --> r["draft GitHub release v<version>"]
```

| Branch | Purpose | Rules |
|---|---|---|
| `feature/*`, `fix/*`, `docs/*`, `chore/*` | one change each | Conventional Commits; rebased on `candidate` |
| `candidate` | integration | only through pull requests; never force-pushed |
| `main` | released or releasable state | only through a promotion PR from `candidate`; never pushed to directly or force-pushed |
| tags `v<semver>` | releases | created by publishing a reviewed draft release; never moved |

**Promotion while CI is suspended** is manual: check out the exact `candidate` commit, run
`scripts/preflight.sh`, record the summary and the SHA in the promotion PR description, then merge.
Instrumented tests (`--device`) are required for a release promotion.

## Workflows

### `ci.yml`

Triggers: push to `main` and `candidate`, every pull request, manual dispatch. Top-level
`permissions: contents: read`; one concurrency group per PR or ref (PR runs cancel superseded ones).

| Job | Command | Timeout |
|---|---|---|
| `build` | wrapper validation; `:motion:assembleRelease :playground:assembleDebug` | 30 min |
| `unit-tests` | `:motion:testDebugUnitTest` (reports uploaded on failure) | 30 min |
| `lint` | `:motion:lintDebug :playground:lintDebug` (reports uploaded) | 30 min |
| `api-check` | `:motion:apiCheck` | 20 min |
| `dependency-locks` | `resolveAllDependencies` | 20 min |
| `docs` | `scripts/check_docs_links.py`, `scripts/check_independence.sh` | 10 min |
| `benchmarks` | `:benchmarks:assemble :playground:assembleBenchmark :motion:assembleAndroidTest :playground:assembleAndroidTest` | 30 min |
| `instrumented` | emulator (API 35, animations **on**), `connectedDebugAndroidTest` for both modules; only on `workflow_dispatch` with `instrumented = true` | 60 min |

`scripts/check_workflows.py` (run by preflight) enforces: valid YAML, `contents: read` at the top
level, every job gated by `CI_ENABLED` with a timeout, and every action pinned to a full commit SHA.

### `release.yml`

Manual only; see [release.md](release.md).

## Pinned actions

| Action | Pin |
|---|---|
| `actions/checkout` | `3d3c42e5aac5ba805825da76410c181273ba90b1` (v7.0.1) |
| `actions/setup-java` | `d1374f8ac74474200d16ef8ecee22c7ae7a51880` (v6.3.0) |
| `actions/setup-python` | `6d4fd22b20465ccc0f7354476588e8df7c9ca0e0` (v7.1.0) |
| `actions/upload-artifact` | `cf430e030ddbb5b0abf93d22962f4752f3646cd9` (v7.0.2) |
| `actions/download-artifact` | `9000827ccba6bdab643e8b6fd33ac0654aef8333` (v8.0.2) |
| `gradle/actions/setup-gradle`, `gradle/actions/wrapper-validation` | `8da46b539cd8fe6ab27ca75128919a18d757604c` (v6.4.1) |
| `reactivecircus/android-emulator-runner` | `a421e43855164a8197daf9d8d40fe71c6996bb0d` (v2.38.0) |

Never use tag-only references. Update a pin by resolving the new release tag to its commit and
reviewing the action's changes.
