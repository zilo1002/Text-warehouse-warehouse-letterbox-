#!/usr/bin/env python3
"""Prints the release notes of one version (its "## x.y.z 更新" section of CHANGELOG.md), for GitHub / Gitee releases."""
import pathlib, re, sys
version = sys.argv[1]
root = pathlib.Path(__file__).resolve().parent.parent
lines = (root / "CHANGELOG.md").read_text(encoding="utf-8").splitlines()
out, keep = [], False
for line in lines:
    if line.startswith("## "):
        keep = re.match(r"^## " + re.escape(version) + r" ", line) is not None
        continue
    if keep and line.strip():
        out.append(line.strip())
print(f"仓匣 {version}" + ("\n\n" + "\n".join(out) if out else ""))
