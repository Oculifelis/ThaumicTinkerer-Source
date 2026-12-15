#!/usr/bin/env bash
. ../_toolkit/winproc/preamble.sh
# 1.21.1 copy of the root tools/run_client_test.sh. One automated, muted, unfocused dev client (client/ClientAutotest).
#   tools/run_client_test.sh [mode]   mode 1 (default): wand cap shots; mode vein: survival Vein cast at iron ore
# Full log in run_client.log, screenshots in run/client/screenshots. Takes no lock itself (wrap it in one).
# Uses awk instead of grep (grep crashes in this Git Bash).
set -u
cd "$(dirname "$0")/.." || exit 1
PROJ_TAG=$(basename "$(dirname "$PWD")")
RUN=run/client
LOG=run_client.log
mkdir -p "$RUN/config"
rm -f "$RUN"/screenshots/tttest_*.png

# set_opt KEY VALUE: force "KEY:VALUE" in options.txt (the game reads it at start).
set_opt() {
    local f="$RUN/options.txt"
    touch "$f"
    awk -v k="$1" -v v="$2" 'BEGIN{d=0} index($0, k ":")==1 {print k ":" v; d=1; next} {print} END{if(!d) print k ":" v}' "$f" > "$f.tmp" && mv "$f.tmp" "$f"
}
# Rule: every test client launches muted, and keeps running in the background.
set_opt soundCategory_master 0.0
set_opt pauseOnLostFocus false
awk '$0=="soundCategory_master:0.0"{ok=1} END{exit ok?0:1}' "$RUN/options.txt" || { echo "refusing to launch: $RUN/options.txt is not muted"; exit 1; }

# Rule: test clients never take focus. WindowNoFocusMixin opens the game window unfocused; the NeoForge early loading
# window always grabs focus, so it is off for the run and restored after.
FML="$RUN/config/fml.toml"
touch "$FML"
EARLY=$(awk -F' = ' '$1=="earlyWindowControl"{print $2; exit}' "$FML")
if [ -n "$EARLY" ]; then
    awk '/^earlyWindowControl = /{print "earlyWindowControl = false"; next} {print}' "$FML" > "$FML.tmp" && mv "$FML.tmp" "$FML"
else
    echo 'earlyWindowControl = false' >> "$FML"
fi
restore() {
    awk -v v="${EARLY:-true}" '/^earlyWindowControl = /{print "earlyWindowControl = " v; next} {print}' "$FML" > "$FML.tmp" && mv "$FML.tmp" "$FML"
}
trap restore EXIT

# Watchdog: the whole run has a hard limit, counted from launch. On timeout or failure
# only this run's processes are killed, by Windows PID: the client JVM found after launch, and the Gradle wrapper.
LIMIT=600
CPID=
# client_pids: Windows PIDs of client JVMs (they have fml.modFolders) whose command line has this repo, newest first.
client_pids() {
    powershell -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Where-Object { \$_.CommandLine -like '*fml.modFolders*' -and \$_.CommandLine -like '*$PROJ_TAG*' } | Sort-Object CreationDate -Descending | ForEach-Object { \$_.ProcessId }" | tr -d '\r'
}
# find_client: the newest client PID that was not there before launch.
find_client() {
    local p
    for p in $(client_pids); do
        case "$BEFORE" in *" $p "*) ;; *) echo "$p"; return ;; esac
    done
}
alive() { [ -n "$1" ] && tasklist //FI "PID eq $1" 2>/dev/null | awk -v p="$1" '$2==p{f=1} END{exit f?0:1}'; }
kill_client() {
    [ -z "$CPID" ] && CPID=$(find_client)
    [ -n "$CPID" ] && taskkill //PID "$CPID" //T //F >/dev/null 2>&1
    [ -n "$GRADLE_WIN" ] && taskkill //PID "$GRADLE_WIN" //T //F >/dev/null 2>&1
    kill $GRADLE 2>/dev/null
}
BEFORE=" $(client_pids | tr '\n' ' ') "

MODE=${1:-1}
export JAVA_HOME="C:/Program Files/Java/jdk-21"
./gradlew runClient --no-daemon --max-workers=2 -Pautotest=$MODE --console=plain > "$LOG" 2>&1 &
GRADLE=$!
START=$SECONDS
GRADLE_WIN=$(cat /proc/$GRADLE/winpid 2>/dev/null)
rm -f "$LOG.pid"

FAIL='Missing or unsupported mandatory dependencies|Failed to load datapacks|Exception caught in connection|Crash report saved|---- Minecraft Crash Report|Error during pre-loading phase|Failed to create world|Mixin apply failed|MixinApplyError|InvalidInjectionException|Failed to compile|Couldn.t compile|Shader compilation|Failed to link|Could not compile|BUILD FAILED'
has() { awk -v p="$1" '$0 ~ p {f=1; exit} END{exit f?0:1}' "$LOG"; }
first() { awk -v p="$1" '$0 ~ p {print; exit}' "$LOG"; }

STATUS=running
ENDED_AT=0
while kill -0 $GRADLE 2>/dev/null; do
    if [ -z "$CPID" ]; then
        CPID=$(find_client)
        [ -n "$CPID" ] && echo "client PID $CPID (gradle $GRADLE_WIN)" | tee "$LOG.pid"
    fi
    if [ $((SECONDS - START)) -gt $LIMIT ]; then
        STATUS=failed
        echo "TIMEOUT after ${LIMIT}s (log last written: $(date -r "$LOG"))"
        kill_client
        break
    fi
    if has "$FAIL"; then
        STATUS=failed
        echo "FAILED: $(first "$FAIL")"
        awk '/Caused by/ && n<3 {print; n++}' "$LOG"
        sleep 5
        kill_client
        break
    fi
    if has 'TTTEST done|TTTEST timeout'; then
        [ "$ENDED_AT" -eq 0 ] && ENDED_AT=$SECONDS
        if [ $((SECONDS - ENDED_AT)) -gt 60 ]; then
            echo "client did not exit within 60 s of the end line; killing"
            kill_client
            break
        fi
    fi
    sleep 3
done
wait $GRADLE 2>/dev/null
# The caller releases heavy-job-1.lock only after this returns, so return only once the client is gone.
for i in $(seq 30); do
    alive "$CPID" || break
    [ "$i" -eq 15 ] && kill_client
    sleep 2
done
if alive "$CPID"; then
    echo "client PID $CPID is still running after 60 s; do NOT release the lock"
    exit 2
fi

echo "===== tail ====="
tail -5 "$LOG"
echo "===== TTTEST ====="
awk '/TTTEST/' "$LOG"
echo "===== model / texture warnings ====="
awk 'tolower($0) ~ /model|texture|thaumaturgictinkerer/ && /ERROR|WARN/' "$LOG"
echo "errors: $(awk '(/\/ERROR\]|Exception/) && !/PerfData|WmiQuery/ {n++} END{print n+0}' "$LOG")"
echo "screenshots:"
ls -l "$RUN"/screenshots/tttest_*.png 2>/dev/null || echo "  none"
if [ "$STATUS" = failed ]; then
    exit 1
fi
has 'TTTEST done' || exit 1
if [ "$MODE" = vein ]; then has 'TTTEST vein PASS' || { echo 'vein check did not pass'; exit 1; }; fi
