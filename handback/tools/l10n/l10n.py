#!/usr/bin/env python3
"""Handback localization tool.

  l10n.py check [--only play,codes] [--json out.json]   validate app strings and store copy for every Play locale
  l10n.py sync                                          write shared/regional files and the in-app language list

Checks are mechanical (structure, placeholders, plural categories, lengths, escaping, completeness). They say
nothing about translation quality; linguistic review is tracked separately and has not happened.
"""
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"
REG = json.loads((ROOT / "tools/l10n/registry.json").read_text(encoding="utf-8"))
STORE_FILES = ["title.txt", "short.txt", "full.txt", "release-notes.txt", "alt-text.json", "captions.srt",
               "video-title.txt", "video-description.txt", "keywords-research.md", "feature-tagline.txt",
               "experiment/short-alt.txt", "experiment/README.md"]
LIMITS = {"title.txt": 30, "short.txt": 80, "full.txt": 4000, "release-notes.txt": 500, "video-title.txt": 100,
          "feature-tagline.txt": 32, "experiment/short-alt.txt": 80}
PH = re.compile(r"%(?:(\d+)\$)?([-#+ 0,(]*\d*(?:\.\d+)?)([sdfxXc%])")
BAD_WORDS = re.compile(r"(?i:lorem ipsum)|\bTODO\b|\bFIXME\b|\bTBD\b|\[\[|\]\]")
EN_OVERRIDES = {"settings_licenses": "Open-source licences", "licenses_title": "Open-source licences"}


def placeholders(s):
    out = []
    for m in PH.finditer(s):
        if m.group(3) == "%":
            continue
        out.append((m.group(1) or "", m.group(3)))
    return sorted(out)


def load_strings(path):
    """Returns {name: text} and {plural name: {quantity: text}}; raises on malformed XML."""
    tree = ET.parse(path)
    strings, plurals, untranslatable = {}, {}, set()
    for el in tree.getroot():
        name = el.get("name")
        if el.tag == "string":
            if el.get("translatable") == "false":
                untranslatable.add(name)
                continue
            strings[name] = "".join(el.itertext())
        elif el.tag == "plurals":
            plurals[name] = {it.get("quantity"): "".join(it.itertext()) for it in el.findall("item")}
    return strings, plurals, untranslatable


def raw_text(path):
    return path.read_text(encoding="utf-8")


def check_escaping(path, problems):
    """aapt2 rejects unescaped apostrophes and bare @ or ? at the start; flag them before the build does."""
    for i, line in enumerate(raw_text(path).splitlines(), 1):
        m = re.search(r"<(string|item)[^>]*>(.*?)</\1>", line)
        if not m:
            continue
        body = m.group(2)
        if re.search(r"(?<!\\)'", body) and not (body.startswith('"') and body.endswith('"')):
            problems.append(f"{path.relative_to(ROOT)}:{i}: unescaped apostrophe (use \\' or a typographic ’)")
        if body[:1] in ("@", "?"):
            problems.append(f"{path.relative_to(ROOT)}:{i}: value starts with {body[:1]} (escape it)")


def check_app(loc, src, errors, warnings, stats):
    res = loc["res"]
    if res == "values":
        return
    path = RES / res / "strings.xml"
    if not path.exists():
        errors.append(f"{loc['play']}: missing {path.relative_to(ROOT)}")
        return
    try:
        strings, plurals, _ = load_strings(path)
    except ET.ParseError as e:
        errors.append(f"{loc['play']}: malformed XML in {path.relative_to(ROOT)}: {e}")
        return
    check_escaping(path, errors)
    s_src, p_src, _ = src
    override_only = loc["play"].startswith("en-")
    missing = [] if override_only else [k for k in s_src if k not in strings] + [k for k in p_src if k not in plurals]
    extra = [k for k in strings if k not in s_src] + [k for k in plurals if k not in p_src]
    for k in missing:
        errors.append(f"{loc['play']}: missing string {k}")
    for k in extra:
        errors.append(f"{loc['play']}: unknown string {k}")
    same = 0
    for k, v in strings.items():
        if k not in s_src:
            continue
        if placeholders(v) != placeholders(s_src[k]):
            errors.append(f"{loc['play']}: placeholder mismatch in {k}: {placeholders(v)} vs {placeholders(s_src[k])}")
        if not v.strip():
            errors.append(f"{loc['play']}: empty {k}")
        if BAD_WORDS.search(v):
            errors.append(f"{loc['play']}: placeholder text in {k}")
        if v == s_src[k] and len(v) > 12 and not override_only:
            same += 1
        if "\\n" in s_src[k] and "\\n" not in v:
            warnings.append(f"{loc['play']}: {k} lost its paragraph breaks")
    if same > 5:
        warnings.append(f"{loc['play']}: {same} strings identical to English (possibly untranslated)")
    need = set(loc["plurals"])
    for k, items in plurals.items():
        have = set(items)
        if not need <= have:
            errors.append(f"{loc['play']}: plural {k} lacks {sorted(need - have)}")
        if have - need - {"other"}:
            warnings.append(f"{loc['play']}: plural {k} has unused quantities {sorted(have - need)}")
        for q, v in items.items():
            ph = [p for p in placeholders(v)]
            # "one"/"zero"/"two" may legitimately spell the number out; "other" must keep %d.
            if q == "other" and not ph:
                errors.append(f"{loc['play']}: plural {k}/{q} drops the number")
            if ph and set(t for _, t in ph) != {"d"}:
                errors.append(f"{loc['play']}: plural {k}/{q} has wrong placeholder {ph}")
    stats[loc["play"]] = {"strings": len(strings), "plurals": len(plurals),
                          "complete": not override_only and not missing, "identical_to_en": same}


def check_store(loc, src_store, errors, warnings):
    d = ROOT / loc["store"]
    for f in STORE_FILES:
        p = d / f
        if not p.exists():
            errors.append(f"{loc['play']}: missing store file {f}")
            continue
        text = p.read_text(encoding="utf-8")
        body = text.rstrip("\n")
        if f in LIMITS and len(body) > LIMITS[f]:
            errors.append(f"{loc['play']}: {f} is {len(body)} characters (limit {LIMITS[f]})")
        if not body.strip():
            errors.append(f"{loc['play']}: {f} is empty")
        if BAD_WORDS.search(body):
            errors.append(f"{loc['play']}: placeholder text in {f}")
        if f == "alt-text.json":
            try:
                a = json.loads(text)
                ref = json.loads((src_store / f).read_text(encoding="utf-8"))
                if set(a.get("phone", {})) != set(ref["phone"]) or set(a.get("tablet", {})) != set(ref["tablet"]) or "feature" not in a or "icon" not in a:
                    errors.append(f"{loc['play']}: alt-text.json keys differ from en-US")
            except json.JSONDecodeError as e:
                errors.append(f"{loc['play']}: alt-text.json invalid: {e}")
        if f == "captions.srt":
            times = re.findall(r"\d\d:\d\d:\d\d,\d\d\d --> \d\d:\d\d:\d\d,\d\d\d", text)
            ref = re.findall(r"\d\d:\d\d:\d\d,\d\d\d --> \d\d:\d\d:\d\d,\d\d\d", (src_store / f).read_text(encoding="utf-8"))
            if times != ref:
                errors.append(f"{loc['play']}: captions.srt timings differ from en-US")
        if f in ("title.txt", "short.txt", "feature-tagline.txt", "video-title.txt") and "\n" in body:
            errors.append(f"{loc['play']}: {f} must be one line")
    # Superlatives and claims Play policy or our own rules forbid, in English and a few common forms.
    full = (d / "full.txt").read_text(encoding="utf-8") if (d / "full.txt").exists() else ""
    if re.search(r"\b(best|#1|top[- ]rated|number one)\b", full, re.I):
        errors.append(f"{loc['play']}: full.txt contains a ranking or superlative claim")


def check(only=None, json_out=None):
    errors, warnings, stats = [], [], {}
    src = load_strings(RES / "values/strings.xml")
    check_escaping(RES / "values/strings.xml", errors)
    src_store = ROOT / "store/en-US"
    seen_res = {}
    for loc in REG["locales"]:
        if only and loc["play"] not in only:
            continue
        check_app(loc, src, errors, warnings, stats)
        check_store(loc, src_store, errors, warnings)
        seen_res.setdefault(loc["res"], []).append(loc["play"])
    # Every values-* directory with strings must be in the registry (pseudolocales are generated, not stored).
    known = {l["res"] for l in REG["locales"]}
    for p in sorted(RES.glob("values-*/strings.xml")):
        if p.parent.name not in known:
            errors.append(f"unregistered resource directory {p.parent.name}")
    result = {"checked": len(stats) + (0 if only else 1), "errors": errors, "warnings": warnings, "app": stats,
              "note": "Mechanical checks only. No linguistic or native-speaker review has taken place."}
    if json_out:
        Path(json_out).parent.mkdir(parents=True, exist_ok=True)
        Path(json_out).write_text(json.dumps(result, ensure_ascii=False, indent=1), encoding="utf-8")
    for e in errors:
        print("ERROR", e)
    for w in warnings:
        print("warn ", w)
    print(f"{len(errors)} errors, {len(warnings)} warnings")
    return 1 if errors else 0


def sync():
    """Writes the derived files: English regional overrides, shared store copies and the in-app language list."""
    for loc in REG["locales"]:
        if loc["play"].startswith("en-") and loc["play"] != "en-US":
            d = RES / loc["res"]
            d.mkdir(parents=True, exist_ok=True)
            body = "".join(f'    <string name="{k}">{v}</string>\n' for k, v in EN_OVERRIDES.items())
            (d / "strings.xml").write_text('<?xml version="1.0" encoding="utf-8"?>\n<!-- Regional override of en-US: spelling only. -->\n'
                                           # Only the overridden strings live here; the rest falls back to values/ by design.
                                           f'<resources xmlns:tools="http://schemas.android.com/tools" tools:ignore="MissingTranslation">\n{body}</resources>\n',
                                           encoding="utf-8")
    shared = {"fa-AE": "fa", "fa-AF": "fa", "fa-IR": "fa", "ms-MY": "ms"}
    for code in [l["play"] for l in REG["locales"] if l["play"].startswith("en-") and l["play"] != "en-US"]:
        shared[code] = "en-US"
    for dst, srcc in shared.items():
        s, t = ROOT / "store" / srcc, ROOT / "store" / dst
        if not s.exists():
            continue
        for f in STORE_FILES:
            if (s / f).exists():
                (t / f).parent.mkdir(parents=True, exist_ok=True)
                text = (s / f).read_text(encoding="utf-8")
                if dst.startswith("en-") and dst != "en-US" and f.endswith(".txt"):
                    text = text.replace("licenses", "licences")
                (t / f).write_text(text, encoding="utf-8")
    tags = []
    for loc in REG["locales"]:
        tag = loc["bcp47"]
        if loc.get("res_shared_with") or tag in tags:
            continue
        tags.append(tag)
    kt = ROOT / "app/src/main/java/dev/tmp/handback/ui/AppLocales.kt"
    lines = "".join(f'        "{t}",\n' for t in tags)
    kt.write_text("package dev.tmp.handback.ui\n\n/**\n * App languages offered in the in-app picker, as BCP 47 tags. Generated from tools/l10n/registry.json by\n"
                  " * tools/l10n/l10n.py sync; do not edit by hand.\n */\nobject AppLocales {\n    val TAGS: List<String> = listOf(\n"
                  f"{lines}    )\n}}\n", encoding="utf-8")
    print(f"synced; {len(tags)} languages in the picker")


if __name__ == "__main__":
    args = sys.argv[1:]
    if not args or args[0] not in ("check", "sync"):
        print(__doc__)
        sys.exit(2)
    if args[0] == "sync":
        sync()
        sys.exit(0)
    only = None
    out = None
    if "--only" in args:
        only = set(args[args.index("--only") + 1].split(","))
    if "--json" in args:
        out = args[args.index("--json") + 1]
    sys.exit(check(only, out))
