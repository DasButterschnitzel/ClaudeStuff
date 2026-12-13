#!/usr/bin/env python3
"""Hodi brand colour tokens + WCAG 2.x contrast checker.

Computes HEX/RGB/HSL for every token and the WCAG 2.2 contrast ratio
(relative-luminance formula, SC 1.4.3 / 1.4.6 / 1.4.11) for every
text/background and UI/background pair used by the "Doorway" system,
in light and dark mode. Prints Markdown tables that are pasted into
docs/brand/brand-guidelines.md (section "Colour system").

Usage:  python3 docs/brand/tools/contrast_check.py  [--json]
No dependencies beyond the Python 3 standard library.
"""
import colorsys
import json
import sys

# ---------------------------------------------------------------- tokens
LIGHT = {
    "Paper":        ("#FBF6EE", "Page background"),
    "Sand":         ("#F1E7D8", "Muted surface, chips, skeletons"),
    "White":        ("#FFFFFF", "Raised cards/inputs on Paper"),
    "Border":       ("#E6DACA", "Decorative dividers, card outlines"),
    "Stone":        ("#8C7D6D", "Control borders (inputs, checkboxes) - meets 3:1"),
    "Ink":          ("#15110E", "Primary text"),
    "Ink-600":      ("#655A50", "Secondary/muted text"),
    "Indigo":       ("#2D2A86", "Brand colour, links, focus ring, logo tile"),
    "Ember":        ("#E8552E", "Accent - large text & decoration only"),
    "Ember-600":    ("#C2401C", "Primary buttons (white text), ember text"),
    "Ember-400":    ("#F0643A", "Logo arch on Indigo; dark-mode primary"),
    "Saffron":      ("#F5B700", "Highlight, badges (with Ink text), logo dot"),
    "Palm":         ("#1D7A5A", "Success"),
    "Clay":         ("#B5532F", "Secondary warm accent (illustration, tags)"),
    "Error":        ("#B42318", "Errors, destructive actions"),
}
DARK = {
    "Night":        ("#0F0D14", "Dark page background"),
    "Night-card":   ("#1A1722", "Dark cards / surfaces"),
    "Night-raised": ("#242030", "Dark elevated surfaces, sheets, menus"),
    "Night-stone":  ("#756D82", "Dark control borders - meets 3:1"),
    "Cream":        ("#F6EFE6", "Dark primary text"),
    "Cream-muted":  ("#B9AFA3", "Dark secondary text"),
    "Ember-400":    ("#F0643A", "Dark primary (buttons with Ink text, links)"),
    "Indigo-tint":  ("#8E8BF0", "Dark brand tint, links, focus ring"),
    "Saffron":      ("#F5B700", "Dark highlight"),
    "Palm-dark":    ("#45B98A", "Dark success"),
    "Error-dark":   ("#F97066", "Dark errors"),
    "Ink":          ("#15110E", "Text on Ember-400 / Saffron"),
    "Indigo":       ("#2D2A86", "Brand indigo (logo tile only in dark)"),
    "White":        ("#FFFFFF", "Reference only (do not use as dark text)"),
}

# (foreground, background, kind, intended use)
#   kind: "text"  -> judged against 4.5 (normal) / 3.0 (large)
#         "ui"    -> non-text contrast, judged against 3.0 (SC 1.4.11)
LIGHT_PAIRS = [
    ("Ink", "Paper", "text", "Body text"),
    ("Ink", "Sand", "text", "Text on muted surface"),
    ("Ink", "White", "text", "Text on raised card"),
    ("Ink-600", "Paper", "text", "Secondary text"),
    ("Ink-600", "Sand", "text", "Secondary text on muted surface"),
    ("Ink-600", "White", "text", "Secondary text on card"),
    ("Indigo", "Paper", "text", "Links, brand headings"),
    ("Indigo", "Sand", "text", "Links on muted surface"),
    ("White", "Indigo", "text", "Text on Indigo panels"),
    ("Paper", "Indigo", "text", "Paper text on Indigo"),
    ("Saffron", "Indigo", "text", "Saffron highlight on Indigo"),
    ("Ember", "Paper", "text", "Ember headline word"),
    ("Ember", "White", "text", "Ember on white"),
    ("Ember", "Sand", "text", "Ember on Sand"),
    ("White", "Ember", "text", "White text on Ember fill"),
    ("Ember-600", "Paper", "text", "Ember text/links"),
    ("Ember-600", "White", "text", "Ember text on card"),
    ("White", "Ember-600", "text", "Primary button label"),
    ("Paper", "Ember-600", "text", "Primary button label (Paper)"),
    ("Ink", "Saffron", "text", "Badge: Ink on Saffron"),
    ("Saffron", "Paper", "text", "Saffron text on Paper"),
    ("Saffron", "Ink", "text", "Saffron on Ink"),
    ("Palm", "Paper", "text", "Success text"),
    ("White", "Palm", "text", "Success badge label"),
    ("Error", "Paper", "text", "Error text"),
    ("Error", "White", "text", "Error text in input"),
    ("White", "Error", "text", "Destructive button label"),
    ("Clay", "Paper", "text", "Clay tag text"),
    ("Stone", "Paper", "ui", "Input/checkbox border"),
    ("Stone", "White", "ui", "Input border on card"),
    ("Border", "Paper", "ui", "Decorative card outline"),
    ("Indigo", "Paper", "ui", "Focus ring"),
    ("Ember-600", "Paper", "ui", "Primary button shape vs page"),
    ("Ember-400", "Indigo", "ui", "Logo: arch on tile"),
    ("Ember", "Indigo", "ui", "Ember (#E8552E) on Indigo"),
    ("Saffron", "Indigo", "ui", "Logo: dot on tile"),
    ("Indigo", "Paper", "ui", "Logo tile vs Paper"),
]
DARK_PAIRS = [
    ("Cream", "Night", "text", "Body text"),
    ("Cream", "Night-card", "text", "Text on card"),
    ("Cream", "Night-raised", "text", "Text on sheet/menu"),
    ("Cream-muted", "Night", "text", "Secondary text"),
    ("Cream-muted", "Night-card", "text", "Secondary text on card"),
    ("Cream-muted", "Night-raised", "text", "Secondary text on sheet"),
    ("Ember-400", "Night", "text", "Links / ember accents"),
    ("Ember-400", "Night-card", "text", "Links on card"),
    ("Ink", "Ember-400", "text", "Primary button label (Ink)"),
    ("White", "Ember-400", "text", "White on Ember-400 (avoid)"),
    ("Indigo-tint", "Night", "text", "Brand tint text/links"),
    ("Indigo-tint", "Night-card", "text", "Brand tint on card"),
    ("Saffron", "Night", "text", "Highlight text"),
    ("Ink", "Saffron", "text", "Badge: Ink on Saffron"),
    ("Palm-dark", "Night", "text", "Success text"),
    ("Palm-dark", "Night-card", "text", "Success text on card"),
    ("Error-dark", "Night", "text", "Error text"),
    ("Error-dark", "Night-card", "text", "Error text on card"),
    ("Indigo", "Night", "text", "Brand Indigo as text (avoid)"),
    ("Night-stone", "Night-card", "ui", "Input border on card"),
    ("Night-stone", "Night-raised", "ui", "Input border on sheet"),
    ("Indigo-tint", "Night", "ui", "Focus ring"),
    ("Ember-400", "Night", "ui", "Primary button shape vs page"),
    ("Indigo", "Night", "ui", "Logo tile vs Night bg"),
]


# ---------------------------------------------------------------- maths
def hex_to_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def rel_luminance(h):
    def lin(c):
        c /= 255.0
        return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4
    r, g, b = (lin(c) for c in hex_to_rgb(h))
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def contrast(a, b):
    la, lb = rel_luminance(a), rel_luminance(b)
    hi, lo = max(la, lb), min(la, lb)
    return (hi + 0.05) / (lo + 0.05)


def hsl(h):
    r, g, b = (c / 255.0 for c in hex_to_rgb(h))
    hh, l, s = colorsys.rgb_to_hls(r, g, b)
    return round(hh * 360), round(s * 100), round(l * 100)


def floor2(x):
    # WCAG ratios must not be rounded up (4.499 is a fail) -> truncate.
    return int(x * 100) / 100.0


def verdict(ratio, kind):
    if kind == "ui":
        return "PASS 3:1" if ratio >= 3 else "FAIL 3:1 (decorative only)"
    if ratio >= 7:
        return "AAA all text"
    if ratio >= 4.5:
        return "AA all text"
    if ratio >= 3:
        return "AA large text only (>=24px or >=18.66px bold)"
    return "FAIL (decorative only)"


def palette_rows(tokens):
    rows = []
    for name, (hx, use) in tokens.items():
        r, g, b = hex_to_rgb(hx)
        h, s, l = hsl(hx)
        rows.append((name, hx, f"{r}, {g}, {b}", f"{h}°, {s}%, {l}%", use))
    return rows


def pair_rows(pairs, tokens):
    rows = []
    for fg, bg, kind, use in pairs:
        ratio = contrast(tokens[fg][0], tokens[bg][0])
        rows.append({
            "fg": fg, "fg_hex": tokens[fg][0], "bg": bg, "bg_hex": tokens[bg][0],
            "kind": kind, "use": use, "ratio": floor2(ratio),
            "aa_normal": ratio >= 4.5, "aa_large": ratio >= 3.0,
            "aaa_normal": ratio >= 7.0, "verdict": verdict(ratio, kind),
        })
    return rows


def md_palette(title, tokens):
    out = [f"#### {title}", "", "| Token | HEX | RGB | HSL | Use |", "|---|---|---|---|---|"]
    for name, hx, rgb, hsl_s, use in palette_rows(tokens):
        out.append(f"| {name} | `{hx}` | {rgb} | {hsl_s} | {use} |")
    return "\n".join(out)


def md_pairs(title, pairs, tokens):
    out = [f"#### {title}", "",
           "| Foreground | Background | Ratio | AA normal (4.5) | AA large / UI (3.0) | AAA (7.0) | Verdict | Intended use |",
           "|---|---|---|---|---|---|---|---|"]
    yn = lambda v: "yes" if v else "**no**"
    for r in pair_rows(pairs, tokens):
        aa_n = "n/a (UI)" if r["kind"] == "ui" else yn(r["aa_normal"])
        aaa = "n/a (UI)" if r["kind"] == "ui" else yn(r["aaa_normal"])
        out.append(f"| {r['fg']} `{r['fg_hex']}` | {r['bg']} `{r['bg_hex']}` | **{r['ratio']:.2f}:1** | "
                   f"{aa_n} | {yn(r['aa_large'])} | {aaa} | {r['verdict']} | {r['use']} |")
    return "\n".join(out)


def main():
    if "--json" in sys.argv:
        print(json.dumps({"light": pair_rows(LIGHT_PAIRS, LIGHT),
                          "dark": pair_rows(DARK_PAIRS, DARK)}, indent=2))
        return
    print(md_palette("Light-mode tokens", LIGHT))
    print()
    print(md_palette("Dark-mode tokens", DARK))
    print()
    print(md_pairs("Light mode: contrast pairs", LIGHT_PAIRS, LIGHT))
    print()
    print(md_pairs("Dark mode: contrast pairs", DARK_PAIRS, DARK))


if __name__ == "__main__":
    main()
