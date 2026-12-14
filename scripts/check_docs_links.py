#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 Bruno0416
# SPDX-License-Identifier: Apache-2.0
"""Checks that every relative link in the repository's Markdown files resolves.

A link to a file must point to an existing file or directory; a link with an anchor
(`file.md#section` or `#section`) must match a heading of the target Markdown file, using
GitHub's anchor rules (lower case, punctuation removed, spaces to hyphens). External links
(http, https, mailto) are not fetched: this check is offline and deterministic.

Exit code 0 when every link resolves, 1 otherwise.
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SKIP_DIRS = {".git", ".gradle", "build", ".kotlin", ".idea", "node_modules"}
LINK = re.compile(r"(?<!!)\[[^\]]*\]\(([^)\s]+)(?:\s+\"[^\"]*\")?\)")
FENCE = re.compile(r"^\s*(```|~~~)")
HEADING = re.compile(r"^\s{0,3}#{1,6}\s+(.*?)\s*#*\s*$")


def markdown_files() -> list[Path]:
    files = []
    for path in ROOT.rglob("*.md"):
        if any(part in SKIP_DIRS for part in path.relative_to(ROOT).parts):
            continue
        files.append(path)
    return sorted(files)


def strip_code(text: str) -> list[str]:
    """Lines outside fenced code blocks, with inline code spans removed."""
    lines, fenced = [], False
    for line in text.splitlines():
        if FENCE.match(line):
            fenced = not fenced
            continue
        if not fenced:
            lines.append(re.sub(r"`[^`]*`", "", line))
    return lines


def anchors(path: Path) -> set[str]:
    found: set[str] = set()
    counts: dict[str, int] = {}
    for line in strip_code(path.read_text(encoding="utf-8")):
        match = HEADING.match(line)
        if not match:
            continue
        title = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", match.group(1))
        slug = re.sub(r"[^\w\- ]", "", title.lower()).replace(" ", "-")
        n = counts.get(slug, 0)
        counts[slug] = n + 1
        found.add(slug if n == 0 else f"{slug}-{n}")
    return found


def main() -> int:
    errors = []
    checked = 0
    for md in markdown_files():
        text = md.read_text(encoding="utf-8")
        # Inline code is stripped, so `[x](y)` inside backticks is not treated as a link.
        for line in strip_code(text):
            for target in LINK.findall(line):
                if re.match(r"^[a-z][a-z0-9+.-]*:", target, re.IGNORECASE):
                    continue  # external (http, https, mailto...)
                checked += 1
                file_part, _, anchor = target.partition("#")
                dest = md if not file_part else (md.parent / file_part).resolve()
                rel = md.relative_to(ROOT)
                if not dest.exists():
                    errors.append(f"{rel}: missing target {target}")
                    continue
                if anchor and dest.is_file() and dest.suffix == ".md" and anchor not in anchors(dest):
                    errors.append(f"{rel}: missing anchor #{anchor} in {dest.relative_to(ROOT)}")
    for error in errors:
        print(f"FAIL {error}")
    print(f"{checked} relative links checked in {len(markdown_files())} Markdown files, {len(errors)} broken")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
