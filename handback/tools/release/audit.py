#!/usr/bin/env python3
"""Release audits for Handback. Reads built artifacts in release/out (run `tools/run.sh build` first).

  audit.py offline --out evidence/release/offline-static.json
  audit.py all     --out evidence/release/audit.json

Every check reports PASS / FAIL / BLOCKED with the evidence it used. Nothing is inferred from source alone
when the built artifact can be inspected instead.
"""
import argparse, json, os, re, struct, subprocess, sys, zipfile, hashlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "release" / "out"
SDK = Path(os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT") or "/root/android-sdk")
BT = SDK / "build-tools" / "36.1.0"
AAB = OUT / "handback-release-UNSIGNED.aab"
QA = OUT / "handback-qa-TEST-SIGNED.apk"

NETWORK = {"android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.ACCESS_WIFI_STATE",
           "android.permission.CHANGE_NETWORK_STATE"}
DANGEROUS_PREFIXES = ("android.permission.CAMERA", "android.permission.RECORD_AUDIO", "android.permission.ACCESS_FINE_LOCATION",
                      "android.permission.ACCESS_COARSE_LOCATION", "android.permission.READ_EXTERNAL_STORAGE",
                      "android.permission.WRITE_EXTERNAL_STORAGE", "android.permission.READ_MEDIA_IMAGES",
                      "android.permission.READ_MEDIA_VIDEO", "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
                      "android.permission.ACCESS_MEDIA_LOCATION", "android.permission.READ_CONTACTS", "android.permission.POST_NOTIFICATIONS",
                      "android.permission.READ_PHONE_STATE", "android.permission.BODY_SENSORS", "android.permission.ACTIVITY_RECOGNITION",
                      "android.permission.NEARBY_WIFI_DEVICES", "android.permission.BLUETOOTH_CONNECT", "android.permission.BLUETOOTH_SCAN")
ALLOWED_ASSET = re.compile(r"^assets/(licenses\.txt|web3d/(index\.html|overview\.js|overview\.css)|example/[a-z0-9\-]+\.(jpg|json)|models/(efficientdet_lite2\.tflite|coco_labels\.txt)|dexopt/baseline\.prof[m]?)$")
MEDIA_EXT = re.compile(r"\.(wav|mp3|aac|m4a|flac|ogg|opus|mp4|mov|webm|psd|aep|blend)$", re.I)


def run(cmd, **kw):
    return subprocess.run(cmd, capture_output=True, text=True, **kw)


def check(name, ok, evidence, status=None):
    return {"check": name, "status": status or ("PASS" if ok else "FAIL"), "evidence": evidence}


def apk_permissions(apk):
    r = run([str(BT / "aapt2"), "dump", "permissions", str(apk)])
    perms = sorted(set(re.findall(r"uses-permission(?:-sdk-23)?: name='([^']+)'", r.stdout)))
    return perms, r.stdout


def badging(apk):
    return run([str(BT / "aapt2"), "dump", "badging", str(apk)]).stdout


def bundle_manifest():
    r = run([str(ROOT / "gradlew"), "--console=plain", "-q", ":app:bundletool", f"-Pargs=dump manifest --bundle={AAB}"], cwd=ROOT)
    return r.stdout


def elf_load_alignments(data):
    """Return p_align of every PT_LOAD segment of a 64- or 32-bit little-endian ELF."""
    if data[:4] != b"\x7fELF":
        return []
    is64 = data[4] == 2
    if is64:
        phoff, = struct.unpack_from("<Q", data, 0x20); phentsize, phnum = struct.unpack_from("<HH", data, 0x36)
    else:
        phoff, = struct.unpack_from("<I", data, 0x1C); phentsize, phnum = struct.unpack_from("<HH", data, 0x2A)
    out = []
    for i in range(phnum):
        off = phoff + i * phentsize
        p_type, = struct.unpack_from("<I", data, off)
        if p_type != 1:
            continue
        align = struct.unpack_from("<Q", data, off + 0x30)[0] if is64 else struct.unpack_from("<I", data, off + 0x1C)[0]
        out.append(align)
    return out


def sixteen_kb(results):
    for label, path in (("aab", AAB), ("qa-apk", QA)):
        with zipfile.ZipFile(path) as z:
            libs = [n for n in z.namelist() if n.endswith(".so")]
            bad = {}
            for n in libs:
                al = elf_load_alignments(z.read(n))
                if "arm64" in n or "x86_64" in n:
                    if not al or min(al) < 16384:
                        bad[n] = al
            results.append(check(f"16KB ELF LOAD alignment ({label}, 64-bit ABIs)", not bad,
                                 {"libraries": len(libs), "misaligned": bad}))
    r = run([str(BT / "zipalign"), "-c", "-P", "16", "-v", "4", str(QA)])
    tail = [l for l in r.stdout.splitlines() if ".so" in l]
    results.append(check("16KB zip alignment of uncompressed .so (qa APK, zipalign -c -P 16)", r.returncode == 0,
                         {"zipalign_exit": r.returncode, "so_entries": tail[:12]}))


def offline(results):
    perms, raw = apk_permissions(QA)
    results.append(check("No network permission in merged manifest (qa APK = release config + test key)",
                         not (set(perms) & NETWORK), {"permissions": perms}))
    dangerous = [p for p in perms if p.startswith(DANGEROUS_PREFIXES)]
    results.append(check("No dangerous runtime permission", not dangerous, {"dangerous": dangerous}))
    man = bundle_manifest()
    results.append(check("No network permission in release bundle manifest (bundletool dump manifest)",
                         man != "" and not any(p in man for p in NETWORK),
                         {"uses-permission": re.findall(r'uses-permission[^>]*android:name="([^"]+)"', man)}))
    b = badging(QA)
    tsdk = int(re.search(r"targetSdkVersion:'(\d+)'", b).group(1))
    results.append(check("targetSdk >= 36", tsdk >= 36, {"targetSdkVersion": tsdk}))
    results.append(check("No orientation lock", "screenOrientation" not in man, {"manifest_has_screenOrientation": "screenOrientation" in man}))
    results.append(check("Predictive back enabled", 'enableOnBackInvokedCallback="true"' in man, {}))
    results.append(check("Locale config present", "localeConfig" in man, {}))
    with zipfile.ZipFile(QA) as z:
        names = z.namelist()
    dex_text = b"".join(zipfile.ZipFile(QA).read(n) for n in names if n.endswith(".dex"))
    net_classes = [c for c in (b"Ljava/net/HttpURLConnection;", b"Lokhttp3/", b"Lcom/google/firebase/", b"Lcom/google/android/gms/ads",
                               b"Lcom/android/billingclient/", b"Lcom/google/android/vending/licensing/") if c in dex_text]
    results.append(check("No HTTP client, ads, Firebase, billing or licensing classes in dex", not net_classes,
                         {"found": [c.decode() for c in net_classes],
                          "note": "java.net.URL may still be referenced by the platform WebView loader; no HttpURLConnection use was found."}))


def contents(results):
    for label, path, prefix in (("qa APK", QA, ""), ("release AAB", AAB, "base/")):
        with zipfile.ZipFile(path) as z:
            names = z.namelist()
        assets = [n[len(prefix):] for n in names if n.startswith(prefix + "assets/")]
        stray = [a for a in assets if not ALLOWED_ASSET.match(a)]
        media = [n for n in names if MEDIA_EXT.search(n)]
        results.append(check(f"{label}: only allow-listed assets, no audio/video/project media", not stray and not media,
                             {"assets": assets, "unexpected": stray, "media": media}))
    with zipfile.ZipFile(AAB) as z:
        sig = [n for n in z.namelist() if re.match(r"META-INF/.*\.(RSA|DSA|EC|SF)$", n)]
    results.append(check("Release bundle is unsigned (no upload identity available)", not sig,
                         {"signature_files": sig, "signing_gate": "BLOCKED: no verified upload key in approved secret storage"}))
    r = run([str(BT / "apksigner"), "verify", "--print-certs", str(QA)])
    results.append(check("QA APK verifies with the local Android debug test key", r.returncode == 0 and "Android Debug" in r.stdout,
                         {"apksigner": r.stdout.strip().splitlines()[:3]}))


def repo_hygiene(results):
    files = run(["git", "ls-files", "--cached", "--others", "--exclude-standard"], cwd=ROOT).stdout.split()
    secret_re = re.compile(rb"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----|AKIA[0-9A-Z]{16}|ghp_[A-Za-z0-9]{36}|sk-[A-Za-z0-9]{32,}|AIza[0-9A-Za-z_\-]{35}|Signature=[A-Za-z0-9~_\-]{40,}")
    email_re = re.compile(rb"[A-Za-z0-9._%+\-]+@(?:gmail|googlemail|yahoo|outlook|hotmail|icloud|gmx|web)\.[a-z]{2,}")
    hits, emails, media, keys = [], [], [], []
    for f in files:
        p = ROOT / f
        if not p.is_file():
            continue
        if re.search(r"\.(jks|keystore|p12|pem)$", f):
            keys.append(f)
        if MEDIA_EXT.search(f):
            media.append(f)
        if p.stat().st_size > 5_000_000 or f.startswith(("web3d/node_modules", "tools/synthroom/node_modules")):
            continue
        data = p.read_bytes()
        if secret_re.search(data):
            hits.append(f)
        if email_re.search(data):
            emails.append(f)
    results.append(check("No secrets or signed URLs in tracked/untracked files", not hits, {"files": hits}))
    results.append(check("No personal e-mail addresses in the tree", not emails, {"files": emails}))
    results.append(check("No keystores in the tree", not keys, {"files": keys}))
    allowed_media = [m for m in media if m.startswith("review-only/")]
    results.append(check("No licensed or raw audio/video committed (store/*/promo.mp4 and review cuts are git-ignored)",
                         not [m for m in media if m not in allowed_media], {"media_files_visible_to_git": media}))


def deps(results):
    r = run([str(ROOT / "gradlew"), "--console=plain", "-q", ":app:dependencies", "--configuration", "releaseRuntimeClasspath"], cwd=ROOT)
    coords = sorted(set(re.findall(r"[+\\]--- ([\w.\-]+:[\w.\-]+):(?:[\w.\-]+ -> )?([\w.\-]+)", r.stdout)))
    (ROOT / "evidence" / "release").mkdir(parents=True, exist_ok=True)
    inv = ROOT / "evidence" / "release" / "dependencies.txt"
    inv.write_text("\n".join(f"{g}:{v}" for g, v in coords) + "\n")
    groups = sorted({g.split(":")[0] for g, _ in coords})
    # Okio arrives with DataStore (file I/O only, Apache-2.0). Anything else needs a license review first.
    unexpected = [g for g in groups if not g.startswith(("androidx.", "org.jetbrains", "com.google.guava", "org.jspecify", "com.google.errorprone", "com.squareup.okio", "com.google.ai.edge.litert"))]
    results.append(check("Runtime dependency inventory: AndroidX, Kotlin, Okio (via DataStore), LiteRT (on-device detector) and annotation libraries only", not unexpected,
                         {"count": len(coords), "groups": groups, "unexpected": unexpected, "file": str(inv.relative_to(ROOT))}))


def sizes(results):
    out = {}
    for p in sorted(OUT.glob("handback-*")):
        out[p.name] = {"bytes": p.stat().st_size, "sha256": hashlib.sha256(p.read_bytes()).hexdigest()}
    results.append(check("Artifacts present with checksums", AAB.exists() and QA.exists(), out))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["offline", "all"])
    ap.add_argument("--out", required=True)
    a = ap.parse_args()
    for p in (AAB, QA):
        if not p.exists():
            print(f"missing {p}; run tools/run.sh build", file=sys.stderr)
            sys.exit(2)
    results = []
    offline(results)
    if a.mode == "all":
        sixteen_kb(results); contents(results); repo_hygiene(results); deps(results); sizes(results)
    Path(a.out).parent.mkdir(parents=True, exist_ok=True)
    Path(a.out).write_text(json.dumps({"mode": a.mode, "results": results}, indent=2, ensure_ascii=False) + "\n")
    w = max(len(r["check"]) for r in results)
    for r in results:
        print(f"{r['status']:8} {r['check']}")
    failed = [r for r in results if r["status"] == "FAIL"]
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
