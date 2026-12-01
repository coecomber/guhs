"""rvorm (zone 8 kit): towers, walls, houses, roofs, trees. Copy of renders-ridders/_bron/rvorm.py (read only there) with the DRAWN
parts replaced: flags and banners are blocks (and listed in W.vaandels), figures are only listed (W.figuren). Geen raytracer nodig."""
import math
import numpy as np
import rkit as K
from rkit import Mix, Laag, hash3, vnoise, vnoise3, V

PI = math.pi

def trap(n, f, half="bottom", vorm="straight"):
    n = n if n.endswith("_trap") else n + "_stairs"
    return "%s[facing=%s,half=%s,shape=%s,waterlogged=false]" % (n, f, half, vorm)


def plaat(n, t="bottom"):
    n = n if n.endswith("_plaat") else n + "_slab"
    return "%s[type=%s,waterlogged=false]" % (n, t)


def stam(n, as_="y"):
    return "%s[axis=%s]" % (n, as_)


def luik(n, f, open_=True, half="bottom"):
    return "%s_trapdoor[facing=%s,half=%s,open=%s,powered=false,waterlogged=false]" % (n, f, half, "true" if open_ else "false")


def lantaarn(hang=False):
    return "lantern[hanging=%s,waterlogged=false]" % ("true" if hang else "false")


BLAD = lambda n: n + "_leaves[distance=1,persistent=true,waterlogged=false]"
RICHT = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
TEGEN = {"north": "south", "south": "north", "east": "west", "west": "east"}

# ------------------------------------------------------------------------------------------------ materialen
RODE_STEEN = Mix(("bricks", 90), ("granite", 4), ("mud_bricks", 4), ("polished_granite", 2), seed=4)
class _Banden:
    """Gesteentelagen: banden met golving, donker en nat onderaan."""
    L = ["stone", "andesite", "stone", "tuff", "granite", "stone", "andesite", "cobblestone", "stone", "dripstone_block", "tuff", "andesite"]

    def __init__(self, lagen=None, dik=4.0, seed=3):
        self.l, self.dik, self.seed = lagen or self.L, dik, seed

    def ids(self, W, x, y, z):
        x, y, z = (np.asarray(q, float) for q in (x, y, z))
        g = y + 2.6 * vnoise(x, z, 26, self.seed) + 1.3 * vnoise(x, z, 8, self.seed + 1) + (hash3(x, y, z, 8) - .5) * 1.6
        k = np.floor(g / self.dik).astype(int) % len(self.l)
        ids = np.array([W.id(b) for b in self.l], np.uint16)
        out = ids[k]
        h = hash3(x, y, z, 5)
        out = np.where(h > .93, W.id("gravel"), out)
        out = np.where((h < .06), W.id("mossy_cobblestone"), out)
        nat = (y < 66 + 2 * vnoise(x, z, 7, 2))
        out = np.where(nat, np.where(h > .5, W.id("tuff"), np.where(h > .22, W.id("mossy_cobblestone"), W.id("cobbled_deepslate"))), out)
        return out.astype(np.uint16)


ROTS_BAND = _Banden()


def rotszuil(W, cx, cz, r, y0, y1, seed=1, taps=.25, grillig=.30, gras=True, mat=None, hang=0.0, sx=1.0, sz=1.0, vlak_top=False):
    """Grillige rotspiek; bovenkant vlak op y1 (eerste luchtblok). hang > 0 = iets breder bovenin."""
    mat = mat or ROTS_BAND
    R_ = r * (1 + taps + grillig) + 3
    b = W.box(cx - R_ * sx, y0, cz - R_ * sz, cx + R_ * sx, y1 - 1, cz + R_ * sz)
    if not b:
        return
    sl, x, y, z = b
    dx, dz = (x + .5 - cx) / sx, (z + .5 - cz) / sz
    d = np.hypot(dx, dz)
    t = (y - y0) / max(1.0, (y1 - y0))
    n = vnoise3(x.astype(float), y * .55, z.astype(float), max(5, r * .8), seed, 2)
    n2 = vnoise3(x.astype(float), y * .22, z.astype(float), 4.5, seed + 7, 2)
    laag = (hash3(np.floor((y + 2 * vnoise(x, z, 20, seed)) / 4), 0 * y, 0 * y, seed) - .5) * 1.5
    rr = r * (1 + taps * (1 - t) ** 1.5 + hang * np.sin(PI * t) * t + grillig * n) + 1.6 * n2 + laag
    # bovenste laag nooit kleiner dan bijna r
    rr = np.maximum(rr, np.where(t > .86, r * .93, 0))
    ruw = (2.2 if gras else 4.5) * r / 10
    tp = y1 - ruw * np.clip(vnoise(x, z, max(5, r * .7), seed + 3) + .25, 0, 1) - np.clip(d - r * .7, 0, 9) * (.25 if gras else .6) * (hash3(x, 0 * x, z, 3) * .6 + .7)
    if vlak_top:
        tp = np.full(x.shape, float(y1))
    m = (d <= rr) & (y < tp)
    W.put(sl, m, mat, x, y, z)
    if gras:
        W.put(sl, m & (y + 1 >= tp), "grass_block[snowy=false]", x, y, z)
ROTS = Mix(("stone", 40), ("andesite", 26), ("cobblestone", 14), ("tuff", 14), ("gravel", 3), ("mossy_cobblestone", 5), seed=2, vlek=7)
ROTS_WARM = Mix(("granite", 24), ("stone", 22), ("andesite", 20), ("tuff", 12), ("terracotta", 10), ("cobblestone", 8), ("coarse_dirt", 4), seed=5, vlek=6)
ROTS_NAT = Mix(("mossy_cobblestone", 30), ("cobblestone", 25), ("tuff", 25), ("mossy_stone_bricks", 10), ("dark_prismarine", 3), seed=6)
STEEN = Mix(("stone_bricks", 60), ("cracked_stone_bricks", 10), ("mossy_stone_bricks", 14), ("andesite", 10), ("cobblestone", 6), seed=7)
WIT = Mix(("quartz_block", 34), ("smooth_quartz", 30), ("calcite", 14), ("white_concrete", 10), ("quartz_bricks", 14), seed=8)
WIT_VOET = Mix(("calcite", 30), ("diorite", 24), ("polished_diorite", 24), ("quartz_bricks", 20), seed=9)
PAD = Mix(("packed_mud", 30), ("mud_bricks", 18), ("coarse_dirt", 14), ("gravel", 14), ("cobblestone", 14), ("andesite", 8), seed=10)


# ------------------------------------------------------------------------------------------------ ronde torens
def kantelen(W, cx, cz, r, y, mat, n=None, h=1, dik=1.0, vol_h=1):
    """Borstwering: ring van vol_h hoog en daarop kantelen."""
    for k in range(vol_h):
        W.omw(cx, cz, y + k, [r], mat, hol=dik)
    n = n or max(6, int(round(2 * PI * r / 2.6)))
    b = W.box(cx - r - 1, y + vol_h, cz - r - 1, cx + r + 1, y + vol_h + h - 1, cz + r + 1)
    if not b:
        return
    sl, x, yy, z = b
    dx, dz = x + .5 - cx, z + .5 - cz
    d = np.hypot(dx, dz)
    a = (np.arctan2(dz, dx) / (2 * PI) * n) % 1.0
    W.put(sl, (d <= r) & (d > r - dik) & (a < .55), mat, x, yy, z)


def kraag(W, cx, cz, r, y, mat, uit=1.0, n=None, h=2):
    """Kraagstenen onder een uitkragende kop (boogjes)."""
    n = n or max(8, int(round(2 * PI * r / 2.2)))
    b = W.box(cx - r - uit - 1, y, cz - r - uit - 1, cx + r + uit + 1, y + h - 1, cz + r + uit + 1)
    if not b:
        return
    sl, x, yy, z = b
    dx, dz = x + .5 - cx, z + .5 - cz
    d = np.hypot(dx, dz)
    a = (np.arctan2(dz, dx) / (2 * PI) * n) % 1.0
    rr = r + uit * (yy - y + 1) / h
    W.put(sl, (d <= rr) & (d > r - 1) & (a < .5), mat, x, yy, z)


def dakprof(r, h, krul=1.0, uit=0.0):
    """Straal per laag: krul > 1 = heksenhoed (hol), < 1 = bol."""
    h = int(h)
    return [max(0.72, (r + uit * max(0, 1 - k / 2.0)) * (1 - k / h) ** krul) for k in range(h)]


def uiprof(r, h):
    out = []
    for k in range(int(h)):
        t = k / h
        if t < .62:
            out.append(r * (0.80 + .34 * math.sin(PI * min(1, t / .55))))
        else:
            out.append(max(.72, r * .86 * ((1 - t) / .38) ** 1.7))
    return out


def ramen(W, cx, cz, r, y, h, aantal, hoek=0.0, glas="yellow_stained_glass", kader=None, br=1.0, bank=None):
    """Smalle hoge ramen rondom (op straal r)."""
    for k in range(aantal):
        a = hoek + k * 2 * PI / aantal
        c, s = math.cos(a), math.sin(a)
        b = W.box(cx + c * r - 4, y - 1, cz + s * r - 4, cx + c * r + 4, y + h, cz + s * r + 4)
        if not b:
            continue
        sl, x, yy, z = b
        dx, dz = x + .5 - cx, z + .5 - cz
        lang = dx * c + dz * s
        dw = -dx * s + dz * c
        d = np.hypot(dx, dz)
        wand = (d <= r + .6) & (d > r - 1.3) & (lang > 0)
        if kader:
            W.put(sl, wand & (np.abs(dw) <= br * .5 + 1.0) & (yy >= y - 1) & (yy <= y + h) & (d > r - 1.3), kader, x, yy, z, alleen=_nietlucht(W))
        W.put(sl, wand & (np.abs(dw) <= br * .5 + .05) & (yy >= y) & (yy < y + h), glas, x, yy, z, alleen=_nietlucht(W))


def _nietlucht(W):
    return np.arange(1, len(W.pal), dtype=np.uint16)


ORDE = {"beer": dict(a=(178, 34, 34), b=(246, 196, 70), c=(120, 70, 34)),
        "zwaan": dict(a=(40, 96, 196), b=(250, 250, 252), c=(240, 190, 80)),
        "hert": dict(a=(36, 112, 52), b=(214, 140, 70), c=(120, 78, 40)),
        "das": dict(a=(28, 28, 32), b=(244, 244, 244), c=(200, 40, 50))}



# ------------------------------------------------------------------------------------------------ flags and banners: BLOCKS
def vlaggenstok(W, x, y, z, h, kleur, w=3.2, hh=1.5, hoek=20.0, stok=(120, 92, 60), tex=None):
    """Flag on a pole: a fence pole of h blocks (its foot goes down to what it stands on) with a wool pennant."""
    hout = "pale_oak" if min(stok) > 180 else "spruce"
    x0, z0, y0, n = math.floor(x), math.floor(z), math.floor(y), max(2, int(round(h)))
    for k in range(n):
        W.zet(x0, y0 + k, z0, hout + "_fence")
    k = 1
    while k < 4 and W.leeg(x0, y0 - k, z0):
        W.zet(x0, y0 - k, z0, hout + "_fence")
        k += 1
    W.zet(x0, y0 + n, z0, "end_rod[facing=up]" if hout == "pale_oak" else "lightning_rod[facing=up,powered=false,waterlogged=false]")
    a, b = (K.wol(q) + "_wool" for q in kleur[:2])
    ca, sa = math.cos(math.radians(hoek)), math.sin(math.radians(hoek))
    dx, dz = (int(math.copysign(1, ca)), 0) if abs(ca) > .7 else (0, int(math.copysign(1, sa)))
    L = max(2, int(round(w)))
    for i in range(1, L + 1):
        W.zet(x0 + dx * i, y0 + n - 1, z0 + dz * i, a if i % 2 else b, keep=True)
        if hh > 1 and i <= L * .6:
            W.zet(x0 + dx * i, y0 + n - 2, z0 + dz * i, b if i % 2 else a, keep=True)
    W.beweeg("vlag", x0, y0 + n - 1, z0, kleur=[a, b])


# heads: rows from the top; letters -> block per orde
KOP = {"beer": (["b...b", "bbbbb", "bkbkb", "bpkpb", ".ppp."], {"b": "brown_wool", "k": "black_wool", "p": "terracotta"}),
       "zwaan": (["..ww.", "..wo.", "..w..", ".www.", "wwww."], {"w": "white_wool", "o": "orange_wool"}),
       "hert": (["h.h.h", "hhhhh", ".bbb.", ".kbk.", "..k.."], {"h": "yellow_terracotta", "b": "brown_wool", "k": "black_wool"}),
       "das": (["k...k", ".k.k.", ".k.k.", ".....", "..k.."], {"k": "black_wool"})}
KOP3 = {"beer": (["b.b", "bbb", "bkb"], {"b": "brown_wool", "k": "black_wool"}), "zwaan": ([".wo", ".w.", "www"], {"w": "white_wool", "o": "orange_wool"}),
        "hert": (["h.h", "hbh", ".k."], {"h": "yellow_terracotta", "b": "brown_wool", "k": "black_wool"}), "das": (["kwk", "kwk", "wkw"], {"w": "white_wool", "k": "black_wool"})}
VELD_ = {"beer": ("red_wool", "yellow_wool"), "zwaan": ("blue_wool", "white_wool"), "hert": ("green_wool", "orange_wool"), "das": ("white_wool", "black_wool")}


def _vaandelblok(orde, i, k, w, h, n):
    """Block of cell (column i from the middle, row k from the top) of a banner, or None."""
    if h > 4 and k >= h - 2 and abs(i) > max(0, n - (1 if k == h - 2 else 2)):
        return None
    rows, kl = KOP[orde] if w >= 5 else KOP3[orde]
    veld, rand = VELD_[orde]
    k0 = 2 if h > len(rows) + 3 else 1
    r, q = k - k0, i + len(rows[0]) // 2
    if 0 <= r < len(rows) and 0 <= q < len(rows[0]) and rows[r][q] != ".":
        return kl[rows[r][q]]
    if k == 0 or (k == h - 4 and h > 8):
        return rand
    if orde == "das" and abs(i) % 2 == 1 and k > k0 + len(rows):
        return "black_wool"
    return veld


def vaandel(W, x, y, z, hoek, w=3, h=5, orde="beer", punt=True, lang=False, lijst=True, spiegel=False):
    """Hanging banner of wool, one block thick: (x, y, z) = middle of the top edge, hoek = direction of the cloth (0 = +x, 90 = +z).
    The cell row hangs from y - 1 down; put it against a wall or on a frame."""
    w, h = int(w) | 1, int(round(h))
    a = math.radians(hoek)
    c, s = math.cos(a), math.sin(a)
    x0, y0, z0 = math.floor(x), math.floor(y), math.floor(z)
    n = w // 2
    for i in range(-n, n + 1):
        cx, cz = x0 + int(round(i * c)), z0 + int(round(i * s))
        for k in range(h):
            b = _vaandelblok(orde, i, k, w, h, n)
            if b:
                W.zet(cx, y0 - 1 - k, cz, b)
    if lijst:
        W.vaandels.append(dict(orde=orde, p=W._w(x0, y0 - 1, z0), hoek=hoek, w=w, h=h))


def vaandel_toren(W, cx, cz, r, y, hoek, w=3, h=6, orde="beer", lang=False):
    """Banner against a round tower at hoek (degrees, 0 = east, 90 = south): flat panel just outside the wall, held by cleats."""
    w, h = int(w) | 1, int(round(h))
    a = math.radians(hoek)
    ca, sa = math.cos(a), math.sin(a)
    n = w // 2
    for i in range(-n, n + 1):
        if abs(ca) > .75:
            qx, qz = cx + ca * (r + .6), cz + sa * r + i
        elif abs(sa) > .75:
            qx, qz = cx + ca * r + i, cz + sa * (r + .6)
        else:
            qx, qz = cx + ca * (r + .6) - sa * i * .72, cz + sa * (r + .6) + ca * i * .72
        for k in range(h):
            b = _vaandelblok(orde, i, k, w, h, n)
            if not b:
                continue
            yy = math.floor(y) - 1 - k
            W.zet(qx, yy, qz, b)
            if k % 3 == 0:                      # cleats back to the curved wall
                for t in (1, 2, 3, 4):
                    bx, bz = qx - ca * t, qz - sa * t
                    if (math.floor(bx), math.floor(bz)) == (math.floor(qx), math.floor(qz)):
                        continue
                    if not W.leeg(bx, yy, bz):
                        break
                    W.zet(bx, yy, bz, "spruce_planks")
    W.vaandels.append(dict(orde=orde, p=W._w(cx + ca * (r + .6), y - 1, cz + sa * (r + .6)), hoek=hoek + 90, w=w, h=h))


# ------------------------------------------------------------------------------------------------ figures: only listed
def dier(W, geo, x, y, z, yaw=0, schaal=1.0, **k):
    W.figuur(geo, x, y, z, yaw)


def guh(W, x, y, z, yaw=180, skin="guh", schaal=.8):
    W.figuur("guh", x, y, z, yaw, skin=skin)


def ordeguh(W, orde, x, y, z, yaw=180, schaal=.8, **k):
    W.figuur("ordeguh", x, y, z, yaw, orde=orde)


def ridderpaard(W, orde, x, y, z, yaw=0, schaal=1.0, **k):
    W.figuur("ridderpaard", x, y, z, yaw, orde=orde)


def beer(W, x, y, z, yaw=180, schaal=1.0, **k):
    W.figuur("beer", x, y, z, yaw, orde="beer")


def doos(*a, **k):
    pass


def menigte(W, punten, orde=None, seed=0, kijk=None, schaal=.8):
    for (x, y, z) in punten:
        W.figuur("menigte", x, y, z, 0, orde=orde)


def yaw_naar(dx, dz):
    return math.degrees(math.atan2(-dx, -dz))


def toren(W, cx, cz, y0, h, r, wand, rand=None, kop=1.0, kop_h=4, dak=None, dak_h=10, krul=1.25, buik=0.0, voet=1.5, n=0, vlag=None, glas="yellow_stained_glass",
          raam_n=5, raam_rijen=None, raam_h=3, kader=None, ui=False, dak_rand=1.3, band=None, taps=0.0, hoek0=0.3, kantel=True, spits=True, vlag_h=6, vul=True):
    """Ronde toren; geeft (y van de kop, straal van de kop)."""
    rand = rand or wand
    prof = []
    for k in range(int(h)):
        t = k / h
        prof.append(r * (1 - taps * t) + voet * max(0, 1 - k / 7.0) ** 1.5 + buik * math.sin(PI * t) ** 1.2)
    W.omw(cx, cz, y0, prof, wand, hol=0 if vul and r < 4 else 2.2, n=n)
    if r >= 4:
        W.omw(cx, cz, y0 + int(h) - 1, [prof[-1]], wand, n=n)
    if band:
        for t in (.33, .66):
            k = int(h * t)
            W.omw(cx, cz, y0 + k, [prof[k] + .45], band, hol=1.4, n=n)
    rk = prof[-1]
    y = y0 + int(h)
    if kop:
        kraag(W, cx, cz, rk, y - 2, rand, uit=kop, h=2)
        W.omw(cx, cz, y, [rk + kop] * int(kop_h), wand, hol=2.2 if rk > 3.5 else 0, n=n)
        W.omw(cx, cz, y, [rk + kop], rand, n=n)
        W.omw(cx, cz, y + int(kop_h) - 1, [rk + kop], rand, n=n)
        if rk > 2.4:
            ramen(W, cx, cz, rk + kop, y + 1, max(1, int(kop_h) - 2), max(4, raam_n), hoek0 + .3, glas)
        y += int(kop_h)
    rows = raam_rijen if raam_rijen is not None else [int(h * .25), int(h * .55), int(h * .8)]
    for i, k in enumerate(rows):
        if 0 < k < h - 2:
            ramen(W, cx, cz, prof[k], y0 + k, raam_h, raam_n, hoek0 + (.5 * i), glas, kader)
    rr = rk + kop
    if kantel and not (dak and dak_rand > 0.1 and dak_rand < 90 and not kantel):
        if not dak:
            kantelen(W, cx, cz, rr + .4, y, rand)
    top = y
    if dak:
        pr = uiprof(rr + dak_rand * .6, dak_h) if ui else dakprof(rr + dak_rand, dak_h, krul)
        W.omw(cx, cz, y, pr, dak, hol=2.0 if rr > 4 else 0, n=n)
        top = y + len(pr)
        if spits:
            W.balk((cx, top - .5, cz), (cx, top + 1.6, cz), .3, (240, 200, 90))
            W.balk((cx, top + .6, cz), (cx, top + 1.1, cz), .7, (240, 200, 90))
    if vlag:
        vlaggenstok(W, cx, top + (1.0 if dak else .5), cz, vlag_h if dak else vlag_h + 2, vlag, hoek=200 + (hash3(cx, 0, cz, 3) * 50).item())
    return top, rr


# ------------------------------------------------------------------------------------------------ muren
def muur(W, pts, y0, h, dik, mat, rand=None, kant=True, loop=None, voet=0.0, boog=None, gesloten=False, y0fn=None):
    """Weermuur langs een polylijn: pts [(x, z)...]; y0 = onderkant (of y0fn(x,z)), h hoog, kantelen aan beide zijden."""
    rand = rand or mat
    P = [np.array(p, float) for p in pts] + ([np.array(pts[0], float)] if gesloten else [])
    for i in range(len(P) - 1):
        a, c = P[i], P[i + 1]
        d = c - a
        L = np.linalg.norm(d)
        if L < .1:
            continue
        u = d / L
        nrm = np.array([-u[1], u[0]])
        lo, hi = np.minimum(a, c) - dik - 3, np.maximum(a, c) + dik + 3
        b = W.box(lo[0], y0, lo[1], hi[0], y0 + h + 3, hi[1])
        if not b:
            continue
        sl, x, y, z = b
        qx, qz = x + .5 - a[0], z + .5 - a[1]
        t = qx * u[0] + qz * u[1]
        s = qx * nrm[0] + qz * nrm[1]
        in_ = (t >= -.5) & (t <= L + .5)
        hw = dik / 2
        yt = y0 + h
        W.put(sl, in_ & (np.abs(s) <= hw + voet * np.clip(1 - (y - y0) / 6.0, 0, 1)) & (y < yt - 1), mat, x, y, z)
        W.put(sl, in_ & (np.abs(s) <= hw + .6) & (y == yt - 1), rand, x, y, z)
        # kraagsteentjes
        W.put(sl, in_ & (np.abs(s) <= hw + .9) & (np.abs(s) > hw) & (y == yt - 2) & ((np.floor(t) % 2) == 0), rand, x, y, z)
        if kant:
            W.put(sl, in_ & (np.abs(s) <= hw + .9) & (np.abs(s) > hw - .35) & (y == yt), rand, x, y, z)
            W.put(sl, in_ & (np.abs(s) <= hw + .9) & (np.abs(s) > hw - .35) & (y == yt + 1) & ((np.floor(t) % 3) < 2), rand, x, y, z)


def poort(W, x, z, y0, hoek, breed, hoog, diep, mat=None):
    """Boogpoort uitsparen: richting hoek (graden) is de looprichting."""
    a = math.radians(hoek)
    c, s = math.cos(a), math.sin(a)
    m = diep + breed
    b = W.box(x - m, y0, z - m, x + m, y0 + hoog, z + m)
    if not b:
        return
    sl, X, Y, Z = b
    dx, dz = X + .5 - x, Z + .5 - z
    t = dx * c + dz * s
    q = np.abs(-dx * s + dz * c)
    hr = hoog - breed / 2
    boog = (Y + .5 - y0 <= hr) | ((q ** 2 + (Y + .5 - y0 - hr) ** 2) <= (breed / 2) ** 2)
    W.put(sl, (np.abs(t) <= diep / 2) & (q <= breed / 2) & boog, mat, X, Y, Z)


# ------------------------------------------------------------------------------------------------ huizen
STIJL = {
    "beer": dict(voet="granite", muur=Mix(("bricks", 80), ("terracotta", 12), ("granite", 8), seed=3), hout="dark_oak_log", dak="brick", dakvol="bricks", plank="dark_oak", raam="brown_stained_glass", luik="spruce"),
    "beer2": dict(voet="cobblestone", muur="white_terracotta", hout="dark_oak_log", dak="guhs:dakpan_kersrood_trap", dakvol="guhs:dakpan_kersrood", plank="dark_oak", raam="brown_stained_glass", luik="dark_oak"),
    "zwaan": dict(voet="polished_diorite", muur=Mix(("smooth_quartz", 60), ("calcite", 30), ("white_concrete", 20), seed=3), hout="quartz_pillar", dak="guhs:dakpan_hemelsblauw_trap", dakvol="guhs:dakpan_hemelsblauw", plank="birch", raam="light_blue_stained_glass", luik="birch"),
    "hert": dict(voet="mossy_cobblestone", muur=Mix(("spruce_planks", 70), ("stripped_spruce_log[axis=y]", 18), ("dark_oak_planks", 12), seed=3), hout="dark_oak_log", dak="dark_oak", dakvol="dark_oak_planks", plank="spruce", raam="yellow_stained_glass", luik="dark_oak"),
    "hert2": dict(voet="mossy_stone_bricks", muur="spruce_planks", hout="stripped_dark_oak_log", dak="oxidized_cut_copper", dakvol="oxidized_cut_copper", plank="spruce", raam="yellow_stained_glass", luik="spruce"),
    "das": dict(voet="polished_blackstone", muur="white_concrete", hout="stripped_dark_oak_log", dak="deepslate_tile", dakvol="deepslate_tiles", plank="dark_oak", raam="light_gray_stained_glass", luik="dark_oak"),
    "dorp": dict(voet="cobblestone", muur="white_terracotta", hout="oak_log", dak="spruce", dakvol="spruce_planks", plank="oak", raam="yellow_stained_glass", luik="spruce"),
}


def huis(W, x, z, y, w, d, h, stijl="beer", nok="x", verd=1, deur="south", schoorsteen=True, seed=0, uitkraag=True, kruis=True, bloem=True):
    """Vakwerkhuis: hoek (x, z), w langs x, d langs z; h = wandhoogte per verdieping; nok langs x of z."""
    s = STIJL[stijl]
    x2, z2 = x + w - 1, z + d - 1
    yy = y
    hout = s["hout"]
    logy = stam(hout)
    # fundering naar beneden
    for (a, b_) in ((0, 0),):
        W.vul(x, y - 4, z, x2, y - 1, z2, s["voet"])
    xa, za, xb, zb = x, z, x2, z2
    for v in range(verd):
        if v and uitkraag:
            xa, za, xb, zb = xa - 1, za - 1, xb + 1, zb + 1
            W.vul(xa, yy, za, xb, yy, zb, stam(hout, "x"))
            yy += 1
        W.vul(xa, yy, za, xb, yy + h - 1, zb, s["muur"])
        W.vul(xa + 1, yy, za + 1, xb - 1, yy + h - 1, zb - 1, None)
        W.vul(xa + 1, yy - 1, za + 1, xb - 1, yy - 1, zb - 1, s["plank"] + "_planks")
        if v == 0:
            for q in (za, zb):
                W.vul(xa, yy, q, xb, yy, q, s["voet"])
            for q in (xa, xb):
                W.vul(q, yy, za, q, yy, zb, s["voet"])
        for (a, c) in ((xa, za), (xb, za), (xa, zb), (xb, zb)):
            W.vul(a, yy, c, a, yy + h - 1, c, logy)
        W.vul(xa, yy + h - 1, za, xb, yy + h - 1, za, stam(hout, "x"))
        W.vul(xa, yy + h - 1, zb, xb, yy + h - 1, zb, stam(hout, "x"))
        W.vul(xa, yy + h - 1, za, xa, yy + h - 1, zb, stam(hout, "z"))
        W.vul(xb, yy + h - 1, za, xb, yy + h - 1, zb, stam(hout, "z"))
        # ramen
        for q, fc in ((zb, "south"), (za, "north")):
            for a in range(xa + 2, xb - 1, 3):
                for k in range(1, h - 1):
                    if k <= 2:
                        W.zet(a, yy + k, q, s["raam"])
                oz = 1 if fc == "south" else -1
                W.zet(a - 1, yy + 1, q + oz, luik(s["luik"], fc))
                W.zet(a + 1, yy + 1, q + oz, luik(s["luik"], fc))
                if bloem and hash3(a, yy, q, seed) > .35:
                    W.zet(a, yy, q + oz, luik(s["luik"], fc, False, "top"))
                    W.zet(a, yy + 1, q + oz, ("potted_red_tulip", "potted_poppy", "potted_allium", "potted_azure_bluet", "potted_dandelion")[int(hash3(a, 1, q, 5) * 4.99)])
        for q, fc in ((xb, "east"), (xa, "west")):
            for a in range(za + 2, zb - 1, 3):
                for k in range(1, h - 1):
                    if k <= 2:
                        W.zet(q, yy + k, a, s["raam"])
                oz = 1 if fc == "east" else -1
                W.zet(q + oz, yy + 1, a - 1, luik(s["luik"], fc))
                W.zet(q + oz, yy + 1, a + 1, luik(s["luik"], fc))
        if v == 0 and deur:
            ddx, ddz = RICHT[deur]
            mx, mz = (xa + xb) // 2, (za + zb) // 2
            px, pz = (mx, zb) if deur == "south" else (mx, za) if deur == "north" else (xb, mz) if deur == "east" else (xa, mz)
            dn = s["plank"] if s["plank"] != "guhs" else "oak"
            for k, hf in ((0, "lower"), (1, "upper")):
                W.zet(px, yy + k, pz, "%s_door[facing=%s,half=%s,hinge=left,open=false,powered=false]" % (dn, TEGEN[deur], hf))
            W.zet(px, yy + 2, pz, stam(hout, "x" if ddz else "z"))
            W.zet(px + ddx, yy + 2, pz + ddz, plaat(s["plank"], "top"))
            sx, sz = (1, 0) if ddz else (0, 1)
            for q_ in (-1, 0, 1):
                for k_ in (0, 1):
                    W.zet(px + ddx + sx * q_, yy + k_, pz + ddz + sz * q_, None)
            W.zet(px + ddx - sx, yy + 3, pz + ddz - sz, plaat(s["plank"], "top"))       # (2 free cells under the lamp)
            W.zet(px + ddx - sx, yy + 2, pz + ddz - sz, lantaarn(True))
        yy += h
    zadel(W, xa, za, xb, zb, yy, s, nok)
    if schoorsteen:
        cx_, cz_ = (xa + 1, (za + zb) // 2 + 1) if nok == "x" else ((xa + xb) // 2 + 1, za + 1)
        t = yy + (min(xb - xa, zb - za) // 2) + 2
        W.vul(cx_, yy, cz_, cx_, t, cz_, "bricks" if stijl != "zwaan" else "polished_diorite")
        W.zet(cx_, t + 1, cz_, "flower_pot" if V.has_block("minecraft:flower_pot") else "cobblestone_wall")
    return yy


def zadel(W, xa, za, xb, zb, yy, s, nok="x", over=1):
    """Zadeldak met traptreden."""
    dak, vol = s["dak"], s["dakvol"]
    if nok == "x":
        half = (zb - za + 1 + 2 * over) / 2
        n = int(math.ceil(half))
        for k in range(n):
            zn, zs = za - over + k, zb + over - k
            if zn > zs:
                break
            if zn == zs:
                W.vul(xa - over, yy + k, zn, xb + over, yy + k, zn, plaat_van(dak))
            else:
                W.vul(xa - over, yy + k, zn, xb + over, yy + k, zn, trap(dak, "south"))
                W.vul(xa - over, yy + k, zs, xb + over, yy + k, zs, trap(dak, "north"))
                if zn + 1 <= zs - 1:
                    W.vul(xa, yy + k, zn + 1, xa, yy + k, zs - 1, s["muur"])
                    W.vul(xb, yy + k, zn + 1, xb, yy + k, zs - 1, s["muur"])
                    if k + 1 == n - (0 if half == n else 1) or zn + 1 >= zs - 1:
                        pass
                # dubbele dakdikte aan de binnenkant
                if k > 0 and zn <= zs:
                    W.vul(xa + 1, yy + k - 1, zn, xb - 1, yy + k - 1, zn, vol, keep=True)
                    W.vul(xa + 1, yy + k - 1, zs, xb - 1, yy + k - 1, zs, vol, keep=True)
        mid = (za + zb) // 2
        if zb - za >= 4:
            for q in (xa, xb):
                W.zet(q, yy + 1, mid, s["raam"])
    else:
        half = (xb - xa + 1 + 2 * over) / 2
        n = int(math.ceil(half))
        for k in range(n):
            xw, xe = xa - over + k, xb + over - k
            if xw > xe:
                break
            if xw == xe:
                W.vul(xw, yy + k, za - over, xw, yy + k, zb + over, plaat_van(dak))
            else:
                W.vul(xw, yy + k, za - over, xw, yy + k, zb + over, trap(dak, "east"))
                W.vul(xe, yy + k, za - over, xe, yy + k, zb + over, trap(dak, "west"))
                if xw + 1 <= xe - 1:
                    W.vul(xw + 1, yy + k, za, xe - 1, yy + k, za, s["muur"])
                    W.vul(xw + 1, yy + k, zb, xe - 1, yy + k, zb, s["muur"])
                if k > 0:
                    W.vul(xw, yy + k - 1, za + 1, xw, yy + k - 1, zb - 1, vol, keep=True)
                    W.vul(xe, yy + k - 1, za + 1, xe, yy + k - 1, zb - 1, vol, keep=True)
        mid = (xa + xb) // 2
        if xb - xa >= 4:
            for q in (za, zb):
                W.zet(mid, yy + 1, q, s["raam"])


def plaat_van(dak):
    if dak.endswith("_trap"):
        return plaat(dak[:-5] + "_plaat")
    return plaat(dak)


def kraam(W, x, y, z, kl=("red", "white"), facing="south", waar=0):
    """Marktkraampje 4x3."""
    for (a, b_) in ((0, 0), (3, 0), (0, 2), (3, 2)):
        W.vul(x + a, y, z + b_, x + a, y + 1 + (1 if b_ == (0 if facing == "south" else 2) else 0), z + b_, "spruce_fence")
    for a in range(-1, 5):
        c = kl[(a + 1) % 2] + "_wool"
        for b_ in range(-1, 4):
            hh = y + 3 - (1 if (b_ >= 2 if facing == "south" else b_ <= 0) else 0)
            W.zet(x + a, hh, z + b_, c)
    toon = z + 2 if facing == "south" else z
    W.vul(x, y, toon, x + 3, y, toon, "barrel[facing=up,open=false]")
    waren = [["hay_block[axis=y]", "pumpkin", "melon", "hay_block[axis=y]"], ["guhs:block_of_kaasknabbels", "guhs:gatenkaas", "guhs:gatenkaas", "guhs:block_of_kaasknabbels"],
             ["red_wool", "blue_wool", "yellow_wool", "green_wool"], ["cake[bites=0]", "cake[bites=2]", "cake[bites=0]", "cake[bites=0]"],
             ["anvil[facing=north]", "grindstone[face=floor,facing=north]", "smithing_table", "barrel[facing=up,open=false]"],
             ["honeycomb_block", "honey_block", "beehive[facing=south,honey_level=5]", "honeycomb_block"]][waar % 6]
    for i, b_ in enumerate(waren):
        if i % 2 == 0 or waar in (1, 5):
            W.zet(x + i, y + 1, toon, b_)
    W.vul(x + 1, y, z + 1, x + 1, y, z + 1, waren[0])


def tent(W, cx, cz, y, r, h, kl, vlag=None, wand=3):
    """Ronde toernooitent: gestreepte wand en puntdak."""
    n = max(8, int(round(2 * PI * r / 2.2)) // 2 * 2)

    def streep(a_, b_):
        ia, ib = W.id(a_), W.id(b_)

        def f(x, y_, z):
            t = np.floor((np.arctan2(z + .5 - cz, x + .5 - cx) / (2 * PI) + .5) * n) % 2
            return np.where(t < 1, ia, ib)
        return f
    W.omw(cx, cz, y, [r] * wand, streep(*kl), hol=1.2)
    W.omw(cx, cz, y + wand, [r + 1.2] + [max(.5, (r + .8) * (1 - (k + 1) / h) ** 1.35) for k in range(int(h) - 1)], streep(kl[1], kl[0]), hol=0)
    poort(W, cx, cz + r, y, 90, max(2, r * .5), min(wand, 3), 4)
    W.balk((cx, y + wand + h - 1, cz), (cx, y + wand + h + 2.5, cz), .2, (150, 116, 70))
    if vlag:
        vlaggenstok(W, cx, y + wand + h - 1, cz, 4, vlag, w=2.4, hh=1.2, hoek=200)
    for k in range(6):
        a = k / 6 * 2 * PI + .3
        W.balk((cx + math.cos(a) * (r + .8), y + wand + .4, cz + math.sin(a) * (r + .8)), (cx + math.cos(a) * (r + 2.6), y, cz + math.sin(a) * (r + 2.6)), .07, (210, 196, 160))


# ------------------------------------------------------------------------------------------------ bomen en planten
def boom(W, x, y, z, soort="oak", h=6, r=3.0, seed=0):
    rng = np.random.RandomState((int(x) * 73 + int(z) * 179 + seed) & 0x7fffffff)
    W.vul(x, y, z, x, y + h - 1, z, stam({"cherry": "cherry_log"}.get(soort, soort + "_log") if soort != "azalea" else "oak_log"))
    bl = BLAD(soort) if soort not in ("azalea", "bloei") else BLAD("flowering_azalea")
    if soort == "spruce":
        for k in range(int(h * 1.5)):
            rr = max(.6, r * (1 - k / (h * 1.5)) * (1.0 if k % 2 == 0 else .68))
            W.omw(x + .5, z + .5, y + 2 + k, [rr], bl, keep=True)
        return
    if soort == "birch":
        W.bol(x + .5, y + h, z + .5, r * .8, bl, ry=r * 1.15, keep=True, ruis=.25, seed=seed)
        return
    if soort == "cypres":
        return
    W.bol(x + .5, y + h, z + .5, r, bl, ry=r * .8, keep=True, ruis=.22, seed=int(x) & 15)
    for k in range(2):
        a = rng.uniform(0, 6.28)
        W.bol(x + .5 + math.cos(a) * r * .6, y + h - .6 + rng.uniform(-.8, 1.2), z + .5 + math.sin(a) * r * .6, r * .7, bl, ry=r * .55, keep=True, ruis=.2, seed=k)


def cipres(W, x, y, z, h=8, r=1.6, blad="spruce"):
    W.omw(x + .5, z + .5, y, [max(.5, r * math.sin(PI * min(1, (k + 1.2) / (h + 1))) ** .7) for k in range(h)], BLAD(blad), keep=True)


def struik(W, x, y, z, r=1.4, blad="oak"):
    W.bol(x + .5, y + r * .4, z + .5, r, BLAD(blad), ry=r * .8, keep=True, ruis=.2)


def reuzenboom(W, cx, cz, y0, h, r, kruin=18, stamm=None, blad=None, seed=1, wortels=7, takken=6, kruinen=None, krom=2.0):
    """Reuzenboom; geeft lijst van takpunten."""
    rng = np.random.RandomState(seed)
    stamm = stamm or Mix(("dark_oak_wood[axis=y]", 46), ("spruce_wood[axis=y]", 34), ("oak_wood[axis=y]", 12), ("moss_block", 5), ("stripped_spruce_wood[axis=y]", 3), seed=seed, vlek=4)
    blad = blad or Mix((BLAD("oak"), 50), (BLAD("dark_oak"), 20), (BLAD("jungle"), 20), (BLAD("flowering_azalea"), 4), (BLAD("azalea"), 8), seed=seed, vlek=8)
    pts, rr = [], []
    n = 10
    a0 = rng.uniform(0, 6.28)
    for i in range(n + 1):
        t = i / n
        pts.append((cx + math.sin(t * 3 + a0) * krom * t, y0 - 3 + (h + 3) * t, cz + math.cos(t * 2.6 + a0) * krom * t))
        rr.append(r * (1 - .52 * t ** 1.2) + r * .7 * max(0, 1 - t * 5) ** 1.6)
    W.buis(pts, rr, stamm)
    for k in range(wortels):
        a = a0 + k / wortels * 2 * PI + rng.uniform(-.25, .25)
        L = r * rng.uniform(1.9, 2.9)
        W.buis([(cx + math.cos(a) * r * .6, y0 + r * .9, cz + math.sin(a) * r * .6), (cx + math.cos(a) * r * 1.5, y0 + r * .25, cz + math.sin(a) * r * 1.5), (cx + math.cos(a + .2) * L, y0 - 1.5, cz + math.sin(a + .2) * L)], [r * .42, r * .34, r * .2], stamm)
    top = np.array(pts[-1])
    eind = []
    for k in range(takken):
        a = a0 + k / takken * 2 * PI + rng.uniform(-.3, .3)
        ty = rng.uniform(.62, .95)
        p0 = np.array(pts[int(ty * n)])
        L = kruin * rng.uniform(.55, .9)
        p1 = p0 + (math.cos(a) * L * .55, L * .25, math.sin(a) * L * .55)
        p2 = p0 + (math.cos(a) * L, L * .5 + rng.uniform(-1, 3), math.sin(a) * L)
        W.buis([p0, p1, p2], [r * .42, r * .3, r * .16], stamm)
        eind.append(p2)
        kr = kruin * rng.uniform(.42, .58)
        W.bol(p2[0], p2[1] + kr * .25, p2[2], kr, blad, ry=kr * .62, keep=True, ruis=.28, seed=seed + k)
    W.bol(top[0], top[1] + kruin * .18, top[2], kruin * .72, blad, ry=kruin * .5, keep=True, ruis=.28, seed=seed)
    return eind, pts, rr


def kleed(W, x, z, y, r, kl=("red_carpet", "white_carpet")):
    for a in range(-r, r + 1):
        for b in range(-r, r + 1):
            W.zet(x + a, y, z + b, kl[(a + b) % 2])


def reuzenzwaan(W, cx, cz, y, L, hoek, hals=1.0, kroon=True, veer=None, kop_omlaag=False, oog=True):
    """Zwaan van blokken: L = lengte van het lijf, hoek = vaarrichting (graden, 0 = +x). Geeft functie lok(vooruit, omhoog, zij)."""
    a = math.radians(hoek)
    f = np.array([math.cos(a), 0, math.sin(a)])
    s = np.array([-math.sin(a), 0, math.cos(a)])
    o = np.array([cx, y, cz], float)

    def P(v, h, q=0.0):
        return o + f * v + np.array([0, h, 0]) + s * q
    veer = veer or Mix(("white_wool", 46), ("snow_block", 34), ("white_concrete", 14), ("guhs:pluisdak", .01), seed=12, vlek=5)
    schaduw = Mix(("light_gray_wool", 3), ("white_wool", 20), ("calcite", 8), seed=13)
    b = L * .27
    W.buis([P(-L * .42, b * .55), P(-L * .2, b * .45), P(0, b * .35), P(L * .25, b * .45), P(L * .40, b * .75)], [b * .45, b * .9, b, b * .85, b * .5], veer, plat=.82)
    # staart
    W.buis([P(-L * .40, b * .55), P(-L * .56, b * 1.15)], [b * .42, b * .12], veer)
    # vleugels
    for q in (-1, 1):
        W.buis([P(L * .24, b * .7, q * b * .85), P(-L * .05, b * 1.15, q * b * 1.02), P(-L * .34, b * 1.45, q * b * .85), P(-L * .50, b * 1.75, q * b * .62)], [b * .30, b * .44, b * .34, b * .12], veer)
        W.buis([P(L * .10, b * .40, q * b * 1.02), P(-L * .20, b * .72, q * b * 1.08), P(-L * .42, b * 1.05, q * b * .9)], [b * .22, b * .28, b * .12], schaduw)
    # hals
    H = L * .62 * hals
    if kop_omlaag:
        hp = [P(L * .36, b * .7), P(L * .52, b * 1.2), P(L * .56, H * .55), P(L * .62, H * .78), P(L * .76, H * .80), P(L * .84, H * .66)]
    else:
        hp = [P(L * .36, b * .7), P(L * .50, b * 1.0), P(L * .50, H * .45), P(L * .40, H * .68), P(L * .44, H * .90), P(L * .56, H * .97)]
    W.buis(hp, [b * .44, b * .38, b * .28, b * .24, b * .24, b * .28], veer)
    k = hp[-1]
    kr = b * .40
    W.bol(k[0], k[1], k[2], kr, veer, ry=kr * .92)
    W.buis([k + f * kr * .7 + (0, -kr * .1, 0), k + f * kr * 1.9 + (0, -kr * .45, 0)], [kr * .50, kr * .24], Mix(("orange_concrete", 3), ("orange_terracotta", 1), seed=3))
    W.buis([k + f * kr * .75 + (0, kr * .30, 0), k + f * kr * 1.1 + (0, kr * .1, 0)], [kr * .32, kr * .26], "black_concrete")
    if oog:
        for q in (-1, 1):
            e = k + f * kr * .45 + s * q * kr * .85 + (0, kr * .28, 0)
            W.bol(e[0], e[1], e[2], max(.75, kr * .26), "black_concrete")
    if kroon:
        kt = k[1] + kr * .8
        W.omw(k[0], k[2], kt, [kr * .62], "gold_block", hol=1.1)
        kantelen(W, k[0], k[2], kr * .66, int(math.floor(kt)) + 1, "gold_block", n=5, vol_h=0, h=max(1, int(kr * .35)))
    return P, b
