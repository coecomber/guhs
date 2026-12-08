"""Zone 11 land1: the checks of ring I on the WRITTEN tiles.

python tools/vadsrijk/zone11/land1_check.py [--geen-bereik] [--geen-diff]

1. diff: every tile that differs from the land's base (land1_kit.BASIS) is compared column by column: a changed column must be ring I
   (plan11 ring 1) or wall 1 within 40 of De Ringvingerpoort (land1's part of the wall);
2. bereik (bereik11's graph: stand spots, steps of at most half a block, head room, no swimming): every anchor of PL/land1.json is reached
   from De Uitmond's bank without a jump (nearest stand spot within 6, cellar ladders excluded: the hatch on top is the anchor);
3. licht: block light >= 7 on the stand spots of the village floors (the invisible light grid; daylight not counted).
Writes guhs_vw_tools/z11land1/check.txt.
"""
import json
import math
import os
import subprocess
import sys
import tempfile
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
for p in (HIER, os.path.join(VR, "zone10"), os.path.join(VR, "audit")):
    sys.path.insert(0, p)
import tegellezer as TL  # noqa: E402
import plan11 as PL  # noqa: E402
import land1_kit as K  # noqa: E402

REL = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
UIT = os.path.join(ROOT, "..", "guhs_vw_tools", "z11land1", "check.txt")


def dicht(data_of_pad, pal):
    if isinstance(data_of_pad, bytes):
        f = tempfile.NamedTemporaryFile(suffix=".nbt", delete=False)
        f.write(data_of_pad)
        f.close()
        try:
            palette, (xs, ys, zs, st) = TL.lees(f.name)
        finally:
            os.remove(f.name)
    else:
        palette, (xs, ys, zs, st) = TL.lees(data_of_pad)
    ids = np.array([pal.setdefault(s, len(pal)) for s in palette], np.int32)
    v = np.zeros((64, 320, 64), np.int32)
    ok = (ys >= 0) & (ys < 320)
    v[xs[ok], ys[ok], zs[ok]] = ids[st[ok]]
    return v


def diff(regels):
    r = subprocess.run(["git", "diff", "--name-only", K.BASIS, "--", REL], cwd=ROOT, capture_output=True, text=True)
    namen = [n for n in r.stdout.split() if n.endswith(".nbt")]
    P = PL.laad()
    x0, z0 = int(P["x0"]), int(P["z0"])
    import json as _j
    land = _j.load(open(os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "land.json"), encoding="utf-8"))
    gx, gy, gz = land["plekken"]["zone11_poort1"]
    fout, kol = [], 0
    for n in namen:
        tx, tz = (int(q) for q in os.path.basename(n)[2:-4].split("_"))
        pal = {}
        oud = subprocess.run(["git", "show", f"{K.BASIS}:{n}"], cwd=ROOT, capture_output=True).stdout
        a = dicht(oud, pal) if oud else np.zeros((64, 320, 64), np.int32)
        b = dicht(os.path.join(ROOT, n), pal)
        ch = (a != b).any(axis=1)
        xs, zs = np.nonzero(ch)
        kol += len(xs)
        wx, wz = xs + tx * 64, zs + tz * 64
        ring = P["ring"][wx - x0, wz - z0]
        mine = P["mine"][wx - x0, wz - z0]
        poort = np.hypot(wx + .5 - gx, wz + .5 - gz) <= 41
        slecht = ~((ring == 1) & mine) & ~poort
        if slecht.any():
            fout.append(f"t_{tx}_{tz}: {int(slecht.sum())} columns outside ring I, e.g. {list(zip(wx[slecht][:3].tolist(), wz[slecht][:3].tolist()))}"
                        f" ring {sorted(set(ring[slecht].tolist()))}")
    regels.append(f"1. diff vs {K.BASIS}: {len(namen)} tiles, {kol} changed columns, {len(fout)} tiles with columns outside ring I")
    regels += ["   " + f for f in fout]
    return len(fout)


def bereik(regels):
    import bereik11 as BR
    t0 = time.time()
    N = BR.knopen()
    lab = BR.componenten(N)
    d = json.load(open(os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "land1.json"), encoding="utf-8"))
    land = json.load(open(os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "land.json"), encoding="utf-8"))
    i0, _ = BR.dichtst(N, tuple(land["plekken"]["zone11_uitmond"]))
    ref = lab[i0]
    mis = []
    alle = dict(d["plekken"])
    alle.update({k: v[:3] for k, v in d["land1"].get("kelderplekken", {}).items()})
    for k, p in sorted(alle.items()):
        p = tuple(p)
        if k.startswith(("zone11_zuchtje_", "zone11_liedje_")):
            p = (p[0], p[1] - (1 if "zuchtje" in k else 2), p[2])      # floating things: clicked from the ground under them
        if k == "zone11_kelder_tafel":
            p = (p[0], p[1] - 1, p[2])
        i, dd = BR.dichtst(N, p)
        if not (lab[i] == ref and dd <= 6):
            mis.append(f"   NOT REACHED {k:34s} {p} -> spot ({N[0][i]},{N[1][i] + 1},{N[2][i]}) off {dd}")
    regels.append(f"2. bereik from De Uitmond: {len(alle) - len(mis)}/{len(alle)} land1 anchors + cellar spots without a jump ({time.time() - t0:.0f} s)")
    regels += mis
    return len(mis)


def licht(regels):
    """block light from the light blocks / campfires over the village floors (window per village, 15-step flood)."""
    import land1 as M
    tekort = 0
    for did in ("zuchtdorp", "grauwbroek", "stilleveen", "mageroord", "holle_hoeve", "kruimelkuil"):
        e = M.perceel("zone11_" + did)
        cx, cz, y, R = e["cx"], e["cz"], e["y"], e["straal"]
        W = K.Venster_huidig(cx - R - 16, cz - R - 16, cx + R + 16, cz + R + 16) if hasattr(K, "Venster_huidig") else None
        if W is None:
            W = laad_huidig(cx - R - 16, cz - R - 16, cx + R + 16, cz + R + 16)
        bron = np.zeros(len(W.pal), np.int8)
        door = np.zeros(len(W.pal), bool)
        lut = K.opaak_lut(W)
        for i, s in enumerate(W.pal):
            if s.startswith("minecraft:light["):
                bron[i] = int(s.split("level=")[1].split(",")[0].rstrip("]"))
            elif "campfire" in s and "lit=true" in s:
                bron[i] = 15
            door[i] = not lut[i]
        j0, j1 = y - 8 - W.o[1], y + 12 - W.o[1]
        v = W.v[:, j0:j1, :]
        L = bron[v].astype(np.int8)
        dr = door[v]
        for _ in range(15):
            m = L.copy()
            m[1:] = np.maximum(m[1:], L[:-1] - 1)
            m[:-1] = np.maximum(m[:-1], L[1:] - 1)
            m[:, 1:] = np.maximum(m[:, 1:], L[:, :-1] - 1)
            m[:, :-1] = np.maximum(m[:, :-1], L[:, 1:] - 1)
            m[:, :, 1:] = np.maximum(m[:, :, 1:], L[:, :, :-1] - 1)
            m[:, :, :-1] = np.maximum(m[:, :, :-1], L[:, :, 1:] - 1)
            L = np.where(dr | (bron[v] > 0), np.maximum(L, m), L)
        X, Z = np.meshgrid(np.arange(W.s[0]) + W.o[0], np.arange(W.s[2]) + W.o[2], indexing="ij")
        vloer = np.hypot(X + .5 - cx, Z + .5 - cz) <= R
        k = y - W.o[1] - j0
        staan = vloer & dr[:, k, :] & dr[:, k + 1, :] & ~dr[:, k - 1, :]
        lv = L[:, k, :][staan]
        laag = int((lv < 7).sum())
        tekort += laag
        regels.append(f"3. licht {did}: {int(staan.sum())} stand cells on the floor, {100.0 * (lv >= 7).mean():.1f} % >= 7, {laag} darker")
    return tekort


def laad_huidig(x1, z1, x2, z2):
    import adapter as A
    T = 64
    tx0, tx1, tz0, tz1 = x1 // T, x2 // T, z1 // T, z2 // T
    W = A.Venster(tx0 * T, tz0 * T, (tx1 + 1) * T, (tz1 + 1) * T, K.Y0, K.Y1)
    for tx in range(tx0, tx1 + 1):
        for tz in range(tz0, tz1 + 1):
            p = os.path.join(K.TEGELS, f"t_{tx}_{tz}.nbt")
            if not os.path.exists(p):
                continue
            pal, (xs, ys, zs, st) = TL.lees(p)
            ids = np.array([W.id(s) for s in pal], np.uint16)
            ok = (ys >= K.Y0) & (ys < K.Y1)
            W.v[xs[ok] + tx * T - W.o[0], ys[ok] - K.Y0, zs[ok] + tz * T - W.o[2]] = ids[st[ok]]
    return W


def main():
    regels = []
    fouten = 0
    if "--geen-diff" not in sys.argv:
        fouten += diff(regels)
    if "--geen-licht" not in sys.argv:
        licht(regels)
    if "--geen-bereik" not in sys.argv:
        fouten += bereik(regels)
    tekst = "\n".join(regels)
    print(tekst)
    with open(UIT, "w", encoding="utf-8") as f:
        f.write(tekst + "\n")
    sys.exit(1 if fouten else 0)


if __name__ == "__main__":
    main()
