"""Notes what each screenshot of a tester showed, and stops a tester that goes round in circles.

Used by scripts/android/screen.py, scripts/ios/screen.py and scripts/web/screen.py. Nothing is
noted unless run_agent.sh sets PROGRESS_LOG, a file outside results/, where the agent cannot
write. scripts/run_facts.py reads it once the agent is done, and copies it to results/<persona>/.

A state is the content of the screen: its elements, their texts and their places. When
LOOP_LIMIT screenshots in a row show only states already seen, screen.py takes no more
screenshots and tells the agent to write its report. Halfway there, it says so once. On 20
runs on LocalSend no tester went over 3 such screenshots, so the default is 12. It is 24 for a
reproduction (briefs/reproduce.md) and for the map maker's agent, which go back over the same
screens on purpose. LOOP_LIMIT=0 turns it off.
"""
import hashlib
import json
import os
import re
import time

CRASHED = re.compile(r"Process: ([\w.:]+), PID: (\d+)")            # Java and Kotlin
NATIVE = re.compile(r"pid: (\d+), tid: .*>>> ([\w.:]+) <<<")       # C and C++
NOT_RESPONDING = re.compile(r"ANR in ([\w.:]+)")
MOST_TEXTS = 200


def limit():
    """How many screenshots with nothing new stop the tester. 0: never."""
    raw = os.environ.get("LOOP_LIMIT", "").strip()
    if raw.isdigit():
        return int(raw)
    goes_back = "reproduce" in os.environ.get("BRIEF", "") or os.environ.get("MAP", "none") not in ("", "none")
    return 24 if goes_back else 12


def read(path):
    """The notes of a run, oldest first. A line that is not a note is left out."""
    notes = []
    try:
        with open(path, encoding="utf-8", errors="replace") as f:
            for line in f:
                try:
                    note = json.loads(line)
                except ValueError:
                    continue
                if isinstance(note, dict):
                    notes.append(note)
    except (OSError, TypeError):
        pass
    return notes


def state_of(parts):
    """A short name for what the screen shows. The same parts always give the same name."""
    return hashlib.sha256("\n".join(map(str, parts)).encode("utf-8", "replace")).hexdigest()[:12]


def longest_without_new(states):
    """(screenshots since the last new state, the longest such stretch). An unreadable screen counts for neither."""
    seen, now, longest = set(), 0, 0
    for state in states:
        if not state:
            continue
        now = now + 1 if state in seen else 0
        seen.add(state)
        longest = max(longest, now)
    return now, longest


def android_problems(log, app_id):
    """[{"kind": "crash" | "not_responding", "id": ...}] of this app only, from the text of logcat."""
    mine = lambda name: bool(app_id) and name.split(":")[0] == app_id  # noqa: E731
    found = {f"crash-{pid}": "crash" for name, pid in CRASHED.findall(log or "") if mine(name)}
    found.update({f"crash-{pid}": "crash" for pid, name in NATIVE.findall(log or "") if mine(name)})
    if any(mine(name) for name in NOT_RESPONDING.findall(log or "")):
        found[f"anr-{int(time.time())}"] = "not_responding"
    return [{"kind": kind, "id": key} for key, kind in found.items()]


def stopped():
    """What to tell the agent instead of a screenshot once it was stopped, else None."""
    path, most = os.environ.get("PROGRESS_LOG"), limit()
    if not path or not most:
        return None
    since, _ = longest_without_new([n.get("state") for n in read(path)])
    if since < most:
        return None
    return (f"STOP: the last {since} screenshots showed nothing new, so no more screenshots are taken. "
            "Write report.md and findings.json now with what you have, say where you were stuck, then finish.")


def note(nn, parts, texts=(), check=None, problems=()):
    """Notes one screenshot. parts: what makes its state, empty when the screen could not be read.
    Returns the warning to print halfway to the limit, else None. Never raises."""
    path = os.environ.get("PROGRESS_LOG")
    if not path:
        return None
    try:
        entry = {"nn": str(nn), "at": int(time.time()), "state": state_of(parts) if parts else None}
        if texts:
            entry["texts"] = [str(t)[:120] for t in list(texts)[:MOST_TEXTS]]
        if check:
            entry["accessibility"] = str(check)
        if problems:
            entry["problems"] = list(problems)
        with open(path, "a", encoding="utf-8") as f:
            f.write(json.dumps(entry, ensure_ascii=False) + "\n")
        most = limit()
        since, _ = longest_without_new([n.get("state") for n in read(path)])
        if most and since == (most + 1) // 2 and entry["state"]:
            return (f"LOOP: the last {since} screenshots showed nothing new. Try something else, or write your report: "
                    f"after {most} no more screenshots are taken.")
    except Exception:   # noting must never break seeing the screen
        pass
    return None
