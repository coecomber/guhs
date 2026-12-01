"""Zone 8: can a player walk everywhere? Running only (steps of half a block, there and back), from the Saffraanweg's entry.
python loopcheck8.py [--tegels] [--jump]
  1. every spot of ankers8 / Z8WereldPlekken that is a stand spot: reached running / only jumping / not at all;
  2. every road cell of plan8: walked as ONE network (no full block step on a route);
  3. places you can fall into and not leave (TRAP) inside the box.
"""
import json
import os
import re
import sys

import numpy as np
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import breadth_first_order

HIER = os.path.dirname(os.path.abspath(__file__))
for _p in (os.path.join(HIER, "kit"), HIER):
    sys.path.insert(0, _p)
import keuring as KE  # noqa: E402
import poi8  # noqa: E402

START = [(4546, 71, -636), (4955, 80, -830), (5575, 70, -829)]
Y1, Y2 = 46, 206


class Win:
    pass


def venster(tegels):
    W = Win()
    if tegels:
        import tegelwereld as TW
        K = TW.Tegels(poi8.TEGELS, 4544, -832, 5824, 128, Y1, Y2)
        W.v, W.pal, W.o, W.s = K.v, K.pal, K.o, K.s
    else:
        d = np.load(os.path.join(HIER, "..", "_cache", "z8_wereld.npz"))
        o = [int(q) for q in d["o"]]
        W.v = d["v"][:, Y1 - o[1]:Y2 - o[1], :].copy()
        W.pal, W.o = [str(q) for q in d["pal"]], (o[0], Y1, o[2])
        W.s = W.v.shape
    return W


def main():
    W = venster("--tegels" in sys.argv)
    L = KE.Lopen(W)
    L.P = None
    N = len(L.n)
    s0 = [L.node(p, 2) for p in START]
    print("start", s0, [int(L.lab[n]) for n in s0])
    comp = {int(L.lab[n]) for n in s0 if n >= 0}
    hoofd = np.isin(L.lab, list(comp))
    Gj = coo_matrix((np.ones(len(L.a) + len(L.ja), np.int8), (np.r_[L.a, L.ja], np.r_[L.b, L.jb])), shape=(N, N)).tocsr()
    spr = np.zeros(N, bool)
    for n in s0:
        if n >= 0:
            spr[breadth_first_order(Gj, n, return_predecessors=False)] = True
    terug = np.zeros(N, bool)
    Gt = Gj.T.tocsr()
    terug[breadth_first_order(Gt, s0[0], return_predecessors=False)] = True
    print("staplekken %d, rennend %d, springend %d, in de val (heen wel, terug niet) %d" % (N, hoofd.sum(), spr.sum(), (spr & ~terug).sum()))
    alle = {m[0]: (tuple(int(v) for v in m[1:]), "") for m in re.findall(r'entry\("(\w+)", new BlockPos\((-?\d+), (-?\d+), (-?\d+)', open(poi8.JAVA, encoding="utf-8").read())}
    vp = os.path.join(os.path.dirname(os.path.dirname(poi8.JAVA)), "verhaal", "Z8VerhaalPlekken.java")
    for m in re.findall(r'entry\("((?:npc|poi|vondst|knuffel|schat|brief):[\w:]+)", new BlockPos\((-?\d+), (-?\d+), (-?\d+)', open(vp, encoding="utf-8").read()):
        q = tuple(int(v) for v in m[1:])
        if q[0] >= 4544 and "z8_dichtregels" not in m[0]:
            alle[m[0]] = (q, "")
    mis = []
    for k, (p, w) in sorted(alle.items()):
        if k.startswith(poi8.GEEN_SNAP) or k.startswith("z8_nl_"):
            continue
        n = L.node(p, 0)
        if n < 0:
            mis.append(("geen plek", k, p))
        elif not hoofd[n]:
            mis.append(("springen" if spr[n] else "ONBEREIKBAAR", k, p))
    for m in sorted(mis):
        print("  ", *m)
    # roads
    import maak8
    P = maak8.plan()
    ii, kk = np.nonzero(P.wegc & (P.G.mat == 3))
    tel = dict(ok=0, spring=0, weg=0)
    erg = []
    for i, k in zip(ii, kk):
        n = L.node((i + 4544, int(P.top[i, k]), k - 832), 0)
        if n < 0:
            tel["weg"] += 1
        elif hoofd[n]:
            tel["ok"] += 1
        else:
            tel["spring"] += 1
            erg.append((int(i) + 4544, int(P.top[i, k]), int(k) - 832))
    print("wegcellen", tel)
    for n_, (p, ph, br) in P.wegen.items():
        slecht = []
        for j, (x, z) in enumerate(p):
            y = int(np.floor(round(ph[j] * 2) / 2))
            n = L.node((int(np.floor(x)), y, int(np.floor(z))), 1)
            if n < 0 or not hoofd[n]:
                slecht.append((int(x), y, int(z)))
        if slecht:
            print("  weg %s: %d van %d punten niet rennend: %s" % (n_, len(slecht), len(p), slecht[:3] + slecht[-2:]))
    # traps
    val = spr & ~terug
    lab, tel = np.unique(L.lab[val], return_counts=True)
    for c, t in sorted(zip(lab, tel), key=lambda q: -q[1])[:25]:
        m = val & (L.lab == c)
        print("  VAL", int(t), tuple(int(q) for q in L.n[m].min(0) + W.o), tuple(int(q) for q in L.n[m].max(0) + W.o))


if __name__ == "__main__":
    main()
