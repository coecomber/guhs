"""Zone 11 slice land4: the generator of ring IV De Hongertrappen and ring 5 (Burcht Nooitgenoeg, De Lege Schaal) on the land's ground.

python tools/vadsrijk/zone11/land4.py [--droog] [--snel] [--geen-tint]

  1. the land's tiles at BASIS (git show) into a window (tx 94..104, tz -62..-52, y 64..315), the inside of every solid filled again;
  2. land4_trap (the stair, the landings, De Eerste Kom, Het Spinhol, De Vingerwacht, trede900, briefjes),
     land4_kamp (Kamp Laatste Tree, De Grijpkazerne, De Duimtoren, De Lange-Vingerpoort),
     land4_burcht (the outside of the Burcht, De Duimpoort, De Poortkamer, the gallery, the throne castle, the terrace, the spouts, decor);
  3. light (block light on every walking surface: level >= 7), hollow again (our columns), the return portal of the camp untouched;
  4. only our columns (land4_kit.masker) written into the current tiles; then verbind + vrijpad on those tiles, PL/land4.json, tint11.
--snel: reuse the filled window of an earlier run (tools/vadsrijk/_cache/land4_W.*), for quick looks while developing.
Rerunnable: always from BASIS, so a second run writes the same tiles.
"""
import argparse
import json
import math
import os
import pickle
import subprocess
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import land4_kit as K  # noqa: E402

PL4 = os.path.join(K.ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "land4.json")
VCACHE = os.path.join(K.VR, "_cache", "land4_W")


def venster(snel):
    M = K.masker()
    if snel and os.path.exists(VCACHE + ".npy"):
        W = K.A.Venster(K.X0, K.Z0, K.X1, K.Z1, K.Y0, K.Y1)
        W.v = np.load(VCACHE + ".npy")
        W.pal, be = pickle.load(open(VCACHE + ".pkl", "rb"))
        W.idx = {s: i for i, s in enumerate(W.pal)}
        return W, be, M
    K.basis_tegels()
    W, be = K.laad_venster(K.CACHE)
    K.vast(W, M)
    np.save(VCACHE + ".npy", W.v)
    pickle.dump((W.pal, be), open(VCACHE + ".pkl", "wb"))
    return W, be, M


def licht(W, M):
    """an invisible light (15) one above the floor on a 6-grid over every walking surface of our columns (y 126..200; not in the empty
    bowl): block light >= 7 on every route at night (BOUWPLAN11 4.5: grey is colour and fog, not darkness)."""
    import vorm11 as V
    pas = np.array([K.pas(s) for s in W.pal], bool)
    vast = ~pas
    lid = W.id(K.LICHT % 15)
    n = 0
    y0, y1 = 126 - W.o[1], 201 - W.o[1]
    for i in range(0, W.s[0], 6):
        for k in range((i // 6) % 2 * 3, W.s[2], 6):
            if not M[i, k]:
                continue
            x, z = i + W.o[0] + .5, k + W.o[2] + .5
            r = math.hypot(x - V.C[0], z - V.C[1])
            col = W.v[i, :, k]
            v = vast[col]
            p = pas[col]
            for j in range(y0, y1):
                if v[j - 1] and p[j] and p[j + 1] and p[j + 2]:
                    if r < 118 and not (j + W.o[1] in (140, 176)):
                        continue
                    if col[j + 1] == 0:
                        W.v[i, j + 1, k] = lid
                        n += 1
    K.log(f"licht: {n} lights")


def licht_nazien(W, M, rondes=5):
    """block light by flood fill (like the game) over y 124..204; every stand cell of our columns below 7 gets a light near it, until
    none is left (or the rounds are over). Returns the dark stand cells left."""
    import vorm11 as V
    import hal_1_kit as H
    y0, y1 = 124, 205
    pas = np.array([K.pas(s) for s in W.pal], bool)
    lid = W.id(K.LICHT % 15)
    X = (np.arange(W.s[0]) + W.o[0] + .5)[:, None]
    Z = (np.arange(W.s[2]) + W.o[2] + .5)[None, :]
    r = np.hypot(X - V.C[0], Z - V.C[1])
    j0, j1 = y0 - W.o[1], y1 - W.o[1]
    for ronde in range(rondes):
        L, jl = H.lichtveld(W, y0, y1)
        v = W.v[:, j0 - 1:j1 + 2, :]
        p = pas[v]
        st = ~p[:, :-3, :] & p[:, 1:-2, :] & p[:, 2:-1, :]          # floor at j-1, feet j, head j+1
        st &= M[:, None, :]
        yy = np.arange(j0, j0 + st.shape[1])[None, :, None] + W.o[1]
        st &= ~((r[:, None, :] < 118) & ~np.isin(yy, (140, 176)))
        Lf = L[:, j0 - jl:j0 - jl + st.shape[1], :]
        donker = st & (Lf < 7)
        n = int(donker.sum())
        K.log(f"licht ronde {ronde}: {n} dark stand cells")
        if not n:
            return 0
        ii, jj, kk = np.nonzero(donker)
        gekozen = set()
        for i, j, k in zip(ii, jj, kk):
            sleutel = (i // 4, j // 3, k // 4)
            if sleutel in gekozen:
                continue
            gekozen.add(sleutel)
            if W.v[i, j0 + j + 1, k] == 0:
                W.v[i, j0 + j + 1, k] = lid
            elif W.v[i, j0 + j, k] == 0:
                W.v[i, j0 + j, k] = lid
    return n


def schrijf_json(W):
    plekken = {k: list(v["p"]) for k, v in sorted(W.ankers.items()) if not k.startswith("anker_")}
    gebieden = [
        {"id": "zone11_kazerne", "vorm": "strook", "soort": "wild", "lv": [99, 99], "ring": 4, "biome": "keizerrijk", "keizer": False,
         "punten": W.extra_kazerne, "half": 11.0, "minY": 140, "maxY": 170},
        {"id": "zone11_laatste_tree", "vorm": "rond", "soort": "rust", "lv": [98, 98], "ring": 4, "biome": "keizerrijk", "keizer": False,
         "cx": 6235, "cz": -3765, "straal": 18},
    ]
    data = {"_": "GENERATED by tools/vadsrijk/zone11/land4.py (slice land4: ring IV De Hongertrappen, the Burcht and De Lege Schaal); "
                 "later sources override by id", "gebouwd": True, "plekken": plekken, "gebieden": gebieden,
            "leidingen": {"noordwest": {"naam": "uit het noordwesten (ring IV: de halte van Kamp Laatste Tree, land4)", "spoor": [], "stops": [],
                                        "trappen": getattr(W, "halte4", []), "hellingen": []}},
            "uitleg": {k: v["wat"] for k, v in sorted(W.ankers.items())}}
    with open(PL4, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
        f.write("\n")
    K.log(f"{PL4}: {len(plekken)} plekken")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true")
    ap.add_argument("--snel", action="store_true")
    ap.add_argument("--geen-tint", action="store_true")
    a = ap.parse_args()
    t0 = time.time()
    W, be, M = venster(a.snel)
    K.log(f"venster {W.v.shape} ({time.time() - t0:.0f} s)")
    p0 = K.PORTAAL
    sl = (slice(p0[0] - W.o[0], p0[3] - W.o[0] + 1), slice(p0[1] - W.o[1], p0[4] - W.o[1] + 1), slice(p0[2] - W.o[2], p0[5] - W.o[2] + 1))
    portaal = W.v[sl].copy()
    import land4_trap as TR
    import land4_kamp as KA
    import land4_burcht as BU
    TR.bouw(W)
    KA.bouw(W)
    BU.bouw(W, M)
    W.v[sl] = portaal
    licht(W, M)
    n = K.uithollen(W, M)
    W.v[sl] = portaal
    licht_nazien(W, M)
    W.v[sl] = portaal
    K.log(f"uitgehold {n}; bouw klaar ({time.time() - t0:.0f} s)")
    # the kazerne area: the shed's centre line
    import vorm11 as V
    Fk = K.Frame(*V.P(175.0, 206.0), 206.0)
    W.extra_kazerne = [[int(round(q)) for q in Fk.w(0, b)] for b in (-20, -10, 0, 10, 18)]
    if a.droog:
        np.save(VCACHE + "_na.npy", W.v)
        pickle.dump(W.pal, open(VCACHE + "_na.pkl", "wb"))
        schrijf_json(W)
        return W
    K.snapshot()
    tegels = K.schrijf(W, M, be, K.alle_tegels())
    K.log(f"{len(tegels)} tiles written ({time.time() - t0:.0f} s)")
    schrijf_json(W)
    alleen = ";".join(f"{tx},{tz}" for tx, tz in tegels)
    if tegels:
        env = dict(os.environ)
        for prog in ("verbind.py", "vrijpad.py"):
            subprocess.run([sys.executable, os.path.join(K.VR, prog), "--alleen", alleen], cwd=K.ROOT, env=env)
        if not a.geen_tint:
            subprocess.run([sys.executable, os.path.join(HIER, "tint11.py"), "--tegels"] + [f"{tx}_{tz}" for tx, tz in tegels], cwd=K.ROOT)
    n = K.herstel_buiten(M)
    K.log(f"{n} columns outside land4 put back after the shared passes; klaar ({time.time() - t0:.0f} s)")
    return W


if __name__ == "__main__":
    main()
