"""Zone 11 land: the reach check on the WRITTEN tiles, WITHOUT JUMPING (halve stapjes): every step between two stand spots is at
most half a block up (a slab, a stair's half step); no swimming, no falls.

python tools/vadsrijk/zone11/bereik11.py      -> prints and writes tools/vadsrijk/_cache/z11_bereik.txt (exit 1 if a target is missed)

Stand spots: a block to stand on (full / top slab: on top; bottom slab: half; bottom stairs: from half to full) with 2 free cells above.
Edges: the 4 neighbours, when the two stand heights are at most 1/2 apart (stairs count with both their heights) and there is head room.
Checks:
 1. from De Uitmond's bank (where the smuggler boat lands) every camp, gate (both sides), village, station, city plaza and city plot,
    the stair with its landings and the plots of land IV are reached, with every gate open (the tiles: gates are air; the doors are
    per-player decor + barriers);
 2. with the four gate passages taken out, land I does not reach land II, II not III, III not IV, IV not De Poortkamer (no way round a
    wall over land; the sea and the Kammen are the barriers' job);
 3. zone 10's side: De Uitmond's anchor and the square outside De Grenspoort are in the same component.
"""
import json
import math
import os
import sys
import time

import numpy as np
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import connected_components

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "zone10"))
sys.path.insert(0, os.path.join(VR, "audit"))
import tegellezer as TL  # noqa: E402
import basis10 as BA  # noqa: E402
import vorm11 as V  # noqa: E402
import plan11 as PL  # noqa: E402

TX0, TX1, TZ0, TZ1 = 84, 107, -64, -39
LUCHT = ("minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:light", "minecraft:structure_void")
PASS = ("short_grass", "tall_grass", "fern", "flower", "poppy", "dandelion", "tulip", "orchid", "allium", "bluet", "daisy", "cornflower",
        "lily_of", "torch", "snow[", "carpet", "vine", "sapling", "dead_bush", "rail", "button", "pressure_plate", "sign", "banner",
        "seagrass", "kelp", "glow_lichen", "petals", "leaf_litter", "_bush", "lever", "tripwire", "redstone_wire", "ladder")
PLD = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk")


def soort(s):
    """0 pass, 1 solid (stand on top), 2 water, 3 lava, 4 bottom slab, 5 bottom stairs, 6 fence-like (no stand, no pass)."""
    n = s.split("[")[0]
    if n in LUCHT or (any(w in s for w in PASS) and "waterlogged=true" not in s and "_slab" not in n and "_stairs" not in n):
        return 0
    if n.endswith(("water", "bubble_column")):
        return 2
    if n.endswith("lava"):
        return 3
    if n.endswith("_slab"):
        return 4 if "type=bottom" in s else 1
    if n.endswith("_stairs"):
        return 5 if "half=bottom" in s else 1
    if n.endswith(("_fence", "_wall", "_bars", "_pane", "chain", "_fence_gate")) or n == "minecraft:iron_bars":
        return 6
    return 1


def knopen():
    X, Y, Z, LO, HI, KOP = [], [], [], [], [], []
    for tx in range(TX0, TX1 + 1):
        for tz in range(TZ0, TZ1 + 1):
            p = os.path.join(BA.TEGELS, f"t_{tx}_{tz}.nbt")
            if not os.path.exists(p):
                continue
            pal, (xs, ys, zs, st) = TL.lees(p)
            kl = np.array([soort(s) for s in pal], np.uint8)
            v = np.zeros((64, 324, 64), np.uint8)
            ok = (xs >= 0) & (xs < 64) & (zs >= 0) & (zs < 64) & (ys >= 0) & (ys < 320)
            v[xs[ok], ys[ok], zs[ok]] = kl[st[ok]]
            pas = v == 0
            steun = (v == 1) | (v == 4) | (v == 5)
            n = steun[:, :-3] & pas[:, 1:-2] & pas[:, 2:-1]
            a, b, c = np.nonzero(n)
            t = v[a, b, c]
            lo = np.where(t == 1, b + 1.0, b + .5)
            hi = np.where(t == 4, b + .5, b + 1.0)
            X.append((a + tx * 64).astype(np.int32))
            Y.append(b.astype(np.int32))
            Z.append((c + tz * 64).astype(np.int32))
            LO.append(lo)
            HI.append(hi)
            KOP.append(pas[a, b + 3, c])
    return (np.concatenate(X), np.concatenate(Y), np.concatenate(Z), np.concatenate(LO), np.concatenate(HI), np.concatenate(KOP))


X0, Z0 = TX0 * 64, TZ0 * 64
NZW = (TZ1 - TZ0 + 1) * 64


def sleutel(x, y, z):
    return ((x.astype(np.int64) - X0) * 330 + y.astype(np.int64)) * NZW + (z.astype(np.int64) - Z0)


def componenten(N, weg=None):
    xs, ys, zs, lo, hi, kop = N
    keep = np.ones(len(xs), bool) if weg is None else ~weg
    x, y, z, l_, h_, k_ = xs[keep], ys[keep], zs[keep], lo[keep], hi[keep], kop[keep]
    k = sleutel(x, y, z)
    order = np.argsort(k)
    ks = k[order]
    rows, cols = [], []
    for dx, dz in ((1, 0), (0, 1)):
        for dy in (-1, 0, 1):
            kk = sleutel(x + dx, y + dy, z + dz)
            pos = np.clip(np.searchsorted(ks, kk), 0, len(ks) - 1)
            hit = ks[pos] == kk
            j = order[pos]
            gap = np.maximum(np.maximum(l_[j] - h_, l_ - h_[j]), 0)
            ok = hit & (gap <= .5 + 1e-6)
            # head room: going up into a higher spot needs the 4th cell above the lower one free
            up = l_[j] > h_ + 1e-6
            down = l_ > h_[j] + 1e-6
            ok &= ~up | k_ | (l_[j] + 1.8 <= y + 3)
            ok &= ~down | k_[j] | (l_ + 1.8 <= y[j] + 3)
            rows.append(np.nonzero(ok)[0])
            cols.append(j[ok])
    r = np.concatenate(rows)
    c = np.concatenate(cols)
    n = len(x)
    g = coo_matrix((np.ones(len(r), np.int8), (r, c)), shape=(n, n))
    _, lab = connected_components(g, directed=False)
    full = np.full(len(xs), -1)
    full[keep] = lab
    return full


def dichtst(N, p, r=4):
    xs, ys, zs = N[0], N[1] + 1, N[2]
    d = np.abs(xs - p[0]) + np.abs(zs - p[2]) + np.abs(ys - p[1]) * 2
    i = int(np.argmin(d))
    return i, int(d[i])


def doelen():
    land = json.load(open(os.path.join(PLD, "zone11", "plekken", "land.json"), encoding="utf-8"))
    pl = land["plekken"]
    uit = {}
    for k, v in pl.items():
        if any(k.startswith(q) for q in ("zone11_omroeptop", "zone11_paleisdak", "zone11_schoorsteen", "zone11_duimtoren", "zone11_muur",
                                         "zone11_burcht", "zone11_troonbalkon", "zone11_kampvuur_schaalrand", "zone11_schaal",
                                         "zone11_rietkop", "zone11_raid_ingang", "zone11_finale_ingang", "zone11_watertoren",
                                         "zone11_dorpspomp_", "zone11_schat_")):
            continue
        uit[k] = tuple(v)
    for k in ("zone11_kleurkelder", "zone11_kampvuur_kleurkelder"):      # the cellar under the bakery is land3's: its plot's floor
        x, y, z = uit[k]
        uit[k] = (x, y + 6, z)
    for e in land["percelen"]["land3"]:
        if e.get("vorm") == "cellen":
            uit[e["id"]] = (e["cx"], e["y"], e["cz"])
    # every tread of De Hongertrappen (one spot per tread, between two aisles)
    import numpy as np
    p = PL.laad()
    X0_, Z0_ = int(p["x0"]), int(p["z0"])
    for th in (159.0, 255.0):
        rs = np.arange(V.R_BURCHT + 3, 290, 1.0)
        lv = V.trap_niveau(rs, np.full(rs.shape, th))
        for L_ in np.unique(lv):
            r_ = float(np.median(rs[lv == L_]))
            x, z = V.P(r_, th)
            i, j = int(x) - X0_, int(z) - Z0_
            if p["ring"][i, j] == 4 and p["kl"][i, j] == PL.KL["trede"]:
                uit[f"trede_{int(L_)}_{int(th)}"] = (int(x), int(np.floor(p["H"][i, j])), int(z))
    z10 = json.load(open(os.path.join(PLD, "zone10", "plekken", "land.json"), encoding="utf-8"))["plekken"]
    uit["zone10_uitmond"] = tuple(z10["zone10_uitmond"])
    uit["zone10_poortplein_buiten"] = tuple(z10["zone10_poortplein_buiten"])
    return uit


def main():
    t0 = time.time()
    N = knopen()
    print(f"bereik11: {len(N[0])} stand spots ({time.time() - t0:.0f} s)", flush=True)
    lab = componenten(N)
    D = doelen()
    start = "zone11_uitmond"
    i0, _ = dichtst(N, D[start])
    ref = lab[i0]
    regels, mis = [], []
    nodes = {}
    for k, p in sorted(D.items()):
        i, d = dichtst(N, p)
        nodes[k] = i
        ok = lab[i] == ref and d <= 6
        if not ok:
            mis.append(k)
            regels.append(f"  NOT REACHED {k:34s} {p} -> spot ({N[0][i]},{N[1][i] + 1},{N[2][i]}) off {d}")
    regels.insert(0, f"1. from {start}: {len(D) - len(mis)}/{len(D)} targets reached without a jump")
    # 2. gates shut
    X, Z = N[0] + .5, N[2] + .5
    weg = np.zeros(len(X), bool)
    for n in (1, 2, 3, 4):
        m, a = PL.poort_gang(n, X, Z)
        weg |= m
    lab2 = componenten(N, weg)
    reeks = [("land I", "zone11_zuchtdorp"), ("land II", "zone11_grote_pomp"), ("land III", "zone11_wachtrijplein"),
             ("land IV", "zone11_laatste_tree"), ("De Poortkamer", "zone11_poortkamer")]
    for (na, ka), (nb, kb) in zip(reeks[:-1], reeks[1:]):
        a, b = lab2[nodes[ka]], lab2[nodes[kb]]
        regels.append(f"2. gates shut: {na} -> {nb}: {'CONNECTED (fault: a way round the wall)' if a == b else 'separate (good)'}")
        if a == b:
            mis.append(f"wall {na}/{nb}")
    a, b = lab[nodes["zone10_uitmond"]], lab[nodes["zone10_poortplein_buiten"]]
    regels.append(f"3. zone 10's De Uitmond and the square outside De Grenspoort: {'one component' if a == b == ref else 'NOT joined'}")
    tekst = "\n".join(regels)
    print(tekst)
    with open(os.path.join(VR, "_cache", "z11_bereik.txt"), "w", encoding="utf-8") as f:
        f.write(tekst + "\n")
    print(f"bereik11: klaar in {time.time() - t0:.0f} s; {len(mis)} faults")
    sys.exit(1 if mis else 0)


if __name__ == "__main__":
    main()
