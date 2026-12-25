# shellcheck shell=bash
# Sourced by scripts/*/run_agent.sh. When the llm_base_url input is set, Claude
# Code talks to that Anthropic-compatible API (OpenRouter, DeepSeek, Kimi, GLM,
# MiniMax, Qwen...) with the LLM_API_KEY secret instead of Claude, and MODEL is
# the provider's model name. Nothing changes when LLM_BASE_URL is empty.
# Results depend on how well that model reads screenshots and reasons:
# see docs/cheaper-models.md.
# Spend less with any model (docs/cheaper-models.md, "Where the money goes"):
# - an agent's turns come seconds apart, so the 5-minute prompt cache is enough;
#   the 1-hour one costs 2x the input price to write, the 5-minute one 1.25x
# - each request carries only the built-in tools the agents may use (AGENT_TOOLS),
#   not the dozen others Claude Code would describe on every turn
# - each request carries our own short system prompt (SYSTEM_PROMPT.md), not the
#   one Claude Code writes for coding work: the brief holds the mission
export FORCE_PROMPT_CACHING_5M="${FORCE_PROMPT_CACHING_5M:-1}"
AGENT_TOOLS="${AGENT_TOOLS:-Bash,Read,Write,Edit}"
# shellcheck disable=SC2034  # read by the scripts that source this file, not used here
AGENT_SYSTEM_PROMPT=$(cat "$(dirname "${BASH_SOURCE[0]}")/../SYSTEM_PROMPT.md") \
  || { echo "SYSTEM_PROMPT.md is missing next to scripts/" >&2; return 1; }

# MAX_BUDGET_USD: Claude Code stops an agent that has spent this much. A tester costs $0.13 to $0.56 on Sonnet
# (docs/runs/), so 3 only stops one that went wrong. 0: no limit. With llm_base_url there is no default,
# as Claude Code does not know the provider's prices. Codex and Gemini CLI report no cost: LOOP_LIMIT
# and the 400 turns still stop them.
AGENT_BUDGET=${MAX_BUDGET_USD:-}
if [ -z "$AGENT_BUDGET" ] && [ -z "${LLM_BASE_URL:-}" ]; then
  AGENT_BUDGET=3
  # The demo app has two screens: a first run, or a run that scores the testers, must stay cheap
  case "${APP_ID:-} ${MODEL:-sonnet}" in "com.example.tinytodo sonnet" | "com.example.tinytodo haiku") AGENT_BUDGET=0.40 ;; esac
fi
case "$AGENT_BUDGET" in
  *[!0-9.]* | *.*.* | .) echo "MAX_BUDGET_USD must be an amount in dollars, like 2 or 0.50" >&2; return 1 ;;
esac
# shellcheck disable=SC2034  # read by the scripts that source this file
case "$AGENT_BUDGET" in *[1-9]*) BUDGET_ARGS="--max-budget-usd $AGENT_BUDGET" ;; *) BUDGET_ARGS="" ;; esac

# model codex or codex:<model>: Codex CLI runs the testers instead of Claude Code
# (scripts/codex_agent.py, with the same command list as Claude), on the OPENAI_API_KEY secret.
AGENT_CLI=claude
case "${MODEL:-}" in
  codex | codex:*)
    AGENT_CLI=codex
    CODEX_MODEL=${MODEL#codex}; CODEX_MODEL=${CODEX_MODEL#:}
    # shellcheck disable=SC2034  # read by the scripts that source this file
    export AGENT_CLI CODEX_MODEL
    if [ -n "${LLM_BASE_URL:-}" ]; then
      if [ -z "${CODEX_MODEL:-}" ]; then
        echo "llm_base_url is set: write codex:<model>, with the provider's model or deployment name" >&2
        return 1
      fi
      if [ -z "${LLM_API_KEY:-}${CODEX_API_KEY:-}${OPENAI_API_KEY:-}" ]; then
        echo "llm_base_url is set, but the LLM_API_KEY secret is empty" >&2
        return 1
      fi
      llm_host=${LLM_BASE_URL#*://}; llm_host=${llm_host%%/*}; llm_host=${llm_host%%\?*}
      echo "Agent: Codex CLI, model ${CODEX_MODEL} through ${llm_host##*@}"
      return 0
    fi
    if [ -z "${CODEX_API_KEY:-}${OPENAI_API_KEY:-}${CODEX_AUTH_FILE:-}" ]; then
      echo "model ${MODEL} runs Codex CLI, but the OPENAI_API_KEY secret is empty" >&2
      return 1
    fi
    echo "Agent: Codex CLI, model ${CODEX_MODEL:-the default of Codex}"
    return 0 ;;
  # model gemini or gemini:<model>: Gemini CLI runs the testers (scripts/gemini_agent.py, with the same
  # command list as Claude), on the GEMINI_API_KEY secret.
  gemini | gemini:*)
    AGENT_CLI=gemini
    GEMINI_MODEL=${MODEL#gemini}; GEMINI_MODEL=${GEMINI_MODEL#:}
    # shellcheck disable=SC2034  # read by the scripts that source this file
    export AGENT_CLI GEMINI_MODEL
    if [ -n "${LLM_BASE_URL:-}" ]; then
      echo "model ${MODEL} runs Gemini CLI: leave llm_base_url empty" >&2
      return 1
    fi
    if [ -z "${GEMINI_API_KEY:-}${GOOGLE_API_KEY:-}${GEMINI_AUTH_FILE:-}" ]; then
      echo "model ${MODEL} runs Gemini CLI, but the GEMINI_API_KEY secret is empty" >&2
      return 1
    fi
    echo "Agent: Gemini CLI, model ${GEMINI_MODEL:-the default of Gemini CLI}"
    return 0 ;;
  # model opencode:<provider>/<model>: OpenCode runs the testers (scripts/opencode_agent.py, with the
  # same command list as Claude), on the LLM_API_KEY secret. A local run with no key uses your OpenCode sign-in.
  opencode | opencode:*)
    AGENT_CLI=opencode
    OPENCODE_MODEL=${MODEL#opencode}; OPENCODE_MODEL=${OPENCODE_MODEL#:}
    # shellcheck disable=SC2034  # read by the scripts that source this file
    export AGENT_CLI OPENCODE_MODEL
    case "$OPENCODE_MODEL" in
      ?*/?*) ;;
      *) echo "model ${MODEL} runs OpenCode: write opencode:<provider>/<model>, for example opencode:openrouter/<model>" >&2
         return 1 ;;
    esac
    if [ -n "${LLM_BASE_URL:-}" ]; then
      echo "model ${MODEL} runs OpenCode: leave llm_base_url empty" >&2
      return 1
    fi
    if [ -z "${LLM_API_KEY:-}" ] && [ "${GITHUB_ACTIONS:-}" = true ]; then
      echo "model ${MODEL} runs OpenCode, but the LLM_API_KEY secret is empty" >&2
      return 1
    fi
    echo "Agent: OpenCode, model ${OPENCODE_MODEL}"
    return 0 ;;
esac
export AGENT_CLI

if [ -n "${LLM_BASE_URL:-}" ]; then
  if [ -z "${LLM_API_KEY:-}" ]; then
    echo "llm_base_url is set, but the LLM_API_KEY secret is empty" >&2
    return 1
  fi
  case "${MODEL:-}" in
    "" | sonnet | opus | haiku | default)
      echo "llm_base_url is set: put the provider's model name in the model input, not '${MODEL:-}'" >&2
      return 1 ;;
  esac
  export ANTHROPIC_BASE_URL="${LLM_BASE_URL%/}" ANTHROPIC_AUTH_TOKEN="$LLM_API_KEY" ANTHROPIC_API_KEY=""
  unset CLAUDE_CODE_OAUTH_TOKEN
  # Claude Code also sends small background requests (titles, summaries) to its
  # "haiku" slot: the provider only knows MODEL, so every slot uses it
  for v in ANTHROPIC_MODEL ANTHROPIC_DEFAULT_OPUS_MODEL ANTHROPIC_DEFAULT_SONNET_MODEL \
           ANTHROPIC_DEFAULT_HAIKU_MODEL CLAUDE_CODE_SUBAGENT_MODEL; do
    export "$v=$MODEL"
  done
  export CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC=1 API_TIMEOUT_MS="${API_TIMEOUT_MS:-600000}"
  llm_host=${LLM_BASE_URL#*://}; llm_host=${llm_host%%/*}
  echo "Model $MODEL through ${llm_host##*@}"
fi
