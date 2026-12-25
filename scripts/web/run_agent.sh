#!/usr/bin/env bash
# Starts the persona's mobile browser (scripts/web/browser.py) on the site, then hands it
# to Claude Code. The agent's output goes to results/ (encrypted later), never to the public log.
set -uo pipefail
: "${WEB_URL:?web_url missing}" "${PERSONA:?}"
export WEB_PORT="${WEB_PORT:-9333}"
mkdir -p "results/$PERSONA"
LOG="${RUNNER_TEMP:-/tmp}/browser-$PERSONA.log"
python3 scripts/web/browser.py serve > "$LOG" 2>&1 &
BROWSER=$!
# However the script ends: close the browser (writes the video, if any), free the port
stop_browser() {
  python3 scripts/web/browser.py stop >/dev/null 2>&1
  for _ in $(seq 1 30); do kill -0 "$BROWSER" 2>/dev/null || return 0; sleep 1; done
  kill "$BROWSER" 2>/dev/null
}
trap stop_browser EXIT
for _ in $(seq 1 90); do
  python3 scripts/web/browser.py ping >/dev/null 2>&1 && break
  kill -0 "$BROWSER" 2>/dev/null || break
  sleep 1
done
# Our own browser must answer: a busy port stops its start, and the key of another run is refused
if ! kill -0 "$BROWSER" 2>/dev/null || ! python3 scripts/web/browser.py ping >/dev/null 2>&1; then
  echo "The browser did not start (its log stays private: $LOG)"; exit 1
fi
A11Y=""
[ "${REDUCE_MOTION:-false}" = true ] && A11Y="$A11Y, reduce motion on"
[ "${INCREASE_CONTRAST:-false}" = true ] && A11Y="$A11Y, increased contrast on"
if [ -n "${COLOR_FILTER:-}" ]; then
  export COLOR_FILTER
  A11Y="$A11Y, color filter $COLOR_FILTER (your screenshots show the colors as a person with $COLOR_FILTER sees them: report what can only be told apart by color, not the changed colors themselves)"
fi
# The agent (another model API if llm_base_url is set). A website is untrusted input that can talk to the agent
# (page text, console errors), so Read is scoped to the files the briefs name (not the whole workspace:
# .git/config or local files may hold credentials), and writes stay under results/.
# shellcheck disable=SC1091  # sourced from the repo root, like the phone scripts
source scripts/llm_env.sh || exit 1
ALLOWED="Bash(bash scripts/web/gesture.sh:*),Bash(python3 scripts/web/screen.py:*),Bash(python3 scripts/web/type.py:*),Bash(sleep:*),Bash(ls:*),Bash(mkdir:*),Read(AGENT_BRIEF.md),Read(briefs/**),Read(personas.json),Read(bug_report.md),Read(test_account.md),Read(results/**),Edit(./results/**)"
# shellcheck source=scripts/tester_env.sh
source scripts/tester_env.sh
PROMPT="Read $BRIEF and personas.json, then do the mission until the final report. PERSONA=$PERSONA PLATFORM=web URL=$WEB_URL. Device: $DEVICE, theme ${THEME:-light}${A11Y}, language $LOCALE.$ACCOUNT_NOTE The site is already open in the phone's browser: use the commands of the brief directly. Report anything that does not fit this screen (cut text, off-screen buttons, content under fixed bars, sideways scrolling, broken layout)."
if [ "$AGENT_CLI" = codex ]; then
  # Codex CLI (model codex:<model>): the same commands and files, through scripts/codex_agent.py.
  # The tools reach the browser on 127.0.0.1, so they run outside Codex's sandbox, by full path.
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
stop_browser
trap - EXIT
echo "Agent finished (exit $CODE), $(find "results/$PERSONA" -type f | wc -l) files"
# What the run proves, and the exit code when FAIL_ON asks for one (docs/ci.md)
python3 scripts/run_facts.py "results/$PERSONA" --persona "$PERSONA" --platform web \
  --agent-output results/agent-output.json --agent-errors results/agent-errors.txt
