"""Zone 9, slice decor: pictures of the vox files as the client draws them (the same matrices as Z9Vox/Z9DecorRenderer), with the fixed plates.
python decor_vox.py beeld DIR"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw

import decor_vox as D

KL = {"white_concrete": (207, 213, 214), "white_wool": (234, 236, 237), "gold_block": (246, 208, 61), "yellow_concrete": (241, 175, 21), "orange_concrete": (224, 97, 1),
      "light_blue_concrete": (36, 137, 199), "lime_terracotta": (104, 118, 53), "green_concrete": (73, 91, 36), "lime_concrete": (94, 169, 24), "green_terracotta": (76, 83, 42),
      "purple_terracotta": (118, 70, 86), "brown_concrete": (96, 60, 32), "purple_concrete": (100, 32, 156), "gray_concrete": (55, 58, 62), "light_gray_concrete": (125, 125, 115),
      "red_concrete": (142, 33, 33), "blue_concrete": (45, 47, 143), "black_concrete": (8, 10, 15), "spruce_planks": (115, 85, 49), "smooth_sandstone": (223, 214, 170),
      "stripped_birch_wood[axis=y]": (196, 176, 118), "guhs:pastelbaksteen_korenbloem": (170, 190, 236), "guhs:pastelbaksteen_lavendel": (200, 180, 236),
      "guhs:pastelbaksteen_orchidee": (222, 170, 222), "guhs:pastelbaksteen_aqua": (150, 222, 216), "guhs:vr_z9_inktletter[licht=false]": (52, 54, 104)}
VL = [((1, 0, 0), .74), ((-1, 0, 0), .74), ((0, 1, 0), 1.0), ((0, -1, 0), .5), ((0, 0, 1), .94), ((0, 0, -1), .86)]


def vlakken(vox):
    """-> corners [n, 4, 3], colour [n, 3]: the faces nobody hides."""
    s = {v[:3]: v[3] for v in vox}
    P, K = [], []
    for (x, y, z), m in s.items():
        for ((a, b, c), f) in VL:
            if (x + a, y + b, z + c) in s:
                continue
            o = np.array([x, y, z], float) + [max(a, 0), max(b, 0), max(c, 0)]
            u, v = [(0, 1, 0), (0, 0, 1)] if a else [(1, 0, 0), (0, 0, 1)] if b else [(1, 0, 0), (0, 1, 0)]
            P.append([o, np.array(u, float), np.array(v, float)])
            K.append(np.array(KL[m]) * f)
    return np.array(P), np.array(K)


def rot(as_, g):
    a = math.radians(g)
    c, s = math.cos(a), math.sin(a)
    return np.array({"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]], "z": [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[as_])


def deel(d, hoek):
    P, K = vlakken(d.vox)
    M = rot("y", d.yaw) @ rot("z" if d.groep == 3 else "x", hoek) @ np.diag([d.schaal, d.schaal, d.schaal * d.dikte if d.dikte != 1 else d.schaal])
    P = P.copy()
    P[:, 0] = (P[:, 0] - np.array(d.spil)) @ M.T + np.array(d.plek)
    P[:, 1] = P[:, 1] @ M.T
    P[:, 2] = P[:, 2] @ M.T
    return P, K


class Bak:
    def __init__(self):
        self.vox = {}

    def zet(self, x, y, z, m, keep=False):
        if m and (not keep or (x, y, z) not in self.vox):
            self.vox[(x, y, z)] = m


def scene(nr, stand):
    """stand: hoek per group: 0 shut, 1 open; alle: the fan too."""
    d = [deel(q, q.open if q.groep == 3 or stand != "dicht" and (q.groep == 0 or stand == "alle") else q.dicht) if q.groep != 3 else deel(q, q.dicht)
         for q in D.delen(nr) if stand == "alle" and q.groep != 2 or stand == "open" and q.groep in (0, 3) or stand == "dicht" and (q.toon or q.groep == 2) or stand == "half" and q.groep == 0]
    if stand == "half":
        d = [deel(q, q.dicht * .5) for q in D.delen(nr) if q.groep == 0]
    W = Bak()
    D.teken_vast(W, nr)
    if W.vox:
        d.append(vlakken([k + (m,) for k, m in W.vox.items()]))
    g = np.array([[[x, -.02, z], [4, 0, 0], [0, 0, 4]] for x in range(-70, 70, 4) for z in range(-70, 70, 4)], float)
    kl = np.array([np.array((236, 228, 190)) * (1 if (int(q[0][0]) // 4 + int(q[0][2]) // 4) % 2 else .96) for q in g])
    d.append((g, kl))
    return np.concatenate([q[0] for q in d]), np.concatenate([q[1] for q in d])


def teken(P, K, oog, kijk, fov=58, b=560, h=440):
    oog, kijk = np.array(oog, float), np.array(kijk, float)
    f = kijk - oog
    f /= np.linalg.norm(f)
    r = np.cross(f, [0, 1, 0])
    r /= np.linalg.norm(r)
    u = np.cross(r, f)
    sc = b / 2 / math.tan(math.radians(fov) / 2)
    n = 14
    t = (np.arange(n) + .5) / n
    A, B = np.meshgrid(t, t)
    zb = np.full(b * h, 1e9)
    im = np.tile(np.array((150, 190, 235), float), (b * h, 1))
    for k in range(0, len(P), 4000):
        p, c = P[k:k + 4000], K[k:k + 4000]
        q = p[:, None, 0] + p[:, None, 1] * A.ravel()[None, :, None] + p[:, None, 2] * B.ravel()[None, :, None]
        v = q - oog
        z = v @ f
        x = np.floor(b / 2 + sc * (v @ r) / np.maximum(z, .1)).astype(int)
        y = np.floor(h / 2 - sc * (v @ u) / np.maximum(z, .1)).astype(int)
        ok = (z > .3) & (x >= 0) & (x < b) & (y >= 0) & (y < h)
        ix = (y * b + x)[ok]
        zz = z[ok]
        cc = np.repeat(c[:, None], n * n, 1)[ok]
        o = np.argsort(-zz)
        ix, zz, cc = ix[o], zz[o], cc[o]
        beter = zz < zb[ix]
        ix, zz, cc = ix[beter], zz[beter], cc[beter]
        zb[ix] = zz
        im[ix] = cc
    return Image.fromarray(np.clip(im, 0, 255).astype(np.uint8).reshape(h, b, 3))


def alles(uit, nrs=None):
    os.makedirs(uit, exist_ok=True)
    for nr in nrs or D.NAAM:
        blad = Image.new("RGB", (560 * 3, 440 * 2))
        k = 62 + (14 if nr in (5, 11, 3) else 0)
        oost = nr == 9
        for i, (st, voor) in enumerate((("dicht", 1), ("open", 1), ("alle", 1), ("dicht", -1), ("half", 1), ("alle", -1))):
            P, K = scene(nr, st)
            oog = (k * voor, 26, 18) if oost else (18, 26, k * voor if voor > 0 else -k - 34)
            im = teken(P, K, oog, (0, 26, -14) if not oost else (-14, 12, 0))
            ImageDraw.Draw(im).text((8, 6), "%02d %s %s %s" % (nr, D.NAAM[nr], st, "voor" if voor > 0 else "achter"), fill=(0, 0, 0))
            blad.paste(im, (i % 3 * 560, i // 3 * 440))
        blad.save(os.path.join(uit, "decor_%02d.png" % nr))
    E = D.ezelsoor()
    im = Image.new("RGB", (58 * 10, 58 * 10), (240, 232, 208))
    dr = ImageDraw.Draw(im)
    dr.line([(0, 580), (580, 0)], fill=(200, 180, 150), width=2)
    for d in E:
        for (x, y, z, m) in d.vox:
            dr.rectangle((x * 10, z * 10, x * 10 + 9, z * 10 + 9), fill=KL[m])
    im.save(os.path.join(uit, "ezelsoor_boven.png"))
    P, K = deel(D.zwaan()[0], 0)
    teken(P, K, (3, 2, 3.5), (0, .8, 0), b=400, h=300).save(os.path.join(uit, "zwaan.png"))
