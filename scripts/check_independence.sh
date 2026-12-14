#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 Bruno0416
# SPDX-License-Identifier: Apache-2.0
# Fails if the repository references the application it was extracted from, or depends on another
# private library of the owner. The library must stay independent of any consuming app.
set -euo pipefail
cd "$(dirname "$0")/.."

# Terms are split so this script does not match itself.
patterns=(
  "wall""hub"            # the original consuming application
  "fluent""-icons"       # another private library (icons)
  "ProviderRe""gistry"   # app-specific provider plumbing
  "color""os"            # vendor detection must never appear (behaviour-based fallbacks only)
  "one""plus"
)

status=0
for p in "${patterns[@]}"; do
  if matches=$(git grep --untracked -n -i -I -e "$p" -- . ':!*.lockfile' 2>/dev/null); then
    echo "FAIL forbidden reference '$p':"
    echo "$matches"
    status=1
  fi
done

if [ "$status" -eq 0 ]; then
  echo "PASS no references to the original app, other private libraries or vendor detection"
fi
exit "$status"
