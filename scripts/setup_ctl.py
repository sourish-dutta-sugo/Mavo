"""Text-only phone controller for the optional pre-run setup stage (docs/fixtures.md).

Runs one gesture or input action on the Android emulator or iOS Simulator and immediately
prints the visible accessibility tree elements (centres and bounds), with no PNG screenshots,
no accessibility checks and no progress log entries.

Usage:
  python3 scripts/setup_ctl.py --platform android|ios inspect
  python3 scripts/setup_ctl.py --platform android|ios tap X Y
  python3 scripts/setup_ctl.py --platform android|ios tap-type X Y "TEXT"
  python3 scripts/setup_ctl.py --platform android|ios type "TEXT"
  python3 scripts/setup_ctl.py --platform android|ios scroll down|up
  python3 scripts/setup_ctl.py --platform android|ios back | dismiss-sheet | enter | wait [SEC]
  python3 scripts/setup_ctl.py --platform android|ios done [SCREEN]
  python3 scripts/setup_ctl.py --platform android|ios blocked [REASON]
"""
import argparse
import contextlib
import io
import json
import math
import os
import re
import subprocess
import sys
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import ecr_trace  # noqa: E402
from android import type as android_type  # noqa: E402
from ios import screen as ios_screen  # noqa: E402
from ios import type as ios_type  # noqa: E402

MAX_ELEMENTS = 65
COMMANDS = ("inspect", "tap", "tap-type", "type", "scroll", "back", "dismiss-sheet", "enter", "wait", "done", "blocked")


def _coord(raw):
    try:
        val = float(raw)
    except (TypeError, ValueError):
        raise ValueError("coordinates must be finite numbers") from None
    if not math.isfinite(val):
        raise ValueError("coordinates must be finite numbers")
    return int(round(val))


def _wait_seconds(raw):
    try:
        val = float(raw)
    except (TypeError, ValueError):
        raise ValueError("wait duration must be a finite number") from None
    if not math.isfinite(val):
        raise ValueError("wait duration must be a finite number")
    return min(max(val, 0.2), 10.0)


def _parse_args(cmd, rest):
    if cmd == "tap":
        return (_coord(rest[0]), _coord(rest[1])) if len(rest) >= 2 else None
    if cmd == "tap-type":
        return (_coord(rest[0]), _coord(rest[1]), rest[2]) if len(rest) >= 3 else None
    if cmd == "type":
        return (rest[0],) if len(rest) >= 1 else None
    if cmd == "scroll":
        direction = rest[0] if rest else "down"
        return (direction,) if direction in ("down", "up") else None
    if cmd == "wait":
        return (_wait_seconds(rest[0]) if rest else 2.0,)
    return ()


def _update_state(extra=None):
    """Increments the setup step counter in SETUP_STATE_FILE and merges optional status fields."""
    target = os.environ.get("SETUP_STATE_FILE")
    if not target:
        return
    path = Path(target)
    data = {}
    try:
        loaded = json.loads(path.read_text(encoding="utf-8"))
        if isinstance(loaded, dict):
            data = loaded
    except (OSError, ValueError):
        data = {}
    steps = data.get("steps")
    data["steps"] = (steps if isinstance(steps, int) and not isinstance(steps, bool) else 0) + 1
    if extra:
        data.update(extra)
    ecr_trace._write_text_atomic(path, json.dumps(data, ensure_ascii=False) + "\n")


def _print_elements(unit, w, h, lines):
    print(f"UI ({w}x{h} {unit}, {len(lines)} elements):")
    if not lines:
        print("(no accessible elements visible yet — try `wait 2`)")
        return
    if len(lines) > MAX_ELEMENTS:
        controls = [line for line in lines if line.startswith(("- button ", "- field ", "- switch "))]
        texts = [line for line in lines if not line.startswith(("- button ", "- field ", "- switch "))]
        kept = (controls + texts)[:MAX_ELEMENTS]
        for line in kept:
            print(line)
        print(f"... ({len(lines) - len(kept)} more elements omitted; scroll if what you need is below)")
    else:
        for line in lines:
            print(line)


# ---------- iOS (AXe + simctl) ----------

def _ios_axe(*args, udid, runner=subprocess.run):
    return runner(["axe", *args, "--udid", udid], capture_output=True, text=True, timeout=30)


def _ios_walk(node, acc):
    if isinstance(node, list):
        for child in node:
            _ios_walk(child, acc)
        return
    if not isinstance(node, dict):
        return
    frame = node.get("frame")
    label = ios_screen._one_line(node.get("AXLabel")) or ios_screen._one_line(node.get("title"))
    value = ios_screen._one_line(node.get("AXValue") or "")
    kind = ios_screen._one_line(node.get("type")) or ios_screen._one_line(node.get("role_description"))
    interactive = any(k in kind for k in ("Field", "Switch", "CheckBox", "Toggle")) or kind in ("Button", "TextArea", "Link", "Tab")
    if isinstance(frame, dict) and frame and (label or value or interactive):
        acc.append((kind, label, value, frame))
    _ios_walk(node.get("children") or [], acc)


def _ios_viewport(tree):
    root = tree[0] if isinstance(tree, list) and tree else tree
    frame = root.get("frame") if isinstance(root, dict) else None
    w = int(frame["width"]) if isinstance(frame, dict) and ios_screen._finite_number(frame.get("width")) else 0
    h = int(frame["height"]) if isinstance(frame, dict) and ios_screen._finite_number(frame.get("height")) else 0
    if w >= 300 and h >= 400:
        return w, h
    memo = Path(os.environ.get("RUNNER_TEMP", "/tmp")) / "width_points"
    try:
        w = int(memo.read_text(encoding="utf-8").strip())
    except (OSError, ValueError):
        w = 390
    w = max(w, 320)
    return w, max(h, round(w * 2.16))


def _ios_describe(udid, runner=subprocess.run, sleeper=time.sleep):
    for attempt in range(2):
        raw = _ios_axe("describe-ui", udid=udid, runner=runner).stdout or ""
        try:
            tree = json.loads(raw)
        except ValueError:
            tree = []
        els = []
        _ios_walk(tree, els)
        wpt, hpt = _ios_viewport(tree)
        lines, seen = [], set()
        for kind, label, value, frame in els:
            kind = ios_screen._one_line(kind)
            label = ios_screen._one_line(label)
            value = ios_screen._one_line(value)
            if kind in ("Application", "Window", "ScrollBar"):
                continue
            rect = ios_screen._frame_rect(frame)
            if rect is None:
                continue
            x, y, width, height = rect
            cx, cy = round(x + width / 2), round(y + height / 2)
            if not (0 <= cx <= wpt and 0 <= cy <= hpt) or (label, value, cx, cy) in seen:
                continue
            seen.add((label, value, cx, cy))
            name = "field" if "Field" in kind or kind == "TextArea" else (
                "switch" if any(k in kind for k in ("Switch", "CheckBox", "Toggle")) or value in ("0", "1") else (
                    "button" if kind in ("Button", "Link", "Cell", "Tab") else "text"))
            extra = f' value "{value[:40]}"' if value and value != label else ""
            bounds = f" bounds=({round(x)},{round(y)},{round(width)},{round(height)})" if (name in ("switch", "field") or height > 70) else ""
            lines.append(f'- {name} "{(label or value)[:70]}"{extra} centre=({cx},{cy}){bounds}')
        if lines or attempt == 1:
            return wpt, hpt, lines
        sleeper(1.0)
    return 390, 844, []


# ---------- Android (adb + uiautomator) ----------

def _adb_bin():
    return os.environ.get("ECR_REAL_ADB") or "adb"


def _adb_run(*args, runner=subprocess.run):
    done = runner([_adb_bin(), *args], capture_output=True, text=True, errors="replace", timeout=30)
    return done.returncode, done.stdout or ""


def _android_size(runner=subprocess.run):
    memo = Path(os.environ.get("RUNNER_TEMP", "/tmp")) / "setup_wm_size"
    try:
        cached = memo.read_text(encoding="utf-8").strip()
        m = re.fullmatch(r"(\d+)x(\d+)", cached)
        if m:
            return int(m.group(1)), int(m.group(2))
    except OSError:
        pass
    _, out = _adb_run("shell", "wm", "size", runner=runner)
    found = re.findall(r"(\d+)x(\d+)", out)
    if found:
        w, h = int(found[-1][0]), int(found[-1][1])
        if w > 0 and h > 0:
            try:
                memo.write_text(f"{w}x{h}", encoding="utf-8")
            except OSError:
                pass
            return w, h
    return 1080, 2400


def _android_describe(runner=subprocess.run, sleeper=time.sleep):
    w, h = _android_size(runner=runner)
    for attempt in range(2):
        _adb_run("shell", "uiautomator", "dump", "/data/local/tmp/ui.xml", runner=runner)
        _, xml = _adb_run("exec-out", "cat", "/data/local/tmp/ui.xml", runner=runner)
        idx = xml.find("<")
        root = ecr_trace.parse_xml_bytes(xml[idx:].encode("utf-8")) if idx >= 0 else None
        lines, seen = [], set()
        if root is not None:
            for node in root.iter("node"):
                text = " ".join((node.get("text") or "").split())
                desc = " ".join((node.get("content-desc") or "").split())
                cls = node.get("class") or ""
                edit = cls.endswith("EditText")
                checkable = node.get("checkable") == "true" or any(k in cls for k in ("Switch", "CheckBox", "ToggleButton"))
                nums = re.findall(r"-?\d+", node.get("bounds") or "")
                if not (text or desc or edit or checkable) or len(nums) != 4:
                    continue
                x1, y1, x2, y2 = map(int, nums)
                if x2 <= x1 or y2 <= y1:
                    continue
                cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
                if not (0 <= cx <= w and 0 <= cy <= h):
                    continue
                checked = node.get("checked")
                val = ("1" if checked == "true" else "0") if checkable and checked in ("true", "false") else ""
                key = (text or desc, val, cx, cy)
                if key in seen:
                    continue
                seen.add(key)
                name = "field" if edit else ("switch" if checkable else ("button" if node.get("clickable") == "true" else "text"))
                extra = f' value "{val}"' if val else ""
                bw, bh = x2 - x1, y2 - y1
                bounds = f" bounds=({x1},{y1},{bw},{bh})" if (name in ("switch", "field") or bh > 180) else ""
                lines.append(f'- {name} "{(text or desc)[:70]}"{extra} centre=({cx},{cy}){bounds}')
        if lines or attempt == 1:
            return w, h, lines
        sleeper(1.0)
    return w, h, []


def _android_type(text, runner=subprocess.run):
    lines = android_type.prepare_lines(text)
    for args in (("shell", "input", "keyevent", "KEYCODE_MOVE_END"),
                 ("shell", "input", "keyevent", *(["67"] * 40))):
        rc, _ = _adb_run(*args, runner=runner)
        if rc != 0:
            return rc
    for idx, line in enumerate(lines):
        if idx > 0:
            rc, _ = _adb_run("shell", "input", "keyevent", "KEYCODE_ENTER", runner=runner)
            if rc != 0:
                return rc
        if line:
            rc, _ = _adb_run("shell", "input", "text", android_type.quote_adb_text(line), runner=runner)
            if rc != 0:
                return rc
    return 0


def run_command(platform, cmd, rest, runner=subprocess.run, sleeper=time.sleep):
    if cmd == "done":
        screen = " ".join(rest).strip() or "target"
        _update_state({"ready": True, "screen": screen})
        print("SETUP_DONE: target screen reached. Stop now.")
        return 0
    if cmd == "blocked":
        reason = " ".join(rest).strip() or "blocked before target screen"
        _update_state({"ready": False, "reason": reason})
        print("SETUP_BLOCKED: stop now.")
        return 0

    udid = os.environ.get("UDID") or "" if platform == "ios" else ""
    if platform == "ios" and not udid:
        print("setup_ctl: UDID is not set", file=sys.stderr)
        return 2
    parsed = _parse_args(cmd, rest)
    if parsed is None:
        return 2

    _update_state()
    if platform == "ios":
        if cmd == "tap":
            x, y = parsed
            _ios_axe("tap", "-x", str(x), "-y", str(y), udid=udid, runner=runner)
            sleeper(0.9)
        elif cmd == "tap-type":
            x, y, text = parsed
            _ios_axe("tap", "-x", str(x), "-y", str(y), udid=udid, runner=runner)
            sleeper(0.5)
            with contextlib.redirect_stdout(io.StringIO()):
                rc = ios_type.type_text(text, udid, run=runner)
            if rc != 0:
                print("setup_ctl: failed to type text on iOS", file=sys.stderr)
                return rc
            sleeper(0.5)
        elif cmd == "type":
            with contextlib.redirect_stdout(io.StringIO()):
                rc = ios_type.type_text(parsed[0], udid, run=runner)
            if rc != 0:
                print("setup_ctl: failed to type text on iOS", file=sys.stderr)
                return rc
            sleeper(0.5)
        elif cmd == "scroll":
            (direction,) = parsed
            wpt, hpt, _ = _ios_describe(udid, runner=runner, sleeper=sleeper)
            cx = wpt // 2
            sy, ey = (hpt * 3 // 4, hpt // 4) if direction == "down" else (hpt // 4, hpt * 3 // 4)
            _ios_axe("swipe", "--start-x", str(cx), "--start-y", str(sy), "--end-x", str(cx), "--end-y", str(ey),
                     "--duration", "0.45", udid=udid, runner=runner)
            sleeper(0.8)
        elif cmd == "back":
            wpt, hpt, _ = _ios_describe(udid, runner=runner, sleeper=sleeper)
            _ios_axe("gesture", "swipe-from-left-edge", "--screen-width", str(wpt), "--screen-height", str(hpt), udid=udid, runner=runner)
            sleeper(0.8)
        elif cmd == "dismiss-sheet":
            wpt, hpt, _ = _ios_describe(udid, runner=runner, sleeper=sleeper)
            cx = wpt // 2
            _ios_axe("swipe", "--start-x", str(cx), "--start-y", str(hpt // 6), "--end-x", str(cx), "--end-y", str(hpt * 5 // 6),
                     "--duration", "0.5", udid=udid, runner=runner)
            sleeper(0.8)
        elif cmd == "enter":
            _ios_axe("key", "40", udid=udid, runner=runner)
            sleeper(0.7)
        elif cmd == "wait":
            sleeper(parsed[0])
        wpt, hpt, lines = _ios_describe(udid, runner=runner, sleeper=sleeper)
        _print_elements("pt", wpt, hpt, lines)
        return 0

    # Android
    if cmd == "tap":
        x, y = parsed
        _adb_run("shell", "input", "tap", str(x), str(y), runner=runner)
        sleeper(0.9)
    elif cmd == "tap-type":
        x, y, text = parsed
        _adb_run("shell", "input", "tap", str(x), str(y), runner=runner)
        sleeper(0.5)
        rc = _android_type(text, runner=runner)
        if rc != 0:
            print("setup_ctl: failed to type text on Android", file=sys.stderr)
            return rc
        sleeper(0.5)
    elif cmd == "type":
        rc = _android_type(parsed[0], runner=runner)
        if rc != 0:
            print("setup_ctl: failed to type text on Android", file=sys.stderr)
            return rc
        sleeper(0.5)
    elif cmd == "scroll":
        (direction,) = parsed
        w, h = _android_size(runner=runner)
        cx = w // 2
        sy, ey = (h * 3 // 4, h // 4) if direction == "down" else (h // 4, h * 3 // 4)
        _adb_run("shell", "input", "swipe", str(cx), str(sy), str(cx), str(ey), "400", runner=runner)
        sleeper(0.8)
    elif cmd in ("back", "dismiss-sheet"):
        _adb_run("shell", "input", "keyevent", "KEYCODE_BACK", runner=runner)
        sleeper(0.8)
    elif cmd == "enter":
        _adb_run("shell", "input", "keyevent", "KEYCODE_ENTER", runner=runner)
        sleeper(0.7)
    elif cmd == "wait":
        sleeper(parsed[0])
    w, h, lines = _android_describe(runner=runner, sleeper=sleeper)
    _print_elements("px", w, h, lines)
    return 0


def main(argv=None, runner=subprocess.run, sleeper=time.sleep):
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--platform", choices=("android", "ios"), required=True)
    ap.add_argument("command", choices=COMMANDS)
    ap.add_argument("rest", nargs="*")
    args = ap.parse_args(argv)
    try:
        return run_command(args.platform, args.command, args.rest, runner=runner, sleeper=sleeper)
    except ValueError as err:
        print(f"setup_ctl: {err}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
