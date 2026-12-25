"""Screenshot of the iOS simulator + visible elements (AXe accessibility tree).
Usage: python3 scripts/ios/screen.py <dir> <NN>
The PNG is resized to the screen size in POINTS, so a position read on the
image goes straight to `bash scripts/ios/gesture.sh tap X Y`. Also warns
when the app is no longer running or a crash report just appeared, and prints an
accessibility check (controls with no name, touch targets under 44 pt)."""
import json, math, os, subprocess, sys, time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
import a11y  # noqa: E402
import color_filter  # noqa: E402
import progress  # noqa: E402


def run(*a):
    return subprocess.run(list(a), capture_output=True, text=True, timeout=60).stdout


def _one_line(val):
    return " ".join(str(val).split()) if val is not None else ""


def _finite_number(val):
    return isinstance(val, (int, float)) and not isinstance(val, bool) and math.isfinite(val)


def _frame_rect(frame):
    if not isinstance(frame, dict):
        return None
    x, y, width, height = frame.get("x"), frame.get("y"), frame.get("width"), frame.get("height")
    if not (_finite_number(x) and _finite_number(y) and _finite_number(width) and _finite_number(height)):
        return None
    if width <= 0 or height <= 0:
        return None
    return x, y, width, height


def walk(n, acc):
    if isinstance(n, list):
        for c in n:
            walk(c, acc)
        return
    if not isinstance(n, dict):
        return
    f = n.get("frame")
    label = _one_line(n.get("AXLabel")) or _one_line(n.get("title"))
    value = _one_line(n.get("AXValue") or "")
    kind = _one_line(n.get("type")) or _one_line(n.get("role_description"))
    if isinstance(f, dict) and f and (label or value or "Field" in kind or kind in ("Button", "TextArea")):
        acc.append((kind, label, value, f))
    walk(n.get("children") or [], acc)


def resolve_width_points(tree, img_width, memo):
    root = tree[0] if isinstance(tree, list) and tree else tree
    frame = root.get("frame") if isinstance(root, dict) else None
    raw_w = frame.get("width") if isinstance(frame, dict) else None
    wpt = int(raw_w) if _finite_number(raw_w) else 0
    memo_path = Path(memo)
    if img_width > 0 and wpt >= 300 and img_width % wpt == 0:
        try:
            memo_path.write_text(str(wpt), encoding="utf-8")  # app in front: trust its frame
        except OSError:
            pass
        return wpt
    if memo_path.exists():
        try:
            cached = int(memo_path.read_text(encoding="utf-8").strip())
        except (OSError, ValueError):
            cached = 0
        if cached > 0:
            return cached  # system alert / home screen: reuse
    return max(1, img_width // 3)


def format_elements(els, wpt, hpt):
    lines, seen = [], set()
    for kind, label, value, f in els:
        kind = _one_line(kind)
        label = _one_line(label)
        value = _one_line(value)
        if kind in ("Application", "Window", "ScrollBar"):
            continue
        rect = _frame_rect(f)
        if rect is None:
            continue
        x, y, width, height = rect
        cx, cy = round(x + width / 2), round(y + height / 2)
        if not (0 <= cx <= wpt and 0 <= cy <= hpt) or (label, value, cx, cy) in seen:
            continue
        seen.add((label, value, cx, cy))
        name = "field" if "Field" in kind or kind == "TextArea" else ("button" if kind in ("Button", "Link", "Switch", "Cell", "Tab") else "text")
        extra = f' value "{value[:40]}"' if value and value != label else ""
        lines.append(f'- {name} "{(label or value)[:70]}"{extra} centre=({cx},{cy})')
    return lines


def bundle_of(report):
    """The bundle id in the first line of a crash report, "" when it cannot be read."""
    try:
        with open(report, encoding="utf-8", errors="replace") as f:
            head = json.loads(f.readline(20000))
        return str(head.get("bundleID") or "")
    except (OSError, ValueError, AttributeError):
        return ""


def main(argv=None):
    from PIL import Image

    args = sys.argv[1:] if argv is None else argv
    udid, app = os.environ["UDID"], os.environ.get("APP_ID", "")
    out, nn = Path(args[0]), args[1]
    stop = progress.stopped()
    if stop:
        print(stop)
        return
    out.mkdir(parents=True, exist_ok=True)
    raw = out / f"{nn}-raw.png"
    run("xcrun", "simctl", "io", udid, "screenshot", "--type=png", str(raw))
    try:
        tree = json.loads(run("axe", "describe-ui", "--udid", udid))
    except json.JSONDecodeError:
        tree = []
    els = []
    walk(tree, els)
    img = color_filter.apply(Image.open(raw).convert("RGB"))
    memo = Path(os.environ.get("RUNNER_TEMP", "/tmp")) / "width_points"
    wpt = resolve_width_points(tree, img.size[0], memo)
    scale = img.size[0] / wpt
    hpt = img.size[1] / scale
    img.resize((max(1, round(img.size[0] / scale)), max(1, round(hpt)))).save(out / f"{nn}.png")
    raw.unlink()
    print(f"screenshot: {out}/{nn}.png ({wpt}x{round(hpt)} points; positions on the image = positions to tap)")
    listed = format_elements(els, wpt, hpt)
    for line in listed:
        print(line)
    check = None
    try:
        check = a11y.ios(tree, wpt, hpt)
        if check:
            print(check)
    except Exception:  # the check must never break seeing the screen
        pass
    if app and app not in run("xcrun", "simctl", "spawn", udid, "launchctl", "list"):
        print("WARNING: the app is no longer running (crash or closed).")
    reports = Path.home() / "Library/Logs/DiagnosticReports"
    crashed = []
    for p in (reports.glob("*.ips") if reports.exists() else []):
        if time.time() - p.stat().st_mtime < 120:
            print(f"CRASH REPORT: {p.name} (less than 2 min ago)")
            if app and bundle_of(p) == app:
                crashed.append({"kind": "crash", "id": p.name})
    warning = progress.note(nn, listed, dict.fromkeys(t for _, label, value, _ in els for t in (label, value) if t), check, crashed)
    if warning:
        print(warning)


if __name__ == "__main__":
    main()
