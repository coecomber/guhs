"""Zone 8, the world's own small buildings: gate arch, toll and north bridge, banners, sign posts, viewpoints, lantern posts, campfires,
mud pools, the picnic basket, and (for overgang8) the Karavaanhof and the Schildknaap's camp. All on real blocks in a kit window."""
import math

import numpy as np

import adapter as A  # noqa: F401
import rvorm as F
import burcht_zwaan as ZW
import burcht_hert as H
from adapter import Mix
from rvorm import plaat, lantaarn

VUUR = "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]"
ZACHT = ("air", "grass", "fern", "tulip", "poppy", "dandelion", "daisy", "allium", "cornflower", "bluet", "orchid", "bush", "petals", "leaves", "bladeren")
X1, Z1 = 4544, -832


def grond(W, x, z, y0=None):
    """First free y over the land (skips plants and leaves)."""
    y = y0 if y0 is not None else W.top(x, z) + 1
    while y > W.o[1] + 1:
        n = W.get(x, y - 1, z).split("[")[0].split(":")[1]
        if n.endswith("_block") or not any(q in n for q in ZACHT):
            return y
        y -= 1
    return y


def opweg(P, naam, x=None, s=None):
    """(point, direction, height) on a road at x or at length s."""
    p, ph, br = P.wegen[naam]
    i = int(np.argmin(np.abs(p[:, 0] - x))) if x is not None else int(np.clip(s, 1, len(p) - 2))
    i = min(max(i, 2), len(p) - 3)
    d = p[i + 2] - p[i - 2]
    return p[i], d / np.linalg.norm(d), ph[i]


def vaandelpaal(W, x, z, orde, h=8, naar=(1, 0)):
    """Free standing banner pole: stone foot, log pole, yard and a three wide cloth that hangs along the pole."""
    y = grond(W, x, z)
    x, z = math.floor(x), math.floor(z)
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if abs(dx) + abs(dz) < 2:
                for q in (1, 2, 3):
                    if W.leeg(x + dx, y - q, z + dz):
                        W.zet(x + dx, y - q, z + dz, F.ROTS_NAT)
    W.zet(x, y - 1, z, "mossy_cobblestone")
    W.vul(x, y, z, x, y + h, z, "stripped_spruce_log[axis=y]")
    ax = (1, 0) if abs(naar[0]) >= abs(naar[1]) else (0, 1)
    for q in (-1, 1):
        W.zet(x + ax[0] * q, y + h, z + ax[1] * q, "spruce_fence")
    W.zet(x, y + h + 1, z, "lightning_rod[facing=up,powered=false,waterlogged=false]")
    n = (-ax[1], ax[0])
    F.vaandel(W, x + n[0], y + h + 1, z + n[1], 0 if ax[0] else 90, 3, 5, orde)
    return y


def lantaarnpaal(W, x, z, hout="spruce"):
    x, z = math.floor(x), math.floor(z)
    y = grond(W, x, z)
    if not all(W.leeg(x, y + q, z) for q in range(1, 4)):
        return False
    W.zet(x, y - 1, z, "cobblestone")
    for q in range(3):
        W.zet(x, y + q, z, hout + "_fence")
    W.zet(x, y + 3, z, lantaarn())
    return True


def bank(W, x, y, z, f, hout="spruce"):
    for q in (0, 1):
        W.zet(x + (q if f in ("north", "south") else 0), y, z + (q if f in ("east", "west") else 0), "%s_stairs[facing=%s,half=bottom,shape=straight,waterlogged=false]" % (hout, f))


def wegwijzer(W, x, z, borden, hout="spruce"):
    """Post with named boards: [(side, [lines])]."""
    x, z = math.floor(x), math.floor(z)
    y = grond(W, x, z)
    W.zet(x, y - 1, z, "mossy_cobblestone")
    for q in range(3):
        W.zet(x, y + q, z, "stripped_%s_log[axis=y]" % hout)
    W.zet(x, y + 3, z, lantaarn())
    for (f, t) in borden:
        dx, dz = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}[f]
        W.bord(x + dx, y + 1, z + dz, t, hout=hout, muur=f)


def poortboog(W, P, x=4575):
    """The wooden gate arch over the Saffraanweg (deer style): WELKOM IN HET RIDDERRIJK, mits u niet mager bent."""
    p, d, y = opweg(P, "saffraan", x)
    y = int(math.floor(y))
    px, pz = p
    n = np.array([-d[1], d[0]])
    ST = Mix(("spruce_wood[axis=y]", 3), ("oak_wood[axis=y]", 3), ("moss_block", 1), ("stripped_spruce_wood[axis=y]", 1), seed=3, vlek=3)
    for q in (-1, 1):
        a = np.array([px, pz]) + n * q * 7.5
        W.omw(a[0], a[1], y - 7, [3.4] * 6 + [3.2, 3.0, 2.6], F.ROTS_NAT)
        W.buis([(a[0], y, a[1]), (a[0] + n[0] * q * .4, y + 9, a[1] + n[1] * q * .4), (a[0] - n[0] * q * .6, y + 15, a[1] - n[1] * q * .6)], [2.4, 2.0, 1.8], ST)
        W.omw(a[0] - n[0] * q * .6, a[1] - n[1] * q * .6, y + 15, F.dakprof(4.2, 8, 1.2), H.KOPER, hol=1.6)
        F.vlaggenstok(W, a[0] - n[0] * q * .6, y + 23, a[1] - n[1] * q * .6, 4, H.VL, w=4, hh=2)
        W.buis([(a[0] + n[0] * q * 1, y + 11, a[1] + n[1] * q * 1), (a[0] + n[0] * q * 5, y + 15, a[1] + n[1] * q * 5), (a[0] + n[0] * q * 6.5, y + 20, a[1] + n[1] * q * 6.5)],
               [1.3, 1.0, .8], "stripped_oak_wood[axis=y]")
        W.buis([(a[0] + n[0] * q * 5, y + 15, a[1] + n[1] * q * 5), (a[0] + n[0] * q * 8.5, y + 17.5, a[1] + n[1] * q * 8.5)], [.8, .7], "stripped_oak_wood[axis=y]")
        b = np.array([px, pz]) - d * 2.6 + n * q * 7.3
        F.vaandel(W, b[0], y + 11, b[1], 90 if abs(d[0]) > abs(d[1]) else 0, 3, 6, "hert" if q < 0 else "beer")
    for h_ in (11, 12, 13):
        for s in np.arange(-7, 7.01, .4):
            for e in (-.5, .5):
                c = np.array([px, pz]) + n * s + d * e
                W.zet(c[0], y + h_ + (1 if abs(s) < 3 else 0), c[1], "stripped_spruce_log[axis=z]" if h_ != 12 else "spruce_planks")
    bx = math.floor(px - d[0] * 1.2)                       # the boards hang on the west face (travellers come from the west)
    for s, t in ((-3, ["WELKOM", "IN HET"]), (-1, ["RIDDERRIJK", "mits u niet"]), (1, ["mager bent", ""])):
        bz = math.floor(pz + s)
        for qx in range(bx - 2, bx + 4):
            if not W.leeg(qx, y + 13, bz):
                if W.leeg(qx - 1, y + 13, bz):
                    W.bord(qx - 1, y + 13, bz, t, muur="west")
                break
    c = np.array([px, y + 17.2, pz])
    W.bol(c[0], c[1], c[2], 3.3, "spruce_planks", ry=3.0)
    d3, n3 = np.array([d[0], 0, d[1]]), np.array([n[0], 0, n[1]])
    m = c - d3 * 2.6
    W.bol(m[0], m[1] - .6, m[2], 1.6, "stripped_oak_wood[axis=y]")
    e = c - d3 * 4.1
    W.zet(e[0], e[1] - .4, e[2], "black_concrete")
    for q in (-1, 1):
        g = c - d3 * 2.4 + n3 * q * 2.0
        W.zet(g[0], g[1] + 1.2, g[2], "black_concrete")
        o = c + n3 * q * 1.6
        W.buis([o + (0, 1.6, 0), o + n3 * q * 2.2 + (0, 4.5, 0), o + n3 * q * 2.0 + (0, 7.5, 0)], [.9, .8, .7], "stripped_birch_wood[axis=y]")
        W.buis([o + n3 * q * 2.0 + (0, 3.8, 0), o + n3 * q * 4.2 + (0, 5.8, 0)], [.8, .7], "stripped_birch_wood[axis=y]")
    W.anker("z8_poortboog", px, y, pz, 270, "the gate arch")
    w = np.array([px, pz]) - d * 7 - n * 6.0               # the scales of the vadskeuring (north of the road)
    yw = int(P.top[int(w[0] - X1), int(w[1] - Z1)])
    W.omw(w[0], w[1], yw - 3, [2.6, 2.6, 2.4], "polished_andesite")
    W.vul(w[0] - 2, yw, w[1] - 2, w[0] + 2, yw + 5, w[1] + 2, None)
    W.omw(w[0], w[1], yw, [1.8], plaat("smooth_stone"))
    sx, sz = math.floor(w[0]), math.floor(w[1]) - 2
    W.vul(sx, yw, sz, sx, yw + 3, sz, "andesite_wall")
    W.zet(sx, yw + 4, sz, "chiseled_quartz_block")
    W.bord(sx, yw + 4, sz + 1, ["VADSKEURING", "op de plaat", "stilstaan", ""], hout="birch", muur="south")
    W.anker("z8_weegschaal", w[0], yw, w[1], 180, "the scales of the vadskeuring (slab)")
    t = np.array([px, pz]) - d * 6 + n * 5
    W.anker("z8_trompetje_poort", t[0], grond(W, t[0], t[1]), t[1], 90, "Heraut Trompetje")


def bruggen(W, P, BRUG, BRUG_N):
    (ax, az), (bx, bz) = BRUG
    ZW.boogbrug(W, (ax, 70, az), (bx, 70, bz), 6, 54, 3, mat=F.STEEN, rand="stone_bricks", boog=2.2, vaandels=False)
    W.anker("z8_tolbrug", (ax + bx) / 2, 72, (az + bz) / 2, 270, "the toll bridge")
    (ax, az), (bx, bz) = BRUG_N
    ZW.boogbrug(W, (ax, 68, az), (bx, 68, bz), 5, 54, 4, mat=F.STEEN, rand="stone_bricks", boog=1.6, vaandels=False)


def uitkijk(W, x, z, naar):
    """Viewpoint: a round stone terrace, a bench, a flag and a telescope."""
    x, z = math.floor(x), math.floor(z)
    y = grond(W, x, z)
    W.omw(x + .5, z + .5, y - 5, [4.6] * 4, F.ROTS_NAT)
    W.omw(x + .5, z + .5, y - 1, [4.6], Mix(("stone_bricks", 3), ("mossy_stone_bricks", 2), ("andesite", 1), seed=5))
    W.omw(x + .5, z + .5, y, [4.9] * 5, None)
    for k in range(16):
        a = k * math.pi / 8
        dx, dz = math.cos(a), math.sin(a)
        if dx * naar[0] + dz * naar[1] > .2:
            W.zet(x + .5 + dx * 4.1, y, z + .5 + dz * 4.1, "mossy_stone_brick_wall")
    ex = abs(naar[0]) > abs(naar[1])
    tx, tz = x + (int(math.copysign(3, naar[0])) if ex else 0), z + (0 if ex else int(math.copysign(3, naar[1])))
    f = ("east" if naar[0] > 0 else "west") if ex else ("south" if naar[1] > 0 else "north")
    W.zet(tx, y, tz, "spruce_fence")
    W.zet(tx, y + 1, tz, "lightning_rod[facing=%s,powered=false,waterlogged=false]" % f)
    bank(W, x - 1, y, z + (-3 if naar[1] > 0 and not ex else 3), "north" if naar[1] > 0 and not ex else "south")
    F.vlaggenstok(W, x + 2, y, z - 2, 7, ((178, 34, 34), (246, 196, 70)), w=3)
    return y


def kampvuur(W, x, z, y=None):
    x, z = math.floor(x), math.floor(z)
    y = grond(W, x, z) if y is None else y
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if dx * dx + dz * dz <= 5 and W.leeg(x + dx, y, z + dz) and W.get(x + dx, y - 1, z + dz).startswith("minecraft:grass_block"):
                W.zet(x + dx, y - 1, z + dz, "coarse_dirt" if (dx * 3 + dz * 5) % 3 else "gravel")
    W.zet(x, y, z, VUUR)
    for (dx, dz, as_) in ((-2, 0, "z"), (0, -2, "x")):
        if W.leeg(x + dx, y, z + dz) and not W.leeg(x + dx, y - 1, z + dz):
            W.zet(x + dx, y, z + dz, "stripped_spruce_log[axis=%s]" % as_)
    return y


def modder(W, P, code):
    for (mx, mz) in P.modder:
        i, k = mx - X1, mz - Z1
        sl = (slice(i - 8, i + 9), slice(k - 8, k + 9))
        m = P.G.mat[sl] == code
        if not m.any():
            continue
        y = int(P.top[sl][m].min())
        for (a, b) in zip(*np.nonzero(m)):
            xx, zz = i - 8 + a + X1, k - 8 + b + Z1
            W.vul(xx, y, zz, xx, int(P.top[xx - X1, zz - Z1]) + 2, zz, None)
            W.vul(xx, y - 3, zz, xx, y - 1, zz, "mud")
        for (a, b) in zip(*np.nonzero(m)):                    # a half step out of the pool wherever the rim is one higher
            ii, jj = i - 8 + a, k - 8 + b
            if any(int(P.top[ii + dx, jj + dz]) == y + 1 and P.G.mat[ii + dx, jj + dz] != code for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                W.zet(ii + X1, y, jj + Z1, "mud_brick_slab[type=bottom,waterlogged=false]", keep=True)


def mand(W, x, z):
    x, z = math.floor(x), math.floor(z)
    y = grond(W, x, z)
    for dx in range(-1, 3):
        for dz in range(-1, 2):
            g = grond(W, x + dx, z + dz)
            if abs(g - y) < 2:
                W.zet(x + dx, g, z + dz, ("red" if (dx + dz) % 2 else "white") + "_carpet")
    W.zet(x, y, z, "barrel[facing=up,open=true]")
    g = grond(W, x + 2, z + 1)
    W.zet(x + 2, g, z + 1, "cake[bites=3]")
    return y


def vanen(W, P):
    """Banner pairs along the road from the arch on (the first ones stand in the strip, overgang8)."""
    for i, x in enumerate((4598, 4620, 4642)):
        p, d, y = opweg(P, "saffraan", x)
        n = np.array([-d[1], d[0]])
        for q in (-1, 1):
            a = p + n * q * 5.4
            if math.hypot(a[0] - 4566, a[1] + 622) > 10:
                vaandelpaal(W, a[0], a[1], ("beer", "zwaan", "hert")[(i + (q > 0)) % 3] if x < 4580 else "hert", naar=n)
    for naam, s, orde in (("toernooi_beer", -60, "beer"), ("toernooi_beer", -34, "beer"), ("toernooi_zwaan", -30, "zwaan"), ("hert_toernooi", 24, "hert"), ("brug_das", -22, "das")):
        p, ph, br = P.wegen[naam]
        p_, d, y = opweg(P, naam, s=s % len(p))
        n = np.array([-d[1], d[0]])
        for q in (-1, 1):
            a = p_ + n * q * 5.6
            vaandelpaal(W, a[0], a[1], orde, naar=n)


HOUT = {"saffraan": "spruce", "hert_toernooi": "spruce", "kapel": "spruce", "hert_beer": "spruce", "toernooi_zwaan": "birch", "noord": "birch", "zone9": "dark_oak", "brug_das": "dark_oak",
        "toernooi_das": "dark_oak", "toernooi_beer": "oak", "tunnel": "oak", "pension": "oak", "kust": "oak", "kroon": "oak", "jacht": "spruce"}


def lampen(W, P, bezet):
    n_ = 0
    for naam, hout in HOUT.items():
        p, ph, br = P.wegen[naam]
        for j, s in enumerate(range(18, len(p) - 12, 34)):
            zij = 1 if j % 2 else -1
            for ds in (0, 2, -2, 4, -4, 6):
                d = p[min(s + ds + 1, len(p) - 1)] - p[s + ds - 1]
                d /= np.linalg.norm(d)
                a = p[s + ds] + np.array([-d[1], d[0]]) * zij * (br / 2 + 2.0)
                i, k = int(a[0] - X1), int(a[1] - Z1)
                if not (2 < i < P.top.shape[0] - 3 and 2 < k < P.top.shape[1] - 3) or bezet[i, k] or P.wegc[i, k] or P.G.water[i, k] > 0 or P.hold[i, k] > .1:
                    continue
                if abs(int(P.top[i, k]) - ph[s + ds]) > 2.5:
                    continue
                if lantaarnpaal(W, a[0], a[1], hout):
                    n_ += 1
                    break
    return n_


def wegwijzers(W, P):
    Z = wegwijzer
    Z(W, 4807, -546, [("north", ["Het Gewei", "noordwest"]), ("east", ["Toernooiveld", "oost"]), ("south", ["De Berenkuil", "zuid"])])
    Z(W, 5187, -603, [("north", ["Zwanenburcht", "oost"]), ("east", ["Drakenpension", "noordoost"]), ("west", ["Tunnelweg", "noordwest"]), ("south", ["Toernooiveld", "zuid"])], "oak")
    Z(W, 5186, -211, [("north", ["Toernooiveld", "noord"]), ("west", ["De Berenkuil", "west"]), ("east", ["Kroonheuvel", "oost"])], "oak")
    Z(W, 5382, -392, [("west", ["Toernooiveld", "west"]), ("south", ["Tolbrug en", "Dassenburcht", "zuidoost"])], "dark_oak")
    Z(W, 5544, -284, [("west", ["Tolbrug", "west"]), ("north", ["Grensheuvel", "noord"]), ("east", ["Etagetaart", "oost"])], "dark_oak")
    Z(W, 5128, -198, [("west", ["De Berenkuil", "west"]), ("east", ["Driesprong", "oost"]), ("south", ["Berenwacht", "en strand"])], "oak")


# ===================================================================================================== hooks for other slices' blocks
def _yaw(dx, dz):
    return {(0, 1): 0, (-1, 0): 90, (0, -1): 180, (1, 0): 270}[(dx, dz)]


def vaandelplekken(W):
    """Own-banner spots (slice wapen) z8_vaandel_<hert|zwaan>_1..4: an air cell two above the floor with a solid wall behind it (two high)
    and two free cells in front; 1, 2 at the gate, 3, 4 in the hall."""
    import keuring as KE
    kl = {}

    def k(x, y, z):
        s = W.get(x, y, z)
        if s not in kl:
            kl[s] = KE.klasse(s)
        return kl[s]
    for orde, plekken in (("hert", (((4798, 80, -561), 1), ((4740, 88, -600), 3))), ("zwaan", (((5540, 68, -640), 1), ((5573, 70, -670), 3))),
                          ("beer", (((4850, 104, -102), 3),))):
        for (cx, cy, cz), nr in plekken:
            kan = []
            for x in range(cx - 13, cx + 14):
                for z in range(cz - 13, cz + 14):
                    for y in range(cy + 2, cy + 4):
                        if k(x, y, z) or k(x, y - 1, z) or k(x, y - 2, z) or not any(k(x, y - q, z) == KE.SOLID for q in (3, 4)):
                            continue
                        if k(x, y - 3, z) != KE.SOLID and y == cy + 2:
                            continue
                        for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                            if all(k(x - dx, y - q, z - dz) == KE.SOLID for q in (0, 1)) and not any(k(x + dx * t, y - q, z + dz * t) for t in (1, 2) for q in (0, 1, 2)):
                                kan.append((math.hypot(x - cx, z - cz) + (y - cy - 2) * 2, (x, y, z), _yaw(dx, dz)))
            kan.sort()
            gekozen = []
            for d, p, yw in kan:
                if all(math.hypot(p[0] - q[0], p[2] - q[2]) > 4 for q, _ in gekozen):
                    gekozen.append((p, yw))
                if len(gekozen) == 2:
                    break
            for i, (p, yw) in enumerate(gekozen):
                W.anker("z8_vaandel_%s_%d" % (orde, nr + i), p[0], p[1], p[2], yw, "own banner spot (hangs)")


def herbergborden(W, log=print):
    """Name signs of the inns in Het Gewei and the Zwanenburcht (the other two have theirs in their builders)."""
    for k, deur, naam, hout in (("z8_hert_herberg", "z8_hert_herberg_0", "De Halve Fluister", "spruce"), ("z8_zwaan_herberg", "z8_zwaan_herberg", "De Laatste Regel", "birch")):
        d = next((q["p"] for q in W.deuren if q["id"] == deur), None)
        if d is None or k not in W.ankers:
            log("geen herbergdeur", k)
            continue
        p = W.ankers[k]["p"]
        dx, dz = p[0] - d[0], p[2] - d[2]
        dx, dz = (int(math.copysign(1, dx)), 0) if abs(dx) >= abs(dz) else (0, int(math.copysign(1, dz)))
        f = {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}[(dx, dz)]
        gedaan = False
        for diep in (0, 1, -1):
            for yy in (2, 1, 3):
                for zij in (1, -1, 2, -2, 3, -3):
                    x, y, z = d[0] + dx * (1 + diep) + abs(dz) * zij, d[1] + yy, d[2] + dz * (1 + diep) + abs(dx) * zij
                    achter = W.get(x - dx, y, z - dz)
                    if not gedaan and W.leeg(x, y, z) and W.leeg(x + dx, y, z + dz) and A.vol_blok(achter):
                        W.bord(x, y, z, ["Herberg", naam.rsplit(" ", 1)[0], naam.rsplit(" ", 1)[1]], hout=hout, muur=f)
                        log("bord", naam, (x, y, z), f)
                        gedaan = True
        if not gedaan:
            log("GEEN PLEK voor bord", naam)


def haken(W, log=print):
    """Blocks of other slices, only when they exist in this tree (the integrator runs maak8 again after the merges)."""
    import adapter as A
    n = 0
    if True:                                                              # slice wapen (120-z8-wapen): the block comes with its merge
        for k, v in list(W.ankers.items()):
            x, y, z = v["p"]
            soort, yaw, extra = None, v["yaw"], ""
            if k.startswith("z8_vaandel_") and k[-1] in "1234":
                soort = "poort" if k[-1] in "12" else "zaal"
            elif k.startswith("anker_z8_rij_van_eer_"):
                soort, extra = "eer", ",nummer=%d" % (int(k.split("_")[-1]) - 1)
                yaw = math.degrees(math.atan2(-(5180 - x), -405 - z)) % 360
            elif k == "anker_z8_vaandel_mol":
                soort = "mol"
            if soort:
                W.zet(x, y, z, "guhs:vr_z8_wapenvaandel[rotation=%d,soort=%s%s]" % (int(round(yaw / 22.5)) & 15, soort, extra))
                n += 1
    if A.bestaat("guhs:vr_z8_spelbord"):
        for k in ("z8_bavarois", "z8_mispoes", "z8_trompetje_lijst", "z8_badkuip", "z8_uilke"):
            if k in W.ankers:
                x, y, z = W.ankers[k]["p"]
                for (dx, dz) in ((2, 0), (-2, 0), (0, 2), (0, -2), (2, 1), (-2, 1)):
                    if all(W.leeg(x + dx, y + q, z + dz) for q in (0, 1)) and not W.leeg(x + dx, y - 1, z + dz):
                        W.zet(x + dx, y, z + dz, "guhs:vr_z8_spelbord[facing=%s]" % ("south" if dz < 2 else "north"))
                        n += 1
                        break
    log("haken: %d blokken van andere slices" % n)


# ===================================================================================================== the strip
def tapijt(W, x, y, z, w, d, kl):
    a, b, c = kl
    for i in range(w):
        for k in range(d):
            rand = i in (0, w - 1) or k in (0, d - 1)
            W.zet(x + i, y, z + k, (a if rand else b if (i + k) % 3 else c) + "_carpet")


def hof(W, x, z, weg_y, weg_z):
    """Karavaanhof De Blikken Bultguh: clay court with a gate to the road, a stable, beds, a fire, carpets and tin helmets for barter."""
    y = int(round(np.median([grond(W, a, b) for a in range(x - 17, x + 18, 4) for b in range(z - 26, z - 4, 4)])))
    LEEM = Mix(("smooth_sandstone", 4), ("guhs:rozenzandsteen", 3), ("cut_sandstone", 2), seed=3)
    ROZE = Mix(("guhs:rozenzandsteen", 4), ("guhs:rozenzandsteen_gebeiteld", 1), seed=3)
    x1, z1, x2, z2 = x - 17, z - 26, x + 17, z - 5
    W.vul(x1, y - 8, z1, x2, y - 1, z2, "smooth_sandstone")
    W.vul(x1, y, z1, x2, y + 16, z2, None)
    W.vul(x1 + 1, y - 1, z1 + 1, x2 - 1, y - 1, z2 - 1, Mix(("packed_mud", 3), ("smooth_sandstone", 2), ("guhs:roze_zand", 1), seed=4, vlek=3))
    for (a, b, c, d) in ((x1, z1, x2, z1), (x1, z2, x2, z2), (x1, z1, x1, z2), (x2, z1, x2, z2)):
        W.vul(a, y, b, c, y + 4, d, LEEM)
        W.vul(a, y + 4, b, c, y + 4, d, ROZE)
    for a in range(x1, x2 + 1, 2):
        for c in (z1, z2):
            W.zet(a, y + 5, c, "smooth_sandstone")
    for c in range(z1, z2 + 1, 2):
        for a in (x1, x2):
            W.zet(a, y + 5, c, "smooth_sandstone")
    for (a, c) in ((x1, z1), (x2, z1), (x1, z2), (x2, z2)):
        W.omw(a + .5, c + .5, y - 8, [2.8] * 16, LEEM)
        W.omw(a + .5, c + .5, y + 8, [3.4], ROZE)
        W.omw(a + .5, c + .5, y + 9, F.uiprof(2.8, 5), Mix(("guhs:dakpan_roze", 3), ("pink_terracotta", 1), seed=3))
        W.zet(a, y + 14, c, "lightning_rod[facing=up,powered=false,waterlogged=false]")
    W.vul(x - 5, y, z2, x + 5, y + 8, z2, LEEM)
    W.vul(x - 5, y + 8, z2, x + 5, y + 8, z2, ROZE)
    for k in range(-5, 6, 2):
        W.zet(x + k, y + 9, z2, "smooth_sandstone")
    F.poort(W, x + .5, z2 + .5, y, 90, 5, 6, 3)
    W.bord(x - 1, y + 7, z2 + 1, ["Karavaanhof", "DE BLIKKEN", "BULTGUH", ""], hout="cherry", muur="south")
    W.bord(x + 1, y + 7, z2 + 1, ["Ruilhandel", "en rust voor", "uw bulten", ""], hout="cherry", muur="south")
    W.vul(x1 + 1, y + 4, z1 + 1, x2 - 1, y + 4, z1 + 6, plaat("acacia", "top"))
    for k in range(x1 + 3, x2, 6):
        W.vul(k, y, z1 + 6, k, y + 3, z1 + 6, "stripped_acacia_log[axis=y]")
        if k > x - 2:
            W.zet(k + 2, y, z1 + 2, "hay_block[axis=x]")
            W.zet(k + 3, y, z1 + 1, "cauldron")
    for k in range(x1 + 2, x - 3, 4):
        kl = ("red", "blue", "lime", "magenta")[(k - x1) // 4 % 4]
        W.zet(k, y, z1 + 1, kl + "_bed[facing=north,occupied=false,part=head]")
        W.zet(k, y, z1 + 2, kl + "_bed[facing=north,occupied=false,part=foot]")
        W.zet(k + 1, y, z1 + 1, "barrel[facing=up,open=false]")
        W.zet(k + 1, y + 1, z1 + 1, lantaarn())
    for (a, b, kl) in ((x1 + 3, z2 - 8, ("red", "yellow")), (x2 - 10, z2 - 8, ("blue", "white"))):
        for i in range(8):
            for k in range(5):
                W.zet(a + i, y + 4 - (1 if k == 4 else 0), b + k, kl[i % 2] + "_wool")
        for (i, k) in ((0, 0), (7, 0), (0, 4), (7, 4)):
            W.vul(a + i, y, b + k, a + i, y + 3 - (1 if k == 4 else 0), b + k, "acacia_fence")
        W.vul(a + 2, y, b + 1, a + 5, y, b + 1, plaat("acacia", "top"))
        for i in (2, 4, 5):
            W.zet(a + i, y, b + 3, "acacia_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]")
    W.vul(x - 2, y - 1, z - 14, x + 2, y - 1, z - 10, "coarse_dirt")
    W.zet(x, y, z - 12, VUUR)
    W.vul(x - 3, y, z - 13, x - 3, y, z - 11, "stripped_acacia_log[axis=z]")
    W.vul(x - 1, y, z - 15, x + 1, y, z - 15, "stripped_acacia_log[axis=x]")
    # a bultguh of tin on a pillar: the one the place is called after
    W.vul(x + 10, y, z - 16, x + 10, y + 1, z - 16, "guhs:rozenzandsteen_gebeiteld")
    W.vul(x + 9, y + 2, z - 16, x + 11, y + 2, z - 16, "iron_block")
    W.zet(x + 9, y + 3, z - 16, "iron_block")
    W.zet(x + 11, y + 3, z - 16, "iron_block")
    W.zet(x + 12, y + 3, z - 16, "iron_block")
    W.zet(x + 8, y + 2, z - 16, plaat("smooth_stone"))
    # the path from the gate to the road, in half steps
    n = weg_z - z2
    for k in range(0, n + 1):
        hh = round((y + (weg_y - y) * min(1, k / max(1, n - 2))) * 2) / 2
        v = int(math.floor(hh))
        for a in range(x - 2, x + 3):
            zz = z2 + k
            W.vul(a, v, zz, a, v + 4, zz, None)
            W.vul(a, v - 3, zz, a, v - 1, zz, "smooth_sandstone")
            if hh > v:
                W.zet(a, v, zz, "smooth_sandstone_slab[type=bottom,waterlogged=false]")
    for k, kl in enumerate((("red", "orange", "yellow"), ("blue", "light_blue", "white"), ("green", "lime", "yellow"))):
        tx, tz = x - 19 + k * 5, z - 2 + (k % 2)
        g = grond(W, tx + 1, tz + 1)
        W.vul(tx - 1, g - 4, tz - 1, tx + 4, g - 1, tz + 4, Mix(("smooth_sandstone", 2), ("guhs:roze_zand", 2), seed=2))
        W.vul(tx - 1, g, tz - 1, tx + 4, g + 3, tz + 4, None)
        tapijt(W, tx, g, tz, 4, 4, kl)
    for hx in (x + 5, x + 12):
        g = grond(W, hx + 2, z - 2)
        W.vul(hx, g - 3, z - 2, hx + 5, g - 1, z - 2, "smooth_sandstone")
        W.vul(hx, g, z - 2, hx + 5, g + 3, z - 2, None)
        for k in range(0, 6):
            W.zet(hx + k, g, z - 2, "dark_oak_fence")
            W.zet(hx + k, g + 1, z - 2, "dark_oak_planks" if 0 < k < 5 else plaat("dark_oak"))
            if 0 < k < 5:
                W.zet(hx + k, g + 2, z - 2, ("cauldron", "cauldron", "gold_block", "cauldron")[k - 1])
    W.anker("z8_nl_tapijtrust", x, y, z - 8, 0, "Karavaanhof De Blikken Bultguh, the court")
    W.anker("z8_nl_vuur", x, y, z - 12, 0, "the court's campfire (the block)")
    W.anker("z8_nl_tapijtrust_kraam", x - 9, grond(W, x - 9, z + 4), z + 4, 0, "carpet barter")
    W.anker("z8_nl_tapijtrust_helm", x + 8, grond(W, x + 8, z), z, 180, "helmet barter")
    return y


def schildknaap(W, x, z):
    """The Zwervende Schildknaap's camp: a post with three boards that all point somewhere else, a hay bed and a fire."""
    y = grond(W, x, z)
    W.zet(x + 2, y - 1, z - 2, "cobblestone")
    for q in range(4):
        W.zet(x + 2, y + q, z - 2, "stripped_spruce_log[axis=y]")
    W.bord(x + 2, y + 3, z - 1, ["RIDDER?", "deze kant"], muur="south")
    W.bord(x + 1, y + 2, z - 2, ["of toch", "DAAR"], muur="west")
    W.bord(x + 3, y + 2, z - 2, ["OF DAAR", ""], muur="east")
    bx, bz = x + 4, z - 5
    g = grond(W, bx, bz)
    for dx in (0, 1, 2):
        gg = grond(W, bx + dx, bz)
        if abs(gg - g) < 2:
            W.zet(bx + dx, gg, bz, "hay_block[axis=x]" if dx == 0 else "red_carpet")
    W.anker("z8_nl_snurkema", bx + 1, grond(W, bx + 1, bz + 1), bz + 1, 0, "Ridder Snurkema (asleep)")
    kampvuur(W, x - 4, z - 4)
    W.anker("z8_nl_schildknaap", x, y, z, 0, "the Zwervende Schildknaap")
    vaandelpaal(W, x - 7, z - 8, "hert", h=6)
