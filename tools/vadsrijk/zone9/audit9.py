"""Zone 9: the proofs of BOUWPLAN9 3.6 on the written tiles.   python audit9.py [--basis <the merged 120-z8>] [--z8 <worktree of zone 8>]
  1 tile diff (by content) against the base commit: nothing outside tx 87..98, tz -26..-14; writes guhs_vw_tools/tegels_boek.txt
  2 VastelandVorm: only VELDEN differs
  3 seam: every edge column of the box = plan_vl (height, water, surface); and row -833 against the written tiles of zone 8 / the mainland next to it
  4 text: 19,499 letter blocks, every column of letters9.json, nothing on it
  5 inktkeur: every source of water has water or something solid on its four sides and under it
  8 size of the tiles
(6 = loopcheck9.py --tegels; 7 = zweefcheck, funderingcheck, verbindcheck, vrijpad: run apart)"""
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
import plan9 as P9  # noqa: E402

REL = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
MAP = os.path.join(ROOT, REL)
TOOLS = os.path.abspath(os.path.join(ROOT, "..", "guhs_vw_tools"))
NIET_GROND = ("air", "leaves", "bladeren", "grass[", "short_grass", "fern", "tulip", "_log", "_wood", "flower", "poppy", "dandelion", "daisy", "allium", "bluet", "orchid", "cornflower", "lily",
              "dead_bush", "fence", "lantern", "petals", "water", "wool", "mushroom", "bush", "sign", "slab", "stairs", "plaat", "papierspriet", "papiertje", "stone_bricks", "chiseled")


def inhoud(pad):
    pal, (x, y, z, s) = TL.lees(pad)
    v = np.zeros((64, 320, 64), np.uint16)
    ids = {}
    lut = np.array([ids.setdefault(q, len(ids) + 1) for q in pal], np.uint16)
    v[x, y, z] = lut[s]
    return v, {n: k for k, n in ids.items()}


def zelfde(a, b):
    (va, na), (vb, nb) = inhoud(a), inhoud(b)
    alle = {}

    def lut(n):
        u = np.zeros(max(n, default=0) + 1, np.uint16)
        for k, s in n.items():
            u[k] = alle.setdefault(s, len(alle) + 1)
        return u
    la, lb = lut(na), lut(nb)
    return not (la[va] != lb[vb]).any()


def top(v, n, x, z):
    g = np.array([False] + [not any(q in n[k] for q in NIET_GROND) for k in sorted(n)])
    c = g[v[x, :, z]]
    return int(np.nonzero(c)[0].max()) if c.any() else -1


def main():
    arg = lambda k, d: sys.argv[sys.argv.index(k) + 1] if k in sys.argv else d
    basis = arg("--basis", None) or subprocess.run(["git", "merge-base", "HEAD", "120-z8"], cwd=ROOT, capture_output=True, text=True).stdout.strip()
    z8 = arg("--z8", ROOT)                                                # (zone 8's last tiles are in this tree)
    uit = subprocess.run(["git", "diff", "--no-renames", "--name-status", basis, "--", REL], cwd=ROOT, capture_output=True, text=True).stdout
    tmp = os.path.join(VR, "_cache", "_audit9.nbt")
    echt, buiten, gelijk = [], [], 0
    for r in uit.splitlines():
        st, f = r.split("\t")
        t = tuple(int(q) for q in os.path.basename(f)[2:-4].split("_"))
        if st == "M":
            open(tmp, "wb").write(subprocess.run(["git", "show", "%s:%s" % (basis, f)], cwd=ROOT, capture_output=True).stdout)
            if zelfde(tmp, os.path.join(ROOT, f)):
                gelijk += 1
                continue
        echt.append(t)
        if not (P9.TX0 <= t[0] <= P9.TX1 and P9.TZ0 <= t[1] <= P9.TZ1):
            buiten.append((st, t))
    print("1. gewijzigde tegels %d (nbt anders, inhoud gelijk %d), buiten het vak: %s" % (len(echt), gelijk, buiten))
    with open(os.path.join(TOOLS, "tegels_boek.txt"), "w", newline="") as f:
        f.write(";".join("%d,%d" % t for t in sorted(echt)) + "\n")
    d = subprocess.run(["git", "diff", "-U0", basis, "--", "src/main/java/nl/juiced/guhs/feature/vadsrijk/indeling/VastelandVorm.java"], cwd=ROOT, capture_output=True, text=True).stdout
    reg = [r for r in d.splitlines() if r[:1] in "+-" and not r.startswith(("+++", "---"))]
    print("2. VastelandVorm: %d regels anders, allemaal Veld: %s" % (len(reg), all("new Veld(" in r for r in reg)))
    import plan_vl as PL
    import tegelwereld9 as TW
    K = TW.Tegels(MAP)
    grond = np.array([not any(q in s for q in NIET_GROND) for s in K.pal])
    for naam, cel in (("west", [(P9.X1, z) for z in range(P9.Z1, P9.Z2)]), ("oost", [(P9.X2 - 1, z) for z in range(P9.Z1, P9.Z2)]), ("noord", [(x, P9.Z1) for x in range(P9.X1, P9.X2)]),
                      ("zuid (naad zone 8, z -833)", [(x, P9.Z2 - 1) for x in range(P9.X1, P9.X2)])):
        c = PL.kolom(np.array([[q[0] + .5] for q in cel]), np.array([[q[1] + .5] for q in cel]), piep=False)
        h = opp = wat = 0
        for n, (x, z) in enumerate(cel):
            kol = K.v[x - K.o[0], :, z - K.o[2]]
            hh, w = int(c["h"][n, 0]), int(c["w"][n, 0])
            tp = int(np.nonzero(grond[kol])[0].max())
            h += tp != hh
            opp += not c["weg"][n, 0] and K.pal[kol[hh]] != PL.OPP[c["opp"][n, 0]] + ("" if "grass_block" not in PL.OPP[c["opp"][n, 0]] and "podzol" not in PL.OPP[c["opp"][n, 0]] and "mycelium" not in PL.OPP[c["opp"][n, 0]] else "") \
                and K.pal[kol[hh]].split("[")[0] != PL.OPP[c["opp"][n, 0]]
            wat += (w > 0) != K.pal[kol[62]].startswith("minecraft:water") if w > 0 or hh < 62 else 0
        print("3. rand %s: %d kolommen, hoogte anders %d, oppervlak anders %d, water anders %d" % (naam, len(cel), h, opp, wat))
    # the written neighbours
    m8 = os.path.join(z8, REL)
    tel = dict(kolommen=0, verschil=0, erg=0)
    for tx in range(P9.TX0, P9.TX1 + 1):
        buur = os.path.join(m8 if os.path.isdir(m8) else MAP, "t_%d_-13.nbt" % tx)
        if not os.path.exists(buur):
            continue
        v, n = inhoud(buur)
        for x in range(64):
            xx = tx * 64 + x
            a = int(np.nonzero(grond[K.v[xx - K.o[0], :, P9.Z2 - 1 - K.o[2]]])[0].max())
            b8 = top(v, n, x, 0)
            c = PL.kolom(np.array([[xx + .5]]), np.array([[P9.Z2 + .5]]), piep=False)["h"][0, 0]
            tel["kolommen"] += 1
            tel["verschil"] += int(b8 != int(c))
            tel["erg"] = max(tel["erg"], abs(a - b8))
    print("3. naad z -833/-832 tegen geschreven tegels (zone 8 uit %s): %s (verschil = rij -832 wijkt af van plan_vl; erg = grootste sprong)" % (os.path.basename(z8), tel))
    # text
    import maak9
    P = maak9.plan()
    L = np.array([s.startswith("guhs:vr_z9_inktletter") for s in K.pal])
    ii, kk = np.nonzero(P.letter)
    j = P.top[ii, kk] - 1 + P.half[ii, kk]
    ok = L[K.v[ii, j, kk]]
    vrij = K.v[ii, j + 1, kk] == 0
    print("4. letters: %d kolommen, letterblok %d, vrij erboven %d" % (len(ii), ok.sum(), vrij.sum()))
    # water
    W = np.array([s.startswith("minecraft:water") for s in K.pal])
    lek = np.array([s == "minecraft:air" or any(q in s for q in ("spriet[", "papiertje", "short_grass", "tulip", "daisy", "poppy", "allium", "bluet", "dandelion", "cornflower", "fern", "decor[", "slotbord")) for s in K.pal])
    w = W[K.v]
    air = lek[K.v]
    fout = np.zeros_like(w)
    fout[1:] |= w[1:] & air[:-1]
    fout[:-1] |= w[:-1] & air[1:]
    fout[:, :, 1:] |= w[:, :, 1:] & air[:, :, :-1]
    fout[:, :, :-1] |= w[:, :, :-1] & air[:, :, 1:]
    fout[:, 1:] |= w[:, 1:] & air[:, :-1]
    fout[:, :50] = False
    q = np.argwhere(fout)
    ink = np.array([P.ink[a, c] == b for a, b, c in q]) if len(q) else np.zeros(0, bool)
    print("5. inktkeur: %d inktcellen, %d lekken; ander water in de zone: %d cellen met lucht ernaast %s" % ((P.ink > 0).sum(), ink.sum(), (~ink).sum(), [tuple(int(v) for v in r + np.array(K.o)) for r in q[~ink][:14]]))
    tot = sum(os.path.getsize(os.path.join(MAP, "t_%d_%d.nbt" % t)) for t in echt)
    print("8. nbt van de gewijzigde tegels: %.1f MB" % (tot / 1e6))


if __name__ == "__main__":
    main()
