#!/usr/bin/env bash
# Publishes the APKs in ./apks as a GitHub release, with notes from CHANGELOG.md.
set -euo pipefail

shopt -s nullglob
apks=(apks/*_arm64-v8a-*.apk)
[ "${#apks[@]}" -eq 1 ] || { echo "::error::Expected one arm64-v8a APK"; exit 1; }

version=$(basename "${apks[0]}" | sed -nE 's/^PipePipe-PortraitZoom_([0-9]+\.[0-9]+\.[0-9]+-zoom\.[0-9]+)_.*/\1/p')
[ -n "$version" ] || { echo "::error::No version found in ${apks[0]}"; exit 1; }
tag="v$version"

if gh release view "$tag" >/dev/null 2>&1; then
  echo "::notice::$tag is already released. Raise .github/mod/FORK_BUILD to publish a new one."
  exit 0
fi

awk -v heading="## $version" '
  $0 == heading { found = 1; next }
  found && /^## / { exit }
  found { print }
' CHANGELOG.md > changes.md
grep -q '[^[:space:]]' changes.md || { echo "::error::CHANGELOG.md has no section \"## $version\""; exit 1; }

cat > notes.md <<'EOF'
> [!WARNING]
> **Disclaimer: this mod was made with AI (Claude).** It is not guaranteed to work, may contain bugs, and may stop working at any time. Use it at your own risk and back up your data first.

## Changelog
EOF
cat changes.md >> notes.md

commit=$(git rev-parse HEAD)
client=$(git rev-parse HEAD:PipePipeClient)
extractor=$(git rev-parse HEAD:PipePipeExtractor)
cat >> notes.md <<EOF

### Which file?

- \`arm64-v8a\`: most modern phones
- \`armeabi-v7a\`: older phones
- \`x86_64\` and \`x86\`: emulators and some Chromebooks

### Source code and license

This is an unofficial, modified version of [PipePipe](https://github.com/InfinityLoop1308/PipePipe), licensed under GNU GPL v3, with no warranty. These are debug builds. Source code for this build:

- [This fork: build files and the zoom change](https://github.com/$GH_REPO/tree/$commit/.github/mod)
- [Original PipePipeClient](https://github.com/InfinityLoop1308/PipePipeClient/tree/$client), which the zoom change is applied to
- [Original PipePipeExtractor](https://github.com/InfinityLoop1308/PipePipeExtractor/tree/$extractor), unmodified
EOF

gh release create "$tag" apks/*.apk --target "$commit" \
  --title "PipePipe Portrait Zoom $version" --notes-file notes.md --latest
