"""Sorts the reports of a collected run with no model: which ones describe the same bug, and what
backs each of them besides the agent's word.

Usage: python3 scripts/triage.py <collected run dir>     prints the measures behind SUMMARY.md
scripts/summarize.py calls it for every SUMMARY.md.

Same bug. Two reports are merged when their titles share enough of the words that are rare in this
run (words of the same family count as one: "truncated", "cut" and "clipped"). Texts quoted from
the app are left out, as they change with the language. Two reports of one tester are never
merged. A weaker likeness is only pointed at ("maybe the same as"). On the two published runs,
grouped by hand for LocalSend and by Claude for AnkiDroid, 97% and 95% of the pairs it merges are
right, and it leaves many pairs unmerged: 103 reports become 74 (48 by hand), 83 become 56 (43).
tests/test_triage.py keeps these numbers. The name of the screen is not used: it added wrong merges.

Evidence, from the strongest to the weakest. The agent's own severity is never changed by it:
  crash        the system logged a crash of the app, or that it stopped responding, at a cited screenshot
  stuck        at a cited screenshot, three actions in a row or more changed nothing
  measured     about accessibility, and the check of the screen tree finds it at a cited screenshot
  text found   a text quoted in the title is on a cited screenshot
  screenshot   there is a screenshot to look at, and nothing more
  none         the report cites no screenshot, or one that was never taken
"replayed" is added when the agent's path was replayed with no model (replay_path) and found the next
control to tap on the cited screenshot: the steps to get there work again. It does not say that the
bug itself was seen again.
"""
import json
import math
import re
import sys
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import a11y  # noqa: E402
import ecr_trace  # noqa: E402
import progress  # noqa: E402

MERGE, MAYBE = 0.35, 0.2
EVIDENCE = ("crash", "stuck", "measured", "text found", "screenshot", "none")
STUCK = 3   # actions in a row that change nothing
MAX_REPORTS = 1500   # over this, only identical titles are merged: the comparison grows with the square

STOP = set("a an the of to in on at by for from with and or is are was be not no only its it this that than when after before "
           "while until still very too as so if into over all any each per also but has have had does do did can may just show "
           "shows shown showing screen app user users".split())
FAMILIES = {
    "cut": "cut clip truncat crop ellipsis overflow wrap broken break split",
    "noname": "label name unlabel unnam nameless accessib accessibility",
    "target": "target tap touch dp pt small",
    "placeholder": "placeholder skeleton",
    "empty": "empty blank nothing",
    "untranslated": "untranslat english localis localiz translat mistranslat latin",
    "unexplained": "unexplain explanation explain reason vague bare jargon unclear confus",
    "contrast": "contrast pale faint invisible nearly almost",
    "cover": "cover overlap hidden hide behind under",
    "disabled": "disabl greyed grayed",
    "tablet": "tablet ipad",
    "navbar": "nav navigation gesture",
}
# The first line that matches names the class of a report (the classes of scripts/summarize.py)
KINDS = [(name, re.compile(pattern, re.I)) for name, pattern in (
    ("likely test artefact", r"\b(emulator|simulator|test artefact|test artifact|tool artefact)\b"),
    ("crash", r"\b(crash\w*|force.?clos\w*|stops? working|not responding|freez\w*|frozen)\b"),
    ("accessibility", r"accessib|\b(unnamed|nameless|unlabell?ed|talkback|voiceover|touch targets?|\d+ ?(dp|pt))\b|(no|without|empty) (\w+ ){0,2}(names?|labels?)\b|have no \w* ?labels?"),
    ("right to left", r"\b(rtl|bidi|right.to.left)\b"),
    ("system bars", r"\b(nav(igation)?|system|status|gesture|home) (nav )?bar\b"),
    ("layout and text size", r"overflow|truncat|\b(clip\w*|crop\w*|cut|wraps?|wrapped|mid.?word|ellipsis|overlaps?|overlapp\w+|off.?screen|off.?cent\w+|misalign\w*)\b|keyboard (covers?|hides?)|(hidden|covered) (behind|by|under)"),
    ("tablet", r"\b(tablets?|ipad)\b"),
    ("translation", r"translat|locali[sz]|\b(english|latin|wording|grammar|plural|iso date)\b"),
    ("feedback and errors", r"\b(errors?|feedback|empty.state|placeholders?|skeletons?|spinner|progress|reason|disabled|silent\w*)\b"),
    ("copy", r"\b(jargon|unexplained|explanation|unclear|confusing|vague|hint)\b"),
    ("visual polish", r"\b(contrast|colou?r|icons?|padding|spacing|cramped|tight|arrow)\b"))]
QUOTED = re.compile(r"'([^']{2,60}?)(?:'(?!\w))|\"([^\"]{2,60})\"|[“«‘]\s?([^”»’]{2,60}?)\s?[”»’]")


def kind_of(title):
    return next((name for name, pattern in KINDS if pattern.search(title)), "other")


def _stem(word):
    if word.endswith("ies") and len(word) > 4:
        word = word[:-3] + "y"
    for end in ("ings", "ing", "ated", "ed", "es", "s", "e"):
        if word.endswith(end) and len(word) - len(end) >= 3:
            return word[:-len(end)]
    return word


FAMILY = {}
for _name, _words in FAMILIES.items():
    for _word in _words.split():
        FAMILY[_word] = FAMILY[_stem(_word)] = _name


def words_of(title):
    """The words that say what the bug is, as families. The texts quoted from the app are left out."""
    kept = set()
    for word in re.findall(r"[a-z]{2,}", QUOTED.sub(" ", title).lower()):
        if word not in STOP:
            kept.add(FAMILY.get(word) or FAMILY.get(_stem(word)) or _stem(word))
    return kept


def quoted(title):
    """The texts of the app a title quotes, without the dots of a cut text."""
    found = (next(g for g in m.groups() if g) for m in QUOTED.finditer(title))
    return [t for t in (" ".join(f.split()).strip(" .…") for f in found) if len(t) >= 2]


def group(findings):
    """(groups of positions in findings, {group: [other groups that may be the same bug]})."""
    n = len(findings)
    titles = [f["title"].strip().lower() for f in findings]
    clusters, place = [], {}
    for i, title in enumerate(titles):   # identical titles are one bug, also when one tester wrote both
        if title in place:
            clusters[place[title]].append(i)
        else:
            place[title] = len(clusters)
            clusters.append([i])
    if n > MAX_REPORTS:
        return clusters, {}
    words = [words_of(f["title"]) for f in findings]
    count = Counter(w for ws in words for w in ws)
    weight = {w: math.log(1 + n / count[w]) ** 2 for w in count}
    size = [math.sqrt(sum(weight[w] for w in sorted(ws))) for ws in words]

    def alike(i, j):
        shared = sum(weight[w] for w in sorted(words[i] & words[j]))   # sorted: a sum of floats depends on the order
        return shared / (size[i] * size[j]) if shared else 0.0

    likeness = {(i, j): alike(i, j) for i in range(n) for j in range(i + 1, n)}

    def between(a, b):
        """Mean likeness of two groups."""
        return sum(likeness[min(i, j), max(i, j)] for i in a for j in b) / (len(a) * len(b))

    def shares_a_tester(a, b):
        return bool({findings[i]["persona"] for i in a} & {findings[j]["persona"] for j in b})

    alive = dict(enumerate(clusters))
    scores = {(a, b): between(alive[a], alive[b]) for a in alive for b in alive if a < b and not shares_a_tester(alive[a], alive[b])}
    while True:
        best = max(((s, -a, -b) for (a, b), s in scores.items() if s >= MERGE), default=None)
        if best is None:
            break
        a, b = -best[1], -best[2]
        alive[a] = alive[a] + alive.pop(b)
        scores = {pair: s for pair, s in scores.items() if a not in pair and b not in pair}
        for c in alive:
            if c != a and not shares_a_tester(alive[a], alive[c]):
                scores[min(a, c), max(a, c)] = between(alive[a], alive[c])
    order = list(alive)
    groups = [sorted(alive[c]) for c in order]
    maybe = {}
    for (a, b), s in scores.items():
        if s >= MAYBE:
            x, y = order.index(a), order.index(b)
            maybe.setdefault(x, []).append((s, y))
            maybe.setdefault(y, []).append((s, x))
    return groups, {g: [y for _, y in sorted(others, key=lambda o: (-o[0], o[1]))[:2]] for g, others in maybe.items()}


# ---------- What backs a report ----------

def _json(path):
    try:
        if path.is_symlink() or path.stat().st_size > 20_000_000:
            return None
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None


def _note_from_tree(path):
    """The note of a screenshot of a run older than scripts/progress.py, from its Android screen tree."""
    root = ecr_trace.parse_screen_xml(path)
    if root is None:
        return {"nn": path.stem, "state": None}
    nodes = [n for n in root.iter("node") if n.get("package") != "com.android.systemui"]
    state = progress.state_of(tuple(n.get(k, "") for k in ("text", "content-desc", "bounds", "checked", "selected", "focused")) for n in nodes)
    texts = [" ".join((n.get(k) or "").split()) for n in nodes for k in ("text", "content-desc")]
    top = ecr_trace.read_tree(root)
    box = top[0]["bounds"] if top else [0, 0, 0, 0]
    try:   # with no density only the controls with no name are known, not the size of the targets
        check = a11y.android(root, None, box[2], box[3])
    except (ValueError, TypeError, RecursionError):
        check = None
    return {"nn": path.stem, "state": state, "texts": [t for t in texts if t], **({"accessibility": check} if check else {})}


def notes_of(folder):
    """{screenshot: its note} of one tester, in the order they were taken."""
    log = folder / "progress.jsonl"
    notes = progress.read(log) if log.is_file() and not log.is_symlink() else []
    if not notes:
        notes = [_note_from_tree(p) for p in sorted(folder.glob("[0-9]*.xml")) if not p.is_symlink()]
    return {str(n.get("nn")): n for n in notes}


def stuck_at(notes):
    """The screenshots in a stretch where STUCK actions in a row or more changed nothing."""
    found, stretch = set(), []
    for nn, note in list(notes.items()) + [(None, {})]:
        if stretch and note.get("state") and note.get("state") == notes[stretch[-1]].get("state"):
            stretch.append(nn)
            continue
        if len(stretch) > STUCK:
            found.update(stretch)
        stretch = [nn] if note.get("state") else []
    return found


def replayed_to(folder):
    """The screenshots of the agent that the replay of its path got to again (replay.json, trace.json).

    Only a screen where the replay found the control to tap counts: a swipe or a key works anywhere."""
    trace, replay = _json(folder / "trace.json"), _json(folder / "replay.json")
    if not isinstance(trace, dict) or not isinstance(replay, dict) or replay.get("status") not in ("pass", "fail"):
        return set()
    steps = trace.get("steps") if isinstance(trace.get("steps"), list) else []
    if replay["status"] == "fail":
        at = replay.get("stepNumber")   # the step it could not do, from 1
        steps = steps[:at - 1] if isinstance(at, int) and not isinstance(at, bool) and at > 0 else []
    found = set()
    for step in steps:
        action, seen = (step.get("action"), step.get("evidence")) if isinstance(step, dict) else (None, None)
        if isinstance(action, dict) and isinstance(seen, dict) and action.get("target") and isinstance(seen.get("screen"), str):
            found.add(seen["screen"])
    return found


def tester(folder):
    """Everything known of one tester's run, for back()."""
    folder = Path(folder)
    notes = notes_of(folder)
    pictures = {p.stem for p in folder.glob("*.png") if not p.is_symlink()}
    facts = _json(folder / "facts.json")
    problems = {str(nn) for nn, note in notes.items() if note.get("problems")}
    return {"notes": notes, "pictures": pictures, "stuck": stuck_at(notes), "problems": problems,
            "replayed": replayed_to(folder), "facts": facts if isinstance(facts, dict) else None}


def cited(issue):
    """The screenshots a report names: "05", "05.png" and 5 are the same one."""
    raw = [s for k in ("screens", "screenshots") if isinstance(issue.get(k), list) for s in issue[k]]
    names = (re.sub(r"\.png$", "", str(s).strip(), flags=re.I) for s in raw if isinstance(s, (str, int)) and not isinstance(s, bool))
    return list(dict.fromkeys(n.zfill(2) if n.isdigit() else n for n in names if n))


def back(title, screens, run):
    """(evidence, True when a replay got to a cited screenshot again) for one report."""
    taken = [s for s in screens if s in run["pictures"] or s in run["notes"]]
    if not taken:
        return "none", False
    again = any(s in run["replayed"] for s in taken)
    if any(s in run["problems"] for s in taken):
        return "crash", again
    if any(s in run["stuck"] for s in taken):
        return "stuck", again
    notes = [run["notes"].get(s) or {} for s in taken]
    if kind_of(title) == "accessibility" and any(n.get("accessibility") for n in notes):
        return "measured", again
    texts = " \n ".join(str(t) for n in notes for t in (n.get("texts") if isinstance(n.get("texts"), list) else [])).casefold()
    if any(t.casefold() in texts for t in quoted(title)):
        return "text found", again
    return "screenshot", again


def steps_to(folder, screens):
    """(the actions from a fresh start to the first of these screenshots, that screenshot, whether a replay
    got there again) or None.

    Read from the trace of the agent's path (Android). A typed text shows as its name, TEXT_1: its
    value stays in trace.params.json."""
    trace = _json(Path(folder) / "trace.json")
    steps = trace.get("steps") if isinstance(trace, dict) and isinstance(trace.get("steps"), list) else []
    said = []
    for step in steps:
        if not isinstance(step, dict) or not isinstance(step.get("action"), dict):
            return None
        seen = step.get("evidence") if isinstance(step.get("evidence"), dict) else {}
        if said and seen.get("screen") in screens:   # taken before this action
            return said, seen["screen"], seen["screen"] in replayed_to(Path(folder))
        said.append(in_words(step["action"]))
    last = trace.get("evidence", {}).get("lastScreen") if steps and isinstance(trace.get("evidence"), dict) else None
    return (said, last, False) if last in screens else None


def in_words(action):
    kind = str(action.get("kind"))
    target = action.get("target") if isinstance(action.get("target"), dict) else {}
    text = action.get("text") if isinstance(action.get("text"), dict) else {}
    if kind == "launchApp":
        return "Open the app" + (" with no data" if action.get("clearState") else " again")
    if kind in ("tapOn", "longPressOn"):
        verb = "Tap" if kind == "tapOn" else "Press and hold"
        target_text = target.get("text")
        if isinstance(target_text, dict) and target_text.get("param"):
            return f"{verb} {target_text['param']}"
        if isinstance(target_text, str) and target_text:
            return f'{verb} "{target_text}"'
        if isinstance(target.get("id"), str) and target["id"]:
            return f'{verb} "{target["id"]}"'
        if isinstance(target.get("point"), str) and target["point"]:
            return f"{verb} the point {target['point']}"
        return f"{verb} the point {action.get('point') or '?'}"
    if kind == "inputText":
        return f"Type {text.get('param') or 'a text'}"
    return {"eraseText": "Empty the field", "swipe": f"Swipe {str(action.get('direction', '')).lower()}".strip(),
            "hideKeyboard": "Close the keyboard", "pressKey": f"Press {action.get('key', 'a key')}"}.get(kind, kind)


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    import summarize
    findings, _ = summarize.load(sys.argv[1])
    groups, maybe = group(findings)
    print(f"{len(findings)} reports, {len(groups)} after merging, {len(maybe)} that may still be the same as another")
    print("evidence: " + ", ".join(f"{sum(f['evidence'] == e for f in findings)} {e}" for e in EVIDENCE))
    print(f"replayed to the screenshot: {sum(f['replayed'] for f in findings)}")


if __name__ == "__main__":
    main()
