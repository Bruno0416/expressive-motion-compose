# Contributing

This is a private project. Contributions are by the owner or by invitation; the licence is not
chosen yet ([LICENSES/README.md](LICENSES/README.md)), so do not reuse the code elsewhere.

## Setup

- JDK 21, Android SDK with platform 37 and build tools; `sdk.dir` in `local.properties` (untracked)
  or `ANDROID_HOME`.
- Python 3 with PyYAML for the repository checks; [actionlint](https://github.com/rhysd/actionlint)
  optional.
- `./gradlew :playground:installDebug` installs the demo app.

## Workflow

1. Branch from `candidate`: `feature/<topic>`, `fix/<topic>`, `docs/<topic>`, `chore/<topic>`.
2. Make the change with tests ([docs/testing.md](docs/testing.md)) and docs updated in the same
   change. Public API changes: `./gradlew :motion:apiDump`, review, CHANGELOG entry.
3. Run `scripts/preflight.sh` (and `--device` when touching composables, heroes, predictive back or
   the playground). Every line must be `PASS`.
4. Commit with [Conventional Commits](https://www.conventionalcommits.org/)
   (`feat(hero): ...`, `fix(shimmer): ...`, `docs: ...`, `chore(deps): ...`, `test: ...`).
5. Open a draft PR into `candidate` with the preflight summary; mark it ready once it is complete.

Branching, promotion and the CI policy: [docs/ci-cd.md](docs/ci-cd.md).

## Code style

Kotlin official style (`kotlin.code.style=official`), explicit API mode, KDoc on every public
symbol, rules in [.agents/README.md](.agents/README.md).
