"""Zone 11 land II (slice land2): proof that only ring II's own columns changed against BASIS (land2_kit.BASIS), and that nothing in
our columns ticks or falls (no vanilla grass/leaves/crops/farmland left by tint11, no sand/gravel, no fire, no unwaxed copper, no
flowing water).

python tools/vadsrijk/zone11/land2_diff.py [--basis 126-z11]     (exit 1 on a violation; default: the merged base 126-z11)
"""
import os
import subprocess
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import land2_kit as K  # noqa: E402
import land2_plan as Q  # noqa: E402
import tegellezer as TL  # noqa: E402

TIKT = ("minecraft:grass_block", "minecraft:farmland", "minecraft:wheat", "minecraft:carrots", "minecraft:potatoes", "minecraft:beetroots",
        "minecraft:sand", "minecraft:gravel", "minecraft:red_sand", "minecraft:fire", "minecraft:soul_fire", "minecraft:mycelium",
        "minecraft:podzol", "minecraft:copper_block", "minecraft:exposed_copper", "minecraft:weathered_copper", "minecraft:cut_copper",
        "minecraft:exposed_cut_copper", "minecraft:weathered_cut_copper", "minecraft:sugar_cane", "minecraft:vine", "minecraft:kelp",
        "minecraft:budding_amethyst", "minecraft:dirt_path")


def main():
    import argparse
    ap = argparse.ArgumentParser()
    ap.add_argument("--basis", default="126-z11")
    basis = ap.parse_args().basis
    r = subprocess.run(["git", "diff", "--name-only", basis, "--", K.TEGEL_GIT], cwd=K.ROOT, capture_output=True, text=True)
    namen = [n for n in r.stdout.split() if n.endswith(".nbt")]
    fout, kol, tik = 0, 0, {}
    for nm in namen:
        tx, tz = (int(v) for v in os.path.basename(nm)[2:-4].split("_"))
        pal_b = {}
        g = subprocess.run(["git", "show", f"{basis}:{nm}"], cwd=K.ROOT, capture_output=True)
        a = None
        if g.returncode == 0:
            import tempfile
            f = tempfile.NamedTemporaryFile(suffix=".nbt", delete=False)
            f.write(g.stdout)
            f.close()
            pa, (xa, ya, za, sa) = TL.lees(f.name)
            ia = np.array([K.BRON.id(q) for q in pa], np.uint16)
            a = np.zeros((64, 320, 64), np.uint16)
            a[xa, ya, za] = ia[sa]
        pal, (xs, ys, zs, st) = TL.lees(os.path.join(K.ROOT, nm))
        ids = np.array([K.BRON.id(s) for s in pal], np.uint16)
        b = np.zeros((64, 320, 64), np.uint16)
        ok = (xs >= 0) & (xs < 64) & (ys >= 0) & (ys < 320) & (zs >= 0) & (zs < 64)
        b[xs[ok], ys[ok], zs[ok]] = ids[st[ok]]
        if a is None:
            a = np.zeros_like(b)
        ver = (a != b).any(axis=1)
        eigen = Q.kol_tegel(tx, tz)
        slecht = ver & ~eigen
        kol += int(ver.sum())
        if slecht.any():
            fout += int(slecht.sum())
            i, k = np.argwhere(slecht)[0]
            print(f"  t_{tx}_{tz}: {int(slecht.sum())} kolommen buiten ring II veranderd, bv. ({tx * 64 + i}, {tz * 64 + k})")
        for q, s in enumerate(pal):
            n = s.split("[")[0]
            if n in TIKT or ("_leaves" in n and "persistent=true" not in s) or (n == "minecraft:water" and "level=0" not in s):
                m = (st == q) & eigen[np.clip(xs, 0, 63), np.clip(zs, 0, 63)]
                if m.any():
                    tik[n] = tik.get(n, 0) + int(m.sum())
    print(f"land2_diff: {len(namen)} tegels, {kol} kolommen veranderd, {fout} buiten ring II; tikkend in ring II: {tik or 'niets'}")
    sys.exit(1 if fout or tik else 0)


if __name__ == "__main__":
    main()
