"""
Zone 11 Het Keizerrijk, slice wezens: the spawn spots of the creatures and the places of the non-enemies, written as DATA:
src/main/resources/data/guhs/vadsrijk/zone11/wezens/spawnplekken.json (read by Z11WezensPlekken).

Every spot is a WISH in an area of zone11/plekken/*.json (read in Z11WereldPlekken's order: contract, land, land1..4, verhaal, raid, finale;
a later file wins per id): a point (x, z), an anchor + offset, or polar round the Schaal (radius, angle). Then:
  * the spot must lie in its own WILD area (first match wins, like the Java), never in a town, rest area, the empty land or a boss arena,
    at least 12 from a zone-11 campfire anchor and 6 + its radius from any town / rest / boss area;
  * its height: where the land of that ring is BUILT (a land json with "gebouwd": true, or --tegels), the best standing floor near the wish
    in the tiles (solid block, two free above, not water / lava / leaves / a fence), searched in a band round the wished height; otherwise the
    preliminary height: land I open air, land II y 100, Grauwhoven the terrace of its radius (y 104..125 in steps of 3, BOUWPLAN11 2.3), the
    stairs and the barracks the height of their anchors;
  * a cave band round that height (grot: minY..maxY) everywhere except land I (open air), so nothing spawns on a roof, a tank or a statue.
Rerun when land1..4 change their floors:  PYTHONPATH="tools;tools/features" python -B tools/features/zone11_spawnplekken.py [--check] [--tegels]
"""
import json
import math
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HIER))
PL = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken")
UIT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "wezens", "spawnplekken.json")
TEGELS = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
BRONNEN = ["contract", "land", "land1", "land2", "land3", "land4", "verhaal", "raid", "finale"]
MIDDEN = (6380, -3640)
MUUR = {1: 620, 2: 440, 3: 290, 4: 150}
ZONE11 = (5440, -4032, 6847, -2497)
VUUR_VRIJ, VEILIG_VRIJ = 12, 6

# ---- the spots: id, area, wish, radius, kinds ------------------------------------------------------------------------------------------
# wish: ("xz", x, z) | ("anker", id, dx, dz) | ("pool", radius, degrees; 0 = east, 90 = south)
SPOTS = [
    # land I: the meadows, roads and fields between the six villages (open air)
    ("l1_weg_zuchtdorp", "zone11_land1", ("xz", 5900, -2900), 10, {"leegkraai": 3, "holschaap": 4}),
    ("l1_weg_grauwbroek", "zone11_land1", ("xz", 6150, -2700), 10, {"leegkraai": 3, "dorpsteller": 2}),
    ("l1_weg_stilleveen", "zone11_land1", ("xz", 6470, -2840), 10, {"leegkraai": 3, "holschaap": 4}),
    ("l1_weg_kruimelkuil", "zone11_land1", ("xz", 6300, -2720), 10, {"leegkraai": 2, "dorpsteller": 2}),
    ("l1_akker_hoeve", "zone11_land1", ("xz", 5850, -3150), 10, {"holschaap": 4, "dorpsteller": 2}),
    ("l1_akker_mageroord", "zone11_land1", ("xz", 6600, -2780), 10, {"leegkraai": 2, "holschaap": 3}),
    ("l1_weide_kudde", "zone11_land1", ("xz", 6260, -2960), 10, {"holschaap": 4, "leegkraai": 2}),
    ("rg1", "zone11_restgrauw_1", ("anker", "zone11_restgrauw_1", 0, 0), 12, {"leegkraai": 6, "holschaap": 3, "dorpsteller": 2}),
    # land II: the Pompgordel (y 100, sheds and tanks: a band)
    ("l2_molen_a", "zone11_pluismolen", ("anker", "zone11_pluismolen", -8, 10), 8, {"pluisspook": 3, "pompknecht": 1}),
    ("l2_molen_b", "zone11_pluismolen", ("anker", "zone11_pluismolen", 10, -13), 8, {"pluisspook": 3}),
    ("l2_zuid_a", "zone11_land2", ("anker", "zone11_pomp_zuid", -15, 15), 9, {"pijpslang": 3, "pompknecht": 2}),
    ("l2_zuid_b", "zone11_land2", ("anker", "zone11_pomp_zuid", 15, -15), 9, {"pijpslang": 3, "pompknecht": 2}),
    ("l2_fabriek", "zone11_stempelfabriek", ("anker", "zone11_stempelfabriek", 0, 0), 9, {"pompknecht": 2, "pijpslang": 2}),
    ("l2_ketels", "zone11_kaasgasketels", ("anker", "zone11_kaasgasketels", 0, 0), 8, {"pijpslang": 2, "pluisspook": 2}),
    ("l2_noord", "zone11_land2", ("xz", 5880, -3660), 9, {"pijpslang": 2, "pluisspook": 2}),
    ("l2_oost", "zone11_land2", ("anker", "zone11_pomp_oost", -15, 15), 9, {"pijpslang": 2, "pompknecht": 2}),
    ("l2_west", "zone11_land2", ("xz", 5950, -3400), 9, {"pluisspook": 2, "pompknecht": 2}),
    ("l2_midden", "zone11_land2", ("xz", 6350, -3120), 9, {"pijpslang": 2, "pluisspook": 2}),
    ("rg2_a", "zone11_restgrauw_2", ("anker", "zone11_restgrauw_2", -10, 0), 10, {"pluisspook": 6, "pompknecht": 2}),
    ("rg2_b", "zone11_restgrauw_2", ("anker", "zone11_restgrauw_2", 10, 0), 10, {"pijpslang": 6, "pompknecht": 2}),
    # land III: Grauwhoven (a band per terrace) and the Stempelpaleis
    ("l3_wachtrij", "zone11_stad", ("xz", 6300, -3240), 7, {"posterschim": 2, "holhond": 2}),
    ("l3_oost", "zone11_stad", ("xz", 6480, -3330), 7, {"holhond": 2, "klerk": 2}),
    ("l3_loket", "zone11_stad", ("xz", 6230, -3330), 7, {"posterschim": 2, "stempelaar": 2}),
    ("l3_west", "zone11_stad", ("xz", 6100, -3380), 7, {"holhond": 2, "klerk": 2}),
    ("l3_omroep", "zone11_stad", ("xz", 6050, -3530), 7, {"holhond": 2, "posterschim": 2}),
    ("l3_kleur", "zone11_stad", ("xz", 6680, -3500), 7, {"holhond": 2, "stempelaar": 2}),
    ("paleis_oost", "zone11_stempelpaleis", ("xz", 6026, -3600), 6, {"posterschim": 3}),          # (the archive: land3, floor 113, south of the rotunda)
    ("paleis_west", "zone11_stempelpaleis", ("xz", 6004, -3580), 6, {"posterschim": 3}),
    ("rg3", "zone11_restgrauw_3", ("anker", "zone11_restgrauw_3", 0, 0), 9, {"holhond": 6, "posterschim": 2, "klerk": 2}),
    # land IV: De Hongertrappen (the landings) and De Grijpkazerne
    ("l4_trede2", "zone11_trappen", ("anker", "zone11_offerschaal_2", 5, 3), 7, {"holle_wachter": 2, "grijper": 1}),
    ("l4_trede4", "zone11_trappen", ("anker", "zone11_offerschaal_4", 5, 3), 7, {"holle_wachter": 2}),
    ("l4_trede6", "zone11_trappen", ("anker", "zone11_offerschaal_6", 5, 3), 7, {"holle_wachter": 2, "grijper": 1}),
    ("l4_trede8", "zone11_trappen", ("anker", "zone11_offerschaal_8", 5, 3), 7, {"holle_wachter": 2, "grijper": 1}),
    ("l4_trede10", "zone11_trappen", ("anker", "zone11_offerschaal_10", 5, -3), 7, {"holle_wachter": 1, "grijper": 1}),
    ("kazerne_a", "zone11_kazerne", ("anker", "zone11_kazerne", 0, 0), 5, {"grijper": 3}),        # (the shed: a strip ~40 x 20 along 206 degrees)
    ("kazerne_b", "zone11_kazerne", ("anker", "zone11_kazerne", -4, -10), 5, {"grijper": 3}),
    ("kazerne_c", "zone11_kazerne", ("anker", "zone11_kazerne", 6, 12), 5, {"grijper": 3}),
    ("rg4_a", "zone11_restgrauw_4", ("anker", "zone11_restgrauw_4", -9, 0), 9, {"holle_wachter": 6}),
    ("rg4_b", "zone11_restgrauw_4", ("anker", "zone11_restgrauw_4", 9, 0), 9, {"grijper": 6}),
]
# land I is open air (no band)
OPEN = {"zone11_land1", "zone11_restgrauw_1"}
# a tighter band where something stands above the floor (the cages of De Grijpkazerne hang 2 above it): (below, above)
BAND = {"zone11_kazerne": (1, 1)}

# ---- the non-enemies: (kind, anchor, how many, radius from-to) -------------------------------------------------------------------------
FIGUREN = [
    ("holle_guh", "zone11_zuchtdorp", 6, (8, 26)), ("holle_guh", "zone11_stilleveen", 8, (6, 22)), ("holle_guh", "zone11_grauwbroek", 3, (8, 24)),
    ("holle_guh", "zone11_mageroord", 3, (8, 24)), ("holle_guh", "zone11_holle_hoeve", 3, (8, 24)), ("holle_guh", "zone11_kruimelkuil", 3, (8, 24)),
    ("holle_guh", "zone11_wachtrijplein", 8, (6, 20)),
    ("mager_muisje", "zone11_zuchtdorp", 8, (6, 30)), ("mager_muisje", "zone11_grauwbroek", 6, (6, 30)), ("mager_muisje", "zone11_stilleveen", 6, (6, 30)),
    ("mager_muisje", "zone11_mageroord", 6, (6, 30)), ("mager_muisje", "zone11_holle_hoeve", 6, (6, 30)), ("mager_muisje", "zone11_kruimelkuil", 6, (6, 30)),
    ("magere_blub", "zone11_grauwbroek", 6, (10, 32)), ("magere_blub", "zone11_kruimelkuil", 4, (10, 30)),
]
# the caged guhs hang in the twelve cages of De Grijpkazerne (land4: zone11_kooi_1..12), one each
for _n in range(1, 13):
    FIGUREN.append(("gegrepen_guh", f"zone11_kooi_{_n}", 1, (0, 0)))
# the skinny Blubs of the stairs: two at every landing (the offerschaal anchors)
for _n in range(1, 11):
    FIGUREN.append(("magere_blub", f"zone11_offerschaal_{_n}", 2 if _n <= 6 else 1, (3, 6)))


def lees_plekken():
    plekken, gebieden, gebouwd = {}, [], set()
    for b in BRONNEN:
        p = os.path.join(PL, b + ".json")
        if not os.path.exists(p):
            continue
        o = json.load(open(p, encoding="utf-8"))
        if o.get("gebouwd") and b.startswith("land"):
            gebouwd.add(b)
        plekken.update({k: tuple(v) for k, v in o.get("plekken", {}).items()})
        for g in o.get("gebieden", []):
            oud = [i for i, x in enumerate(gebieden) if x["id"] == g["id"]]
            if oud:
                gebieden[oud[-1]] = g
            elif gebieden and gebieden[-1]["id"] == "zone11_keizerrijk":
                gebieden.insert(len(gebieden) - 1, g)
            else:
                gebieden.append(g)
    return plekken, gebieden, gebouwd


def in_zone(x, z):
    return ZONE11[0] <= x <= ZONE11[2] + 1 and ZONE11[1] <= z <= ZONE11[3] + 1


def bevat(g, x, y, z):
    lo, hi = g.get("minY", -2048), g.get("maxY", 4096)
    if y is not None and not (lo <= y <= hi):
        return False
    if g.get("keizer") and not in_zone(x, z):
        return False
    v = g["vorm"]
    if v == "rond":
        return math.hypot(x - g["cx"] - .5, z - g["cz"] - .5) <= g["straal"] + .5
    if v == "ring":
        r = math.hypot(x - g["cx"], z - g["cz"])
        return g["binnen"] <= r < g["buiten"]
    if v == "ovaal":
        r = math.radians(g["richting"])
        dx, dn = x - (g["cx"] + .5), (g["cz"] + .5) - z
        u, w = dx * math.cos(r) + dn * math.sin(r), -dx * math.sin(r) + dn * math.cos(r)
        return (u / (g["lengte"] / 2)) ** 2 + (w / (g["breedte"] / 2)) ** 2 <= 1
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


def gebied(gebieden, x, y, z):
    for g in gebieden:
        if bevat(g, x, y, z):
            return g
    return None


def straal(x, z):
    return math.hypot(x - MIDDEN[0], z - MIDDEN[1])


def terras(r):
    """Grauwhoven: terraces of 3 from y 104 at Muur 2 to y 125 at Muur 3 (BOUWPLAN11 2.3)."""
    return 104 + 3 * max(0, min(7, int((MUUR[2] - r) / ((MUUR[2] - MUUR[3]) / 8))))


def wens(w, plekken):
    if w[0] == "xz":
        return w[1], w[2], None
    if w[0] == "anker":
        a = plekken.get(w[1])
        if a is None:
            return None
        return a[0] + w[2], a[2] + w[3], a[1]
    a = math.radians(w[2])
    return MIDDEN[0] + math.cos(a) * w[1], MIDDEN[1] + math.sin(a) * w[1], None


def voorlopige_y(gid, x, z, ay):
    if gid in OPEN:
        return ay if ay is not None else 92
    r = straal(x, z)
    if MUUR[2] <= r < MUUR[1]:
        return 100
    if MUUR[3] <= r < MUUR[2]:
        return ay if ay is not None and gid in ("zone11_stempelpaleis", "zone11_restgrauw_3") else terras(r)
    return ay if ay is not None else 136


# ---- the tiles (only where the land is built) -------------------------------------------------------------------------------------------
_TEGEL = {}
ZACHT = ("air", "water", "lava", "short_grass", "tall_grass", "fern", "flower", "poppy", "dandelion", "tulip", "orchid", "allium", "bluet", "daisy",
         "torch", "sign", "banner", "button", "rail", "vine", "sapling", "bush", "mushroom", "pressure_plate", "tripwire", "lever", "glow_lichen",
         "redstone_wire", "candle", "seagrass", "kelp", "dead_bush", "lily_pad", "light", "structure_void")
SLECHT = ("leaves", "water", "lava", "magma", "fence", "wall", "barrier", "cactus", "campfire")
# Grauwhoven (land3): only street level counts (never a roof of vr_zone11_dak, never the Keizer statue): the street materials
STRAAT = ("stone_brick", "polished_andesite", "smooth_stone", "cracked_stone_brick", "andesite", "stone", "cobblestone", "gravel", "vr_zone11_gras",
          "vr_zone11_aarde", "dirt_path")
STAD = {"zone11_stad", "zone11_restgrauw_3", "zone11_grauwhoven", "zone11_wachtrijplein"}
#: (x, z, radius) where nothing stands: the Keizer statue on the Plein van de Wachtrij (land3)
NIET = [(6403, -3284, 5)]
_STRAAT = {}


def _tegel(tx, tz):
    if (tx, tz) in _TEGEL:
        return _TEGEL[(tx, tz)]
    p = os.path.join(TEGELS, f"t_{tx}_{tz}.nbt")
    kol = None
    if os.path.exists(p):
        sys.path.insert(0, os.path.join(ROOT, "tools", "vadsrijk", "audit"))
        import tegellezer as TL
        pal, (xs, ys, zs, st) = TL.lees(p)
        naam = [s.split("[")[0].split(":")[-1] for s in pal]
        vast = [not any(n.endswith(z) or z in n for z in ZACHT) for n in naam]
        slecht = [any(s in n for s in SLECHT) for n in naam]
        straat = [any(n.startswith(t) for t in STRAAT) and "dak" not in n for n in naam]
        kol = {}
        for x, y, z, s in zip(xs.tolist(), ys.tolist(), zs.tolist(), st.tolist()):
            if vast[s]:
                kol.setdefault((x, z), {})[y] = slecht[s]
                if straat[s]:
                    _STRAAT[(x + tx * 64, y, z + tz * 64)] = True
    _TEGEL[(tx, tz)] = kol
    return kol


def vloeren(x, z, lo, hi, stad=False):
    """Standing heights in this column between lo and hi (solid, not bad, two free above; in the city: on a street); None = no tile."""
    tx, tz = x // 64, z // 64
    kol = _tegel(tx, tz)
    if kol is None:
        return None
    c = kol.get((x - tx * 64, z - tz * 64), {})
    uit = []
    for y in range(hi, lo - 1, -1):
        if ((y - 1) in c and not c[y - 1] and y not in c and (y + 1) not in c and (not stad or (x, y - 1, z) in _STRAAT)
                and not any(math.hypot(x - a, z - b) < r for a, b, r in NIET)):
            uit.append(y)
    return uit


def beste_vloer(gebieden, gid, wx, wz, y0, straal_, open_):
    """The standing spot nearest the wish in its own area: (x, y, z, fraction of the circle with a floor in the band)."""
    best = None
    for r in range(0, 22, 2):
        for k in range(max(1, r * 2)):
            a = 2 * math.pi * k / max(1, r * 2)
            x, z = int(round(wx + math.cos(a) * r)), int(round(wz + math.sin(a) * r))
            lo, hi = (40, 220) if open_ else (y0 - 8, y0 + 8) if gid not in BAND else (y0 - 1, y0 + 1)
            v = vloeren(x, z, lo, hi, gid in STAD)
            if v is None:
                return None
            for y in (v[:1] if open_ else sorted(v, key=lambda q: abs(q - y0))[:1]):
                g = gebied(gebieden, x + .5, y + .5, z + .5)
                if g is None or g["id"] != gid:
                    continue
                n = goed = 0
                for dx in range(-straal_, straal_ + 1, 3):
                    for dz in range(-straal_, straal_ + 1, 3):
                        if dx * dx + dz * dz <= straal_ * straal_:
                            n += 1
                            vv = vloeren(x + dx, z + dz, y - 4, y + 6, gid in STAD) if not open_ else vloeren(x + dx, z + dz, 40, 220)[:1]
                            goed += bool(vv)
                f = goed / max(1, n)
                s = f * 100 - r * 0.8
                if f >= 0.45 and (best is None or s > best[4]):
                    best = (x, y, z, f, s)
        if best is not None and best[3] > 0.8:
            break
    return best


def main():
    plekken, gebieden, gebouwd = lees_plekken()
    tegels = "--tegels" in sys.argv or bool(gebouwd)
    vuren = [plekken[k] for k in plekken if k.startswith("zone11_kampvuur_")]
    veilig = [g for g in gebieden if g["soort"] in ("stad", "rust", "baas") and g["vorm"] == "rond"]
    uit, fout = [], []
    for sid, gid, w, straal_, wezens in SPOTS:
        g = next((x for x in gebieden if x["id"] == gid), None)
        if g is None:
            fout.append(f"{sid}: no area {gid}")
            continue
        ww = wens(w, plekken)
        if ww is None:
            fout.append(f"{sid}: no anchor {w[1]}")
            continue
        wx, wz, ay = ww
        open_ = gid in OPEN
        y = voorlopige_y(gid, wx, wz, ay)
        x, z, vloer = int(round(wx)), int(round(wz)), None
        if tegels:
            b = beste_vloer(gebieden, gid, wx, wz, y, straal_, open_)
            if b is not None:
                x, y, z, vloer = b[0], b[1], b[2], round(b[3], 2)
        gg = gebied(gebieden, x + .5, y + .5, z + .5)
        if gg is None or gg["id"] != gid or gg["soort"] != "wild":
            fout.append(f"{sid}: ({x},{y},{z}) is in {gg and gg['id']} ({gg and gg['soort']}), not the wild {gid}")
            continue
        for v in vuren:
            if math.hypot(x - v[0], z - v[2]) < VUUR_VRIJ + straal_ and abs(y - v[1]) <= 16:
                fout.append(f"{sid}: too near campfire {v}")
        for s in veilig:
            if math.hypot(x - s["cx"], z - s["cz"]) < s["straal"] + VEILIG_VRIJ + straal_ - 4 and bevat(s, s["cx"], y, s["cz"]):
                fout.append(f"{sid}: too near {s['id']} ({s['soort']})")
        l = (g.get("minY", -2048), g.get("maxY", 4096))
        r = {"id": sid, "gebied": gid, "centrum": [x, y, z], "straal": straal_, "grot": not open_, "wezens": wezens}
        if not open_:
            onder, boven = BAND.get(gid, (2, 4))
            r["minY"], r["maxY"] = max(l[0], y - onder), min(l[1], y + boven)
        if vloer is not None:
            r["vloer"] = vloer
        uit.append(r)
        print(f"  {sid:20s} {gid:22s} ({x},{y},{z}) {'open' if open_ else 'band %d..%d' % (r['minY'], r['maxY'])} {wezens}")
    figs = []
    for soort, anker, n, (r0, r1) in FIGUREN:
        a = plekken.get(anker)
        if a is None:
            fout.append(f"figuren {soort}: no anchor {anker}")
            continue
        for i in range(n):
            hoek = (i * 137.5 + len(anker) * 11) % 360
            r = r0 + (r1 - r0) * ((i * 0.618) % 1)
            x, z = int(round(a[0] + math.cos(math.radians(hoek)) * r)), int(round(a[2] + math.sin(math.radians(hoek)) * r))
            y = a[1]
            if tegels and soort != "gegrepen_guh":
                v = vloeren(x, z, y - 8, y + 6, anker in ("zone11_wachtrijplein",))
                if v:
                    y = min(v, key=lambda q: abs(q - a[1]))
            ring = 0
            rr = straal(x, z)
            for k in (1, 2, 3, 4):
                if rr >= MUUR[k]:
                    ring = k
                    break
            figs.append({"id": f"{anker[7:]}_{soort}_{i}", "soort": soort, "plek": [x, y, z], "ring": ring or 5})
    if fout:
        print("PROBLEMS:", *fout, sep="\n  ")
    if "--check" not in sys.argv:
        os.makedirs(os.path.dirname(UIT), exist_ok=True)
        with open(UIT, "w", encoding="utf-8", newline="\n") as f:
            json.dump({"bron": "tools/features/zone11_spawnplekken.py", "tegels": tegels, "plekken": uit, "figuren": figs}, f, ensure_ascii=False, indent=1)
            f.write("\n")
    print(f"zone11_spawnplekken: {len(uit)} spots, {len(figs)} figures, {len(fout)} problems ({'tiles' if tegels else 'preliminary heights'})")
    return 1 if fout else 0


if __name__ == "__main__":
    sys.exit(main())
