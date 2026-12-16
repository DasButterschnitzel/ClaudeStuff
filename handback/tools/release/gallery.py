#!/usr/bin/env python3
"""Local review gallery -> release/gallery.html (open from disk; every path is relative, nothing is fetched).

Shows the release gates, the icon, and for each Play locale its title, short description, feature graphic,
phone and tablet screenshots (with their alt text) and the promo video when it exists locally.
Generated images and the promo are git-ignored, so the gallery is complete only after ./tools/run.sh has produced them.
"""
import html, json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "release" / "gallery.html"
reg = json.loads((ROOT / "tools/l10n/registry.json").read_text())["locales"]
gates = json.loads((ROOT / "release/gates.json").read_text()) if (ROOT / "release/gates.json").exists() else None
e = html.escape


def rel(p):
    return "../" + str(p.relative_to(ROOT))


def txt(p):
    return p.read_text(encoding="utf-8").strip() if p.exists() else ""


rows = []
if gates:
    for g in gates["gates"]:
        ev = g["evidence"] if isinstance(g["evidence"], str) else ", ".join(g["evidence"])
        rows.append(f'<tr class="{g["status"].lower()}"><td><b>{e(g["status"])}</b></td><td>{e(g["id"])}</td>'
                    f'<td>{e(g["note"])}{" <i>risk " + e(g["risk"]) + "</i>" if g.get("risk") else ""}</td><td><code>{e(ev)}</code></td></tr>')

sections, nav = [], []
for loc in reg:
    play = loc["play"]
    d = ROOT / "store" / play
    alt = json.loads(txt(d / "alt-text.json") or "{}")
    lang = loc.get("bcp47", play)
    imgs = []
    for kind, n in (("phone", 6), ("tablet", 4)):
        for i in range(1, n + 1):
            p = d / kind / f"{i:02d}.png"
            a = alt.get(kind, {}).get(f"{i:02d}", "")
            imgs.append(f'<figure class="{kind}">' + (f'<img loading="lazy" src="{rel(p)}" alt="{e(a)}">' if p.exists()
                        else '<div class="missing">not rendered</div>') + f'<figcaption lang="{e(lang)}" dir="{loc["dir"]}">{e(a)}</figcaption></figure>')
    feat = d / "feature.png"
    promo = d / "promo.mp4"
    sections.append(f'''
<section id="{e(play)}">
 <h2>{e(play)} <small>{e(loc["script"])} · {e(loc["dir"])} · {e(loc.get("translation", ""))}</small></h2>
 <div class="listing" lang="{e(lang)}" dir="{loc["dir"]}">
  <p class="title">{e(txt(d / "title.txt"))}</p><p class="short">{e(txt(d / "short.txt"))}</p>
 </div>
 <div class="media">
  {f'<img class="feature" loading="lazy" src="{rel(feat)}" alt="feature graphic">' if feat.exists() else '<div class="missing feature">feature graphic not rendered</div>'}
  {f'<video controls preload="none" src="{rel(promo)}"' + (f' poster="{rel(d / "phone" / "01.png")}"' if (d / "phone" / "01.png").exists() else "") + '></video>' if promo.exists() else '<div class="missing promo">promo not rendered here (needs local Artlist masters)</div>'}
 </div>
 <div class="shots">{"".join(imgs)}</div>
</section>''')
    nav.append(f'<a href="#{e(play)}">{e(play)}</a>')

counts = gates["counts"] if gates else {}
a11y = "".join(
    f'<figure><img src="{rel(p)}" alt="Accessibility capture contact sheet {e(p.stem[:-6])}" style="max-width:100%;height:auto"><figcaption>{e(p.stem[:-6])}</figcaption></figure>'
    for p in sorted((ROOT / "evidence/a11y").glob("*-sheet.jpg"))
) or '<p class="missing">no accessibility captures yet: ./gradlew :app:testDebugUnitTest -Phandback.captureA11y=true</p>'
page = f'''<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Placeback store package review</title>
<style>
:root{{--ink:#172B30;--y:#F4C84C;--panel:#FAF5EA;--line:#e3dccb}}
body{{margin:0;font:15px/1.45 system-ui,sans-serif;color:var(--ink);background:#fff}}
header{{background:var(--ink);color:#fff;padding:20px 28px;display:flex;gap:20px;align-items:center}}
header img{{width:72px;height:72px;border-radius:16px}}
header h1{{margin:0;font-size:22px}} header p{{margin:4px 0 0;opacity:.8}}
main{{padding:16px 28px 60px;max-width:1500px}}
nav{{display:flex;flex-wrap:wrap;gap:6px;margin:12px 0 24px}} nav a{{padding:2px 8px;border:1px solid var(--line);border-radius:12px;color:var(--ink);text-decoration:none;font-size:13px}}
table{{border-collapse:collapse;width:100%;font-size:13px}} td{{border-bottom:1px solid var(--line);padding:6px 8px;vertical-align:top}}
tr.pass td:first-child{{color:#2f6b47}} tr.fail td:first-child{{color:#b3402c}} tr.blocked td:first-child{{color:#8a5a00}} tr.untested td:first-child{{color:#555}}
code{{font-size:12px;word-break:break-all}}
section{{border-top:2px solid var(--line);padding-top:12px;margin-top:28px}}
h2 small{{font-weight:400;font-size:13px;opacity:.7}}
.listing{{background:var(--panel);padding:10px 14px;border-radius:10px;display:inline-block}} .listing p{{margin:2px 0}} .title{{font-weight:700;font-size:17px}}
.media{{display:flex;gap:16px;margin:14px 0;align-items:flex-start;flex-wrap:wrap}}
.feature{{width:512px;max-width:100%;border-radius:8px;border:1px solid var(--line)}}
video{{width:180px;border-radius:10px;background:#000}}
.shots{{display:flex;flex-wrap:wrap;gap:10px}}
figure{{margin:0;width:180px}} figure.tablet{{width:300px}} figure img{{width:100%;border-radius:8px;border:1px solid var(--line)}}
figcaption{{font-size:11px;opacity:.75;margin-top:4px}}
.missing{{background:#f3efe6;color:#8a7f66;border:1px dashed #cbbf9f;border-radius:8px;padding:30px 10px;text-align:center;font-size:12px}}
.missing.feature{{width:480px}} .missing.promo{{width:160px}}
</style></head><body>
<header><img src="../store/icon.png" alt="Placeback icon"><div><h1>Placeback: store package review</h1>
<p>Local review page. Screenshots are Robolectric native-graphics renders of the real Compose UI, not device captures.
Translations are LLM output that no native speaker has reviewed. Nothing on this page has been uploaded.</p></div></header>
<main>
<h2>Release gates <small>{e(gates["generated_utc"] if gates else "release/gates.json missing: run ./tools/run.sh gates")} · {e(json.dumps(counts))}</small></h2>
<table>{"".join(rows)}</table>
<h2>Accessibility captures <small>automated checks under Robolectric, not TalkBack; findings in evidence/a11y/&lt;config&gt;.json</small></h2>
{a11y}
<h2>Locales ({len(reg)})</h2>
<nav>{"".join(nav)}</nav>
{"".join(sections)}
</main></body></html>
'''
OUT.write_text(page, encoding="utf-8")
print(f"wrote {OUT.relative_to(ROOT)} ({len(reg)} locales, {len(rows)} gates)")
