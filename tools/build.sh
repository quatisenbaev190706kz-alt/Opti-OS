#!/usr/bin/env bash
# Builds userspace and packs out/initramfs.cpio.lz4 and out/data.img.
# The kernel is built separately by tools/build-kernel.sh.
set -euo pipefail
cd "$(dirname "$0")/.."
target=aarch64-unknown-linux-musl
cargo build --release --target $target
bin=target/$target/release
mkdir -p out

items=(init=$bin/opti-init:755)
for b in opti-shell opti-apps opti-dex; do items+=("system/bin/$b=$bin/$b:755"); done
for f in assets/fonts/*.ttf; do items+=("system/fonts/$(basename "$f")=$f"); done
if [ -f out/framework.dex ]; then items+=(system/framework/core.dex=out/framework.dex); fi
python3 tools/mkinitramfs.py out/initramfs.cpio "${items[@]}"
lz4 -l -9 -f -q out/initramfs.cpio out/initramfs.cpio.lz4
rm out/initramfs.cpio

# User data: created once, then kept between runs.
if [ ! -f out/data.img ] || [ "${1:-}" = --wipe ]; then
  rm -rf out/data out/data.img
  mkdir -p out/data/media/Download out/data/media/Notes
  cp assets/welcome.txt "out/data/media/Notes/welcome.txt"
  for a in out/*.apk; do [ -f "$a" ] && cp "$a" out/data/media/Download/; done
  truncate -s 2G out/data.img
  mkfs.ext4 -q -d out/data -E root_owner=0:0 -L data out/data.img
fi
ls -l out/initramfs.cpio.lz4 $bin/opti-{init,shell,apps,dex}
