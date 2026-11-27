"""Zone 7 seam: the Zijdeland walks up to the Vadswatt canal.

Zone 6's tiles end at world z -1152 with ~38 blocks of open sea north of its coast (land from z ~-1114). Zone 7's dune strip
south of the canal (local z 262..319) ends at z -1153. This pass changes ONLY zone-6 tiles of the north row (tz -18, tx 55..66)
and ONLY natural columns there (test client 1: also zone 6's straight coastal falloff rows, blended into its own ground at
the row's south edge; built columns are kept) (water from the floor up to y 62, nothing above, no block entities): they become low dunes
of pink sand / sandstone whose height runs smoothly from zone 7's edge (y 63) down to zone 6's coast (62), with a few dry
bushes, so the Zuidweg from the Ophaalbrug meets the Zijdeland on foot. West of x 3566 (the river mouth of the stuwdam) and
east of x 4250 (zone 6's own east coast) the sea is kept. Idempotent (a column that is no longer open sea is skipped).

Run from the project root (after maak7):  python tools/vadsrijk/zone7/naad7.py [--droog]
"""
import argparse
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HIER, ".."))
import overgang as OG  # noqa: E402
import zeenaad as ZN  # noqa: E402

T = 64
TZ = -18
X0, X1 = 3566, 4250          # world x range that gets land
Z_RAND = -1152               # the tile row's north edge (zone 7's tiles start just north of it)


def verwerk(tx, droog=False):
    pad = os.path.join(OG.UIT, f"t_{tx}_{TZ}.nbt")
    if not os.path.exists(pad):
        return 0
    Tg = OG.Tegel(pad)
    vol = Tg.vol
    n_pal = len(Tg.pal)
    water_l = np.array([n == "minecraft:water" for n, _ in Tg.pal] + [False, False])
    leeg_l = np.array([n in OG.VAST_NIET for n, _ in Tg.pal] + [False, True])
    gi = np.where(vol == -2, n_pal, np.where(vol == -1, n_pal + 1, vol))
    isW, isL = water_l[gi], leeg_l[gi]
    ZAND = Tg.id("guhs:roze_zand")
    ZST = Tg.id("minecraft:sandstone")
    GRAS = Tg.id("minecraft:short_grass")
    GRASBLOK = Tg.id("minecraft:grass_block")
    AARDE = Tg.id("minecraft:dirt")
    STRUIK = Tg.id("minecraft:dead_bush")
    # test client 1: the whole tile row is blended, not only the old open sea. A column counts as NATURAL when only sand /
    # sandstone / grass / dirt / water / small plants are in it from y 40 up and the sky is open: those are reshaped; anything
    # built (palms, tents, paths, structures, block entities) keeps its column, and the field is pinned to it there.
    natuur = set(["minecraft:air", "minecraft:cave_air", "minecraft:water", "guhs:roze_zand", "minecraft:sandstone", "minecraft:sand",
                  "minecraft:grass_block", "minecraft:dirt", "minecraft:short_grass", "minecraft:dead_bush", "minecraft:fern",
                  "minecraft:stone", "minecraft:gravel", "minecraft:smooth_sandstone", "minecraft:light_blue_terracotta",
                  "minecraft:coarse_dirt", "minecraft:tall_grass", "minecraft:white_terracotta", "minecraft:pink_terracotta",
                  "guhs:pleister_roze", "guhs:pleister_perzik", "guhs:roze_marmer", "minecraft:terracotta"])
    nat_l = np.array([n in natuur for n, _ in Tg.pal] + [False, True])
    vast_l = np.array([n not in OG.VAST_NIET and n != "minecraft:water" and n not in ("minecraft:short_grass", "minecraft:dead_bush",
                       "minecraft:fern", "minecraft:tall_grass") for n, _ in Tg.pal] + [False, False])
    isN = nat_l[gi]
    isV = vast_l[gi]
    Y = np.arange(OG.HOOG)

    grondnamen = ("zand", "sand", "grass_block", "dirt", "stone", "terracotta", "marmer", "pleister", "gravel")
    gr_l = np.array([any(w in n for w in grondnamen) for n, _ in Tg.pal] + [False, False])
    isG = gr_l[gi]

    boom_l = np.array([any(w in n for w in ("leaves", "_log", "_wood", "blad", "stam", "palm", "kroon", "wol", "zijde", "tent"))
                       for n, _ in Tg.pal] + [False, False])
    isT = isV & ~boom_l[gi]

    def top(i, k):
        """The ground top (natural columns: terrain blocks; kept columns: the highest solid block that is not a tree / cloth, so
        a road or a quay keeps its own level)."""
        c = np.nonzero((isG if np.all(isN[i, 50:, k]) else isT)[i, :, k])[0]
        return int(c.max()) if len(c) else -1
    ref = [top(i, T - 1) for i in range(T)]          # zone 6's own ground at the row's south edge (z -1089)
    # pass 1: the new heights of the natural columns (Hn), the old top elsewhere (fixed)
    Hn = np.array([[top(i, k) for k in range(T)] for i in range(T)], float)
    nat = np.zeros((T, T), bool)
    for i in range(T):
        x = tx * T + i
        if not (X0 <= x <= X1):
            continue
        for k in range(T):
            if Tg.slot[i, k] or not np.all(isN[i, 50:, k]):
                continue
            z = TZ * T + k
            t = float(np.clip((z - Z_RAND) / 63.0, 0, 1))
            X_, Z_ = np.array([float(x)]), np.array([float(z)])
            n1 = ZN.ruis2(X_, Z_, 23, 77)[0]
            n2 = ZN.ruis2(X_, Z_, 9, 78)[0]
            s_ = t * t * (3 - 2 * t)
            r_ = ref[i] if ref[i] >= OG.ZEE else OG.ZEE
            basis = 63.3 * (1 - s_) + (r_ + 0.4) * s_
            venster = np.sin(np.pi * t) ** 0.7
            h = basis + venster * ((n1 - 0.42) * 4.5 + (n2 - 0.5) * 1.4)
            rim = min(1.0, (x - X0) / 24.0, (X1 - x) / 24.0)
            oud = top(i, k)
            h = oud + (h - oud) * max(0.0, rim) if oud >= 0 else h
            Hn[i, k] = int(np.floor(max(h, OG.ZEE)))
            nat[i, k] = True
    # pass 1b: near kept columns (a road, a camp, a palm, the tile parts outside the band) the dunes come down/up to their
    # ground over 6 blocks, so a road never ends up in a trench
    from scipy import ndimage
    vast_k = ~nat & (Hn >= 0)
    if vast_k.any():
        d, (ii, kk) = ndimage.distance_transform_edt(~vast_k, return_indices=True)
        hf = np.maximum(Hn[ii, kk], OG.ZEE)          # (a kept sea column pins at the water line, not at its floor)
        w = np.clip((d - 1) / 6.0, 0, 1)
        Hn = np.where(nat, np.maximum(np.floor(hf + (Hn - hf) * w), OG.ZEE), Hn)
    # pass 2: no closed hollows (priority flood: every natural column can be left at the level of its lowest rim, from the tile
    # edges and the fixed columns inwards), then no pits and no walls of 3+ (walkable dunes)
    import heapq
    gevuld = np.zeros((T, T), bool)
    hp = []
    for i in range(T):
        for k in range(T):
            if not nat[i, k] or i in (0, T - 1) or k in (0, T - 1):
                heapq.heappush(hp, (Hn[i, k], i, k))
                gevuld[i, k] = True
    while hp:
        h0, i, k = heapq.heappop(hp)
        for (a_, c_) in ((i + 1, k), (i - 1, k), (i, k + 1), (i, k - 1)):
            if 0 <= a_ < T and 0 <= c_ < T and not gevuld[a_, c_]:
                gevuld[a_, c_] = True
                if Hn[a_, c_] < h0:
                    Hn[a_, c_] = h0
                heapq.heappush(hp, (Hn[a_, c_], a_, c_))
    for _ in range(8):
        P = np.pad(Hn, 1, mode="edge")
        buren = np.stack([P[2:, 1:-1], P[:-2, 1:-1], P[1:-1, 2:], P[1:-1, :-2]])
        laag = buren.min(0)
        hoog = buren.max(0)
        Hn = np.where(nat & (laag >= Hn + 2), laag - 1, Hn)            # a pit: fill it
        Hn = np.where(nat & (hoog >= Hn + 3), hoog - 2, Hn)            # a step of 3+: ramp up
    n = 0
    for i in range(T):
        x = tx * T + i
        for k in range(T):
            if not nat[i, k]:
                continue
            z = TZ * T + k
            t = float(np.clip((z - Z_RAND) / 63.0, 0, 1))
            X_, Z_ = np.array([float(x)]), np.array([float(z)])
            t = float(np.clip((z - Z_RAND) / 63.0, 0, 1))
            X_, Z_ = np.array([float(x)]), np.array([float(z)])
            n1 = ZN.ruis2(X_, Z_, 23, 77)[0]
            n2 = ZN.ruis2(X_, Z_, 9, 78)[0]
            s_ = t * t * (3 - 2 * t)
            r_ = ref[i] if ref[i] >= OG.ZEE else OG.ZEE
            basis = 63.3 * (1 - s_) + (r_ + 0.4) * s_
            venster = np.sin(np.pi * t) ** 0.7
            h = basis + venster * ((n1 - 0.42) * 4.5 + (n2 - 0.5) * 1.4)
            h = int(Hn[i, k])
            y = 50
            vol[i, y:h - 2, k] = ZST
            vol[i, max(y, h - 2):h + 1, k] = ZAND
            gras = ZN.ruis2(X_, Z_, 13, 79)[0] > 0.5 + 0.25 * t     # grass patches, more of them near zone 7's green bank
            if gras:
                vol[i, max(y, h - 2):h, k] = AARDE
                vol[i, h, k] = GRASBLOK
            vol[i, h + 1:OG.HOOG, k] = -1
            hs = ZN.hash01(X_, Z_, 91)[0]
            if gras and hs < 0.14:
                vol[i, h + 1, k] = GRAS
            elif not gras and hs < 0.004:
                vol[i, h + 1, k] = STRUIK
            n += 1
    if n and not droog:
        Tg.schrijf(pad)
    return n


def main(droog=False):
    tot = 0
    for tx in range(X0 // T, X1 // T + 1):
        c = verwerk(tx, droog)
        print(f"naad7: t_{tx}_{TZ}: {c} kolommen land", flush=True)
        tot += c
    print(f"naad7: {tot} kolommen")


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true")
    main(ap.parse_args().droog)
