# Ganzkörper-Bären fürs Weihnachtsmotiv: zuschneiden, verkleinern, Loecher schliessen, Tuschekontur, WebP
# Aufruf: python3 -I figuren.py <quelle> <ziel.webp> [kappe]     ('kappe' = Neonkappe des Elferrats in Wappenfarben)
import sys, numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage as ndi
Image.MAX_IMAGE_PIXELS = None
src, dst, cap = sys.argv[1], sys.argv[2], 'kappe' in sys.argv[3:]
HT, PX = 1300, 4
im = Image.open(src).convert('RGBA')
im = im.crop(im.getchannel('A').point(lambda v: 255 if v > 20 else 0).getbbox())
a = np.asarray(im).copy()
if cap:
    h = int(a.shape[0] * .24); rgb = a[:h, :, :3].astype(np.float32)
    S = np.array([[254, 0, 0], [1, 102, 255], [255, 255, 1], [194, 210, 23], [255, 255, 255], [254, 236, 38]], np.float32)
    T = np.array([[208, 30, 28], [32, 56, 178], [250, 194, 44], [30, 20, 18], [250, 244, 232], [250, 194, 44]], np.float32)
    d = np.linalg.norm(rgb[:, :, None] - S[None, None], axis=3)
    core = (d.min(2) < 40); idx = d.argmin(2); out = rgb.copy(); out[core] = T[idx[core]]
    edge = ndi.binary_dilation(core & (idx != 4), iterations=6) & ~core
    p = rgb[edge]; best = np.full(len(p), 1e9, np.float32); res = p.copy()
    for i in range(len(S)):
        for j in range(i + 1, len(S)):
            v = S[i] - S[j]; t = np.clip(((p - S[j]) @ v) / (v @ v), 0, 1)[:, None]
            r = np.linalg.norm(p - (t * S[i] + (1 - t) * S[j]), axis=1); b = r < best
            best[b] = r[b]; res[b] = (t * T[i] + (1 - t) * T[j])[b]
    ok = best < 40; q = out[edge]; q[ok] = res[ok]; out[edge] = q
    a[:h, :, :3] = np.clip(out, 0, 255).astype(np.uint8)
# premultiplied verkleinern, damit keine Farbsaeume aus dem transparenten Bereich entstehen
f = a.astype(np.float32); f[:, :, :3] *= f[:, :, 3:] / 255
w = round(im.width * HT / im.height)
ch = [np.asarray(Image.fromarray(f[:, :, i]).resize((w, HT), Image.LANCZOS)) for i in range(4)]
al = np.clip(ch[3], 0, 255); rgb = np.stack([np.clip(c * 255 / np.maximum(al, 1), 0, 255) for c in ch[:3]], 2)
m = PX + 4
g = np.zeros((HT + 2 * m, w + 2 * m, 4), np.uint8); g[m:-m, m:-m, :3] = rgb; g[m:-m, m:-m, 3] = al
solid = g[:, :, 3] > 128
lab, n = ndi.label(solid); sz = ndi.sum(solid, lab, range(1, n + 1))
keep = np.isin(lab, 1 + np.flatnonzero(sz > .004 * solid.sum()))          # lose Reste entfernen
near = ndi.binary_dilation(keep, iterations=3); g[~near, 3] = 0
hl, hn = ndi.label(~keep); hs = ndi.sum(~keep, hl, range(1, hn + 1))
small = np.isin(hl, 1 + np.flatnonzero(hs < 700))                          # kleine Freistell-Loecher schliessen
yy, xx = np.ogrid[-PX:PX + 1, -PX:PX + 1]
grown = ndi.binary_dilation(keep, structure=xx * xx + yy * yy <= PX * PX) | small
ink = Image.new('RGBA', (g.shape[1], g.shape[0]), (30, 20, 18, 255))
ink.putalpha(Image.fromarray((grown * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(.8)))
ink.alpha_composite(Image.fromarray(g)); ink.save(dst, quality=92, method=6)
print(dst.split('/')[-1], ink.size)
