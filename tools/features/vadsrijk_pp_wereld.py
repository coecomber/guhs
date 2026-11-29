"""
Het Piep Paradijs, slice "wereld": the few zone-only deco blocks of the Paradise (guhs:pp_*, Java
feature/vadsrijk/piep/wereld/PpBlokken). No items, no loot, no recipes: they only exist in the map.

  pp_<kleur>_muizen_deur a REAL two-high door drawn as a round mouse door (2.4 blocks wide, with a frame); open = two half leaves
  pp_muizendeurtje       the decorative round door of a root hole (facing, kleur 0..5)
  pp_rondraam            a round window on a wall (facing, bak = with a flower box)
  pp_hangmat             hammock pieces (facing, deel eind/midden, kleur 0/1)
  pp_lint                a wish ribbon hanging from a branch (kleur 0..4, eind)
  pp_lantaarntje         a little lantern (vorm 0 mouse ears, 1 teapot, 2 flower, 3 shell); pp_lampjessnoer a string of lights (axis);
  pp_lelielampje         a floating water lily with a light (118: the paths at night)
  pp_waterval            a falling-water sheet: see-through, no collision, not a fluid (nobody swims up a waterfall)

Models, textures, blockstates, nl + en_us lang (the same Dutch). Standalone (project root): python tools/features/vadsrijk_pp_wereld.py
"""
import json
import math
import os

from PIL import Image

RES = os.path.join("src", "main", "resources")
A = os.path.join(RES, "assets", "guhs")
TEX = os.path.join(A, "textures", "block", "piep")
MD = os.path.join(A, "models", "block", "piep")
BS = os.path.join(A, "blockstates")

DEUR = {"roze": (236, 120, 150), "blauw": (120, 180, 230), "geel": (246, 200, 100), "groen": (150, 204, 124), "paars": (190, 150, 232),
        "oranje": (242, 156, 112)}
LINT = [(255, 120, 170), (255, 228, 120), (150, 210, 255), (200, 160, 250), (255, 255, 255)]
NAMEN = {"pp_muizendeurtje": "Muizendeurtje", "pp_rondraam": "Rond raampje", "pp_hangmat": "Hangmat", "pp_lint": "Wenslint",
         "pp_waterval": "Waterval", "pp_lantaarntje": "Muizenlantaarntje", "pp_lampjessnoer": "Lampjessnoer", "pp_lelielampje": "Lelielampje"}


def _w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=1, ensure_ascii=False)
        f.write("\n")


# ------------------------------------------------------------------------------------------------ textures
def _rng(x, y, s=0):
    h = (x * 374761393 + y * 668265263 + s * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65536.0


def _kl(c, f):
    return tuple(max(0, min(255, int(q * f))) for q in c)


def _tex(naam, fn, h=16, alpha=False):
    os.makedirs(TEX, exist_ok=True)
    im = Image.new("RGBA", (16, h))
    for y in range(h):
        for x in range(16):
            c = fn(x, y)
            im.putpixel((x, y), tuple(c) if len(c) == 4 else (*c, 255))
    im.save(os.path.join(TEX, naam + ".png"))


def texturen():
    for s, (n, c) in enumerate(DEUR.items()):
        _tex("deur_" + n, lambda x, y, c=c, s=s: _kl(c, 0.74 if x % 5 == 4 else (0.94 + 0.1 * _rng(x // 5, y // 3, s) + (0.05 if x % 5 == 0 else 0))))
    creme = (240, 206, 150)
    _tex("lijst", lambda x, y: _kl(creme, 0.95 + 0.07 * _rng(x // 2, y // 2, 5)))
    hout = (200, 150, 104)
    _tex("lijst_hout", lambda x, y: _kl(hout, 0.9 + 0.16 * _rng(x, y // 3, 6)))
    _tex("knop", lambda x, y: _kl((250, 206, 90), 1.05 - 0.02 * (x + y) % 5 * 0.1))
    _tex("ruit", lambda x, y: (214, 240, 255) if (x + y) % 11 in (0, 1) else _kl((170, 216, 246), 0.97 + 0.05 * _rng(x // 3, y // 3, 8)))
    _tex("bak", lambda x, y: _kl((214, 150, 130), 0.9 + 0.14 * _rng(x // 4, y // 2, 9)))
    _tex("bloempjes", lambda x, y: [(250, 130, 170), (255, 226, 110), (190, 160, 246), (255, 255, 255)][int(_rng(x // 2, y // 2, 10) * 4)])
    _tex("bladgroen", lambda x, y: _kl((128, 196, 110), 0.88 + 0.2 * _rng(x, y, 11)))
    for k, (a, b) in enumerate((((250, 176, 206), (255, 246, 238)), ((170, 214, 250), (255, 246, 238)))):
        _tex(f"hangmat_{k}", lambda x, y, a=a, b=b: _kl(a if (x // 2) % 2 else b, 0.96 + 0.06 * _rng(x, y, 12)))
    _tex("touw", lambda x, y: _kl((222, 196, 150), 0.85 + 0.2 * ((x + y) % 3 == 0)))
    for k, c in enumerate(LINT):
        _tex(f"lint_{k}", lambda x, y, c=c: _kl(c, 1.0 - 0.10 * (x % 4 == 3) - 0.05 * _rng(x, y // 3, 13)))

    # the night lights
    _tex("glas_warm", lambda x, y: (255, 244, 200) if (x + y) % 7 == 0 else _kl((255, 222, 150), 0.97 + 0.06 * _rng(x // 2, y // 2, 31)))
    _tex("glas_roze", lambda x, y: (255, 238, 246) if (x + y) % 7 == 0 else _kl((255, 190, 216), 0.97 + 0.06 * _rng(x // 2, y // 2, 32)))
    _tex("muisgrijs", lambda x, y: _kl((176, 170, 190), 0.94 + 0.1 * _rng(x, y, 33)))
    _tex("porselein", lambda x, y: (246, 150, 180) if (x // 2 + y // 2) % 5 == 0 else _kl((252, 244, 244), 0.97 + 0.04 * _rng(x, y, 34)))
    _tex("blad_roze", lambda x, y: _kl((248, 150, 196), 0.9 + 0.16 * _rng(x // 2, y // 2, 35)))
    _tex("parel", lambda x, y: _kl((240, 226, 246), 0.95 + 0.07 * _rng(x // 2, y // 3, 36)))
    for k, c in enumerate(((255, 170, 200), (255, 226, 130), (176, 236, 210), (200, 180, 255))):
        _tex(f"bolletje_{k}", lambda x, y, c=c: _kl(c, 1.0 + 0.04 * ((x + y) % 2)))
    # the waterfall: 16 frames of streaks that fall 1 px per frame (a seamless loop of 16)
    def waterval(schuim):
        n = 16
        im = Image.new("RGBA", (16, 16 * n))
        baan = [_rng(x, 1, 20 + schuim) for x in range(16)]
        for f in range(n):
            for y in range(16):
                for x in range(16):
                    yy = (y - f) % 16
                    v = 0.5 * _rng(x // 2, ((yy + int(baan[x // 2] * 16)) % 16) // 4, 21) + 0.5 * _rng(x, ((yy + int(baan[x] * 16)) % 16) // 3, 22)
                    wit = v > (0.50 if schuim else 0.68)
                    c = (246, 252, 255, 225) if wit else (168 + int(40 * v), 222 + int(16 * v), 246, 205 if schuim else 178)
                    im.putpixel((x, f * 16 + y), c)
        naam = "waterval_voet" if schuim else "waterval"
        im.save(os.path.join(TEX, naam + ".png"))
        _w(os.path.join(TEX, naam + ".png.mcmeta"), {"animation": {"frametime": 1}})
    waterval(0)
    waterval(1)


# ------------------------------------------------------------------------------------------------ models
def _uvpaar(a, b):
    q = math.floor(a / 16) * 16
    a, b = a - q, b - q
    return max(0, min(16, a)), max(0, min(16, b))


def doos(f, t, tex, zijden="nsewud"):
    """A box with uv from its own position (mod 16; keep boxes within one 16 px cell per axis)."""
    f = [round(v, 3) for v in f]
    t = [round(v, 3) for v in t]
    x0, x1 = _uvpaar(f[0], t[0])
    y0, y1 = _uvpaar(f[1], t[1])
    z0, z1 = _uvpaar(f[2], t[2])
    uv = {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0],
          "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0], "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}
    naam = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}
    return {"from": f, "to": t, "faces": {naam[q]: {"uv": [round(v, 3) for v in uv[naam[q]]], "texture": "#" + tex} for q in zijden}}


def stukken(a, b):
    """Split [a, b] at multiples of 16."""
    uit, p = [], a
    while p < b - 1e-6:
        q = min(b, (math.floor(p / 16) + 1) * 16)
        uit.append((p, q))
        p = q
    return uit


def schijf(cy, cz, r, x0, x1, tex, stap=2.0, r_in=None, ymin=-99.0, links=True, rechts=True):
    """A disc in the y/z plane (thickness x0..x1) as strips; r_in = a ring. y relative to the model."""
    els = []
    y = cy - r
    while y < cy + r - 1e-6:
        y1 = min(y + stap, cy + r)
        ym = (y + y1) / 2
        w = math.sqrt(max(0.0, r * r - (ym - cy) ** 2))
        if y1 > ymin and w > 0.4:
            ya = max(y, ymin)
            delen = [(cz - w, cz + w)]
            if r_in is not None and abs(ym - cy) < r_in:
                wi = math.sqrt(r_in * r_in - (ym - cy) ** 2)
                delen = [(cz - w, cz - wi), (cz + wi, cz + w)]
            for a, b in delen:
                for z0, z1 in stukken(a, b):
                    for yy0, yy1 in stukken(ya, y1):
                        els.append(doos((x0, yy0, z0), (x1, yy1, z1), tex))
        y = y1
    return els


def schrijf(naam, els, texturen_, translucent=()):
    tex = {k: f"guhs:block/piep/{v}" for k, v in texturen_.items()}
    for k in translucent:
        tex[k] = {"sprite": tex[k], "force_translucent": True}
    tex["particle"] = f"guhs:block/piep/{next(iter(texturen_.values()))}"
    _w(os.path.join(MD, naam + ".json"), {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": tex, "elements": els})


def draai_xz(els):
    """Authored in the y/z plane with the front at -x -> the same with the front at -z (facing north): (x, z) -> (16 - z, x)."""
    uit = []
    ruil = {"west": "north", "east": "south", "north": "east", "south": "west", "up": "up", "down": "down"}
    for e in els:
        f, t = e["from"], e["to"]
        uit.append({"from": [round(16 - t[2], 3), f[1], f[0]], "to": [round(16 - f[2], 3), t[1], t[0]],
                    "faces": {ruil[k]: v for k, v in e["faces"].items()}})
    return uit


def modellen():
    # ---- the round door (authored facing east: the inside is +x, the front at x = 0); everything in the UPPER half's model
    cy, R, RL = 20 - 16, 19.0, 22.0
    lijst = schijf(cy, 8, RL, -1.2, 1.0, "lijst", r_in=R - 0.4, ymin=-16)
    for n in DEUR:
        dicht = schijf(cy, 8, R, -0.2, 2.2, "deur", ymin=-16)
        dicht += schijf(cy + 7, 8, 5.6, -0.9, 0.2, "lijst", stap=1.5, r_in=4.2)
        dicht += schijf(cy + 7, 8, 4.3, -0.6, 0.2, "ruit", stap=1.5)
        dicht += [doos((-1.6, cy - 1.5, 20.5), (0, cy + 1.0, 23), "knop")]
        schrijf(f"muizendeur_{n}_dicht", lijst + dicht, {"deur": "deur_" + n, "lijst": "lijst", "ruit": "ruit", "knop": "knop"})
        els = list(lijst)
        k = 15.6 / R
        y = cy - R
        while y < cy + R - 1e-6:
            y1 = min(y + 2, cy + R)
            w = math.sqrt(max(0.0, R * R - ((y + y1) / 2 - cy) ** 2))
            if y1 > -16 and w > 0.5:
                x0, x1 = -R * k, -(R - w) * k
                for yy0, yy1 in stukken(max(y, -16), y1):
                    els.append(doos((x0, yy0, 8 - R - 1.0), (x1, yy1, 8 - R + 1.2), "deur"))
                    els.append(doos((x0, yy0, 8 + R - 1.2), (x1, yy1, 8 + R + 1.0), "deur"))
            y = y1
        schrijf(f"muizendeur_{n}_open", els, {"deur": "deur_" + n, "lijst": "lijst"})
        # the decorative one (one block, centre 15.5 px up), front at z = 16 side = attached to the wall behind (south)
        d = schijf(15.5, 8, 16.0, 12.6, 14.4, "lijst_hout", r_in=13.4, ymin=0)
        d += schijf(15.5, 8, 13.8, 13.4, 16, "deur", ymin=0)
        d += schijf(20.5, 8, 4.4, 12.8, 13.6, "lijst_hout", stap=1.5, r_in=3.2)
        d += schijf(20.5, 8, 3.3, 13.0, 13.6, "ruit", stap=1.5)
        d += [doos((12, 14.5, 16.5), (13.5, 16.5, 18.5), "knop")]
        schrijf(f"muizendeurtje_{n}", draai_xz(d), {"deur": "deur_" + n, "lijst_hout": "lijst_hout", "ruit": "ruit", "knop": "knop"})
    # ---- the round window (authored facing north, on the wall at z = 16)
    r = schijf(8, 8, 13.0, 13.8, 15.2, "lijst", r_in=10.6)
    r += schijf(8, 8, 10.9, 14.6, 16, "ruit")
    r += [doos((13.9, 0 - 2.8, 7.2), (14.7, 0, 8.8), "lijst"), doos((13.9, 0, 7.2), (14.7, 16, 8.8), "lijst"), doos((13.9, 16, 7.2), (14.7, 18.8, 8.8), "lijst")]
    r += [doos((13.9, 7.2, -2.8), (14.7, 8.8, 0), "lijst"), doos((13.9, 7.2, 0), (14.7, 8.8, 16), "lijst"), doos((13.9, 7.2, 16), (14.7, 8.8, 18.8), "lijst")]
    bak = []
    for z0, z1 in stukken(-2, 18):
        bak.append(doos((9.5, -9, z0), (16, -5, z1), "bak"))
        bak.append(doos((10, -5, z0), (15.5, -4, z1), "bladgroen"))
    for i, z in enumerate((-1, 3.5, 8, 12.5)):
        bak.append(doos((11 + (i % 2) * 1.6, -4, z), (13.4 + (i % 2) * 1.6, -1.5 - (i % 2), z + 2.4), "bloempjes"))
    bak.append(doos((11.5, -4, 16), (13.5, -2, 18), "bloempjes"))
    schrijf("rondraam", draai_xz(r), {"lijst": "lijst", "ruit": "ruit"})
    schrijf("rondraam_bak", draai_xz(r + bak), {"lijst": "lijst", "ruit": "ruit", "bak": "bak", "bladgroen": "bladgroen", "bloempjes": "bloempjes"})
    # ---- the hammock (authored facing east: an end's rope at x = 0, the middle at +x)
    for k in range(2):
        mid = [doos((0, 2, 2), (16, 3, 14), "doek"), doos((0, 3, 1), (16, 4.2, 2), "doek"), doos((0, 3, 14), (16, 4.2, 15), "doek")]
        eind = [doos((x, 1.1 + (3 - j) * 2.0, 2 + (3 - j) * 0.8), (x + 4, 3.2 + (3 - j) * 2.0, 14 - (3 - j) * 0.8), "doek")
                for j, x in enumerate((0, 4, 8, 12))]
        eind += [doos((0, 8.4 + 1.2, 6), (3, 10.6, 10), "touw"), doos((-16, 10.6, 7.2), (0, 11.8, 8.8), "touw")]
        schrijf(f"hangmat_midden_{k}", mid, {"doek": f"hangmat_{k}"})
        schrijf(f"hangmat_eind_{k}", eind, {"doek": f"hangmat_{k}", "touw": "touw"})
    # ---- the ribbon
    for k in range(5):
        schrijf(f"lint_{k}", [doos((7, 0, 7.8), (9, 16, 8.2), "lint")], {"lint": f"lint_{k}"})
        schrijf(f"lint_eind_{k}", [doos((7, 6, 7.8), (9, 16, 8.2), "lint"), doos((6, 2, 7.8), (10, 6, 8.2), "lint"), doos((5.5, 0, 7.8), (7.5, 2, 8.2), "lint"),
                                   doos((8.5, 0, 7.8), (10.5, 2, 8.2), "lint")], {"lint": f"lint_{k}"})
    # ---- the night lights
    def licht(els):
        for e in els:
            e["light_emission"] = 15
        return els
    w = {"warm": "glas_warm", "roze": "glas_roze", "muis": "muisgrijs", "lijst": "lijst", "hout": "lijst_hout", "wit": "porselein", "blad": "blad_roze",
         "parel": "parel", "groen": "bladgroen", "knop": "knop"}

    def kies(*n):
        return {k: w[k] for k in n}
    muis = [doos((4, 0, 4), (12, 1, 12), "muis"), doos((4.5, 9, 4.5), (11.5, 10.5, 11.5), "muis")] + licht([doos((5, 1, 5), (11, 9, 11), "warm")])
    for a in (4, 11):
        muis += [doos((a, 1, 4.2), (a + 1, 9, 5), "muis"), doos((a, 1, 11), (a + 1, 9, 11.8), "muis")]
    for a in (2.2, 9.2):
        muis += [doos((a + 0.6, 10, 7.2), (a + 4, 15, 8.8), "muis"), doos((a, 10.8, 7.2), (a + 4.6, 14.2, 8.8), "muis"),
                 doos((a + 1.2, 11.2, 7.0), (a + 3.4, 13.8, 9.0), "roze")]
    schrijf("lantaarntje_0", muis, kies("muis", "warm", "roze"))
    pot = licht([doos((3.5, 1, 3.5), (12.5, 8, 12.5), "warm")]) + [doos((4.5, 0, 4.5), (11.5, 1, 11.5), "wit"), doos((3.2, 3.4, 3.2), (12.8, 5, 12.8), "wit"),
           doos((4.5, 8, 4.5), (11.5, 9.5, 11.5), "wit"), doos((7, 9.5, 7), (9, 11.5, 9), "knop"), doos((12.5, 3, 7), (14, 5, 9), "wit"),
           doos((14, 4.5, 7), (15.5, 8, 9), "wit"), doos((1, 2.6, 7.2), (3.5, 3.8, 8.8), "wit"), doos((1, 3.8, 7.2), (2.2, 6.6, 8.8), "wit"),
           doos((1, 6.4, 7.2), (3.5, 7.6, 8.8), "wit")]
    schrijf("lantaarntje_1", pot, kies("wit", "warm", "knop"))
    bl = licht([doos((5.5, 2, 5.5), (10.5, 8, 10.5), "warm")]) + [doos((7, 0, 7), (9, 2, 9), "groen")]
    for (x0, z0, x1, z1) in ((2.5, 5, 5.5, 11), (10.5, 5, 13.5, 11), (5, 2.5, 11, 5.5), (5, 10.5, 11, 13.5)):
        bl += [doos((x0, 2, z0), (x1, 4, z1), "blad")]
    for (x0, z0, x1, z1) in ((1.5, 6, 3, 10), (13, 6, 14.5, 10), (6, 1.5, 10, 3), (6, 13, 10, 14.5)):
        bl += [doos((x0, 3.5, z0), (x1, 8.5, z1), "blad")]
    schrijf("lantaarntje_2", bl, kies("blad", "warm", "groen"))
    sch = licht([doos((5.5, 2, 5.5), (10.5, 7, 10.5), "roze")]) + [doos((2, 0, 3), (14, 2, 13), "parel"), doos((3, 2, 11), (13, 8, 13), "parel"),
          doos((4.5, 8, 11.4), (11.5, 11, 13), "parel"), doos((3.5, 2, 10.6), (4.5, 8, 11.2), "roze"), doos((7.5, 2, 10.6), (8.5, 10, 11.4), "roze"),
          doos((11.5, 2, 10.6), (12.5, 8, 11.2), "roze")]
    schrijf("lantaarntje_3", sch, kies("parel", "roze"))
    sn = [doos((0, 13.6, 7.6), (16, 14.2, 8.4), "touw")]
    for k, x in enumerate((1.2, 5.2, 9.2, 13.2)):
        y = 9.6 + (k % 2) * 0.8
        sn += [doos((x + 0.5, y + 2.2, 7.6), (x + 1.1, 13.6, 8.4), "touw")] + licht([doos((x, y, 7.1), (x + 1.8, y + 2.2, 8.9), f"b{k}")])
    schrijf("lampjessnoer", sn, {"touw": "touw", **{f"b{k}": f"bolletje_{k}" for k in range(4)}})
    le = [doos((1, 0, 1), (15, 0.4, 15), "groen")] + licht([doos((6, 1, 6), (10, 4.5, 10), "warm")])
    for (x0, z0, x1, z1) in ((3, 5, 6, 11), (10, 5, 13, 11), (5, 3, 11, 6), (5, 10, 11, 13)):
        le += [doos((x0, 0.4, z0), (x1, 2.6, z1), "blad")]
    schrijf("lelielampje", le, kies("groen", "blad", "warm"))
    # ---- the waterfall
    for n in ("waterval", "waterval_voet"):
        _w(os.path.join(MD, n + ".json"), {"parent": "minecraft:block/cube_all",
                                          "textures": {"all": {"sprite": f"guhs:block/piep/{n}", "force_translucent": True}}})
    _w(os.path.join(MD, "leeg.json"), {"textures": {"particle": "guhs:block/piep/lijst"}, "elements": []})


DRAAI_OOST = {"east": 0, "south": 90, "west": 180, "north": 270}
DRAAI_NOORD = {"north": 0, "east": 90, "south": 180, "west": 270}


def _v(model, y=0):
    d = {"model": "guhs:block/piep/" + model}
    if y:
        d["y"] = y
    return d


def blockstates():
    for n in DEUR:
        v = {}
        for f, y in DRAAI_OOST.items():
            for hinge in ("left", "right"):
                for o in ("false", "true"):
                    v[f"facing={f},half=lower,hinge={hinge},open={o}"] = _v("leeg")
                    v[f"facing={f},half=upper,hinge={hinge},open={o}"] = _v(f"muizendeur_{n}_{'open' if o == 'true' else 'dicht'}", y)
        _w(os.path.join(BS, f"pp_{n}_muizen_deur.json"), {"variants": v})
    v = {}
    for f, y in DRAAI_NOORD.items():
        for k, n in enumerate(DEUR):
            v[f"facing={f},kleur={k}"] = _v(f"muizendeurtje_{n}", y)
    _w(os.path.join(BS, "pp_muizendeurtje.json"), {"variants": v})
    v = {}
    for f, y in DRAAI_NOORD.items():
        v[f"bak=false,facing={f}"] = _v("rondraam", y)
        v[f"bak=true,facing={f}"] = _v("rondraam_bak", y)
    _w(os.path.join(BS, "pp_rondraam.json"), {"variants": v})
    v = {}
    for f, y in DRAAI_OOST.items():
        for deel in ("eind", "midden"):
            for k in range(2):
                v[f"deel={deel},facing={f},kleur={k}"] = _v(f"hangmat_{deel}_{k}", y)
    _w(os.path.join(BS, "pp_hangmat.json"), {"variants": v})
    v = {}
    for k in range(5):
        v[f"eind=false,kleur={k}"] = _v(f"lint_{k}")
        v[f"eind=true,kleur={k}"] = _v(f"lint_eind_{k}")
    _w(os.path.join(BS, "pp_lint.json"), {"variants": v})
    _w(os.path.join(BS, "pp_lantaarntje.json"), {"variants": {f"vorm={k}": _v(f"lantaarntje_{k}") for k in range(4)}})
    _w(os.path.join(BS, "pp_lampjessnoer.json"), {"variants": {"axis=x": _v("lampjessnoer"), "axis=z": _v("lampjessnoer", 90)}})
    _w(os.path.join(BS, "pp_lelielampje.json"), {"variants": {"": _v("lelielampje")}})
    _w(os.path.join(BS, "pp_waterval.json"), {"variants": {"voet=false": _v("waterval"), "voet=true": _v("waterval_voet")}})


def teksten():
    namen = dict(NAMEN)
    for n in DEUR:
        namen[f"pp_{n}_muizen_deur"] = "Muizendeur"
    for lang in ("nl_nl.json", "en_us.json"):
        pad = os.path.join(A, "lang", lang)
        d = json.load(open(pad, encoding="utf-8"))
        d.update({f"block.guhs.{k}": v for k, v in namen.items()})
        with open(pad, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, ensure_ascii=False, indent=2)
            f.write("\n")


def build(h=None):
    texturen()
    modellen()
    blockstates()
    teksten()


if __name__ == "__main__":
    build()
