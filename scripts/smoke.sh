#!/usr/bin/env bash
# 在真实 X11 客户端执行 /menu4，并保存交互过程的画面。
set -euo pipefail
cd "$(dirname "$0")/.."

world=qa
display=:0
out=
packaged=0
while (($#)); do
    case "$1" in
        --world) world="${2:?--world 需要存档目录名}"; shift ;;
        --display) display="${2:?--display 需要显示号}"; shift ;;
        --out) out="${2:?--out 需要 PNG 路径}"; shift ;;
        --packaged) packaged=1 ;;
        *) printf '用法  %s [--world <存档目录名>] [--display :0] [--out <png>] [--packaged]\n' "$0" >&2; exit 2 ;;
    esac
    shift
done

if [[ "$world" == */* || "$world" == "." || "$world" == ".." || ! -d "run/saves/$world" ]]; then
    printf '找不到源存档目录 run/saves/%s\n' "$world" >&2
    exit 1
fi
if command -v mdb >/dev/null; then
    debug_cli=mdb
else
    debug_cli=mcdebug
fi
for tool in "$debug_cli" jq wmctrl; do
    command -v "$tool" >/dev/null || { printf '缺少 %s\n' "$tool" >&2; exit 1; }
done

export DISPLAY="$display"
game="$(mktemp -d "$PWD/run/neoforge-smoke.XXXXXX")"
out="$(realpath -m -- "${out:-$game/panel.png}")"
mkdir -p -- "$(dirname "$out")" "$game"/{saves,mods}
cp -a -- "run/saves/$world" "$game/saves/$world"
printf 'onboardAccessibility:false\nguiScale:2\nrenderDistance:6\nsimulationDistance:5\n' > "$game/options.txt"
"$debug_cli" jar --loader neoforge --output "$game/mods"

args=(:menu:runClient "-PgameDir=$game" "-Pworld=$world" --console=plain)
if ((packaged)); then
    ./gradlew dist --console=plain
    mapfile -t jars < <(jq -r '.jars[].file' dist/build-info.json)
    [[ ${#jars[@]} == 2 && ${jars[0]} == compose-mc-*.jar && ${jars[1]} == menumod-*.jar ]]
    for jar in "${jars[@]}"; do cp -- "dist/$jar" "$game/mods/"; done
    args+=(-PpackagedRun)
fi

debug() { (cd "$game" && "$debug_cli" "$@"); }
fail() { printf '%s，详见 %s/smoke.log\n' "$1" "$game" >&2; exit 1; }
window_id() {
    local window desktop pid rest
    while read -r window desktop pid rest; do
        if [[ "$pid" != 0 && "$(readlink "/proc/$pid/cwd" 2>/dev/null)" == "$game" ]]; then
            printf '%s\n' "$window"
            return
        fi
    done < <(wmctrl -lp)
    return 1
}

printf '游戏目录和日志保存在 %s\n' "$game"
./gradlew "${args[@]}" >"$game/smoke.log" 2>&1 &
client_pid=$!
window=
cleanup() {
    if kill -0 "$client_pid" 2>/dev/null; then
        if [[ -z "$window" ]]; then window="$(window_id || true)"; fi
        if [[ -n "$window" ]]; then
            debug gui close >/dev/null 2>&1 || true
            debug gui disconnect >/dev/null 2>&1 || true
            wmctrl -ic "$window" || true
        else
            kill "$client_pid" 2>/dev/null || true
        fi
    fi
}
trap cleanup EXIT
wait_log() {
    local message="$1" deadline=$((SECONDS + ${2:-40}))
    until rg -Fq -- "$message" "$game/smoke.log"; do
        if ! kill -0 "$client_pid" 2>/dev/null || ((SECONDS >= deadline)); then
            fail "等待日志失败：$message"
        fi
        sleep 1
    done
}

wait_log 'joined the game' 300
window="$(window_id)" || fail '找不到冒烟客户端窗口'
# 通过客户端发送命令，走 NeoForge 的客户端命令分发。
debug reflect call --client --root player --path connection --method sendCommand --args '["menu4"]' > "$game/command.json"
wait_log '[composemc-gl] Skia surface bound to MC framebuffer'
debug gui status > "$game/screen.json"
jq -e '.. | strings | select(. == "com.menumod.GlDemoScreen")' "$game/screen.json" >/dev/null

debug gui screenshot --out "$out" --draw-log > "$game/panel.json"
read -r gui_width gui_height < <(jq -r '.transform.guiScaled | @tsv' "$game/panel.json")
panel_y=$(((gui_height - (gui_height - 16 < 208 ? gui_height - 16 : 208)) / 2))
input="$((gui_width / 2)),$((panel_y + 76))"
debug gui click --gui "$input" >/dev/null
debug gui type --text '中文输入验证' > "$game/input.json"
jq -e '.handled' "$game/input.json" >/dev/null || fail '中文输入未被处理'
debug gui key --key ENTER >/dev/null
wait_log '[menumod-demo] input submitted: 中文输入验证'
debug gui screenshot --out "${out%.png}-input.png" --path-only

debug gui scroll --gui "$((gui_width / 2)),$((panel_y + 130))" --dy -72 | jq -e '.handled' >/dev/null
debug gui screenshot --out "${out%.png}-scroll.png" --delay-ticks 8 --draw-log > "$game/scroll.json"
jq -ce '[.drawLog.entries[] | select(.op == "item") | {item, count}] | select(length > 0)' "$game/panel.json" > "$game/items-before.json"
jq -ce '[.drawLog.entries[] | select(.op == "item") | {item, count}] | select(length > 0)' "$game/scroll.json" > "$game/items-after.json"
if cmp -s "$game/items-before.json" "$game/items-after.json"; then
    fail '滚动前后的原生物品绘制记录相同'
fi
jq -e '
    [.drawLog.entries[] | select(.op == "item") | .rect]
    | sort_by(.[1]) as $items
    | all(range(1; $items | length); . as $i | $items[$i-1][1] + $items[$i-1][3] <= $items[$i][1])
' "$game/scroll.json" >/dev/null || fail '滚动后同一列出现重叠的原生物品'

read -r old_width old_height < <(jq -r '[.width, .height] | @tsv' "$game/panel.json")
width=$((old_width == 1000 ? 960 : 1000))
wmctrl -ir "$window" -e "0,-1,-1,$width,620"
deadline=$((SECONDS + 15))
while :; do
    debug gui screenshot --out "${out%.png}-resize.png" --draw-log > "$game/resize.json"
    if jq -e --argjson w "$old_width" --argjson h "$old_height" \
        '(.width != $w or .height != $h) and any(.drawLog.entries[]; .op == "item")' "$game/resize.json" >/dev/null; then
        break
    fi
    ((SECONDS < deadline)) || fail '调整窗口尺寸后未看到重绘'
    sleep 1
done

debug gui close >/dev/null
debug gui disconnect >/dev/null
wmctrl -ic "$window"
wait "$client_pid"
trap - EXIT
printf '冒烟通过。面板、中文输入、滚动裁剪和窗口缩放截图位于 %s\n' "$(dirname "$out")"
