"""Zone 10, hall 3 Dieptal: checks on the built volume (before or after writing the tiles).

1. loop: a walk graph of stand cells (half-block heights: bottom slabs, stairs, beds, campfires count half) with edges to the 4 neighbours: up at
   most HALF a block (no jump, the user's half-step rule), down at most 3. Every anchor of hall 3 must be reached from both gallery mouths
   (south shelf 82 from gallery 2-3, north shelf 58 from gallery 3-5) AND lead back to them. A second graph allows one-block jumps: what is only
   reached with jumps is reported as a half-step fault.
2. licht: block light (lanterns, campfires, shroomlights, light blocks, ...) through the non-opaque cells; every reached stand cell inside the hall
   needs >= 7 (BOUWPLAN10 4.2). `verlicht` places hidden light blocks where it is darker.
"""
import numpy as np
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import breadth_first_order

import hal_3_wereld as HW

PASS_WOORD = ("minecraft:air", "minecraft:cave_air", "minecraft:light[", "rail[", "carpet", "wall_sign", "_sign[", "button", "short_grass",
              "glow_lichen", "tripwire[")
HALF_WOORD = ("_slab[type=bottom", "_stairs[", "_bed[", "campfire[", "composter", "_trapdoor[facing=north,half=bottom", "trapdoor[")
GEEN_STAND = ("fence", "_wall[", "_wall", "bars", "pane", "lantern", "chain", "candle", "amethyst_cluster", "amethyst_bud", "lectern", "grindstone",
              "anvil", "bell", "door[")
NIET_OPAAK = ("slab", "stairs", "fence", "wall", "pane", "bars", "door", "trapdoor", "glass", "leaves", "lantern", "torch", "chain", "rail",
              "sign", "carpet", "campfire", "button", "plate", "ladder", "bell", "anvil", "cauldron", "composter", "chest", "bed", "cluster", "bud",
              "flower", "grass", "fern", "bush", "air", "water", "lava", "light", "candle", "scaffolding", "grindstone", "lectern", "stonecutter",
              "head", "skull", "banner", "pot", "cobweb", "hopper", "rod", "frame", "smithing", "barrel", "hay", "farmland", "path")
LICHT = {"minecraft:lantern": 15, "minecraft:campfire": 15, "minecraft:shroomlight": 15, "minecraft:sea_lantern": 15, "minecraft:glowstone": 15,
         "minecraft:pearlescent_froglight": 15, "minecraft:ochre_froglight": 15, "minecraft:verdant_froglight": 15, "minecraft:blast_furnace": 13,
         "minecraft:amethyst_cluster": 5, "minecraft:candle": 9, "minecraft:lava": 15}


def soorten(pal):
    """per palette entry: opaque, passable, full surface (stand on top), half surface (stand at +0.5), light level."""
    n = len(pal)
    opaak, pas, vol, half = (np.zeros(n, bool) for _ in range(4))
    licht = np.zeros(n, np.uint8)
    for i, s in enumerate(pal):
        naam = s.split("[")[0]
        licht[i] = LICHT.get(naam, 0)
        if naam == "minecraft:light":
            licht[i] = int(s.split("level=")[1].split(",")[0].split("]")[0]) if "level=" in s else 15
        if "lit=false" in s:
            licht[i] = 0
        if any(w in s for w in PASS_WOORD):
            pas[i] = True
            continue
        if any(w in s for w in GEEN_STAND):
            continue
        if any(w in s for w in HALF_WOORD) and "half=top" not in s and "type=top" not in s:
            half[i] = True
            if "_stairs[" in s:
                vol[i] = True
            continue
        vol[i] = True
        opaak[i] = not any(w in naam for w in NIET_OPAAK)
    return opaak, pas, vol, half, licht


def graaf(W, y0=25, y1=300, sprong=False):
    v = W.v[:, y0 - 1 - HW.Y1:y1 + 3 - HW.Y1, :]
    opaak, pas, vol, half, _ = soorten(W.pal)
    P, S, Hh = pas[v], vol[v], half[v]
    ny = v.shape[1]
    H = np.full(v.shape, -1, np.int32)
    # full node at cell y: solid surface under, two passable cells
    yy = np.arange(ny)[None, :, None]
    full = np.zeros(v.shape, bool)
    full[:, 1:-1, :] = S[:, :-2, :] & P[:, 1:-1, :] & P[:, 2:, :]
    hn = np.zeros(v.shape, bool)
    hn[:, :-2, :] = Hh[:, :-2, :] & P[:, 1:-1, :] & P[:, 2:, :]
    H = np.where(full, 2 * yy, H)
    H = np.where(hn & ~full, 2 * yy + 1, H)
    H[:, 0, :] = -1
    H[:, -2:, :] = -1
    idx = np.full(v.shape, -1, np.int64)
    pos = np.nonzero(H >= 0)
    idx[pos] = np.arange(len(pos[0]))
    rows, cols = [], []
    op = 2 if sprong else 1
    for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1), (0, 0)):
        for dy in range(-4, 3):
            if dx == 0 and dz == 0 and abs(dy) != 1:
                continue
            a = [slice(None)] * 3
            b = [slice(None)] * 3
            for ax, d in ((0, dx), (1, dy), (2, dz)):
                if d > 0:
                    a[ax], b[ax] = slice(0, -d), slice(d, None)
                elif d < 0:
                    a[ax], b[ax] = slice(-d, None), slice(0, d)
            Ha, Hb = H[tuple(a)], H[tuple(b)]
            m = (Ha >= 0) & (Hb >= 0) & (Hb - Ha <= op) & (Hb - Ha >= -6)
            ia, ib = idx[tuple(a)][m], idx[tuple(b)][m]
            rows.append(ia)
            cols.append(ib)
    r = np.concatenate(rows)
    c = np.concatenate(cols)
    n = len(pos[0])
    G = coo_matrix((np.ones(len(r), np.int8), (r, c)), shape=(n, n)).tocsr()
    ys = pos[1] + y0 - 1
    knopen = np.stack([pos[0] + HW.X1, ys, pos[2] + HW.Z1, H[pos]], 1)
    return G, knopen, idx, y0


def bereik(G, bronnen):
    gezien = np.zeros(G.shape[0], bool)
    for s in bronnen:
        if s >= 0 and not gezien[s]:
            o = breadth_first_order(G, s, directed=True, return_predecessors=False)
            gezien[o] = True
    return gezien


def knoop_bij(idx, y0, x, y, z, r=1, dy=2):
    """the node nearest to (x, y, z) (feet), within r horizontally and dy vertically."""
    best = -1
    bd = 1e9
    for ddx in range(-r, r + 1):
        for ddz in range(-r, r + 1):
            for ddy in range(-dy, dy + 1):
                i, j, k = x + ddx - HW.X1, y + ddy - (y0 - 1), z + ddz - HW.Z1
                if 0 <= i < idx.shape[0] and 0 <= j < idx.shape[1] and 0 <= k < idx.shape[2] and idx[i, j, k] >= 0:
                    d = ddx * ddx + ddz * ddz + ddy * ddy * 2
                    if d < bd:
                        bd, best = d, idx[i, j, k]
    return best


def loop(W, plekken, bronnen):
    """-> (report lines, reached mask of the no-jump graph, nodes, idx, y0)."""
    G, kn, idx, y0 = graaf(W)
    Gs, _, _, _ = graaf(W, sprong=True)
    src = [knoop_bij(idx, y0, *b, r=3, dy=3) for b in bronnen]
    heen = bereik(G, src)
    terug = bereik(G.T.tocsr(), src)
    heen_s = bereik(Gs, src)
    uit = [f"loop: {G.shape[0]} stand cells, sources {src}; reached without a jump {int(heen.sum())}, with jumps {int(heen_s.sum())}"]
    fout = 0
    for id_, (x, y, z) in sorted(plekken.items()):
        k = knoop_bij(idx, y0, x, y, z, r=2, dy=2)
        if k < 0:
            uit.append(f"  NO STAND CELL at {id_} {x},{y},{z}")
            fout += 1
            continue
        if not heen[k] or not terug[k]:
            fout += 1
            uit.append(f"  NOT REACHED {id_} {x},{y},{z}: heen {bool(heen[k])} terug {bool(terug[k])} (with jumps: {bool(heen_s[k])})")
    uit.append(f"loop: {len(plekken)} anchors, {fout} faults")
    return uit, heen & terug, kn, idx, y0, fout


def lichtkaart(W, y0=26, y1=272):
    v = W.v[:, y0 - HW.Y1:y1 - HW.Y1, :]
    opaak, _, _, _, licht = soorten(W.pal)
    T = ~opaak[v]
    L = licht[v].astype(np.int16)
    bron = L.copy()
    for _ in range(15):
        N = np.zeros_like(L)
        N[1:] = np.maximum(N[1:], L[:-1])
        N[:-1] = np.maximum(N[:-1], L[1:])
        N[:, 1:] = np.maximum(N[:, 1:], L[:, :-1])
        N[:, :-1] = np.maximum(N[:, :-1], L[:, 1:])
        N[:, :, 1:] = np.maximum(N[:, :, 1:], L[:, :, :-1])
        N[:, :, :-1] = np.maximum(N[:, :, :-1], L[:, :, 1:])
        L = np.where(T, np.maximum(L, N - 1), L)
        L = np.maximum(L, bron)
    return L, y0


def donker(W, kn, bereikt, hal_masker, y0=26, y1=255):
    L, ly0 = lichtkaart(W)
    uit = []
    for (x, y, z, h) in kn[bereikt]:
        if not (y0 <= y < y1):
            continue
        if not hal_masker(x, y, z):
            continue
        l = L[x - HW.X1, y - ly0, z - HW.Z1]
        if l < 7:
            uit.append((int(x), int(y), int(z), int(l)))
    return uit


def verlicht(W, B, kn, bereikt, hal_masker, rondes=4):
    """hidden light blocks (level 15, 2 above the floor) until every reached stand cell in the hall has >= 7."""
    gezet = 0
    for r in range(rondes):
        d = donker(W, kn, bereikt, hal_masker)
        if not d:
            break
        bezet = set()
        for (x, y, z, l) in sorted(d, key=lambda q: (q[1], q[0], q[2])):
            if any(abs(x - a) + abs(y - b) + abs(z - c) < 9 for (a, b, c) in bezet):
                continue
            for dy in (2, 3, 1):
                if W.lucht(x, y + dy, z):
                    W.zet(x, y + dy, z, "light[level=15,waterlogged=false]")
                    bezet.add((x, y, z))
                    gezet += 1
                    break
    rest = donker(W, kn, bereikt, hal_masker)
    return gezet, rest
