#!/bin/sh
# Stage the runtime and JAR in Contents/Resources before linking and signing.
set -eu
cd "${1:?Pass the path to LeafLace.app}/Contents/MacOS"
test -x ../Resources/runtime/Contents/Home/bin/java
test -f ../Resources/LeafLace.jar
for target in runtime LeafLace.jar; do
    if [ -e "$target" ] || [ -L "$target" ]; then
        echo "Already present in Contents/MacOS: $target" >&2
        exit 1
    fi
done
ln -s ../Resources/LeafLace.jar LeafLace.jar
ln -s ../Resources/runtime runtime
