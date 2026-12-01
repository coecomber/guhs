"""Het Grote Vasteland (1.11, test client 2): writes the placeholder mainland tiles (64x320x64, LEESMIJ_BOUWREGELS).

Only tiles OUTSIDE every zone box (zone 6/7 keep their own tiles; meng_vl.py blends their outer rings into this land).
Ground, rivers, the paradise ring (+ tunnels, pass, basin, lake), the Keizer wall, roads (graded: every rise a half step),
bridges, a few trees/flowers, the zone marker signs. Streams one tile at a time (memory) and takes the shared tile lock
guhs_vw_tools/tegels.lock while it writes.

Run from the project root:  python tools/vadsrijk/vasteland/maak_vl.py [--alleen tx,tz;...] [--geen-slot] [--opnieuw]
  (--opnieuw: rebuild the coarse/road caches first). Prints the tiles it wrote; writes _cache/vasteland_tegels.json
  (the list + the tiles that hold connecting blocks, for the verbind/vrijpad passes) and _cache/vasteland_plekken.json.
"""
import argparse
import json
import math
import os
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
sys.path.insert(0, VR)
sys.path.insert(0, os.path.join(VR, "wereld"))
import blokken as B  # noqa: E402
import nbtsnel  # noqa: E402
import niemandsland_vl as NL  # noqa: E402
import plan_vl as PL  # noqa: E402
import zeenaad as ZN  # noqa: E402
PP = PL.piep_plan()                                         # [116-piep] Het Piep Paradijs (tools/vadsrijk/piep)
import pp_bouw as PB  # noqa: E402
sys.path.append(os.path.join(VR, "zone8"))
import overgang8 as O8  # noqa: E402  [z8] the strip towards Het Ridderrijk (x 4330..4543): surface, plants, the Karavaanhof

ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
UIT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
SLOT = r"C:\Users\Juiced\Documents\MineScapeStory\guhs_vw_tools\tegels.lock"
T, HOOG, ZEE = 64, 320, 62
LANG = "vadsrijk.vasteland.bord."


class Pal:
    def __init__(self):
        self.p = B.Palet()

    def __call__(self, s):
        return self.p.id(s)


P = Pal()
AIR = 0
WATER = P("minecraft:water")
STEEN = P("minecraft:stone")
DEEPSLATE = P("minecraft:deepslate")
ROTS = [P("minecraft:stone"), P("minecraft:andesite"), P("minecraft:tuff"), P("minecraft:calcite")]
OPP_ID = np.array([P(n) for n in PL.OPP], np.uint16)
ONDER_ID = np.array([P(PL.ONDER[n.split(":")[1]]) for n in PL.OPP], np.uint16)
MUUR = [P("minecraft:deepslate_bricks")] * 6 + [P("minecraft:cracked_deepslate_bricks"), P("minecraft:cracked_deepslate_bricks"),
                                                  P("minecraft:polished_blackstone_bricks"), P("minecraft:polished_blackstone_bricks"),
                                                  P("minecraft:deepslate_tiles"), P("minecraft:tuff_bricks")]
MUUR = np.array(MUUR, np.uint16)
MUUR_TOP = P("minecraft:polished_deepslate")
KANTEEL = P("minecraft:polished_blackstone_bricks")
TRALIES = P("minecraft:iron_bars")
POORTHOUT = P("minecraft:dark_oak_planks")
POORTBOOG = P("minecraft:chiseled_deepslate")
PAD = P("minecraft:dirt_path")
GROF = P("minecraft:coarse_dirt")
KEI = [P("minecraft:cobblestone"), P("minecraft:mossy_cobblestone")]
STB = [P("minecraft:stone_bricks"), P("minecraft:stone_bricks"), P("minecraft:mossy_stone_bricks"), P("minecraft:cracked_stone_bricks")]
SLAB = {0: P("minecraft:mud_brick_slab[type=bottom]"), 1: P("minecraft:stone_brick_slab[type=bottom]"),
        2: P("minecraft:cobblestone_slab[type=bottom]"), "brug": P("minecraft:spruce_slab[type=bottom]"),
        "hoofd": P("minecraft:stone_brick_slab[type=bottom]"), 3: P("minecraft:mossy_cobblestone_slab[type=bottom]"),
        4: P("minecraft:smooth_sandstone_slab[type=bottom]")}
TRAP = {0: "minecraft:mud_brick_stairs", 1: "minecraft:stone_brick_stairs", 2: "minecraft:cobblestone_stairs",
        "brug": "minecraft:spruce_stairs", "hoofd": "minecraft:stone_brick_stairs", 3: "minecraft:mossy_cobblestone_stairs",
        4: "minecraft:smooth_sandstone_stairs"}
# [113-land] road surfaces: the Zijdeland stretch in zone 6's style, the hidden paradise trails (faint trail -> stepping stones
# -> a mossy stone-brick mouth apron), the goat path of the pass
ZANDVLOER = P("minecraft:smooth_sandstone")
ZANDRAND = P("guhs:rozenzandsteen")
STAPSTEEN = [P("minecraft:mossy_cobblestone"), P("minecraft:cobblestone"), P("minecraft:stone"), P("minecraft:mossy_stone_bricks")]
SCHORT = [P("minecraft:mossy_stone_bricks"), P("minecraft:stone_bricks"), P("minecraft:mossy_stone_bricks"),
          P("minecraft:cracked_stone_bricks")]
GEITENPAD = [P("minecraft:coarse_dirt"), P("minecraft:gravel"), P("minecraft:stone"), P("minecraft:andesite")]
ZIJDE_TOT, ZIJDE_FADE = 110, 60       # the Zijdeland road style up to this many blocks from zone 6's box, then fading out
STAP_TOT, VAAG_TOT = 68, 200          # outside a paradise mouth: apron (< 8), stepping stones (< 68), faint trail beyond
DEK = P("minecraft:spruce_planks")
DEK_HOOFD = P("minecraft:stone_bricks")
LEUNING = P("minecraft:spruce_fence")
LEUNING_HOOFD = P("minecraft:stone_brick_wall")
PIJLER = P("minecraft:spruce_log")
PIJLER_HOOFD = P("minecraft:stone_bricks")
LICHT = P("minecraft:sea_lantern")
TUNNELWAND = P("minecraft:stone_brick_wall")
PALEN = {"": (P("minecraft:mossy_stone_bricks"), P("minecraft:chiseled_stone_bricks"), "minecraft:oak_sign"),
         "K": (P("minecraft:polished_blackstone_bricks"), P("minecraft:chiseled_polished_blackstone"), "minecraft:dark_oak_sign")}
GRAS = P("minecraft:short_grass")
DOOD = P("minecraft:dead_bush")
BLOEMEN = {
    0: [P("minecraft:poppy"), P("minecraft:dandelion"), P("minecraft:oxeye_daisy")],
    1: [P("minecraft:dandelion"), P("minecraft:dandelion"), P("minecraft:poppy")],
    2: [P("minecraft:cornflower"), P("minecraft:blue_orchid"), P("minecraft:cornflower")],
    3: [P("minecraft:allium"), P("minecraft:allium"), P("minecraft:azure_bluet")],
    4: [P("minecraft:oxeye_daisy"), P("minecraft:white_tulip"), P("minecraft:oxeye_daisy")],
    9: [P("minecraft:pink_tulip"), P("minecraft:allium"), P("minecraft:azure_bluet"), P("minecraft:oxeye_daisy"),
        P("minecraft:cornflower"), P("minecraft:lily_of_the_valley"), P("minecraft:pink_petals[facing=north,flower_amount=4]"),
        P("minecraft:pink_petals[facing=east,flower_amount=3]"), P("minecraft:white_tulip")],
}
BOOM = {
    "eik": (P("minecraft:oak_log[axis=y]"), P("minecraft:oak_leaves")),
    "berk": (P("minecraft:birch_log[axis=y]"), P("minecraft:birch_leaves")),
    "spar": (P("minecraft:spruce_log[axis=y]"), P("minecraft:spruce_leaves")),
    "kers": (P("minecraft:cherry_log[axis=y]"), P("minecraft:cherry_leaves")),
}
BEPLANTBAAR = {int(OPP_ID[PL.O[k]]) for k in ("grass_block", "podzol", "moss_block", "mycelium")}
VERBINDEND = {LEUNING, LEUNING_HOOFD, TUNNELWAND, TRALIES}


def niet_opaak_ids():
    return {AIR, WATER, PAD} | set(SLAB.values()) | VERBINDEND


def bouw(tx, tz, borden):
    x0, z0 = tx * T, tz * T
    xs = np.arange(x0 - 1, x0 + T + 1, dtype=np.float64)
    zs = np.arange(z0 - 1, z0 + T + 1, dtype=np.float64)
    X, Z = np.meshgrid(xs, zs, indexing="ij")        # [i, k] = (x, z), halo 1
    c = PL.kolom(X, Z)
    PL.naad_toepassen(X, Z, c)          # [113-land] land next to a zone box eases onto the zone tile's real edge height
    n = T + 2
    h = c["h"]
    w = c["w"]
    soort = c["soort"]
    zone = c["zone"]
    y = np.arange(HOOG, dtype=np.int32)[None, :, None]
    H3 = h[:, None, :]
    # ---- the bulk: deep fill, sub-surface, top, water, carves ----------------------------------------------------------
    deep = np.where(zone == 5, DEEPSLATE, STEEN).astype(np.uint16)
    vol = np.where(y <= H3, deep[:, None, :], AIR).astype(np.uint16)
    rotsig = np.isin(soort, (4, 8, 10))
    if rotsig.any():
        band = (np.floor_divide(y + np.floor(3 * np.sin(y * 0.2 + X[:, None, :] * 0.05)).astype(np.int32), 3)
                + (ZN.hash01(X, Z, 47) * 1.5).astype(np.int32)[:, None, :]) % 4
        rv = np.array(ROTS, np.uint16)[band]
        vol = np.where(rotsig[:, None, :] & (y <= H3), rv, vol)
        del band, rv
    opp = OPP_ID[c["opp"]]
    onder = ONDER_ID[c["opp"]]
    opp, onder = O8.kolom(X, Z, c, opp, onder, P)           # [z8]
    land = ~np.isin(soort, (4, 5, 8, 10))
    vol = np.where(land[:, None, :] & (y < H3) & (y >= H3 - 3), onder[:, None, :], vol)
    vol = np.where((y == H3) & ~np.isin(soort, (5,))[:, None, :], opp[:, None, :], vol)
    muur = soort == 5
    if muur.any():
        mi = (ZN.hash01(X[:, None, :] + y * 7, Z[:, None, :] - y * 3, 49) * len(MUUR)).astype(np.int32)
        vol = np.where(muur[:, None, :] & (y < H3), MUUR[mi], vol)
        vol = np.where(muur[:, None, :] & (y == H3), MUUR_TOP, vol)
        del mi
    vol = np.where((y > H3) & (y <= w[:, None, :]), WATER, vol)
    cb = c["cul_bed"][:, None, :]        # [113-land] the culvert under the solid ring: water from its bed up to the sea level
    vol = np.where((cb >= 0) & (y > cb) & (y <= ZEE), WATER, vol)
    c0, c1 = c["carve0"][:, None, :], c["carve1"][:, None, :]
    vol = np.where((y >= c0) & (y <= c1) & (c0 >= 0), AIR, vol)
    # road surfaces (before hollowing: the block under a path stays)
    weg = c["weg"]
    W = PL.wegen()
    ii = c["weg_i"]
    hp = c["weg_hp"]
    kind = c["weg_kind"]
    s_along = W["s"][ii]
    brugs = W["brug"][ii]
    hoofd = W["hoofdbrug"][ii]
    d = c["weg_d"]
    hw = c["weg_hw"]
    opland = weg & np.isin(soort, (6, 9))
    tunnel = soort == 8
    brug = soort == 7
    brugrand = (~weg) & brugs & (d < hw + 1.7) & np.isin(soort, (2, 3)) & ~(c["rid"] == -1)
    dek = brug | brugrand
    wegtop, wegmat = wegdek(X, Z, c, W, opland)
    I, K = np.nonzero(opland)
    vol[I, hp[I, K], K] = wegtop[I, K]
    I, K = np.nonzero(tunnel)
    vol[I, hp[I, K], K] = np.array(STB)[(ZN.hash01(X[I, K], Z[I, K], 52) * 4).astype(int)]
    vol[I, hp[I, K] + PL.TUNNEL_HOOG + 1, K] = np.array(STB)[(ZN.hash01(X[I, K], Z[I, K], 53) * 4).astype(int)]
    cul = soort == 10
    I, K = np.nonzero(cul)
    vol[I, np.minimum(hp[I, K] + PL.TUNNEL_HOOG + 1, HOOG - 1), K] = STB[0]
    I, K = np.nonzero(dek)
    vol[I, hp[I, K], K] = np.where(hoofd[I, K], DEK_HOOFD, DEK)
    # piers every 8 blocks along the bridge
    pier = dek & (np.mod(s_along, 8) < 1.0)
    for i, k in zip(*np.nonzero(pier)):
        vol[i, h[i, k] + 1:hp[i, k], k] = PIJLER_HOOFD if hoofd[i, k] else PIJLER
    # tunnel walls (lined) where the carved space meets the rock
    holte = (c["carve0"] >= 0)
    rond = np.zeros_like(holte)
    rond[1:] |= holte[:-1]
    rond[:-1] |= holte[1:]
    rond[:, 1:] |= holte[:, :-1]
    rond[:, :-1] |= holte[:, 1:]
    wand = rond & ~holte & rotsig
    for i, k in zip(*np.nonzero(wand)):
        ref = hp[i, k]
        for yy in range(ref + 1, min(ref + PL.TUNNEL_HOOG + 2, h[i, k] + 1)):
            vol[i, yy, k] = STB[int(ZN.hash01(X[i, k] + yy, Z[i, k], 54) * 4)]
    azalea = PP.kleur(vol, X, Z, c, P)          # [116-piep] Het Piep Paradijs: surface + the mossy ledge rock
    # ---- hollowing (6-neighbour, with the halo; air/water/paths/slabs are not opaque) -----------------------------------
    nop = np.zeros(len(P.p.lijst) + 64, bool)
    nop[list(niet_opaak_ids()) + list(azalea)] = True
    op = ~nop[vol]
    # [113-land] a halo column inside a zone box is that zone's OWN tile (its real ground can be lower than my plan): never
    # count it as a closed wall, so the mainland edge column keeps its side faces (no look into a hollow, 3776,-1152)
    op &= ~PL.in_zonedoos(X, Z)[:, None, :]
    binnen = op[1:-1, :, 1:-1].copy()
    binnen &= op[:-2, :, 1:-1] & op[2:, :, 1:-1] & op[1:-1, :, :-2] & op[1:-1, :, 2:]
    binnen[:, 1:, :] &= op[1:-1, :-1, 1:-1]
    binnen[:, :-1, :] &= op[1:-1, 1:, 1:-1]
    binnen[:, -1, :] = False
    del op
    v = vol[1:-1, :, 1:-1].copy()
    v[binnen] = AIR
    del binnen, vol
    # ---- details on the inner tile -------------------------------------------------------------------------------------
    sl = (slice(1, -1), slice(1, -1))
    ci = {k: (a[sl] if isinstance(a, np.ndarray) and a.shape == (n, n) else a) for k, a in c.items()}
    Xi, Zi = X[sl], Z[sl]
    extra = {}
    verbindt = False
    # half steps (user rule: run over it, never jump): every rise of 1 on a built route gets a bottom slab on the lower cell;
    # where two rises follow each other (a bend, a junction) both cells get stairs going up instead
    route = weg | dek
    RICHT = ((1, 0, "east"), (-1, 0, "west"), (0, 1, "south"), (0, -1, "north"))

    BUUR8 = ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (1, -1), (-1, 1), (-1, -1))

    def buur(i, k, dh, acht=True):
        for di, dk in (BUUR8 if acht else BUUR8[:4]):
            a_, b_ = i + di, k + dk
            if 0 <= a_ < n and 0 <= b_ < n and route[a_, b_] and hp[a_, b_] == hp[i, k] + dh:
                return di, dk
        return None

    def omhoog_c(i, k):
        for di, dk, f in RICHT:
            a_, b_ = i + di, k + dk
            if 0 <= a_ < n and 0 <= b_ < n and route[a_, b_] and hp[a_, b_] == hp[i, k] + 1:
                return di, dk, f
        return None
    platen = {}
    for i in range(1, n - 1):
        for k in range(1, n - 1):
            if not route[i, k] or buur(i, k, 1) is None:      # (8 neighbours: a diagonal walk also meets the half step)
                continue
            r = hp[i, k]
            o = omhoog_c(i, k)
            trap = o is not None and (buur(i, k, -1) is not None or buur(i + o[0], k + o[1], 1) is not None)
            if dek[i, k]:
                mat = "hoofd" if hoofd[i, k] else "brug"
            elif tunnel[i, k]:
                mat = 1
            else:
                mat = int(wegmat[i, k])
            s = P(f"{TRAP[mat]}[facing={o[2]},half=bottom,shape=straight]") if trap else SLAB[mat]
            if v[i - 1, r + 1, k - 1] == AIR:
                v[i - 1, r + 1, k - 1] = s
                platen[(i, k)] = (r + 1, mat, trap)
                if v[i - 1, r, k - 1] == PAD:
                    v[i - 1, r, k - 1] = GROF
    # [113-land] a slab one block below a neighbouring slab (in a bend two rises meet diagonally: B->Keizer 5978,-2473) becomes
    # a stair facing that neighbour, so it is half + half again (the old hand fix, now in the generator)
    def kant(di, dk):
        return "east" if abs(di) >= abs(dk) and di > 0 else "west" if abs(di) >= abs(dk) else "south" if dk > 0 else "north"
    for (i, k), (lv, mat, is_trap) in list(platen.items()):
        if is_trap:
            continue
        for di, dk in BUUR8:
            q = platen.get((i + di, k + dk))
            if q is not None and q[0] == lv + 1:              # a slab one below the next one: a stair up towards it
                v[i - 1, lv, k - 1] = P(f"{TRAP[mat]}[facing={kant(di, dk)},half=bottom,shape=straight]")
                platen[(i, k)] = (lv, mat, True)
                break
    for (i, k), (lv, mat, is_trap) in list(platen.items()):
        if is_trap:
            continue
        for di, dk in BUUR8:
            q = platen.get((i + di, k + dk))
            if q is not None and q[0] == lv - 1 and q[2] and di and dk:   # a slab diagonally above a stair: a stair too
                v[i - 1, lv, k - 1] = P(f"{TRAP[mat]}[facing={kant(-di, -dk)},half=bottom,shape=straight]")
                break
    # bridge railings, tunnel rails along the culvert, lights
    for i in range(1, n - 1):
        for k in range(1, n - 1):
            if brugrand[i, k] and not weg[i, k]:
                v[i - 1, hp[i, k] + 1, k - 1] = LEUNING_HOOFD if hoofd[i, k] else LEUNING
                verbindt = True
            if tunnel[i, k] and (cul[i + 1, k] or cul[i - 1, k] or cul[i, k + 1] or cul[i, k - 1]):
                if v[i - 1, hp[i, k] + 1, k - 1] == AIR:
                    v[i - 1, hp[i, k] + 1, k - 1] = TUNNELWAND
                    verbindt = True
            if tunnel[i, k] and d[i, k] < 0.7 and np.mod(s_along[i, k], 8) < 1.0:
                v[i - 1, hp[i, k] + PL.TUNNEL_HOOG + 1, k - 1] = LICHT
    # the Keizer wall: battlements on the outer face, towers, closed gates
    if muur.any():
        verbindt = keizer_details(v, ci, Xi, Zi) or verbindt
    # plants + trees on open ground (not on the spot pads: they get their own garden)
    ci["weg"] = ci["weg"] | NL.vlak_masker(Xi, Zi)
    if "piep" in ci:                            # [116-piep] the Paradise has its own trees and plants (pp_bouw)
        ci["weg"] = ci["weg"] | (ci["piep"] > 0)
    ci["weg"] = ci["weg"] | O8.masker(Xi, Zi)   # [z8] the strip has its own trees and plants (overgang8)
    planten(v, ci, Xi, Zi)
    spoor_gras(v, ci, Xi, Zi, wegmat[1:-1, 1:-1], opland[1:-1, 1:-1])
    # [113-land] the no-man's-land: spots, lamp posts, paradise entrances (niemandsland_vl; world-coordinate block map)
    verbindt = NL.plak(tx, tz, v, extra, P) or verbindt
    verbindt = PB.plak(tx, tz, v, extra, P) or verbindt      # [116-piep] the Paradise: path slabs, bridges, houses, trees, plants
    verbindt = O8.plak(tx, tz, v, extra, P) or verbindt      # [z8] the strip towards Het Ridderrijk
    # marker signs
    for key, bx, bz, dx, dz in borden:
        i, k = int(math.floor(bx)) - x0, int(math.floor(bz)) - z0
        if not (1 <= i < T - 1 and 1 <= k < T - 1):
            continue
        if ci["soort"][i, k] != 0 or ci["w"][i, k] >= 0 or ci["weg"][i, k]:
            continue
        g = int(ci["h"][i, k])
        paal, kop, bord = PALEN["K" if key == "K" else ""]
        if np.any(v[i, g + 1:g + 5, k] != AIR):
            continue
        v[i, g + 1, k] = paal
        v[i, g + 2, k] = kop
        rot = int(round(math.atan2(-dx, dz) / (math.pi / 8))) % 16
        v[i, g + 3, k] = P(f"{bord}[rotation={rot}]")
        regels = PL.BORDEN[key]
        msgs = [{"translate": f"{LANG}{key.lower()}.{j + 1}", "fallback": t} if t else {"text": ""} for j, t in enumerate(regels)]
        kant = {"messages": msgs, "color": "black", "has_glowing_text": key in ("K", "P"),}
        leeg = {"messages": [{"text": ""}] * 4, "color": "black", "has_glowing_text": False}
        extra[(i, g + 3, k)] = {"id": "minecraft:sign", "is_waxed": True, "front_text": kant, "back_text": leeg}
    return v, extra, verbindt


def wegdek(X, Z, c, W, opland):
    """[113-land] The top block of every road column on land + its step material (SLAB/TRAP key):
      * Zijdeland stretch (near zone 6): smooth sandstone with rose-sandstone edges (zone 6's roads), fading into the dirt path;
      * the paradise trails (tunnel roads outside the rock): a mossy stone-brick apron at both mouths, then (outside) stepping
        stones in the grass for STAP_TOT blocks, then a faint trail (dirt path patches, coarse dirt, grass);
      * the pass outside the ring: a goat path (coarse dirt / gravel / rock), cobblestone ledges as steps; KEI in the notch;
      * everything else: the dirt path (mud-brick steps)."""
    kind = c["weg_kind"]
    d, hw = c["weg_d"], c["weg_hw"]
    s_along = W["s"][c["weg_i"]]
    hs = ZN.hash01(X, Z, 51)
    hs2 = ZN.hash01(X, Z, 57)
    natuur = OPP_ID[c["opp"]]
    top = np.full(X.shape, PAD, np.uint16)
    mat = np.zeros(X.shape, np.int8)
    # Zijdeland
    x0, z0, x1, z1 = PL.Z6
    dz6 = np.hypot(np.maximum(np.maximum(x0 - X, X - x1), 0), np.maximum(np.maximum(z0 - Z, Z - z1), 0))
    zijde = (kind == 0) & (hs2 >= np.clip((dz6 - ZIJDE_TOT) / ZIJDE_FADE, 0, 1))
    top = np.where(zijde, np.where(d < hw - 0.6, ZANDVLOER, ZANDRAND), top)
    mat = np.where(zijde, 4, mat)
    # the pass: KEI in the ring band, a goat path outside
    rr, ri, ro = c["rr"], c["ri"], c["ro"]
    band = (rr > ri - 8) & (rr < ro + 8)
    pas = kind == 2
    top = np.where(pas & band, np.array(KEI)[(hs * 2).astype(int)], top)
    top = np.where(pas & ~band, np.array(GEITENPAD)[(hs * len(GEITENPAD)).astype(int)], top)
    mat = np.where(pas, 2, mat)
    # the tunnel trails
    tun = kind == 1
    u_uit, u_in = rr - ro, ri - rr
    schort = tun & (((u_uit > -3) & (u_uit <= 8)) | ((u_in > -3) & (u_in <= 8)))
    stap = tun & ~schort & (u_uit > 8) & (u_uit <= STAP_TOT)
    vaag = tun & ~schort & ~stap
    steen = stap & (np.mod(s_along + hs * 0.7, 2.7) < 1.25) & (d < 0.75 + 0.6 * hs2)
    vaagpad = vaag & (hs < np.where(u_uit > 0, np.clip(0.25 + (u_uit - STAP_TOT) / VAAG_TOT, 0.25, 0.6), 0.6))
    vaaggrof = vaag & ~vaagpad & (hs < 0.75)
    top = np.where(tun, natuur, top)
    top = np.where(schort, np.array(SCHORT)[(hs * len(SCHORT)).astype(int)], top)
    top = np.where(steen, np.array(STAPSTEEN)[(hs2 * len(STAPSTEEN)).astype(int)], top)
    top = np.where(vaagpad, PAD, top)
    top = np.where(vaaggrof, GROF, top)
    mat = np.where(tun, np.where(schort, 1, 3), mat)
    return top, mat


def spoor_gras(v, c, X, Z, wegmat, opland):
    """[113-land] A few grass tufts and flowers between the stepping stones / on the faint trail (it should look half
    forgotten). Only on grass-type tops with air above."""
    hs = ZN.hash01(X, Z, 58)
    m = opland & (wegmat == 3) & (c["weg_d"] > 0.9) & (hs < 0.22)
    for i, k in zip(*np.nonzero(m)):
        g = int(c["weg_hp"][i, k])
        if v[i, g, k] in BEPLANTBAAR and v[i, g + 1, k] == AIR:
            v[i, g + 1, k] = GRAS if hs[i, k] < 0.17 else BLOEMEN[0][int(hs[i, k] * 1000) % 3]


def keizer_details(v, c, X, Z):
    """Merlons on the outer edge of the wall top (+ the tower rims), the closed gates (iron bars + dark oak)."""
    m = c["soort"] == 5
    kd, kidx, h = c["kd"], c["kidx"], c["h"]
    verbindt = False
    tor = c["tor"]
    rand = m & ((kd < 1.2) & ~tor)
    for i, k in zip(*np.nonzero(rand)):
        if (kidx[i, k] // 2) % 2 == 0:
            v[i, h[i, k] + 1, k] = KANTEEL
    # tower rims: wall cells of a tower whose neighbour is lower
    for i, k in zip(*np.nonzero(m & tor)):
        hh = h[i, k]
        for a, b in ((i + 1, k), (i - 1, k), (i, k + 1), (i, k - 1)):
            if 0 <= a < T and 0 <= b < T and h[a, b] < hh:
                if (i + k) % 2 == 0:
                    v[i, hh + 1, k] = KANTEEL
                break
    nk = len(PL.keizer()[0])
    for gx, gz, gi in PL.poorten():
        dg = np.abs(np.mod(kidx - gi + nk // 2, nk) - nk // 2)
        poort = m & (dg <= 3) & (kd < 2.2)
        for i, k in zip(*np.nonzero(poort)):
            g = int(np.floor(c["h_grond"][i, k] + 0.5))
            top = g + (8 if dg[i, k] < 3 else 7)
            for yy in range(g + 1, top + 1):
                v[i, yy, k] = TRALIES if kd[i, k] < 1.0 else POORTHOUT
            v[i, top + 1, k] = POORTBOOG
            verbindt = True
    return verbindt


def boom(v, i, k, g, soort, hs):
    stam, blad = BOOM[soort]
    hoog = {"eik": 5, "berk": 6, "spar": 7, "kers": 5}[soort] + int(hs * 2)
    if g + hoog + 4 >= HOOG:
        return
    if np.any(v[i, g + 1:g + hoog + 3, k] != AIR):
        return

    def zet(a, yy, b, blok):
        if 0 <= a < T and 0 <= b < T and v[a, yy, b] == AIR:
            v[a, yy, b] = blok
    if soort == "spar":
        for dy in range(2, hoog + 2):
            r = max(0, min(2, (hoog + 1 - dy) // 2))
            for a in range(-r, r + 1):
                for b in range(-r, r + 1):
                    if abs(a) + abs(b) <= r + (1 if r == 2 else 0):
                        zet(i + a, g + dy, k + b, blad)
    elif soort == "kers":
        for dy in range(hoog - 2, hoog + 2):
            r = 3 if dy < hoog + 1 else 2
            for a in range(-r, r + 1):
                for b in range(-r, r + 1):
                    if a * a + b * b <= r * r + 1:
                        zet(i + a, g + dy, k + b, blad)
    else:
        for dy in range(hoog - 2, hoog + 2):
            r = 2 if dy < hoog else 1
            for a in range(-r, r + 1):
                for b in range(-r, r + 1):
                    if not (abs(a) == r and abs(b) == r and r == 2):
                        zet(i + a, g + dy, k + b, blad)
    for dy in range(1, hoog + 1):
        v[i, g + dy, k] = stam


def planten(v, c, X, Z):
    h, soort, zone, opp = c["h"], c["soort"], c["zone"], c["opp"]
    bloot = (soort == 0) & (c["w"] < 0) & ~c["weg"] & (c["weg_d"] > c["weg_hw"] + 1.5)
    top = OPP_ID[opp]
    ok = bloot & np.isin(top, list(BEPLANTBAAR))
    hs = ZN.hash01(X, Z, 61)
    hs2 = ZN.hash01(X, Z, 62)
    # trees: one candidate per 9x9 cell, at least 3 (cherry 4) from the tile edge, flat ground
    gx, gz = np.floor_divide(X.astype(np.int64), 9), np.floor_divide(Z.astype(np.int64), 9)
    kies = (np.mod(X.astype(np.int64), 9) == (ZN.hash01(gx, gz, 63) * 9).astype(np.int64)) & \
           (np.mod(Z.astype(np.int64), 9) == (ZN.hash01(gx, gz, 64) * 9).astype(np.int64))
    bos = ZN.ruis2(X, Z, 70, 84) > 0.62
    kans = np.where(zone == 9, 0.10, np.where(bos, 0.45, 0.05))
    kans = np.where(zone == 5, 0.0, kans)
    kans = np.where(c["woest"] > 0.35, 0.0, kans)
    kans = np.where(h > 140, 0.0, kans)
    for i, k in zip(*np.nonzero(kies & ok & (ZN.hash01(gx, gz, 65) < kans))):
        rand = 4 if zone[i, k] == 9 else 3
        if not (rand <= i < T - rand and rand <= k < T - rand):
            continue
        if c["weg_d"][i, k] < c["weg_hw"][i, k] + 4.6:
            continue                     # [113-land] (no canopy over a narrow trail / the goat path: headroom)
        g = int(h[i, k])
        buren = h[max(i - 1, 0):i + 2, max(k - 1, 0):k + 2]
        if buren.max() - buren.min() > 1:
            continue
        if zone[i, k] == 9:
            soort_ = "kers"
        elif g > 100:
            soort_ = "spar"
        else:
            soort_ = "berk" if hs2[i, k] < 0.35 else "eik"
        boom(v, i, k, g, soort_, hs[i, k])
    # grass + flowers
    for i, k in zip(*np.nonzero(ok)):
        g = int(h[i, k])
        if v[i, g + 1, k] != AIR or v[i, g, k] != top[i, k]:
            continue
        z = int(zone[i, k])
        r = hs[i, k]
        if z == 9:
            if r < 0.28:
                bl = BLOEMEN[9]
                v[i, g + 1, k] = bl[int(hs2[i, k] * len(bl))]
            elif r < 0.40:
                v[i, g + 1, k] = GRAS
        elif r < 0.07:
            v[i, g + 1, k] = GRAS
        elif r < 0.09 + (0.02 if z in (1, 2, 3, 4) else 0):
            bl = BLOEMEN.get(z, BLOEMEN[0])
            v[i, g + 1, k] = bl[int(hs2[i, k] * len(bl))]
    # dead bushes on pink sand / Keizer ground
    dood = (soort == 0) & (c["w"] < 0) & ~c["weg"] & np.isin(top, [OPP_ID[PL.O["roze_zand"]], OPP_ID[PL.O["coarse_dirt"]],
                                                                   OPP_ID[PL.O["tuff"]]]) & (hs < 0.012)
    for i, k in zip(*np.nonzero(dood)):
        g = int(h[i, k])
        if v[i, g + 1, k] == AIR:
            v[i, g + 1, k] = DOOD


def schrijf(v, pad, extra):
    xs, ys, zs = np.nonzero(v)
    ids = v[xs, ys, zs]
    gebruikt, inv = np.unique(ids, return_inverse=True)
    palette = [B.splits(P.p.lijst[i]) for i in gebruikt]
    return nbtsnel.schrijf(pad, (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32),
                           inv.astype(np.int32), extra)


def slot_pak(geen):
    if geen:
        return
    while os.path.exists(SLOT):
        print("  wacht op", SLOT, open(SLOT, encoding="utf-8", errors="replace").read().strip(), flush=True)
        time.sleep(30)
    with open(SLOT, "w", encoding="utf-8") as f:
        f.write(f"vasteland (guhs_vw_land): maak_vl, {time.ctime()}\n")


def slot_los(geen):
    if not geen and os.path.exists(SLOT):
        try:
            if "vasteland" in open(SLOT, encoding="utf-8").read():
                os.remove(SLOT)
        except OSError:
            pass


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("--alleen", default=None)
    ap.add_argument("--geen-slot", action="store_true")
    ap.add_argument("--opnieuw", action="store_true")
    ap.add_argument("--uit", default=UIT, help="output folder (default: the real tile folder)")
    a = ap.parse_args(argv)
    t0 = time.time()
    if a.opnieuw:
        for f in ("vasteland_grof.npz", "vasteland_wegen.npz"):
            p = os.path.join(PL.CACHE, f)
            if os.path.exists(p):
                os.remove(p)
    PL.grof()
    PL.wegen()
    borden = PL.borden()
    alle = PL.tegels()
    lijst = alle
    if a.alleen:
        lijst = [tuple(int(v) for v in s.split(",")) for s in a.alleen.split(";") if s.strip()]
    print(f"vasteland: plan klaar ({time.time() - t0:.0f} s), {len(alle)} tegels in het plan, {len(lijst)} te schrijven", flush=True)
    slot_pak(a.geen_slot)
    if not a.alleen:     # tiles of an earlier plan that are no longer mainland (never a zone's own tile)
        weg_ = set(map(tuple, alle))
        for f in os.listdir(a.uit):
            if f.startswith("t_") and f.endswith(".nbt"):
                tx, tz = (int(q) for q in f[2:-4].split("_"))
                if PL.TX0 <= tx <= PL.TX1 and PL.TZ0 <= tz <= PL.TZ1 and not PL.in_zonevak(tx, tz) and (tx, tz) not in weg_:
                    os.remove(os.path.join(a.uit, f))
                    print("  weg (geen vasteland meer):", f)
    met_lijnen, grootte, nb = [], 0, 0
    try:
        os.makedirs(a.uit, exist_ok=True)
        for n, (tx, tz) in enumerate(lijst):
            if PL.in_zonevak(tx, tz):
                print(f"  overgeslagen (zonevak): {tx},{tz}")
                continue
            v, extra, verbindt = bouw(tx, tz, borden)
            pad = os.path.join(a.uit, f"t_{tx}_{tz}.nbt")
            nb += schrijf(v, pad, extra)
            grootte += os.path.getsize(pad)
            if verbindt:
                met_lijnen.append((tx, tz))
            if n % 100 == 0:
                print(f"  tegel {n}/{len(lijst)} ({tx},{tz}) {grootte / 1e6:.1f} MB ({time.time() - t0:.0f} s)", flush=True)
    finally:
        slot_los(a.geen_slot)
    mis = B.controleer(P.p)
    if mis:
        print("ONBEKENDE BLOKKEN:", mis)
    info_pad = os.path.join(PL.CACHE, "vasteland_tegels.json")
    oud = {}
    if a.alleen and os.path.exists(info_pad):
        oud = json.load(open(info_pad, encoding="utf-8"))
    lijnen = sorted(set(map(tuple, oud.get("met_lijnen", []))) | set(met_lijnen)) if a.alleen else met_lijnen
    json.dump({"tegels": alle, "met_lijnen": lijnen}, open(info_pad, "w", encoding="utf-8"))
    print(f"vasteland: {len(lijst)} tegels, {nb} blokken, {grootte / 1e6:.1f} MB ({time.time() - t0:.0f} s); "
          f"{len(met_lijnen)} met hekken/muren")
    if met_lijnen and os.environ.get("GUHS_VERBIND_LATER") != "1" and a.uit == UIT:   # U-HEKKEN / W-BEREIK passes (maak_kaart
        import verbind                                                                  # runs them itself over every tile)
        import vrijpad
        verbind.na(met_lijnen)
        vrijpad.naloop(met_lijnen)
        verbind.na(met_lijnen)
    if os.environ.get("GUHS_VERBIND_LATER") != "1" and a.uit == UIT:   # 1.11 STAPJES: half steps on the roads/bridges/tunnels
        import stapjes                                                  # (LEESMIJ_BOUWREGELS §3; + verbind on its tiles)
        stapjes.na([t for t in lijst if not PL.in_zonevak(*t)])
    return lijnen


if __name__ == "__main__":
    main()
