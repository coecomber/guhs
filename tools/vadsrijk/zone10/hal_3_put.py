"""Zone 10, hall 3 Dieptal: De Put (the Boorworm's crater floor, BOUWPLAN10 2.4), the gate of Schacht Nul in its north end wall (+ the kerker
slice's template of the gate passage, diepemijn.poort, stamped read-only), the end station of the lorrielijn on the south shelf, gallery 3-5,
and the dressing of every terrace: rails with carts, lantern posts on the edges, crystal veins (ambacht), the grey Persleiding.
"""
import math
import os
import sys

import numpy as np

import vorm10 as V
import hal_3_kit as K
import hal_3_dorp as D

HW = K.HW
HIER = os.path.dirname(os.path.abspath(__file__))
PUT = (5148, 34, -2930)                   # = zone10_put, the arena middle


def rnd(x, z, s=0):
    return ((x * 73856093) ^ (z * 19349663) ^ (s * 83492791)) % 1000 / 1000.0


# ------------------------------------------------------------------ De Put
def put(B):
    W = B.W
    cx, cy, cz = PUT
    # the crater rim: low rubble mounds (1-2 high) in a broken ring, r 8..10
    for x in range(cx - 12, cx + 13):
        for z in range(cz - 12, cz + 13):
            d = math.hypot(x - cx, z - cz)
            if B.vloer(x, z) != 34:
                continue
            if 8 <= d <= 10.5 and rnd(x, z) < .55 and (math.atan2(z - cz, x - cx) * 3) % 2 > .5:
                h = 2 if d < 9.5 and rnd(x, z, 1) < .4 else 1
                for k in range(h):
                    W.zet(x, 34 + k, z, ("cobbled_deepslate", "tuff", "cobblestone", "andesite")[int(rnd(x, z, 2) * 4)])
            elif d < 8 and rnd(x, z, 3) < .35:
                W.zet(x, 33, z, ("cracked_deepslate_tiles", "cobbled_deepslate", "tuff")[int(rnd(x, z, 4) * 3)])
    # the half-collapsed bore tunnel: a slanting hole 3 wide going down to 30 just south of the middle, broken props on its lip
    a0, b0 = K.ab(cx, cz)
    for i in range(6):
        for w in (-1, 0, 1):
            x, z = K.xz(a0 - 3 - i, b0 + w)
            for y in range(33 - min(i, 3), 34):
                W.zet(x, y, z, "air")
            W.zet(x, 32 - min(i, 3), z, "black_concrete" if i >= 3 else "cobbled_deepslate")
    for w in (-2, 2):
        x, z = K.xz(a0 - 3, b0 + w)
        W.zet(x, 34, z, "stripped_spruce_log[axis=y]")
        W.zet(x, 35, z, "stripped_spruce_log[axis=y]")
    x, z = K.xz(a0 - 3, b0 - 1)
    W.zet(x, 36, z, "stripped_spruce_log[axis=x]")
    B.plek("zone10_put", cx, cy, cz)
    B.plek("zone10_dieptal", cx - 3, 34, cz - 1)
    # an old rail on the floor (steentje 8 lies on it)
    rails = set()
    for i in range(7):
        x, z = K.xz(30 + i, 8)
        rails.add((x, 34, z))
    for k, v in K.rails_vorm(rails).items():
        W.zet(*k, f"rail[shape={v},waterlogged=false]")
    x, z = K.xz(33, 8)
    B.plek("zone10_steentje_8", x, 34, z)
    # props against the risers (decor, at the edges only) and lantern posts at the edge of the floor
    for a in range(-80, 85, 20):
        for s in (1, -1):
            x, z = K.xz(a, s * 23.5)
            if B.vloer(x, z) != 34 or B.is_route(x, z) or not W.lucht(x, 34, z):
                continue
            for y in range(34, 39):
                W.zet(x, y, z, "stripped_spruce_log[axis=y]")
            x2, z2 = K.xz(a, s * 25)
            for y in range(37, 39):
                if W.lucht(x2, y, z2):
                    W.zet(x2, y, z2, "stripped_spruce_log[axis=x]")
            x3, z3 = K.xz(a + 2, s * 23.5)
            if B.vloer(x3, z3) == 34 and W.lucht(x3, 34, z3):
                W.zet(x3, 34, z3, "spruce_fence")
                W.zet(x3, 35, z3, K.lantaarn())


# ------------------------------------------------------------------ Schacht Nul
class PoortW:
    """the zone-8 kit's world interface (vul, zet, bord, matid) on our volume, for the kerker slice's diepemijn.poort(W)."""

    def __init__(self, B):
        self.B, self.W = B, B.W

    def matid(self, b, x, y, z):
        return self.W.id(b)

    def _ids(self, mat, x, y, z):
        if mat is None:
            return np.zeros(np.shape(x), np.uint16)
        if isinstance(mat, str):
            return np.full(np.shape(x), self.W.id(mat), np.uint16)
        return mat.ids(self, x, y, z)

    def vul(self, x1, y1, z1, x2, y2, z2, mat, keep=False):
        xa, xb = sorted((int(x1), int(x2)))
        ya, yb = sorted((int(y1), int(y2)))
        za, zb = sorted((int(z1), int(z2)))
        X, Y, Z = np.meshgrid(np.arange(xa, xb + 1), np.arange(ya, yb + 1), np.arange(za, zb + 1), indexing="ij")
        ids = self._ids(mat, X, Y, Z)
        for (x, y, z, i) in zip(X.ravel(), Y.ravel(), Z.ravel(), np.ravel(ids)):
            self.W.zet(int(x), int(y), int(z), int(i))

    def zet(self, x, y, z, s, keep=False):
        if s is None:
            s = "air"
        self.W.zet(x, y, z, s)

    def bord(self, x, y, z, regels, hout="spruce", rot=None, muur=None, kleur="black"):
        if muur:
            D.bord(self.B, x, y, z, muur, regels, hout=hout, kleur=kleur)
        else:
            self.B.zet(x, y, z, f"{hout}_sign[rotation={rot or 0},waterlogged=false]", D.sign_be(regels, kleur))


def diepemijn_module():
    for p in (os.path.join(HIER, "kerker"), os.path.abspath(os.path.join(HIER, "..", "..", "..", "..", "guhs_vw_z10_kerker", "tools", "vadsrijk",
                                                                          "zone10", "kerker"))):
        if os.path.exists(os.path.join(p, "diepemijn.py")):
            sys.path.insert(0, p)
            try:
                import diepemijn
                return diepemijn, p
            finally:
                sys.path.remove(p)
    return None, None


def schacht_nul(B):
    W = B.W
    nx, ny, nz = 5111, 34, -3015                      # = zone10_schacht_nul (land); door box x 5109..5113, z -3017..-3015, y 34..37
    # the kerker slice's gate passage (De Mijnpoort, dungeon door, the cage over a dark shaft): their template, stamped as is
    dm, bron = diepemijn_module()
    if dm is not None:
        dm.poort(PoortW(B))
        B.notities.append(f"schacht nul: diepemijn.poort from {bron}")
    else:
        B.notities.append("schacht nul: diepemijn.py NOT found (kerker slice): gate passage not stamped")
    # an old oak gate frame in front of the door box (z -3016 is the first row free of the kerker's box), a carved face on the gable
    fz = -3014
    for x in (5107, 5115):
        for y in range(34, 39):
            W.zet(x, y, fz, "stripped_oak_log[axis=y]")
    for x in range(5107, 5116):
        W.zet(x, 39, fz, "stripped_oak_log[axis=x]")
    gezicht = {(5109, 40): "oak_planks", (5110, 40): "coal_block", (5111, 40): "oak_planks", (5112, 40): "coal_block", (5113, 40): "oak_planks",
               (5108, 40): "oak_planks", (5114, 40): "oak_planks",
               (5109, 41): "oak_planks", (5110, 41): "oak_planks", (5111, 41): "oak_log[axis=y]", (5112, 41): "oak_planks", (5113, 41): "oak_planks",
               (5110, 42): "oak_planks", (5111, 42): "oak_planks", (5112, 42): "oak_planks"}
    for (x, y), m in gezicht.items():
        W.zet(x, y, fz, m)
    W.zet(5111, 40, fz - 1, "oak_planks")
    W.zet(5111, 39, fz + 1, "dark_oak_trapdoor[facing=south,half=top,open=false,powered=false,waterlogged=false]")   # the mouth
    # the two gate leaves, torn open, lying against the sides (outside the box)
    for (x, dz) in ((5106, 0), (5116, -1)):
        for y in (34, 35, 36):
            if W.lucht(x, y, fz + 1 + dz):
                W.zet(x, y, fz + 1 + dz, "oak_planks")
    # rubble at the foot (the Boorworm dug the gate half open); the way out (5111, 34, -3010) and the cells in between stay free
    for (x, z, h) in ((5106, -3012, 2), (5105, -3011, 1), (5107, -3011, 1), (5117, -3014, 2), (5118, -3013, 1), (5116, -3012, 1),
                      (5113, -3011, 1), (5108, -3009, 1)):
        for k in range(h):
            if W.lucht(x, 34 + k, z):
                W.zet(x, 34 + k, z, "cobbled_deepslate" if k else "tuff")
    # the head frame of the old cage over the gate (decor, the cage itself is the kerker's, behind the door)
    for x in (5107, 5115):
        for y in range(43, 52):
            W.zet(x, y, fz, "stripped_dark_oak_log[axis=y]")
    for x in range(5107, 5116):
        W.zet(x, 52, fz, "stripped_dark_oak_log[axis=x]")
    for k in range(20):
        a = k / 20 * 2 * math.pi
        W.zet(round(5111 + 2.6 * math.cos(a)), round(47.5 + 2.6 * math.sin(a)), fz, "dark_oak_planks")
    W.zet(5111, 47, fz, "dark_oak_log[axis=z]")
    for y in range(43, 47):
        W.zet(5111, y, fz + 1, "iron_chain[axis=y,waterlogged=false]")
    for x in (5106, 5116):
        if W.lucht(x, 35, fz + 2):
            W.zet(x, 34, fz + 2, "spruce_fence")
            W.zet(x, 35, fz + 2, K.lantaarn())
    for x in range(5109, 5114):
        for z in range(-3017, -3014):
            for y in range(34, 38):
                B.vrij.add((x, y, z))
    B.plek("zone10_schacht_nul", nx, ny, nz)


# ------------------------------------------------------------------ the lorrielijn's end station (south shelf, 82)
def station(B):
    W = B.W
    G = V.GAL[1]                       # glimgrot -> dieptal
    A, Bq = G["A"], G["B"]
    dx, dz = Bq[0] - A[0], Bq[1] - A[1]
    L = math.hypot(dx, dz)
    ux, uz = dx / L, dz / L
    rx, rz = -uz, ux                   # to the right walking into Dieptal (east side of the gallery)
    off = 8
    cel = []
    for t in np.arange(-6, 26, .25):
        x = math.floor(Bq[0] + ux * t + rx * off + .5)
        z = math.floor(Bq[1] + uz * t + rz * off + .5)
        if not cel or (x, z) != cel[-1]:
            if cel and x != cel[-1][0] and z != cel[-1][1]:
                cel.append((x, cel[-1][1]))
            cel.append((x, z))
    rails = set()
    for (x, z) in cel:
        y = B.vloer_onder(x, z, 90)
        if y == 82:
            rails.add((x, 82, z))
    for k, v in K.rails_vorm(rails).items():
        W.zet(*k, f"rail[shape={v},waterlogged=false]")
    last = cel[-1]
    W.zet(last[0], 82, last[1], "spruce_planks")
    W.zet(last[0], 83, last[1], "hay_block[axis=y]")
    # the platform: half a step up (slabs), 3 wide on the left of the rails, a roof on posts, the name board
    for t in range(4, 20):
        for o in (2, 3, 4):
            x = math.floor(Bq[0] + ux * t + rx * (off - o) + .5)
            z = math.floor(Bq[1] + uz * t + rz * (off - o) + .5)
            if B.vloer_onder(x, z, 90) == 82 and W.lucht(x, 82, z) and (x, 82, z) not in rails:
                W.zet(x, 82, z, K.plaat("stone_brick"))
                B.route.add((x, 83, z))
    for t in (5, 12, 19):
        x = math.floor(Bq[0] + ux * t + rx * (off - 4) + .5)
        z = math.floor(Bq[1] + uz * t + rz * (off - 4) + .5)
        for y in range(83, 87):
            W.zet(x, y, z, "stripped_spruce_log[axis=y]")
        W.zet(x, 87, z, "spruce_planks")
        W.zet(x, 86, z + 1, K.lantaarn(True))
    x = math.floor(Bq[0] + ux * 12 + rx * (off - 5) + .5)
    z = math.floor(Bq[1] + uz * 12 + rz * (off - 5) + .5)
    B.zet(x, 85, z, "spruce_planks")
    D.bord(B, x - 1 if rx > 0 else x + 1, 85, z, "west" if rx > 0 else "east", ["STATION", "DIEPTAL", "eindpunt", "lorrielijn"])
    s = sorted(rails, key=lambda c: (c[0] - Bq[0]) * ux + (c[2] - Bq[1]) * uz)
    B.notities.append(f"station: rails from {s[0]} (the gallery 2-3 end) to the buffer {last}; walking direction into Dieptal")
    B.lorrielijn_begin = s[0]


# ------------------------------------------------------------------ gallery 3-5
def galerij35(B):
    W = B.W
    G = V.GAL[2]                       # dieptal -> kathedraal
    A, Bq = G["A"], G["B"]
    dx, dz = Bq[0] - A[0], Bq[1] - A[1]
    L = math.hypot(dx, dz)
    ux, uz = dx / L, dz / L
    rx, rz = -uz, ux
    n = 0
    for t in range(6, int(L) - 4, 12):
        for s in (1, -1):
            x = math.floor(A[0] + ux * t + rx * s * 10 + .5)
            z = math.floor(A[1] + uz * t + rz * s * 10 + .5)
            y = B.hoogte_nu(x, z, 80, 54)
            if y is None or not W.lucht(x, y, z) or not W.lucht(x, y + 1, z):
                continue
            W.zet(x, y, z, "spruce_fence")
            W.zet(x, y + 1, z, K.lantaarn())
            n += 1
    # two benches and a little chapel with a sock (BOUWPLAN10 2.9), chalk arrows of the resistance
    for (t, s) in ((24, 1), (52, -1)):
        x = math.floor(A[0] + ux * t + rx * s * 11 + .5)
        z = math.floor(A[1] + uz * t + rz * s * 11 + .5)
        y = B.hoogte_nu(x, z, 80, 54)
        if y is not None:
            f = K.kijk_naar(-rx * s, -rz * s)
            for k in (-1, 0, 1):
                bx, bz = x + round(ux * k), z + round(uz * k)
                if W.lucht(bx, y, bz):
                    W.zet(bx, y, bz, K.trap("spruce", K.OMG[f]))
    t = 38
    x = math.floor(A[0] + ux * t + rx * 12 + .5)
    z = math.floor(A[1] + uz * t + rz * 12 + .5)
    y = B.hoogte_nu(x, z, 80, 54)
    if y is not None:
        W.zet(x, y, z, "chiseled_stone_bricks")
        W.zet(x, y + 1, z, "white_wool")
        W.zet(x, y + 2, z, K.plaat("stone_brick"))
        x2, z2 = x - round(rx), z - round(rz)
        if W.lucht(x2, y, z2):
            W.zet(x2, y, z2, "candle[candles=3,lit=true,waterlogged=false]")
    for (t, s, tekst) in ((14, -1, ["SOEP >", "", "(Onderdak)", ""]), (70, -1, ["< SOEP", "", "nog een eind", ""])):
        x = math.floor(A[0] + ux * t + rx * s * 13 + .5)
        z = math.floor(A[1] + uz * t + rz * s * 13 + .5)
        y = B.hoogte_nu(x, z, 80, 54)
        if y is not None and not W.lucht(x + round(rx * s), y + 1, z + round(rz * s)):
            D.bord(B, x, y + 1, z, K.kijk_naar(-rx * s, -rz * s), tekst, hout="birch", kleur="white")
    mx = math.floor(A[0] + ux * L / 2 + .5)
    mz = math.floor(A[1] + uz * L / 2 + .5)
    B.plek("zone10_gal_35", mx, B.hoogte_nu(mx, mz, 80, 54) or 64, mz)
    B.notities.append(f"gallery 3-5: {n} lantern posts")


# ------------------------------------------------------------------ the terraces
BANDEN = [(46, 26, 36), (58, 36, 46), (70, 46, 56), (82, 56, 66)]


def terras_rails(B):
    """a rail line along the back of every terrace (2.5 from the riser), broken where a ramp or a building stands."""
    W = B.W
    tel = 0
    B.terras_rails = {}
    for (L, r_voor, r_achter) in BANDEN:
        for s in (1, -1):
            lijn = []
            for a in np.arange(-100, 100, .3):
                x, z = K.xz(a, s * (r_achter - 2.5))
                if lijn and lijn[-1] == (x, z):
                    continue
                if lijn and x != lijn[-1][0] and z != lijn[-1][1]:
                    lijn.append((x, lijn[-1][1]))
                lijn.append((x, z))
            ok = []
            for (x, z) in lijn:
                if B.vloer(x, z) == L and W.lucht(x, L, z) and W.lucht(x, L + 1, z) and not W.gebouwd[x - HW.X1, L - HW.Y1, z - HW.Z1] \
                        and (x, L, z) not in B.route and not W.gebouwd[x - HW.X1, L - 1 - HW.Y1, z - HW.Z1]:
                    ok.append((x, L, z))
            cel = set(ok)
            for k, v in K.rails_vorm(cel).items():
                W.zet(*k, f"rail[shape={v},waterlogged=false]")
                B.terras_rails[k] = v
                tel += 1
    B.notities.append(f"terrace rails: {tel}")


def karren(B):
    """Mika carts (grey: cauldron with crystal on top) at kar_1..3 and a few miners' carts (composters) on the terrace rails."""
    W = B.W
    for k in ("zone10_kar_1", "zone10_kar_2", "zone10_kar_3"):
        if k in B.plekken:
            x, y, z = B.plekken[k]
            W.zet(x, y, z, "cauldron")
            W.zet(x, y + 1, z, "medium_amethyst_bud[facing=up,waterlogged=false]")
    n = 0
    for (x, y, z), v in sorted(((k, v) for k, v in B.terras_rails.items()), key=lambda q: rnd(q[0][0], q[0][2], 7)):
        if n >= 14:
            break
        if rnd(x, z, 8) < .5 and v in ("north_south", "east_west"):
            W.zet(x, y, z, "composter[level=7]" if n % 2 else "barrel[facing=up,open=false]")
            n += 1


def lantaarns(B):
    """lantern posts on the edge of every terrace and shelf, every ~9 blocks."""
    W = B.W
    n = 0
    for (L, r_voor, r_achter) in BANDEN + [(94, 66, 70)]:
        for s in (1, -1):
            for a in range(-96, 96, 9):
                x, z = K.xz(a + (s * 3), s * (r_voor + 1.3))
                if B.vloer(x, z) != L or not W.lucht(x, L, z) or not W.lucht(x, L + 1, z) or (x, L, z) in B.vrij or B.is_route(x, z, L, 1):
                    continue
                W.zet(x, L, z, "spruce_fence")
                W.zet(x, L + 1, z, K.lantaarn())
                n += 1
    # shelves: south 82 and north 58: a grid
    for (a0, a1, L) in ((-120, -97, 82), (92, 120, 58)):
        for a in range(a0, a1, 9):
            for b in range(-40, 41, 12):
                x, z = K.xz(a, b)
                if B.vloer_onder(x, z, L + 3) != L or not W.lucht(x, L, z) or not W.lucht(x, L + 1, z) or B.is_route(x, z, L, 1):
                    continue
                if W.open[x - HW.X1, L - HW.Y1, z - HW.Z1]:
                    W.zet(x, L, z, "spruce_fence")
                    W.zet(x, L + 1, z, K.lantaarn())
                    n += 1
    B.notities.append(f"lantern posts: {n}")


def kristallen(B):
    """crystal veins in the risers of terraces 70, 82 and 94 (Verzamelen: kristalerts, BOUWPLAN10 3.3): amethyst in the wall, clusters on it."""
    W = B.W
    plekken = []
    for (L, R) in ((70, 56), (82, 66), (94, 70)):
        for s in (1, -1):
            for a in range(-60, 61, 17):
                aa = a + (5 if s < 0 else 0) + (3 if L == 82 else 0)
                xs, zs = K.xz(aa, s * (R - 1.5))
                if B.vloer(xs, zs) != L:
                    continue
                kijk = K.naar_hal(s)
                dx, dz = K.RICHT[K.OMG[kijk]]
                # find the wall: step toward the rock
                x, z = xs, zs
                for k in range(8):
                    if not W.lucht(x + dx, L + 1, z + dz):
                        break
                    x, z = x + dx, z + dz
                wx, wz = x + dx, z + dz
                if W.gebouwd[wx - HW.X1, L + 1 - HW.Y1, wz - HW.Z1] or not W.lucht(x, L + 1, z):
                    continue
                if any(abs(x - q[0]) + abs(z - q[2]) < 5 and q[1] == L for q in B.vrij):
                    continue
                px, pz = -dz, dx
                for (o, y) in ((0, 1), (1, 1), (-1, 2), (0, 2), (1, 3), (0, 3)):
                    qx, qz = wx + px * o, wz + pz * o
                    if not W.lucht(qx, L + y, qz):
                        W.zet(qx, L + y, qz, "amethyst_block")
                for (o, y) in ((0, 1), (-1, 2), (1, 3)):
                    qx, qz = x + px * o, z + pz * o
                    if W.lucht(qx, L + y, qz) and W.get(qx + dx, L + y, qz + dz) == "minecraft:amethyst_block":
                        W.zet(qx, L + y, qz, f"amethyst_cluster[facing={kijk},waterlogged=false]")
                plekken.append((x, L, z, "W" if s > 0 else "E"))
    B.kristalplekken = plekken
    B.notities.append(f"crystal veins: {len(plekken)}")
    return plekken


def persleiding(B):
    """the grey pipe of the Mika's along the east wall to the north (grauw), y 106..107, on brackets."""
    W = B.W
    y = 106
    n = 0
    for a in np.arange(-100, 100, .4):
        b = -50.0
        x, z = K.xz(a, b)
        while b > -80 and W.lucht(x, y, z) and W.lucht(x, y + 1, z):
            b -= .5
            x, z = K.xz(a, b)
        if b <= -80:
            continue
        x1, z1 = K.xz(a, b + 1)
        if not (W.lucht(x1, y, z1) and W.lucht(x1, y + 1, z1)):
            continue
        ring = int(a) % 10 == 0
        m = "polished_basalt[axis=y]" if ring else "polished_andesite"
        W.zet(x1, y, z1, m)
        W.zet(x1, y + 1, z1, m)
        n += 1
    B.notities.append(f"persleiding: {n} cells")
