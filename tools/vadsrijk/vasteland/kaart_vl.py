"""Top-down check image of Het Grote Vasteland from the REAL tiles (mainland + zone 6 + zone 7), 1 px = 2 blocks.

Reads every tile in the mainland box with the tile reader the overview map uses (audit/tegellezer.py, one tile at a time), colours
the top block like guhs1100-avontuur/wereldkaart/_bron/vadsrijk_overzicht.py (its kleur() when that script is there), adds
hill shading, a 512-block grid and the zone names.

Run from the project root:  python tools/vadsrijk/vasteland/kaart_vl.py [uit.png]
  default: guhs1100-avontuur/wereldkaart/vasteland_ingame_check.png
"""
import os
import sys
import time

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "audit"))
import plan_vl as PL  # noqa: E402
import tegellezer as L  # noqa: E402

WK = r"C:\Users\Juiced\Documents\MineScapeStory\guhs1100-avontuur\wereldkaart"
MAP = os.path.join(VR, "..", "..", "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
X0, Z0, X1, Z1 = 3136, -4352, 7232, 320
T, S = 64, 2
ZEE = (78, 132, 196)
NEGEER = {"air", "cave_air", "void_air", "barrier", "light", "structure_void", "jigsaw"}
try:
    sys.path.insert(0, os.path.join(WK, "_bron"))
    import vadsrijk_overzicht as VO   # noqa: E402

    def kleur(n):
        return VO.kleur(n)
except Exception:   # (the design folder is not there)
    def kleur(n):
        k = n.split(":")[-1]
        if "water" in k:
            return ZEE
        if k == "grass_block":
            return (126, 184, 92)
        if "sand" in k:
            return (236, 200, 180) if "roze" in k else (226, 212, 160)
        if "snow" in k:
            return (240, 240, 246)
        if "leaves" in k:
            return (74, 134, 58)
        return (140, 136, 130)


def main(uit=None):
    t0 = time.time()
    uit = uit or os.path.join(WK, "vasteland_ingame_check.png")
    W, H = (X1 - X0) // S, (Z1 - Z0) // S
    rgb = np.zeros((H, W, 3), np.float32)
    rgb[:] = ZEE
    hoog = np.full((H, W), 62, np.float32)
    cache = {}
    n = 0
    for tx in range(X0 // T, X1 // T):
        for tz in range(Z0 // T, Z1 // T):
            pad = os.path.join(MAP, f"t_{tx}_{tz}.nbt")
            if not os.path.exists(pad):
                continue
            pal, (xs, ys, zs, st) = L.lees(pad)
            basis = [p.split("[")[0] for p in pal]
            for b in basis:
                if b not in cache:
                    cache[b] = kleur(b)
            lut = np.array([cache[b] for b in basis] + [(0, 0, 0)], np.float32)
            ok = np.array([b.split(":")[-1] not in NEGEER for b in basis] + [False])[st]
            xs, ys, zs, st = xs[ok], ys[ok], zs[ok], st[ok]
            o = np.argsort(ys, kind="stable")
            h = np.full((T, T), -1, np.int32)
            b = np.full((T, T), len(basis), np.int32)
            h[zs[o], xs[o]] = ys[o]
            b[zs[o], xs[o]] = st[o]
            c = lut[b].reshape(T // S, S, T // S, S, 3).mean((1, 3))
            hh = np.where(h < 0, 62, h).reshape(T // S, S, T // S, S).max((1, 3))
            sz, sx = (tz * T - Z0) // S, (tx * T - X0) // S
            rgb[sz:sz + T // S, sx:sx + T // S] = c
            hoog[sz:sz + T // S, sx:sx + T // S] = hh
            n += 1
    gz, gx = np.gradient(np.clip(hoog, 40, 300))
    licht = np.clip(1 + (-gx * 0.5 - gz * 0.7) * 0.06, 0.55, 1.35)
    rgb = rgb * licht[..., None]
    img = Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(img)
    try:
        f = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 26)
        fk = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 15)
    except OSError:
        f = fk = ImageFont.load_default()
    for x in range((X0 // 512 + 1) * 512, X1, 512):
        d.line([((x - X0) / S, 0), ((x - X0) / S, H)], fill=(255, 255, 255), width=1)
        d.text(((x - X0) / S + 3, 3), f"x {x}", font=fk, fill=(255, 255, 255))
    for z in range((Z0 // 512 + 1) * 512, Z1, 512):
        d.line([(0, (z - Z0) / S), (W, (z - Z0) / S)], fill=(255, 255, 255), width=1)
        d.text((3, (z - Z0) / S + 3), f"z {z}", font=fk, fill=(255, 255, 255))
    namen = [("6 Het Zijdeland", 3600, -800), ("7 Vadswatt", 3700, -2100), ("Het Verborgen Paradijs", 4800, -1400),
             ("A Kieszone A", 5050, -480), ("B Kieszone B", 5350, -2280), ("C Kieszone C", 4950, -3200), ("S Kleine zone", 5850, -1250),
             ("K Keizerzone", 6100, -3150), ("niemandsland", 3700, -1480), ("De Vadsstroom", 4600, -2380)]
    for t, x, z in namen:
        p = ((x - X0) / S, (z - Z0) / S)
        d.text(p, t, font=f, fill=(255, 255, 255), stroke_width=3, stroke_fill=(30, 24, 40))
    d.text((20, H - 60), f"Het Grote Vasteland - echte tegels ({n}), 1 px = {S} blokken", font=f, fill=(255, 236, 200),
           stroke_width=3, stroke_fill=(30, 24, 40))
    img.save(uit, optimize=True)
    print(f"{uit}: {W}x{H}, {n} tegels ({time.time() - t0:.0f} s)")


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else None)
