#!/usr/bin/env bash
# Creates a fresh user data disk: tools/mkdata.sh <file>
# CACERTS=<file.pem> adds authorities that apps trust besides the public ones,
# for networks where a company or an antivirus looks into HTTPS.
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/media/Download" "$tmp/media/Notes"
cp assets/welcome.txt "$tmp/media/Notes/"
for a in out/*.apk; do [ -f "$a" ] && cp "$a" "$tmp/media/Download/"; done
if [ -n "${CACERTS:-}" ]; then
  mkdir -p "$tmp/misc/cacerts"
  cp "$CACERTS" "$tmp/misc/cacerts/"
  chmod 644 "$tmp/misc/cacerts/"*
fi
truncate -s 2G "$1"
mkfs.ext4 -q -d "$tmp" -E root_owner=0:0 -L data "$1"
