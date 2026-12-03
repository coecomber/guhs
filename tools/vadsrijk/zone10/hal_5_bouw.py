"""Zone 10 hal 5 "De Kristalkathedraal": what is built in the hall (called by hal_5.py on the land's window).

Design: BOUWPLAN10 2.6, 3, 4, 7, 8.1; VERHAAL10 4.6, 6.5, 7, 13.5; SPELEN10 2.2, 3, 8.3; renders hal5_kristalkathedraal + hal5_ooghoogte.
World coordinates throughout (x east, z south, y up; angles below: 0 = east, 90 = north, like the hall frame of vorm10).

- Het Bergeshart: a giant pink crystal (froglight core behind pink glass, hex facets, side crystals higher up) on the north half of a round
  platform (stand 71, r 31) on the rock pillar, which flares out over the lava. The south half of the platform is the arena of the heart
  fight (anchor zone10_hartplatform, wezens: radius 14, pipes at 11, warm spots at 7 -> floor rings at 7 / 11 / 14).
- De Hartbrug: 7 wide, flat (stand 70), from the south rim to the platform (half step 70 -> 70.5 -> 71), three arches on two piers in the
  lava, railings with lantern posts. Steentje 13 under the railing.
- Three Mika drill towers on the rim (zone10_boortoren_1..3) with a drill head (boorkop) at the foot, a boom from the winch house into
  the heart (iron collar round the crystal) and a grey Persleiding: tower 1 and 2 into the nearest wall, tower 3 along gallery 5-6.
- Eight pink crystal columns rising out of the lava at the rim to the vault (glow rings); the west one carries De Zuiltrap: a spiral of half
  steps (pitch 24) to Het Hartbalkon (~155, facing the heart; uitkijkpunt) and a top landing (steentje 15); the rups halfway.
- The ring path (4 wide, white edges, crystal lights) round the chasm on the ledges, spokes to the galleries, the bridge, the stage, the
  bed, the stair and the towers.
- De Kristalreus' bed in a niche of crystal shards (west rim, arena r 16 kept clear; steentje 14); the Kristalstemmen stage (7 white
  crystals in an arc, zone10_kristal_1..7, zone10_kristalstemmen; Zoemtoon hides between them) on the south-west rim; the campfire
  zone10_kampvuur_kathedraal at the south rim by the bridge; 8 drill holes in the walls (kk3); gloeimos patches (plukken); crystal clusters
  on the ledges near the routes, big crystal spires out of the lava; far walls and the vault stay the land's plain rock (FPS, 8.1).
- Galerij 5-6: a paved path up the ramp, lantern posts, chalk signs of the resistance, the Persleiding of tower 3 along the north side, and
  Het Laatste Kampvuur (tent, kettle, benches, barrels, campfire zone10_kampvuur_laatste_vuur).
"""
import json
import math
import os

import numpy as np
from scipy.ndimage import distance_transform_edt as edt

import adapter as A
import vorm10 as V

# ------------------------------------------------------------------ materials
GLOED = "pearlescent_froglight[axis=y]"
GLAS = "pink_stained_glass"
GLAS2 = "magenta_stained_glass"
ROZE = A.Mix(("pink_concrete", 6), ("pink_terracotta", 1), seed=11)
ROZE_RAND = "magenta_terracotta"
WIT = A.Mix(("calcite", 5), ("smooth_quartz", 2), ("white_concrete", 1), seed=12)
STEM = A.Mix(("calcite", 4), ("smooth_quartz", 2), ("pearlescent_froglight[axis=y]", 1), seed=19)
LILA = A.Mix(("amethyst_block", 3), ("purpur_block", 1), seed=13)
PAD = A.Mix(("polished_deepslate", 5), ("deepslate_tiles", 3), ("cracked_deepslate_tiles", 1), seed=14)
PAD_RAND = "calcite"
BRUG = A.Mix(("deepslate_bricks", 5), ("polished_deepslate", 2), ("cracked_deepslate_bricks", 1), seed=15)
BASALT = A.Mix(("basalt[axis=y]", 3), ("smooth_basalt", 2), ("blackstone", 1), seed=16)
RELING = "deepslate_brick_wall"
LANTAARN = "lantern[hanging=false,waterlogged=false]"
MIKA_PAAL = "polished_blackstone"
MIKA_BALK = "polished_blackstone_bricks"
MIKA_HUIS = A.Mix(("gray_concrete", 3), ("light_gray_concrete", 1), seed=17)
IJZER = "iron_block"
LEIDING = A.Mix(("light_gray_concrete", 3), ("polished_andesite", 2), seed=18)
KAMPVUUR = "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]"
LAVA = "minecraft:lava[level=0]"

# ------------------------------------------------------------------ the plan (world)
C = (5091, -3268)                 # hall middle (the land's pillar)
PC = (5091.5, -3263.5)            # platform middle; deck top y 70 (stand 71)
RP = 31.5
HC = (5091.5, -3281.5)            # the heart's axis
A_HART = (5091, 71, -3251)        # zone10_hartplatform (arena middle)
BRUG_X = (5087, 5095)             # railings; walk 5088..5094
BRUG_Z = (-3232, -3158)
PIJLERS = (-3212, -3192)
ZUIL_W = (4979.5, -3263.5)        # the west column with De Zuiltrap
TOREN = {1: (4961, -3304), 2: (5215, -3345), 3: (5199, -3204)}
RB = (4928, -3212)                # De Kristalreus' bed
KS = (4986, -3150)                # Kristalstemmen stage
CF = (5105, -3142)                # campfire kathedraal


def sm(a, b, x):
    t = np.clip((np.asarray(x, float) - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def hoekpunt(c, hoek, r):
    a = math.radians(hoek)
    return c[0] + r * math.cos(a), c[1] - r * math.sin(a)


def richting(p, q):
    """angle (0 = east, 90 = north) from p to q."""
    return math.degrees(math.atan2(-(q[1] - p[1]), q[0] - p[0]))


class Ctx:
    pass


def bouw(W):
    K = Ctx()
    X0, Z0 = W.o[0], W.o[2]
    K.X0, K.Z0 = X0, Z0
    hl = W.hl
    any_ = hl.any(1)
    K.lo = np.where(any_, np.argmax(hl, 1), -1)
    K.hi = np.where(any_, hl.shape[1] - 1 - np.argmax(hl[:, ::-1, :], 1), -1)
    X, Z = np.meshgrid(np.arange(W.s[0]) + X0 + .5, np.arange(W.s[2]) + Z0 + .5, indexing="ij")
    a, b = V.FR["kathedraal"].l(X, Z)
    K.r5 = V.rho(V.H["kathedraal"], a, b, .05, 5)
    in5 = (K.r5 <= 1.0) & (K.lo >= 0)
    K.in5 = in5
    nietvlak = in5 & (K.lo < 70)
    K.rand = np.where(in5, edt(~nietvlak), 0.0)          # distance from the chasm (or its slope) on the ledge
    K.ledge = in5 & (K.lo == 70) & (np.hypot(X - C[0], Z - C[1]) > 40)      # the rim ledges (not the pillar's top)
    K.lava = W.v == W.id(LAVA)
    K.vrij = np.ones(W.s[0:3:2], bool)                     # columns still free for scattered decor
    W.notities["ankers"] = {}
    opruimen(W, K)
    ringpad(W, K)
    platform(W, K)
    hartbrug(W, K)
    hart(W, K)
    mikabrug(W, K)
    zuilen(W, K)
    zuiltrap(W, K)
    torens(W, K)
    reuzenbed(W, K)
    stemkristallen(W, K)
    kampvuur(W, K)
    boorgaten(W, K)
    galerij56(W, K)
    gloeimos(W, K)
    kloofkristallen(W, K)
    randkristallen(W, K)
    ringlampen(W, K)
    lichtpas(W, K)
    W.K = K


# ------------------------------------------------------------------ helpers
def lo(K, x, z):
    i, k = math.floor(x) - K.X0, math.floor(z) - K.Z0
    return int(K.lo[i, k])


def bezet(K, x, z, r):
    """mark columns round (x, z) as taken (no scattered crystals there)."""
    i0, k0 = math.floor(x) - K.X0, math.floor(z) - K.Z0
    r = int(math.ceil(r))
    i, k = np.ogrid[-r:r + 1, -r:r + 1]
    m = i * i + k * k <= r * r
    a0, a1, b0, b1 = max(0, i0 - r), min(K.vrij.shape[0], i0 + r + 1), max(0, k0 - r), min(K.vrij.shape[1], k0 + r + 1)
    K.vrij[a0:a1, b0:b1] &= ~m[a0 - (i0 - r):a1 - (i0 - r), b0 - (k0 - r):b1 - (k0 - r)]


class lucht_filter:
    """with lucht_filter(W, K): writes only into the hall's air (and the lava: columns and piers stand in it)."""

    def __init__(self, W, K, lava=True):
        self.W, self.K, self.lava = W, K, lava

    def __enter__(self):
        self.oud = self.W.filter
        self.W.filter = (self.W.hl | self.K.lava) if self.lava else self.W.hl
        return self

    def __exit__(self, *a):
        self.W.filter = self.oud


def plaveien(W, K, x, z, mat, slab_mat=None):
    """replace the floor block under the stand cell of column (x, z) with the path material (slab stays slab)."""
    y = lo(K, x, z)
    if y < 1:
        return None
    onder = W.get(x, y - 1, z)
    if "air" in onder or "lava" in onder:
        return None
    if "froglight" in onder:                                 # a glowing inlay stays
        W.loop(x, y, z)
        return y
    if "_slab" in onder:
        W.zet(x, y - 1, z, (slab_mat or "polished_deepslate_slab") + "[type=bottom,waterlogged=false]")
        W.loop(x, y, z)
        return y - .5
    if any(q in onder for q in ("_stairs", "_wall", "fence", "lantern", "campfire")):
        return None
    W.zet(x, y - 1, z, mat)
    W.loop(x, y, z)
    return y


def pad_lijn(W, K, pts, breed, mat=PAD, rand=None, slab_mat=None, inleg_stap=6):
    """pave along a polyline of (x, z) on the existing floor (ledge, gallery ramps)."""
    half = breed / 2
    inleg = []
    for (x0, z0), (x1, z1) in zip(pts[:-1], pts[1:]):
        L = math.hypot(x1 - x0, z1 - z0)
        n = max(1, int(L * 2))
        ux, uz = (x1 - x0) / L, (z1 - z0) / L
        for i in range(n + 1):
            t = i / n
            cx, cz = x0 + (x1 - x0) * t, z0 + (z1 - z0) * t
            for j in np.arange(-half, half + .01, .5):
                px, pz = cx - uz * j, cz + ux * j
                m = rand if (rand and abs(j) > half - .75) else mat
                plaveien(W, K, px, pz, m, slab_mat)
                bezet(K, px, pz, 1)
            if i % (2 * inleg_stap) == inleg_stap:           # a glowing inlay in the middle every few blocks
                inleg.append((cx, cz, ux, uz))
    for (cx, cz, ux, uz) in inleg:                           # after paving (never on a slab: the steps stay half steps)
        for d in (0, .5, -.5, 1, -1, 1.5, -1.5):
            qx, qz = cx + ux * d, cz + uz * d
            y = lo(K, qx, qz)
            if y > 1 and "_slab" not in W.get(qx, y - 1, qz) and "air" not in W.get(qx, y - 1, qz):
                W.zet(qx, y - 1, qz, GLOED)
                break


def lantaarnpaal(W, x, y, z, mat=RELING, hoog=2):
    for q in range(hoog):
        W.zet(x, y + q, z, mat)
    W.zet(x, y + hoog, z, LANTAARN)


def kristal(W, basis, top, r0, mat, kern=None, r1=0.4, keep=False):
    """a tapered crystal (tube) from basis to top (3D points), radius r0 -> r1; kern = glowing core (radius - 1)."""
    W.buis([basis, top], [r0, r1], mat, keep=keep)
    if kern and r0 > 1.6:
        bx, by, bz = basis
        tx, ty, tz = top
        top2 = (bx + (tx - bx) * .8, by + (ty - by) * .8, bz + (tz - bz) * .8)
        W.buis([basis, top2], [r0 - 1.0, max(.5, r1)], kern)


def anker(W, id_, x, y, z, wat, yaw=0):
    W.anker(id_, math.floor(x), math.floor(y), math.floor(z), yaw, wat)


# ------------------------------------------------------------------ 0. the land's placeholder on the pillar
def opruimen(W, K):
    """the land's glowing bump on the pillar (and its hollow inside) becomes hall air: the platform is built over it."""
    b = W.box(C[0] - 7, 70, C[1] - 7, C[0] + 7, 80, C[1] + 7)
    sl, x, y, z = b
    m = np.hypot(x + .5 - C[0], z + .5 - C[1]) <= 6.5
    W.v[sl][m] = 0
    W.hl[sl] |= m
    W.holte[sl] &= ~m


# ------------------------------------------------------------------ 1. the ring path round the chasm + spokes
def ringpad(W, K):
    band = K.ledge & (K.rand >= 6) & (K.rand < 10.5)
    rand = band & ((K.rand < 6.8) | (K.rand >= 9.7))
    ii, kk = np.nonzero(band)
    for i, k in zip(ii, kk):
        x, z = i + K.X0, k + K.Z0
        plaveien(W, K, x, z, PAD_RAND if rand[i, k] else PAD)
    K.vrij &= ~band
    midden = band & (K.rand >= 8.0) & (K.rand < 8.7)
    ii, kk = np.nonzero(midden)
    gekozen = []
    for i, k in zip(ii, kk):
        x, z = i + K.X0, k + K.Z0
        if all((x - a) ** 2 + (z - b) ** 2 > 30 for a, b in gekozen):
            gekozen.append((x, z))
            W.zet(x, 69, z, GLOED)


def ringlampen(W, K):
    """crystal lights on the outer side of the ring path, about every 12 blocks, where nothing else stands."""
    buit = K.ledge & (K.rand >= 11) & (K.rand < 12) & K.vrij
    ii, kk = np.nonzero(buit)
    gekozen = []
    for i, k in zip(ii, kk):
        x, z = i + K.X0, k + K.Z0
        if not all(W.lucht(x, y, z) for y in (70, 71, 72)):
            continue
        if all((x - a) ** 2 + (z - b) ** 2 > 144 for a, b in gekozen):
            gekozen.append((x, z))
            kristallamp(W, x, 70, z)
    K.lampen = gekozen


def kristallamp(W, x, y, z):
    W.zet(x, y, z, GLOED)
    W.zet(x, y + 1, z, "amethyst_block")
    W.zet(x, y + 2, z, "amethyst_cluster[facing=up,waterlogged=false]")


# ------------------------------------------------------------------ 2. the platform on the pillar (stand 71) = the arena of the heart fight
def platform(W, K):
    px, pz = PC
    with lucht_filter(W, K):
        def flare(x, y, z):
            r = np.hypot(x - px, z - pz)
            bodem = 66 - 30 * ((RP - r) / 17.5).clip(0, 1) ** 1.5
            return (r <= RP) & (y < 71) & (y >= bodem)
        W.vorm(px - RP - 1, 30, pz - RP - 1, px + RP + 1, 70, pz + RP + 1, flare, A.Laag((62, BASALT), (70, BRUG)))
        # a glowing band in the rim face (seen from everywhere in the hall)
        for t in range(0, 360, 6):
            x, z = hoekpunt(PC, t, RP - .3)
            W.zet(x, 67, z, GLOED)
        # floor (y 70): dark tiles; rings round the arena middle at 7 (warm spots), 11 (pipes), 14 (edge of the fight)
        ax, az = A_HART[0] + .5, A_HART[2] + .5

        def vloer(x, y, z):
            return (np.hypot(x - px, z - pz) <= RP) & (np.floor(y) == 70)
        W.vorm(px - RP, 70, pz - RP, px + RP, 70, pz + RP, vloer, A.Mix(("polished_deepslate", 4), ("deepslate_tiles", 2), seed=21))

        def ring(r0, r1):
            return lambda x, y, z: (np.abs(np.hypot(x - ax, z - az) - (r0 + r1) / 2) <= (r1 - r0) / 2) & (np.floor(y) == 70)
        W.vorm(ax - 15, 70, az - 15, ax + 15, 70, az + 15, ring(13.5, 14.6), LILA)
        W.vorm(ax - 15, 70, az - 15, ax + 15, 70, az + 15, ring(10.6, 11.4), "polished_blackstone")
        W.vorm(ax - 15, 70, az - 15, ax + 15, 70, az + 15, ring(6.6, 7.5), WIT)
        W.vorm(ax - 3, 70, az - 3, ax + 3, 70, az + 3, lambda x, y, z: (np.hypot(x - ax, z - az) <= 2.4) & (np.floor(y) == 70), "pink_concrete")
        W.zet(ax, 70, az, GLOED)
        for (rr, stap) in ((20.5, 24), (27.5, 18)):          # glowing inlays: the floor stays readable (light >= 7)
            for t in range(0, 360, stap):
                gx, gz = hoekpunt(PC, t + stap / 2, rr)
                if math.hypot(gx - HC[0], gz - HC[1]) > 11:
                    W.zet(gx, 70, gz, GLOED)
        for i in range(-30, 31):                             # a loose grid of glowing inlays over the whole deck
            for k in range(-30, 31):
                if not ((i % 6 == 0 and k % 6 == 0) or ((i + 3) % 6 == 0 and (k + 3) % 6 == 0)):
                    continue
                gx, gz = px + i, pz + k
                if math.hypot(gx - px, gz - pz) < RP - 2.5 and math.hypot(gx - HC[0], gz - HC[1]) > 11.5:
                    W.zet(gx, 70, gz, GLOED)
        for t in range(0, 360, 30):                          # round the heart's foot
            gx, gz = hoekpunt(HC, t + 15, 13.5)
            if math.hypot(gx - PC[0], gz - PC[1]) < RP - 2:
                W.zet(gx, 70, gz, GLOED)
        for i in range(4):                                   # the four warm spots (lantern, soup, scarf, glimvis)
            W.zet(ax + math.cos(math.radians(90 * i)) * 7, 70, az + math.sin(math.radians(90 * i)) * 7, GLOED)
        for i in range(3):                                   # the three pipe sockets
            W.zet(ax + math.cos(math.radians(120 * i + 30)) * 11, 70, az + math.sin(math.radians(120 * i + 30)) * 11, IJZER)
        # the heart's foot: a dark-pink ring
        W.vorm(HC[0] - 12, 70, HC[1] - 12, HC[0] + 12, 70, HC[1] + 12,
               lambda x, y, z: (np.abs(np.hypot(x - HC[0], z - HC[1]) - 10.5) <= .8) & (np.hypot(x - px, z - pz) <= RP - 1.5) & (np.floor(y) == 70),
               ROZE_RAND)
        # railing (y 71) with posts and lanterns; gap for the bridge
        for i in range(int(px - RP - 1), int(px + RP + 2)):
            for k in range(int(pz - RP - 1), int(pz + RP + 2)):
                r = math.hypot(i + .5 - px, k + .5 - pz)
                if RP - 1 < r <= RP and not (BRUG_X[0] < i < BRUG_X[1] and k > pz):
                    W.zet(i, 71, k, RELING)
        for t in range(0, 360, 20):
            x, z = hoekpunt(PC, t, RP - .5)
            if BRUG_X[0] - 1 <= x <= BRUG_X[1] + 1 and z > pz:
                continue
            lantaarnpaal(W, x, 71, z, "polished_deepslate", 1)
    # walkable cells (for the checks)
    for i in range(int(px - RP), int(px + RP) + 1):
        for k in range(int(pz - RP), int(pz + RP) + 1):
            if math.hypot(i + .5 - px, k + .5 - pz) <= RP - 1.2 and math.hypot(i + .5 - HC[0], k + .5 - HC[1]) > 11.5:
                W.loop(i, 71, k)
    anker(W, "zone10_hartplatform", *A_HART, "arena middle of the heart fight (stand 71; r 14 clear, rings at 7 / 11 / 14)")


# ------------------------------------------------------------------ 3. De Hartbrug
def hartbrug(W, K):
    x0, x1 = BRUG_X
    rand_z = -3175                                        # about where the ledge is flat again under the bridge

    def boog(z):
        """underside of the deck: three arches (platform -> pier 1 -> pier 2 -> rim)."""
        steun = [BRUG_Z[0], PIJLERS[0], PIJLERS[1], rand_z]
        for za, zb in zip(steun[:-1], steun[1:]):
            if za <= z <= zb:
                t = (z - za) / (zb - za)
                return 56 + 10 * (1 - (2 * t - 1) ** 2)
        return 66
    with lucht_filter(W, K):
        for z in range(BRUG_Z[0], rand_z + 3):
            onder = int(boog(z + .5))
            for x in range(x0, x1 + 1):
                for y in range(onder, 70):
                    W.zet(x, y, z, BASALT if y < 60 else BRUG)
        for zp in PIJLERS:
            W.vorm(x0 - 1, 6, zp - 4, x1 + 1, 66, zp + 4,
                   lambda x, y, z, zp=zp: (np.abs(z - (zp + .5)) + np.abs(x - (x0 + x1 + 1) / 2) * .35 <= 4.2), A.Laag((20, BASALT), (70, BRUG)))
        # glowing dots along both deck sides
        for z in range(BRUG_Z[0] + 2, rand_z, 4):
            W.zet(x0, 67, z, GLOED)
            W.zet(x1, 67, z, GLOED)
    # deck (top y 69, stand 70) from the platform to the forecourt; the first row is a half step up to the platform
    for z in range(BRUG_Z[0], BRUG_Z[1] + 1):
        for x in range(x0, x1 + 1):
            if z == BRUG_Z[0]:
                W.zet(x, 69, z, BRUG)
                if x0 < x < x1:
                    W.zet(x, 70, z, "polished_deepslate_slab[type=bottom,waterlogged=false]")
                    W.loop(x, 71, z)
                else:
                    W.zet(x, 70, z, BRUG)
                    W.zet(x, 71, z, RELING)
                continue
            if x0 < x < x1 or z > rand_z + 6:
                mat = PAD_RAND if (x == (x0 + x1) // 2) else ("polished_deepslate" if z <= rand_z else PAD)
                if x == (x0 + x1) // 2 and z % 12 == 0:
                    mat = GLOED
                if lo(K, x, z) == 70 and z > rand_z:
                    plaveien(W, K, x, z, mat)
                else:
                    W.zet(x, 69, z, mat)
                    W.loop(x, 70, z)
            elif z <= rand_z + 6:
                W.zet(x, 69, z, BRUG)
                W.zet(x, 70, z, RELING)
        bezet(K, (x0 + x1) / 2, z, 7)
    for z in range(BRUG_Z[0] + 4, rand_z + 6, 8):
        for x in (x0, x1):
            lantaarnpaal(W, x, 70, z, "polished_deepslate", 1)
    # the forecourt ends on the ring path: lights at its corners
    for x in (x0 - 1, x1 + 1):
        kristallamp(W, x, 70, BRUG_Z[1] - 2)
    anker(W, "zone10_hartbrug", (x0 + x1) // 2, 70, rand_z + 6, "head of the heart bridge on the south rim")
    anker(W, "zone10_steentje_13", x1 - 1, 70, -3205, "on the heart bridge, under the railing (luistert)")
    anker(W, "zone10_kathedraal", 5060, 70, -3164, "the cathedral (south ring path, west of the bridge head)")


# ------------------------------------------------------------------ 3b. De Mikabrug: the drill crew's iron catwalk from the north rim to the platform
def mikabrug(W, K):
    x0, x1 = 5089, 5093                                  # railings; walk 5090..5092 (stand 71, the platform's level)
    z_plat = int(math.floor(PC[1] - math.sqrt(RP ** 2 - 4)))        # first cell north of the platform
    z_rand = None
    for z in range(z_plat - 20, z_plat - 140, -1):
        if lo(K, 5091, z) == 70 and lo(K, 5089, z) == 70 and lo(K, 5093, z) == 70:
            z_rand = z
            break
    if z_rand is None:
        return
    with lucht_filter(W, K):
        for z in range(z_rand + 1, z_plat + 1):
            for x in range(x0, x1 + 1):
                W.zet(x, 69, z, "polished_blackstone")
                rand = x in (x0, x1)
                W.zet(x, 70, z, "polished_blackstone" if rand else A.Mix(("light_gray_concrete", 3), ("polished_andesite", 2), seed=23))
                if rand:
                    W.zet(x, 71, z, "polished_blackstone_wall")
                else:
                    W.loop(x, 71, z)
            if (z - z_plat) % 9 == 0:
                for x in (x0, x1):
                    W.zet(x, 71, z, "polished_blackstone")
                    W.zet(x, 72, z, LANTAARN)
        # two thin trestles down into the lava, cross-braced
        L = z_plat - z_rand
        for f in (.33, .67):
            zp = int(z_rand + L * f)
            for x in (x0, x1):
                W.vul(x, 6, zp, x, 68, zp, "polished_blackstone")
            for y0 in range(12, 64, 10):
                for (x, y, z, _) in W.lijn((x0, y0, zp), (x1, y0 + 8, zp)):
                    W.zet(x, y, z, MIKA_BALK)
    # the rim end: a slab, then the ledge (half step 71 -> 70.5 -> 70)
    for x in range(x0 + 1, x1):
        W.zet(x, 69, z_rand, "polished_blackstone")
        W.zet(x, 70, z_rand, "polished_blackstone_slab[type=bottom,waterlogged=false]")
        W.loop(x, 71, z_rand)
    for x in (x0, x1):
        W.zet(x, 70, z_rand, "polished_blackstone")
        W.zet(x, 71, z_rand, LANTAARN)
    W.zet(x0 - 1, 70, z_rand - 1, "polished_blackstone_wall")
    W.zet(x1 + 1, 70, z_rand - 1, "polished_blackstone_wall")
    pad_lijn(W, K, [(5091.5, z_rand - 1), (5091.5, z_rand - 14)], 3)
    for z in range(z_rand - 2, z_plat + 2):
        bezet(K, 5091, z, 3)
    # the platform railing: a gap where the catwalk arrives
    for x in range(x0 + 1, x1):
        for z in range(z_plat - 1, z_plat + 3):
            if "wall" in W.get(x, 71, z) or "lantern" in W.get(x, 72, z):
                W.zet(x, 71, z, None)
                W.zet(x, 72, z, None)


# ------------------------------------------------------------------ 4. Het Bergeshart
def hart_r(y):
    y = np.asarray(y, float)
    r = 8.0 + 2.6 * sm(71, 92, y) - 2.4 * sm(100, 150, y)
    return np.where(y > 150, r * np.clip((206 - y) / 56, 0, 1), r)


def hart(W, K):
    hx, hz = HC
    with lucht_filter(W, K, lava=False):
        def spits(x, y, z):
            d = np.hypot(x - hx, z - hz)
            a = np.arctan2(z - hz, x - hx) - math.radians(15)
            s = 2 * math.pi / 6
            a = (a + s / 2) % s - s / 2
            dh = d * np.cos(a) / math.cos(math.pi / 6)
            return (dh <= hart_r(y)) & (y >= 71)
        b = W.box(hx - 12, 71, hz - 12, hx + 12, 207, hz + 12)
        sl, x, y, z = b
        xm, ym, zm = x + .5, y + .5, z + .5
        m = spits(xm, ym, zm)
        r = hart_r(ym)
        d = np.hypot(xm - hx, zm - hz)
        a = np.arctan2(zm - hz, xm - hx) - math.radians(15)
        s = 2 * math.pi / 6
        aa = (a + s / 2) % s - s / 2
        dh = d * np.cos(aa) / math.cos(math.pi / 6)
        schil = m & (dh > r - 1.05)
        hoek = schil & (np.abs(np.abs(aa) - s / 2) < .16)
        kern = m & ~schil
        W.put(sl, kern, GLOED, x, y, z)
        W.put(sl, schil & ~hoek, GLAS, x, y, z)
        W.put(sl, hoek, GLAS2, x, y, z)
        # side crystals branching higher up (never over the arena floor): (angle, from y, tilt from vertical, length, radius)
        takken = [(90, 96, 26, 74, 5.0), (52, 88, 38, 58, 4.2), (128, 90, 36, 62, 4.4), (12, 84, 48, 44, 3.6), (168, 86, 46, 46, 3.6),
                  (32, 112, 24, 42, 3.0), (148, 114, 22, 40, 3.0), (212, 124, 30, 30, 2.6), (328, 122, 30, 30, 2.6), (75, 140, 16, 34, 2.4)]
        for (h, yb, tilt, L, r0) in takken:
            dx, dz = math.cos(math.radians(h)), -math.sin(math.radians(h))
            st, ct = math.sin(math.radians(tilt)), math.cos(math.radians(tilt))
            p0 = (hx + dx * 2, yb, hz + dz * 2)
            p1 = (hx + dx * (2 + L * st), yb + L * ct, hz + dz * (2 + L * st))
            W.buis([p0, p1], [r0, .5], GLAS)
            W.buis([p0, (p0[0] + (p1[0] - p0[0]) * .85, p0[1] + (p1[1] - p0[1]) * .85, p0[2] + (p1[2] - p0[2]) * .85)], [r0 - 1.1, .4], GLOED)
        # small crystals round the foot (north-east, north-west, east, west: the south half is the arena)
        for h in (0, 38, 142, 180, 62, 118):
            bx, bz = hoekpunt(HC, h, 10.5)
            if math.hypot(bx - PC[0], bz - PC[1]) > RP - 3:
                continue
            tx, tz = hoekpunt(HC, h, 13.5)
            kristal(W, (bx, 71, bz), (tx, 71 + 6 + (h % 5), tz), 1.6, GLAS2)
        # the iron collars where the booms go in
        for yc in (99, 100, 101, 106, 107):
            W.vorm(hx - 13, yc, hz - 13, hx + 13, yc, hz + 13,
                   lambda x, y, z: (np.abs(np.hypot(x - hx, z - hz) - (float(hart_r(y.mean())) + 1.3)) <= .7), IJZER)
    bezet(K, hx, hz, 14)
    anker(W, "zone10_bergeshart", hx, 100, hz, "the Bergeshart (inside the crystal, on its axis)")


# ------------------------------------------------------------------ 5. the eight crystal columns (out of the lava, at the rim, to the vault)
ZUIL_HOEKEN = (10, 55, 100, 140, 215, 250, 290)


def randpunt(K, hoek, r0=40):
    """first flat ledge cell along a ray from the hall middle."""
    for r in np.arange(r0, 260, .5):
        x, z = hoekpunt(C, hoek, r)
        i, k = math.floor(x) - K.X0, math.floor(z) - K.Z0
        if K.ledge[i, k]:
            return x, z, r
    return None


def zuil(W, K, cx, cz, r0, seed):
    ci, ck = math.floor(cx) - K.X0, math.floor(cz) - K.Z0
    top = int(K.hi[max(0, ci - 8):ci + 9, max(0, ck - 8):ck + 9].max()) + 2
    plaf = int(K.hi[ci, ck])
    hoek0 = math.radians(seed * 13 % 60)
    with lucht_filter(W, K):
        b = W.box(cx - r0 - 7, 6, cz - r0 - 7, cx + r0 + 7, top, cz + r0 + 7)
        sl, x, y, z = b
        xm, ym, zm = x + .5, y + .5, z + .5
        d = np.hypot(xm - cx, zm - cz)
        a = np.arctan2(zm - cz, xm - cx) - hoek0
        s = 2 * math.pi / 6
        aa = (a + s / 2) % s - s / 2
        dh = d * np.cos(aa) / math.cos(math.pi / 6)
        r = r0 + 6.0 * sm(plaf - 22, plaf + 2, ym) + 1.2 * sm(40, 6, ym)
        m = dh <= r
        rand = m & (dh > r - 1.1)
        hoek = rand & (np.abs(np.abs(aa) - s / 2) < .2)
        vlak = np.floor((a + s / 2) / s).astype(int) % 2 == 0        # every other face has a glowing vein up its middle
        ader = rand & vlak & (np.abs(aa) < .09)
        ring = rand & (((y - 2) % 9) == 0)
        W.put(sl, m & ~rand, "pink_concrete", x, y, z)
        W.put(sl, rand & ~hoek & ~ring & ~ader, ROZE, x, y, z)
        W.put(sl, hoek & ~ring, ROZE_RAND, x, y, z)
        W.put(sl, ring | (ader & ~hoek), GLOED, x, y, z)
    bezet(K, cx, cz, r0 + 3)


def zuilen(W, K):
    K.zuilen = []
    for n, h in enumerate(ZUIL_HOEKEN):
        p = randpunt(K, h)
        if p is None:
            continue
        x, z, r = p
        cx, cz = hoekpunt(C, h, r - 1.5)
        zuil(W, K, cx, cz, 6.0, n + 1)
        K.zuilen.append((cx, cz))
    zuil(W, K, ZUIL_W[0], ZUIL_W[1], 7.0, 9)


# ------------------------------------------------------------------ 6. De Zuiltrap (half steps round the west column) -> Het Hartbalkon
TRAP_R = (8.3, 11.6, 12.6)        # column surface, walkable outer edge, railing
TRAP_PITCH = 24.0
TRAP_START = 180.0                 # the foot on the ledge side (west)
TRAP_TOP = 170.0


def trap_h(phi):
    return 70 + (phi - TRAP_START) / 360.0 * TRAP_PITCH


def zuiltrap(W, K):
    cx, cz = ZUIL_W
    hart_hoek = richting(ZUIL_W, HC)
    # the balcony: where the stair passes the heart-facing side in its 4th turn
    phi_b = hart_hoek % 360
    while trap_h(phi_b) < 140:
        phi_b += 360
    s_b = round(trap_h(phi_b) * 2) / 2
    if s_b != int(s_b):
        s_b += .5
    balkon = (phi_b, s_b)
    phi_top = TRAP_START + (TRAP_TOP - 70) / TRAP_PITCH * 360
    R0, R1, R2 = TRAP_R
    with lucht_filter(W, K):
        for i in range(int(cx - R2 - 8), int(cx + R2 + 9)):
            for k in range(int(cz - R2 - 8), int(cz + R2 + 9)):
                dx, dz = i + .5 - cx, k + .5 - cz
                r = math.hypot(dx, dz)
                th = math.degrees(math.atan2(-dz, dx)) % 360
                # balcony cells
                dphi = (th - (phi_b % 360) + 180) % 360 - 180
                if R2 < r <= 18.5 and -16 <= dphi <= 30:
                    y = int(s_b) - 1
                    W.zet(i, y, k, WIT if r < 17.5 else ROZE_RAND)
                    if r > 17.5 or dphi < -15 or dphi > 29:
                        W.zet(i, y + 1, k, "polished_blackstone_wall" if r > 17.5 else RELING)
                    else:
                        W.loop(i, y + 1, k)
                    for q in range(1, 1 + int(min(8, (r - R2) * 1.2))):       # bracket under it
                        W.zet(i, y - q, k, ROZE)
                    continue
                if not (R0 < r <= R2):
                    continue
                ii, kk = i - K.X0, k - K.Z0
                dl = (th - TRAP_START) % 360
                if dl > 320 or dl < 8:
                    # the landing at the foot (stand 70, level with the ledge), solid down to the slope under it
                    if r <= R1 or not K.ledge[ii, kk]:
                        W.zet(i, 69, k, "polished_deepslate")
                        for q in range(max(int(K.lo[ii, kk]), 55), 69):
                            W.zet(i, q, k, BRUG)
                        if r <= R1:
                            W.loop(i, 70, k)
                    if r > R1 and not K.ledge[ii, kk] and dl > 320 and dl < 345:
                        W.zet(i, 70, k, RELING)
                phi = th
                while phi < TRAP_START - 1e-6:
                    phi += 360
                while phi <= phi_top:
                    h = trap_h(phi)
                    s = round(h * 2) / 2
                    if s <= 70.0:
                        phi += 360
                        continue
                    y = int(math.floor(s)) if s % 1 else int(s) - 1
                    if r > R1 and (s < 75 and (K.ledge[ii, kk] or dl < 40)):
                        pass                                 # no railing where the first steps rise from the ledge
                    elif r > R1:
                        # railing: a full block at the step's top, wall on it; glowing posts every 30 degrees; gap at the balcony
                        yb = int(math.ceil(s)) - 1
                        W.zet(i, yb, k, BRUG)
                        gat = abs((th - (phi_b % 360) + 180) % 360 - 180) < 7 and abs(s - s_b) < 3
                        if not gat:
                            post = (th % 30) < 3.2
                            W.zet(i, yb + 1, k, GLOED if post else RELING)
                    else:
                        if s % 1:
                            W.zet(i, y, k, "polished_deepslate_slab[type=bottom,waterlogged=false]")
                        else:
                            W.zet(i, y, k, "polished_deepslate")
                        W.loop(i, int(math.ceil(s)), k)
                        # on the ledge: solid under the first steps (no crawl space)
                        if K.ledge[i - K.X0, k - K.Z0] and s < 80:
                            for q in range(70, y):
                                W.zet(i, q, k, BRUG)
                    phi += 360
    # the top landing (steentje 15) and the rups halfway
    tx, tz = hoekpunt(ZUIL_W, phi_top % 360, 9.5)
    s_top = round(trap_h(phi_top) * 2) / 2
    anker(W, "zone10_steentje_15", tx, math.ceil(s_top), tz, "top of the west crystal column, last step of De Zuiltrap (stemvorkje)")
    bx, bz = hoekpunt(ZUIL_W, phi_b % 360, 15)
    anker(W, "zone10_hartbalkon", bx, s_b, bz, "Het Hartbalkon: the highest ledge, facing the heart (uitkijkpunt)")
    phi_r = TRAP_START + 40 / TRAP_PITCH * 360
    rx, rz = hoekpunt(ZUIL_W, phi_r % 360, 9.5)
    s_r = round(trap_h(phi_r) * 2) / 2
    anker(W, "zone10_rups", rx, math.ceil(s_r), rz, "the glimrups stuck in a crystal, 40 up De Zuiltrap")
    gx, gz = hoekpunt(ZUIL_W, phi_r % 360, 6.6)
    with lucht_filter(W, K):
        kristal(W, (gx, math.ceil(s_r), gz), (gx + 1, math.ceil(s_r) + 5, gz), 1.6, WIT, GLOED)
    fx, fz = hoekpunt(ZUIL_W, TRAP_START + 4, 9.5)
    anker(W, "zone10_zuiltrap", fx, 70, fz, "foot of De Zuiltrap (spiral of half steps round the west column)")
    K.trapvoet = (fx, fz)
    W.notities["balkon"] = balkon


# ------------------------------------------------------------------ 7. the three Mika drill towers
def torens(W, K):
    namen = {1: "zone10_parmezaan", 2: "zone10_ricotta", 3: "zone10_feta"}
    hx, hz = HC
    for n, (tx, tz) in TOREN.items():
        tx, tz = tx + .5, tz + .5
        naar = richting((tx, tz), (hx, hz))
        ux, uz = math.cos(math.radians(naar)), -math.sin(math.radians(naar))
        with lucht_filter(W, K, lava=False):
            # four posts, frames every 8, diagonal braces on each face
            for sx in (-3, 3):
                for sz in (-3, 3):
                    W.vul(tx + sx, 70, tz + sz, tx + sx, 113, tz + sz, MIKA_PAAL)
            for yy in range(77, 114, 8):
                for q in range(-3, 4):
                    for (ax, az) in ((q, -3), (q, 3), (-3, q), (3, q)):
                        W.zet(tx + ax, yy, tz + az, MIKA_BALK)
            for y0 in range(69, 109, 8):
                for f, (p, q) in enumerate((((-3, -3), (3, -3)), ((3, -3), (3, 3)), ((3, 3), (-3, 3)), ((-3, 3), (-3, -3)))):
                    a0, a1 = (p, q) if (y0 // 8 + f) % 2 else (q, p)
                    for (x, y, z, _) in W.lijn((tx + a0[0], y0 + 1, tz + a0[1]), (tx + a1[0], y0 + 8, tz + a1[1])):
                        W.zet(x, y, z, MIKA_BALK)
            # winch house
            W.vul(tx - 4, 114, tz - 4, tx + 4, 119, tz + 4, MIKA_HUIS)
            W.vul(tx - 4, 120, tz - 4, tx + 4, 120, tz + 4, "light_gray_concrete")
            for q in range(-4, 5, 2):
                for (ax, az) in ((q, -4), (q, 4), (-4, q), (4, q)):
                    W.zet(tx + ax, 117, tz + az, "black_concrete")
            # the boom into the heart, collars every 10, a drill bit at the end
            hy = 100.5
            hr = float(hart_r(hy))
            ex, ez = hx - ux * (hr - 2.5), hz - uz * (hr - 2.5)
            sx_, sz_ = tx + ux * 4, tz + uz * 4
            W.buis([(sx_, 116.5, sz_), (ex, hy, ez)], 1.4, MIKA_HUIS)
            L = math.hypot(ex - sx_, ez - sz_)
            for t in np.arange(10, L - 8, 10):
                f = t / L
                p = (sx_ + (ex - sx_) * f, 116.5 + (hy - 116.5) * f, sz_ + (ez - sz_) * f)
                q_ = (sx_ + (ex - sx_) * (f + 1.2 / L), 116.5 + (hy - 116.5) * (f + 1.2 / L), sz_ + (ez - sz_) * (f + 1.2 / L))
                W.buis([p, q_], 2.0, IJZER)
            bx0, bz0 = hx - ux * (hr + 5), hz - uz * (hr + 5)
            W.buis([(bx0, hy, bz0), (hx - ux * (hr - 3.5), hy, hz - uz * (hr - 3.5))], [2.4, .5], "polished_blackstone")
        # at the foot, on the path side: the drill head (boorkop) on its cradle, the engine house, the anchor
        px, pz = tx + ux * 7.5, tz + uz * 7.5
        with lucht_filter(W, K, lava=False):
            W.vul(px - 2, 70, pz - 2, px + 2, 70, pz + 2, "polished_blackstone_slab[type=bottom,waterlogged=false]")

            def boor(x, y, z):
                r = 2.4 * (1 - (y - 70.5) / 6.5)
                return np.hypot(x - px, z - pz) <= r

            def spiraal(W_, x, y, z):
                a = np.arctan2(z - pz, x - px)
                return np.where(((a * 3 / math.pi + y * .7) % 2) < 1, W_.id(IJZER), W_.id(MIKA_PAAL))
            W.vorm(px - 3, 71, pz - 3, px + 3, 76, pz + 3, boor, lambda x, y, z: spiraal(W, x, y, z))
            ox, oz = tx - ux * 6, tz - uz * 6                           # engine house on the far side
            W.vul(ox - 2, 70, oz - 2, ox + 2, 73, oz + 2, MIKA_HUIS)
            W.vul(ox - 2, 74, oz - 2, ox + 2, 74, oz + 2, "light_gray_concrete")
            W.zet(ox, 75, oz, "lantern[hanging=false,waterlogged=false]")
        bezet(K, tx, tz, 11)
        bezet(K, px, pz, 5)
        sx2, sz2 = px + ux * 3.5, pz + uz * 3.5
        anker(W, f"zone10_boortoren_{n}", sx2, 70, sz2, f"foot of drill tower {n}: the drill head (boorkop) for the candy")
        nx_, nz_ = px - uz * 3.5, pz + ux * 3.5
        anker(W, namen[n], nx_, 70, nz_, f"boorknecht at drill tower {n}")
        lantaarnpaal(W, px + uz * 3.5, 70, pz - ux * 3.5, "polished_blackstone_wall", 2)
        pad_lijn(W, K, [(sx2, sz2), (sx2 + ux * 6, sz2 + uz * 6)], 3)
        # the grey Persleiding: from the engine house toward the wall (towers 1, 2) or along gallery 5-6 (tower 3)
        persleiding(W, K, n, (ox, oz), (-ux, -uz))


def persleiding(W, K, n, start, rich):
    ox, oz = start
    if n == 3:
        g = [g for g in V.GAL if g["van"] == "kathedraal"][0]
        (ax, az), (bx, bz) = g["A"], g["B"]
        L = math.hypot(bx - ax, bz - az)
        ux, uz = (bx - ax) / L, (bz - az) / L
        nx, nz = uz, -ux                                   # left of the gallery = north side
        w0 = (ax - ux * 18 + nx * 10, az - uz * 18 + nz * 10)
        w1 = (ax + nx * 10, az + nz * 10)
        w2 = (bx + ux * 4 + nx * 10, bz + uz * 4 + nz * 10)
        pts = [(ox, 76, oz), (ox, 84, oz), (w0[0], 84, w0[1]), (w1[0], 84, w1[1]), (w2[0], 91, w2[1])]
    else:
        pts = [(ox, 76, oz), (ox, 80, oz)]
        x, z = ox, oz
        for _ in range(120):
            x, z = x + rich[0], z + rich[1]
            i, k = math.floor(x) - K.X0, math.floor(z) - K.Z0
            if K.hi[i, k] < 84:
                break
        pts.append((x + rich[0] * 3, 80, z + rich[1] * 3))
    with lucht_filter(W, K, lava=False):
        W.buis(pts, 1.6, LEIDING)
        for p, q in zip(pts[:-1], pts[1:]):
            L = math.dist(p, q)
            for t in np.arange(6, L, 9):
                f = t / L
                c = tuple(p[j] + (q[j] - p[j]) * f for j in range(3))
                d = tuple(p[j] + (q[j] - p[j]) * min(1, f + .9 / L) for j in range(3))
                W.buis([c, d], 2.1, IJZER)
                fl = lo(K, c[0], c[2])
                if 0 < fl <= c[1] - 3 and abs(q[1] - p[1]) < 1:       # a leg down to the floor
                    for y in range(fl, int(c[1]) - 1):
                        W.zet(c[0], y, c[2], MIKA_PAAL)


# ------------------------------------------------------------------ 8. De Kristalreus' bed in a niche of shards
def reuzenbed(W, K):
    bx, bz = RB
    y = lo(K, bx, bz)
    opening = richting(RB, C) - 15
    # the bed: a mosaic of shards in the floor (flush), a calcite pillow at the west end
    for i in range(-10, 11):
        for k in range(-10, 11):
            r = math.hypot(i, k * 1.25)
            if r > 9.5:
                continue
            x, z = bx + i, bz + k
            if lo(K, x, z) != y:
                continue
            kussen = math.hypot(i + 6.5, k * 1.1) < 3.2
            h = float(A.hash3(x, 3, z, 31))
            mat = "calcite" if kussen else ("pink_concrete" if h < .45 else "pink_terracotta" if h < .7 else "magenta_terracotta" if h < .85
                                            else WIT)
            if abs(r - 9) < .5 and (i * 7 + k * 3) % 5 == 0:
                mat = GLOED
            W.zet(x, y - 1, z, mat)
    bezet(K, bx, bz, 26)
    rng = np.random.default_rng(14)
    with lucht_filter(W, K, lava=False):
        # the ring of shards (r 18..24) with an opening toward the chasm
        for t in range(0, 360, 9):
            d = (t - opening + 180) % 360 - 180
            if abs(d) < 34:
                continue
            r = 18.5 + rng.uniform(0, 5)
            x, z = hoekpunt(RB, t, r)
            if lo(K, x, z) != y:
                continue
            hgt = rng.uniform(7, 22) * (1.25 if abs(d) > 120 else 1)
            lean = rng.uniform(.15, .45)
            ox_, oz_ = hoekpunt(RB, t, r + hgt * lean)
            mat = [ROZE, WIT, LILA, ROZE][t // 9 % 4]
            kristal(W, (x, y - 1, z), (ox_, y + hgt, oz_), rng.uniform(1.6, 2.8), mat, GLOED if t % 27 == 0 else None)
        # crystals hanging from the vault over the bed (the "hood" of the niche)
        for j in range(9):
            t = rng.uniform(0, 360)
            r = rng.uniform(4, 20)
            x, z = hoekpunt(RB, t, r)
            c = int(K.hi[math.floor(x) - K.X0, math.floor(z) - K.Z0])
            if c < y + 30:
                continue
            L = rng.uniform(8, 18)
            kristal(W, (x, c + 2, z), (x + rng.uniform(-3, 3), c - L, z + rng.uniform(-3, 3)), rng.uniform(1.5, 2.6), ROZE, GLOED)
    # spoke from the ring path through the opening
    ex, ez = hoekpunt(RB, opening, 17)
    fx, fz = hoekpunt(RB, opening, 34)
    pad_lijn(W, K, [(fx, fz), (ex, ez)], 3)
    anker(W, "zone10_reuzenbed", bx, y, bz, "De Kristalreus' bed (arena r 16 clear)")
    sx, sz = hoekpunt(RB, opening + 180, 14.5)
    anker(W, "zone10_steentje_14", sx, y, sz, "in De Kristalreus' niche, at the head end of his bed (snurkt)")


# ------------------------------------------------------------------ 9. the Kristalstemmen stage
def stemkristallen(W, K):
    sx, sz = KS
    y = lo(K, sx, sz)
    naar = richting(KS, C)
    # stage: r <= 5.5 full (stand 71), ring to 6.5 a slab (half step from every side)
    for i in range(-7, 8):
        for k in range(-7, 8):
            r = math.hypot(i, k)
            x, z = sx + i, sz + k
            if r <= 5.5:
                W.zet(x, y, z, GLOED if (r < .7 or (abs(r - 4) < .3 and (i == 0 or k == 0))) else
                      (LILA if (abs(i) == abs(k) or i == 0 or k == 0) else WIT))
                W.loop(x, y + 1, z)
            elif r <= 6.6:
                W.zet(x, y, z, "smooth_quartz_slab[type=bottom,waterlogged=false]")
                W.loop(x, y + 1, z)
    bezet(K, sx, sz, 14)
    hoogte = (8, 10, 12, 14, 12, 10, 8)
    with lucht_filter(W, K, lava=False):
        for n in range(7):
            h = naar - 75 + 25 * n
            cx, cz = hoekpunt(KS, h, 11)
            cx, cz = math.floor(cx) + .5, math.floor(cz) + .5
            top = y + hoogte[n]
            W.vorm(cx - 2, y - 1, cz - 2, cx + 2, top - 3, cz + 2, lambda x, yy, z: np.hypot(x - cx, z - cz) <= 1.5, STEM)
            W.vul(cx, y - 1, cz, cx, top - 3, cz, GLOED)
            W.vorm(cx - 1, top - 2, cz - 1, cx + 1, top - 2, cz + 1, lambda x, yy, z: np.hypot(x - cx, z - cz) <= 1.0, LILA)
            W.zet(cx, top - 1, cz, "amethyst_block")
            W.zet(cx, top, cz, "amethyst_cluster[facing=up,waterlogged=false]")
            for j, dh in enumerate((-40, 50)):
                bx_, bz_ = hoekpunt((cx, cz), h + dh, 1.8)
                ex_, ez_ = hoekpunt((cx, cz), h + dh, 3.0)
                kristal(W, (bx_, y, bz_), (ex_, y + 3 + (n + j) % 3, ez_), .9, LILA if j else WIT)
            anker(W, f"zone10_kristal_{n + 1}", cx, y, cz, f"Kristalstemmen crystal {n + 1} (foot; the game aims at +3)")
            bezet(K, cx, cz, 4)
    zx, zz = hoekpunt(KS, naar + 12.5, 13.5)
    anker(W, "zone10_zoemtoon", zx, y, zz, "Hartwachtster Zoemtoon, hiding between the singing crystals on the south rim")
    anker(W, "zone10_kristalstemmen", sx, y + 1, sz, "Kristalstemmen: the middle of the stage (stand)")
    # spoke: from the stage round the east end of the arc to the ring path
    p1 = hoekpunt(KS, naar - 120, 9.5)
    p2 = hoekpunt(KS, naar - 95, 17)
    rp = None
    for r in np.arange(0, 40, .5):
        q = hoekpunt(p2, naar, r)
        i, k = math.floor(q[0]) - K.X0, math.floor(q[1]) - K.Z0
        if K.rand[i, k] < 9:
            rp = q
            break
    pad_lijn(W, K, [p1, p2, rp or hoekpunt(p2, naar, 12)], 3)
    for t in range(0, 360, 45):
        lx, lz = hoekpunt(KS, t + 22, 8.5)
        if abs((t + 22 - naar + 180) % 360 - 180) > 90:
            kristallamp(W, lx, y, lz)


# ------------------------------------------------------------------ 10. the campfire by the bridge
def kampvuur(W, K):
    x, z = CF
    y = lo(K, x, z)
    for i in range(-3, 4):
        for k in range(-3, 4):
            if i * i + k * k <= 6:
                W.zet(x + i, y - 1, z + k, "polished_basalt[axis=y]" if i * i + k * k > 1 else "smooth_basalt")
    W.zet(x, y, z, KAMPVUUR)
    for (i, k, ax) in ((-3, 0, "z"), (3, 0, "z"), (0, -3, "x")):
        for j in (-1, 0, 1):
            W.zet(x + i + (j if ax == "x" else 0), y, z + k + (j if ax == "z" else 0), f"stripped_spruce_log[axis={ax}]")
    W.zet(x - 4, y, z + 3, "barrel[facing=up,open=false]")
    W.zet(x - 4, y + 1, z + 3, "barrel[facing=up,open=false]")
    W.zet(x - 3, y, z + 4, "barrel[facing=up,open=false]")
    lantaarnpaal(W, x + 4, y, z + 3, "spruce_fence", 2)
    W.bord(x + 1, y, z + 4, ["Even zitten.", "Het hart", "klopt nog.", "Langzaam."], hout="spruce", rot=8)
    bezet(K, x, z, 7)
    anker(W, "zone10_kampvuur_kathedraal", x, y, z, "campfire block on the south rim, by the heart bridge")
    # spoke from gallery 3-5 to the ring path (past the campfire)
    pad_lijn(W, K, [(5118, -3121), (5118, -3140), (5112, -3156), (5104, -3166)], 5, PAD, PAD_RAND)
    for zz in (-3128, -3142):
        kristallamp(W, 5122, 70, zz)


# ------------------------------------------------------------------ 11. drill holes in the walls (kk3)
BOOR_HOEKEN = (238, 262, 205, 160, 100, 45, 2, 318)


def boorgaten(W, K):
    for n, h in enumerate(BOOR_HOEKEN, start=1):
        p = randpunt(K, h)
        if p is None:
            continue
        stand = None
        for r in np.arange(p[2], p[2] + 160, .5):
            x, z = hoekpunt(C, h, r)
            i, k = math.floor(x) - K.X0, math.floor(z) - K.Z0
            if not (0 <= i < K.lo.shape[0] and 0 <= k < K.lo.shape[1]) or K.lo[i, k] != 70 or K.hi[i, k] < 73:
                break
            stand = (x, z, r)
        if stand is None:
            continue
        x, z, r = stand
        ux, uz = math.cos(math.radians(h)), -math.sin(math.radians(h))
        gegraven = 0
        for d in np.arange(.5, 8, .5):
            qx, qz = x + ux * d, z + uz * d
            for y in (71, 72):
                for s in (-.5, .5):
                    gx, gz = qx - uz * s, qz + ux * s
                    if not W.lucht(gx, y, gz):
                        W.graaf(gx, y, gz)
                        gegraven += 1
            if gegraven >= 12:
                break
        anker(W, f"zone10_boorgat_{n}", x, 70, z, f"drill hole {n} in the wall (kk3: fill with gloeimos)")
        W.zet(x, 69, z, GLOED)                               # a glowing patch in the floor in front of the hole
        bezet(K, x, z, 3)


# ------------------------------------------------------------------ 12. gloeimos (plukken, BOUWPLAN10 3.3) on the ledges
MOS = ((5135, -3400), (5232, -3290), (4930, -3300), (5000, -3125))


def gloeimos(W, K):
    rng = np.random.default_rng(5)
    for (mx, mz) in MOS:
        for i in range(-9, 10):
            for k in range(-9, 10):
                x, z = mx + i, mz + k
                ii, kk = x - K.X0, z - K.Z0
                if not K.ledge[ii, kk] or not K.vrij[ii, kk]:
                    continue
                v = math.hypot(i, k) / 8.0 + .35 * float(A.vnoise(np.array([x]), np.array([z]), 5, 41)[0])
                if v > 1:
                    continue
                W.zet(x, 69, z, "moss_block")
                h = rng.uniform()
                if h < .18:
                    W.zet(x, 70, z, "glow_lichen[down=true,east=false,north=false,south=false,up=false,waterlogged=false,west=false]")
                elif h < .45:
                    W.zet(x, 70, z, "moss_carpet")
        W.notities.setdefault("gloeimos", []).append((mx, 70, mz))


# ------------------------------------------------------------------ 13. big crystals out of the lava, clusters on the ledges
def kloofkristallen(W, K):
    rng = np.random.default_rng(9)
    hoeken = (30, 75, 120, 160, 200, 235, 320, 345)
    with lucht_filter(W, K):
        for n, h in enumerate(hoeken):
            p = randpunt(K, h)
            if p is None:
                continue
            x, z = hoekpunt(C, h, p[2] - rng.uniform(10, 22))
            hgt = rng.uniform(45, 95)
            lean = rng.uniform(.1, .3)
            tx, tz = hoekpunt(C, h, p[2] - 10 - hgt * lean * .4)
            tx += rng.uniform(-6, 6)
            mat = (ROZE, WIT, LILA)[n % 3]
            kristal(W, (x, 6, z), (tx, 6 + hgt, tz), rng.uniform(3.5, 6), mat, GLOED)
            for j in range(2):
                kristal(W, (x + rng.uniform(-4, 4), 6, z + rng.uniform(-4, 4)), (x + rng.uniform(-14, 14), 6 + hgt * rng.uniform(.3, .55),
                        z + rng.uniform(-14, 14)), rng.uniform(1.8, 3), mat, GLOED)


def randkristallen(W, K):
    rng = np.random.default_rng(3)
    kandidaat = K.ledge & K.vrij & (K.rand >= 12) & (K.hi >= 84)
    ii, kk = np.nonzero(kandidaat)
    orde = rng.permutation(len(ii))
    gekozen = []
    with lucht_filter(W, K, lava=False):
        for j in orde:
            i, k = ii[j], kk[j]
            if not K.vrij[max(0, i - 5):i + 6, max(0, k - 5):k + 6].all():
                continue
            x, z = i + K.X0 + .5, k + K.Z0 + .5
            if any((x - a) ** 2 + (z - b) ** 2 < 15 ** 2 for a, b in gekozen):
                continue
            gekozen.append((x, z))
            if len(gekozen) > 70:
                break
            dichtbij = K.rand[i, k] < 26
            n = rng.integers(2, 5)
            mat = (ROZE, WIT, LILA, ROZE)[len(gekozen) % 4]
            for q in range(n):
                h = rng.uniform(0, 360)
                hgt = rng.uniform(3, 7) if dichtbij else rng.uniform(5, 14)
                bx, bz = hoekpunt((x, z), h, rng.uniform(0, 1.8))
                ex, ez = hoekpunt((x, z), h, rng.uniform(1, 2) + hgt * rng.uniform(.15, .45))
                kristal(W, (bx, 69, bz), (ex, 70 + hgt, ez), rng.uniform(.9, 1.9) if dichtbij else rng.uniform(1.4, 2.6), mat,
                        GLOED if q == 0 and not dichtbij else None)
            bezet(K, x, z, 4)


# ------------------------------------------------------------------ 14. gallery 5-6 and Het Laatste Kampvuur
def galerij56(W, K):
    g = [g for g in V.GAL if g["van"] == "kathedraal"][0]
    (ax, az), (bx, bz) = g["A"], g["B"]
    L = math.hypot(bx - ax, bz - az)
    ux, uz = (bx - ax) / L, (bz - az) / L
    nx, nz = uz, -ux                                       # north side of the gallery

    def p(t, s):
        return ax + ux * t + nx * s, az + uz * t + nz * s
    # the path: from the ring path in the hall up the ramp to the end of this slice's part (just before hall 6)
    start = None
    for t in np.arange(0, 60, .5):
        q = p(-t, 0)
        i, k = math.floor(q[0]) - K.X0, math.floor(q[1]) - K.Z0
        if K.rand[i, k] and K.rand[i, k] < 9:
            start = q
            break
    pad_lijn(W, K, [start or p(-30, 0), p(0, 0), p(L + 2, 0)], 6, PAD, PAD_RAND, inleg_stap=4)
    for t in list(np.arange(2, L - 8, 7)) + [L - 8.5]:
        for s in (-4, 4):
            if s > 0 and abs(t - L * .5) < 10:
                continue
            q = p(t + (4.5 if s > 0 else 0), s)
            lantaarnpaal(W, q[0], lo(K, *q), q[1], "deepslate_brick_wall", 2)
    # Het Laatste Kampvuur: on the north side halfway (path s -3..3; fire s 5.5, tent s 8..13, kettle east of the fire)
    t0 = L * .5
    with lucht_filter(W, K, lava=False):
        fx, fz = p(t0, 5.5)
        fx, fz = math.floor(fx) + .5, math.floor(fz) + .5
        y = lo(K, fx, fz)
        for i in range(-2, 3):
            for k in range(-2, 3):
                if i * i + k * k <= 5:
                    yy = lo(K, fx + i, fz + k)
                    if yy > 0 and "slab" not in W.get(fx + i, yy - 1, fz + k):
                        W.v[math.floor(fx + i) - K.X0, yy - 1, math.floor(fz + k) - K.Z0] = W.id("smooth_basalt")
        W.zet(fx, y, fz, KAMPVUUR)
        anker(W, "zone10_kampvuur_laatste_vuur", fx, y, fz, "campfire block of Het Laatste Kampvuur (gallery 5-6)")
        # benches (spruce stairs, backs away from the fire) west and east of it
        for (t, f) in ((-3, "west" if ux > 0 else "east"), (3, "east" if ux > 0 else "west")):
            for j in (-1, 0, 1):
                q = p(t0 + t, 5.5 + j)
                W.zet(q[0], lo(K, *q), q[1], f"spruce_stairs[facing={f},half=bottom,shape=straight,waterlogged=false]")
        # the kettle: a cauldron of soup under a crossbar on two posts, a chain down to it
        kx, kz = p(t0 + 1.5, 8.0)
        kx, kz = math.floor(kx) + .5, math.floor(kz) + .5
        ky = lo(K, kx, kz)
        W.zet(kx, ky, kz, "water_cauldron[level=3]")
        as_ = "x" if abs(ux) > abs(uz) else "z"
        dx, dz = (1, 0) if as_ == "x" else (0, 1)
        for s in (-1, 1):
            for yy in range(lo(K, kx + dx * s, kz + dz * s), ky + 3):
                W.zet(kx + dx * s, yy, kz + dz * s, "spruce_fence")
        for s in (-1, 0, 1):
            W.zet(kx + dx * s, ky + 3, kz + dz * s, f"stripped_spruce_log[axis={as_}]")
        W.zet(kx, ky + 2, kz, "iron_chain[axis=y,waterlogged=false]")
        # the tent: an A-frame of wool (7 long, 5 wide, 4 high) against the north side, open at the hall end
        tcx, tcz = (math.floor(v) for v in p(t0 - 2, 10.5))                # the tent stands square to the world (crisp A-frame)
        cellen = {(tcx + t, tcz - s): (t, s) for t in range(-3, 4) for s in range(-2, 3)}
        basis = max(lo(K, x + .5, z + .5) for (x, z) in cellen)          # one level for the whole tent (the ramp is ~1 step)
        for (x, z), (t, s) in cellen.items():
            g0 = lo(K, x + .5, z + .5)
            if g0 < 1:
                continue
            nok = basis + 3 - abs(s)                                       # roof cell of this row
            for yy in range(g0, nok + 1):
                schil = yy == nok or t == 3 or (t == -3 and abs(s) == 2) or (abs(s) == 2 and yy < basis)
                if schil:
                    W.zet(x, yy, z, "white_wool" if (t + s) % 2 else "light_gray_wool")
            if abs(s) < 2 and -3 < t < 3:
                W.zet(x, g0, z, "brown_carpet")
        for (t, s) in ((3.5, 9.5), (4.5, 10.5), (3.5, 11.5)):
            q = p(t0 + t, s)
            W.zet(q[0], lo(K, *q), q[1], "barrel[facing=up,open=false]")
        q = p(t0 - 6.5, 8.0)
        lantaarnpaal(W, q[0], lo(K, *q), q[1], "spruce_fence", 2)
        q = p(t0 + 4.5, 7.0)
        lantaarnpaal(W, q[0], lo(K, *q), q[1], "spruce_fence", 2)
    sx, sz = p(t0, 3.5)
    anker(W, "zone10_laatste_vuur", sx, lo(K, sx, sz), sz, "Het Laatste Kampvuur: the resistance post before the Pers (by the fire)")
    gx, gz = p(L * .25, 0)
    anker(W, "zone10_gal_56", gx, lo(K, gx, gz), gz, "gallery 5-6, on the path")
    q = p(t0 - 3.5, 3.6)
    W.bord(q[0], lo(K, *q), q[1], ["HET LAATSTE", "KAMPVUUR", "laatste warme", "plek voor de Pers"], hout="spruce", rot=0)
    # chalk signs of the resistance along the path
    for t, regels in ((6, ["< SOEP", "(Kolenpan,", "Onderdak)", ""]), (L - 6, ["Niet roepen.", "Ze horen", "alles.", "- het verzet"])):
        q = p(t, -4.5)
        W.bord(q[0], lo(K, *q), q[1], regels, hout="dark_oak", rot=4)
    W.notities["galerij"] = dict(A=(ax, az), B=(bx, bz))


# ------------------------------------------------------------------ 15. light >= 7 on every built route (BOUWPLAN10 4.2): glowing inlays where it is dark
LICHT = {"froglight": 15, "lantern": 15, "campfire": 15, "shroomlight": 15, "sea_lantern": 15, "lava": 15, "glow_lichen": 7,
         "amethyst_cluster": 5}


def licht_veld(W, y0, y1):
    emit = np.array([max([v for k, v in LICHT.items() if k in s] or [0]) for s in W.pal], np.int16)
    op = np.array([W.opaak(s) for s in W.pal], bool)
    sub = W.v[:, y0:y1, :]
    L = emit[sub]
    door = ~op[sub]
    for _ in range(15):
        n = L.copy()
        for ax in (0, 1, 2):
            for d in (1, -1):
                n = np.maximum(n, np.roll(L, d, axis=ax) - 1)
        L = np.where(door, np.maximum(L, n), L)
    return L


def lichtpas(W, K):
    y0, y1 = 62, 100
    L = licht_veld(W, y0, y1)
    donker = sorted({(x, y, z) for (x, y, z) in W.route if y0 <= y < y1 and L[x - K.X0, y - y0, z - K.Z0] < 7})
    gezet = []
    for (x, y, z) in donker:
        if any(abs(x - a) + abs(z - b) < 7 and abs(y - c) < 4 for a, b, c in gezet):
            continue
        for dx, dz in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            onder = W.get(x + dx, y - 1, z + dz)
            if W.opaak(onder) and "froglight" not in onder and W.get(x + dx, y, z + dz) == "minecraft:air":
                W.zet(x + dx, y - 1, z + dz, GLOED)
                gezet.append((x + dx, z + dz, y))
                break
    L = licht_veld(W, y0, y1)
    rest = len({(x, y, z) for (x, y, z) in W.route if y0 <= y < y1 and L[x - K.X0, y - y0, z - K.Z0] < 7})
    W.notities["lichtpas"] = dict(inlays=len(gezet), dark_before=len(donker), dark_after=rest)


# ------------------------------------------------------------------ plekken/hal5.json
GEBIEDEN = [
    dict(id="zone10_kathedraal", vorm="ovaal", cx=5091, cz=-3268, richting=27, lengte=420, breedte=300, minY=0, maxY=254, soort="wild",
         lv=[88, 89], hal=5, biome="holleberg"),
    dict(id="zone10_hartbrug", vorm="ovaal", cx=5091, cz=-3232, richting=90, lengte=128, breedte=68, minY=60, maxY=130, soort="rust", lv=[89, 89],
         hal=5, biome="holleberg"),
    dict(id="zone10_reuzenbed", vorm="rond", cx=RB[0], cz=RB[1], straal=24, minY=60, maxY=120, soort="baas", lv=[89, 89], hal=5,
         biome="holleberg"),
]


def schrijf_plekken(W, pad, droog):
    g = [g for g in V.GAL if g["van"] == "kathedraal"][0]
    (ax, az), (bx, bz) = g["A"], g["B"]
    kv = W.ankers.get("zone10_laatste_vuur")
    geb = list(GEBIEDEN)
    geb.append(dict(id="zone10_gal_56", vorm="strook", punten=[[round(ax), round(az)], [round(bx), round(bz)]], half=15, minY=64, maxY=108,
                    soort="wild", lv=[89, 90], hal=0, biome="holleberg"))
    if kv:
        geb.append(dict(id="zone10_laatste_vuur", vorm="rond", cx=kv["p"][0], cz=kv["p"][2], straal=13, minY=66, maxY=104, soort="rust",
                        lv=[89, 89], hal=0, biome="holleberg"))
    plekken = {k: [int(v["p"][0]), int(v["p"][1]), int(v["p"][2])] for k, v in sorted(W.ankers.items())}
    data = {"_": "GENERATED by tools/vadsrijk/zone10/hal_5.py (z10 hal5, De Kristalkathedraal): the hall's real anchors and area shapes",
            "gebouwd": True, "plekken": plekken, "gebieden": geb}
    if not droog:
        with open(pad, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=1)
            f.write("\n")
    notities = dict(W.notities)
    notities["ankers"] = {k: dict(p=list(map(int, v["p"])), wat=v["wat"]) for k, v in sorted(W.ankers.items())}
    with open(os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "_cache", "hal5_lijsten.json"), "w",
              encoding="utf-8") as f:
        json.dump(notities, f, ensure_ascii=False, indent=1, default=lambda q: q.item() if hasattr(q, "item") else str(q))
