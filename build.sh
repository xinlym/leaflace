#!/usr/bin/env bash
# Offline development build. The final line names the isolated output directory.
set -euo pipefail
umask 077
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to the local Android SDK}"
work=$(mktemp -d "${TMPDIR:-/tmp}/leaflace.XXXXXXXX")
export TMPDIR="$work" GOCACHE="$work/go-cache" GOPATH="$work/go" GOENV=off
export GOTOOLCHAIN=local GOPROXY=off GOSUMDB=off CGO_ENABLED=0
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -XX:-UsePerfData -Djava.io.tmpdir='$work' -Duser.home='$work'"
mkdir -p "$work"/{classes,tests,android,gen,dex,screenshots}
platform="$ANDROID_HOME/platforms/android-36/android.jar"
bt="$ANDROID_HOME/build-tools/36.0.0"
compile() { javac -encoding UTF-8 -Xlint:-options "$@"; }
compile --release 8 -d "$work/classes" shared/leaflace/*.java desktop/leaflace/*.java
compile --release 8 -cp "$work/classes" -d "$work/tests" tests/leaflace/*.java
for suite in CoreTest WordsTest FixturesTest SwingTest RestartTest; do
    java -Djava.awt.headless=true -ea -cp "$work/classes:$work/tests" "leaflace.$suite"
    echo "$suite passed"
done
jar cfe "$work/LeafLace.jar" leaflace.LeafLace -C "$work/classes" .
if [[ ${RUN_ROBOT:-0} == 1 ]]; then ./test-xvfb.sh "$work"; fi

"$bt/aapt2" compile --dir android/res -o "$work/resources.zip"
"$bt/aapt2" link -I "$platform" --manifest android/AndroidManifest.xml \
    --java "$work/gen" -o "$work/package.apk" "$work/resources.zip"
compile -source 8 -target 8 -bootclasspath "$platform" -cp "$bt/core-lambda-stubs.jar" \
    -d "$work/android" shared/leaflace/*.java android/src/leaflace/*.java "$work/gen/com/xinlym/leaflace/R.java"
compile --release 8 -cp "$platform:$work/android" -d "$work/tests" tests/android/AndroidCheck.java
java -ea -cp "$platform:$work/android:$work/tests" leaflace.AndroidCheck
echo 'AndroidCheck passed'
jar cf "$work/android.jar" -C "$work/android" .
"$bt/d8" --release --min-api 26 --lib "$platform" --output "$work/dex" "$work/android.jar"
jar uf "$work/package.apk" -C "$work/dex" classes.dex
apk="$work/LeafLace-unsigned.apk"
"$bt/zipalign" 4 "$work/package.apk" "$apk"
"$bt/zipalign" -c 4 "$apk"
"$bt/aapt2" dump badging "$apk" > "$work/badging.txt"
grep -E "package: name='com.xinlym.leaflace'.*versionCode='1'.*versionName='1.0.0'" "$work/badging.txt"
grep -E "(minS|s)dkVersion:'26'" "$work/badging.txt"
grep "targetSdkVersion:'35'" "$work/badging.txt"
if grep -q 'uses-permission' "$work/badging.txt"; then echo 'Unexpected Android permission' >&2; exit 1; fi

go test launcher/*.go
GOOS=windows GOARCH=amd64 go build -trimpath -ldflags='-s -w -H=windowsgui' -o "$work/LeafLace.exe" launcher/main.go
for arch in amd64 arm64; do
    GOOS=darwin GOARCH="$arch" go build -trimpath -ldflags='-s -w' -o "$work/LeafLace-$arch" launcher/main.go
done
printf '%s\n' "$work"
