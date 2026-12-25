"""Runs a tester with Codex CLI instead of Claude Code (model input `codex:<model>`, issue #14).

Usage: python3 scripts/codex_agent.py --prompt TEXT --allowed "$ALLOWED" [--model M] [--max-turns 400]
           [--system-prompt-file SYSTEM_PROMPT.md] [--events results/agent-events.jsonl]

Limits built from the same `--allowedTools` string as the Claude agent ($ALLOWED of run_agent.sh):
- Bash(<command>:*) entries become execpolicy rules that let these commands run outside Codex's
  sandbox: adb and the platform's tools need the emulator, or the browser on 127.0.0.1. A script
  of the repository is allowed by its full path only, so a file the agent writes under results/
  never runs outside the sandbox.
  `sleep`, `ls` and `mkdir` need nothing more than the sandbox gives, so they stay inside it.
- Every other command runs in Codex's workspace-write sandbox, started in the first Write() folder
  (results/): it writes only there and in the other Write()/Edit() folders, not in /tmp, and has no
  network. Codex's sandbox cannot limit reads like the Read() entries do: a command may read the
  repository and system files. Permission profiles can, but in Codex 0.174 to 0.179 a profile also
  keeps the allowed commands in the sandbox, where adb cannot reach the emulator.
- Commands get no variable named like a key, a token or a secret, and Codex's own key
  (CODEX_API_KEY, or OPENAI_API_KEY) goes to the Codex process only.
- Codex runs with a throwaway CODEX_HOME holding only this configuration: no user config, rules,
  AGENTS.md, plugins, MCP servers, memories or web search. The approval policy is `never`, so
  nothing is ever approved beyond these rules.

The events Codex prints (`codex exec --json`) go to --events. stdout gets one JSON object shaped
like `claude -p --output-format json` (subtype, num_turns, usage, modelUsage, result), so that
scripts/agent_status.py, scripts/map_stats.py and scripts/ecr_trace.py read both CLIs alike.
--max-turns stops Codex after that many tool calls, like Claude Code's --max-turns.

For a local run on a ChatGPT sign-in instead of a key, set CODEX_AUTH_FILE=~/.codex/auth.json: a
copy goes to the throwaway CODEX_HOME and is deleted at the end.
"""
import argparse
import fnmatch
import json
import os
import re
import shlex
import shutil
import signal
import subprocess
import sys
import tempfile
import threading
import time
from pathlib import Path
from urllib.parse import parse_qsl, urlsplit, urlunsplit

ROOT = Path(__file__).resolve().parent.parent
SANDBOXED = {"sleep", "ls", "mkdir"}   # these work inside the sandbox: no need to let them out
NOT_FOR_COMMANDS = ["OPENAI_*", "CODEX_*", "ANTHROPIC_*", "CLAUDE_*", "LLM_*", "GITHUB_*", "ACTIONS_*",
                    "ARTIFACT_*", "RESULTS_*", "*KEY*", "*TOKEN*", "*SECRET*", "*PASSPHRASE*", "*PASSWORD*"]
NOT_FOR_CODEX = ("ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN", "CLAUDE_CODE_OAUTH_TOKEN", "LLM_API_KEY",
                 "GITHUB_TOKEN", "OPENAI_API_KEY", "CODEX_API_KEY", "ARTIFACT_PASSPHRASE")
# SYSTEM_PROMPT.md names Claude Code's tools: what they are called here
CODEX_NOTE = ("Codex CLI runs this tester, not Claude Code: there is no Read, Write or Edit tool. The repository "
              "is {root}. Run every command with workdir {root}, so the brief's paths work. Read the files the brief "
              "names with cat, look at each screenshot with view_image, and write your files with apply_patch under "
              "{root}/{write}/<persona>/. The brief's commands run on the phone only in this form: {commands}. "
              "Any other command runs in a sandbox without network that can write only under {write}/.")
TOOL_ITEMS = {"command_execution", "file_change", "mcp_tool_call", "web_search", "image_view", "collab_tool_call"}


def grants(allowed, root=None, skip=SANDBOXED, who="codex_agent"):
    """(command prefixes, read paths, write paths) from a Claude Code --allowedTools string.

    A repository file in a command prefix (scripts/android/screen.py) gets its full path under root.
    The `skip` commands are left out (here: Codex's sandbox runs them already)."""
    root = Path(root or Path.cwd()).resolve()
    commands, reads, writes = [], [], []
    for kind, arg in re.findall(r"(Bash|Read|Write|Edit)\(([^)]*)\)", allowed or ""):
        if kind == "Bash":
            try:
                prefix = shlex.split(arg[:-2] if arg.endswith(":*") else arg)
            except ValueError:
                raise SystemExit(f"{who}: cannot read the command grant Bash({arg})")
            # never a relative path: the agent could write that file under its own folder and run it
            resolved_prefix = []
            for t in prefix:
                if "/" in t:
                    if ".." in Path(t).parts or t.startswith("~"):
                        raise SystemExit(f"{who}: refusing the command grant Bash({arg}): path outside repo")
                    if not t.startswith("/"):
                        resolved = (root / t).resolve()
                        if not resolved.is_relative_to(root):
                            raise SystemExit(f"{who}: refusing the command grant Bash({arg}): path outside repo")
                        t = str(resolved)
                resolved_prefix.append(t)
            if resolved_prefix and resolved_prefix[0] not in skip and resolved_prefix not in commands:
                commands.append(resolved_prefix)
            continue
        path = arg[2:] if arg.startswith("./") else arg
        path = path[:-3] if path.endswith("/**") else path
        parts = Path(path).parts
        resolved = (root / path).resolve() if path else root
        if (not path or not parts or path.startswith(("/", "~")) or Path(path).is_absolute()
                or ".." in parts or "*" in path
                or resolved == root or not resolved.is_relative_to(root)):
            raise SystemExit(f"{who}: refusing the path grant {kind}({arg}): only plain repo paths")
        target = reads if kind == "Read" else writes
        if path not in target:
            target.append(path)
    return commands, [p for p in reads if p not in writes], writes


def toml(value):
    return json.dumps(value)   # a JSON string is a valid TOML basic string


def toml_inline_table(mapping):
    return "{ " + ", ".join(f"{toml(k)} = {toml(v)}" for k, v in mapping.items()) + " }"


def provider_url(raw):
    """Validates an OpenAI-compatible or Azure OpenAI Responses base URL (from llm_base_url).

    Returns (base_url, query_params, send_azure_api_key_header)."""
    url = (raw or "").strip()
    if not url or any(c.isspace() or ord(c) < 32 for c in url):
        raise SystemExit("codex_agent: invalid llm_base_url")
    parsed = urlsplit(url)
    if parsed.username is not None or parsed.password is not None:
        raise SystemExit("codex_agent: do not put credentials in llm_base_url: use the LLM_API_KEY secret")
    if parsed.fragment:
        raise SystemExit("codex_agent: invalid llm_base_url: fragments (#) are not allowed")
    host = (parsed.hostname or "").lower()
    if not host:
        raise SystemExit("codex_agent: invalid llm_base_url: missing host")
    try:
        _ = parsed.port
    except ValueError:
        raise SystemExit("codex_agent: invalid llm_base_url: invalid port")
    local_http = parsed.scheme == "http" and host in ("127.0.0.1", "localhost", "::1")
    if parsed.scheme != "https" and not local_http:
        raise SystemExit("codex_agent: llm_base_url must use https:// (or http://127.0.0.1 for a local proxy)")
    query = dict(parse_qsl(parsed.query, keep_blank_values=True))
    path = parsed.path.rstrip("/")
    if path.endswith("/chat/completions"):
        raise SystemExit("codex_agent: Codex CLI uses the OpenAI Responses API, not /chat/completions: "
                         "point llm_base_url at the /openai/v1 (or /v1) base URL")
    if path.endswith("/responses"):
        path = path[:-len("/responses")]
    is_azure = any(host == d or host.endswith("." + d) for d in ("azure.com", "azure.us", "azure.cn"))
    if is_azure and not path:
        path = "/openai" if "api-version" in query else "/openai/v1"
    clean = urlunsplit((parsed.scheme, parsed.netloc, path, "", ""))
    return clean, query, (is_azure or "api-version" in query)


def config(model, writes, instructions, note, provider=None):
    """Codex's config.toml. Codex starts in writes[0]: workspace-write lets it write there and in the others."""
    lines = [
        'approval_policy = "never"',
        'sandbox_mode = "workspace-write"',
        'web_search = "disabled"',
        "project_doc_max_bytes = 0",
        f"model_instructions_file = {toml(str(instructions))}" if instructions else "",
        f"developer_instructions = {toml(note)}",
        f"model = {toml(model)}" if model else "",
        'model_provider = "custom"' if provider else "",
        "check_for_update_on_startup = false",
        "allow_login_shell = false",   # commands keep the run's PATH (the adb shim first), no profile files
        "[history]", 'persistence = "none"',
        "[analytics]", "enabled = false",
        "[features]", "view_image = true", "apps = false", "memories = false", "plugins = false",
        "[agents]", "enabled = false",
        "[shell_environment_policy]", 'inherit = "all"', "ignore_default_excludes = false",
        f"exclude = {json.dumps(NOT_FOR_COMMANDS)}",
        "[sandbox_workspace_write]", "network_access = false", "exclude_tmpdir_env_var = true",
        "exclude_slash_tmp = true", f"writable_roots = {json.dumps([str(w) for w in writes[1:]])}",
    ]
    if provider:
        base_url, query_params, send_azure_header = provider
        lines.extend([
            "[model_providers.custom]",
            'name = "Custom"',
            f"base_url = {toml(base_url)}",
            'env_key = "CODEX_API_KEY"',
            'wire_api = "responses"',
            'env_http_headers = { "api-key" = "CODEX_API_KEY" }' if send_azure_header else "",
            f"query_params = {toml_inline_table(query_params)}" if query_params else "",
        ])
    return "\n".join(line for line in lines if line) + "\n"


def rules(commands):
    return "".join(f"prefix_rule(pattern={json.dumps(c)}, decision=\"allow\")\n" for c in commands)


def summary(events, model, stopped, code, errors, seconds):
    """One `claude -p --output-format json`-like result from Codex's events."""
    turns, last, failure, warning = 0, "", "", ""
    completed, turn_failed = False, False
    usage = {"input_tokens": 0, "cache_read_input_tokens": 0, "output_tokens": 0}
    for e in events:
        if not isinstance(e, dict):
            continue
        kind, item = e.get("type"), e.get("item") if isinstance(e.get("item"), dict) else {}
        if kind == "item.completed" and item.get("type") in TOOL_ITEMS:
            turns += 1
        elif kind == "item.completed" and item.get("type") == "agent_message":
            last = str(item.get("text") or "")
        elif kind == "turn.completed":
            completed = True
            u = e.get("usage") if isinstance(e.get("usage"), dict) else {}
            for mine, theirs in (("input_tokens", "input_tokens"), ("cache_read_input_tokens", "cached_input_tokens"),
                                 ("output_tokens", "output_tokens")):
                val = u.get(theirs)
                if isinstance(val, int) and not isinstance(val, bool):
                    usage[mine] += val
        elif kind in ("turn.failed", "error"):   # an `error` may be a retry: it fails the run only with no turn.completed
            raw_err = e.get("error")
            if isinstance(raw_err, dict):
                message = str(raw_err.get("message") or e.get("message") or "")
            elif isinstance(raw_err, str):
                message = raw_err or str(e.get("message") or "")
            else:
                message = str(e.get("message") or "")
            if kind == "turn.failed":
                turn_failed = True
                failure = message or failure
            else:
                warning = message or warning
    # Codex counts cached tokens inside input_tokens; Claude Code reports them apart
    usage["input_tokens"] = max(usage["input_tokens"] - usage["cache_read_input_tokens"], 0)
    if stopped:
        subtype = "error_max_turns"
    elif completed and not turn_failed and not failure and code == 0:
        subtype = "success"
    else:
        subtype = "error"
    err_tail = (errors or "")[-2000:]
    if turn_failed:
        result_text = failure or warning or err_tail or "Codex turn failed"
    else:
        result_text = failure or (warning if not completed else "") or last or err_tail
    name = model or "codex"
    return {"type": "result", "agent": "codex", "subtype": subtype, "is_error": subtype != "success",
            "num_turns": turns, "duration_ms": int(seconds * 1000), "result": result_text,
            "usage": usage,
            "modelUsage": {name: {"inputTokens": usage["input_tokens"], "outputTokens": usage["output_tokens"],
                                  "cacheReadInputTokens": usage["cache_read_input_tokens"]}}}


def run(args, out=sys.stdout):
    codex = shutil.which(args.codex)
    if not codex:
        raise SystemExit(f"codex_agent: {args.codex} is not on PATH (npm install -g @openai/codex)")
    raw_base = (args.base_url if args.base_url is not None else os.environ.get("LLM_BASE_URL") or "").strip()
    provider = None
    if raw_base:
        if not args.model:
            raise SystemExit("codex_agent: llm_base_url is set: pass --model <model or deployment name>")
        provider = provider_url(raw_base)
        key = os.environ.get("LLM_API_KEY") or os.environ.get("CODEX_API_KEY") or os.environ.get("OPENAI_API_KEY") or ""
        auth = ""
        if not key:
            raise SystemExit("codex_agent: llm_base_url is set, but the LLM_API_KEY secret is empty")
    else:
        key = os.environ.get("CODEX_API_KEY") or os.environ.get("OPENAI_API_KEY") or ""
        auth = os.environ.get("CODEX_AUTH_FILE") or ""
        if not key and not auth:
            raise SystemExit("codex_agent: no key: set the OPENAI_API_KEY secret (or CODEX_AUTH_FILE for a local run)")
    root = Path.cwd().resolve()
    commands, _, writes = grants(args.allowed, root)
    if not writes:
        raise SystemExit("codex_agent: no Write() grant in --allowed: the agent could not write its report")
    folders = [root / w for w in writes]
    for w in folders:
        w.mkdir(parents=True, exist_ok=True)
    note = CODEX_NOTE.format(root=root, write=writes[0],
                             commands="; ".join("`" + " ".join(c) + " ...`" for c in commands) or "none")
    home = Path(tempfile.mkdtemp(prefix="codex-home-"))
    events_file, signed_in = None, None
    events, stopped, done, start = [], False, 0, time.time()
    try:
        events_file = open(args.events, "w", encoding="utf-8") if args.events else None
        instructions = Path(args.system_prompt_file).resolve() if args.system_prompt_file else None
        (home / "config.toml").write_text(config(args.model, folders, instructions, note, provider), encoding="utf-8")
        (home / "rules").mkdir()
        (home / "rules" / "agent.rules").write_text(rules(commands), encoding="utf-8")
        if auth and not key:
            shutil.copyfile(os.path.expanduser(auth), home / "auth.json")
            os.chmod(home / "auth.json", 0o600)
            signed_in = (home / "auth.json").read_bytes()
        # Codex itself needs none of these: what it never gets, its commands cannot get either
        env = {k: v for k, v in os.environ.items()
               if k not in NOT_FOR_CODEX and k != "CODEX_AUTH_FILE"
               and not any(fnmatch.fnmatchcase(k.upper(), p) for p in NOT_FOR_COMMANDS)}
        env["CODEX_HOME"] = str(home)
        if key:
            env["CODEX_API_KEY"] = key
        cmd = [codex, "exec", "--json", "--ephemeral", "--skip-git-repo-check", "--color", "never",
               "--cd", str(folders[0]), args.prompt]
        # its own process group: stopping Codex also stops the commands it started
        proc = subprocess.Popen(cmd, env=env, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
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
            item = event.get("item")
            if event.get("type") == "item.completed" and isinstance(item, dict) and item.get("type") in TOOL_ITEMS:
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
        # Codex may have refreshed the sign-in: keep the new one, the old one may no longer work
        try:
            if signed_in is not None and (home / "auth.json").read_bytes() != signed_in:
                shutil.copyfile(home / "auth.json", os.path.expanduser(auth))
        except OSError:
            pass
        shutil.rmtree(home, ignore_errors=True)


def _signal(proc, sig):
    try:
        os.killpg(proc.pid, sig)
    except OSError:
        pass


def _drain(stream, into):
    t = threading.Thread(target=lambda: into.extend(stream), daemon=True)
    t.start()
    return t


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--prompt", required=True)
    ap.add_argument("--allowed", required=True, help="the Claude Code --allowedTools string of the run")
    ap.add_argument("--model", default="", help="Codex model; empty: Codex's default")
    ap.add_argument("--max-turns", type=int, default=400)
    ap.add_argument("--system-prompt-file", default=str(ROOT / "SYSTEM_PROMPT.md"))
    ap.add_argument("--events", help="where Codex's own events go (JSONL)")
    ap.add_argument("--base-url", default=None, help="OpenAI-compatible or Azure OpenAI Responses base URL")
    ap.add_argument("--codex", default="codex", help=argparse.SUPPRESS)
    result = run(ap.parse_args(argv))
    return 0 if result["subtype"] == "success" else 1


if __name__ == "__main__":
    sys.exit(main())
