#!/usr/bin/env bash
# Builds the Opti-OS kernel (arm64) from a Linux source tree.
# Usage: tools/build-kernel.sh <linux-source-dir>   ->  out/Image
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
src=${1:?usage: build-kernel.sh <linux-source-dir>}
obj=${KBUILD_OUTPUT_DIR:-$root/out/kernel}
mkdir -p "$obj" "$root/out"
# Ubuntu's 6.8 passes a const folio to folio_size(); gcc only warns, clang stops.
mk=(make -s -C "$src" O="$obj" ARCH=arm64 LLVM=1
    KCFLAGS=-Wno-incompatible-pointer-types-discards-qualifiers)
"${mk[@]}" allnoconfig KCONFIG_ALLCONFIG="$root/kernel/opti.config"

# Kconfig silently drops options whose dependencies are missing: report them.
missing=0
while IFS= read -r line; do
  case $line in CONFIG_*=*) grep -qxF "$line" "$obj/.config" || { echo "not applied: $line"; missing=1; } ;; esac
done < "$root/kernel/opti.config"
[ "$missing" = 0 ] || { echo "fix kernel/opti.config" >&2; exit 1; }

"${mk[@]}" -j"$(nproc)" Image
cp "$obj/arch/arm64/boot/Image" "$root/out/Image"
ls -l "$root/out/Image"
