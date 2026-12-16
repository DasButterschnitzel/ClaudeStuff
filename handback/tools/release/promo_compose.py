#!/usr/bin/env python3
"""Compose the 24 s promo from real app captures (evidence/raw/<play>/promo-0N.png), localized text layers and the
token tray, then encode H.264 + AAC. Called by promo.mjs; prints one JSON line with the measured result.

Beats (brief): 0-3 s four left | 3-9 s three chairs back, tray updates | 9-16 s last task done, missing sign recovered |
16-22 s aligned comparison, finished hand-over | 22-24 s brand.
Audio: --masters given -> Artlist music bed + wooden tap per token, loudness-normalized to -16 LUFS; else silent.
The screens are the app's own pixels; only the frame, captions and tray around them are drawn here.
"""
import argparse, json, math, subprocess, sys
from functools import lru_cache
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
W, H, FPS, DUR = 1080, 1920, 30, 24.0
CREAM, INK, YELLOW, GREEN, RED = (251, 247, 238), (23, 43, 48), (244, 200, 76), (62, 123, 90), (181, 68, 46)
BEAT = 0.75                      # 80 BPM music bed: token arrivals land on beats
FLY = 0.75
SCREEN = (600, 1067)             # phone screen, 9:16
SCREEN_XY = ((W - SCREEN[0]) // 2, 120)
FONT = "/usr/share/fonts/opentype/inter/Inter-Bold.otf"

# Token plan: (id, label, kind, start_slot, fly_start_s); kind: open | task | blocked.
TOKENS = [("c1", "1", "open", 0, 3.75), ("c2", "1", "open", 1, 4.50), ("c3", "1", "open", 2, 5.25),
          ("key", "4", "task", 3, 10.50), ("sign", "2", "blocked", 4, 11.60)]
SIGN_RECOVER_AT = 10.0
SFX_ONSET_MS = 50
SCREENS = [(0.0, 1), (6.3, 2), (12.4, 3), (16.0, 4), (19.4, 5)]   # (switch time, promo-0N), 0.4 s crossfades
CUES = [0.0, 3.0, 9.0, 16.0, 22.0]
END_AT = 22.0


def ease(x):
    x = min(max(x, 0.0), 1.0)
    return x * x * (3 - 2 * x)


@lru_cache(maxsize=None)
def token_sprite(label, kind, done, r=44):
    """Anti-aliased token drawn at 4x and reduced once."""
    s = 4
    size = (r * 2 + 16) * s
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    c = size // 2
    rr = r * s
    cut = 0.42 * rr
    sq = not done and kind == "blocked"
    ox, oy = 6 * s, 10 * s
    if sq:   # the drop follows the sign's cut-corner shape
        d.polygon([(c - rr + ox, c - rr + oy), (c + rr - cut + ox, c - rr + oy), (c + rr + ox, c - rr + cut + oy),
                   (c + rr + ox, c + rr + oy), (c - rr + ox, c + rr + oy)], fill=(11, 21, 23, 70))
    else:
        d.ellipse((c - rr + ox, c - rr + oy, c + rr + ox, c + rr + oy), fill=(11, 21, 23, 70))  # soft drop
    if done:
        d.ellipse((c - rr, c - rr, c + rr, c + rr), fill=GREEN)
        d.line([(c - 0.42 * rr, c + 0.02 * rr), (c - 0.1 * rr, c + 0.34 * rr), (c + 0.45 * rr, c - 0.32 * rr)],
               fill=CREAM, width=int(0.2 * rr), joint="curve")
    else:
        if kind == "blocked":
            d.polygon([(c - rr, c - rr), (c + rr - cut, c - rr), (c + rr, c - rr + cut), (c + rr, c + rr), (c - rr, c + rr)], fill=RED)
            col = CREAM
        else:
            d.ellipse((c - rr, c - rr, c + rr, c + rr), fill=YELLOW)
            col = INK
        f = ImageFont.truetype(FONT, int(rr * 0.95))
        d.text((c, c + rr * 0.04), label, font=f, fill=col, anchor="mm")
    return im.resize((size // s, size // s), Image.LANCZOS)


def slot_xy(row, i, rtl):
    x0, step = 165, 150          # six 88 px slots centred in the 90-990 tray
    x = x0 + i * step
    if rtl:
        x = W - x
    return (x, 1585) if row == "open" else (x, 1740)


def base_layers(raw, layers):
    screens = {}
    for _, n in SCREENS:
        im = Image.open(raw / f"promo-0{n}.png").convert("RGB")
        screens[n] = im.resize(SCREEN, Image.LANCZOS)
    phone = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(phone)
    x, y = SCREEN_XY
    d.rounded_rectangle((x - 22, y - 22, x + SCREEN[0] + 22, y + SCREEN[1] + 22), radius=70, fill=INK)
    mask = Image.new("L", SCREEN, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, SCREEN[0] - 1, SCREEN[1] - 1), radius=50, fill=255)
    bg = Image.new("RGBA", (W, H), CREAM + (255,))
    bg.alpha_composite(phone)
    tray = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    td = ImageDraw.Draw(tray)
    td.rounded_rectangle((90, 1672, 990, 1808), radius=40, fill=(19, 37, 42, 255), outline=GREEN, width=5)
    for i in range(6):
        cx, cy = slot_xy("done", i, False)
        td.ellipse((cx - 44, cy - 44, cx + 44, cy + 44), outline=(62, 123, 90, 150), width=3)
    bg.alpha_composite(tray)
    cues = [fit_layer(layers / f"cue{i}.png", CUE_BOX) for i in range(1, 6)]
    tagline = fit_layer(layers / "tagline.png", TAG_BOX)
    return bg, screens, mask, cues, tagline


CUE_BOX, TAG_BOX = (960, 230), (940, 260)


def fit_layer(path, box):
    """The text layer is rendered with spare canvas above and below (promo.mjs); centre its ink in the box and
    shrink it if the ink (e.g. Nastaliq ascenders) is taller than the box."""
    im = Image.open(path).convert("RGBA")
    bb = im.getchannel("A").point(lambda v: 255 if v > 8 else 0).getbbox()
    out = Image.new("RGBA", box, (0, 0, 0, 0))
    if not bb:
        return out
    ink = im.crop(bb)
    k = min(1.0, (box[0] - 16) / ink.width, (box[1] - 12) / ink.height)
    if k < 1.0:
        ink = ink.resize((max(1, int(ink.width * k)), max(1, int(ink.height * k))), Image.LANCZOS)
    out.alpha_composite(ink, ((box[0] - ink.width) // 2, (box[1] - ink.height) // 2))
    return out


def clipped_layers(layers):
    """A layer whose ink touches the border of its oversized canvas was cut while rendering."""
    bad = []
    for name in [f"cue{i}.png" for i in range(1, 6)] + ["tagline.png"]:
        a = Image.open(layers / name).convert("RGBA").getchannel("A")
        w, h = a.size
        edges = [a.crop((0, 0, w, 2)), a.crop((0, h - 2, w, h)), a.crop((0, 0, 2, h)), a.crop((w - 2, 0, w, h))]
        if any(e.getextrema()[1] > 24 for e in edges):
            bad.append(name)
    return bad


def end_card(tagline):
    im = Image.new("RGBA", (W, H), INK + (255,))
    icon = Image.open(ROOT / "store" / "icon.png").convert("RGBA").resize((300, 300), Image.LANCZOS)
    m = Image.new("L", (300, 300), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, 299, 299), radius=70, fill=255)
    im.paste(icon, ((W - 300) // 2, 560), m)
    d = ImageDraw.Draw(im)
    d.text((W // 2, 990), "Placeback", font=ImageFont.truetype(FONT, 104), fill=CREAM, anchor="mm")
    im.alpha_composite(tagline, ((W - tagline.width) // 2, 1080))
    d.rounded_rectangle((W // 2 - 60, 1380, W // 2 + 60, 1394), radius=7, fill=YELLOW)
    return im


def frame(t, bg, screens, mask, cues, tagline_card, rtl):
    im = bg.copy()
    # Screen with 0.4 s crossfades; the comparison screen gets a slow push-in (motion is in the frame, not the app).
    cur = max(i for i, (ts, _) in enumerate(SCREENS) if t >= ts)
    ts, n = SCREENS[cur]
    scr = screens[n]
    if n == 4:
        z = 1 + 0.04 * ease((t - ts) / 3.4)
        w2, h2 = int(SCREEN[0] * z), int(SCREEN[1] * z)
        scr = scr.resize((w2, h2), Image.BILINEAR).crop(((w2 - SCREEN[0]) // 2, (h2 - SCREEN[1]) // 2, (w2 - SCREEN[0]) // 2 + SCREEN[0], (h2 - SCREEN[1]) // 2 + SCREEN[1]))
    if cur > 0 and t - ts < 0.4:
        prev = screens[SCREENS[cur - 1][1]]
        scr = Image.blend(prev, scr, ease((t - ts) / 0.4))
    im.paste(scr, SCREEN_XY, mask)
    # Caption for the current beat, 0.25 s fade between cues.
    ci = max(i for i, c in enumerate(CUES) if t >= c)
    a = ease((t - CUES[ci]) / 0.25)
    cap = cues[ci]
    if a < 1:
        cap = cap.copy()
        cap.putalpha(cap.getchannel("A").point(lambda v: int(v * a)))
    im.alpha_composite(cap, ((W - cap.width) // 2, 1225))
    # Tokens: the table is already done (slot 0); the others fly into the tray on the beat.
    done_slot = {"table": 0}
    t0 = token_sprite("3", "open", True)
    sx, sy = slot_xy("done", 0, rtl)
    im.alpha_composite(t0, (sx - t0.width // 2, sy - t0.height // 2))
    next_slot = 1
    for tid, label, kind, start, fly in TOKENS:
        p = ease((t - fly) / FLY)
        a0 = slot_xy("open", start, rtl)
        a1 = slot_xy("done", next_slot, rtl)
        next_slot += 1
        kind_now = "open" if (kind == "blocked" and t >= SIGN_RECOVER_AT) else kind
        done = p >= 1
        lift = math.sin(math.pi * p) * 70
        x = a0[0] + (a1[0] - a0[0]) * p
        y = a0[1] + (a1[1] - a0[1]) * p - lift
        sp = token_sprite(label, kind_now, done)
        im.alpha_composite(sp, (int(x - sp.width / 2), int(y - sp.height / 2)))
    if t >= END_AT:
        im = Image.blend(im, tagline_card, ease((t - END_AT) / 0.4))
    return im.convert("RGB")


def arrival_times():
    return [fly + FLY for _, _, _, _, fly in TOKENS]


def music_start(master):
    """Pick a 24 s window: skip the intro, prefer steady loudness, start on the detected bar grid. Deterministic."""
    out = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-i", str(master), "-af",
                          "aresample=44100,asetnsamples=n=22050:p=0,astats=metadata=1:reset=1,ametadata=print:key=lavfi.astats.Overall.RMS_level", "-f", "null", "-"],
                         capture_output=True, text=True).stderr
    rms = [float(v) for v in __import__("re").findall(r"RMS_level=(-?[\d.]+|-inf)", out) if v != "-inf"]
    half = 0.5
    best, best_s = None, 0.0
    bar = 4 * BEAT
    for k in range(int(6 / bar), int((len(rms) * half - 30) / bar)):
        s = k * bar
        win = rms[int(s / half): int((s + 24) / half)]
        if len(win) < 40:
            continue
        mean = sum(win) / len(win)
        var = sum((v - mean) ** 2 for v in win) / len(win)
        score = var + max(0, -20 - mean) * 4      # steady, not too quiet
        if best is None or score < best:
            best, best_s = score, s
    return best_s


def audio(masters, cache):
    """Mix once per run: music window + wooden tap on every token arrival, two-pass loudnorm to -16 LUFS / -1.5 dBTP."""
    music, sfx = Path(masters) / "music.wav", Path(masters) / "sfx.wav"
    start = music_start(music)
    taps = arrival_times() + [SIGN_RECOVER_AT]
    inputs = ["-ss", f"{start:.3f}", "-t", f"{DUR}", "-i", str(music)] + sum((["-i", str(sfx)] for _ in taps), [])
    parts = [f"[0:a]aformat=sample_rates=48000:channel_layouts=stereo,afade=t=in:d=0.3,afade=t=out:st={DUR - 2.6}:d=2.6,volume=0.7[m]"]
    for i, t in enumerate(taps, 1):
        d = max(0, int(t * 1000) - SFX_ONSET_MS)   # the tap master has ~50 ms of lead-in: land the transient on the beat
        parts.append(f"[{i}:a]aformat=sample_rates=48000:channel_layouts=stereo,lowpass=f=5200,volume=1.0,adelay={d}|{d},apad[s{i}]")
    n = len(taps)
    parts.append("".join(f"[s{i}]" for i in range(1, n + 1)) + f"amix=inputs={n}:normalize=0,atrim=0:{DUR},asplit=2[taps][sc]")
    # Duck the music briefly under each tap so the wooden click reads over the brushed percussion.
    parts.append("[m][sc]sidechaincompress=threshold=0.015:ratio=5:attack=3:release=140:makeup=1[md]")
    mix = "[md][taps]amix=inputs=2:normalize=0:duration=first[pre]"
    graph = ";".join(parts + [mix])
    pre = cache / "promo-premix.wav"
    subprocess.run(["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", *inputs, "-filter_complex", graph, "-map", "[pre]", "-t", f"{DUR}", str(pre)], check=True)
    meas = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-i", str(pre), "-af", "loudnorm=I=-16:TP=-1.5:LRA=11:print_format=json", "-f", "null", "-"],
                          capture_output=True, text=True).stderr
    j = json.loads(meas[meas.rindex("{"):])
    final = cache / "promo-audio.wav"
    subprocess.run(["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", "-i", str(pre), "-af",
                    f"loudnorm=I=-16:TP=-1.5:LRA=11:measured_I={j['input_i']}:measured_TP={j['input_tp']}:measured_LRA={j['input_lra']}:measured_thresh={j['input_thresh']}:offset={j['target_offset']}:linear=true,aresample=48000",
                    "-t", f"{DUR}", str(final)], check=True)
    return final, start


def loudness(path):
    out = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-i", str(path), "-af", "ebur128=peak=true", "-f", "null", "-"], capture_output=True, text=True).stderr
    i = float(__import__("re").findall(r"I:\s+(-?[\d.]+) LUFS", out)[-1])
    tp = __import__("re").findall(r"Peak:\s+(-?[\d.]+|-inf) dBFS", out)
    return i, (float(tp[-1]) if tp and tp[-1] != "-inf" else None)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--raw", required=True); ap.add_argument("--layers", required=True); ap.add_argument("--out", required=True)
    ap.add_argument("--rtl", action="store_true"); ap.add_argument("--masters")
    a = ap.parse_args()
    raw, layers, out = Path(a.raw), Path(a.layers), Path(a.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    cache = ROOT / "review-only" / "frames"
    if a.masters:
        aud = cache / "promo-audio.wav"
        # The mix is the same for every locale: build it once, keyed on this script (tap plan, levels) and the masters.
        import hashlib
        key = hashlib.sha256(Path(__file__).read_bytes() + b"".join(str((Path(a.masters) / f).stat().st_size).encode()
                                                                    for f in ("music.wav", "sfx.wav"))).hexdigest()[:16]
        meta = cache / "promo-audio.json"
        old = json.loads(meta.read_text()) if meta.exists() else {}
        start = old.get("music_start_s") if aud.exists() and old.get("key") == key else None
        if start is None:
            aud, start = audio(a.masters, cache)
            meta.write_text(json.dumps({"music_start_s": start, "key": key}))
        ain = ["-i", str(aud)]
    else:
        start = None
        ain = ["-f", "lavfi", "-t", f"{DUR}", "-i", "anullsrc=r=48000:cl=stereo"]
    bg, screens, mask, cues, tagline = base_layers(raw, layers)
    card = end_card(tagline)
    enc = subprocess.Popen(["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}",
                            "-r", str(FPS), "-i", "-", *ain, "-map", "0:v", "-map", "1:a", "-c:v", "libx264", "-preset", "medium", "-crf", "18",
                            "-pix_fmt", "yuv420p", "-profile:v", "high", "-level", "4.1", "-r", str(FPS), "-c:a", "aac", "-b:a", "192k", "-ar", "48000",
                            "-t", f"{DUR}", "-movflags", "+faststart", str(out)], stdin=subprocess.PIPE)
    n = int(DUR * FPS)
    for k in range(n):
        enc.stdin.write(frame(k / FPS, bg, screens, mask, cues, card, a.rtl).tobytes())
    enc.stdin.close()
    if enc.wait() != 0:
        sys.exit("ffmpeg failed")
    probe = json.loads(subprocess.run(["ffprobe", "-v", "error", "-show_streams", "-show_format", "-of", "json", str(out)], capture_output=True, text=True).stdout)
    v = next(s for s in probe["streams"] if s["codec_type"] == "video")
    au = next(s for s in probe["streams"] if s["codec_type"] == "audio")
    lufs, tp = loudness(out) if a.masters else (None, None)
    print(json.dumps({"layers_clipped": clipped_layers(layers), "out": str(out.relative_to(ROOT)), "size": f"{v['width']}x{v['height']}", "fps": v["r_frame_rate"], "video": v["codec_name"],
                      "audio": au["codec_name"], "duration_s": round(float(probe["format"]["duration"]), 3), "frames": int(v.get("nb_frames", n)),
                      "lufs": lufs, "true_peak_dbfs": tp, "music_start_s": start, "silent": not a.masters}))


if __name__ == "__main__":
    main()
