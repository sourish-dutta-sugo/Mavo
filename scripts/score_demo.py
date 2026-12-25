"""Which of the demo app's 11 deliberate bugs (demo-app/BUGS.md) the testers reported.

Usage: python3 scripts/score_demo.py runs/<run id>              each tester, then all of them together
       python3 scripts/score_demo.py results/<persona> --one    one tester, on the runner

Run it after a change of the brief, the prompt, the tools or the model: the app never changes, so
the score says if the testers got better or worse. scripts/{android,ios}/run_agent.sh print the
line of each tester of the demo app in the public log: bug numbers and counts, never a title.

A report counts for a bug when its title has the words of that bug (WORDS). No model reads it: a
report written in unusual words is missed, so read the reports before you say that a bug was not
found. One report can count for several bugs.
"""
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import summarize  # noqa: E402

APP_ID = "com.example.tinytodo"
# For each bug, patterns that must all be in the title
WORDS = {
    1: (r"e-?mail|address", r"reject|refus|not accept|n't accept|invalid|valid|fail|block|\+|\bplus\b|sub-?domain|capital|upper-?case"),
    2: (r"something went wrong|(generic|vague|unhelpful|unclear|useless|same|uninformative|non-?specific)\b.*\b(error|message)|error.*(no (reason|detail|explanation)|not (say|explain|tell)|n't (say|explain|tell)|without|vague|generic|unhelpful)",),
    3: (r"password", r"rule|requirement|minimum|length|\b8\b|eight|short|hint|character"),
    4: (r"keyboard", r"hid|cover|behind|obscur|overlap|block|under|reach"),
    5: (r"search|filter", r"case|capital|upper-?case|lower-?case"),
    6: (r"\b(empty|blank|nameless|whitespace)\b", r"\btasks?\b|\bitems?\b|\btodos?\b", r"\badd|creat|accept|allow|sav|submit|insert|possible"),
    7: (r"header|title|greeting|heading|\bhi\b", r"cut|clip|truncat|crop|overflow|fixed|overlap|half|partly|partially"),
    8: (r"\b1 tasks\b|plural|singular|\bone task\b|grammar",),
    9: (r"empty.state|no[- ]results?|no (message|feedback|explanation).*(search|list|empty)|(search|list|screen).*\b(blank|nothing|empty)\b|\b(blank|empty)\b.*\b(list|screen|search|results?)\b",),
    10: (r"task|text|title|item|list|dark", r"dark|contrast|black", r"contrast|unreadable|illegible|invisible|readable|legible|see|dark (text|grey|gray)|black on"),
    11: (r"delet|remov|['\"“‘]?\bx\b['\"”’]?", r"confirm|undo|small|tiny|target|touch|\d+ ?(dp|pt|px)|accident|warning|size"),
}
WORDS = {bug: [re.compile(p, re.I) for p in patterns] for bug, patterns in WORDS.items()}


def bugs_in(title):
    return {bug for bug, patterns in WORDS.items() if all(p.search(title) for p in patterns)}


def said(name, titles):
    found = set().union(*map(bugs_in, titles)) if titles else set()
    others = sum(not bugs_in(t) for t in titles)
    return (f"{name}: {len(found)} of {len(WORDS)} ({', '.join(map(str, sorted(found))) or 'none'}), "
            f"{len(titles)} reports, {others} about something else")


def main(argv=None):
    args = sys.argv[1:] if argv is None else argv
    if len(args) not in (1, 2) or args[1:] not in ([], ["--one"]):
        sys.exit(__doc__)
    folder = Path(args[0])
    if args[1:]:
        try:
            data = json.loads((folder / "findings.json").read_text(encoding="utf-8"))
        except (OSError, ValueError):
            data = None
        issues = data.get("issues") if isinstance(data, dict) else None
        titles = [summarize.text(i.get("title")) for i in issues if isinstance(i, dict)] if isinstance(issues, list) else []
        print("demo score: " + said(re.sub(r"[^\w.-]", "", folder.name), titles))
        return
    findings, _ = summarize.load(folder)
    for persona in sorted({f["persona"] for f in findings}):
        print(said(persona, [f["title"] for f in findings if f["persona"] == persona]))
    print(said("together", [f["title"] for f in findings]))


if __name__ == "__main__":
    main()
