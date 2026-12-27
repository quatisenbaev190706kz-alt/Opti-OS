#!/bin/sh
# Opti-OS in a window, for Linux and macOS. Needs QEMU:
#   Debian/Ubuntu: sudo apt install qemu-system-arm qemu-system-gui
#   Fedora:        sudo dnf install qemu-system-aarch64
#   macOS:         brew install qemu
# Less memory: MEM=512 ./run.sh
cd "$(dirname "$0")" || exit 1
command -v qemu-system-aarch64 >/dev/null || { echo "Install QEMU first, see the top of run.sh"; exit 1; }
case $(uname) in
  Darwin) view=cocoa ;;
  *) view=gtk,zoom-to-fit=on ;;
esac
exec qemu-system-aarch64 \
  -name Opti-OS -M virt,gic-version=3 -cpu cortex-a72 -smp 4 -m "${MEM:-1024}" -accel tcg,thread=multi \
  -kernel Image -initrd initramfs.cpio.lz4 -append "console=ttyAMA0 panic=5 loglevel=7" \
  -device virtio-gpu-pci,xres=720,yres=1600 -device virtio-tablet-pci -device virtio-keyboard-pci \
  -drive file=data.qcow2,format=qcow2,if=none,id=data -device virtio-blk-pci,drive=data \
  -device virtio-rng-pci -rtc base=localtime -netdev user,id=net -device virtio-net-pci,netdev=net,romfile= \
  -display "$view" -serial file:log.txt -monitor none "$@"
