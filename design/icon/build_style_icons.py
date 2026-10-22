"""
Three launcher icons, one per interface style, from one description each.

  liquid    glass bubble over a deep violet: iOS 26 Liquid Glass, kept to one rim and one highlight
  material  a light lavender square, a vivid expressive "cookie" and white bars: Material 3 Expressive
  miuix     bold white bars on a blue-violet gradient: HyperOS' flat, confident glyphs

Each icon has a background layer, a foreground layer and a one-colour monochrome layer on Android's
108-unit adaptive grid (safe zone: the central 66 units). Only paths, linear/radial gradients and
even-odd fills are used, so the same description writes the SVG previews and the VectorDrawables.

  python3 design/icon/build_style_icons.py            # SVG previews in design/icon/styles/
  python3 design/icon/build_style_icons.py --android  # also the Android resources
"""
import math
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "androidApp/src/main/res"
OUT = ROOT / "design/icon/styles"
C = 54.0


# --- geometry ---------------------------------------------------------------------------------

def circle(cx, cy, r):
    return f"M{cx - r:.2f},{cy:.2f}a{r:.2f},{r:.2f} 0 1,0 {2 * r:.2f},0a{r:.2f},{r:.2f} 0 1,0 {-2 * r:.2f},0z"


def capsule(cx, cy, w, h):
    r = w / 2
    return (f"M{cx - r:.2f},{cy - h / 2 + r:.2f}a{r:.2f},{r:.2f} 0 0,1 {w:.2f},0v{h - w:.2f}"
            f"a{r:.2f},{r:.2f} 0 0,1 {-w:.2f},0z")


def rect(x, y, w, h):
    return f"M{x:.2f},{y:.2f}h{w:.2f}v{h:.2f}h{-w:.2f}z"


def cookie(cx, cy, r, lobes=9, depth=0.1, steps=240):
    pts = []
    for i in range(steps):
        t = i / steps * 2 * math.pi
        wave = (math.cos(lobes * t) + 1) / 2
        rr = r * (1 - depth * (1 - wave))
        pts.append((cx + rr * math.cos(t), cy + rr * math.sin(t)))
    return "M" + "L".join(f"{x:.2f},{y:.2f}" for x, y in pts) + "z"


def arc_band(cx, cy, r_out, r_in, a0, a1):
    def pt(r, a):
        return cx + r * math.cos(math.radians(a)), cy + r * math.sin(math.radians(a))
    x0, y0 = pt(r_out, a0); x1, y1 = pt(r_out, a1); x2, y2 = pt(r_in, a1); x3, y3 = pt(r_in, a0)
    large = 1 if (a1 - a0) % 360 > 180 else 0
    return (f"M{x0:.2f},{y0:.2f}A{r_out:.2f},{r_out:.2f} 0 {large},1 {x1:.2f},{y1:.2f}"
            f"L{x2:.2f},{y2:.2f}A{r_in:.2f},{r_in:.2f} 0 {large},0 {x3:.2f},{y3:.2f}z")


def bars(width, gap, heights):
    total = len(heights) * width + (len(heights) - 1) * gap
    x = C - total / 2 + width / 2
    out = []
    for h in heights:
        out.append(capsule(x, C, width, h))
        x += width + gap
    return out


# --- paint ------------------------------------------------------------------------------------

class Lin:
    def __init__(self, x1, y1, x2, y2, stops): self.x1, self.y1, self.x2, self.y2, self.stops = x1, y1, x2, y2, stops


class Rad:
    def __init__(self, cx, cy, r, stops): self.cx, self.cy, self.r, self.stops = cx, cy, r, stops


class Shape:
    """fill: "RRGGBB", (hex, alpha) or a gradient; stops are (offset, (hex, alpha))."""
    def __init__(self, d, fill=None, stroke=None, stroke_width=0.0, evenodd=False):
        self.d, self.fill, self.stroke, self.stroke_width, self.evenodd = d, fill, stroke, stroke_width, evenodd


def a(hex_, alpha=1.0): return (hex_, alpha)


# --- the three icons --------------------------------------------------------------------------

def liquid():
    background = [
        Shape(rect(0, 0, 108, 108), Lin(20, 0, 88, 108, [(0, a("B57BFF")), (0.55, a("7A3BF2")), (1, a("4A1CCB"))])),
        # One soft pool of light, as if the phone were lit from the top.
        Shape(rect(0, 0, 108, 108), Rad(40, 8, 78, [(0, a("FFFFFF", 0.34)), (1, a("FFFFFF", 0))])),
    ]
    bubble_r = 26.5
    foreground = [
        # The bubble: clear glass, brighter toward the rim.
        Shape(circle(C, C, bubble_r), Rad(C - 3, C - 5, bubble_r + 3, [(0, a("FFFFFF", 0.08)), (0.75, a("FFFFFF", 0.16)), (1, a("FFFFFF", 0.36))])),
        Shape(circle(C, C, bubble_r - 0.6), None, Lin(C - bubble_r, C - bubble_r, C + bubble_r, C + bubble_r,
              [(0, a("FFFFFF", 1)), (0.5, a("FFFFFF", 0.55)), (1, a("FFFFFF", 0.95))]), 1.3),
        # The single highlight.
        Shape(arc_band(C, C, bubble_r - 2.2, bubble_r - 7.5, 205, 300), Lin(C - 14, C - 22, C - 2, C - 10,
              [(0, a("FFFFFF", 0.85)), (1, a("FFFFFF", 0))])),
    ] + [Shape(b, Lin(C, C - 14, C, C + 14, [(0, a("FFFFFF")), (1, a("EBDDFF"))])) for b in bars(4.6, 3.3, [11, 20, 30, 20, 11])]
    mono = [Shape(circle(C, C, bubble_r) + circle(C, C, bubble_r - 2.0), "FFFFFF", evenodd=True)] + \
           [Shape(b, "FFFFFF") for b in bars(4.6, 3.3, [11, 20, 30, 20, 11])]
    return background, foreground, mono


def material():
    background = [Shape(rect(0, 0, 108, 108), "E6DAFF")]
    shape = cookie(C, C, 33.0, lobes=9, depth=0.09)
    heights = [14, 24, 34, 24, 14]
    foreground = [Shape(shape, "6531F0")] + [Shape(b, "FFFFFF") for b in bars(5.2, 3.6, heights)]
    # Themed icons paint one colour: the cookie with the bars cut out of it.
    mono = [Shape(shape + "".join(bars(5.2, 3.6, heights)), "FFFFFF", evenodd=True)]
    return background, foreground, mono


def miuix():
    background = [
        Shape(rect(0, 0, 108, 108), Lin(10, 0, 98, 108, [(0, a("9A74FF")), (1, a("4B3BF0"))])),
        Shape(rect(0, 0, 108, 54), Lin(0, 0, 0, 54, [(0, a("FFFFFF", 0.22)), (1, a("FFFFFF", 0))])),
    ]
    heights = [20, 36, 50, 36, 20]
    foreground = [Shape(b, "FFFFFF") for b in bars(7.0, 4.6, heights)]
    mono = [Shape(b, "FFFFFF") for b in bars(7.0, 4.6, heights)]
    return background, foreground, mono


ICONS = {"liquid": liquid, "material": material, "miuix": miuix}



# --- alternatives to the bubble, for the Liquid icon ------------------------------------------

def _liquid_background():
    return [
        Shape(rect(0, 0, 108, 108), Lin(20, 0, 88, 108, [(0, a("B57BFF")), (0.55, a("7A3BF2")), (1, a("4A1CCB"))])),
        Shape(rect(0, 0, 108, 108), Rad(40, 8, 78, [(0, a("FFFFFF", 0.34)), (1, a("FFFFFF", 0))])),
    ]


def _glass_fill(x, y, w, h):
    return Lin(x, y, x + w * 0.3, y + h, [(0, a("FFFFFF", 0.55)), (0.5, a("FFFFFF", 0.22)), (1, a("FFFFFF", 0.38))])


def liquid_glass_bars():
    """No container: the bars themselves are the glass."""
    heights = [16, 28, 40, 28, 16]
    shapes = []
    for b, h in zip(bars(7.2, 4.2, heights), heights):
        shapes.append(Shape(b, _glass_fill(C - 20, C - h / 2, 40, h), Lin(C - 20, C - 20, C + 20, C + 20, [(0, a("FFFFFF", 1)), (0.5, a("FFFFFF", 0.5)), (1, a("FFFFFF", 0.95))]), 1.1))
    shapes.append(Shape(rect(0, 0, 0, 0), None))
    mono = [Shape(b, "FFFFFF") for b in bars(7.2, 4.2, heights)]
    return _liquid_background(), [s for s in shapes if s.d != rect(0, 0, 0, 0)], mono


def liquid_glass_tile():
    """A rounded glass tile, the shape of the app's cards, holding the bars."""
    size, r = 56.0, 17.0
    x = y = C - size / 2
    tile = (f"M{x + r:.2f},{y:.2f}h{size - 2 * r:.2f}a{r},{r} 0 0,1 {r},{r}v{size - 2 * r:.2f}a{r},{r} 0 0,1 {-r},{r}"
            f"h{-(size - 2 * r):.2f}a{r},{r} 0 0,1 {-r},{-r}v{-(size - 2 * r):.2f}a{r},{r} 0 0,1 {r},{-r}z")
    heights = [12, 22, 32, 22, 12]
    fg = [Shape(tile, Lin(x, y, x + size, y + size, [(0, a("FFFFFF", 0.42)), (0.5, a("FFFFFF", 0.14)), (1, a("FFFFFF", 0.3))]),
                Lin(x, y, x + size, y + size, [(0, a("FFFFFF", 1)), (0.5, a("FFFFFF", 0.45)), (1, a("FFFFFF", 0.9))]), 1.3)]
    fg += [Shape(b, Lin(C, C - 16, C, C + 16, [(0, a("FFFFFF")), (1, a("EBDDFF"))])) for b in bars(4.8, 3.2, heights)]
    mono = [Shape(tile + "".join(bars(4.8, 3.2, heights)), "FFFFFF", evenodd=True)]
    return _liquid_background(), fg, mono


def liquid_glass_capsule():
    """The app's own navigation capsule, as a glass lens."""
    w, h = 64.0, 34.0
    lens = capsule(C, C, h, w)  # tall capsule, rotated by drawing it sideways below
    # A horizontal capsule: draw it directly.
    r = h / 2
    x, y = C - w / 2, C - h / 2
    lens = f"M{x + r:.2f},{y:.2f}h{w - h:.2f}a{r},{r} 0 0,1 0,{h}h{-(w - h):.2f}a{r},{r} 0 0,1 0,{-h}z"
    heights = [10, 17, 24, 17, 10]
    fg = [Shape(lens, Lin(x, y, x + w, y + h, [(0, a("FFFFFF", 0.46)), (0.5, a("FFFFFF", 0.14)), (1, a("FFFFFF", 0.3))]),
                Lin(x, y, x + w, y + h, [(0, a("FFFFFF", 1)), (0.5, a("FFFFFF", 0.45)), (1, a("FFFFFF", 0.9))]), 1.3)]
    fg += [Shape(b, Lin(C, C - 12, C, C + 12, [(0, a("FFFFFF")), (1, a("EBDDFF"))])) for b in bars(4.2, 3.0, heights)]
    mono = [Shape(lens + "".join(bars(4.2, 3.0, heights)), "FFFFFF", evenodd=True)]
    return _liquid_background(), fg, mono


LIQUID_VARIANTS = {"liquid-bars": liquid_glass_bars, "liquid-tile": liquid_glass_tile, "liquid-capsule": liquid_glass_capsule}

# --- writers ----------------------------------------------------------------------------------

def _stops(stops):
    return "".join(f'<stop offset="{o}" stop-color="#{c}" stop-opacity="{al}"/>' for o, (c, al) in stops)


def svg_layers(layers, defs, counter):
    out = []
    for s in layers:
        def paint(p, opaque=True):
            if p is None: return 'none', 1.0
            if isinstance(p, str): return f"#{p}", 1.0
            if isinstance(p, tuple): return f"#{p[0]}", p[1]
            counter[0] += 1; gid = f"g{counter[0]}"
            if isinstance(p, Lin):
                defs.append(f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{p.x1}" y1="{p.y1}" x2="{p.x2}" y2="{p.y2}">{_stops(p.stops)}</linearGradient>')
            else:
                defs.append(f'<radialGradient id="{gid}" gradientUnits="userSpaceOnUse" cx="{p.cx}" cy="{p.cy}" r="{p.r}">{_stops(p.stops)}</radialGradient>')
            return f"url(#{gid})", 1.0
        fill, fa = paint(s.fill); stroke, _ = paint(s.stroke)
        extra = f' stroke="{stroke}" stroke-width="{s.stroke_width}"' if s.stroke is not None else ""
        rule = ' fill-rule="evenodd"' if s.evenodd else ""
        out.append(f'<path d="{s.d}" fill="{fill}" fill-opacity="{fa}"{rule}{extra}/>')
    return "".join(out)


def svg(background, foreground, mask="squircle", size=108):
    defs, counter = [], [0]
    bg = svg_layers(background, defs, counter); fg = svg_layers(foreground, defs, counter)
    clip = {"squircle": '<rect x="0" y="0" width="108" height="108" rx="26" ry="26"/>',
            "circle": '<circle cx="54" cy="54" r="54"/>', "none": '<rect width="108" height="108"/>'}[mask]
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 108 108">'
            f'<defs>{"".join(defs)}<clipPath id="m">{clip}</clipPath></defs><g clip-path="url(#m)">{bg}{fg}</g></svg>')


def vd_paint(p, attr="fillColor"):
    def argb(h, al): return f"#{int(round(al * 255)):02X}{h}"
    if isinstance(p, str): return f'android:{attr}="#FF{p}"'
    if isinstance(p, tuple): return f'android:{attr}="{argb(*p)}"'
    items = "".join(f'<item android:offset="{o}" android:color="{argb(c, al)}"/>' for o, (c, al) in p.stops)
    if isinstance(p, Lin):
        g = f'<gradient android:type="linear" android:startX="{p.x1}" android:startY="{p.y1}" android:endX="{p.x2}" android:endY="{p.y2}">{items}</gradient>'
    else:
        g = f'<gradient android:type="radial" android:centerX="{p.cx}" android:centerY="{p.cy}" android:gradientRadius="{p.r}">{items}</gradient>'
    return f'<aapt:attr name="android:{attr}">{g}</aapt:attr>'


def vector(layers):
    body = []
    for s in layers:
        attrs = [f'android:pathData="{s.d}"']
        inner = ""
        if s.fill is not None:
            if isinstance(s.fill, (str, tuple)): attrs.append(vd_paint(s.fill))
            else: inner += vd_paint(s.fill)
        if s.stroke is not None:
            attrs.append(f'android:strokeWidth="{s.stroke_width}"')
            if isinstance(s.stroke, (str, tuple)): attrs.append(vd_paint(s.stroke, "strokeColor"))
            else: inner += vd_paint(s.stroke, "strokeColor")
        if s.evenodd: attrs.append('android:fillType="evenOdd"')
        body.append("<path " + " ".join(attrs) + (f">{inner}</path>" if inner else "/>"))
    return ('<?xml version="1.0" encoding="utf-8"?>\n<!-- Generated by design/icon/build_style_icons.py: edit the script, not this file. -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt" '
            'android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">'
            + "".join(body) + "</vector>\n")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    icons = dict(ICONS)
    if "--variants" in sys.argv:
        icons = LIQUID_VARIANTS
    for name, make in icons.items():
        bg, fg, mono = make()
        (OUT / f"{name}.svg").write_text(svg(bg, fg, "none"))
        (OUT / f"{name}-squircle.svg").write_text(svg(bg, fg, "squircle"))
        (OUT / f"{name}-circle.svg").write_text(svg(bg, fg, "circle"))
        if "--android" in sys.argv:
            (RES / f"drawable/ic_launcher_{name}_background.xml").write_text(vector(bg))
            (RES / f"drawable/ic_launcher_{name}_foreground.xml").write_text(vector(fg))
            (RES / f"drawable/ic_launcher_{name}_monochrome.xml").write_text(vector(mono))
            (RES / f"mipmap-anydpi/ic_launcher_{name}.xml").write_text(
                '<?xml version="1.0" encoding="utf-8"?>\n<!-- Generated by design/icon/build_style_icons.py -->\n'
                '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
                f'    <background android:drawable="@drawable/ic_launcher_{name}_background" />\n'
                f'    <foreground android:drawable="@drawable/ic_launcher_{name}_foreground" />\n'
                f'    <monochrome android:drawable="@drawable/ic_launcher_{name}_monochrome" />\n'
                '</adaptive-icon>\n')


if __name__ == "__main__":
    main()
