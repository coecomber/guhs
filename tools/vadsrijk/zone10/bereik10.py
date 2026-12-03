"""Zone 10 land slice: a quick reachability sanity on the WRITTEN tiles (walk + swim, no jumps of more than 1, no falls).

python tools/vadsrijk/zone10/bereik10.py      -> prints the checks and writes tools/vadsrijk/_cache/z10_bereik.txt

Nodes: stand cells (2 free cells, something to stand on below; lava never) and the top two water layers (swimming).
Edges: the 26 neighbours (so a step of at most 1 up or down). Checks:
 1. the main route: from the plaza in front of the entrance to the floors of halls 1, 2, 3, 5, 6, 7 and the plaza of De Grenspoort;
 2. hall 4 is reached, but NOT when the cells of the secret stair (Schacht 13) are taken out;
 3. the hall network does not reach the outside when the two gate passages (entrance, Grenspoort) are taken out
    (so no other way out: not through the river tunnels, the shaft or a hole in the mountain);
 4. Het Keizerrijk: the plaza of De Grenspoort reaches the inside of land I (ground continuous).
"""
import math
import os
import sys
import time

import numpy as np
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import connected_components

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "audit"))
import tegellezer as TL  # noqa: E402
import basis10 as BA  # noqa: E402
import vorm10 as V  # noqa: E402

TX0, TX1, TZ0, TZ1 = 73, 93, -58, -34
LUCHT = ("minecraft:air", "minecraft:cave_air", "minecraft:void_air")
PASS_WOORD = ("short_grass", "tall_grass", "fern", "flower", "poppy", "dandelion", "tulip", "orchid", "allium", "bluet",
              "daisy", "cornflower", "lily_of", "torch", "snow[", "carpet", "vine", "sapling", "dead_bush", "rail", "button",
              "pressure_plate", "sign", "banner", "seagrass", "kelp", "glow_lichen", "petals", "leaf_litter", "bush", "light[")


def klassen(pal):
    """per palette entry: 0 = passable, 1 = solid (stand on it), 2 = water, 3 = lava (deadly)."""
    k = np.ones(len(pal), np.uint8)
    for i, s in enumerate(pal):
        n = s.split("[")[0]
        if n.endswith(("water", "bubble_column")):
            k[i] = 2
        elif n.endswith("lava"):
            k[i] = 3
        elif n in LUCHT or (any(w in s for w in PASS_WOORD) and "waterlogged=true" not in s):   # (not the word "air": it is in "stairs")
            k[i] = 0
    return k


def knopen():
    xs_, ys_, zs_, kops_, wats_ = [], [], [], [], []
    for tx in range(TX0, TX1 + 1):
        for tz in range(TZ0, TZ1 + 1):
            p = os.path.join(BA.TEGELS, f"t_{tx}_{tz}.nbt")
            if not os.path.exists(p):
                continue
            pal, (xs, ys, zs, st) = TL.lees(p)
            kl = klassen(pal)
            v = np.zeros((64, 322, 64), np.uint8)       # y + 1 (a row of air below and above)
            ok = (xs >= 0) & (xs < 64) & (zs >= 0) & (zs < 64) & (ys >= 0) & (ys < 320)
            c = kl[st[ok]]
            v[xs[ok], ys[ok] + 1, zs[ok]] = np.where(c == 0, 0, c + 0)
            v = np.where(v == 0, 0, v)
            v[:, :, :] = np.where(v == 0, 0, v)
            # v: 0 pass (also "nothing" = air), 1 solid, 2 water, 3 lava; hollow insides of the mountain read as air but are closed
            pas = v == 0
            stand = pas[:, 1:-1] & pas[:, 2:] & (v[:, :-2] == 1)
            wat = v[:, 1:-1] == 2                    # every water cell (swimming down a flooded stretch too)
            n = stand | wat
            kop = np.pad(pas[:, 3:], ((0, 0), (0, 1), (0, 0)), constant_values=True) | wat
            a, b, cz = np.nonzero(n)
            xs_.append((a + tx * 64).astype(np.int32))
            ys_.append(b.astype(np.int32))
            zs_.append((cz + tz * 64).astype(np.int32))
            kops_.append(kop[a, b, cz])
            wats_.append(wat[a, b, cz])
    global KOP, WAT
    KOP, WAT = np.concatenate(kops_), np.concatenate(wats_)
    return np.concatenate(xs_), np.concatenate(ys_), np.concatenate(zs_)


X0, Z0 = TX0 * 64, TZ0 * 64
NXW, NZW = (TX1 - TX0 + 1) * 64, (TZ1 - TZ0 + 1) * 64


def sleutel(x, y, z):
    return ((x.astype(np.int64) - X0) * 330 + y.astype(np.int64)) * NZW + (z.astype(np.int64) - Z0)


def componenten(xs, ys, zs, weg=None):
    keep = np.ones(len(xs), bool) if weg is None else ~weg
    x, y, z = xs[keep], ys[keep], zs[keep]
    k = sleutel(x, y, z)
    order = np.argsort(k)
    ks = k[order]
    kop, wat = KOP[keep], WAT[keep]
    rows, cols = [], []
    stappen = [(dx, dy, dz) for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)) for dy in (0, 1)] + [(0, 1, 0)]
    for dx, dy, dz in stappen:
        kk = sleutel(x + dx, y + dy, z + dz)
        pos = np.clip(np.searchsorted(ks, kk), 0, len(ks) - 1)
        hit = ks[pos] == kk
        if dy == 1 and (dx or dz):
            hit &= kop                       # a step up needs head room above the lower cell
        if dy == 1 and not (dx or dz):
            hit &= wat                       # straight up only while swimming
        rows.append(np.nonzero(hit)[0])
        cols.append(order[pos[hit]])
    r = np.concatenate(rows)
    c = np.concatenate(cols)
    n = len(x)
    g = coo_matrix((np.ones(len(r), np.int8), (r, c)), shape=(n, n))
    _, lab = connected_components(g, directed=False)
    full = np.full(len(xs), -1)
    full[keep] = lab
    return full


def dichtst(xs, ys, zs, p, r=6):
    d = np.abs(xs - p[0]) + np.abs(zs - p[2]) + np.abs(ys - p[1]) * 2
    i = int(np.argmin(d))
    return i, int(d[i])


def main():
    t0 = time.time()
    xs, ys, zs = knopen()
    print(f"bereik10: {len(xs)} nodes ({time.time() - t0:.0f} s)", flush=True)
    lab = componenten(xs, ys, zs)
    Fi = V.Frame(V.INGANG["x"], V.INGANG["z"], V.INGANG["kop"])
    Fu = V.Frame(V.UITGANG["x"], V.UITGANG["z"], V.UITGANG["kop"])
    _p = Fi.w(-20, 0)
    doel = {"plein ingang": (_p[0], 76, _p[1])}
    for k, (a, b) in (("onderdak", (0, 0)), ("glimgrot", (-130, 30)), ("dieptal", (-108, 0)), ("dieptal_58", (100, -20)),
                      ("kathedraal", (0, -135)), ("pers", (0, 0)), ("poort", (0, 0)), ("vergeten", (0, 0)), ("vergeten_zij", (0, -45))):
        hk = k.split("_")[0]
        x, z = V.FR[hk].w(a, b)
        m, vl, c = V.hal(hk, np.array([x]), np.array([z]))
        doel[k] = (x, float(vl[0]), z)
    _p = Fu.w(-30, 0)
    doel["plein grenspoort"] = (_p[0], 90, _p[1])
    doel["land I (6000,-3000)"] = (6000.5, 92, -2999.5)
    uit = []
    ref = None
    for n, (x, y, z) in doel.items():
        i, d = dichtst(xs, ys, zs, (x, y, z))
        doel[n] = i
        if n == "plein ingang":
            ref = lab[i]
        uit.append(f"{n:22s} node ({xs[i]},{ys[i]},{zs[i]}) off {d:3d} comp {lab[i]} {'REACHED' if lab[i] == ref else 'not reached'}")
    # 2: without the secret stair
    pts = V.schacht13_pad()
    from vorm10 import pad
    m, fl, c = pad(xs + .5, zs + .5, pts, 2.5, 5)
    trap = m & (ys >= fl - 3) & (ys <= c + 2)
    lab2 = componenten(xs, ys, zs, trap)
    a, b = lab2[doel["plein ingang"]], lab2[doel["vergeten"]]
    uit.append(f"without Schacht 13: hall 4 {'STILL reached (fault)' if a == b and a >= 0 else 'cut off (good)'}")
    # 3: without the two gate passages
    weg = np.zeros(len(xs), bool)
    for gg, hk in ((V.INGANG, "onderdak"), (V.UITGANG, "poort")):
        F, a0, a1, br, y, hoog = V.poortgang(gg, hk)
        a, b = F.l(xs + .5, zs + .5)
        hl, _, _ = V.hal(hk, xs + .5, zs + .5)
        weg |= (a > a0) & (a < a1) & (np.abs(b) <= br + 2) & ~hl & (ys >= y - 2) & (ys <= y + hoog + 2)
    # the gully is a per-player door (Z10Barrieres: only in the smuggler boat): its box (rooster+10 .. Uitmond-10) counts as shut
    import json as _j
    _pl = _j.load(open(os.path.join(os.path.dirname(os.path.dirname(VR)), "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10",
                                    "plekken", "land.json"), encoding="utf-8"))["plekken"]
    r_, u_ = _pl["zone10_rooster"], _pl["zone10_uitmond"]
    weg |= (xs >= r_[0] + 10) & (xs <= u_[0] - 10) & (zs >= min(r_[2], u_[2]) - 8) & (zs <= max(r_[2], u_[2]) + 18) & (ys >= 46) & (ys <= 74)
    lab3 = componenten(xs, ys, zs, weg)
    i_meer, _ = dichtst(xs, ys, zs, (_pl["zone10_smokkelboot_rooster"][0], 56, _pl["zone10_smokkelboot_rooster"][2]))
    i_mond, _ = dichtst(xs, ys, zs, (_pl["zone10_smokkelboot_uitmond"][0], 62, _pl["zone10_smokkelboot_uitmond"][2]))
    uit.append(f"the smuggler gully (water, door open) joins the lake and De Uitmond: {'yes' if lab[i_meer] == lab[i_mond] else 'NO'}")
    binnen = lab3[doel["onderdak"]]
    buiten_i, buiten_g = lab3[doel["plein ingang"]], lab3[doel["plein grenspoort"]]
    uit.append(f"without the gate passages and with the gully door shut: halls -> entrance plaza {'CONNECTED (fault)' if binnen == buiten_i else 'separate (good)'}, "
               f"-> Grenspoort plaza {'CONNECTED (fault)' if binnen == buiten_g else 'separate (good)'}")
    if binnen == buiten_i or binnen == buiten_g:
        # where does the inside touch the outside: the inside nodes outside every hall/gallery
        pass
    # the outer mountain: does our side reach zone 11 over the top? (barrier topic, not a fault of the land)
    uit.append(f"entrance plaza and land I in one component over the outer land (with the gates removed): "
               f"{'yes' if lab3[doel['plein ingang']] == lab3[doel['land I (6000,-3000)']] else 'no'}")
    tekst = "\n".join(uit)
    print(tekst)
    os.makedirs(os.path.join(VR, "_cache"), exist_ok=True)
    with open(os.path.join(VR, "_cache", "z10_bereik.txt"), "w", encoding="utf-8") as f:
        f.write(tekst + "\n")
    print(f"bereik10: klaar in {time.time() - t0:.0f} s")


if __name__ == "__main__":
    main()
