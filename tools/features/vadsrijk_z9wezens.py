"""
Zone 9 Het Opengeslagen Boek, slice wezens (Java: feature/vadsrijk/zone9/wezens and zone9/bazen): 7 creatures, the field boss De Grote
Boze Wolf in three phases, gear, 2 pets.

  * The models are the APPROVED concept models (renders-sprookjes/_bron/npc/modellen; Doornrank, Boze Kabouter, Slaapmutswolf and the
    Schaakpionnetje in renders-ridders/wezens/_bron/modellen): read, cleaned (no invisible faces), packed (every face once) and written
    as GeckoLib models. The ten letters of the Zetfoutje and the three little mountains of the Vouwvogel are made with the concept's own
    code (g_n5.py). These folders lie OUTSIDE the repo: without them the models and textures in src/main/resources stay as they are (only
    icons and texts are made again).
  * Every creature: two models with the same bones (<naam> grey and rubbed out, <naam>_blij), switched at the plof.
  * The wolf: four models on one skeleton (blazer, oma, uitgeblazen, sjaal) + his objects (three roof pieces, the hanky, the ball of wool).
  * Gear icons, worn looks, texts (Dutch, en_us the same Dutch).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_z9wezens.py
"""
import copy
import json
import math
import os
import sys

import numpy as np
from PIL import Image

try:
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_z3_wezens as z3
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_vfx as tvfx
    from features.vadsrijk_economie import zwaard, boog, staf
    from features.vadsrijk_z2_systemen import kruisboog
    from features.vadsrijk_z3_systemen import knots
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_z3_wezens as z3
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_vfx as tvfx
    from features.vadsrijk_economie import zwaard, boog, staf
    from features.vadsrijk_z2_systemen import kruisboog
    from features.vadsrijk_z3_systemen import knots

kf, anim, anim_bestand = vw.kf, vw.anim, vw.anim_bestand
SUB = "vadsrijk/zone9/wezens"
BSUB = "vadsrijk/zone9/bazen"
D = 4   # texture pixels per model pixel
_PROJ = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", ".."))
CODE = os.environ.get("GUHS_Z9_MODELLEN") or os.path.join(_PROJ, "renders-sprookjes", "_bron", "npc")
CONCEPT = os.path.join(CODE, "modellen")
CONCEPT8 = os.path.join(_PROJ, "renders-ridders", "wezens", "_bron", "modellen")


# =====================================================================================================================
# concept model -> packed GeckoLib model
# =====================================================================================================================
def lees(naam, geo=None, png=None):
    if geo is None:
        mapje = next(m for m in (CONCEPT, CONCEPT8) if os.path.exists(os.path.join(m, naam + ".geo.json")))
        with open(os.path.join(mapje, naam + ".geo.json"), encoding="utf-8") as f:
            geo = json.load(f)
        png = Image.open(os.path.join(mapje, naam + ".png"))
    g = geo["minecraft:geometry"][0]
    tex = np.asarray(png.convert("RGBA")).copy()
    bones = []
    for b in g["bones"]:
        nb = {"name": b["name"], "pivot": [round(float(v), 3) for v in b["pivot"]]}
        if b.get("parent"):
            nb["parent"] = b["parent"]
        if b.get("rotation"):
            nb["rotation"] = [round(float(v), 3) for v in b["rotation"]]
        nb["cubes"] = []
        for c in b.get("cubes", []):
            o, s = list(c["origin"]), list(c["size"])
            for i in range(3):                        # (a negative size turns the box inside out)
                if s[i] < 0:
                    o[i], s[i] = o[i] + s[i], -s[i]
            vl = {}
            for face, u in c["uv"].items():
                x, y = u["uv"][0] * D, u["uv"][1] * D
                w, h = u["uv_size"][0] * D, u["uv_size"][1] * D
                x0, x1 = sorted((int(round(x)), int(round(x + w))))
                y0, y1 = sorted((int(round(y)), int(round(y + h))))
                crop = tex[y0:max(y0 + 1, y1), x0:max(x0 + 1, x1)].copy()
                if not crop.size or crop[..., 3].max() == 0:
                    continue
                if w < 0:
                    crop = crop[:, ::-1]
                if h < 0:
                    crop = crop[::-1]
                vl[face] = crop
            nc = {"origin": [round(v, 3) for v in o], "size": [round(v, 3) for v in s], "vlak": vl}
            if c.get("inflate"):
                nc["inflate"] = c["inflate"]
            if c.get("rotation") and any(abs(v) > 1e-6 for v in c["rotation"]):
                nc["rotation"] = [round(v, 3) for v in c["rotation"]]
                nc["pivot"] = [round(v, 3) for v in c["pivot"]]
            nb["cubes"].append(nc)
        bones.append(nb)
    return {"naam": naam, "bones": bones}


def bot(m, naam):
    for b in m["bones"]:
        if b["name"] == naam:
            return b
    return None


def kubussen(m):
    return sum(len(b["cubes"]) for b in m["bones"])


def kleur(c):
    """The mean colour of a cube."""
    p = np.concatenate([v.reshape(-1, 4) for v in c["vlak"].values()])
    p = p[p[:, 3] > 0]
    return p[:, :3].mean(0) if len(p) else np.zeros(3)


def roze(c):
    """Mika pink (body, hands, tail tip), not the grey plates, the black gloves, the wood or the red eyes."""
    r, g, b = kleur(c)
    return r > 120 and r - g > 35 and b - g > 14


def doos(bone, o, s, k):
    """A plain box with a little grain."""
    rng = np.random.default_rng(int(sum(abs(v) for v in o) * 10) + 3)
    dims = {"north": (s[0], s[1]), "south": (s[0], s[1]), "east": (s[2], s[1]), "west": (s[2], s[1]), "up": (s[0], s[2]), "down": (s[0], s[2])}
    vl = {}
    for f, (w, h) in dims.items():
        a = np.zeros((max(1, round(h * D)), max(1, round(w * D)), 4), np.uint8)
        a[..., :3] = np.clip(np.array(k) * {"up": 1.06, "down": .82}.get(f, 1) + rng.normal(0, 4, a.shape[:2] + (1,)), 0, 255)
        a[..., 3] = 255
        vl[f] = a
    bone["cubes"].append({"origin": list(o), "size": list(s), "vlak": vl})


def _as(rot, volgorde):
    """The matrix of a concept/GeckoLib rotation (degrees, mirrored x) in this order of axes."""
    x, y, z = (math.radians(v) for v in rot)
    cx, sx, cy, sy, cz, sz = math.cos(-x), math.sin(-x), math.cos(-y), math.sin(-y), math.cos(z), math.sin(z)
    d = {"x": np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]), "y": np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]), "z": np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])}
    return d[volgorde[0]] @ d[volgorde[1]] @ d[volgorde[2]]


OMGEREKEND = [0]


def zyx(rot):
    """The concept renderer turns X * Y * Z, GeckoLib (bones and boxes) Z * Y * X: the same turn in GeckoLib's order (like
    tools/vadsrijk/zone9/figuren9.py). Called exactly once per piece, in pak; checked right here."""
    if sum(abs(v) > 1e-6 for v in rot) < 2:
        return list(rot)
    m = _as(rot, "xyz")
    b = -math.asin(max(-1.0, min(1.0, m[2, 0])))
    if abs(math.cos(b)) > 1e-6:
        a, c = math.atan2(m[2, 1], m[2, 2]), math.atan2(m[1, 0], m[0, 0])
    else:
        a, c = math.atan2(-m[1, 2], m[1, 1]), 0.0
    uit = [round(-math.degrees(a), 4), round(-math.degrees(b), 4), round(math.degrees(c), 4)]
    assert np.abs(_as(uit, "zyx") - m).max() < 1e-4, f"rotation {rot} -> {uit}"
    OMGEREKEND[0] += 1
    return uit


def pak(m):
    """Packs every face into one texture: same picture once, an even face as a 4x4 patch. Returns (geo json, image)."""
    stukken, sleutels = [], {}
    for b in m["bones"]:
        for c in b["cubes"]:
            for face, a in c["vlak"].items():
                k = (a.shape, a.tobytes())
                if k not in sleutels:
                    sleutels[k] = len(stukken)
                    stukken.append(a)
                c.setdefault("stuk", {})[face] = sleutels[k]
    orde = sorted(range(len(stukken)), key=lambda i: (-stukken[i].shape[0], -stukken[i].shape[1]))
    opp = sum(a.shape[0] * a.shape[1] for a in stukken)
    beste = None
    breedst = max(a.shape[1] for a in stukken)
    for W in (64, 128, 192, 256, 320, 384, 512, 640, 768):
        if W < breedst or W * W < opp * .5:
            continue
        # skyline packing
        hoogte = np.zeros(W, int)
        plek = {}
        for i in orde:
            h, w = stukken[i].shape[:2]
            bx, by = 0, 10 ** 9
            kol = np.lib.stride_tricks.sliding_window_view(hoogte, w).max(1)
            bx = int(np.argmin(kol))
            by = int(kol[bx])
            plek[i] = (bx, by)
            hoogte[bx:bx + w] = by + h
        H = int(math.ceil(hoogte.max() / 8) * 8)
        score = W * H + abs(W - H) * 4
        if beste is None or score < beste[0]:
            beste = (score, W, H, plek)
    _, W, H, plek = beste
    img = np.zeros((H, W, 4), np.uint8)
    for i, (x, y) in plek.items():
        a = stukken[i]
        img[y:y + a.shape[0], x:x + a.shape[1]] = a
    bones = []
    laag, hoog, breed = 0, 16, 16
    for b in m["bones"]:
        nb = {"name": b["name"], "pivot": b["pivot"]}
        if b.get("parent"):
            nb["parent"] = b["parent"]
        if b.get("rotation"):
            nb["rotation"] = zyx(b["rotation"])
        cs = []
        for c in b["cubes"]:
            uv = {}
            for face, i in c["stuk"].items():
                x, y = plek[i]
                h, w = stukken[i].shape[:2]
                uv[face] = {"uv": [x / D, y / D], "uv_size": [w / D, h / D]}
            nc = {"origin": c["origin"], "size": c["size"], "uv": uv}
            for k in ("inflate", "pivot"):
                if k in c:
                    nc[k] = c[k]
            if "rotation" in c:
                nc["rotation"] = zyx(c["rotation"])
            cs.append(nc)
            hoog = max(hoog, c["origin"][1] + c["size"][1])
            breed = max(breed, abs(c["origin"][0]) * 2, abs(c["origin"][2]) * 2)
        if cs:
            nb["cubes"] = cs
        bones.append(nb)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.guhs_z9_" + m["uit"], "texture_width": W // D, "texture_height": H // D,
                        "visible_bounds_width": int(breed / 16 + 2), "visible_bounds_height": int(hoog / 16 + 2), "visible_bounds_offset": [0, 1, 0]},
        "bones": bones}]}
    return geo, Image.fromarray(img)


def _json(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, ensure_ascii=False, separators=(",", ":"))
        f.write("\n")


def zuinig(img, n=250):
    """The same picture with a palette (the concept's fur grain does not compress): a quarter of the size, no visible difference."""
    a = np.asarray(img.convert("RGBA"))
    rgb = a[..., :3][a[..., 3] > 0]
    uniek, aantal = np.unique(rgb >> 2, axis=0, return_counts=True)   # (rare colours count too: the eyes are a few pixels)
    lijst = np.repeat((uniek << 2) + 2, np.ceil(aantal ** 0.4).astype(int), axis=0).astype(np.uint8)
    pal_img = Image.fromarray(lijst[None]).quantize(n, method=Image.MEDIANCUT, kmeans=2)
    q = img.convert("RGB").quantize(palette=pal_img, dither=Image.NONE)
    if a[..., 3].min() == 255:
        return q
    uit = np.dstack([np.asarray(q.convert("RGB")), a[..., 3]])
    uit[a[..., 3] == 0] = 0
    im = Image.fromarray(uit)
    if set(np.unique(a[..., 3]).tolist()) <= {0, 255}:         # one fully see-through palette entry
        idx = np.asarray(q).copy()
        pal = q.getpalette()[:n * 3]
        idx[a[..., 3] == 0] = n
        p = Image.fromarray(idx)
        p.putpalette(pal + [0] * (n * 3 - len(pal)) + [0, 0, 0])
        p.info["transparency"] = n
        return p
    return im


def _png(pad, img, n=250):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    p = zuinig(img, n)
    if "transparency" in p.info:
        p.save(pad, optimize=True, transparency=p.info["transparency"])
    else:
        p.save(pad, optimize=True)



# =====================================================================================================================
# the creatures
# =====================================================================================================================
def _kind(m, naam, ouder, pivot, rotation=None):
    b = {"name": naam, "parent": ouder, "pivot": list(pivot), "cubes": []}
    if rotation:
        b["rotation"] = rotation
    m["bones"].append(b)
    return b


def m_gewoon(bron, uit):
    m = lees(bron)
    m["uit"] = uit
    return m


def gelijk(*ms):
    """The same bones in every model (an empty one where a model lacks it), so one animation file fits all."""
    for m in ms:
        namen = {b["name"] for b in m["bones"]}
        for o in ms:
            for b in o["bones"]:
                if b["name"] not in namen:
                    _kind(m, b["name"], b.get("parent", "root"), b["pivot"])
                    namen.add(b["name"])
    return ms


_code = None


def code():
    """The concept's own code (g_n5), in memory: nothing is written there."""
    global _code
    if _code is None:
        if CODE not in sys.path:
            sys.path.insert(0, CODE)
        sys.dont_write_bytecode = True
        import g_n5
        _code = g_n5
    return _code


def uit_code(k, uit):
    """A concept model object -> our model."""
    m = lees(k.naam, k.geo(), Image.fromarray(np.clip(k.textuur(), 0, 255).astype(np.uint8)).convert("RGBA"))
    m["uit"] = uit
    return m


# letter -> its boxes (x, y, w, h); the face sits on the top bar (h: the middle bar)
_BO, _ON, _L = (0, 23.4, 20, 7.4), (0, 8.4, 20, 5.6), (-7, 15.6, 6.4, 12)
LETTERS = {
    "g": [_BO, _L, _ON, (7.2, 11.4, 5.8, 7), (3.6, 14.6, 8, 4.4), (8, 20.8, 4.4, 4)],
    "e": [_BO, _L, _ON, (-1, 15.2, 14, 4.4)],
    "b": [(-1, 23.4, 18, 7.4), _L, _ON, (-.6, 15.2, 16.6, 4.4), (6.4, 18.6, 5.8, 2.6), (7, 12, 5.8, 3)],
    "s": [_BO, _ON, (-7, 18.6, 6.4, 3.2), (0, 15.2, 20, 4.6), (7, 12, 6.4, 3)],
    "p": [_BO, (-7, 12.6, 6.4, 14.2), (7, 18, 5.8, 4), (0, 14.4, 20, 4.4)],
    "r": [_BO, (-7, 12.6, 6.4, 14.2), (7, 18, 5.8, 4), (0, 14.4, 20, 4.4), (6.6, 9.2, 6.4, 7.2)],
    "t": [(0, 23.4, 22, 7.4), (0, 12.6, 7, 14.2)],
    "z": [_BO, _ON, (5, 18, 7, 3.6), (0, 14.8, 8, 4), (-5, 11.9, 7, 3)],
    "a": [(0, 23.4, 18, 7.4), (-6.8, 12.6, 6.4, 14.2), (6.8, 12.6, 6.4, 14.2), (0, 13.4, 8, 4.4)],
    "h": [(0, 15.8, 20, 7.4), (-7, 16.4, 6.4, 21.4), (7, 16.4, 6.4, 21.4)],
}


# where the legs stand (middle, half the distance), how high the arms are, where the lower curl starts (x)
STAND = {"p": (-7, 2.6, 15, -3.8), "t": (0, 2.4, 22, 3.4), "z": (0, 4, 22, 9), "e": (0, 4, 22, 9), "h": (0, 7, 15, 9.6), "a": (0, 6.8, 13, 9.6), "r": (0, 6.8, 15, 9.2)}


def zetfoutje(letter, blij):
    """Zetfoutje A (the approved loose letter on legs) with another letter: the concept's code, other boxes. Grey = mirrored and crooked."""
    F = code()
    m = F.N("zetfoutje_%s_%s" % (letter, "blij" if blij else "grauw"))
    R = (206, 60, 80)
    kop = 15.8 if letter == "h" else 23.4
    sx = 1 if blij else -1
    cx, dx, ay, kx = STAND.get(letter, (0, 4, 15, 9))
    cx *= sx
    m.bone("root", (0, 0, 0))
    for q in (-1, 1):
        n = "l" if q > 0 else "r"
        m.bone(f"leg_{n}", (cx + q * dx, 5, 0), "root", rotation=(0, 0, 0) if blij else (q * 22, 0, 0))
        m.st(f"leg_{n}", (cx + q * dx, 6, 0), (cx + q * dx, 1, 0), 2, (60, 46, 60))
        m.blob(f"leg_{n}", (cx + q * (dx + .2), 1.2, (-1.6 if blij else 1.6)), (4.8, 2.4, 6.6), (60, 46, 60), r=.6)
    scheef = 24 if letter in "ath" else 10                      # (a letter that is its own mirror image stands crooked instead)
    m.bone("body", (0, 6, 0), "root", rotation=(0, 0, 0) if blij else (6, 0, scheef))
    goud = F.combi(F.PL, F.rand(F.GOUD, 2))
    for (x, y, w, h) in LETTERS[letter]:
        m.b("body", (sx * x, y, 0), (w, h, 7), R, verf={k: goud for k in ("north", "south", "east", "west", "up", "down")})
    g = F.gz(R, blij, .76, .5, 3.2, mond=None, bmond=None)
    m.b("body", (0, kop, -3.7), (14.6, 6.6, .5), R, verf={"north": g}, rand=0)
    m.b("body", (0 if blij else -1, kop - 4.2, -3.8), (4, .9, .5), (110, 20, 40))
    top = max(y + h / 2 for (x, y, w, h) in LETTERS[letter])
    for q in (-1, 1):
        n = "l" if q > 0 else "r"
        m.oor("body", q, q * 7, top + 1.6, 0, .62, R, (255, 190, 170), 10 if blij else 46)
        m.bone(f"arm_{n}", (q * 9.6, ay, 0), "body", rotation=(0, 0, -q * (120 if blij else 20)))
        m.st(f"arm_{n}", (q * 9.6, ay, 0), (q * 11, ay - 6.6, 0), 1.8, (60, 46, 60))
        m.blob(f"arm_{n}", (q * 11.2, ay - 7.8, 0), (4, 4, 4), F.WIT, r=.8)
    if not blij:     # rubber crumbs and a correction stroke
        m.b("body", (1, 8, -4.2), (24, 1.2, .5), (226, 60, 60), rotation=(0, 0, -8), pivot=(1, 8, -4.2))
        for (x, z) in ((-12, -8), (9, -10), (14, 4), (-13, 6)):
            m.b("root", (x, .5, z), (1.8, 1, 1), (240, 190, 200), rotation=(0, x * 7, 0), pivot=(x, .5, z))
    else:            # the curls of an ornamental letter
        for (x0, y0, x1, y1) in ((-9, top - 1, -14, top + 2), (-14, top + 2, -12, top + 5), (kx, 8, kx + 5, 5), (kx + 5, 5, kx + 7, 8)):
            m.st("body", (x0, y0, 0), (x1, y1, 0), 1.6, F.GOUD, verf=F.metaal(F.GOUD))
        for (x, y) in ((-12, top + 6), (kx + 7, 9.4)):
            m.blob("body", (x, y, 0), (3, 3, 3), F.GOUD, r=.6)
    return uit_code(F.klaar(m, blij), "zetfoutje_" + letter + ("_blij" if blij else ""))


def bergje(n):
    """A child's drawing of a little mountain, every time a bit flatter (VERHAAL9 10: the letter with the black edges)."""
    def f(arr, face=None):
        F = code()
        h, w = arr.shape[:2]
        cx, top = w * .5, h * (.34 + .16 * n)
        F.ellips(arr, w * .78, h * .2, w * .09, w * .09, (255, 214, 80))
        for x in range(w):
            y = top + abs(x - cx) / (w * .42) * (h * .86 - top)
            if y < h * .86:
                arr[int(y):int(h * .88), x, :3] = (150, 132, 168) if x < cx else (126, 108, 146)
                if y < top + (h * .86 - top) * .3:
                    arr[int(y):int(top + (h * .86 - top) * .3), x, :3] = (248, 248, 252)
        for x in range(w):
            arr[int(h * .88 + math.sin(x / 7) * 3):, x, :3] = (130, 190, 100)
    return f


def vouwvogel(blij, berg=None):
    """Vouwvogel A; with berg 0..2: folded from the letter with the scorched edges."""
    F = code()
    oud = F.VB, F.VBD, F.zon
    try:
        if berg is not None:
            F.VB, F.VBD, F.zon = (92, 78, 74), (58, 48, 48), bergje(berg)
        k = F.vouwvogel_a(blij)
    finally:
        F.VB, F.VBD, F.zon = oud
    return uit_code(k, "vouwvogel" + ("" if berg is None else "_brand") + ("_blij" + ("" if berg is None else str(berg)) if blij else ""))


# name: list of (file, model maker); the first is the grey one (its animations fit all), the rest the happy / other looks
WEZENS = {
    "doornrank": [("doornrank", lambda: m_gewoon("doornrank_ontvadst", "doornrank")), ("doornrank_blij", lambda: m_gewoon("doornrank_blij", "doornrank_blij"))],
    "kabouter": [("kabouter", lambda: m_gewoon("boze_kabouter_ontvadst", "kabouter")), ("kabouter_blij", lambda: m_gewoon("boze_kabouter_blij", "kabouter_blij"))],
    "slaapmutswolf": [("slaapmutswolf", lambda: m_gewoon("slaapmutswolf_ontvadst", "slaapmutswolf")),
                      ("slaapmutswolf_blij", lambda: m_gewoon("slaapmutswolf_blij", "slaapmutswolf_blij"))],
    "inktvlek": [("inktvlek", lambda: m_gewoon("inktvlek_a_grauw", "inktvlek")), ("inktvlek_blij", lambda: m_gewoon("inktvlek_a_blij", "inktvlek_blij"))],
    "ezelsoor": [("ezelsoor", lambda: m_gewoon("ezelsoor_b_grauw", "ezelsoor")), ("ezelsoor_blij", lambda: m_gewoon("ezelsoor_b_blij", "ezelsoor_blij"))],
    "zetfoutje": [(f"zetfoutje_{l}{b}", lambda l=l, b=b: zetfoutje(l, bool(b))) for l in LETTERS for b in ("", "_blij")],
    "vouwvogel": [("vouwvogel", lambda: vouwvogel(False)), ("vouwvogel_blij", lambda: vouwvogel(True)), ("vouwvogel_brand", lambda: vouwvogel(False, 0))]
    + [(f"vouwvogel_brand_blij{n}", lambda n=n: vouwvogel(True, n)) for n in range(3)],
}
PETS = {"boekenwurmpje": "pet_boekenwurmpje", "schaakpionnetje": "pet_schaakpionnetje"}


# =====================================================================================================================
# the wolf
# =====================================================================================================================
def _verplaats(m, van, naar, kies):
    a, b = bot(m, van), bot(m, naar)
    b["cubes"] += [c for c in a["cubes"] if kies(c)]
    a["cubes"] = [c for c in a["cubes"] if not kies(c)]


def _mid(c):
    return [c["origin"][i] + c["size"][i] / 2 for i in range(3)]


def wolf_modellen():
    """The four looks on one skeleton + the objects: (looks, objects)."""
    f1, f2, f3, f4 = (m_gewoon(b, u) for b, u in (("wolf_fase1_blazer", "wolf"), ("wolf_fase2_oma", "wolf_oma"), ("wolf_fase3_uitgeblazen", "wolf_leeg"),
                                                  ("wolf_met_sjaal", "wolf_sjaal")))
    stukken = bot(f1, "root")["cubes"]                          # the three flying roof pieces become objects of their own
    bot(f1, "root")["cubes"] = []
    zakdoek = bot(f3, "root")["cubes"]
    bot(f3, "root")["cubes"] = []
    kluwen = copy.deepcopy(bot(f2, "kluwen")["cubes"])
    _verplaats(f2, "root", "kluwen", lambda c: True)            # the thread goes with the ball
    for m in (f1, f2, f3, f4):
        for q, n in ((1, "l"), (-1, "r")):                      # the cheeks on their own bones: they swell
            _kind(m, "wang_" + n, "hoofd", (q * 8, 35, -12))
            _verplaats(m, "hoofd", "wang_" + n, lambda c, q=q: q * _mid(c)[0] > 6.4 and 29 < _mid(c)[1] < 43 and _mid(c)[2] < -8)
    _kind(f2, "brei", "body", (0, 15, -23))                     # the knitting
    _verplaats(f2, "body", "brei", lambda c: _mid(c)[2] < -20.5)
    gelijk(f1, f2, f3, f4)
    obj = {}

    def voorwerp(naam, cubes, schaal=1.0):
        m = {"naam": naam, "uit": naam, "bones": []}
        m["bones"].append({"name": "root", "pivot": [0, 0, 0], "cubes": []})
        b = _kind(m, "body", "root", (0, 0, 0))
        cs = copy.deepcopy(cubes)
        for c in cs:                                            # flat on the ground, the concept's tumbling pose gone
            if len(cubes) == 1:
                c.pop("rotation", None)
                c.pop("pivot", None)
        lo = [min(c["origin"][i] for c in cs) for i in range(3)]
        hi = [max(c["origin"][i] + c["size"][i] for c in cs) for i in range(3)]
        nul = [(lo[0] + hi[0]) / 2, lo[1], (lo[2] + hi[2]) / 2]
        for c in cs:
            c["origin"] = [round((c["origin"][i] - nul[i]) * schaal, 3) for i in range(3)]
            c["size"] = [round(v * schaal, 3) for v in c["size"]]
            if "pivot" in c:
                c["pivot"] = [round((c["pivot"][i] - nul[i]) * schaal, 3) for i in range(3)]
        b["cubes"] = cs
        obj[naam] = m
    for c, n in zip(stukken, ("wafel", "kaas", "peperkoek")):
        voorwerp("dakstuk_" + n, [c], 2.6)
    voorwerp("zakdoek", zakdoek, 2.6)
    voorwerp("kluwen", kluwen, 1.5)
    return {"wolf": f1, "wolf_oma": f2, "wolf_leeg": f3, "wolf_sjaal": f4}, obj


# =====================================================================================================================
# animations (rotations are added to the bone's own pose; +x = front down / a hanging limb backwards)
# =====================================================================================================================
def R(*p):
    return {"rotation": kf(p)}


def P(*p):
    return {"position": kf(p)}


def S(*p):
    return {"scale": kf(p)}


def RP(r, p):
    return {"rotation": kf(r), "position": kf(p)}


def RS(r, s):
    return {"rotation": kf(r), "scale": kf(s)}


def zwaai(a, t, as_=0, f=1):
    v = lambda s: tuple(s if j == as_ else 0 for j in range(3))
    return R((0, v(a * f)), (t / 2, v(-a * f)), (t, v(a * f)))


def op(h, t):
    return P((0, (0, 0, 0)), (t / 2, (0, h, 0)), (t, (0, 0, 0)))


def eens(t, bones):
    return anim(t, bones, False)


def _heen(t, a, piek, as_=0):
    v = lambda s: tuple(s if j == as_ else 0 for j in range(3))
    return R((0, v(0)), (t * piek, v(a)), (t, v(0)))


def poten(a, t):
    return {"leg_fl": zwaai(a, t), "leg_br": zwaai(a, t), "leg_fr": zwaai(-a, t), "leg_bl": zwaai(-a, t)}


N0 = (0, 0, 0)
E1 = (1, 1, 1)


def a_doornrank():
    """Rooted feet; the stem sways and whips. Happy: the rose swings."""
    return {
        "idle": anim(3.2, {"body": R((0, (0, 0, 3)), (0.8, (2, 0, 0)), (1.6, (0, 0, -3)), (2.4, (2, 0, 0)), (3.2, (0, 0, 3))), "hoofd": zwaai(5, 3.2, 2),
                           "arm_l": zwaai(6, 3.2, 2), "arm_r": zwaai(-6, 3.2, 2)}),
        "loop": anim(0.9, {"root": RP([(0, (0, 0, 4)), (0.45, (0, 0, -4)), (0.9, (0, 0, 4))], [(0, N0), (0.22, (0, 0.8, 0)), (0.45, N0), (0.67, (0, 0.8, 0)), (0.9, N0)]),
                           "body": zwaai(6, 0.9), "arm_l": zwaai(24, 0.9), "arm_r": zwaai(-24, 0.9)}),
        "aanval": eens(0.55, {"body": R((0, N0), (0.16, (-12, 0, 0)), (0.3, (22, 0, 0)), (0.55, N0)), "arm_l": R((0, N0), (0.16, (-80, 0, 0)), (0.3, (30, 0, 0)), (0.55, N0)),
                              "arm_r": R((0, N0), (0.16, (-80, 0, 0)), (0.3, (30, 0, 0)), (0.55, N0))}),
        "uithaal": eens(0.8, {"body": R((0, N0), (0.2, (-8, 70, 0)), (0.42, (16, -80, 0)), (0.8, N0)), "arm_l": R((0, N0), (0.2, (-40, 0, -60)), (0.42, (-40, 0, -70)), (0.8, N0)),
                              "arm_r": R((0, N0), (0.2, (-40, 0, 60)), (0.42, (-40, 0, 70)), (0.8, N0)), "hoofd": _heen(0.8, 16, 0.5)}),
        "speciaal": eens(1.0, {"body": {"rotation": kf([(0, N0), (0.3, (34, 0, 0)), (0.7, (34, 0, 0)), (1.0, N0)]), "scale": kf([(0, E1), (0.3, (1, .86, 1)), (0.7, (1, .9, 1)), (1.0, E1)])},
                               "arm_l": R((0, N0), (0.3, (60, 0, 0)), (0.7, (60, 0, 0)), (1.0, N0)), "arm_r": R((0, N0), (0.3, (60, 0, 0)), (0.7, (60, 0, 0)), (1.0, N0))}),
        "blij": anim(1.2, {"body": R((0, (0, 0, 8)), (0.6, (0, 0, -8)), (1.2, (0, 0, 8))), "hoofd": RS([(0, (-6, 0, -10)), (0.6, (-6, 0, 10)), (1.2, (-6, 0, -10))],
                                                                                                      [(0, E1), (0.3, (1.06, 1.06, 1.06)), (0.6, E1), (0.9, (1.06, 1.06, 1.06)), (1.2, E1)]),
                           "arm_l": zwaai(16, 0.6, 2), "arm_r": zwaai(-16, 0.6, 2)}),
    }


def a_kabouter():
    """Stamps his feet; his fists go up and down when he is cross."""
    return {
        "idle": anim(2.4, {"body": op(0.3, 2.4), "hoofd": R((0, N0), (0.6, (4, 10, 0)), (1.2, (4, -10, 0)), (2.4, N0)), "arm_l": zwaai(4, 2.4, 2), "arm_r": zwaai(-4, 2.4, 2),
                           "leg_l": R((0, N0), (1.6, N0), (1.75, (-22, 0, 0)), (1.9, N0), (2.4, N0))}),
        "loop": anim(0.5, {"leg_l": zwaai(38, 0.5), "leg_r": zwaai(-38, 0.5), "arm_l": zwaai(-34, 0.5), "arm_r": zwaai(34, 0.5),
                           "body": RP([(0, (6, -5, 0)), (0.25, (6, 5, 0)), (0.5, (6, -5, 0))], [(0, N0), (0.12, (0, 0.9, 0)), (0.25, N0), (0.37, (0, 0.9, 0)), (0.5, N0)]),
                           "hoofd": zwaai(4, 0.5, 2)}),
        "aanval": eens(0.5, {"arm_r": R((0, N0), (0.15, (-120, 0, 0)), (0.27, (30, 0, 0)), (0.5, N0)), "arm_l": R((0, N0), (0.2, (-100, 0, 0)), (0.32, (30, 0, 0)), (0.5, N0)),
                             "body": R((0, N0), (0.15, (-8, 0, 0)), (0.27, (14, 0, 0)), (0.5, N0))}),
        "speciaal": eens(0.9, {"root": P((0, N0), (0.2, (0, 7, 0)), (0.34, N0), (0.46, (0, 3, 0)), (0.56, N0), (0.9, N0)), "arm_l": R((0, N0), (0.2, (-150, 0, 0)), (0.36, (20, 0, 0)), (0.9, N0)),
                               "arm_r": R((0, N0), (0.2, (-150, 0, 0)), (0.36, (20, 0, 0)), (0.9, N0)), "hoofd": R((0, N0), (0.2, (-16, 0, 0)), (0.36, (20, 0, 0)), (0.9, N0))}),
        "blij": anim(0.7, {"root": P((0, N0), (0.17, (0, 2.6, 0)), (0.35, N0), (0.52, (0, 2.6, 0)), (0.7, N0)), "arm_l": zwaai(16, 0.35, 2), "arm_r": zwaai(-16, 0.35, 2),
                           "leg_l": zwaai(20, 0.7), "leg_r": zwaai(-20, 0.7), "hoofd": R((0, (-5, 0, 6)), (0.35, (-5, 0, -6)), (0.7, (-5, 0, 6)))}),
    }


def a_vier(t_loop=0.7, hoofd="hoofd", extra=None, stil=None):
    st = {"tail": R((0, (0, 18, 0)), (0.3, (0, -18, 0)), (0.6, (0, 18, 0)))}
    an = {
        "idle": anim(2.8, {"body": op(0.25, 2.8), hoofd: R((0, N0), (0.9, (4, 6, 0)), (1.8, (2, -7, 0)), (2.8, N0)), "tail": R((0, (0, 5, 0)), (1.4, (0, -5, 0)), (2.8, (0, 5, 0))), **(stil or {})}),
        "loop": anim(t_loop, {**poten(26, t_loop), "body": RP([(0, (0, 0, -1.5)), (t_loop / 2, (0, 0, 1.5)), (t_loop, (0, 0, -1.5))],
                                                          [(0, N0), (t_loop / 4, (0, 0.7, 0)), (t_loop / 2, N0), (t_loop * .75, (0, 0.7, 0)), (t_loop, N0)]),
                              hoofd: zwaai(4, t_loop)}),
        "aanval": eens(0.5, {"body": RP([(0, N0), (0.15, (-8, 0, 0)), (0.28, (10, 0, 0)), (0.5, N0)], [(0, N0), (0.15, (0, 0, 2)), (0.28, (0, 0, -4)), (0.5, N0)]),
                             hoofd: R((0, N0), (0.15, (-18, 0, 0)), (0.28, (30, 0, 0)), (0.5, N0))}),
        "blij": anim(0.7, {"root": P((0, N0), (0.17, (0, 2.4, 0)), (0.35, N0), (0.52, (0, 2.4, 0)), (0.7, N0)),
                           hoofd: R((0, (-6, 8, 6)), (0.35, (-6, -8, -6)), (0.7, (-6, 8, 6))), **poten(20, 0.7), **st}),
    }
    an.update(extra or {})
    return an


def a_slaapwolf():
    """So tired: nods off while he stands; the yawn; happy he curls up and sleeps."""
    stil = {"hoofd": R((0, N0), (0.9, (14, 0, 4)), (1.3, (22, 0, 6)), (1.45, (-4, 0, 0)), (2.0, (2, 0, 0)), (2.8, N0))}
    an = a_vier(0.85, stil=stil)
    an["uithaal"] = eens(1.3, {"hoofd": RS([(0, N0), (0.4, (-34, 0, 0)), (0.9, (-30, 0, 0)), (1.05, (16, 0, 0)), (1.3, N0)],
                                           [(0, E1), (0.4, (1.04, 1.1, 1.04)), (0.9, (1.04, 1.12, 1.04)), (1.1, E1), (1.3, E1)]),
                               "body": R((0, N0), (0.4, (-6, 0, 0)), (0.9, (-6, 0, 0)), (1.05, (4, 0, 0)), (1.3, N0)), "tail": _heen(1.3, 20, 0.4)})
    lig = lambda v: R((0, v), (2.4, v))
    an["blij"] = anim(2.4, {"root": P((0, (0, -5.4, 0)), (2.4, (0, -5.4, 0))), "body": S((0, E1), (1.2, (1.03, 1.05, 1.03)), (2.4, E1)),
                            "leg_fl": lig((-82, 0, 0)), "leg_fr": lig((-82, 0, 0)), "leg_bl": lig((82, 0, 0)), "leg_br": lig((82, 0, 0)),
                            "hoofd": R((0, (16, 0, 8)), (1.2, (20, 0, 8)), (2.4, (16, 0, 8))), "tail": R((0, (0, 60, 0)), (1.2, (0, 66, 0)), (2.4, (0, 60, 0)))})
    return an


def a_inktvlek():
    """A puddle with eyes: flows along, squashes, spits. Happy: a neat dot that bobs."""
    return {
        "idle": anim(2.2, {"body": S((0, E1), (0.55, (1.04, 0.95, 1.04)), (1.1, E1), (1.65, (0.97, 1.05, 0.97)), (2.2, E1)), "root": R((0, N0), (1.1, (0, 2, 0)), (2.2, N0))}),
        "loop": anim(0.8, {"body": {"scale": kf([(0, (1, 1, 1)), (0.2, (0.94, 0.9, 1.16)), (0.4, (1, 1, 1)), (0.6, (1.1, 1.06, 0.9)), (0.8, (1, 1, 1))]),
                                    "rotation": kf([(0, N0), (0.2, (6, 0, 0)), (0.6, (-4, 0, 0)), (0.8, N0)])}}),
        "aanval": eens(0.5, {"body": {"scale": kf([(0, E1), (0.15, (1.2, 0.7, 1.2)), (0.28, (0.85, 1.3, 0.9)), (0.5, E1)]), "rotation": kf([(0, N0), (0.15, (-8, 0, 0)), (0.28, (18, 0, 0)), (0.5, N0)])}}),
        "spuug": eens(0.8, {"body": {"scale": kf([(0, E1), (0.3, (1.24, 0.66, 1.24)), (0.42, (0.8, 1.36, 0.8)), (0.6, (1.06, 0.94, 1.06)), (0.8, E1)]),
                                     "rotation": kf([(0, N0), (0.3, (-14, 0, 0)), (0.42, (16, 0, 0)), (0.8, N0)])}}),
        "blij": anim(0.8, {"root": {"position": kf([(0, N0), (0.2, (0, 3, 0)), (0.4, N0), (0.6, (0, 3, 0)), (0.8, N0)])},
                           "body": {"scale": kf([(0, (1.08, 0.92, 1.08)), (0.2, (0.96, 1.06, 0.96)), (0.4, (1.08, 0.92, 1.08)), (0.6, (0.96, 1.06, 0.96)), (0.8, (1.08, 0.92, 1.08))])},
                           "leg_l": zwaai(18, 0.8), "leg_r": zwaai(-18, 0.8)}),
    }


def a_ezel():
    """Bucks: hind legs up. Happy: smooths its ear and trots."""
    stil = {"oor_r": R((0, N0), (0.4, (0, 0, 14)), (0.5, N0), (2.8, N0)), "oor_l": R((0, N0), (1.5, (10, 0, 0)), (1.8, N0), (2.8, N0))}
    been = RP([(0, N0), (0.3, (-20, 0, 0)), (0.44, (74, 0, 0)), (0.62, (60, 0, 0)), (0.9, N0)], [(0, N0), (0.44, (0, 7.5, 2)), (0.62, (0, 6, 2)), (0.9, N0)])
    bok = eens(0.9, {"body": RP([(0, N0), (0.22, (-10, 0, 0)), (0.42, (38, 0, 0)), (0.62, (30, 0, 0)), (0.9, N0)], [(0, N0), (0.22, N0), (0.42, (0, 3.4, 0)), (0.62, (0, 2.4, 0)), (0.9, N0)]),
                     "leg_bl": been, "leg_br": copy.deepcopy(been),
                     "hoofd": R((0, N0), (0.22, (14, 0, 0)), (0.42, (-30, 0, 0)), (0.9, N0)), "oor_l": _heen(0.9, -30, 0.45), "oor_r": _heen(0.9, -30, 0.45), "tail": _heen(0.9, 60, 0.45)})
    an = a_vier(0.6, stil=stil, extra={"uithaal": bok})
    an["blij"]["bones"]["oor_l"] = R((0, (0, 0, 6)), (0.35, (0, 0, -8)), (0.7, (0, 0, 6)))
    an["blij"]["bones"]["oor_r"] = R((0, (0, 0, -6)), (0.35, (0, 0, 8)), (0.7, (0, 0, -6)))
    return an


def a_letter():
    """Walks backwards (turned round while he walks); throws type. Happy: waves with both hands."""
    return {
        "idle": anim(2.0, {"body": RP([(0, N0), (0.5, (0, 0, 4)), (1.0, N0), (1.5, (0, 0, -4)), (2.0, N0)], [(0, N0), (1.0, (0, 0.6, 0)), (2.0, N0)]),
                           "arm_l": zwaai(8, 2.0, 2), "arm_r": zwaai(-8, 2.0, 2)}),
        "loop": anim(0.6, {"root": R((0, (0, 180, 0)), (0.6, (0, 180, 0))), "leg_l": zwaai(34, 0.6), "leg_r": zwaai(-34, 0.6), "arm_l": zwaai(-20, 0.6), "arm_r": zwaai(20, 0.6),
                           "body": RP([(0, (0, 0, -7)), (0.3, (0, 0, 7)), (0.6, (0, 0, -7))], [(0, N0), (0.15, (0, 1, 0)), (0.3, N0), (0.45, (0, 1, 0)), (0.6, N0)])}),
        "aanval": eens(0.5, {"body": R((0, N0), (0.15, (14, 0, 0)), (0.28, (-18, 0, 0)), (0.5, N0)), "arm_l": R((0, N0), (0.15, (60, 0, 0)), (0.28, (-90, 0, 0)), (0.5, N0)),
                             "arm_r": R((0, N0), (0.15, (60, 0, 0)), (0.28, (-90, 0, 0)), (0.5, N0))}),
        "spuug": eens(0.8, {"body": R((0, N0), (0.25, (0, 0, 30)), (0.4, (0, 0, -24)), (0.8, N0)), "arm_l": R((0, N0), (0.25, (40, 0, -60)), (0.4, (-100, 0, 0)), (0.8, N0)),
                            "arm_r": R((0, N0), (0.25, (40, 0, 60)), (0.4, (-100, 0, 0)), (0.8, N0))}),
        "blij": anim(0.8, {"root": P((0, N0), (0.2, (0, 2.6, 0)), (0.4, N0), (0.6, (0, 2.6, 0)), (0.8, N0)), "body": R((0, (0, 0, 6)), (0.4, (0, 0, -6)), (0.8, (0, 0, 6))),
                           "arm_l": zwaai(20, 0.4, 2), "arm_r": zwaai(-20, 0.4, 2), "leg_l": zwaai(16, 0.8), "leg_r": zwaai(-16, 0.8)}),
    }


def a_vogel():
    """Flaps just above the ground; folds into an arrow for the dive ("ram"). Happy: hangs open like a drawing in the wind."""
    vl = lambda a, t, n: {"vleugel_l": R(*[(round(i * t / n, 3), (0, 0, -a if i % 2 else a * .4)) for i in range(n + 1)]),
                          "vleugel_r": R(*[(round(i * t / n, 3), (0, 0, a if i % 2 else -a * .4)) for i in range(n + 1)])}
    return {
        "idle": anim(1.6, {"body": op(1.2, 1.6), **vl(20, 1.6, 4), "hoofd": R((0, N0), (0.4, (0, 14, 0)), (1.0, (0, -14, 0)), (1.6, N0))}),
        "loop": anim(0.8, {"body": RP([(0, (10, 0, 0)), (0.8, (10, 0, 0))], [(0, (0, 2, 0)), (0.4, (0, 4, 0)), (0.8, (0, 2, 0))]), **vl(42, 0.8, 4), "nek": R((0, (-10, 0, 0)), (0.8, (-10, 0, 0)))}),
        "aanval": eens(0.45, {"nek": R((0, N0), (0.12, (-30, 0, 0)), (0.22, (40, 0, 0)), (0.45, N0)), "body": _heen(0.45, 14, 0.5)}),
        "ram": eens(0.9, {"body": RP([(0, N0), (0.15, (-20, 0, 0)), (0.28, (14, 0, 0)), (0.7, (14, 0, 0)), (0.9, N0)], [(0, N0), (0.15, (0, 5, 2)), (0.28, (0, 3, -4)), (0.7, (0, 3, -4)), (0.9, N0)]),
                          "vleugel_l": R((0, N0), (0.15, (0, 0, -40)), (0.28, (0, 84, 34)), (0.7, (0, 84, 34)), (0.9, N0)),
                          "vleugel_r": R((0, N0), (0.15, (0, 0, 40)), (0.28, (0, -84, -34)), (0.7, (0, -84, -34)), (0.9, N0)),
                          "nek": R((0, N0), (0.28, (58, 0, 0)), (0.7, (58, 0, 0)), (0.9, N0)), "hoofd": R((0, N0), (0.28, (-40, 0, 0)), (0.7, (-40, 0, 0)), (0.9, N0))}),
        "blij": anim(1.2, {"root": P((0, N0), (0.3, (0, 2, 0)), (0.6, N0), (0.9, (0, 2, 0)), (1.2, N0)),
                           "body": {"rotation": kf([(0, (0, 0, 5)), (0.6, (0, 0, -5)), (1.2, (0, 0, 5))])}, **vl(26, 1.2, 4)}),
    }


def anims_om(anims, basis):
    """The keyframes above are written like the concept's poses (X * Y * Z, on top of the bone's own pose); GeckoLib adds them to a pose in
    its own order. Every keyframe about two or more axes (pose included) becomes the same stand in GeckoLib's order; basis(anim) = the look
    (a model, not packed yet) that animation is made for."""
    n = 0
    for naam, a in anims.items():
        m = basis(naam)
        a["bones"] = json.loads(json.dumps(a["bones"]))        # (no tracks shared between animations: each is done once)
        for bn, d in a["bones"].items():
            rk = d.get("rotation")
            b = bot(m, bn) if rk else None
            if not rk or not b:
                continue
            b0 = [float(v) for v in (b.get("rotation") or N0)]
            z0 = zyx(b0)
            for t, v in rk.items():
                tot = [b0[i] + float(v[i]) for i in range(3)]
                if sum(abs(x) > 1e-6 for x in tot) < 2 and sum(abs(x) > 1e-6 for x in b0) < 2:
                    continue
                w = zyx(tot)
                kand = [[w[0] + i * 360, w[1] + j * 360, w[2] + k * 360] for i in (-1, 0, 1) for j in (-1, 0, 1) for k in (-1, 0, 1)]
                kand += [[w[0] + 180 + i * 360, 180 - w[1] + j * 360, w[2] + 180 + k * 360] for i in (-1, 0, 1) for j in (-1, 0, 1) for k in (-1, 0, 1)]
                beste = min(kand, key=lambda q: sum((q[i] - tot[i]) ** 2 for i in range(3)))   # (the nearest way to say it: no extra turns in between)
                rk[t] = [round(beste[i] - z0[i], 3) for i in range(3)]
                n += 1
    return n


ANIMS = {"doornrank": a_doornrank, "kabouter": a_kabouter, "slaapmutswolf": a_slaapwolf, "inktvlek": a_inktvlek, "ezelsoor": a_ezel, "zetfoutje": a_letter, "vouwvogel": a_vogel}
NODIG = {"doornrank": ["uithaal", "speciaal"], "kabouter": ["speciaal"], "slaapmutswolf": ["uithaal"], "inktvlek": ["spuug"], "ezelsoor": ["uithaal"], "zetfoutje": ["spuug"],
         "vouwvogel": ["ram"]}


def pet_anims(pet, m):
    bones = {b["name"] for b in m["bones"]}
    if pet == "boekenwurmpje":
        idle = {"body": S((0, E1), (1.4, (1.02, 1.04, 1.02)), (2.8, E1)), "hoofd": R((0, N0), (0.5, (14, 12, 0)), (1.2, (14, -12, 0)), (1.5, (14, 12, 0)), (2.2, (-8, 0, 0)), (2.8, N0))}
        hop = {"body": {"scale": kf([(0, E1), (0.2, (0.94, 1.14, 0.86)), (0.4, (1.02, 0.94, 1.12)), (0.6, E1)])}, "hoofd": zwaai(6, 0.6), "boek": op(0.8, 0.6)}
        sprong = {"root": P((0, N0), (0.15, (0, -0.5, 0)), (0.35, (0, 7, 0)), (0.7, N0)), "boek": R((0, N0), (0.35, (0, 0, 12)), (0.7, N0)), "hoofd": _heen(0.7, -20, 0.5)}
        t = 0.6
    else:   # one step straight ahead at a time, with a little wait: it is a pawn
        t = 1.0
        idle = {"body": op(0.3, 2.8), "hoofd": R((0, N0), (0.8, (-4, 10, 0)), (1.6, (-4, -10, 0)), (2.8, N0)), "arm_l": zwaai(14, 1.4, 2), "arm_r": zwaai(-14, 1.4, 2), "vlag": zwaai(8, 1.4, 2)}
        hop = {"root": P((0, N0), (0.18, (0, 5, 0)), (0.36, N0), (1.0, N0)), "body": S((0, E1), (0.18, (0.96, 1.06, 0.96)), (0.36, (1.08, 0.9, 1.08)), (0.5, E1), (1.0, E1)), "vlag": zwaai(10, 1.0, 2)}
        sprong = {"root": RP([(0, N0), (0.35, (0, 180, 0)), (0.7, (0, 360, 0))], [(0, N0), (0.15, (0, -0.5, 0)), (0.35, (0, 8, 0)), (0.7, N0)]), "vlag": _heen(0.7, 40, 0.5)}
    f = lambda b: {k: v for k, v in b.items() if k in bones}
    return {"idle": anim(2.8, f(idle)), "hop": anim(t, f(hop)), "sprong": eens(0.7, f(sprong))}


# ---- the wolf ---------------------------------------------------------------------------------------------------------------------
W_BEN = {"leg_l": R((0, (-78, -14, 0)), (3.0, (-78, -14, 0))), "leg_r": R((0, (-78, 14, 0)), (3.0, (-78, 14, 0)))}


def a_wolf():
    def hst(t, *p):
        return R(*p, (t, N0))

    def wang(*p):
        return {"wang_l": S(*p), "wang_r": S(*p)}

    def armen(t, *p):
        """Both arms the same, mirrored: (time, x, z of the left arm)."""
        return {"arm_l": hst(t, *[(q[0], (q[1], 0, q[2])) for q in p]), "arm_r": hst(t, *[(q[0], (q[1], 0, -q[2])) for q in p])}

    stap = {"leg_l": zwaai(26, 1.0), "leg_r": zwaai(-26, 1.0), "arm_l": zwaai(-16, 1.0), "arm_r": zwaai(16, 1.0), "tail": zwaai(16, 1.0, 1),
            "body": RP([(0, (3, 0, -3)), (0.5, (3, 0, 3)), (1.0, (3, 0, -3))], [(0, N0), (0.25, (0, 1, 0)), (0.5, N0), (0.75, (0, 1, 0)), (1.0, N0)]), "hoofd": zwaai(3, 1.0, 2),
            "kluwen": op(1.2, 0.5)}

    def brei(f, n):
        return R(*[(round(i * 0.2, 2), ((8 if (i + f) % 2 else -8), 0, (5 if (i + f) % 2 else -5))) for i in range(n + 1)])
    kwispel = R(*[(round(i * 0.3, 2), (30, 26 if i % 2 else -26, 0)) for i in range(11)])
    return {
        # sniffing the air
        "idle": anim(3.0, {"body": S((0, E1), (1.5, (1.015, 1.02, 1.015)), (3.0, E1)),
                           "hoofd": R((0, N0), (0.6, (-8, 6, 0)), (0.75, (-5, 6, 0)), (0.9, (-9, 6, 0)), (1.8, (0, -8, 0)), (3.0, N0)),
                           "arm_l": zwaai(3, 3.0), "arm_r": zwaai(-3, 3.0), "tail": zwaai(10, 1.5, 1), "hand_l": brei(0, 15), "hand_r": brei(1, 15),
                           "brei": P((0, N0), (1.5, (0, 0.5, 0)), (3.0, N0))}),
        "walk": anim(1.0, stap),
        # before the fight: he sits on his behind and sniffs sadly
        "zit": anim(3.0, {"root": P((0, (0, -9, 2)), (3.0, (0, -9, 2))), **W_BEN,
                          "hoofd": R((0, (8, 0, 0)), (0.8, (-12, 10, 0)), (0.95, (-8, 10, 0)), (1.1, (-13, 10, 0)), (2.0, (8, -8, 0)), (3.0, (8, 0, 0))),
                          "tail": R((0, (30, 14, 0)), (1.5, (30, -14, 0)), (3.0, (30, 14, 0))), "body": S((0, E1), (1.5, (1.02, 1.03, 1.02)), (3.0, E1))}),
        # pretending to sleep (phase 2): a nap standing on his feet
        "slaap": anim(2.4, {"body": R((0, (10, 0, 3)), (1.2, (13, 0, 3)), (2.4, (10, 0, 3))), "hoofd": R((0, (26, 0, 14)), (1.2, (30, 0, 14)), (2.4, (26, 0, 14))),
                            "arm_l": R((0, (28, 0, 0)), (2.4, (28, 0, 0))), "arm_r": R((0, (28, 0, 0)), (2.4, (28, 0, 0)))}),
        "aanval": eens(0.7, {"arm_r": hst(0.7, (0, N0), (0.22, (-110, 0, 20)), (0.38, (20, 0, -20))), "body": hst(0.7, (0, N0), (0.22, (-6, 16, 0)), (0.38, (10, -18, 0))),
                             "hoofd": hst(0.7, (0, N0), (0.38, (14, 0, 0)))}),
        # HAAA... (the cheeks swell, 1.9 s) ... HATSJOE
        "haaa": eens(2.1, {"hoofd": hst(2.1, (0, N0), (0.5, (-18, 0, 0)), (1.0, (-24, 0, 2)), (1.4, (-28, 0, -2)), (1.9, (-32, 0, 0))),
                           "body": RS([(0, N0), (1.0, (-8, 0, 0)), (1.9, (-13, 0, 0)), (2.1, N0)], [(0, E1), (1.0, (1.05, 1.02, 1.05)), (1.9, (1.1, 1.04, 1.1)), (2.1, E1)]),
                           **wang((0, E1), (0.6, (1.2, 1.2, 1.15)), (1.2, (1.45, 1.45, 1.3)), (1.9, (1.75, 1.75, 1.4)), (2.1, E1)), **armen(2.1, (0, 0, 0), (1.0, -20, -24), (1.9, -30, -38))}),
        "nies": eens(0.9, {"hoofd": hst(0.9, (0, (-32, 0, 0)), (0.08, (6, 0, 0)), (0.4, (8, 0, 0))),
                           "body": RP([(0, (-13, 0, 0)), (0.08, (14, 0, 0)), (0.4, (10, 0, 0)), (0.9, N0)], [(0, N0), (0.08, (0, 0, 3)), (0.9, N0)]),
                           **wang((0, (1.75, 1.75, 1.4)), (0.08, (0.7, 0.7, 0.8)), (0.5, (0.8, 0.8, 0.9)), (0.9, E1)), **armen(0.9, (0, -30, -38), (0.1, 40, -20)),
                           "adem": S((0, (1, 1, 0.4)), (0.15, (1.6, 1.6, 2.4)), (0.9, (2.4, 2.4, 3)))}),
        "hap": eens(1.2, {"hoofd": hst(1.2, (0, N0), (0.15, (-26, 0, 0)), (0.28, (10, 0, 0)), (0.5, (-4, 0, 0)), (0.65, (6, 0, 0)), (0.8, (-4, 0, 0)), (0.95, (6, 0, 0))),
                          **armen(1.2, (0, 0, 0), (0.3, -60, 20), (0.9, -60, 20)), **wang((0, E1), (0.3, (1.3, 1.3, 1.2)), (1.2, E1)), "tail": zwaai(30, 0.6, 1)}),
        "stamp": eens(1.2, {"root": P((0, N0), (0.5, (0, -2, 0)), (0.75, (0, 12, 0)), (0.95, N0), (1.2, N0)), "leg_l": hst(1.2, (0, N0), (0.75, (-30, 0, 0)), (0.95, N0)),
                            "leg_r": hst(1.2, (0, N0), (0.75, (-30, 0, 0)), (0.95, N0)), **armen(1.2, (0, 0, 0), (0.75, -130, -20), (0.95, 10, 0))}),
        "brei": eens(1.6, {"hand_l": brei(0, 8), "hand_r": brei(1, 8), **armen(1.6, (0, 0, 0), (0.3, -16, 6), (1.3, -16, 6)),
                           "hoofd": hst(1.6, (0, N0), (0.3, (16, 0, 0)), (1.3, (16, 0, 0)))}),
        "gooi": eens(0.9, {"arm_r": hst(0.9, (0, N0), (0.3, (60, 0, 10)), (0.45, (-100, 0, 0)), (0.6, (-80, 0, 0))), "body": hst(0.9, (0, N0), (0.3, (-8, 20, 0)), (0.45, (12, -20, 0))),
                           "hoofd": hst(0.9, (0, N0), (0.45, (10, 0, 0)))}),
        "knuffel": eens(2.2, {**armen(2.2, (0, 0, 0), (0.25, -40, -60), (0.5, -84, 34), (1.9, -84, 34)), "hoofd": hst(2.2, (0, N0), (0.5, (14, 0, 12)), (1.2, (14, 0, -12)), (1.9, (14, 0, 12))),
                              "body": hst(2.2, (0, N0), (0.5, (8, 0, 0)), (1.9, (8, 0, 0))), "tail": zwaai(34, 0.55, 1)}),
        "schrik": eens(1.0, {"root": P((0, N0), (0.1, (0, 7, 0)), (0.3, N0), (1.0, N0)), "hoofd": hst(1.0, (0, (26, 0, 14)), (0.1, (-20, 0, 0)), (0.4, (-10, 14, 0)), (0.6, (-10, -14, 0))),
                             **armen(1.0, (0, 0, 0), (0.1, -60, -60), (0.6, -40, -40))}),
        # phase 3: a tiny sneeze, and the long blow into the hanky
        "tsjie": eens(1.5, {"hoofd": hst(1.5, (0, N0), (0.6, (-16, 0, 4)), (1.0, (-18, 0, -4)), (1.1, (16, 0, 0))), "body": hst(1.5, (0, N0), (1.0, (-5, 0, 0)), (1.1, (8, 0, 0)))}),
        "toeter": eens(2.4, {"hoofd": hst(2.4, (0, N0), (0.3, (34, 0, 0)), (0.5, (30, 8, 0)), (0.7, (34, -8, 0)), (0.9, (30, 8, 0)), (1.1, (34, -8, 0)), (1.3, (30, 8, 0)), (1.5, (34, -8, 0)), (2.0, (10, 0, 0))),
                             **armen(2.4, (0, 0, 0), (0.3, -96, 30), (1.8, -96, 30)), "body": hst(2.4, (0, N0), (0.3, (14, 0, 0)), (1.8, (14, 0, 0)))}),
        # cheered up: he sits down with his scarf and smells everything
        "blij": anim(3.0, {"root": P((0, (0, -9, 2)), (3.0, (0, -9, 2))), **W_BEN, "hoofd": R((0, (-10, 0, 6)), (0.75, (-14, 10, 0)), (1.5, (-10, 0, -6)), (2.25, (-14, -10, 0)), (3.0, (-10, 0, 6))),
                           "tail": kwispel, "body": S((0, E1), (1.5, (1.03, 1.04, 1.03)), (3.0, E1))}),
    }


def a_voorwerp(naam):
    if naam.startswith("dakstuk"):
        b = {"body": RP([(0, N0), (1.5, (0, 180, 0)), (3.0, (0, 360, 0))], [(0, (0, 1, 0)), (0.75, (0, 2.6, 0)), (1.5, (0, 1, 0)), (2.25, (0, 2.6, 0)), (3.0, (0, 1, 0))])}
    elif naam == "kluwen":
        b = {"body": {"rotation": kf([(0, N0), (0.75, (0, 0, 6)), (1.5, N0), (2.25, (0, 0, -6)), (3.0, N0)])}}
    else:
        b = {"body": S((0, E1), (1.5, (1.03, 1, 1.03)), (3.0, E1))}
    i = anim(3.0, b)
    return {"idle": i, "open": i, "klop": eens(0.4, {"body": S((0, E1), (0.1, (1.2, 0.8, 1.2)), (0.4, E1))})}


W_NODIG = ["idle", "walk", "zit", "slaap", "aanval", "haaa", "nies", "hap", "stamp", "brei", "gooi", "knuffel", "schrik", "tsjie", "toeter", "blij"]


# =====================================================================================================================
# gear + texts
# =====================================================================================================================
KAFT, GOUD, LEER = (164, 44, 52), (228, 186, 84), (112, 70, 52)
PAPIER, VOUW, LIJN = (248, 240, 220), (126, 178, 232), (92, 140, 206)
INKT, INKTL, NACHT = (58, 52, 128), (124, 116, 210), (40, 36, 84)
ROOS, GRIJS = (228, 92, 140), (150, 154, 168)
# id: (slot kind, name, colour, accent)
GEAR = {
    "kafthelm": ("hoofd", "Kafthelm", KAFT, GOUD), "kaftkuras": ("borst", "Kaftkuras", KAFT, GOUD), "kaftbroek": ("benen", "Kaftbeenplaten", (138, 38, 46), GOUD),
    "kaftlaarzen": ("voeten", "Kaftlaarzen", LEER, GOUD), "kaftwanten": ("handschoenen", "Kaftwanten", LEER, KAFT), "kaftmantel": ("cape", "Boekrugmantel", KAFT, GOUD),
    "vouwhoed": ("hoofd", "Vouwsteek", PAPIER, VOUW), "vouwvest": ("borst", "Vouwvest", PAPIER, VOUW), "vouwbroek": ("benen", "Vouwbroek", (232, 224, 204), VOUW),
    "vouwlaarzen": ("voeten", "Vouwlaarzen", VOUW, PAPIER), "vouwwanten": ("handschoenen", "Vouwwanten", PAPIER, LIJN), "vouwmantel": ("cape", "Vliegermantel", VOUW, PAPIER),
    "inkthoed": ("hoofd", "Inkthoed", INKT, INKTL), "inktgewaad": ("borst", "Inktgewaad", INKT, INKTL), "inktrok": ("benen", "Inktbroek", NACHT, INKTL),
    "inktlaarzen": ("voeten", "Inktlaarzen", NACHT, GOUD), "inktwanten": ("handschoenen", "Inktwanten", INKT, PAPIER), "inktmantel": ("cape", "Kantlijnmantel", PAPIER, INKT),
    "puntring": ("ring", "Puntring", INKT, GOUD), "kommaring": ("ring", "Kommaring", GOUD, INKT), "leesketting": ("ketting", "Leeslintketting", KAFT, GOUD),
    "letteroorbel": ("oorbel", "Letteroorbel", GOUD, KAFT), "bladarmband": ("armband", "Bladwijzerarmband", ROOS, PAPIER),
}
KLASSE = {"ridder": "Kaft", "jager": "Vouw", "magier": "Inkt"}
FLAVOUR = {
    "kafthelm": ["Met een gouden hoekje. Tegen stoten en tegen saai.", "Op de achterkant staat waar hij over gaat."], "kaftkuras": ["Harde kaft. Zacht van binnen.", "Er zit een leeslint in. Van jou."],
    "kaftbroek": ["Gebonden met garen, niet met lijm.", "Kraakt een beetje als je hem voor het eerst opendoet."], "kaftlaarzen": ["Voor wie van begin tot eind loopt.", "De zolen zijn genummerd."],
    "kaftwanten": ["Om bladzijden mee om te slaan. Zachtjes.", "Ruiken naar oude boeken. Dat is een compliment."], "kaftmantel": ["De titel is weggesleten. Iets met kaas.", "Staat goed op een plank."],
    "vouwhoed": ["Gisteren nog een krant.", "Vaart ook, als het moet."], "vouwvest": ["Zestien keer gevouwen, en toen paste het.", "Niet wassen. Echt niet."],
    "vouwbroek": ["Met een heel scherpe vouw.", "Ritselt als je sluipt. Sorry."], "vouwlaarzen": ["Licht als een vliegtuigje.", "Links is een bootje, rechts ook."],
    "vouwwanten": ["Pas op: papier snijdt. Deze niet.", "Er staat nog een som op."], "vouwmantel": ["Houd hem niet in de wind. Of juist wel.", "Iemand tekende er een zon op."],
    "inkthoed": ["De punt druppelt soms.", "Wie hem opzet, weet opeens een woord."], "inktgewaad": ["Geverfd in één plons.", "Laat geen vlekken na. Meestal."],
    "inktrok": ["Donkerblauw, als het uur na het voorlezen.", "In de zak zit een punt. Die is van jou."], "inktlaarzen": ["Ze schrijven je voetstappen op.", "Elke stap een zin."],
    "inktwanten": ["Schoon aan de buitenkant.", "Met een gat voor de vinger die het verhaal aanwijst."], "inktmantel": ["Breed genoeg om iets in de marge te schrijven.", "Er staat heel klein: let op!"],
    "puntring": ["Een nette punt. Het einde van iets.", "Hij is ergens het einde van. Nu van je vinger."], "kommaring": ["Nog even wachten, dan mag je.", "De kip begreep er niets van."],
    "leesketting": ["Dan weet je waar je gebleven bent.", "Een stukje van het rode lint. Het boek mist het niet."], "letteroorbel": ["De G van guh. Of van gouda.", "Hangt een beetje scheef, als een Zetfoutje."],
    "bladarmband": ["Je was gebleven bij de kaas.", "Met een ezelsoortje erin."],
}
SPEC = {"leeslintzwaard": "schildridder", "woordenboek": "reuzenkussen", "vouwboog": "scherpschutter", "nietkruisboog": "strikkenzetter", "ganzenveer": "sterrenwever",
        "leeslampstaf": "zegenzanger"}


def _veertop(d):
    d.rect(11, 0, 12, 7, (250, 248, 240))
    d.rect(9, 2, 10, 6, (226, 224, 236))
    d.px(13, 3, (226, 224, 236))
    d.px(8, 8, INKT)


def _lamptop(d):
    d.disc(11.5, 4.5, 3.2, (255, 226, 130))
    d.disc(11.5, 4.5, 1.6, (255, 250, 220))
    d.rect(9, 0, 14, 1, (92, 160, 110))


def _naaldtop(d):
    d.disc(11.5, 4.5, 3.0, (206, 60, 90))
    d.px(10, 3, (240, 130, 150))
    d.px(13, 6, (160, 40, 70))


WAPENS = {
    "leeslintzwaard": ("Leeslintzwaard", lambda: zwaard(PAPIER, KAFT), ["Een bladwijzer met een scherpe mening.", "Voor de ridder die precies weet waar hij gebleven was."]),
    "woordenboek": ("Het Dikke Woordenboek", lambda: knots(LEER, KAFT), ["Opgezocht: BONK. Zie ook: AU.", "Alle woorden, in één klap."]),
    "vouwboog": ("Vouwboog", lambda: boog(PAPIER, VOUW), ["Schiet pijlen die ooit vliegtuigjes waren.", "Niet in de regen gebruiken. Doe het toch."]),
    "nietkruisboog": ("Nietkruisboog", lambda: kruisboog(GRIJS, KAFT), ["Klik. Vast.", "Nietes."]),
    "ganzenveer": ("Ganzenveer", lambda: staf(_veertop), ["Schrijft vanzelf, maar alleen over zichzelf.", "Uit de grote inktpot. Hij miste hem al."]),
    "leeslampstaf": ("Leeslampstaf", lambda: staf(_lamptop), ["Nog één bladzijde. Echt.", "Geeft warm licht en goede raad."]),
}
# the wolf's named items: type: (item id, name, flavour, effect, icon, handheld)
ITEMS = {
    "z9baas_breinaald": ("vr_z9_baas_breinaald", "Reuzenbreinaald", "Eén recht, één averecht, één BONK.", "elke 12 seconden doet je volgende klap 38%% meer",
                         lambda: zwaard((246, 226, 190), (206, 60, 90)), True),
    "z9baas_niesboog": ("vr_z9_baas_niesboog", "Hatsjoeboog", "Gezondheid.", "15%% kans op een niesje: je doel krijgt 30%% van de klap er nog eens bij", lambda: boog(GRIJS, (238, 246, 255)), True),
    "z9baas_kluwenstaf": ("vr_z9_baas_kluwenstaf", "Kluwenstaf van Oma", "Er zit nog een halve sok aan.", "je elementen doen 9%% meer", lambda: staf(_naaldtop), True),
    "z9baas_slaapmuts": ("vr_z9_baas_slaapmuts", "Slaapmuts van Oma", "Ruikt naar soep en natte wolf.", "8%% minder schade van bazen",
                         lambda: vw.icoon("hoofd", (236, 110, 140), (250, 246, 240), None, 9801), False),
    "z9baas_sjaal": ("vr_z9_baas_sjaal", "Vergeten Sjaal", "Hij vergeet hem elke keer. Nu is hij van jou.", "in Het Opengeslagen Boek 8%% minder schade",
                     lambda: z4.nieuw_icoon("cape", (72, 150, 110), (250, 246, 240), 9802), False),
}
ENTITEITEN = {"doornrank": "Doornrank", "kabouter": "Boze Kabouter", "slaapmutswolf": "Slaapmutswolf", "inktvlek": "Morsige Inktvlek", "ezelsoor": "Ezelsoor", "zetfoutje": "Zetfoutje",
              "vouwvogel": "Vouwvogel"}
TIPS = {
    "doornrank": "Rode kegel = hij zwiept met zijn armen. Paarse cirkel onder je = een wortel die je vasthoudt: stap eruit!",
    "kabouter": "Rode cirkel om hem heen = hij stampt! Stapje achteruit. Bijna op? Dan wordt hij nog bozer en loopt hij sneller.",
    "slaapmutswolf": "Paarse kegel = hij gaapt. Gapen is besmettelijk: wie erin staat, gaat een tijdje langzamer. Loop om hem heen.",
    "inktvlek": "Rode cirkel = hij spat! Geraakt? Dan zit er even een vlek op je scherm (uit te zetten bij Instellingen: Effecten).",
    "ezelsoor": "Draait hij zijn achterste naar je toe? Dan bokt hij! Rode kegel achter hem: ga aan de voorkant staan.",
    "zetfoutje": "Hij loopt achteruit en zegt alles verkeerd om. Rode streep = hij gooit met losse letters. Stap opzij.",
    "vouwvogel": "Rode streep = hij vouwt zich tot een pijl en duikt. Stap opzij, dan zit hij even met zijn punt in de grond.",
}
# what it says when it is cheered up (VERHAAL9 6.2 first, then one or two of the same kind); every line = parts shown one after the other
AFLOOP = {
    "doornrank": [["*(gaat open: een roos)*", "Dat kriebelt.", "Ga door."], ["Ik was niet boos.", "Ik zat nog dicht."]],
    "kabouter": [["Vroeger was ik tuinkabouter.", "Toen was er een tuin."], ["Ik mopper niet.", "Dit is mijn blije gezicht."], ["Heeft u een kruiwagen?", "Zomaar, om bij te staan."]],
    "slaapmutswolf": [["*(krult zich op)*", "Eindelijk.", "Zegt iemand welterusten?"], ["Nog één bladzijde...", "...zzz."]],
    "inktvlek": [["*(trekt samen tot een nette punt)*", "Zo.", "Nu ben ik ergens het einde van."], ["Pardon voor uw bladzijde.", "Ik droog wel op."]],
    "ezelsoor": [["*(strijkt zichzelf glad)*", "Ik bewaarde alleen de plek. Voor jou.", "Je was gebleven bij de kaas."], ["I-a.", "Dat staat ook in het boek. Bladzijde 13."]],
    "zetfoutje": [["Dnak je wle.", "Eh. Dank je wel!", "Ik stond verkeerd om!"], ["Ik ben goed terechtgekomen.", "In een woord! In een wóórd!"]],
    "vouwvogel": [["*(vouwt zich open: een tekening van een zon)*", "Dat stond er dus op."], ["Iemand heeft mij getekend.", "Met krijt. Voor zijn oma."]],
}
BRAND = [["*(vouwt zich open: zwartgeblakerde randen, een bergje)*", "Dat bergje stond er gister nog hoger op."], ["*(vouwt zich open: een bergje, wat platter)*", "Er heeft iets op gezeten."],
         ["*(vouwt zich open: een bergje, bijna plat)*", "Dat stond er dus ook op. Zeg het maar niet tegen de berg."]]
# the Zetfoutje shouts while it fights: everything the wrong way round
VERKEERD = ["!pots", "Ik ga jou opvolijkren!", "Pas po!", "Ik ben een htoofdletter!", "Dat staat niet mi de tekst!", "Guh? Hug!"]
LEIDERS = {"rozenknop": "Oude Rozenknop", "grommel": "Opperkabouter Grommel", "wakkere_wim": "Wakkere Wim", "grote_klad": "De Grote Klad", "kreukel": "Koning Kreukel",
           "drukfout": "De Drukfuot"}
HUISDIEREN = {
    "boekenwurmpje": ("Boekenwurmpje", "Leest alles wat los zit. Eet soms een komma op. Burp. Pardon. Ren zo hard je kunt, hij blijft op bladzijde twee.", "Alle 32 verloren slotzinnen in Het Opengeslagen Boek."),
    "schaakpionnetje": ("Schaakpionnetje", "Doet één stapje per keer, recht vooruit. Wil ooit dame worden. Heeft geen haast.", "Een quest bij het reuzenschaakbord in Guhland."),
}
ALTIJD = {"boekenwurmpje": "Wijsheid +4 (hij leest je voor)", "schaakpionnetje": "Verdediging +7 (hij staat altijd voor je)"}
Z = "vadsrijk.z9wezens."
B = "vadsrijk.z9bazen."
TEKSTEN = {
    Z + "kleur": "De kleur komt terug!",
    Z + "duizel": "Plok. In de grond.",
    Z + "boos": "NU BEN IK PAS BOOS!",
    Z + "gaap": "Gaaaaap...",
    Z + "spat": "Spat!",
    Z + "bok": "I-A!",
    Z + "wortel": "Gevangen!",
    Z + "wurm.blad": "Boekenwurmpje leest voor: %s",
    Z + "wurm.burp": "Burp. Pardon. Dat was een komma.",
    "entity.guhs.vr_z9_baas_wolf": "De Grote Boze Wolf",
    "entity.guhs.vr_z9_baas_dakstuk": "Stuk dak",
    "entity.guhs.vr_z9_baas_zakdoek": "Zakdoek Maat Wolf",
    "entity.guhs.vr_z9_baas_kluwen": "Kluwen wol",
    "item.guhs.vr_z9_baas_trofee_wolf": "Trofee: De Grote Boze Wolf",
    B + "baas.wolf": "De Grote Boze Wolf",
    B + "baas.wolf.onder": "Hij is heel boos. Of heel verkouden.",
    B + "tip.baas_wolf.titel": "De Grote Boze Wolf",
    B + "tip.baas_wolf": "Zwellen zijn wangen (HAAA...)? Dan komt de niesgolf: uit de paarse kegel, anders waai je weg. Pak een stuk dak op (rechtsklik) en loop ermee naar hem toe: in zijn mond ermee! "
                         "Slaapt oma? Afblijven, anders krijg je een knuffel. Blauw veld aan het eind: ga erin staan en houd hem de zakdoek voor.",
    B + "loot.guhddelijk": "%s vond een Guhddelijk stuk: %s!",
    B + "slaapt": "Hij zit te snuffelen en hoort je niet. Tik hem aan (rechtsklik) als jullie er klaar voor zijn.",
    B + "immuun.wolf": "Hij is even achter een huis. Er ritselt iets met knopen.",
    B + "wolf.tik": "De Grote Boze Wolf zit te snuffelen. Rechtsklik om hem aan te tikken (neem vrienden mee).",
    B + "wolf.op.1": "WIE. ROOK. NAAR. KAAS.",
    B + "wolf.op.2": "...Ik weet het niet. Mijn neus zit dicht. Maar ik voel het in mijn buik.",
    B + "wolf.haaa": "HAAA...",
    B + "wolf.hatsjoe": "...HATSJOE!",
    B + "wolf.dakstuk": "Je hebt een stuk dak. Loop naar de wolf en gooi het in zijn mond!",
    B + "wolf.dakstuk.al": "Je hebt je handen al vol dak.",
    B + "wolf.mjam.0": "Mjam. Wafel? Ik proef wafel!",
    B + "wolf.mjam.1": "Mjam. Kaas? Ik proef kaas! Denk ik.",
    B + "wolf.mjam.2": "Mjam. Peperkoek? Ik proef peperkoek!",
    B + "wolf.mjam.kaart": "Mjam!",
    B + "wolf.mjam.kaart.onder": "Hij kauwt. Nu!",
    B + "wolf.slik": "De nies schiet naar binnen. Hup.",
    B + "wolf.liggen": "Ik moet even liggen.",
    B + "wolf.fase2": "Oma?",
    B + "wolf.fase2.onder": "Slaapt ze? Niet slaan. Verstrikt? Laat je lostrekken.",
    B + "wolf.oma.1": "Ik ben het maar, jullie oma! Kom eens dichterbij met dat dak!",
    B + "wolf.oma.2": "Die is VERSTOPT, lieverd.",
    B + "wolf.oma.jij": "\"Oma, wat heb je een grote neus.\"",
    B + "wolf.brei": "Eén recht, één averecht!",
    B + "wolf.kluwen": "Vang, schat! Het wordt een trui!",
    B + "wolf.kluwen.help": "%s zit vast in de wol! Klik op de kluwen om te helpen.",
    B + "wolf.kluwen.los": "Je trekt %s los uit de wol.",
    B + "wolf.slaap": "Oma doet een dutje. Zzz. (Eén oog staat open.)",
    B + "wolf.slaap.kaart": "Oma slaapt",
    B + "wolf.slaap.kaart.onder": "Niet slaan!",
    B + "wolf.knuffel": "Kom maar bij oma. Zo. Lekker warm, hè?",
    B + "wolf.wakker": "Niemand? Echt niemand? O. ...Nu ben ik echt wakker geschrokken.",
    B + "wolf.wakker.kaart": "Wakker geschrokken!",
    B + "wolf.wakker.kaart.onder": "Hij is even van slag. Nu!",
    B + "wolf.muts": "Hoe wisten jullie het? Was het de staart? Het is altijd de staart.",
    B + "wolf.fase3": "Uitgeblazen",
    B + "wolf.fase3.onder": "Ga in het blauwe veld staan: houd hem de zakdoek voor!",
    B + "wolf.tsjie.1": "...tsjie.",
    B + "wolf.tsjie.2": "...tsj.",
    B + "wolf.tsjie.3": "...ts.",
    B + "wolf.zakdoek": "Een zakdoek! Ga in het blauwe veld staan.",
    B + "wolf.zakdoek.goed": "TOEOEOET.",
    B + "wolf.zakdoek.goed.onder": "Er komt lucht door. Nu!",
    B + "wolf.zakdoek.mis": "Niemand hield de zakdoek vast. ...tsjie.",
    B + "wolf.blij.1": "PRRRRRT.",
    B + "wolf.blij.2": "...Ik ruik gras. Ik ruik papier. Ik ruik... o, wat moeten jullie hier elke dag een trek hebben.",
    B + "wolf.klaar": "Hij gaat zitten met zijn sjaal. Hij komt terug: hij vergeet elke keer zijn sjaal.",
    B + "wolf.weg": "Ik ga wel weer. Er ligt nog een dak bij de buren.",
    B + "wolf.loot": "Ruikt naar soep en natte wolf.",
    "vadsrijk.z3bazen.vast.z9_kluwen": "Je zit verstrikt in de wol! Klik of druk op shift om los te komen, of laat een vriendje op de kluwen klikken.",
    "vadsrijk.z3bazen.vast.z9_knuffel": "Oma houdt je vast. Het is heel warm. Twee tellen maar.",
    "vadsrijk.kern.beleving.fase.vr_z9_baas_wolf.2": "Fase 2: Oma?",
    "vadsrijk.kern.beleving.fase.vr_z9_baas_wolf.3": "Fase 3: Uitgeblazen",
}


def teksten():
    t = dict(TEKSTEN)
    for zone in ("z2bazen", "z3bazen"):                  # (the zone-2/3 engine shows these too)
        t[f"vadsrijk.{zone}.tip.wolf.titel"] = t[B + "tip.baas_wolf.titel"]
        t[f"vadsrijk.{zone}.tip.wolf"] = t[B + "tip.baas_wolf"]
    for k, nl in ENTITEITEN.items():
        t[f"entity.guhs.vr_z9_mob_{k}"] = nl
        t[Z + f"tip.{k}.titel"] = nl
        t[Z + f"tip.{k}"] = TIPS[k]
    for k, regels in list(AFLOOP.items()) + [("vouwvogel_brand", BRAND)]:
        for i, delen in enumerate(regels):
            for j, d in enumerate(delen):
                t[Z + f"afloop.{k}.{i}.{j}"] = d
    for i, v in enumerate(VERKEERD):
        t[Z + f"verkeerd.{i}"] = v
    for k, nl in LEIDERS.items():
        t[Z + f"leider.{k}"] = nl
    for k, (soort, nl, _k, _a) in GEAR.items():
        t[f"item.guhs.vr_z9_mob_{k}"] = nl
        t[f"vadsrijk.loot.{k}"] = nl
    for k, regels in FLAVOUR.items():
        for i, r in enumerate(regels):
            t[f"vadsrijk.loot.{k}.flavour.{i}"] = "\"" + r + "\""
    for k, (nl, _i, fl) in WAPENS.items():
        t[f"item.guhs.vr_z9_{k}"] = nl
        t[f"vadsrijk.loot.{k}"] = nl
        for i, r in enumerate(fl):
            t[f"vadsrijk.loot.{k}.flavour.{i}"] = "\"" + r + "\""
    for k, (iid, naam, fl, eff, _i, _h) in ITEMS.items():
        t["item.guhs." + iid] = naam
        t["vadsrijk.loot." + k] = naam
        t["vadsrijk.loot." + k + ".flavour.0"] = "\"" + fl + "\""
        t["vadsrijk.bazen.effect." + k] = eff
    for h, (naam, tekst, bron) in HUISDIEREN.items():
        t[f"vadsrijk.huisdier.{h}.naam"] = naam
        t[f"vadsrijk.huisdier.{h}.tekst"] = tekst
        t[f"vadsrijk.huisdier.{h}.bron"] = bron
        t[f"vadsrijk.huisdier.{h}.altijd"] = ALTIJD[h]
    return t


# =====================================================================================================================
# writing
# =====================================================================================================================
def controleer(naam, m, anims):
    bones = {b["name"] for b in m["bones"]}
    for an, a in anims.items():
        for b in a["bones"]:
            assert b in bones, f"{naam}: anim {an} moves unknown bone {b}"


def modellen(a):
    """Models, textures and animations from the concept models (only when those folders are there)."""
    if not os.path.isdir(CONCEPT) or not os.path.isdir(CONCEPT8):
        print("vadsrijk_z9wezens: no concept folder, models stay as they are:", CONCEPT)
        return 0
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")

    def schrijf(sub, m, elite=False, n=250):
        g, img = pak(m)
        _json(os.path.join(geo, *sub.split("/"), m["uit"] + ".geo.json"), g)
        _png(os.path.join(a, "textures", *sub.split("/"), m["uit"] + ".png"), img, n)
        if elite:
            _png(os.path.join(a, "textures", *sub.split("/"), m["uit"] + "_elite.png"), vw.elite_gloed(img), 32)
        return img.size

    om = 0
    for naam, looks in WEZENS.items():
        ms = [f() for _n, f in looks]
        for (n, _f), m in zip(looks, ms):
            m["uit"] = n
        gelijk(*ms)
        anims = ANIMS[naam]()
        for q in ["idle", "loop", "aanval", "blij"] + NODIG[naam]:
            assert q in anims, f"{naam}: missing anim {q}"
        blij_m = next(m for m in ms if m["uit"].endswith("_blij"))
        om += anims_om(anims, lambda a, g=ms[0], b=blij_m: b if a == "blij" else g)
        for m in ms:
            controleer(m["uit"], m, anims)
            assert kubussen(m) < 100, f"{m['uit']}: {kubussen(m)} boxes"
            print("  ", m["uit"], kubussen(m), schrijf(SUB, m, elite="_blij" not in m["uit"]))
        _json(os.path.join(ani, *SUB.split("/"), naam + ".animation.json"), anim_bestand(anims))
    for pet, bron in PETS.items():
        m = m_gewoon(bron, "huisdier_" + pet)
        anims = pet_anims(pet, m)
        om += anims_om(anims, lambda a, g=m: g)
        controleer(pet, m, anims)
        print("   pet", pet, kubussen(m), schrijf(SUB, m))
        _json(os.path.join(ani, *SUB.split("/"), "huisdier_" + pet + ".animation.json"), anim_bestand(anims))
    looks, voorwerpen = wolf_modellen()
    anims = a_wolf()
    for q in W_NODIG:
        assert q in anims, "wolf: missing anim " + q
    W_LOOK = {"brei": "wolf_oma", "gooi": "wolf_oma", "slaap": "wolf_oma", "knuffel": "wolf_oma", "schrik": "wolf_oma", "tsjie": "wolf_leeg", "toeter": "wolf_leeg", "blij": "wolf_sjaal"}
    om += anims_om(anims, lambda a: looks[W_LOOK.get(a, "wolf")])
    print("   ", om, "keyframes in GeckoLib's order")
    for n, m in looks.items():
        controleer(n, m, anims)
        print("   ", n, kubussen(m), schrijf(BSUB, m))
    anims.update(tvfx.generiek({b["name"] for b in looks["wolf"]["bones"]}))
    _json(os.path.join(ani, *BSUB.split("/"), "wolf.animation.json"), anim_bestand(anims))
    for n, m in voorwerpen.items():
        an = a_voorwerp(n)
        controleer(n, m, an)
        print("   ", n, kubussen(m), schrijf(BSUB, m))
        _json(os.path.join(ani, *BSUB.split("/"), n + ".animation.json"), anim_bestand(an))
    return len(WEZENS)


def _item(a, w, item, tex, icoon, handheld=False):
    pad = os.path.join(a, "textures", "item", *tex.split("/")) + ".png"
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    if isinstance(icoon, Image.Image):
        vw._png(pad, icoon)
    elif hasattr(icoon, "png"):
        icoon.png(pad)
    else:
        vw._png(pad, Image.fromarray(np.asarray(icoon).astype(np.uint8)))
    w(os.path.join(a, "items", item + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + item}})
    w(os.path.join(a, "models", "item", item + ".json"), {"parent": "minecraft:item/handheld" if handheld else "minecraft:item/generated",
                                                          "textures": {"layer0": "guhs:item/" + tex}})


def vlek_textuur():
    """The ink blot on the screen: a round middle, a rim of drops, soft in the middle (you can look through it)."""
    n = 128
    rng = np.random.default_rng(13)
    yy, xx = np.mgrid[0:n, 0:n]
    a = np.zeros((n, n))
    r = np.hypot(xx - 64, yy - 64)
    h = np.arctan2(yy - 64, xx - 64)
    rand = 34 + 5 * np.sin(h * 5 + 1) + 4 * np.sin(h * 9) + 2.5 * np.sin(h * 14 + 2)
    a[r < rand] = 1
    for _ in range(26):
        k, d = rng.uniform(0, 2 * np.pi), rng.uniform(38, 60)
        x, y, g = 64 + np.cos(k) * d, 64 + np.sin(k) * d, rng.uniform(1.5, 5.5)
        a[np.hypot(xx - x, yy - y) < g] = 1
    img = np.zeros((n, n, 4), np.uint8)
    img[..., :3] = INKT
    glans = np.hypot(xx - 52, yy - 50) < 7
    img[glans, :3] = INKTL
    img[..., 3] = (a * np.where(r < 26, 150 + r * 2.4, 225)).astype(np.uint8)
    return Image.fromarray(img)


def iconen(a, w=vw._schrijf_json):
    for i, (k, (soort, _nl, kl, acc)) in enumerate(GEAR.items()):
        if soort in ("hoofd", "borst", "benen", "voeten"):
            ic = vw.icoon(soort, kl, acc, None, 9700 + i)
        elif soort in ("ring", "ketting", "oorbel"):
            ic = z2.sieraad_icoon(soort, kl, acc, 9700 + i)
        else:
            ic = z4.nieuw_icoon(soort, kl, acc, 9700 + i)
        _item(a, w, "vr_z9_mob_" + k, f"{SUB}/{k}", ic)
    for k, (_nl, icoon, _fl) in WAPENS.items():
        _item(a, w, "vr_z9_" + k, f"{SUB}/{k}", icoon(), handheld=True)
    for t, (iid, _n, _f, _e, icoon, hand) in ITEMS.items():
        _item(a, w, iid, f"{BSUB}/{t}", icoon(), hand)
    _item(a, w, "vr_z9_baas_trofee_wolf", f"{BSUB}/trofee_wolf", z3.trofee_icoon((96, 104, 132), 9810))
    _png(os.path.join(a, "textures", "gui", "vr_z9_vlek.png"), vlek_textuur())


def uiterlijken(a, w=vw._schrijf_json):
    """The worn look of every armour piece: vanilla iron (Kaft), leather (Vouw) or gold (Inkt) as the shape, tinted."""
    import glob
    import zipfile
    from io import BytesIO
    jars = sorted(j for p in (".", os.path.join("..", "guhs_vw_client"), os.path.join("..", "guhs_vw_z9"), os.path.join("..", "guhs_vw_z8")) for j in
                  glob.glob(os.path.join(p, "build", "moddev", "artifacts", "minecraft-patched-26.1.2*.jar")) if "sources" not in j)
    bron = {}
    if jars:
        with zipfile.ZipFile(jars[0]) as zf:
            for laag in ("humanoid", "humanoid_leggings"):
                for stof in ("iron", "gold", "leather"):
                    try:
                        bron[laag, stof] = Image.open(BytesIO(zf.read(f"assets/minecraft/textures/entity/equipment/{laag}/{stof}.png"))).convert("RGBA")
                    except KeyError:
                        pass
    for hid, (soort, _nl, kl, _acc) in GEAR.items():
        if soort not in ("hoofd", "borst", "benen", "voeten"):
            continue
        stof = "iron" if hid.startswith("kaft") else "leather" if hid.startswith("vouw") else "gold"
        uid = "vr_z9_mob_" + hid
        w(os.path.join(a, "equipment", uid + ".json"), {"layers": {"humanoid": [{"texture": "guhs:" + uid}], "humanoid_leggings": [{"texture": "guhs:" + uid}]}})
        for laag in ("humanoid", "humanoid_leggings"):
            doel = os.path.join(a, "textures", "entity", "equipment", laag, uid + ".png")
            if (laag, stof) not in bron:
                if not os.path.exists(doel):
                    print("vadsrijk_z9wezens: no minecraft jar (run a gradle build first) for", doel)
                continue
            px = np.asarray(bron[laag, stof]).astype(float).copy()
            l = np.clip((px[..., :3] @ np.array([.3, .59, .11])) / 255 * 1.15, 0, 1)[..., None]
            px[..., :3] = np.array(kl) * l
            os.makedirs(os.path.dirname(doel), exist_ok=True)
            Image.fromarray(px.astype(np.uint8)).save(doel)
    # (the wolf's nightcap has its own worn look)
    if ("humanoid", "leather") in bron:
        uid = "vr_z9_baas_slaapmuts"
        w(os.path.join(a, "equipment", uid + ".json"), {"layers": {"humanoid": [{"texture": "guhs:" + uid}]}})
        px = np.asarray(bron["humanoid", "leather"]).astype(float).copy()
        l = np.clip((px[..., :3] @ np.array([.3, .59, .11])) / 255 * 1.3, 0, 1)[..., None]
        px[..., :3] = np.array((236, 110, 140)) * l
        px[::4, :, :3] = np.array((250, 246, 240)) * l[::4]
        doel = os.path.join(a, "textures", "entity", "equipment", "humanoid", uid + ".png")
        os.makedirs(os.path.dirname(doel), exist_ok=True)
        Image.fromarray(np.clip(px, 0, 255).astype(np.uint8)).save(doel)


def build(h):
    modellen(h.A)
    iconen(h.A, h.w)
    uiterlijken(h.A, h.w)
    for k, v in teksten().items():
        h.lang(k, v, v)   # (en_us gets the same Dutch)


def _direct():
    a = os.path.join("src", "main", "resources", "assets", "guhs")
    n = 0 if "tekst" in sys.argv else modellen(a)
    iconen(a)
    uiterlijken(a)
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(t)
        vw._schrijf_json(p, data)
    print(f"vadsrijk_z9wezens: {OMGEREKEND[0]} rotations about two or more axes put in GeckoLib's order; {n} creatures, {len(PETS)} pets, {len(GEAR) + len(WAPENS) + len(ITEMS)} gear items, {len(t)} texts")


if __name__ == "__main__":
    _direct()
