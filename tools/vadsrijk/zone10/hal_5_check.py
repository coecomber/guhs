"""Zone 10 hal 5: checks on the WRITTEN tiles (and a top-down plan picture).

python tools/vadsrijk/zone10/hal_5_check.py [--kaart out.png]

1. walking (run, no jumps: steps of at most a half block on built routes, at most 1 on rock) from the mouth of gallery 3-5 to every anchor
   of plekken/hal5.json (stand cell = the anchor or the cell next to it; crystal feet: a free cell next to the crystal);
2. half steps: every full-block rise between two neighbouring cells of a BUILT route (the cells hal_5.py recorded) is listed;
3. light: block light (vanilla emission, falls 1 per block through non-opaque cells) on every recorded route cell, % >= 7;
4. fluids: no lava/water cell with air beside or under it (it would flow); lava stays below y 12;
5. the skin: no cell of the hall's air next to the hollow inside of the mountain.
Output: tools/vadsrijk/_cache/hal5_check.txt (+ printed).
"""
import json
import os
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import hal_5 as H  # noqa: E402

LICHT = {"froglight": 15, "lantern": 15, "campfire": 15, "shroomlight": 15, "sea_lantern": 15, "glowstone": 15, "lava": 15,
         "soul_lantern": 10, "crying_obsidian": 10, "glow_lichen": 7, "amethyst_cluster": 5, "torch": 14, "end_rod": 14}
PASS = ("air", "carpet", "glow_lichen", "sign", "rail", "button", "torch", "lichen", "short_grass")


def eigenschappen(pal):
    """per palette entry: kind (0 pass, 1 full, 2 bottom slab, 3 stairs, 4 high (fence/wall/bars: no standing over), 5 fluid, 6 other
    solid low (campfire, cauldron...)), light, opaque."""
    soort = np.zeros(len(pal), np.uint8)
    licht = np.zeros(len(pal), np.uint8)
    op = np.zeros(len(pal), bool)
    for i, s in enumerate(pal):
        n = s.split("[")[0].split(":")[-1]
        if n in ("air", "cave_air") or any(q in n for q in PASS):
            soort[i] = 0
        elif "lava" in n or n == "water":
            soort[i] = 5
        elif "_slab" in n:
            soort[i] = 2 if "type=bottom" in s else 1
        elif "_stairs" in n:
            soort[i] = 3
        elif any(q in n for q in ("_wall", "fence", "bars", "pane")):
            soort[i] = 4
        elif any(q in n for q in ("campfire", "cauldron", "lantern", "chain", "cluster", "bud", "barrel")):
            soort[i] = 6 if "chain" not in n else 4
        else:
            soort[i] = 1
        for k, v in LICHT.items():
            if k in n and not (k == "lantern" and "soul" in n):
                licht[i] = max(licht[i], v)
        op[i] = H.opaak(s)
    return soort, licht, op


def oppervlak(soort, v):
    """stand surface per cell (y index = the cell the feet are in): y.0 on a full block below, y.5 on a slab IN the cell, y-.5 for a
    slab below? (no: a slab below means the cell below is the feet cell). -> float array, nan = no stand."""
    s_cel = soort[v]
    s_onder = np.zeros_like(s_cel)
    s_onder[:, 1:] = s_cel[:, :-1]
    s_boven = np.zeros_like(s_cel)
    s_boven[:, :-1] = s_cel[:, 1:]
    y = np.arange(v.shape[1])[None, :, None].astype(np.float32)
    opp = np.full(v.shape, np.nan, np.float32)
    vrij_boven = (s_boven == 0)
    # feet in a free cell on a full block / stairs / something low and solid
    m = (s_cel == 0) & np.isin(s_onder, (1, 3, 6)) & vrij_boven
    opp[m] = np.broadcast_to(y, v.shape)[m]
    # feet in a bottom-slab cell (standing on the slab, y + .5) with two free above
    s_boven2 = np.zeros_like(s_cel)
    s_boven2[:, :-2] = s_cel[:, 2:]
    m2 = (s_cel == 2) & (s_boven == 0) & (s_boven2 == 0)
    opp[m2] = (np.broadcast_to(y, v.shape) + .5)[m2]
    m3 = (s_cel == 3) & (s_boven == 0) & (s_boven2 == 0)       # on a stair block (its top), counts as a half step from both sides
    opp[m3] = (np.broadcast_to(y, v.shape) + .75)[m3]
    return opp


def licht_veld(v, licht, op):
    L = licht[v].astype(np.int16)
    door = ~op[v]
    for _ in range(15):
        n = L.copy()
        for ax in (0, 1, 2):
            for d in (1, -1):
                s = np.roll(L, d, axis=ax) - 1
                n = np.maximum(n, s)
        L = np.where(door, np.maximum(L, n), L)
    return L


def main():
    t0 = time.time()
    W = H.laad_venster(H.TEGELS)
    W.R2 = H.regio(W)
    base = H.laad_venster(H.LAND)
    hl, holte = H.hal_lucht(base)
    pal = W.pal
    soort, licht, op = eigenschappen(pal)
    v = W.v
    uit = []
    # 4. fluids
    s = soort[v]
    vl = s == 5
    lucht = s == 0
    nb = np.zeros_like(lucht)
    nb[1:] |= lucht[:-1]
    nb[:-1] |= lucht[1:]
    nb[:, :, 1:] |= lucht[:, :, :-1]
    nb[:, :, :-1] |= lucht[:, :, 1:]
    nb[:, 1:] |= lucht[:, :-1]
    lek = vl & nb & W.R2[:, None, :]
    uit.append(f"fluids: {int(lek.sum())} fluid cells with air beside/under them (must be 0); lava above y 11: "
               f"{int((vl[:, 12:] & W.R2[:, None, :]).sum())}")
    if lek.any():
        xs, ys, zs = np.nonzero(lek)
        uit.append("  e.g. " + ", ".join(f"({x + H.X0},{y},{z + H.Z0})" for x, y, z in list(zip(xs, ys, zs))[:8]))
    # 5. skin: the hall's air (as built) must not reach the hollow inside of the mountain anywhere
    from scipy import ndimage as nd
    lab, _ = nd.label(soort[v] == 0)
    c = lab[H.HART_PUNT[0] - H.X0, H.HART_PUNT[1], H.HART_PUNT[2] - H.Z0]
    gat = (lab == c) & holte
    uit.append(f"skin: the hall's air is one closed space of {int((lab == c).sum())} cells (land: {int(hl.sum())}); cells of the "
               f"hollow inside in it: {int(gat.sum())} (only the carved drill holes; a leak would add millions)")
    if gat.any():
        xs_, ys_, zs_ = np.nonzero(gat)
        uit.append("  e.g. " + ", ".join(f"({x + H.X0},{y},{z + H.Z0})" for x, y, z in list(zip(xs_, ys_, zs_))[:8]))
    del lab
    # 1. walking graph
    opp = oppervlak(soort, v)
    route = np.load(H.ROUTE)["route"] if os.path.exists(H.ROUTE) else np.zeros((0, 3), int)
    gebouwd = np.zeros(v.shape, bool)
    for x, y, z in route:
        i, k = x - H.X0, z - H.Z0
        for yy in (y - 1, y):
            if 0 <= yy < v.shape[1]:
                gebouwd[i, yy, k] = True
    stand = ~np.isnan(opp) & W.R2[:, None, :]
    xs, ys, zs = np.nonzero(stand)
    key = (xs.astype(np.int64) * 400 + ys) * 1000 + zs
    orde = np.argsort(key)
    ks = key[orde]
    hgt = opp[xs, ys, zs]
    rows, cols, sprong, kop = [], [], [], []
    for dx, dz in ((1, 0), (0, 1)):
        for dy in (-1, 0, 1):
            kk = ((xs + dx).astype(np.int64) * 400 + ys + dy) * 1000 + zs + dz
            pos = np.clip(np.searchsorted(ks, kk), 0, len(ks) - 1)
            hit = ks[pos] == kk
            j = orde[pos[hit]]
            i = np.nonzero(hit)[0]
            d = np.abs(hgt[i] - hgt[j])
            ok = d <= 1.0
            rows.append(i[ok])
            cols.append(j[ok])
            # a full-block rise on a built route
            gi, gj = gebouwd[xs[i], ys[i], zs[i]], gebouwd[xs[j], ys[j], zs[j]]
            b = ok & (d > .75) & gi & gj
            sprong.extend(zip(xs[i][b] + H.X0, ys[i][b], zs[i][b] + H.Z0, d[b]))
            b = ok & (d > .75) & (gi ^ gj)
            kop.extend(zip(xs[i][b] + H.X0, ys[i][b], zs[i][b] + H.Z0, d[b]))
    from scipy.sparse import coo_matrix
    from scipy.sparse.csgraph import connected_components
    r = np.concatenate(rows)
    c = np.concatenate(cols)
    n = len(xs)
    _, lab = connected_components(coo_matrix((np.ones(len(r), np.int8), (r, c)), shape=(n, n)), directed=False)

    def vind(x, y, z, straal=1):
        best = None
        for dx in range(-straal, straal + 1):
            for dz in range(-straal, straal + 1):
                for dy in (0, -1, 1, 2):
                    kk = ((x + dx - H.X0) * 400 + y + dy) * 1000 + z + dz - H.Z0
                    p = np.searchsorted(ks, kk)
                    if p < len(ks) and ks[p] == kk:
                        q = orde[p]
                        if best is None or abs(dx) + abs(dz) + abs(dy) < best[1]:
                            best = (q, abs(dx) + abs(dz) + abs(dy))
        return best[0] if best else None
    start = vind(5118, 70, -3126, 2)
    ref = lab[start] if start is not None else -1
    uit.append(f"walk graph: {n} stand cells; start (gallery 3-5 mouth) {'found' if start is not None else 'NOT FOUND'}")
    ank = json.load(open(H.PLEKKEN, encoding="utf-8"))["plekken"]
    niet = []
    for k, (x, y, z) in sorted(ank.items()):
        if k == "zone10_bergeshart" or k.startswith("zone10_kampvuur_"):
            q = vind(x, y, z, 3)
        elif k.startswith("zone10_kristal_"):
            q = vind(x, y, z, 3)
        else:
            q = vind(x, y, z, 1)
        if q is None or lab[q] != ref:
            niet.append(k)
    uit.append(f"anchors reached on foot: {len(ank) - len(niet)}/{len(ank)}" + (f"; NOT: {niet}" if niet else ""))
    # 2. half steps
    uit.append(f"half steps: {len(sprong)} full-block rises inside built routes" + ("" if not sprong else ": " + ", ".join(
        f"({x},{y},{z})" for x, y, z, _ in sprong[:12])))
    uit.append(f"route heads: {len(kop)} full-block rises between a built route and other ground" + ("" if not kop else ": " + ", ".join(
        f"({x},{y},{z})" for x, y, z, _ in kop[:16])))
    # 3. light
    L = licht_veld(v, licht, op)
    rl = np.array([L[x - H.X0, y, z - H.Z0] for x, y, z in route]) if len(route) else np.zeros(0)
    if len(rl):
        uit.append(f"light on {len(rl)} route cells: >= 7 {100 * (rl >= 7).mean():.1f} %, min {rl.min()}, median {int(np.median(rl))}")
        d = route[rl < 7]
        if len(d):
            from collections import Counter
            cnt = Counter((int(x) // 16 * 16, int(z) // 16 * 16) for x, y, z in d)
            uit.append("  dark cells per 16x16 (x, z): " + ", ".join(f"{k}:{v}" for k, v in cnt.most_common(14)))
    for k, (x, y, z) in sorted(ank.items()):
        if k.startswith(("zone10_steentje", "zone10_boorgat", "zone10_hart", "zone10_boortoren", "zone10_kristalstemmen")):
            uit.append(f"  light at {k}: {int(L[x - H.X0, y, z - H.Z0])}")
    tekst = "\n".join(uit)
    print(tekst)
    with open(os.path.join(H.VR, "_cache", "hal5_check.txt"), "w", encoding="utf-8") as f:
        f.write(tekst + "\n")
    if "--kaart" in sys.argv:
        kaart(W, hl, ank, sys.argv[sys.argv.index("--kaart") + 1])
    print(f"hal5 check: {time.time() - t0:.0f} s")


KLEUR = [("lava", (255, 120, 20)), ("froglight", (250, 225, 245)), ("pink_stained", (245, 140, 200)), ("magenta_stained", (200, 60, 180)),
         ("pink", (220, 100, 150)), ("magenta", (150, 70, 110)), ("amethyst", (150, 100, 200)), ("purpur", (170, 120, 170)),
         ("calcite", (225, 225, 225)), ("quartz", (235, 230, 225)), ("white", (240, 240, 240)), ("moss", (90, 130, 50)),
         ("lichen", (120, 170, 110)), ("light_gray", (160, 160, 160)), ("gray", (90, 90, 95)), ("iron", (200, 200, 205)),
         ("andesite", (140, 140, 140)), ("polished_deepslate", (70, 70, 78)), ("deepslate_tiles", (55, 55, 60)), ("deepslate_brick", (60, 60, 66)),
         ("blackstone", (35, 30, 35)), ("basalt", (50, 50, 55)), ("spruce", (110, 80, 50)), ("wool", (230, 230, 230)), ("campfire", (255, 160, 40)),
         ("lantern", (255, 210, 90)), ("barrel", (120, 90, 50)), ("cauldron", (60, 60, 60)), ("tuff", (105, 105, 95)), ("deepslate", (80, 80, 85)),
         ("stone", (120, 120, 120)), ("cobble", (110, 110, 110))]


def kaart(W, hl, ank, png):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    kl = np.zeros((len(W.pal), 3), np.uint8)
    for i, s in enumerate(W.pal):
        n = s.split("[")[0].split(":")[-1]
        for k, c in KLEUR:
            if k in n:
                kl[i] = c
                break
        else:
            kl[i] = (130, 120, 110) if i else (0, 0, 0)
    any_ = hl.any(1)
    hi = np.where(any_, hl.shape[1] - 1 - np.argmax(hl[:, ::-1, :], 1), -1)
    ys = np.arange(W.v.shape[1])[None, :, None]
    onder = (ys < hi[:, None, :]) & (W.v > 0)
    top = np.where(onder.any(1), W.v.shape[1] - 1 - np.argmax(onder[:, ::-1, :], 1), 0)
    ids = np.take_along_axis(W.v, top[:, None, :], 1)[:, 0, :]
    img = kl[ids].astype(float)
    img *= (0.45 + 0.55 * np.clip((top - 6) / 200, 0, 1))[:, :, None]
    img[~any_] = (25, 22, 28)
    fig, ax = plt.subplots(figsize=(20, 15))
    ax.imshow(np.transpose(img, (1, 0, 2)).astype(np.uint8), origin="upper", extent=(H.X0, H.X0 + W.v.shape[0], H.Z0 + W.v.shape[2], H.Z0))
    for k, (x, y, z) in ank.items():
        ax.plot(x + .5, z + .5, "c.", ms=4)
        ax.text(x + 1, z, k.replace("zone10_", ""), fontsize=6, color="cyan")
    ax.set_xlim(4870, 5320)
    ax.set_ylim(-3080, -3445)
    plt.savefig(png, dpi=90, bbox_inches="tight")


if __name__ == "__main__":
    main()
