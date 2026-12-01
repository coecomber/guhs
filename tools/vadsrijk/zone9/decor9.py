"""Zone 9: the FIXED cardboard scenery behind the tales whose builder did not draw it (02-07, 11, 12, 13). The plates are decor_vox.VAST (slice
decor: the same drawings its opening parts hide behind); this only places them: a panel never cuts through a builder's block (one cell round
it stays free) or a letter. 01, 08 and 10 draw their own plates in bouw(), 09 has reeds. What opens per player is never a block.
"""
import math

import numpy as np
from scipy import ndimage

import decor_vox

WIT = decor_vox.WIT
NRS = (2, 3, 4, 5, 6, 7, 11, 12, 13)


def boog(W, p, x, y, z, R, bezet, o, letter, pan=8, dik=2):
    """decor_vox.boog round (x, z), bottom row on y - 1; only into free cells."""
    a = p.raster()
    br = decor_vox.rand(a)
    ox, vorig, n = -(p.b // 2), None, 0

    def paneel(i):
        return int(round(-math.sqrt(max(1.0, R * R - min(R * .97, abs((math.floor((i - p.b / 2) / pan) + .5) * pan)) ** 2))))

    def zet(dx, dy, dz, s):
        i, j, k = x + dx - W.o[0], y + dy - W.o[1], z + dz - W.o[2]
        if letter[i, k] or bezet[i - o[0], j - o[1], k - o[2]] or (W.v[i, j, k] and dy > -1):
            return 0
        W.zet(x + dx, y + dy, z + dz, s)
        return 1
    for i in range(-1, p.b + 1):
        zz = paneel(i)
        z0, z1 = zz - dik + 1, zz
        if vorig is not None and vorig != zz:
            z0, z1 = min(z0, vorig), max(z1, min(vorig, zz + 6)) if vorig > zz else z1
        for j in range(p.h + 1):
            c = a[i, j] if 0 <= i < p.b and j < p.h else 0
            m = p.mat[c] if c else (WIT if br[i + 1, j + 1] else None)
            if m:
                for k in range(z0, z1 + 1):
                    n += zet(ox + i, j - 1, k, m)
        vorig = zz
    for f_ in (.2, .5, .8):                                               # cardboard props
        i = int(p.b * f_)
        k = np.nonzero(a[i])[0]
        if len(k):
            zz, hh = paneel(i), int(min(k.max() * .5, 12))
            for d_ in range(1, hh // 2 + 1):
                for j in range(0, hh - 2 * d_ + 1):
                    n += zet(ox + i, j - 1, zz - dik + 1 - d_, WIT)
    return n


def alles(W, talen, letter, log=print):
    for (k, nr, x, y, z, r, t) in talen:
        if nr not in NRS:
            continue
        o = (x - r - 14 - W.o[0], y - 6 - W.o[1], z - r - 20 - W.o[2])
        sl = (slice(o[0], o[0] + 2 * r + 28), slice(o[1], o[1] + 86), slice(o[2], o[2] + 2 * r + 34))
        b = W._raak[0][sl] & (W.v[sl] != 0)
        b[:, :6, :] = False                                              # (paths and floors in the ground do not stop a panel)
        b = ndimage.binary_dilation(b, np.ones((3, 1, 3), bool)) | ndimage.binary_dilation(b, iterations=1)
        n = [boog(W, p, x, y, z, R, b, o, letter, pan) for (p, R, pan) in decor_vox.VAST[nr]]
        a = W.ankers.get("z9_%02d_decor" % nr)
        if a:
            for q in (0, 1):
                W.zet(a["p"][0], a["p"][1] + q, a["p"][2], None)
        log("decor %02d: %s blokken" % (nr, n))
