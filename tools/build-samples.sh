#!/usr/bin/env bash
# Builds the sample apps in samples/ into out/<name>.apk with the ordinary
# Android tools and the real android.jar, so the same files run on a phone.
# Needs: apt install aapt apksigner zipalign libandroid-23-java; R8_JAR.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${R8_JAR:?set R8_JAR to the path of r8.jar}"
jar=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
mkdir -p out
key=out/debug.keystore
[ -f $key ] || keytool -genkeypair -keystore $key -storepass android -keypass android -alias debug \
  -keyalg RSA -keysize 2048 -validity 10000 -dname CN=Debug 2>/dev/null
for app in samples/*/; do
  name=$(basename "$app")
  tmp=$(mktemp -d)
  mkdir -p "$tmp/gen" "$tmp/classes"
  aapt package -f -m -J "$tmp/gen" -M "$app/AndroidManifest.xml" -S "$app/res" -I "$jar" -F "$tmp/app.apk"
  find "$app/src" "$tmp/gen" -name '*.java' > "$tmp/sources"
  # Lambdas: javac needs the factory classes, which android.jar leaves out.
  javac -nowarn -Xlint:-options -encoding UTF-8 --release 8 -cp "$jar" -d "$tmp/classes" @"$tmp/sources"
  find "$tmp/classes" -name '*.class' > "$tmp/list"
  java -cp "$R8_JAR" com.android.tools.r8.D8 --release --min-api 21 --lib "$jar" --output "$tmp" @"$tmp/list"
  (cd "$tmp" && zip -q app.apk classes.dex)
  zipalign -f 4 "$tmp/app.apk" "$tmp/aligned.apk"
  apksigner sign --ks $key --ks-pass pass:android --out "out/$name.apk" "$tmp/aligned.apk"
  rm -rf "$tmp"
done
rm -f out/*.idsig
ls -l out/*.apk
