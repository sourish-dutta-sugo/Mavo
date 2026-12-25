"""Puts the phone in the state your app needs before a tester opens it: permissions, files, a deep
link, a text message, an iOS push, and an optional pre-run setup brief.

Usage:
  python3 scripts/fixtures.py check                                        every fixtures/*.json is valid
  python3 scripts/fixtures.py state --app-id ID --platform android|ios     before the app opens
  python3 scripts/fixtures.py start --app-id ID --platform android|ios     right after it opened
  python3 scripts/fixtures.py setup-brief --app-id ID [--brief PATH]       the setup brief to run, if any

The file is the first fixtures/*.json whose app_id is this app's (docs/fixtures.md):
{
  "app_id": ["com.example.app"],
  "setup_brief": "briefs/sign_in.md",
  "android": {
    "permissions": ["android.permission.POST_NOTIFICATIONS"],
    "appops": {"MANAGE_EXTERNAL_STORAGE": "allow"},
    "files": [{"from": "deck.apkg", "to": "/sdcard/Download/deck.apkg"}],
    "start_url": "myapp://welcome",
    "sms": [{"from": "+15550100", "text": "Your code is 123456"}]
  },
  "ios": {"permissions": ["photos"], "start_url": "myapp://welcome", "push": [{"aps": {"alert": "Hello"}}]}
}
The Android state is put back before every replay (scripts/device_state.py), which clears the
data of the app and its permissions with them.

A file that is not valid stops the run: the state would not be the one you asked for. A command
the phone refuses is counted, not fatal. Prints counts only, never a text, a number or a URL.
No password here: this file is in the repository. Use the TEST_ACCOUNT secret.
"""
import argparse
import json
import os
import re
import shlex
import stat
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
APP_ID = re.compile(r"[A-Za-z0-9._-]{1,200}")
WORD = re.compile(r"[A-Za-z][A-Za-z0-9_.-]{0,150}")
MODES = ("allow", "deny", "ignore", "default")
PHONE_PATH = re.compile(r"/sdcard/[A-Za-z0-9 _./-]{1,200}")
BRIEF_PATH = re.compile(r"briefs/[A-Za-z0-9_./-]{1,180}\.md")
NUMBER = re.compile(r"\+?[0-9]{3,15}")
URL = re.compile(r"[A-Za-z][A-Za-z0-9+.-]*:[^\s'\"\\`$<>]{1,2000}")
KEYS = {"android": {"permissions", "appops", "files", "start_url", "sms"}, "ios": {"permissions", "start_url", "push"}}


class Invalid(ValueError):
    """The fixture file cannot be used. The message names the entry, never its value."""


def _need(good, what):
    if not good:
        raise Invalid(what)


def _list(value, what):
    _need(isinstance(value, list), f"{what} must be a list")
    return value


def _source(folder, name):
    """The file to push: a regular file inside the fixtures folder, reached through no link."""
    _need(isinstance(name, str) and name and not Path(name).is_absolute() and ".." not in Path(name).parts, "files: from must be a path inside fixtures/")
    path = folder
    for part in Path(name).parts:
        path = path / part
        _need(not path.is_symlink(), "files: from goes through a link")
    try:
        _need(stat.S_ISREG(path.lstat().st_mode), "files: from is not a file")
    except OSError:
        raise Invalid("files: from is missing in fixtures/") from None
    return path


def brief_path(name, root=ROOT):
    """A regular brief file under briefs/, plain path, reached through no link."""
    _need(isinstance(name, str) and BRIEF_PATH.fullmatch(name) and ".." not in Path(name).parts,
          "setup_brief must be a plain path like briefs/<name>.md")
    path = Path(root)
    for part in Path(name).parts:
        path = path / part
        _need(not path.is_symlink(), "setup_brief goes through a link")
    try:
        _need(stat.S_ISREG(path.lstat().st_mode), "setup_brief is not a file")
    except OSError:
        raise Invalid("setup_brief is missing in briefs/") from None
    return "/".join(Path(name).parts)


def parse(data, folder, root=ROOT):
    """The fixture, checked: {"apps": [...], "setup_brief": ..., "android": {...}, "ios": {...}}. Raises Invalid."""
    _need(isinstance(data, dict), "the file must hold a JSON object")
    unknown = sorted(set(data) - {"app_id", "setup_brief", "android", "ios"})
    _need(not unknown, "unknown entry at the top: only app_id, setup_brief, android and ios")
    apps = data.get("app_id")
    apps = [apps] if isinstance(apps, str) else apps
    _need(isinstance(apps, list) and apps and all(isinstance(a, str) and APP_ID.fullmatch(a) for a in apps), "app_id must be an app id or a list of them")
    setup = data.get("setup_brief")
    out = {"apps": apps, "setup_brief": brief_path(setup, root) if setup is not None else None}
    for platform, known in KEYS.items():
        part = data.get(platform, {})
        _need(isinstance(part, dict), f"{platform} must be an object")
        _need(not set(part) - known, f"{platform}: unknown entry, only {', '.join(sorted(known))}")
        permissions = _list(part.get("permissions", []), f"{platform}: permissions")
        _need(all(isinstance(p, str) and WORD.fullmatch(p) for p in permissions), f"{platform}: a permission is not a name")
        kept = {"permissions": permissions}
        url = part.get("start_url")
        _need(url is None or (isinstance(url, str) and URL.fullmatch(url)), f"{platform}: start_url is not a URL")
        kept["start_url"] = url
        if platform == "android":
            ops = part.get("appops", {})
            _need(isinstance(ops, dict) and all(WORD.fullmatch(op) and mode in MODES for op, mode in ops.items()),
                  f"android: appops must be {{name: {' | '.join(MODES)}}}")
            files = []
            for f in _list(part.get("files", []), "android: files"):
                _need(isinstance(f, dict) and set(f) == {"from", "to"}, "android: a file needs from and to")
                _need(isinstance(f["to"], str) and PHONE_PATH.fullmatch(f["to"]) and ".." not in f["to"], "android: files: to must be under /sdcard/")
                files.append((_source(folder, f["from"]), f["to"]))
            messages = []
            for m in _list(part.get("sms", []), "android: sms"):
                _need(isinstance(m, dict) and isinstance(m.get("from"), str) and NUMBER.fullmatch(m["from"]), "android: sms: from must be a phone number")
                _need(isinstance(m.get("text"), str) and m["text"].strip() and m["text"].isprintable(), "android: sms: text must be one line")
                messages.append((m["from"], m["text"]))
            kept.update(appops=ops, files=files, sms=messages)
        else:
            push = _list(part.get("push", []), "ios: push")
            _need(all(isinstance(p, dict) and "aps" in p for p in push), "ios: a push needs an aps entry")
            kept["push"] = push
        out[platform] = kept
    return out


def load(path, root=ROOT):
    path = Path(path)
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        raise Invalid("not readable as JSON") from None
    return parse(data, path.parent, root)


def find(app_id, folder=None, root=ROOT):
    """The fixture of this app, or None. Raises Invalid when a file of the folder is not valid."""
    for path in sorted(Path(folder or os.environ.get("FIXTURES_DIR") or ROOT / "fixtures").glob("*.json")):
        try:
            fixture = load(path, root)
        except Invalid as problem:
            raise Invalid(f"{path.name}: {problem}") from None
        if app_id in fixture["apps"]:
            return fixture
    return None


def android_commands(fixture, app_id, stage):
    """[(what, command)] for adb."""
    part = fixture["android"]
    if stage == "state":
        return ([("permission", ["adb", "shell", "pm", "grant", app_id, p]) for p in part["permissions"]]
                + [("app op", ["adb", "shell", "appops", "set", app_id, op, mode]) for op, mode in part["appops"].items()]
                + [("file", ["adb", "push", str(source), to]) for source, to in part["files"]])
    # adb joins its arguments into one command for the phone's shell: the URL is quoted for it
    link = part["start_url"]
    return (([("link", ["adb", "shell", "am", "start", "-W", "-a", "android.intent.action.VIEW", "-d", shlex.quote(link), "-p", app_id])] if link else [])
            + [("text message", ["adb", "emu", "sms", "send", number, text]) for number, text in part["sms"]])


def ios_commands(fixture, app_id, stage, udid, payloads):
    """[(what, command)] for simctl. payloads: a folder for the push files."""
    part = fixture["ios"]
    if stage == "state":
        return [("permission", ["xcrun", "simctl", "privacy", udid, "grant", p, app_id]) for p in part["permissions"]]
    found = [("link", ["xcrun", "simctl", "openurl", udid, part["start_url"]])] if part["start_url"] else []
    for i, push in enumerate(part["push"]):
        path = Path(payloads) / f"push-{i}.json"
        path.write_text(json.dumps(push), encoding="utf-8")
        found.append(("push", ["xcrun", "simctl", "push", udid, app_id, str(path)]))
    return found


def run_all(commands, run):
    """Runs them in order. Returns {what: [done, asked]}. A refusal of `pm grant` or `am` is told in words, with exit code 0."""
    counts = {}
    for what, command in commands:
        code, said = run(command)
        done, asked = counts.get(what, (0, 0))
        refused = code != 0 or re.search(r"^(Error|Exception|KO|java\.lang\.|Unknown operation)", said or "", re.M)
        counts[what] = (done + (not refused), asked + 1)
    return counts


def words(counts):
    return ", ".join(f"{done} of {asked} {what}{'s' if asked > 1 else ''}" for what, (done, asked) in counts.items())


def run_tool(command, env=None):
    try:
        done = subprocess.run(command, env=env, capture_output=True, text=True, errors="replace", timeout=60, check=False)
        return done.returncode, done.stdout + done.stderr
    except (OSError, subprocess.TimeoutExpired):
        return 1, ""


def main(argv=None, run=run_tool, root=ROOT):
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("stage", choices=("check", "state", "start", "setup-brief"))
    parser.add_argument("--app-id", default="")
    parser.add_argument("--platform", choices=("android", "ios"), default="android")
    parser.add_argument("--folder")
    parser.add_argument("--brief", default="")
    args = parser.parse_args(argv)
    try:
        if args.stage == "setup-brief" and args.brief:
            if args.brief != "none":
                print(brief_path(args.brief, root))
            return 0
        fixture = find(args.app_id, args.folder, root)
        if args.stage == "check" or not fixture:
            return 0
        if args.stage == "setup-brief":
            if fixture.get("setup_brief"):
                print(fixture["setup_brief"])
            return 0
        with tempfile.TemporaryDirectory() as payloads:
            commands = (android_commands(fixture, args.app_id, args.stage) if args.platform == "android"
                        else ios_commands(fixture, args.app_id, args.stage, os.environ.get("UDID", ""), payloads))
            counts = run_all(commands, run)
    except Invalid as problem:
        print(f"::error title=fixtures::{problem}")
        return 1
    if counts:
        short = any(done < asked for done, asked in counts.values())
        print(f"{'::warning title=fixtures::' if short else 'fixtures: '}{words(counts)} set")
    return 0


if __name__ == "__main__":
    sys.exit(main())
