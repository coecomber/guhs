"""Zone 9: the FIXED cardboard scenery behind the tales that geb1 and geb3 did not draw themselves (02-07, 11, 12, 13), from
renders-sprookjes/_bron/decor9.py: flat panels along an arc on the north side of the field. What opens per player (suns, moons, stars,
clouds, extra towers and crowns, the playing cards) is NOT here: slice decor9 (Java) draws that; the builders' W.beweging "decor" lists it.
01, 08, 09 and 10 have their scenery in their own bouw().

A panel never cuts through a builder's block (one cell around it stays free); the cell of the anchor z9_<nn>_decor stays free.
"""
import math

import numpy as np
from scipy import ndimage

import kit9b
from rvorm import PI

WIT = "white_concrete"
Plaat = kit9b.Plaat


def boog(W, p, x, y, z, R, bezet, letter, pan=8, rand=WIT, dik=2, steunen=(.2, .5, .8)):
    """Plate p in straight panels along a circle of radius R round (x, z), north side; y = the lowest row."""
    a = np.flipud(np.asarray(p.im)).T.copy()
    m = a > 0
    q = np.pad(m, 1)
    dil = q.copy()
    for (i, j) in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)):
        dil |= np.roll(np.roll(q, i, 0), j, 1)
    buiten = dil[:, 1:] & ~q[:, 1:]
    ox = int(round(x - p.b / 2))
    vorig = None
    n = 0

    def zet(xx, yy, zz, s):
        i, j, k = xx - W.o[0], yy - W.o[1], zz - W.o[2]
        if letter[i, k] or bezet[i - bezet_o[0], j - bezet_o[1], k - bezet_o[2]] or (W.v[i, j, k] and j + W.o[1] != y):
            return 0
        W.zet(xx, yy, zz, s)
        return 1
    bezet, bezet_o = bezet

    def zlijn(i):
        xc = (int(math.floor((i - p.b / 2) / pan)) + .5) * pan
        return int(round(z - math.sqrt(max(1.0, R * R - min(R * .97, abs(xc)) ** 2))))
    for i in range(-1, p.b + 1):
        zz = zlijn(i)
        kol = a[i] if 0 <= i < p.b else np.zeros(p.h, a.dtype)
        rk = buiten[i + 1]
        dz0, dz1 = zz - dik + 1, zz
        if vorig is not None and vorig != zz:
            dz0, dz1 = min(dz0, vorig), max(dz1, min(vorig, zz + 6)) if vorig > zz else dz1
        for j in range(p.h + 1):
            c = kol[j] if j < p.h else 0
            mat = p.mat[c] if c else (rand if (j < rk.shape[0] and rk[j]) else None)
            if mat:
                for k in range(dz0, dz1 + 1):
                    n += zet(ox + i, y + j, k, mat)
        vorig = zz
    for f_ in steunen:                                                    # cardboard supports
        i = int(p.b * f_)
        k = np.nonzero(a[i])[0]
        if not len(k):
            continue
        zz, hh = zlijn(i), int(min(k.max() * .5, 12))
        for d_ in range(1, hh // 2 + 1):
            for j in range(0, hh - 2 * d_ + 1):
                n += zet(ox + i, y + j, zz - dik + 1 - d_, WIT)
    return n


def heuvels(p, m, hs, stap):
    p.veel([(0, 0)] + [(k * stap, h) for k, h in enumerate(hs)] + [(p.b - 1, hs[-1]), (p.b - 1, 0)], m)
    return p


def spar(p, x, h, r, m, n=3):
    for k in range(n):
        a = h * (.12 + k * .26)
        p.veel([(x - r * (1 - k * .22), a), (x + r * (1 - k * .22), a), (x, min(h, a + h * .48))], m)


def platen(nr, r):
    """[(plate, arc radius, panel width)] of a tale."""
    if nr == 2:
        p = heuvels(Plaat(54, 56), "purple_terracotta", (24, 36, 28, 44, 30, 26), 10.6)
        for a in range(5):
            p.vak(24 + a * 6, 34, 24 + a * 6, 46 + (a * 5) % 7, "purple_terracotta")
        return [(p, r - 1, 8)]
    if nr == 3:
        p = heuvels(Plaat(76, 46), "lime_concrete", (15, 23, 14, 25, 16, 22, 15), 12.6)
        for a in range(2, 76, 7):
            p.veel([(a, 0), (a + 3, 0), (a + 1, 11 + a % 5)], "green_terracotta")
        q = Plaat(60, 12)
        for a in range(0, 60, 5):
            q.vak(a, 0, a + 2, 6 + a % 3, "brown_concrete")
        q.vak(0, 3, 59, 4, "brown_concrete")
        return [(p, r - 2, 8), (q, 40, 8)]
    if nr == 4:
        p = Plaat(56, 52)
        for (a, h, q) in ((6, 30, 7), (49, 32, 8)):
            p.boom(a, h, q, "green_concrete" if a % 4 else "green_terracotta")
        p.boom(20, 21, 6, "green_terracotta").boom(34, 24, 6, "green_concrete")
        heuvels(p, "lime_terracotta", (10, 14, 9, 15, 10, 12), 11)
        return [(p, r - 1, 8)]
    if nr == 5:
        p = Plaat(54, 66)
        p.veel([(0, 0), (0, 26), (8, 42), (20, 54), (27, 58), (34, 54), (46, 42), (53, 26), (53, 0)], "guhs:pastelbaksteen_korenbloem")
        for (a, b, h) in ((10, 3, 24), (19, 3, 34), (27, 4, 42), (36, 3, 34), (45, 3, 24)):
            p.vak(a - b, 0, a + b, h, "guhs:pastelbaksteen_lavendel")
            p.veel([(a - b - 2, h), (a + b + 2, h), (a, h + 9)], "purple_concrete")
            p.vak(a, h - 8, a, h - 4, "yellow_concrete")
        return [(p, r - 1, 8)]
    if nr == 6:
        uit = []
        for (R, kl, h, q, n) in ((r - 1, "green_terracotta", 33, 7, 6), (r - 6, "green_concrete", 25, 6, 5)):
            p = Plaat(44, 38)
            for a in range(n):
                spar(p, 5 + a * 34 / (n - 1), h + (a * 5) % 4, q, kl)
            p.vak(0, 0, 43, 3, kl)
            uit.append((p, R, 8))
        return uit
    if nr == 7:
        p = Plaat(48, 40)
        for a in range(7):
            c, h = 4 + a * 6.6, (20, 27, 33, 37, 32, 26, 19)[a]
            p.veel([(c - 9, 0), (c + 9, 0), (c, h)], ("gray_concrete", "light_gray_concrete")[a % 2])
            p.veel([(c - 3, h * .68), (c + 3, h * .68), (c, h)], "white_wool")
        return [(p, r - 1, 8)]
    if nr == 11:
        p = Plaat(70, 46)
        heuvels(p, "green_concrete", (12, 16, 11, 17, 12, 14), 14)
        for a in range(3, 70, 9):                                         # a hedge of cut roses, two hearts and two spades in it
            p.veel([(a - 3, 8), (a + 3, 8), (a, 12)], "red_concrete")
        for (c, m) in ((12, "red_concrete"), (58, "black_concrete")):
            p.rond(c - 2, 9, 2, m).rond(c + 2, 9, 2, m)
            p.veel([(c - 4, 9), (c + 4, 9), (c, 3)], m)
        return [(p, r - 1, 14)]
    if nr == 12:
        p = heuvels(Plaat(52, 54), "lime_concrete", (14, 20, 13, 22, 14, 18), 10.4)
        for a in range(0, 52, 7):
            p.veel([(a, 0), (a + 2, 0), (a + 3, 10 + a % 4), (a + 1, 10 + a % 4)], "yellow_concrete")
        return [(p, r - 1, 8)]
    if nr == 13:
        p = Plaat(44, 46)
        p.veel([(0, 0), (0, 24), (10, 36), (22, 42), (34, 36), (43, 24), (43, 0)], "guhs:pastelbaksteen_korenbloem")
        for a in range(6):
            spar(p, 3 + a * 7.6, 22 + (a * 5) % 6, 6, "green_terracotta")
        return [(p, r - 1, 8)]
    return []


def alles(W, talen, letter, log=print):
    for (k, nr, x, y, z, r, t) in talen:
        pl = platen(nr, r)
        if not pl:
            continue
        o = (x - r - 14 - W.o[0], 0, z - r - 20 - W.o[2])
        sl = (slice(o[0], o[0] + 2 * r + 28), slice(0, W.s[1]), slice(o[2], o[2] + 2 * r + 34))
        j0, j1 = y - 6 - W.o[1], y + 80 - W.o[1]
        sl = (sl[0], slice(j0, j1), sl[2])
        b = W._raak[0][sl] & (W.v[sl] != 0)
        b[:, :6, :] = False                                              # (paths and floors in the ground do not stop a panel)
        b = ndimage.binary_dilation(b, np.ones((3, 1, 3), bool)) | ndimage.binary_dilation(b, iterations=1)
        bezet = (b, (o[0], j0, o[2]))
        n = [boog(W, p, x, y - 1, z, R, bezet, letter, pan=pan) for (p, R, pan) in pl]
        for v in ("z9_%02d_decor" % nr,):
            if v in W.ankers:
                a, c, e = W.ankers[v]["p"]
                for q in (0, 1):
                    W.zet(a, c + q, e, None)
        log("decor %02d: %s blokken" % (nr, n))
