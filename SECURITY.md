# Security

## Scope

The library is a client-side animation layer: no network access, no storage, no permissions, no
handling of credentials or personal data. Its attack surface is its dependencies and the build and
CI supply chain.

## Reporting a vulnerability

Report privately to the repository owner (a GitHub security advisory on this repository, or a
direct message). Do not open a public issue. Include the affected version or commit, the impact and
a reproduction if possible. Reports are acknowledged as soon as practical; fixes ship as a patch
release ([docs/release.md](docs/release.md)).

## Supply chain measures

- Dependencies pinned in `gradle/libs.versions.toml` and locked per module (`gradle.lockfile`,
  verified by `./gradlew resolveAllDependencies` in CI).
- Gradle wrapper validated in CI (`gradle/actions/wrapper-validation`).
- Every GitHub Action pinned to a full commit SHA; workflows default to `permissions: contents: read`;
  only the draft-release job gets `contents: write`.
- No secrets in the repository; `local.properties`, keystores and `.env` files are ignored.
- Releases are drafts reviewed by hand, with SHA-256 checksums; nothing is published automatically.
