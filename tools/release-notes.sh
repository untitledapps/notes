#!/usr/bin/env bash
# Prints the GitHub release notes of a version: the Untitled mark with the version and date,
# this version's lines from CHANGELOG.md, and a link to the changes since the previous tag.
#
#   tools/release-notes.sh 1.0.1 "December 5, 2026"
set -euo pipefail

version="$1"
date="$2"
repo="https://github.com/untitledapps/notes"
raw="https://raw.githubusercontent.com/untitledapps/notes/main"

notes=$(tr -d '\r' < CHANGELOG.md | awk -v head="## $version" '$0 == head { on = 1; next } /^## / { on = 0 } on' \
  | sed -e '/./,$!d' | sed -e ':a' -e '/^\n*$/{$d;N;ba' -e '}')
if [ -z "$notes" ]; then
  echo "CHANGELOG.md has no notes under \"## $version\"." >&2
  exit 1
fi

# The tag before this one, by version order; none for the first release.
previous=$(git tag --list 'v*' --sort=-v:refname | awk -v cur="v$version" 'found { print; exit } $0 == cur { found = 1 }')
if [ -n "$previous" ]; then
  changes="[$previous...v$version]($repo/compare/$previous...v$version)"
else
  changes="[v$version]($repo/commits/v$version)"
fi

cat <<EOF
<picture><source media="(prefers-color-scheme: dark)" srcset="$raw/docs/mark-dark.png" /><img src="$raw/docs/mark-light.png" alt="Untitled" width="28" align="absmiddle" /></picture>&nbsp; v$version · $date

### ✨ What's new

$notes

---

📝 **Full changelog**: $changes
EOF
