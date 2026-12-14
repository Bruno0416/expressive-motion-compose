#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 Bruno0416
# SPDX-License-Identifier: Apache-2.0
# Runs every CI check locally, in the same order as .github/workflows/ci.yml, and prints a
# PASS/FAIL line per check. Exit code 0 only when every check passes.
#
#   scripts/preflight.sh            all checks except device-only ones
#   scripts/preflight.sh --device   also runs the instrumented tests (needs a device/emulator)
#
# Requirements: JDK 21, Android SDK (sdk.dir in local.properties or ANDROID_HOME), python3 with
# PyYAML. actionlint is used when installed.
set -uo pipefail
cd "$(dirname "$0")/.."

device=false
[ "${1:-}" = "--device" ] && device=true

results=()
failed=0

run() {
  local name="$1"
  shift
  echo
  echo "==> $name: $*"
  if "$@"; then
    results+=("PASS  $name")
  else
    results+=("FAIL  $name")
    failed=1
  fi
}

skip() {
  results+=("SKIP  $1 ($2)")
}

# Repository checks (fast, no Gradle).
run "workflows (yaml, pins, gating)" python3 scripts/check_workflows.py
if command -v actionlint > /dev/null 2>&1; then
  run "workflows (actionlint)" actionlint
else
  skip "workflows (actionlint)" "actionlint not installed"
fi
run "docs links" python3 scripts/check_docs_links.py
run "independence" bash scripts/check_independence.sh

# Gradle checks, one invocation per CI job so a failure is attributed to its job.
run "dependency locks" ./gradlew resolveAllDependencies
run "unit tests" ./gradlew :motion:testDebugUnitTest
run "lint" ./gradlew :motion:lintDebug :playground:lintDebug
run "api check" ./gradlew :motion:apiCheck
run "build" ./gradlew :motion:assembleRelease :playground:assembleDebug
run "benchmarks and test APKs" ./gradlew :benchmarks:assemble :playground:assembleBenchmark \
  :motion:assembleAndroidTest :playground:assembleAndroidTest

if [ "$device" = true ]; then
  run "instrumented tests" ./gradlew :motion:connectedDebugAndroidTest :playground:connectedDebugAndroidTest
else
  skip "instrumented tests" "needs a device: scripts/preflight.sh --device"
fi

echo
echo "==> Summary ($(git rev-parse --short HEAD 2>/dev/null || echo 'no commit'))"
printf '%s\n' "${results[@]}"
if [ "$failed" -ne 0 ]; then
  echo "PREFLIGHT FAILED"
  exit 1
fi
echo "PREFLIGHT PASSED (a SKIP is not a pass for that check)"
