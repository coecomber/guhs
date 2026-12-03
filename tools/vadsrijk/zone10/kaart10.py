"""Zone 10 + 11: a top-down map of the WRITTEN tiles (texture colours, hill shading, water by depth: the wiki map's look),
with the halls, gates and ring walls named. python tools/vadsrijk/zone10/kaart10.py <out.png> [--kaal]"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "zone11"))
sys.path.insert(0, os.path.join(ROOT, "tools", "wiki_site", "vadsrijk"))
sys.path.insert(0, os.path.join(ROOT, "tools", "wiki_site"))
sys.path.insert(0, os.path.join(ROOT, "tools"))
import basis10 as BA  # noqa: E402
import vorm10 as V  # noqa: E402
import vorm11 as V11  # noqa: E402
from wiki_site.vadsrijk import kaart as K  # noqa: E402


def main():
    uit = sys.argv[1]
    bron = K.Bronnen()
    nx, nz = BA.NX, BA.NZ
    rgb = np.zeros((nz, nx, 3), np.float32)
    hoog = np.zeros((nz, nx), np.float32)
    diep = np.zeros((nz, nx), np.float32)
    vol = np.zeros((nz, nx), bool)
    for tx in range(BA.TX0, BA.TX1 + 1):
        for tz in range(BA.TZ0, BA.TZ1 + 1):
            p = os.path.join(BA.TEGELS, f"t_{tx}_{tz}.nbt")
            j, i = (tz - BA.TZ0) * 64, (tx - BA.TX0) * 64
            if not os.path.exists(p):
                diep[j:j + 64, i:i + 64] = 14
                vol[j:j + 64, i:i + 64] = True
                hoog[j:j + 64, i:i + 64] = 62
                continue
            r, h, d, v = K.lees_tegel(p, bron)
            rgb[j:j + 64, i:i + 64], hoog[j:j + 64, i:i + 64], diep[j:j + 64, i:i + 64], vol[j:j + 64, i:i + 64] = r, h, d, v
    img = K.kleuren(rgb, hoog, diep, vol)
    I = Image.fromarray(img).convert("RGB")
    if "--kaal" not in sys.argv:
        d = ImageDraw.Draw(I)
        try:
            f = ImageFont.truetype("arial.ttf", 22)
            fk = ImageFont.truetype("arial.ttf", 16)
        except OSError:
            f = fk = ImageFont.load_default()

        def p(x, z):
            return x - BA.X0, z - BA.Z0
        for h in V.HALLEN:
            d.text(p(h["x"] - 40, h["z"] - 10), h["n"], fill=(255, 235, 120), font=f, stroke_width=2, stroke_fill=(0, 0, 0))
        for n, (x, z) in (("ingang (5179,-2277) y76", (V.INGANG["x"], V.INGANG["z"])), ("De Grenspoort (5653,-2926) y90", (V.UITGANG["x"], V.UITGANG["z"])),
                          ("De Uitmond", V.DE_UITMOND), ("Schacht 13", (V.GEHEIM["x"], V.GEHEIM["z"])), ("Lichtschacht / De Platte Top", V.lichtschacht()),
                          ("De Lege Schaal", V11.C)):
            q = p(x, z)
            d.ellipse([q[0] - 7, q[1] - 7, q[0] + 7, q[1] + 7], outline=(255, 60, 60), width=3)
            d.text((q[0] + 10, q[1] - 8), n, fill=(255, 255, 255), font=fk, stroke_width=2, stroke_fill=(0, 0, 0))
        for n in (1, 2, 3, 4):
            (x, z), th = V11.poort(n) if n < 4 else (V11.P(137, 228), 228)
            q = p(x, z)
            d.text((q[0] + 8, q[1]), V11.RINGEN[n - 1][1], fill=(200, 220, 255), font=fk, stroke_width=2, stroke_fill=(0, 0, 0))
    I.save(uit)
    print("kaart10", uit, I.size)


if __name__ == "__main__":
    main()
