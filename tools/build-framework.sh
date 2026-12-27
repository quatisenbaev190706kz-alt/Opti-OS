#!/usr/bin/env bash
# Compiles framework/ (Java) to out/framework.dex.
# D8 is taken from $R8_JAR; it is a part of the Android build tools and also
# published as com.android.tools:r8 at https://maven.google.com.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${R8_JAR:?set R8_JAR to the path of r8.jar}"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p out "$tmp/classes" "$tmp/dex"
unset JAVA_TOOL_OPTIONS
find framework -name '*.java' > "$tmp/sources"
# The framework is its own core library: nothing of the host's Java is visible.
javac -nowarn -Xlint:-options -encoding UTF-8 -source 8 -target 8 -g:lines,source \
  -bootclasspath "$tmp/classes" -d "$tmp/classes" @"$tmp/sources"
(cd "$tmp/classes" && find . -name '*.class') | sed "s|^\.|$tmp/classes|" > "$tmp/list"
java -cp "$R8_JAR" com.android.tools.r8.D8 --release --min-api 24 --output "$tmp/dex" @"$tmp/list"
mv "$tmp/dex/classes.dex" out/framework.dex
ls -l out/framework.dex
