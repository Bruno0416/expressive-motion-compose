# Release

The library is versioned with [SemVer 2.0.0](https://semver.org/). The version lives in one place:
`VERSION_NAME` in `gradle.properties` (coordinates `io.github.bruno0416:motion:<VERSION_NAME>`).
While the version is `0.x`, a minor bump may break the API; every break is visible in the
`library/api/motion.api` diff and listed in [CHANGELOG.md](../CHANGELOG.md).

There is **no publication to Maven Central or any other repository**. A release is a reviewed
GitHub release with the AAR, its ABI dump, checksums and metadata attached; consumers use a
composite build of a git checkout pinned to a commit or tag (a clone or a submodule), as shown in
the [README](../README.md#integration).

## Choosing the version

| Change | Bump (1.x and later) | Bump while 0.x |
|---|---|---|
| Removed or changed public declaration (`apiCheck` diff removes or changes lines) | major | minor |
| New public declaration only (diff only adds lines) | minor | minor or patch |
| Behaviour fix, docs, internal refactor (no diff in the dump) | patch | patch |

## Steps

1. On a `chore/release-<version>` branch from `candidate`: set `VERSION_NAME`, move the
   `Unreleased` CHANGELOG entries under the new version with the date, open a PR to `candidate`.
2. Run `scripts/preflight.sh --device` on the exact commit; attach the summary to the PR.
3. Promote `candidate` to `main` ([ci-cd.md](ci-cd.md#branching-model)).
4. While CI is suspended: build locally on the `main` commit with
   `./gradlew :motion:assembleRelease` and compute `sha256sum` of
   `library/build/outputs/aar/motion-release.aar`; no GitHub release is created.
5. Once CI is enabled ([reenable-ci.md](reenable-ci.md)): run the **Release** workflow on `main`
   with `version = <VERSION_NAME>`. It validates the input as SemVer and against
   `gradle.properties`, re-runs locks, unit tests, lint and the ABI check, builds the release AAR and
   uploads `motion-<version>.aar`, `motion-<version>.api`, `version.properties` and `SHA256SUMS` as a
   workflow artifact. With `draft-release = true` it also creates a **draft** GitHub release
   `v<version>` targeting the built commit.
6. Review the draft (notes from the CHANGELOG, checksums), then publish it by hand. Publishing
   creates the tag; tags are never moved or deleted afterwards.

## Recovery

- Wrong artifacts in a draft: delete the draft (no tag exists yet) and re-run the workflow.
- A published release is never rewritten: fix forward with a new patch version.
