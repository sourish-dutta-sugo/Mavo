"""The reliability ledger: the same runs repeated, read from the public logs of the run pages.

Usage:
  python3 scripts/reliability.py fetch <run id>...   # needs gh; adds or refreshes those runs
  python3 scripts/reliability.py history             # needs gh; conclusions of every run and job
  python3 scripts/reliability.py render [--check]    # offline; writes the tables of docs/reliability.md

Data: docs/runs/data/reliability.json. "runs" holds what each device job printed in its
public log: the agent's turns and cost, the first replay of its path, the replay series of
kept traces. Only counts, step numbers, stop types, persona names and trace ids are kept:
the reports stay encrypted. "groups" says which runs go in which table, with a label.
"history" holds the conclusion of every run and job of the workflows, attempts included.
render --check exits 1 when docs/reliability.md does not match the data (tests run it).
"""
import argparse
import json
import re
import statistics
import subprocess
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "docs" / "runs" / "data" / "reliability.json"
DOC = ROOT / "docs" / "reliability.md"
REPO = "pierridotite/mobile-agent-testers"
RUN_URL = "https://github.com/" + REPO + "/actions/runs/"
START, END = "<!-- reliability:start -->", "<!-- reliability:end -->"

STAMP = re.compile(r"^\d{4}-\d\d-\d\dT[\d:.]+Z ")
FINISHED = re.compile(r"^([\w.-]+): finished \((\d+) turns?, \$(\d+(?:\.\d+)?)\)")
FIRST = re.compile(
    r"^replay: (pass|stopped)"
    r"(?: at step (\d+) of (\d+) \((\w+)(?=[,)])"
    r"| \((\w+)(?=[,)])"
    r"|(, it took too long))?"
)
SERIES = re.compile(r"^replays: ([\w.-]+): (\d+) of (\d+) replays give what the trace recorded(?: \(([^)]*)\))?(.*)")
STOP_TOKEN = re.compile(r"^(\w+)(?:\s+at step [\w.-]+)?$")


def _parse_stops(tail):
    if "; stops:" not in tail:
        return []
    found = set()
    for part in tail.split("; stops:", 1)[1].split(","):
        m = STOP_TOKEN.match(part.strip())
        if m:
            found.add(m.group(1))
    return sorted(found)


def parse_log(text):
    """What one device job printed: agent turns and cost, first replay, replay series."""
    out = {"agent": False, "persona": None, "turns": None, "price_usd": None, "first_replay": None, "series": []}
    for raw in text.splitlines():
        line = STAMP.sub("", raw.strip())
        if line.startswith("Agent finished"):
            out["agent"] = True
        m = FINISHED.match(line)
        if m:
            out["agent"] = True
            out["persona"], out["turns"], out["price_usd"] = m.group(1), int(m.group(2)), float(m.group(3))
            continue
        m = FIRST.match(line)
        if m and out["first_replay"] is None:
            stop = m.group(4) or m.group(5) or ("timeout" if m.group(6) else None)
            out["first_replay"] = {"outcome": m.group(1), "step": int(m.group(2)) if m.group(2) else None,
                                   "of": int(m.group(3)) if m.group(3) else None, "stop": stop}
            continue
        m = SERIES.match(line)
        if m:
            counts = Counter()
            for part in (m.group(4) or "").split(","):
                n, _, word = part.strip().partition(" ")
                if n.isdigit():
                    counts[word] += int(n)
            out["series"].append({"trace": m.group(1), "given": int(m.group(2)), "of": int(m.group(3)),
                                  "fail": counts.get("FAIL", 0), "stops": _parse_stops(m.group(5))})
    return out


def gh(path, raw=False):
    try:
        done = subprocess.run(["gh", "api", path], stdout=subprocess.PIPE, stderr=subprocess.DEVNULL,
                              text=True, errors="replace", timeout=60, check=False)
    except (OSError, subprocess.TimeoutExpired):
        return None
    if done.returncode != 0:
        return None
    if raw:
        return done.stdout
    try:
        return json.loads(done.stdout)
    except ValueError:
        return None


def load():
    return json.loads(DATA.read_text(encoding="utf-8"))


def save(data):
    DATA.write_text(json.dumps(data, indent=1, ensure_ascii=False) + "\n", encoding="utf-8")


def fetch(data, run_ids):
    for rid in run_ids:
        run = gh(f"repos/{REPO}/actions/runs/{rid}")
        if not isinstance(run, dict):
            print(f"{rid}: not readable", file=sys.stderr)
            continue
        jobs = []
        page = 1
        while True:
            got = gh(f"repos/{REPO}/actions/runs/{rid}/jobs?filter=all&per_page=100&page={page}")
            if not got or not got.get("jobs"):
                break
            jobs += got["jobs"]
            page += 1
        latest = {}
        for job in jobs:
            name = job["name"]
            if not (name.startswith("android") or name.startswith("ios")):
                continue
            if name not in latest or job["run_attempt"] > latest[name]["run_attempt"]:
                latest[name] = job
        records = []
        for name, job in sorted(latest.items()):
            rec = {"job": job["id"], "platform": name.split(" ")[0], "attempt": job["run_attempt"], "conclusion": job["conclusion"]}
            if job["conclusion"] == "success":
                rec.update(parse_log(gh(f"repos/{REPO}/actions/jobs/{job['id']}/logs", raw=True) or ""))
            if rec.get("persona") is None:
                m = re.match(r"\w+ \(([\w.-]+)", name)
                rec["persona"] = m.group(1) if m else None
            records.append(rec)
        data["runs"][str(rid)] = {"created": run.get("created_at"), "head_sha": (run.get("head_sha") or "")[:7],
                                  "conclusion": run.get("conclusion"), "jobs": records}
        print(f"{rid}: {len(records)} device jobs")


def history(data):
    out = {}
    for wf in ("agent-testers.yml", "replay-check.yml"):
        runs, page = [], 1
        while True:
            got = gh(f"repos/{REPO}/actions/workflows/{wf}/runs?per_page=100&page={page}")
            if not got or not got.get("workflow_runs"):
                break
            runs += got["workflow_runs"]
            page += 1
        rows = []
        for run in runs:
            if run["status"] != "completed":
                continue
            jobs, page = [], 1
            while True:
                got = gh(f"repos/{REPO}/actions/runs/{run['id']}/jobs?filter=all&per_page=100&page={page}")
                if not got or not got.get("jobs"):
                    break
                jobs += got["jobs"]
                page += 1
            rows.append({"run": run["id"], "created": run["created_at"][:10], "conclusion": run["conclusion"],
                         "attempts": run["run_attempt"],
                         "jobs": [[j["name"].split(" ")[0], j["run_attempt"], j["conclusion"]] for j in jobs]})
        out[wf] = sorted(rows, key=lambda r: r["run"])
    data["history"] = out


def runs_of(data, ids):
    return [(rid, data["runs"][str(rid)]) for rid in ids if str(rid) in data["runs"]]


def link(rid):
    return f"[{rid}]({RUN_URL}{rid})"


def money(x):
    return f"${x:.2f}"


def pct(a, b):
    return f"{100 * a / b:.0f}%" if b else "n/a"


def table_series(data):
    rows = ["| Series | App and build | Traces | Replays | Gave what the trace recorded | False alarms on an unchanged app | Stops seen | Runs |",
            "|---|---|---|---|---|---|---|---|"]
    for g in data["groups"]["replay_series"]:
        given = total = fail = 0
        traces, stops = set(), Counter()
        for rid, run in runs_of(data, g["runs"]):
            for job in run["jobs"]:
                for s in job.get("series", []):
                    if g.get("traces") and s["trace"] not in g["traces"]:
                        continue
                    traces.add(s["trace"])
                    given += s["given"]
                    total += s["of"]
                    fail += s["fail"]
                    stops.update(s["stops"])
        rows.append(f"| {g['label']} | {g['app']} | {len(traces)} | {total} | {given} ({pct(given, total)}) | {fail} | "
                    f"{', '.join(sorted(stops)) or 'none'} | {', '.join(link(r) for r in g['runs'])} |")
    return rows


def table_first(data):
    rows = ["| Agents | App and build | Paths replayed once | Passed | Stopped on | Stop types | Model usage of the agents | Runs |",
            "|---|---|---|---|---|---|---|---|"]
    for g in data["groups"]["first_replay"]:
        n = passed = 0
        stops, steps, cost, agents = Counter(), [], 0.0, 0
        for rid, run in runs_of(data, g["runs"]):
            for job in run["jobs"]:
                if not job.get("agent"):
                    continue
                agents += 1
                cost += job.get("price_usd") or 0
                fr = job.get("first_replay")
                if not fr:
                    continue
                n += 1
                if fr["outcome"] == "pass":
                    passed += 1
                else:
                    stops[fr.get("stop") or "unknown"] += 1
                    if fr.get("step") is not None and fr.get("of") is not None:
                        steps.append(f"{fr['step']}/{fr['of']}")
        stop_text = ", ".join(f"{k} {v}" for k, v in stops.most_common()) or "none"
        rows.append(f"| {g['label']} | {g['app']} | {n} | {passed} ({pct(passed, n)}) | {', '.join(steps) or 'n/a'} | {stop_text} | "
                    f"{money(cost)} for {agents} | {', '.join(link(r) for r in g['runs'])} |")
    return rows


def table_check(data):
    rows = ["| Series | Runs | Reached the replay | Replay passed | Did not reach the replay | Why | Runs |",
            "|---|---|---|---|---|---|---|"]
    for g in data["groups"].get("replay_check", []):
        got = runs_of(data, g["runs"])
        reached = passed = 0
        for _, run in got:
            fr = [j["first_replay"] for j in run["jobs"] if j.get("first_replay")]
            if fr:
                reached += 1
                passed += sum(1 for f in fr if f["outcome"] == "pass") == len(fr)
        listed = ", ".join(link(r) for r, _ in got) if len(got) <= 4 else f"{len(got)} runs, listed in the data"
        rows.append(f"| {g['label']} | {len(got)} | {reached} | {passed} | {len(got) - reached} | {g.get('why', '') or 'none'} | {listed} |")
    return rows


def table_repeat(data):
    rows = ["| Repeat of | Run | Agents | Model usage | Per agent, median (min to max) | Turns, median (min to max) | First replay passed |",
            "|---|---|---|---|---|---|---|"]
    for g in data["groups"]["agent_repeat"]:
        for rid, run in runs_of(data, g["runs"]):
            jobs = [j for j in run["jobs"] if j.get("agent") and j.get("price_usd") is not None]
            if g.get("personas"):
                jobs = [j for j in jobs if j["persona"] in g["personas"]]
            costs = [j["price_usd"] for j in jobs]
            turns = [j["turns"] for j in jobs if j.get("turns") is not None]
            fr = [j["first_replay"] for j in jobs if j.get("first_replay")]
            ok = sum(1 for f in fr if f["outcome"] == "pass")
            if not jobs:
                continue
            turns_text = f"{statistics.median(turns):g} ({min(turns)} to {max(turns)})" if turns else "n/a"
            rows.append(f"| {g['label']} | {link(rid)} | {len(jobs)} | {money(sum(costs))} | "
                        f"{money(statistics.median(costs))} ({money(min(costs))} to {money(max(costs))}) | "
                        f"{turns_text} | {f'{ok} of {len(fr)}' if fr else 'not asked'} |")
    return rows


def table_cost(data):
    costs, turns = [], []
    for run in data["runs"].values():
        for job in run["jobs"]:
            if job.get("agent") and job.get("price_usd") is not None:
                costs.append(job["price_usd"])
                if job.get("turns") is not None:
                    turns.append(job["turns"])
    if not costs:
        return []
    costs.sort()
    p90 = statistics.quantiles(costs, n=10)[-1] if len(costs) >= 2 else costs[0]
    median_turns = f"{statistics.median(turns):g}" if turns else "n/a"
    return ["| Agents with a cost line | Median per agent | 90th percentile | Highest | Median turns | Total |",
            "|---|---|---|---|---|---|",
            f"| {len(costs)} | {money(statistics.median(costs))} | {money(p90)} | {money(costs[-1])} | {median_turns} | {money(sum(costs))} |"]


def table_history(data):
    rows = ["| Workflow | Runs | Runs that needed a second attempt | Build jobs failed | Device jobs | Device jobs failed | Device jobs cancelled |",
            "|---|---|---|---|---|---|---|"]
    for wf, runs in sorted(data.get("history", {}).items()):
        builds = [j for r in runs for j in r["jobs"] if j[0].startswith("build")]
        devices = [j for r in runs for j in r["jobs"] if j[0] in ("android", "ios", "web")]
        if wf == "replay-check.yml":
            devices = [j for r in runs for j in r["jobs"]]
        ran = [j for j in devices if j[2] != "skipped"]
        failed_builds = f"{sum(1 for j in builds if j[2] == 'failure')} of {sum(1 for j in builds if j[2] != 'skipped')}" if builds else "in the device job"
        rows.append(f"| `{wf}` | {len(runs)} | {sum(1 for r in runs if r['attempts'] > 1)} | {failed_builds} | {len(ran)} | "
                    f"{sum(1 for j in ran if j[2] == 'failure')} | {sum(1 for j in ran if j[2] == 'cancelled')} |")
    first = min((r["created"] for runs in data.get("history", {}).values() for r in runs), default="?")
    last = max((r["created"] for runs in data.get("history", {}).values() for r in runs), default="?")
    rows.append("")
    rows.append(f"From {first} to {last}, every attempt counted.")
    return rows


def render(data):
    parts = [START, "",
             "### 1. The same trace replayed again and again, no model", "", *table_series(data), "",
             "### 1b. A scripted tester on the demo app, then one replay (`replay-check.yml`)", "", *table_check(data), "",
             "### 2. The first replay of a path an agent just recorded", "", *table_first(data), "",
             "### 3. The same agent run, started again", "", *table_repeat(data), "",
             "### 4. What one agent costs, every run with a cost line", "", *table_cost(data), "",
             "### 5. Runner and environment failures", "", *table_history(data), "",
             END]
    return "\n".join(parts)


def write_doc(data, check):
    doc = DOC.read_text(encoding="utf-8")
    start = doc.find(START)
    end = doc.find(END, start + len(START)) if start != -1 else -1
    if start == -1 or end == -1:
        print(f"{DOC.name}: markers missing or out of order", file=sys.stderr)
        return 1
    new = doc[:start] + render(data) + doc[end + len(END):]
    if check:
        if new != doc:
            print(f"{DOC.name} does not match {DATA.name}: run python3 scripts/reliability.py render", file=sys.stderr)
            return 1
        print(f"{DOC.name} matches {DATA.name}")
        return 0
    DOC.write_text(new, encoding="utf-8")
    print(f"wrote {DOC.relative_to(ROOT)}")
    return 0


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    sub = p.add_subparsers(dest="cmd", required=True)
    f = sub.add_parser("fetch")
    f.add_argument("runs", nargs="+", type=int)
    sub.add_parser("history")
    r = sub.add_parser("render")
    r.add_argument("--check", action="store_true")
    a = p.parse_args(argv)
    data = load()
    if a.cmd == "fetch":
        fetch(data, a.runs)
        save(data)
        return 0
    if a.cmd == "history":
        history(data)
        save(data)
        return 0
    return write_doc(data, a.check)


if __name__ == "__main__":
    sys.exit(main())
