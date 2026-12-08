"""Zone 11 slice land4: quick looks into the build window while developing (no ray tracer): a vertical cut along a line and a horizontal
slice, block colours from the wiki map palette (fallback: a hash), written as PNG (scaled up).

    from land4_snede import snede, plak
    snede(W, (x1, z1), (x2, z2), y0, y1, "uit.png")      plak(W, x1, z1, x2, z2, y, "uit.png")
"""
import math
import zlib

import numpy as np
from PIL import Image

KLEUR = {"air": (200, 225, 245), "light": (215, 235, 250), "water": (60, 90, 200), "deepslate": (70, 70, 78), "blackstone": (45, 40, 50),
         "stone": (125, 125, 125), "andesite": (135, 135, 130), "tuff": (110, 110, 100), "iron_bars": (160, 160, 170), "chain": (90, 90, 100),
         "lantern": (240, 200, 90), "campfire": (250, 120, 40), "wool": (220, 220, 220), "concrete": (150, 150, 150), "gold": (240, 200, 40),
         "planks": (150, 110, 70), "log": (110, 80, 50), "decor": (255, 0, 255), "offerschaal": (0, 255, 120), "bloem": (240, 120, 180),
         "gras": (110, 160, 80), "dak": (140, 70, 60), "leiding": (190, 190, 190)}


def kleur(s):
    n = s.split(":")[-1].split("[")[0]
    for k in ("decor", "offerschaal", "bloem", "light", "iron_bars", "chain", "lantern", "campfire", "gold", "wool", "planks", "log", "water",
              "gras", "dak", "leiding", "blackstone", "deepslate", "andesite", "tuff", "concrete", "stone", "air"):
        if k in n:
            c = KLEUR[k]
            h = zlib.crc32(n.encode()) % 30 - 15
            return tuple(int(max(0, min(255, q + h))) for q in c) if k not in ("air", "light") else c
    h = zlib.crc32(n.encode())
    return (h % 200 + 30, (h >> 8) % 200 + 30, (h >> 16) % 200 + 30)


def _lut(W):
    return np.array([kleur(s) for s in W.pal], np.uint8)


def snede(W, p0, p1, y0, y1, uit, schaal=3):
    lut = _lut(W)
    L = int(math.hypot(p1[0] - p0[0], p1[1] - p0[1])) + 1
    img = np.zeros((y1 - y0, L, 3), np.uint8)
    for i in range(L):
        t = i / max(L - 1, 1)
        x, z = p0[0] + (p1[0] - p0[0]) * t, p0[1] + (p1[1] - p0[1]) * t
        ii, kk = int(math.floor(x)) - W.o[0], int(math.floor(z)) - W.o[2]
        if not (0 <= ii < W.s[0] and 0 <= kk < W.s[2]):
            continue
        col = W.v[ii, y0 - W.o[1]:y1 - W.o[1], kk]
        img[:len(col), i] = lut[col][::-1][:y1 - y0] if False else lut[col]
    img = img[::-1]
    Image.fromarray(img).resize((L * schaal, (y1 - y0) * schaal), Image.NEAREST).save(uit)


def plak(W, x1, z1, x2, z2, y, uit, schaal=3):
    lut = _lut(W)
    a = W.v[x1 - W.o[0]:x2 - W.o[0], y - W.o[1], z1 - W.o[2]:z2 - W.o[2]]
    img = lut[a].transpose(1, 0, 2)
    Image.fromarray(img).resize(((x2 - x1) * schaal, (z2 - z1) * schaal), Image.NEAREST).save(uit)


def boven(W, x1, z1, x2, z2, uit, schaal=2):
    """top view: the colour of the highest non-air block, shaded by height."""
    lut = _lut(W)
    sub = W.v[x1 - W.o[0]:x2 - W.o[0], :, z1 - W.o[2]:z2 - W.o[2]]
    licht = np.array([s.split(":")[-1].startswith(("air", "light")) for s in W.pal])
    vol = ~licht[sub]
    hoog = np.where(vol.any(1), sub.shape[1] - 1 - np.argmax(vol[:, ::-1, :], axis=1), 0)
    ii, kk = np.meshgrid(np.arange(sub.shape[0]), np.arange(sub.shape[2]), indexing="ij")
    top = sub[ii, hoog, kk]
    c = lut[top].astype(float)
    sh = np.clip(0.55 + (hoog - hoog.min()) / max(1, np.ptp(hoog)) * 0.6, 0, 1.2)
    c = np.clip(c * sh[..., None], 0, 255).astype(np.uint8).transpose(1, 0, 2)
    Image.fromarray(c).resize(((x2 - x1) * schaal, (z2 - z1) * schaal), Image.NEAREST).save(uit)
