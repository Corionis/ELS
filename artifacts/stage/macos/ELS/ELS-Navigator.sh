#!/bin/bash
# Do not change or delete this script.
# It is used by processes in ELS.
# It is replaced during updates.

pushd $(dirname -- "$0") >/dev/null
base="$PWD"
popd >/dev/null

"$base/rt/Contents/Home/bin/java" -Xdock:icon="$base/bin/els-logo-98px.icns" -jar "$base/bin/ELS.jar" "$@"

