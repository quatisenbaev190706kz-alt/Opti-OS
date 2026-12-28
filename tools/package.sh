#!/usr/bin/env bash
# Packs the built system for running at home: out/opti-os-qemu.zip.
# The disk inside is always a fresh one; out/data.img is not touched.
set -euo pipefail
cd "$(dirname "$0")/.."
name=opti-os-qemu
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
dir=$tmp/$name
mkdir "$dir"
cp out/Image out/initramfs.cpio.lz4 tools/dist/run.sh "$dir/"
# cmd.exe finds labels reliably only with DOS line ends.
for f in run.bat README.txt; do sed 's/$/\r/' "tools/dist/$f" > "$dir/$f"; done
CACERTS= tools/mkdata.sh "$tmp/data.img"
qemu-img convert -c -O qcow2 "$tmp/data.img" "$dir/data.qcow2"
rm -f out/$name.zip
(cd "$tmp" && zip -q -9 -r "$OLDPWD/out/$name.zip" $name)
ls -l out/$name.zip
