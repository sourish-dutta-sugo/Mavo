"""After an agent run: did the agent reach the goal of each trace kept for this persona?

Usage: python3 scripts/goal_check.py <results dir of one persona> --persona ID --app-id ID [--traces traces]

The traces kept in the repository for this persona and this app (<traces>/<any>/<persona>/*.trace.json,
whose launchApp names the app) each end on a screen that their checks name. The goal of a trace is
that screen: the texts of the `visible` checks of its last step that has some. The agent reached it
when one of the screen trees saved during the run (scripts/android/screen.py) shows all those texts,
each as the whole text of one element (spaces and line breaks counted as one space).

Prints one public line per trace: its id, the step of its goal, and reached or not. No text of the app.
Never fails the run.
"""
import argparse
import json
import re
import stat
import sys
from pathlib import Path

import ecr_trace

SAFE = re.compile(r"[^\w.-]")


def _is_safe_file(path, root, base=None):
    """True when path is a regular file (not a symlink) contained within root."""
    try:
        if not stat.S_ISREG(path.lstat().st_mode):
            return False
        if base is not None:
            cur = base
            for part in path.relative_to(base).parts[:-1]:
                cur = cur / part
                if stat.S_ISLNK(cur.lstat().st_mode):
                    return False
        return path.resolve(strict=True).is_relative_to(root)
    except (OSError, ValueError):
        return False


def squeezed(text):
    return re.sub(r"\s+", " ", text or "").strip()


def goal_of(trace):
    """(step id, texts) of the last step with visible checks by text, or None."""
    if not isinstance(trace, dict):
        return None
    steps = trace.get("steps")
    if not isinstance(steps, list):
        return None
    for step in reversed([s for s in steps if isinstance(s, dict)]):
        checkpoints = step.get("checkpoints")
        if not isinstance(checkpoints, list):
            continue
        texts = []
        for c in checkpoints:
            if not isinstance(c, dict):
                continue
            check = c.get("check")
            if not isinstance(check, dict) or check.get("kind") != "visible":
                continue
            target = check.get("target")
            if isinstance(target, dict) and isinstance(target.get("text"), str):
                texts.append(squeezed(target["text"]))
        if texts:
            return str(step.get("id")), texts
    return None


def texts_of(path):
    """Whole texts of the elements of one saved screen tree."""
    try:
        if not stat.S_ISREG(Path(path).lstat().st_mode):
            return set()
    except OSError:
        return set()
    root = ecr_trace.parse_screen_xml(path)
    if root is None:
        return set()
    found = set()
    for node in root.iter("node"):
        for key in ("text", "content-desc"):
            text = squeezed(node.get(key))
            if text:
                found.add(text)
    return found


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("results")
    parser.add_argument("--persona", required=True)
    parser.add_argument("--app-id", required=True)
    parser.add_argument("--traces", default="traces")
    args = parser.parse_args(argv)
    persona = SAFE.sub("", args.persona)
    if persona in ("", ".", ".."):
        return 0
    traces_dir = Path(args.traces)
    traces_root = traces_dir.resolve()
    traces = []
    for path in sorted(traces_dir.glob(f"*/{persona}/*.trace.json")):
        if not _is_safe_file(path, traces_root, traces_dir):
            continue
        try:
            trace = json.loads(path.read_text(encoding="utf-8"))
            if not isinstance(trace, dict):
                continue
            steps = trace["steps"]
            if not isinstance(steps, list):
                continue
            first_step = steps[0]
            if not isinstance(first_step, dict):
                continue
            first = first_step["action"]
        except (OSError, ValueError, KeyError, IndexError, TypeError):
            continue
        if isinstance(first, dict) and first.get("kind") == "launchApp" and first.get("appId") == args.app_id:
            traces.append(trace)
    if not traces:
        return 0
    results_dir = Path(args.results)
    results_root = results_dir.resolve()
    screens = [
        texts_of(p)
        for p in sorted(results_dir.rglob("*.xml"))
        if _is_safe_file(p, results_root, results_dir)
    ]
    for trace in traces:
        name = SAFE.sub("", str(trace.get("id", "")))
        goal = goal_of(trace)
        if goal is None:
            print(f"goal: {name}: the trace has no visible check, no goal to look for")
            continue
        step, texts = goal
        hits = [i for i, seen in enumerate(screens, 1) if all(t in seen for t in texts)]
        verdict = f"reached (first on screen {hits[0]} of {len(screens)})" if hits else f"not reached on {len(screens)} screens"
        print(f"goal: {name}: screen of step {SAFE.sub('', step)} ({len(texts)} texts), {verdict}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
