"""Runs a tester with Gemini CLI instead of Claude Code (model input `gemini:<model>`, issue #14).

Usage: python3 scripts/gemini_agent.py --prompt TEXT --allowed "$ALLOWED" [--model M] [--max-turns 400]
           [--system-prompt-file SYSTEM_PROMPT.md] [--events results/agent-events.jsonl]

Gemini CLI has no sandbox here: like Claude Code, it is limited by permission rules, built from the
same `--allowedTools` string as the Claude agent ($ALLOWED of run_agent.sh) and loaded with
--admin-policy, the tier no other policy file can override:
- Everything is denied first. A denied tool is not even offered to the model.
- Bash(<command>:*) entries allow run_shell_command for that command prefix only. A script of the
  repository is allowed by its full path only, so a file the agent writes under results/ never
  runs, even with run_shell_command's dir_path. Gemini CLI splits `&&`, `||`, `;` and `|` chains
  and checks each part, and refuses redirections and `$(...)` unless a rule allows them: none does.
  Background commands are refused.
- Read() entries allow read_file for those files only, Write() and Edit() allow write_file and
  replace under those folders only. A path with `..` is refused.
- The commands get no variable named like a key, a token or a secret: those are removed from Gemini
  CLI's own environment, and its key (GEMINI_API_KEY) is also hidden from the commands it runs.
- Gemini CLI runs with a throwaway GEMINI_CLI_HOME holding only this configuration: no user settings,
  policies, extensions, skills, MCP servers or memories, no usage statistics. Our system prompt
  replaces Gemini CLI's own (GEMINI_SYSTEM_MD).

The events Gemini CLI prints (`-o stream-json`) go to --events. stdout gets one JSON object shaped
like `claude -p --output-format json` (subtype, num_turns, usage, modelUsage, result), so that
scripts/agent_status.py, scripts/map_stats.py and scripts/ecr_trace.py read every CLI alike.
--max-turns stops Gemini CLI after that many tool calls, like Claude Code's --max-turns.

For a local run on a Google sign-in instead of a key, set GEMINI_AUTH_FILE=~/.gemini/oauth_creds.json:
a copy goes to the throwaway GEMINI_CLI_HOME and is deleted at the end.
"""
import argparse
import fnmatch
import json
import os
import re
import shutil
import signal
import subprocess
import sys
import tempfile
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from codex_agent import NOT_FOR_COMMANDS, _drain, _signal, grants   # noqa: E402  the same reading of $ALLOWED

ROOT = Path(__file__).resolve().parent.parent
KEYS = ("GEMINI_API_KEY", "GOOGLE_API_KEY")
NOT_FOR_GEMINI = ("ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN", "CLAUDE_CODE_OAUTH_TOKEN", "LLM_API_KEY",
                  "GITHUB_TOKEN", "OPENAI_API_KEY", "CODEX_API_KEY", "ARTIFACT_PASSPHRASE", "GEMINI_AUTH_FILE")
# SYSTEM_PROMPT.md names Claude Code's tools: what they are called here
GEMINI_NOTE = ("Gemini CLI runs this tester, not Claude Code: the Read tool is read_file (it also shows you a "
               "screenshot), Write is write_file, Edit is replace, and commands run with run_shell_command. The "
               "repository is {root}: keep it as the working directory. The brief's commands run only in this "
               "form, one command per call: {commands}. Write the script paths in full, as shown: a relative path is "
               "refused. Pipes, chained commands, redirections, `$` and backticks are refused too{logcat}. Write "
               "your files only under {root}/{write}/<persona>/.")
LOGCAT = ": for the end of the log, use `adb logcat -d -t 40`, not `| tail -40`"   # Android only


def regex(text):
    """text as an RE2 literal (Gemini CLI's policy patterns use RE2): every non-word character escaped."""
    return re.sub(r"([^\w/ ])", r"\\\1", text)


def policy(commands, reads, writes, root):
    """The admin-tier policy (TOML) from grants(): deny all, then allow the brief's commands and files."""
    def files(paths, folders):
        root_re = regex(json.dumps(str(root), ensure_ascii=False)[1:-1])
        alts = [regex(json.dumps(p, ensure_ascii=False)[1:-1]) + ("/[^\"]*" if p in folders else "") for p in paths]
        return json.dumps(f'\\x00"file_path":"({root_re}/)?({"|".join(alts)})"', ensure_ascii=False)
    rules = ['[[rule]]\ntoolName = "*"\ndecision = "deny"\npriority = 0\n']
    if commands:
        prefixes = json.dumps([" ".join(c) for c in commands])
        rules.append(f'[[rule]]\ntoolName = "run_shell_command"\ncommandPrefix = {prefixes}\n'
                     'decision = "allow"\npriority = 100\n')
    bg_pat = json.dumps(r'\x00"is_background":true')
    rules.append(f'[[rule]]\ntoolName = "run_shell_command"\nargsPattern = {bg_pat}\n'
                 'decision = "deny"\npriority = 900\n')
    if reads or writes:   # what the agent may write, it may read again
        folders = {p for p in reads if (root / p).is_dir() or "." not in Path(p).name} | set(writes)
        rules.append(f'[[rule]]\ntoolName = "read_file"\nargsPattern = {files(reads + writes, folders)}\n'
                     'decision = "allow"\npriority = 100\n')
    if writes:
        rules.append(f'[[rule]]\ntoolName = ["write_file", "replace"]\nargsPattern = {files(writes, set(writes))}\n'
                     'decision = "allow"\npriority = 100\n')
    dotdot_pat = json.dumps(r'\x00"file_path":"(?:[^"\\]|\\.)*\.\.')
    rules.append(f'[[rule]]\ntoolName = ["read_file", "write_file", "replace"]\nargsPattern = {dotdot_pat}\n'
                 'decision = "deny"\npriority = 900\n')
    return "\n".join(rules)


def settings(oauth):
    return {
        "security": {"auth": {"selectedType": "oauth-personal" if oauth else "gemini-api-key"},
                     "folderTrust": {"enabled": False}, "disableAlwaysAllow": True,
                     "environmentVariableRedaction": {"enabled": True, "blocked": list(KEYS)}},
        "privacy": {"usageStatisticsEnabled": False},
        "telemetry": {"enabled": False},
        "general": {"enableAutoUpdate": False, "enableAutoUpdateNotification": False,
                    "checkpointing": {"enabled": False}},
        "tools": {"shell": {"enableInteractiveShell": False}},
        "ide": {"enabled": False},
        "experimental": {"autoMemory": False},
    }


def summary(events, model, stopped, code, errors, seconds):
    """One `claude -p --output-format json`-like result from Gemini CLI's stream-json events."""
    turns, text, failure = 0, [], ""
    usage = {"input_tokens": 0, "cache_read_input_tokens": 0, "output_tokens": 0}
    status = None
    for e in events:
        kind = e.get("type")
        if kind == "tool_use":
            turns += 1
            text = []
        elif kind == "message" and e.get("role") == "assistant":
            text.append(str(e.get("content") or ""))
        elif kind == "error":
            err = e.get("error")
            msg = err.get("message") if isinstance(err, dict) else (err if isinstance(err, str) else "")
            failure = str(e.get("message") or msg or "") or failure
        elif kind == "result":
            status = e.get("status")
            err = e.get("error")
            msg = err.get("message") if isinstance(err, dict) else (err if isinstance(err, str) else "")
            failure = str(msg or "") or failure
            stats = e.get("stats") if isinstance(e.get("stats"), dict) else {}
            for mine, theirs in (("input_tokens", "input"), ("cache_read_input_tokens", "cached"),
                                 ("output_tokens", "output_tokens")):
                val = stats.get(theirs)
                if isinstance(val, int) and not isinstance(val, bool):
                    usage[mine] = val
    if stopped or code == 53:   # 53: Gemini CLI's own turn limit
        subtype = "error_max_turns"
    elif status == "success" and code == 0 and not failure:
        subtype = "success"
    else:
        subtype = "error"
    name = model or "gemini"
    return {"type": "result", "agent": "gemini", "subtype": subtype, "is_error": subtype != "success",
            "num_turns": turns, "duration_ms": int(seconds * 1000),
            "result": failure or "".join(text).strip() or errors[-2000:],
            "usage": usage,
            "modelUsage": {name: {"inputTokens": usage["input_tokens"], "outputTokens": usage["output_tokens"],
                                  "cacheReadInputTokens": usage["cache_read_input_tokens"]}}}


def run(args, out=sys.stdout):
    gemini = shutil.which(args.gemini)
    if not gemini:
        raise SystemExit(f"gemini_agent: {args.gemini} is not on PATH (npm install -g @google/gemini-cli)")
    key = next((os.environ[k] for k in KEYS if os.environ.get(k)), "")
    auth = os.environ.get("GEMINI_AUTH_FILE") or ""
    if not key and not auth:
        raise SystemExit("gemini_agent: no key: set the GEMINI_API_KEY secret (or GEMINI_AUTH_FILE for a local run)")
    root = Path.cwd().resolve()
    commands, reads, writes = grants(args.allowed, root, skip=(), who="gemini_agent")
    if not writes:
        raise SystemExit("gemini_agent: no Write() grant in --allowed: the agent could not write its report")
    for w in writes:
        (root / w).mkdir(parents=True, exist_ok=True)
    note = GEMINI_NOTE.format(root=root, write=writes[0], logcat=LOGCAT if ["adb"] in commands else "",
                              commands="; ".join("`" + " ".join(c) + " ...`" for c in commands) or "none")
    home = Path(tempfile.mkdtemp(prefix="gemini-home-"))
    events_file, signed_in, creds = None, None, home / ".gemini" / "oauth_creds.json"
    events, stopped, done, start = [], False, 0, time.time()
    try:
        events_file = open(args.events, "w", encoding="utf-8") if args.events else None
        (home / ".gemini").mkdir()
        oauth = bool(auth and not key)
        (home / ".gemini" / "settings.json").write_text(json.dumps(settings(oauth), indent=1), encoding="utf-8")
        (home / "policy.toml").write_text(policy(commands, reads, writes, root), encoding="utf-8")
        system = Path(args.system_prompt_file).read_text(encoding="utf-8") if args.system_prompt_file else ""
        (home / "system.md").write_text(system.rstrip() + "\n\n" + note + "\n", encoding="utf-8")
        if oauth:
            shutil.copyfile(os.path.expanduser(auth), creds)
            os.chmod(creds, 0o600)
            signed_in = creds.read_bytes()
        # Gemini CLI itself needs none of these: what it never gets, its commands cannot get either
        env = {k: v for k, v in os.environ.items()
               if k not in NOT_FOR_GEMINI and k not in KEYS and not k.startswith("GEMINI_")
               and not any(fnmatch.fnmatchcase(k.upper(), p) for p in NOT_FOR_COMMANDS)}
        env.update(GEMINI_CLI_HOME=str(home), GEMINI_SYSTEM_MD=str(home / "system.md"), TERM="dumb",
                   NO_BROWSER="true")
        if key:
            env["GEMINI_API_KEY"] = key
        cmd = [gemini, "-p", args.prompt, "-o", "stream-json", "--admin-policy", str(home / "policy.toml")]
        if args.model:
            cmd += ["-m", args.model]
        # its own process group: stopping Gemini CLI also stops the commands it started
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
        # Gemini CLI may have refreshed the sign-in: keep the new one, the old one may no longer work
        try:
            if signed_in is not None and creds.read_bytes() != signed_in:
                shutil.copyfile(creds, os.path.expanduser(auth))
        except OSError:
            pass
        shutil.rmtree(home, ignore_errors=True)


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--prompt", required=True)
    ap.add_argument("--allowed", required=True, help="the Claude Code --allowedTools string of the run")
    ap.add_argument("--model", default="", help="Gemini model; empty: Gemini CLI's default")
    ap.add_argument("--max-turns", type=int, default=400)
    ap.add_argument("--system-prompt-file", default=str(ROOT / "SYSTEM_PROMPT.md"))
    ap.add_argument("--events", help="where Gemini CLI's own events go (JSONL)")
    ap.add_argument("--gemini", default="gemini", help=argparse.SUPPRESS)
    result = run(ap.parse_args(argv))
    return 0 if result["subtype"] == "success" else 1


if __name__ == "__main__":
    sys.exit(main())
