"""What changed in the app since a kept map: new screens, changed screens, screens not reached.

Usage:
  python3 scripts/map_diff.py save <robot results dir> --app-id ID --out traces/<app>/map.json
  python3 scripts/map_diff.py compare <kept map.json> <robot results dir>
  python3 scripts/map_diff.py find --app-id ID [--traces traces]

`save` turns a map made by the robot (scripts/android/crawl.py, map=robot) into a kept map:
each screen with its name, how the robot reached it, and its signature (the names and ids of
its controls, the robot's measure). Commit it next to the kept traces, at traces/<app>/map.json.
It holds the texts of the app's controls: keep it in the repository only if that is fine.

`compare` matches each screen of a new robot map with the kept one, as the robot does: two
screens are the same screen when they share at least 60% of their controls or when they have the
same title and at least one control in common (a small screen where one button changed), or
the same title and no control at all (a text page). It writes, in the
results dir:
- changes.json: {"new": [...], "changed": [...], "not_reached": [...], "same": N}. A changed
  screen is the same screen with controls added or gone; its lists name them.
- changes.md: the same in words.
A screen of the kept map that the robot did not reach this time is "not reached", not "gone":
the robot may have run out of budget, or the way to it changed.

`find` prints the kept map of this app: <traces>/map.json, or the first <traces>/*/map.json whose
app_id is this app's, or nothing.

Prints one public line of counts: the logs of a public repo never name a screen. Calls no model.
"""
import argparse
import json
import os
import re
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
sys.path.insert(0, str(Path(__file__).resolve().parent / "android"))
from dashboard import similarity  # noqa: E402
from map_stats import read, screen_xml, sig  # noqa: E402

SAME = 0.6


def robot_screens(results):
    """Each screen of a robot map: name, path, signature (from the first saved tree that gives one)."""
    results = Path(results)
    findings = read(results / "findings.json")
    found = findings.get("screens_found") if isinstance(findings, dict) else None
    screens = []
    for f in found if isinstance(found, list) else []:
        if not isinstance(f, dict):
            continue
        signature = set()
        where_list = f.get("screens")
        for where in where_list if isinstance(where_list, list) else []:
            signature = sig(screen_xml(results, where))
            if signature:
                break
        screens.append({"name": f.get("name"), "path": f.get("path"), "signature": sorted(signature)})
    return screens


def _write_text_atomic(path, text):
    path = Path(path)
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
            f.write(text)
        os.replace(tmp_name, path)
        tmp_name = None
    finally:
        if tmp_name is not None:
            try:
                os.unlink(tmp_name)
            except OSError:
                pass


def save(results, app_id, out):
    kept = {"app_id": app_id, "made_by": "scripts/android/crawl.py", "screens": robot_screens(results)}
    Path(out).parent.mkdir(parents=True, exist_ok=True)
    _write_text_atomic(out, json.dumps(kept, indent=1, ensure_ascii=False) + "\n")
    return kept


def _screen_sig(screen):
    raw = screen.get("signature")
    return {k for k in raw if isinstance(k, str)} if isinstance(raw, list) else set()


def _screen_title(screen):
    name = screen.get("name")
    return name.strip() if isinstance(name, str) else ""


def compare(kept, now):
    """Changes between the screens of a kept map and of a new one (lists of {name, path, signature})."""
    kept_screens = [s for s in kept if isinstance(s, dict)]
    now_screens = [s for s in now if isinstance(s, dict)]
    pairs = []
    for n, screen in enumerate(now_screens):
        mine = _screen_sig(screen)
        my_title = _screen_title(screen)
        for i, other in enumerate(kept_screens):
            theirs = _screen_sig(other)
            s = similarity(mine, theirs)
            # the same non-empty title and one control in common, or no control on either (a text page): the same
            # screen with a few controls changed, even when that is over 40% of a small screen
            if my_title and my_title == _screen_title(other) and (mine & theirs or not (mine or theirs)):
                s = max(s, SAME)
            if s >= SAME:
                pairs.append((-s, n, i))
    # the most alike first: a new screen with the title of a kept one must not take it from the screen that is that one
    match, left = {}, list(range(len(kept_screens)))
    for _, n, i in sorted(pairs):
        if n not in match and i in left:
            match[n] = i
            left.remove(i)
    out = {"new": [], "changed": [], "not_reached": [], "same": 0}
    for n, screen in enumerate(now_screens):
        if n not in match:
            out["new"].append({"name": screen.get("name"), "path": screen.get("path")})
            continue
        mine, best = _screen_sig(screen), match[n]
        was = _screen_sig(kept_screens[best])
        if was == mine:
            out["same"] += 1
        else:
            out["changed"].append({"name": screen.get("name"), "was": kept_screens[best].get("name"),
                                   "path": screen.get("path"),
                                   "added": sorted(mine - was), "gone": sorted(was - mine)})
    out["not_reached"] = [{"name": kept_screens[i].get("name"), "path": kept_screens[i].get("path")} for i in left]
    return out


def _md_text(value):
    text = re.sub(r"[\r\n\v\f\x85\u2028\u2029]+", " ", str(value))
    for ch, rep in (
        ("\\", "\\\\"),
        ("<", "&lt;"),
        (">", "&gt;"),
        ("*", "\\*"),
        ("`", "\\`"),
        ("[", "\\["),
        ("]", "\\]"),
    ):
        text = text.replace(ch, rep)
    return text


def _md_path(value):
    text = re.sub(r"[\r\n\v\f\x85\u2028\u2029]+", " ", str(value))
    return " > ".join(_md_text(part) for part in text.split(" > "))


def words(changes):
    def control(key):
        raw = str(key)
        kind, _, value = raw.partition(":")
        if kind == "label":
            return f'"{_md_text(value)}"'
        if kind == "field" and value.isdigit():
            return f"field {int(value) + 1}"
        return f"id {_md_text(value)}" if kind == "id" else _md_text(raw)

    lines = ["# What changed since the kept map", "",
             f"{len(changes['new'])} new screens, {len(changes['changed'])} changed, "
             f"{changes['same']} unchanged, {len(changes['not_reached'])} not reached this time.", ""]
    if changes["new"]:
        lines += ["## New screens", ""] + [
            f"- **{_md_text(s['name'])}**: from {_md_path(s['path'])}" for s in changes["new"]
        ] + [""]
    if changes["changed"]:
        lines += ["## Changed screens", ""]
        for s in changes["changed"]:
            parts = []
            if s["added"]:
                parts.append("added " + ", ".join(control(k) for k in s["added"]))
            if s["gone"]:
                parts.append("gone " + ", ".join(control(k) for k in s["gone"]))
            lines.append(f"- **{_md_text(s['name'])}** (from {_md_path(s['path'])}): {'; '.join(parts)}")
        lines.append("")
    if changes["not_reached"]:
        lines += ["## Not reached this time", "",
                  "The robot did not get to these screens of the kept map: they may be gone, the way to them "
                  "may have changed, or the robot ran out of budget.", ""]
        lines += [
            f"- **{_md_text(s['name'])}**: was reached from {_md_path(s['path'])}" for s in changes["not_reached"]
        ] + [""]
    return "\n".join(lines)


def find(app_id, traces):
    traces = Path(traces)
    for candidate in [traces / "map.json"] + sorted(traces.glob("*/map.json")):
        kept = read(candidate)
        if isinstance(kept, dict) and kept.get("app_id") == app_id:
            return candidate
    return None


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    sub = parser.add_subparsers(dest="command", required=True)
    s = sub.add_parser("save")
    s.add_argument("results")
    s.add_argument("--app-id", required=True)
    s.add_argument("--out", required=True)
    c = sub.add_parser("compare")
    c.add_argument("kept")
    c.add_argument("results")
    f = sub.add_parser("find")
    f.add_argument("--app-id", required=True)
    f.add_argument("--traces", default="traces")
    args = parser.parse_args(argv)
    if args.command == "find":
        found = find(args.app_id, args.traces)
        if found:
            print(found)
        return 0
    if args.command == "save":
        kept = save(args.results, args.app_id, args.out)
        print(f"map kept: {len(kept['screens'])} screens")
        return 0
    kept = read(args.kept)
    if not isinstance(kept, dict) or not isinstance(kept.get("screens"), list):
        print("changes: the kept map could not be read")
        return 0
    changes = compare(kept["screens"], robot_screens(args.results))
    results = Path(args.results)
    _write_text_atomic(results / "changes.json", json.dumps(changes, indent=2, ensure_ascii=False) + "\n")
    _write_text_atomic(results / "changes.md", words(changes))
    print(f"changes: {len(changes['new'])} new screens, {len(changes['changed'])} changed, {changes['same']} unchanged, "
          f"{len(changes['not_reached'])} not reached")
    return 0


if __name__ == "__main__":
    sys.exit(main())
