"""Zone 7: small pits you can't climb out of are filled (copy of zone6/bouw6.vul_putjes, without its hand-made spots)."""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "zone6"))


def vul_putjes(W, y_lo=40, y_hi=200, log=print):
    """[u-z6afronding] Walkability post-pass over the whole zone-7 window (copy of zone6/bouw6.vul_putjes) (after the cities, landmarks, palms and figures):
    small sky-open pits of 1 or 2 columns whose rims are all 2+ higher (a gap between two houses, a coconut hole in a palm
    crown, a 1x1 shaft in the canyon rock, a water hole between canal walls) are filled up to 1 below the lowest rim with
    the pit's own floor block. You used to fall in from a roof/cliff and never get out (loopcheck VAL). Stair floors,
    fences and anything that is not air/water in the fill range are left alone (stair openings, doors, wells with decor)."""
    import poi6
    import loopcheck as LC
    K = poi6.Klassen(W)
    vast = np.isin(K.k, [LC.SOLID, LC.HALF, LC.STAIR, LC.DIRT_PATH, LC.FENCE])
    water = np.array([p.startswith("minecraft:water") for p in W.pal], bool)
    X, Y, Z = W.v.shape
    j0, j1 = max(1, W.vy(y_lo)), min(Y - 1, W.vy(y_hi))
    H = np.full((X, Z), -1, np.int32)
    for i0 in range(0, X, 64):
        sl = vast[W.v[i0:i0 + 64, j0:j1, :]]                      # (x, y, z)
        heeft = sl.any(axis=1)
        top = (j1 - j0 - 1) - np.argmax(sl[:, ::-1, :], axis=1)
        H[i0:i0 + 64] = np.where(heeft, top + j0, -1)
    P = np.pad(H, 1, mode="edge")
    nb = np.stack([P[2:, 1:-1], P[:-2, 1:-1], P[1:-1, 2:], P[1:-1, :-2]])     # +x, -x, +z, -z
    hoog = nb >= (H + 2)[None]
    enkel = hoog.all(axis=0)
    # pairs: exactly one rim side open, onto a neighbour at the same height that is itself closed on its other 3 sides
    paar = np.zeros_like(enkel)
    een_open = hoog.sum(axis=0) == 3
    for d, (dx, dz) in enumerate(((1, 0), (-1, 0), (0, 1), (0, -1))):
        kand = een_open & ~hoog[d] & (np.abs(nb[d] - H) <= 1)
        ii, kk = np.nonzero(kand)
        for i, k in zip(ii, kk):
            i2, k2 = i + dx, k + dz
            if 0 <= i2 < X and 0 <= k2 < Z and een_open[i2, k2] and not hoog[d ^ 1, i2, k2]:
                paar[i, k] = True
    gevuld = 0
    plekken = []
    stair_ids = K.k == LC.STAIR
    fence_ids = K.k == LC.FENCE
    def muur(i2, k2, h):
        """Height of the contiguous solid wall in column (i2, k2) right above level h (0 = no wall)."""
        if not (0 <= i2 < X and 0 <= k2 < Z):
            return 0
        n = 0
        while n < 10 and h + 1 + n < Y and vast[W.v[i2, h + 1 + n, k2]]:
            n += 1
        return n

    for i, k in zip(*np.nonzero((enkel | paar) & (H > 0))):
        h = H[i, k]
        # the rim must be real walls touching the pit (not a roof/awning high above an open neighbour)
        wanden = []
        for d, (dx, dz) in enumerate(((1, 0), (-1, 0), (0, 1), (0, -1))):
            if hoog[d, i, k]:
                wanden.append(muur(i + dx, k + dz, h))
        if not wanden or min(wanden) < 2:
            continue
        rim = h + 1 + min(wanden)
        if rim - h > 9:
            continue
        vloer = W.v[i, h, k]
        if stair_ids[vloer] or fence_ids[vloer] or water[W.v[i, h + 1, k]]:
            continue
        kol = W.v[i, h + 1:rim, k]
        if not all(c == 0 for c in kol):
            continue
        W.v[i, h + 1:rim, k] = vloer
        gevuld += 1
        plekken.append((int(W.b[0] + i), int(W.b[1] + h + 1), int(W.b[2] + k)))
    log(f"  putjes gevuld: {gevuld} kolommen")
    return plekken
