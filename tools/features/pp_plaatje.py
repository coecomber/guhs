"""
A tiny software renderer for GeckoLib geo + texture (+ one animation frame): orthographic, textured, z-buffered, alpha tested, with
soft face shading. Used by vadsrijk_pp_wezens.py for the album pictures (and to look at the models without a client).
"""
import json
import math
import os

import numpy as np
from PIL import Image

LICHT = {"up": 1.0, "north": 0.95, "south": 0.86, "east": 0.84, "west": 0.84, "down": 0.66}


def _R(rx, ry, rz):
    rx, ry, rz = (math.radians(v) for v in (rx, ry, rz))
    X = np.array([[1, 0, 0], [0, math.cos(rx), -math.sin(rx)], [0, math.sin(rx), math.cos(rx)]])
    Y = np.array([[math.cos(ry), 0, math.sin(ry)], [0, 1, 0], [-math.sin(ry), 0, math.cos(ry)]])
    Z = np.array([[math.cos(rz), -math.sin(rz), 0], [math.sin(rz), math.cos(rz), 0], [0, 0, 1]])
    return Z @ Y @ X


def _aff(p, R, s=(1, 1, 1), t=(0, 0, 0)):
    """x -> p + t + R * S * (x - p) as a 4x4."""
    M = np.eye(4)
    A = R @ np.diag(s)
    p = np.array(p, float)
    M[:3, :3] = A
    M[:3, 3] = p + np.array(t, float) - A @ p
    return M


def _waarde(v, leeg):
    if isinstance(v, dict):
        v = v.get("vector", v.get("post", v.get("pre")))
        if isinstance(v, dict):
            v = v.get("vector")
    if isinstance(v, (int, float, str)):
        v = [v, v, v]
    try:
        return tuple(float(x) for x in v)
    except (TypeError, ValueError):
        return leeg


def _kanaal(k, t, leeg):
    if k is None:
        return leeg
    if not isinstance(k, dict) or "vector" in k:
        return _waarde(k, leeg)
    pts = sorted((float(a), _waarde(b, leeg)) for a, b in k.items())
    if t <= pts[0][0]:
        return pts[0][1]
    for (a, va), (b, vb) in zip(pts, pts[1:]):
        if t <= b:
            f = (t - a) / max(1e-6, b - a)
            return tuple(x + (y - x) * f for x, y in zip(va, vb))
    return pts[-1][1]


def vlakken(geo, anim=None, t=0.0, verborgen=()):
    """[(4 corners, uv rect, face)] of all cubes (Bedrock axes: y up, front = -z), and the texture size the uvs are in."""
    g = geo["minecraft:geometry"][0]
    per = {b["name"]: b for b in g["bones"]}
    M, weg = {}, {}

    def mat(n):
        if n in M:
            return M[n]
        b = per[n]
        ouder = mat(b["parent"]) if b.get("parent") in per else np.eye(4)
        weg[n] = n in verborgen or (b.get("parent") in per and weg[b["parent"]])
        r = list(b.get("rotation", (0, 0, 0)))
        a = (anim or {}).get("bones", {}).get(n, {})
        ar = _kanaal(a.get("rotation"), t, (0, 0, 0))
        ap = _kanaal(a.get("position"), t, (0, 0, 0))
        s = _kanaal(a.get("scale"), t, (1, 1, 1))
        rr = [r[i] + ar[i] for i in range(3)]
        M[n] = ouder @ _aff(b.get("pivot", (0, 0, 0)), _R(-rr[0], -rr[1], rr[2]), s, ap)
        return M[n]

    uit = []
    for b in g["bones"]:
        m = mat(b["name"])
        if weg[b["name"]]:
            continue
        for c in b.get("cubes", []):
            inf = c.get("inflate", b.get("inflate", 0.0)) or 0.0
            o = np.array(c["origin"], float) - inf
            s = np.array(c["size"], float) + 2 * inf
            mm = m
            if c.get("rotation"):
                cr = c["rotation"]
                mm = m @ _aff(c.get("pivot", (0, 0, 0)), _R(-cr[0], -cr[1], cr[2]))
            x0, y0, z0 = o
            x1, y1, z1 = o + s
            P = {   # (top-left, top-right, bottom-right, bottom-left) seen from outside
                "north": ((x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)),
                "south": ((x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)),
                "east": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)),
                "west": ((x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)),
                "up": ((x1, y1, z1), (x0, y1, z1), (x0, y1, z0), (x1, y1, z0)),
                "down": ((x1, y0, z0), (x0, y0, z0), (x0, y0, z1), (x1, y0, z1))}
            uv = c.get("uv")
            if isinstance(uv, list):   # box uv
                u, v = uv
                w, h, d = (math.floor(q) for q in c["size"])
                F = {"up": (u + d + w, v + d, -w, -d), "down": (u + d + 2 * w, v + d, -w, -d), "west": (u + d + w, v + d, d, h),
                     "north": (u + d, v + d, w, h), "east": (u, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}
            else:
                F = {k: (*f["uv"], *f.get("uv_size", (1, 1))) for k, f in uv.items()}
            for k, f in F.items():
                pts = np.array([(*p, 1.0) for p in P[k]]) @ mm.T
                uit.append((pts[:, :3], f, k))
    return uit, (g["description"].get("texture_width", 64), g["description"].get("texture_height", 64))


def teken(quads, texmaat, tex, maat=192, yaw=35, pitch=18, marge=0.06, kader=None):
    """Renders to a transparent square. kader = (cx, cy, half) in model px of the screen plane, or None = fit."""
    T = np.asarray(tex.convert("RGBA")).astype(np.float32)
    sx, sy = T.shape[1] / texmaat[0], T.shape[0] / texmaat[1]
    a, b = math.radians(yaw), math.radians(pitch)
    naar = np.array([-math.sin(a) * math.cos(b), -math.sin(b), math.cos(a) * math.cos(b)])   # view direction (camera in front, -z)
    rechts = np.cross(naar, np.array([0.0, 1.0, 0.0]))
    rechts = rechts / np.linalg.norm(rechts)
    omhoog = np.cross(rechts, naar)
    P = [(np.stack([q @ rechts, q @ omhoog, q @ naar], 1), f, k) for q, f, k in quads]
    alle = np.vstack([p for p, _, _ in P])
    if kader is None:
        lo, hi = alle.min(0), alle.max(0)
        cx, cy = (lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2
        half = max(hi[0] - lo[0], hi[1] - lo[1]) / 2 * (1 + marge * 2)
    else:
        cx, cy, half = kader
    schaal = maat / (2 * half)
    Z = np.full((maat, maat), 1e9, np.float32)
    uit = np.zeros((maat, maat, 4), np.float32)

    def blend(p, f, k, doorzichtig):
        X = (p[:, 0] - cx) * schaal + maat / 2
        Y = maat / 2 - (p[:, 1] - cy) * schaal
        e1 = np.array([X[1] - X[0], Y[1] - Y[0]])
        e2 = np.array([X[3] - X[0], Y[3] - Y[0]])
        det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-6:
            return
        x0, x1 = max(0, int(min(X)) - 1), min(maat - 1, int(max(X)) + 1)
        y0, y1 = max(0, int(min(Y)) - 1), min(maat - 1, int(max(Y)) + 1)
        if x0 > x1 or y0 > y1:
            return
        yy, xx = np.mgrid[y0:y1 + 1, x0:x1 + 1]
        qx, qy = xx + 0.5 - X[0], yy + 0.5 - Y[0]
        u = (qx * e2[1] - qy * e2[0]) / det
        v = (e1[0] * qy - e1[1] * qx) / det
        m = (u >= 0) & (u < 1) & (v >= 0) & (v < 1)
        if not m.any():
            return
        z = p[0, 2] + u * (p[1, 2] - p[0, 2]) + v * (p[3, 2] - p[0, 2])
        fu, fv, fw, fh = f
        tx = np.clip(((fu + u * fw) * sx).astype(int), 0, T.shape[1] - 1)
        ty = np.clip(((fv + v * fh) * sy).astype(int), 0, T.shape[0] - 1)
        c = T[ty, tx]
        sub = Z[y0:y1 + 1, x0:x1 + 1]
        vol = c[..., 3] > 250
        hit = m & (z < sub) & ((~vol & (c[..., 3] > 25)) if doorzichtig else vol)
        if not hit.any():
            return
        dek = (c[..., 3] / 255.0)[..., None] if doorzichtig else np.ones(c.shape[:2] + (1,), np.float32)
        doel = uit[y0:y1 + 1, x0:x1 + 1]
        kl = c[..., :3] * LICHT[k]
        basis = np.where(doel[..., 3:] > 0, doel[..., :3], kl)
        nieuw = np.concatenate([basis * (1 - dek) + kl * dek, np.maximum(doel[..., 3:], dek * 255)], -1)
        doel[hit] = nieuw[hit]
        if not doorzichtig:
            sub[hit] = z[hit]

    for p, f, k in P:
        blend(p, f, k, False)
    for p, f, k in sorted(P, key=lambda q: -q[0][:, 2].mean()):
        blend(p, f, k, True)
    return Image.fromarray(np.clip(uit, 0, 255).astype(np.uint8))


def laad(assets, naam):
    with open(os.path.join(assets, "geckolib", "models", "entity", *naam.split("/")) + ".geo.json", encoding="utf-8") as f:
        return json.load(f)


def laad_anim(assets, bestand, naam):
    with open(os.path.join(assets, "geckolib", "animations", "entity", *bestand.split("/")) + ".animation.json", encoding="utf-8") as f:
        return json.load(f)["animations"][naam]


def verklein(im, maat, groot):
    """Premultiplied box downscale by `groot`."""
    A = np.asarray(im).astype(np.float32)
    al = A[..., 3:] / 255
    P = np.concatenate([A[..., :3] * al, A[..., 3:]], -1)
    P = P.reshape(maat, groot, maat, groot, 4).mean((1, 3))
    P[..., :3] = np.where(P[..., 3:] > 0, P[..., :3] / np.maximum(P[..., 3:] / 255, 1e-3), 0)
    return Image.fromarray(np.clip(P, 0, 255).astype(np.uint8))


def plaatje(assets, geo, textuur, maat=48, anim=None, t=0.0, alleen=None, verborgen=(), yaw=35, pitch=18, kader=None, groot=4):
    """A small picture (maat x maat, transparent) of a model; alleen = the bones to keep (default all)."""
    g = laad(assets, geo)
    if alleen is not None:
        g0 = g["minecraft:geometry"][0]
        g = {"minecraft:geometry": [dict(g0, bones=[b for b in g0["bones"] if b["name"] in alleen])]}
    a = laad_anim(assets, *anim) if anim else None
    q, tm = vlakken(g, a, t, verborgen)
    tex = Image.open(os.path.join(assets, *textuur.split("/"))).convert("RGBA")
    im = teken(q, tm, tex, maat * groot, yaw, pitch, kader=kader)
    return verklein(im, maat, groot) if groot > 1 else im
