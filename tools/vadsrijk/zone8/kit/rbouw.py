"""rbouw (zone 8 kit): chain bridges, hoists, boats, quays, stairs. Copy of renders-ridders/_bron/rbouw.py; what was drawn there is
blocks here (kettingbrug, takel, boot); smoke and gulls are only listed (W.beweging)."""
import math
import numpy as np
import rkit as K
import rvorm as F
from rkit import Mix, hash3, vnoise
from rvorm import trap, plaat, stam, luik, lantaarn, PI


def helling(W, p0, p1, breed, mat, pl, zak=0.0, boog=0.0, dik=1, onder=None, leuning=None, rand=None, keep=False):
    """Dek of trap tussen twee punten (x, y, z = loophoogte) in halve stapjes."""
    p0, p1 = np.array(p0, float), np.array(p1, float)
    d = p1 - p0
    L = math.hypot(d[0], d[2])
    u = np.array([d[0], d[2]]) / L
    n = np.array([-u[1], u[0]])
    m = breed / 2 + 2

    def par(X, Z):
        qx, qz = X - p0[0], Z - p0[2]
        return (qx * u[0] + qz * u[1]) / L, qx * n[0] + qz * n[1]

    def top(X, Z):
        t, s = par(X, Z)
        return p0[1] + d[1] * t - zak * 4 * t * (1 - t) + boog * 4 * t * (1 - t)

    def masker(X, Z):
        t, s = par(X, Z)
        return (t > -.02) & (t < 1.02) & (np.abs(s) <= breed / 2)
    x1, x2 = min(p0[0], p1[0]) - m, max(p0[0], p1[0]) + m
    z1, z2 = min(p0[2], p1[2]) - m, max(p0[2], p1[2]) + m
    if onder is not None:
        W.veld(x1, z1, x2, z2, top, mat, pl, onder=(lambda X, Z: np.full(X.shape, onder, float)) if np.isscalar(onder) else onder, masker=masker, keep=keep)
    else:
        W.veld(x1, z1, x2, z2, top, mat, pl, dik=dik, masker=masker, keep=keep)
    if leuning:
        for q in (-1, 1):
            def rm(X, Z, q=q):
                t, s = par(X, Z)
                return (t > -.01) & (t < 1.01) & (np.abs(s - q * (breed / 2 + .1)) <= .55)
            W.veld(x1, z1, x2, z2, lambda X, Z: np.floor(top(X, Z) * 2) / 2 + 1.0, leuning, None, dik=1, masker=rm, keep=True)
            if rand:
                W.veld(x1, z1, x2, z2, lambda X, Z: np.floor(top(X, Z)), rand, None, dik=1, masker=rm, keep=True)
    return top, par


def kettingbrug(W, p0, p1, breed=4, zak=3.0, palen=True, hout="spruce", steen="polished_granite", paal_h=7, ketting=None, vaandel=None):
    """Hanging bridge of real blocks: plank deck in half steps, railing of fences on a log edge, iron chains to the gate posts.
    breed = free walking width (odd works best). Returns topfn(X, Z) -> height."""
    p0, p1 = np.array(p0, float), np.array(p1, float)
    d = p1 - p0
    L = math.hypot(d[0], d[2])
    u = np.array([d[0], 0, d[2]]) / L
    n = np.array([-u[2], 0, u[0]])
    top, par = helling(W, p0, p1, breed, Mix((hout + "_planks", 3), ("dark_oak_planks", 1), seed=2), plaat(hout), zak=zak)
    for q in (-1, 1):
        s = n * q * (breed / 2 + .5)
        a, c = p0 + s, p1 + s
        vor, kolom = None, []
        for (x, y_, z, as_) in W.lijn((a[0], 0, a[2]), (c[0], 0, c[2])):
            t_ = ((x + .5 - p0[0]) * u[0] + (z + .5 - p0[2]) * u[2]) / L
            if not -.005 <= t_ <= 1.005:
                continue
            h = p0[1] + d[1] * t_ - zak * 4 * t_ * (1 - t_)
            yd = math.floor(math.floor(h * 2 + 1e-6) / 2)
            kolom.append((x, z, yd, t_))
        for i, (x, z, yd, t_) in enumerate(kolom):
            W.zet(x, yd - 1, z, stam("stripped_dark_oak_log", "x" if abs(u[0]) > abs(u[2]) else "z"))
            W.zet(x, yd, z, hout + "_fence")
            if i and kolom[i - 1][2] != yd:                # keep edge and railing connected where the height steps
                lo, hi = min(yd, kolom[i - 1][2]), max(yd, kolom[i - 1][2])
                xx, zz = (x, z) if yd == lo else kolom[i - 1][:2]
                W.zet(xx, lo + 1, zz, hout + "_fence")
                W.zet(xx, lo, zz, hout + "_fence")
        # the big chain above the railing and its hangers
        vorig = None
        for i, (x, z, yd, t_) in enumerate(kolom):
            yk = p0[1] + d[1] * t_ + paal_h - 1.0 - (zak + paal_h - 2.6) * 4 * t_ * (1 - t_)
            yk = max(int(math.floor(yk)), yd + 2)
            as_ = "x" if abs(u[0]) > abs(u[2]) else "z"
            if vorig is not None and vorig != yk:
                for yy in range(min(vorig, yk), max(vorig, yk) + 1):
                    W.zet(x, yy, z, "iron_chain[axis=y,waterlogged=false]", keep=True)
            else:
                W.zet(x, yk, z, "iron_chain[axis=%s,waterlogged=false]" % as_, keep=True)
            if i % 7 == 3:
                for yy in range(yd + 1, yk):
                    W.zet(x, yy, z, "iron_chain[axis=y,waterlogged=false]", keep=True)
            vorig = yk
    if palen:
        for p in (p0, p1):
            for q in (-1, 1):
                s = p + n * q * (breed / 2 + 1.5)
                W.vul(s[0] - .5, p[1] - 3, s[2] - .5, s[0] + .4, p[1] + paal_h, s[2] + .4, steen)
                W.vul(s[0] - .5, p[1] + paal_h + 1, s[2] - .5, s[0] + .4, p[1] + paal_h + 1, s[2] + .4, "chiseled_stone_bricks")
                W.zet(s[0] - .4, p[1] + paal_h + 2, s[2] - .4, lantaarn())
            b = p + (0, paal_h, 0)
            W.balk(b + n * (breed / 2 + 1), b - n * (breed / 2 + 1), .9, "stripped_dark_oak_log")
            if vaandel:
                F.vaandel(W, b[0], b[1], b[2], math.degrees(math.atan2(n[2], n[0])), 3, 2, vaandel)
    W.beweeg("kettingbrug", (p0[0] + p1[0]) / 2, (p0[1] + p1[1]) / 2 - zak, (p0[2] + p1[2]) / 2, van=[float(q) for q in p0], naar=[float(q) for q in p1], breed=breed, zak=zak)
    return top


def takel(W, x, y, z, hoek, arm=7, diep=30, last="krat", hout="stripped_dark_oak_log", kleur=None):
    """Hoist on an edge, real blocks: mast, jib, tread wheel of trapdoors and fences, a chain with a load. Returns the load spot."""
    a = math.radians(hoek)
    ca, sa = math.cos(a), math.sin(a)
    dx, dz = (int(math.copysign(1, ca)), 0) if abs(ca) >= abs(sa) else (0, int(math.copysign(1, sa)))
    as_ = "x" if dx else "z"
    x, y, z = math.floor(x), math.floor(y), math.floor(z)
    W.vul(x, y, z, x, y + 7, z, stam(hout))
    W.vul(x - 1, y - 1, z - 1, x + 1, y - 1, z + 1, "dark_oak_planks")
    for k in range(-3, arm + 1):
        W.zet(x + dx * k, y + 7 if k > 1 else y + 6, z + dz * k, stam(hout, as_))
    W.zet(x + dx, y + 7, z + dz, stam(hout, as_))
    for k in (1, 2, 3):                                     # strut
        W.zet(x + dx * k, y + 3 + k, z + dz * k, "dark_oak_fence")
        W.zet(x + dx * k, y + 4 + k, z + dz * k, "dark_oak_fence", keep=True)
    W.zet(x + dx, y + 3, z + dz, "dark_oak_fence")
    for yy in (4, 5):                                       # counterweight
        W.zet(x - dx * 3, y + yy, z - dz * 3, "cobbled_deepslate" if yy == 4 else "iron_chain[axis=y,waterlogged=false]")
    sx, sz = -dz, dx                                        # tread wheel beside the mast
    wx, wz = x + sx, z + sz
    for (p, q) in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        W.zet(wx + dx * p, y + 2 + q, wz + dz * p, "dark_oak_planks")
    W.zet(wx, y + 2, wz, stam(hout, "z" if dx else "x"))
    for (p, q) in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        W.zet(wx + dx * p, y + 2 + q, wz + dz * p, plaat("dark_oak", "bottom" if q > 0 else "top"))
    tx, tz = x + dx * arm, z + dz * arm
    W.vul(tx, y + 7 - diep + 2, tz, tx, y + 6, tz, "iron_chain[axis=y,waterlogged=false]")
    yb = y + 7 - diep
    for (p, q) in ((0, 0), (1, 0), (0, 1), (1, 1), (-1, 0), (0, -1), (-1, -1), (1, -1), (-1, 1)):
        W.zet(tx + p, yb, tz + q, plaat("spruce", "top"))
    if last == "krat":
        for (p, q) in ((0, 0), (1, 0), (0, 1), (1, 1)):
            W.zet(tx + p, yb + 1, tz + q, "barrel[facing=up,open=false]" if (p + q) % 2 else "hay_block[axis=y]")
        W.zet(tx, yb + 1, tz, "barrel[facing=up,open=false]")
    elif last == "ketel":
        W.vul(tx - 1, yb + 1, tz - 1, tx + 1, yb + 2, tz + 1, "cut_copper")
        W.zet(tx, yb + 2, tz, "honeycomb_block")
    else:
        W.figuur("beer", tx, yb + 1, tz, hoek + 90, orde="beer")
        W.zet(tx, yb + 1, tz, "iron_chain[axis=y,waterlogged=false]")
    W.beweeg("takel", tx, yb + 1, tz, mast=[x, y, z], arm=arm, last=last)
    return (tx, yb + 1, tz)


def boot(W, x, z, y, L, hoek, zeil=("red", "yellow"), hout="spruce", orde=None, mast=True):
    """Wooden boat of blocks; y = water line (top water block + 1). The hull is closed, so the water stays out. Sail = wool."""
    a = math.radians(hoek)
    c, s = math.cos(a), math.sin(a)
    B = L * .17 + .6
    h = 2 if L < 14 else 3

    def m(X, Y, Z):
        t = ((X - x) * c + (Z - z) * s) / (L / 2)
        q = np.abs(-(X - x) * s + (Z - z) * c)
        yy = Y - y
        br = B * np.sqrt(np.clip(1 - np.abs(t) ** 2.6, 0, 1)) * np.clip(.72 + .16 * (yy + 1), .4, 1.05)
        rand_ = h - .2 + np.abs(t) ** 3 * 1.8
        return (np.abs(t) < 1) & (q <= br) & (yy < rand_) & (yy > -1.2)

    def binnen(X, Y, Z):
        t = ((X - x) * c + (Z - z) * s) / (L / 2 - 1)
        q = np.abs(-(X - x) * s + (Z - z) * c)
        yy = Y - y
        br = (B - 1) * np.sqrt(np.clip(1 - np.abs(t) ** 2.6, 0, 1))
        return (np.abs(t) < 1) & (q <= br) & (yy >= (.4 if h == 2 else 1.2))
    box = (x - L, y - 2, z - L, x + L, y + h + 3, z + L)
    W.vorm(*box, m, Mix(("dark_oak_planks", 2), (hout + "_planks", 5), seed=3))
    W.vorm(*box, binnen, None)
    for q in (-1, 1):                                          # a crate on each side: the step out of the hull
        for v in np.arange(0, L / 2, .5):
            bx_, bz_ = x - s * q * (B - 1.6) + c * (2.2 + 0 * v), z + c * q * (B - 1.6) + s * (2.2 + 0 * v)
        yy = y if h == 2 else y + 1
        if W.leeg(bx_, yy, bz_):
            W.zet(bx_, yy, bz_, "barrel[facing=up,open=false]")
    W.beweeg("boot", x, y, z, lengte=L, hoek=hoek)
    if mast:
        H = int(round(L * .95))
        x0, z0 = math.floor(x), math.floor(z)
        W.vul(x0, y, z0, x0, y + H, z0, stam("stripped_spruce_log"))
        n = max(1, int(round(B * 1.6)))
        vx, vz = (0, 1) if abs(c) >= abs(s) else (1, 0)            # the sail hangs across the boat
        fx, fz = (int(math.copysign(1, c)), 0) if abs(c) >= abs(s) else (0, int(math.copysign(1, s)))
        yt = y + int(H * .86)
        hz = max(4, int(H * .52))
        for i in range(-n - 1, n + 2):
            W.zet(x0 + vx * i, yt, z0 + vz * i, stam("stripped_spruce_log", "z" if vz else "x"))
        rows, kl = F.KOP[orde] if orde else ([], {})
        for k in range(hz):
            bol = 1 if 0 < k < hz - 1 else 0
            for i in range(-n, n + 1):
                b = zeil[0] + "_wool" if (i + 40) % 4 < 2 else zeil[1] + "_wool"
                r, q = k - 1, i + 2
                if orde and n >= 2 and 0 <= r < len(rows) and 0 <= q < 5 and rows[r][q] != ".":
                    b = kl[rows[r][q]]
                W.zet(x0 + vx * i + fx * (1 + bol), yt - 1 - k, z0 + vz * i + fz * (1 + bol), b)
        for i in range(-n, n + 1):                                  # the yard holds the belly
            W.zet(x0 + vx * i + fx, yt, z0 + vz * i + fz, plaat("spruce"))
            W.zet(x0 + vx * i + fx, yt - 1, z0 + vz * i + fz, zeil[0] + "_wool")
        F.vlaggenstok(W, x0, y + H + 1, z0, 2, ((178, 34, 34), (246, 196, 70)) if orde in (None, "beer") else (F.ORDE[orde]["a"], F.ORDE[orde]["b"]), w=2.4, hh=1.0)



def steiger(W, p0, p1, y, breed=3, hout="spruce"):
    """Jetty: plank deck (walking height y), posts with lanterns, piles down to the bed. Straight along x or z works best."""
    p0, p1 = np.array(p0, float), np.array(p1, float)
    helling(W, (p0[0], y, p0[1]), (p1[0], y, p1[1]), breed, hout + "_planks", plaat(hout), dik=1)
    d = p1 - p0
    L = np.linalg.norm(d)
    u = d / L
    n = np.array([-u[1], u[0]])
    for t in np.arange(1, L, 5):
        for q in (-1, 1):
            p = p0 + u * t + n * q * (breed / 2 + .5)
            W.vul(p[0], y - 1, p[1], p[0], y, p[1], stam("stripped_%s_log" % hout))
            W.voet(p[0], p[1], p[0], p[1], y - 1, stam("stripped_%s_log" % hout))
    for q in (-1, 1):
        p = p1 + n * q * (breed / 2 + .5) - u * .5
        W.vul(p[0], y - 1, p[1], p[0], y + 1, p[1], stam("stripped_%s_log" % hout))
        W.voet(p[0], p[1], p[0], p[1], y - 1, stam("stripped_%s_log" % hout))
        W.zet(p[0], y + 2, p[1], lantaarn())


def ronde_trap(W, cx, cz, r0, r1, y0, y1, hoek0, rond, mat, pl, dik=2, onder=None):
    """Wenteltrap/helling: ring tussen r0 en r1, stijgt van y0 naar y1 over 'rond' radialen vanaf hoek0."""
    b = W.box(cx - r1 - 1, y0 - 3, cz - r1 - 1, cx + r1 + 1, y1 + 2, cz + r1 + 1)
    if not b:
        return
    sl, x, y, z = b
    dx, dz = x + .5 - cx, z + .5 - cz
    d = np.hypot(dx, dz)
    sg = 1 if rond > 0 else -1
    a = ((np.arctan2(dz, dx) - hoek0) * sg) % (2 * PI)
    for k in range(int(abs(rond) / (2 * PI)) + 1):
        t = (a + k * 2 * PI) / abs(rond)
        ok = (t >= 0) & (t <= 1) & (d >= r0) & (d <= r1)
        hh = np.floor((y0 + (y1 - y0) * t) * 2) / 2
        vol = np.floor(hh)
        W.put(sl, ok & (y < vol) & (y >= vol - dik), mat, x, y, z)
        W.put(sl, ok & (y == vol) & (hh - vol > .25), pl, x, y, z)
        W.put(sl, ok & (y >= hh) & (y < hh + 3), None, x, y, z)


def facing_van(dx, dz):
    return ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")


def ton(W, x, y, z):
    W.zet(x, y, z, "barrel[facing=up,open=false]")


def lantaarnpaal(W, x, y, z, h=3, hout="spruce"):
    W.vul(x, y, z, x, y + h - 1, z, hout + "_fence")
    W.zet(x, y + h, z, lantaarn())


def put_(W, x, y, z, steen="stone_bricks", dak="spruce"):
    W.vul(x - 1, y, z - 1, x + 1, y, z + 1, steen)
    W.zet(x, y, z, "water[level=0]")
    for (a, b) in ((-1, -1), (1, 1), (-1, 1), (1, -1)):
        W.vul(x + a, y + 1, z + b, x + a, y + 2, z + b, dak + "_fence")
    W.vul(x - 2, y + 3, z - 2, x + 2, y + 3, z + 2, plaat(dak))
    W.vul(x - 1, y + 3, z - 1, x + 1, y + 3, z + 1, dak + "_planks")
    W.vul(x - 1, y + 4, z - 1, x + 1, y + 4, z + 1, plaat(dak))


def smidse(W, x, y, z, stijl="beer"):
    s = F.STIJL[stijl]
    W.vul(x, y - 3, z, x + 7, y - 1, z + 6, s["voet"])
    for (a, b) in ((0, 0), (7, 0), (0, 6), (7, 6)):
        W.vul(x + a, y, z + b, x + a, y + 3, z + b, stam(s["hout"]))
    W.vul(x, y, z, x + 7, y + 3, z, s["muur"])
    F.zadel(W, x, z, x + 7, z + 6, y + 4, s, "x")
    W.vul(x + 1, y, z + 1, x + 3, y + 7, z + 2, "bricks")
    W.vul(x + 2, y, z + 2, x + 2, y + 1, z + 2, "magma_block")
    W.zet(x + 2, y + 8, z + 1, "campfire[lit=true,signal_fire=true,facing=north,waterlogged=false]")
    W.zet(x + 4, y, z + 4, "anvil[facing=north]")
    W.zet(x + 6, y, z + 2, "grindstone[face=floor,facing=north]")
    W.zet(x + 6, y, z + 4, "water_cauldron[level=3]")
    W.zet(x + 1, y, z + 5, "smithing_table")


def rook(W, x, y, z, *a, **k):
    """(drawn smoke) a lit campfire would do it in the game: only listed."""
    W.beweeg("rook", x, y, z)


def meeuwen(W, cx, cy, cz, n, r, *a, **k):
    W.beweeg("meeuwen", cx, cy, cz, n=n, r=r)


def wolk(W, x, y, z, n=11, wind=(1.0, .0, .32), stap=4.2, r0=2.0, groei=.62, seed=1):
    """Rookwolkjes van wol, groter en lichter naarmate ze wegdrijven."""
    rng = np.random.RandomState(seed + int(abs(z)))
    p = np.array([x, y, z], float)
    for i in range(n):
        r = r0 + groei * i
        t = i / n
        m = Mix(("black_wool", max(.01, 2.4 - 4 * t)), ("gray_wool", 2), ("light_gray_wool", .2 + 2.6 * t), seed=i, vlek=2.5)
        W.bol(p[0], p[1], p[2], r, m, ry=r * .8, keep=True, ruis=.3, seed=i)
        for _ in range(2):
            q = p + rng.uniform(-1, 1, 3) * r * .7
            W.bol(q[0], q[1], q[2], r * .6, m, ry=r * .5, keep=True, ruis=.3, seed=i + 5)
        g = stap + i * .75
        p = p + np.array([wind[0] * (.5 + .12 * i), 1.0 - .05 * i, wind[2]]) * g
