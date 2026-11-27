"""Builds the zone-7 map "Vadswatt" (Het Vadswattse Land) as 64x320x64 structure tiles (CONTRACT §10, like zones 1-6).

Called from tools/vadsrijk/maak_kaart.py (``--zone 7``; ``alle`` = everything) in a SEPARATE process (the kit in zone7/kit shares
module names with the other zones' kits). Standalone from the project root:
    python tools/vadsrijk/zone7/maak7.py [--alleen "tx,tz;..."] [--geen-snap] [--alleen-plekken]
Writes src/main/resources/data/guhs/structure/vadsrijk/tegels/t_<tx>_<tz>.nbt for tx 55..69, tz -32..-19 (world tiles),
Z7WereldPlekken.java + POI_Z7.md (poi7), tools/vadsrijk/_cache/plekken_z7.json + kaart_z7.png + z7/wereld.npz, and refreshes
MineScapeStory/guhs_vw_tools/ZONE7_PLEKKEN.md with the real spots.

The silent city ("in stilte": grey, dark windows, no glow): GUHS_Z7_STIL=1 builds the same map with vpalet.STIL and writes the
tiles to tools/vadsrijk/_cache/z7_stil/tegels instead (not shipped; for a later per-district swap).

How: ONE local window (plan7.VENSTER, ~1 GB peak) in local coordinates (Centrale = 0, 0); every world tile is a plain slice of
it at (tx*64 - DX, tz*64 - DZ).
"""
import argparse
import os
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
sys.path.insert(1, os.path.join(HIER, "kit"))
sys.path.append(os.path.join(HIER, "..", "wereld"))
sys.path.append(os.path.join(HIER, "..", "audit"))
sys.path.append(os.path.join(HIER, ".."))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
CACHE = os.path.join(HIER, "..", "_cache")
STIL = os.environ.get("GUHS_Z7_STIL") == "1"
UIT = (os.path.join(CACHE, "z7_stil", "tegels") if STIL else
       os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels"))

import plan7 as PL  # noqa: E402

T, HOOG = PL.T, PL.HOOG


def log(*a):
    print(time.strftime("%H:%M:%S"), "z7", *a, flush=True)


def bouw_wereld():
    import hoogkit  # noqa: F401  (asset jars + the repo's own blocks)
    import schemerkit as SK
    import vibekit
    import bouw7
    import fundering7
    SK.Wereld.wguh = lambda self, *a, **k: None          # (render figures: the townsfolk come with the story slice)
    SK.Wereld.label = lambda self, *a, **k: None
    vibekit.Scene.guh = lambda self, *a, **k: None
    t0 = time.time()
    W = SK.Wereld(*PL.VENSTER, 1.0)
    log(f"venster {W.v.shape} ({W.v.nbytes / 1e6:.0f} MB)")
    bouw7.bouw(W, log=lambda *a: log(*a))
    W.deeltjes = []
    fundering7.bouw(W, W.terrein, log=lambda *a: log(*a))
    log(f"wereld klaar ({time.time() - t0:.0f} s), palet {len(W.pal)}")
    return W


class Omzet:
    """Kit palette -> global tile palette (26.1 names) + the opaque lookup for hollowing."""

    def __init__(self, W):
        import blokken as B
        import vibekit as V
        self.B = B
        self.pal = B.Palet()
        r, bk = V.res()
        lut = np.zeros(len(W.pal), np.uint16)
        for i, s in enumerate(W.pal):
            naam = s.split("[")[0]
            if naam in ("minecraft:air", "minecraft:cave_air"):
                continue
            lut[i] = self.pal.id(s)
        self.lut = lut
        n = len(self.pal.lijst)
        op = np.zeros(n + 4096, bool)
        for i in range(2, n):
            s = self.pal.lijst[i]
            naam = s.split("[")[0]
            if naam.endswith(("_leaves", "barrier")) or "glass" in naam or "glas" in naam or "water" in naam:
                continue
            try:
                op[i] = bool(bk.bake(s).full_opaque)
            except Exception:
                op[i] = False
        self.op = op

    def id(self, s):
        return self.pal.id(s)


def tegel(W, O, tx, tz):
    vol = np.zeros((T, HOOG, T), np.uint16)
    x1, y1, z1 = (int(v) for v in W.b[:3])
    X, Y, Z = W.v.shape
    lx0, lz0 = tx * T - PL.DX - x1, tz * T - PL.DZ - z1
    if lx0 < 0 or lz0 < 0 or lx0 + T > X or lz0 + T > Z:
        return vol
    sub = W.v[lx0:lx0 + T, :, lz0:lz0 + T]
    vol[:, y1:y1 + Y, :] = O.lut[sub]
    return vol


def hol(vol, op):
    occ = op[vol]
    inn = occ.copy()
    inn[0, :, :] = inn[-1, :, :] = False
    inn[:, 0, :] = inn[:, -1, :] = False
    inn[:, :, 0] = inn[:, :, -1] = False
    inn[1:-1, 1:-1, 1:-1] &= occ[:-2, 1:-1, 1:-1] & occ[2:, 1:-1, 1:-1] & occ[1:-1, :-2, 1:-1] & \
        occ[1:-1, 2:, 1:-1] & occ[1:-1, 1:-1, :-2] & occ[1:-1, 1:-1, 2:]
    vol = vol.copy()
    vol[inn] = 0
    return vol


def schrijf(O, vol, pad):
    import nbtsnel
    xs, ys, zs = np.nonzero(vol)
    ids = vol[xs, ys, zs]
    gebruikt, inv = np.unique(ids, return_inverse=True)
    palette = [O.B.splits(O.pal.lijst[i]) for i in gebruikt]
    return nbtsnel.schrijf(pad, (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32),
                           inv.astype(np.int32), None)


def maak(alleen=None, snap=True, tegels_schrijven=True):
    import poi7
    t0 = time.time()
    os.makedirs(CACHE, exist_ok=True)
    os.makedirs(UIT, exist_ok=True)
    W = bouw_wereld()
    # (no W.fix_connections(): it walks every voxel in Python; tools/vadsrijk/verbind.py connects the written tiles)
    O = Omzet(W)
    onb = O.B.controleer(O.pal)
    if onb:
        log("ONBEKENDE BLOKKEN:", onb)
    tegels = [(tx, tz) for tx in range(PL.TX0, PL.TX1 + 1) for tz in range(PL.TZ0, PL.TZ1 + 1)]
    if alleen:
        tegels = [tuple(int(v) for v in s.split(",")) for s in alleen.split(";")]
    NX, NZ = (PL.TX1 - PL.TX0 + 1) * T, (PL.TZ1 - PL.TZ0 + 1) * T
    hgt = np.full((NX, NZ), -1, np.int16)
    nm = np.full((NX, NZ), 0, np.uint16)
    totaal, grootte = 0, 0
    import indeling
    for (tx, tz) in (tegels if tegels_schrijven else []):
        if indeling.van_andere_zone(tx, tz, "z7"):
            log(f"tegel {tx},{tz} hoort bij een andere zone: overgeslagen")
            continue
        vol = tegel(W, O, tx, tz)
        pad = os.path.join(UIT, f"t_{tx}_{tz}.nbt")
        if not vol.any():
            continue
        heeft = vol > 0
        hy = np.where(heeft.any(1), HOOG - 1 - np.argmax(heeft[:, ::-1, :], axis=1), -1)
        hid = np.take_along_axis(vol, np.clip(hy, 0, HOOG - 1)[:, None, :], axis=1)[:, 0, :]
        i0, j0 = (tx - PL.TX0) * T, (tz - PL.TZ0) * T
        if 0 <= i0 < NX and 0 <= j0 < NZ:
            hgt[i0:i0 + T, j0:j0 + T] = hy
            nm[i0:i0 + T, j0:j0 + T] = hid
        vol = hol(vol, O.op)
        nb = schrijf(O, vol, pad)
        totaal += nb
        grootte += os.path.getsize(pad)
    log(f"{len(tegels)} tegels, {totaal} blokken, {grootte / 1e6:.1f} MB ({time.time() - t0:.0f} s)")
    if not alleen and tegels_schrijven:
        kaartbeeld(hgt, nm, O)
    if not STIL:
        bewaar(W)
        alle = poi7.verzamel(W, snap_=snap)
        poi7.schrijf(alle, W)
        log(f"klaar: {len(alle)} plekken ({time.time() - t0:.0f} s)")
    return W


def bewaar(W):
    """The local world for the checkers: _cache/z7/wereld.npz (voxels + palette + window) + terrein.npz."""
    d = os.path.join(CACHE, "z7")
    os.makedirs(d, exist_ok=True)
    np.savez_compressed(os.path.join(d, "wereld.npz"), v=W.v, pal=np.array(W.pal), b=np.array(W.b, float))
    if getattr(W, "terrein", None) is not None:
        np.savez_compressed(os.path.join(d, "terrein.npz"), T=W.terrein, b=np.array(W.b, float))


def kaartbeeld(hgt, nm, O):
    from PIL import Image
    import kaartbeeld as KB
    namen = [O.pal.lijst[i].split("[")[0] if i else "minecraft:air" for i in range(len(O.pal.lijst))]
    kl = np.array([KB.kleur_van(n) if i else (40, 60, 110) for i, n in enumerate(namen)], np.float32)
    beeld = kl[nm]
    h = hgt.astype(np.float32)
    gx, gz = np.gradient(h)
    licht = np.clip(1 + (gx * 0.5 - gz * 0.7) * 0.1, 0.6, 1.35)
    licht[hgt < 0] = 1
    out = np.clip(beeld * licht[..., None], 0, 255).astype(np.uint8).transpose(1, 0, 2)
    Image.fromarray(out).save(os.path.join(CACHE, "kaart_z7.png" if not STIL else "kaart_z7_stil.png"))


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--alleen", default=None)
    ap.add_argument("--geen-snap", action="store_true")
    ap.add_argument("--alleen-plekken", action="store_true", help="only the POIs (no tiles)")
    ap.add_argument("--werkers", type=int, default=1)
    a = ap.parse_args()
    maak(a.alleen, not a.geen_snap, not a.alleen_plekken)
