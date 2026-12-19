#!/usr/bin/env python3
"""Copies every "## x.y.z[.w] 更新" section of CHANGELOG.md into app/src/main/assets/changelog.md (关于 → 更新日志)."""
import re, pathlib
root = pathlib.Path(__file__).resolve().parent.parent
lines = (root / "CHANGELOG.md").read_text(encoding="utf-8").splitlines()
out, keep = [], False
for line in lines:
    if line.startswith("## "):
        keep = re.match(r"^## \d+(?:\.\d+)+ ", line) is not None
    if keep:
        out.append(line)
(root / "app/src/main/assets/changelog.md").write_text("\n".join(out).strip() + "\n", encoding="utf-8")
