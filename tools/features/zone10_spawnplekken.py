"""
Zone 10, slice wezens: the spawn spots of the creatures, placed on the REAL floors of the built halls (the tiles), written as data:
src/main/resources/data/guhs/vadsrijk/zone10/wezens/spawnplekken.json (read by Z10WezensPlekken; without the file the Java falls back to
points of the area shapes).

For every spot of SPOTS: the wished point (a fraction of the hall's oval, a fraction along a gallery strip, or an anchor + offset), then the
best stand cell near it that is
  * walkable from the entrance (the walk graph of tools/vadsrijk/zone10/bereik10.py: steps of at most one, no falls, no lava),
  * inside its own WILD area (the area lookup of Z10WereldPlekken, the same json files in the same order), never in a town, rest area,
    boss arena, the quay, the empty mountain,
  * at least 3 blocks from lava and 12 from a zone-10 campfire,
with a cave band round it (y-4 .. y+6) in which the top-down floor search of kern Spawners lands on such cells in most columns of the circle.
Rerun when a hall changes its floors:  PYTHONPATH="tools;tools/features" python -B tools/features/zone10_spawnplekken.py [--check]
"""
import json
import math
import os
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HIER))
Z10 = os.path.join(ROOT, "tools", "vadsrijk", "zone10")
for p in (Z10, os.path.join(ROOT, "tools", "vadsrijk", "audit")):
    if p not in sys.path:
        sys.path.insert(0, p)
import tegellezer as TL  # noqa: E402
import bereik10 as BR  # noqa: E402

PL = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "plekken")
UIT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "wezens", "spawnplekken.json")
BRONNEN = ["contract", "land", "hal1", "hal2", "hal3", "hal4", "hal5", "hal6", "hal7", "verhaal", "kerker", "raid"]
ONDER, BOVEN = 4, 6
LAVA_VRIJ, VUUR_VRIJ = 3, 12

# id, area, wish (("ovaal", u, v) | ("strook", t) | ("anker", id, dx, dz)), height anchor (None = the area's own anchor), radius, kinds
SPOTS = [
    ("gal12_a", "zone10_gal_12", ("strook", 0.3), None, 9, {"grotvleermuis": 3}),
    ("gal12_b", "zone10_gal_12", ("strook", 0.75), None, 9, {"grotvleermuis": 3, "rotsrol": 2}),
    ("glim_eiland", "zone10_glimgrot", ("anker", "zone10_vleermuiseiland", 0, 0), "zone10_vleermuiseiland", 10, {"grotvleermuis": 3}),
    ("glim_noord", "zone10_glimgrot", ("ovaal", 0.45, 0.3), None, 11, {"grotvleermuis": 3}),
    ("glim_west", "zone10_glimgrot", ("ovaal", -0.35, -0.45), None, 11, {"grotvleermuis": 2, "kristalkruiper": 3}),
    ("glim_woud", "zone10_glimgrot", ("anker", "zone10_zwammenwoud", 0, 0), "zone10_zwammenwoud", 10, {"kristalkruiper": 4}),
    ("gal23_a", "zone10_gal_23", ("strook", 0.25), None, 8, {"rotsrol": 3}),
    ("gal23_b", "zone10_gal_23", ("strook", 0.8), None, 8, {"grotvleermuis": 2}),
    ("dieptal_west", "zone10_dieptal", ("ovaal", -0.75, 0), "zone10_schacht13", 10, {"boorkever": 3}),
    ("dieptal_oost", "zone10_dieptal", ("ovaal", 0.75, 0), "zone10_smidse", 10, {"boorkever": 3, "persknecht": 2}),
    ("dieptal_noord", "zone10_dieptal", ("ovaal", 0, 0.75), "zone10_lorrietoren", 10, {"rotsrol": 3, "persknecht": 2}),
    ("dieptal_zuid", "zone10_dieptal", ("ovaal", -0.35, -0.75), "zone10_mijnbel", 10, {"rotsrol": 3}),
    ("gal35_a", "zone10_gal_35", ("strook", 0.3), None, 9, {"kristalkruiper": 3}),
    ("gal35_b", "zone10_gal_35", ("strook", 0.75), None, 9, {"boorkever": 3}),
    ("rijk_1", "zone10_vergeten_rijk", ("ovaal", -0.5, 0.6), None, 11, {"stofmot": 2, "echootje": 1}),
    ("rijk_2", "zone10_vergeten_rijk", ("ovaal", 0.3, 0.6), None, 11, {"stofmot": 2, "echootje": 1}),
    ("rijk_3", "zone10_vergeten_rijk", ("ovaal", -0.3, -0.6), None, 11, {"stofmot": 2, "echootje": 1}),
    ("rijk_4", "zone10_vergeten_rijk", ("ovaal", 0.5, -0.6), None, 11, {"stofmot": 2, "echootje": 1}),
    ("kath_a", "zone10_kathedraal", ("ovaal", 0.6, 0.45), None, 11, {"kristalkruiper": 2, "boorknecht": 3}),
    ("kath_b", "zone10_kathedraal", ("ovaal", 0.6, -0.45), None, 11, {"kristalkruiper": 2, "lavasalamander": 2}),
    ("kath_c", "zone10_kathedraal", ("ovaal", 0, 0.7), None, 11, {"kristalkruiper": 2, "boorkever": 2}),
    ("kath_d", "zone10_kathedraal", ("ovaal", 0, -0.7), None, 11, {"boorkever": 2, "boorknecht": 3}),
    ("kath_e", "zone10_kathedraal", ("ovaal", -0.45, -0.6), None, 11, {"boorkever": 2, "boorknecht": 2, "lavasalamander": 2}),
    ("gal56_a", "zone10_gal_56", ("strook", 0.12), None, 8, {"lavasalamander": 2, "persknecht": 2}),
    ("pers_1", "zone10_pers_buiten", ("ovaal", 0.6, 0.5), "zone10_pers", 11, {"lavasalamander": 3, "persknecht": 2}),
    ("pers_2", "zone10_pers_buiten", ("ovaal", -0.6, 0.5), "zone10_pers", 11, {"persknecht_stoker": 2, "persknecht_stempelaar": 2}),
    ("pers_3", "zone10_pers_buiten", ("ovaal", 0.6, -0.5), "zone10_pers", 11, {"lavasalamander": 3, "persknecht_stoker": 2}),
    ("pers_4", "zone10_pers_buiten", ("ovaal", -0.6, -0.5), "zone10_pers", 11, {"persknecht": 2, "persknecht_stempelaar": 2}),
    ("gal67_a", "zone10_gal_67", ("strook", 0.25), None, 9, {"persknecht": 2, "persknecht_stempelaar": 2}),
    ("gal67_b", "zone10_gal_67", ("strook", 0.8), None, 9, {"persknecht_stoker": 2}),
]
# outside, open air (no cave band)
BUITEN = [("bok", "zone10_flank_oost", ("anker", "zone10_flank_oost", 0, 0), 6, {"oude_bok": 1})]


# ------------------------------------------------------------------ the areas (as Z10WereldPlekken)
def lees_plekken():
    plekken, gebieden = {}, []
    for b in BRONNEN:
        p = os.path.join(PL, b + ".json")
        if not os.path.exists(p):
            continue
        o = json.load(open(p, encoding="utf-8"))
        plekken.update({k: tuple(v) for k, v in o.get("plekken", {}).items()})
        for g in o.get("gebieden", []):
            oud = [i for i, x in enumerate(gebieden) if x["id"] == g["id"]]
            if oud:
                gebieden[oud[-1]] = g
            elif gebieden and gebieden[-1]["id"] == "zone10_berg":
                gebieden.insert(len(gebieden) - 1, g)
            else:
                gebieden.append(g)
    return plekken, gebieden


def bevat(g, x, y, z):
    lo, hi = g.get("minY", -2048), g.get("maxY", 4096)
    if not (lo <= y <= hi):
        return False
    v = g["vorm"]
    if v == "ovaal":
        r = math.radians(g["richting"])
        dx, dn = x - (g["cx"] + .5), (g["cz"] + .5) - z
        u, w = dx * math.cos(r) + dn * math.sin(r), -dx * math.sin(r) + dn * math.cos(r)
        return (u / (g["lengte"] / 2)) ** 2 + (w / (g["breedte"] / 2)) ** 2 <= 1
    if v == "rond":
        return math.hypot(x - g["cx"] - .5, z - g["cz"] - .5) <= g["straal"] + .5
    if v == "strook":
        pt = g["punten"]
        for i in range(len(pt) - 1):
            ax, az = pt[i][0] + .5, pt[i][1] + .5
            vx, vz = pt[i + 1][0] - pt[i][0], pt[i + 1][1] - pt[i][1]
            l2 = vx * vx + vz * vz
            t = 0 if l2 == 0 else max(0, min(1, ((x - ax) * vx + (z - az) * vz) / l2))
            if math.hypot(ax + t * vx - x, az + t * vz - z) <= g["half"]:
                return True
        return False
    return g["x1"] <= x <= g["x2"] + 1 and g["z1"] <= z <= g["z2"] + 1


def bevat_np(g, x, y, z):
    lo, hi = g.get("minY", -2048), g.get("maxY", 4096)
    m = (y >= lo) & (y <= hi)
    v = g["vorm"]
    if v == "ovaal":
        r = math.radians(g["richting"])
        dx, dn = x - (g["cx"] + .5), (g["cz"] + .5) - z
        u, w = dx * math.cos(r) + dn * math.sin(r), -dx * math.sin(r) + dn * math.cos(r)
        return m & ((u / (g["lengte"] / 2)) ** 2 + (w / (g["breedte"] / 2)) ** 2 <= 1)
    if v == "rond":
        return m & (np.hypot(x - g["cx"] - .5, z - g["cz"] - .5) <= g["straal"] + .5)
    if v == "strook":
        pt, b = g["punten"], np.zeros(len(x), bool)
        for i in range(len(pt) - 1):
            ax, az = pt[i][0] + .5, pt[i][1] + .5
            vx, vz = pt[i + 1][0] - pt[i][0], pt[i + 1][1] - pt[i][1]
            l2 = vx * vx + vz * vz
            t = np.zeros(len(x)) if l2 == 0 else np.clip(((x - ax) * vx + (z - az) * vz) / l2, 0, 1)
            b |= np.hypot(ax + t * vx - x, az + t * vz - z) <= g["half"]
        return m & b
    return m & (x >= g["x1"]) & (x <= g["x2"] + 1) & (z >= g["z1"]) & (z <= g["z2"] + 1)


def gebied_np(gebieden, x, y, z):
    """index of the first area that holds each point (-1 = none)."""
    uit = np.full(len(x), -1)
    for i, g in enumerate(gebieden):
        vrij = uit < 0
        if vrij.any():
            h = np.zeros(len(x), bool)
            h[vrij] = bevat_np(g, x[vrij], y[vrij], z[vrij])
            uit[h] = i
    return uit


def gebied(gebieden, x, y, z):
    for g in gebieden:
        if bevat(g, x, y, z):
            return g
    return None


def wens(g, w, plekken):
    if w[0] == "anker":
        a = plekken.get(w[1])
        if a:
            return a[0] + w[2], a[2] + w[3]
        w = ("ovaal", 0, 0) if g["vorm"] == "ovaal" else ("strook", .5)
    if w[0] == "ovaal" and g["vorm"] == "ovaal":
        r = math.radians(g["richting"])
        uu, vv = w[1] * g["lengte"] / 2, w[2] * g["breedte"] / 2
        dx, dn = uu * math.cos(r) - vv * math.sin(r), uu * math.sin(r) + vv * math.cos(r)
        return g["cx"] + .5 + dx, g["cz"] + .5 - dn
    if w[0] == "strook" and g["vorm"] == "strook":
        pt = g["punten"]
        lens = [math.hypot(pt[i + 1][0] - pt[i][0], pt[i + 1][1] - pt[i][1]) for i in range(len(pt) - 1)]
        rest = w[1] * sum(lens)
        for i, l in enumerate(lens):
            if rest <= l or i == len(lens) - 1:
                f = 0 if l == 0 else min(1, rest / l)
                return pt[i][0] + f * (pt[i + 1][0] - pt[i][0]), pt[i][1] + f * (pt[i + 1][1] - pt[i][1])
            rest -= l
    if "cx" in g:
        return g["cx"], g["cz"]
    return (g.get("x1", 0) + g.get("x2", 0)) / 2, (g.get("z1", 0) + g.get("z2", 0)) / 2


# ------------------------------------------------------------------ the world
def lava_lijst():
    pts = []
    for tx in range(BR.TX0, BR.TX1 + 1):
        for tz in range(BR.TZ0, BR.TZ1 + 1):
            p = os.path.join(BR.BA.TEGELS, f"t_{tx}_{tz}.nbt")
            if not os.path.exists(p):
                continue
            pal, (xs, ys, zs, st) = TL.lees(p)
            lava = np.array([s.split("[")[0].endswith("lava") for s in pal])
            m = lava[st]
            if m.any():
                pts.append(np.stack([xs[m] + tx * 64, ys[m], zs[m] + tz * 64], 1))
    return np.concatenate(pts) if pts else np.zeros((0, 3), int)


def main():
    t0 = time.time()
    plekken, gebieden = lees_plekken()
    xs, ys, zs = BR.knopen()
    lab = BR.componenten(xs, ys, zs)
    ref = lab[BR.dichtst(xs, ys, zs, plekken["zone10_onderdak"])[0]]
    hoofd = (lab == ref) & ~BR.WAT
    print(f"walk graph: {len(xs)} nodes, main component {int(hoofd.sum())} ({time.time() - t0:.0f} s)", flush=True)
    lava = lava_lijst()
    from scipy.spatial import cKDTree
    lava_boom = cKDTree(lava) if len(lava) else None
    vuren = [plekken[k] for k in plekken if k.startswith("zone10_kampvuur_")]
    hx, hy, hz = xs[hoofd], ys[hoofd], zs[hoofd]
    # what every main node is: its area, lava-free, campfire-free
    ok = np.ones(len(hx), bool)
    if lava_boom is not None:
        d, _ = lava_boom.query(np.stack([hx, hy, hz], 1), distance_upper_bound=LAVA_VRIJ + .5)
        ok &= ~np.isfinite(d)
    for v in vuren:
        ok &= ~((np.hypot(hx - v[0], hz - v[2]) <= VUUR_VRIJ) & (np.abs(hy - v[1]) <= 16))
    gid_van = gebied_np(gebieden, hx + .5, hy + .5, hz + .5)
    ks_alle = np.sort(BR.sleutel(xs, ys, zs))
    uit, fout, gebruikt = [], [], []
    for sid, gid, w, hanker, straal, wezens in SPOTS:
        gi = next((i for i, x in enumerate(gebieden) if x["id"] == gid), None)
        if gi is None:
            fout.append(f"{sid}: no area {gid}")
            continue
        g = gebieden[gi]
        wx, wz = wens(g, w, plekken)
        hy0 = (plekken.get(hanker) or plekken.get(gid) or (0, g.get("minY", 60) + 8, 0))[1]
        goedm = ok & (gid_van == gi) & (g["soort"] == "wild")
        ks_goed = np.sort(BR.sleutel(hx[goedm], hy[goedm], hz[goedm]))
        idx = np.nonzero(goedm & (np.hypot(hx - wx, hz - wz) <= 70))[0]
        if len(idx) > 400:
            idx = idx[np.random.default_rng(1).choice(len(idx), 400, replace=False)]
        kol = [(dx, dz) for dx in range(-straal, straal + 1, 2) for dz in range(-straal, straal + 1, 2) if dx * dx + dz * dz <= straal * straal]
        kdx, kdz = np.array([c[0] for c in kol]), np.array([c[1] for c in kol])
        dys = np.arange(BOVEN, -ONDER - 1, -1)
        best, bs = None, -1e9
        for i in idx:
            x, y, z = int(hx[i]), int(hy[i]), int(hz[i])
            if any(math.hypot(x - u[0], z - u[2]) < u[3] + straal + 4 and abs(y - u[1]) < 12 for u in gebruikt):
                continue
            X = np.repeat(x + kdx, len(dys)); Z = np.repeat(z + kdz, len(dys)); Y = np.tile(y + dys, len(kol))
            k = BR.sleutel(X, Y, Z)
            pos = np.clip(np.searchsorted(ks_alle, k), 0, len(ks_alle) - 1)
            is_node = (ks_alle[pos] == k).reshape(len(kol), len(dys))
            eerste = np.where(is_node.any(1), is_node.argmax(1), -1)          # (kern: the first stand spot from the top of the band)
            kk = k.reshape(len(kol), len(dys))[np.arange(len(kol)), np.maximum(eerste, 0)]
            pos2 = np.clip(np.searchsorted(ks_goed, kk), 0, max(0, len(ks_goed) - 1))
            goed = (eerste >= 0) & (len(ks_goed) > 0) & (ks_goed[pos2] == kk) if len(ks_goed) else np.zeros(len(kol), bool)
            frac = goed.sum() / len(kol)
            s = frac * 100 - math.hypot(x - wx, z - wz) * 0.6 - abs(y - hy0) * 0.3
            if frac >= 0.45 and s > bs:
                bs, best = s, (x, y, z, frac)
        if best is None:
            fout.append(f"{sid}: no good floor near the wish in {gid}")
            continue
        x, y, z, frac = best
        gebruikt.append((x, y, z, straal))
        l = (g.get("minY", -2048), g.get("maxY", 4096))
        uit.append({"id": sid, "gebied": gid, "centrum": [x, y, z], "straal": straal, "minY": max(l[0], y - ONDER), "maxY": min(l[1], y + BOVEN),
                    "grot": True, "wezens": wezens, "vloer": round(float(frac), 2)})
        print(f"  {sid:14s} {gid:22s} ({x},{y},{z}) floor {frac:.0%}, {math.hypot(x - wx, z - wz):.0f} from the wish", flush=True)
    for sid, gid, w, straal, wezens in BUITEN:
        g = next((x for x in gebieden if x["id"] == gid), None)
        a = plekken.get(w[1])
        if g is None or a is None:
            fout.append(f"{sid}: no area/anchor")
            continue
        uit.append({"id": sid, "gebied": gid, "centrum": list(a), "straal": straal, "minY": -2048, "maxY": 4096, "grot": False, "wezens": wezens})
    if fout:
        print("PROBLEMS:", *fout, sep="\n  ")
    if "--check" not in sys.argv:
        os.makedirs(os.path.dirname(UIT), exist_ok=True)
        with open(UIT, "w", encoding="utf-8", newline="\n") as f:
            json.dump({"bron": "tools/features/zone10_spawnplekken.py", "plekken": uit}, f, ensure_ascii=False, indent=1)
            f.write("\n")
    print(f"zone10_spawnplekken: {len(uit)} spots, {len(fout)} problems ({time.time() - t0:.0f} s)")
    return 1 if fout else 0


if __name__ == "__main__":
    sys.exit(main())
