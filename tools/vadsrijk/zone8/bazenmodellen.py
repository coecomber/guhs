"""Zone 8, slice bazen + kerker: the concept models (renders-ridders/wezens/_bron) become game models.

    python tools/vadsrijk/zone8/bazenmodellen.py          # reads the concepts, writes the models and textures into the resources

tools/features/vadsrijk_z8kerker.py makes the animations (on the bones of these models), icons and texts. What happens here:
  - every cube face is cut out of the concept's atlas, equal faces are shared and everything is packed tight (4 pixels per model pixel);
  - De Roestige Reus: an awake and a sleeping model with the same bones, + "olie_*" bones (the greased screw over each orange one);
  - Gloei (the green dragon): the sad model, a happy texture (the concept code with other eyes), the sheep as its own model;
  - Het Lege Harnas: as it is (every part is its own bone);
  - De Deurwachters: two enchanted armours side by side (bones l_* and r_*) with halberds; De Kruimelwacht: one with a broom;
  - small objects: oil can, grease spot, crumb heap, push mark.
"""
import copy
import json
import math
import os
import sys

import numpy as np
from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HIER, ".."))
import geckodraai  # noqa: E402  (concept models turn X*Y*Z, GeckoLib Z*Y*X: once, in schrijf())

ASSETS = os.path.join(HIER, "..", "..", "..", "src", "main", "resources", "assets", "guhs")
GEO = os.path.join(ASSETS, "geckolib", "models", "entity")
TEX = os.path.join(ASSETS, "textures", "vadsrijk", "zone8", "bazen")
BRON = os.environ.get("GUHS_RIDDERS_WEZENS") or os.path.abspath(os.path.join(HIER, "..", "..", "..", "..", "renders-ridders", "wezens", "_bron"))
D = 4                                                    # texture pixels per model pixel
VLAK = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}


class Art:
    def __init__(self, naam):
        self.naam = naam
        self.bones = []

    def bone(self, naam, parent=None, pivot=(0, 0, 0), rot=None):
        b = {"name": naam, "parent": parent, "pivot": list(map(float, pivot)), "rotation": list(rot) if rot else None, "cubes": []}
        self.bones.append(b)
        return b

    def get(self, naam):
        return next(b for b in self.bones if b["name"] == naam)

    def cube(self, bone, mid, maat, kleur, rot=None, pivot=None, schilder=None, zaad=1):
        """A plain cube round its middle; kleur = rgb (a soft grain is added), schilder(arr, face) may paint on it."""
        o = [mid[i] - maat[i] / 2 for i in range(3)]
        faces = {}
        rng = np.random.default_rng(zaad + int(abs(mid[0] * 7 + mid[1] * 13 + mid[2] * 31)) + len(self.get(bone)["cubes"]))
        for f, (a, b) in VLAK.items():
            w, h = max(1, round(maat[a] * D)), max(1, round(maat[b] * D))
            arr = np.ones((h, w, 4), float) * 255
            licht = {"up": 1.08, "down": .78, "north": 1.0, "south": .96, "east": .92, "west": .92}[f]
            arr[..., :3] = np.array(kleur, float) * licht
            arr[..., :3] += rng.normal(0, 4, (h, w, 1))
            if h > 3 and w > 3:
                arr[0, :, :3] *= 1.08
                arr[-1, :, :3] *= .86
                arr[:, -1, :3] *= .92
            if schilder:
                schilder(arr, f)
            faces[f] = np.clip(arr, 0, 255).astype(np.uint8)
        c = {"origin": o, "size": list(map(float, maat)), "faces": faces}
        if rot:
            c["rotation"] = list(rot)
            c["pivot"] = list(pivot or mid)
        self.get(bone)["cubes"].append(c)
        return c

    def schuif(self, dx=0, dy=0, dz=0):
        for b in self.bones:
            b["pivot"] = [b["pivot"][0] + dx, b["pivot"][1] + dy, b["pivot"][2] + dz]
            for c in b["cubes"]:
                c["origin"] = [c["origin"][0] + dx, c["origin"][1] + dy, c["origin"][2] + dz]
                if "pivot" in c:
                    c["pivot"] = [c["pivot"][0] + dx, c["pivot"][1] + dy, c["pivot"][2] + dz]
        return self

    def prefix(self, p, root):
        for b in self.bones:
            b["name"] = p + b["name"]
            b["parent"] = p + b["parent"] if b["parent"] else root
        return self

    def schrijf(self, gloed=None, hoogte=4, breedte=5, fijn=None):
        """Packs the faces and writes geo + png (+ glowmask: gloed(bone, face, arr) -> rgba or None). fijn(bone) False = half the
        texture density (the Reus is drawn 1.6 times as big)."""
        stukken, sleutels = [], {}
        for b in self.bones:
            for c in b["cubes"]:
                c["_s"] = {}
                for f, arr in c["faces"].items():
                    if not arr[..., 3].any():
                        continue
                    if fijn and not fijn(b["name"]) and min(arr.shape[:2]) >= 4:
                        arr = np.array(Image.fromarray(arr).resize((arr.shape[1] // 2, arr.shape[0] // 2), Image.BOX))
                    arr = arr.copy()
                    arr[..., :3] = np.minimum(255, (arr[..., :3].astype(int) + 3) // 6 * 6)
                    k = (arr.shape, arr.tobytes(), b["name"] if gloed and gloed(b["name"], f, arr) is not None else "")
                    if k not in sleutels:
                        sleutels[k] = len(stukken)
                        stukken.append((arr, b["name"], f))
                    c["_s"][f] = sleutels[k]
        opp = sum((a.shape[0] + 0) * (a.shape[1] + 0) for a, _, _ in stukken)
        W = 64
        while W * W < opp * 1.12 or W < max(a.shape[1] for a, _, _ in stukken):
            W *= 2
        orde = sorted(range(len(stukken)), key=lambda i: (-stukken[i][0].shape[0], -stukken[i][0].shape[1]))
        plek, sky = {}, np.zeros(W, int)                  # skyline
        H = 0
        for i in orde:
            h, w = stukken[i][0].shape[:2]
            best = None
            for x in range(0, W - w + 1, 1 if W <= 256 else 2):
                y = int(sky[x:x + w].max())
                if best is None or y < best[0]:
                    best = (y, x)
                    if y == int(sky.min()):
                        break
            y, x = best
            sky[x:x + w] = y + h
            plek[i] = (x, y)
            H = max(H, y + h)
        H = (H + 15) // 16 * 16
        img, gm = np.zeros((H, W, 4), np.uint8), np.zeros((H, W, 4), np.uint8)
        for i, (arr, bn, f) in enumerate(stukken):
            x, y = plek[i]
            img[y:y + arr.shape[0], x:x + arr.shape[1]] = arr
            if gloed:
                g = gloed(bn, f, arr)
                if g is not None:
                    gm[y:y + arr.shape[0], x:x + arr.shape[1]] = g
        geo = []
        for b in self.bones:
            o = {"name": b["name"], "pivot": b["pivot"]}
            if b["parent"]:
                o["parent"] = b["parent"]
            if b["rotation"] and any(b["rotation"]):
                o["rotation"] = b["rotation"]
            cubes = []
            for c in b["cubes"]:
                uv = {}
                for f, s in c["_s"].items():
                    x, y = plek[s]
                    h, w = stukken[s][0].shape[:2]
                    uv[f] = {"uv": [x / D, y / D], "uv_size": [w / D, h / D]}
                q = {"origin": [round(v, 4) for v in c["origin"]], "size": [round(v, 4) for v in c["size"]], "uv": uv}
                for k in ("pivot", "rotation", "inflate"):
                    if k in c:
                        q[k] = c[k]
                cubes.append(q)
            if cubes:
                o["cubes"] = cubes
            geo.append(o)
        geckodraai.geo({"bones": geo})
        os.makedirs(GEO, exist_ok=True)
        os.makedirs(TEX, exist_ok=True)
        with open(os.path.join(GEO, self.naam + ".geo.json"), "w", encoding="utf-8", newline="") as fh:
            json.dump({"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry." + self.naam, "texture_width": W // D,
                       "texture_height": H // D, "visible_bounds_width": breedte, "visible_bounds_height": hoogte, "visible_bounds_offset": [0, hoogte / 2, 0]},
                       "bones": geo}]}, fh, separators=(",", ":"))
        Image.fromarray(img).save(os.path.join(TEX, self.naam + ".png"), optimize=True)
        Image.fromarray(gm).save(os.path.join(TEX, self.naam + "_glowmask.png"), optimize=True)
        print(self.naam, (W, H), "%.0f%% vol" % (100 * opp / (W * H)), sum(len(b["cubes"]) for b in self.bones), "doosjes")


def laad(naam, geo=None, png=None, nieuw=None):
    g = geo or json.load(open(os.path.join(BRON, "modellen", naam + ".geo.json"), encoding="utf-8"))
    img = np.array(png or Image.open(os.path.join(BRON, "modellen", naam + ".png")).convert("RGBA"))
    g = g["minecraft:geometry"][0]
    s = img.shape[1] / g["description"]["texture_width"]
    a = Art(nieuw or naam)
    for b in g["bones"]:
        q = a.bone(b["name"], b.get("parent"), b.get("pivot", (0, 0, 0)), b.get("rotation"))
        for c in b.get("cubes", []):
            f = {}
            for k, uv in c["uv"].items():
                x, y, w, h = (round(v * s) for v in (*uv["uv"], *uv["uv_size"]))
                if w > 0 and h > 0:
                    f[k] = img[y:y + h, x:x + w].copy()
            d = {"origin": list(c["origin"]), "size": list(c["size"]), "faces": f}
            for k in ("pivot", "rotation", "inflate"):
                if k in c:
                    d[k] = c[k]
            q["cubes"].append(d)
    return a


def bron():
    if BRON not in sys.path:
        sys.path.insert(0, BRON)
    import g_baas
    return g_baas


def masker(kleuren, marge=46):
    """Glowmask painter: pixels close to one of these colours glow."""
    def f(bone, face, arr):
        rgb = arr[..., :3].astype(int)
        m = np.zeros(arr.shape[:2], bool)
        for k in kleuren:
            m |= np.abs(rgb - np.array(k)).max(-1) < marge
        m &= arr[..., 3] > 0
        if not m.any():
            return None
        g = arr.copy()
        g[~m] = 0
        return g
    return f


# ================================================================================================================ De Roestige Reus
def reus():
    for slaap in (False, True):
        a = laad("roestige_reus_a" + ("_slaapt" if slaap else ""), nieuw="vr_z8_baas_reus" + ("_slaapt" if slaap else ""))
        a.get("zwaard")["parent"] = "romp"               # (it sweeps along when he turns)
        for b in list(a.bones):
            if not b["name"].startswith("smeer_"):
                continue
            o = a.bone("olie_" + b["name"][6:], b["parent"], b["pivot"], b["rotation"])
            for c in b["cubes"]:
                d = copy.deepcopy(c)
                d["inflate"] = .18
                for f, arr in d["faces"].items():
                    grijs = arr[..., :3].astype(float).mean(-1, keepdims=True)
                    arr[..., :3] = np.clip(np.array((52, 44, 66)) + grijs * np.array((.30, .34, .55)), 0, 255).astype(np.uint8)
                    arr[::5, ::3, :3] = np.clip(arr[::5, ::3, :3].astype(int) + 60, 0, 255).astype(np.uint8)
                o["cubes"].append(d)
        if slaap and not any(b["name"] == "begroeiing" and b["cubes"] for b in a.bones):
            a.bones = [b for b in a.bones if b["name"] != "begroeiing"]
        oranje = masker([(236, 130, 40), (250, 150, 50), (220, 110, 30)], 40)
        a.schrijf(lambda bn, f, arr: oranje(bn, f, arr) if bn.startswith("smeer_") and not slaap else None, hoogte=9, breedte=9,
                  fijn=lambda bn: bn == "hoofd")


# ================================================================================================================ the dragon
def draak():
    g = bron()
    a = laad("draak_heimwee_a", nieuw="vr_z8_baas_draak")
    a.schrijf(hoogte=4, breedte=5)
    # the happy face: the concept code with open eyes, no tear and a smile
    og, os_ = g.gezicht, g.drakensnuit
    g.gezicht = lambda *p, **k: og(*p, **dict(k, lid=0.0, boos=0.0, traan=False))
    g.drakensnuit = lambda m, bone, c, k, kl, mond="sip": os_(m, bone, c, k, kl, "blij")
    try:
        m = g.draak_a()
    finally:
        g.gezicht, g.drakensnuit = og, os_
    geo, png = uit_model(m)
    b = laad("draak_heimwee_a", geo, png, "vr_z8_baas_draak_blij")
    b.schrijf(hoogte=4, breedte=5)
    s = Art("vr_z8_baas_schaap")
    s.bone("root")
    bron_s = a.get("schaap")
    s.bone("body", "root", (0, 6, 0))
    s.get("body")["cubes"] = copy.deepcopy(bron_s["cubes"])
    ys = [c["origin"][1] for c in s.get("body")["cubes"]]
    xs = [c["origin"][0] + c["size"][0] / 2 for c in s.get("body")["cubes"]]
    zs = [c["origin"][2] + c["size"][2] / 2 for c in s.get("body")["cubes"]]
    for c in s.get("body")["cubes"]:
        c["origin"] = [c["origin"][0] - np.mean(xs), c["origin"][1] - min(ys), c["origin"][2] - np.mean(zs)]
        if "pivot" in c:
            c["pivot"] = [c["pivot"][0] - np.mean(xs), c["pivot"][1] - min(ys), c["pivot"][2] - np.mean(zs)]
    s.schrijf(hoogte=1, breedte=1)


def uit_model(m):
    """geo dict + image of a concept model object, in memory (modellen/ is never written)."""
    return m.geo(), Image.fromarray(np.clip(m.textuur(), 0, 255).astype(np.uint8)).convert("RGBA")


# ================================================================================================================ the dungeon
STEEN, HOUT, GOUD, STRO = (142, 146, 160), (140, 92, 58), (232, 188, 82), (226, 190, 96)
LILA = [(206, 178, 255), (226, 206, 255), (178, 140, 240), (150, 110, 230)]


def harnas():
    a = laad("het_lege_harnas_b", nieuw="vr_z8kerker_baas_harnas")
    lila = masker(LILA, 40)
    a.schrijf(lambda bn, f, arr: lila(bn, f, arr), hoogte=5, breedte=6)


def hellebaard(a, bone, x, y0, z, q):
    a.cube(bone, (x, y0 + 17, z), (1.6, 46, 1.6), HOUT)
    a.cube(bone, (x, y0 + 41.5, z), (2.2, 5, 2.2), GOUD)
    a.cube(bone, (x, y0 + 45, z), (1, 5, 1), (210, 214, 226))
    a.cube(bone, (x, y0 + 38, z - 3.4), (1, 8, 5.4), (198, 204, 218))
    a.cube(bone, (x, y0 + 38, z - 6.4), (1, 5, 1.2), (222, 228, 240))
    a.cube(bone, (x, y0 + 38, z + 2.4), (1, 2.4, 3), (198, 204, 218))


def bordje(a, bone, mid, tekst):
    """A wooden sign with letters (3 x 5 pixel font)."""
    L = {"N": ("101", "111", "111", "101", "101"), "A": ("010", "101", "111", "101", "101"), "U": ("101", "101", "101", "101", "111"),
         "E": ("111", "100", "110", "100", "111"), ".": ("0", "0", "0", "0", "1"), " ": ("0", "0", "0", "0", "0")}

    def verf(arr, face):
        if face != "north":
            return
        b = sum(len(L[t][0]) + 1 for t in tekst) - 1
        s = max(1, int(arr.shape[1] * .8) // b)
        x, y = (arr.shape[1] - b * s) // 2, (arr.shape[0] - 5 * s) // 2
        for t in tekst:
            for yy, rij in enumerate(L[t]):
                for xx, c in enumerate(rij):
                    if c == "1":
                        arr[y + yy * s:y + yy * s + s, x + xx * s:x + xx * s + s, :3] = (60, 36, 26)
            x += (len(L[t][0]) + 1) * s
    a.cube(bone, mid, (11, 6, .8), (206, 160, 104), schilder=verf)
    for q in (-1, 1):
        a.cube(bone, (mid[0] + q * 3.6, mid[1] + 4.4, mid[2] + .2), (.5, 4, .4), (110, 80, 56))


def deurwachters():
    lila = masker(LILA, 40)
    for blij in (False, True):
        a = Art("vr_z8kerker_baas_deurwachters" + ("_blij" if blij else ""))
        a.bone("root")
        for q, p, t in ((-1, "l_", "NA U"), (1, "r_", "NEE NA U")):
            k = laad("betoverd_harnasje_" + ("blij" if blij else "ontvadst"))
            k.get("root")["cubes"] = []                  # (the happy one's loose hearts: the game has particles)
            k.schuif(q * 17).prefix(p, "root")
            a.bones += k.bones
            hand = p + ("hand_l" if q > 0 else "hand_r")
            x = q * 17 + q * 11.6
            hellebaard(a, hand, x, 0, -4, q)
            bordje(a, p + "body", (q * 17, 9.6, -9.4), t)
        a.schrijf(lambda bn, f, arr: lila(bn, f, arr), hoogte=4, breedte=6)


def kruimels():
    lila = masker(LILA, 40)
    for blij in (False, True):
        a = laad("betoverd_harnasje_" + ("blij" if blij else "ontvadst"), nieuw="vr_z8kerker_baas_kruimels" + ("_blij" if blij else ""))
        a.get("root")["cubes"] = []
        a.bone("bezem", "hand_r", (-13, 12, -4), (-14, 0, 8))
        a.cube("bezem", (-13, 23, -5), (1.6, 36, 1.6), HOUT)
        a.cube("bezem", (-13, 7.2, -5), (6.6, 2, 3.6), (120, 60, 52))
        for i in range(5):
            a.cube("bezem", (-15.6 + i * 1.3, 3.2, -5), (1.2, 6.4, 3 + (i % 2) * .6), STRO)
        a.bone("blik", "hand_l", (12, 9, -6), (10, 0, -6))
        a.cube("blik", (12, 5.4, -9), (10, .8, 8), (206, 92, 84))
        a.cube("blik", (12, 7, -5.4), (10, 3.4, .8), (186, 78, 72))
        for q in (-1, 1):
            a.cube("blik", (12 + q * 4.8, 6.6, -9), (.8, 2.6, 8), (186, 78, 72))
        a.cube("blik", (12, 9, -4.4), (1.8, 5, 1.8), HOUT)
        for i, (x, z, s) in enumerate(((10, -10, 1.6), (13.4, -8, 2), (12, -11.4, 1.2), (14.6, -10.4, 1.1))):
            a.cube("blik", (x, 6.2, z), (s, s * .8, s), (214, 160, 88), zaad=i + 3)
        bordje(a, "body", (0, 10, -9.2), "NA U")
        a.schrijf(lambda bn, f, arr: lila(bn, f, arr), hoogte=3, breedte=3)


# ================================================================================================================ the small objects
def oliekan():
    a = Art("vr_z8_baas_oliekan")
    a.bone("root")
    a.bone("body", "root", (0, 4, 0))
    K, L = (214, 126, 56), (250, 170, 90)
    for m, s in (((0, 2.6, 0), (8, 5, 8)), ((0, 2.6, 0), (6.4, 5.2, 9.2)), ((0, 2.6, 0), (9.2, 5.2, 6.4)), ((0, 6.2, 0), (5.4, 2.4, 5.4)), ((0, 8, 0), (2.4, 1.6, 2.4))):
        a.cube("body", m, s, K)
    a.cube("body", (0, 4.4, 0), (9.6, .8, 9.6), L)
    a.cube("body", (0, 8.4, -3.8), (1.2, 1.2, 7), L, rot=(28, 0, 0), pivot=(0, 8, 0))
    for m, s in (((0, 8.6, 5), (1.2, 1, 4)), ((0, 5.8, 6.6), (1.2, 6, 1)), ((0, 3.4, 5.4), (1.2, 1, 3))):
        a.cube("body", m, s, (150, 84, 44))
    a.cube("body", (0, 3, -4.9), (3, 3, .4), (60, 44, 70))
    a.schrijf(hoogte=1, breedte=1)


def smeerpunt():
    """A floating drop inside a ring, shown at a joint that wants oil (stand 1 = done: hidden by the renderer)."""
    a = Art("vr_z8_baas_smeerpunt")
    a.bone("root")
    a.bone("ring", "root", (0, 8, 0))
    O, G = (255, 150, 50), (255, 214, 130)
    n = 12
    for i in range(n):
        h = i / n * 2 * math.pi
        a.cube("ring", (math.cos(h) * 8, 8 + math.sin(h) * 8, 0), (3.2, 2, 1.6), O if i % 2 else G, rot=(0, 0, math.degrees(h) + 90),
               pivot=(math.cos(h) * 8, 8 + math.sin(h) * 8, 0))
    a.bone("body", "root", (0, 8, 0))
    for m, s in (((0, 6.4, 0), (5, 5, 5)), ((0, 6.4, 0), (6, 3.6, 3.6)), ((0, 6.4, 0), (3.6, 3.6, 6)), ((0, 9.6, 0), (3, 2.4, 3)), ((0, 11.2, 0), (1.4, 1.6, 1.4))):
        a.cube("body", m, s, (96, 78, 140))
    a.cube("body", (-1.4, 7.4, -2.9), (1.2, 1.8, .4), (236, 226, 255))
    a.schrijf(lambda bn, f, arr: arr.copy(), hoogte=1, breedte=1)


def kruimelhoop():
    a = Art("vr_z8kerker_kruimelhoop")
    a.bone("root")
    a.bone("body", "root", (0, 0, 0))
    rng = np.random.default_rng(8)
    for r, h, n in ((9, 1.2, 14), (6.6, 2.8, 11), (4.4, 4.4, 8), (2.2, 6, 4), (0, 7.4, 1)):
        for i in range(n):
            t = i / n * 2 * math.pi + r
            s = 3.2 + rng.random() * 1.6
            k = [(220, 168, 94), (198, 142, 78), (240, 198, 124), (176, 120, 66)][int(rng.integers(0, 4))]
            a.cube("body", (math.cos(t) * r, h, math.sin(t) * r), (s, s * .72, s), k, rot=(0, float(rng.integers(0, 90)), 0), zaad=i)
    a.cube("body", (1, 9.6, 0), (3.6, 1.6, 3), (250, 220, 160), rot=(0, 24, 12))
    a.schrijf(hoogte=1, breedte=2)


def duwplek():
    """A pair of hands on a plate at the back of an armour: push here (Deurwachters)."""
    a = Art("vr_z8kerker_duwplek")
    a.bone("root")
    a.bone("body", "root", (0, 8, 0))
    for q in (-1, 1):
        a.cube("body", (q * 4, 7, 0), (5, 5, 2), (255, 196, 226))
        for i in range(3):
            a.cube("body", (q * 4 + (i - 1) * 1.8, 11, 0), (1.5, 3.6, 1.8), (255, 208, 232))
        a.cube("body", (q * 4 - q * 3.2, 7.6, 0), (1.6, 2.6, 1.8), (255, 208, 232))
    for y in (2.4, 15):
        a.cube("body", (0, y, .6), (18, 1.4, 1), (255, 110, 190))
    for q in (-1, 1):
        a.cube("body", (q * 9.4, 8.7, .6), (1.4, 14, 1), (255, 110, 190))
    a.schrijf(lambda bn, f, arr: arr.copy(), hoogte=1, breedte=2)


def stoel():
    """Het Lege Harnas, "sit together": a glowing cushion over a chair."""
    a = Art("vr_z8kerker_zitkussen")
    a.bone("root")
    a.bone("body", "root", (0, 4, 0))
    for m, s in (((0, 2.4, 0), (11, 3.4, 11)), ((0, 2.4, 0), (12.6, 2, 9.6)), ((0, 2.4, 0), (9.6, 2, 12.6)), ((0, 4.2, 0), (8, .8, 8))):
        a.cube("body", m, s, (186, 92, 170))
    for qx in (-1, 1):
        for qz in (-1, 1):
            a.cube("body", (qx * 6.2, 2.4, qz * 6.2), (1.8, 1.8, 1.8), GOUD)
    a.schrijf(lambda bn, f, arr: None, hoogte=1, breedte=1)


def reus_blij():
    import g_ridder2 as g
    o = g.reus_gezicht
    g.reus_gezicht = lambda slaap, lid=.34: o(False, 0.0)
    try:
        m = g.reus_a()
    finally:
        g.reus_gezicht = o
    geo, png = uit_model(m)
    a = laad("roestige_reus_a", geo, png, "vr_z8_baas_reus_blij")
    a.get("zwaard")["parent"] = "romp"
    for b in a.bones:                                    # (greased: the orange screws are dark and shiny)
        if b["name"].startswith("smeer_"):
            for c in b["cubes"]:
                for f, arr in c["faces"].items():
                    grijs = arr[..., :3].astype(float).mean(-1, keepdims=True)
                    arr[..., :3] = np.clip(np.array((52, 44, 66)) + grijs * np.array((.30, .34, .55)), 0, 255).astype(np.uint8)
    a.schrijf(hoogte=9, breedte=9, fijn=lambda bn: bn == "hoofd")


ALLES = [reus, reus_blij, draak, harnas, deurwachters, kruimels, oliekan, smeerpunt, kruimelhoop, duwplek, stoel]

if __name__ == "__main__":
    bron()
    kies = sys.argv[1:]
    for f in ALLES:
        if not kies or f.__name__ in kies:
            f()
