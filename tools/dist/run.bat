@echo off
rem Opti-OS in a window, for Windows. Needs QEMU for Windows:
rem   winget install SoftwareFreedomConservancy.QEMU
cd /d "%~dp0"
set "QEMU=qemu-system-aarch64.exe"
where %QEMU% >nul 2>nul
if not errorlevel 1 goto found
set "QEMU=%ProgramFiles%\qemu\qemu-system-aarch64.exe"
if exist "%QEMU%" goto found
echo QEMU was not found. Install it with:
echo   winget install SoftwareFreedomConservancy.QEMU
echo or from https://qemu.weilnetz.de/w64/
pause
exit /b 1
:found
if "%MEM%"=="" set MEM=1024
"%QEMU%" -name Opti-OS -M virt,gic-version=3 -cpu cortex-a72 -smp 4 -m %MEM% -accel tcg,thread=multi ^
  -kernel Image -initrd initramfs.cpio.lz4 -append "console=ttyAMA0 panic=5 loglevel=7" ^
  -device virtio-gpu-pci,xres=720,yres=1600 -device virtio-tablet-pci -device virtio-keyboard-pci ^
  -drive file=data.qcow2,format=qcow2,if=none,id=data -device virtio-blk-pci,drive=data ^
  -device virtio-rng-pci -rtc base=localtime -netdev user,id=net -device virtio-net-pci,netdev=net,romfile= ^
  -display gtk,zoom-to-fit=on -serial file:log.txt -monitor none %*
if errorlevel 1 pause
