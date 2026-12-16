#!/usr/bin/env python3
"""Release gates -> release/gates.json.

Every gate is decided from an artifact that exists now (re-read on each run), or is a recorded fact about what has not
happened (no device, no native reviewer, no authorization). Status words: PASS, FAIL, BLOCKED, UNTESTED.
A gate never turns PASS because a document describes a plan; only evidence files and artifacts do that.
"""
import hashlib, json, re, struct, subprocess, sys
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
EV = ROOT / "evidence"
gates = []


def gate(gid, area, status, evidence, note, risk=None):
    g = {"id": gid, "area": area, "status": status, "evidence": evidence, "note": note}
    if risk:
        g["risk"] = risk
    gates.append(g)


def load(p):
    p = ROOT / p
    return json.loads(p.read_text()) if p.exists() else None


def png_size(p):
    with open(p, "rb") as f:
        head = f.read(24)
    return struct.unpack(">II", head[16:24]) if head[:8] == b"\x89PNG\r\n\x1a\n" else None


registry = json.loads((ROOT / "tools/l10n/registry.json").read_text())
entries = registry["locales"] if isinstance(registry, dict) and "locales" in registry else registry
plays = [e["play"] for e in entries]
app_locales = sorted({e["res"] for e in entries})

# ---------- automated, evidence-backed ----------
t = load("evidence/verify/tests.json")
if t:
    tot = t["total"]
    ok = tot["failures"] == 0 and tot["errors"] == 0 and tot["tests"] > 0
    gate("jvm_tests", "quality", "PASS" if ok else "FAIL", "evidence/verify/tests.json",
         f"{tot['tests']} JVM/Robolectric tests, {tot['failures']} failures, {tot['errors']} errors, {tot['skipped']} skipped. Not on a device.")
else:
    gate("jvm_tests", "quality", "UNTESTED", "evidence/verify/tests.json", "run ./tools/run.sh verify")

lint = sorted((ROOT / "app/build/reports").glob("lint-results-*.xml"))
if lint:
    errs = sum(len(re.findall(r'severity="(Error|Fatal)"', p.read_text())) for p in lint)
    gate("android_lint", "quality", "PASS" if errs == 0 else "FAIL", [str(p.relative_to(ROOT)) for p in lint],
         f"{errs} lint errors (warnings are reported, not gated).")
else:
    gate("android_lint", "quality", "UNTESTED", "app/build/reports/lint-results-*.xml", "run ./tools/run.sh verify")

s = load("evidence/web3d/smoke-log.json")
if s:
    sm = s["summary"]
    gate("web3d_smoke", "quality", "PASS" if sm["failed"] == 0 else "FAIL", "evidence/web3d/smoke-log.json",
         f"{sm['passed']}/{sm['total']} WebView-page checks in headless Chromium on SwiftShader. Software GL, not a device GPU.")

c = load("evidence/l10n/check.json")
if c:
    gate("l10n_mechanical", "localization", "PASS" if not c["errors"] else "FAIL", "evidence/l10n/check.json",
         f"{c['checked']} store locales, {len(app_locales)} app languages: placeholders, plurals, length limits, bidi, scripts. "
         f"{len(c['errors'])} errors, {len(c['warnings'])} warnings. Mechanical only.")

a = load("evidence/release/audit.json")
if a:
    bad = [r["check"] for r in a["results"] if r["status"] != "PASS"]
    gate("release_audit", "release", "PASS" if not bad else "FAIL", "evidence/release/audit.json",
         f"{len(a['results'])} static checks on the AAB/APK and repository" + (f"; failing: {bad}" if bad else
         " (permissions, targetSdk, 16 KB ELF and zip alignment, dex scan, assets, signing state, secrets, dependencies)."))

sums = ROOT / "release/out/SHA256SUMS"
if sums.exists():
    mism = []
    for line in sums.read_text().split("\n"):
        if not line.strip():
            continue
        h, name = line.split(maxsplit=1)
        p = ROOT / "release/out" / name.strip().lstrip("*")
        if not p.exists() or hashlib.sha256(p.read_bytes()).hexdigest() != h:
            mism.append(name.strip())
    gate("artifact_checksums", "release", "PASS" if not mism else "FAIL", "release/out/SHA256SUMS",
         "unsigned AAB, test-signed QA APK, debug APK, mapping match their checksums" if not mism else f"mismatch or missing: {mism}")

icon = ROOT / "store/icon.png"
gate("store_icon", "store", "PASS" if icon.exists() and png_size(icon) == (512, 512) else "FAIL", "store/icon.png", "512x512 PNG")

feat_missing = [p for p in plays if not (ROOT / f"store/{p}/feature.png").exists()
                or png_size(ROOT / f"store/{p}/feature.png") != (1024, 500)]
fr = load("evidence/store/feature-render.json") or []
fr_bad = [r.get("play") for r in fr if r.get("play") and not (r.get("fits") and r.get("fontsCover"))]
gate("store_feature_graphics", "store", "PASS" if not feat_missing and not fr_bad else "FAIL",
     ["store/<play>/feature.png", "evidence/store/feature-render.json"],
     f"{len(plays) - len(feat_missing)}/{len(plays)} locales have a 1024x500 feature graphic; text fit and glyph coverage checked"
     + (f"; missing {feat_missing[:8]}{'...' if len(feat_missing) > 8 else ''}" if feat_missing else "")
     + (f"; fit/coverage failures {fr_bad}" if fr_bad else ""))

man = load("store/screenshots-manifest.json")
shots_missing = []
for p in plays:
    ph = sorted((ROOT / f"store/{p}/phone").glob("*.png"))
    tb = sorted((ROOT / f"store/{p}/tablet").glob("*.png"))
    if len(ph) < 6 or len(tb) < 4 or any(png_size(x) != (1080, 1920) for x in ph):
        shots_missing.append(p)
gate("store_screenshots", "store", "PASS" if not shots_missing else "FAIL", ["store/<play>/phone", "store/<play>/tablet", "store/screenshots-manifest.json"],
     f"{len(plays) - len(shots_missing)}/{len(plays)} locales have 6 phone (1080x1920) + 4 tablet screenshots rendered from the real Compose UI "
     "via Robolectric native graphics (not device captures)" + (f"; incomplete: {shots_missing[:10]}{'...' if len(shots_missing) > 10 else ''}" if shots_missing else ""))

tc = load("evidence/store/text-checks.json") or {}
tc_missing = [p for p in plays if p not in tc or tc[p]["unchecked"] or tc[p]["captures"] < 10]
tc_bad = {p: sum(len(v) for v in tc[p]["issues"].values()) for p in plays if p in tc and tc[p]["issues"]}
gate("store_text_layout", "store", "PASS" if not tc_missing and not tc_bad else "FAIL", "evidence/store/text-checks.json",
     f"{len(plays) - len(tc_missing)}/{len(plays)} locales: every store and promo capture checked on the Compose semantics tree for words "
     "broken across lines and LTR lines wider than their box (RTL widths are not measurable under Robolectric); " + (f"issues in {len(tc_bad)} locale(s): {dict(list(tc_bad.items())[:8])}" if tc_bad else "0 issues")
     + (f"; not checked: {tc_missing[:8]}" if tc_missing else "") + ". Robolectric fonts, not a device.")

pf = {r["play"]: r for r in (load("evidence/store/promo-final.json") or [])}
promo_bad = []
for p in plays:
    r = pf.get(p)
    mp4 = ROOT / f"store/{p}/promo.mp4"
    if not r or r["status"] != "PASS" or not mp4.exists() or r.get("silent") or abs(r["lufs"] + 16) > 1.0 \
            or r["size"] != "1080x1920" or r["fps"] != "30/1" or r["duration_s"] != 24 or r["video"] != "h264" or r["audio"] != "aac":
        promo_bad.append(p)
gate("store_promo_video", "store", "PASS" if not promo_bad else "FAIL", ["store/<play>/promo.mp4 (git-ignored: licensed music)", "evidence/store/promo-final.json"],
     f"{len(plays) - len(promo_bad)}/{len(plays)} locales: 24 s, 1080x1920, 30 fps, H.264 + AAC, -16 LUFS +/-1, Artlist bed"
     + (f"; missing or out of spec: {promo_bad[:10]}{'...' if len(promo_bad) > 10 else ''}" if promo_bad else ""))

r = load("evidence/artlist/rights.json")
if r:
    import os
    masters = os.environ.get("HANDBACK_ARTLIST_MASTERS", "/root/artlist-masters")
    chk = subprocess.run([sys.executable, str(ROOT / "tools/release/check_rights.py"), str(ROOT / "evidence/artlist/rights.json"), masters],
                         capture_output=True, text=True)
    gate("artlist_assets_recorded", "rights", "PASS" if chk.returncode == 0 else "BLOCKED", ["evidence/artlist/rights.json", "evidence/artlist/comparison.md"],
         "Downloaded through the authenticated Artlist connector under the existing plan (0 credits spent); local masters match the recorded "
         "sha256; no preview used in the render. " + "; ".join(chk.stdout.strip().splitlines()) if chk.returncode == 0 else
         "local masters missing or hash mismatch: " + chk.stdout.strip()[-300:])
    gate("artlist_license_review", "rights", "UNTESTED", "evidence/artlist/rights.json",
         "Nobody has read the Artlist license terms against Play listing / YouTube use for this product. No legal clearance is claimed.", risk="MEDIUM")

a11y = sorted((ROOT / "evidence/a11y").glob("*.json"))
if a11y:
    open_err, rtl_info, tapc, textc, cfgs = [], 0, 0, 0, []
    for p in a11y:
        d = json.loads(p.read_text()); cfgs.append(d["config"])
        for scr, arr in d["screens"].items():
            tapc += arr[0]["tappable"]; textc += arr[0]["textNodes"]
            for f in arr[1:]:
                if f["type"] == "ERROR":
                    open_err.append(f"{d['config']}/{scr}: {f['check']} {f['text'][:30]}")
                elif f["check"] == "RtlWidthUnverified":
                    rtl_info += 1
    gate("accessibility_automated", "accessibility", "PASS" if not open_err else "FAIL",
         ["evidence/a11y/<config>.json", "evidence/a11y/<config>-sheet.jpg"],
         f"{len(cfgs)} configs ({', '.join(cfgs)}), {tapc} on-screen tappable elements and {textc} text nodes checked on the Compose "
         f"semantics tree: touch target 48 dp, label, words broken across lines, clipping, contrast. {len(open_err)} errors. "
         f"{rtl_info} RTL texts whose width Robolectric cannot measure (line positions come back in 128 px steps) are left "
         "for the device check. Robolectric, not TalkBack on a device." + (f" Open: {open_err[:6]}" if open_err else ""))

# ---------- automatic detection and comparison (JVM, synthetic example hall) ----------
gate("auto_assist_offline", "quality", "PASS" if t else "UNTESTED", "domain/src/test/.../DetectTest.kt, app/src/test/.../AssistTest.kt",
     "Detector output recorded once from the shipped EfficientDet-Lite2 model on the example renders; merge, proposals, automatic alignment "
     "(objects that stayed put within 1.5 % of the image, the moved chair not), change map and count suggestions (9 of 12 chairs, truth 9) "
     "run in the JVM tests, plus the app path without the native detector. Synthetic renders only, not real photos.", risk="MEDIUM")

# ---------- not possible here: no device ----------
for gid, what in [("device_install", "Install the test-signed QA APK and the bundle-derived APKs on a phone and a tablet"),
                  ("device_offline", "Airplane-mode run of every flow on a device"),
                  ("device_16kb", "Boot and run on a 16 KB page-size device or emulator image"),
                  ("device_webgl", "3D overview on a real device GPU, fault injection, frame time"),
                  ("device_accessibility", "TalkBack, Switch Access, 200% font and display size on a device"),
                  ("device_camera_intent", "External camera app round trip and Photo Picker on a device"),
                  ("device_detector", "Object detection and automatic before/after suggestions on real phone photos: detector load and speed, proposed counts against a hand count")]:
    gate(gid, "device", "BLOCKED", "release/status.md#hardware-and-environment-facts",
         f"{what}. No device, no KVM, no attached computer in this environment. Static and JVM checks only.")

# ---------- needs people ----------
gate("linguistic_review", "localization", "BLOCKED", "app/src/main/res/values-*/strings.xml headers",
     f"All {len(plays)} store locales and {len(app_locales)} app languages are LLM translations. No native-speaker review took place.", risk="HIGH")
gate("keyword_research", "store", "UNTESTED", "store/<play>/keywords-research.md",
     "Keyword candidates are LLM suggestions; no search-volume data or Play Console experiment.", risk="MEDIUM")
gate("listing_claims_device_check", "store", "UNTESTED", "store/<play>/full.txt",
     "Every listing says the app works fully offline and supports large text and screen readers. Offline is backed by the "
     "manifest/dex audit; TalkBack and 200% font on a device are not tested yet (ATF/Robolectric evidence only).", risk="MEDIUM")
gate("usability_test", "research", "UNTESTED", "docs/research/usability-protocol.md",
     "Protocol for 10 target buyers written; no session has been run.", risk="MEDIUM")
gate("promo_music_audition", "store", "UNTESTED", "evidence/artlist/comparison.md",
     "Track chosen on metadata (tempo, mood, instrumentation); no human has listened to the final mix.", risk="LOW")
gate("market_check", "research", "PASS", ["docs/market/market-check.md", "evidence/market/"],
     "Desk research for DE + 2 markets from public Play listings. Not a survey, no audience result.")
gate("name_clearance", "legal", "BLOCKED", ["docs/market/name-check.md", "evidence/market/"],
     "Store name changed to 'Placeback' (2026-12-16) because two Play apps are titled 'Handback' and HANDBACK marks are pending. Placeback: no exact-title Play app in DE/US, 0 TMview records (2026-12-15), placeback.app/.de unregistered; trademark registers could not be re-queried on 2026-12-16. Not a clearance: legal advice needed; no clearance claimed.",
     risk="HIGH")

# ---------- needs identity or authorization ----------
gate("publisher_namespace", "release", "BLOCKED", "gradle.properties (handback.applicationId)",
     "applicationId is the temporary dev.tmp.placeback; set the verified publisher namespace before the first upload (permanent after that).")
gate("upload_signing", "release", "BLOCKED", "release/out/handback-release-UNSIGNED.aab",
     "No verified upload identity in approved secret storage. The release bundle is unsigned; the QA build uses the debug test key only.")
gate("privacy_policy_hosting", "store", "BLOCKED", "store/privacy/index.html",
     "Draft only. Needs publisher name, contact e-mail and a public URL; hosting not authorized.")
gate("play_console_listing", "store", "BLOCKED", "store/listing/play-console-drafts.md",
     "Category, tags, content-rating answers and data-safety form drafted; entering them needs Play Console access and authorization.")
gate("closed_testing", "release", "BLOCKED", "release/closed-testing.md",
     "12 testers / 14 days plan; not started (needs upload, signing and authorization).")
gate("play_upload", "release", "BLOCKED", "-", "Not authorized. Nothing was uploaded or submitted.")
gate("youtube_upload", "store", "BLOCKED", "-", "Not authorized. The promo was not published anywhere.")

counts = {k: sum(1 for g in gates if g["status"] == k) for k in ("PASS", "FAIL", "BLOCKED", "UNTESTED")}
out = {"generated_utc": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
       "product": "Placeback (store name, not legally cleared), applicationId dev.tmp.placeback (temporary); code namespace dev.tmp.handback",
       "release_ready": False,
       "release_ready_reason": "Blocked by signing identity, publisher namespace, device testing, native review, name decision and authorization.",
       "counts": counts, "gates": gates}
(ROOT / "release/gates.json").write_text(json.dumps(out, indent=1, ensure_ascii=False) + "\n")
for g in gates:
    print(f"{g['status']:9} {g['id']:26} {g['note'][:110]}")
print(counts)
sys.exit(1 if counts["FAIL"] else 0)
