"""Zone 8: can you look into a hollow? (the tiles are hollowed inside; check_vl counts by block names and calls branches and roofs ground)
Compares the full window (_cache/z8_wereld.npz of maak8 --npz) with the written tiles: a cell that the tiles left empty may only touch
blocks that close off the view. Also writes _cache/z8/wereld.npz (v, pal, b) for verhaalplek8.py --cache."""
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
for _p in (os.path.join(HIER, "kit"), HIER):
    sys.path.insert(0, _p)
import tegelwereld as TW  # noqa: E402
import poi8  # noqa: E402


def main():
    K = TW.Tegels(poi8.TEGELS, 4288, -832, 5824, 128, 0, 250)
    os.makedirs(os.path.join(HIER, "..", "_cache", "z8"), exist_ok=True)
    np.savez_compressed(os.path.join(HIER, "..", "_cache", "z8", "wereld.npz"), v=K.v[:, 4:, :], pal=np.array(K.pal), b=np.array([4288, 4, -832]))
    d = np.load(os.path.join(HIER, "..", "_cache", "z8_wereld.npz"))
    W, wp = d["v"], [str(s) for s in d["pal"]]
    v = K.v[256:]
    leeg = v == 0
    hol = leeg & (W != 0)
    print("uitgeholde cellen", int(hol.sum()))
    tel = {}
    for as_ in (0, 1, 2):
        a, b = [slice(None)] * 3, [slice(None)] * 3
        a[as_], b[as_] = slice(1, None), slice(None, -1)
        for p, q in ((tuple(a), tuple(b)), (tuple(b), tuple(a))):
            m = hol[p] & ~hol[q]
            ids, n = np.unique(v[q][m], return_counts=True)
            for i, c in zip(ids, n):
                tel[K.pal[i]] = tel.get(K.pal[i], 0) + int(c)
            m2 = m & leeg[q]
            if m2.any():
                w = np.argwhere(m2)[:5]
                print("  open naar lucht:", int(m2.sum()), [tuple(int(t) for t in (r + np.array([4544 + (as_ == 0), (as_ == 1), -832 + (as_ == 2)]))) for r in w],
                      [wp[W[q][tuple(r)]] for r in w])
    niet = {s: c for s, c in tel.items() if not TW.KE.klasse(s) == TW.KE.SOLID or any(k in s for k in ("glass", "leaves", "ice", "slab", "stairs", "farmland", "path", "mud", "soul"))}
    print("buren van holtes die niet dicht zijn:", niet)


if __name__ == "__main__":
    main()
