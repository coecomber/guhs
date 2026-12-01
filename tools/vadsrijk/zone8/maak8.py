"""Zone 8 "Het Ridderrijk": builds the whole land and writes tiles tx 71..90, tz -13..1.

    python tools/vadsrijk/zone8/maak8.py [--uit map] [--npz] [--geen-tegels] [--zonder beer,das,hert,zwaan,veld,groen]

One window (1280 x 250 x 960 cells, ~1.5 GB) in one process; run it alone. maak_kaart.py --zone 8 calls it, then runs the shared passes
(verbind, vrijpad). stapjes.py skips the zone's builders (they are made in half steps and checked by loopcheck8.py).
  plan8.land()   heights, water, roads         -> columns
  castles + field modules (their own files)    -> bouw()
  land_bouw / land_groen                       -> bridges, gate arch, lamps, sign posts, fields, trees, plants
  ankers8.json                                 -> poi8.py
"""
import argparse
import json
import os
import pickle
import sys
import time

import numpy as np
from scipy import ndimage

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
for _p in (os.path.join(HIER, "kit"), HIER, VR, os.path.join(VR, "vasteland"), os.path.join(VR, "stadsleven")):
    if _p not in sys.path:
        sys.path.append(_p)
import adapter as A  # noqa: E402
import plan8 as P8  # noqa: E402
import rvorm as F  # noqa: E402
import veld as V  # noqa: E402
import overgang8 as O8  # noqa: E402
import land_bouw as LB  # noqa: E402
import land_groen as LG  # noqa: E402
from adapter import Mix, hash3, vnoise, log  # noqa: E402

UIT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
CACHE = os.path.join(VR, "_cache")
ANKERS = os.path.join(HIER, "ankers8.json")
LIJSTEN = os.path.join(HIER, "lijsten8.json")
Y1, Y2 = 0, 250
ZANDMIX = Mix(("sand", 60), ("sandstone", 4), ("gravel", 12), ("smooth_sandstone", 3), seed=3, vlek=6)
BOSMIX = Mix(("grass_block[snowy=false]", 60), ("podzol[snowy=false]", 26), ("moss_block", 8), ("coarse_dirt", 6), seed=9, vlek=7)
GRASMIX = Mix(("grass_block[snowy=false]", 97), ("coarse_dirt", 2), ("moss_block", 1.4), seed=6, vlek=10)
ROTSMIX = Mix(("stone", 40), ("andesite", 26), ("tuff", 14), ("mossy_cobblestone", 8), ("gravel", 4), ("grass_block[snowy=false]", 10), seed=2, vlek=6)


def plan(opnieuw=True):
    pad = os.path.join(CACHE, "z8_plan.pkl")
    import hashlib
    h = hashlib.sha256()
    for f in sorted(os.listdir(HIER)):
        if f in ("plan8.py", "overgang8.py", "veld.py", "burcht_beer.py", "burcht_das.py", "burcht_hert.py", "buitenposten.py", "pension.py", "ruine.py", "driesprong.py", "zwaard.py", "vijfde_burcht.py"):
            h.update(open(os.path.join(HIER, f), "rb").read())
    sleutel = h.hexdigest()
    if os.path.exists(pad):
        s, p, by = pickle.load(open(pad, "rb"))
        if s == sleutel:
            P8.BP.Y.update(by)
            return p
    p = P8.land(log)
    os.makedirs(CACHE, exist_ok=True)
    pickle.dump((sleutel, p, dict(P8.BP.Y)), open(pad, "wb"), protocol=4)
    return p


def vul(W, P):
    import plan_vl as PL
    G = P.G
    X, Z = G.X, G.Z
    xi, zi = np.floor(X).astype(int), np.floor(Z).astype(int)
    top, half = P.top, P.half
    yi = top - 1
    opp = np.asarray(GRASMIX.ids(W, xi, yi, zi)).astype(np.uint16)
    onder = np.full(top.shape, W.id("dirt"), np.uint16)
    gh = ndimage.gaussian_filter(G.h, 1.0)
    woud = ((np.hypot((X - 4740) / 1.1, Z + 600) < 184 + 14 * vnoise(X, Z, 30, 12)) & (X > 4590 + 30 * vnoise(X, Z, 30, 13))) | (np.hypot((X - 5325) / 1.35, Z + 128) < 60 + 9 * vnoise(X, Z, 16, 15))
    b = np.asarray(BOSMIX.ids(W, xi, yi, zi))
    opp = np.where(woud, b, opp)
    # the mainland's own surface along the land edges (dithered), so nothing stops dead there
    vl = np.array([W.id(q) for q in PL.OPP], np.uint16)[P.basis["opp"]]
    rand = np.minimum(np.minimum(X - P8.X1, P8.X2 - X), Z - P8.Z1)
    west = (X - P8.X1) < np.minimum(P8.X2 - X, Z - P8.Z1)
    meng = P8.A.glad(0, 46, rand + 16 * vnoise(X, Z, 24, 31))
    meng = np.where(west & (Z - P8.Z1 > 40), 1, meng)                    # (the strip is ours too)
    opp = np.where(hash3(X, 0 * X, Z, 32) > meng, vl, opp)
    O = np.array([W.id(q) for q in O8.OPP], np.uint16)
    st = P.strook
    m = (st > 0) & (hash3(X, 0 * X, Z, 33) <= meng)
    opp = np.where(m, O[O8.blok(X, Z, st)], opp)
    onder = np.where(m & (st == 1), W.id("guhs:rozenzandsteen"), onder)
    mt = G.mat
    zand = mt == P8.ZAND
    z_ = np.asarray(ZANDMIX.ids(W, xi, yi, zi))
    opp = np.where(zand, z_, opp)
    onder = np.where(zand, W.id("sand"), onder)
    zee = (P.zeeaf < 0) & (P.basis["soort"] == 1)
    opp = np.where(zee & ~P8.BEERVAK(X, Z), vl, opp)
    opp = np.where((mt == P8.AKKER) | (mt == P8.AKKER2), W.id("farmland[moisture=7]"), opp)
    opp = np.where(mt == P8.MODDER, W.id("mud"), opp)
    for k, (mat, pl) in V.MAT.items():
        q = mt == k
        if q.any():
            opp[q] = np.asarray(W.matid(F.ROTS if mat == "rots" else mat, xi[q], yi[q], zi[q]))
    gx, gz = np.gradient(gh)
    steil = np.maximum(np.abs(gx), np.abs(gz))
    rots = ((steil > 1.25 + .3 * vnoise(X, Z, 9, 33)) & np.isin(mt, (0, P8.ZAND)) & ~(G.water > 0)) | (P.rots & (steil > .9))
    r_ = np.asarray(ROTSMIX.ids(W, xi, yi, zi))
    opp = np.where(rots, r_, opp)
    onder = np.where(rots, W.id("stone"), onder)
    P.rotsveld = rots
    W.vul_kolommen(top, G.water > 0, opp_ids=opp.astype(np.uint16), onder_ids=onder.astype(np.uint16))
    ii, kk = np.nonzero(half & ~(G.water > 0))
    for k, (mat, pl) in V.MAT.items():
        if pl:
            q = mt[ii, kk] == k
            W.v[ii[q], top[ii, kk][q] - W.o[1], kk[q]] = W.id(pl)


def nl_plekken(W, P):
    """The mainland's own spots inside the box (campfires with their logs): block by block as niemandsland_vl makes them."""
    import niemandsland_vl as NL
    n = 0
    for (tx, tz), (bl, be) in NL.bouwsels().items():
        if not (P8.TX0 <= tx <= P8.TX1 and P8.TZ0 <= tz <= P8.TZ1):
            continue
        for i, y, k, st in bl:
            x, z = tx * 64 + i, tz * 64 + k
            if min(np.hypot(x - 4566, z + 622), np.hypot(x - 5568, z + 816)) < 7:
                W.zet(x, y, z, None if st == "minecraft:air" else st)
                n += 1
    return n


def bouw(P, zonder=(), klok=True):
    import burcht_beer
    import burcht_das
    import burcht_hert
    import burcht_zwaan
    t0 = time.time()

    def stap(n):
        log("%5.0f s %s" % (time.time() - t0, n))
    W = A.Venster(P8.X1, P8.Z1, P8.X2, P8.Z2, Y1, Y2)
    vul(W, P)
    W.spoor()
    stap("kolommen")
    if "beer" not in zonder:
        burcht_beer.bouw(W)
        stap("beer")
    if "das" not in zonder:
        burcht_das.bouw(W)
        stap("das")
    if "hert" not in zonder:
        burcht_hert.bouw(W, 4740, 80, -600)
        stap("hert")
    if "zwaan" not in zonder:
        burcht_zwaan.bouw(W, 5560, 62, -670)
        stap("zwaan")
    if "veld" not in zonder:
        for m in V.modules():
            m.bouw(W, *m.PLEK) if isinstance(m.PLEK, tuple) else m.bouw(W)
            stap(m.__name__)
            if m.__name__ == "ruine":
                try:                                                      # slice kerker: the dungeon under the ruin
                    import kroonkerker
                    kroonkerker.bouw(W)
                    stap("kroonkerker")
                except ImportError:
                    log("kroonkerker.py is er niet (slice kerker): de grond onder de ruine blijft dicht")
    LB.bruggen(W, P, P8.BRUG, P8.BRUG_N)
    LB.poortboog(W, P)
    LB.modder(W, P, P8.MODDER)
    y = LB.uitkijk(W, P8.VALK[0], P8.VALK[1], (1, .2))
    W.anker("z8_valkenklif", P8.VALK[0], y, P8.VALK[1], 270, "viewpoint on all four castles")
    y = LB.uitkijk(W, P8.GRENS[0], P8.GRENS[1], (-.5, 1))
    W.anker("z8_grensheuvel", P8.GRENS[0], y, P8.GRENS[1], 0, "De Grensheuvel, viewpoint")
    y = LB.kampvuur(W, P8.GRENS[0] - 11, P8.GRENS[1] + 3)
    W.anker("z8_kampvuur_grensheuvel", P8.GRENS[0] - 11, y, P8.GRENS[1] + 3, 0, "campfire")
    n = nl_plekken(W, P)
    stap("%d blokken van het niemandsland" % n)
    # the campfires of the castles and the village, the return portal
    for k in ("kampvuur_z8_hert", "kampvuur_z8_zwaan", "z8_kampvuur_beer", "anker_z8_kampvuur_driesprong"):
        if k in W.ankers:
            x, y, z = W.ankers[k]["p"]
            if not W.get(x, y, z).startswith("minecraft:campfire"):
                W.zet(x, y, z, LB.VUUR)
    for q in ((5466, 68, -331), (5466, 68, -332)):                        # the half step from the toll road down to the Tolhuisje's door
        W.zet(*q, "mud_brick_slab[type=bottom,waterlogged=false]", keep=True)
    for i, st in enumerate(W.pal):                                        # a campfire beside a tent on a slope: down onto the ground
        if st.startswith("minecraft:campfire"):
            for (a_, b_, c_) in np.argwhere(W.v == i):
                q = b_
                while q > 1 and W.v[a_, q - 1, c_] == 0 and b_ - q < 4:
                    q -= 1
                if q < b_ and W.v[a_, q - 1, c_]:
                    W.v[a_, b_, c_], W.v[a_, q, c_] = 0, i
                    log("kampvuur gezakt", a_ + W.o[0], q + W.o[1], c_ + W.o[2])
    LB.vaandelplekken(W)
    LB.herbergborden(W, log)
    LB.haken(W, log)
    LB.vanen(W, P)
    LB.wegwijzers(W, P)
    bezet = W._raak[0].any(axis=1)
    stap("%d lantaarns" % LB.lampen(W, P, bezet))
    y = LB.mand(W, 5350, -105)
    W.anker("z8_jachtbos_mand", 5349, LB.grond(W, 5349, -108), -108, 0, "the picnic basket (block 5350, -105)")
    bezet = W._raak[0].any(axis=1)
    P.bezet = bezet
    if "groen" not in zonder:
        LG.alles(W, P, bezet, log)
        stap("groen")
    weggras(W, P)
    npcgras(W)
    stap("klaar")
    return W


PLANT = ("short_grass", "tall_grass", "fern", "tulip", "poppy", "dandelion", "daisy", "allium", "cornflower", "bluet", "mushroom", "lily_of", "dead_bush")


def npc_plekken():
    import re
    p = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone8", "verhaal", "Z8VerhaalPlekken.java")
    return [tuple(int(v) for v in m) for m in re.findall(r'entry\("npc:\w+", new BlockPos\((-?\d+), (-?\d+), (-?\d+)', open(p, encoding="utf-8").read())]


def npcgras(W):
    """No plant in the nine cells round an npc's feet (a click must reach him)."""
    for (x, y, z) in npc_plekken():
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                s = W.get(x + dx, y, z + dz).split("[")[0]
                if any(q in s for q in PLANT) and "potted" not in s and not s.endswith("_block"):
                    W.zet(x + dx, y, z + dz, None)


def weggras(W, P):
    """Nothing but air over a road cell for 3 blocks (leaves and plants of a builder next to it)."""
    ii, kk = np.nonzero(P.wegc & (P.G.mat == 3))
    for dy in range(0, 4):
        j = P.top[ii, kk] + dy - W.o[1] + (P.half[ii, kk] & (dy == 0))
        v = W.v[ii, j, kk]
        blad = np.array(["leaves" in s or "bladeren" in s or "short_grass" in s or s.endswith(":fern") for s in W.pal])
        q = blad[v]
        W.v[ii[q], j[q], kk[q]] = 0


def tegels():
    return [(tx, tz) for tx in range(P8.TX0, P8.TX1 + 1) for tz in range(P8.TZ0, P8.TZ1 + 1)]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--uit", default=UIT)
    ap.add_argument("--npz", action="store_true")
    ap.add_argument("--geen-tegels", action="store_true")
    ap.add_argument("--zonder", default="")
    ap.add_argument("--alleen", default=None)
    a = ap.parse_args()
    slot(True)
    try:
        _main(a)
    finally:
        slot(False)


SLOT = os.path.abspath(os.path.join(ROOT, "..", "guhs_vw_tools", "tegels.lock"))


def slot(pak):
    """The machine-wide lock of the heavy tile generators (guhs_vw_tools/tegels.lock)."""
    if not os.path.isdir(os.path.dirname(SLOT)):
        return
    if pak:
        while os.path.exists(SLOT):
            print("wacht op tegels.lock:", open(SLOT, errors="replace").read().strip(), flush=True)
            time.sleep(20)
        open(SLOT, "w").write("zone8 maak8 %d" % os.getpid())
    elif os.path.exists(SLOT) and "zone8 maak8 %d" % os.getpid() in open(SLOT, errors="replace").read():
        os.remove(SLOT)


def _main(a):
    P = plan()
    W = bouw(P, set(a.zonder.split(",")))
    SW = O8.venster()[0]
    W.ankers.update(SW.ankers)
    with open(ANKERS, "w", encoding="utf-8", newline="") as f:
        json.dump({k: [[int(q) for q in v["p"]], v["yaw"], v["wat"]] for k, v in sorted(W.ankers.items())}, f, ensure_ascii=False, indent=0)
    d = A.lijsten(W)
    d.pop("ankers")
    with open(LIJSTEN, "w", encoding="utf-8", newline="") as f:
        json.dump(d, f, ensure_ascii=False, default=lambda q: q.item() if hasattr(q, "item") else str(q))
    if a.npz:
        np.savez(os.path.join(CACHE, "z8_wereld.npz"), v=W.v, pal=np.array(W.pal), o=np.array(W.o), raak=np.packbits(W._raak[0], axis=1))
        log("npz")
    if not a.geen_tegels:
        W._raak[0] = None
        A.maak_tegels(W, a.uit, tegels=tegels(), na=False)
        if a.uit == UIT:                                                  # the return portals of the six safe towns (same pass as every zone)
            import terugportalen
            for s in ("driesprong", "hertenburcht", "zwanenburcht", "berenburcht", "dassenburcht", "toernooiveld"):
                terugportalen.main(["--stad", "z8_" + s])
        if os.environ.get("GUHS_VERBIND_LATER") != "1":
            import verbind
            import vrijpad
            verbind.naloop(tegels(), a.uit, praat=False, werkers=2)
            if a.uit == UIT:
                vrijpad.naloop(tegels())
                verbind.naloop(tegels(), a.uit, praat=False, werkers=2)


if __name__ == "__main__":
    main()
