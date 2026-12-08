"""Zone 11 land: proof that only zone-11 columns changed. Compares every tile that differs from the base commit (3886d0b47 = zone 10
finished) column by column: a changed column must be `mine` (plan11), a sea column where a wall runs into the water, or a column of De Grenspoort's door slab (grenspoort11.py).

python tools/vadsrijk/zone11/diff11.py [--basis 3886d0b47]   (exit code 1 on a violation)
"""
import argparse
import os
import subprocess
import sys
import tempfile

import numpy as np
from scipy.ndimage import distance_transform_edt as edt

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "zone10"))
sys.path.insert(0, os.path.join(VR, "audit"))
import tegellezer as TL  # noqa: E402
import plan10 as PL10  # noqa: E402
import plan11 as PL  # noqa: E402

REL = "src/main/resources/data/guhs/structure/vadsrijk/tegels"


def dicht(pad, pal):
    palette, (xs, ys, zs, st) = TL.lees(pad)
    ids = np.array([pal.setdefault(s, len(pal)) for s in palette], np.int32)
    v = np.zeros((64, 320, 64), np.int32)
    ok = (xs >= 0) & (xs < 64) & (ys >= 0) & (ys < 320) & (zs >= 0) & (zs < 64)
    v[xs[ok], ys[ok], zs[ok]] = ids[st[ok]]
    return v


def herstel(nm, basis_pad, kolommen):
    """rewrite tile nm with the given columns (64 x 64 mask) taken from the base tile (block entities of both kept)."""
    sys.path.insert(0, os.path.join(VR, "wereld"))
    import verbind as VB
    TA = VB._Tegels(os.path.dirname(basis_pad))
    TB = VB._Tegels(os.path.dirname(os.path.join(ROOT, nm)))
    t = tuple(int(v) for v in os.path.basename(nm)[2:-4].split("_"))
    os.replace(basis_pad, TA.pad(t))
    va, vb = TA.dicht(t), TB.dicht(t)
    lut = np.array([TB.id(s) for s in TA.pal], np.uint16)
    m = np.broadcast_to(kolommen[:, None, :], vb.shape)
    vb[m] = lut[va][m]
    extra = {k: r for k, r in TB.nbt(t).items() if not kolommen[k[0], k[2]] and vb[k]}
    extra.update({k: r for k, r in TA.nbt(t).items() if kolommen[k[0], k[2]] and vb[k]})
    TB.schrijf(t, vb, extra=extra or None)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--basis", default="3886d0b47")
    ap.add_argument("--herstel", action="store_true", help="put every column that is not zone 11's back as the base commit has it")
    a = ap.parse_args()
    p = PL.laad()
    mine = p["mine"]
    zee = PL10.laad()["zee"]
    toegestaan = mine | (zee & (edt(~mine) <= 24))
    X0, Z0 = int(p["x0"]), int(p["z0"])
    import grenspoort11 as GP          # the contract asked for the great doors' slab of De Grenspoort (zone 10) to be air
    for (x, z) in GP.kolommen():
        toegestaan[x - X0, z - Z0] = True
    namen = subprocess.run(["git", "diff", "--name-only", a.basis, "--", REL], cwd=ROOT, capture_output=True, text=True).stdout.split()
    namen += subprocess.run(["git", "ls-files", "--others", "--exclude-standard", "--", REL], cwd=ROOT, capture_output=True, text=True).stdout.split()
    pal = {"minecraft:air": 0}
    tmp = tempfile.mkdtemp()
    fout, n_tegels, n_kol = 0, 0, 0
    buiten = []
    for nm in sorted(set(namen)):
        b = os.path.basename(nm)
        if not b.startswith("t_"):
            continue
        tx, tz = (int(v) for v in b[2:-4].split("_"))
        p0 = os.path.join(tmp, "a.nbt")
        data = subprocess.run(["git", "show", f"{a.basis}:{nm}"], cwd=ROOT, capture_output=True).stdout
        if data:
            open(p0, "wb").write(data)
            va = dicht(p0, pal)
        else:
            va = np.zeros((64, 320, 64), np.int32)
        vb = dicht(os.path.join(ROOT, nm), pal) if os.path.exists(os.path.join(ROOT, nm)) else np.zeros_like(va)
        d = (va != vb).any(1)
        if not d.any():
            continue
        n_tegels += 1
        n_kol += int(d.sum())
        i0, j0 = tx * 64 - X0, tz * 64 - Z0
        if i0 < 0 or j0 < 0 or i0 + 64 > mine.shape[0] or j0 + 64 > mine.shape[1]:
            buiten.append((tx, tz, int(d.sum())))
            fout += int(d.sum())
            continue
        slecht = d & ~toegestaan[i0:i0 + 64, j0:j0 + 64]
        if slecht.any():
            xs, zs = np.nonzero(slecht)
            print(f"  t_{tx}_{tz}: {int(slecht.sum())} columns changed that are not zone 11's, e.g. ({xs[0] + tx * 64}, {zs[0] + tz * 64})"
                  + (" -> put back" if a.herstel else ""))
            if a.herstel and data:
                herstel(nm, p0, slecht)
            else:
                fout += int(slecht.sum())
    print(f"diff11: {n_tegels} tiles changed, {n_kol} columns; not zone 11's: {fout}" + (f"; tiles outside the window {buiten}" if buiten else ""))
    sys.exit(1 if fout else 0)


if __name__ == "__main__":
    main()
