#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
tasks=(dist)
output=dist
while (($#)); do
    case "$1" in
        --clean) tasks=(clean dist) ;;
        --out) output="${2:?--out 需要目录}"; shift ;;
        *) printf '用法  %s [--clean] [--out <dir>]\n' "$0" >&2; exit 2 ;;
    esac
    shift
done
./gradlew "${tasks[@]}"
if [[ "$(realpath -m -- "$output")" != "$PWD/dist" ]]; then
    mkdir -p -- "$output"
    cp -- dist/*.jar dist/build-info.json "$output/"
fi
