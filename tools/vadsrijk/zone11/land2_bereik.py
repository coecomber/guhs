"""Zone 11 land II (slice land2): every anchor of plekken/land2.json reached on foot WITHOUT JUMPING (half steps) from De Uitmond's
bank, on the written tiles (bereik11's stand spots and edges; the gates are open air in the tiles).

python tools/vadsrijk/zone11/land2_bereik.py      (exit 1 if an anchor is missed)
"""
import json
import os
import sys
import time

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import bereik11 as B  # noqa: E402

SPRONG_OK = ()          # anchors that are not stand spots (none)


def main():
    t0 = time.time()
    N = B.knopen()
    lab = B.componenten(N)
    D = B.doelen()
    i0, _ = B.dichtst(N, D["zone11_uitmond"])
    ref = lab[i0]
    eigen = json.load(open(os.path.join(B.PLD, "zone11", "plekken", "land2.json"), encoding="utf-8"))["plekken"]
    mis = []
    for k, p in sorted(eigen.items()):
        i, d = B.dichtst(N, p)
        ok = lab[i] == ref and d <= 3
        if not ok:
            mis.append(k)
            print(f"  NIET BEREIKT {k:32s} {p} -> plek ({N[0][i]},{N[1][i] + 1},{N[2][i]}) afstand {d}, component {'ja' if lab[i] == ref else 'nee'}")
    print(f"land2_bereik: {len(eigen) - len(mis)}/{len(eigen)} ankers zonder sprong bereikt ({time.time() - t0:.0f} s)")
    sys.exit(1 if mis else 0)


if __name__ == "__main__":
    main()
