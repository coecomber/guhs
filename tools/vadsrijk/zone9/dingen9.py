"""Zone 9, slice figuren: the loose models the buildings of the tales leave to a model (Z9_ADDENDUM): the smooth braid, the mirrored swan, the
golden balls, the light mice, the clock hands, the jumping beds, the boots, the big spinning wheel ... Each is one block vr_z9_ding_<id>
(no collision, 16 turns) with a GeckoLib model:
    assets/guhs/geckolib/models/block/vr_z9_ding_<id>.geo.json, .../animations/block/..., textures/entity/vr_z9_ding_<id>.png
and Z9DingenMaten.java (id, box in blocks, view distance). Models: 16 units = 1 block, (0, 0, 0) = the middle of the bottom of the block's
cell, front = -z. Textures are painted with the figure kit of the approved concepts (renders-sprookjes/_bron/npc, read only).
python tools/vadsrijk/zone9/dingen9.py [id ...]            (block json: tools/features/vadsrijk_z9figuren.py)
"""
import copy
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
WERK = os.path.abspath(os.path.join(ROOT, ".."))
sys.path.insert(0, HIER)
sys.path.insert(1, os.path.join(WERK, "renders-sprookjes", "_bron", "npc"))
import figuren9 as F                                          # noqa: E402
from beweging9 import A, s as S, p as P, h as H, tril         # noqa: E402
from nkit import *                                            # noqa: E402,F401,F403
from nkit import N, PL                                        # noqa: E402
import g_n2                                                   # noqa: E402
import g_n3                                                   # noqa: E402
import g_n4                                                   # noqa: E402
import mountkit as K                                          # noqa: E402
from mountkit import sterretjes                               # noqa: E402

GUHS = F.GUHS
D = 4
JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone9", "figuren", "Z9DingenMaten.java")
RIDDERS = os.path.join(WERK, "renders-ridders", "wezens", "_bron", "modellen")
WIT_, CREME, HOUT_, HOUT2, GOUD_, IJZER = (250, 248, 250), (250, 242, 224), (176, 126, 78), (124, 86, 54), (255, 206, 84), (120, 124, 140)
BLUBKLEUR = {"nat": ((206, 60, 92), (118, 170, 230)), "natter": ((246, 170, 120), (110, 196, 190)), "natst": ((255, 222, 120), (140, 150, 226)),
             "plons": ((160, 214, 150), (250, 170, 130)), "spetter": ((130, 196, 240), (250, 214, 110)), "drup": ((184, 150, 226), (200, 160, 226)),
             "handdoek": ((246, 160, 190), (236, 150, 176))}
ZES = ("north", "south", "east", "west", "up", "down")


# ------------------------------------------------------------------------------------------------------------- helpers
def van(m):
    """A kit model as (geometry, image)."""
    geo = copy.deepcopy(m.geo()["minecraft:geometry"][0])
    return geo, Image.fromarray(np.clip(m.textuur(), 0, 255).astype(np.uint8))


def lees(pad, naam):
    with open(os.path.join(pad, naam + ".geo.json"), encoding="utf-8") as f:
        geo = json.load(f)["minecraft:geometry"][0]
    img = Image.open(os.path.join(pad, naam + ".png")).convert("RGBA")
    tw, th = geo["description"]["texture_width"], geo["description"]["texture_height"]
    if img.size != (tw * D, th * D):
        img = img.resize((tw * D, th * D), Image.NEAREST)
    return geo, img


def schuif(geo, d):
    for b in geo["bones"]:
        b["pivot"] = [b["pivot"][i] + d[i] for i in range(3)]
        for c in b.get("cubes", []):
            c["origin"] = [c["origin"][i] + d[i] for i in range(3)]
            if "pivot" in c:
                c["pivot"] = [c["pivot"][i] + d[i] for i in range(3)]


def doos(geo):
    """The box of the model in blocks (render x), with every bone's rest turn; turned boxes by their corners."""
    W = K.bone_mats({"g": geo})
    pts = []
    for b in geo["bones"]:
        for c in b.get("cubes", []):
            o, z = np.array(c["origin"], float), np.array(c["size"], float)
            M = W[b["name"]]
            if c.get("rotation"):
                pv = np.array([-c["pivot"][0], c["pivot"][1], c["pivot"][2]])
                M = M @ K.T(pv) @ K.M4(K.rotm(c["rotation"])) @ K.T(-pv)
            for i in range(8):
                q = o + z * [(i >> k) & 1 for k in range(3)]
                pts.append((M @ np.array([-q[0], q[1], q[2], 1.0]))[:3])
    pts = np.array(pts) / 16
    return pts.min(0), pts.max(0)


def erbij(geo, img, m, ouder):
    """The bones of kit model m come along in this geometry (its root bones hang on bone ouder); the textures one under the other."""
    g2, i2 = van(m)
    for b in g2["bones"]:
        b.setdefault("parent", ouder)
    uit = Image.new("RGBA", (max(img.width, i2.width), img.height + i2.height), (0, 0, 0, 0))
    uit.paste(img, (0, 0))
    uit.paste(i2, (0, img.height))
    for v in F.vlakken(g2):
        v["uv"][1] += img.height / D
    geo["bones"] += g2["bones"]
    return uit


def per_vlak(geo):
    """Box uv -> a rectangle per face (so the packer can take it)."""
    for b in geo["bones"]:
        for c in b.get("cubes", []):
            if isinstance(c.get("uv"), list):
                u, v = c["uv"]
                x, y, z = c["size"]
                c["uv"] = {"north": {"uv": [u + z, v + z], "uv_size": [x, y]}, "east": {"uv": [u, v + z], "uv_size": [z, y]},
                           "west": {"uv": [u + z + x, v + z], "uv_size": [z, y]}, "south": {"uv": [u + z + x + z, v + z], "uv_size": [x, y]},
                           "up": {"uv": [u + z, v], "uv_size": [x, z]}, "down": {"uv": [u + z + x, v], "uv_size": [x, z]}}


class Groot:
    """For models of many blocks: boxes with a few hand-painted patches (64 x 64 pixels) instead of 4 pixels per unit."""

    def __init__(self, naam):
        self.naam, self.bones, self.bmap, self.lap, self.namen = naam, [], {}, [], {}
        self.rng = np.random.default_rng(len(naam) * 7 + 1)

    def bone(self, naam, pivot=(0, 0, 0), parent=None):
        b = {"name": naam, "pivot": [float(v) for v in pivot], "cubes": []}
        if parent:
            b["parent"] = parent
        self.bones.append(b)
        self.bmap[naam] = b

    def stof(self, naam, k, soort="effen", k2=None):
        a = np.zeros((64, 64, 4), np.float32)
        a[..., :3] = k
        a[..., 3] = 255
        rng = np.random.default_rng(len(self.lap) + 5)
        yy, xx = np.mgrid[0:64, 0:64]
        if soort == "haar":                                   # strands along v
            lijn = np.repeat(rng.uniform(.70, 1.12, 32), 2)
            lijn = (lijn + np.roll(lijn, 1)) / 2
            a[..., :3] *= lijn[None, :, None]
            a[..., :3] *= (1 + .07 * np.sin(yy / 64 * 2 * math.pi + xx * .2))[..., None]
        elif soort == "hout":
            a[..., :3] *= np.repeat(rng.uniform(.86, 1.06, 16), 4)[None, :, None]
            a[(yy % 21 == 0), :3] *= .8
        elif soort == "lint":
            a[(xx < 5) | (xx > 58), :3] = k2
        a[..., :3] += rng.normal(0, 2, (64, 64, 1))
        self.namen[naam] = len(self.lap)
        self.lap.append(np.clip(a, 0, 255))

    def vlak(self, lap, w, h):
        n = self.namen[lap]
        u0, v0 = (n % 4) * 16, (n // 4) * 16
        w, h = max(.5, min(15.5, w)), max(.5, min(15.5, h))
        return {"uv": [round(u0 + .25 + float(self.rng.uniform(0, 15.5 - w)), 2), round(v0 + .25 + float(self.rng.uniform(0, 15.5 - h)), 2)],
                "uv_size": [round(w, 2), round(h, 2)]}

    def b(self, bone, c, s_, lap, rot=None, pivot=None, weg=()):
        uv = {}
        for z, (w, h) in zip(ZES, ((s_[0], s_[1]), (s_[0], s_[1]), (s_[2], s_[1]), (s_[2], s_[1]), (s_[0], s_[2]), (s_[0], s_[2]))):
            if z not in weg:
                uv[z] = self.vlak(lap, w, h)
        d = {"origin": [c[i] - s_[i] / 2 for i in range(3)], "size": [float(v) for v in s_], "uv": uv}
        if rot is not None:
            d["rotation"], d["pivot"] = [float(v) for v in rot], [float(v) for v in (pivot if pivot is not None else c)]
        self.bmap[bone]["cubes"].append(d)

    def stang(self, bone, p0, p1, w, d, lap, n2=None, rol=0.0, weg=("up", "down")):
        """A bar from p0 to p1; n2 = where its z side looks; rol = turned about itself (degrees)."""
        p0, p1 = np.array(p0, float), np.array(p1, float)
        sp = np.array([-1.0, 1, 1])
        a, e = p0 * sp, p1 * sp                                # render space (x mirrored)
        t = (e - a) / np.linalg.norm(e - a)
        z = np.array(n2, float) * sp if n2 is not None else (np.array([0, 0, 1.0]) if abs(t[2]) < .9 else np.array([1.0, 0, 0]))
        x = np.cross(t, z)
        x /= np.linalg.norm(x)
        z = np.cross(x, t)
        if rol:
            r = math.radians(rol)
            x, z = x * math.cos(r) + z * math.sin(r), z * math.cos(r) - x * math.sin(r)
        R = np.stack([x, t, z], 1)
        by = math.asin(max(-1, min(1, R[0, 2])))
        ax = math.atan2(-R[1, 2], R[2, 2])
        cz = math.atan2(-R[0, 1], R[0, 0])
        L = float(np.linalg.norm(e - a))
        mid = (p0 + p1) / 2
        self.b(bone, mid, (w, L, d), lap, (-math.degrees(ax), -math.degrees(by), math.degrees(cz)), mid, weg)

    def klaar(self):
        r = (len(self.lap) + 3) // 4
        t = np.zeros((r * 64, 256, 4), np.uint8)
        for i, a in enumerate(self.lap):
            t[(i // 4) * 64:(i // 4) * 64 + 64, (i % 4) * 64:(i % 4) * 64 + 64] = a.astype(np.uint8)
        geo = {"description": {"identifier": "geometry." + self.naam, "texture_width": 64, "texture_height": r * 16, "visible_bounds_width": 5,
                               "visible_bounds_height": 4, "visible_bounds_offset": [0, 1.5, 0]}, "bones": self.bones}
        return geo, Image.fromarray(t), "ruw"


def stil():
    return A(2.0)


def wieg(bone="root", L=6.0, dy=.8, r=1.5):
    a = A(L)
    a.pos(bone, lambda t: (0, dy * S(t, L / 2), 0)).rot(bone, lambda t: (r * S(t, L), 0, r * S(t, L / 2, .2)))
    return a


# ------------------------------------------------------------------------------------------------------------- 01 the braid
VLUCHT = [(34, 28, 62, -44), (28, 13, -44, -384), (13, 0, -384, -713)]   # = sprookje_01.VLUCHT: y0, y1, angle0, angle1
VLECHT_CEL = (4, 36, 7)   # the block's cell (tale 01 local, shifted by DZ like sprookje_01): free air above the first step


def braid_hoogte(a):
    for (y0, y1, a0, a1) in VLUCHT:
        if a1 <= a <= a0:
            return y0 + (y1 - y0) * (a0 - a) / (a0 - a1)
    return 34.0 if a > 62 else 0.0


def vlecht():
    """Smooth hair over the braid of blocks: three strands in half turns (eight-sided bars), a roll of hair along the outer rim, ribbons, bows,
    flowers, and the tail that curls on the lawn. The walking surface stays the blocks: the strands lie at it or just under it."""
    g = Groot("vlecht")
    for i, k in enumerate(((238, 176, 84), (224, 154, 66), (248, 196, 104))):
        g.stof(f"haar{i}", k, "haar")
    g.stof("roze", (238, 116, 168), "lint", (214, 84, 140))
    g.stof("mint", (136, 214, 190), "lint", (104, 186, 162))
    g.stof("wit", (252, 250, 252))
    g.stof("geel", (255, 214, 90))
    g.stof("blos", (250, 176, 206))
    g.bone("root")

    def straal(a):                                             # middle of the stair; the radii of the flights flow into one another
        return float(np.interp(a, (-713, -384, -60, -30, 62), (7.95, 7.9, 7.9, 9.15, 9.15)))
    o = np.array([VLECHT_CEL[0] + .5, VLECHT_CEL[1], VLECHT_CEL[2] + .5])

    def pt(v):                                                 # tale local (blocks) -> model units
        w = (np.asarray(v, float) - o) * 16
        return (-w[0], w[1], w[2])

    def ri(v):
        return (-v[0], v[1], v[2])
    path, breed = [], []
    for a in np.arange(60, -706, -2.0):
        c = math.radians(a)
        path.append((straal(a) * math.cos(c), braid_hoogte(a) - .95, straal(a) * math.sin(c)))
        breed.append(2.15)
    q = np.array([(8.2, .35, 1.6), (8.4, .3, 4.0), (8.8, .3, 7.5), (10.5, .3, 10.5), (13.5, .3, 11.5), (16.0, .3, 9.5), (16.4, .3, 6.4), (14.6, .3, 4.2), (12.8, .3, 4.5)])
    for i in range(len(q) - 1):                                # the tail on the lawn
        for t in np.linspace(0, 1, 9)[:-1]:
            path.append(tuple(q[i] + (q[i + 1] - q[i]) * t))
            breed.append(float(np.interp(i + t, (0, 1, 5, 7.6), (1.7, 1.5, 1.2, .55))))
    path = np.array(path)
    kern = np.ones(5) / 5
    gl = np.pad(path, ((2, 2), (0, 0)), mode="edge")
    path = np.stack([np.convolve(gl[:, k], kern, "valid") for k in range(3)], 1)
    L_ = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(path, axis=0), axis=1))])
    n = int(L_[-1] / 1.0)
    t = np.linspace(0, L_[-1], n)
    Pn = np.stack([np.interp(t, L_, path[:, k]) for k in range(3)], 1)
    R = np.interp(t, L_, breed)
    T_ = np.gradient(Pn, axis=0)
    T_ /= np.linalg.norm(T_, axis=1, keepdims=True)
    n1 = np.cross(T_, (0, 1, 0))
    n1 /= np.linalg.norm(n1, axis=1, keepdims=True)
    n2 = np.cross(n1, T_)
    fase = np.concatenate([[0], np.cumsum(np.diff(t) * 2 * math.pi / (3.4 * (R[1:] + R[:-1]) / 2))])
    for k in range(3):
        f = fase + k * 2 * math.pi / 3
        c = Pn + n1 * (R * .56 * np.sin(f))[:, None] + n2 * (R * .20 * np.sin(2 * f))[:, None]
        for i in range(n - 1):
            d = c[i + 1] - c[i]
            m = d / np.linalg.norm(d) * .16
            w = R[i] * .50 * 16
            for rol in (0, 45):
                g.stang("root", pt(c[i] - m), pt(c[i + 1] + m), w * (1.16 if rol else 1.0), w * (.86 if rol else 1.0), f"haar{k}", ri(n2[i]), rol)
    # the roll along the rim (hides the block bump outside)
    hoek = np.arange(50, -706, -5.2)
    rol_ = []
    for a in hoek:
        c = math.radians(a)
        r1 = float(np.interp(a, (-713, -400, -370, -60, -30, 62), (9.75, 9.75, 9.55, 9.55, 10.8, 10.8)))
        rol_.append((r1 * math.cos(c), braid_hoogte(a) + .18, r1 * math.sin(c), math.cos(c), math.sin(c)))
    for i in range(len(rol_) - 1):
        a, b = np.array(rol_[i]), np.array(rol_[i + 1])
        for rol in (0, 45):
            g.stang("root", pt(a[:3]), pt(b[:3] + (b[:3] - a[:3]) * .10), 25 if rol else 23, 22 if rol else 24, f"haar{(i // 2) % 3}", (-a[3], 0, a[4]), rol + 8 * ((i % 3) - 1))
    # ribbons with a bow on the outside
    up = np.array([0, 1.0, 0])
    for j, a in enumerate((20, -110, -235, -360, -480, -600)):
        kl = ("roze", "mint")[j % 2]
        c, s_ = math.cos(math.radians(a)), math.sin(math.radians(a))
        r1 = 11.45 if a > -44 else 10.25
        v = np.array([r1 * c, braid_hoogte(a) - .1, r1 * s_])
        tn, ui = np.array([-s_, 0, c]), np.array([c, 0, s_])
        for dy in (-.9, 0, .7):                                # band round the outside and the belly
            g.stang("root", pt(v + up * (dy - .35) - ui * .25 - tn * 1.0), pt(v + up * (dy - .35) - ui * .25 + tn * 1.0), 10, 5, kl, ri(ui), weg=())
        for q_ in (-1, 1):
            g.stang("root", pt(v + ui * .2), pt(v + tn * q_ * 1.5 + up * .75 + ui * .25), 17, 8, kl, ri(ui), weg=())
            g.stang("root", pt(v + ui * .2), pt(v + tn * q_ * 1.45 + up * .05 + ui * .3), 13, 7, kl, ri(ui), weg=())
            g.stang("root", pt(v + ui * .2 - up * .2), pt(v + tn * q_ * .9 - up * 1.9 + ui * .15), 11, 4, kl, ri(ui), weg=())
        g.b("root", pt(v + ui * .35), (9, 9, 9), kl)
    # flowers, here and there on the roll
    rng = np.random.default_rng(4)
    for j, a in enumerate(np.arange(40, -700, -31)):
        i = int(np.argmin(np.abs(hoek - a)))
        x, y, z, c, s_ = rol_[i]
        v = np.array([x + c * .72, y + float(rng.uniform(-.3, .4)), z + s_ * .72])
        k = ("wit", "blos")[j % 2]
        tn, ui = np.array([-s_, 0, c]), np.array([c, 0, s_])
        g.stang("root", pt(v - tn * .6), pt(v + tn * .6), 9, 2.4, k, ri(ui), weg=())
        g.stang("root", pt(v - up * .6), pt(v + up * .6), 9, 2.2, k, ri(ui), weg=())
        g.stang("root", pt(v + ui * .02 - up * .2), pt(v + ui * .02 + up * .2), 6.4, 4, "geel", ri(ui), weg=())
    return g.klaar(), stil(), 110


def haarsliert():
    """From Vlechtje's head over the balcony floor to the first step: four and a half blocks of thick hair, laid along -z (the block stands at
    her feet, turned to where the braid goes)."""
    g = Groot("haarsliert")
    for i, k in enumerate(((238, 176, 84), (224, 154, 66), (248, 196, 104))):
        g.stof(f"haar{i}", k, "haar")
    g.stof("roze", (238, 116, 168), "lint", (214, 84, 140))
    g.bone("root")
    t = np.linspace(0, 1, 26)
    z, y, x = -t * 74, 3.4 + 1.2 * np.sin(t * 9), 5 * np.sin(t * 4)
    rr = np.interp(t, (0, .2, 1), (5, 8, 12))
    for k in range(3):
        f = t * 15 + k * 2 * math.pi / 3
        c = np.stack([x + rr * .55 * np.sin(f), y + rr * .2 * np.sin(2 * f), z], 1)
        for i in range(25):
            for rol in (0, 45):
                g.stang("root", c[i], c[i + 1] + (c[i + 1] - c[i]) * .25, rr[i] * .95, rr[i] * .8, f"haar{k}", (0, 1, 0), rol)
    for q in (-1, 1):
        g.b("root", (x[6] + q * 5, 8, z[6]), (9, 5, 4), "roze", (0, 0, q * 20))
    g.b("root", (x[6], 8, z[6]), (4, 4, 5), "roze")
    return g.klaar(), stil(), 48


def paard():
    """Op-Tijds white horse: grey from waiting. Dozes on its feet."""
    geo, img = lees(RIDDERS, "ridderpaard_a")
    geo["bones"] = [b for b in geo["bones"] if b["name"] not in ("kleed", "zadel", "wapen_r", "wapen_l")]
    a = np.asarray(img).astype(np.float32).copy()
    grijs = a[..., :3].mean(-1, keepdims=True)
    bont = (a[..., :3].max(-1, keepdims=True) - a[..., :3].min(-1, keepdims=True)) > 90   # (the eyes keep their colour)
    vacht = np.clip(grijs * .45 + 128, 0, 255) * np.array([.98, .98, 1.02])
    a[..., :3] = np.where(bont | (grijs < 46), a[..., :3], vacht)
    img = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
    F.schaal(geo, .8)
    i = A(6.0)
    i.rot("nek", lambda t: (9 + 2 * S(t, 6), 0, 0)).rot("hoofd", lambda t: (6 * H(t, 3, 2, .8), 0, 0)).rot("tail", lambda t: (0, 0, 14 * S(t, 1.5) * H(t, .5, 2.5, .4)))
    i.rot("oor_l", lambda t: (0, 0, 16 * P(t, 4.6, .4))).rot("leg_bl", lambda t: (-6 * H(t, 1, 3, .5), 0, 0)).sch("body", lambda t: (1 + .008 * S(t, 3),) * 3)
    return (geo, img), i, 64


# ------------------------------------------------------------------------------------------------------------- 02
def pannenkoek():
    m = N("pannenkoek")
    m.bone("root", (0, 8, 0))
    for a, b in ((14, 9), (9, 14), (12, 12)):
        m.b("root", (0, 8, 0), (a, 1.4, b), (232, 184, 110), verf=vlekken((196, 136, 70), 6, 3))
    i = A(4.0)                                                 # it hangs in the air: the kitchen sleeps
    i.pos("root", lambda t: (0, .6 * S(t, 4), 0)).rot("root", lambda t: (14 + 2 * S(t, 4), 0, 8))
    return van(m), i, 32


def ontbijttoren():
    """A hundred breakfasts nobody touched: trays on trays, tottering."""
    m = N("ontbijttoren")
    m.bone("root", (0, 0, 0))
    ouder = "root"
    rng = np.random.default_rng(3)
    y = 0.0
    for n in range(6):
        b = f"stapel{n}"
        m.bone(b, (0, y, 0), ouder)
        for j in range(3):
            dx, dz = rng.uniform(-1.2, 1.2, 2)
            m.b(b, (dx, y + .6, dz), (18, 1.2, 13), ((206, 150, 96), (240, 228, 206), (226, 130, 150))[(n + j) % 3], verf=rand(HOUT2, 1))
            soort = (n * 3 + j) % 4
            if soort == 0:
                kopje(m, b, (dx - 5, y + 3, dz), s=.9)
                m.b(b, (dx + 4, y + 2.2, dz + 1), (6, 2, 5), (226, 182, 120))
            elif soort == 1:
                m.b(b, (dx, y + 1.5, dz), (9, .6, 8), WIT_)
                m.blob(b, (dx, y + 2.4, dz), (4.4, 1.4, 4.4), (255, 206, 70), r=.4)
                m.b(b, (dx - 6, y + 3, dz + 2), (3, 3.6, 3), WIT_)
                m.b(b, (dx - 6, y + 5.2, dz + 2), (2.4, 1.6, 2.4), CREME)
            elif soort == 2:
                for k in range(3):
                    m.b(b, (dx + 3, y + 1.8 + k, dz), (7, .9, 7), (232, 184, 110))
                m.b(b, (dx + 3, y + 4.9, dz), (2, .8, 2), (255, 226, 110))
                m.b(b, (dx - 5, y + 3, dz), (3, 4.4, 3), (255, 176, 60))
            else:
                m.blob(b, (dx - 4, y + 2.6, dz), (6, 3, 4), (196, 130, 70), r=.8)
                m.blob(b, (dx + 5, y + 3, dz), (4, 4, 4), (214, 60, 70), r=.8)
            y += 6.0
        ouder = b
    i = A(6.0)
    for n in range(6):
        i.rot(f"stapel{n}", lambda t, n=n: (.8 * S(t, 6, .1 * n), 0, (.9 + .25 * n) * S(t, 3, -.07 * n)))
    return van(m), i, 48


def gooikussen():
    m = N("gooikussen")
    m.bone("root", (0, 0, 0))
    m.blob("root", (0, 3, 0), (16, 6, 11), WIT_, r=1.8, verf=combi(pluche(.97), ruit((246, 190, 210), 16, 1)))
    for q in (-1, 1):
        for z in (-1, 1):
            m.b("root", (q * 7.6, 3, z * 5), (2, 2.4, 2), (246, 170, 196))
    m.b("root", (0, 3.2, -5.6), (6, 3.6, .5), WIT_, verf={"north": tekst("ZZZ", (238, 116, 168), sz=10)})
    return van(m), stil(), 32


# ------------------------------------------------------------------------------------------------------------- 05
def klokwijzers():
    """Both hands, the pivot in the middle of the cell, against its back; five to twelve. minuut / uur are bones. Seen from the front a positive
    z turn goes with the clock; rest = 12 o'clock + the bone's own turn."""
    m = N("klokwijzers")
    m.bone("root", (0, 8, 7))
    m.bone("uur", (0, 8, 7), "root", rotation=(0, 0, -2.5))
    r1, r2, r3 = (120, 34, 62), (206, 60, 96), (236, 92, 130)
    m.b("uur", (0, 26, 5.6), (4, 36, 1.2), r1, verf=rand(r2, 2, "lr"))
    for (w, y) in ((9, 42), (6, 45), (3, 48)):
        m.b("uur", (0, y, 5.6), (w, 3.2, 1.3), r1)
    m.bone("minuut", (0, 8, 7), "root", rotation=(0, 0, -30))
    m.b("minuut", (0, 34, 4.0), (3.6, 60, 1.2), r2, verf=rand(licht(r2, 1.25), 2, "lr"))
    m.b("minuut", (0, 2, 4.0), (6, 9, 1.3), r2)
    for (w, y) in ((10, 58), (12, 61.5), (8, 65), (4, 68.4)):  # a heart at the tip
        m.b("minuut", (0, y, 4.0), (w, 3.6, 1.4), r3)
    m.b("minuut", (0, 69.6, 4.0), (2, 2.4, 1.3), r3)
    for a, b in ((11, 7), (7, 11), (9, 9)):
        m.b("root", (0, 8, 3.6), (a, b, 3), GOUD_, verf=metaal(GOUD_))
    i = A(4.0)                                                 # tries for twelve, is held back
    i.rot("minuut", lambda t: (0, 0, 4 * P(t, .4, .9) + 1.2 * tril(t, 1.2, .6) + 3 * P(t, 2.3, .8)))
    t12 = A(4.0, False)
    t12.rot("minuut", lambda t: (0, 0, 30 * H(t, 0, 99, 3.2)))
    return van(m), i, 96, {"twaalf": t12}


def muiltje():
    m = N("muiltje")
    m.bone("root", (0, 0, 0))
    g_n2.muiltje(m, "root", (0, 1.6, 0), 1.7)
    i = A(4.0)
    i.sch("root", lambda t: (1 - .05 * H(t, 1, 1.2, .5), 1 + .04 * P(t, 2.2, .4), 1 + .28 * H(t, 1, 1.2, .5) - .08 * P(t, 2.2, .4)))
    return van(m), i, 32


def muis():
    """One of the six of the team, two blocks high: cream (dark ones drowned in the night), with a collar, a bell and reins."""
    m = N("muis")
    V, B, R_ = (246, 236, 222), (255, 250, 244), (206, 60, 92)
    m.bone("root", (0, 0, 0))
    m.bone("body", (0, 8, 4), "root")
    m.blob("body", (0, 9, 5), (17, 14, 20), V, r=3.4, verf=PL)
    m.blob("body", (0, 6.4, 3), (13, 8, 17), B, r=2, verf=PL)
    for n, x, z in (("foot_fl", 5.4, -2), ("foot_fr", -5.4, -2), ("foot_bl", 6.4, 11), ("foot_br", -6.4, 11)):
        m.bone(n, (x, 3, z), "root")
        m.blob(n, (x, 1.4, z - 1), (4.4, 2.8, 6.4), (246, 180, 196), r=.7)
    m.bone("tail", (0, 7, 14), "body")
    for a, b, w in (((0, 7, 14), (1.6, 8, 21), 2.2), ((1.6, 8, 21), (-1, 10.4, 27), 1.8), ((-1, 10.4, 27), (1, 14, 31), 1.4)):
        m.st("tail", a, b, w, (246, 180, 196))
    m.bone("head", (0, 12, -4), "body")
    m.kop("head", (0, 14.4, -8), V, gezicht(V, s=.9, y=.40, a=3.2, mond=None), k=.86, verf=PL)
    m.blob("head", (0, 11.2, -14), (6.4, 4.4, 5), B, r=1, verf=PL)
    m.blob("head", (0, 12.8, -17), (2.8, 2.2, 2), (240, 110, 140), r=.5)
    for q in (-1, 1):
        for dy in (-.4, 1):
            m.st("head", (q * 2.8, 11 + dy, -15), (q * 8.4, 11 + dy * 2.6, -14.4), .45, WIT_)
        m.bone("ear_left" if q > 0 else "ear_right", (q * 5, 19, -6), "head")
        m.oor("ear_left" if q > 0 else "ear_right", q, q * 6.6, 21.6, -5.6, 1.25, V, (246, 176, 196), 12)
    m.b("head", (0, 9.6, -9.4), (3.4, 3.4, 2), (240, 120, 150))
    for a, b in ((15.4, 10), (11, 14.4)):                       # collar
        m.b("body", (0, 10, -4.4), (a, b, 2), R_, verf=rand(GOUD_, 1))
    m.blob("body", (0, 3.6, -5.4), (3.4, 3.4, 3), GOUD_, r=.7, verf=metaal(GOUD_))
    for q in (-1, 1):
        m.b("body", (q * 8.8, 9.4, 5), (.9, 2.2, 19), R_)
    geo, img = van(m)
    F.schaal(geo, 1.28)
    i = A(4.0)
    i.sch("body", lambda t: (1 + .02 * S(t, 2), 1 - .02 * S(t, 2), 1)).rot("head", lambda t: (-6 * P(t, 1, .3) - 6 * P(t, 1.4, .3), 10 * S(t, 4), 0))
    i.rot("ear_left", lambda t: (0, 0, 12 * P(t, 2.6, .4))).rot("ear_right", lambda t: (0, 0, -12 * P(t, 3, .4))).rot("tail", lambda t: (0, 12 * S(t, 2), 0))
    return (geo, img), i, 64


# ------------------------------------------------------------------------------------------------------------- 07
def bedje(n):
    """A jumping bed on the water: raft, mattress, quilt in the colour of the gable, a pillow, the name on the foot board. Water line = 14."""
    k1, k2 = BLUBKLEUR[n]
    m = N("bedje_" + n)
    m.bone("root", (0, 14, 0))
    for q in (-1, 1):
        m.blob("root", (q * 13.4, 13, 0), (5, 5, 40), HOUT2, r=1.2, verf=planken(10, .85))
    m.b("root", (0, 14.6, 0), (27, 2, 40), HOUT_, verf=planken(9, .84, "x"))
    m.blob("root", (0, 18, 0), (25, 6, 37), CREME, r=1.4, verf=strepen((236, 214, 190), 16, 4))
    m.blob("root", (0, 21.6, 12), (19, 4.4, 10), WIT_, r=1.3, verf=PL)
    m.blob("root", (0, 19.6, -6.4), (27, 6, 25), k1, r=2, verf=combi(pluche(.94), ruit(licht(k1, 1.16), 24, 2)))
    m.b("root", (0, 22.2, 5.4), (27.2, 1.4, 5), WIT_, verf=PL)
    for z, h in ((19.6, 17), (-19.6, 11)):
        m.b("root", (0, 12 + h / 2, z), (28, h, 2.4), HOUT_, verf=planken(10, .84, "x"))
        for q in (-1, 1):
            m.blob("root", (q * 13, 13 + h / 2, z), (3.6, h + 3, 3.6), HOUT2, r=.7)
            m.blob("root", (q * 13, 16.4 + h, z), (4.6, 3.6, 4.6), k2, r=.9)
    m.b("root", (0, 18.2, -21.2), (20, 6.4, .8), CREME, verf={"north": combi(rand(HOUT2, 1), tekst(n.upper(), (92, 54, 70), sz=13 if len(n) > 7 else 15))})
    zak = A(1.2, False, .05)
    zak.pos("root", lambda t: (0, -5 * P(t, 0, .7) + 1.6 * P(t, .6, .5), 0))
    return van(m), wieg("root", 6.0, .9, 1.6), 64, {"plons": zak}


# ------------------------------------------------------------------------------------------------------------- 08
def gouden_bal():
    """Prinses Stuiter's skippy ball (the approved one), two blocks across, standing on the floor."""
    geo, img = F.lees("prinses_stuiter")
    b = F.bone(geo, "bal")
    b.pop("parent", None)
    geo["bones"] = [b]
    lo, hi = doos(geo)
    schuif(geo, ((lo[0] + hi[0]) / 2 * 16, -lo[1] * 16, -(lo[2] + hi[2]) / 2 * 16))
    F.schaal(geo, 2.0 / max(hi[0] - lo[0], hi[2] - lo[2]))
    b["pivot"] = [0.0, 0.0, 0.0]
    i = A(4.0)
    i.sch("bal", lambda t: (1 + .02 * S(t, 2), 1 - .02 * S(t, 2), 1 + .02 * S(t, 2))).rot("bal", lambda t: (0, 14 * S(t, 4), 2 * S(t, 2)))
    giechel = A(1.2, False, .05)
    giechel.pos("bal", lambda t: (0, 4 * abs(math.sin(math.pi * t / .6)), 0)).rot("bal", lambda t: (0, 0, 7 * tril(t, 0, 1.2, .2)))
    return (geo, img), i, 64, {"blij": giechel}


def emmer():
    """Hangs on the chain in the well: goes slowly down twenty blocks and up again (the chain is the bone that stretches); a frog rides along."""
    m = N("emmer")
    m.bone("root", (0, 0, 0))
    m.bone("ketting", (0, 40, 0), "root")
    m.b("ketting", (0, 27, 0), (1.4, 26, 1.4), IJZER, verf=strepen((70, 72, 86), 6, 3, "y"))
    m.bone("emmer", (0, 14, 0), "root")
    for a, b in ((11, 7), (7, 11), (9.4, 9.4)):
        m.b("emmer", (0, 5.4, 0), (a, 10, b), HOUT_, verf=combi(planken(7, .84), rand(IJZER, 3, "ob")))
    m.b("emmer", (0, 10.2, 0), (7.4, .8, 7.4), (110, 180, 240))
    for q in (-1, 1):
        m.b("emmer", (q * 5.6, 11.6, 0), (1, 4.6, 1.2), IJZER)
    m.b("emmer", (0, 13.6, 0), (12, 1, 1.2), IJZER)
    m.blob("emmer", (1, 11.6, -2), (5, 3, 4.4), (126, 200, 96), r=.8)
    for q in (-1, 1):
        m.b("emmer", (1 + q * 1.5, 13.4, -2.8), (1.5, 1.5, 1.4), (250, 250, 240), verf={"north": rand((40, 60, 40), 2)})

    def diep(t):
        return 320 * (.5 - .5 * math.cos(2 * math.pi * t / 24))
    i = A(24.0, dt=.4)
    i.pos("emmer", lambda t: (0, -diep(t), 0)).sch("ketting", lambda t: (1, 1 + diep(t) / 26, 1)).rot("emmer", lambda t: (0, 8 * S(t, 8), 0))
    return van(m), i, 48


def schepnet():
    m = N("schepnet")
    m.bone("root", (0, 0, 0))
    m.st("root", (0, 0, 0), (0, 22, 6), 1.4, HOUT_)
    for q in (-1, 1):
        m.b("root", (q * 5, 25, 6), (1, 9, 1), GOUD_)
    for y in (21, 29.6):
        m.b("root", (0, y, 6), (11, 1, 1), GOUD_)
    m.blob("root", (0, 25, 9.6), (9, 8, 6), (240, 250, 240), r=1.4, verf=combi(ruit((150, 190, 170), 8, 1)))
    return van(m), stil(), 32


# ------------------------------------------------------------------------------------------------------------- 09
def eierbed(klein):
    m = N("eierbed_klein" if klein else "eierbed")
    f = .62 if klein else 1.0
    m.bone("root", (0, 0, 0))
    sch = (252, 246, 232)
    sp = vlekken((232, 206, 170), 3, 2, 5)
    for k in range(12):                                        # the wall of the shell, jagged, high at the head
        a = k / 12 * 2 * math.pi
        x, z = math.sin(a) * 18 * f, math.cos(a) * 18 * f
        for (r0, y0, y1, w) in ((.80, 0, 5 * f, 8.6), (.96, 3 * f, 12 * f, 10.4)):
            m.b("root", (x * r0, (y0 + y1) / 2, z * r0), (w * f, y1 - y0, 2.4 * f), sch, verf=sp, rotation=(0, math.degrees(a), 0), pivot=(x * r0, 0, z * r0))
        top = (4.6, 2.0, 5.6, 3.0)[k % 4] * f * (1.6 if k in (0, 1, 11, 2, 10) and not klein else 1.0)
        m.b("root", (x * .97, 12 * f + top / 2, z * .97), (7 * f, top, 2.2 * f), sch, verf=sp, rotation=(0, math.degrees(a), 0), pivot=(x * .97, 0, z * .97))
        m.b("root", (x, 12 * f + top + 1.2 * f, z), (3.4 * f, 2.6 * f, 2.0 * f), sch, rotation=(0, math.degrees(a), 0), pivot=(x, 0, z))
    for a, b in ((26, 18), (18, 26), (23, 23)):
        m.b("root", (0, 4 * f, 0), (a * f, 6 * f, b * f), (255, 216, 92), verf=pluche(.96))
    m.blob("root", (0, 8 * f, 9 * f), (13 * f, 4 * f, 7 * f), WIT_, r=1.2 * f, verf=PL)
    m.blob("root", (0, 7.6 * f, -4 * f), (20 * f, 4 * f, 15 * f), (150, 200, 240) if not klein else (190, 186, 196), r=1.2 * f, verf=combi(pluche(.95), None if klein else blokjes((230, 242, 252), 12)))
    return van(m), stil(), 40


def spiegelzwaan():
    """The crowned swan that the Ugly Guhje sees: UPSIDE DOWN under the water. The block stands in the topmost water cell under the plank; the
    mirror plane is 0,88 block above the bottom of that cell (feet -0,12)."""
    geo, img = lees(RIDDERS, "reuzenzwaan_a")
    geo["bones"] = [b for b in geo["bones"] if b["name"] != "zadel"]
    kop = F.bone(geo, "hoofd")
    mid = np.array([F.midden(c) for c in kop["cubes"]])
    m = N("kroon")
    m.bone("kroon", (0, 0, 0))
    m.kroon("kroon", (0, max(c["origin"][1] + c["size"][1] for c in kop["cubes"]) + .4, float(mid[:, 2].mean()) + .4), 2.8, 2.6, GOUD_, (90, 190, 240))
    uit = erbij(geo, img, m, "hoofd")
    lo, hi = doos(geo)
    f = 2.3 / (hi[1] - lo[1])
    F.schaal(geo, f)
    vlak = 14.08
    schuif(geo, (0, vlak - lo[1] * f * 16, 0))
    r = F.bone(geo, "root")
    r["pivot"], r["rotation"] = [0, vlak, 0], [0, 0, 180]
    i = A(6.0)
    i.rot("nek", lambda t: (4 * S(t, 6), 0, 0)).rot("hoofd", lambda t: (0, 6 * S(t, 6, .2), 0)).rot("vleugel_l", lambda t: (0, 0, 5 * P(t, 2, 1.4)))
    i.rot("vleugel_r", lambda t: (0, 0, -5 * P(t, 2, 1.4))).rot("tail", lambda t: (0, 6 * S(t, 1.5), 0))
    return (geo, uit), i, 40


def windvaan():
    m = N("windvaan")
    m.bone("root", (0, 0, 0))
    m.b("root", (0, 8, 0), (1.6, 16, 1.6), (90, 84, 96))
    for (a, b) in ((14, 1.2), (1.2, 14)):
        m.b("root", (0, 9, 0), (a, 1.2, b), (90, 84, 96))
    for t, x, z in (("N", 0, -7.6), ("O", -7.6, 0), ("Z", 0, 7.6), ("W", 7.6, 0)):
        m.b("root", (x, 11.4, z), (4, 4.4, .8), GOUD_, verf={f: tekst(t, (110, 70, 30), sz=14) for f in ("north", "south")})
    m.bone("draai", (0, 16, 0), "root")
    g_n3.eend(m, "eend", (0, 17, 0), 1.15, GOUD_, gz=gezicht(GOUD_, s=.85, y=.42, a=3.0, mond=None, dicht=True), parent="draai", bekopen=False)
    m.st("draai", (0, 18, -22), (0, 18, 22), 1.2, GOUD_, verf=metaal(GOUD_))
    for (w, z) in ((6, -19), (3.6, -21), (1.6, -23)):
        m.b("draai", (0, 18, z), (1, w, 2), GOUD_)
    m.b("draai", (0, 18, 20), (1, 7, 5), GOUD_)
    i = A(12.0)
    i.rot("draai", lambda t: (0, 40 * S(t, 12) + 12 * S(t, 4), 0))
    return van(m), i, 80


def eendje():
    m = N("eendje")
    m.bone("root", (0, 0, 0))
    k = (255, 220, 96)
    g_n3.eend(m, "eend", (0, 0, 0), .62, k, gz=gezicht(k, s=.5, y=.42, a=1.7, mond=None), bekopen=False)
    return van(m), wieg("root", 4.0, .5, 4), 40


# ------------------------------------------------------------------------------------------------------------- 10
def hanger():
    """An empty coat hanger; the hook is at the top of the cell (the block hangs under the chain)."""
    m = N("hanger")
    m.bone("root", (0, 16, 0))
    m.b("root", (0, 14.4, 0), (1, 3.4, 1), (150, 154, 170), verf=metaal())
    m.b("root", (1.4, 15.6, 0), (2.6, 1, 1), (150, 154, 170))
    for q in (-1, 1):
        m.st("root", (0, 12.6, 0), (q * 7, 8.6, 0), 1.3, (196, 130, 80))
    m.b("root", (0, 8.6, 0), (14.4, 1.2, 1.2), (196, 130, 80))
    i = A(6.0)
    i.rot("root", lambda t: (2 * S(t, 3), 10 * S(t, 6), 5 * S(t, 2) * (.4 + .6 * P(t, 1, 3))))
    return van(m), i, 32


def dubbel_idle():
    i = A(4.0)
    i.rot("arm_l", lambda t: (2 * S(t, 4), 0, -2 - 1.5 * S(t, 2))).rot("arm_r", lambda t: (-2 * S(t, 4), 0, 2 + 1.5 * S(t, 2)))
    return i


def dubbel():
    """The viewer himself: a player in the standard skin layout (box uv on 64 x 64; the renderer takes the viewer's own skin). Both arm widths
    are in it, the renderer shows the right one. The png is only the fallback."""
    bones = []

    def b(naam, pv, ou, *dozen):
        bones.append({"name": naam, "pivot": list(map(float, pv)), **({"parent": ou} if ou else {}),
                      "cubes": [{"origin": list(map(float, o)), "size": list(map(float, z)), "uv": list(u), **({"inflate": inf} if inf else {})} for o, z, u, inf in dozen]})
    b("root", (0, 0, 0), None)
    b("body", (0, 12, 0), "root", ((-4, 12, -2), (8, 12, 4), (16, 16), 0), ((-4, 12, -2), (8, 12, 4), (16, 32), .25))
    b("head", (0, 24, 0), "body", ((-4, 24, -4), (8, 8, 8), (0, 0), 0), ((-4, 24, -4), (8, 8, 8), (32, 0), .5))
    b("arm_r", (-5, 22, 0), "body")
    b("arm_l", (5, 22, 0), "body")
    for naam, w in (("breed", 4), ("smal", 3)):
        b("arm_r_" + naam, (-5, 22, 0), "arm_r", ((-4 - w, 12, -2), (w, 12, 4), (40, 16), 0), ((-4 - w, 12, -2), (w, 12, 4), (40, 32), .25))
        b("arm_l_" + naam, (5, 22, 0), "arm_l", ((4, 12, -2), (w, 12, 4), (32, 48), 0), ((4, 12, -2), (w, 12, 4), (48, 48), .25))
    b("leg_r", (-1.9, 12, 0), "root", ((-3.9, 0, -2), (4, 12, 4), (0, 16), 0), ((-3.9, 0, -2), (4, 12, 4), (0, 32), .25))
    b("leg_l", (1.9, 12, 0), "root", ((-.1, 0, -2), (4, 12, 4), (16, 48), 0), ((-.1, 0, -2), (4, 12, 4), (0, 48), .25))
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for (x, y, w, h, k) in ((0, 0, 32, 16, (232, 178, 140)), (16, 16, 24, 16, (110, 196, 200)), (40, 16, 16, 16, (232, 178, 140)), (0, 16, 16, 16, (80, 90, 160)),
                            (16, 48, 16, 16, (80, 90, 160)), (32, 48, 16, 16, (232, 178, 140))):
        img.paste(k + (255,), (x, y, x + w, y + h))
    geo = {"description": {"identifier": "geometry.dubbel", "texture_width": 64, "texture_height": 64, "visible_bounds_width": 3, "visible_bounds_height": 3,
                           "visible_bounds_offset": [0, 1, 0]}, "bones": bones}
    return (geo, img, "ruw"), dubbel_idle(), 24


PAKKEN = ("keizerlijk", "kwakkend", "zwierig", "eerlijk", "belegen", "geleerd", "kikkerlijk")


def pak(n):
    """One of the seven fitting-mirror outfits, made to the player's size; the block stands in the cell ABOVE the double's (so the model hangs
    one block lower) and turns along with it."""
    m = N("pak_" + n)
    for b, pv, ou in (("root", (0, 0, 0), None), ("body", (0, 12, 0), "root"), ("head", (0, 24, 0), "body"), ("arm_r", (-5, 22, 0), "body"), ("arm_l", (5, 22, 0), "body"),
                      ("leg_r", (-1.9, 12, 0), "root"), ("leg_l", (1.9, 12, 0), "root")):
        m.bone(b, pv, ou)
    armen, benen = ((-1, "arm_r"), (1, "arm_l")), ((-1, "leg_r"), (1, "leg_l"))

    def jas(k, lang=0, verf=None, mouw=True, wijd=0.0):
        m.b("body", (0, 18 - lang / 2, 0), (8.8 + wijd, 12.4 + lang, 4.9 + wijd), k, verf=verf or PL)
        if mouw:
            for q, a in armen:
                m.b(a, (q * 6, 18.4, 0), (4.8, 11, 4.8), k, verf=verf or PL)

    def broek(k, h=12.2):
        for q, a in benen:
            m.b(a, (q * 1.95, 12.2 - h / 2, 0), (4.5, h, 4.6), k, verf=PL)

    def muts(k, h, y):
        m.b("head", (0, y + h / 2, 0), (9.2, h, 9.2), k, verf=PL)
        for q in (-1, 1):
            m.b("head", (q * 4.7, 28, .6), (1, 8.6, 8.2), k, verf=PL)
        m.b("head", (0, 28, 4.5), (9.2, 8.6, 1), k, verf=PL)
    if n == "keizerlijk":
        r = (196, 46, 66)
        jas(r, 0, knoop(3, GOUD_))
        broek((250, 240, 220))
        m.bone("cape", (0, 24, 2.6), "body", rotation=(6, 0, 0))
        m.b("cape", (0, 13, 3.4), (11, 22, 1.2), r, verf=rand(WIT_, 5, "obrl"))
        m.b("body", (0, 23.4, 0), (11.4, 2.6, 7.4), WIT_, verf=vlekken((40, 34, 44), 6, 1.4))
        m.kroon("head", (0, 32.6, 0), 4.6, 3.4, GOUD_, (90, 110, 220))
    elif n == "kwakkend":
        g = (255, 214, 84)
        jas(g, 4, schubben(.88, 6), wijd=1.4)
        muts(g, 4.6, 28.6)
        for q, a in armen:
            m.b(a, (q * 7.6, 16, 0), (1.4, 9, 7), licht(g, .92), verf=schubben(.86, 6))
            m.b("head", (q * 2.4, 33, -4.2), (1.8, 1.8, 1), (30, 26, 34))
        for q, a in benen:
            m.b(a, (q * 2, .8, -1.6), (5, 1.6, 7), SN)
        m.b("head", (0, 30, -6), (5.4, 1.6, 4), SN)
        m.b("body", (0, 12, 3.6), (4, 3, 3), g)
    elif n == "zwierig":
        k = (246, 146, 186)
        jas(k, 0, mouw=False)
        for i, (w, y) in enumerate(((13, 12.6), (16, 11.4), (13, 10.4))):
            m.b("body", (0, y, 0), (w, 1.0, w * .8), licht(k, 1.1 + .08 * i), verf=strepen(WIT_, 8, 2))
        for q, a in armen:
            m.b(a, (q * 6, 22.4, 0), (5.2, 3, 5.2), licht(k, 1.1))
            m.b("head", (q * 3, 33.4, 0), (4, 4, 1.8), (238, 92, 140))
        m.b("head", (0, 33, 0), (2.4, 2.4, 2.4), (206, 60, 110))
    elif n == "eerlijk":
        huid = (240, 198, 162)                                 # (over the painted clothes of the skin)
        m.b("body", (0, 18, 0), (8.6, 12.2, 4.6), huid, verf=PL)
        for q, a in armen:
            m.b(a, (q * 6, 18.4, 0), (4.6, 11.4, 4.6), huid, verf=PL)
        for q, a in benen:
            m.b(a, (q * 1.95, 5.6, 0), (4.4, 11.6, 4.55), huid, verf=PL)
            m.b(a, (q * 1.95, 10, 0), (4.5, 4.4, 4.6), WIT_, verf=embleem("hart", (226, 70, 100), s=1))
        m.b("body", (0, 12.4, 0), (8.6, 1.6, 4.7), WIT_, verf=strepen((226, 120, 140), 6, 2))
    elif n == "belegen":
        g = (255, 206, 70)
        gt = vlekken((216, 158, 40), 5, 3)
        jas(g, 0, gt, mouw=False)
        for (w, h_, y) in ((11, 4, 11), (13, 4, 8), (15, 4, 5)):
            m.b("body", (0, y, 0), (w, h_, w * .72), g, verf=gt)
        for q, a in armen:
            m.b(a, (q * 6, 22, 0), (5.4, 3.6, 5.4), licht(g, 1.06), verf=gt)
        for (w, y) in ((9, 33), (6, 35), (3, 37)):
            m.b("head", (0, y, 0), (w, 2, w), g, verf=gt)
    elif n == "geleerd":
        k = (104, 70, 176)
        st = sterretjes(10, (255, 226, 120))
        jas(k, 10, st, wijd=.8)
        for (w, h_, y) in ((13, 1.4, 32.6), (8.6, 4, 35), (6, 4, 38.6), (3.6, 4, 42)):
            m.b("head", (0, y, 0), (w, h_, w), k, verf=st)
        for (w, h_, y) in ((7, 4, 24.4), (5, 4, 21.4), (3, 3, 18.6)):
            m.b("head", (0, y, -4.6), (w, h_, 1.6), (236, 236, 244), verf=haarverf((236, 236, 244), .1))
        bril(m, 28.4, -4.8, 2.0, 1.5, GOUD_, "head", .5, 4.4)
    elif n == "kikkerlijk":
        g = (112, 190, 92)
        jas(g, 0)
        broek(g)
        muts(g, 3.4, 30.6)
        for q, a in benen:
            m.blob("head", (q * 2.8, 35, -2), (4, 4, 4), g, r=.8)
            m.b("head", (q * 2.8, 35.2, -4), (2.6, 2.6, .8), WIT_, verf={"north": lambda arr, f=None: ellips(arr, arr.shape[1] / 2, arr.shape[0] / 2, 3, 3.4, (28, 24, 34))})
            m.b(a, (q * 2, .7, -1.6), (5.4, 1.4, 7), licht(g, .86))
        m.b("body", (0, 18, -2.5), (6, 9, .6), (214, 236, 170))
    geo, img = van(m)
    schuif(geo, (0, -16 / .9375, 0))                           # (drawn at 15/16, as the double)
    return (geo, img), dubbel_idle(), 24


# ------------------------------------------------------------------------------------------------------------- 11
def theekop():
    m = N("theekop")
    m.bone("root", (0, 6, 0))
    kopje(m, "root", (0, 7, 0), s=2.6)
    i = A(12.0)
    i.rot("root", lambda t: (12 * S(t, 6), 30.0 * t, 8 * S(t, 4))).pos("root", lambda t: (0, 2 * S(t, 6), 0))
    return van(m), i, 40


def stoel():
    m = N("stoel")
    m.bone("root", (0, 10, 0))
    k = (206, 92, 120)
    for x in (-5, 5):
        for z in (-5, 5):
            m.b("root", (x, 4, z), (1.6, 8, 1.6), HOUT2)
        m.b("root", (x, 16, 5), (1.6, 16, 1.6), HOUT2)
    m.blob("root", (0, 8.8, 0), (13, 3, 13), k, r=.9, verf=pluche(.93))
    m.blob("root", (0, 19, 5), (10, 11, 2), k, r=.6, verf=pluche(.93))
    i = A(16.0)
    i.rot("root", lambda t: (20 * S(t, 8), -22.5 * t, 16 * S(t, 16 / 3))).pos("root", lambda t: (0, 3 * S(t, 8), 0))
    return van(m), i, 40


def sleutel():
    """The golden key of the giant table: three blocks long, lies along z."""
    m = N("sleutel")
    m.bone("root", (0, 2, 0))
    mt = metaal(GOUD_)
    m.b("root", (0, 2, 4), (3, 3, 34), GOUD_, verf=mt)
    for z in (-12, -9):
        m.b("root", (0, 2, z), (3.2, 4, 2), licht(GOUD_, .9), verf=mt)
    for (z, w) in ((14, 9), (19, 5.4)):
        m.b("root", (w / 2 + 1, 2, z), (w, 2.4, 3), GOUD_, verf=mt)
    for (a, b, dx, dz) in ((4, 12, -8, 0), (4, 12, 8, 0), (12, 4, 0, -8), (12, 4, 0, 8)):
        m.b("root", (dx, 2, -20 + dz), (a, 3, b), GOUD_, verf=mt)
    for q in (-1, 1):
        for z in (-26, -14):
            m.b("root", (q * 6, 2, z), (4.4, 3, 4.4), GOUD_, verf=mt)
    m.b("root", (0, 2, -20), (5, 2.6, 5), (236, 92, 130))
    i = A(4.0)
    i.pos("root", lambda t: (0, .5 * P(t, 1, .5), 0)).rot("root", lambda t: (0, 2 * S(t, 4), 1.2 * tril(t, 2.4, .6)))
    rol = A(1.6, False)                                        # rolls off the table (spelen9)
    rol.pos("root", lambda t: (-40 * t / 1.6, 0, 0)).rot("root", lambda t: (0, 0, 360 * t / 1.6))
    return van(m), i, 48, {"rol": rol}


def reuzenguh():
    """A guh eight times as big looks through the false window ("Too big? Wait outside"): the mod's own guh, its own texture."""
    with open(os.path.join(GUHS, "geckolib", "models", "entity", "guh.geo.json"), encoding="utf-8") as f:
        geo = json.load(f)["minecraft:geometry"][0]
    houd = ("root", "body", "tail", "head", "ear_left", "ear_right", "leg_back_left", "leg_back_right", "leg_front_left", "leg_front_right")
    geo["bones"] = [copy.deepcopy(b) for b in geo["bones"] if b["name"] in houd]
    img = Image.open(os.path.join(GUHS, "textures", "entity", "guh.png")).convert("RGBA")
    per_vlak(geo)
    F.schaal(geo, 8)
    i = A(8.0)
    i.rot("head", lambda t: (3 * S(t, 8), 7 * S(t, 8, .2), 3 * S(t, 4))).rot("ear_left", lambda t: (0, 0, 8 * P(t, 2, .6)))
    i.rot("ear_right", lambda t: (0, 0, -8 * P(t, 5, .6))).rot("tail", lambda t: (0, 16 * S(t, 2), 0))
    return (geo, img, "ruw"), i, 64


SCHAAK = {"wit": ((250, 246, 236), (255, 206, 84), (244, 240, 246), (250, 180, 200)), "zwart": ((98, 52, 120), (246, 140, 180), (142, 92, 62), (214, 130, 170))}


def schaak(soort, kl):
    """A chess piece: a guh on a turned foot (alice.py stuk). Units: 8 = 1 block while building, doubled at the end (2 texture px per unit).
    Bone hoofd turns to who looks (spelen9 may turn it); animation zet = a jump."""
    k, r, V, oorin = SCHAAK[kl]
    m = N(f"schaak_{soort}_{kl}")
    m.bone("root", (0, 0, 0))
    m.bone("voet", (0, 0, 0), "root")
    vf = combi(pluche(.96, 10))

    def acht(rr, y0, y1, c=None):
        rr, y0, y1 = rr * 8, y0 * 8, y1 * 8
        y = (y0 + y1) / 2
        for a in (0, 45):
            for (x, z) in ((2 * rr, 1.24 * rr), (1.24 * rr, 2 * rr)):
                m.b("voet", (0, y, 0), (x, y1 - y0, z), c or k, verf=vf, rotation=(0, a, 0), pivot=(0, y, 0))
    acht(1.45, 0, .35)
    acht(1.50, .35, .50, r)
    acht(1.15, .50, .80)
    kop = {"pion": 1.42, "toren": 2.9, "loper": 2.05, "dame": 2.75, "koning": 3.2, "paard": 1.45}[soort] * 8
    m.bone("hoofd", (0, kop, 0), "root")

    def guhkop(sc):
        gz = gezicht(V, s=.62 * sc, y=.42, a=2.5 * sc, mond="guh", mondb=8)
        m.kop("hoofd", (0, kop + 5.4 * sc, -.4), V, gz, k=.82 * sc, verf=pluche(.96))
        for q in (-1, 1):
            m.oor("hoofd", q, q * 6.4 * sc, kop + 11 * sc, .8, .62 * sc, V, oorin, 12)
    if soort == "pion":
        acht(.9, .8, 1.25)
        acht(1.2, 1.25, 1.42, r)
        guhkop(1.0)
        m.b("hoofd", (0, kop + 11, 0), (7, 1, 7), r)
        m.blob("hoofd", (0, kop + 12.6, 0), (6, 2.6, 6), k, r=.6)
        m.blob("hoofd", (0, kop + 15.4, 0), (4, 4, 4), r, r=1)
    elif soort == "toren":
        acht(1.05, .8, 3.0)
        acht(1.12, 1.5, 1.62, r)
        acht(1.35, 3.0, 3.3, r)
        guhkop(.95)
        for j in range(8):
            a = j / 8 * 2 * math.pi + .39
            x, z = 10 * math.cos(a), 10 * math.sin(a)
            m.b("voet", (x, 28, z), (4, 4, 4), k, rotation=(0, math.degrees(-a), 0), pivot=(x, 28, z))
    elif soort == "paard":
        acht(.95, .8, 1.3)
        acht(1.2, 1.3, 1.45, r)
        m.blob("hoofd", (0, 18.6, 1.6), (9, 14, 9), k, r=1.2, verf=vf)
        m.blob("hoofd", (0, 25.4, -2.4), (9.8, 9.6, 13.6), k, r=1.4, verf=vf)
        m.blob("hoofd", (0, 22, -9.4), (8.2, 6.4, 7.6), licht(k, 1.04), r=1.2, verf=vf)
        for (y, z, h_) in ((15, 6.4, 4), (19, 6.6, 5), (24, 6, 5), (28.6, 4.4, 5), (31, 0, 3.6)):
            m.blob("hoofd", (0, y, z), (3, h_, 4), r, r=.6, verf=haarverf(r, .08))

        def oogje(a, f=None):
            h, w = a.shape[:2]
            a[..., :3] = (28, 20, 40)
            ellips(a, w / 2, h * .62, w * .34, h * .3, (90, 170, 230))
            ellips(a, w * .4, h * .3, w * .16, h * .16, (255, 255, 255))
        for q in (-1, 1):
            m.b("hoofd", (q * 3.2, 32, -1), (2.6, 4.6, 2), k, verf={"north": rand(oorin, 2)})
            m.b("hoofd", (q * 2.1, 22.4, -13.3), (1, 1.2, .4), (90, 50, 60), fur=0)
            m.b("hoofd", (q * 4.95, 26.4, -5), (.5, 4.2, 4.2), (28, 20, 40), verf={"east": oogje, "west": oogje}, fur=0, rand=0)
        m.b("hoofd", (0, 21.4, -7.6), (10, 1.2, 1.2), r)
    else:
        top = {"loper": 1.9, "dame": 2.6, "koning": 3.05}[soort]
        acht(.9, .8, top)
        acht(1.0, top * .62, top * .62 + .12, r)
        acht(1.22, top, top + .15, r)
        guhkop(1.18 if soort == "koning" else 1.1)
        y = kop + (13.2 if soort == "koning" else 12.4)
        if soort == "loper":
            for (w, h_, yy) in ((8.6, 3, 0), (7, 3, 2.8), (5, 3, 5.6), (3, 3, 8.4)):
                m.blob("hoofd", (0, y + yy, 0), (w, h_, w), k, r=.5, verf=vf)
            m.b("hoofd", (0, y - 1.2, 0), (9.4, 1.2, 9.4), r)
            m.b("hoofd", (1.4, y + 4.6, -2.8), (1.2, 6, 1.6), r, rotation=(0, 0, -28), pivot=(1.4, y + 4.6, -2.8))
            m.blob("hoofd", (0, y + 11, 0), (2.8, 2.8, 2.8), r, r=.6)
        else:
            m.kroon("hoofd", (0, y, 0), 4.0, 3.4, GOUD_, (236, 92, 130) if soort == "dame" else (90, 110, 220))
            if soort == "koning":
                m.b("hoofd", (0, y + 5, 0), (1.4, 6, 1.4), GOUD_)
                m.b("hoofd", (0, y + 6, 0), (4.4, 1.4, 1.4), GOUD_)
                m.b("hoofd", (0, kop - 1, 4.8), (9, 5, 1.2), (150, 80, 190))
    geo, img = van(m)
    F.schaal(geo, 2)
    i = A(6.0)
    i.rot("hoofd", lambda t: (2 * S(t, 3), 5 * S(t, 6), 1.5 * S(t, 6, .3)))
    zet = A(.8, False, .05)
    zet.pos("root", lambda t: (0, 10 * P(t, 0, .8), 0))
    zet.sch("root", lambda t: (1 - .04 * P(t, .1, .4) + .06 * P(t, .6, .2), 1 + .06 * P(t, .1, .4) - .08 * P(t, .6, .2), 1 - .04 * P(t, .1, .4) + .06 * P(t, .6, .2)))
    return (geo, img), i, 64, {"zet": zet}


# ------------------------------------------------------------------------------------------------------------- 12
def laars(k):
    m = N("laars")
    m.bone("root", (0, 0, 0))
    g_n4.laars(m, "root", (0, 0, 0), 1.45, k)
    i = A(6.0)
    i.rot("root", lambda t: (0, -10 * H(t, 2, 1.6, .4), 0)).pos("root", lambda t: (0, 1.0 * P(t, 1.9, .4), 0))
    return van(m), i, 32


def kasteelmuur():
    """The painted cardboard castle front (20 x 17 blocks), upright: for whoever helped to pull it up (z9:muur). The block stands at the foot,
    in the middle; front = -z; bone muur turns about its foot (rest: upright; animation op = gets up out of the grass)."""
    B, Hh, px = 20, 17, 12
    w, h = B * px, Hh * px
    a = np.zeros((h, w, 4), np.float32)
    a[..., :3] = (206, 202, 214)
    a[..., 3] = 255
    yy, xx = np.mgrid[0:h, 0:w]
    rij = yy // 12
    a[(yy % 12 == 0) | (((xx + (rij % 2) * 12) % 24) == 0), :3] = (166, 160, 180)
    a[..., :3] += np.random.default_rng(6).normal(0, 3, (h, w, 1))
    for q in ((2.2, 5, 1.6, 2.6), (16.2, 5, 1.6, 2.6), (6.4, 3.6, 1.2, 2), (12.4, 3.6, 1.2, 2)):      # painted windows
        x0, y0, b, hh = (int(v * px) for v in q)
        a[y0:y0 + hh, x0:x0 + b, :3] = (70, 60, 110)
        a[y0 - 3:y0, x0 - 3:x0 + b + 3, :3] = (150, 144, 166)
        a[y0:y0 + hh, x0 + b // 2 - 1:x0 + b // 2 + 1, :3] = (206, 202, 214)
    x0, x1, y0 = int(7.6 * px), int(12.4 * px), int(9.4 * px)                                          # painted gate
    poort = (xx >= x0) & (xx < x1) & (yy >= y0 + 24) | (((xx - (x0 + x1) / 2) / ((x1 - x0) / 2)) ** 2 + ((yy - y0 - 24) / 24) ** 2 < 1) & (yy < y0 + 24)
    a[poort, :3] = (128, 84, 54)
    a[poort & (xx % 10 == 0), :3] = (96, 62, 40)
    im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
    ImageDraw.Draw(im).text((w / 2, 8.1 * px), "ECHT STEEN", font=ImageFont.truetype("segoeuib.ttf", 20), fill=(110, 60, 120), anchor="mm")
    doek = Image.new("RGBA", (w, h + 3 * px), (0, 0, 0, 0))
    doek.paste(im, (0, 0))
    doek.paste((206, 166, 112, 255), (0, h, w, h + 3 * px))    # cardboard for the back and the edges
    d2 = ImageDraw.Draw(doek)
    for x in range(0, w, 6):
        d2.line((x, h, x, h + 3 * px), fill=(190, 148, 96, 255))
    muur = {"name": "muur", "parent": "root", "pivot": [0, 0, 0], "cubes": []}
    geo = {"description": {"identifier": "geometry.kasteelmuur", "texture_width": w // D, "texture_height": (h + 3 * px) // D, "visible_bounds_width": 24,
                           "visible_bounds_height": 20, "visible_bounds_offset": [0, 8, 0]}, "bones": [{"name": "root", "pivot": [0, 0, 0]}, muur]}
    f_ = px / D

    def doosje(x, y, b, hh):                                   # x, y in blocks from the left / the top of the painting, as seen from the front
        uv = {z: {"uv": [.5, h / D + .5], "uv_size": [w / D - 1, 3 * px / D - 1]} for z in ("south", "east", "west", "up", "down")}
        uv["north"] = {"uv": [x * f_, y * f_], "uv_size": [b * f_, hh * f_]}
        muur["cubes"].append({"origin": [(x - B / 2) * 16, (Hh - y - hh) * 16, -2.0], "size": [b * 16.0, hh * 16.0, 4.0], "uv": uv})
    doosje(0, 4, 20, Hh - 4)                                   # the crenels are separate boxes
    for x, y, b in ((0, 1.6, 4.4), (15.6, 1.6, 4.4), (7, 2.4, 6)):
        doosje(x, y, b, 4 - y)
    for x in (0, 1.7, 3.4, 15.6, 17.3, 19):
        doosje(x, .6, 1, 1.0)
    for x in (7, 9, 11):
        doosje(x, 1.4, 1.2, 1.0)
    i = A(6.0)
    i.rot("muur", lambda t: (.5 * S(t, 6), 0, .25 * S(t, 3)))
    op = A(2.0, False, .05)
    op.rot("muur", lambda t: (-90 * (1 - min(1, t / 1.5)) ** 2 + 3 * P(t, 1.5, .5), 0, 0))
    return (geo, doek, "ruw"), i, 96, {"op": op}


# ------------------------------------------------------------------------------------------------------------- 13
def groot_wiel():
    """The spinning wheel beside De Klos (radius 8,5; turns in the plane of the front). The block is the hub: the middle of the cell."""
    g = Groot("groot_wiel")
    g.stof("hout", (176, 122, 74), "hout")
    g.stof("donker", (122, 80, 50), "hout")
    g.stof("goud", (255, 210, 84), "haar")
    g.bone("root", (0, 8, 0))
    g.bone("wiel", (0, 8, 0), "root")
    n, R = 28, 8.0 * 16
    o = np.array([0, 8.0, 0])
    pts = [o + np.array([R * math.sin(2 * math.pi * i / n), R * math.cos(2 * math.pi * i / n), 0]) for i in range(n)]
    for i in range(n):
        a, b = pts[i], pts[(i + 1) % n]
        g.stang("wiel", a, b + (b - a) * .06, 15, 13, "hout", (0, 0, -1))
        g.stang("wiel", o + (a - o) * 1.045, o + (b - o) * 1.045, 4, 6, "goud", (0, 0, -1))
    for i in range(10):
        u = np.array([math.sin(2 * math.pi * i / 10), math.cos(2 * math.pi * i / 10), 0])
        g.stang("wiel", o + u * 14, o + u * (R - 4), 7, 7, "donker", (0, 0, -1))
        g.stang("wiel", o + u * 50, o + u * 66, 12, 12, "hout", (0, 0, -1), weg=())
        g.stang("wiel", o + u * 104, o + u * 112, 11, 11, "hout", (0, 0, -1), weg=())
    for j in range(4):
        u = np.array([math.cos(math.radians(j * 45)), math.sin(math.radians(j * 45)), 0]) * 19
        g.stang("wiel", o - u, o + u, 16, 20, "donker", (0, 0, -1), weg=())
    g.b("wiel", (0, 8, 0), (12, 12, 30), "goud")
    i = A(16.0)
    i.rot("wiel", lambda t: (0, 0, 22.5 * t))
    return g.klaar(), i, 96


def lijst():
    d = {"vlecht": vlecht, "haarsliert": haarsliert, "paard": paard, "pannenkoek": pannenkoek, "ontbijttoren": ontbijttoren, "gooikussen": gooikussen, "klokwijzers": klokwijzers,
         "muiltje": muiltje, "muis": muis}
    for n in F.BLUBS:
        d["bedje_" + n] = lambda n=n: bedje(n)
    d.update({"gouden_bal": gouden_bal, "emmer": emmer, "schepnet": schepnet, "eierbed": lambda: eierbed(False), "eierbed_klein": lambda: eierbed(True), "spiegelzwaan": spiegelzwaan,
              "windvaan": windvaan, "eendje": eendje, "hanger": hanger, "dubbel": dubbel})
    for n in PAKKEN:
        d["pak_" + n] = lambda n=n: pak(n)
    d.update({"theekop": theekop, "stoel": stoel, "sleutel": sleutel, "reuzenguh": reuzenguh})
    for k in SCHAAK:
        for st in ("pion", "toren", "paard", "loper", "dame", "koning"):
            d[f"schaak_{st}_{k}"] = lambda st=st, k=k: schaak(st, k)
    d.update({"laars_bruin": lambda: laars((150, 98, 60)), "laars_rood": lambda: laars((196, 60, 70)), "laars_groen": lambda: laars((96, 150, 92)), "kasteelmuur": kasteelmuur,
              "groot_wiel": groot_wiel})
    return d


def schrijf_ding(n, fn):
    r = fn()
    bron, idle, zicht = r[0], r[1], r[2]
    meer = r[3] if len(r) > 3 else {}
    geo, img = bron[0], bron[1]
    naam = "vr_z9_ding_" + n
    if len(bron) == 2:
        F.binnen(geo)
        img = F.pak_een(geo, img)
    lo, hi = doos(geo)
    F.rond(geo, n != "reuzenguh")                          # (the mod's own guh is in GeckoLib's order already)
    geo["description"]["identifier"] = "geometry." + naam
    F.schrijf(os.path.join(GUHS, "geckolib", "models", "block", naam + ".geo.json"),
              json.dumps({"format_version": "1.12.0", "minecraft:geometry": [geo]}, separators=(",", ":")) + "\n")
    bones = {b["name"] for b in geo["bones"]}
    an = {"idle": idle.json(bones), **{k: v.json(bones) for k, v in meer.items()}}
    F.schrijf(os.path.join(GUHS, "geckolib", "animations", "block", naam + ".animation.json"),
              json.dumps({"format_version": "1.8.0", "animations": an}, separators=(",", ":")) + "\n")
    if n in ("reuzenguh", "dubbel"):
        img.save(os.path.join(GUHS, "textures", "entity", naam + ".png"), optimize=True)
        kb = 0
    else:
        kb = F.schrijf_png(naam, img)
    if n == "emmer":
        lo[1] -= 20
    F.meld(naam, geo, img, kb)
    return lo, hi, zicht, bool(an["idle"]["bones"])


def java(maten):
    t = ["package nl.juiced.guhs.feature.vadsrijk.zone9.figuren;", "",
         "/** GENERATED by tools/vadsrijk/zone9/dingen9.py: per loose model its reach round the block, bottom, top (blocks), view distance, moves or not. */",
         "final class Z9DingenMaten {", "    private Z9DingenMaten() {", "    }", "", "    static void vul() {"]
    for n, (lo, hi, z, b) in maten.items():
        r = max(abs(lo[0]), abs(hi[0]), abs(lo[2]), abs(hi[2])) + .6
        t.append(f'        Z9Dingen.soort("{n}", {r:.1f}f, {lo[1] - .6:.1f}f, {hi[1] + .8:.1f}f, {z}, {"true" if b else "false"});')
    t += ["    }", "}", ""]
    F.schrijf(JAVA, "\n".join(t))


if __name__ == "__main__":
    kies = sys.argv[1:]
    uit = {}
    for n, fn in lijst().items():
        if not kies or any(n.startswith(k) for k in kies):
            uit[n] = schrijf_ding(n, fn)
    if not kies:
        java(uit)
