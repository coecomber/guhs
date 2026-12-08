"""Zone 11 land: a top-down map of the WRITTEN tiles (texture colours, hill shading, water by depth: the wiki map's look) with the
places, gates and plots named. Also a vertical cut.

python tools/vadsrijk/zone11/kaart11.py <out.png> [--box x1,z1,x2,z2] [--map tiles] [--kaal] [--schaal s]
python tools/vadsrijk/zone11/kaart11.py <out.png> --snede x1,z1,x2,z2[,y1,y2] [--map tiles]    (a vertical cut along a line)
"""
import argparse
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
for p in (HIER, os.path.join(VR, "zone10"), os.path.join(VR, "audit"), os.path.join(ROOT, "tools", "wiki_site", "vadsrijk"),
          os.path.join(ROOT, "tools", "wiki_site"), os.path.join(ROOT, "tools")):
    sys.path.insert(0, p)
import basis10 as BA  # noqa: E402
import vorm11 as V  # noqa: E402
import lay11 as L  # noqa: E402


def kaart(uit, box, tegels, kaal, schaal):
    from wiki_site.vadsrijk import kaart as K
    bron = K.Bronnen()
    x1, z1, x2, z2 = box
    tx0, tx1, tz0, tz1 = x1 // 64, (x2 - 1) // 64, z1 // 64, (z2 - 1) // 64
    nx, nz = (tx1 - tx0 + 1) * 64, (tz1 - tz0 + 1) * 64
    rgb = np.zeros((nz, nx, 3), np.float32)
    hoog = np.zeros((nz, nx), np.float32)
    diep = np.zeros((nz, nx), np.float32)
    vol = np.zeros((nz, nx), bool)
    for tx in range(tx0, tx1 + 1):
        for tz in range(tz0, tz1 + 1):
            p = os.path.join(tegels, f"t_{tx}_{tz}.nbt")
            if not os.path.exists(p):
                p = os.path.join(BA.TEGELS, f"t_{tx}_{tz}.nbt")
            j, i = (tz - tz0) * 64, (tx - tx0) * 64
            if not os.path.exists(p):
                diep[j:j + 64, i:i + 64], vol[j:j + 64, i:i + 64], hoog[j:j + 64, i:i + 64] = 14, True, 62
                continue
            r, h, d, v = K.lees_tegel(p, bron)
            rgb[j:j + 64, i:i + 64], hoog[j:j + 64, i:i + 64], diep[j:j + 64, i:i + 64], vol[j:j + 64, i:i + 64] = r, h, d, v
    img = K.kleuren(rgb, hoog, diep, vol)
    I = Image.fromarray(img).convert("RGB")
    ox, oz = tx0 * 64, tz0 * 64
    I = I.crop((x1 - ox, z1 - oz, x2 - ox, z2 - oz))
    if schaal != 1:
        I = I.resize((int(I.size[0] * schaal), int(I.size[1] * schaal)), Image.LANCZOS)
    if not kaal:
        d = ImageDraw.Draw(I)
        try:
            f = ImageFont.truetype("arial.ttf", max(11, int(15 * schaal ** .3)))
        except OSError:
            f = ImageFont.load_default()

        def p(x, z):
            return (x - x1) * schaal, (z - z1) * schaal

        def zet(x, z, t, kl=(255, 255, 255)):
            q = p(x, z)
            if 0 <= q[0] < I.size[0] and 0 <= q[1] < I.size[1]:
                d.ellipse([q[0] - 4, q[1] - 4, q[0] + 4, q[1] + 4], outline=(255, 60, 60), width=2)
                d.text((q[0] + 6, q[1] - 7), t, fill=kl, font=f, stroke_width=2, stroke_fill=(0, 0, 0))
        for (_, n, x, z, *_r) in L.DORPEN:
            zet(x, z, n)
        for (_, n, x, z, R) in L.GORDEL + L.STAD:
            zet(x, z, n, (220, 230, 255))
        for n in (1, 2, 3, 4):
            (x, z), th = V.poort(n)
            zet(x, z, V.RINGEN[n - 1][1], (255, 220, 120))
        for (nm, x, z) in (("Kaarskelder", L.KAARSKELDER["x"], L.KAARSKELDER["z"]), ("Kamp Laatste Tree", *L.LAATSTE_TREE[2:4]),
                           ("De Vingerwacht", *L.VINGERWACHT[2:4]), ("De Kleurkelder", *L.KLEURKELDER[2:4]), ("De Lege Schaal", *V.C),
                           ("De Rietkop", *L.RIETKOP[:2]), ("Kudde", *L.KUDDE[:2])):
            zet(x, z, nm, (255, 200, 200))
    I.save(uit)
    print("kaart11", uit, I.size)


def snede(uit, lijn, tegels):
    import tegellezer as TL
    from wiki_site.vadsrijk import kaart as K
    bron = K.Bronnen()
    x1, z1, x2, z2 = lijn[:4]
    y1, y2 = (lijn[4], lijn[5]) if len(lijn) > 5 else (40, 320)
    n = int(max(abs(x2 - x1), abs(z2 - z1)))
    xs = np.round(np.linspace(x1, x2, n)).astype(int)
    zs = np.round(np.linspace(z1, z2, n)).astype(int)
    img = np.full((y2 - y1, n, 3), (200, 215, 235), np.uint8)
    cache = {}
    for k in range(n):
        t = (xs[k] // 64, zs[k] // 64)
        if t not in cache:
            p = os.path.join(tegels, f"t_{t[0]}_{t[1]}.nbt")
            if not os.path.exists(p):
                p = os.path.join(BA.TEGELS, f"t_{t[0]}_{t[1]}.nbt")
            cache[t] = TL.lees(p) if os.path.exists(p) else None
        q = cache[t]
        if q is None:
            continue
        pal, (bx, by, bz, st) = q
        m = (bx == xs[k] % 64) & (bz == zs[k] % 64)
        for y, s in zip(by[m], st[m]):
            if y1 <= y < y2:
                c = bron.kleur(pal[s]) if hasattr(bron, "kleur") else None
                if c is None:
                    nm = pal[s]
                    c = (60, 90, 200) if "water" in nm else (90, 90, 95) if "deepslate" in nm or "blackstone" in nm else \
                        (110, 150, 80) if "grass" in nm else (150, 150, 150)
                img[y2 - 1 - y, k] = np.array(c[:3], np.uint8)
    Image.fromarray(img).save(uit)
    print("snede", uit, img.shape)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("uit")
    ap.add_argument("--box", default="5440,-4060,6880,-2440")
    ap.add_argument("--map", default=BA.TEGELS)
    ap.add_argument("--kaal", action="store_true")
    ap.add_argument("--schaal", type=float, default=1.0)
    ap.add_argument("--snede", default="")
    a = ap.parse_args()
    if a.snede:
        snede(a.uit, [int(v) for v in a.snede.split(",")], a.map)
    else:
        kaart(a.uit, [int(v) for v in a.box.split(",")], a.map, a.kaal, a.schaal)


if __name__ == "__main__":
    main()
