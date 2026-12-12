# Re-enabling CI

GitHub Actions is suspended for this repository: every job is gated by `vars.CI_ENABLED == 'true'`.
Follow these steps in order. Do not skip one because an earlier run "looked green": a skipped job is
never evidence.

1. **Verify the Actions quota.** In the account's *Settings > Billing and plans*, check the remaining
   Actions minutes and storage for the month. A full CI run uses about seven Linux jobs of 5 to 15
   minutes each; the manual instrumented job adds up to 60 minutes. Do not enable CI if the quota
   cannot cover the expected runs.
2. **Update dependencies deliberately.** Check AGP, Kotlin, Compose, Gradle and the pinned action
   SHAs against their latest releases. Keep AGP/Kotlin aligned with the consuming app (composite
   build). For each change: update `gradle/libs.versions.toml` (or the wrapper), run
   `./gradlew resolveAllDependencies --write-locks`, review and commit the lockfiles; for actions,
   resolve the release tag to its full commit SHA and update every `uses:` line.
3. **Run the local preflight** on the commit you will push:
   `scripts/preflight.sh --device` must end with `PREFLIGHT PASSED` and no `FAIL`. Keep the summary.
4. **Confirm secrets.** The workflows need no repository secrets: `ci.yml` only reads, and
   `release.yml` uses the built-in `GITHUB_TOKEN` (job-scoped `contents: write`) for the draft
   release. Confirm no secret was added that a workflow does not use, and that
   *Settings > Actions > General > Workflow permissions* is *Read repository contents*.
5. **Set the variable.** *Settings > Secrets and variables > Actions > Variables*: create
   `CI_ENABLED` with the value `true`.
6. **Enable Actions.** *Settings > Actions > General*: allow actions (preferably "Allow
   owner-created and select non-owner actions", listing `actions/*`, `gradle/actions/*` and
   `reactivecircus/android-emulator-runner`).
7. **One controlled run.** Start **CI** manually (*Actions > CI > Run workflow*) on `candidate`,
   first with `instrumented = false`, then once with `instrumented = true`. Do not push to trigger
   it.
8. **Review the run.** Every job must have *run* (not skipped) and passed; open the lint and test
   artifacts; compare durations with the quota. Fix any failure locally first, then re-run.
9. **Required checks.** In the branch protection (or ruleset) of `candidate` and `main`, require
   `Build (release AAR, playground)`, `Unit tests`, `Android lint`, `Public ABI check`,
   `Dependency lock verification`, `Docs and repository checks` and
   `Benchmarks and playground assembly`. The instrumented job stays manual.
10. **Then releases.** Only after a clean CI run on `main`, use the **Release** workflow as described
    in [release.md](release.md) (draft release only).

To suspend CI again, set `CI_ENABLED` to `false` (or delete it); the workflows stay in place and
every job is skipped.
