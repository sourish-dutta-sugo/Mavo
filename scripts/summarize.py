"""Merges every results/<persona>/findings.json of a collected run into one
Markdown summary, with how many personas hit each issue, and what backs it.

No model is called by default: scripts/triage.py merges the reports whose titles
say the same thing, gives each issue a class, and says what backs it besides the
agent's word (a crash in the log, a text found on the screenshot...). An issue
backed by a crash comes first, one that cites no screenshot comes last, and the
rest follows the severity given by the agents, which is never changed.
With SUMMARY_GROUPING=1 and the `claude` CLI installed, Claude groups them instead,
also when nothing in the words is alike: one call on
your own Claude login (Sonnet, a few cents for about 50 reports). Only the report
titles, screens and severities are sent.
A reproduction run (bug_report input, briefs/reproduce.md) starts with a table:
which devices reproduced the reported bug, which did not, and the evidence.
An improvement run (briefs/improve.md) adds a walkthrough table (goal reached,
actions and score of each persona) and the improvements by area and impact.
The summary ends with one line that names the tool, and so do the draft issues and
the Slack or Discord message. SUMMARY_CREDIT=0 removes it everywhere.
Usage: python3 scripts/summarize.py <collected_run_dir>"""
import json, math, os, shutil, stat, subprocess, sys
from collections import defaultdict
from pathlib import Path
from statistics import median

sys.path.insert(0, str(Path(__file__).resolve().parent))
import triage  # noqa: E402

ORDER = {"blocker": 0, "major": 1, "minor": 2, "cosmetic": 3}
RESULTS = ("yes", "unclear", "no")   # answers of briefs/reproduce.md, in table order
GOALS = ("yes", "partly", "no")      # goal_reached of briefs/improve.md
IMPACTS = ("high", "medium", "low")
REPO = "https://github.com/pierridotite/mobile-agent-testers"


def credit(markdown=True):
    """The line that names the tool in what you may share. Empty with SUMMARY_CREDIT=0."""
    if os.environ.get("SUMMARY_CREDIT", "1").strip() == "0":
        return ""
    return f"Tested with [mobile-agent-testers]({REPO})." if markdown else f"Tested with mobile-agent-testers: {REPO}"
AREAS = ("onboarding", "navigation", "copy", "layout", "feedback", "trust", "performance",
         "feature", "accessibility", "translation")
CLASSES = ["layout and text size", "feedback and errors", "accessibility", "translation",
           "right to left", "tablet", "system bars", "copy", "visual polish", "crash",
           "likely test artefact"]
PROMPT = """Below are bug reports from AI testers. Each tester used the same app on a
different phone, often in a different language. Group the reports that describe
the same underlying bug: same screen or element and same cause, even when the
wording or the language differs. Different elements, strings or screens are
different bugs, even when they look alike (two mistranslated labels are two bugs).
For each group, write a short English title and pick one class from this list:
{classes}.
Answer with JSON only, in this shape:
{{"groups": [{{"title": "...", "class": "...", "ids": [1, 4]}}]}}
Every report id must be in exactly one group.

Reports (id. [persona, severity, screen] title):
{reports}
"""


def _regular_under(root, path):
    """Resolved path to a regular file under root with no symlink components inside root, or None."""
    try:
        rel = path.relative_to(root)
    except ValueError:
        return None
    cur = root
    for part in rel.parts:
        cur = cur / part
        if cur.is_symlink():
            return None
    try:
        if not stat.S_ISREG(path.lstat().st_mode):
            return None
        root_resolved = root.resolve()
        resolved = path.resolve()
    except OSError:
        return None
    return resolved if root_resolved in resolved.parents else None


def per_persona(run_dir, folders=False):
    """(persona, content of its findings.json) for each persona of a collected run, and its folder when asked."""
    root = Path(run_dir)
    for f in sorted(root.glob("*/results/*/findings.json")):
        target = _regular_under(root, f)
        if target is None:
            continue
        try:
            data = json.loads(target.read_text(encoding="utf-8"))
        except (OSError, ValueError):
            continue
        if isinstance(data, dict):
            yield (f.parent.name, data, f.parent) if folders else (f.parent.name, data)


def load_facts(run_dir):
    """facts.json (scripts/run_facts.py) of each persona, also of one that wrote no report."""
    root, facts = Path(run_dir), []
    for f in sorted(root.glob("*/results/*/facts.json")):
        target = _regular_under(root, f)
        try:
            data = json.loads(target.read_text(encoding="utf-8")) if target else None
        except (OSError, ValueError):
            continue
        parts = [data.get(k) for k in ("agent", "screens", "app")] if isinstance(data, dict) else []
        if parts and all(isinstance(p, dict) for p in parts):
            facts.append({"persona": f.parent.name, "agent": parts[0], "screens": parts[1], "app": parts[2]})
    return facts


def number(x):
    # json.loads accepts NaN/Infinity, which would print as "nan/10" or "inf actions".
    ok = isinstance(x, (int, float)) and not isinstance(x, bool) and math.isfinite(x)
    return x if ok else None


def text(x, default=""):
    """Coerce a JSON value from findings.json to a trimmed string."""
    if x is None or isinstance(x, bool):
        return default
    if isinstance(x, list):
        s = ", ".join(p for p in (text(item) for item in x) if p)
    else:
        s = str(x).strip()
    return s or default


def load(run_dir):
    findings, scores = [], []
    for persona, data, folder in per_persona(run_dir, folders=True):
        if number(data.get("score")) is not None:
            scores.append(data["score"])
        issues = data.get("issues")
        issues = [i for i in issues if isinstance(i, dict)] if isinstance(issues, list) else []
        run = triage.tester(folder) if issues else None
        for i in issues:
            title, shots = text(i.get("title"), "?"), triage.cited(i)
            evidence, replayed = triage.back(title, shots, run)
            findings.append({"id": len(findings) + 1, "persona": persona,
                             "severity": text(i.get("severity"), "?").lower(),
                             "title": title, "screen": text(i.get("screen")), "shots": shots,
                             "evidence": evidence, "replayed": replayed})
    return findings, scores


def load_reproduction(run_dir):
    """One row per persona that answered `reproduced`, and the title of the bug report."""
    rows, title = [], ""
    for persona, data in per_persona(run_dir):
        answer = str(data.get("reproduced") or "").strip().lower()
        if answer:
            evidence = data.get("evidence") if isinstance(data.get("evidence"), list) else []
            rows.append({"persona": persona, "result": answer if answer in RESULTS else "unclear",
                         "evidence": [str(e) for e in evidence], "note": str(data.get("note") or "").strip()})
    root = Path(run_dir)
    for b in sorted(root.glob("*/results/bug_report.md")):
        target = _regular_under(root, b)
        if target is None:
            continue
        try:
            lines = target.read_text(encoding="utf-8", errors="replace").strip().splitlines()
        except OSError:
            continue
        title = lines[0].lstrip("#").strip() if lines else ""
        break
    return rows, title


def load_walkthrough(run_dir):
    """Goal reached, actions, score and improvements of each persona that followed briefs/improve.md."""
    rows = []
    for persona, data in per_persona(run_dir):
        goal = str(data.get("goal_reached") or "").strip().lower()
        ideas = []
        raw = data.get("improvements")
        for i in raw if isinstance(raw, list) else []:
            if not isinstance(i, dict) or not str(i.get("title") or "").strip():
                continue
            area, impact = (str(i.get(k) or "").strip().lower() for k in ("area", "impact"))
            screens = i.get("screens") if isinstance(i.get("screens"), list) else []
            ideas.append({"title": str(i["title"]).strip(), "area": area if area in AREAS else "other",
                          "impact": impact if impact in IMPACTS else "?", "why": str(i.get("why") or "").strip(),
                          "screen": str(i.get("screen") or "").strip(), "screens": [str(x) for x in screens]})
        if goal or ideas:
            rows.append({"persona": persona, "goal": goal if goal in GOALS else ("?" if goal else ""),
                         "actions": number(data.get("actions")), "score": number(data.get("score")),
                         "ideas": ideas})
    return rows


def personas_by_id():
    try:
        data = json.loads((Path(__file__).resolve().parent.parent / "personas.json").read_text(encoding="utf-8"))
        return {p["id"]: p for p in data}
    except (OSError, ValueError, KeyError, TypeError):
        return {}


def phone(persona):
    """Device, language and text size of a persona, as shown in the reproduction table."""
    d = (persona or {}).get("device") or {}
    name = d.get("name") or (f'{d["simulator"]}, iOS {d.get("ios", "?")}' if "simulator" in d else "")
    size = f'x{d["font_scale"]}' if "font_scale" in d else d.get("text_size", "")
    return name, (persona or {}).get("locale", ""), str(size)


def render_reproduction(rows, title):
    personas, n = personas_by_id(), {r: sum(x["result"] == r for x in rows) for r in RESULTS}
    lines = ["## Reproduction", ""]
    if title:
        lines.append(f"Bug: {cell(title)}")
    lines.append(f"Reproduced on {n['yes']} of {len(rows)} devices, not reproduced on {n['no']}, "
                 f"unclear on {n['unclear']}. Open the evidence screenshots before you trust a row.")
    lines += ["", "| Reproduced | Persona | Device | Language | Text size | Evidence | Note |",
              "|---|---|---|---|---|---|---|"]
    for r in sorted(rows, key=lambda x: (RESULTS.index(x["result"]), x["persona"])):
        device, locale, size = phone(personas.get(r["persona"]))
        lines.append(f"| {r['result']} | {r['persona']} | {cell(device)} | {locale} | {size} "
                     f"| {cell(', '.join(r['evidence']))} | {cell(r['note'])} |")
    return lines + [""]


def num(x):
    return "" if x is None else f"{x:g}"


def render_walkthrough(rows):
    personas, n = personas_by_id(), {g: sum(r["goal"] == g for r in rows) for g in GOALS}
    head, actions = [], [r["actions"] for r in rows if r["actions"] is not None]
    if any(r["goal"] for r in rows):
        head.append(f"Goal reached: yes for {n['yes']}, partly for {n['partly']}, no for {n['no']} "
                    f"of {len(rows)} personas.")
    if actions:
        head.append(f"Median: {median(actions):g} actions.")
    lines = ["## Walkthrough", "", " ".join(head), "",
             "| Persona | Device | Language | Text size | Goal reached | Actions | Score |",
             "|---|---|---|---|---|---|---|"]
    for r in sorted(rows, key=lambda x: (GOALS.index(x["goal"]) if x["goal"] in GOALS else 3, x["persona"])):
        device, locale, size = phone(personas.get(r["persona"]))
        lines.append(f"| {r['persona']} | {cell(device)} | {locale} | {size} | {r['goal'] or '?'} "
                     f"| {num(r['actions'])} | {num(r['score'])} |")
    ideas = [dict(i, persona=r["persona"]) for r in rows for i in r["ideas"]]
    if not ideas:
        return lines + [""]
    areas = defaultdict(lambda: [0, set()])
    for i in ideas:
        areas[i["area"]][0] += 1
        areas[i["area"]][1].add(i["persona"])
    ranked = sorted(areas, key=lambda a: (-len(areas[a][1]), -areas[a][0], a))
    lines += ["", "## Improvements", "",
              f"{len(ideas)} suggestions from {len({i['persona'] for i in ideas})} personas. The same idea often "
              "comes back in other words: read each area together, and open the screenshots.", "",
              "| Area | Suggestions | Personas |", "|---|---|---|"]
    lines += [f"| {a} | {areas[a][0]} | {len(areas[a][1])} ({', '.join(sorted(areas[a][1]))}) |" for a in ranked]
    lines += ["", "| Impact | Area | Improvement | Persona | Screen | Why |", "|---|---|---|---|---|---|"]
    for i in sorted(ideas, key=lambda i: (IMPACTS.index(i["impact"]) if i["impact"] in IMPACTS else 3,
                                          ranked.index(i["area"]), i["persona"])):
        where = i["screen"] + (f" ({', '.join(i['screens'])})" if i["screens"] else "")
        lines.append(f"| {i['impact']} | {i['area']} | {cell(i['title'])} | {i['persona']} | {cell(where.strip())} "
                     f"| {cell(i['why'])} |")
    return lines + [""]


def render_agents(facts, findings):
    """How each agent did, so that a lost agent is not read as a bug, and the crashes the system logged."""
    rows = [f for f in facts if f["agent"].get("ended")]
    lines = []
    if rows:
        lost = sum(f["agent"]["ended"] != "ok" for f in rows)
        lines += ["## How each agent did", "",
                  f"{len(rows) - lost} of {len(rows)} agents finished their session. "
                  "These come from the tools, not from what the agents wrote.", "",
                  "| Persona | Ended | Turns | Cost | Screenshots | Different | Actions with no effect |", "|---|---|---|---|---|---|---|"]
        for f in sorted(rows, key=lambda f: (f["agent"]["ended"] == "ok", f["persona"])):
            cost = number(f["agent"].get("costUsd"))
            counts = [num(number(f["screens"].get(k))) for k in ("taken", "distinct", "actionsWithNoEffect")]
            lines.append(f"| {f['persona']} | {cell(f['agent']['ended'])} | {num(number(f['agent'].get('turns')))} "
                         f"| {'' if cost is None else f'${cost:.2f}'} | {' | '.join(counts)} |")
        lines.append("")
    problems = [(f["persona"], p) for f in facts for p in (f["app"].get("problems") or []) if isinstance(p, dict)]
    if problems:
        lines += ["## Crashes the system logged", "", "| Persona | What | Seen at screenshot | In a report |", "|---|---|---|---|"]
        for persona, p in problems:
            told = any(f["persona"] == persona and p.get("screen") in f.get("shots", ()) for f in findings)
            lines.append(f"| {persona} | {'not responding' if p.get('kind') == 'not_responding' else 'crash'} "
                         f"| {cell(p.get('screen') or 'after the last one')} | {'yes' if told else 'no'} |")
        lines.append("")
    return lines


def group_by_words(findings):
    """The groups of scripts/triage.py: same words in the titles, and no model."""
    places, maybe = triage.group(findings)
    groups = []
    for n, place in enumerate(places):
        fs = [findings[i] for i in place]
        first = min(fs, key=lambda f: ORDER.get(f["severity"], 9))   # the title of the most severe report
        kinds = [k for k in (triage.kind_of(f["title"]) for f in [first] + fs) if k != "other"]
        groups.append({"title": first["title"], "class": kinds[0] if kinds else "", "ids": [f["id"] for f in fs],
                       "maybe": maybe.get(n, [])})
    return groups


def backed(reports):
    """The strongest evidence behind the reports of one issue, and whether a replay got there again."""
    known = [r["evidence"] for r in reports if r.get("evidence") in triage.EVIDENCE]
    return min(known, key=triage.EVIDENCE.index, default="none"), any(r.get("replayed") for r in reports)


def as_id(x):
    if isinstance(x, bool):
        return None
    try:
        return int(x)
    except (TypeError, ValueError):
        return None


def claude_result(data):
    """The final result dict of `claude -p --output-format json`, or None."""
    if isinstance(data, list):   # some versions print every message: the result comes last
        data = next((m for m in reversed(data) if isinstance(m, dict) and m.get("type") == "result"), None)
    return data if isinstance(data, dict) else None


def extract_json_object(text, key):
    """The last top-level JSON object in text containing key, or None."""
    if not isinstance(text, str):
        return None
    decoder, found, i = json.JSONDecoder(), None, 0
    while True:
        i = text.find("{", i)
        if i < 0:
            return found
        try:
            value, end = decoder.raw_decode(text, i)
        except ValueError:
            i += 1
            continue
        if isinstance(value, dict) and key in value:
            found = value
        i = end


def group_with_claude(findings):
    """Groups the reports with `claude -p`. None when the CLI is missing or its answer is unusable."""
    exe = shutil.which("claude")
    if not exe or os.environ.get("SUMMARY_GROUPING", "0") != "1" or len(findings) < 2:
        return None
    reports = "\n".join(f'{f["id"]}. [{f["persona"]}, {f["severity"]}, {f["screen"]}] {f["title"]}'
                        for f in findings)
    print(f"Grouping {len(findings)} reports with Claude (SUMMARY_GROUPING=1, on your Claude login)...", file=sys.stderr)
    try:
        out = subprocess.run([exe, "-p", "--tools", "", "--allowedTools", "", "--output-format", "json",
                              "--model", os.environ.get("SUMMARY_MODEL", "sonnet")],
                             input=PROMPT.format(classes=", ".join(CLASSES), reports=reports),
                             capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=600)
        answer = claude_result(json.loads(out.stdout))
        if answer is None or answer.get("is_error"):
            raise ValueError("no Claude result")
        payload = extract_json_object(answer.get("result"), "groups")
        if payload is None:
            raise ValueError("no groups JSON")
        groups = payload["groups"]
    except Exception as e:  # no login, usage limit, timeout, not JSON...
        print(f"Claude grouping skipped ({type(e).__name__}): grouped by the words of the titles", file=sys.stderr)
        return None
    valid, seen, result = {f["id"] for f in findings}, set(), []
    for g in groups if isinstance(groups, list) else []:
        if not isinstance(g, dict):
            continue
        raw_ids = g.get("ids")
        if not isinstance(raw_ids, list):
            continue
        ids = [i for i in map(as_id, raw_ids) if i in valid and i not in seen]
        if ids:
            seen.update(ids)
            result.append({"title": str(g.get("title") or "").strip(),
                           "class": g.get("class") if g.get("class") in CLASSES else "", "ids": ids})
    if not result:
        return None
    by_id = {f["id"]: f for f in findings}
    return result + [{"title": by_id[i]["title"], "class": "", "ids": [i]} for i in sorted(valid - seen)]


def cell(s):
    return str(s).replace("|", "\\|").replace("\r\n", " ").replace("\r", " ").replace("\n", " ")


def rank(row):
    """A crash the system logged first, what cites no screenshot last, else as the agents rated it."""
    proof = {"crash": 0, "none": 2}.get(row["evidence"], 1)
    return proof, ORDER.get(row["sev"], 9), -len(row["personas"]), row["title"].lower()


def render(findings, scores, groups, by_claude, repro=None, walk=None, facts=()):
    by_id = {f["id"]: f for f in findings}
    rows = []
    for g in groups:
        fs = [by_id[i] for i in g["ids"]]
        evidence, replayed = backed(fs)
        rows.append({"title": g["title"] or fs[0]["title"], "class": g["class"] or "other", "reports": fs,
                     "evidence": evidence, "replayed": replayed, "maybe": g.get("maybe") or [],
                     "personas": sorted({f["persona"] for f in fs}),
                     "sev": min((f["severity"] for f in fs), key=lambda s: ORDER.get(s, 9)),
                     "screens": sorted({f["screen"] for f in fs if f["screen"]})})
    in_order = list(rows)   # "maybe" gives places in groups
    rows.sort(key=rank)
    personas = sorted({f["persona"] for f in findings})
    lines, reproduced = ["# Agent test summary", ""], bool(repro and repro[0])
    if reproduced:
        lines += render_reproduction(*repro)
    if walk:
        lines += render_walkthrough(walk)
    about_agents = render_agents(facts, findings)
    if reproduced or walk:
        lines += ["## Everything else the agents reported" if reproduced else "## Issues", ""]
        if not findings:
            return "\n".join(lines + ["Nothing else." if reproduced else "No issues reported."] + ([""] + about_agents[:-1] if about_agents else [])) + "\n"
    head = f"{len(findings)} reports from {len(personas)} personas"
    if scores:
        head += f", average score {sum(scores) / len(scores):.1f}/10"
    lines.append(head + ".")
    if by_claude:
        alone = sum(len(r["personas"]) == 1 for r in rows)
        lines.append(f"Claude grouped them into {len(rows)} distinct issues: {alone} found by one persona "
                     f"only, {len(rows) - alone} by several. Open the screenshots before you trust a group.")
    elif findings:
        lines.append(f"Merged by the words of their titles into {len(rows)} issues, with no model. Some of them are still "
                     "the same bug: SUMMARY_GROUPING=1 with the claude CLI (one call on your Claude login, a few cents) "
                     "groups them by meaning.")
    if findings:
        lines.append("Severity is the agent's opinion. Evidence is what the tools found: see docs/triage.md.")
    lines += ["", "| Severity | Issue | Personas | Screen | Class | Evidence |", "|---|---|---|---|---|---|"]
    for r in rows:
        lines.append(f"| {cell(r['sev'])} | {cell(r['title'])} | {len(r['personas'])} ({', '.join(r['personas'])}) "
                     f"| {cell(', '.join(r['screens']))} |" f" {r['class']} | {r['evidence']}{', replayed' if r['replayed'] else ''} |")
    if rows:
        classes = defaultdict(lambda: [0, set()])
        for r in rows:
            classes[r["class"]][0] += 1
            classes[r["class"]][1].update(r["personas"])
        lines += ["", "## Which personas found each class of issue", "",
                  "| Class | Issues | Personas |", "|---|---|---|"]
        for name, (n, ps) in sorted(classes.items(), key=lambda kv: (-len(kv[1][1]), kv[0])):
            lines.append(f"| {name} | {n} | {len(ps)} ({', '.join(sorted(ps))}) |")
        merged = [r for r in rows if len(r["reports"]) > 1]
        if merged:
            lines += ["", "## Reports behind each grouped issue", ""]
            for r in merged:
                lines.append(f"- **{cell(r['title'])}**")
                lines += [f"  - {f['persona']} ({cell(f['severity'])}): {cell(f['title'])}" for f in r["reports"]]
        pairs = {tuple(sorted((n, m))) for n, r in enumerate(in_order) for m in r["maybe"]}
        if pairs:
            lines += ["", "## Maybe the same bug", "", "Alike, but not enough to merge them.", ""]
            lines += [f"- {cell(in_order[n]['title'])} / {cell(in_order[m]['title'])}" for n, m in sorted(pairs)]
    if about_agents:
        lines += [""] + about_agents[:-1]
    if credit():
        lines += ["", credit()]
    return "\n".join(lines) + "\n"


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    if hasattr(sys.stdout, "reconfigure"):   # Windows writes cp1252 by default: titles in Arabic, Turkish... need UTF-8
        sys.stdout.reconfigure(encoding="utf-8")
    findings, scores = load(sys.argv[1])
    groups = group_with_claude(findings)
    print(render(findings, scores, groups or group_by_words(findings), groups is not None,
                 load_reproduction(sys.argv[1]), load_walkthrough(sys.argv[1]), load_facts(sys.argv[1])), end="")


if __name__ == "__main__":
    main()
