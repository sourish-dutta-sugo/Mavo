"""Runs a tester with OpenCode instead of Claude Code (model input `opencode:<provider>/<model>`, issue #14).

Usage: python3 scripts/opencode_agent.py --model PROVIDER/MODEL --prompt TEXT --allowed "$ALLOWED"
           [--max-turns 400] [--system-prompt-file SYSTEM_PROMPT.md] [--events results/agent-events.jsonl]

OpenCode has no sandbox: like Claude Code, it is limited by permission rules, built here from the same
`--allowedTools` string as the Claude agent ($ALLOWED of run_agent.sh). Every rule list starts with a
deny of everything, and OpenCode uses the last rule that matches:
- Bash(<command>:*) entries allow that command in the shell tool, and nothing else runs. A script of
  the repository is allowed by its full path only: the shell tool takes a working directory, so a
  relative `scripts/android/screen.py` could be a file the agent wrote under results/. `ls` and `mkdir`
  are left out: OpenCode does not check the paths a command names, so they would reach any folder, and
  the agent needs neither (screen.py and the write tool make their folders).
- adb runs only as `adb shell`, `exec-out`, `logcat` and `devices`, which act on the phone. The others
  (push, pull, install, keygen, -H...) could carry the key file off, or overwrite an allowed script.
  They are left out, not refused by name: the rules match the text of a command before the shell reads
  its quotes, so a rule against `adb push` would miss `adb "push"`.
- OpenCode checks each part of a command, so `adb devices; cat .git/config`, pipes, `&&` and `$(...)`
  are refused. Redirections, `$` and backticks are refused too: OpenCode does not check where `>`
  writes, and `$NAME` would put the commands' environment in the model's context.
- Read() entries are the only files the read tool opens, Write()/Edit() the only folders it writes.
  The repository path must be plain (no space, quote or glob character), or the rules could not match.
- Commands get no variable named like a key, a token or a secret (the list of scripts/codex_agent.py).
  The provider key (LLM_API_KEY) never goes in an environment: OpenCode reads it from a file in its
  throwaway folder, which the read tool cannot open and no allowed command can copy.
- OpenCode runs with a private server (--standalone), a throwaway config holding only this agent, and
  no project config, CLAUDE.md, AGENTS.md of Claude Code's folders, MCP server, plugin or update. With
  a key, its data, state and cache folders are throwaway too. Without one (a local run), it keeps the
  user's own OpenCode sign-in, and only its config is replaced.

The events OpenCode prints (`opencode run --format json`) go to --events. stdout gets one JSON object
shaped like `claude -p --output-format json` (subtype, num_turns, usage, modelUsage, result), so that
scripts/agent_status.py, scripts/map_stats.py and scripts/ecr_trace.py read all CLIs alike.
--max-turns stops OpenCode after that many tool calls. OpenCode's own step limit is not used: its last
step ends the conversation on an assistant message, which Claude models refuse.
"""
import argparse
import fnmatch
import json
import math
import os
import re
import shutil
import signal
import subprocess
import sys
import tempfile
import time
from pathlib import Path

_SCRIPTS_DIR = str(Path(__file__).resolve().parent)
if _SCRIPTS_DIR not in sys.path:
    sys.path.insert(0, _SCRIPTS_DIR)
from codex_agent import NOT_FOR_COMMANDS, _drain, _signal, grants   # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
AGENT = "tester"
NOT_FOR_OPENCODE = ("ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN", "CLAUDE_CODE_OAUTH_TOKEN", "LLM_API_KEY",
                    "GITHUB_TOKEN", "OPENAI_API_KEY", "CODEX_API_KEY", "ARTIFACT_PASSPHRASE")
REFUSED = (">", "<", "$", "`")   # redirections, variables, command substitution: see the docstring
TRAVERSAL = ("..", "../*", "*/..", "*/../*")   # parent-directory traversal under allowed read/edit globs
SKIP = ("ls", "mkdir")   # their paths are not checked: see the docstring
ADB = ("shell", "exec-out", "logcat", "devices")   # they touch no file of this machine: see the docstring
# SYSTEM_PROMPT.md names Claude Code's tools: what they are called here
OPENCODE_NOTE = ("OpenCode runs this tester, not Claude Code. Read files with the read tool (it also shows you a "
                 "screenshot), write them with the write or edit tool, and run commands with the shell tool. The "
                 "repository is {root}: keep it as the working directory. The brief's commands run only in this "
                 "form, one command per call: {commands}. Write the script paths in full, as shown: a relative path "
                 "is refused. Pipes, chained commands, redirections, `$` and backticks are refused too{logcat}. "
                 "Write your files only under {root}/{write}/<persona>/.")
LOGCAT = ": for the end of the log, use `adb logcat -d -t 40`, not `| tail -40`"   # Android only


def phone_only(commands):
    """The commands, with a grant of all of `adb` narrowed to its sub-commands that act on the phone."""
    return [n for c in commands for n in ([[*c, a] for a in ADB] if c == ["adb"] else [c])]


def permissions(commands, reads, writes):
    """OpenCode's permission rules for the agent, in order: the last rule that matches wins."""
    rules = [{"action": "*", "resource": "*", "effect": "deny"}]
    # `sleep *` also matches `sleep` alone
    rules += [{"action": "shell", "resource": " ".join(c) + " *", "effect": "allow"} for c in commands]
    for action, paths in (("read", reads + writes), ("edit", writes)):
        for p in paths:   # a file or a folder: grants() drops the `/**` that told them apart
            rules += [{"action": action, "resource": p, "effect": "allow"},
                      {"action": action, "resource": p + "/*", "effect": "allow"}]
    rules += [{"action": "shell", "resource": f"*{c}*", "effect": "deny"} for c in REFUSED]
    for action in ("read", "edit"):
        rules += [{"action": action, "resource": pattern, "effect": "deny"} for pattern in TRAVERSAL]
    return rules


def config(system, rules, provider=None, key_file=None):
    """OpenCode's config: one agent, and the provider key read from a file when there is one."""
    cfg = {
        "$schema": "https://opencode.ai/config.json",
        "update": "disable",
        "snapshots": False,
        "agents": {AGENT: {"description": "Mobile QA tester", "mode": "primary", "system": system,
                           "permissions": rules}},
    }
    if key_file:
        cfg["providers"] = {provider: {"settings": {"apiKey": "{file:" + str(key_file) + "}"}}}
    return cfg


def summary(events, model, stopped, code, errors, seconds):
    """One `claude -p --output-format json`-like result from OpenCode's events."""
    turns, last, failure, cost = 0, "", "", 0.0
    usage = {"input_tokens": 0, "cache_creation_input_tokens": 0, "cache_read_input_tokens": 0, "output_tokens": 0}
    for e in events:
        kind, part = e.get("type"), e.get("part") if isinstance(e.get("part"), dict) else {}
        if kind == "tool_use":
            turns += 1
        elif kind == "text" and part.get("text"):
            last = str(part["text"])
        elif kind == "step_finish":
            t = part.get("tokens") if isinstance(part.get("tokens"), dict) else {}
            cache = t.get("cache") if isinstance(t.get("cache"), dict) else {}
            for mine, n in (("input_tokens", t.get("input")), ("output_tokens", t.get("output")),
                            ("output_tokens", t.get("reasoning")),   # Claude Code counts thinking as output
                            ("cache_read_input_tokens", cache.get("read")),
                            ("cache_creation_input_tokens", cache.get("write"))):
                if isinstance(n, int) and not isinstance(n, bool):
                    usage[mine] += n
            step_cost = part.get("cost")
            if isinstance(step_cost, (int, float)) and not isinstance(step_cost, bool) and math.isfinite(step_cost):
                cost += step_cost
        elif kind == "error":
            raw_err = e.get("error")
            err = raw_err if isinstance(raw_err, dict) else {}
            raw_status = err.get("status")
            status = (
                f", HTTP {raw_status}"
                if isinstance(raw_status, int) and not isinstance(raw_status, bool)
                else ""
            )
            msg = err.get("message")
            if not msg:
                msg = (
                    raw_err if isinstance(raw_err, str)
                    else (e.get("message") if isinstance(e.get("message"), str) else "")
                )
            failure = f"OpenCode error {err.get('type') or 'unknown'}{status}: {msg}"
    if not failure and not turns and not last:
        failure = errors[-2000:] or "OpenCode ended with no command and no answer"
    finished = any(e.get("type") == "step_finish" for e in events)
    if stopped:
        subtype = "error_max_turns"
    elif finished and not failure and code == 0:
        subtype = "success"
    else:
        subtype = "error"
    result = {"type": "result", "agent": "opencode", "subtype": subtype, "is_error": subtype != "success",
              "num_turns": turns, "duration_ms": int(seconds * 1000),
              "result": failure or last or errors[-2000:], "usage": usage,
              "modelUsage": {model: {"inputTokens": usage["input_tokens"], "outputTokens": usage["output_tokens"],
                                     "cacheReadInputTokens": usage["cache_read_input_tokens"],
                                     "cacheCreationInputTokens": usage["cache_creation_input_tokens"]}}}
    if cost > 0:   # 0 on a subscription: no price to show
        result["total_cost_usd"] = cost
    return result


def run(args, out=sys.stdout):
    opencode = shutil.which(args.opencode)
    if not opencode:
        raise SystemExit(f"opencode_agent: {args.opencode} is not on PATH (https://opencode.ai)")
    provider, _, name = args.model.partition("/")
    if not provider or not name:
        raise SystemExit(f"opencode_agent: the model is provider/model, for example opencode-go/kimi-k3, not '{args.model}'")
    key = os.environ.get("LLM_API_KEY") or ""
    root = Path.cwd().resolve()
    if re.search(r"[\s\"'*?\[\]{}\\$`<>]", str(root)):
        raise SystemExit(f"opencode_agent: run it from a repository path with no space, quote or glob character "
                         f"(the permission rules match the commands as text): {root}")
    commands, reads, writes = grants(args.allowed, root, skip=SKIP, who="opencode_agent")
    commands = phone_only(commands)
    if not writes:
        raise SystemExit("opencode_agent: no Write() grant in --allowed: the agent could not write its report")
    for w in writes:
        (root / w).mkdir(parents=True, exist_ok=True)
    note = OPENCODE_NOTE.format(root=root, write=writes[0], logcat=LOGCAT if ["adb", "logcat"] in commands else "",
                                commands="; ".join("`" + " ".join(c) + " ...`" for c in commands) or "none")
    system = Path(args.system_prompt_file).read_text(encoding="utf-8") if args.system_prompt_file else ""
    home = Path(tempfile.mkdtemp(prefix="opencode-home-"))
    events_file = None
    events, stopped, done, start = [], False, 0, time.time()
    try:
        events_file = open(args.events, "w", encoding="utf-8") if args.events else None
        key_file = None
        if key:
            key_file = home / "key"
            key_file.touch(mode=0o600)
            key_file.write_text(key, encoding="utf-8")
        rules = permissions(commands, reads, writes)
        cfg_file = home / "opencode.json"
        cfg_file.write_text(json.dumps(config((system + "\n\n" + note).strip(), rules, provider, key_file), indent=1),
                            encoding="utf-8")
        # OpenCode passes its environment to the commands: what it never gets, they cannot get either
        env = {k: v for k, v in os.environ.items()
               if k not in NOT_FOR_OPENCODE and not k.startswith("OPENCODE_")
               and not any(fnmatch.fnmatchcase(k.upper(), p) for p in NOT_FOR_COMMANDS)}
        env.update(OPENCODE_CONFIG=str(cfg_file), XDG_CONFIG_HOME=str(home / "config"),
                   OPENCODE_DISABLE_PROJECT_CONFIG="1", OPENCODE_DISABLE_CLAUDE_CODE="1",
                   OPENCODE_DISABLE_AUTOUPDATE="1")
        if key:   # with no key, a local run keeps the user's sign-in, which lives in the data folder
            for folder in ("DATA", "STATE", "CACHE"):
                env[f"XDG_{folder}_HOME"] = str(home / folder.lower())
        cmd = [opencode, "run", "--standalone", "--archived", "--format", "json", "--agent", AGENT,
               "--model", args.model, args.prompt]
        # its own process group: stopping OpenCode also stops its server
        proc = subprocess.Popen(cmd, cwd=root, env=env, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
                                stderr=subprocess.PIPE, text=True, encoding="utf-8", errors="replace",
                                start_new_session=True)
        errors = []
        reader = _drain(proc.stderr, errors)
        for line in proc.stdout:
            if events_file:
                events_file.write(line)
                events_file.flush()
            try:
                event = json.loads(line)
            except ValueError:
                continue
            if not isinstance(event, dict):
                continue
            events.append(event)
            if event.get("type") == "tool_use":
                done += 1
            if args.max_turns and done >= args.max_turns:
                stopped = True
                _signal(proc, signal.SIGTERM)
                break
        try:
            code = proc.wait(timeout=30)
        except subprocess.TimeoutExpired:
            _signal(proc, signal.SIGKILL)
            code = proc.wait()
        reader.join(timeout=5)
        err_text = "".join(errors)
        sys.stderr.write(err_text)
        result = summary(events, args.model, stopped, code, err_text, time.time() - start)
        out.write(json.dumps(result) + "\n")
        return result
    finally:
        if events_file:
            events_file.close()
        shutil.rmtree(home, ignore_errors=True)


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--model", required=True, help="provider/model, as `opencode models` lists them")
    ap.add_argument("--prompt", required=True)
    ap.add_argument("--allowed", required=True, help="the Claude Code --allowedTools string of the run")
    ap.add_argument("--max-turns", type=int, default=400)
    ap.add_argument("--system-prompt-file", default=str(ROOT / "SYSTEM_PROMPT.md"))
    ap.add_argument("--events", help="where OpenCode's own events go (JSONL)")
    ap.add_argument("--opencode", default="opencode", help=argparse.SUPPRESS)
    result = run(ap.parse_args(argv))
    return 0 if result["subtype"] == "success" else 1


if __name__ == "__main__":
    sys.exit(main())
