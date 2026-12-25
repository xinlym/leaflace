#!/usr/bin/env bash
# Run in a private Xvfb display, e.g. xvfb-run -a ./test-xvfb.sh "$build"
set -euo pipefail
umask 077
: "${DISPLAY:?Run this test in a private Xvfb session}"
work=$(cd "${1:?Pass the output directory printed by build.sh}" && pwd)
profile=$(mktemp -d "$work/robot.XXXXXXXX")
export HOME="$profile" TMPDIR="$profile"
exec java -ea -XX:-UsePerfData -Djava.awt.headless=false -Dawt.useSystemAAFontSettings=on \
    -Djava.io.tmpdir="$profile" -Duser.home="$profile" -Djava.util.prefs.userRoot="$profile" \
    -cp "$work/classes:$work/tests" leaflace.RobotTest "$work/screenshots"
