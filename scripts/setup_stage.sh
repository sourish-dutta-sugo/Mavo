#!/usr/bin/env bash
# Optional pre-run positioning stage (docs/fixtures.md): moves the app past
# first-launch dialogs, sign-in or setup wizards through scripts/setup_ctl.py
# (text-only UI tree, no intermediate screenshots) before video, traces or
# 01.png start. On failure, saves one diagnostic screenshot under results/.
set -uo pipefail
: "${PERSONA:?}"

PLATFORM="${1:-}"
case "$PLATFORM" in
  android | ios) ;;
  *) echo "::error title=setup::unsupported platform: ${PLATFORM}" >&2; exit 1 ;;
esac

if [ "${SETUP_BRIEF:-}" = none ]; then
  exit 0
fi
if [ -n "${SETUP_BRIEF:-}" ]; then
  BRIEF_TO_RUN=$(python3 scripts/fixtures.py setup-brief --brief "$SETUP_BRIEF") || exit 1
else
  BRIEF_TO_RUN=$(python3 scripts/fixtures.py setup-brief --app-id "${APP_ID:-}") || exit 1
fi
if [ -z "$BRIEF_TO_RUN" ]; then
  exit 0
fi

SETUP_WORK="${RUNNER_TEMP:-/tmp}/setup-${PERSONA}"
rm -rf "$SETUP_WORK" results/_setup
mkdir -p "$SETUP_WORK" results/_setup
SETUP_STATE_FILE="$SETUP_WORK/state.json"
export SETUP_STATE_FILE

ACCOUNT_NOTE=""
rm -f test_account.md
if [ -n "${TEST_ACCOUNT:-}" ]; then
  printf '%s\n' "$TEST_ACCOUNT" > test_account.md
  ACCOUNT_NOTE=" A test account for this app is in test_account.md: read it and use it when signing in."
fi

# shellcheck source=scripts/llm_env.sh
source scripts/llm_env.sh >/dev/null || exit 1
SETUP_PROMPT_FILE="$PWD/scripts/setup_prompt.md"
SETUP_SYSTEM_PROMPT=$(cat "$SETUP_PROMPT_FILE") || exit 1
SETUP_TURNS="${SETUP_MAX_TURNS:-60}"
case "$SETUP_TURNS" in ''|*[!0-9]*) SETUP_TURNS=60 ;; esac

SETUP_ALLOWED="Bash(python3 scripts/setup_ctl.py:*),Read(${BRIEF_TO_RUN}),Read(briefs/**),Read(test_account.md),Write(./results/_setup/**)"
SETUP_CMD="python3 scripts/setup_ctl.py"
[ "${AGENT_CLI:-claude}" = claude ] || SETUP_CMD="python3 $(pwd -P)/scripts/setup_ctl.py"
EXTRA_TARGET=""
if [ -n "${START_AT:-}" ]; then
  EXTRA_TARGET=" Once the base target screen of the setup brief is open, continue navigating until this starting screen is open and unobstructed: ${START_AT}. Only then call done."
fi
SETUP_MSG="Read ${BRIEF_TO_RUN} and move the app to its target starting screen. PERSONA=${PERSONA} PLATFORM=${PLATFORM} APP_ID=${APP_ID:-}.${ACCOUNT_NOTE}${EXTRA_TARGET} Use ${SETUP_CMD} --platform ${PLATFORM} <command> for every step."

if [ "${AGENT_CLI:-claude}" = codex ]; then
  PROGRESS_LOG="" ECR_ACTION_LOG="" python3 scripts/codex_agent.py --model "${CODEX_MODEL:-}" --max-turns "$SETUP_TURNS" \
    --system-prompt-file "$SETUP_PROMPT_FILE" --allowed "$SETUP_ALLOWED" \
    --events "$SETUP_WORK/events.jsonl" --prompt "$SETUP_MSG" \
    > "$SETUP_WORK/output.json" 2> "$SETUP_WORK/errors.txt"
elif [ "${AGENT_CLI:-claude}" = gemini ]; then
  PROGRESS_LOG="" ECR_ACTION_LOG="" python3 scripts/gemini_agent.py --model "${GEMINI_MODEL:-}" --max-turns "$SETUP_TURNS" \
    --system-prompt-file "$SETUP_PROMPT_FILE" --allowed "$SETUP_ALLOWED" \
    --events "$SETUP_WORK/events.jsonl" --prompt "$SETUP_MSG" \
    > "$SETUP_WORK/output.json" 2> "$SETUP_WORK/errors.txt"
elif [ "${AGENT_CLI:-claude}" = opencode ]; then
  PROGRESS_LOG="" ECR_ACTION_LOG="" python3 scripts/opencode_agent.py --model "${OPENCODE_MODEL:-}" --max-turns "$SETUP_TURNS" \
    --system-prompt-file "$SETUP_PROMPT_FILE" --allowed "$SETUP_ALLOWED" \
    --events "$SETUP_WORK/events.jsonl" --prompt "$SETUP_MSG" \
    > "$SETUP_WORK/output.json" 2> "$SETUP_WORK/errors.txt"
else
  # shellcheck disable=SC2086  # BUDGET_ARGS is two words or none
  PROGRESS_LOG="" ECR_ACTION_LOG="" claude -p "$SETUP_MSG" \
    --model "${MODEL:-sonnet}" --max-turns "$SETUP_TURNS" $BUDGET_ARGS --output-format json \
    --tools "$AGENT_TOOLS" --system-prompt "$SETUP_SYSTEM_PROMPT" --allowedTools "$SETUP_ALLOWED" \
    > "$SETUP_WORK/output.json" 2> "$SETUP_WORK/errors.txt"
fi
SETUP_CODE=$?

rm -rf results/_setup test_account.md
unset SETUP_STATE_FILE

STEPS=$(python3 -c 'import json,pathlib,sys; p=pathlib.Path(sys.argv[1]); d=json.loads(p.read_text()) if p.exists() else {}; s=d.get("steps",0); print(s if isinstance(s,int) else 0)' "$SETUP_WORK/state.json" 2>/dev/null || echo 0)
if python3 -c 'import json,pathlib,sys; p=pathlib.Path(sys.argv[1]); sys.exit(0 if p.exists() and json.loads(p.read_text()).get("ready") is True else 1)' "$SETUP_WORK/state.json" 2>/dev/null; then
  echo "setup: ready (${STEPS} steps)"
  rm -rf "$SETUP_WORK"
  exit 0
fi

# Setup stopped early: surface safe API status (no app text), capture ONE diagnostic screenshot in results/
python3 scripts/agent_status.py "$SETUP_WORK/output.json" "$SETUP_WORK/errors.txt" "$PERSONA" || true
mkdir -p "results/$PERSONA"
PROGRESS_LOG="" ECR_ACTION_LOG="" python3 "scripts/$PLATFORM/screen.py" "results/$PERSONA" setup-blocked >/dev/null 2>&1 || true
rm -f "results/$PERSONA/setup-blocked.xml"
if [ ! -s "results/$PERSONA/setup-blocked.png" ]; then
  if [ "$PLATFORM" = ios ] && [ -n "${UDID:-}" ]; then
    xcrun simctl io "$UDID" screenshot --type=png "results/$PERSONA/setup-blocked.png" >/dev/null 2>&1 || true
  elif [ "$PLATFORM" = android ]; then
    "${ECR_REAL_ADB:-adb}" exec-out screencap -p > "results/$PERSONA/setup-blocked.png" 2>/dev/null || true
  fi
  [ -s "results/$PERSONA/setup-blocked.png" ] || rm -f "results/$PERSONA/setup-blocked.png"
fi
python3 - "$SETUP_WORK/state.json" "$SETUP_WORK/output.json" "$SETUP_CODE" "results/$PERSONA/setup-status.json" <<'PY'
import json, pathlib, sys
state_p, out_p, code, dest = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]), int(sys.argv[3]), pathlib.Path(sys.argv[4])
state, out = {}, {}
try:
    state = json.loads(state_p.read_text(encoding="utf-8")) if state_p.exists() else {}
except Exception:
    state = {}
try:
    out = json.loads(out_p.read_text(encoding="utf-8")) if out_p.exists() else {}
except Exception:
    out = {}
payload = {
    "ready": False,
    "steps": state.get("steps", 0),
    "reason": state.get("reason") or "",
    "subtype": out.get("subtype") or "",
    "exit_code": code,
}
dest.write_text(json.dumps(payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
PY
rm -rf "$SETUP_WORK"
echo "::error title=setup (${PERSONA})::stopped before the target screen (${STEPS} steps): see results/${PERSONA}/setup-blocked.png" >&2
exit 1
