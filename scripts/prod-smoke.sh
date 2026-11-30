#!/usr/bin/env bash
# 仅从独立游戏目录的 mods/ 加载两个发行 jar。
set -euo pipefail
exec "$(dirname "$0")/smoke.sh" --packaged "$@"
