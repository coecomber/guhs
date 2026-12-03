"""Zone 10 hall 2 De Glimgrot (slice hal2): checks on the WRITTEN tiles of my region.

python tools/vadsrijk/zone10/hal_2_check.py [--kaart out.png] [--licht]

1. anchors (plekken/hal2.json): stand cell + head free + something to stand on (water anchors: on the water);
2. reachability on foot (walk + swim, steps of 1, no jumps; as bereik10) from the mouth of gallery 1-2 to every anchor;
3. half steps on the built route (hal_2.py's route cells): neighbouring route cells differ by <= 0.5 (a stair cell may take +1);
4. fluids: no water next to air sideways or below (except the waterfall's own blocks: they are no fluid), no lava;
5. nothing that ticks / is forbidden (sand, gravel, small vanilla mushrooms, vines, budding amethyst, dripstone, unwaxed copper);
6. --licht: block light on every route cell >= 7 (light propagation in the region);
7. --kaart: a top-down map of the hall floor (texture-ish colours) with the anchors.
"""
import json
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "audit"))
import tegellezer as TL  # noqa: E402
import basis10 as BA  # noqa: E402

PL = os.path.join(os.path.dirname(os.path.dirname(VR)), "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "plekken", "hal2.json")
X0, X1, Z0, Z1, Y0, Y1 = 5060, 5420, -2870, -2470, 30, 200
NX, NY, NZ = X1 - X0, Y1 - Y0, Z1 - Z0

PASS_WOORD = ("air", "short_grass", "tall_grass", "fern", "flower", "torch", "carpet", "rail", "button", "pressure_plate", "sign",
              "banner", "seagrass", "glow_lichen", "pp_waterval", "glimpaddenstoel", "riet", "candle", "cobweb")
PASS_NAAM = ("minecraft:light", "minecraft:snow")
LICHT = {"sea_lantern": 15, "froglight": 15, "shroomlight": 15, "lantern": 15, "campfire": 15, "glowstone": 15, "geestpaddenstoel_hoed": 12,
         "guhpaddenstoel_hoed": 6, "glimmos": 7, "gloeibladeren": 13, "glimpaddenstoel": 10, "lichtmosblok": 4, "amethyst_cluster": 5,
         "soul_lantern": 10, "crying_obsidian": 10, "sea_pickle": 0, "guh_kristal": 10}
VERBODEN = ("minecraft:sand", "minecraft:red_sand", "minecraft:gravel", "minecraft:red_mushroom", "minecraft:brown_mushroom", "minecraft:vine",
            "minecraft:budding_amethyst", "minecraft:pointed_dripstone", "minecraft:lava", "minecraft:sugar_cane", "minecraft:kelp", "minecraft:kelp_plant",
            "minecraft:bamboo", "minecraft:cactus", "minecraft:fire", "minecraft:glow_lichen", "minecraft:cave_vines", "minecraft:twisting_vines",
            "minecraft:weeping_vines", "minecraft:sculk_vein", "minecraft:farmland", "minecraft:grass_block", "minecraft:mycelium")


def laad():
    pal, idx = ["minecraft:air"], {"minecraft:air": 0}
    v = np.zeros((NX, NY, NZ), np.uint16)
    for tx in range(X0 // 64, (X1 - 1) // 64 + 1):
        for tz in range(Z0 // 64, (Z1 - 1) // 64 + 1):
            p = os.path.join(BA.TEGELS, f"t_{tx}_{tz}.nbt")
            if not os.path.exists(p):
                continue
            tp, (xs, ys, zs, st) = TL.lees(p)
            ids = np.array([idx.setdefault(s, len(idx)) for s in tp], np.uint16)
            wx, wz = xs + tx * 64, zs + tz * 64
            ok = (wx >= X0) & (wx < X1) & (wz >= Z0) & (wz < Z1) & (ys >= Y0) & (ys < Y1)
            v[wx[ok] - X0, ys[ok] - Y0, wz[ok] - Z0] = ids[st[ok]]
    pal = [None] * len(idx)
    for s, q in idx.items():
        pal[q] = s
    return v, pal


def klassen(pal):
    """0 pass, 1 solid, 2 water, 3 lava/forbidden."""
    k = np.ones(len(pal), np.uint8)
    for i, s in enumerate(pal):
        n = s.split("[")[0]
        if n.endswith(("water", "bubble_column")) or ("waterlogged=true" in s and ("slab" not in s and "stairs" not in s)):
            k[i] = 2 if n.endswith("water") else 1
        elif n.endswith("lava"):
            k[i] = 3
        elif (any(q in n for q in PASS_WOORD) or n in PASS_NAAM) and "waterlogged=true" not in s:
            k[i] = 0
    return k


def regio_kol():
    import hal_2 as H2   # (only for the region and the route; the design is rebuilt in memory, nothing is written)
    return H2


def main():
    a = sys.argv[1:]
    v, pal = laad()
    kl = klassen(pal)
    c = kl[v]
    fouten = []
    plek = json.load(open(PL, encoding="utf-8"))
    ankers = plek["plekken"]
    # ---- 1. anchors
    def cel(x, y, z):
        if not (X0 <= x < X1 and Y0 <= y < Y1 and Z0 <= z < Z1):
            return None
        return int(c[x - X0, y - Y0, z - Z0])
    for k_, (x, y, z) in ankers.items():
        if k_.startswith("zone10_kampvuur_"):
            if "campfire" not in pal[v[x - X0, y - Y0, z - Z0]]:
                fouten.append(f"anchor {k_} ({x},{y},{z}): no campfire block: {pal[v[x - X0, y - Y0, z - Z0]]}")
            continue
        voet, kop, onder = cel(x, y, z), cel(x, y + 1, z), cel(x, y - 1, z)
        if voet is None:
            continue
        op_water = onder == 2 and voet == 0 and kop == 0
        if not ((voet == 0 and kop == 0 and onder == 1) or op_water or (voet == 2 and kop in (0, 2))):
            fouten.append(f"anchor {k_} ({x},{y},{z}): feet {pal[v[x - X0, y - Y0, z - Z0]]}, head {pal[v[x - X0, y + 1 - Y0, z - Z0]]}, "
                          f"below {pal[v[x - X0, y - 1 - Y0, z - Z0]]}")
    # ---- 4/5. fluids, forbidden blocks
    wat = c == 2
    lucht = c == 0
    lek = np.zeros(wat.shape, bool)
    lek[1:] |= wat[1:] & lucht[:-1]
    lek[:-1] |= wat[:-1] & lucht[1:]
    lek[:, :, 1:] |= wat[:, :, 1:] & lucht[:, :, :-1]
    lek[:, :, :-1] |= wat[:, :, :-1] & lucht[:, :, 1:]
    lek[:, 1:] |= wat[:, 1:] & lucht[:, :-1]
    # (air that is "pass" but not truly empty: waterfall curtain, signs... water next to a pass-block that is not air would flow too)
    stroomt = np.array([s.split("[")[0] in ("minecraft:air", "minecraft:cave_air") or (kl[i] == 0 and "pp_waterval" not in s
                        and "minecraft:light" not in s) for i, s in enumerate(pal)])[v]
    lek = np.zeros(wat.shape, bool)
    lek[1:] |= wat[1:] & stroomt[:-1]
    lek[:-1] |= wat[:-1] & stroomt[1:]
    lek[:, :, 1:] |= wat[:, :, 1:] & stroomt[:, :, :-1]
    lek[:, :, :-1] |= wat[:, :, :-1] & stroomt[:, :, 1:]
    lek[:, 1:] |= wat[:, 1:] & stroomt[:, :-1]
    n = int(lek.sum())
    if n:
        xs, ys, zs = np.nonzero(lek)
        fouten.append(f"water next to air: {n} cells, e.g. " + ", ".join(f"({xs[j] + X0},{ys[j] + Y0},{zs[j] + Z0})" for j in range(min(6, n))))
    import hal_2 as H2
    inreg = np.zeros(len(pal), bool)
    vr = v[H2.REGIO[:, None, :].repeat(NY, 1)]
    inreg[np.unique(vr)] = True
    for i, s in enumerate(pal):
        if not inreg[i]:
            continue
        n = s.split("[")[0]
        koper = "copper" in n and "waxed" not in n and n not in ("minecraft:copper_ore", "minecraft:deepslate_copper_ore", "minecraft:raw_copper_block")
        if n in VERBODEN or koper:
            cnt = int((v == i).sum())
            if cnt:
                fouten.append(f"forbidden block {s}: {cnt}")
    print("\n".join(fouten) if fouten else "anchors, fluids, blocks: OK")
    fouten = []
    bereik(v, c, ankers, fouten)
    route_check(v, pal, c, fouten, "--licht" in a)
    print("\n".join(fouten) if fouten else "reach, half steps" + (", light" if "--licht" in a else "") + ": OK")
    if "--kaart" in a:
        kaart(v, pal, ankers, a[a.index("--kaart") + 1])


def bereik(v, c, ankers, fouten):
    from scipy.sparse import coo_matrix
    from scipy.sparse.csgraph import connected_components
    pas = c == 0
    vast = c == 1
    wat = c == 2
    stand = np.zeros(c.shape, bool)
    stand[:, 1:-1] = pas[:, 1:-1] & pas[:, 2:] & vast[:, :-2]
    knoop = stand | wat
    kop = np.zeros(c.shape, bool)
    kop[:, :-3] = pas[:, 3:]
    kop |= wat
    xs, ys, zs = np.nonzero(knoop)
    idx = -np.ones(c.shape, np.int64)
    idx[xs, ys, zs] = np.arange(len(xs))
    rows, cols = [], []
    for dx, dy, dz in [(1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (1, 1, 0), (-1, 1, 0), (0, 1, 1), (0, 1, -1), (0, 1, 0)]:
        x2, y2, z2 = xs + dx, ys + dy, zs + dz
        ok = (x2 >= 0) & (x2 < c.shape[0]) & (y2 >= 0) & (y2 < c.shape[1]) & (z2 >= 0) & (z2 < c.shape[2])
        j = np.full(len(xs), -1)
        j[ok] = idx[x2[ok], y2[ok], z2[ok]]
        hit = j >= 0
        if dy == 1 and (dx or dz):
            hit &= kop[xs, ys, zs]
        if dy == 1 and not (dx or dz):
            hit &= wat[xs, ys, zs]
        rows.append(np.nonzero(hit)[0])
        cols.append(j[hit])
    r = np.concatenate(rows)
    q = np.concatenate(cols)
    g = coo_matrix((np.ones(len(r), np.int8), (r, q)), shape=(len(xs), len(xs)))
    _, lab = connected_components(g, directed=False)

    def node(x, y, z, r_=2):
        best = None
        for dy in (0, -1, 1, -2):
            for dx in range(-r_, r_ + 1):
                for dz in range(-r_, r_ + 1):
                    p = (x - X0 + dx, y - Y0 + dy, z - Z0 + dz)
                    if all(0 <= p[i] < c.shape[i] for i in range(3)) and idx[p] >= 0:
                        d = abs(dx) + abs(dz) + abs(dy)
                        if best is None or d < best[0]:
                            best = (d, idx[p])
        return None if best is None else best[1]
    start = node(5245, 62, -2507)
    if start is None:
        fouten.append("reach: no node at the mouth of gallery 1-2")
        return
    ref = lab[start]
    niet = []
    for k_, (x, y, z) in ankers.items():
        if not (X0 <= x < X1 and Z0 <= z < Z1) or (k_.startswith("zone10_geul_") and x > 5352):
            continue          # (the gully behind the grate: only in the smuggler boat)
        if k_.startswith("zone10_kampvuur_"):
            n = node(x, y, z, 2)
        else:
            n = node(x, y, z, 1)
        if n is None or lab[n] != ref:
            niet.append(k_)
    # the far end of gallery 2-3 (Dieptal's shelf 82)
    eind = node(5185, 82, -2826, 3)
    if eind is None or lab[eind] != ref:
        niet.append("end of gallery 2-3")
    if niet:
        fouten.append("reach: not reached on foot from gallery 1-2: " + ", ".join(niet))
    else:
        print(f"reach: all {len(ankers)} anchors + the end of gallery 2-3 reached from gallery 1-2 ({len(xs)} nodes)")


def route_check(v, pal, c, fouten, licht):
    import hal_2 as H2
    H2.bouw()
    R = H2.O.route
    fout_blok, fout_stap = [], []
    for (x, z), (hv, _) in R.items():
        y = int(math.floor(hv))
        half = hv - y > .25
        i, k = x - X0, z - Z0
        if half:
            ok = "slab" in pal[v[i, y - Y0, k]] and "type=bottom" in pal[v[i, y - Y0, k]] and c[i, y + 1 - Y0, k] == 0
        else:
            ok = c[i, y - 1 - Y0, k] == 1 and c[i, y - Y0, k] == 0 and c[i, y + 1 - Y0, k] == 0
        if not ok:
            fout_blok.append((x, y, z))
        for dx, dz in ((1, 0), (0, 1)):
            q = R.get((x + dx, z + dz))
            if q is not None and abs(q[0] - hv) > .5:
                fout_stap.append((x, z, hv, q[0]))
    # the rails: every designed rail is in the tiles, on a full block, with head room; never on the walking route
    rf = []
    for j, (x, y, z) in enumerate(H2.O.rails):
        n = pal[v[x - X0, y - Y0, z - Z0]]
        if "minecraft:rail" not in n or c[x - X0, y - 1 - Y0, z - Z0] != 1 or c[x - X0, y + 1 - Y0, z - Z0] != 0:
            rf.append((x, y, z, n))
        if (x, z) in R and y - 1 - R[(x, z)][0] < 2.8:
            rf.append((x, y, z, "on the route (or less than 3 free above it)"))
        if j and abs(x - H2.O.rails[j - 1][0]) + abs(z - H2.O.rails[j - 1][2]) != 1:
            rf.append((x, y, z, "gap"))
    if rf:
        fouten.append(f"rails: {len(rf)} faults, e.g. {rf[:6]}")
    else:
        a_, b_ = H2.O.rails[0], H2.O.rails[-1]
        print(f"rails: {len(H2.O.rails)} rails, continuous, from {a_} (mouth of gallery 1-2) to {b_} (toward Dieptal)")
    if fout_blok:
        fouten.append(f"route: {len(fout_blok)} cells not as designed (floor / head room), e.g. {fout_blok[:8]}")
    if fout_stap:
        fouten.append(f"route: {len(fout_stap)} steps of more than half a block, e.g. {fout_stap[:8]}")
    if licht:
        bron, door = H2.licht_luts(pal)
        L = H2.lichtveld(v, bron, door)
        donker = [(x, z, int(L[x - X0, H2.voet_y(hv) - Y0, z - Z0])) for (x, z), (hv, _) in R.items()
                  if L[x - X0, H2.voet_y(hv) - Y0, z - Z0] < 7]
        if donker:
            fouten.append(f"light: {len(donker)} of {len(R)} route cells below 7, e.g. {donker[:10]}")
        else:
            print(f"light: all {len(R)} route cells >= 7")


def binary_buur(m):
    """cells with an m-neighbour (6)."""
    b = np.zeros(m.shape, bool)
    b[1:] |= m[:-1]
    b[:-1] |= m[1:]
    b[:, 1:] |= m[:, :-1]
    b[:, :-1] |= m[:, 1:]
    b[:, :, 1:] |= m[:, :, :-1]
    b[:, :, :-1] |= m[:, :, 1:]
    return b


KLEUR = [("water", (40, 70, 170)), ("pp_waterval", (190, 225, 250)), ("deepslate_tile", (70, 70, 78)), ("polished_deepslate", (90, 90, 96)),
         ("spruce", (120, 85, 50)), ("dark_oak", (70, 50, 30)), ("bielzen", (100, 75, 50)), ("rail", (160, 150, 120)),
         ("geestpaddenstoel_hoed", (80, 220, 220)), ("guhpaddenstoel_hoed", (230, 120, 190)), ("paddenstoelsteen", (220, 60, 70)),
         ("froglight", (230, 190, 240)), ("sea_lantern", (200, 240, 240)), ("glimmos", (90, 160, 100)), ("moss", (80, 120, 50)),
         ("shroomlight", (240, 160, 70)), ("crimson", (120, 40, 70)), ("stem", (200, 190, 220)), ("prismarine", (50, 110, 100)),
         ("campfire", (255, 120, 40)), ("hay", (200, 170, 60)), ("wool", (120, 90, 60)), ("bricks", (130, 130, 130)), ("lantern", (255, 220, 120)),
         ("grass", (80, 140, 60)), ("riet", (220, 160, 200)), ("tuff", (105, 105, 95)), ("deepslate", (60, 60, 65)), ("stone", (120, 120, 120)),
         ("andesite", (125, 125, 125)), ("bars", (150, 150, 150)), ("pickle", (120, 200, 120))]


def kleur(s):
    s = s.split("[")[0]
    for k, c in KLEUR:
        if k in s:
            return c
    return (100, 100, 100)


def kaart(v, pal, ankers, uit):
    from PIL import Image, ImageDraw
    import vorm10 as V
    S = 3
    img = np.zeros((NZ, NX, 3), np.uint8)
    hoog = np.zeros((NZ, NX))
    lut = np.array([kleur(s) for s in pal], np.uint8)
    lucht = np.array([s.split("[")[0] in ("minecraft:air",) for s in pal])
    # per column: from the land's ceiling down, the first non-air
    X, Z = np.meshgrid(np.arange(X0, X1) + .5, np.arange(Z0, Z1) + .5, indexing="ij")
    m, vl, ce = V.hal("glimgrot", X, Z)
    gm, gf, gc = V.galerij([g for g in V.GAL if g["van"] == "glimgrot"][0], X, Z)
    top = np.where(m, ce, np.where(gm, gc, 0)).astype(int) - Y0 - 1
    for i in range(NX):
        for k in range(NZ):
            t = top[i, k]
            if t <= 0:
                continue
            col = v[i, :min(t, NY - 1) + 1, k]
            nz = np.nonzero(~lucht[col])[0]
            # skip the ceiling block itself: walk down from the top through air first
            j = min(t, NY - 1)
            while j > 0 and not lucht[v[i, j, k]]:
                j -= 1
            while j > 0 and lucht[v[i, j, k]]:
                j -= 1
            img[k, i] = lut[v[i, j, k]]
            hoog[k, i] = j + Y0
    sh = np.clip(1 + (np.roll(hoog, 1, 1) - hoog) * .05 + (np.roll(hoog, 1, 0) - hoog) * .05, .6, 1.3)
    img = np.clip(img * sh[..., None], 0, 255).astype(np.uint8)
    I = Image.fromarray(img).resize((NX * S, NZ * S), Image.NEAREST)
    d = ImageDraw.Draw(I)
    for k_, (x, y, z) in ankers.items():
        q = ((x - X0) * S + 1, (z - Z0) * S + 1)
        d.ellipse([q[0] - 3, q[1] - 3, q[0] + 3, q[1] + 3], outline=(255, 40, 40), width=2)
        d.text((q[0] + 5, q[1] - 5), k_.replace("zone10_", ""), fill=(255, 255, 255))
    for xx in range(X0, X1, 20):
        d.text(((xx - X0) * S, 2), str(xx), fill=(255, 255, 0))
    for zz in range(Z0, Z1, 20):
        d.text((2, (zz - Z0) * S), str(zz), fill=(255, 255, 0))
    I.save(uit)
    print("kaart", uit)


if __name__ == "__main__":
    main()
