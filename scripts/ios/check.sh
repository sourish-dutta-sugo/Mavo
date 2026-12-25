#!/usr/bin/env bash
# Runs once the simulator is up (.github/workflows/ios-check.yml): the tools of the iOS testers on the
# demo app, by a script. Each action must change the screen. No model, no secret.
set -uo pipefail
: "${UDID:?}" "${APP_ID:?}"
OUT=results/check
mkdir -p "$OUT"
export PROGRESS_LOG="$PWD/$OUT/progress.jsonl"
: > "$PROGRESS_LOG"
xcrun simctl install "$UDID" "$(find app -maxdepth 2 -name '*.app' -type d | head -1)" || exit 1
xcrun simctl launch "$UDID" "$APP_ID" || exit 1
sleep 8
python3 scripts/ios/check.py "$OUT"
