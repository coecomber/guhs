"""Zone 10 hall slice 1: what is built (called by hal_1.py). Design: BOUWPLAN10 2.1/2.2/2.9/3/4/7, VERHAAL10 4.1/6.1/7/13.1, the approved
renders renders-holleberg/hal1_onderdak.png + hal1_ooghoogte.png (stone verzetsmuur, two rock pillars, huts on the side terraces,
campfire on the plaza, lantern chains, lantern posts along the path).

Parts (in drawing order): floors and streets, the foot outside (square, sign, campfire, bee spot, road), the gate mouth (Nogdieper
arch, mat, sleeping bag, Dunnetje's chair, steentje 2), the lorry station + rails (lorrielijn), the verzetsmuur with its gate and
guard hut, the plaza (campfire, soup kitchen, long tables), the buildings (Breihuis, Het Onderdekentje, post, bank, kiosk, market,
smithy corner, council ring), the refugee corner, the two rock pillars, the side terraces (rooms cut in the rock, stairs, washing
lines, huts), the Kraaiennest with the lamp man's bridge to the lamp crown (steentje 3), gallery 1-2 (lantern lines, chalk arrows,
benches, the sock chapel, the bat nest), the hanging lanterns, then light. Every anchor is registered with W.anker.
"""
import math

import numpy as np

import hal_1_kit as K
import binnen as N
import rvorm as RF
import adapter as A
import keuring as KE
from rvorm import trap, plaat, stam, RICHT, TEGEN

HANG = "lantern[hanging=true,waterlogged=false]"
STAAN = "lantern[hanging=false,waterlogged=false]"
KET = "iron_chain[axis=y,waterlogged=false]"
VUUR = "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]"
LICHTBLOK = "light[level=10,waterlogged=false]"
VLOER = [("coarse_dirt", 4), ("packed_mud", 3), ("rooted_dirt", 1), ("dirt", 1)]
TERRAS = [("coarse_dirt", 3), ("moss_block", 1), ("rooted_dirt", 1), ("packed_mud", 1)]
STRAAT = [("stone_bricks", 4), ("mud_bricks", 3), ("polished_granite", 1), ("cracked_stone_bricks", 1), ("packed_mud", 1)]
POORTPAD = [("stone_bricks", 3), ("cracked_stone_bricks", 2), ("mossy_stone_bricks", 2), ("cobblestone", 2), ("andesite", 1)]
BUITENPLEIN = [("mossy_stone_bricks", 3), ("stone_bricks", 3), ("cobblestone", 2), ("mossy_cobblestone", 1), ("moss_block", 1), ("coarse_dirt", 1)]
WOL = ["red", "orange", "yellow", "lime", "light_blue", "magenta", "pink", "white", "cyan", "purple"]

RF.STIJL["onder"] = dict(voet="cobblestone", muur=A.Mix(("packed_mud", 55), ("mud_bricks", 30), ("spruce_planks", 15), seed=7),
                         hout="stripped_spruce_log", dak="guhs:dakpan_kersrood_trap", dakvol="guhs:dakpan_kersrood", plank="spruce",
                         raam="yellow_stained_glass", luik="spruce")
RF.STIJL["onder2"] = dict(voet="stone_bricks", muur="guhs:pleister_vanille", hout="dark_oak_log", dak="spruce", dakvol="spruce_planks",
                          plank="spruce", raam="orange_stained_glass", luik="spruce")
RF.STIJL["onder3"] = dict(voet="cobblestone", muur=A.Mix(("bricks", 70), ("mud_bricks", 30), seed=8), hout="stripped_dark_oak_log",
                          dak="guhs:dakpan_perzik_trap", dakvol="guhs:dakpan_perzik", plank="dark_oak", raam="yellow_stained_glass", luik="dark_oak")


def wbord(W, x, y, z, regels, muur, hout="dark_oak", kleur="white"):
    """wall sign (krijt = white text on dark wood)."""
    W.bord(x, y, z, regels, hout=hout, muur=muur, kleur=kleur)


class Bouw:
    def __init__(self, W, M, open_, log):
        self.W, self.M, self.log = W, M, log
        self.open = open_
        kl = np.array([KE.klasse(s) for s in W.pal], np.uint8)
        v = W.v
        k = kl[v]
        pas = (k == KE.PASS) & open_
        sol = (k == KE.SOLID) | (k == KE.FENCE)
        half = k == KE.HALF
        ok_s = sol[:, :-2, :] & pas[:, 1:-1, :] & pas[:, 2:, :]
        ok_h = half[:, :-2, :] & pas[:, 1:-1, :] & pas[:, 2:, :]
        ny = v.shape[1] - 2
        js = np.where(ok_s.any(1), ok_s.argmax(1), 10 ** 6)
        jh = np.where(ok_h.any(1), ok_h.argmax(1), 10 ** 6)
        st = np.where(js <= jh, js + 1.0, jh + .5)
        st = np.where(np.minimum(js, jh) >= ny, np.nan, st)
        self.S0 = st + W.o[1]                     # stand height per column (the land, open air only); nan = none
        self.bezet = np.zeros(M.shape, bool)       # columns taken by buildings (for the lanterns)
        self.route = np.zeros(M.shape, bool)       # columns of the walking routes (light >= 7 there, BOUWPLAN10 4.2)
        self.n_lamp = 0

    # ---- reading
    def st(self, x, z):
        i, k = int(math.floor(x)) - self.W.o[0], int(math.floor(z)) - self.W.o[2]
        if 0 <= i < self.S0.shape[0] and 0 <= k < self.S0.shape[1]:
            v = self.S0[i, k]
            return None if np.isnan(v) else float(v)
        return None

    def sti(self, x, z):
        v = self.st(x, z)
        return None if v is None else int(math.floor(v))

    def plafond(self, x, y, z, tot=60):
        """first non-air cell above y in this column (or None)."""
        for k in range(1, tot):
            if not self.W.leeg(x, y + k, z):
                return y + k
        return None

    def bomen_weg(self, pts, half):
        """take trees (logs, leaves) out of a corridor along a polyline (a built road runs there)."""
        W = self.W
        for (x0, z0), (x1, z1) in zip(pts[:-1], pts[1:]):
            for x in range(int(min(x0, x1) - half - 1), int(max(x0, x1) + half + 2)):
                for z in range(int(min(z0, z1) - half - 1), int(max(z0, z1) + half + 2)):
                    d, _ = K.V.lijnstuk(np.array(x + .5), np.array(z + .5), (x0, z0), (x1, z1))
                    if float(d) > half or not self.M[x - W.o[0], z - W.o[2]]:
                        continue
                    for y in range(68, 96):
                        g = W.get(x, y, z)
                        if "leaves" in g or "_log" in g:
                            W.zet(x, y, z, None)

    def vrije_plek(self, x, z, y, r=4):
        """the nearest column (from x, z) with stand y and two free cells: for npc spots."""
        x, z = int(math.floor(x)), int(math.floor(z))
        best = None
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                a, b = x + dx, z + dz
                if self.st(a, b) == y and self.W.leeg(a, y, b) and self.W.leeg(a, y + 1, b):
                    d = dx * dx + dz * dz
                    if best is None or d < best[0]:
                        best = (d, a, b)
        return (best[1], best[2]) if best else (x, z)

    def neem(self, x1, z1, x2, z2):
        i1, k1 = int(min(x1, x2)) - self.W.o[0], int(min(z1, z2)) - self.W.o[2]
        i2, k2 = int(max(x1, x2)) - self.W.o[0], int(max(z1, z2)) - self.W.o[2]
        self.bezet[max(i1, 0):i2 + 1, max(k1, 0):k2 + 1] = True

    def markeer(self, x, z, r=2):
        i, k = int(math.floor(x)) - self.W.o[0], int(math.floor(z)) - self.W.o[2]
        self.route[max(i - r, 0):i + r + 1, max(k - r, 0):k + r + 1] = True

    def markeer_lijn(self, pts, half):
        for (x0, z0), (x1, z1) in zip(pts[:-1], pts[1:]):
            n = int(math.hypot(x1 - x0, z1 - z0)) + 1
            for t in np.linspace(0, 1, n + 1):
                self.markeer(x0 + (x1 - x0) * t, z0 + (z1 - z0) * t, int(math.ceil(half)))

    def vlak(self, x1, z1, x2, z2, y):
        """are all columns of the box at stand y? (warn if not)"""
        fout = 0
        for x in range(int(min(x1, x2)), int(max(x1, x2)) + 1):
            for z in range(int(min(z1, z2)), int(max(z1, z2)) + 1):
                if self.st(x, z) != y:
                    fout += 1
        if fout:
            self.log(f"  not flat at {y}: box {x1},{z1}..{x2},{z2}: {fout} columns")
        return fout == 0

    # ---- drawing
    def vloer(self, x, z, y, mat):
        """the floor block under stand y (an int stand): replace it, fill air below to the old floor."""
        W = self.W
        W.zet(x, y - 1, z, mat)
        for q in range(2, 6):
            if W.leeg(x, y - q, z) and not self.open[x - W.o[0], y - q - W.o[1], z - W.o[2]]:
                break
            if not W.leeg(x, y - q, z):
                break
            W.zet(x, y - q, z, "stone")

    def paal(self, x, y, z, h=2, hout="spruce", lamp=True):
        for k in range(h):
            self.W.zet(x, y + k, z, hout + "_fence")
        if lamp:
            self.W.zet(x, y + h, z, STAAN)

    def hanglamp(self, x, z, ylamp, n_min=0):
        """a lantern at ylamp on a chain up to the first solid block above (needs that block within 70)."""
        W = self.W
        c = self.plafond(x, ylamp, z, 70)
        if c is None or c - ylamp - 1 < n_min:
            return False
        for y in range(ylamp, c):
            if not W.leeg(x, y, z):
                return False
        W.zet(x, ylamp, z, HANG)
        for y in range(ylamp + 1, c):
            W.zet(x, y, z, KET)
        return True

    def ramp(self, punten, half, mats, plaatmat, alleen_omhoog=True, vrij=3):
        """a walk route along a polyline of (x, z, stand y): heights in half blocks, filled down to the ground, plants cleared above."""
        W = self.W
        xs = [p[0] for p in punten]
        zs = [p[1] for p in punten]
        b = W.box(min(xs) - half - 1, W.o[1], min(zs) - half - 1, max(xs) + half + 1, W.o[1], max(zs) + half + 1)
        if not b:
            return
        sl, X, _, Z = b
        X, Z = X[:, 0, :] + .5, Z[:, 0, :] + .5
        best = np.full(X.shape, 1e9)
        fl = np.zeros(X.shape)
        for (x0, z0, y0), (x1, z1, y1) in zip(punten[:-1], punten[1:]):
            d, t = K.V.lijnstuk(X, Z, (x0, z0), (x1, z1))
            f = y0 + (y1 - y0) * t
            m = d < best
            best = np.where(m, d, best)
            fl = np.where(m, f, fl)
        fl = np.round(fl * 2) / 2
        for i, k in zip(*np.nonzero(best <= half)):
            x, z = int(math.floor(X[i, k])), int(math.floor(Z[i, k]))
            if not self.M[x - W.o[0], z - W.o[2]]:
                continue
            y = float(fl[i, k])
            g = self.st(x, z)
            if g is None or (alleen_omhoog and g > y + .01):
                continue
            yi = int(math.floor(y))
            mat = K.kies(mats, K.h01(x, 0, z, 77))
            gi = int(math.floor(g))
            for q in range(min(gi, yi) - 1, yi):
                W.zet(x, q, z, "stone" if q < yi - 1 else mat)
            boven = yi + (1 if y - yi > .25 else 0)
            if y - yi > .25:
                W.zet(x, yi, z, plaat(plaatmat))
            for q in range(boven, max(gi, yi) + 4):
                g_ = W.get(x, q, z)
                if g_ == "minecraft:air" or any(w in g_ for w in ("grass", "dirt", "podzol", "stone", "andesite", "granite", "tuff", "moss", "flower", "poppy", "leaves", "_log",
                                          "dandelion", "orchid", "daisy", "fern", "bush", "cornflower", "allium", "bluet")):
                    W.zet(x, q, z, None)
            for q in range(yi + (1 if y - yi > .25 else 0), yi + vrij + 1):
                if KE.klasse(W.get(x, q, z)) == KE.PASS and W.get(x, q, z) != "minecraft:air":
                    W.zet(x, q, z, None)

    # =================================================================================== everything
    def alles(self):
        self.vloeren()
        self.voet()
        self.poortmond()
        self.muur()
        self.station()
        self.plein()
        self.gebouwen()
        self.vluchthoek()
        self.pilaren()
        self.terrassen()
        self.kraaiennest()
        self.huisjes()
        self.galerij()
        self.rails()
        self.straatlicht()
        self.lantaarns()
        self.routes()

    # =================================================================================== floors
    def vloeren(self):
        """the hall floor and the terraces get a lived-in top (coarse dirt, packed mud); the streets are paved; the passage worn stone."""
        W = self.W
        n = 0
        for i in range(W.s[0]):
            x = i + W.o[0]
            for k in range(W.s[2]):
                if not self.M[i, k]:
                    continue
                z = k + W.o[2]
                y = self.S0[i, k]
                if np.isnan(y) or y != int(y):
                    continue
                y = int(y)
                a, b = K.hl(x + .5, z + .5)
                h = K.V.H["onderdak"]
                r = K.V.rho(h, a, b, .05, 1)
                ga, gb = K.gl(x + .5, z + .5)
                if r <= 1.0 and 76 <= y <= 100:
                    W.zet(x, y - 1, z, K.kies(VLOER if y == 76 else TERRAS, K.h01(x, 3, z, 11)))
                    n += 1
                elif 5 <= ga <= 40 and abs(gb) < 15 and y == 76:
                    W.zet(x, y - 1, z, K.kies(POORTPAD if abs(gb) < 7 else VLOER, K.h01(x, 5, z, 12)))
                    n += 1
        self.log("floors repainted", n)
        # the street: gate -> plaza -> gallery (flat at 76)
        self.straat = [K.gw(37, 0), K.hw(-40, 12), K.hw(-16, 3), K.hw(-6, -2), K.hw(14, 6), K.hw(40, 18), K.hw(62, 28), K.hw(76, 30.5)]
        self.ramp([(x, z, 76) for (x, z) in self.straat], 2.6, STRAAT, "stone_brick", alleen_omhoog=False)
        # the worn path through the gate mouth (its own palette)
        self.ramp([(*K.gw(-2, 0), 76), (*K.gw(37, 0), 76)], 4.2, POORTPAD, "stone_brick", alleen_omhoog=False)

    # =================================================================================== outside: the foot
    def voet(self):
        W = self.W
        cx, cz = K.gw(-21, 0)
        self.voetplein = (cx, cz)
        R, R2 = 16.5, 22.0
        for x in range(int(cx - R2), int(cx + R2) + 1):
            for z in range(int(cz - R2), int(cz + R2) + 1):
                d = math.hypot(x + .5 - cx, z + .5 - cz)
                ga, _ = K.gl(x + .5, z + .5)
                if d > R2 or ga > 4.5:
                    continue
                g = self.st(x, z)
                if g is None or g > 77.5:
                    continue
                if d <= R:
                    y = 76.0
                else:
                    y = max(g, round((76 - (76 - g) * (d - R) / (R2 - R)) * 2) / 2)
                if g > y:
                    continue
                yi = int(math.floor(y))
                mat = K.kies(BUITENPLEIN if d <= R else [("coarse_dirt", 2), ("moss_block", 2), ("grass_block[snowy=false]", 3), ("cobblestone", 1)], K.h01(x, 1, z, 21))
                for q in range(yi - 1, int(g) - 2, -1):
                    W.zet(x, q, z, mat if q == yi - 1 else "dirt")
                if y - yi > .25:
                    W.zet(x, yi, z, plaat("mossy_cobblestone" if d > R else "stone_brick"))
                for q in range(yi + (1 if y - yi > .25 else 0), yi + 4):
                    g_ = W.get(x, q, z)
                    if any(w in g_ for w in ("grass", "flower", "poppy", "dandelion", "cornflower", "fern", "orchid", "leaves", "_log", "bush", "daisy")):
                        W.zet(x, q, z, None)
        # the road from the end of the mainland path (the dirt path at ~5134,-2232) to the square: half steps of spruce
        self.bomen_weg([(5128, -2231), (5140, -2236), (cx - 15, cz + 4)], 4.0)
        self.bomen_weg([(5128, -2231), (5121, -2238)], 3.0)
        self.ramp([(5128, -2231, self.st(5128, -2231) or 72.0), (5140, -2236, 73.5), (cx - 15, cz + 4, 76.0)], 1.6,
                  [("dirt_path", 4), ("coarse_dirt", 1)], "spruce", alleen_omhoog=False)
        # the big sign "De Holle Berg" on the west side of the square, facing the road
        sx, sz = int(cx - 13), int(cz + 2)
        for dz in (-3, 3):
            for k in range(5):
                W.zet(sx, 76 + k, sz + dz, "spruce_log[axis=y]")
        for dz in range(-2, 3):
            for k in range(2, 5):
                W.zet(sx, 76 + k, sz + dz, "spruce_planks")
        W.zet(sx, 81, sz - 3, "spruce_slab[type=bottom,waterlogged=false]")
        W.zet(sx, 81, sz + 3, "spruce_slab[type=bottom,waterlogged=false]")
        wbord(W, sx - 1, 80, sz, ["DE HOLLE BERG", "", "binnen is het", "warm"], "west", "spruce", "black")
        wbord(W, sx - 1, 79, sz - 1, ["Onderdak", "rechtdoor", "door de poort", ""], "west", "spruce", "black")
        wbord(W, sx - 1, 79, sz + 1, ["Soep", "ook rechtdoor", "", ""], "west", "spruce", "black")
        wbord(W, sx - 1, 78, sz, ["(niet klimmen,", "er is een poort)", "", ""], "west", "spruce", "black")
        # the campfire of the foot with four log seats
        kx, kz = int(cx + 4), int(cz + 6)
        N.kampvuur(W, kx, 76, kz)
        W.anker("zone10_kampvuur_voet", kx, 76, kz, 0, "kampvuur De Holle Berg (voet)")
        W.anker("zone10_voet", kx + 2, 76, kz - 2, 0, "het plein voor de poortmond")
        # a bench looking at the mountain
        for dx in range(3):
            W.zet(int(cx - 6) + dx, 76, int(cz - 9), "guhs:guh_bankje_hout[facing=south]")
        # lantern posts round the square
        for ang in range(0, 360, 60):
            r = math.radians(ang + 15)
            px, pz = int(cx + math.cos(r) * (R - .8)), int(cz + math.sin(r) * (R - .8))
            if K.gl(px + .5, pz + .5)[0] < 2:
                self.paal(px, 76, pz, 2, "spruce")
        self.imker()

    def imker(self):
        """the only bee hives of the zone: against a low dry-stone wall facing the sun, flowers in front (BOUWPLAN10 2.1, 3.3)."""
        W = self.W
        x0, z0 = 5114, -2241
        y = None
        for x in range(x0, x0 + 12):
            g = self.st(x, z0 + 3)
            y = g if y is None or (g is not None and g > y) else y
        y = int(round(y or 74))
        # level bed (fill up to y)
        for x in range(x0 - 1, x0 + 13):
            for z in range(z0, z0 + 7):
                g = self.st(x, z)
                if g is None or g > y + .1:
                    continue
                for q in range(int(math.floor(g)) - 1, y):
                    W.zet(x, q, z, "dirt" if q < y - 1 else ("grass_block[snowy=false]" if z > z0 + 2 else "coarse_dirt"))
                for q in range(y, y + 3):
                    if not W.leeg(x, q, z) and "leaves" not in W.get(x, q, z) and "log" not in W.get(x, q, z):
                        W.zet(x, q, z, None)
        for x in range(x0 - 1, x0 + 13):
            for k in range(2):
                W.zet(x, y + k, z0, "mossy_cobblestone" if K.h01(x, k, z0, 4) < .5 else "cobblestone")
            W.zet(x, y + 2, z0, "mossy_cobblestone_wall" if x % 3 else "cobblestone_wall")
        for i, x in enumerate(range(x0 + 1, x0 + 11, 2)):
            W.zet(x, y, z0 + 1, "spruce_slab[type=top,waterlogged=false]")
            W.zet(x, y + 1, z0 + 1, "beehive[facing=south,honey_level=%d]" % (i % 3 * 2))
        bloemen = ["cornflower", "poppy", "oxeye_daisy", "allium", "dandelion", "azure_bluet", "lily_of_the_valley"]
        for x in range(x0, x0 + 12):
            for z in (z0 + 4, z0 + 5):
                if K.h01(x, 9, z, 5) < .8:
                    W.zet(x, y, z, bloemen[int(K.h01(x, 2, z, 6) * len(bloemen))])
        W.zet(x0 + 11, y, z0 + 2, "barrel[facing=up,open=false]")
        W.zet(x0 + 11, y + 1, z0 + 2, "honey_block")
        W.bord(x0 + 12, y, z0 + 3, ["KORVEN", "Niet aaien.", "Wel ruiken.", ""], hout="spruce", rot=4)
        r = self.st(5128, -2231) or 72.0
        self.ramp([(5128.5, -2231.5, r), (x0 + 7.5, z0 + 3.5, float(y))], 1.2, [("dirt_path", 3), ("coarse_dirt", 1)], "spruce", alleen_omhoog=False)
        W.anker("zone10_imkerplek", x0 + 7, y, z0 + 3, 180, "imkerplek: korven tegen de zonnige zuidwand")

    # =================================================================================== the gate mouth
    def poortmond(self):
        W = self.W
        # the old Nogdieper arch round the opening: a ring of stone bricks 1-2 out of the face, a keystone with worn bowls
        def boog(b):
            q = min(abs(b) / 14.0, 1.0)
            return 76 + 34 * (1 - .5 * (1 - math.sqrt(max(0.0, 1 - q * q))))
        n = 0
        for x in range(5150, 5215):
            for z in range(-2300, -2260):
                ga, gb = K.gl(x + .5, z + .5)
                if not (3.2 <= ga <= 7.5):
                    continue
                for y in range(74, 118):
                    yy = y + .5
                    inn = abs(gb) < 14 and yy < boog(gb)
                    if inn:
                        continue
                    d = max(abs(gb) - 14, yy - boog(min(abs(gb), 14)))
                    if d <= 2.6 and y >= 76:
                        sleutel = abs(gb) <= 1.6 and yy >= boog(0)
                        if sleutel:
                            m = "chiseled_stone_bricks" if y < boog(0) + 2 else "chiseled_tuff"
                        else:
                            m = K.kies([("stone_bricks", 4), ("cracked_stone_bricks", 2), ("mossy_stone_bricks", 2), ("chiseled_stone_bricks", .3)], K.h01(x, y, z, 31))
                        W.zet(x, y, z, m)
                        n += 1
                    elif d <= 2.6 and y < 76 and ga < 4.5:
                        W.zet(x, y, z, "stone_bricks")
        self.log("arch blocks", n)
        # the worn bowls in the keystone (seen after hq05): two cauldrons under the top
        for gb in (-0.6, 0.6):
            x, z = K.gw(3.5, gb)
            W.zet(int(x), int(boog(0)) + 1, int(z), "cauldron")
        # the mat and the sign on the threshold
        for gb in (-1, 0, 1):
            x, z = K.gw(6, gb)
            W.zet(int(x), 76, int(z), "guhs:deurmat_welkom[facing=south]")
        mx, mz = K.gw(6, 0)
        W.anker("zone10_deurmat", int(mx), 76, int(mz), 0, "deurmat: WELKOM. VOETEN VEGEN. SOEP?")
        x, z = K.gw(3, -6)
        W.zet(int(x), 76, int(z), "spruce_fence")
        W.bord(int(x), 77, int(z), ["WELKOM.", "VOETEN VEGEN.", "SOEP?", ""], hout="spruce", rot=1)
        # Bertrand's sleeping bag outside the west side of the mouth
        for (ga, gb, m) in ((0, 12, "brown_carpet"), (0, 13, "brown_carpet"), (1, 13, "white_carpet"), (-1, 12, "brown_carpet")):
            x, z = K.gw(ga, gb)
            if self.st(x, z) == 76:
                W.zet(int(x), 76, int(z), m)
        bx, bz = self.vrije_plek(*K.gw(-2, 10), 76)
        W.anker("zone10_bertrand", bx, 76, bz, 0, "Bertrand, buiten bij de poort (slaapzak)")
        # Oma Dunnetje's chair in the sun, just outside the mouth on the east side
        x, z = K.gw(-3, -9)
        W.zet(int(x), 76, int(z), "white_carpet")
        x2, z2 = K.gw(-3, -10.5)
        W.zet(int(x2), 76, int(z2), "potted_orange_tulip")
        W.anker("zone10_dunnetje", int(x), 76, int(z), 0, "Oma Dunnetje, in de zon bij de poortmond")
        # wool banners on both passage walls (yellow / light blue, like the render)
        for sgn in (-1, 1):
            for ga in (29, 32):
                for gb0 in range(9, 20):
                    x, z = K.gw(ga, sgn * gb0)
                    if not W.leeg(x, 84, z):
                        for y in range(82, 89):
                            if not W.leeg(x, y, z):
                                W.zet(x, y, z, "yellow_wool" if ga == 29 else "light_blue_wool")
                        break
        # lanterns: daylight reaches ~30 in; then the first lanterns (posts on the east side, two hanging)
        for ga in (24, 31):
            x, z = K.gw(ga, -9)
            self.paal(int(x), 76, int(z), 2, "spruce")
        for ga in (27, 34):
            x, z = K.gw(ga, 0)
            self.hanglamp(int(x), int(z), 87)
        # steentje 2: a crevice in the east wall at eye height, where the daylight stops
        for gb0 in range(9, 20):
            x, z = K.gw(30, -gb0)
            x, z = int(x), int(z)
            if not W.leeg(x, 77, z):
                x2, z2 = K.gw(30, -gb0 - 1.2)
                for (a, c) in ((x, z), (int(x2), int(z2))):
                    W.zet(a, 77, c, None)
                    W.zet(a, 78, c, None)
                W.zet(x, 76, z, "stone")
                fx, fz = K.gw(30, -gb0 + 1)
                fx, fz = int(fx), int(fz)
                if (fx, fz) == (x, z):
                    fx, fz = x + 1, z
                dx, dz = x - fx, z - fz
                f = ("east" if dx > 0 else "west") if abs(dx) >= abs(dz) else ("south" if dz > 0 else "north")
                W.zet(fx, 76, fz, trap("stone_brick", f))
                W.anker("zone10_steentje_2", x, 77, z, 0, "steentje 2: spleet op ooghoogte in de poortmond (een traptree ervoor)")
                break

    # =================================================================================== the verzetsmuur (axis-aligned across the passage)
    def muur(self):
        W = self.W
        cx, cz = K.gw(37, 0)
        zm = int(round(cz))                  # body z zm, zm + 1 (outside = +z), walkway zm - 1, zm - 2 (inside, the hall)
        cx = int(round(cx))
        # the extent: from the centre to the rock on both sides
        xs = []
        for sgn in (-1, 1):
            x = cx
            while self.st(x + sgn, zm) == 76 and self.st(x + sgn, zm + 1) == 76 and abs(x - cx) < 22:
                x += sgn
            xs.append(x)
        xw, xe = xs
        self.muurx = (xw, xe, zm)
        poort = range(cx - 2, cx + 2)
        rail = self.rail_x_bij(zm)
        spoor = range(rail - 1, rail + 2)
        body = A.Mix(("hay_block[axis=y]", 2), ("barrel[facing=up,open=false]", 3), ("spruce_planks", 2), ("stripped_spruce_log[axis=x]", 3),
                     ("composter[level=0]", 1), ("cobblestone", 1), seed=41)
        for x in range(xw, xe + 1):
            if x in poort or x in spoor:
                continue
            for z in (zm, zm + 1):
                W.zet(x, 76, z, "cobblestone")
                for y in range(77, 80):
                    W.zet(x, y, z, body)
            # the top: carts and crates in a row, a parapet on the outside
            W.zet(x, 80, zm + 1, "guhs:vw_ertskar[facing=north]" if x % 4 == 0 else ("spruce_fence" if x % 2 else "barrel[facing=up,open=false]"))
        self.neem(xw, zm - 2, xe, zm + 1)
        # the gate: two posts, a beam, a sign; the rail gap gets a small arch too
        for (a, b) in ((cx - 3, cx + 2), (rail - 2, rail + 2)):
            for x in (a, b):
                for y in range(76, 82):
                    W.zet(x, y, zm, "stripped_spruce_log[axis=y]")
                    W.zet(x, y, zm + 1, "stripped_spruce_log[axis=y]")
            for x in range(a, b + 1):
                W.zet(x, 82, zm, "stripped_spruce_log[axis=x]")
                W.zet(x, 82, zm + 1, "stripped_spruce_log[axis=x]")
            W.zet(a + 1, 81, zm + 1, "spruce_trapdoor[facing=south,half=top,open=false,powered=false,waterlogged=false]")
        wbord(W, cx, 82, zm + 2, ["ONDERDAK", "", "", ""], "south", "spruce", "black")
        wbord(W, rail, 82, zm + 2, ["LORRIES", "rechts houden", "", ""], "south", "spruce", "black")
        # chalk on the outside (VERHAAL10 scene poortmond)
        wbord(W, cx - 6, 78, zm + 2, ["ONDERDAK.", "NIEMAND SLAAPT", "HIER KOUD.", ""], "south")
        wbord(W, cx - 6, 77, zm + 2, ["ook jij niet,", "BERTRAND.", "", ""], "south")
        wbord(W, cx + 5, 78, zm + 2, ["SOEP >", "", "", ""], "south")
        wbord(W, cx + 7, 77, zm + 2, ["WACHTWOORD:", "(opgegeten)", "", ""], "south")
        # the walkway on the inside, east of the gate (Dichtbij stands on it), with stairs at the east end
        for x in range(cx + 2, xe + 1):
            for z in (zm - 1, zm - 2, zm - 3):
                for y in range(76, 78):
                    W.zet(x, y, z, "stripped_spruce_log[axis=x]" if y == 76 else "spruce_planks")
                W.zet(x, 78, z, "spruce_planks")
                W.vul(x, 79, z, x, 81, z, None)
        sx = xe - 1
        for x in range(cx + 2, xe + 1):
            if x not in (sx, sx - 1):
                W.zet(x, 79, zm - 3, "spruce_fence")
        # stairs: climbing south onto the walkway at the east end (columns sx, sx - 1)
        N.trap_recht(W, sx, zm - 6, 76, "south", 3, breed=2, hout="spruce", onder="spruce_planks", zij="rechts")
        self.paal(cx + 2, 79, zm - 1, 1, "spruce")
        W.anker("zone10_dichtbij", cx + 3, 79, zm - 1, 180, "Poortwachter Dichtbij, op de muur bij het poortje")
        W.anker("zone10_verzetsmuur", cx - 1, 76, zm - 3, 180, "de verzetsmuur, binnenkant van het poortje")
        # the guard hut (Dichtbij) inside, west of the stairs
        hx, hz = xe - 8, zm - 10
        if self.vlak(hx, hz, hx + 4, hz + 4, 76):
            N.woonhuis(W, hx, hz, 76, 5, 5, stijl="onder", nok="x", verd=1, deur="north", rol="wacht", seed=3, schoorsteen=False, bloem=False)
            self.neem(hx - 1, hz - 1, hx + 5, hz + 5)
        wbord(W, cx - 5, 78, zm - 1, ["Wachtwoord", "vergeten?", "Vraag het", "Dichtbij."], "north")
        # lantern posts at the gate (inside and out)
        for (x, z) in ((cx - 4, zm + 3), (cx + 3, zm + 3), (cx - 4, zm - 3)):
            self.paal(x, 76, z, 2, "spruce")

    # =================================================================================== rails (lorrielijn)
    def rail_lijn(self):
        """the line of the lorrielijn as world points: station (gate a 15, b 10) -> along the west foot (hall b 35) -> gallery x 5234."""
        if hasattr(self, "_rl"):
            return self._rl
        g = K.GAL
        pts = [K.gw(15, 9), K.gw(37, 9), K.hw(-66, 31.5), K.hw(40, 32)]
        # to the gallery: the rail runs north on x = 5234 (3 from the gallery's west wall)
        zt = g["A"][1] + 6
        pts += [(5234.5, zt), (5234.5, g["B"][1] + 2)]
        self._rl = pts
        return pts

    def rail_x_bij(self, z):
        pts = self.rail_lijn()
        best = None
        for (x0, z0), (x1, z1) in zip(pts[:-1], pts[1:]):
            if min(z0, z1) <= z + .5 <= max(z0, z1) and z0 != z1:
                t = (z + .5 - z0) / (z1 - z0)
                best = int(math.floor(x0 + (x1 - x0) * t))
                break
        return best if best is not None else int(pts[0][0])

    def rails(self):
        W = self.W
        cellen = K.polylijn4(self.rail_lijn())
        # heights: the stand of each column (half floors -> the full block above); never up again going north (a gentle line)
        hs = []
        for (x, z) in cellen:
            s = self.st(x, z)
            if s is None:
                s = hs[-1] if hs else 76
            hs.append(int(math.ceil(s - .01)))
        for i in range(1, len(hs)):
            hs[i] = min(hs[i], hs[i - 1]) if i > len(hs) // 3 else hs[i]
            if hs[i] < hs[i - 1] - 1:
                hs[i] = hs[i - 1] - 1
        # no height change next to a curve
        n = len(cellen)

        def richting(p, q):
            dx, dz = q[0] - p[0], q[1] - p[1]
            return {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}[(dx, dz)]
        vorm = []
        for i, (x, z) in enumerate(cellen):
            r = set()
            if i > 0:
                r.add(richting(cellen[i], cellen[i - 1]))
            if i < n - 1:
                r.add(richting(cellen[i], cellen[i + 1]))
            vorm.append(r)
        for i in range(1, n):
            if hs[i] != hs[i - 1] and (len(vorm[i]) == 2 and not ({"north", "south"} == vorm[i] or {"east", "west"} == vorm[i])):
                hs[i] = hs[i - 1]
        for i in range(n - 2, -1, -1):
            if hs[i] < hs[i + 1]:
                hs[i] = hs[i + 1]
        cnt = 0
        for i, (x, z) in enumerate(cellen):
            y = hs[i]
            r = vorm[i]
            vorm_s = None
            if i < n - 1 and hs[i + 1] == y + 1:
                vorm_s = "ascending_" + richting(cellen[i], cellen[i + 1])
            elif i > 0 and hs[i - 1] == y + 1:
                vorm_s = "ascending_" + richting(cellen[i], cellen[i - 1])
            elif r in ({"north", "south"}, {"north"}, {"south"}):
                vorm_s = "north_south"
            elif r in ({"east", "west"}, {"east"}, {"west"}):
                vorm_s = "east_west"
            else:
                a = sorted(r, key=lambda q: ("north", "south", "east", "west").index(q))
                vorm_s = a[0] + "_" + a[1]
            # the bed: a sleeper block under the rail, the floor stays round it
            W.zet(x, y - 1, z, "stripped_spruce_log[axis=%s]" % ("x" if "north" in vorm_s or "south" in vorm_s else "z") if i % 2 else "coarse_dirt")
            for q in range(2, 6):
                if W.leeg(x, y - q, z) and not self.open[x - W.o[0], y - q - W.o[1], z - W.o[2]]:
                    W.zet(x, y - q, z, "stone")
                elif W.leeg(x, y - q, z):
                    W.zet(x, y - q, z, "stone")
                else:
                    break
            W.zet(x, y, z, "rail[shape=%s,waterlogged=false]" % vorm_s)
            for q in (1, 2):
                if not W.leeg(x, y + q, z) and KE.klasse(W.get(x, y + q, z)) != KE.SOLID:
                    W.zet(x, y + q, z, None)
            cnt += 1
        # buffer stop at the station end
        x0, z0 = cellen[0]
        d = (cellen[0][0] - cellen[1][0], cellen[0][1] - cellen[1][1])
        W.zet(x0 + d[0], hs[0], z0 + d[1], "hay_block[axis=y]")
        self.log("rail cells", cnt, "from", cellen[0], "to", cellen[-1], "y", hs[0], "->", hs[-1])
        self.rail_eind = (cellen[-1][0], hs[-1], cellen[-1][1])

    # =================================================================================== the lorry station (lent lorrie)
    def station(self):
        W = self.W
        pts = []
        for ga in range(17, 30):
            for gb in (10.2, 11.2, 12.2):
                x, z = K.gw(ga, gb)
                x, z = int(x), int(z)
                if self.st(x, z) == 76:
                    W.zet(x, 75, z, "polished_andesite")
                    pts.append((x, z))
        # roof: posts on the rail side, slabs to the wall
        for ga in (17, 23, 29):
            x, z = K.gw(ga, 10.3)
            x, z = int(x), int(z)
            for y in range(76, 80):
                W.zet(x, y, z, "spruce_fence")
        for ga in np.arange(16, 30.5, .5):
            for gb in np.arange(9.8, 15, .5):
                x, z = K.gw(ga, gb)
                x, z = int(x), int(z)
                if W.leeg(x, 80, z):
                    W.zet(x, 80, z, "spruce_slab[type=bottom,waterlogged=false]")
        # lorries to lend (decor), the bell, the sign
        for ga in (19, 27):
            x, z = K.gw(ga, 12.2)
            if self.st(x, z) == 76:
                W.zet(int(x), 76, int(z), "guhs:vw_ertskar[facing=east]")
        bx, bz = K.gw(23, 12.2)
        W.zet(int(bx), 76, int(bz), "bell[attachment=floor,facing=east,powered=false]")
        sx, sz = K.gw(21, 12.2)
        W.zet(int(sx), 76, int(sz), "spruce_fence")
        W.bord(int(sx), 77, int(sz), ["LORRIESTATION", "Luid de bel voor", "een leenlorrie.", "Lorrielijn > Dieptal"], hout="spruce", rot=12)
        lx, lz = self.vrije_plek(*K.gw(23, 10.6), 76, 3)
        W.anker("zone10_lorrie_start", lx, 76, lz, 90, "lorriestation bij de poortmond (bel = leenlorrie, Knarretje)")
        hx, hz = K.gw(25, 11)
        W.zet(int(hx), 79, int(hz), HANG)

    # =================================================================================== the plaza
    def plein(self):
        W = self.W
        cx, cz = K.hw(-6, -2)
        cx, cz = int(cx), int(cz)
        self.pleinc = (cx, cz)
        R = 15.5
        for x in range(cx - 16, cx + 17):
            for z in range(cz - 16, cz + 17):
                d = math.hypot(x - cx, z - cz)
                if d > R or self.st(x, z) != 76:
                    continue
                ang = (math.degrees(math.atan2(z - cz, x - cx)) + 360) % 360
                if d < 3.2:
                    m = "cobblestone"
                elif d > R - 1.6:
                    m = "stone_bricks"
                elif int(d) % 4 == 0:
                    m = "bricks"
                else:
                    m = ("packed_mud", "polished_granite", "mud_bricks", "packed_mud")[int(ang / 22.5) % 4]
                W.zet(x, 75, z, m)
        N.kampvuur(W, cx, 76, cz)
        W.anker("zone10_kampvuur_onderdak", cx, 76, cz, 0, "kampvuur op het plein van Onderdak (hq01 doel 2)")
        W.anker("zone10_onderdak", cx + 2, 76, cz + 4, 180, "het plein van Onderdak (hub, terugkeer)")
        # benches round the fire (spruce stairs facing out = seat looking in)
        for ang in range(0, 360, 45):
            r = math.radians(ang + 22.5)
            x, z = int(round(cx + math.cos(r) * 7)), int(round(cz + math.sin(r) * 7))
            dx, dz = cx - x, cz - z
            f = ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")
            W.zet(x, 76, z, trap("spruce", TEGEN[f]))
        # posts round the plaza
        for ang in range(0, 360, 40):
            r = math.radians(ang + 10)
            x, z = int(round(cx + math.cos(r) * (R - .6))), int(round(cz + math.sin(r) * (R - .6)))
            if self.st(x, z) == 76 and W.leeg(x, 76, z):
                self.paal(x, 76, z, 2, "dark_oak")
        self.neem(cx - 3, cz - 3, cx + 3, cz + 3)

    # =================================================================================== buildings
    def gebouwen(self):
        W = self.W
        # De Soepketel: open kitchen with the giant kettle, west of the plaza
        kx, kz = K.hw(6, 24)
        kx, kz = int(kx), int(kz)
        self.soepketel(kx, kz)
        # het Breihuis (Kommandant Knus): north-east of the plaza, door to the west (the street)
        bx, bz = K.hw(26, -12)
        bx, bz = int(bx) - 6, int(bz) - 5
        if self.vlak(bx - 1, bz - 1, bx + 13, bz + 11, 76):
            pass
        uit = N.woonhuis(W, bx, bz, 76, 13, 11, stijl="onder2", nok="z", verd=2, deur="west", rol="woon", seed=11, kleur="red", h=4)
        self.neem(bx - 2, bz - 2, bx + 14, bz + 12)
        self.breihuis_binnen(bx, bz, uit)
        # Het Onderdekentje (Waardin Wolsok): east of the street between the gate and the plaza, door to the west
        hx, hz = K.hw(-32, -16)
        hx, hz = int(hx) - 5, int(hz) - 4
        self.vlak(hx - 1, hz - 1, hx + 11, hz + 9, 76)
        uit = N.woonhuis(W, hx, hz, 76, 11, 9, stijl="onder", nok="z", verd=2, deur="west", rol="herberg", seed=21, kleur="orange", h=4)
        self.neem(hx - 2, hz - 2, hx + 12, hz + 10)
        wbord(W, uit[0], 78, uit[2] + 2, ["HET", "ONDERDEKENTJE", "herberg", ""], "west", "spruce", "black")
        W.anker("zone10_herberg", uit[0], 76, uit[2], 90, "herberg Het Onderdekentje (deur)")
        W.anker("zone10_wolsok", uit[0] + 3, 76, uit[2], 90, "Waardin Wolsok, binnen achter de deur")
        # the post (Wisselpost) and the bank (Kluisje): west of the street, doors to the east
        px, pz = K.hw(-46, 22)
        px, pz = int(px) - 3, int(pz) - 3
        self.vlak(px, pz, px + 6, pz + 5, 76)
        uit = N.woonhuis(W, px, pz, 76, 7, 6, stijl="onder3", nok="x", verd=1, deur="east", rol="woon", seed=31, kleur="yellow", h=4)
        self.neem(px - 1, pz - 1, px + 7, pz + 6)
        wbord(W, uit[0], 79, uit[2] + 1, ["POST", "ook voor", "onder de grond", ""], "east", "spruce", "black")
        W.zet(uit[0] + 1, 76, uit[2] - 2, "guhs:vw_postzuil[aan=true,facing=east]")
        W.anker("zone10_post", uit[0], 76, uit[2], 270, "het postkantoortje (deur)")
        W.anker("zone10_wisselpost", uit[0] + 1, 76, uit[2] + 1, 270, "Postguh Wisselpost, bij de postzuil")
        bkx, bkz = K.hw(-32, 23)
        bkx, bkz = int(bkx) - 3, int(bkz) - 3
        self.vlak(bkx, bkz, bkx + 6, bkz + 5, 76)
        uit = N.woonhuis(W, bkx, bkz, 76, 7, 6, stijl="onder3", nok="x", verd=1, deur="east", rol="bank", seed=41, kleur="yellow", h=4)
        self.neem(bkx - 1, bkz - 1, bkx + 7, bkz + 6)
        wbord(W, uit[0], 79, uit[2] + 1, ["BANK", "uw geld ligt", "onder een berg", ""], "east", "spruce", "black")
        ix, iz = uit[0] - 2, uit[2]
        W.zet(ix - 1, 76, iz, "iron_block")
        W.zet(ix - 1, 77, iz, "lever[face=wall,facing=east,powered=false]")
        W.anker("zone10_bank", ix, 76, iz, 270, "Bankier Kluisje, op zijn kluis")
        # Kwartiermeester Kraantje: a little kiosk near the gate (to the Knuffelkwartier)
        qx, qz = K.hw(-62, 20)
        qx, qz = int(qx), int(qz)
        self.kiosk(qx, qz)
        # the market (Breiwol and three more stalls) on the south-east side of the plaza
        stalls = [(-18, -20, 2), (-10, -24, 0), (-24, -10, 1), (-2, -22, 3)]
        for i, (a, b, w) in enumerate(stalls):
            sx, sz = K.hw(a, b)
            sx, sz = int(sx) - 2, int(sz) - 1
            if not self.vlak(sx - 1, sz - 1, sx + 4, sz + 3, 76):
                continue
            RF.kraam(W, sx, 76, sz, kl=(("red", "white"), ("yellow", "orange"), ("light_blue", "white"), ("lime", "white"))[i], facing="south", waar=w)
            self.neem(sx - 1, sz - 1, sx + 4, sz + 3)
            if i == 0:
                W.anker("zone10_marktkraam", sx + 1, 76, sz + 3, 180, "marktkraampje van Kramer Breiwol (wol en lampjes)")
                W.anker("zone10_kramer", sx - 1, 76, sz + 1, 90, "Kramer Breiwol, naast zijn kraam")
                for (dx, dz) in ((0, 0), (3, 0)):
                    W.zet(sx + dx, 79, sz + dz - 1, HANG) if W.leeg(sx + dx, 79, sz + dz - 1) else None
        # the smithy corner (leermeester smeden) next to the market
        sx, sz = K.hw(-26, -30)
        sx, sz = int(sx), int(sz)
        self.smidhoek(sx, sz)
        # the council ring (De Raad) east of the plaza
        rx, rz = K.hw(10, -28)
        self.raad(int(rx), int(rz))

    def huisjes(self):
        """small houses of the resistance round the town (one floor, warm roofs), wherever the floor is free and flat."""
        W = self.W
        rl = K.polylijn4(self.rail_lijn())
        rail = np.array(rl, float)
        st = np.array(self.straat, float)
        kand = [(a, b) for a in range(-50, 66, 9) for b in (-30, -21, 12, 20, 26)] + [(a, b) for a in range(30, 70, 9) for b in (-14, 2)]
        stijlen = ["onder", "onder2", "onder3"]
        n = 0
        for i, (a, b) in enumerate(kand):
            w, d = 5 + i % 3, 5 + (i // 3) % 2
            cx, cz = K.hw(a, b)
            x0, z0 = int(cx) - w // 2, int(cz) - d // 2
            x1, z1 = x0 + w - 1, z0 + d - 1
            i0, k0 = x0 - 2 - W.o[0], z0 - 2 - W.o[2]
            if self.bezet[i0:i0 + w + 4, k0:k0 + d + 4].any():
                continue
            if any(self.st(x, z) != 76 for x in range(x0 - 1, x1 + 2) for z in range(z0 - 1, z1 + 2)):
                continue
            mx, mz = (x0 + x1) / 2, (z0 + z1) / 2
            if np.min(np.hypot(rail[:, 0] - mx, rail[:, 1] - mz)) < max(w, d) / 2 + 3:
                continue
            dmin, best = 1e9, None
            for (p0, p1) in zip(st[:-1], st[1:]):
                dd, t = K.V.lijnstuk(np.array(mx), np.array(mz), tuple(p0), tuple(p1))
                if float(dd) < dmin:
                    dmin = float(dd)
                    best = p0 + (p1 - p0) * float(t)
            if dmin < max(w, d) / 2 + 4.5:
                continue
            if math.hypot(mx - 5217, mz + 2361) < 10:
                continue
            dx, dz = best[0] - mx, best[1] - mz
            deur = ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")
            N.woonhuis(W, x0, z0, 76, w, d, stijl=stijlen[i % 3], nok="x" if w >= d else "z", verd=1, deur=deur, rol="woon", seed=60 + i,
                       kleur=WOL[i % len(WOL)], h=4)
            self.neem(x0 - 2, z0 - 2, x1 + 2, z1 + 2)
            n += 1
        self.log("houses", n)

    def soepketel(self, kx, kz):
        """De Soepketel: a roof on posts over the giant kettle (r 2.5) on three fires, two long tables towards the plaza."""
        W = self.W
        self.vlak(kx - 5, kz - 4, kx + 5, kz + 4, 76)
        for x in range(kx - 5, kx + 6):
            for z in range(kz - 4, kz + 5):
                W.zet(x, 75, z, "bricks" if (x + z) % 2 else "polished_granite")
        # the kettle
        for x in range(kx - 3, kx + 4):
            for z in range(kz - 3, kz + 4):
                d = math.hypot(x - kx, z - kz)
                if d <= 2.6:
                    W.zet(x, 76, z, "bricks")
                    for y in (77, 78, 79):
                        W.zet(x, y, z, "polished_blackstone_bricks" if d > 1.6 else ("orange_terracotta" if y == 78 else ("polished_blackstone_bricks" if y == 77 else None)))
        for (dx, dz) in ((3, 0), (-3, 0), (0, 3)):
            W.zet(kx + dx, 76, kz + dz, VUUR)
        for y in (79, 80, 81):
            W.zet(kx, y, kz, "spruce_fence")
        W.zet(kx, 82, kz, "stripped_spruce_log[axis=x]")
        W.zet(kx + 1, 82, kz, "spruce_trapdoor[facing=east,half=top,open=false,powered=false,waterlogged=false]")
        # posts and roof (open at the kettle for the steam)
        for (x, z) in ((kx - 5, kz - 4), (kx + 5, kz - 4), (kx - 5, kz + 4), (kx + 5, kz + 4), (kx, kz + 4), (kx, kz - 4)):
            for y in range(76, 83):
                W.zet(x, y, z, "stripped_spruce_log[axis=y]")
        for x in range(kx - 6, kx + 7):
            for z in range(kz - 5, kz + 6):
                if math.hypot(x - kx, z - kz) < 2.5:
                    continue
                edge = x in (kx - 6, kx + 6) or z in (kz - 5, kz + 5)
                W.zet(x, 83, z, "guhs:dakpan_kersrood_plaat[type=bottom]" if edge else "guhs:dakpan_kersrood")
        for (x, z) in ((kx - 4, kz - 3), (kx + 4, kz + 3), (kx - 4, kz + 3), (kx + 4, kz - 3)):
            W.zet(x, 82, z, HANG)
        # the cook's counter and stores along the back (west)
        for z in range(kz - 3, kz + 4):
            if z == kz:
                continue
            W.zet(kx - 5, 76, z, ("smoker[facing=east,lit=true]", "barrel[facing=up,open=false]", "crafting_table", "barrel[facing=up,open=false]")[z % 4])
        W.zet(kx - 4, 77, kz - 3, "candle[candles=3,lit=true,waterlogged=false]") if W.leeg(kx - 4, 77, kz - 3) else None
        # the soup bell
        W.zet(kx + 5, 83, kz - 4, "bell[attachment=floor,facing=east,powered=false]")
        wbord(W, kx + 6, 80, kz, ["DE SOEPKETEL", "Wie binnenkomt,", "krijgt soep.", "Linksom roeren."], "east", "spruce", "black")
        self.neem(kx - 6, kz - 5, kx + 6, kz + 5)
        W.anker("zone10_soepkeuken", kx + 4, 76, kz + 1, 90, "De Soepketel (Kokkin Kolenpan)")
        W.anker("zone10_kolenpan", kx + 3, 76, kz - 2, 90, "Kokkin Kolenpan, aan de ketel")
        W.anker("zone10_ketel", kx - 3, 76, kz + 2, 90, "de reuzenketel: linksom roeren (on2)")
        W.anker("zone10_leermeester_koken", kx - 2, 76, kz - 3, 90, "leermeester koken, bij de ketel")
        # the long tables (two rows) between the kitchen and the plaza
        for dz in (-3, 2):
            N.tafel(W, kx + 8, 76, kz + dz, n=7, as_="x", hout="spruce", stoelen=True, dek=("candle[candles=2,lit=true,waterlogged=false]", None, "cake[bites=1]", None))
        self.neem(kx + 7, kz - 5, kx + 15, kz + 4)

    def breihuis_binnen(self, bx, bz, uit):
        """the Breihuis: wool balls, maps on the wall (plain white banners), a rocking chair; Knus by the big table."""
        W = self.W
        x1, z1, x2, z2 = bx + 1, bz + 1, bx + 11, bz + 9
        for z in range(z1 + 1, z2):
            if W.leeg(x2, 77, z) and W.leeg(x2, 78, z):
                W.zet(x2, 78, z, "white_wall_banner[facing=west]")
        for i, z in enumerate(range(z1, z2 + 1, 2)):
            if W.leeg(x2, 76, z):
                W.zet(x2, 76, z, WOL[i % len(WOL)] + "_wool")
        if W.leeg(x2 - 1, 76, z1):
            W.zet(x2 - 1, 76, z1, "oak_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]")
        wbord(W, uit[0], 78, uit[2] + 2, ["HET BREIHUIS", "Kommandant Knus", "(kloppen mag,", "breien moet)"], "west", "spruce", "black")
        W.anker("zone10_breihuis", uit[0], 76, uit[2], 90, "het Breihuis (deur)")
        W.anker("zone10_knus", uit[0] + 3, 76, uit[2], 270, "Kommandant Knus, binnen in de breizaal")

    def kiosk(self, qx, qz):
        W = self.W
        self.vlak(qx - 2, qz - 2, qx + 2, qz + 2, 76)
        for x in range(qx - 2, qx + 3):
            for z in range(qz - 2, qz + 3):
                if x in (qx - 2, qx + 2) and z in (qz - 2, qz + 2):
                    for y in range(76, 80):
                        W.zet(x, y, z, "stripped_dark_oak_log[axis=y]")
                W.zet(x, 80, z, "guhs:dakpan_hemelsblauw_plaat[type=bottom]" if x in (qx - 2, qx + 2) or z in (qz - 2, qz + 2) else "guhs:dakpan_hemelsblauw")
        for x in range(qx - 1, qx + 2):
            W.zet(x, 76, qz + 2, "dark_oak_planks")
        W.zet(qx + 1, 77, qz + 2, "cartography_table") if False else None
        W.zet(qx - 1, 77, qz + 2, "flower_pot")
        W.zet(qx, 79, qz, HANG)
        wbord(W, qx, 78, qz + 3, ["KWARTIERMEESTER", "Een knipoog", "en je bent", "thuis."], "south", "spruce", "black")
        self.neem(qx - 2, qz - 2, qx + 2, qz + 3)
        W.anker("zone10_kwartiermeester", qx, 76, qz, 180, "Kwartiermeester Kraantje, in zijn kiosk")

    def smidhoek(self, sx, sz):
        W = self.W
        if not self.vlak(sx - 2, sz - 2, sx + 3, sz + 2, 76):
            return
        for (dx, dz, b) in ((-2, -2, "blast_furnace[facing=south,lit=true]"), (-1, -2, "smithing_table"), (0, -2, "anvil[facing=east]"),
                            (1, -2, "grindstone[face=floor,facing=east]"), (2, -2, "barrel[facing=up,open=false]"), (3, -2, "water_cauldron[level=3]")):
            W.zet(sx + dx, 76, sz + dz, b)
        for x in (sx - 2, sx + 3):
            for y in range(76, 80):
                W.zet(x, y, sz + 1, "stripped_spruce_log[axis=y]")
        for x in range(sx - 3, sx + 5):
            for z in range(sz - 3, sz + 2):
                W.zet(x, 80, z, "spruce_slab[type=bottom,waterlogged=false]")
        W.zet(sx, 79, sz - 1, HANG)
        self.neem(sx - 3, sz - 3, sx + 4, sz + 1)
        W.anker("zone10_leermeester_smeden", sx, 76, sz, 0, "leermeester smeden, smidshoek bij de markt")

    def raad(self, rx, rz):
        """De Raad: a round table under a wool canopy, eight stools."""
        W = self.W
        if not self.vlak(rx - 4, rz - 4, rx + 4, rz + 4, 76):
            return
        for x in range(rx - 4, rx + 5):
            for z in range(rz - 4, rz + 5):
                d = math.hypot(x - rx, z - rz)
                if d <= 1.6:
                    W.zet(x, 76, z, "spruce_slab[type=top,waterlogged=false]" if d > .5 else "spruce_fence")
                    if d <= .5:
                        W.zet(x, 77, z, "candle[candles=4,lit=true,waterlogged=false]")
                elif d <= 2.8 and (x + z) % 2 == 0:
                    dx, dz = rx - x, rz - z
                    f = ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")
                    W.zet(x, 76, z, trap("spruce", TEGEN[f]))
                if d <= 4.3:
                    W.zet(x, 81, z, ("red_wool", "yellow_wool")[int((math.degrees(math.atan2(z - rz, x - rx)) + 360) / 45) % 2])
        for (dx, dz) in ((-3, -3), (3, -3), (-3, 3), (3, 3)):
            for y in range(76, 81):
                W.zet(rx + dx, y, rz + dz, "dark_oak_fence")
        W.zet(rx, 80, rz, HANG)
        W.bord(rx + 4, 76, rz, ["DE RAAD", "Wie praat,", "breit mee.", ""], hout="spruce", rot=12)
        self.neem(rx - 4, rz - 4, rx + 4, rz + 4)

    # =================================================================================== De Vluchthoek (refugees, by the gallery)
    def vluchthoek(self):
        W = self.W
        cx, cz = K.hw(58, -6)
        cx, cz = int(cx), int(cz)
        self.vlak(cx - 10, cz - 8, cx + 10, cz + 8, 76)
        W.anker("zone10_vluchthoek", cx, 76, cz, 180, "De Vluchthoek: tenten en stapelbedden bij de oostgalerij")
        # tents (pup tents of tent cloth), in two rows
        kleuren = ["rood", "geel", "blauw", "groen", "creme"]
        for i, (dx, dz) in enumerate(((-8, -6), (-2, -6), (4, -6), (-8, 4), (4, 4))):
            self.tentje(cx + dx, cz + dz, 76, 4, kleuren[i % len(kleuren)])
        # bunks along the north edge, a blanket line, the board with names
        beds = []
        for i, dx in enumerate((-6, -4, -2)):
            x, z = cx + dx, cz - 1
            W.zet(x, 76, z, "guhs:stapelbedje[facing=south,half=lower]")
            W.zet(x, 77, z, "guhs:stapelbedje[facing=south,half=upper]")
            beds.append((x, z + 1))
        for n, (x, z) in enumerate(beds, 1):
            W.anker(f"zone10_bed_{n}", x, 76, z, 0, f"stapelbed {n} in De Vluchthoek (dekens, hq01)")
        W.anker("zone10_steentje_1", beds[1][0] + 1, 76, beds[1][1] - 1, 0, "steentje 1: onder een stapelbed in De Vluchthoek")
        for x in range(cx - 7, cx):
            W.zet(x, 76, cz + 1, "white_carpet" if x % 2 else "light_gray_carpet")
        # the board: who is still coming
        bx, bz = cx + 1, cz - 2
        for x in (bx, bx + 3):
            for y in range(76, 79):
                W.zet(x, y, bz, "spruce_fence")
        for x in range(bx, bx + 4):
            W.zet(x, 79, bz, "spruce_planks")
            W.zet(x, 78, bz, "spruce_planks") if x not in (bx, bx + 3) else None
        wbord(W, bx + 1, 78, bz + 1, ["WIE ER NOG KOMT", "Opa Gruis", "Tante Rap (2x)", "de Sokjes"], "south", "spruce", "black")
        wbord(W, bx + 2, 78, bz + 1, ["Mientje?", "Klein Pluk", "iedereen.", ""], "south", "spruce", "black")
        W.anker("zone10_moos", cx + 3, 76, cz, 180, "Mager Moos, in De Vluchthoek")
        W.anker("zone10_pikkie", cx - 3, 76, cz + 1, 180, "Pikkie, in een rolletje deken")
        # light: lanterns on posts
        for (dx, dz) in ((-10, 0), (8, 0), (0, 7)):
            self.paal(cx + dx, 76, cz + dz, 2, "spruce")
        self.neem(cx - 10, cz - 8, cx + 10, cz + 8)

    def tentje(self, x, z, y, n, kleur):
        """pup tent along x: 5 wide in z, 3 high, open at both ends."""
        W = self.W
        G = "guhs:campingmarkt_tentdoek_" + kleur
        for i in range(n):
            xx = x + i
            if self.st(xx, z) != y:
                continue
            W.zet(xx, y, z - 2, G + "_trap[facing=south,half=bottom,shape=straight]")
            W.zet(xx, y, z + 2, G + "_trap[facing=north,half=bottom,shape=straight]")
            W.zet(xx, y + 1, z - 1, G + "_trap[facing=south,half=bottom,shape=straight]")
            W.zet(xx, y + 1, z + 1, G + "_trap[facing=north,half=bottom,shape=straight]")
            W.zet(xx, y, z - 1, G)
            W.zet(xx, y, z + 1, G)
            W.zet(xx, y + 2, z, G + "_plaat[type=bottom]")
            W.zet(xx, y, z, ("white_carpet", "orange_carpet", "light_blue_carpet")[i % 3])

    # =================================================================================== the two rock pillars of the render
    def pilaren(self):
        W = self.W
        rots = K.rots_mix()
        for (a, b, r) in ((-46, -36, 6.5), (40, -36, 6.0)):
            cx, cz = K.hw(a, b)
            v = self.st(cx, cz)
            if v is None:
                continue
            c = self.plafond(int(cx), int(v), int(cz), 90)
            if c is None:
                continue
            v = int(v)
            hh = c - v + 2
            for k in range(hh):
                y = v - 1 + k
                q = k / max(hh - 1, 1)
                rr = r * (1 + 1.1 * (1 - math.sin(math.pi * q)) ** 2) * (1 + .06 * math.sin(k * .7 + a))
                for x in range(int(cx - rr - 1), int(cx + rr + 2)):
                    for z in range(int(cz - rr - 1), int(cz + rr + 2)):
                        if math.hypot(x + .5 - cx, z + .5 - cz) <= rr and W.leeg(x, y, z):
                            W.zet(x, y, z, rots)
            self.neem(cx - r * 2, cz - r * 2, cx + r * 2, cz + r * 2)
            # a ring of lanterns round the foot, a bench
            for ang in range(0, 360, 90):
                rd = math.radians(ang + 45)
                x, z = int(cx + math.cos(rd) * (r * 2.1 + 1.5)), int(cz + math.sin(rd) * (r * 2.1 + 1.5))
                if self.st(x, z) == 76 and W.leeg(x, 76, z) and W.leeg(x, 77, z):
                    self.paal(x, 76, z, 2, "spruce")

    # =================================================================================== the side terraces
    def riser(self, z, x_van, uit, L):
        """walking from x_van outward (uit = -1 west, +1 east) on row z: the first column whose stand is above L (the riser of L + 4)."""
        x = x_van
        gezien = False
        for _ in range(80):
            s = self.st(x, z)
            if s == L:
                gezien = True
            elif gezien and s is not None and s > L:
                return x
            elif gezien and (s is None or s < L):
                return None
            x += uit
        return None

    def terrassen(self):
        W = self.W
        n_trap = n_hol = 0
        # stairs (flights of four up the 4-high risers, 2 wide): (side +1 west / -1 east, preferred a, from level)
        trappen = [(+1, -24, 76), (+1, -12, 80), (+1, 0, 84), (+1, 10, 88),
                   (-1, -20, 76), (-1, -8, 80), (-1, 4, 84), (-1, 14, 88), (-1, -54, 76), (-1, 30, 76), (-1, 40, 80)]
        self.trapcellen = []
        self.trapzone = set()
        for (s, a0, L) in trappen:
            for da in (0, 2, -2, 4, -4, 6, -6, 8, -8, 10, -10, 12, -12, 14, -14, 16, -16, 20, -20):
                if self.trap(s, a0 + da, L):
                    n_trap += 1
                    break
            else:
                self.log("  no place for stairs", s, a0, L)
        # rooms cut into the risers (round doors)
        holen = [(+1, -36, 80), (+1, 2, 80), (+1, -22, 84), (+1, 16, 84), (+1, -8, 88),
                 (-1, -32, 80), (-1, 8, 80), (-1, -16, 84), (-1, 22, 84), (-1, -2, 88), (-1, 24, 88)]
        self.kamers = []
        for i, (s, a0, L) in enumerate(holen):
            for da in (0, 2, -2, 4, -4, 6, -6, 8, -8, 10, -10):
                if self.holwoning(s, a0 + da, L, i):
                    n_hol += 1
                    break
            else:
                self.log("  no place for a room", s, a0, L)
        # boardwalks along every terrace (3 wide, out over the lower terrace where the rock is narrow, railing on the hall side)
        for side in (+1, -1):
            for L in (80, 84, 88, 92):
                self.loopplank(side, L)
        # washing lines along the terrace edges (posts at the lip, the line three above the floor)
        n_was = 0
        for (s, a0, a1, L) in ((+1, -34, -22, 80), (+1, -8, 6, 84), (-1, -30, -16, 80), (-1, -2, 12, 84), (+1, 12, 24, 80), (-1, 16, 28, 80)):
            if self.waslijn(s, a0, a1, L):
                n_was += 1
        self.log("terraces: stairs", n_trap, "rooms", n_hol, "washing lines", n_was)

    def trap(self, s, a, L):
        """a flight of 4 stairs (2 wide) from terrace L up to L + 4, climbing outward; it may start p cells out on the lower floor
        (built up from the floor) so it also fits where the upper terrace is narrow."""
        W = self.W
        x0, z0 = K.hw(a, 0)
        z = int(z0)
        uit = -1 if s > 0 else 1
        r1, r2 = self.riser(z, int(x0), uit, L), self.riser(z + 1, int(x0), uit, L)
        if r1 is None or r2 is None or abs(r1 - r2) > 1:
            return False
        xr = min(r1, r2) if uit > 0 else max(r1, r2)
        f = "west" if uit < 0 else "east"
        for p in (0, 1, 2, 3):
            xs = xr - uit * p                           # first stair
            goed = True
            for zz in (z, z + 1):
                if self.st(xs + uit * 4, zz) != L + 4:
                    goed = False
                for k in range(-3, 0):                  # room to walk onto the first step
                    if self.st(xs + uit * k, zz) != L:
                        goed = False
                    for q in range(L, L + 3):
                        g = W.get(xs + uit * k, q, zz)
                        if g != "minecraft:air" and "rail" not in g:
                            goed = False
                for k in range(5):
                    c = self.plafond(xs + uit * k, max(L + k, L + 3), zz, 8)
                    if c is not None and c < L + k + 4:
                        goed = False
                    for q in range(L, L + 4):           # the steps on the lower floor: nothing built there
                        g = W.get(xs + uit * k, q, zz)
                        if k < p and g != "minecraft:air":
                            goed = False
            for zz in (z - 1, z + 2):
                for k in range(-1, 5):
                    for q in range(L, L + 6):
                        g = W.get(xs + uit * k, q, zz)
                        if "rail" in g or (g != "minecraft:air" and self.open[xs + uit * k - W.o[0], q - W.o[1], zz - W.o[2]] and KE.klasse(g) != KE.SOLID):
                            goed = False
            if goed:
                break
        else:
            return False
        for k in range(4):
            for zz in (z, z + 1):
                xx = xs + uit * k
                W.zet(xx, L + k, zz, trap("stone_brick", f))
                for y in range(L + k + 1, L + k + 4):
                    W.zet(xx, y, zz, None)
                for y in range(L - 1, L + k):
                    W.zet(xx, y, zz, "stone_bricks")
            if k < p:                                   # a low side wall along the built part
                for zz in (z - 1, z + 2):
                    for y in range(L, L + k):
                        W.zet(xs + uit * k, y, zz, "stone_bricks")
        self.trapcellen.append((xs, z, L))
        for k in range(-2, 6):
            for zz in range(z - 2, z + 4):
                self.trapzone.add((xs + uit * k, zz))
        self.log(f"  stairs {'west' if s > 0 else 'east'} {L}->{L + 4} at a {a}: ({xs}, {L}, {z}) p {p}")
        return True

    def loopplank(self, s, L):
        """a plank walk at stand L along terrace L of side s: the rock band is narrow and wobbly, so the walk is 3 wide along a line
        (b just inside the band), built out over the lower terrace on posts where needed, with a fence on its hall side."""
        W = self.W
        # the real inner edge of terrace L per a (the land's gate passage cut the west side deeper than the formula)
        rand = {}
        for a in range(-84, 85):
            for b in np.arange(20, 62, .5):
                g = self.st(*K.hw(a, s * b))
                if g is not None and g >= L:
                    if g == L:
                        rand[a] = b
                    break
        if not rand:
            return
        ks = sorted(rand)
        glad = {a: float(np.median([rand[q] for q in ks if abs(q - a) <= 3])) for a in ks}
        cel = {}
        for a in np.arange(ks[0], ks[-1] + .5, .5):
            ai = int(round(a))
            if ai not in glad:
                continue
            bc = glad[ai] + .6
            x, z = K.hw(a, s * bc)
            for dx in range(-2, 3):
                for dz in range(-2, 3):
                    q = (int(math.floor(x)) + dx, int(math.floor(z)) + dz)
                    xa, za = K.hl(q[0] + .5, q[1] + .5)
                    bq = glad.get(int(round(xa)))
                    if bq is not None and abs(abs(za) - (bq + .6)) <= 1.55:
                        cel[q] = xa
        n = 0
        deck = set()
        for (x, z), a in cel.items():
            if not self.M[x - W.o[0], z - W.o[2]] or (x, z) in self.trapzone:
                continue
            g = self.st(x, z)
            if g is None or g > L or g < L - 9:
                continue
            c = self.plafond(x, L, z, 6)
            if c is not None and c < L + 3:
                continue
            if any(not W.leeg(x, y, z) for y in (L, L + 1)):
                continue
            W.zet(x, L - 1, z, "spruce_planks" if g < L else K.kies([("spruce_planks", 3), ("coarse_dirt", 1)], K.h01(x, 2, z, 51)))
            if g < L - 2.5 and (x * 3 + z * 7) % 3 == 0 and W.leeg(x, L - 2, z):
                W.zet(x, L - 2, z, "spruce_stairs[facing=%s,half=top,shape=straight,waterlogged=false]" % ("west" if s > 0 else "east"))
            deck.add((x, z))
            n += 1
        self.plankcellen = getattr(self, "plankcellen", set()) | deck
        # the railing: deck cells over the lower terrace whose hall-side neighbour (x + s) is not deck and lower
        nr = 0
        for (x, z) in sorted(deck, key=lambda q: (q[1], q[0])):
            if self.st(x, z) >= L:
                continue
            q = (x + s, z)
            gq = self.st(*q)
            if q not in deck and (gq is None or gq < L) and (q not in self.trapzone):
                W.zet(x, L, z, "spruce_fence")
                nr += 1
                if nr % 7 == 0 and W.leeg(x, L + 1, z) and W.leeg(x, L + 2, z):
                    W.zet(x, L + 1, z, STAAN)
        self.log(f"  boardwalk {'west' if s > 0 else 'east'} {L}: {n} cells")

    def holwoning(self, s, a, L, i):
        """a room cut into the riser above terrace L: round door (logs, upside-down stairs), a window, bed, barrel, lantern."""
        W = self.W
        x0, z0 = K.hw(a, 0)
        z = int(z0)
        uit = -1 if s > 0 else 1
        xr = self.riser(z, int(x0), uit, L)
        if xr is None:
            return False
        f = "west" if uit < 0 else "east"
        # the room: 6 deep, 5 wide (z - 2 .. z + 2), 3 high; all of it must be rock or hollow (never open air)
        cel = [(xr + uit * k, y, zz) for k in range(1, 7) for y in range(L, L + 3) for zz in range(z - 2, z + 3)]
        for (x, y, zz) in cel:
            if self.open[x - W.o[0], y - W.o[1], zz - W.o[2]] and W.leeg(x, y, zz):
                return False
            if not W.leeg(x, y, zz) and self.W.raak[x - W.o[0], y - W.o[1], zz - W.o[2]]:
                return False                            # (another room or stairs already there)
        if any(not W.leeg(xr - uit, L + q, z) for q in (0, 1)) or self.st(xr - uit, z) != L:
            return False
        if any(self.st(xr, zz) is None or self.st(xr, zz) <= L for zz in (z - 1, z, z + 1)):
            return False
        if any((xr + uit * k, zz) in self.trapzone for k in range(-2, 7) for zz in range(z - 2, z + 3)):
            return False
        for (x, y, zz) in cel:
            W.zet(x, y, zz, None)
        for k in range(1, 7):
            for zz in range(z - 2, z + 3):
                W.zet(xr + uit * k, L - 1, zz, "spruce_planks")
        # the door in the riser face, a round frame
        W.zet(xr, L, z, "spruce_door[facing=%s,half=lower,hinge=left,open=false,powered=false]" % f)
        W.zet(xr, L + 1, z, "spruce_door[facing=%s,half=upper,hinge=left,open=false,powered=false]" % f)
        W.zet(xr, L - 1, z, "spruce_planks")
        for zz in (z - 1, z + 1):
            W.zet(xr, L, zz, "stripped_spruce_log[axis=y]")
            W.zet(xr, L + 1, zz, "stripped_spruce_log[axis=y]")
        W.zet(xr, L + 2, z, "stripped_spruce_log[axis=z]")
        W.zet(xr, L + 2, z - 1, "spruce_stairs[facing=south,half=top,shape=straight,waterlogged=false]")
        W.zet(xr, L + 2, z + 1, "spruce_stairs[facing=north,half=top,shape=straight,waterlogged=false]")
        W.zet(xr, L + 1, z + 2, "yellow_stained_glass")
        W.zet(xr, L + 2, z - 2, "shroomlight")
        # inside
        bk = xr + uit * 6
        N.bed(W, bk - uit, L, z + 1, f, WOL[i % len(WOL)])
        W.zet(bk, L, z - 2, "barrel[facing=up,open=false]")
        W.zet(bk, L + 1, z - 2, "candle[candles=2,lit=true,waterlogged=false]")
        W.zet(xr + uit * 2, L, z - 2, "crafting_table" if i % 2 else "loom[facing=%s]" % TEGEN[f])
        W.zet(xr + uit * 3, L + 2, z, HANG)
        for k in range(2, 5):
            W.zet(xr + uit * k, L, z, (WOL[(i + k) % len(WOL)]) + "_carpet")
        self.kamers.append((xr, L, z, uit))
        self.log(f"  room {'west' if s > 0 else 'east'} terrace {L} at a {a}: door ({xr}, {L}, {z})")
        return True

    def waslijn(self, s, a0, a1, L):
        """posts at the lip of terrace L (the hall side), a line of vw_waslijn three above the floor between them."""
        W = self.W
        pts = []
        for a in (a0, a1):
            x0, z0 = K.hw(a, 0)
            z = int(z0)
            uit = -1 if s > 0 else 1
            x = int(x0)
            lip = None
            for _ in range(80):
                if self.st(x, z) == L:
                    lip = x
                    break
                x += uit
            if lip is None:
                return False
            pts.append((lip, z))
        cellen = K.lijn4(pts[0], pts[1])
        if any(self.st(x, z) != L for (x, z) in cellen):
            # follow the lip: step outward until on the terrace
            nieuw = []
            for (x, z) in cellen:
                uit = -1 if s > 0 else 1
                xx = x
                for _ in range(6):
                    if self.st(xx, z) == L:
                        break
                    xx += uit
                if self.st(xx, z) != L:
                    return False
                nieuw.append((xx, z))
            cellen = []
            for c in nieuw:
                if cellen and abs(c[0] - cellen[-1][0]) + abs(c[1] - cellen[-1][1]) > 1:
                    cellen += K.lijn4(cellen[-1], c)[1:]
                elif not cellen or c != cellen[-1]:
                    cellen.append(c)
        (xa, za), (xb, zb) = cellen[0], cellen[-1]
        for (x, z) in ((xa, za), (xb, zb)):
            for y in range(L, L + 3):
                W.zet(x, y, z, "spruce_fence")
            W.zet(x, L + 3, z, "spruce_fence")
        for (x, z) in cellen[1:-1]:
            if self.plafond(x, L + 3, z, 4) is None and W.leeg(x, L + 3, z):
                W.zet(x, L + 3, z, "guhs:vw_waslijn[axis=z]")
        return True

    # =================================================================================== Kraaiennest + the lamp man's bridge + the lamp crown
    def kraaiennest(self):
        W = self.W
        tx, tz = K.hw(-60, 0)
        tx, tz = int(tx), int(tz)
        self.vlak(tx - 5, tz - 5, tx + 5, tz + 5, 76)
        # the shell (9 x 9), open windows, door on the east side at the start of the spiral
        for x in range(tx - 4, tx + 5):
            for z in range(tz - 4, tz + 5):
                rand = max(abs(x - tx), abs(z - tz)) == 4
                if not rand:
                    continue
                hoek = abs(x - tx) == 4 and abs(z - tz) == 4
                for y in range(76, 99):
                    W.zet(x, y, z, "stripped_spruce_log[axis=y]" if hoek else ("spruce_planks" if (y - 76) % 6 else "stripped_spruce_log[axis=%s]" % ("x" if abs(z - tz) == 4 else "z")))
                    if not hoek and (y - 76) % 6 in (2, 3) and (x + z) % 3 == 0:
                        W.zet(x, y, z, "glass_pane[east=false,north=false,south=false,waterlogged=false,west=false]")
        end = N.wentel(W, tx, tz, 76, 100, rin=1, breed=2, mat="spruce_planks", pl=plaat("spruce"), hoek0=0, rechts=True,
                       paal="stripped_spruce_log[axis=y]", vrij=3)
        # the door (east side, middle) at the start of the spiral
        W.zet(tx + 4, 76, tz, "spruce_door[facing=west,half=lower,hinge=left,open=false,powered=false]")
        W.zet(tx + 4, 77, tz, "spruce_door[facing=west,half=upper,hinge=left,open=false,powered=false]")
        W.zet(tx + 4, 75, tz, "spruce_planks")
        W.zet(tx + 4, 78, tz, None)                     # head room: the first step inside is half a block up
        W.zet(tx + 5, 78, tz, None)
        # lanterns on the pillar inside
        for y in (80, 87, 94):
            for (dx, dz) in ((2, 0), (-2, 0)):
                pass
        for y in (82, 90, 97):
            W.zet(tx, y, tz, "shroomlight")
        # the platform at 100 (floor 99): ring c 4..5 and the pillar top; the stairwell stays open
        for x in range(tx - 5, tx + 6):
            for z in range(tz - 5, tz + 6):
                c = max(abs(x - tx), abs(z - tz))
                if c >= 4 or c <= 1:
                    W.zet(x, 99, z, "spruce_planks")
                    W.zet(x, 100, z, None)
                    W.zet(x, 101, z, None)
                elif all(W.leeg(x, q, z) for q in (96, 97, 98, 99)):
                    W.zet(x, 99, z, "spruce_planks")
        # railing round the rim except towards the bridge, the roof on four posts, the telescope
        self.brugstart = (tx, tz)
        bx, bz = self.kroon_plek()
        rich = math.atan2(bz - tz, bx - tx)
        for x in range(tx - 5, tx + 6):
            for z in range(tz - 5, tz + 6):
                if max(abs(x - tx), abs(z - tz)) != 5:
                    continue
                ang = math.atan2(z - tz, x - tx)
                if abs((ang - rich + math.pi) % (2 * math.pi) - math.pi) < .32:
                    continue
                W.zet(x, 100, z, "spruce_fence")
        for (dx, dz) in ((-5, -5), (5, -5), (-5, 5), (5, 5)):
            for y in range(100, 104):
                W.zet(tx + dx, y, tz + dz, "stripped_spruce_log[axis=y]")
        for k in range(5):
            for x in range(tx - 5 + k, tx + 6 - k):
                for z in range(tz - 5 + k, tz + 6 - k):
                    if max(abs(x - tx), abs(z - tz)) == 5 - k:
                        dx, dz = x - tx, z - tz
                        f = ("west" if dx > 0 else "east") if abs(dx) >= abs(dz) else ("north" if dz > 0 else "south")
                        if W.leeg(x, 104 + k, z):
                            W.zet(x, 104 + k, z, "guhs:dakpan_kersrood_trap[facing=%s,half=bottom,shape=straight]" % TEGEN[f])
        W.zet(tx, 109, tz, "guhs:dakpan_kersrood_plaat[type=bottom]") if W.leeg(tx, 109, tz) else None
        W.zet(tx, 103, tz, HANG)
        gx, gz = K.gw(37, 0)
        rk = math.atan2(gz - tz, gx - tx)
        kx, kz = int(round(tx + math.cos(rk) * 4)), int(round(tz + math.sin(rk) * 4))
        W.zet(kx, 100, kz, "spruce_fence")
        W.zet(kx, 101, kz, "end_rod[facing=%s]" % ("south" if abs(math.sin(rk)) > abs(math.cos(rk)) else "west"))
        W.anker("zone10_kraaiennest", tx + 4, 100, tz + 2, 180, "Het Kraaiennest: uitkijk op de muur, de poortmond en buiten (y 100)")
        self.neem(tx - 5, tz - 5, tx + 5, tz + 5)
        self.brug(tx, tz, bx, bz)
        self.kroon(bx, bz)

    def kroon_plek(self):
        return self.pleinc

    def brug(self, tx, tz, bx, bz):
        """the lamp man's bridge at 100 (floor 99), 3 wide with a railing, hung on chains."""
        W = self.W
        L = math.hypot(bx - tx, bz - tz)
        ux, uz = (bx - tx) / L, (bz - tz) / L
        x1, x2 = int(min(tx, bx)) - 4, int(max(tx, bx)) + 4
        z1, z2 = int(min(tz, bz)) - 4, int(max(tz, bz)) + 4
        n = 0
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                px, pz = x + .5 - tx, z + .5 - tz
                t = px * ux + pz * uz
                d = abs(-px * uz + pz * ux)
                if t < 4.6 or t > L - 4.0:
                    continue
                if max(abs(x - tx), abs(z - tz)) <= 5 or math.hypot(x - bx, z - bz) <= 5.8:
                    continue
                if d <= 1.25:
                    W.zet(x, 99, z, "spruce_planks")
                    W.zet(x, 100, z, None)
                    W.zet(x, 101, z, None)
                    n += 1
                elif d <= 2.3:
                    W.zet(x, 99, z, "spruce_slab[type=top,waterlogged=false]")
                    W.zet(x, 100, z, "spruce_fence")
                    if int(t) % 9 == 0 and W.leeg(x, 101, z):
                        c = self.plafond(x, 101, z, 60)
                        if c:
                            for y in range(101, c):
                                W.zet(x, y, z, KET)
        # lanterns under the deck
        for k in range(8, int(L) - 6, 7):
            x, z = int(tx + ux * k), int(tz + uz * k)
            W.zet(x, 98, z, KET)
            W.zet(x, 97, z, HANG)
        self.log("bridge cells", n, "length", round(L))

    def kroon(self, bx, bz):
        """the lamp crown over the plaza: a ring deck (r 2 .. 4.6) at 100 with a railing, hung on four chains; lanterns under it;
        steentje 3 lies on it ("bovenop de hoogste lantaarnketting")."""
        W = self.W
        tx, tz = self.brugstart
        rich = math.atan2(tz - bz, tx - bx)
        for x in range(bx - 7, bx + 8):
            for z in range(bz - 7, bz + 8):
                d = math.hypot(x + .5 - bx - .5, z + .5 - bz - .5)
                ang = math.atan2(z - bz, x - bx)
                naar = abs((ang - rich + math.pi) % (2 * math.pi) - math.pi) < .30
                if 2.0 <= d <= 4.6 or (naar and 4.6 < d <= 6.3):
                    W.zet(x, 99, z, "spruce_planks")
                    W.zet(x, 100, z, None)
                elif 4.6 < d <= 5.6 and not naar:
                    W.zet(x, 99, z, "spruce_slab[type=top,waterlogged=false]")
                    W.zet(x, 100, z, "spruce_fence")
        for k in range(4):
            a = k * math.pi / 2 + math.pi / 4 + rich
            x, z = int(round(bx + math.cos(a) * 5.1)), int(round(bz + math.sin(a) * 5.1))
            c = self.plafond(x, 100, z, 70)
            if c:
                W.zet(x, 100, z, "spruce_fence")
                for y in range(101, c):
                    W.zet(x, y, z, KET)
        for k in range(8):
            a = k * math.pi / 4
            x, z = int(round(bx + math.cos(a) * 3.4)), int(round(bz + math.sin(a) * 3.4))
            n = 1 + k % 3 * 2
            for q in range(n):
                W.zet(x, 98 - q, z, KET)
            W.zet(x, 98 - n, z, HANG)
        # the lamp man's chest and his note
        ox, oz = int(round(bx - math.cos(rich) * 3.5)), int(round(bz - math.sin(rich) * 3.5))
        W.zet(ox, 100, oz, "barrel[facing=up,open=false]")
        W.anker("zone10_steentje_3", int(round(bx - math.cos(rich + .9) * 3.4)), 100, int(round(bz - math.sin(rich + .9) * 3.4)), 0,
                "steentje 3: bovenop de lampenkroon boven het plein (via de lampenmansbrug)")
        W.bord(int(round(bx + math.cos(rich + 1.2) * 3.3)), 100, int(round(bz + math.sin(rich + 1.2) * 3.3)),
               ["DE LAMPENMAN", "07:00 omhoog", "22:00 omlaag", "Niet naar beneden kijken."], hout="spruce", rot=8)

    # =================================================================================== gallery 1-2
    def galerij(self):
        W = self.W
        g = K.GAL
        za, zb = int(g["A"][1]), int(g["B"][1])
        xm = 5244
        n_l = 0
        # lantern posts on both sides every 10, a hanging line on the axis
        for z in range(za - 6, zb, -10):
            for x in (5239, 5251):
                s = self.st(x, z)
                if s is not None and s == int(s):
                    self.paal(x, int(s), z, 2, "spruce")
                    n_l += 1
        for z in range(za - 2, zb, -8):
            s = self.st(xm, z)
            if s is None:
                continue
            c = self.plafond(xm, int(s) + 3, z, 30)
            if c and c - int(s) > 9:
                self.hanglamp(xm, z, c - 4)
        # chalk arrows to the soup (Onderdak is south): east wall "SOEP >" (reader looks east), west wall "< SOEP"
        for z, tekst in ((za - 8, ["SOEP >", "", "", ""]), (za - 30, ["SOEP >", "ONDERDAK", "", ""]), (zb + 8, ["SOEP >", "(nog even)", "", ""])):
            self.muurbord(z, +1, tekst)
        for z, tekst in ((za - 18, ["< SOEP", "", "", ""]), (zb + 16, ["< SOEP", "< WARM", "", ""])):
            self.muurbord(z, -1, tekst)
        # benches against the east wall
        for z in (za - 14, zb + 12):
            x = self.wand_x(z, +1)
            if x is None:
                continue
            s = self.st(x - 1, z)
            if s is not None and s == int(s):
                for dz in (0, 1):
                    if self.st(x - 1, z + dz) == s:
                        W.zet(x - 1, int(s), z + dz, trap("spruce", "east"))
        # the sock chapel: a niche in the east wall, a sock on a shelf, candles, flowers
        self.kapelletje(za - 24)
        # the bat nest: a low side cave in the west wall with the nest in its ceiling (on3)
        self.vleermuisnest(zb + 14)
        # the gallery anchor and the four wool tracks to the nest (on3, spoor 1..4)
        zm = int((za + zb) / 2)
        s = self.st(xm + 1, zm)
        W.anker("zone10_gal_12", xm + 1, int(s), zm, 180, "galerij 1-2 (midden)")
        for i, zz in enumerate(np.linspace(za - 5, self.nest[2] + 4, 4)):
            zz = int(zz)
            x = 5247 - i
            s = self.st(x, zz)
            if s is not None:
                W.anker(f"zone10_spoor_{i + 1}", x, int(math.floor(s)), zz, 180, f"spoor {i + 1}: wolletje van Flapoor (on3)")
        self.log("gallery lantern posts", n_l)

    def wand_x(self, z, kant, y=None):
        """the first rock column of the gallery wall on row z, going east (kant +1) or west (-1) from the axis."""
        W = self.W
        x = 5244
        for _ in range(24):
            s = self.st(x, z)
            yy = y if y is not None else (int(s) + 1 if s is not None else 70)
            g = W.get(x + kant, yy, z)
            if KE.klasse(g) == KE.SOLID and any(w in g for w in ("stone", "andesite", "tuff", "granite", "cobble", "deepslate", "diorite", "calcite")):
                return x + kant
            x += kant
        return None

    def muurbord(self, z, kant, tekst):
        W = self.W
        s = self.st(5244, z)
        if s is None:
            return
        y = int(s) + 2
        x = self.wand_x(z, kant, y)
        if x is None:
            return
        wbord(W, x - kant, y, z, tekst, "west" if kant > 0 else "east")

    def kapelletje(self, z):
        W = self.W
        x = self.wand_x(z, +1)
        s = self.st(x - 1, z) if x else None
        if x is None or s is None:
            return
        y = int(math.floor(s))
        for dz in (-1, 0, 1):
            for k in range(2):
                for q in range(y + 1, y + 4):
                    W.zet(x + k, q, z + dz, None)
            W.zet(x, y + 1, z + dz, "polished_andesite_slab[type=top,waterlogged=false]")
            W.zet(x + 1, y + 1, z + dz, "polished_andesite")
        W.zet(x + 1, y + 2, z, "red_wool")
        W.zet(x + 1, y + 3, z, "white_wool")
        W.zet(x, y + 2, z - 1, "candle[candles=3,lit=true,waterlogged=false]")
        W.zet(x, y + 2, z + 1, "potted_cornflower")
        W.zet(x + 1, y + 2, z + 1, "candle[candles=1,lit=true,waterlogged=false]")
        W.bord(x - 1, y, z - 2, ["Voor wie nog", "loopt.", "(warme voeten)", ""], hout="spruce", rot=4)

    def vleermuisnest(self, z):
        W = self.W
        x = self.wand_x(z, -1)
        s = self.st(x + 1, z) if x else None
        if x is None or s is None:
            self.nest = (5240, 70, z)
            return
        y = int(math.ceil(s))
        # a side cave 5 deep, 5 wide, 5 high (floor level with the gallery: a slab ramp if the gallery floor is half)
        for k in range(0, 6):
            for dz in range(-2, 3):
                xx = x - k
                for q in range(y, y + 5 - (1 if abs(dz) == 2 else 0)):
                    W.zet(xx, q, z + dz, None)
                W.zet(xx, y - 1, z + dz, K.kies([("coarse_dirt", 2), ("moss_block", 1), ("rooted_dirt", 1)], K.h01(xx, 1, z + dz, 3)))
        # the nest in the ceiling: hay and brown wool, cobwebs round it
        nx = x - 4
        W.zet(nx, y + 5, z, "hay_block[axis=y]")
        W.zet(nx, y + 4, z, "brown_wool")
        W.zet(nx - 1, y + 4, z, "hay_block[axis=x]")
        W.zet(nx, y + 4, z + 1, "brown_wool")
        W.zet(nx + 1, y + 4, z - 1, "cobweb")
        W.zet(nx - 1, y + 4, z + 1, "cobweb")
        self.nest = (nx, y, z)
        W.anker("zone10_vleermuisnest", nx, y, z, 90, "vleermuizennest in het plafond van een zijholte (on3, Flapoor)")
        W.zet(x - 1, y + 3, z - 2, "shroomlight") if not W.leeg(x - 1, y + 3, z - 3) else None

    # =================================================================================== lights
    def straatlicht(self):
        """lantern posts along both sides of the street every 12."""
        W = self.W
        pts = self.straat
        n = 0
        for (x0, z0), (x1, z1) in zip(pts[:-1], pts[1:]):
            L = math.hypot(x1 - x0, z1 - z0)
            if L < 1:
                continue
            ux, uz = (x1 - x0) / L, (z1 - z0) / L
            for t in np.arange(4, L, 9):
                for sgn in (-1, 1):
                    x, z = int(x0 + ux * t - uz * 4 * sgn), int(z0 + uz * t + ux * 4 * sgn)
                    if self.st(x, z) == 76 and W.leeg(x, 76, z) and W.leeg(x, 77, z) and W.leeg(x, 78, z) and not self.bezet[x - W.o[0], z - W.o[2]]:
                        self.paal(x, 76, z, 2, "dark_oak")
                        n += 1
        self.log("street lantern posts", n)

    def routes(self):
        """the walking routes (for the light rule): streets, both squares, the road, the gate passage, the gallery, the
        boardwalks and stairs, the refugee corner, round every anchor."""
        W = self.W
        self.markeer_lijn(self.straat, 4)
        self.markeer(*self.pleinc, 17)
        self.markeer(*self.voetplein, 17)
        self.markeer_lijn([(5128, -2231), (5140, -2236), (self.voetplein[0] - 15, self.voetplein[1] + 4)], 3)
        self.markeer_lijn([(5128, -2231), (5121, -2238)], 3)
        self.markeer_lijn([K.gw(-4, 0), K.gw(40, 0)], 7)
        self.markeer_lijn([(5244.5, K.GAL["A"][1] + 20), (5244.5, K.GAL["B"][1] + 2)], 5)
        for (x, z) in getattr(self, "plankcellen", ()):
            self.markeer(x, z, 0)
        for (x, z) in getattr(self, "trapzone", ()):
            self.markeer(x, z, 0)
        for k, v in W.ankers.items():
            self.markeer(v["p"][0], v["p"][2], 3)

    def lantaarns(self):
        """hundreds of lanterns on chains from the dome, in bundles, on 4-6 heights; the highest row is the 'sterrendak'."""
        W = self.W
        h = K.V.H["onderdak"]
        rng = np.random.default_rng(10)
        n = 0
        for a in np.arange(-78, 80, 8.5):
            for b in np.arange(-54, 56, 8.5):
                for q in range(1 + int(rng.integers(0, 3))):
                    aa, bb = a + rng.uniform(-3, 3), b + rng.uniform(-3, 3)
                    if K.V.rho(h, np.array(aa), np.array(bb), .05, 1) > .97:
                        continue
                    x, z = K.hw(aa, bb)
                    x, z = int(x), int(z)
                    s = self.st(x, z)
                    if s is None or s > 100:
                        continue
                    c = self.plafond(x, int(s) + 1, z, 90)
                    if c is None:
                        continue
                    lo, hi = int(s) + 7, c - 2
                    if hi < lo:
                        continue
                    tiers = [88, 95, 103, 112, 122, 132]
                    keuze = [t for t in tiers if lo <= t <= hi] + [hi]
                    y = keuze[int(rng.integers(0, len(keuze)))]
                    if self.bezet[x - W.o[0], z - W.o[2]] and y < 100:
                        y = max(y, min(hi, 101))
                    if any(not W.leeg(x, yy, z) for yy in range(int(s), y + 1)):
                        continue
                    if self.hanglamp(x, z, y):
                        n += 1
        self.n_lamp = n
        self.log("hanging lanterns", n)

    def bloemen_los(self):
        """the land left a few flowers on air at the foot: take them away (in our columns)."""
        W = self.W
        n = 0
        for i, s_ in enumerate(W.pal):
            nm = s_.split("[")[0].split(":")[1]
            if nm not in ("poppy", "dandelion", "blue_orchid", "oxeye_daisy", "cornflower", "short_grass", "allium", "azure_bluet", "fern", "tall_grass"):
                continue
            q = np.argwhere(W.v == i)
            for (a, b, c) in q:
                if b > 0 and W.v[a, b - 1, c] == 0 and self.M[a, c]:
                    W.v[a, b, c] = 0
                    W.raak[a, b, c] = True
                    n += 1
        self.log("loose flowers removed", n)

    def licht_na(self):
        """block light >= 7 on every walked cell of the slice: hidden light blocks (head height + 1) where the decor is too dark."""
        W = self.W
        L, j0 = K.lichtveld(W, 60, 110, lucht=True)
        lo = KE.Lopen(W)
        n = lo.n
        M = self.M[n[:, 0], n[:, 2]]
        y = n[:, 1]
        jj = y - j0
        ok = (jj >= 0) & (jj < L.shape[1])
        lv = np.full(len(n), 15)
        lv[ok] = L[n[ok, 0], jj[ok], n[ok, 2]]
        R = self.route[n[:, 0], n[:, 2]]
        donker = M & R & (lv < 7) & (y + W.o[1] >= 60)
        self.log("walk cells", int(M.sum()), "on routes", int((M & R).sum()), "dark", int(donker.sum()))
        gezet = 0
        for ronde in range(7):
            cand = n[donker]
            bezet = set()
            for (i, j, k) in cand:
                key = (i // 5, j // 4, k // 5)
                if key in bezet:
                    continue
                for dy in (2, 1, 3):
                    if 0 <= j + dy < W.s[1] and W.v[i, j + dy, k] == 0:
                        W.v[i, j + dy, k] = W.id(LICHTBLOK)
                        W.raak[i, j + dy, k] = True
                        gezet += 1
                        bezet.add(key)
                        break
            L, j0 = K.lichtveld(W, 60, 110, lucht=True)
            lv = np.full(len(n), 15)
            jj = y - j0
            ok = (jj >= 0) & (jj < L.shape[1])
            lv[ok] = L[n[ok, 0], jj[ok], n[ok, 2]]
            donker = M & R & (lv < 7) & (y + W.o[1] >= 60)
            if not donker.any():
                break
        nog = int(donker.sum())
        self.log("hidden light blocks", gezet, "still dark walk cells", nog)
        self.donker = nog

    # =================================================================================== checks and data
    def keur(self):
        import keuring as KE2
        W = self.W
        ank = {k: v for k, v in W.ankers.items() if not k.startswith("zone10_kampvuur_")}
        start = [(int(q[0]), 76, int(q[1])) for q in (K.gw(10, 0), K.hw(-6, 6))]
        M = self.M
        x1, z1 = W.o[0], W.o[2]
        R = KE2.keur(W, start=start, ankers=ank, log=lambda *a: self.log("keur", *a), kamers=20, los_min=10 ** 9,
                     doos=(5100, -2540, 5360, -2210))
        self.keuring = R
        Lp = R["lopen"]
        s0 = [Lp.node(p) for p in start]
        comp = {int(Lp.lab[q]) for q in s0 if q >= 0}
        self.bereikt = (Lp.n + np.array(W.o), np.isin(Lp.lab, list(comp)))
        return R

    def schrijf_plekken(self, pad):
        import json
        W = self.W
        plekken = {}
        for k, v in sorted(W.ankers.items()):
            plekken[k] = [int(q) for q in v["p"]]
        d = {"_": "GENERATED by tools/vadsrijk/zone10/hal_1.py (z10 hal1): the real anchors of the foot, the poortmond, Onderdak and "
                  "gallery 1-2 (npc spots and story spots with the same id as Z10VerhaalPlekken.EIGEN win there)",
             "gebouwd": True, "plekken": plekken, "gebieden": []}
        with open(pad, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, ensure_ascii=False, indent=1)
        self.log("anchors written", len(plekken), "->", pad)
