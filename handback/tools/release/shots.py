#!/usr/bin/env python3
"""Turn raw Robolectric captures (evidence/raw/<play>/) into Play screenshots (store/<play>/phone|tablet/NN.png).

Play wants 24-bit PNG or JPEG without alpha. Phone: 1080x1920 (9:16). Tablet: 1920x1080 (16:9).
The pixels are not retouched: only the alpha channel is dropped. A manifest with checksums is written to
store/screenshots-manifest.json so locales that are not committed can be verified after regeneration.
"""
import hashlib, json, sys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
RAW = ROOT / "evidence" / "raw"
STORE = ROOT / "store"
SPEC = {"phone": ((1080, 1920), 6), "tablet": ((1920, 1080), 4)}


def locales(arg):
    reg = json.loads((ROOT / "tools/l10n/registry.json").read_text())
    every = [l["play"] for l in reg["locales"]]
    return every if arg == "all" else [x.strip() for x in arg.split(",") if x.strip()]


def main():
    wanted = locales(sys.argv[1] if len(sys.argv) > 1 else "all")
    manifest_path = STORE / "screenshots-manifest.json"
    manifest = json.loads(manifest_path.read_text()) if manifest_path.exists() else {}
    problems = []
    for play in wanted:
        entry = {}
        for kind, ((w, h), count) in SPEC.items():
            for i in range(1, count + 1):
                src = RAW / play / f"{kind}-{i:02d}.png"
                if not src.exists():
                    problems.append(f"{play}: missing {src.relative_to(ROOT)}")
                    continue
                im = Image.open(src)
                if im.size != (w, h):
                    problems.append(f"{play}: {src.name} is {im.size}, expected {(w, h)}")
                    continue
                rgb = im.convert("RGB")
                # A blank or near-blank capture means the UI did not render; never ship it.
                extrema = rgb.getextrema()
                if all(hi - lo < 8 for lo, hi in extrema):
                    problems.append(f"{play}: {src.name} is blank")
                    continue
                dst = STORE / play / kind / f"{i:02d}.png"
                dst.parent.mkdir(parents=True, exist_ok=True)
                rgb.save(dst, optimize=True)
                entry[f"{kind}/{i:02d}.png"] = {"sha256": hashlib.sha256(dst.read_bytes()).hexdigest(), "bytes": dst.stat().st_size}
        if entry:
            manifest[play] = entry
    manifest_path.write_text(json.dumps(dict(sorted(manifest.items())), indent=1) + "\n")

    # Text layout findings recorded by StoreCaptureTest next to each raw capture (words broken across lines,
    # lines wider than their box). Every capture of the locale must have been checked.
    checks_path = ROOT / "evidence" / "store" / "text-checks.json"
    checks = json.loads(checks_path.read_text()) if checks_path.exists() else {}
    for play in wanted:
        shots = sorted((RAW / play).glob("*.png"))
        found, unchecked = {}, []
        for png in shots:
            t = png.with_suffix(".text.txt")
            if not t.exists():
                unchecked.append(png.stem)
                continue
            lines = [x for x in t.read_text(encoding="utf-8").splitlines() if x.strip()]
            if lines:
                found[png.stem] = lines
        checks[play] = {"captures": len(shots), "unchecked": unchecked, "issues": found}
        for k, v in found.items():
            for line in v:
                print(f"TEXT {play} {k}: {line}")
    checks_path.write_text(json.dumps(dict(sorted(checks.items())), indent=1, ensure_ascii=False) + "\n")
    print(f"screenshots: {sum(len(v) for k, v in manifest.items() if k in wanted)} files for {len(wanted)} locale(s)")
    for p in problems:
        print("FAIL", p)
    sys.exit(1 if problems else 0)


if __name__ == "__main__":
    main()
