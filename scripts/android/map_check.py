"""Checks on a real phone that the robot of scripts/android/crawl.py maps Tiny Todo (demo-app).

Usage: python3 scripts/android/map_check.py <results dir> --ecr <checkout of explore-compile-replay>

The robot must find the two screens of the app (the sign-up form, which it has to fill
to pass, and the list of tasks), must not delete a task, and each start of the app it
wrote as a trace must replay with no model. Exits 1 otherwise.
Everything is printed: the demo app holds no data and the values typed are made up.
Run by .github/workflows/map-check.yml, with no model and no secret.
"""
import argparse
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
APP_ID = "com.example.tinytodo"
TASK_TEXT = "Call the plumber"


def _safe_xml_path(results_root, where):
    if not isinstance(where, str) or not where:
        return None
    rel_name = where if where.endswith(".xml") else f"{where}.xml"
    rel = Path(rel_name)
    if rel.is_absolute() or rel.drive or ".." in rel.parts:
        return None
    cur = results_root
    for part in rel.parts:
        cur = cur / part
        if cur.is_symlink():
            return None
    try:
        resolved = cur.resolve()
    except OSError:
        return None
    if not resolved.is_relative_to(results_root) or not resolved.is_file():
        return None
    return resolved


def tasks_preserved(results, summary):
    """Return True if every Tasks-screen XML under results still shows TASK_TEXT."""
    results_root = Path(results).resolve()
    task_xmls = []
    seen = set()
    for entry in summary.get("screens_found") or []:
        if not isinstance(entry, dict):
            continue
        name = entry.get("name")
        if not isinstance(name, str) or "tasks" not in name.lower():
            continue
        for where in entry.get("screens") or []:
            path = _safe_xml_path(results_root, where)
            if path is not None and path not in seen:
                seen.add(path)
                task_xmls.append(path)
    if not task_xmls:
        for path in sorted(results_root.glob("map-*/[0-9]*.xml")):
            if path.is_symlink() or path.parent.is_symlink():
                continue
            try:
                resolved = path.resolve()
            except OSError:
                continue
            if not resolved.is_relative_to(results_root) or not resolved.is_file():
                continue
            if "Your tasks" in resolved.read_text(encoding="utf-8", errors="replace"):
                task_xmls.append(resolved)
    if not task_xmls:
        return True
    return all(TASK_TEXT in p.read_text(encoding="utf-8", errors="replace") for p in task_xmls)


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("results")
    parser.add_argument("--ecr", required=True)
    args = parser.parse_args(argv)
    results = Path(args.results)
    subprocess.run([sys.executable, "scripts/android/crawl.py", str(results), "--app-id", APP_ID, "--persona", "anna",
                    "--taps", "60", "--minutes", "10"], cwd=ROOT, check=False)
    problems = []
    try:
        summary = json.loads((results / "findings.json").read_text(encoding="utf-8"))
    except (OSError, ValueError):
        sys.exit("check: the robot wrote no findings.json")
    print((results / "report.md").read_text(encoding="utf-8"))
    names = [s["name"] for s in summary["screens_found"]]
    if not any("account" in n.lower() for n in names):
        problems.append("the sign-up form is not on the map")
    if not any("tasks" in n.lower() for n in names):
        problems.append("the list of tasks is not on the map: the robot did not pass the sign-up form")
    if len(names) != 2:
        problems.append(f"Tiny Todo has two screens, the robot found {len(names)}")
    if summary["blocked"]:
        problems.append("the robot says it could not pass a form")
    if any("tasks" in n.lower() for n in names) and not tasks_preserved(results, summary):
        problems.append('a task was deleted ("x" must never be tapped)')
    traces = sorted(results.glob("map-*/trace.json"))
    if not traces:
        problems.append("no trace was written")
    for trace in traces:
        steps = json.loads(trace.read_text(encoding="utf-8"))["steps"]
        print(f"{trace.parent.name}: {len(steps)} steps")
        for step in steps:
            print(f"  {step['id']}: {json.dumps(step['action'], ensure_ascii=False)}")
        done = subprocess.run([sys.executable, "scripts/ecr_replay.py", str(trace.parent), "--ecr", str(Path(args.ecr).resolve())],
                              cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, check=False)
        print(done.stdout.strip())
        try:
            status = json.loads((trace.parent / "replay.json").read_text(encoding="utf-8")).get("status")
        except (OSError, ValueError):
            status = "no result"
        if status != "pass":
            problems.append(f"the path of {trace.parent.name} did not replay ({status})")
            try:
                print((trace.parent / "replay.txt").read_text(encoding="utf-8")[-4000:])
            except OSError:
                pass
    for problem in problems:
        print(f"check: {problem}")
    print("check: FAILED" if problems else f"check: ok, {len(names)} screens mapped with {summary['taps']} taps, "
          f"{len(traces)} paths replayed with no model")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
