#!/usr/bin/env python3
"""Packs the system image: mkinitramfs.py <out.cpio> <path-in-image=file[:mode]>...

Writes the cpio itself so that no root rights are needed for device nodes and
the result does not depend on who builds it or when."""
import stat
import sys

out, *items = sys.argv[1:]
blob = bytearray()
ino = 0


def add(name, mode, data=b"", dev=(0, 0)):
    global ino
    ino += 1
    n = name.encode() + b"\0"
    f = [ino, mode, 0, 0, 2 if stat.S_ISDIR(mode) else 1, 0, len(data), 0, 0, *dev, len(n), 0]
    blob.extend(b"070701" + b"".join(b"%08x" % v for v in f) + n)
    blob.extend(b"\0" * (-len(blob) % 4))
    blob.extend(data)
    blob.extend(b"\0" * (-len(blob) % 4))


dirs = {"dev"}
files = []
for it in items:
    dst, src = it.split("=", 1)
    src, _, mode = src.partition(":")
    files.append((dst, src, int(mode or "644", 8)))
    parts = dst.split("/")[:-1]
    dirs |= {"/".join(parts[: i + 1]) for i in range(len(parts))}
for d in sorted(dirs):
    add(d, stat.S_IFDIR | 0o755)
add("dev/console", stat.S_IFCHR | 0o600, dev=(5, 1))
add("dev/null", stat.S_IFCHR | 0o666, dev=(1, 3))
for dst, src, mode in files:
    with open(src, "rb") as f:
        add(dst, stat.S_IFREG | mode, f.read())
ino = -1
add("TRAILER!!!", 0)
with open(out, "wb") as f:
    f.write(blob)
