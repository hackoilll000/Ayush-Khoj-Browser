#!/usr/bin/env python3
"""
Professionally edited UI & Feature Showcase Generator for Ayush Khoj Browser (v2.5.1).
Renders 8 studio-edited 1080x2280 Store Showcase screenshots (plus 1600x900 gallery board
and architecture/security diagrams) directly using the app's exact Kotlin palettes,
bundled SIL OFL 1.1 .ttf fonts, real app icon, and creator portrait.

Note: Stealth Onion Mode screens are intentionally excluded because screenshot-blocked /
protected states should not be captured or shown in the public UI showcase.
"""

from pathlib import Path
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parent.parent
FONTS = ROOT / "app/src/main/res/font"
OUT_SHOTS = ROOT / "assets/screenshots"
FASTLANE_SHOTS = ROOT / "fastlane/metadata/android/en-US/images/phoneScreenshots"
OUT_PROMO = ROOT / "assets/promotional"
OUT_DIAGRAMS = ROOT / "assets/diagrams"

FONT_DISPLAY = str(FONTS / "plus_jakarta_sans.ttf")
FONT_BODY = str(FONTS / "inter.ttf")
FONT_MONO = str(FONTS / "jetbrains_mono.ttf")
FONT_SERIF = str(FONTS / "playfair_display.ttf")
FONT_LORA = str(FONTS / "lora.ttf")

APP_ICON = str(ROOT / "assets/icons/app-icon-512.png")
CREATOR_PHOTO = str(ROOT / "app/src/main/res/drawable-nodpi/creator_ayush_mondal.png")

_MEASURE_CACHE: dict[tuple[str, int, str], tuple[int, int]] = {}
_ASCENT_CACHE: dict[tuple[str, int], tuple[int, int]] = {}


def run_magick(args):
    subprocess.run(["convert"] + [str(a) for a in args], check=True)


def esc(text: str) -> str:
    return text.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"')


def measure_text(text: str, font: str, fsize: int) -> tuple[int, int]:
    """Measure rendered label dimensions using ImageMagick label: engine."""
    key = (font, fsize, text)
    if key not in _MEASURE_CACHE:
        out = subprocess.check_output(
            ["convert", "-font", font, "-pointsize", str(fsize), f"label:{text}", "-format", "%w %h", "info:"],
            text=True,
        ).strip()
        parts = out.split()
        _MEASURE_CACHE[key] = (int(parts[0]), int(parts[1]))
    return _MEASURE_CACHE[key]


def measure_cap_offset(font: str, fsize: int) -> tuple[int, int]:
    """Measure exact top ink offset and cap-height for NorthWest MVG `text x,y`."""
    key = (font, fsize)
    if key not in _ASCENT_CACHE:
        out = subprocess.check_output(
            [
                "convert", "-size", f"{fsize * 4}x{fsize * 3}", "xc:black",
                "-gravity", "NorthWest", "-font", font, "-pointsize", str(fsize),
                "-fill", "white", "-draw", 'text 0,0 "HAg"', "-trim",
                "-format", "%h %Y", "info:",
            ],
            text=True,
        ).strip()
        parts = out.split()
        ink_h = int(parts[0])
        top_off = int(parts[1].replace("+", ""))
        _ASCENT_CACHE[key] = (top_off, ink_h)
    return _ASCENT_CACHE[key]


def draw_centered_text(
    mvg: list[str],
    cx: int,
    cy: int,
    text: str,
    fg: str,
    font: str = FONT_BODY,
    fsize: int = 20,
):
    """Draw text mathematically centered around (cx, cy) in NorthWest coordinate mode."""
    tw, _ = measure_text(text, font, fsize)
    top_off, ink_h = measure_cap_offset(font, fsize)
    tx = int(cx - tw / 2)
    ty = int(cy - top_off - ink_h / 2)
    mvg.append(f"stroke none font '{font}' font-size {fsize} fill {fg} text {tx},{ty} '{esc(text)}'")


def draw_vcenter_text(
    mvg: list[str],
    tx: int,
    cy: int,
    text: str,
    fg: str,
    font: str = FONT_BODY,
    fsize: int = 20,
):
    """Draw left-aligned text mathematically vertically centered on `cy`."""
    top_off, ink_h = measure_cap_offset(font, fsize)
    ty = int(cy - top_off - ink_h / 2)
    mvg.append(f"stroke none font '{font}' font-size {fsize} fill {fg} text {tx},{ty} '{esc(text)}'")


def draw_chip(
    mvg: list[str],
    x: int,
    y: int,
    w: int,
    h: int,
    text: str,
    bg: str,
    border: str,
    fg: str,
    font: str = FONT_BODY,
    fsize: int = 20,
    radius: int | None = None,
):
    r = h // 2 if radius is None else radius
    mvg.append(f"fill {bg} stroke {border} stroke-width 1.6 roundrectangle {x},{y} {x+w},{y+h} {r},{r}")
    draw_centered_text(mvg, x + w // 2, y + h // 2, text, fg, font, fsize)


def make_gradient_bg(path: Path, w: int, h: int, c1: str, c2: str, glow1: str, glow2: str):
    run_magick([
        "-size", f"{w}x{h}", f"gradient:{c1}-{c2}",
        "(", "-size", f"{w}x{h}", f"radial-gradient:{glow1}-none", "-geometry", "+0+0", ")",
        "-compose", "screen", "-composite",
        "(", "-size", f"{w}x{h}", f"radial-gradient:{glow2}-none", "-geometry", f"+{w//4}+{h//3}", ")",
        "-compose", "screen", "-composite",
        str(path)
    ])


def make_rounded_mask(path: Path, w: int, h: int, radius: int):
    run_magick([
        "-size", f"{w}x{h}", "xc:black",
        "-fill", "white", "-draw", f"roundrectangle 0,0 {w-1},{h-1} {radius},{radius}",
        str(path)
    ])


def render_mvg_canvas(
    out_path: Path,
    w: int,
    h: int,
    bg_top: str,
    bg_bot: str,
    glow1: str,
    glow2: str,
    mvg_lines: list[str],
    composites: list[tuple[str, int, int, int, int, bool]] | None = None,
):
    with tempfile.TemporaryDirectory() as td:
        td_path = Path(td)
        bg = td_path / "bg.png"
        make_gradient_bg(bg, w, h, bg_top, bg_bot, glow1, glow2)

        cmd = [str(bg), "-draw", "\n".join(mvg_lines)]
        if composites:
            for idx, (img_path, cx, cy, cw, ch, circle) in enumerate(composites):
                proc_img = td_path / f"comp_{idx}.png"
                mask = td_path / f"mask_{idx}.png"
                make_rounded_mask(mask, cw, ch, cw // 2 if circle else max(16, cw // 5))
                run_magick([
                    img_path, "-resize", f"{cw}x{ch}^", "-gravity", "center", "-extent", f"{cw}x{ch}",
                    str(mask), "-alpha", "off", "-compose", "CopyOpacity", "-composite",
                    str(proc_img)
                ])
                cmd.extend([str(proc_img), "-geometry", f"+{cx}+{cy}", "-compose", "Over", "-composite"])
        cmd.append(str(out_path))
        run_magick(cmd)


def add_header_and_phone_frame(
    mvg: list[str],
    eyebrow: str,
    title: str,
    subtitle: str,
    accent: str,
    phone_bg: str,
    phone_border: str,
    is_light_phone: bool = False,
):
    mvg.append("gravity NorthWest")
    # Studio header (y=64..280) on 1080x2280 canvas
    eyebrow_w, _ = measure_text(eyebrow, FONT_MONO, 20)
    pill_w = max(420, eyebrow_w + 68)
    px1 = (1080 - pill_w) // 2
    draw_chip(mvg, px1, 62, pill_w, 46, eyebrow, "rgba(255,255,255,0.07)", accent, accent, FONT_MONO, 20)

    draw_centered_text(mvg, 540, 152, title, "#F8FAFC", FONT_DISPLAY, 50)
    draw_centered_text(mvg, 540, 214, subtitle, "#CBD5E1", FONT_BODY, 25)

    # Phone drop shadow + titanium frame (x=80..1000, y=288..2208)
    mvg.append("fill rgba(0,0,0,0.48) stroke none roundrectangle 94,308 1012,2222 74,74")
    mvg.append("fill #1E2430 stroke #475569 stroke-width 3 roundrectangle 80,288 1000,2202 72,72")
    # Inner screen canvas (x=100..980, y=308..2182)
    mvg.append(f"fill {phone_bg} stroke {phone_border} stroke-width 2 roundrectangle 100,308 980,2182 58,58")

    # Phone Status Bar + camera punch-hole
    sb_color = "#0F172A" if is_light_phone else "#E2E8F0"
    draw_vcenter_text(mvg, 152, 352, "9:41", sb_color, FONT_MONO, 21)
    mvg.append("fill #090D14 stroke rgba(255,255,255,0.22) stroke-width 2 circle 540,352 552,352")
    draw_vcenter_text(mvg, 790, 352, "5G   94%", sb_color, FONT_MONO, 19)
    mvg.append(f"fill none stroke {sb_color} stroke-width 2 roundrectangle 900,342 938,362 5,5")
    mvg.append("fill #10B981 stroke none roundrectangle 904,346 932,358 3,3")
    # Home gesture indicator bar
    ind_color = "rgba(15,23,42,0.30)" if is_light_phone else "rgba(255,255,255,0.35)"
    mvg.append(f"fill {ind_color} stroke none roundrectangle 420,2156 660,2164 4,4")


def card_01_home_liquid_glass():
    out = OUT_SHOTS / "01-home-liquid-glass.png"
    mvg = []
    add_header_and_phone_frame(
        mvg,
        eyebrow="01 · HOME COMMAND CENTER",
        title="Clean Discovery & Liquid Glass",
        subtitle="Thumb-zone controls, 23+ search engines & zero-clutter start page",
        accent="#38BDF8",
        phone_bg="#080B12",
        phone_border="rgba(56,189,248,0.48)",
    )
    # Top status pills (NO Onion!)
    draw_chip(mvg, 136, 404, 186, 48, "Normal Active", "rgba(56,189,248,0.20)", "#38BDF8", "#E0F2FE", FONT_BODY, 19)
    draw_chip(mvg, 334, 404, 168, 48, "Workspace", "rgba(255,255,255,0.06)", "rgba(255,255,255,0.16)", "#CBD5E1", FONT_BODY, 19)
    draw_chip(mvg, 514, 404, 192, 48, "Shield · 148", "rgba(16,185,129,0.18)", "#10B981", "#6EE7B7", FONT_BODY, 19)
    draw_chip(mvg, 718, 404, 226, 48, "AI Filter Beta", "rgba(129,140,248,0.18)", "#818CF8", "#C7D2FE", FONT_BODY, 19)

    # Center Brand Title below icon (icon composited at x=476, y=482, size=128)
    draw_centered_text(mvg, 540, 650, "Ayush Khoj", "#F8FAFC", FONT_DISPLAY, 48)
    draw_centered_text(mvg, 540, 704, "Search faster · Unified logins across engines", "#94A3B8", FONT_BODY, 22)

    # 4x2 Speed Dial Shortcuts (y=756..1180)
    tiles = [
        ("DuckDuckGo", "#DE5833", "D"),
        ("GitHub", "#E2E8F0", "GH"),
        ("Wikipedia", "#94A3B8", "W"),
        ("YouTube", "#EF4444", "YT"),
        ("MDN Docs", "#38BDF8", "M"),
        ("F-Droid", "#10B981", "FD"),
        ("StackOver", "#F59E0B", "SO"),
        ("Add Tile", "#818CF8", "+"),
    ]
    for i, (label, col, glyph) in enumerate(tiles):
        r, c = divmod(i, 4)
        tx = 148 + c * 204
        ty = 758 + r * 202
        # Glass card with crisp subtle specular top rim
        mvg.append(f"fill rgba(17,24,39,0.88) stroke rgba(255,255,255,0.16) stroke-width 1.5 roundrectangle {tx},{ty} {tx+172},{ty+136} 30,30")
        mvg.append(f"fill {col} stroke none circle {tx+86},{ty+68} {tx+116},{ty+68}")
        draw_centered_text(mvg, tx + 86, ty + 68, glyph, "#090D14", FONT_DISPLAY, 24)
        draw_centered_text(mvg, tx + 86, ty + 162, label, "#E2E8F0", FONT_BODY, 20)

    # Thumb-Zone Liquid Glass Omnibox + Emerald AI Accent Lining (y=1218..1336)
    mvg.append("fill rgba(17,24,39,0.94) stroke #10B981 stroke-width 3 roundrectangle 136,1218 944,1334 58,58")
    mvg.append("fill none stroke rgba(255,255,255,0.22) stroke-width 1 roundrectangle 140,1222 940,1330 54,54")
    draw_chip(mvg, 154, 1242, 190, 68, "DuckDuckGo", "rgba(56,189,248,0.18)", "#38BDF8", "#7DD3FC", FONT_DISPLAY, 21)
    draw_vcenter_text(mvg, 364, 1276, "Search or type URL...", "#94A3B8", FONT_BODY, 24)
    for ax, sym in [(770, "AI"), (835, "Mic"), (898, "QR")]:
        mvg.append(f"fill rgba(255,255,255,0.08) stroke rgba(255,255,255,0.18) stroke-width 1 circle {ax},1276 {ax+24},1276")
        draw_centered_text(mvg, ax, 1276, sym, "#38BDF8", FONT_MONO, 16)

    # Engine Quick-Switch Strip — 5 cleanly sized chips fitting inside x=136..944 (width 808)
    engines = [("DDG", 118, True), ("Google", 140, False), ("Perplexity", 168, False), ("GitHub", 142, False), ("23+ All", 180, False)]
    # 118+140+168+142+180 = 748 + 4*15 = 808!
    ex = 136
    for name, ew, act in engines:
        draw_chip(
            mvg, ex, 1364, ew, 48, name,
            "rgba(56,189,248,0.22)" if act else "rgba(255,255,255,0.06)",
            "#38BDF8" if act else "rgba(255,255,255,0.16)",
            "#E0F2FE" if act else "#CBD5E1",
            FONT_BODY, 19,
        )
        ex += ew + 15

    # Info Cards in Thumb Zone (y=1450..1932)
    mvg.append("fill rgba(17,24,39,0.85) stroke rgba(56,189,248,0.38) stroke-width 1.5 roundrectangle 136,1448 944,1690 28,28")
    draw_vcenter_text(mvg, 170, 1492, "Unified Normal-Mode Sessions", "#F8FAFC", FONT_DISPLAY, 26)
    draw_vcenter_text(mvg, 170, 1538, "Switch Google -> DuckDuckGo -> Perplexity -> GitHub", "#94A3B8", FONT_BODY, 21)
    draw_vcenter_text(mvg, 170, 1572, "without losing cookies or signing in again.", "#94A3B8", FONT_BODY, 21)
    draw_chip(mvg, 170, 1614, 210, 44, "OAuth 2.0 Sync", "rgba(16,185,129,0.18)", "#10B981", "#6EE7B7", FONT_BODY, 18)
    draw_chip(mvg, 396, 1614, 215, 44, "Zero Telemetry", "rgba(56,189,248,0.18)", "#38BDF8", "#7DD3FC", FONT_BODY, 18)
    draw_chip(mvg, 627, 1614, 248, 44, "No GPU Blur Drag", "rgba(129,140,248,0.18)", "#818CF8", "#C7D2FE", FONT_BODY, 18)

    mvg.append("fill rgba(17,24,39,0.85) stroke rgba(16,185,129,0.40) stroke-width 1.5 roundrectangle 136,1720 944,1938 28,28")
    draw_vcenter_text(mvg, 170, 1766, "Thumb-Zone Ergonomics Enabled", "#F8FAFC", FONT_DISPLAY, 26)
    draw_vcenter_text(mvg, 170, 1814, "Omnibox, Engine Pill, and Floating Dock anchored in natural", "#94A3B8", FONT_BODY, 21)
    draw_vcenter_text(mvg, 170, 1848, "one-handed reach with specular Liquid Glass edge contrast.", "#94A3B8", FONT_BODY, 21)
    draw_chip(mvg, 170, 1878, 224, 40, "Emerald AI Lining", "rgba(16,185,129,0.16)", "#10B981", "#6EE7B7", FONT_BODY, 17)
    draw_chip(mvg, 410, 1878, 214, 40, ">=48dp Targets", "rgba(56,189,248,0.16)", "#38BDF8", "#7DD3FC", FONT_BODY, 17)

    # Floating Ergonomic Bottom Dock (y=1978..2092)
    mvg.append("fill rgba(15,23,42,0.96) stroke rgba(56,189,248,0.55) stroke-width 2 roundrectangle 148,1978 932,2092 56,56")
    dock_items = ["Back", "Fwd", "Home", "Tabs (3)", "Shield", "Menu"]
    for idx, di in enumerate(dock_items):
        dx = 172 + idx * 124
        col = "#38BDF8" if di == "Home" else ("#10B981" if di == "Shield" else "#E2E8F0")
        bg_pill = "rgba(56,189,248,0.18)" if di == "Home" else "rgba(255,255,255,0.06)"
        mvg.append(f"fill {bg_pill} stroke none roundrectangle {dx},1996 {dx+112},2074 28,28")
        draw_centered_text(mvg, dx + 56, 2035, di, col, FONT_DISPLAY, 19)

    render_mvg_canvas(
        out, 1080, 2280,
        "#060911", "#0F172A", "rgba(56,189,248,0.22)", "rgba(16,185,129,0.18)",
        mvg,
        composites=[(APP_ICON, 476, 478, 128, 128, False)],
    )


def card_02_all_20_color_themes():
    out = OUT_SHOTS / "02-all-20-color-themes.png"
    mvg = []
    add_header_and_phone_frame(
        mvg,
        eyebrow="02 · 20 CURATED COLOR PRESETS",
        title="Dark-Fused & Light Palettes",
        subtitle="Obsidian Electrical, AI Studio Emerald, Porsche Cobalt & crisp Light themes",
        accent="#10B981",
        phone_bg="#0A0D14",
        phone_border="rgba(16,185,129,0.48)",
    )
    draw_vcenter_text(mvg, 136, 412, "Theme & Palette Studio (20)", "#F8FAFC", FONT_DISPLAY, 31)
    draw_chip(mvg, 136, 452, 126, 44, "All (20)", "rgba(16,185,129,0.24)", "#10B981", "#6EE7B7", FONT_BODY, 18)
    draw_chip(mvg, 276, 452, 140, 44, "Dark (14)", "rgba(255,255,255,0.06)", "rgba(255,255,255,0.18)", "#CBD5E1", FONT_BODY, 18)
    draw_chip(mvg, 430, 452, 136, 44, "Light (6)", "rgba(255,255,255,0.06)", "rgba(255,255,255,0.18)", "#CBD5E1", FONT_BODY, 18)
    draw_chip(mvg, 694, 452, 250, 44, "WCAG AA+ Verified", "rgba(56,189,248,0.16)", "#38BDF8", "#7DD3FC", FONT_BODY, 18)

    palettes = [
        ("Obsidian Pro", "#0A0D14", "#131824", "#3B82F6", "#60A5FA", False),
        ("Obsidian Electrical", "#080B12", "#111827", "#38BDF8", "#818CF8", False),
        ("AI Dev Terminal", "#090D11", "#121922", "#10B981", "#38BDF8", False),
        ("Graphite Emerald", "#101417", "#1A2126", "#34D399", "#10B981", False),
        ("Carbon Volt Media", "#0B0D0F", "#16191E", "#A3E635", "#34D399", False),
        ("AI Studio Emerald", "#07110F", "#0F1F1B", "#2DD4BF", "#10B981", False),
        ("Porsche Cobalt", "#090C14", "#141C2E", "#60A5FA", "#3B82F6", False),
        ("Cobalt Terracotta", "#0E121A", "#18202D", "#E07A5F", "#60A5FA", False),
        ("Gunmetal & Gold", "#0D0E12", "#181B22", "#EAB308", "#FDE047", False),
        ("Midnight Aurora", "#070B19", "#141C33", "#8B5CF6", "#22D3EE", False),
        ("Nord Frost", "#242933", "#2E3440", "#88C0D0", "#81A1C1", False),
        ("Cyber Amber", "#0B0B0D", "#16161B", "#F59E0B", "#FBBF24", False),
        ("Titanium Slate", "#12151C", "#1E232E", "#E2E8F0", "#7DD3FC", False),
        ("OLED Pitch Black", "#000000", "#0B0D12", "#60A5FA", "#A5C8FF", False),
        ("Creamy Porcelain", "#FAF8F5", "#FFFFFF", "#1D4ED8", "#3B82F6", True),
        ("Solar Sand", "#FCF7EE", "#FFFFFF", "#C2410C", "#EA580C", True),
        ("Sage & Cream", "#F4F6F0", "#FFFFFF", "#047857", "#10B981", True),
        ("Sage Paper Forest", "#F2F4EE", "#FAFCF7", "#2D6A4F", "#40916C", True),
        ("Mint Palm", "#EEF7F4", "#FFFFFF", "#0F766E", "#14B8A6", True),
        ("Alabaster Cobalt", "#F4F6FA", "#FFFFFF", "#1E40AF", "#3B82F6", True),
    ]

    # 2 cols x 10 rows (y: 520..1990 -> step 148, card h 134, w 394)
    for idx, (name, bg, surf, a1, a2, is_light) in enumerate(palettes):
        row, col = divmod(idx, 2)
        px = 136 + col * 414
        py = 520 + row * 148
        border_c = a1 if idx == 1 else ("rgba(15,23,42,0.18)" if is_light else "rgba(255,255,255,0.15)")
        sw = 2.6 if idx == 1 else 1.2
        mvg.append(f"fill {bg} stroke {border_c} stroke-width {sw} roundrectangle {px},{py} {px+394},{py+134} 22,22")
        mvg.append(f"fill {surf} stroke none roundrectangle {px+14},{py+14} {px+380},{py+68} 14,14")
        mvg.append(f"fill {a1} stroke none circle {px+44},{py+41} {px+60},{py+41}")
        mvg.append(f"fill {a2} stroke none circle {px+84},{py+41} {px+100},{py+41}")
        ink_top = "#0F172A" if is_light else "#E2E8F0"
        draw_vcenter_text(mvg, px + 116, py + 41, f"{a1} · {'LIGHT' if is_light else 'DARK'}", ink_top, FONT_MONO, 17)
        draw_vcenter_text(mvg, px + 18, py + 100, name, ink_top, FONT_DISPLAY, 22)

    mvg.append("fill rgba(255,255,255,0.06) stroke rgba(255,255,255,0.18) stroke-width 1.2 roundrectangle 136,2016 944,2096 22,22")
    draw_centered_text(mvg, 540, 2056, "Custom Hex & R/G/B Sliders + Dynamic Gradient Sync", "#CBD5E1", FONT_BODY, 20)

    render_mvg_canvas(
        out, 1080, 2280,
        "#050A0E", "#0D1917", "rgba(16,185,129,0.24)", "rgba(56,189,248,0.18)",
        mvg,
    )


def card_03_ui_styles_bento_glass():
    out = OUT_SHOTS / "03-ui-styles-bento-glass.png"
    mvg = []
    add_header_and_phone_frame(
        mvg,
        eyebrow="03 · 8 LAYOUTS & 10 SURFACE STYLES",
        title="Liquid Glass, Bento & M3",
        subtitle="Glass Morph 2.0, Botanical Bento, Metallic Expressive & Editorial Minimal",
        accent="#2DD4BF",
        phone_bg="#07110F",
        phone_border="rgba(45,212,191,0.48)",
    )
    draw_vcenter_text(mvg, 136, 412, "Home Layouts (8) & Design Styles (10)", "#F0FDFA", FONT_DISPLAY, 30)

    layouts = [
        ("Clean Discovery", "Spacious bar & 4x2 grid", "#0B1220", "#38BDF8", False, "grid"),
        ("Glass Luxury", "Frosted aurora specular cards", "#11192E", "#8B5CF6", False, "luxury"),
        ("Liquid Glass", "Optical bars, zero blur drag", "#09181A", "#2DD4BF", False, "liquid"),
        ("Minimal Zen", "Centered monochrome focus", "#0E1117", "#E2E8F0", False, "zen"),
        ("Neon Cyber", "Sharp borders & mono data", "#090B0E", "#A3E635", False, "cyber"),
        ("Botanical Bento", "Modular organic bento grid", "#0F1F1B", "#10B981", False, "bento"),
        ("Editorial Minimal", "Warm light serif airy UI", "#FAF8F5", "#1D4ED8", True, "editorial"),
        ("Classic Compact", "Bottom thumb-reach dock", "#141C2E", "#60A5FA", False, "compact"),
    ]
    for idx, (title_l, sub_l, bg_l, acc_l, light_l, kind) in enumerate(layouts):
        r, c = divmod(idx, 2)
        lx = 136 + c * 414
        ly = 458 + r * 260
        border = acc_l if idx in (2, 5) else ("rgba(15,23,42,0.18)" if light_l else "rgba(255,255,255,0.16)")
        rad = 6 if kind == "cyber" else 24
        mvg.append(f"fill {bg_l} stroke {border} stroke-width 2 roundrectangle {lx},{ly} {lx+394},{ly+242} {rad},{rad}")
        fg = "#0F172A" if light_l else "#F8FAFC"
        sub_fg = "#475569" if light_l else "#94A3B8"
        card_surf = "rgba(15,23,42,0.08)" if light_l else "rgba(255,255,255,0.08)"

        # Distinct mini UI wireframe per layout!
        if kind == "zen":
            mvg.append(f"fill {card_surf} stroke {acc_l} stroke-width 1.4 roundrectangle {lx+44},{ly+56} {lx+350},{ly+104} 24,24")
            mvg.append(f"fill {acc_l} stroke none circle {lx+72},{ly+80} {lx+82},{ly+80}")
        elif kind == "bento":
            mvg.append(f"fill {card_surf} stroke {acc_l} stroke-width 1.4 roundrectangle {lx+22},{ly+22} {lx+228},{ly+140} 18,18")
            mvg.append(f"fill rgba(16,185,129,0.20) stroke {acc_l} stroke-width 1.2 roundrectangle {lx+242},{ly+22} {lx+372},{ly+76} 14,14")
            mvg.append(f"fill {card_surf} stroke rgba(255,255,255,0.14) stroke-width 1.2 roundrectangle {lx+242},{ly+86} {lx+372},{ly+140} 14,14")
        elif kind == "compact":
            for ti in range(4):
                bx = lx + 22 + ti * 88
                mvg.append(f"fill {card_surf} stroke rgba(255,255,255,0.12) stroke-width 1 roundrectangle {bx},{ly+24} {bx+76},{ly+82} 14,14")
            mvg.append(f"fill {card_surf} stroke {acc_l} stroke-width 1.6 roundrectangle {lx+22},{ly+96} {lx+372},{ly+142} 22,22")
        elif kind == "cyber":
            mvg.append(f"fill {card_surf} stroke {acc_l} stroke-width 1.5 roundrectangle {lx+22},{ly+22} {lx+372},{ly+66} 4,4")
            for ti in range(3):
                bx = lx + 22 + ti * 118
                mvg.append(f"fill {card_surf} stroke rgba(163,230,53,0.4) stroke-width 1 roundrectangle {bx},{ly+80} {bx+108},{ly+140} 4,4")
        elif kind == "liquid":
            mvg.append(f"fill rgba(45,212,191,0.14) stroke {acc_l} stroke-width 2 roundrectangle {lx+22},{ly+22} {lx+372},{ly+70} 24,24")
            mvg.append(f"fill none stroke rgba(255,255,255,0.35) stroke-width 1 roundrectangle {lx+25},{ly+25} {lx+369},{ly+67} 21,21")
            for ti in range(4):
                bx = lx + 22 + ti * 88
                mvg.append(f"fill {card_surf} stroke rgba(45,212,191,0.35) stroke-width 1 roundrectangle {bx},{ly+84} {bx+76},{ly+140} 18,18")
        else:
            mvg.append(f"fill {card_surf} stroke {acc_l} stroke-width 1.4 roundrectangle {lx+22},{ly+22} {lx+372},{ly+68} 22,22")
            mvg.append(f"fill {acc_l} stroke none circle {lx+46},{ly+45} {lx+58},{ly+45}")
            for ti in range(4):
                bx = lx + 22 + ti * 88
                mvg.append(f"fill {card_surf} stroke rgba(148,163,184,0.22) stroke-width 1 roundrectangle {bx},{ly+84} {bx+76},{ly+140} 14,14")

        font_t = FONT_SERIF if kind == "editorial" else FONT_DISPLAY
        draw_vcenter_text(mvg, lx + 22, ly + 178, title_l, fg, font_t, 24)
        draw_vcenter_text(mvg, lx + 22, ly + 214, sub_l, sub_fg, FONT_BODY, 18)

    # 10 Surface Design Styles Section (y=1526..2106)
    mvg.append("fill rgba(15,31,27,0.92) stroke rgba(45,212,191,0.42) stroke-width 1.6 roundrectangle 136,1526 944,2108 28,28")
    draw_vcenter_text(mvg, 168, 1572, "10 Surface Design Styles (Live Tokens)", "#F0FDFA", FONT_DISPLAY, 27)
    styles = [
        ("Glassmorphism", "#38BDF8"), ("Glass Morph 2.0", "#2DD4BF"),
        ("Liquid Glass", "#10B981"), ("Botanical Bento", "#34D399"),
        ("Metallic M3", "#60A5FA"), ("Editorial Minimal", "#E2E8F0"),
        ("Minimalist Zen", "#94A3B8"), ("Material Soft", "#F59E0B"),
        ("Neobrutalism", "#E07A5F"), ("Cyber Terminal", "#A3E635"),
    ]
    for si, (sname, scol) in enumerate(styles):
        sr, sc = divmod(si, 2)
        sx = 168 + sc * 378
        sy = 1618 + sr * 90
        draw_chip(mvg, sx, sy, 360, 68, sname, "rgba(255,255,255,0.06)", scol, "#F8FAFC", FONT_DISPLAY, 21)

    render_mvg_canvas(
        out, 1080, 2280,
        "#04100E", "#0C1E1B", "rgba(45,212,191,0.22)", "rgba(16,185,129,0.20)",
        mvg,
    )


def card_04_buttons_fonts_studio():
    out = OUT_SHOTS / "04-buttons-fonts-studio.png"
    mvg = []
    add_header_and_phone_frame(
        mvg,
        eyebrow="04 · BUTTONS & TYPOGRAPHY ENGINE",
        title="Custom Buttons & 12 Local Fonts",
        subtitle="Pill / Squircle / Soft / Sharp buttons + SIL OFL 1.1 bundled typefaces",
        accent="#818CF8",
        phone_bg="#0B0F19",
        phone_border="rgba(129,140,248,0.48)",
    )
    # Section A: Button Shapes & Surface Styles (y=402..1110)
    mvg.append("fill rgba(19,25,40,0.92) stroke rgba(129,140,248,0.40) stroke-width 1.6 roundrectangle 136,404 944,1110 28,28")
    draw_vcenter_text(mvg, 168, 444, "Customizable Button Studio (48–60 dp)", "#F8FAFC", FONT_DISPLAY, 27)

    shapes = [("Pill (999dp)", 36), ("Squircle (16dp)", 16), ("Soft (12dp)", 11), ("Sharp (6dp)", 5)]
    for i, (slabel, rad) in enumerate(shapes):
        bx = 168 + i * 188
        act = (i == 1)
        draw_chip(
            mvg, bx, 484, 174, 72, slabel,
            "#38BDF8" if act else "rgba(255,255,255,0.08)",
            "#38BDF8" if act else "rgba(255,255,255,0.24)",
            "#090D14" if act else "#E2E8F0",
            FONT_DISPLAY, 17, radius=rad,
        )

    bstyles = [
        ("Filled Primary CTA", "#38BDF8", "#38BDF8", "#090D14", 26),
        ("Tonal Soft Surface", "rgba(56,189,248,0.20)", "#38BDF8", "#BAE6FD", 26),
        ("Outlined Specular", "rgba(255,255,255,0.03)", "#818CF8", "#E0E7FF", 26),
        ("Liquid Glass Rim + AI Lining", "rgba(16,185,129,0.16)", "#10B981", "#ECFDF5", 39),
    ]
    for bi, (blabel, bbg, bbd, bfg, brad) in enumerate(bstyles):
        by = 584 + bi * 98
        mvg.append(f"fill {bbg} stroke {bbd} stroke-width 2 roundrectangle 168,{by} 912,{by+78} {brad},{brad}")
        draw_vcenter_text(mvg, 206, by + 39, blabel, bfg, FONT_DISPLAY, 24)
        draw_vcenter_text(mvg, 804, by + 39, "52 dp", bfg, FONT_MONO, 19)

    draw_vcenter_text(mvg, 168, 1008, "Touch Target Height: 52 dp (Strict >= 48dp accessible)", "#CBD5E1", FONT_BODY, 21)
    mvg.append("fill rgba(255,255,255,0.14) stroke none roundrectangle 168,1054 912,1066 6,6")
    mvg.append("fill #38BDF8 stroke none roundrectangle 168,1054 520,1066 6,6")
    mvg.append("fill #FFFFFF stroke #38BDF8 stroke-width 3 circle 520,1060 534,1060")

    # Section B: 12 Bundled Local Fonts + Custom Import (y=1136..2108)
    mvg.append("fill rgba(19,25,40,0.92) stroke rgba(56,189,248,0.38) stroke-width 1.6 roundrectangle 136,1136 944,2108 28,28")
    draw_vcenter_text(mvg, 168, 1176, "12 Bundled SIL OFL Fonts + Custom Import", "#F8FAFC", FONT_DISPLAY, 27)
    draw_vcenter_text(mvg, 168, 1214, "Font Weight (Light / Regular / Medium) · Letter Spacing · Web Zoom", "#94A3B8", FONT_BODY, 19)

    font_samples = [
        ("Plus Jakarta Sans", "Modern UI", "plus_jakarta_sans.ttf"),
        ("Inter", "Crisp Clean", "inter.ttf"),
        ("Outfit", "Light Geo", "outfit.ttf"),
        ("DM Sans", "Minimal", "dm_sans.ttf"),
        ("Manrope", "Soft Light", "manrope.ttf"),
        ("Sora", "Display", "sora.ttf"),
        ("Lexend", "Readable", "lexend.ttf"),
        ("Space Grotesk", "Technical", "space_grotesk.ttf"),
        ("Lora", "Editorial", "lora.ttf"),
        ("Playfair Display", "Serif", "playfair_display.ttf"),
        ("JetBrains Mono", "Code", "jetbrains_mono.ttf"),
        ("Fira Code", "Terminal", "fira_code.ttf"),
    ]
    for fi, (fname, fcat, ffile) in enumerate(font_samples):
        fr, fc = divmod(fi, 2)
        fx = 168 + fc * 378
        fy = 1248 + fr * 118
        fpath = str(FONTS / ffile)
        mvg.append(f"fill rgba(255,255,255,0.05) stroke {'#818CF8' if fi==0 else 'rgba(255,255,255,0.14)'} stroke-width 1.4 roundrectangle {fx},{fy} {fx+360},{fy+102} 18,18")
        draw_vcenter_text(mvg, fx + 20, fy + 34, fname, "#F8FAFC", fpath, 23)
        draw_vcenter_text(mvg, fx + 20, fy + 74, f"AaBbCc 123 · {fcat}", "#38BDF8", fpath, 17)

    draw_chip(mvg, 168, 1990, 360, 66, "Weight: Light / Reg / Med", "rgba(129,140,248,0.18)", "#818CF8", "#E0E7FF", FONT_BODY, 20)
    draw_chip(mvg, 546, 1990, 366, 66, "Import Custom .ttf / .otf", "rgba(16,185,129,0.18)", "#10B981", "#6EE7B7", FONT_BODY, 20)

    render_mvg_canvas(
        out, 1080, 2280,
        "#070815", "#11162B", "rgba(129,140,248,0.24)", "rgba(56,189,248,0.18)",
        mvg,
    )


def card_05_browsing_liquid_top_media_pill():
    out = OUT_SHOTS / "05-browsing-liquid-top-media-pill.png"
    mvg = []
    add_header_and_phone_frame(
        mvg,
        eyebrow="05 · BROWSING & FLOATING MEDIA PILL",
        title="Liquid Glass Top Bar & Media Pill",
        subtitle="Zero-blur contrast over web content + real-time Mute & 1x–2x playback speed",
        accent="#38BDF8",
        phone_bg="#0B101B",
        phone_border="rgba(56,189,248,0.48)",
    )
    # Floating Liquid Glass Top Address Bar (y=402..498)
    mvg.append("fill rgba(15,23,42,0.95) stroke #10B981 stroke-width 2.5 roundrectangle 132,402 948,496 47,47")
    mvg.append("fill none stroke rgba(255,255,255,0.22) stroke-width 1 roundrectangle 136,406 944,492 43,43")
    draw_chip(mvg, 152, 422, 114, 54, "HTTPS", "rgba(16,185,129,0.20)", "#10B981", "#6EE7B7", FONT_MONO, 19)
    draw_vcenter_text(mvg, 286, 449, "developer.android.com/compose", "#F8FAFC", FONT_DISPLAY, 23)
    draw_chip(mvg, 728, 422, 102, 54, "Lock", "rgba(56,189,248,0.18)", "#38BDF8", "#7DD3FC", FONT_BODY, 19)
    draw_chip(mvg, 840, 422, 90, 54, "AI", "rgba(16,185,129,0.18)", "#10B981", "#6EE7B7", FONT_MONO, 19)

    # Active Webpage Content Canvas (y=522..1870)
    mvg.append("fill #111827 stroke rgba(255,255,255,0.12) stroke-width 1 roundrectangle 124,522 956,1870 30,30")
    mvg.append("fill #090D16 stroke rgba(56,189,248,0.38) stroke-width 1.5 roundrectangle 152,554 928,940 24,24")
    mvg.append("fill rgba(56,189,248,0.22) stroke #38BDF8 stroke-width 2.5 circle 540,726 584,726")
    mvg.append("fill #FFFFFF stroke none polygon 528,704 528,748 564,726")
    draw_vcenter_text(mvg, 188, 868, "Kotlin & Jetpack Compose Media Stream · 1080p60", "#F8FAFC", FONT_DISPLAY, 23)
    mvg.append("fill rgba(255,255,255,0.18) stroke none roundrectangle 188,904 892,914 5,5")
    mvg.append("fill #38BDF8 stroke none roundrectangle 188,904 610,914 5,5")
    mvg.append("fill #FFFFFF stroke #38BDF8 stroke-width 2.5 circle 610,909 620,909")

    draw_chip(mvg, 152, 970, 232, 46, "Reader Mode Ready", "rgba(56,189,248,0.16)", "#38BDF8", "#7DD3FC", FONT_BODY, 18)
    draw_chip(mvg, 398, 970, 258, 46, "0 Trackers · Blocked 14", "rgba(16,185,129,0.16)", "#10B981", "#6EE7B7", FONT_BODY, 18)

    draw_vcenter_text(mvg, 156, 1064, "Hardware-Accelerated WebView", "#F8FAFC", FONT_DISPLAY, 34)
    draw_vcenter_text(mvg, 156, 1110, "Without GPU Blur Scroll Drag", "#F8FAFC", FONT_DISPLAY, 34)
    lines = [
        "Restricting blur strictly to floating chrome preserves crisp text contrast",
        "even over high-contrast video thumbnails and dense editorial layouts.",
        "",
        "• Website Lock stays locked to same origin or same registrable domain.",
        "• URL Tracking Stripper removes utm_*, fbclid & gclid before load.",
        "• On-device Extractive Summarizer extracts key bullet points offline.",
        "• Forced Algorithmic Dark Mode & 50–200% Web Text Zoom per session.",
    ]
    for li, ltxt in enumerate(lines):
        if ltxt:
            draw_vcenter_text(mvg, 156, 1172 + li * 44, ltxt, "#CBD5E1", FONT_BODY, 21)

    mvg.append("fill rgba(16,185,129,0.10) stroke rgba(16,185,129,0.42) stroke-width 1.5 roundrectangle 152,1508 928,1762 22,22")
    draw_vcenter_text(mvg, 184, 1554, "On-Device Page Summary (Offline Extractive)", "#6EE7B7", FONT_DISPLAY, 24)
    draw_vcenter_text(mvg, 184, 1608, "1. Pure AndroidX WebKit rendering with lazy WebGL probing.", "#D1FAE5", FONT_BODY, 20)
    draw_vcenter_text(mvg, 184, 1652, "2. Zero analytics telemetry; cookies unified or isolated per tab.", "#D1FAE5", FONT_BODY, 20)
    draw_vcenter_text(mvg, 184, 1696, "3. Instant reader view strips clutter while preserving typography.", "#D1FAE5", FONT_BODY, 20)

    # Floating Media Control Pill docked in thumb zone (y=1894..1968)
    mvg.append("fill rgba(15,23,42,0.96) stroke #10B981 stroke-width 2 roundrectangle 246,1894 834,1968 37,37")
    draw_chip(mvg, 264, 1909, 130, 44, "Audio ON", "rgba(56,189,248,0.20)", "#38BDF8", "#E0F2FE", FONT_DISPLAY, 18)
    for si, sp in enumerate(["1.0x", "1.25x", "1.5x", "2.0x"]):
        sx = 410 + si * 102
        act = (si == 2)
        draw_chip(
            mvg, sx, 1909, 92, 44, sp,
            "#10B981" if act else "rgba(255,255,255,0.08)",
            "#10B981" if act else "rgba(255,255,255,0.18)",
            "#090D14" if act else "#E2E8F0",
            FONT_MONO, 18,
        )

    # Compact Bottom Dock (y=1988..2092)
    mvg.append("fill rgba(15,23,42,0.96) stroke rgba(255,255,255,0.20) stroke-width 1.5 roundrectangle 148,1988 932,2092 52,52")
    for idx, di in enumerate(["Back", "Fwd", "Home", "Tabs 3", "Reader", "Menu"]):
        dx = 172 + idx * 124
        mvg.append(f"fill {'rgba(56,189,248,0.16)' if idx==4 else 'rgba(255,255,255,0.05)'} stroke none roundrectangle {dx},2004 {dx+112},2076 26,26")
        draw_centered_text(mvg, dx + 56, 2040, di, "#38BDF8" if idx == 4 else "#E2E8F0", FONT_DISPLAY, 19)

    render_mvg_canvas(
        out, 1080, 2280,
        "#060B14", "#0C1829", "rgba(56,189,248,0.22)", "rgba(16,185,129,0.20)",
        mvg,
    )


def card_06_privacy_downloads_profiles():
    out = OUT_SHOTS / "06-privacy-downloads-profiles.png"
    mvg = []
    add_header_and_phone_frame(
        mvg,
        eyebrow="06 · SAFETY, DOWNLOADS & PROFILES",
        title="Threat Shield & Family Profiles",
        subtitle="Safe HTTPS APK downloads, phishing blocks, DoH & 4 tailored user modes",
        accent="#10B981",
        phone_bg="#0A0E16",
        phone_border="rgba(16,185,129,0.48)",
    )

    # 1. Safe APK Download Verification Showcase (y=404..856)
    mvg.append("fill rgba(16,24,38,0.94) stroke rgba(16,185,129,0.45) stroke-width 1.8 roundrectangle 136,404 944,864 28,28")
    draw_vcenter_text(mvg, 168, 444, "Smart Safe-Download & Threat Shield", "#F8FAFC", FONT_DISPLAY, 27)
    # Safe row
    mvg.append("fill rgba(16,185,129,0.14) stroke #10B981 stroke-width 1.5 roundrectangle 168,484 912,626 20,20")
    draw_vcenter_text(mvg, 194, 518, "Trusted HTTPS App Sources Pass Cleanly", "#6EE7B7", FONT_DISPLAY, 22)
    draw_vcenter_text(mvg, 194, 558, "github.com · f-droid.org · apkmirror.com · gitlab.com", "#D1FAE5", FONT_MONO, 18)
    draw_vcenter_text(mvg, 194, 594, "Strict exact/suffix host match — downloads start without false alarms", "#A7F3D0", FONT_BODY, 18)
    # Threat Warning row
    mvg.append("fill rgba(239,68,68,0.14) stroke #EF4444 stroke-width 1.5 roundrectangle 168,646 912,840 20,20")
    draw_vcenter_text(mvg, 194, 680, "Unknown HTTP / Phishing / Punycode Blocked", "#FCA5A5", FONT_DISPLAY, 22)
    draw_vcenter_text(mvg, 194, 718, "Catches raw IPs, user@evil spoofs, xn-- homographs & HTTP droppers", "#FECACA", FONT_BODY, 19)
    draw_chip(mvg, 194, 756, 260, 56, "Close Unsafe Site", "#EF4444", "#EF4444", "#FFFFFF", FONT_DISPLAY, 19)
    draw_chip(mvg, 472, 756, 368, 56, "Proceed Anyway (20s Window)", "rgba(255,255,255,0.08)", "#FCA5A5", "#FEE2E2", FONT_DISPLAY, 19)

    # 2. 4 User Profile Modes Grid (y=890..1516)
    mvg.append("fill rgba(16,24,38,0.94) stroke rgba(56,189,248,0.38) stroke-width 1.5 roundrectangle 136,890 944,1516 28,28")
    draw_vcenter_text(mvg, 168, 932, "4 Family Profile Modes", "#F8FAFC", FONT_DISPLAY, 27)
    profiles = [
        ("Default", "UNRESTRICTED", "Unrestricted browsing", "18+ Filter OFF", "#38BDF8"),
        ("Minor (Kids)", "LOCKED ON", "18+ Protection + SafeSearch", "Strictly Enforced", "#10B981"),
        ("Adult", "TOGGLEABLE", "Full access", "Optional 18+ Shield", "#818CF8"),
        ("Old / Senior", "125% SCALE", "125% UI & Font Scale", "High-Contrast Dock", "#F59E0B"),
    ]
    for pi, (ptitle, pbadge, p1, p2, pcol) in enumerate(profiles):
        pr, pc = divmod(pi, 2)
        px = 168 + pc * 378
        py = 974 + pr * 256
        mvg.append(f"fill rgba(255,255,255,0.05) stroke {pcol} stroke-width 2 roundrectangle {px},{py} {px+360},{py+236} 22,22")
        mvg.append(f"fill {pcol} stroke none circle {px+42},{py+48} {px+60},{py+48}")
        draw_chip(mvg, px + 178, py + 28, 160, 40, pbadge, "rgba(255,255,255,0.07)", pcol, pcol, FONT_MONO, 15)
        draw_vcenter_text(mvg, px + 24, py + 112, ptitle, "#F8FAFC", FONT_DISPLAY, 26)
        draw_vcenter_text(mvg, px + 24, py + 156, p1, "#CBD5E1", FONT_BODY, 20)
        draw_vcenter_text(mvg, px + 24, py + 190, p2, "#94A3B8", FONT_BODY, 19)

    # 3. Core Protection Stack (y=1544..2108 — NO Onion mention!)
    mvg.append("fill rgba(16,24,38,0.94) stroke rgba(255,255,255,0.18) stroke-width 1.5 roundrectangle 136,1544 944,2108 28,28")
    draw_vcenter_text(mvg, 168, 1584, "Zero-Telemetry Privacy & Encryption Stack", "#F8FAFC", FONT_DISPLAY, 27)
    rows = [
        ("Ad & Tracker Blocker", "Reverse-domain trie blocks ads, analytics & YouTube ads", "#10B981"),
        ("DNS-over-HTTPS (DoH)", "Cloudflare 1.1.1.1 · Quad9 · AdGuard DNS · Custom", "#38BDF8"),
        ("Website Lock & GPC", "Blocks popup/redirect hijacks; sends Sec-GPC: 1", "#818CF8"),
        ("AES-256-GCM Vault & Backups", "Hardware AndroidKeyStore + PBKDF2-HMAC-SHA256", "#F59E0B"),
        ("Zero Analytics & Backups OFF", "android:allowBackup=false · no cloud tracking SDKs", "#34D399"),
    ]
    for ri, (rtitle, rsub, rcol) in enumerate(rows):
        ry = 1624 + ri * 92
        mvg.append(f"fill rgba(255,255,255,0.04) stroke rgba(255,255,255,0.12) stroke-width 1 roundrectangle 168,{ry} 912,{ry+78} 18,18")
        mvg.append(f"fill {rcol} stroke none roundrectangle 184,{ry+16} 194,{ry+62} 5,5")
        draw_vcenter_text(mvg, 214, ry + 28, rtitle, "#F8FAFC", FONT_DISPLAY, 21)
        draw_vcenter_text(mvg, 214, ry + 56, rsub, "#94A3B8", FONT_BODY, 18)

    render_mvg_canvas(
        out, 1080, 2280,
        "#050C0A", "#0D1821", "rgba(16,185,129,0.22)", "rgba(56,189,248,0.18)",
        mvg,
    )


def card_07_tabs_devtools_offline_games():
    out = OUT_SHOTS / "07-tabs-devtools-offline-games.png"
    mvg = []
    add_header_and_phone_frame(
        mvg,
        eyebrow="07 · POWER TOOLS & OFFLINE ARCADE",
        title="Tabs, Downloads, DevTools & Games",
        subtitle="Sleeping tabs, Split Screen, SHA-256 download vault & 5 built-in offline games",
        accent="#F59E0B",
        phone_bg="#0C0F17",
        phone_border="rgba(245,158,11,0.48)",
    )
    # 1. Smart Tab Switcher + Sleeping Tabs (y=404..894)
    mvg.append("fill rgba(20,25,36,0.94) stroke rgba(56,189,248,0.40) stroke-width 1.5 roundrectangle 136,404 944,896 28,28")
    draw_vcenter_text(mvg, 168, 444, "Tab Switcher · Grid / Carousel / Split Screen", "#F8FAFC", FONT_DISPLAY, 27)
    tabs = [
        ("Kotlin Docs", "developer.android.com", "#38BDF8", "ACTIVE"),
        ("GitHub Releases", "github.com/hackoilll000", "#10B981", "PINNED"),
        ("Wikipedia · Space", "en.wikipedia.org", "#94A3B8", "SLEEPING"),
        ("MDN Web Audio", "developer.mozilla.org", "#818CF8", "SPLIT-VIEW"),
    ]
    for ti, (tt, tu, tc, tbadge) in enumerate(tabs):
        tr, tc_col = divmod(ti, 2)
        tx = 168 + tc_col * 378
        ty = 486 + tr * 190
        mvg.append(f"fill rgba(255,255,255,0.06) stroke {tc} stroke-width 1.8 roundrectangle {tx},{ty} {tx+360},{ty+168} 20,20")
        draw_chip(mvg, tx + 18, ty + 18, 138, 38, tbadge, "rgba(255,255,255,0.10)", tc, tc, FONT_MONO, 16)
        draw_vcenter_text(mvg, tx + 18, ty + 92, tt, "#F8FAFC", FONT_DISPLAY, 24)
        draw_vcenter_text(mvg, tx + 18, ty + 132, tu, "#94A3B8", FONT_MONO, 17)

    # 2. Resumable Downloads & DevTools (y=922..1492)
    mvg.append("fill rgba(20,25,36,0.94) stroke rgba(16,185,129,0.40) stroke-width 1.5 roundrectangle 136,922 944,1492 28,28")
    draw_vcenter_text(mvg, 168, 962, "Resumable Downloads, QR, Userscripts & DevTools", "#F8FAFC", FONT_DISPLAY, 26)
    dl_rows = [
        ("AyushKhoj-v2.5.1.apk", "25.0 MB · SHA-256 Verified · Private Vault", "#10B981", "DONE"),
        ("compose-cheatsheet.pdf", "3.4 MB · Internal PDF Viewer + SAF Export", "#38BDF8", "OPEN"),
        ("DevTools Inspector", "Console Logs · Network Waterfall · Element Zapper", "#818CF8", "INSPECT"),
        ("Bookmarks & QR", "Netscape HTML Import/Export + ZXing QR Studio", "#2DD4BF", "SYNC"),
    ]
    for di, (dt, ds, dc, db) in enumerate(dl_rows):
        dy = 1004 + di * 116
        mvg.append(f"fill rgba(255,255,255,0.05) stroke rgba(255,255,255,0.12) stroke-width 1 roundrectangle 168,{dy} 912,{dy+98} 18,18")
        draw_vcenter_text(mvg, 192, dy + 34, dt, "#F8FAFC", FONT_DISPLAY, 22)
        draw_vcenter_text(mvg, 192, dy + 68, ds, "#94A3B8", FONT_BODY, 18)
        draw_chip(mvg, 762, dy + 24, 130, 50, db, "rgba(255,255,255,0.08)", dc, dc, FONT_MONO, 17)

    # 3. 5 Built-in Offline Arcade Games (y=1518..2108)
    mvg.append("fill rgba(20,25,36,0.94) stroke rgba(245,158,11,0.48) stroke-width 1.8 roundrectangle 136,1518 944,2108 28,28")
    draw_vcenter_text(mvg, 168, 1558, "5 Built-In Offline Arcade Mini-Games", "#FDE68A", FONT_DISPLAY, 27)
    draw_vcenter_text(mvg, 168, 1594, "Zero internet required · Play anytime inside Offline Arcade Hub", "#94A3B8", FONT_BODY, 19)
    games = [
        ("Dino Runner", "Endless Jump", "#10B981", "DR"),
        ("Carrom Board", "Physics Striker", "#F59E0B", "CB"),
        ("Ludo Classic", "4-Player Board", "#38BDF8", "LC"),
        ("2048 Neon", "Sliding Puzzle", "#818CF8", "2K"),
        ("Tic-Tac-Toe", "Smart Minimax", "#E07A5F", "XO"),
    ]
    for gi, (gn, gs, gc, gbadge) in enumerate(games):
        gr, gcc = divmod(gi, 2)
        gx = 168 + gcc * 378
        gy = 1628 + gr * 150
        w = 738 if gi == 4 else 360
        mvg.append(f"fill rgba(255,255,255,0.05) stroke {gc} stroke-width 1.6 roundrectangle {gx},{gy} {gx+w},{gy+128} 20,20")
        mvg.append(f"fill {gc} stroke none circle {gx+48},{gy+64} {gx+76},{gy+64}")
        draw_centered_text(mvg, gx + 48, gy + 64, gbadge, "#090D14", FONT_DISPLAY, 19)
        draw_vcenter_text(mvg, gx + 96, gy + 48, gn, "#F8FAFC", FONT_DISPLAY, 24)
        draw_vcenter_text(mvg, gx + 96, gy + 86, gs, "#CBD5E1", FONT_BODY, 19)

    render_mvg_canvas(
        out, 1080, 2280,
        "#0C0906", "#161B26", "rgba(245,158,11,0.20)", "rgba(56,189,248,0.16)",
        mvg,
    )


def card_08_about_creator_youtube():
    out = OUT_SHOTS / "08-about-creator-youtube.png"
    mvg = []
    add_header_and_phone_frame(
        mvg,
        eyebrow="08 · CREATOR & @TRBFIREOPS",
        title="Built by Ayush Mondal",
        subtitle="Verified creator identity, transparent architecture & official YouTube channel",
        accent="#EF4444",
        phone_bg="#0A0D14",
        phone_border="rgba(239,68,68,0.48)",
    )
    # Creator Hero Card (y=404..1084)
    mvg.append("fill rgba(19,24,36,0.94) stroke rgba(255,255,255,0.22) stroke-width 1.8 roundrectangle 136,404 944,1084 32,32")
    mvg.append("fill none stroke #FFFFFF stroke-width 4 circle 540,544 648,544")
    draw_chip(mvg, 360, 672, 360, 44, "CREATOR & DEVELOPER", "rgba(255,255,255,0.06)", "rgba(255,255,255,0.20)", "#38BDF8", FONT_MONO, 18)
    draw_centered_text(mvg, 540, 756, "Ayush Mondal", "#F8FAFC", FONT_DISPLAY, 44)
    draw_centered_text(mvg, 540, 812, "Student of Class 9th", "#CBD5E1", FONT_BODY, 25)
    draw_centered_text(mvg, 540, 864, "Conceived & engineered to deliver a fast, zero-telemetry,", "#94A3B8", FONT_BODY, 20)
    draw_centered_text(mvg, 540, 896, "deeply customizable Android browser without tracking bloat.", "#94A3B8", FONT_BODY, 20)
    mvg.append("fill rgba(255,255,255,0.12) stroke none rectangle 180,946 900,947")
    draw_chip(mvg, 194, 976, 336, 54, "com.ayushkhoj.browser", "rgba(56,189,248,0.14)", "#38BDF8", "#BAE6FD", FONT_MONO, 18)
    draw_chip(mvg, 550, 976, 336, 54, "v2.5.1 · AES-256 Verified", "rgba(16,185,129,0.16)", "#10B981", "#6EE7B7", FONT_MONO, 18)

    # Red YouTube Subscribe Card (y=1110..1490)
    mvg.append("fill rgba(19,24,36,0.94) stroke rgba(204,0,0,0.68) stroke-width 2 roundrectangle 136,1110 944,1490 28,28")
    mvg.append("fill #CC0000 stroke none roundrectangle 172,1144 242,1214 18,18")
    mvg.append("fill #FFFFFF stroke none polygon 198,1162 198,1196 226,1179")
    draw_vcenter_text(mvg, 264, 1164, "Official YouTube Channel", "#F8FAFC", FONT_DISPLAY, 28)
    draw_vcenter_text(mvg, 264, 1200, "@trbfireops · Updates, UI demos & tutorials", "#CBD5E1", FONT_BODY, 20)

    # Big Red Subscribe Pill Button + Crisp Play Vector
    mvg.append("fill #CC0000 stroke #EF4444 stroke-width 2 roundrectangle 172,1254 908,1362 54,54")
    mvg.append("fill #FFFFFF stroke none polygon 258,1294 258,1322 284,1308")
    draw_centered_text(mvg, 566, 1308, "Subscribe on YouTube (@trbfireops)", "#FFFFFF", FONT_DISPLAY, 28)
    draw_centered_text(mvg, 540, 1416, "Opens YouTube with official subscribe confirmation prompt", "#94A3B8", FONT_BODY, 19)

    # Engineering Highlights + Privacy Promise (y=1518..2108)
    mvg.append("fill rgba(19,24,36,0.94) stroke rgba(255,255,255,0.18) stroke-width 1.5 roundrectangle 136,1518 944,2108 28,28")
    draw_vcenter_text(mvg, 168, 1558, "Zero-Telemetry Architecture Guarantee", "#F8FAFC", FONT_DISPLAY, 27)
    notes = [
        ("Independent Kotlin + Jetpack Compose", "Built from scratch with Room, DataStore & AndroidX WebKit."),
        ("Zero Personal Telemetry", "No analytics SDKs, ad trackers, or external data harvesting."),
        ("Safe OTA & Checksum Transparency", "GitHub Releases updater with SHA-256 verification."),
        ("Copyright", "© 2026 Ayush Mondal. All Rights Reserved."),
    ]
    for ni, (nt, ns) in enumerate(notes):
        ny = 1604 + ni * 116
        mvg.append(f"fill rgba(255,255,255,0.04) stroke rgba(255,255,255,0.12) stroke-width 1 roundrectangle 168,{ny} 912,{ny+98} 18,18")
        draw_vcenter_text(mvg, 194, ny + 34, nt, "#38BDF8", FONT_DISPLAY, 22)
        draw_vcenter_text(mvg, 194, ny + 72, ns, "#CBD5E1", FONT_BODY, 19)

    render_mvg_canvas(
        out, 1080, 2280,
        "#0C0609", "#170D14", "rgba(204,0,0,0.22)", "rgba(56,189,248,0.14)",
        mvg,
        composites=[(CREATOR_PHOTO, 436, 440, 208, 208, True)],
    )


def build_showcase_overview():
    """Creates a clean 1600x900 horizontal showcase collage of 4 key screens for README hero."""
    out = OUT_PROMO / "ui-showcase-overview.png"
    cards = [
        OUT_SHOTS / "01-home-liquid-glass.png",
        OUT_SHOTS / "02-all-20-color-themes.png",
        OUT_SHOTS / "04-buttons-fonts-studio.png",
        OUT_SHOTS / "05-browsing-liquid-top-media-pill.png",
    ]
    with tempfile.TemporaryDirectory() as td:
        td_p = Path(td)
        bg = td_p / "bg.png"
        make_gradient_bg(bg, 1600, 900, "#050912", "#0D1524", "rgba(56,189,248,0.22)", "rgba(16,185,129,0.20)")
        cmd = [str(bg)]
        xs = [48, 430, 812, 1194]
        for idx, (cpath, xpos) in enumerate(zip(cards, xs)):
            thumb = td_p / f"t_{idx}.png"
            mask = td_p / f"m_{idx}.png"
            make_rounded_mask(mask, 358, 756, 28)
            run_magick([
                str(cpath), "-resize", "358x756!",
                str(mask), "-alpha", "off", "-compose", "CopyOpacity", "-composite",
                str(thumb)
            ])
            cmd.extend([str(thumb), "-geometry", f"+{xpos}+114", "-compose", "Over", "-composite"])
        cmd.extend([
            "-stroke", "none",
            "-font", FONT_DISPLAY, "-pointsize", "34", "-fill", "#F8FAFC", "-gravity", "North",
            "-annotate", "+0+26", "Ayush Khoj Browser v2.5.1 — Complete UI & Feature Showcase",
            "-font", FONT_MONO, "-pointsize", "18", "-fill", "#38BDF8",
            "-annotate", "+0+74", "20 Palettes  ·  8 Home Layouts  ·  10 Surface Styles  ·  Custom Buttons  ·  12 Local Fonts  ·  Safe Downloads  ·  4 Profiles",
            str(out)
        ])
        run_magick(cmd)


def build_diagrams():
    """Generate clean architecture and download/security flow diagrams under assets/diagrams/."""
    OUT_DIAGRAMS.mkdir(parents=True, exist_ok=True)
    # 1. Architecture Overview (1400x840)
    arch_out = OUT_DIAGRAMS / "architecture-overview.png"
    mvg = ["gravity NorthWest"]
    draw_centered_text(mvg, 700, 44, "Ayush Khoj Browser (AetherBrowse) — MVVM + Repository Architecture", "#F8FAFC", FONT_DISPLAY, 34)
    draw_centered_text(mvg, 700, 86, "Kotlin 2.4.21  ·  Jetpack Compose M3  ·  AndroidX WebKit 1.12.1  ·  Room 2.7.0  ·  DataStore 1.1.7", "#38BDF8", FONT_MONO, 19)

    layers = [
        (60, 128, 1280, 152, "#0F172A", "#38BDF8", "UI & Customization Layer (Jetpack Compose Material 3)", [
            ("BrowserScreen & Liquid Glass", "Top Bar + Media Pill"),
            ("HomeSearchScreen", "8 Layouts & Speed Dial"),
            ("Customization Studio", "20 Palettes · 12 Fonts · Buttons"),
            ("Settings & Arcade", "Creator Screen · 5 Offline Games"),
        ]),
        (60, 300, 1280, 152, "#0F1C2E", "#818CF8", "ViewModel & Engine Layer (UDF StateFlow + Coroutines)", [
            ("BrowserViewModel", "Unified UDF StateFlow"),
            ("WebViewEngine", "Cycle-Safe Context Wrapper"),
            ("OmniboxIntelligence", "!bangs · Suggestions · Math"),
            ("FullscreenController", "Lazy WebGL Probe + Reader"),
        ]),
        (60, 472, 1280, 152, "#0A1B1A", "#10B981", "Privacy, Safety & Download Engines (On-Device)", [
            ("AdBlockerEngine", "<1ms Reverse-Domain Trie"),
            ("ThreatShieldEngine", "Safe HTTPS APK Allowlist"),
            ("WebsiteLockController", "Origin Lock & Adult 18+ Guard"),
            ("DownloadEngine", "Resumable OkHttp + SAF Export"),
        ]),
        (60, 644, 1280, 152, "#141824", "#F59E0B", "Local Persistence & Security Layer (Zero Telemetry · allowBackup=false)", [
            ("Room SQLite Vault", "Tabs, History, Bookmarks, Scripts"),
            ("DataStore Preferences", "Theme, Layout & Profile State"),
            ("AndroidKeyStore AES-256", "Hardware GCM Encrypted Vault"),
            ("RuntimeIntegrityGuard", "CRC/Asset Integrity Checks"),
        ]),
    ]
    for lx, ly, lw, lh, lbg, lbd, ltitle, boxes in layers:
        mvg.append(f"fill {lbg} stroke {lbd} stroke-width 2 roundrectangle {lx},{ly} {lx+lw},{ly+lh} 20,20")
        draw_vcenter_text(mvg, lx + 24, ly + 28, ltitle, lbd, FONT_DISPLAY, 21)
        bw = (lw - 48 - (len(boxes) - 1) * 16) // len(boxes)
        by = ly + 54
        bh = lh - 70
        for bi, (line1, line2) in enumerate(boxes):
            bx = lx + 24 + bi * (bw + 16)
            mvg.append(f"fill rgba(255,255,255,0.06) stroke rgba(255,255,255,0.18) stroke-width 1.2 roundrectangle {bx},{by} {bx+bw},{by+bh} 14,14")
            draw_centered_text(mvg, bx + bw // 2, by + 28, line1, "#F8FAFC", FONT_DISPLAY, 18)
            draw_centered_text(mvg, bx + bw // 2, by + 56, line2, "#94A3B8", FONT_BODY, 16)
    render_mvg_canvas(arch_out, 1400, 840, "#050912", "#0D1524", "rgba(56,189,248,0.20)", "rgba(16,185,129,0.18)", mvg)

    # 2. Safe Download & Threat Shield Decision Flow (1400x700)
    flow_out = OUT_DIAGRAMS / "safe-download-threat-flow.png"
    mvg2 = ["gravity NorthWest"]
    draw_centered_text(mvg2, 700, 44, "Safe APK Download & Pre-Load Threat Shield Pipeline (v2.5.1)", "#F8FAFC", FONT_DISPLAY, 33)
    draw_centered_text(mvg2, 700, 86, "On-Device O(host labels) Verification — Prevents False Warnings on GitHub / F-Droid / APKMirror", "#10B981", FONT_MONO, 18)

    nodes = [
        (50, 160, 290, 150, "#0F172A", "#38BDF8", "1. Request Intercepted", ["shouldInterceptRequest /", "DownloadListener URL"]),
        (390, 160, 315, 150, "#101E2B", "#818CF8", "2. Bypass / Spoof Check", ["20s Proceed Anyway OR", "Userinfo / Punycode / Raw IP"]),
        (755, 160, 325, 150, "#0A1F1B", "#10B981", "3. Trusted HTTPS Source?", ["Exact / suffix host match:", "github.com, f-droid.org..."]),
        (1130, 160, 220, 150, "#0F2922", "#34D399", "Download Starts", ["Clean stream to", "Private Vault"]),
        (385, 420, 345, 175, "#2A1215", "#EF4444", "Harmful / Unknown Source", ["HTTP executable, phishing host,", "spoofed subdomain, unknown APK"]),
        (810, 420, 540, 175, "#1B1626", "#F59E0B", "HarmfulSiteWarningDialog", ["Close Site Safely   OR   Proceed Anyway", "-> allowTemporarily(20s) + direct download"]),
    ]
    for nx, ny, nw, nh, nbg, nbd, ntitle, nlines in nodes:
        mvg2.append(f"fill {nbg} stroke {nbd} stroke-width 2 roundrectangle {nx},{ny} {nx+nw},{ny+nh} 20,20")
        draw_vcenter_text(mvg2, nx + 20, ny + 36, ntitle, nbd, FONT_DISPLAY, 21)
        for li, line in enumerate(nlines):
            draw_vcenter_text(mvg2, nx + 20, ny + 80 + li * 30, line, "#E2E8F0", FONT_BODY, 18)

    arrows = [
        (340, 235, 390, 235),
        (705, 235, 755, 235),
        (1080, 235, 1130, 235),
        (548, 310, 548, 420),
        (730, 507, 810, 507),
    ]
    for x1, y1, x2, y2 in arrows:
        mvg2.append(f"stroke #94A3B8 stroke-width 3 line {x1},{y1} {x2},{y2}")
        mvg2.append(f"fill #94A3B8 stroke none circle {x2},{y2} {x2+5},{y2}")

    render_mvg_canvas(flow_out, 1400, 700, "#050A0E", "#0C1821", "rgba(16,185,129,0.20)", "rgba(239,68,68,0.14)", mvg2)


def main():
    OUT_SHOTS.mkdir(parents=True, exist_ok=True)
    FASTLANE_SHOTS.mkdir(parents=True, exist_ok=True)
    OUT_PROMO.mkdir(parents=True, exist_ok=True)
    OUT_DIAGRAMS.mkdir(parents=True, exist_ok=True)

    card_01_home_liquid_glass()
    card_02_all_20_color_themes()
    card_03_ui_styles_bento_glass()
    card_04_buttons_fonts_studio()
    card_05_browsing_liquid_top_media_pill()
    card_06_privacy_downloads_profiles()
    card_07_tabs_devtools_offline_games()
    card_08_about_creator_youtube()
    build_showcase_overview()
    build_diagrams()

    for existing in FASTLANE_SHOTS.glob("*.png"):
        existing.unlink()
    for png in sorted(OUT_SHOTS.glob("*.png")):
        shutil.copy2(png, FASTLANE_SHOTS / png.name)
    print("Generated 8 UI showcase screenshots, promo collage, and 2 diagrams cleanly.")


if __name__ == "__main__":
    main()
