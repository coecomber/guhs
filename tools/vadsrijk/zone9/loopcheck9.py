"""Zone 9: can a player walk everywhere? Running only (steps of half a block, there and back) from the ribbon.
python loopcheck9.py [--tegels]
  1. every stand spot of ankers9.json: reached running / only jumping / not at all;
  2. every column of the ribbon, the paths, the roads, the ascents, the letters and the open pages: reached running;
  3. places you can fall into and not leave (VAL)."""
import ctypes
import json
import os
import sys

import numpy as np
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import breadth_first_order

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import tegelwereld9 as TW  # noqa: E402
import plan9 as P9  # noqa: E402

KE = TW.KE
START = (5956, 65, -1400)
Y1, Y2 = 54, 176


def main():
    try:
        ctypes.windll.kernel32.SetPriorityClass(ctypes.windll.kernel32.GetCurrentProcess(), 0x4000)
    except Exception:
        pass
    W = TW.Tegels(y1=Y1, y2=Y2) if "--tegels" in sys.argv else TW.Npz(Y1, Y2)
    W.v = np.ascontiguousarray(W.v)
    L = KE.Lopen(W)
    L.P = None
    N = len(L.n)
    s0 = L.node(START, 3)
    hoofd = L.lab == L.lab[s0]
    Gj = coo_matrix((np.ones(len(L.a) + len(L.ja), np.int8), (np.r_[L.a, L.ja], np.r_[L.b, L.jb])), shape=(N, N)).tocsr()
    spr, terug = np.zeros(N, bool), np.zeros(N, bool)
    spr[breadth_first_order(Gj, s0, return_predecessors=False)] = True
    terug[breadth_first_order(Gj.T.tocsr(), s0, return_predecessors=False)] = True
    print("staplekken %d, rennend %d, springend %d, in de val (heen wel, terug niet) %d" % (N, hoofd.sum(), spr.sum(), (spr & ~terug).sum()))
    mis = {}
    alle = json.load(open(os.path.join(HIER, "ankers9.json"), encoding="utf-8"))
    for k, (p, yaw, w) in sorted(alle.items()):
        if k.startswith("anker_") or not (Y1 + 2 < p[1] < Y2 - 3):
            continue
        n = L.node(tuple(p), 0)
        if n < 0:
            n2 = L.node(tuple(p), 1)
            mis.setdefault("geen plek" + ("" if n2 < 0 else " (1 ernaast wel, %s)" % ("rennend" if hoofd[n2] else "niet")), []).append((k, p))
        elif not hoofd[n]:
            mis.setdefault("springen" if spr[n] else "ONBEREIKBAAR", []).append((k, p))
    print(len(alle), "ankers")
    for s, l in mis.items():
        print("  ", s, len(l), l)
    import maak9
    P = maak9.plan()

    def doe(naam, m):
        ii, kk = np.nonzero(m)
        tel = [0, 0, 0, 0]
        erg = []
        for i, k in zip(ii, kk):
            n = L.ids[i, int(P.top[i, k]) - Y1, k]
            if n < 0:
                tel[2] += 1
            elif hoofd[n]:
                tel[0] += 1
            else:
                tel[1 if spr[n] else 3] += 1
                erg.append((int(i) + P9.X1, int(P.top[i, k]), int(k) + P9.Z1))
        print("  %-10s rennend %d, alleen springend %d, bezet %d, onbereikbaar %d %s" % (naam, tel[0], tel[1], tel[2], tel[3], erg[:4]))
    doe("lint", np.isin(P.mat, (P9.LINTM, P9.LINTR)))
    doe("paden", P.mat == P9.PADM)
    doe("wegen", P.mat == P9.WEG)
    doe("opgangen", P.mat == P9.TAB)
    doe("letters", P.letter)
    doe("bladzijde", P.blad & np.isin(P.mat, (P9.GRAS, P9.PAPIER)) & (P.veld == 0))
    doe("kaft", P.kaft)
    doe("grond", ~P.blad & ~P.kaft & (P.rf < 40) & (P.water < 0))
    val = spr & ~terug
    lab, tel = np.unique(L.lab[val], return_counts=True)
    for c, t in sorted(zip(lab, tel), key=lambda q: -q[1])[:30]:
        m = val & (L.lab == c)
        print("  VAL", int(t), tuple(int(q) for q in L.n[m].min(0) + W.o), tuple(int(q) for q in L.n[m].max(0) + W.o))
    # dead ends that need a jump: pieces of the zone only reached jumping, biggest first
    m2 = spr & terug & ~hoofd
    lab, tel = np.unique(L.lab[m2], return_counts=True)
    for c, t in sorted(zip(lab, tel), key=lambda q: -q[1])[:25]:
        m = m2 & (L.lab == c)
        print("  alleen springend", int(t), tuple(int(q) for q in L.n[m].min(0) + W.o), tuple(int(q) for q in L.n[m].max(0) + W.o))


if __name__ == "__main__":
    main()
