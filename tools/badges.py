"""
Draws the README's buttons and badges as SVG, in light and dark versions.

    python tools/badges.py static docs/badges             # buttons + fixed badges (committed)
    python tools/badges.py live OUT VERSION DOWNLOADS      # version + downloads (badges branch)

Text is set in the viewer's UI font and stretched to a width measured with Inter SemiBold's
metrics (textLength), so a badge keeps its shape whatever font draws it.
"""
import os
import re
import sys
from xml.sax.saxutils import escape

# Advance widths of Inter SemiBold for ASCII 32..126, in units of 2816 per em.
_WIDTHS = [699, 870, 1115, 1811, 1828, 2376, 1866, 600, 1108, 1108, 1530, 1894, 831, 1312, 818, 1066,
           1878, 1354, 1750, 1835, 1875, 1781, 1825, 1653, 1819, 1825, 818, 831, 1894, 1894, 1894, 1532,
           2814, 2038, 1851, 2094, 2040, 1711, 1649, 2126, 2095, 774, 1579, 1906, 1594, 2552, 2086, 2182,
           1812, 2184, 1832, 1828, 1858, 2066, 2038, 2835, 1944, 1984, 1838, 1108, 1066, 1108, 1355, 1318,
           1400, 1618, 1775, 1626, 1775, 1669, 1062, 1761, 1726, 734, 734, 1602, 734, 2528, 1717, 1712,
           1759, 1759, 1117, 1546, 1070, 1713, 1622, 2358, 1584, 1622, 1582, 1108, 1008, 1108, 1894]
FONT = "Inter, -apple-system, 'Segoe UI', 'Noto Sans', Helvetica, Arial, sans-serif"


def text_width(text: str, size: float) -> float:
    return sum(_WIDTHS[ord(c) - 32] if 32 <= ord(c) < 127 else 1800 for c in text) / 2816 * size


# Icons on a 24-unit grid, drawn as 2-unit strokes.
ICONS = {
    "download": "M12 4v11M7 10l5 5 5-5M5 20h14",
    "obtainium": "M19.5 10A8 8 0 0 0 5.2 7.5M4.5 3.5v4h4M4.5 14a8 8 0 0 0 14.3 2.5M19.5 20.5v-4h-4",
    "tag": "M4 4h7l9 9-7 7-9-9zM8.5 8.5h.01",
    "android": "M4 18a8 8 0 0 1 16 0zM7.5 6 9 8.5M16.5 6 15 8.5M9.5 14h.01M14.5 14h.01",
    "license": "M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8zM14 3v5h5M9 13h6M9 17h4",
}

THEMES = {
    # Buttons: an outline in the page's text color.
    "button": {"light": "#1f2328", "dark": "#f0f6fc"},
    # Badges: a soft violet pill.
    "badge": {"light": ("#efebff", "#4a32b8"), "dark": ("#2a2350", "#d4caff")},
}


def icon(name: str, x: float, y: float, size: float, color: str) -> str:
    s = size / 24
    return (f'<path d="{ICONS[name]}" transform="translate({x:.2f} {y:.2f}) scale({s:.4f})" fill="none" '
            f'stroke="{color}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>')


def label(text: str, x: float, baseline: float, size: float, color: str) -> str:
    w = text_width(text, size)
    return (f'<text x="{x:.2f}" y="{baseline:.2f}" fill="{color}" font-family="{FONT}" font-size="{size}" '
            f'font-weight="600" textLength="{w:.2f}" lengthAdjust="spacingAndGlyphs">{escape(text)}</text>')


def svg(w: float, h: float, title: str, body: str) -> str:
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w:.0f}" height="{h:.0f}" '
            f'viewBox="0 0 {w:.0f} {h:.0f}" role="img" aria-label="{escape(title)}">'
            f'<title>{escape(title)}</title>{body}</svg>\n')


def button(text: str, icon_name: str, color: str) -> str:
    h, pad, ic, gap, size = 52, 24, 20, 10, 16
    w = round(pad + ic + gap + text_width(text, size) + pad)
    body = (f'<rect x="0.75" y="0.75" width="{w - 1.5}" height="{h - 1.5}" rx="{(h - 1.5) / 2}" '
            f'fill="none" stroke="{color}" stroke-width="1.5"/>'
            + icon(icon_name, pad, (h - ic) / 2, ic, color)
            + label(text, pad + ic + gap, h / 2 + size * 0.36, size, color))
    return svg(w, h, text, body)


def badge(text: str, icon_name: str, colors: tuple) -> str:
    bg, fg = colors
    h, pad, ic, gap, size = 26, 11, 14, 6, 12
    w = round(pad + ic + gap + text_width(text, size) + pad)
    body = (f'<rect width="{w}" height="{h}" rx="{h / 2}" fill="{bg}"/>'
            + icon(icon_name, pad, (h - ic) / 2, ic, fg)
            + label(text, pad + ic + gap, h / 2 + size * 0.36, size, fg))
    return svg(w, h, text, body)


def write(folder: str, name: str, make) -> None:
    os.makedirs(folder, exist_ok=True)
    for mode in ("light", "dark"):
        with open(os.path.join(folder, f"{name}-{mode}.svg"), "w", encoding="utf-8", newline="\n") as f:
            f.write(make(mode))


def downloads(n: int) -> str:
    if n < 1000:
        return f"{n} download" + ("" if n == 1 else "s")
    short = f"{n / 1000:.1f}".rstrip("0").rstrip(".") + "k" if n < 1_000_000 else f"{n / 1_000_000:.1f}".rstrip("0").rstrip(".") + "M"
    return f"{short} downloads"


# The Android version each API level shipped with (the badge shows the app's minSdk).
ANDROID_VERSIONS = {26: "8", 27: "8.1", 28: "9", 29: "10", 30: "11", 31: "12", 32: "12L", 33: "13", 34: "14", 35: "15", 36: "16"}


def min_android() -> str:
    """The app's minimum Android version, read from app/build.gradle.kts."""
    gradle = os.path.join(os.path.dirname(__file__), "..", "app", "build.gradle.kts")
    with open(gradle, encoding="utf-8") as f:
        level = int(re.search(r"minSdk\s*=\s*(\d+)", f.read()).group(1))
    return ANDROID_VERSIONS[level]


def main(args: list) -> None:
    if args[:1] == ["static"] and len(args) == 2:
        out = args[1]
        write(out, "download", lambda m: button("Download the APK", "download", THEMES["button"][m]))
        write(out, "obtainium", lambda m: button("Get it on Obtainium", "obtainium", THEMES["button"][m]))
        write(out, "android", lambda m: badge(f"Android {min_android()}+", "android", THEMES["badge"][m]))
        write(out, "license", lambda m: badge("GPL-3.0", "license", THEMES["badge"][m]))
    elif args[:1] == ["live"] and len(args) == 4:
        out, version, count = args[1], args[2].lstrip("v"), int(args[3])
        write(out, "version", lambda m: badge(f"v{version}", "tag", THEMES["badge"][m]))
        write(out, "downloads", lambda m: badge(downloads(count), "download", THEMES["badge"][m]))
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    main(sys.argv[1:])
