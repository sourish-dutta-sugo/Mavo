#!/usr/bin/env bash
# Simulator booted: checks blocked hosts, applies the persona's settings,
# installs and launches the app, then hands the simulator to Claude Code.
set -uo pipefail
: "${UDID:?}"
mkdir -p "results/$PERSONA"
for h in $BLOCK_HOSTS; do
  if curl -s -m 6 -o /dev/null "https://$h/"; then echo "$h reachable: aborting"; exit 1; fi
done
xcrun simctl ui "$UDID" appearance "${THEME:-light}"
xcrun simctl ui "$UDID" content_size "${TEXT_SIZE:-large}"
# Accessibility settings, before the app starts so it reads them at launch
A11Y=""
if [ "${INCREASE_CONTRAST:-false}" = true ]; then
  xcrun simctl ui "$UDID" increase_contrast enabled && A11Y="$A11Y, increase contrast on" \
    || echo "increase_contrast not supported by this Xcode: persona runs without it"
fi
if [ "${REDUCE_MOTION:-false}" = true ]; then
  # simctl ui has no reduce motion setting: the simulator reads this key
  xcrun simctl spawn "$UDID" defaults write com.apple.Accessibility ReduceMotionEnabled -bool true \
    && A11Y="$A11Y, reduce motion on" || echo "Could not set reduce motion: persona runs without it"
fi
if [ -n "${COLOR_FILTER:-}" ]; then
  export COLOR_FILTER
  A11Y="$A11Y, color filter $COLOR_FILTER (your screenshots show the colors as a person with $COLOR_FILTER sees them: report what can only be told apart by color, not the changed colors themselves)"
fi
xcrun simctl location "$UDID" set "$GEO" 2>/dev/null || true
APP=$(find app -maxdepth 2 -name '*.app' -type d | head -1)
xcrun simctl install "$UDID" "$APP" || { echo "install failed"; exit 1; }
# The bundle id inside the app wins: it often differs from the Android package
# (a new Flutter app is com.example.myApp on iOS, com.example.my_app on Android)
BID=$(/usr/libexec/PlistBuddy -c 'Print :CFBundleIdentifier' "$APP/Info.plist" 2>/dev/null)
if [ -n "$BID" ] && [ "$BID" != "$APP_ID" ]; then echo "Bundle id read from the app (differs from app_id)"; APP_ID=$BID; fi
export APP_ID
case "$APP_ID" in ""|*[!A-Za-z0-9._-]*) echo "::error::invalid bundle id from the app or app_id: refusing to launch it"; exit 1 ;; esac
# The state the app needs, from fixtures/ (docs/fixtures.md). A file that is not valid stops here
python3 scripts/fixtures.py state --app-id "$APP_ID" --platform ios || exit 1
xcrun simctl launch "$UDID" "$APP_ID"; sleep 8
python3 scripts/fixtures.py start --app-id "$APP_ID" --platform ios
# First capture stores the screen width in points for gesture.sh
python3 scripts/ios/screen.py "$RUNNER_TEMP/warmup" 00 >/dev/null 2>&1 || true
# Optional pre-run positioning (docs/fixtures.md): leaves results/$PERSONA empty when ready
[ ! -f scripts/setup_stage.sh ] || bash scripts/setup_stage.sh ios || exit 1
# Optional screen recording, kept in results/ (encrypted like the rest)
REC=""
if [ "${RECORD_VIDEO:-false}" = true ]; then
  mkdir -p "results/$PERSONA/video"
  set -m   # own process group: a background job of a script would ignore the SIGINT that ends the file
  xcrun simctl io "$UDID" recordVideo --codec=h264 --force "results/$PERSONA/video/rec_01.mp4" > "$RUNNER_TEMP/rec.log" 2>&1 &
  REC=$!; set +m; sleep 2
fi
# The agent (another model API if llm_base_url is set)
source scripts/llm_env.sh || exit 1
ALLOWED="Bash(bash scripts/ios/gesture.sh:*),Bash(python3 scripts/ios/screen.py:*),Bash(python3 scripts/ios/type.py:*),Bash(sleep:*),Bash(ls:*),Bash(mkdir:*),Read(AGENT_BRIEF.md),Read(briefs/**),Read(personas.json),Read(bug_report.md),Read(test_account.md),Read(results/**),Write(./results/**),Edit(./results/**)"
# shellcheck source=scripts/tester_env.sh
source scripts/tester_env.sh
PROMPT="Read $BRIEF and personas.json, then do the mission until the final report. PERSONA=$PERSONA PLATFORM=ios APP_ID=$APP_ID. Device: $DEVICE, text size ${TEXT_SIZE:-large}, theme ${THEME:-light}${A11Y}, language $LOCALE.$ACCOUNT_NOTE The simulator is already booted and the tools find it on their own (UDID is set): use the commands of the brief directly. Report anything that does not fit this screen (cut text, off-screen buttons, under the notch or home bar, broken layout)."
if [ "$AGENT_CLI" = codex ]; then
  # Codex CLI (model codex:<model>): the same commands and files, through scripts/codex_agent.py.
  # The tools drive the simulator (xcrun simctl, axe), so they run outside Codex's sandbox, by full path.
  python3 scripts/codex_agent.py --model "${CODEX_MODEL:-}" --max-turns 400 --allowed "$ALLOWED" \
    --events results/agent-events.jsonl --prompt "$PROMPT" \
    > results/agent-output.json 2> results/agent-errors.txt
elif [ "$AGENT_CLI" = gemini ]; then
  # Gemini CLI (model gemini:<model>): the same commands and files, through scripts/gemini_agent.py.
  python3 scripts/gemini_agent.py --model "${GEMINI_MODEL:-}" --max-turns 400 --allowed "$ALLOWED" \
    --events results/agent-events.jsonl --prompt "$PROMPT" \
    > results/agent-output.json 2> results/agent-errors.txt
elif [ "$AGENT_CLI" = opencode ]; then
  # OpenCode (model opencode:<provider>/<model>): the same commands and files, through scripts/opencode_agent.py.
  python3 scripts/opencode_agent.py --model "$OPENCODE_MODEL" --max-turns 400 --allowed "$ALLOWED" \
    --events results/agent-events.jsonl --prompt "$PROMPT" \
    > results/agent-output.json 2> results/agent-errors.txt
else
  # shellcheck disable=SC2086  # BUDGET_ARGS is two words or none
  claude -p "$PROMPT" \
    --model "${MODEL:-sonnet}" --max-turns 400 $BUDGET_ARGS --output-format json \
    --tools "$AGENT_TOOLS" --system-prompt "$AGENT_SYSTEM_PROMPT" --allowedTools "$ALLOWED" \
    > results/agent-output.json 2> results/agent-errors.txt
fi
CODE=$?
python3 scripts/agent_status.py results/agent-output.json results/agent-errors.txt "$PERSONA" || true
if [ -n "$REC" ]; then
  kill -INT "$REC" 2>/dev/null
  for _ in $(seq 1 30); do kill -0 "$REC" 2>/dev/null || break; sleep 1; done
  cat "$RUNNER_TEMP/rec.log"; ls -l "results/$PERSONA/video"
fi
echo "Agent finished (exit $CODE), $(ls "results/$PERSONA" | wc -l) files"
# The demo app has known bugs: how many this tester reported, as numbers (scripts/score_demo.py)
[ "$APP_ID" != com.example.tinytodo ] || python3 scripts/score_demo.py "results/$PERSONA" --one || true
# What the run proves, and the exit code when FAIL_ON asks for one (docs/ci.md)
python3 scripts/run_facts.py "results/$PERSONA" --persona "$PERSONA" --platform ios --app-id "$APP_ID" \
  --agent-output results/agent-output.json --agent-errors results/agent-errors.txt
