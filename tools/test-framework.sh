#!/usr/bin/env bash
# Runs the programs in tests/java on the desktop Java and on opti-dex and
# compares what they print. Needs out/framework.dex and R8_JAR (see
# build-framework.sh). Arguments name the tests to run; all by default.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${R8_JAR:?set R8_JAR to the path of r8.jar}"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
lib=$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")
cargo build -q --release -p opti-dex --features preview

check() {
  local t=$1 d=$tmp/$1
  mkdir -p "$d"
  javac -nowarn -encoding UTF-8 --release 8 -Xlint:-options -d "$d/classes" "tests/java/$t.java" 2> >(grep -v '^Note' >&2)
  java -cp "$d/classes" -Dstdout.encoding=UTF-8 "$t" > "$d/expected"
  java -cp "$R8_JAR" com.android.tools.r8.D8 --release --min-api 24 --lib "$lib" --output "$d" "$d"/classes/*.class
  timeout 60 target/release/opti-dex exec out/framework.dex "$d/classes.dex" "$t" > "$d/got" 2> "$d/log" || cat "$d/log"
  if diff "$d/expected" "$d/got" > "$d/diff"; then
    echo "$t: same output, $(wc -l < "$d/expected") lines, $(tail -1 "$d/log")"
  else
    echo "$t: different"
    cut -c1-400 "$d/diff" | head -"${LINES_SHOWN:-40}"
    return 1
  fi
}

tests=("$@")
[ $# -gt 0 ] || for f in tests/java/*.java; do tests+=("$(basename "$f" .java)"); done
pids=()
for t in "${tests[@]}"; do check "$t" & pids+=($!); done
bad=0
for p in "${pids[@]}"; do wait "$p" || bad=1; done
exit $bad
