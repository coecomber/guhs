"""Zone 7 support audit (test client 1 feedback): floating lines and floating trees in the built local world
(tools/vadsrijk/_cache/z7/wereld.npz, written by maak7).

  LIJNEN: every chain / copper chain / vadstouw / vw_gloeibuis / vw_buizenpost / vw_waslijn block, grouped into connected runs
          (6-neighbourhood: face to face). A run needs a solid support (a full non-line block, 6-neighbour) at BOTH ends: runs with no support
          at all are "zwevend", runs held at only one point (and longer than 3) are "half".
  BOMEN:  every log / leaves block, grouped into connected trees (26-neighbourhood). A tree needs ground under one of its logs
          (a terrain/building block directly below a log that is not itself log/leaves): trees without it are "zwevend"; a log
          standing on another tree's leaves/log counts as "op boom".
    python tools/vadsrijk/zone7/audit_steun7.py [--lijst N]
Prints counts and the first N spots (world coordinates).
"""
import argparse
import os
import sys

import numpy as np
from scipy import ndimage

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import plan7 as PL  # noqa: E402

LIJN = ("chain", "vadstouw", "vw_gloeibuis", "vw_buizenpost", "vw_waslijn")
# the same rule as bouw7.steun_lijnen: soft = not a support (iron bars, fences, walls and the pulleys/pillars DO hold a line)
ZACHT = ("air", "water", "leaves", "short_grass", "tall_grass", "fern", "flower", "tulip", "allium", "daisy", "bluet", "poppy",
         "lantern", "lampion", "torch", "carpet", "vine", "chain", "sign", "bush", "sugar_cane", "lily", "petals", "sapling",
         "button", "cave_vines", "gloeiranken", "vadstouw", "gloeibuis", "buizenpost", "ontladingsboog", "vw_waslijn")
HOUDT = ("katrol", "postzuil", "klephuisje", "buizenverdeler")


def laad():
    d = np.load(os.path.join(HIER, "..", "_cache", "z7", "wereld.npz"))
    b = np.array(d["b"], float)
    y0, y1 = 44, 200                     # (memory: only the band where lines and trees are)
    v = d["v"][:, int(y0 - b[1]):int(y1 - b[1]), :]
    b[1] = y0
    return v, [str(s) for s in d["pal"]], b


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--lijst", type=int, default=12)
    a = ap.parse_args()
    v, pal, b = laad()
    naam = [p.split("[")[0] for p in pal]
    is_lijn = np.array([any(w in n for w in LIJN) and "katrol" not in n for n in naam])
    is_log = np.array([n.endswith(("_log", "_wood", "_stem")) and "stripped" not in n for n in naam])
    is_blad = np.array([n.endswith("_leaves") for n in naam])
    vast = np.array([not any(w in n for w in ZACHT) or n.endswith(HOUDT) for n in naam])
    vast[0] = False

    def wereld(i, y, k):
        return (int(i + b[0] + PL.DX), int(y + b[1]), int(k + b[2] + PL.DZ))

    # ---- lines
    L = is_lijn[v]
    # 6-connected: a chain only reads as one line when its blocks touch face to face (a diagonal staircase falls apart)
    lab, n = ndimage.label(L, structure=ndimage.generate_binary_structure(3, 1))
    S = vast[v] & ~L & ~is_log[v] & ~is_blad[v]
    steun = np.zeros_like(L)
    for ax in range(3):
        for s in (1, -1):
            steun |= np.roll(S, s, axis=ax)
    steun &= L
    grootte = ndimage.sum(np.ones_like(lab), lab, index=np.arange(1, n + 1))
    nsteun = ndimage.sum(steun, lab, index=np.arange(1, n + 1))
    zwevend = np.nonzero(nsteun == 0)[0] + 1
    sl0 = ndimage.find_objects(lab)
    verticaal = np.array([s_[0].stop - s_[0].start == 1 and s_[2].stop - s_[2].start == 1 for s_ in sl0])   # hanging chains
    half = np.nonzero((nsteun == 1) & (grootte > 3) & ~verticaal)[0] + 1
    print(f"LIJNEN: {int(L.sum())} blokken in {n} lijnen; zwevend {len(zwevend)} lijnen ({int(grootte[zwevend - 1].sum())} blokken), "
          f"aan een kant {len(half)} lijnen ({int(grootte[half - 1].sum())} blokken)")
    sl = ndimage.find_objects(lab)
    for idx in list(zwevend[:a.lijst]) + list(half[:a.lijst // 2]):
        s_ = sl[idx - 1]
        print("   ", "zwevend" if idx in set(zwevend) else "half   ", wereld(s_[0].start, s_[1].start, s_[2].start), int(grootte[idx - 1]),
              pal[int(v[s_][lab[s_] == idx][0])].split("[")[0])
    # ---- trees
    B = is_log[v] | is_blad[v]
    lab2, n2 = ndimage.label(B, structure=np.ones((3, 3, 3), bool))
    logs = is_log[v]
    onder = np.zeros_like(logs)
    onder[:, 1:, :] = vast[v][:, :-1, :] & ~B[:, :-1, :]
    grond = logs & onder
    ngrond = ndimage.sum(grond, lab2, index=np.arange(1, n2 + 1))
    nlog = ndimage.sum(logs, lab2, index=np.arange(1, n2 + 1))
    gr2 = ndimage.sum(np.ones_like(lab2), lab2, index=np.arange(1, n2 + 1))
    # trees: groups with logs; floating = no ground under any log; a hedge/bush without logs is fine when it touches solid
    zw = np.nonzero((nlog > 0) & (ngrond == 0))[0] + 1
    blad_alleen = np.nonzero(nlog == 0)[0] + 1
    vastb = np.zeros_like(B)
    Sv = vast[v] & ~B
    for ax in range(3):
        for s in (1, -1):
            vastb |= np.roll(Sv, s, axis=ax)
    vastb &= B
    nvast = ndimage.sum(vastb, lab2, index=np.arange(1, n2 + 1))
    zwblad = [i for i in blad_alleen if nvast[i - 1] == 0 and gr2[i - 1] > 2]
    # tree on tree: a log directly on top of another group's leaves/log
    optree = logs[:, 1:, :] & B[:, :-1, :] & (lab2[:, 1:, :] != lab2[:, :-1, :])
    print(f"BOMEN: {n2} groepen ({int(logs.sum())} stam-, {int(is_blad[v].sum())} bladblokken); zwevende bomen {len(zw)}, zwevende "
          f"bladklodders {len(zwblad)}, stammen op een andere boom {int(optree.sum())}")
    sl2 = ndimage.find_objects(lab2)
    for idx in list(zw[:a.lijst]) + zwblad[:a.lijst // 2]:
        s_ = sl2[idx - 1]
        print("   ", "boom " if idx in set(zw) else "blad ", wereld(s_[0].start, s_[1].start, s_[2].start), int(gr2[idx - 1]))
    ii, yy, kk = np.nonzero(optree)
    for j in range(min(len(ii), a.lijst // 2)):
        print("    op boom", wereld(ii[j], yy[j] + 1, kk[j]))


if __name__ == "__main__":
    main()
