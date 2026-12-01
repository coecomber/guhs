"""Zone 8: the eight proofs of BOUWPLAN 4.4 on the written tiles.   python tools/vadsrijk/zone8/audit8.py [--basis 0c664acda]
  1 tile diff (by content) against the base commit: nothing outside the box + the strip; x < 4330 and z-6 tiles equal; writes the list for
    snij_ridders.py (guhs_vw_tools/tegels_ridders.txt)
  2 VastelandVorm: only VELDEN differs
  4 the three roads meet the mainland's at the same height; every edge column of the box = plan_vl's ground
  6 coast: no straight piece longer than 24 blocks
  8 pack size
(3 = part of 1; 5 and 7 = vasteland/check_vl.py, zweefcheck, funderingcheck, verbindcheck: run apart)
"""
import io
import os
import subprocess
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
for _p in (HIER, os.path.join(VR, "audit"), VR, os.path.join(VR, "vasteland")):
    sys.path.append(_p)
import tegellezer as TL  # noqa: E402

REL = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
MAP = os.path.join(ROOT, REL)
TOOLS = os.path.abspath(os.path.join(ROOT, "..", "guhs_vw_tools"))


def inhoud(pad):
    pal, (x, y, z, s) = TL.lees(pad)
    ids = {}
    v = np.zeros((64, 320, 64), np.uint16)
    lut = np.array([ids.setdefault(q, len(ids) + 1) for q in pal], np.uint16)
    v[x, y, z] = lut[s]
    return v, ids


def zelfde(a, b, x_tot=64):
    va, ia = inhoud(a)
    vb, ib = inhoud(b)
    na, nb = {v: k for k, v in ia.items()}, {v: k for k, v in ib.items()}
    alle = {}
    la = np.zeros(max(na, default=0) + 1, np.uint16)
    lb = np.zeros(max(nb, default=0) + 1, np.uint16)
    for k, n in na.items():
        la[k] = alle.setdefault(n, len(alle) + 1)
    for k, n in nb.items():
        lb[k] = alle.setdefault(n, len(alle) + 1)
    return not (la[va][:x_tot] != lb[vb][:x_tot]).any()


def main():
    basis = sys.argv[sys.argv.index("--basis") + 1] if "--basis" in sys.argv else "0c664acda"
    uit = subprocess.run(["git", "diff", "--no-renames", "--name-status", basis, "--", REL], cwd=ROOT, capture_output=True, text=True).stdout
    nieuw = subprocess.run(["git", "ls-files", "--others", "--exclude-standard", REL], cwd=ROOT, capture_output=True, text=True).stdout
    rijen = [r.split("\t") for r in uit.splitlines() if r.strip()] + [["A", r] for r in nieuw.splitlines() if r.strip()]
    echt, buiten, gelijk, west = [], [], 0, []
    tmp = os.path.join(VR, "_cache", "_audit8.nbt")
    for st, f in rijen:
        t = tuple(int(q) for q in os.path.basename(f)[2:-4].split("_"))
        if st == "M":
            open(tmp, "wb").write(subprocess.run(["git", "show", "%s:%s" % (basis, f)], cwd=ROOT, capture_output=True).stdout)
            if zelfde(tmp, os.path.join(ROOT, f)):
                gelijk += 1
                continue
            if t[0] == 67 and not zelfde(tmp, os.path.join(ROOT, f), 4330 - 4288):
                west.append(t)
        echt.append(t)
        if not ((71 <= t[0] <= 90 and -13 <= t[1] <= 1) or (67 <= t[0] <= 70 and -13 <= t[1] <= -2)):
            buiten.append((st, t))
    print("1. gewijzigde tegels: %d (nbt anders maar inhoud gelijk: %d), buiten vak + strook: %s, anders ten westen van x 4330: %s" % (len(echt), gelijk, buiten, west))
    print("3. zone-6-tegels (tx <= 66) gewijzigd: %d" % sum(t[0] <= 66 for t in echt))
    with open(os.path.join(TOOLS, "tegels_ridders.txt"), "w", newline="") as f:
        f.write(";".join("%d,%d" % t for t in sorted(echt)) + "\n")
    d = subprocess.run(["git", "diff", "-U0", basis, "--", "src/main/java/nl/juiced/guhs/feature/vadsrijk/indeling/VastelandVorm.java"], cwd=ROOT, capture_output=True, text=True).stdout
    reg = [r for r in d.splitlines() if r[:1] in "+-" and not r.startswith(("+++", "---"))]
    print("2. VastelandVorm: %d regels anders, allemaal Veld: %s" % (len(reg), all("new Veld(" in r for r in reg)))
    import plan_vl as PL
    import tegelwereld as TW
    K = TW.Tegels(MAP, 4480, -896, 5888, 128, 0, 256)
    grond = np.array([not any(q in s for q in ("air", "leaves", "bladeren", "grass[", "short_grass", "fern", "tulip", "_log", "_wood", "flower", "poppy", "dandelion", "daisy", "allium", "bluet",
                                               "orchid", "cornflower", "lily", "dead_bush", "fence", "lantern", "petals", "water", "wool", "mushroom", "bush", "sign", "slab", "stairs", "plaat"))
                      for s in K.pal])

    def top(x, z):
        c = grond[K.v[x - K.o[0], :, z - K.o[2]]]
        return int(np.nonzero(c)[0].max())
    fout = []
    for naam, rand in (("west", [(4544, z) for z in range(-832, 128)]), ("noord", [(x, -832) for x in range(4544, 5824)]), ("oost", [(5823, z) for z in range(-832, 128)])):
        xs = np.array([[q[0] + .5] for q in rand])
        zs = np.array([[q[1] + .5] for q in rand])
        c = PL.kolom(xs, zs, piep=False)
        v = np.array([top(*q) for q in rand]) - c["h"][:, 0]
        w = c["weg"][:, 0]
        print("4. rand %s: %d kolommen, hoogte anders: %d (grootste %d); op de weg: %s" % (naam, len(rand), int((v != 0).sum()), int(np.abs(v).max()), sorted(set(v[w].tolist()))))
        fout += [(q, int(a)) for q, a in zip(rand, v) if a]
    print("   ", fout[:12])
    # coast: runs of the water's edge along one axis
    wat = np.array([s.startswith("minecraft:water") for s in K.pal])
    land = wat[K.v[64:-64, 62, 64:]]
    lang = []
    for as_ in (0, 1):
        a = land if as_ == 0 else land.T
        rand = a[:, 1:] != a[:, :-1]
        for k in range(rand.shape[1]):
            q = np.nonzero(np.diff(np.r_[0, rand[:, k].astype(int), 0]))[0].reshape(-1, 2)
            for s, e in q:
                x, z = (int(s) + 4544, k - 832) if as_ == 0 else (k + 4544, int(s) - 832)
                if 5480 < x < 5660 and -770 < z < -555 or 4745 < x < 4960 and -60 < z < 75:
                    continue                                              # (the castles' own walls in the water)
                if e - s > 24:
                    lang.append((int(e - s), (int(s) + 4544, k - 832) if as_ == 0 else (k + 4544, int(s) - 832)))
    print("6. rechte stukken waterkant > 24:", sorted(lang, reverse=True)[:12])
    tot = sum(os.path.getsize(os.path.join(MAP, "t_%d_%d.nbt" % t)) for t in echt if os.path.exists(os.path.join(MAP, "t_%d_%d.nbt" % t)))
    print("8. nbt van de gewijzigde tegels: %.1f MB" % (tot / 1e6))


if __name__ == "__main__":
    main()
