#!/usr/bin/env bash
# Runs the programs in tests/java on the desktop Java and on opti-dex and
# compares what they print. Needs out/framework.dex and R8_JAR (see
# build-framework.sh) and android.jar. What a test has to print may also be in
# a file NAME.expected, if the desktop Java lacks the classes. Arguments name
# the tests to run; all by default.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${R8_JAR:?set R8_JAR to the path of r8.jar}"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
tmp=$(mktemp -d)
server=
trap 'rm -rf "$tmp"; [ -z "$server" ] || kill "$server"' EXIT
lib=$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")
jar=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
cargo build -q --release -p opti-dex --features preview

# Certificates and the web server for the network tests.
mkdir "$tmp/www"
tests/certs.sh "$tmp/www"
keytool -importcert -noprompt -alias ca -file "$tmp/www/ca.crt" -keystore "$tmp/trust" -storepass changeit 2>/dev/null
python3 tests/server.py "$tmp/www" &
server=$!
for _ in $(seq 50); do [ -f "$tmp/www/ports" ] && break; sleep 0.1; done
PORTS=$(cat "$tmp/www/ports")
export PORTS OPTI_CACERTS=$tmp/www/trusted

check() {
  local t=$1 d=$tmp/$1
  mkdir -p "$d"
  javac -nowarn -encoding UTF-8 --release 8 -Xlint:-options -cp "$jar" -d "$d/classes" "tests/java/$t.java" 2> >(grep -v '^Note' >&2)
  if [ -f "tests/java/$t.expected" ]; then
    cp "tests/java/$t.expected" "$d/expected"
  else
    java -cp "$d/classes" -Dstdout.encoding=UTF-8 \
      -Djavax.net.ssl.trustStore="$tmp/trust" -Djavax.net.ssl.trustStorePassword=changeit "$t" > "$d/expected"
  fi
  java -cp "$R8_JAR" com.android.tools.r8.D8 --release --min-api 24 --lib "$lib" --classpath "$jar" --output "$d" "$d"/classes/*.class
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
