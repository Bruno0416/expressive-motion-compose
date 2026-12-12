# Agent rules

Short, topic-scoped rules. [AGENTS.md](../AGENTS.md) holds the non-negotiable ones.

## Working method

- Read the relevant doc before editing: API changes [docs/api.md](../docs/api.md), tests
  [docs/testing.md](../docs/testing.md), CI [docs/ci-cd.md](../docs/ci-cd.md), releases
  [docs/release.md](../docs/release.md).
- Keep changes small and proportional; no speculative abstractions.
- Never discard uncommitted work you did not create.

## Kotlin and Compose (library)

- One package, `io.github.bruno0416.motion`; files stay cohesive (one concern per file).
- Read animated values in `graphicsLayer {}` or draw blocks; allocate nothing per frame.
- Every animation is interruptible: `Animatable`, transitions, state targets.
- Every number comes from `MotionTokens`; every helper honours `isReducedMotion()`.
- Pure logic goes into pure functions/objects (internal if not API) and gets JVM unit tests.
- No `@OptIn` of experimental Compose API in public signatures.

## Public API

- `./gradlew :motion:apiCheck` must pass. For an intended change run `:motion:apiDump`, review the
  diff, add a CHANGELOG entry, pick the SemVer bump.
- Prefer adding over changing; deprecate before removing (`@Deprecated` with `ReplaceWith`).

## Tests

- Unit tests are deterministic and test real logic; no tests that only restate a constant without a
  reason. Instrumented tests must at least compile (`assembleAndroidTest`).
- Benchmarks: never write numbers that were not measured on a device.

## Playground

- Standalone: depends on the library, Compose and Material 3 only; no network, no assets, no
  other private library.
- New demos use existing library APIs; keep `Demo` enum names stable (they are test tags used by the
  smoke test and the benchmarks).

## Dependencies and security

- Add a dependency only with a real consumer; pin it in `gradle/libs.versions.toml` and refresh the
  locks (`./gradlew resolveAllDependencies --write-locks`).
- No secrets in the repository, logs or artifacts. `local.properties` stays untracked.

## CI and releases

- Every workflow job: `if: vars.CI_ENABLED == 'true'`, `timeout-minutes`, top-level
  `permissions: contents: read`, actions pinned by SHA (`scripts/check_workflows.py`).
- Releases are drafts only; never publish to Maven Central or push tags from a workflow.
