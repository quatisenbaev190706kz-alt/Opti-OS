#!/usr/bin/env bash
# Starts Opti-OS in QEMU as a 720x1600 phone. Extra arguments go to QEMU.
#   MEM=512 CPUS=2 tools/run.sh
set -euo pipefail
cd "$(dirname "$0")/.."
exec qemu-system-aarch64 \
  -M virt,gic-version=3 -cpu cortex-a72 -smp "${CPUS:-4}" -m "${MEM:-1024}" -accel tcg,thread=multi \
  -kernel out/Image -initrd out/initramfs.cpio.lz4 \
  -append "console=ttyAMA0 panic=5 ${APPEND:-quiet}" \
  -device virtio-gpu-pci,xres=720,yres=1600 -device virtio-tablet-pci -device virtio-keyboard-pci \
  -drive file=out/data.img,format=raw,if=none,id=data -device virtio-blk-pci,drive=data \
  -device virtio-rng-pci -rtc base=localtime -netdev user,id=net -device virtio-net-pci,netdev=net,romfile= "$@"
