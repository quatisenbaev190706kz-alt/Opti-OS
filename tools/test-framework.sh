#!/usr/bin/env bash
# Runs tests/java/Core.java on the desktop Java and on opti-dex and compares
# what they print. Needs out/framework.dex and R8_JAR (see build-framework.sh).
set -euo pipefail
cd "$(dirname "$0")/.."
: "${R8_JAR:?set R8_JAR to the path of r8.jar}"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
javac -nowarn -encoding UTF-8 --release 8 -Xlint:-options -d "$tmp/classes" tests/java/Core.java 2> >(grep -v '^Note' >&2)
java -cp "$tmp/classes" -Dstdout.encoding=UTF-8 Core > "$tmp/expected"
java -cp "$R8_JAR" com.android.tools.r8.D8 --release --min-api 24 --lib "$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")" --output "$tmp" "$tmp"/classes/*.class
cargo build -q --release -p opti-dex --features preview
time target/release/opti-dex exec out/framework.dex "$tmp/classes.dex" Core > "$tmp/got" || true
if diff "$tmp/expected" "$tmp/got" > "$tmp/diff"; then
  echo "same output, $(wc -l < "$tmp/expected") lines"
else
  cut -c1-400 "$tmp/diff" | head -${LINES_SHOWN:-40}
  exit 1
fi
