# shellcheck shell=bash
# Sourced by scripts/*/run_agent.sh just before the agent starts.
# - PROGRESS_LOG: where screen.py notes what each screenshot showed (scripts/progress.py). It is
#   outside results/, the only folder the agent writes in: scripts/run_facts.py judges the run on it.
# - TEST_ACCOUNT (a secret): how to sign in to the app, as text. It goes to test_account.md, which
#   the agent may read, and nowhere else. Test accounts only: the agent types it into the app.
PROGRESS_LOG="${RUNNER_TEMP:-/tmp}/progress-$PERSONA.jsonl"
export PROGRESS_LOG
: > "$PROGRESS_LOG"
# shellcheck disable=SC2034  # read by the scripts that source this file
ACCOUNT_NOTE=""
rm -f test_account.md
if [ -n "${TEST_ACCOUNT:-}" ]; then
  printf '%s\n' "$TEST_ACCOUNT" > test_account.md
  # shellcheck disable=SC2034
  ACCOUNT_NOTE=" A test account for this app is in test_account.md: read it, use it when the app asks you to sign in, and never write its password in your report."
fi
unset TEST_ACCOUNT
