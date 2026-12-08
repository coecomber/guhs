"""Zone 11 land3: checks.

python tools/vadsrijk/zone11/land3_check.py        on the WRITTEN tiles (window of ring III): every anchor of land3.json reached on foot from the
                                                   Plein van de Wachtrij WITHOUT JUMPING (bereik11's rules: steps of at most half a block,
                                                   head room, no swimming), with the gates open; light >= 7 on every street cell
                                                   (block light, flood fill); the number of decor blocks; writes _cache/land3_check.txt.
Also used in the build (reach graph over the window: anchors are snapped to reached stand cells).
"""
import json
import math
import os
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import land3_basis as LB  # noqa: E402
import bereik11 as BR  # noqa: E402

PLEKKEN = os.path.join(LB.ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "land3.json")
START = (6390, 113, -3269)
GEEN_STAND = ("zone11_loketbel", "zone11_plakemmer_1", "zone11_plakemmer_2", "zone11_plakemmer_3")   # blocks, not stand spots


def knopen(v, pal, o):
    """stand cells of a block volume v [x, y, z] (palette pal, origin o = world (x, y, z) of v[0, 0, 0])."""
    kl = np.array([BR.soort(s) for s in pal], np.uint8)
    X, Y, Z, LO, HI, KOP = [], [], [], [], [], []
    for i0 in range(0, v.shape[0], 64):
        c = kl[v[i0:i0 + 64]]
        pas = c == 0
        steun = (c == 1) | (c == 4) | (c == 5)
        n = steun[:, :-3] & pas[:, 1:-2] & pas[:, 2:-1]
        a, b, cc = np.nonzero(n)
        t = c[a, b, cc]
        X.append((a + i0 + o[0]).astype(np.int32))
        Y.append((b + o[1]).astype(np.int32))
        Z.append((cc + o[2]).astype(np.int32))
        LO.append(np.where(t == 1, b + 1.0, b + .5) + o[1])
        HI.append(np.where(t == 4, b + .5, b + 1.0) + o[1])
        KOP.append(pas[a, b + 3, cc])
    return tuple(np.concatenate(q) for q in (X, Y, Z, LO, HI, KOP))


def graaf_venster(B):
    """(nodes, labels, the label of the start) over the build window."""
    N = knopen(B.W.v, B.W.pal, B.W.o)
    lab = BR.componenten(N)
    i, _ = BR.dichtst(N, START)
    return N, lab, lab[i]


def snap(N, lab, ref, p, r=10, zelfde_y=False):
    """the reached stand cell nearest to p (x, y = feet, z) within r: -> (x, y, z) feet cell or None."""
    xs, ys, zs = N[0], N[1] + 1, N[2]
    sel = (lab == ref) & (np.abs(xs - p[0]) <= r) & (np.abs(zs - p[2]) <= r) & (np.abs(ys - p[1]) <= (1 if zelfde_y else 6))
    if not sel.any():
        return None
    j = np.nonzero(sel)[0]
    d = np.abs(xs[j] - p[0]) + np.abs(zs[j] - p[2]) + 2 * np.abs(ys[j] - p[1])
    q = j[int(np.argmin(d))]
    return int(xs[q]), int(ys[q]), int(zs[q])


def bereikt(N, lab, ref, p, tol=2):
    i, d = BR.dichtst(N, p)
    return lab[i] == ref and d <= tol


def ref_tegels(ref):
    """the window's tiles at a git ref (cached per commit hash)."""
    import subprocess
    h = subprocess.run(["git", "rev-parse", "--short", ref], cwd=LB.ROOT, capture_output=True, text=True).stdout.strip()
    map_ = os.path.join(LB.VR, "_cache", f"land3_ref_{h}")
    os.makedirs(map_, exist_ok=True)
    for t in LB.alle_tegels():
        p = LB.tegel_pad(t, map_)
        if not os.path.exists(p):
            r = subprocess.run(["git", "show", f"{h}:{LB.TEGELREL}/t_{t[0]}_{t[1]}.nbt"], cwd=LB.ROOT, capture_output=True)
            if r.returncode == 0:
                open(p, "wb").write(r.stdout)
    return map_


def main():
    t0 = time.time()
    import verbind as VB
    W = LB.A.Venster(LB.X0, LB.Z0, LB.X1, LB.Z1, LB.Y0, LB.Y1)
    TG = VB._Tegels(LB.TEGELS)
    for t in LB.alle_tegels():
        p = LB.tegel_pad(t)
        if not os.path.exists(p):
            continue
        pal, (xs, ys, zs, st) = LB.TL.lees(p)
        lut = np.array([W.id(s) for s in pal], np.uint16)
        ok = (ys >= LB.Y0) & (ys < LB.Y1)
        W.v[xs[ok] + t[0] * 64 - LB.X0, ys[ok] - LB.Y0, zs[ok] + t[1] * 64 - LB.Z0] = lut[st[ok]]
    N = knopen(W.v, W.pal, W.o)
    lab = BR.componenten(N)
    i0, _ = BR.dichtst(N, START)
    ref = lab[i0]
    d = json.load(open(PLEKKEN, encoding="utf-8"))
    regels, mis = [], []
    for k, p in sorted(d["plekken"].items()):
        if k in GEEN_STAND:
            continue
        ok = bereikt(N, lab, ref, p)
        if not ok:
            i, dd = BR.dichtst(N, p)
            mis.append(k)
            regels.append(f"  NOT REACHED {k:36s} {p} (nearest stand cell ({N[0][i]},{N[1][i] + 1},{N[2][i]}), off {dd}, other part: {lab[i] != ref})")
    regels.insert(0, f"reach (no jumping, from the Plein van de Wachtrij): {len(d['plekken']) - len(mis)}/{len(d['plekken'])} anchors")
    # light on the streets
    import land3_licht as LI
    L = LI.lichtkaart(W)
    import plan11 as PL
    p = PL.laad()
    px, pz = int(p["x0"]), int(p["z0"])
    sl = (slice(LB.X0 - px, LB.X0 - px + LB.NX), slice(LB.Z0 - pz, LB.Z0 - pz + LB.NZ))
    kl, ring, mine = p["kl"][sl], p["ring"][sl], p["mine"][sl]
    straat = mine & (ring == 3) & np.isin(kl, [LB.KL["straat"], LB.KL["plein"]])
    I, K = np.nonzero(straat)
    # the stand cell of each street column: the lowest stand node there
    xs, ys, zs = N[0] - LB.X0, N[1] + 1, N[2] - LB.Z0
    inw = (xs >= 0) & (xs < LB.NX) & (zs >= 0) & (zs < LB.NZ)
    sel = inw & (lab == ref)
    sel[sel] &= straat[xs[sel], zs[sel]]
    sel[sel] &= np.abs(ys[sel] - p["H"][sl][xs[sel], zs[sel]]) <= 4        # the street itself, not a roof or a tower over it
    yy = ys[sel]
    ok = (yy >= LI.LY0) & (yy < LI.LY1)
    lv = L[xs[sel][ok], yy[ok] - LI.LY0, zs[sel][ok]]
    donker = int((lv < 7).sum())
    dx_, dy_, dz_ = xs[sel][ok][lv < 7] + LB.X0, yy[ok][lv < 7], zs[sel][ok][lv < 7] + LB.Z0
    if len(dx_):
        import collections
        c = collections.Counter(zip((dx_ // 16 * 16).tolist(), (dz_ // 16 * 16).tolist()))
        regels.append("  dark street cells by 16 x 16 square: " + ", ".join(f"({a},{b}) {n}" for (a, b), n in c.most_common(12)))
        regels.append("  e.g. " + ", ".join(f"({a},{b},{c_})" for a, b, c_ in list(zip(dx_.tolist(), dy_.tolist(), dz_.tolist()))[:8]))
    regels.append(f"light: {len(lv) - donker}/{len(lv)} reached street stand cells have block light >= 7 ({donker} darker)")
    dec = {}
    ids = [i for i, s in enumerate(W.pal) if "vr_zone11_decor" in s]
    for i in ids:
        soort = W.pal[i].split("soort=")[1].split(",")[0].split("]")[0]
        dec[soort] = dec.get(soort, 0) + int((W.v == i).sum())
    regels.append(f"decor blocks in the window: {dec}")
    # diff against the land's tiles: every changed column must be ring III's (land3's mask)
    M = LB.eigen_masker()
    ref = os.environ.get("LAND3_REF", "126-z11")
    TG0 = VB._Tegels(ref_tegels(ref))
    vreemd, totaal = 0, 0
    for t in LB.alle_tegels():
        a, b = TG.dicht(t), TG0.dicht(t)
        if a is None or b is None:
            continue
        la = np.array(TG.pal, dtype=object)
        lb = np.array(TG0.pal, dtype=object)
        anders = (la[a] != lb[b]).any(axis=1)
        i0, k0 = t[0] * 64 - LB.X0, t[1] * 64 - LB.Z0
        vreemd += int((anders & ~M[i0:i0 + 64, k0:k0 + 64]).sum())
        totaal += int(anders.sum())
    regels.append(f"diff against {ref}: {totaal} columns changed, {vreemd} of them outside ring III's mask")
    tekst = "\n".join(regels + [f"({time.time() - t0:.0f} s)"])
    print(tekst)
    with open(os.path.join(LB.VR, "_cache", "land3_check.txt"), "w", encoding="utf-8") as f:
        f.write(tekst + "\n")
    sys.exit(1 if mis or vreemd else 0)


if __name__ == "__main__":
    main()
