"""Zone 10/11: the deterministic noise of the approved renders (renders-holleberg/_bron/schemerkit.py), copied so the land
matches the renders block for block where the formulas are the same. World coordinates, numpy arrays."""
import numpy as np


def _hash2(ix, iz, seed):
    h = (ix.astype(np.int64) * 374761393 + iz.astype(np.int64) * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def _hash3(ix, iy, iz, seed):
    h = (ix.astype(np.int64) * 374761393 + iy.astype(np.int64) * 1103515245 + iz.astype(np.int64) * 668265263
         + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def hash3(x, y, z, seed=0):
    """0..1 per block."""
    return _hash3(np.floor(np.asarray(x, float)), np.floor(np.asarray(y, float)), np.floor(np.asarray(z, float)), seed)


def vnoise(x, z, cell=32.0, seed=1, oct=3):
    """smooth value noise -1..1."""
    x = np.asarray(x, float)
    z = np.asarray(z, float)
    tot, amp, out = 0.0, 1.0, 0.0
    for o in range(oct):
        fx, fz = x / cell, z / cell
        ix, iz = np.floor(fx), np.floor(fz)
        tx, tz = fx - ix, fz - iz
        tx, tz = tx * tx * (3 - 2 * tx), tz * tz * (3 - 2 * tz)
        s = seed * 31 + o * 7
        a = _hash2(ix, iz, s)
        b = _hash2(ix + 1, iz, s)
        c = _hash2(ix, iz + 1, s)
        d = _hash2(ix + 1, iz + 1, s)
        v = (a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz
        out = out + amp * (v * 2 - 1)
        tot += amp
        amp *= 0.5
        cell /= 2.0
    return out / tot


def ruis(X, Z, schaal, seed, oct=4):
    """fractal noise as berg.ruis / zl.ruis (about -0.5..0.5)."""
    v, a, n = 0.0, 1.0, 0.0
    for i in range(oct):
        v = v + vnoise(X / schaal * 2 ** i, Z / schaal * 2 ** i, 1, seed + i) * a
        n += a
        a *= .5
    return v / n


def sm(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)
