#!/usr/bin/env bash
# Creates a fresh user data disk: tools/mkdata.sh <file>
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/media/Download" "$tmp/media/Notes"
cp assets/welcome.txt "$tmp/media/Notes/"
for a in out/*.apk; do [ -f "$a" ] && cp "$a" "$tmp/media/Download/"; done
truncate -s 2G "$1"
mkfs.ext4 -q -d "$tmp" -E root_owner=0:0 -L data "$1"
