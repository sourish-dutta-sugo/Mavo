"""Accessibility check of one screen, printed under the element list by screen.py.

Flags two things a screen reader user or a shaky thumb runs into:
- controls with no name (nothing for TalkBack or VoiceOver to read out),
- touch targets under the platform minimum: 48 dp on Android, 44 pt on iOS.
Elements cut by the edge of a scrolling list or of the screen are skipped,
and so are big containers, keyboards and system switches. Returns one line,
or None when the screen passes."""
import math
import re

MAX_LISTED = 4


def _is_number(v):
    return isinstance(v, (int, float)) and not isinstance(v, bool) and math.isfinite(v)


def _valid_screen(w, h):
    return _is_number(w) and _is_number(h) and w > 0 and h > 0


def _clean_text(v):
    return " ".join(v.split()) if isinstance(v, str) else ""


def _box(x, y, w, h):
    if not (_is_number(x) and _is_number(y) and _is_number(w) and _is_number(h) and w > 0 and h > 0):
        return None
    x2, y2 = x + w, y + h
    return (x, y, x2, y2) if math.isfinite(x2) and math.isfinite(y2) else None


def _line(noname, small, unit, minimum):
    parts = []
    if noname:
        at = " ".join(f"({x},{y})" for x, y in noname[:MAX_LISTED])
        more = f" and {len(noname) - MAX_LISTED} more" if len(noname) > MAX_LISTED else ""
        parts.append(f"{len(noname)} control{'s' if len(noname) > 1 else ''} with no name at {at}{more}")
    if small:
        quoted = ['"%s" ' % n if n else "" for n, _, _, _, _ in small[:MAX_LISTED]]
        at = ", ".join(f"{q}{w}x{h} {unit} at ({x},{y})" for q, (_, w, h, x, y) in zip(quoted, small[:MAX_LISTED]))
        more = f" and {len(small) - MAX_LISTED} more" if len(small) > MAX_LISTED else ""
        parts.append(f"{len(small)} touch target{'s' if len(small) > 1 else ''} under {minimum} {unit}: {at}{more}")
    if not parts:
        return None
    return "accessibility check (confirm on the screenshot): " + "; ".join(parts)


def _cut(box, frames, small_is_height):
    """True if box touches or crosses the edge of one of frames (scroll areas, screen) along its small side."""
    x1, y1, x2, y2 = box
    for fx1, fy1, fx2, fy2 in frames:
        if small_is_height and (y1 <= fy1 or y2 >= fy2):
            return True
        if not small_is_height and (x1 <= fx1 or x2 >= fx2):
            return True
    return False


# ---------- Android: uiautomator dump ----------

def _bounds(n):
    b = re.findall(r"-?\d+", n.get("bounds", ""))
    return tuple(map(int, b)) if len(b) == 4 else None


def _name(n):
    for m in n.iter("node"):
        t = _clean_text(m.get("text")) or _clean_text(m.get("content-desc"))
        if t:
            return t
    return ""


def android(root, density, w, h):
    """root: <hierarchy> element of `uiautomator dump`; density: dpi from `wm density`; w, h: screen in pixels."""
    if root is None or not _valid_screen(w, h):
        return None
    noname, small, seen = [], [], set()
    screen = (0, 0, w, h)
    valid_density = _is_number(density) and density > 0

    def visit(n, scrolls):
        b = _bounds(n)
        if b and n.get("scrollable") == "true":
            scrolls = scrolls + [b]
        active = n.get("clickable") == "true" or n.get("long-clickable") == "true" or n.get("checkable") == "true"
        if b and active and n.get("enabled") != "false":
            x1, y1, x2, y2 = b
            if x2 > x1 and y2 > y1:
                cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
                if 0 <= cx <= w and 0 <= cy <= h and (b, "a") not in seen:
                    seen.add((b, "a"))
                    name = _name(n)
                    big = (x2 - x1) * (y2 - y1) > 0.4 * w * h
                    if not name and not big:
                        noname.append((cx, cy))
                    if valid_density:
                        wdp, hdp = round((x2 - x1) * 160 / density), round((y2 - y1) * 160 / density)
                        if min(wdp, hdp) < 48 and not _cut(b, scrolls + [screen], hdp <= wdp):
                            small.append((name[:30], wdp, hdp, cx, cy))
        for c in n:
            if c.tag == "node":
                visit(c, scrolls)

    for top in root:
        if top.tag == "node":
            visit(top, [])
    return _line(noname, small, "dp", 48)


# ---------- iOS: `axe describe-ui` ----------

ACTIVE = ("Button", "Link", "Tab", "Switch", "Slider", "Cell", "MenuItem", "Stepper", "SegmentedControl")
SCROLLING = ("ScrollView", "Table", "CollectionView", "List", "WebView")


def _ios_kind(n):
    return _clean_text(n.get("type")) or _clean_text(n.get("role_description"))


def _ios_name(n):
    label = _clean_text(n.get("AXLabel")) or _clean_text(n.get("title"))
    if label:
        return label
    children = n.get("children")
    if isinstance(children, list):
        for c in children:
            if isinstance(c, dict):
                label = _ios_name(c)
                if label:
                    return label
    return ""


def ios(tree, wpt, hpt):
    """tree: JSON of `axe describe-ui`; wpt, hpt: screen size in points."""
    if not _valid_screen(wpt, hpt):
        return None
    noname, small, seen = [], [], set()
    screen = (0, 0, wpt, hpt)

    def visit(n, scrolls):
        if isinstance(n, list):
            for c in n:
                visit(c, scrolls)
            return
        if not isinstance(n, dict):
            return
        kind = _ios_kind(n)
        if "Keyboard" in kind or kind == "Key":
            return
        f = n.get("frame")
        box = _box(f.get("x"), f.get("y"), f.get("width"), f.get("height")) if isinstance(f, dict) else None
        if box and kind in SCROLLING:
            scrolls = scrolls + [box]
        if box and kind in ACTIVE and n.get("enabled", True) is not False:
            x1, y1, x2, y2 = box
            fw, fh = x2 - x1, y2 - y1
            cx, cy = round(x1 + fw / 2), round(y1 + fh / 2)
            on_screen = 0 <= cx <= wpt and 0 <= cy <= hpt
            if on_screen and (cx, cy, kind) not in seen:
                seen.add((cx, cy, kind))
                name = _ios_name(n)
                big = fw * fh > 0.4 * wpt * hpt
                if not name and not big:
                    noname.append((cx, cy))
                wd, hd = round(fw), round(fh)
                if kind not in ("Switch", "Cell", "Slider") and min(wd, hd) < 44 \
                        and not _cut(box, scrolls + [screen], hd <= wd):
                    small.append((name[:30], wd, hd, cx, cy))
        children = n.get("children")
        if isinstance(children, list):
            visit(children, scrolls)

    visit(tree, [])
    return _line(noname, small, "pt", 44)


# ---------- Web: the element list of scripts/web/browser.py ----------

def web(elements, w, h):
    """elements: dicts with kind, name, x, y, w, h, inline (CSS px); w, h: viewport in CSS px.
    Targets under 24 px follow WCAG 2.5.8; links inside a line of text are left out, as it allows."""
    if not _valid_screen(w, h) or isinstance(elements, (str, bytes, dict)):
        return None
    try:
        items = iter(elements)
    except TypeError:
        return None
    noname, small = [], []
    screen = (0, 0, w, h)
    for e in items:
        if not isinstance(e, dict) or e.get("kind") not in ("button", "field"):
            continue
        box = _box(e.get("x"), e.get("y"), e.get("w"), e.get("h"))
        if box is None:
            continue
        x1, y1, x2, y2 = box
        ew, eh = x2 - x1, y2 - y1
        cx, cy = round(x1 + ew / 2), round(y1 + eh / 2)
        if not (0 <= cx <= w and 0 <= cy <= h):
            continue
        name = _clean_text(e.get("name"))
        if not name and ew * eh <= 0.4 * w * h:
            noname.append((cx, cy))
        wd, hd = round(ew), round(eh)
        if min(wd, hd) < 24 and not e.get("inline") and not _cut(box, [screen], hd <= wd):
            small.append((name[:30], wd, hd, cx, cy))
    return _line(noname, small, "px", 24)
