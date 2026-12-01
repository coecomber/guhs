"""Zone 8, the swan castle (Orde van de Zwaan): the castle IS a giant swan. Render blueprint: renders-ridders/_bron/zwaan.py b().

bouw(W, x, y, z)  W = kit/adapter.Venster (terrain + lake already in it), (x, y, z) = centre of the castle (default 5560, 62, -670;
                  y = the lake's top water block). Draws at the fixed render coordinates in a shifted view of the window.
Frame: v = forward (to the beak), q = sideways (q < 0 = the bridge side, south). Walking level of the inner city: y 68.
Also here (used by burcht_hert too): Route (walkways with railings in half steps), wentel (spiral stairs) and the furnishing helpers.
"""
import math

import numpy as np

import rbouw as B
import rkit as K  # noqa: F401
import rvorm as F
from rkit import Mix
from rvorm import WIT, WIT_VOET, lantaarn, luik, plaat, stam, trap

PI = math.pi
WATER = "minecraft:water[level=0]"
ZACHT = ("leaves", "bladeren", "short_grass", "tall_grass", "fern", "tulip", "poppy", "dandelion", "daisy", "azure_bluet", "allium", "cornflower", "orchid",
         "lily_of", "vine", "pink_petals", "carpet")


def zacht(s):
    """Air, water or a plant: may be overwritten by a support or a railing."""
    return s == "minecraft:air" or "water[" in s or any(k in s for k in ZACHT)


# ===================================================================================================== walkways
class Route:
    """Walkways in half steps. Floors are remembered; leuningen() puts the railings last, so joints stay open."""

    def __init__(self, W, hek="spruce_fence", draag="spruce_planks"):
        self.W, self.hek, self.draag = W, hek, draag
        self.vl, self.rail, self.af = {}, [], 0

    def vloer(self, x, z, h):
        self.vl.setdefault((int(x), int(z)), []).append(float(h))

    def leg(self, x, z, h, mat, pl, boven=3, dik=1):
        """One floor cell with loophoogte h (multiple of .5): block(s) below, slab on a half, free space above."""
        W = self.W
        vol = math.floor(h + 1e-6)
        half = h - vol > .25
        for k in range(boven + (1 if half else 0)):
            W.zet(x, vol + k, z, None)
        for k in range(dik):
            W.zet(x, vol - 1 - k, z, mat)
        if half:
            W.zet(x, vol, z, pl)
        self.vloer(x, z, h)

    def pad(self, pts, hw, mat, pl, rail=True, boven=3, dik=1, hek=None, draag=None, uit=.5):
        """Walkway along points (x, y, z); hw = half width. Also curved and sloping; y in half steps."""
        from scipy.spatial import cKDTree
        P = [np.array(p, float) for p in pts]
        S = []
        for a, b in zip(P[:-1], P[1:]):
            n = max(2, int(np.linalg.norm(b - a) / .2))
            S += [a + (b - a) * (i / n) for i in range(n)]
        S.append(P[-1])
        S = np.array(S)
        tree = cKDTree(S[:, [0, 2]])
        m = hw + 2
        xs = np.arange(math.floor(S[:, 0].min() - m), math.ceil(S[:, 0].max() + m) + 1)
        zs = np.arange(math.floor(S[:, 2].min() - m), math.ceil(S[:, 2].max() + m) + 1)
        X, Z = np.meshgrid(xs, zs, indexing="ij")
        d, i = tree.query(np.stack([X.ravel() + .5, Z.ravel() + .5], 1))
        ka, kb = P[0] - P[1], P[-1] - P[-2]
        ka, kb = ka[[0, 2]] / (np.hypot(ka[0], ka[2]) + 1e-9), kb[[0, 2]] / (np.hypot(kb[0], kb[2]) + 1e-9)
        cel = []
        for (x, z, dd, ii) in zip(X.ravel(), Z.ravel(), d, i):
            if dd > hw + 1.15:
                continue
            e = np.array([x + .5, z + .5])
            if ii <= 1 and (e - S[0][[0, 2]]) @ ka > uit:
                continue
            if ii >= len(S) - 2 and (e - S[-1][[0, 2]]) @ kb > uit:
                continue
            h = math.floor(S[ii][1] * 2 + 1e-6) / 2
            if dd <= hw:
                cel.append((x, z, h))
            elif rail:
                self.rail.append((int(x), int(z), h, hek or self.hek, draag or self.draag))
        for (x, z, h) in sorted(cel, key=lambda c: c[2]):
            self.leg(x, z, h, mat, pl, boven, dik)
        return cel

    def schijf(self, x, z, y, r, mat, rail=True, r0=0.0, boven=0, hek=None, draag=None, masker=None):
        """Round floor (loophoogte y), optionally with a railing."""
        for i in range(math.floor(x - r - 2), math.ceil(x + r + 2)):
            for k in range(math.floor(z - r - 2), math.ceil(z + r + 2)):
                d = math.hypot(i + .5 - x, k + .5 - z)
                if masker and not masker(i + .5, k + .5):
                    continue
                if r0 <= d <= r:
                    for q in range(boven):
                        self.W.zet(i, y + q, k, None)
                    self.W.zet(i, y - 1, k, mat)
                    self.vloer(i, k, y)
                elif rail and r < d <= r + 1.1:
                    self.rail.append((i, k, float(y), hek or self.hek, draag or self.draag))

    def leuningen(self, lamp=0):
        W = self.W
        gezet = set()
        for (x, z, h, hek, draag) in self.rail:
            if (x, z, h) in gezet:
                continue
            gezet.add((x, z, h))
            if any(abs(q - h) < 1.6 or 0 < h - q < 3 or 0 < q - h < 2.6 for q in self.vl.get((x, z), ())):
                continue
            vol = math.floor(h + 1e-6)
            if not zacht(W.get(x, vol, z)):
                continue
            if draag and zacht(W.get(x, vol - 1, z)):
                W.zet(x, vol - 1, z, draag)
            W.zet(x, vol, z, hek)
            if h - vol > .25 and zacht(W.get(x, vol + 1, z)):
                W.zet(x, vol + 1, z, hek)
            self.af += 1
            if lamp and (x * 7 + z * 13) % lamp == 0:
                t = vol + (2 if h - vol > .25 else 1)
                if W.get(x, t, z) == "minecraft:air" and not any(t - 3 < q <= t + .5 for q in self.vl.get((x, z), ())):
                    W.zet(x, t, z, lantaarn())

    def hoeken(self):
        """Diagonal steps in a railing get a corner post on the side without a floor, so nobody slips through."""
        W, n = self.W, 0
        for (x, z, h, hek, draag) in list(dict.fromkeys(self.rail)):
            vol = math.floor(h + 1e-6)
            if "_fence" not in W.get(x, vol, z) and "_wall" not in W.get(x, vol, z):
                continue
            for dx, dz in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
                g = W.get(x + dx, vol, z + dz)
                if "_fence" not in g and "_wall" not in g:
                    continue
                ab = [(x + dx, z), (x, z + dz)]
                if any(not zacht(W.get(a, vol, b)) for a, b in ab):
                    continue
                for a, b in ab:
                    if any(abs(q - h) < 1.6 or 0 < h - q < 2.5 for q in self.vl.get((a, b), ())):
                        continue
                    if draag and zacht(W.get(a, vol - 1, b)):
                        W.zet(a, vol - 1, b, draag)
                    W.zet(a, vol, b, hek)
                    n += 1
                    break
        return n

    def dicht(self, vul=None, ymin=-999, ymax=999, binnen=None):
        """Last look: every walkway cell next to a drop of more than 3 gets a rail there (or, with vul, the gap is filled flush)."""
        W, n = self.W, 0
        for (x, z), hs in list(self.vl.items()):
            for h in hs:
                if not ymin <= h <= ymax or (binnen and not binnen(x, z)):
                    continue
                vol = math.floor(h + 1e-6)
                up = vol + (1 if h - vol > .25 else 0)
                if zacht(W.get(x, vol - 1, z)) or not zacht(W.get(x, up, z)):
                    continue
                for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    a, b = x + dx, z + dz
                    if any(abs(q - h) < 1.6 for q in self.vl.get((a, b), ())):
                        continue
                    if not all(W.get(a, up + k, b) == "minecraft:air" for k in (0, 1)):
                        continue
                    if any(W.get(a, up - k, b) != "minecraft:air" for k in range(1, 5)):
                        continue
                    if vul:
                        W.zet(a, vol - 1, b, vul)
                    else:
                        if any(0 < h - q < 2.5 for q in self.vl.get((a, b), ())):
                            continue
                        W.zet(a, vol - 1, b, self.draag)
                        W.zet(a, vol, b, self.hek)
                        if up > vol:
                            W.zet(a, vol + 1, b, self.hek)
                    n += 1
        return n


def wentel(R, c, y0, y1, r0, r, hoek_in, hoek_uit, mat, pl, spil=None, richting=1, spoed=8.0, rail=True, vloeren=(), hek=None, draag=None, dik=1, boven=3, vlak=.34,
           spil_op=2):
    """Spiral stairs in half steps around c = (x, z) or c(y) -> (x, z): from angle hoek_in (rad) at y0 to hoek_uit at y1. Ring r0..r."""
    W = R.W
    cf = c if callable(c) else (lambda y: c)
    fr = ((hoek_uit - hoek_in) * richting / (2 * PI)) % 1.0
    n = max(0, round((y1 - y0) / spoed - fr))
    A = 2 * PI * (fr + n)
    if A < 1.4:
        A += 2 * PI
    c0, c1 = cf(y0), cf(y1)
    raw = {}                                                         # (x, z) -> every height the turning ray passes it at
    da = .06 / (r + 1)
    for a in np.arange(-vlak, A + vlak + da, da):
        h = y0 + (y1 - y0) * min(1, max(0, (a - vlak) / (A - 2 * vlak)))
        q = cf(h)
        ca, sa = math.cos(hoek_in + a * richting), math.sin(hoek_in + a * richting)
        for d in np.arange(max(.2, r0 - .4), r + 1.3, .3):
            raw.setdefault((math.floor(q[0] + ca * d), math.floor(q[1] + sa * d)), []).append(h)
    cells, rails = {}, []
    for (x, z), hs in raw.items():
        hs.sort()
        groep = [[hs[0]]]
        for h in hs[1:]:
            if h - groep[-1][-1] > 1.2:
                groep.append([])
            groep[-1].append(h)
        for g in groep:
            h = (g[0] + g[-1]) / 2
            q = cf(h)
            d = math.hypot(x + .5 - q[0], z + .5 - q[1])
            hh = math.floor(h * 2 + 1e-6) / 2
            if r0 < d <= r:
                cells.setdefault((x, z), set()).add(hh)
            elif r < d <= r + 1.15:
                rails.append((x, z, hh))
    lijst = sorted(((h, x, z) for (x, z), s in cells.items() for h in s))
    for (h, x, z) in lijst:
        R.leg(x, z, h, mat, pl, boven, dik)
    if spil:
        for y in range(int(y0) - 1, int(y1) + spil_op):
            q = cf(min(y1, max(y0, y)))
            W.omw(q[0], q[1], y, [r0], spil)
    if rail:
        for (x, z, h) in rails:
            R.rail.append((x, z, h, hek or R.hek, draag or R.draag))
    for L in vloeren:
        for (x, z, h) in rails:
            if L - 3.4 <= h <= L - 1.0 and not zacht(W.get(x, L - 1, z)) and zacht(W.get(x, L, z)):
                W.zet(x, L, z, hek or R.hek)
    return (c0, c1)


# ===================================================================================================== furnishing
def stoel(f, s="guhs:guh_stoel"):
    return "%s[facing=%s]" % (s, f)


TAFEL = "guhs:guh_tafel[facing=north]"
VAT = "barrel[facing=up,open=false]"
KAST = "guhs:knuffelboekenkast"
RICHT = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
TEGEN = {"north": "south", "south": "north", "east": "west", "west": "east"}


def bed(W, x, y, z, f, kl="blue"):
    """Bed: (x, z) = foot end, head lies in direction f."""
    dx, dz = RICHT[f]
    W.zet(x, y, z, "%s_bed[facing=%s,occupied=false,part=foot]" % (kl, f))
    W.zet(x + dx, y, z + dz, "%s_bed[facing=%s,occupied=false,part=head]" % (kl, f))


def hanglamp(W, x, y, z, n=1):
    """Lantern on a chain below block (x, y, z)."""
    for k in range(1, n):
        W.zet(x, y - k, z, "iron_chain[axis=y,waterlogged=false]")
    W.zet(x, y - n, z, lantaarn(True))


SPUL = {
    "woon": ["crafting_table", VAT, "bookshelf", "smoker[facing=%s,lit=false]", "guhs:guh_kast[facing=%s,open=false]", "flower_pot", "bookshelf"],
    "bakker": ["smoker[facing=%s,lit=true]", "furnace[facing=%s,lit=true]", VAT, "cake[bites=0]", "hay_block[axis=y]", VAT, "composter[level=3]", "water_cauldron[level=3]"],
    "smid": ["blast_furnace[facing=%s,lit=true]", "anvil[facing=north]", "smithing_table", "grindstone[face=floor,facing=%s]", "water_cauldron[level=3]", "chiseled_copper", VAT],
    "wever": ["loom[facing=%s]", "blue_wool", "white_wool", "loom[facing=%s]", "light_blue_wool", VAT, "guhs:naaitafel"],
    "winkel": [VAT, "chest[facing=%s,type=single,waterlogged=false]", "bookshelf", VAT, "pumpkin", "hay_block[axis=y]", VAT],
    "boog": ["fletching_table", "target[power=0]", VAT, "stonecutter[facing=%s]", "fletching_table", "target[power=0]", "chest[facing=%s,type=single,waterlogged=false]"],
    "dichter": ["bookshelf", "lectern[facing=%s,has_book=false,powered=false]", "bookshelf", "cartography_table", "bookshelf", "flower_pot", VAT],
    "herberg": [VAT, VAT, "brewing_stand[has_bottle_0=false,has_bottle_1=false,has_bottle_2=false]", VAT, "smoker[facing=%s,lit=true]", "cake[bites=1]", VAT, VAT],
    "soep": ["smoker[facing=%s,lit=true]", "water_cauldron[level=3]", VAT, "composter[level=5]", "pumpkin", "smoker[facing=%s,lit=true]", "melon"],
}


def inrichten(W, x, z, y, w, d, deur, soort="woon", kl="blue", verd=1, rijs=4, seed=0):
    """Furnish a F.huis: things along the walls (never at the door), a table, a lamp, stairs in half steps to the upper floor."""
    rng = np.random.RandomState(seed + 17)
    xa, za, xb, zb = x + 1, z + 1, x + w - 2, z + d - 2
    mx, mz = (x + x + w - 1) // 2, (z + z + d - 1) // 2
    ddx, ddz = RICHT[deur]
    vrij = set()
    for k in range(1, 4):                                           # the aisle from the door inwards
        if ddz:
            vrij.add((mx, (zb if deur == "south" else za) - ddz * (k - 1)))
        else:
            vrij.add(((xb if deur == "east" else xa) - ddx * (k - 1), mz))
    langs_x = bool(ddz)
    trapc = []
    if verd > 1:
        n = rijs
        lim = (xb - xa if langs_x else zb - za) + 1
        if lim >= n + 1:
            for i in range(n):
                cx, cz = (xa + i, za if deur == "south" else zb) if langs_x else (xa if deur == "east" else xb, za + i)
                for k in range(i):
                    W.zet(cx, y + k, cz, "spruce_planks" if kl != "blue" else "birch_planks")
                W.zet(cx, y + i, cz, trap("spruce" if kl != "blue" else "birch", "east" if langs_x else "south"))
                for k in range(i + 1, i + 4):
                    if k <= rijs + 1:
                        W.zet(cx, y + k, cz, None)
                trapc.append((cx, cz))
                sx, sz = (0, (1 if deur == "south" else -1)) if langs_x else ((1 if deur == "east" else -1), 0)
                if i >= rijs - 3 and i < n:
                    W.zet(cx + sx, y + rijs, cz + sz, "spruce_fence" if kl != "blue" else "birch_fence")
            cx, cz = (xa + n, trapc[0][1]) if langs_x else (trapc[0][0], za + n)
            vrij.add((cx, cz))
            vrij.add((trapc[0][0] + (0 if langs_x else sx), trapc[0][1] + (sz if langs_x else 0)))
    wand = [(a, za, "south") for a in range(xa, xb + 1)] + [(xb, b, "west") for b in range(za + 1, zb + 1)] + \
           [(a, zb, "north") for a in range(xb - 1, xa - 1, -1)] + [(xa, b, "east") for b in range(zb - 1, za, -1)]
    wand = [c for c in wand if (c[0], c[1]) not in vrij and (c[0], c[1]) not in trapc]
    spul = list(SPUL[soort])
    stap = max(1, len(wand) // (len(spul) + 1))
    for i, s in enumerate(spul):
        if i * stap >= len(wand):
            break
        a, b, f = wand[i * stap]
        W.zet(a, y, b, s % f if "%s" in s else s)
    # table with chairs in the middle
    tx, tz = (mx + (1 if (mx + 1, mz) not in vrij else -1), mz) if langs_x else (mx, mz + (1 if (mx, mz + 1) not in vrij else -1))
    if (tx, tz) not in vrij and (tx, tz) not in trapc and W.get(tx, y, tz) == "minecraft:air":
        W.zet(tx, y, tz, TAFEL)
        for f, (dx, dz) in (("east", (-1, 0)), ("west", (1, 0))) if langs_x else (("south", (0, -1)), ("north", (0, 1))):
            if (tx + dx, tz + dz) not in vrij and (tx + dx, tz + dz) not in trapc and W.get(tx + dx, y, tz + dz) == "minecraft:air":
                W.zet(tx + dx, y, tz + dz, stoel(f))
    kleed = "light_blue_carpet" if kl == "blue" else "green_carpet"
    if w * d >= 80:                                                  # inn: more tables, a bar
        for (a, b) in ((mx - 3, mz + 1), (mx + 3, mz + 1), (mx - 3, mz - 1), (mx + 3, mz - 1), (mx, mz - 2), (mx, mz + 2), (mx - 1, mz - 2), (mx + 1, mz + 2)):
            om = [(a + 1, b), (a - 1, b), (a, b)]
            if all(xa < p < xb and za < q < zb and (p, q) not in vrij and (p, q) not in trapc and W.get(p, y, q) == "minecraft:air" for p, q in om):
                W.zet(a, y, b, TAFEL)
                W.zet(a - 1, y, b, stoel("east"))
                W.zet(a + 1, y, b, stoel("west"))
        for (a, b) in ((mx - 3, mz), (mx + 3, mz)):
            if verd > 1 and W.get(a, y + rijs - 1, b) != "minecraft:air" and W.get(a, y + rijs - 2, b) == "minecraft:air":
                W.zet(a, y + rijs - 2, b, lantaarn(True))
    for a in range(mx - 1, mx + 2):
        for b in range(mz - 1, mz + 2):
            if xa <= a <= xb and za <= b <= zb and W.get(a, y, b) == "minecraft:air" and (a, b) not in trapc:
                W.zet(a, y, b, kleed)
    pl = y + rijs - 1
    if verd > 1 and W.get(mx, pl, mz) != "minecraft:air":
        W.zet(mx, pl - 1, mz, lantaarn(True))
        # upstairs: beds and a chest
        bk = zb if deur == "south" else za
        if langs_x:
            f = "north" if deur == "north" else "south"
            for a in (xa, xa + 3, xb):
                bz = (zb - 1) if f == "south" else (za + 1)
                if W.get(a, y + rijs, bz) == "minecraft:air" and W.get(a, y + rijs - 1, bz) != "minecraft:air":
                    bed(W, a, y + rijs, bz, f, kl)
            W.zet(xb - 1, y + rijs, zb if f == "south" else za, "guhs:guh_kast[facing=%s,open=false]" % TEGEN[f])
        else:
            f = deur
            for b in (za, za + 3, zb):
                bx = (xb - 1) if f == "east" else (xa + 1)
                if W.get(bx, y + rijs, b) == "minecraft:air" and W.get(bx, y + rijs - 1, b) != "minecraft:air":
                    bed(W, bx, y + rijs, b, f, kl)
        W.zet(mx, y + rijs, mz, None)
    else:                                                          # one floor: a bed in a corner
        for (a, b, f) in ((xb, za + 1, "north"), (xb, zb - 1, "south"), (xa, za + 1, "north"), (xa, zb - 1, "south")):
            if all((a, b + o) not in vrij and W.get(a, y, b + o) in ("minecraft:air", "minecraft:" + kleed) for o in (0, RICHT[f][1])):
                bed(W, a, y, b, f, kl)
                break
        if soort == "herberg":
            pass
    for (a, b) in ((xa, za), (xb, zb)):
        if W.get(a, y, b) == "minecraft:air" and (a, b) not in vrij and (a, b) not in trapc and rng.rand() < .7:
            W.zet(a, y, b, VAT)
    if verd <= 1:
        W.zet(mx, y + 3, mz, "spruce_planks" if kl != "blue" else "birch_planks")
        for a in range(xa, xb + 1) if langs_x else ():
            W.zet(a, y + 3, mz, stam("stripped_birch_log" if kl == "blue" else "stripped_spruce_log", "x"))
        for b in range(za, zb + 1) if not langs_x else ():
            W.zet(mx, y + 3, b, stam("stripped_birch_log" if kl == "blue" else "stripped_spruce_log", "z"))
        W.zet(mx, y + 2, mz, lantaarn(True))


def vrije_lampen(W, log=None):
    """Same rule as tools/vadsrijk/vrijpad.py: no lantern or chain in the walking space (the pass then has nothing left to do)."""
    ids = [i for i, s in enumerate(W.pal) if s.startswith(("minecraft:lantern", "minecraft:iron_chain"))]
    ox, oy, oz = W.o
    n = 0

    def lucht(x, y, z):
        g = W.get(x, y, z)
        return zacht(g) or "carpet" in g

    def staan(x, y, z):
        return lucht(x, y, z) and lucht(x, y + 1, z) and not zacht(W.get(x, y - 1, z)) and "_fence" not in W.get(x, y - 1, z)
    for (i, j, k) in np.argwhere(np.isin(W.v, ids)):
        x, y, z = int(i) + ox, int(j) + oy, int(k) + oz
        s = W.get(x, y, z)
        buur = lambda yy: sum(staan(x + a, yy, z + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        onder = W.get(x, y - 1, z)
        weg = False
        if lucht(x, y - 1, z):
            weg = not zacht(W.get(x, y - 2, z)) and "_fence" not in W.get(x, y - 2, z) and buur(y - 1) >= 1
        elif "lantern" in onder or "chain" in onder or "_fence" in onder or "_wall" in onder:
            continue
        elif "_stairs" in onder:
            weg = buur(y) + buur(y - 1) + buur(y + 1) >= 1
        elif "_slab" in onder:
            weg = buur(y) >= 2
        else:
            weg = buur(y) >= 4
        if weg:
            W.zet(x, y, z, None)
            n += 1
            if "iron_chain" in W.get(x, y + 1, z):
                W.zet(x, y + 1, z, lantaarn(True))
    return n


def deur_open(W, x, z, w, d, deur, y):
    """Front-door cell of a F.huis and the cell outside it."""
    mx, mz = (x + x + w - 1) // 2, (z + z + d - 1) // 2
    px, pz = {"south": (mx, z + d - 1), "north": (mx, z), "east": (x + w - 1, mz), "west": (x, mz)}[deur]
    dx, dz = RICHT[deur]
    return (px, y, pz), (px + dx, y, pz + dz)


def stoep(W, x, z, w, d, deur, y, hek="birch_fence"):
    """Clear the cell in front of the door (shutters, flower boxes) and the lantern there."""
    _, (px, _, pz) = deur_open(W, x, z, w, d, deur, y)
    sx, sz = (1, 0) if deur in ("north", "south") else (0, 1)
    for q in (-1, 0, 1):
        for k in range(0, 3):
            s = W.get(px + sx * q, y + k, pz + sz * q)
            if "trapdoor" in s or "lantern" in s or zacht(s):
                W.zet(px + sx * q, y + k, pz + sz * q, None)
    for q in (-2, 2):                                               # lamp post next to the door
        a, b = px + sx * q, pz + sz * q
        if zacht(W.get(a, y, b)) or "trapdoor" in W.get(a, y, b):
            W.zet(a, y, b, hek)
            W.zet(a, y + 1, b, lantaarn())
            break


# ===================================================================================================== the swan
X0, Y0, Z0 = 5560, 62, -670
DAKB = Mix(("guhs:dakpan_hemelsblauw", 62), ("guhs:pastelbaksteen_korenbloem", 38), seed=5, vlek=5)
GOUD = "gold_block"
RAND = Mix(("smooth_quartz", 50), ("quartz_bricks", 30), ("chiseled_quartz_block[axis=y]", 10), seed=2)
RAND = Mix(("smooth_quartz", 50), ("quartz_bricks", 40), seed=2)
GLAS = "light_blue_stained_glass"
VL = ((40, 96, 196), (250, 250, 252))
VEER = Mix(("smooth_quartz", 30), ("quartz_block", 20), ("white_concrete", 20), ("calcite", 14), ("quartz_bricks", 16), seed=12)
VOET = Mix(("calcite", 20), ("diorite", 14), ("smooth_quartz", 30), ("quartz_bricks", 20), seed=13)
SCH = Mix(("diorite", 2), ("light_gray_concrete", 1), ("calcite", 2), seed=5)
VLOER = Mix(("smooth_quartz", 2), ("calcite", 3), ("diorite", 1), ("guhs:pastelbaksteen_hemelsblauw", 1), seed=4)
ZAAL = Mix(("guhs:parelmoer_tegels", 3), ("smooth_quartz", 2), ("light_blue_terracotta", .3), seed=6)
QPL = plaat("smooth_quartz")
HEKW = "birch_fence"
HOEK = 196.0
FW = np.array([math.cos(math.radians(HOEK)), 0, math.sin(math.radians(HOEK))])
SW = np.array([-FW[2], 0, FW[0]])
O = np.array([X0 + 4, 62, Z0 - 2], float)
AF = math.atan2(FW[2], FW[0])                                      # angle of forward
AS = math.atan2(SW[2], SW[0])                                      # angle of +q
YV = 68


def P(v, h, q=0.0):
    return O + FW * v + np.array([0, h, 0]) + SW * q


def XZ(v, q=0.0):
    p = O + FW * v + SW * q
    return float(p[0]), float(p[2])


def yaw_van(dx, dz):
    """Minecraft yaw for looking in (dx, dz)."""
    return round(math.degrees(math.atan2(-dx, dz)) % 360)


def slank(W, x, z, y, h, r=3.0, dak=14, vlag=False, kop=1.2, taps=.10, n=0, goud=True, hol=False):
    top, rr = F.toren(W, x, z, y, h, r, WIT, RAND, kop=kop, kop_h=4, dak=DAKB, dak_h=dak, krul=1.35, taps=taps, voet=1.0, glas=GLAS,
                      raam_n=4 if r < 3.4 else 6, vlag=VL if vlag else None, raam_rijen=[int(h * t) for t in ((.2, .45, .7) if h > 24 else (.3, .65))], n=n,
                      dak_rand=1.4)
    if goud:
        W.omw(x, z, y + h + 3, [r * (1 - taps) + kop + .5], GOUD, hol=1.2)
    return top


def boogbrug(W, p0, p1, breed=5, diep=60, bogen=5, mat=WIT, rand=RAND, boog=2.0, vaandels=True):
    """Stone bridge on arches; p = (x, loophoogte, z)."""
    p0, p1 = np.array(p0, float), np.array(p1, float)
    d = p1 - p0
    Ls = math.hypot(d[0], d[2])
    u = np.array([d[0], d[2]]) / Ls
    sp = Ls / bogen

    def onder(X, Z):
        t = ((X - p0[0]) * u[0] + (Z - p0[2]) * u[1])
        yy = p0[1] + d[1] * t / Ls + boog * 4 * (t / Ls) * (1 - t / Ls)
        q = np.abs((t / sp) % 1.0 - .5) * 2
        hb = np.where(q < .80, yy - 2.2 - (yy - 66.0) * (1 - np.sqrt(np.clip(1 - (q / .80) ** 2, 0, 1))), diep)
        hb = np.where(q < .80, np.maximum(hb, 60), diep)
        return np.floor(hb)
    B.helling(W, p0, p1, breed, mat, QPL, boog=boog, onder=onder)
    # parapets, 4-connected and one and a half high
    n = np.array([-u[1], u[0]])
    b = W.box(min(p0[0], p1[0]) - breed, 60, min(p0[2], p1[2]) - breed, max(p0[0], p1[0]) + breed, p0[1] + 12, max(p0[2], p1[2]) + breed)
    sl, x, y, z = b
    t = (x + .5 - p0[0]) * u[0] + (z + .5 - p0[2]) * u[1]
    s = np.abs((x + .5 - p0[0]) * n[0] + (z + .5 - p0[2]) * n[1])
    yy = np.floor((p0[1] + d[1] * t / Ls + boog * 4 * (t / Ls) * (1 - t / Ls)) * 2) / 2
    m = (t > -.01 * Ls) & (t < 1.01 * Ls) & (s > breed / 2) & (s <= breed / 2 + 1.1)
    W.put(sl, m & (y < np.ceil(yy + .9)) & (y >= np.floor(yy) - 2), rand, x, y, z)
    for k in range(bogen + 1):
        t = k * sp
        for q in (-1, 1):
            xx, zz = p0[0] + u[0] * t + n[0] * q * (breed / 2 + .9), p0[2] + u[1] * t + n[1] * q * (breed / 2 + .9)
            yt = int(p0[1] + d[1] * t / Ls + boog * 4 * (t / Ls) * (1 - t / Ls))
            W.omw(xx, zz, diep, [1.3] * (yt + 3 - diep), rand)
            W.zet(xx, yt + 3, zz, lantaarn())
    if vaandels:
        for k in range(0, bogen, 2):
            t = (k + .5) * sp
            yt = p0[1] + d[1] * t / Ls + boog
            for q in (-1, 1):
                F.vaandel(W, p0[0] + u[0] * t + n[0] * q * (breed / 2 + 1.6), yt + 1, p0[2] + u[1] * t + n[1] * q * (breed / 2 + 1.6),
                          math.degrees(math.atan2(u[1], u[0])), 3, 4, "zwaan")


def _romp(W):
    W.buis([P(-52, -4), P(0, -5), P(44, -4)], [26, 34, 24], VOET, plat=.5)
    sl, x, y, z = W.box(O[0] - 96, 58, O[2] - 96, O[0] + 96, 110, O[2] + 96)
    dx, dz = x + .5 - O[0], z + .5 - O[2]
    v, q = dx * FW[0] + dz * FW[2], dx * SW[0] + dz * SW[2]
    hh = y - 60.0
    t = np.clip(v / 66.0, -1, 1)
    half = 40 * np.sqrt(np.clip(1 - np.abs(t) ** 2.4, 0, 1))
    uit = 1 + .012 * np.minimum(hh, 26)
    rand_h = 12 + 13 * np.clip(-t, 0, 1) ** 1.5 + 3 * np.clip(t, 0, 1)
    binnen = (np.abs(v) < 66) & (np.abs(q) < half * uit)
    wand = binnen & (np.abs(q) > half * uit - 3.2 - 4 * np.abs(t) ** 6)
    W.put(sl, binnen & (hh >= 8) & (hh < 40), None, x, y, z)
    W.put(sl, binnen & (hh < 8), VOET, x, y, z)
    W.put(sl, wand & (hh < rand_h), VEER, x, y, z)
    W.put(sl, wand & (hh >= rand_h - 1) & (hh < rand_h), RAND, x, y, z)
    W.put(sl, binnen & ~wand & (hh >= 7) & (hh < 8), VLOER, x, y, z)
    W.put(sl, binnen & (v < -61) & (hh < rand_h), VEER, x, y, z)
    raam = wand & (np.abs((v % 6.0) - 3) < 1.0) & (hh > 9) & (hh < 13) & (np.abs(q) > half * uit - 1.4) & (hh < rand_h - 1)
    W.put(sl, raam & (np.abs(t) < .9), GLAS, x, y, z)
    W.put(sl, wand & (np.floor(hh) == 5) & (np.abs(q) > half * uit - 1.6), GOUD, x, y, z)


LAGEN = ((43.0, 20, 36, -74, 9.0), (37.0, 33, 28, -84, 10.0), (30.5, 45, 18, -92, 11.0))


def _br(r0, v0, v1, v, hh):
    tt = np.clip((v0 - v) / (v0 - v1), 0, 1)
    return r0 * np.sqrt(np.clip(1 - np.abs(np.clip(v, -90, 60) / 94.0) ** 3.2, .02, 1)) * (1 - .25 * tt ** 4) + .07 * np.maximum(0, hh - 8)


def _env(hb, v0, v1, v):
    tt = np.clip((v0 - v) / (v0 - v1), 0, 1)
    return hb * np.sin(np.clip(tt * 1.15 + .10, 0, 1) * PI / 2) * (.42 + .72 * tt) - 1


WG0, WG1 = 9.0, -72.0                                               # the wall walk on the wings: from v 9 (door) to v -72 (look-out)


def weergang(v):
    """Loophoogte (float) of the wall walk between the second and the third feather wall."""
    v = np.asarray(v, float)
    r0, hb, v0, v1, per = LAGEN[1]
    return np.minimum(64 + _env(hb, v0, v1, v) - 1.5, 68 + .45 * np.maximum(0, 5.5 - v))


def _vleugels(W):
    sl, x, y, z = W.box(O[0] - 110, 60, O[2] - 110, O[0] + 110, 134, O[2] + 110)
    dx, dz = x + .5 - O[0], z + .5 - O[2]
    v = dx * FW[0] + dz * FW[2]
    q = np.abs(dx * SW[0] + dz * SW[2])
    hh = y - 64.0
    wg = np.floor(weergang(v) * 2) / 2
    loop = (v <= WG0) & (v >= WG1)
    for i, (r0, hb, v0, v1, per) in enumerate(LAGEN):
        in_ = (v <= v0) & (v >= v1)
        br = _br(r0, v0, v1, v, hh)
        u = (v / per) % 1.0
        sch = np.sqrt(np.clip(1 - (2 * u - 1) ** 2, 0, 1))
        hoog = _env(hb, v0, v1, v) + 5.0 * sch
        if i == 1:
            hoog = np.where(loop, np.maximum(hoog, wg - 64 + 1.2), hoog)
        if i == 2:
            hoog = np.where(loop, np.maximum(hoog, wg - 64 + 2.2), hoog)
        m = in_ & (np.abs(q - br) < 1.5 + .5 * sch) & (hh < hoog)
        W.put(sl, m, VEER, x, y, z)
        W.put(sl, m & ((u < .07) | (u > .93)), SCH, x, y, z)
        W.put(sl, m & (hh > hoog - 2.2), "guhs:pastelbaksteen_hemelsblauw", x, y, z)
        W.put(sl, m & (np.abs(u - .5) < .10) & ((hh % 8) > 3) & ((hh % 8) < 6.2) & (hh < hoog - 6), GLAS, x, y, z)
    # the wall walk: solid masonry between wall 2 and wall 3, walkable on top in half steps
    b2 = _br(LAGEN[1][0], LAGEN[1][2], LAGEN[1][3], v, hh)
    b3 = _br(LAGEN[2][0], LAGEN[2][2], LAGEN[2][3], v, hh)
    tussen = (q > b3 + .6) & (q < b2 + .35)
    lo = (q > b3 + 1.3) & (q < b2 + .35)
    vol = np.floor(wg)
    W.put(sl, tussen & loop & (y < vol), VEER, x, y, z)
    W.put(sl, tussen & loop & (y == vol - 1), VLOER, x, y, z)
    W.put(sl, lo & loop & (y >= vol) & (y < vol + 30), None, x, y, z)
    W.put(sl, lo & loop & (y == vol) & (wg - vol > .25), QPL, x, y, z)
    ub = (v / LAGEN[1][4]) % 1.0
    W.put(sl, (q >= b2 + .35) & (q < b2 + 2.4) & loop & (v < WG0 - 2) & (np.abs(ub - .5) < .17) & (y >= vol + 1) & (y < vol + 4), None, x, y, z)
    # outer parapet (never thinner than one block) and the two end walls
    W.put(sl, (q >= b2 + .35) & (q < b2 + 1.5) & loop & (y >= vol - 1) & (y < vol + 1.3), RAND, x, y, z)
    for (a, b) in ((WG0 - .2, WG0 + 1.1), (WG1 - 1.1, WG1 + .2)):
        W.put(sl, (q > b3 + .6) & (q < b2 + 1.5) & (v > a) & (v < b) & (y < np.floor(weergang(np.clip(v, WG1, WG0))) + 1.3), RAND, x, y, z)
    # lamps in the inner wall
    for vv in range(0, -72, -9):
        for s in (-1, 1):
            h = float(weergang(vv))
            qb = float(_br(LAGEN[2][0], LAGEN[2][2], LAGEN[2][3], vv, h - 64))
            xx, zz = XZ(vv, s * (qb + .6))
            W.zet(xx, math.floor(h) + 2, zz, "sea_lantern")


def _fundering(W):
    """Everything that stands in the lake goes down to the lake bed."""
    b = W.box(O[0] - 112, W.o[1], O[2] - 112, O[0] + 112, 62, O[2] + 150)
    sl, x, y, z = b
    vv = W.v[sl]
    wi = W.id(WATER)
    top = vv[:, 62 - W.o[1], :]
    v = (x[:, 0, :] + .5 - O[0]) * FW[0] + (z[:, 0, :] + .5 - O[2]) * FW[2]
    q = (x[:, 0, :] + .5 - O[0]) * SW[0] + (z[:, 0, :] + .5 - O[2]) * SW[2]
    eigen = (top != 0) & (top != wi) & (((v > -96) & (v < 76) & (np.abs(q) < 52)) | (np.hypot(v - 14, q + 108) < 12))
    m = np.broadcast_to(eigen[:, None, :], vv.shape) & (y < 62)
    W.put(sl, m, VOET, x, y, z, alleen=[0, wi])


HP = [(50, 2), (60, 12), (62, 30), (56, 46), (50, 60), (52, 74), (60, 83), (70, 86)]


def hals_c(y):
    """Axis (v) of the neck at height y, for the spiral stairs."""
    return float(np.interp(y, [68, 74, 92, 108, 122, 136, 141], [56, 60, 62, 56, 50, 52, 54]))


def _hals(W, R):
    hp = [P(a, b) for a, b in HP]
    W.buis(hp, [13, 11.5, 9.4, 8.2, 7.6, 7.4, 7.6, 8.4], VEER)
    k = hp[-1]
    W.bol(k[0], k[1], k[2], 10.5, VEER, ry=9.5)
    W.buis([k + FW * 8 + (0, -1, 0), k + FW * 18 + (0, -5, 0), k + FW * 24 + (0, -8, 0)], [5.4, 4.0, 2.2], Mix(("orange_concrete", 3), ("orange_terracotta", 2), seed=3))
    W.buis([k + FW * 7.5 + (0, 4, 0), k + FW * 11 + (0, 1.2, 0)], [4.2, 3.6], "black_concrete")
    for s in (-1, 1):
        e = k + FW * 4.2 + SW * s * 8.6 + (0, 2.8, 0)
        W.bol(e[0], e[1], e[2], 2.6, "black_concrete")
        W.bol(e[0] + SW[0] * s * 1.6 - .2, e[1] + 1.2, e[2] + SW[2] * s * 1.6, 1.1, "white_concrete")
    W.omw(hp[3][0], hp[3][2], hp[3][1] - 2, [9.6, 9.8, 9.6], Mix(("blue_wool", 3), ("light_blue_wool", 1), seed=1), hol=2.6)
    # hollow: hall at the foot, stairwell up the neck, rooms in the head
    for y in range(68, 144):
        c = XZ(hals_c(y))
        W.omw(c[0], c[1], y, [7.6 if y < 77 else 5.5], None)
    h0 = XZ(hals_c(68))
    W.omw(h0[0], h0[1], 67, [7.9], VLOER)
    F.poort(W, *XZ(43), YV, HOEK, 4, 4, 18)
    for y in range(82, 138, 9):
        c = XZ(hals_c(y))
        F.ramen(W, c[0], c[1], 8.0 if y < 100 else 7.0, y, 3, 7, .3 + y, GLAS)
        for a in np.arange(0, 6.28, 2 * PI / 7):                    # windows reach through the thick neck wall
            for d in np.arange(5.2, 12, .5):
                xx, zz = c[0] + math.cos(a + .3 + y) * d, c[1] + math.sin(a + .3 + y) * d
                for yy in range(y, y + 3):
                    if zacht(W.get(xx, yy, zz)):
                        continue
                    buiten = zacht(W.get(c[0] + math.cos(a + .3 + y) * (d + 1.1), yy, c[1] + math.sin(a + .3 + y) * (d + 1.1)))
                    W.zet(xx, yy, zz, GLAS if buiten else None)
    wentel(R, lambda y: XZ(hals_c(y)), 68, 140, 1.7, 5.8, AF + PI, AF, VLOER, QPL, spil=Mix(("quartz_pillar[axis=y]", 1), seed=1), spoed=8, rail=False, richting=1, spil_op=1)
    for y in range(71, 140, 4):                                     # lamps in the newel
        c = XZ(hals_c(y))
        for a in (0, PI):
            W.zet(c[0] + math.cos(a + y) * 1.3, y, c[1] + math.sin(a + y) * 1.3, "sea_lantern")
    # landing in the neck bend, then the head
    ky = int(round(k[1]))
    for y in range(140, 146):
        for vv in np.arange(50, 66, .4):
            for q in np.arange(-2.4, 2.5, .4):
                xx, zz = XZ(vv, q)
                if math.hypot(vv - 54, q) < 5.6 or vv > 54:
                    W.zet(xx, y, zz, None)
    for vv in np.arange(57, 66, .4):
        for q in np.arange(-2.6, 2.7, .4):
            xx, zz = XZ(vv, q)
            W.zet(xx, 139, zz, VLOER)
            R.vloer(math.floor(xx), math.floor(zz), 140)
    for y in range(142, ky + 7):
        rr = math.sqrt(max(0, 1 - ((y + .5 - k[1]) / 9.5) ** 2)) * 10.5 - 1.8
        if rr > 1:
            W.omw(k[0], k[2], y, [rr], None)
    W.omw(k[0], k[2], 141, [7.6], VLOER)
    for i in range(8):
        a = AF + PI / 8 + i * PI / 4
        W.zet(k[0] + math.cos(a) * 8.9, 147, k[2] + math.sin(a) * 8.9, "ochre_froglight[axis=y]")
    W.omw(k[0], k[2], 140, [6.4], VEER)
    R.pad([(XZ(58.2)[0], 140, XZ(58.2)[1]), (XZ(60)[0], 140, XZ(60)[1]), (XZ(65.2)[0], 142, XZ(65.2)[1])], 1.6, VLOER, QPL, rail=False, boven=4)
    # the beak = the kitchen window
    for vv in np.arange(76, 91, .4):
        for q in np.arange(-1.4, 1.5, .4):
            xx, zz = XZ(vv, q)
            W.zet(xx, 141, zz, "ochre_froglight[axis=y]" if abs(q) < .3 and int(vv) % 4 == 0 else "orange_terracotta")
            for y in range(142, 145 if vv < 89 else 144):
                W.zet(xx, y, zz, None)
    for vv in np.arange(90, 97, .4):
        xx, zz = XZ(vv)
        for y in (142, 143):
            W.zet(xx, y, zz, None)
    for vv in (78, 83, 87):
        for yy in range(144, 149):
            xx, zz = XZ(vv)
            if not zacht(W.get(xx, yy, zz)):
                W.zet(xx, yy, zz, "ochre_froglight[axis=y]")
                break
    xx, zz = XZ(90.6)
    W.zet(xx, 142, zz, "birch_fence")
    for s in (-1, 1):                                               # side slits
        for vv in (82, 86):
            for d in (1.9, 2.5, 3.2, 3.9, 4.6, 5.3):
                xx, zz = XZ(vv, s * d)
                W.zet(xx, 143, zz, GLAS if zacht(W.get(*_xyz(vv, 143, s * (d + 1.1)))) and not zacht(W.get(xx, 143, zz)) else None)
    # crown: deck, parapet and the light canopy over the stairs
    ct = ky + 8
    W.omw(k[0], k[2], ct, [7.0, 7.0], GOUD, hol=2)
    W.omw(k[0], k[2], ct, [5.4, 6.0], VEER)
    W.omw(k[0], k[2], ct + 1, [6.2], VLOER)
    W.omw(k[0], k[2], ct + 2, [7.4], GOUD, hol=1.3)
    F.kantelen(W, k[0], k[2], 7.4, ct + 3, GOUD, n=9, vol_h=0, h=2, dik=1.3)
    wentel(R, (float(k[0]), float(k[2])), 142, ct + 2, .8, 3.1, AF + PI * .9, AF + PI * .5, VLOER, QPL, spil="quartz_pillar[axis=y]", spoed=5.4, rail=True, hek="iron_bars",
           draag=None, vloeren=(ct + 2,), spil_op=6)
    W.omw(k[0], k[2], ct + 6, [4.4, 4.4, 3.6, 2.6, 1.6], Mix(("sea_lantern", 3), ("light_blue_stained_glass", 1), seed=2))
    for i in range(5):
        a = i / 5 * 2 * PI + .3
        xx, zz = k[0] + 4.6 * math.cos(a), k[2] + 4.6 * math.sin(a)
        W.vul(xx, ct + 2, zz, xx, ct + 5, zz, "quartz_pillar[axis=y]")
        W.zet(k[0] + 3.9 * math.cos(a), ct + 6, k[2] + 3.9 * math.sin(a), "quartz_block")
        W.zet(xx, ct + 6, zz, GOUD)
    F.vlaggenstok(W, k[0], ct + 11, k[2], 7, VL, w=5, hh=2)
    return ky, ct


def _xyz(v, y, q=0.0):
    a, b = XZ(v, q)
    return a, y, b


def _kopkeuken(W):
    """Kitchen in the head: counters along the wall, left and right of the stairs."""
    for (v, q, s) in ((72, 5.8, "smoker[facing=south,lit=true]"), (70, 6.3, "water_cauldron[level=3]"), (68, 5.8, VAT), (74, 5.0, "crafting_table"), (72, -5.8, VAT),
                      (70, -6.3, "bookshelf"), (68, -5.8, "cake[bites=0]"), (74, -5.0, "composter[level=4]"), (66, 5.0, "pumpkin"), (66, -5.0, VAT)):
        x, y, z = _xyz(v, 142, q)
        if s.startswith("cake"):
            W.zet(x, y, z, VAT)
            y += 1
        W.zet(x, y, z, s)
    for (v, q) in ((73, 6.2), (73, -6.2), (67, 6.2), (67, -6.2)):
        x, _, z = _xyz(v, 142, q)
        if not zacht(W.get(x, 143, z)):
            W.zet(x, 144, z, "ochre_froglight[axis=y]")
        elif zacht(W.get(x, 142, z)) is False:
            W.zet(x, 143, z, lantaarn())
    for q in (-4.4, 4.4):
        x, y, z = _xyz(75.5, 146, q)
        for k in range(4):
            if not zacht(W.get(x, 146 + k, z)):
                W.zet(x, 145 + k, z, lantaarn(True))
                break


def _paleis(W, R):
    """The palace on the swan's back: swan hall, stair tower, poets' room. Same silhouette as the render."""
    cx, cz = XZ(-14)
    y, s, hoog = YV + 2, .86, 1.3
    r_ = 15 * s
    # podium in half steps
    W.veld(cx - 22, cz - 22, cx + 22, cz + 22, lambda X, Z: 70 - .5 * np.clip(np.ceil(np.hypot(X - cx, Z - cz) - 16.5), 0, 4), WIT, QPL, onder=lambda X, Z: np.full(X.shape, 66.0),
           masker=lambda X, Z: np.hypot(X - cx, Z - cz) < 20)
    W.omw(cx, cz, y, [r_ + 1.5] * 2 + [r_] * 14, WIT, hol=3)
    W.omw(cx, cz, y, [r_ - 2.0] * 14, None)
    W.omw(cx, cz, y - 1, [r_ - 1.6], ZAAL)
    W.omw(cx, cz, y + 15, [r_], WIT)
    F.ramen(W, cx, cz, r_, y + 4, 7, 12, AF + .13, GLAS, RAND)
    for k in range(12):                                             # windows through the thick wall
        a = AF + .13 + k * PI / 6
        for d in np.arange(r_ - 3.2, r_ - 1.0, .4):
            W.vul(cx + math.cos(a) * d, y + 4, cz + math.sin(a) * d, cx + math.cos(a) * d, y + 10, cz + math.sin(a) * d, None)
    F.kraag(W, cx, cz, r_, y + 14, RAND, 1.2)
    F.kantelen(W, cx, cz, r_ + 1.5, y + 16, RAND)
    W.omw(cx, cz, y + 13, [r_ + .6], GOUD, hol=1.2)
    th = int(14 * hoog)
    W.omw(cx, cz, y + 16, [r_ * .62] * th, WIT, hol=2.0)
    W.omw(cx, cz, y + 15, [6.2], ZAAL)
    for k in range(9):
        W.omw(cx, cz, y + 16 + k, [r_ * .62 - 1.0], "birch_planks" if k < 2 else "smooth_quartz" if k < 8 else GOUD, hol=1.1)
    W.omw(cx, cz, y + 25, [6.2], "birch_planks")
    F.ramen(W, cx, cz, r_ * .62, y + 18, 6, 8, AF + .2, GLAS, RAND)
    F.ramen(W, cx, cz, r_ * .62 - 1, y + 18, 6, 8, AF + .2, GLAS)
    yt = y + 16 + th
    W.omw(cx, cz, yt, F.dakprof(r_ * .62 + 2, 12, 1.2), DAKB, hol=2)
    W.omw(cx, cz, yt - 1, [r_ * .62], WIT)
    slank(W, cx, cz, yt, int(26 * hoog), 3.6, 20, vlag=True)
    stt = None
    for k in range(6):
        a = AF + PI / 6 + k * PI / 3
        tx, tz = cx + r_ * 1.02 * math.cos(a), cz + r_ * 1.02 * math.sin(a)
        if k == 2:                                                  # the stair tower (hollowed below) (back, next to the throne)
            tx, tz = cx + r_ * 1.16 * math.cos(a), cz + r_ * 1.16 * math.sin(a)
            stt = (tx, tz, a)
            slank(W, tx, tz, y - 2, int((30 + (k * 7) % 17) * hoog) + 2, 4.4, 17, vlag=True)
        else:
            slank(W, tx, tz, y - 2, int((30 + (k * 7) % 17) * hoog) + 2, 3.2, 15, vlag=k % 2 == 0)
    for k in range(6):
        a = AF + k * PI / 3
        slank(W, cx + r_ * .74 * math.cos(a), cz + r_ * .74 * math.sin(a), y + 15, int((20 + (k * 5) % 13) * hoog), 2.2, 12, kop=.9)
        p0 = np.array([cx + r_ * .75 * math.cos(a), y + 34 * hoog, cz + r_ * .75 * math.sin(a)])
        p1 = np.array([cx + r_ * .2 * math.cos(a), y + 38 * hoog, cz + r_ * .2 * math.sin(a)])
        W.buis([p0, p1], .8, RAND)
    W.omw(cx, cz, y, [r_ - 2.2] * 15, None)
    for k in range(14):                                             # the inside: smooth lining with pilasters, a gold and a light band
        W.omw(cx, cz, y + k, [r_ - .9], "quartz_bricks" if k < 2 else GOUD if k == 10 else "smooth_quartz", hol=1.3)
    for k in range(24):
        a = AF + PI / 24 + k * PI / 12
        xx, zz = cx + math.cos(a) * (r_ - 2.3), cz + math.sin(a) * (r_ - 2.3)
        W.vul(xx, y, zz, xx, y + 13, zz, "quartz_pillar[axis=y]")
        W.zet(xx, y + 11, zz, "sea_lantern")
    for k in range(6):
        a = AF + k * PI / 3 + .52
        xx, zz = cx + math.cos(a) * (r_ - 2.0), cz + math.sin(a) * (r_ - 2.0)
        W.zet(xx, y + 14, zz, "sea_lantern")
    W.omw(stt[0], stt[1], y, [3.2] * 22, None)
    W.omw(stt[0], stt[1], y - 1, [3.4], ZAAL)
    # front door (towards the neck), side doors to the streets
    F.poort(W, cx + r_ * math.cos(AF), cz + r_ * math.sin(AF), y, HOEK, 5, 7, 8)
    for q in (-1, 1):
        F.poort(W, cx + r_ * math.cos(AS) * q, cz + r_ * math.sin(AS) * q, y, HOEK + 90, 3, 4, 8)
    # stair tower: hall door below, terrace door + poets' door above
    tx, tz, a = stt
    u = np.array([math.cos(a), math.sin(a)])
    c = np.array([cx, cz])
    hk = math.degrees(a)
    wentel(R, (tx, tz), y, y + 16, .8, 3.2, a + PI, a + PI, ZAAL, QPL, spil="quartz_pillar[axis=y]", spoed=5.4, rail=False, spil_op=5)
    for d, yy in ((10.8, y), (9.0, y + 16)):
        p = c + u * d
        F.poort(W, p[0], p[1], yy, hk, 2.6, 3, 5.4 if yy == y else 7.4)
        for t in np.arange(-2.6, 3.8, .4):
            for q in (-.9, 0, .9):
                g = p + u * t + np.array([-u[1], u[0]]) * q
                if zacht(W.get(g[0], yy - 1, g[1])):
                    W.zet(g[0], yy - 1, g[1], ZAAL)
    return (cx, cz), stt


def _zaal(W, c):
    """Swan hall (throne, desk for the rhyme, benches, shell chair) and the poets' room above."""
    cx, cz = c
    y = YV + 2

    def G(v, q):
        return cx + FW[0] * v + SW[0] * q, cz + FW[2] * v + SW[2] * q
    fa = B.facing_van(FW[0], FW[2])                                 # the throne looks forward (to the door)
    for v in np.arange(-6.2, 12, .4):                               # carpet from the door
        for q in (-.8, 0, .8):
            x, z = G(v, q)
            if W.get(x, y, z) == "minecraft:air" and not zacht(W.get(x, y - 1, z)):
                W.zet(x, y, z, "light_blue_carpet")
    for v in np.arange(-9.4, -5.6, .4):                             # throne dais (half step)
        for q in np.arange(-3.4, 3.5, .4):
            x, z = G(v, q)
            if math.hypot(v, q) < 9.6:
                W.zet(x, y, z, plaat("smooth_quartz"))
    x, z = G(-7.8, 0)
    W.zet(x, y, z, "quartz_block")
    W.zet(x, y + 1, z, trap("quartz", TEGEN[fa]))
    W.zet(x, y, z, None)
    W.zet(x, y, z, trap("quartz", TEGEN[fa]))
    for q in (-1.2, 1.2):
        a, b = G(-8.2, q)
        W.vul(a, y, b, a, y + 2, b, "gold_block")
        W.zet(a, y + 3, b, "sea_lantern")
    for q in np.arange(-4.6, 4.7, .5):                              # two swan wings behind the throne
        a, b = G(-9.3 + abs(q) * .12, q)
        hv = int(3 + 1.1 * abs(q) - .12 * q * q)
        for k in range(hv + 1):
            if zacht(W.get(a, y + k, b)) or "slab" in W.get(a, y + k, b):
                W.zet(a, y + k, b, "light_blue_wool" if k == hv else "white_wool" if k % 2 else "white_concrete")
    a, b = G(-9.1, 0)
    W.vul(a, y, b, a, y + 4, b, "blue_wool")
    W.zet(a, y + 5, b, GOUD)
    # desk of the rhyme (z8:rijm), the empty shell chair, benches, tea tables
    a, b = G(-1.0, 7.2)
    W.zet(a, y, b, "lectern[facing=%s,has_book=true,powered=false]" % B.facing_van(-SW[0], -SW[2]))
    a, b = G(.6, 7.4)
    W.zet(a, y, b, TAFEL)
    a, b = G(-2.6, 7.2)
    W.zet(a, y, b, "bookshelf")
    a, b = G(-4.6, -6.2)
    W.zet(a, y, b, "guhs:guh_stoel[facing=%s]" % fa)
    W.zet(a, y - 1, b, "guhs:parelmoer")
    for q in (-5.4, 5.4):
        for v in (3.0, 5.4):
            a, b = G(v, q)
            W.zet(a, y, b, "guhs:guh_bank[facing=%s]" % B.facing_van(-SW[0] * q, -SW[2] * q))
    for q in (-3.6, 3.6):
        a, b = G(2.0, q * 1.2)
        W.zet(a, y, b, "guhs:theetafel[gedekt=true]")
    for (v, q) in ((0, 0), (4.5, 4), (4.5, -4), (-4.5, 4), (-4.5, -4)):
        a, b = G(v, q)
        hanglamp(W, a, y + 15, b, 5 if v else 4)
    for k in range(12):
        an = AF + k * PI / 6 + .39
        a, b = cx + math.cos(an) * 9.3, cz + math.sin(an) * 9.3
        if W.get(a, y, b) == "minecraft:air" and k % 3 == 1:
            W.zet(a, y, b, "flowering_azalea")
    # poets' room
    yy = y + 16
    for k in range(16):
        an = AF + k * PI / 8 + .2
        for d in (5.6, 5.1):
            a, b = cx + math.cos(an) * d, cz + math.sin(an) * d
            if W.get(a, yy, b) == "minecraft:air" and k % 2 == 0 and abs(((an - (AF + 5 * PI / 6) + PI) % (2 * PI)) - PI) > .5:
                W.vul(a, yy, b, a, yy + (2 if k % 4 else 4), b, "bookshelf")
                break
    for (v, q, s) in ((2.6, 0, "lectern[facing=%s,has_book=true,powered=false]" % TEGEN[fa]), (-.4, 2.2, TAFEL), (-.4, -2.2, TAFEL), (1.2, 2.2, stoel(fa)), (1.2, -2.2, stoel(fa)),
                      (0, 0, "guhs:light_blue_kussen[facing=%s]" % fa)):
        a, b = G(v, q)
        W.zet(a, yy, b, s)
    for (v, q) in ((0, 0), (3, 2.4), (3, -2.4)):
        a, b = G(v, q)
        hanglamp(W, a, yy + 9, b, 4 if v else 2)


HUIZEN = [  # v, q, w, d, verd, soort, name (w/d before turning; the door looks at the palace square)
    (27, -20, 11, 9, 2, "herberg", ""), (36, -8, 9, 7, 1, "wever", ""), (25, 22, 9, 7, 2, "woon", ""), (37, 14, 9, 7, 1, "bakker", ""),
    (2, 22.5, 9, 7, 2, "dichter", ""), (0, -22.5, 9, 7, 1, "winkel", ""), (-35, 19.5, 9, 7, 2, "woon", ""), (-35, -19.5, 9, 7, 2, "woon", ""),
    (-48, 11, 9, 7, 1, "soep", ""), (-48, -11, 9, 7, 1, "woon", "")]


def _stad(W, pc):
    uit = []
    for i, (v, q, w, d, verd, soort, naam) in enumerate(HUIZEN):
        x, z = XZ(v, q)
        fc = B.facing_van(XZ(14)[0] - x, XZ(14)[1] - z) if v > 20 else B.facing_van(pc[0] - x, pc[1] - z)
        ww, dd = (w, d) if fc in ("north", "south") else (d, w)
        hx, hz = int(round(x - ww / 2)), int(round(z - dd / 2))
        F.huis(W, hx, hz, YV, ww, dd, 4, "zwaan", "x" if ww > dd else "z", verd, fc, seed=i, uitkraag=False)
        inrichten(W, hx, hz, YV, ww, dd, fc, soort, "blue", verd, 4, i)
        stoep(W, hx, hz, ww, dd, fc, YV)
        uit.append((naam or soort, hx, hz, ww, dd, fc))
    return uit


def _smidse(W):
    """Open smithy of the swan guard."""
    x, z = XZ(18, 24)
    x, z = int(x) - 3, int(z) - 2
    for (a, b) in ((0, 0), (6, 0), (0, 5), (6, 5)):
        W.vul(x + a, YV, z + b, x + a, YV + 3, z + b, "quartz_pillar[axis=y]")
    F.zadel(W, x, z, x + 6, z + 5, YV + 4, F.STIJL["zwaan"], "x")
    W.vul(x, YV + 3, z, x + 6, YV + 3, z, stam("stripped_birch_log", "x"))
    W.vul(x, YV + 3, z + 5, x + 6, YV + 3, z + 5, stam("stripped_birch_log", "x"))
    W.vul(x + 1, YV, z + 4, x + 3, YV + 2, z + 4, "polished_diorite")
    W.zet(x + 2, YV, z + 4, "blast_furnace[facing=north,lit=true]")
    W.zet(x + 2, YV + 1, z + 4, "magma_block")
    for (a, b, s) in ((4, 2, "anvil[facing=north]"), (5, 4, "grindstone[face=floor,facing=north]"), (1, 2, "smithing_table"), (5, 1, "water_cauldron[level=3]"), (4, 4, VAT)):
        W.zet(x + a, YV, z + b, s)
    W.zet(x + 3, YV + 3, z + 2, "birch_planks")
    for a in range(0, 7):
        W.zet(x + a, YV + 3, z + 2, stam("stripped_birch_log", "x"))
    W.zet(x + 3, YV + 2, z + 2, lantaarn(True))
    return x + 3, z + 1


def _plein(W):
    """Square between gate, neck and palace: fountain, campfire, stalls, trees, lamps."""
    x, z = XZ(17, 2)
    W.omw(x, z, YV, [3.6], "quartz_bricks", hol=1.1)
    W.omw(x, z, YV - 1, [2.8], "prismarine_bricks")
    W.omw(x, z, YV, [2.5], WATER)
    W.omw(x, z, YV, [.8] * 3, "quartz_pillar[axis=y]")
    F_ = np.array([FW[0], 0, FW[2]])
    b = np.array([x, YV + 3.2, z])                                   # a little swan on the fountain
    W.bol(*b, 1.5, "white_wool", ry=1.0)
    W.vul(b[0] + F_[0] * 1.5, YV + 4, b[2] + F_[2] * 1.5, b[0] + F_[0] * 1.5, YV + 5, b[2] + F_[2] * 1.5, "white_wool")
    W.zet(b[0] + F_[0] * 2.5, YV + 5, b[2] + F_[2] * 2.5, "orange_wool")
    for (v, q) in ((8, -14), (8, 13), (-24, 22), (-26, -22.5), (-55, 0), (30, 4)):
        c = XZ(v, q)
        F.boom(W, int(c[0]), YV, int(c[1]), "cherry", 4, 2.6, 1)
        W.omw(math.floor(c[0]) + .5, math.floor(c[1]) + .5, YV - 1, [1.6], "grass_block[snowy=false]")
        W.zet(int(c[0]), YV - 1, int(c[1]), "dirt")
    for i, (v, q, kl, soort) in enumerate(((19, -14, ("light_blue", "white"), 1), (27, -3, ("blue", "white"), 3))):
        c = XZ(v, q)
        F.kraam(W, int(c[0]), YV, int(c[1]), kl, waar=soort)
    for (v, q) in ((14, -25), (20, -9), (9, 6), (33, 1.5), (41, 5), (41, -4), (-2, 19), (-2, -19), (-25, 25), (-27, -27), (-40, 4), (-40, -4), (-52, 5)):
        c = XZ(v, q)
        if W.get(c[0], YV, c[1]) == "minecraft:air":
            W.vul(c[0], YV, c[1], c[0], YV + 2, c[1], "birch_fence")
            W.zet(c[0], YV + 3, c[1], lantaarn())
    for (v, q) in ((14, 8), (10, 9.5), (-55, 4), (-55, -4)):         # benches
        c = XZ(v, q)
        if W.get(c[0], YV, c[1]) == "minecraft:air":
            W.zet(c[0], YV, c[1], "guhs:park_bankje[facing=%s]" % B.facing_van(XZ(17, 2)[0] - c[0], XZ(17, 2)[1] - c[1]))
    rng = np.random.RandomState(9)
    for _ in range(60):                                             # flowers along the tail garden
        v, q = rng.uniform(-60, -52), rng.uniform(-9, 9)
        c = XZ(v, q)
        if W.get(c[0], YV, c[1]) == "minecraft:air" and abs(q) > 1.5 and not zacht(W.get(c[0], YV - 1, c[1])):
            W.zet(c[0], YV - 1, c[1], "grass_block[snowy=false]")
            W.zet(c[0], YV, c[1], ["pink_tulip", "white_tulip", "cornflower", "blue_orchid", "allium", "lily_of_the_valley"][rng.randint(6)])


def _brug(W, R):
    sg = -1
    d0 = SW * sg
    for q_ in (-6.5, 6.5):
        c = XZ(14 + q_, sg * 41)
        slank(W, c[0], c[1], 58, 32, 4, 14, vlag=True, kop=1.3)
        W.omw(c[0], c[1], 58, [2.6] * 6, VOET)
    hk = math.degrees(math.atan2(d0[2], d0[0]))
    e = P(14, 0, sg * 108)
    W.omw(e[0], e[2], 54, [8] * 12, WIT_VOET)
    W.omw(e[0], e[2], 65, [8], VLOER)
    W.omw(e[0], e[2], 66, [8.4], RAND, hol=1.2)
    # openings in the ring of the bridge island: bridge, shore bridge, jetty
    for (wx, wz) in ((d0[0] * -1, d0[2] * -1), (5508 - e[0], -532 - e[2]), (FW[0], FW[2])):
        L = math.hypot(wx, wz)
        ux, uz = wx / L, wz / L
        for t in np.arange(5.5, 9.6, .4):
            for s in np.arange(-3.4, 3.5, .4) if (wx, wz) != (FW[0], FW[2]) else np.arange(-1.6, 1.7, .4):
                W.zet(e[0] + ux * t - uz * s, 66, e[2] + uz * t + ux * s, None)
    b0 = e - d0 * 7.0
    boogbrug(W, (b0[0], 66, b0[2]), (P(14, 0, sg * 42)[0], YV, P(14, 0, sg * 42)[2]), 7, 54, 5, boog=2)
    boogbrug(W, (5508, 66, -532), (e[0] + (5508 - e[0]) / 43 * 7.4, 66, e[2] + (-532 - e[2]) / 43 * 7.4), 7, 54, 3, boog=1.2, vaandels=False)
    g = XZ(14, sg * 37.5)
    F.poort(W, g[0], g[1], YV, hk, 7, 9, 18)
    g = XZ(14, sg * 29.5)
    F.poort(W, g[0], g[1], YV, hk, 7, 8, 8)
    for q in np.arange(26, 47, .4):                                  # gate floor
        for v in np.arange(10.6, 17.5, .4):
            x, z = XZ(v, sg * q)
            if zacht(W.get(x, YV - 1, z)):
                W.zet(x, YV - 1, z, VLOER)
    # jetty: from the bridge island along the lake, with the boarding point at the end
    a, b, c_ = e + FW * 6.6, e + FW * 13, e + FW * 37
    R.pad([(a[0], 66, a[2]), (b[0], 64, b[2])], 1.6, "birch_planks", plaat("birch"), rail=False)
    R.pad([(b[0], 64, b[2]), (c_[0], 64, c_[2])], 1.6, "birch_planks", plaat("birch"), rail=False)
    kop = c_ - FW * 1.5
    R.schijf(kop[0], kop[2], 64, 3.2, "birch_planks", rail=False)
    for t in (9.0, 14.0, 19.0, 24.0, 29.0, 34.0):
        for s in (-1, 1):
            p = e + FW * t + SW * s * 2.2
            x, z = math.floor(p[0]), math.floor(p[2])
            W.zet(x, 63, z, "birch_planks")
            for y in range(62, W.o[1], -1):
                if not zacht(W.get(x, y, z)):
                    break
                W.zet(x, y, z, "stripped_birch_log[axis=y]")
            W.zet(x, 64, z, "birch_fence")
            W.zet(x, 65, z, "birch_fence" if t > 9 else lantaarn())
            if t > 9:
                W.zet(x, 66, z, lantaarn())
    # steps out of the water next to the jetty head
    for i, yy in enumerate((63.5, 63.0, 62.5, 62.0)):
        for s in (0, 1):
            p = kop + SW * (3.2 + i) + FW * (s - .5)
            x, z = math.floor(p[0]), math.floor(p[2])
            W.zet(x, math.floor(yy) - 1, z, "birch_planks")
            if yy % 1:
                W.zet(x, math.floor(yy), z, "birch_slab[type=bottom,waterlogged=%s]" % ("true" if yy < 63 else "false"))
            R.vloer(x, z, yy)
    return e, kop


# ----------------------------------------------------------------------------------------------------- the swan round trip
# control points (v, q), measured against the render's lake (radius 176 x 130): at least 12 blocks from hull, bridge and shore
BAAN_UIT = [(58, -99), (68, -95), (80, -87), (93, -75), (106, -59), (118, -42), (126, -22), (129, 0), (126, 22), (118, 42), (106, 59), (93, 72), (75, 82), (51, 84), (34, 85),
            (19, 88), (5, 92), (-10, 96), (-26, 99), (-43, 100), (-60, 98), (-77, 92), (-94, 84), (-112, 73), (-129, 60), (-140, 43), (-146, 22), (-146, 0), (-141, -20),
            (-127, -37), (-110, -51), (-95, -62), (-83, -73), (-71, -84), (-58, -95), (-43, -101), (-30, -103)]
BAAN_TERUG = [(-17, -96), (-11, -82), (-16, -69), (-28, -61), (-40, -58), (-51, -56), (-65, -51), (-81, -45), (-94, -37), (-102, -27), (-106, -15), (-106, 0), (-106, 15), (-101, 30),
              (-91, 41), (-77, 48), (-63, 53), (-51, 56), (-40, 58), (-29, 60), (-20, 60), (-10, 61), (0, 61), (10, 62), (22, 63), (35, 62), (47, 57), (57, 49), (67, 39), (76, 28),
              (83, 15), (85, 0), (83, -15), (76, -28), (67, -39), (57, -51), (50, -63), (47, -77), (50, -91)]


def rondvaart():
    """Closed track of the garden swans (x, y, z), y = water surface. It never crosses the bridge: the outer lane runs from just west of
    the bridge (the jetty) all the way round to just east of it, turns, and comes back on the inner lane, 20+ blocks from the outer one."""
    C = BAAN_UIT + BAAN_TERUG
    n, uit = len(C), []
    for i in range(n):
        p0, p1, p2, p3 = (np.array(C[(i + j) % n], float) for j in (-1, 0, 1, 2))
        m = max(2, int(np.linalg.norm(p2 - p1) / 4))
        for k in range(m):
            t = k / m
            q = .5 * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (3 * p1 - p0 - 3 * p2 + p3) * t ** 3)
            a, b = XZ(*q)
            uit.append((round(a, 2), 62.9, round(b, 2)))
    return uit


def haltes():
    """The four places to board or pass a garden swan: index into rondvaart() by nearest point."""
    return {"z8_tuin_1": XZ(54, -96), "z8_tuin_2": XZ(129, 0), "z8_tuin_3": XZ(-26, 99), "z8_tuin_4": XZ(-146, 0)}


def tuinzwaan(W, x, z, hoek, Ls, wat="tuin", seed=1, kroon=False):
    """Block blueprint of one garden swan for the slice 'beweging' (not placed by bouw)."""
    Pz, b = F.reuzenzwaan(W, x, z, 62, Ls, hoek, kroon=kroon)
    c = Pz(-Ls * .06, 0)
    yt = int(62 + b * 1.12)
    r = b * .92
    W.omw(c[0], c[2], yt - 3, [r * .75, r * .95, r], WIT)
    if wat == "toren":
        F.kantelen(W, c[0], c[2], r, yt, RAND, n=14)
        slank(W, c[0], c[2], yt, int(Ls * .62), max(2.4, b * .34), int(Ls * .42), vlag=True)
    else:
        W.omw(c[0], c[2], yt, [r - .7], "grass_block[snowy=false]")
        F.kantelen(W, c[0], c[2], r + .4, yt + 1, RAND, n=max(8, int(r * 3)), vol_h=0)
        if wat == "prieel":
            for k in range(6):
                a = k / 6 * 2 * PI
                W.vul(c[0] + r * .5 * math.cos(a), yt + 1, c[2] + r * .5 * math.sin(a), c[0] + r * .5 * math.cos(a), yt + 4, c[2] + r * .5 * math.sin(a), "quartz_pillar[axis=y]")
            W.omw(c[0], c[2], yt + 5, [r * .5 + 1.2] + F.dakprof(r * .5 + .8, 5, 1.1), DAKB, hol=2)
        else:
            F.boom(W, int(c[0]), yt + 1, int(c[2]), "cherry", 5, min(4.2, r * .62), seed)


def omtrek():
    """What plan8 has to give: lake, bed and shore. All in world coordinates at the default anchor."""
    return dict(midden=(X0, Z0), water=62, bodem_max=54, vrij_water=[(XZ(v, q)) for v, q in ((76, 0), (0, 52), (-96, 0), (0, -52))],
                eilandvoet=(5521, -570, 8), oever=(5508, 66, -532), meer_straal=(176, 130),
                uitleg="lake at y 62 (top water block) under the whole castle and the swan lanes (bed below y 56); shore path at (5508, 66, -532)")


# ===================================================================================================== bouw
def bouw(W, x=X0, y=Y0, z=Z0):
    """Build the swan castle. Returns dict(huizen, rondvaart, haltes); anchors go on W.ankers."""
    W = W.verschoven(x - X0, y - Y0, z - Z0)
    R = Route(W, HEKW, "birch_planks")
    _romp(W)
    _vleugels(W)
    for s in (-1, 1):
        for (vv, rr_, h_, r_) in ((36, 42, 20, 3.4), (-72, 34, 44, 3.4), (-86, 22, 54, 3.4)):
            c = XZ(vv, s * rr_)
            slank(W, c[0], c[1], 60, h_, r_, 11 + h_ // 6, vlag=True, kop=1.1)
    for k, qq in enumerate((-10, -5, 0, 5, 10)):
        c = XZ(-68 - 3 * (2 - abs(k - 2)), qq)
        slank(W, c[0], c[1], 60, 30 + 8 * (2 - abs(k - 2)), 2.8, 12)
    ky, ct = _hals(W, R)
    pc, stt = _paleis(W, R)
    # doors from the streets to the wall walk on both wings
    for s in (-1, 1):
        g = XZ(7, s * 30.5)
        F.poort(W, g[0], g[1], YV, HOEK + 90, 3, 3, 6)
        for q in np.arange(26, 37, .4):
            for v in np.arange(5.7, 8.5, .4):
                xx, zz = XZ(v, s * q)
                if q < 33 and zacht(W.get(xx, YV - 1, zz)):
                    W.zet(xx, YV - 1, zz, VLOER)
    huizen = _stad(W, pc)
    sm = _smidse(W)
    _zaal(W, pc)
    _kopkeuken(W)
    _plein(W)
    e, kop = _brug(W, R)
    R.leuningen()
    R.hoeken()
    R.dicht(None, 69.5, 77)
    R.dicht(None, 140, 140)
    R.dicht(VEER, 70, 157)
    R.dicht()
    # banners on the hull (south side)
    for vv in (-40, -22, -4, 32):
        c = XZ(vv, -(40 * math.sqrt(1 - abs(vv / 66) ** 2.4) * 1.13 + 1.2))
        F.vaandel(W, c[0], 76, c[1], HOEK, 5, 9, "zwaan")
        for i in (-2, 2):                                           # cleats
            xx, zz = c[0] + i * math.cos(math.radians(HOEK)), c[1] + i * math.sin(math.radians(HOEK))
            for t in range(1, 7):
                bx, bz = xx + SW[0] * t * .8, zz + SW[2] * t * .8
                if not zacht(W.get(bx, 74, bz)) and t > 1:
                    break
                W.zet(bx, 74, bz, "quartz_block", keep=True)
    _fundering(W)
    vrije_lampen(W)
    # ---- anchors
    A = W.anker

    def zet(id_, v, q, yy, naar=None, wat=""):
        a, b = XZ(v, q)
        t = XZ(*naar) if naar else (a + FW[0], b + FW[2])
        A(id_, a, yy, b, yaw_van(t[0] - a, t[1] - b), wat)
    zet("z8_zwaan", 22, -2, YV, (14, -40), "plein, kampvuur ernaast")
    zet("kampvuur_z8_zwaan", 22, -7, YV, (14, -20), "vrije plek 3x3 voor het kampvuur")
    zet("z8_zwaan_poort", 14, -38, YV, (14, -60), "poort in de flank")
    zet("z8_zwaan_brug", 14, -75, 69, (14, -108), "midden op de zuidbrug")
    zet("z8_satijn", 15.5, -50, YV, (14, -108), "Hofdame Satijn, begin van de brug bij de poort")
    zet("z8_zwaan_zaal", -10, 0, YV + 2, (10, 0), "zwanenzaal")
    zet("z8_odette", -19.6, 0, YV + 2.5, (10, 0), "Hertogin Odette, voor de troon")
    zet("z8_rijm", -15.0, 5.6, YV + 2, (-15, 8), "schrijftafel (z8:rijm): sta voor de lessenaar")
    zet("z8_schelpenstoel", -18.6, -5.0, YV + 2, (-18.6, -7), "lege stoel van schelpen")
    zet("z8_dichterszaal", -14, 1.0, YV + 18, (-5, 0), "dichterszaal boven de zwanenzaal")
    zet("z8_komma", 9.8, 8.0, YV, (17, 2), "Dichter Komma op het bankje bij de fontein")
    zet("z8_hals_deur", 40, 0, YV, (56, 0), "deur van de hals")
    zet("z8_hals_keuken", 78, 0, 142, (90, 0), "keukenraam in de snavel")
    zet("z8_hals", 70, 4.6, ct + 2, (70, 30), "uitkijk op de kroon")
    zet("z8_zwaan_staart", -70.5, -float(_mid(-70.5)), math.floor(float(weergang(-70.5)) * 2) / 2, (-120, -30), "uitkijk aan het eind van de weergang (zuid)")
    zet("z8_weergang_z", 7, -27, YV, (7, -34), "deur naar de weergang op de zuidvleugel")
    zet("z8_weergang_n", 7, 27, YV, (7, 34), "deur naar de weergang op de noordvleugel")
    A("z8_steiger", kop[0], 64, kop[2], yaw_van(FW[0], FW[2]), "kop van de steiger: opstappen")
    A("z8_veerman", (kop - FW * 4)[0], 64, (kop - FW * 4)[2], yaw_van(FW[0], FW[2]), "Veerman Zwanendrift")
    A("z8_pirouet", 5504.5, 66, -529.5, 180, "Balletmeester Pirouet op de oever (grond van plan8)")
    A("z8_puzzel_zwaan", *(e + SW * 3.5)[[0]], 66, *(e + SW * 3.5)[[2]], 0, "bordes op de eilandvoet voor z8:puzzel_zwaan")
    A("z8_zwaan_smid", sm[0], YV, sm[1], 0, "open smidse")
    for n, hx, hz, w, d, fc in huizen:
        (px, py, pz), (ux, uy, uz) = deur_open(W, hx, hz, w, d, fc, YV)
        W.deurregel("z8_zwaan_" + n.lower().replace(" ", "_"), px, py, pz, "houten deur, opent (%s)" % n)
        if n == "herberg":
            A("z8_zwaan_herberg", ux, uy, uz, yaw_van(*[-q for q in RICHT[fc]]), "deur van de herberg")
    rv, hp = rondvaart(), haltes()
    for n, (a, b) in hp.items():
        A(n, a, 63, b, 0, "halte op de rondvaartbaan (water)")
    c = XZ(-17, -96)
    A("z8_zwaan_rond", c[0], 63, c[1], 0, "keerpunt van de rondvaart")
    W.beweeg("rondvaart", O[0], 62, O[2], punten=[(a + x - X0, b + y - Y0, c + z - Z0) for a, b, c in rv])
    return dict(huizen=huizen, rondvaart=rv, haltes=hp)


def _mid(v):
    """Middle (q) of the wall walk at v."""
    h = float(weergang(v)) - 64
    return (_br(LAGEN[1][0], LAGEN[1][2], LAGEN[1][3], v, h) + .35 + _br(LAGEN[2][0], LAGEN[2][2], LAGEN[2][3], v, h) + 1.3) / 2
