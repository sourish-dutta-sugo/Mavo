"""Who found each screen of a map: the robot with no model, or the agent called after it.

Usage: python3 scripts/map_stats.py <results dir of one persona> [--agent-output results/agent-output.json]
       [--haiku-output results/agent-output-haiku.json] [--new-by-agent]

Reads the robot's findings.json and screens (map-NN/), and the agent's (agent/), and writes
map-stats.json next to them: each screen with who found it first, the forms where the robot
stopped, the robot's time and taps, the agent's turns, time and cost, kept apart. With map=robot+haiku, Haiku's own try comes
first (--haiku-output) when the forms then went to a larger model. --new-by-agent only prints
how many screens the agent found that the robot had not, and writes nothing (run_agent.sh
uses it to decide whether a larger model is needed).
An agent screen counts as new when it matches no robot screen (the robot's measure).
Prints one line of counts only: the public log never names a screen.
"""
import argparse
import json
import math
import os
import stat
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
sys.path.insert(0, str(Path(__file__).resolve().parent / "android"))
from crawl import read_view, signature  # noqa: E402
from dashboard import similarity  # noqa: E402


def read(path):
    try:
        p = Path(path)
        if not stat.S_ISREG(p.lstat().st_mode):
            return None
        return json.loads(p.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None


def screen_xml(root, where):
    """Path to a regular (non-symlink) screen XML inside root, or None."""
    if not isinstance(where, str) or not where:
        return None
    rel = Path(f"{where}.xml")
    if rel.is_absolute() or rel.anchor or ".." in rel.parts:
        return None
    base = Path(root).resolve()
    path = base / rel
    try:
        if not stat.S_ISREG(path.lstat().st_mode):
            return None
        resolved = path.resolve()
    except (OSError, ValueError):
        return None
    if not resolved.is_relative_to(base):
        return None
    cur = path.parent
    while cur != base:
        try:
            if cur.is_symlink():
                return None
        except OSError:
            return None
        cur = cur.parent
    return resolved


def sig(xml):
    """The robot's signature of a saved screen: the names of its controls, read from their children too."""
    if xml is None:
        return set()
    path = Path(xml)
    try:
        if not stat.S_ISREG(path.lstat().st_mode):
            return set()
        _, fields, controls = read_view(path.read_text(encoding="utf-8", errors="replace"))
    except (OSError, ValueError):
        return set()
    return signature(fields, controls)


def signatures(folder):
    folder = Path(folder)
    try:
        if folder.is_symlink() or not folder.is_dir():
            return {}
    except OSError:
        return {}
    return {xml.stem: sig(screen_xml(folder, xml.stem)) for xml in sorted(folder.glob("[0-9]*.xml"))}


def run_cost(path):
    """Turns, cost and time of one `claude -p --output-format json` result, or None."""
    out = read(path) if path else None
    if isinstance(out, list):   # some versions print every message: the result comes last
        out = next((m for m in reversed(out) if isinstance(m, dict) and m.get("type") == "result"), None)
    if not isinstance(out, dict):
        return None
    return {k: out.get(k) for k in ("num_turns", "total_cost_usd", "duration_ms") if k in out} or None


def stats(results, agent_output=None, haiku_output=None):
    results = Path(results)
    robot = read(results / "findings.json")
    if not isinstance(robot, dict):
        robot = {}
    robot_screens = []
    found_list = robot.get("screens_found")
    for found in found_list if isinstance(found_list, list) else []:
        if not isinstance(found, dict):
            continue
        screens = found.get("screens")
        sigs = [sig(screen_xml(results, where)) for where in (screens if isinstance(screens, list) else [])]
        robot_screens.append({"name": found.get("name"), "found_by": "robot", "signatures": [s for s in sigs if s]})
    agent = read(results / "agent" / "findings.json")
    agent_screens = []
    if isinstance(agent, dict):
        sigs = signatures(results / "agent")
        agent_found = agent.get("screens_found")
        for found in agent_found if isinstance(agent_found, list) else []:
            if not isinstance(found, dict):
                continue
            screens = found.get("screens")
            mine = [sigs[n] for n in (screens if isinstance(screens, list) else []) if isinstance(n, str) and sigs.get(n)]
            known = any(similarity(a, b) >= 0.6 for a in mine for r in robot_screens for b in r["signatures"])
            if mine and not known:
                agent_screens.append({"name": found.get("name"), "found_by": "agent"})
    agent_run = run_cost(agent_output) if isinstance(agent, dict) else None
    blocked = robot.get("blocked")
    result = {
        "screens": [{"name": s["name"], "found_by": s["found_by"]} for s in robot_screens] + agent_screens,
        "blocked": [b.get("name") for b in blocked if isinstance(b, dict)] if isinstance(blocked, list) else [],
        "robot": {"seconds": robot.get("seconds"), "taps": robot.get("taps"), "starts": robot.get("starts"),
                  "finished": robot.get("finished")},
        "agent": agent_run,
    }
    haiku = run_cost(haiku_output)
    if haiku:
        result["haiku_first"] = haiku
    return result


def _is_finite_cost(value):
    return isinstance(value, (int, float)) and not isinstance(value, bool) and math.isfinite(value)


def _write_json_atomic(path, data):
    path = Path(path)
    payload = json.dumps(data, indent=2, ensure_ascii=False) + "\n"
    tmp_name = None
    try:
        with tempfile.NamedTemporaryFile(
            mode="w",
            encoding="utf-8",
            dir=path.parent,
            prefix=f".{path.name}.",
            suffix=".tmp",
            delete=False,
        ) as f:
            tmp_name = f.name
            f.write(payload)
        os.replace(tmp_name, path)
        tmp_name = None
    finally:
        if tmp_name is not None:
            try:
                os.unlink(tmp_name)
            except OSError:
                pass


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("results")
    parser.add_argument("--agent-output")
    parser.add_argument("--haiku-output")
    parser.add_argument("--new-by-agent", action="store_true")
    args = parser.parse_args(argv)
    result = stats(args.results, args.agent_output, args.haiku_output)
    if args.new_by_agent:
        print(sum(1 for s in result["screens"] if s["found_by"] == "agent"))
        return 0
    _write_json_atomic(Path(args.results) / "map-stats.json", result)
    by = lambda who: sum(1 for s in result["screens"] if s["found_by"] == who)
    line = f"map stats: {by('robot')} screens by the robot in {result['robot']['seconds']} s, {len(result['blocked'])} forms handed over"
    if result["agent"]:
        a = result["agent"]
        line += f", {by('agent')} more by the agent in {a.get('num_turns')} turns"
        if _is_finite_cost(a.get("total_cost_usd")):
            line += f" (${a['total_cost_usd']:.2f})"
    h = result.get("haiku_first")
    if h:
        line += f", after Haiku tried first in {h.get('num_turns')} turns"
        if _is_finite_cost(h.get("total_cost_usd")):
            line += f" (${h['total_cost_usd']:.2f})"
    print(line)
    return 0


if __name__ == "__main__":
    sys.exit(main())
