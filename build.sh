#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
tuxguitar_lib_dir=${TUXGUITAR_LIB_DIR:-/opt/tuxguitar/lib}
if [[ ! -f "$tuxguitar_lib_dir/tuxguitar.jar" ]]; then
    printf 'Set TUXGUITAR_LIB_DIR to the lib directory of TuxGuitar 1.6.6.\n' >&2
    exit 1
fi

mkdir -p build
classes=$(mktemp -d build/classes.XXXXXX)
trap 'rm -rf -- "$classes"' EXIT
mapfile -d '' -t sources < <(find src/main/java -name '*.java' -print0)
javac --release 17 -cp "$tuxguitar_lib_dir/*" -d "$classes" "${sources[@]}"
jar --create --file build/tuxguitar-hide-tabs.jar -C "$classes" . -C src/main/resources .
printf '%s\n' build/tuxguitar-hide-tabs.jar
