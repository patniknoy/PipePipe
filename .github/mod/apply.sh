#!/usr/bin/env bash
# Applies the portrait zoom change to the original source in ./PipePipeClient.
set -euo pipefail
mod=$(cd "$(dirname "$0")" && pwd)
cd "$mod/../../PipePipeClient"
# The commit the patch was made from, so git can merge it into newer code.
git fetch -q --depth 1 origin "$(cat "$mod/PATCH_BASE")"
git apply --3way "$mod/portrait-zoom.patch" ||
  { echo "::error::The zoom change does not fit this version of PipePipe. It needs to be adapted by hand."; exit 1; }
python3 "$mod/gradle_edits.py" app/build.gradle "$(cat "$mod/UPSTREAM_VERSION")" "$(cat "$mod/FORK_BUILD")"
