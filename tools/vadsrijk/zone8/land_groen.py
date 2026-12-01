"""Zone 8, the green: crops, hedges, trees (woods, lanes, giant trees, hunting wood, blossom round the lake) and plants."""
import math

import numpy as np
from scipy import ndimage

import plan8 as P8
import rvorm as F
import burcht_hert as H
from adapter import Mix, hash3, vnoise
from rvorm import BLAD

ORANJE = "guhs:esdoorn_bladeren_oranje[distance=1,persistent=true,waterlogged=false]"
HERFST = Mix((ORANJE, 6), (BLAD("birch"), 2), seed=4, vlek=3)
HALF = Mix((ORANJE, 3), (BLAD("birch"), 4), seed=5, vlek=3)


def berk(W, x, y, z, h, r, f, seed):
    """Birch; f 0 = autumn, 1 = green."""
    W.vul(x, y, z, x, y + h - 1, z, "birch_log[axis=y]")
    W.bol(x + .5, y + h - .6, z + .5, r * .85, HERFST if f < .34 else HALF if f < .62 else BLAD("birch"), ry=r * 1.35, keep=True, ruis=.25, seed=seed)


def spar(W, x, y, z, h, r):
    """Spruce with a bare foot of four blocks (you walk and look under it)."""
    r = min(r, 3.4)
    W.vul(x, y, z, x, y + h + 1, z, "spruce_log[axis=y]")
    n = h + 2
    for k in range(n):
        W.omw(x + .5, z + .5, y + 4 + k, [max(.6, r * (1 - k / n) * (1.0 if k % 2 == 0 else .66))], BLAD("spruce"), keep=True)


def _heg(W, P, x, z):
    i, k = x - P8.X1, z - P8.Z1
    if P.G.mat[i, k] == 0 and not P.wegc[max(0, i - 2):i + 3, max(0, k - 2):k + 3].any():
        y = int(P.top[i, k])
        if W.leeg(x, y, z):
            W.zet(x, y, z, BLAD("oak") if (x * 3 + z) % 7 else BLAD("flowering_azalea"))


def akkers(W, P):
    G = P.G
    ok = (G.mat == P8.AKKER) | (G.mat == P8.AKKER2)
    for (i, k) in zip(*np.nonzero(ok)):
        x, z, y = i + P8.X1, k + P8.Z1, int(P.top[i, k])
        if not W.leeg(x, y, z):
            continue
        if G.mat[i, k] == P8.AKKER:
            W.zet(x, y, z, "wheat[age=%d]" % (7 if (i // 3) % 4 else 6))
        elif i % 2 == 0:
            W.zet(x, y, z, ("carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]")[(i // 8) % 3])
    for (ax, y, az, w, d, s) in P.akkers:
        for k in range(-2, w + 3):
            for zz in (az - 2, az + d + 2):
                if abs(k - w // 2) > 2:
                    _heg(W, P, ax + k, zz)
        for k in range(-1, d + 2):
            for xx in (ax - 2, ax + w + 2):
                _heg(W, P, xx, az + k)
        cx, cz = ax + w // 2, az + d // 2                     # a little path to the scarecrow in the middle
        for zz in range(az - 2, cz + 1):
            for xx in (cx - 1, cx):
                yy = int(P.top[xx - P8.X1, zz - P8.Z1])
                if P.wegc[xx - P8.X1, zz - P8.Z1]:
                    continue
                W.zet(xx, yy, zz, None)
                W.zet(xx, yy - 1, zz, "coarse_dirt")
        yy = int(P.top[cx + 2 - P8.X1, cz - P8.Z1])
        W.zet(cx + 2, yy - 1, cz, "coarse_dirt")
        W.zet(cx + 2, yy, cz, "spruce_fence")
        W.zet(cx + 2, yy + 1, cz, "hay_block[axis=y]")
        W.zet(cx + 1, yy + 1, cz, "spruce_fence")
        W.zet(cx + 3, yy + 1, cz, "spruce_fence")
        W.zet(cx + 2, yy + 2, cz, "pumpkin")
        for q, (dx, hh) in enumerate(((4, 1), (5, 2), (7, 1), (-5, 1))):
            xx, zz = cx + dx, az - 4
            yt = int(P.top[xx - P8.X1, zz - P8.Z1])
            if G.mat[xx - P8.X1, zz - P8.Z1] == 0 and W.leeg(xx, yt, zz):
                W.vul(xx, yt, zz, xx, yt + hh - 1, zz, "hay_block[axis=%s]" % "xyz"[q % 3])


class Groen:
    def __init__(self, W, P, bezet):
        self.W, self.P, self.bezet = W, P, bezet
        G = P.G
        self.ig = [W.id("grass_block[snowy=false]"), W.id("podzol[snowy=false]"), W.id("moss_block"), W.id("coarse_dirt")]
        n = P.top.shape
        self.ii, self.kk = np.meshgrid(np.arange(n[0]), np.arange(n[1]), indexing="ij")
        self.j = P.top - W.o[1]
        self.gras = np.isin(W.v[self.ii, self.j - 1, self.kk], self.ig) & (W.v[self.ii, self.j, self.kk] == 0)
        self.ver = ndimage.distance_transform_edt(~bezet)
        rand = np.minimum(np.minimum(self.ii, n[0] - 1 - self.ii), np.minimum(self.kk, n[1] - 1 - self.kk))
        self.ok = self.gras & ~G.vrij & (G.mat == 0) & (P.wegd > 3.2) & (rand > 4) & (P.hold < .1)
        self.helling = np.maximum(*[np.abs(q) for q in np.gradient(G.h)])

    def plant(self, n, seed, masker, soorten, gr, hg, ruim=4.0, weg=3.2, gebied=None):
        P, W = self.P, self.W
        rng = np.random.RandomState(seed)
        ns, ws = [s[0] for s in soorten], np.cumsum([s[1] for s in soorten])
        x1, z1, x2, z2 = gebied or (P8.X1, P8.Z1, P8.X2, P8.Z2)
        xs, zs = rng.uniform(x1, x2, n), rng.uniform(z1, z2, n)
        i, k = np.floor(xs - P8.X1).astype(int), np.floor(zs - P8.Z1).astype(int)
        m = (i > 4) & (k > 4) & (i < P.top.shape[0] - 5) & (k < P.top.shape[1] - 5)
        i, k, xs, zs = i[m], k[m], xs[m], zs[m]
        m = self.ok[i, k] & (self.ver[i, k] > ruim) & (P.wegd[i, k] > weg) & masker(xs, zs) & (self.helling[i, k] < 1.1)
        t = 0
        for a, b in zip(i[m], k[m]):
            x, z, y = int(a) + P8.X1, int(b) + P8.Z1, int(P.top[a, b])
            if not W.leeg(x, y, z):
                continue
            s = ns[int(np.searchsorted(ws, rng.rand() * ws[-1]))]
            if s == "spruce":
                spar(W, x, y, z, int(rng.uniform(*hg)) + 2, rng.uniform(*gr))
            else:
                F.boom(W, x, y, z, s, int(rng.uniform(*hg)), rng.uniform(*gr), seed)
            t += 1
        return t


def alles(W, P, bezet, log=print):
    akkers(W, P)
    B = Groen(W, P, bezet)
    G = P.G

    def bos(x, z):
        n = vnoise(x, z, 130, 55)
        h4 = hash3(x, 0 * x, z, 4)
        uit = (np.hypot((x - 5180) / 1.25, z + 405) < 190) | (np.hypot(x - 4850, z + 60) < 128) | (np.hypot(x - 5650, z + 270) < 128)
        return ~uit & (((n > .24) & (h4 < .75)) | (h4 < .035)) & (x > 4600 + 40 * vnoise(x, z, 40, 6))
    hd = lambda x, z: np.hypot((x - 4740) / 1.1, z + 600)
    tel = {}
    rng = np.random.RandomState(31)                       # giant trees: the wood begins west of the castle, and round it
    gt = []
    for _ in range(3200):
        x, z = rng.uniform(4556, 4960), rng.uniform(-818, -440)
        r = math.hypot((x - 4740) / 1.1, z + 600)
        if x < 4650:
            if rng.rand() > (x - 4552) / 70 or abs(z + 630) > 170:
                continue
        elif not (112 < r < 178) or rng.rand() > .5:
            continue
        if len(gt) > 74 or r < 106 or any(math.hypot(x - a, z - c) < 20 for a, c in gt):
            continue
        i, k = int(x - P8.X1), int(z - P8.Z1)
        if not B.ok[i, k] or B.ver[i, k] < 12 or P.wegd[i, k] < 11 or B.helling[i, k] > .9:
            continue
        gt.append((x, z))
        f = min(1, max(0, (x - 4552) / 90))
        F.reuzenboom(W, x, z, int(P.top[i, k]), int(rng.uniform(24 + 8 * f, 30 + 12 * f)), rng.uniform(2.8, 4.2), kruin=rng.uniform(10, 13), seed=rng.randint(999), takken=4, wortels=6,
                     stamm=H.STAM, blad=H.GL)
    tel["reuzen"] = len(gt)
    tel["ring"] = B.plant(4600, 8, lambda x, z: (104 < hd(x, z)) & (hd(x, z) < 176 + 18 * vnoise(x, z, 40, 9)) & (hash3(x, 0 * x, z, 41) < np.clip((x - 4575) / 60, .0, 1)),
                          (("oak", 4), ("dark_oak", 4), ("spruce", 3)), (3, 4.8), (7, 13), gebied=(4550, -820, 4960, -420))
    tel["bos"] = B.plant(8600, 3, bos, (("oak", 5), ("birch", 2), ("spruce", .8), ("dark_oak", .6)), (2.4, 3.8), (5, 8))
    tel["jacht"] = B.plant(1100, 10, lambda x, z: np.hypot((x - 5325) / 1.35, z + 128) < 58 + 14 * hash3(x // 11, 0 * x, z // 11, 3), (("oak", 4), ("spruce", 2), ("dark_oak", 1)), (2.6, 4.0),
                           (6, 9), gebied=(5220, -210, 5440, -50))
    tel["bloesem"] = B.plant(700, 12, lambda x, z: (1.12 < P8.meer(x, z)) & (P8.meer(x, z) < 1.5) & (hash3(x // 7, 1 + 0 * x, z // 7, 4) < .3), (("cherry", 2), ("birch", 2)), (2.4, 3.6), (5, 8),
                             gebied=(5330, -832, 5820, -500))
    n = 0
    for x, z in zip(rng.uniform(4550, 4660, 900), rng.uniform(-826, -70, 900)):     # autumn birches in the west rim (as in the strip)
        i, k = int(x - P8.X1), int(z - P8.Z1)
        if not B.ok[i, k] or B.ver[i, k] < 4 or P.wegd[i, k] < 3.5 or rng.rand() > .42:
            continue
        y = int(P.top[i, k])
        if W.leeg(int(x), y, math.floor(z)):
            berk(W, int(x), y, math.floor(z), int(rng.uniform(6, 10)), rng.uniform(2.0, 3.0), float(np.clip((x - 4370) / 230, 0, 1)) + rng.uniform(-.2, .2), rng.randint(99))
            n += 1
    tel["berken"] = n
    n = 0
    for naam, soort in P8.LANEN:
        p, ph, br = P.wegen[naam]
        for s in range(18, len(p) - 18, 13):
            d = p[s + 1] - p[s - 1]
            d /= np.linalg.norm(d)
            for q in (-1, 1):
                a = p[s] + np.array([-d[1], d[0]]) * q * (br / 2 + 4.6)
                i, k = int(a[0] - P8.X1), int(a[1] - P8.Z1)
                if not (3 < i < P.top.shape[0] - 4 and 3 < k < P.top.shape[1] - 4) or not B.gras[i, k] or B.ver[i, k] < 4 or G.water[i, k] > 0:
                    continue
                if P.wegc[i - 2:i + 3, k - 2:k + 3].any() or G.mat[i, k] != 0:
                    continue
                y = int(P.top[i, k])
                if W.leeg(i + P8.X1, y, k + P8.Z1) and W.leeg(i + P8.X1, y + 5, k + P8.Z1):
                    F.boom(W, i + P8.X1, y, k + P8.Z1, soort, 6 + (s + q) % 2, 2.7, 1)
                    n += 1
    tel["lanen"] = n
    log("bomen", tel)
    planten(W, P, B)


def planten(W, P, B):
    G = P.G
    n = P.top.shape
    rng = np.random.RandomState(1)
    r, r2, r3 = rng.rand(*n), rng.rand(*n), rng.rand(*n)
    X, Z = G.X, G.Z
    veld = vnoise(X, Z, 22, 31) * .5 + .5
    ii, kk, j = B.ii, B.kk, B.j
    gras = np.isin(W.v[ii, j - 1, kk], B.ig[:3]) & (W.v[ii, j, kk] == 0) & (G.mat == 0) & (P.wegd > .8)
    ids = lambda *s: np.array([W.id(q) for q in s], np.uint16)
    bl = ids("poppy", "dandelion", "oxeye_daisy", "cornflower", "azure_bluet", "allium", "white_tulip", "pink_tulip", "orange_tulip")
    soort = np.floor((vnoise(X, Z, 34, 77) * .5 + .5) * 8.99).astype(int)
    woud = (np.hypot((X - 4740) / 1.1, Z + 600) < 190) | (np.hypot((X - 5325) / 1.35, Z + 128) < 70)
    kans = np.where(woud, .16, .10) * (.35 + 1.3 * veld) * np.where(B.ver < 2, 0, 1)
    m = gras & (r < kans) & ~B.bezet
    uit = np.where(r2 < .35 * veld, bl[np.clip(soort + (r3 * 2).astype(int), 0, 8)], np.where(r3 < .9, W.id("short_grass"), W.id("fern")))
    bosplant = np.select([r2 < .5, r2 < .8, r2 < .88, r2 < .94], [W.id("fern"), W.id("short_grass"), W.id("brown_mushroom"), W.id("lily_of_the_valley")], W.id("red_mushroom"))
    uit = np.where(woud, bosplant, uit)
    uit = np.where(P.strook == 3, np.where(r2 < .5, W.id("allium"), np.where(r2 < .6, W.id("pink_tulip"), W.id("short_grass"))), uit)
    W.v[ii[m], j[m], kk[m]] = uit[m].astype(np.uint16)
    wat = (G.water > 0) & (P.zeeaf > 40) & (r < .012) & (((P.meer < 1.02) & (P.meer > .86)) | ((P.beek < 8) & (Z < -150)))
    jj = P8.A.ZEE + 1 - W.o[1]
    q = wat & (W.v[ii, jj, kk] == 0) & (W.v[ii, jj - 1, kk] == W.id(P8.A.WATER))
    W.v[ii[q], jj, kk[q]] = W.id("lily_pad")
