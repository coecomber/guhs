"""Zone 11 land3: the per-viewer decor near the routes (posters, toeters on poles, lampjes on the walls) and the hidden street light.

BOUWPLAN11 4.2 B / 9.1: posters, toeters and lampjes are kleur's decor block (drawn per viewer within 64, nothing at all on the
server), only near the routes the story walks (the plazas, the gates, the tower, the bakery); far away the walls stay plain grey.
Budget ~250 in the whole ring. BOUWPLAN11 4.5: light level 7 on every street and square, also in grey land at night: hidden light
blocks (`minecraft:light`) where a street cell would be darker (block light, flood fill over the window).
"""
import math

import numpy as np

import land3_basis as LB
from land3_basis import NX, NZ, X0, Z0, Y0, KL, log, DIR

BRANDPUNTEN = [   # (x, z, radius): where the story walks (posters / lampjes / toeters thin out away from them)
    (6175, -3330, 50), (6015, -3640, 60), (6390, -3265, 55), (6105, -3480, 45), (6650, -3421, 40),
    (6193, -3222, 40), (6104, -3517, 30),
]
POSTERS, TOETERS, LAMPJES = 130, 45, 70


def gewicht(x, z, extra=()):
    w = 0.0
    for (px, pz, r) in list(BRANDPUNTEN) + list(extra):
        d = math.hypot(x - px, z - pz)
        if d < r:
            w = max(w, 1 - d / r)
    return w


def decor(B, HZ):
    """posters on the street faces of houses, lampjes higher on them, toeters at the kerb."""
    import land3_plekken as PK
    W = B.W
    extra = [(q[0], q[2], 30) for k, q in PK.TROEP.items() if k.startswith("zone11_posterplein") and q]
    pleinen = [(q[0], q[2]) for k, q in PK.TROEP.items() if k.startswith("zone11_posterplein") and q]
    kand = []
    for H in HZ.huizen:
        y0 = H["y0"]
        eigen = set(zip(H["I"].tolist(), H["K"].tolist()))
        for (i, k, f) in HZ.voorkant(H, eigen, HZ.lab):
            x, z = i + X0, k + Z0
            dx, dz = DIR[f]
            if any(math.hypot(x - a, z - b) < 17 for (a, b) in pleinen):
                continue
            w = gewicht(x, z, extra)
            if w <= 0:
                continue
            kand.append((w, x, z, f, y0))
    rng = np.random.default_rng(1101)
    kand.sort(key=lambda q: -(q[0] + rng.random() * .35))
    gezet = []

    def vrij_van(x, z, r):
        return all(abs(x - a) + abs(z - b) >= r for (a, b) in gezet)

    n_p = n_l = 0
    for (w, x, z, f, y0) in kand:
        dx, dz = DIR[f]
        if n_p < POSTERS and vrij_van(x, z, 5):
            muur = W.get(x, y0 + 1, z)
            voor = W.get(x + dx, y0 + 1, z + dz)
            if voor == "minecraft:air" and any(q in muur for q in ("concrete", "andesite", "stone_bricks", "bricks")):
                if True:
                    B.decor(x + dx, y0 + 1, z + dz, "poster", f)
                    gezet.append((x, z))
                    n_p += 1
                    continue
        if n_l < LAMPJES and vrij_van(x, z, 4) and w > .25:
            if W.get(x + dx, y0 + 3, z + dz) == "minecraft:air" and W.get(x, y0 + 3, z) != "minecraft:air":
                B.decor(x + dx, y0 + 3, z + dz, "lampje", f)
                gezet.append((x, z))
                n_l += 1
    # toeters at the kerb of the busiest streets: a street cell next to a house face, every ~18 blocks
    t_kand = []
    for (w, x, z, f, y0) in kand[::3]:
        dx, dz = DIR[f]
        tx, tz = x + dx * 2, z + dz * 2
        if B.stand(tx, y0, tz) and W.get(tx, y0 + 1, tz) == "minecraft:air":
            t_kand.append((w, tx, tz, f, y0))
    tz_ = []
    n_t = 0
    for (w, x, z, f, y0) in t_kand:
        if n_t >= TOETERS:
            break
        if any(math.hypot(x - a, z - b) < 18 for (a, b) in tz_):
            continue
        B.decor(x, y0, z, "toeter", f)
        tz_.append((x, z))
        n_t += 1
    log("decor: posters", n_p, "lampjes", n_l, "toeters", n_t)


# ------------------------------------------------------------------------------------------------ light
LICHT = {"minecraft:lantern": 15, "minecraft:campfire": 15, "minecraft:shroomlight": 15, "minecraft:sea_lantern": 15,
         "minecraft:glowstone": 15, "minecraft:candle": 9, "guhs:vr_zone11_potjes": 6}
LY0, LY1 = 70, 240


def soorten(pal):
    import adapter as A
    n = len(pal)
    opaak = np.zeros(n, bool)
    licht = np.zeros(n, np.uint8)
    for i, s in enumerate(pal):
        naam = s.split("[")[0]
        licht[i] = LICHT.get(naam, 0)
        if naam == "minecraft:light":
            licht[i] = int(s.split("level=")[1].split(",")[0].split("]")[0]) if "level=" in s else 15
        if "lit=false" in s:
            licht[i] = 0
        opaak[i] = i > 0 and A.vol_blok(s)
    return opaak, licht


def lichtkaart(W):
    v = W.v[:, LY0 - Y0:LY1 - Y0, :]
    opaak, licht = soorten(W.pal)
    T = ~opaak[v]
    L = licht[v].astype(np.uint8)
    bron = L.copy()
    for _ in range(14):
        N = np.zeros_like(L)
        np.maximum(N[1:], L[:-1], out=N[1:])
        np.maximum(N[:-1], L[1:], out=N[:-1])
        np.maximum(N[:, 1:], L[:, :-1], out=N[:, 1:])
        np.maximum(N[:, :-1], L[:, 1:], out=N[:, :-1])
        np.maximum(N[:, :, 1:], L[:, :, :-1], out=N[:, :, 1:])
        np.maximum(N[:, :, :-1], L[:, :, 1:], out=N[:, :, :-1])
        N = np.where(N > 0, N - 1, 0).astype(np.uint8)
        L = np.where(T, np.maximum(L, N), L)
        del N
    return L


def straatcellen(B):
    """(I, K, Y): the stand cells of the streets, squares, gate passages and regraded squares of ring III (where nothing is built)."""
    W = B.W
    m = B.M & (np.isin(B.kl, [KL["straat"], KL["plein"], KL["poort"]]) | (np.abs(B.Hn - B.H) > .01) | B.net)
    I, K = np.nonzero(m)
    Y = np.floor(B.Hn[I, K]).astype(int)
    j = Y - Y0
    ok = (j >= 1) & (j + 1 < W.s[1])
    I, K, Y, j = I[ok], K[ok], Y[ok], j[ok]
    lucht = np.array([s.split("[")[0] in ("minecraft:air", "minecraft:light") or "decor" in s or "carpet" in s for s in W.pal], bool)
    ok = lucht[W.v[I, j, K]] & lucht[W.v[I, j + 1, K]]
    return I[ok], K[ok], Y[ok]


def licht(B, rondes=6):
    W = B.W
    I, K, Y = straatcellen(B)
    gezet = 0
    for r in range(rondes):
        L = lichtkaart(W)
        l = L[I, Y - LY0, K]
        donker = l < 7
        log(f"light round {r}: {int(donker.sum())} dark street cells of {len(I)}")
        if not donker.any():
            break
        di, dk, dy = I[donker], K[donker], Y[donker]
        order = np.lexsort((dk, di))
        bezet = np.zeros((NX // 4 + 2, NZ // 4 + 2), bool)
        for q in order:
            i, k, y = int(di[q]), int(dk[q]), int(dy[q])
            if bezet[i // 4, k // 4]:
                continue
            for dyy in (2, 1):
                if W.v[i, y + dyy - Y0, k] == 0:
                    B.zetv([i], [y + dyy], [k], "minecraft:light[level=13,waterlogged=false]")
                    gezet += 1
                    bezet[max(0, i // 4 - 1):i // 4 + 2, max(0, k // 4 - 1):k // 4 + 2] = True
                    break
        del L
    L = lichtkaart(W)
    l = L[I, Y - LY0, K]
    B.licht_rest = int((l < 7).sum())
    if B.licht_rest:
        import collections
        d = l < 7
        c = collections.Counter(zip(((I[d] + X0) // 16 * 16).tolist(), ((K[d] + Z0) // 16 * 16).tolist()))
        log("  dark by 16 x 16: " + ", ".join(f"({a},{b}) {n}" for (a, b), n in c.most_common(10)))
        log("  e.g. " + ", ".join(f"({a + X0},{y},{b + Z0})" for a, y, b in list(zip(I[d].tolist(), Y[d].tolist(), K[d].tolist()))[:6]))
    B.licht_n = len(I)
    log(f"light: {gezet} light blocks; still dark {B.licht_rest} of {len(I)} street cells")
