"""
The Songlass launcher icon, from one description.

  violet  four pearl bars and an electric-violet centre spine forming a waveform heart on matte noir glass
  night   the same 5-bar waveform heart in gold and crimson on warm matte noir glass
  liquid/material/miuix light/dark: bundled finishes of the same original drawing

Each icon has a background layer, a foreground layer and a one-colour monochrome layer on Android's
108-unit adaptive grid (visible launcher window: central 72 units; safe zone: central 66 units).
Only paths, even-odd bevel rings and tight vertical linear gradients are used, so one description
writes the SVG previews, the Android VectorDrawables, the splash animation and the iOS/Compose sets.

  python3 design/icon/build_style_icons.py          # SVG previews in design/icon/styles/
  python3 design/icon/build_style_icons.py --android-only  # only dynamic Android style resources + manifest
  python3 design/icon/build_style_icons.py --apply  # also the Android resources, the splash, the iOS icons
                                                    # and the marks shown inside the app
"""
import hashlib
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "androidApp/src/main/res"
SHARED_RES = ROOT / "shared/src/androidMain/res"
OUT = ROOT / "design/icon/styles"
C = 54.0

# Five vertical equalizer capsules whose top cleft and collinear 45° lower V-tips trace a heart.
BAR_WIDTH = 7.6
WAVEFORM_BARS = (
    # (x,    y_top, y_bottom, is_accent)
    (32.6, 39.80, 56.50, False),
    (43.3, 34.50, 65.25, False),
    (54.0, 41.20, 74.00, True),
    (64.7, 34.50, 65.25, False),
    (75.4, 39.80, 56.50, False),
)


# --- geometry ---------------------------------------------------------------------------------

def rect(x, y, w, h):
    return f"M{x:.2f},{y:.2f}h{w:.2f}v{h:.2f}h{-w:.2f}z"


def circle(cx, cy, r, ccw=False):
    sweep = 0 if ccw else 1
    return f"M{cx - r:.2f},{cy:.2f}a{r:.2f},{r:.2f} 0 1,{sweep} {2 * r:.2f},0a{r:.2f},{r:.2f} 0 1,{sweep} {-2 * r:.2f},0z"


def ring(cx, cy, r_out, r_in):
    return circle(cx, cy, r_out, False) + circle(cx, cy, r_in, True)


def rrect(x, y, w, h, r):
    return (f"M{x + r:.2f},{y:.2f}h{w - 2 * r:.2f}a{r:.2f},{r:.2f} 0 0,1 {r:.2f},{r:.2f}"
            f"v{h - 2 * r:.2f}a{r:.2f},{r:.2f} 0 0,1 {-r:.2f},{r:.2f}h{-(w - 2 * r):.2f}"
            f"a{r:.2f},{r:.2f} 0 0,1 {-r:.2f},{-r:.2f}v{-(h - 2 * r):.2f}a{r:.2f},{r:.2f} 0 0,1 {r:.2f},{-r:.2f}z")


def ring_rrect(x, y, w, h, r, inset):
    xi, yi = x + inset, y + inset
    wi, hi = w - 2 * inset, h - 2 * inset
    ri = max(0.5, r - inset)
    outer = rrect(x, y, w, h, r)
    inner = (f"M{xi + ri:.2f},{yi:.2f}a{ri:.2f},{ri:.2f} 0 0,0 {-ri:.2f},{ri:.2f}"
             f"v{hi - 2 * ri:.2f}a{ri:.2f},{ri:.2f} 0 0,0 {ri:.2f},{ri:.2f}h{wi - 2 * ri:.2f}"
             f"a{ri:.2f},{ri:.2f} 0 0,0 {ri:.2f},{-ri:.2f}v{-(hi - 2 * ri):.2f}a{ri:.2f},{ri:.2f} 0 0,0 {-ri:.2f},{-ri:.2f}z")
    return outer + inner


def vbar(cx, y0, y1, width):
    r = width / 2
    top = min(y0, y1 - width - 0.1)
    return (f"M{cx - r:.2f},{top + r:.2f}a{r:.2f},{r:.2f} 0 0,1 {width:.2f},0"
            f"L{cx + r:.2f},{y1 - r:.2f}a{r:.2f},{r:.2f} 0 0,1 {-width:.2f},0z")


def scaled_bar(x, y0, y1, scale=1.0):
    sx = C + (x - C) * scale
    sy0 = C + (y0 - C) * scale
    sy1 = C + (y1 - C) * scale
    return vbar(sx, sy0, sy1, BAR_WIDTH * scale)


def waveform_shapes(bars_paint, accent_paint, scale=1.0):
    return [
        Shape(scaled_bar(x, y0, y1, scale), accent_paint if is_accent else bars_paint)
        for x, y0, y1, is_accent in WAVEFORM_BARS
    ]


# --- paint ------------------------------------------------------------------------------------

class Lin:
    def __init__(self, x1, y1, x2, y2, stops):
        self.x1, self.y1, self.x2, self.y2, self.stops = x1, y1, x2, y2, stops


class Shape:
    """fill: "RRGGBB", (hex, alpha), "@android:color/...", or Lin; alpha scales overall path opacity."""
    def __init__(self, d, fill=None, evenodd=False, alpha=1.0):
        self.d = d
        self.fill = fill
        self.evenodd = evenodd
        self.alpha = alpha


def a(hex_, alpha=1.0):
    return (hex_, alpha)


# --- palettes & icon construction -------------------------------------------------------------

THEMES = {
    "violet": {
        "bg": ("1E1E26", "0D0D12"),
        "bars": "F4F4F7",
        "accent": "8B5CF6",
        "light_bg": False,
    },
    "violet_dark": {
        "bg": ("16161D", "07070A"),
        "bars": "F4F4F7",
        "accent": "9D74FF",
        "light_bg": False,
    },
    "night": {
        "bg": ("1C1B22", "0C0B10"),
        "bars": "FFD23F",
        "accent": "EF233C",
        "light_bg": False,
    },
    "liquid_light": {
        "bg": ("FFFFFF", "E2E8F0"),
        "bars": "334155",
        "accent": "E11D48",
        "light_bg": True,
    },
    "liquid_dark": {
        "bg": ("2C313D", "151820"),
        "bars": "EDF2F7",
        "accent": "FBBF24",
        "light_bg": False,
    },
    "material_light": {
        "bg": ("EEF2FF", "D9E2FF"),
        "bars": "374985",
        "accent": "B4234E",
        "light_bg": True,
    },
    "material_dark": {
        "bg": ("2B3856", "192236"),
        "bars": "C7D4FF",
        "accent": "FFA49E",
        "light_bg": False,
    },
    "miuix_light": {
        "bg": ("24C6CF", "0F9BA4"),
        "bars": "FFFFFF",
        "accent": "9B173F",
        "light_bg": False,
    },
    "miuix_dark": {
        "bg": ("EA6E77", "C44B54"),
        "bars": "FFF4E8",
        "accent": "1E4959",
        "light_bg": False,
    },
}


def bevel_layer(mask, light_bg=False):
    op = (0.85, 0.20, 0.45) if light_bg else (0.46, 0.05, 0.17)
    grad = Lin(20, 18, 88, 90, [(0.0, a("FFFFFF", op[0])), (0.4, a("FFFFFF", op[1])), (1.0, a("FFFFFF", op[2]))])
    if mask == "squircle":
        return [Shape(ring_rrect(18, 18, 72, 72, 16.5, 1.35), grad, evenodd=True)]
    if mask == "framed_ios":
        return [Shape(ring_rrect(18, 18, 72, 72, 16.2, 1.35), grad, evenodd=True)]
    if mask == "framed_compose":
        return [Shape(ring_rrect(18, 18, 72, 72, 18.0, 1.35), grad, evenodd=True)]
    if mask == "circle":
        return [Shape(ring(C, C, 36.0, 34.65), grad, evenodd=True)]
    return []


def build_themed_icon(theme_key):
    t = THEMES[theme_key]
    bg0, bg1 = t["bg"]
    background = [Shape(rect(0, 0, 108, 108), Lin(C, 18, C, 90, [(0.0, a(bg0)), (1.0, a(bg1))]))]
    foreground = waveform_shapes(t["bars"], t["accent"])
    monochrome = waveform_shapes("FFFFFF", "FFFFFF")
    return background, foreground, monochrome


def tinted_icon():
    """Opaque grayscale luminance icon for iOS Home Screen Tinted mode."""
    bg = [Shape(rect(0, 0, 108, 108), Lin(C, 18, C, 90, [(0.0, a("1A1A1F")), (1.0, a("0B0B0E"))]))]
    fg = waveform_shapes("FFFFFF", "B8B8C2")
    return bg, fg


def violet():
    return build_themed_icon("violet")


def night():
    return build_themed_icon("night")


VARIANT_NAMES = ("liquid_light", "liquid_dark", "material_light", "material_dark", "miuix_light", "miuix_dark")

# Public Android tonal colours; fallback previews and iOS keep THEMES.
ANDROID_PALETTES = {
    "liquid_light": {"background": ["neutral1_0", "neutral1_50", "accent2_100"], "bars": "neutral1_600", "heart": "accent1_600"},
    "liquid_dark": {"background": ["neutral1_700", "neutral1_800", "neutral1_900"], "bars": "neutral1_50", "heart": "accent1_200"},
    "material_light": {"background": ["accent1_100"], "bars": "accent1_700", "heart": "accent3_600"},
    "material_dark": {"background": ["accent1_800"], "bars": "accent1_100", "heart": "accent3_200"},
    "miuix_light": {"background": ["accent1_600"], "bars": "accent1_0", "heart": "accent3_100"},
    "miuix_dark": {"background": ["accent1_300"], "bars": "accent1_900", "heart": "accent3_900"},
}


def android_colour(tone):
    return "@android:color/system_" + tone


def android_icon(name):
    palette = ANDROID_PALETTES[name]
    bg_tones = [android_colour(tone) for tone in palette["background"]]
    bars_col = android_colour(palette["bars"])
    accent_col = android_colour(palette["heart"])
    if len(bg_tones) == 3:
        bg_paint = Lin(C, 18, C, 90, [(0.0, a(bg_tones[0])), (0.5, a(bg_tones[1])), (1.0, a(bg_tones[2]))])
    else:
        bg_paint = bg_tones[0]
    return (
        [Shape(rect(0, 0, 108, 108), bg_paint)],
        waveform_shapes(bars_col, accent_col),
        waveform_shapes("FFFFFF", "FFFFFF"),
    )


def android_res(name):
    return SHARED_RES if name in ANDROID_PALETTES else RES


ICONS = {
    "violet": violet,
    "night": night,
    **{name: (lambda name=name: build_themed_icon(name)) for name in VARIANT_NAMES},
}

IOS_SETS = {
    "night": "AppIconNight",
    "liquid_light": "AppIconLiquidLight",
    "liquid_dark": "AppIconLiquidDark",
    "material_light": "AppIconMaterialLight",
    "material_dark": "AppIconMaterialDark",
    "miuix_light": "AppIconMiuixLight",
    "miuix_dark": "AppIconMiuixDark",
}


# --- writers ----------------------------------------------------------------------------------

def _stops(stops):
    return "".join(f'<stop offset="{o}" stop-color="#{c}" stop-opacity="{al}"/>' for o, (c, al) in stops)


def svg_layers(layers, defs, counter):
    out = []
    for s in layers:
        def paint(p):
            if p is None:
                return "none", 1.0
            if isinstance(p, str):
                return f"#{p}", 1.0
            if isinstance(p, tuple):
                return f"#{p[0]}", p[1]
            counter[0] += 1
            gid = f"g{counter[0]}"
            defs.append(f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{p.x1}" y1="{p.y1}" x2="{p.x2}" y2="{p.y2}">{_stops(p.stops)}</linearGradient>')
            return f"url(#{gid})", 1.0

        fill, fa = paint(s.fill)
        total_alpha = fa * s.alpha
        rule = ' fill-rule="evenodd"' if s.evenodd else ""
        out.append(f'<path d="{s.d}" fill="{fill}" fill-opacity="{total_alpha:.4g}"{rule}/>')
    return "".join(out)


def svg(background, foreground, mask="squircle", size=108, light_bg=False):
    defs, counter = [], [0]
    fg_with_bevel = list(foreground) + bevel_layer(mask, light_bg=light_bg)
    bg = svg_layers(background, defs, counter)
    fg = svg_layers(fg_with_bevel, defs, counter)
    if mask in ("framed_ios", "framed_compose"):
        defs_block = f"<defs>{''.join(defs)}</defs>" if defs else ""
        return f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="18 18 72 72">{defs_block}{bg}{fg}</svg>'
    if mask == "none":
        view_box = "0 0 108 108"
        clip = '<rect width="108" height="108"/>'
    elif mask == "squircle":
        view_box = "18 18 72 72"
        clip = '<rect x="18" y="18" width="72" height="72" rx="16.5" ry="16.5"/>'
    elif mask == "circle":
        view_box = "18 18 72 72"
        clip = '<circle cx="54" cy="54" r="36"/>'
    else:
        raise ValueError(f"Unknown mask: {mask}")
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="{view_box}">'
            f'<defs>{"".join(defs)}<clipPath id="m">{clip}</clipPath></defs><g clip-path="url(#m)">{bg}{fg}</g></svg>')


def vd_paint(p, attr="fillColor"):
    def argb(h, al):
        if h.startswith("@android:color/system_"):
            if al != 1.0:
                raise ValueError("System colour references require opaque alpha; use Shape(..., alpha=...)")
            return h
        return f"#{int(round(al * 255)):02X}{h}"

    if isinstance(p, str):
        return f'android:{attr}="{p if p.startswith("@android:color/system_") else "#FF" + p}"'
    if isinstance(p, tuple):
        return f'android:{attr}="{argb(*p)}"'
    items = "".join(f'<item android:offset="{o}" android:color="{argb(c, al)}"/>' for o, (c, al) in p.stops)
    g = f'<gradient android:type="linear" android:startX="{p.x1}" android:startY="{p.y1}" android:endX="{p.x2}" android:endY="{p.y2}">{items}</gradient>'
    return f'<aapt:attr name="android:{attr}">{g}</aapt:attr>'


def vector_paths(layers):
    body = []
    for s in layers:
        attrs = [f'android:pathData="{s.d}"']
        inner = ""
        if s.fill is not None:
            if isinstance(s.fill, (str, tuple)):
                attrs.append(vd_paint(s.fill))
            else:
                inner += vd_paint(s.fill)
        if s.alpha != 1.0:
            attrs.append(f'android:fillAlpha="{s.alpha:.3g}"')
        if s.evenodd:
            attrs.append('android:fillType="evenOdd"')
        body.append("<path " + " ".join(attrs) + (f">{inner}</path>" if inner else "/>"))
    return "".join(body)


def vector(layers):
    return ('<?xml version="1.0" encoding="utf-8"?>\n<!-- Generated by design/icon/build_style_icons.py: edit the script, not this file. -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt" '
            'android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">'
            + vector_paths(layers) + "</vector>\n")


def splash():
    """A matte-noir glass disc swells in while the 5 waveform-heart bars ripple outwards from the violet spine."""
    disc_r = 30.0
    fit = 35.4 / disc_r
    s = 0.72
    t = THEMES["violet"]
    bg0, bg1 = t["bg"]

    disc_layers = [
        Shape(circle(C, C, disc_r), Lin(C, C - disc_r, C, C + disc_r, [(0.0, a(bg0)), (1.0, a(bg1))])),
        Shape(ring(C, C, disc_r, disc_r - 1.1), Lin(30, 24, 78, 84, [
            (0.0, a("FFFFFF", 0.44)), (0.4, a("FFFFFF", 0.05)), (1.0, a("FFFFFF", 0.16))
        ]), evenodd=True),
    ]

    bar_groups = []
    for i, (x, y0, y1, is_accent) in enumerate(WAVEFORM_BARS):
        px = C + (x - C) * s
        py = C + ((y0 + y1) / 2 - C) * s
        colour = t["accent"] if is_accent else t["bars"]
        bar_shape = Shape(scaled_bar(x, y0, y1, s), colour)
        bar_groups.append(
            f'<group android:name="bar{i}" android:pivotX="{px:.2f}" android:pivotY="{py:.2f}" '
            f'android:scaleX="0" android:scaleY="0">{vector_paths([bar_shape])}</group>'
        )

    drawable = (
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt" '
        f'android:width="240dp" android:height="240dp" android:viewportWidth="108" android:viewportHeight="108">'
        f'<group android:pivotX="{C}" android:pivotY="{C}" android:scaleX="{fit:.3f}" android:scaleY="{fit:.3f}">'
        f'<group android:name="disc" android:pivotX="{C}" android:pivotY="{C}" android:scaleX="0.6" android:scaleY="0.6">{vector_paths(disc_layers)}</group>'
        f'{"".join(bar_groups)}'
        f'</group></vector>'
    )

    def grow(name, offset, duration=340, start="0"):
        return (f'<target android:name="{name}"><aapt:attr name="android:animation"><set android:ordering="together">'
                + "".join(f'<objectAnimator android:propertyName="{p}" android:valueFrom="{start}" android:valueTo="1" '
                          f'android:startOffset="{offset}" android:duration="{duration}" '
                          f'android:interpolator="@android:anim/overshoot_interpolator"/>' for p in ("scaleX", "scaleY"))
                + '</set></aapt:attr></target>')

    # Center violet spine first (i=2), then inner lobes (i=1,3), then outer cheeks (i=0,4).
    ripple_offsets = (250, 185, 120, 185, 250)
    targets = grow("disc", 0, 400, start="0.6") + "".join(grow(f"bar{i}", ripple_offsets[i]) for i in range(len(WAVEFORM_BARS)))
    return ('<?xml version="1.0" encoding="utf-8"?>\n<!-- Generated by design/icon/build_style_icons.py: edit the script, not this file. -->\n'
            '<animated-vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt">'
            f'<aapt:attr name="android:drawable">{drawable}</aapt:attr>{targets}</animated-vector>\n')


def render_png(background, foreground, size, path, mask="framed_ios", light_bg=False):
    """Rasterise deterministic SVG via the existing renderer; no metadata or temporary files."""
    import subprocess
    payload = svg(background, foreground, mask, light_bg=light_bg).encode("utf-8")
    result = subprocess.run(["rsvg-convert", "-w", str(size), "-h", str(size)],
                            input=payload, stdout=subprocess.PIPE, check=True)
    path.write_bytes(result.stdout)


def ios_contents():
    return {"images": [
        {"idiom": "universal", "platform": "ios", "size": "1024x1024", "filename": "AppIcon.png"},
        {"idiom": "universal", "platform": "ios", "size": "1024x1024", "filename": "AppIcon-dark.png",
         "appearances": [{"appearance": "luminosity", "value": "dark"}]},
        {"idiom": "universal", "platform": "ios", "size": "1024x1024", "filename": "AppIcon-tinted.png",
         "appearances": [{"appearance": "luminosity", "value": "tinted"}]},
    ], "info": {"author": "xcode", "version": 1}}


def write_apply():
    bg, fg, _ = violet()
    dark_bg_v, dark_fg_v, _ = build_themed_icon("violet_dark")
    night_bg, night_fg, _ = night()
    tinted_bg, tinted_fg = tinted_icon()

    (RES / "mipmap-anydpi/ic_launcher.xml").write_text((RES / "mipmap-anydpi/ic_launcher_violet.xml").read_text())
    (RES / "drawable/splash_icon.xml").write_text(splash())

    ios = ROOT / "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset"
    render_png(bg, fg, 1024, ios / "AppIcon.png", mask="framed_ios")
    render_png(dark_bg_v, dark_fg_v, 1024, ios / "AppIcon-dark.png", mask="framed_ios")
    render_png(tinted_bg, tinted_fg, 1024, ios / "AppIcon-tinted.png", mask="framed_ios")

    shared = ROOT / "shared/src/commonMain/composeResources/drawable"
    render_png(bg, fg, 256, shared / "songlass_brand_light.png", mask="framed_compose")
    render_png(dark_bg_v, dark_fg_v, 256, shared / "songlass_brand_dark.png", mask="framed_compose")
    render_png(night_bg, night_fg, 256, shared / "songlass_icon_night.png", mask="framed_compose")

    for name, asset_name in IOS_SETS.items():
        icon_bg, icon_fg, _ = ICONS[name]()
        light = THEMES[name]["light_bg"]
        dark_name = name.replace("_light", "_dark")
        dark_bg, dark_fg, _ = ICONS[dark_name]()
        target = ios.parent / (asset_name + ".appiconset")
        target.mkdir(exist_ok=True)
        (target / "Contents.json").write_text(json.dumps(ios_contents(), indent=2) + "\n")
        render_png(icon_bg, icon_fg, 1024, target / "AppIcon.png", mask="framed_ios", light_bg=light)
        render_png(dark_bg, dark_fg, 1024, target / "AppIcon-dark.png", mask="framed_ios", light_bg=False)
        render_png(tinted_bg, tinted_fg, 1024, target / "AppIcon-tinted.png", mask="framed_ios", light_bg=False)
        if name != "night":
            render_png(icon_bg, icon_fg, 256, shared / f"songlass_icon_{name}.png", mask="framed_compose", light_bg=light)


def generated_paths(apply):
    """Explicit allowlist; unknown files are never removed or inventoried as generated."""
    paths = [OUT / f"{name}{suffix}.svg" for name in ICONS for suffix in ("", "-squircle", "-circle")]
    if apply:
        paths += [android_res(name) / f"drawable/ic_launcher_{name}_{layer}.xml" for name in ICONS
                  for layer in ("background", "foreground", "monochrome")]
        paths += [android_res(name) / f"mipmap-anydpi/ic_launcher_{name}.xml" for name in ICONS]
        paths += [RES / "mipmap-anydpi/ic_launcher.xml", RES / "drawable/splash_icon.xml"]
        assets = ROOT / "iosApp/iosApp/Assets.xcassets"
        paths += [assets / f"{asset}.appiconset/{filename}" for asset in ("AppIcon", *IOS_SETS.values())
                  for filename in ("Contents.json", "AppIcon.png", "AppIcon-dark.png", "AppIcon-tinted.png")]
        shared = ROOT / "shared/src/commonMain/composeResources/drawable"
        paths += [shared / filename for filename in ("songlass_brand_light.png", "songlass_brand_dark.png", "songlass_icon_night.png")]
        paths += [shared / f"songlass_icon_{name}.png" for name in VARIANT_NAMES]
    return paths


def main():
    android_only = "--android-only" in sys.argv
    apply = "--apply" in sys.argv or android_only
    OUT.mkdir(parents=True, exist_ok=True)
    for name, make in ICONS.items():
        bg, fg, mono = make()
        light = THEMES[name]["light_bg"]
        if not android_only:
            for suffix, mask in (("", "none"), ("-squircle", "squircle"), ("-circle", "circle")):
                (OUT / f"{name}{suffix}.svg").write_text(svg(bg, fg, mask, light_bg=light))
        if apply and (not android_only or name in ANDROID_PALETTES):
            target = android_res(name)
            (target / "drawable").mkdir(parents=True, exist_ok=True)
            (target / "mipmap-anydpi").mkdir(parents=True, exist_ok=True)
            if name in ANDROID_PALETTES:
                bg, fg, mono = android_icon(name)
            for layer, shapes in (("background", bg), ("foreground", fg), ("monochrome", mono)):
                (target / f"drawable/ic_launcher_{name}_{layer}.xml").write_text(vector(shapes))
            (target / f"mipmap-anydpi/ic_launcher_{name}.xml").write_text(
                '<?xml version="1.0" encoding="utf-8"?>\n<!-- Generated by design/icon/build_style_icons.py -->\n'
                '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
                f'    <background android:drawable="@drawable/ic_launcher_{name}_background" />\n'
                f'    <foreground android:drawable="@drawable/ic_launcher_{name}_foreground" />\n'
                f'    <monochrome android:drawable="@drawable/ic_launcher_{name}_monochrome" />\n'
                '</adaptive-icon>\n')
    if apply and not android_only:
        write_apply()
    manifest = {"generator": "design/icon/build_style_icons.py", "applied": apply,
                "variants": list(ICONS),
                "android_dynamic_palettes": {name: {role: [android_colour(t) for t in tones] if isinstance(tones, list)
                                                     else android_colour(tones) for role, tones in palette.items()}
                                             for name, palette in ANDROID_PALETTES.items()},
                "android_style_resource_root": str(SHARED_RES.relative_to(ROOT)), "files": [
                    {"path": str(p.relative_to(ROOT)), "sha256": hashlib.sha256(p.read_bytes()).hexdigest(),
                     "bytes": p.stat().st_size} for p in generated_paths(apply)]}
    (ROOT / "design/icon/generated-manifest.json").write_text(json.dumps(manifest, indent=2) + "\n")


if __name__ == "__main__":
    main()
