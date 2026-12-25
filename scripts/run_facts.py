"""What a tester's run proves with no opinion of the model: how the agent ended, and what the app did.

Usage:
  python3 scripts/run_facts.py results/<persona> --persona ID --platform android|ios|web [--app-id ID]
  python3 scripts/run_facts.py --check "crash, replay"      the words of FAIL_ON are known

Reads what the tools noted (scripts/progress.py), how the agent's command ended
(scripts/agent_status.py) and the replays of kept traces (replays.json, scripts/replay_set.py).
Writes facts.json in the results, and prints one line of counts: no text of the app.

How the agent did, first that fits, so that a lost agent is not read as a bug of the app:
  model api      the model could not be used (key, credit, limit, overload) or gave no answer
  no screen      no screenshot, or half of them or more could not be read: the phone, not the app
  stuck          four screenshots or more, all of the same screen: nothing it did had an effect
  looped         stopped after too many screenshots with nothing new (LOOP_LIMIT)
  out of budget  stopped by MAX_BUDGET_USD
  out of turns   used all its turns
  no report      finished without a findings.json that can be read
  ok

FAIL_ON decides the exit code. Empty, the default: always 0, a run only warns. Else 3 when one of
its words is true. No word reads what a model wrote:
  crash    the system logged a crash of the app, or that it does not respond
  replay   a kept trace (replay_traces) gave what it recorded in none of its replays
  agent    the agent did not do its work ("model api", "no screen" or "stuck"): the run tested nothing
"""
import argparse
import json
import os
import re
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import agent_status  # noqa: E402
import ecr_trace  # noqa: E402
import progress  # noqa: E402

SCHEMA = "mat.run-facts/0"
FAILED = 3
POLICIES = ("crash", "replay", "agent")
NOT_A_RESULT = ("timeout", "not_run", None)   # the tools gave no result: says nothing of the app


def policy(raw):
    """(the known words of FAIL_ON, the unknown ones)."""
    asked = [w for w in re.split(r"[\s,]+", (raw or "").strip().lower()) if w and w not in ("none", "warn")]
    return [w for w in asked if w in POLICIES], [w for w in asked if w not in POLICIES]


def last_look(app_id):
    """Crashes the system logged after the last screenshot (Android)."""
    try:
        done = subprocess.run(["adb", "logcat", "-d", "-b", "crash,main,system", "AndroidRuntime:E", "DEBUG:F", "ActivityManager:E", "*:S"],
                              capture_output=True, text=True, errors="replace", timeout=60, check=False)
        return progress.android_problems(done.stdout, app_id)
    except (OSError, subprocess.TimeoutExpired):
        return []


def broken_traces(results):
    """(kept traces replayed, those that gave what they recorded in none of their replays)."""
    try:
        traces = json.loads((results / "replays.json").read_text(encoding="utf-8"))["traces"]
    except (OSError, ValueError, KeyError, TypeError):
        return 0, 0
    judged = broken = 0
    for trace in traces if isinstance(traces, list) else []:
        if not isinstance(trace, dict):
            continue
        replays = trace.get("replays")
        outcomes = [r.get("outcome") for r in replays if isinstance(r, dict)] if isinstance(replays, list) else []
        outcomes = [o for o in outcomes if o not in NOT_A_RESULT]
        if outcomes:
            judged += 1
            broken += trace.get("recorded") not in outcomes
    return judged, broken


def has_report(results):
    path = results / "findings.json"
    try:
        return not path.is_symlink() and isinstance(json.loads(path.read_text(encoding="utf-8")), dict)
    except (OSError, ValueError):
        return False


def ended(status, notes, stopped, report):
    unread = sum(1 for n in notes if not n.get("state"))
    if status in agent_status.PROBLEMS and status != "max_budget":
        return "model api"
    if not notes or 2 * unread >= len(notes):
        return "no screen"
    if len(notes) >= 4 and len({n["state"] for n in notes if n.get("state")}) == 1:
        return "stuck"
    if stopped:
        return "looped"
    if status == "max_budget":
        return "out of budget"
    if status == "max_turns":
        return "out of turns"
    return "ok" if report else "no report"


def build(results, persona, platform, notes, status, details, late=()):
    states = [n.get("state") for n in notes]
    since, longest = progress.longest_without_new(states)
    most = progress.limit()
    problems, seen = [], set()
    for n in notes + [{"nn": None, "problems": list(late)}]:
        for p in n.get("problems") if isinstance(n.get("problems"), list) else []:
            if isinstance(p, dict) and p.get("id") not in seen:   # one crash stays in the log of several looks
                seen.add(p.get("id"))
                problems.append({"kind": p.get("kind"), "screen": n.get("nn")})
    judged, broken = broken_traces(results)
    facts = {"schema": SCHEMA, "persona": persona, "platform": platform,
             "agent": {"ended": ended(status, notes, bool(most) and since >= most, has_report(results)) if status else None,
                       "status": status, "turns": details.get("num_turns"), "costUsd": details.get("total_cost_usd")},
             "screens": {"taken": len(notes), "distinct": len({s for s in states if s}), "unread": sum(1 for s in states if not s),
                         "longestWithNothingNew": longest,
                         "actionsWithNoEffect": sum(1 for a, b in zip(states, states[1:]) if a and a == b)},
             "app": {"crashes": sum(p["kind"] == "crash" for p in problems),
                     "notResponding": sum(p["kind"] == "not_responding" for p in problems), "problems": problems},
             "keptTraces": {"replayed": judged, "broken": broken}}
    return facts


def reasons(facts, words):
    """Why this run fails under these words of FAIL_ON."""
    found = []
    app, kept = facts["app"], facts["keptTraces"]
    if "crash" in words and app["crashes"] + app["notResponding"]:
        found.append("the app crashed" if app["crashes"] else "the app stopped responding")
    if "replay" in words and kept["broken"]:
        found.append(f"{kept['broken']} of {kept['replayed']} kept traces never replayed as recorded")
    if "agent" in words and facts["agent"]["ended"] in ("model api", "no screen", "stuck"):
        found.append(f"the agent did not test the app ({facts['agent']['ended']})")
    return found


def line_of(facts):
    screens, app, kept = facts["screens"], facts["app"], facts["keptTraces"]
    parts = []
    if facts["agent"]["ended"]:
        parts.append(f"agent {facts['agent']['ended']}")
        parts.append(f"{screens['taken']} screenshots, {screens['distinct']} different, {screens['actionsWithNoEffect']} times nothing moved")
    if facts["platform"] != "web":   # nothing logs the crash of a page
        parts.append(f"{app['crashes']} crashes, {app['notResponding']} times not responding")
    if kept["replayed"]:
        parts.append(f"{kept['broken']} of {kept['replayed']} kept traces broken")
    return "; ".join(parts) or "nothing to say"


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("results", nargs="?")
    parser.add_argument("--persona", default="")
    parser.add_argument("--platform", choices=("android", "ios", "web"), default="android")
    parser.add_argument("--app-id", default="")
    parser.add_argument("--agent-output", help="what the agent's command printed; none when no agent ran")
    parser.add_argument("--agent-errors", default="")
    parser.add_argument("--robot-notes", default="", help="notes of the map maker's robot: only the crashes it met count")
    parser.add_argument("--check")
    args = parser.parse_args(argv)
    if args.check is not None:
        _, unknown = policy(args.check)
        if unknown:   # a typing error here would leave a gate open with nobody knowing
            print(f"::error title=FAIL_ON::{len(unknown)} unknown word(s): use {', '.join(POLICIES)}, or leave it empty to only warn")
        return 1 if unknown else 0
    if not args.results:
        parser.error("results is needed")
    results = Path(args.results)
    results.mkdir(parents=True, exist_ok=True)
    log = os.environ.get("PROGRESS_LOG")
    notes = progress.read(log) if log else []
    status, details = agent_status.classify(args.agent_output, args.agent_errors) if args.agent_output else (None, {})
    late = last_look(args.app_id) if args.platform == "android" and args.agent_output else []
    if args.robot_notes and args.robot_notes != log:
        late += [p for n in progress.read(args.robot_notes) for p in n.get("problems") or []]
    persona = re.sub(r"[^\w.-]", "", args.persona)
    facts = build(results, persona, args.platform, notes, status, details, late)
    ecr_trace._write_text_atomic(results / "facts.json", json.dumps(facts, indent=2) + "\n")
    if notes:
        ecr_trace._write_text_atomic(results / "progress.jsonl", "".join(json.dumps(n, ensure_ascii=False) + "\n" for n in notes))
    line = f"{persona}: {line_of(facts)}"
    print(f"facts: {line}")
    words, unknown = policy(os.environ.get("FAIL_ON"))
    why = reasons(facts, words) + (["FAIL_ON has an unknown word"] if unknown else [])
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary and os.environ.get("GITHUB_ACTIONS") == "true":
        with open(summary, "a", encoding="utf-8") as f:
            f.write(f"Facts {line}\n" + (f"Failed by FAIL_ON: {'; '.join(why)}\n" if why else ""))
    if why:
        print(f"::error title={persona} failed by FAIL_ON::{'; '.join(why)}")
        return FAILED
    if reasons(facts, POLICIES):
        print(f"::warning title={persona}::{'; '.join(reasons(facts, POLICIES))}. The run stays green: FAIL_ON is not set for this")
    return 0


if __name__ == "__main__":
    sys.exit(main())
