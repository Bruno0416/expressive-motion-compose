# AGENTS.md

Entry point for every coding agent and for humans. Read it completely, then
[`.agents/README.md`](.agents/README.md), before changing anything.

## What this is

`expressive-motion-compose`: a standalone Kotlin/Jetpack Compose motion library
(`io.github.bruno0416:motion`, Gradle project `:motion` in `library/`), its demo app
(`:playground`) and macrobenchmarks (`:benchmarks`). Overview: [README.md](README.md); design:
[docs/architecture.md](docs/architecture.md).

## Instruction hierarchy

1. Explicit instructions from the owner in the current session.
2. This file.
3. [`.agents/README.md`](.agents/README.md) (rules).
4. Everything in `docs/`.

A lower level never silently overrides a higher one: report the contradiction and fix the lower
document in the same change.

## Non-negotiable rules

- **Independence.** The library never depends on, names or models a consuming application or
  another private library of the owner. No app ids, ViewModels, repositories, network or storage.
  `scripts/check_independence.sh` enforces it.
- **Public API stability.** Package `io.github.bruno0416.motion`, `explicitApi()` on, KDoc on every
  public symbol. Any change to `library/api/motion.api` is an API change: SemVer bump and CHANGELOG
  entry ([docs/release.md](docs/release.md)).
- **Compose primitives only.** No parallel animation engine, no Material or Navigation dependency
  in the library.
- **Behaviour-based fallbacks.** Never detect manufacturer, model or OS skin; decide from what the
  platform actually reports.
- **Reduced motion everywhere** through `isReducedMotion()`.
- **No fake work.** Never present placeholders, invented benchmark numbers or skipped checks as
  results. Report with PASS / FAIL / BLOCKED / NOT APPLICABLE and the command plus output.
- **Never weaken a gate** (tests, lint, `apiCheck`, lock verification) to get green.
- **Local-first.** `scripts/preflight.sh` before any push; CI is suspended
  ([docs/ci-cd.md](docs/ci-cd.md)); a skipped job is never evidence.
- **Git.** Conventional Commits; short-lived branches into `candidate` through PRs; never push to
  `main` directly, never force-push `main` or `candidate`, never move tags.
- **Versions.** AGP, Kotlin, Compose and Gradle stay aligned with the consuming app (composite
  build). Every action pinned to a full commit SHA.
- **Language.** Code, identifiers, commits and docs in English.
