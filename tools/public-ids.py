#!/usr/bin/env python3
"""Writes crates/dexvm/src/public.txt, the names of Android's public resource
ids, and framework/android/R.java, taken from the R classes of the SDK's
android.jar.

Usage: tools/public-ids.py /usr/lib/android-sdk/platforms/android-23/android.jar
"""
import re
import subprocess
import sys

TYPES = "attr id style string dimen color array drawable layout anim integer interpolator".split()
out = []
java = ["package android;", "", "/** The public ids of the system's resources; written by tools/public-ids.py. */", "public final class R {"]
for t in TYPES:
    j = subprocess.run(["javap", "-constants", "-cp", sys.argv[1], "android.R$" + t], capture_output=True, text=True, check=True)
    ids = sorted((int(v), n) for n, v in re.findall(r"static final int (\w+) = (\d+);", j.stdout))
    base = ids[0][0]
    names = ["-"] * (ids[-1][0] - base + 1)
    for v, n in ids:
        names[v - base] = n
    out.append(f"{t} {base:08x} " + " ".join(names))
    java.append(f"    public static final class {t} {{")
    for i in range(0, len(ids), 6):
        java.append("        public static final int " + ", ".join(f"{n} = 0x{v:08x}" for v, n in ids[i:i + 6]) + ";")
    java += ["    }", ""]
with open("crates/dexvm/src/public.txt", "w") as f:
    f.write("\n".join(out) + "\n")
java[-1] = "}"
with open("framework/android/R.java", "w") as f:
    f.write("\n".join(java) + "\n")
