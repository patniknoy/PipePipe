#!/usr/bin/env bash
# If the original PipePipe has a newer stable release, points this repository at its source code.
# Writes updated=true or updated=false to $GITHUB_OUTPUT.
set -euo pipefail
upstream=https://github.com/InfinityLoop1308/PipePipe
mod=.github/mod
current=$(cat $mod/UPSTREAM_VERSION)
latest=$(git ls-remote --tags --refs "$upstream" | sed -nE 's#.*refs/tags/v([0-9]+\.[0-9]+\.[0-9]+)$#\1#p' | sort -V | tail -1)
[ -n "$latest" ] || { echo "::error::Could not read the original's releases"; exit 1; }

if [ "$latest" = "$current" ] || [ "$(printf '%s\n' "$latest" "$current" | sort -V | tail -1)" = "$current" ]; then
  echo "No new release: the original is at $latest, this fork at $current"
  echo "updated=false" >> "$GITHUB_OUTPUT"
  exit 0
fi

echo "New original release: $latest (this fork is at $current)"
git fetch -q --depth 1 "$upstream" "refs/tags/v$latest"
for sub in PipePipeClient PipePipeExtractor; do
  git update-index --cacheinfo "160000,$(git rev-parse "FETCH_HEAD:$sub"),$sub"
done
echo "$latest" > $mod/UPSTREAM_VERSION
echo 1 > $mod/FORK_BUILD

python3 - "$latest" <<'PY'
import re, sys
v = sys.argv[1]
section = f"""## {v}-zoom.1

Automatic build: the original PipePipe {v} with the same portrait zoom change. It compiled, but nobody has tested it on a phone.

- **Updated:** everything new in the original PipePipe {v}. See the [original release notes](https://github.com/InfinityLoop1308/PipePipe/releases/tag/v{v}).
- **Kept:** pinch to zoom in the normal portrait view, and the separate app name and ID.

"""
text = open("CHANGELOG.md", encoding="utf-8").read()
i = text.index("\n## ") + 1
open("CHANGELOG.md", "w", encoding="utf-8").write(text[:i] + section + text[i:])
text = open("README.md", encoding="utf-8").read()
new, n = re.subn(r"\*\*Version: .*", f"**Version: {v}-zoom.1** (based on original PipePipe **{v}**, build **1** of this fork)", text)
assert n == 1, "README version line not found"
open("README.md", "w", encoding="utf-8").write(new)
PY
git add -u
echo "updated=true" >> "$GITHUB_OUTPUT"
