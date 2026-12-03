"""Zone 11: the Keizerzone's forbidden outline (VastelandVorm.KX/KZ) from the new land: zone-11 ground (not the mountain), without
De Uitmond + Kaarsvet's cellar, the square outside De Grenspoort and zone10_flank_oost (they stay free: zone 10 / the smuggling route).

python tools/vadsrijk/zone11/keizergrens.py [--schrijf]   (prints the polygon and how well it covers the mask; --schrijf replaces ONLY
the two arrays KX / KZ in indeling/VastelandVorm.java: a targeted hand edit, java_vl.py is never run)"""
import os
import re
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
sys.path.insert(0, os.path.join(VR, "zone10"))
import plan10 as PL  # noqa: E402

VRIJ = [(5728, -2668, 34), (5752, -2706, 26), (5736, -2649, 28),     # De Uitmond (design spot + the real mouth), Kaarsvet's cellar
        (5653, -2926, 78),                        # the square outside De Grenspoort (r 70 + margin)
        (5715, -2960, 112)]                       # zone10_flank_oost (r 105 + margin)
JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "indeling", "VastelandVorm.java")
S = 4                                             # work on a 4-block grid


def masker():
    p = PL.laad()
    m = (p["zone"] & ~p["berg"])
    X, Z = PL.raster()
    for (x, z, r) in VRIJ:
        m &= np.hypot(X - x, Z - z) > r
    return m[::S, ::S]


def veelhoek(m):
    from skimage import measure
    c = measure.find_contours(np.pad(m.astype(float), 1), .5)
    c = max(c, key=len)
    c = measure.approximate_polygon(c, tolerance=1.2)
    xs = (c[:, 0] - 1) * S + PL.X0 + S / 2
    zs = (c[:, 1] - 1) * S + PL.Z0 + S / 2
    return np.round(xs).astype(int)[:-1], np.round(zs).astype(int)[:-1]


def binnen(xs, zs, X, Z):
    from matplotlib.path import Path
    P = Path(np.stack([xs, zs], 1))
    return P.contains_points(np.stack([X.ravel(), Z.ravel()], 1)).reshape(X.shape)


def main():
    m = masker()
    xs, zs = veelhoek(m)
    X, Z = PL.raster()
    Xs, Zs = X[::S, ::S], Z[::S, ::S]
    b = binnen(xs, zs, Xs, Zs)
    iou = (b & m).sum() / max(1, (b | m).sum())
    print(f"keizergrens: {len(xs)} points, IoU with the mask {iou:.3f}, polygon x {xs.min()}..{xs.max()}, z {zs.min()}..{zs.max()}")
    for (x, z, r) in VRIJ:
        print(f"  free {x},{z}: {'FORBIDDEN (fault)' if binnen(xs, zs, np.array([[x]]), np.array([[z]]))[0, 0] else 'free'}")
    for (x, z, naam) in ((6250, -3150, "old Keizer centre"), (6380, -3640, "De Lege Schaal"), (6000, -3000, "land I")):
        print(f"  {naam}: {'forbidden' if binnen(xs, zs, np.array([[x]]), np.array([[z]]))[0, 0] else 'FREE (fault)'}")
    if "--schrijf" in sys.argv:
        s = open(JAVA, encoding="utf-8").read()
        kx = "    private static final int[] KX = {" + ", ".join(str(v) for v in xs) + "};"
        kz = "    private static final int[] KZ = {" + ", ".join(str(v) for v in zs) + "};"
        s2, n1 = re.subn(r"    private static final int\[\] KX = \{[^}]*\};", kx, s)
        s2, n2 = re.subn(r"    private static final int\[\] KZ = \{[^}]*\};", kz, s2)
        assert n1 == 1 and n2 == 1
        s2 = s2.replace("    // ------------------------------------------------------------------------------------------------ the Keizerzone\n",
                        "    // ------------------------------------------------------------------------------------------------ the Keizerzone\n"
                        "    // z10-land: KX/KZ = the new Keizerrijk ground (tools/vadsrijk/zone11/keizergrens.py; hand edit, java_vl.py not run): De Uitmond,\n"
                        "    // Kaarsvet's cellar, the square outside De Grenspoort and zone10_flank_oost stay free.\n", 1) \
            if "z10-land: KX/KZ" not in s2 else s2
        open(JAVA, "w", encoding="utf-8", newline="").write(s2)
        print("keizergrens: VastelandVorm KX/KZ written")


if __name__ == "__main__":
    main()
