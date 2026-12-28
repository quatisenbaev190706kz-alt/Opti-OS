#!/usr/bin/env python3
"""Writes crates/dexvm/src/public.txt: the names of Android's public resource
ids, taken from the R classes of the SDK's android.jar.

Usage: tools/public-ids.py /usr/lib/android-sdk/platforms/android-23/android.jar
"""
import re
import subprocess
import sys

TYPES = "attr id style string dimen color array drawable layout anim integer interpolator".split()
out = []
for t in TYPES:
    j = subprocess.run(["javap", "-constants", "-cp", sys.argv[1], "android.R$" + t], capture_output=True, text=True, check=True)
    ids = sorted((int(v), n) for n, v in re.findall(r"static final int (\w+) = (\d+);", j.stdout))
    base = ids[0][0]
    names = ["-"] * (ids[-1][0] - base + 1)
    for v, n in ids:
        names[v - base] = n
    out.append(f"{t} {base:08x} " + " ".join(names))
with open("crates/dexvm/src/public.txt", "w") as f:
    f.write("\n".join(out) + "\n")
