"""What every turn of an agent sends before its history, and how much of it is Claude Code's own (issue #43).

Usage: python3 scripts/request_size.py [--model sonnet] [--json out.json] [--agent-output results/agent-output.json]
       [--claude-code-defaults]

Runs `claude -p` once with the agents' tools and system prompt (from scripts/llm_env.sh) against a
stand-in for the API on 127.0.0.1, records the request Claude Code sends and prints the size of each
part: our system prompt, Claude Code's own lines, each tool, the opening prompt and the reminders
Claude Code adds. No model is called and no key is needed: the stand-in answers "OK" and the run
stops. Claude Code gets a throwaway HOME and config folder and runs in an empty folder, like on a
fresh runner, so nothing of your own setup (CLAUDE.md, plugins, MCP servers) is counted.

--claude-code-defaults measures what the agents sent before 3d64a47 and #79: Claude Code's own
system prompt and all its tools (no --tools, no --system-prompt).

Sizes are characters of the JSON sent, and tokens estimated at 4 characters a token: Claude's own
count differs a little, the shares do not.

With --agent-output, also reads the token counts of a real run (the JSON `claude -p --output-format
json` printed) and says how much of an average turn that fixed part is. Prints counts only, like
scripts/agent_status.py: the public log never shows a prompt or a report.
"""
import argparse
import http.server
import json
import os
import shutil
import subprocess
import sys
import tempfile
import threading
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CHARS_PER_TOKEN = 4
# The android prompt of scripts/android/run_agent.sh, with example values: the other platforms differ by a few words
PROMPT = ("Read AGENT_BRIEF.md and personas.json, then do the mission until the final report. PERSONA=anna "
          "PLATFORM=android APP_ID=com.example.app. Device: Pixel, text size large, theme light, language en-US. "
          "Report anything that does not fit this screen (cut text, off-screen buttons, broken layout).")


class Stub(http.server.BaseHTTPRequestHandler):
    """Records every POST body in server.requests and answers like the Messages API: one "OK" and end_turn."""

    def log_message(self, *args):
        pass

    def do_POST(self):
        try:
            length = max(0, int(self.headers.get("content-length") or 0))
        except ValueError:
            length = 0
        raw = self.rfile.read(length) if length else b""
        try:
            parsed = json.loads(raw or b"{}")
        except ValueError:
            parsed = {}
        body = parsed if isinstance(parsed, dict) else {}
        self.server.requests.append((self.path, body))
        if "count_tokens" in self.path:
            return self.send_json({"input_tokens": 1})
        message = {"id": "msg_stub", "type": "message", "role": "assistant", "model": body.get("model", "stub"),
                   "content": [], "stop_reason": None, "stop_sequence": None,
                   "usage": {"input_tokens": 1, "output_tokens": 1}}
        if not body.get("stream"):
            message.update(content=[{"type": "text", "text": "OK"}], stop_reason="end_turn")
            return self.send_json(message)
        events = [
            ("message_start", {"type": "message_start", "message": message}),
            ("content_block_start", {"type": "content_block_start", "index": 0,
                                     "content_block": {"type": "text", "text": ""}}),
            ("content_block_delta", {"type": "content_block_delta", "index": 0,
                                     "delta": {"type": "text_delta", "text": "OK"}}),
            ("content_block_stop", {"type": "content_block_stop", "index": 0}),
            ("message_delta", {"type": "message_delta", "delta": {"stop_reason": "end_turn", "stop_sequence": None},
                               "usage": {"output_tokens": 1}}),
            ("message_stop", {"type": "message_stop"}),
        ]
        self.send_response(200)
        self.send_header("content-type", "text/event-stream")
        self.end_headers()
        for name, data in events:
            self.wfile.write(f"event: {name}\ndata: {json.dumps(data)}\n\n".encode())

    def do_GET(self):
        self.send_json({})

    def send_json(self, data):
        raw = json.dumps(data).encode()
        self.send_response(200)
        self.send_header("content-type", "application/json")
        self.send_header("content-length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)


def agent_settings():
    """(tools, system prompt) exactly as scripts/llm_env.sh gives them to the agents."""
    script = 'source "$1" >/dev/null || exit 3; printf "%s\\0%s" "$AGENT_TOOLS" "$AGENT_SYSTEM_PROMPT"'
    env = {k: v for k, v in os.environ.items() if not k.startswith(("LLM_", "AGENT_"))}
    out = subprocess.run(
        ["bash", "-c", script, "_", str(ROOT / "scripts/llm_env.sh")],
        env=env, capture_output=True, text=True,
    )
    if out.returncode != 0 or "\0" not in out.stdout:
        raise SystemExit("request_size: scripts/llm_env.sh did not give the agents' tools and system prompt")
    tools, system_prompt = out.stdout.split("\0", 1)
    return tools, system_prompt


def record(claude, model, tools, system_prompt, timeout=120):
    """The bodies Claude Code POSTed to the stand-in during one `claude -p` run, and its version.

    tools and system_prompt None: Claude Code's own defaults (no --tools, no --system-prompt)."""
    server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Stub)
    server.requests = []
    threading.Thread(target=server.serve_forever, daemon=True).start()
    tmp = Path(tempfile.mkdtemp(prefix="request-size-"))
    try:
        for d in ("home", "config", "work"):
            (tmp / d).mkdir()
        env = {"PATH": os.environ.get("PATH", ""), "HOME": str(tmp / "home"), "TERM": "dumb",
               "CLAUDE_CONFIG_DIR": str(tmp / "config"),
               "ANTHROPIC_BASE_URL": f"http://127.0.0.1:{server.server_port}",
               "ANTHROPIC_API_KEY": "stand-in-not-a-key",
               "CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC": "1", "FORCE_PROMPT_CACHING_5M": "1"}
        cmd = [claude, "-p", PROMPT, "--model", model, "--max-turns", "1", "--output-format", "json"]
        if tools is not None:
            cmd += ["--tools", tools, "--system-prompt", system_prompt]
        try:
            run = subprocess.run(cmd, cwd=tmp / "work", env=env, stdin=subprocess.DEVNULL,
                                 capture_output=True, text=True, timeout=timeout)
        except subprocess.TimeoutExpired:
            raise SystemExit(f"request_size: claude did not stop within {timeout} s")
        try:
            version = subprocess.run([claude, "--version"], env=env, capture_output=True, text=True,
                                     stdin=subprocess.DEVNULL, timeout=30).stdout.split(" ")[0].strip() or "unknown"
        except subprocess.TimeoutExpired:
            version = "unknown"
        return [b for p, b in server.requests if p.split("?")[0].endswith("/v1/messages")], version, run.returncode
    finally:
        server.shutdown()
        server.server_close()
        shutil.rmtree(tmp, ignore_errors=True)


def size(value):
    return len(value) if isinstance(value, str) else len(json.dumps(value, ensure_ascii=False))


def blocks(content):
    if isinstance(content, str):
        return [{"type": "text", "text": content}]
    return content if isinstance(content, list) else []


def parts(body, system_prompt):
    """[(part, owner, characters)] of one request; owner is "ours" or "claude_code"."""
    if not isinstance(body, dict):
        return []
    out = []
    for block in blocks(body.get("system")):
        if not isinstance(block, dict):
            continue
        raw_text = block.get("text")
        text = raw_text if isinstance(raw_text, str) else ""
        if system_prompt and text.strip() == system_prompt.strip():
            out.append(("system: SYSTEM_PROMPT.md", "ours", size(text)))
        else:
            out.append(("system: Claude Code's own lines", "claude_code", size(text)))
    tools = body.get("tools")
    for tool in tools if isinstance(tools, list) else []:
        if not isinstance(tool, dict):
            continue
        out.append((f"tool: {tool.get('name', '?')}", "claude_code", size(tool)))
    messages = body.get("messages")
    for message in messages if isinstance(messages, list) else []:
        if not isinstance(message, dict):
            continue
        for block in blocks(message.get("content")):
            if not isinstance(block, dict):
                continue
            raw_text = block.get("text") if block.get("type") == "text" else ""
            text = raw_text if isinstance(raw_text, str) else ""
            if text.strip() == PROMPT:
                out.append(("message: the opening prompt", "ours", size(text)))
            else:
                out.append(("message: Claude Code's reminders", "claude_code", size(block if not text else text)))
    merged = {}
    for name, owner, chars in out:   # one row per part: several reminders become one
        merged[(name, owner)] = merged.get((name, owner), 0) + chars
    return [(name, owner, chars) for (name, owner), chars in merged.items()]


def _is_int(value):
    return isinstance(value, int) and not isinstance(value, bool)


def run_tokens(path):
    """(turns, prompt tokens summed over the turns) of a `claude -p --output-format json` result, or None."""
    try:
        data = json.loads(Path(path).read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None
    if isinstance(data, list):
        data = next((m for m in reversed(data) if isinstance(m, dict) and m.get("type") == "result"), None)
    usage = data.get("usage") if isinstance(data, dict) else None
    turns = data.get("num_turns") if isinstance(data, dict) else None
    if not isinstance(usage, dict) or not _is_int(turns) or turns <= 0:
        return None
    keys = ("input_tokens", "cache_read_input_tokens", "cache_creation_input_tokens")
    if not all(_is_int(usage.get(k, 0)) for k in keys):
        return None
    return turns, sum(usage.get(k, 0) for k in keys)


def tokens(chars):
    return round(chars / CHARS_PER_TOKEN)


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--model", default="sonnet", help="model name Claude Code puts in the request (default: sonnet)")
    ap.add_argument("--claude", default="claude", help="the Claude Code command (default: claude)")
    ap.add_argument("--json", help="also write the sizes to this JSON file")
    ap.add_argument("--claude-code-defaults", action="store_true",
                    help="measure Claude Code's own system prompt and tools, as the agents had before 3d64a47 and #79")
    ap.add_argument("--agent-output", help="a run's results/agent-output.json, to compare with a real turn")
    args = ap.parse_args(argv)

    claude = shutil.which(args.claude)
    if not claude:
        raise SystemExit(f"request_size: {args.claude} is not on PATH (npm install -g @anthropic-ai/claude-code)")
    tools, system_prompt = agent_settings()
    if args.claude_code_defaults:
        tools = system_prompt = None
    bodies, version, code = record(claude, args.model, tools, system_prompt)
    bodies = [b for b in bodies if b.get("messages")]
    if not bodies:
        raise SystemExit(f"request_size: Claude Code sent no request to the stand-in (exit code {code})")
    body = max(bodies, key=size)   # the agent's own request, not a small side one
    rows = parts(body, system_prompt)
    total = sum(c for _, _, c in rows)
    own = sum(c for _, o, c in rows if o == "claude_code")

    setup = "Claude Code's defaults" if tools is None else f"tools {tools}"
    print(f"Claude Code {version}, {setup}: what every turn sends before the run's history")
    for name, owner, chars in rows:
        print(f"  {name:<36} {chars:>7,} chars  ~{tokens(chars):>6,} tokens")
    print(f"  {'total':<36} {total:>7,} chars  ~{tokens(total):>6,} tokens")
    print(f"Claude Code's own: ~{tokens(own):,} tokens ({own * 100 // max(total, 1)}% of that part); "
          f"ours (SYSTEM_PROMPT.md and the opening prompt): ~{tokens(total - own):,}")

    result = {"claude_code": version, "model": body.get("model"),
              "tools": [t.get("name") for t in (body.get("tools") if isinstance(body.get("tools"), list) else []) if isinstance(t, dict)],
              "setup": "claude_code_defaults" if tools is None else "agents",
              "chars_per_token": CHARS_PER_TOKEN,
              "parts": [{"part": n, "owner": o, "chars": c, "tokens_estimate": tokens(c)} for n, o, c in rows],
              "fixed_tokens_estimate": tokens(total), "claude_code_tokens_estimate": tokens(own)}
    if args.agent_output:
        run = run_tokens(args.agent_output)
        if run is None:
            print("A real turn: no token counts in that file")
        else:
            turns, prompt_tokens = run
            per_turn = prompt_tokens // turns
            print(f"A real turn: {per_turn:,} prompt tokens on average over {turns} turns; the fixed part is "
                  f"{tokens(total) * 100 // max(per_turn, 1)}% of it, Claude Code's own "
                  f"{tokens(own) * 100 // max(per_turn, 1)}%, the run's history the rest")
            result.update(run_turns=turns, run_prompt_tokens_per_turn=per_turn)
    if args.json:
        Path(args.json).write_text(json.dumps(result, indent=1) + "\n", encoding="utf-8")
    return 0


if __name__ == "__main__":
    sys.exit(main())
