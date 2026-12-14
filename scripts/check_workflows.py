#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 Bruno0416
# SPDX-License-Identifier: Apache-2.0
"""Static checks of .github/workflows/*.yml (needs PyYAML).

- every file parses as YAML;
- top-level `permissions` is `contents: read`;
- every job is gated by `vars.CI_ENABLED == 'true'` and has `timeout-minutes`;
- every `uses:` of a remote action is pinned to a full 40-character commit SHA.

Exit code 0 when all checks pass, 1 otherwise. actionlint, when installed, is run separately by
scripts/preflight.sh.
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

try:
    import yaml
except ImportError:  # pragma: no cover - environment problem, reported clearly
    print("FAIL PyYAML is not installed (python3 -m pip install pyyaml)")
    sys.exit(1)

ROOT = Path(__file__).resolve().parent.parent
PINNED = re.compile(r"^[\w.-]+/[\w./-]+@[0-9a-f]{40}$")


def main() -> int:
    errors: list[str] = []
    files = sorted((ROOT / ".github" / "workflows").glob("*.yml"))
    if not files:
        errors.append("no workflow files found")
    for path in files:
        name = path.relative_to(ROOT)
        try:
            doc = yaml.safe_load(path.read_text(encoding="utf-8"))
        except yaml.YAMLError as exc:
            errors.append(f"{name}: invalid YAML: {exc}")
            continue
        if doc.get("permissions") != {"contents": "read"}:
            errors.append(f"{name}: top-level permissions must be 'contents: read'")
        for job_id, job in (doc.get("jobs") or {}).items():
            condition = str(job.get("if", ""))
            if "vars.CI_ENABLED == 'true'" not in condition:
                errors.append(f"{name}: job '{job_id}' is not gated by vars.CI_ENABLED == 'true'")
            if "timeout-minutes" not in job:
                errors.append(f"{name}: job '{job_id}' has no timeout-minutes")
            for step in job.get("steps", []):
                uses = step.get("uses")
                if uses and not uses.startswith("./") and not PINNED.match(uses):
                    errors.append(f"{name}: job '{job_id}' uses an unpinned action: {uses}")
    for error in errors:
        print(f"FAIL {error}")
    print(f"{len(files)} workflow files checked, {len(errors)} problems")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
