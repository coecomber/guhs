"""Het Grote Vasteland: blends zone 6's (Het Zijdeland) outer ring into the continent.

Zone 6 was an island: its tiles end in a 10-40 block sea strip on every side. On the continent its north, east and south sides
run on into the mainland (its WEST coast stays the real coast, as in schets3). This pass changes only the NATURAL columns
(terrain, water, plants: no buildings, no block entities, no trees) of the zone-6 tiles within BAND blocks of the north, east
and south edges of its box: their height and surface ease from zone 6's own (deeper inside) to the plan of plan_vl.kolom at
the box edge, where the mainland tiles start with exactly that plan. So no straight tile edge, no height step, no sea strip.
Roads of the plan that start inside the band (De Vadsstroombrug road) are laid on.

Idempotent: the ORIGINAL tiles are kept in _cache/vasteland_z6_orig/ (with the hash of what this pass wrote); a tile whose
current content is not what we wrote (zone 6 regenerated it) becomes the new original.

Zone 7 is NOT changed: its own generator already eases its west/south/east edges to y 65 (ZONE7_PLEKKEN.md) and plan_vl eases
the mainland onto zone 7's real edge heights (z7_meng).

Run from the project root (after maak_vl / maak6):  python tools/vadsrijk/vasteland/meng_vl.py [--droog]
"""
import argparse
import hashlib
import json
import os
import shutil
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
sys.path.insert(0, VR)
import overgang as OG  # noqa: E402
import plan_vl as PL  # noqa: E402
import zeenaad as ZN  # noqa: E402

T, HOOG, ZEE = 64, 320, 62
BAND = 88
ORIG = os.path.join(PL.CACHE, "vasteland_zone_orig")
UIT = OG.UIT
NATUUR = {"minecraft:white_terracotta", "minecraft:pink_terracotta", "minecraft:magenta_terracotta", "minecraft:orange_terracotta",
          "minecraft:light_blue_terracotta", "guhs:roze_zand", "guhs:rozenzandsteen", "minecraft:mud", "minecraft:grass_block",
          "minecraft:pink_concrete_powder", "minecraft:white_concrete_powder", "minecraft:gravel", "minecraft:smooth_sandstone",
          "minecraft:sandstone", "minecraft:sand", "minecraft:calcite", "minecraft:stone", "minecraft:tuff", "minecraft:dirt",
          "minecraft:coarse_dirt", "minecraft:clay"}
PLANT = {"minecraft:short_grass", "minecraft:short_dry_grass", "minecraft:tall_dry_grass", "minecraft:dead_bush", "minecraft:allium",
         "minecraft:pink_tulip", "minecraft:orange_tulip", "minecraft:pink_petals", "minecraft:lily_pad", "minecraft:oxeye_daisy",
         "guhs:roze_guhbloem", "minecraft:seagrass", "minecraft:poppy", "minecraft:dandelion", "minecraft:sugar_cane",
         "minecraft:tall_grass", "minecraft:fern", "minecraft:large_fern", "minecraft:cornflower", "minecraft:azure_bluet"}
HOOG_PLANT = {"minecraft:sugar_cane", "minecraft:tall_grass", "minecraft:large_fern", "minecraft:seagrass", "minecraft:lily_pad"}
LEEG = {"minecraft:air", "minecraft:cave_air"}
# the zones' deep strata (the side walls of their tiles): natural below y 58 (above it these are buildings)
LAGEN = {"guhs:pleister_perzik", "guhs:pleister_roze", "guhs:roze_marmer", "minecraft:stone_bricks"}
LAGEN_TOT = 62
# per zone: the box, which edges blend into the mainland, the old island moat to fill (zone 6), protected boxes (zone 7's
# Noordhaven keeps facing open sea) and the straight canal stretch to fill (zone 7's west canal north of the city; the
# Vadsschroef inlet at z -1770 and the city moat stay)
ZONEN = {
    # zone 6: the Roze Kliffen rock (pleister/marmer) is terrain at every height; Rozenkloof (the town in the west cliffs) stays
    "z6": {"doos": PL.Z6, "randen": ("n", "o", "z", "w"), "gracht": ("n", "o", "z"), "vrij": [(3236, -815, 3510, -640)],
           "kanaal": None, "rots": {"guhs:pleister_perzik", "guhs:pleister_roze", "guhs:roze_marmer"}},
    "z7": {"doos": PL.Z7, "randen": ("w", "n"), "gracht": (), "vrij": [(3806, -2600, 3994, -2380), (3556, -2230, 3640, -1601)], "rots": set(),
           "kanaal": (3558, -2600, 3614, -2230)},
}


def rand_afstand(X, Z, doos, randen):
    x0, z0, x1, z1 = doos
    d = np.full(np.shape(X), 1e9)
    for r in randen:
        d = np.minimum(d, {"n": Z - z0, "z": z1 - Z, "w": X - x0, "o": x1 - X}[r])
    return d


def gewicht(X, Z, zone):
    """1 = the zone as it is, 0 = the plan (at the blended box edges)."""
    cfg = ZONEN[zone]
    d = rand_afstand(X, Z, cfg["doos"], cfg["randen"])
    d = d * (0.8 + 0.4 * ZN.ruis2(X, Z, 37, 91))                   # an organic band, not a parallel line
    return PL.sstep(d / BAND)


def tegels():
    uit = []
    for zone, cfg in ZONEN.items():
        x0, z0, x1, z1 = cfg["doos"]
        for tx in range(x0 // T, x1 // T + 1):
            for tz in range(z0 // T, z1 // T + 1):
                bx0, bz0 = tx * T, tz * T
                d = min({"n": bz0 - z0, "z": z1 - (bz0 + T - 1), "w": bx0 - x0, "o": x1 - (bx0 + T - 1)}[r] for r in cfg["randen"])
                if d < BAND * 1.25:
                    uit.append((tx, tz, zone))
    return uit


def _hash(pad):
    return hashlib.sha1(open(pad, "rb").read()).hexdigest()


STAAT = os.path.join(HIER, "meng_staat.json")     # (in the repo: a fresh checkout knows which tiles are already blended)


def origineel(tx, tz, staat):
    """The original zone-6 tile, or None when the tile in the folder is already our blend and no original is cached."""
    pad = os.path.join(UIT, f"t_{tx}_{tz}.nbt")
    org = os.path.join(ORIG, f"t_{tx}_{tz}.nbt")
    sleutel = f"{tx},{tz}"
    if staat.get(sleutel) == _hash(pad) and not os.path.exists(org):
        return None
    if not os.path.exists(org) or staat.get(sleutel) != _hash(pad):
        os.makedirs(ORIG, exist_ok=True)
        shutil.copyfile(pad, org)                    # (first run, or zone 6 rewrote the tile: that is the new original)
    return org


def verwerk(tx, tz, zone, staat, droog=False):
    cfg = ZONEN[zone]
    org = origineel(tx, tz, staat)
    if org is None:
        return 0
    Tg = OG.Tegel(org)
    vol = Tg.vol
    n_pal = len(Tg.pal)
    namen = [n for n, _ in Tg.pal] + ["<slot>", "minecraft:air"]
    gi = np.where(vol == -2, n_pal, np.where(vol == -1, n_pal + 1, vol))
    is_nat = np.array([n in NATUUR for n in namen])[gi]
    is_plant = np.array([n in PLANT for n in namen])[gi]
    is_leeg = np.array([n in LEEG for n in namen])[gi]
    is_water = np.array([n == "minecraft:water" for n in namen])[gi]
    # natural column: only terrain / water / plants / air, no block entity
    is_laag = np.array([n in LAGEN for n in namen])[gi] & (np.arange(HOOG)[None, :, None] < LAGEN_TOT)
    is_laag |= np.array([n in cfg["rots"] for n in namen])[gi]
    is_nat = is_nat | np.array([n in cfg["rots"] for n in namen])[gi]
    X = (tx * T + np.arange(T))[:, None].astype(np.float64) + np.zeros((1, T))
    Z = (tz * T + np.arange(T))[None, :].astype(np.float64) + np.zeros((T, 1))
    kanaal = np.zeros((T, T), bool)
    if cfg["kanaal"]:
        k0, l0, k1, l1 = cfg["kanaal"]
        kanaal = (X >= k0) & (X <= k1) & (Z >= l0) & (Z <= l1)
    is_kade = np.array([n in ("minecraft:cobblestone", "minecraft:mossy_cobblestone") for n in namen])[gi] & kanaal[:, None, :]
    vreemd = ~(is_nat | is_plant | is_leeg | is_water | is_laag | is_kade)
    natuur = ~vreemd.any(axis=1) & ~Tg.slot
    for b0, c0, b1, c1 in cfg["vrij"]:
        natuur &= ~((X >= b0) & (X <= b1) & (Z >= c0) & (Z <= c1))
    yy = np.arange(HOOG)[None, :, None]
    grond = np.where(is_nat | is_kade, yy, -1).max(axis=1)       # top terrain block y (absent below the shell is fine)
    water = (np.where(is_water, yy, -1).max(axis=1) >= ZEE - 1) & (grond < ZEE)
    top_id = np.take_along_axis(vol, np.clip(grond, 0, HOOG - 1)[:, None, :], axis=1)[:, 0, :]
    onder_id = np.take_along_axis(vol, np.clip(grond - 1, 0, HOOG - 1)[:, None, :], axis=1)[:, 0, :]
    plant_y = np.clip(grond + 1, 0, HOOG - 1)
    plant_id = np.take_along_axis(vol, plant_y[:, None, :], axis=1)[:, 0, :]
    a = gewicht(X, Z, zone)
    if a.min() >= 0.999:
        return 0
    c = PL.kolom(X, Z)
    # near kept columns (buildings, trees) zone 6 wins: no new step next to a wall
    from scipy import ndimage
    afst = ndimage.distance_transform_edt(natuur)
    a = np.maximum(a, np.clip(1 - afst / 8.0, 0, 1))
    Hr = grond.astype(np.float64)
    # zone 6's outer sea strip (its old island moat) counts as low land: the blend makes a coast-less join, no water line.
    # Not at the west (x < 3330: the real west coast stays sea; 3330..3420 fades in)
    if cfg["gracht"]:
        rand = rand_afstand(X, Z, cfg["doos"], cfg["gracht"])
        gracht = water & (rand < 64)
        vul = np.clip((X - 3330) / 90.0, 0, 1)
        Hr = np.where(gracht, Hr + (63 - Hr) * vul, Hr)
    Hr = np.where(kanaal & water, 64, Hr)          # (zone 7's straight canal north of the city: land)
    Hp = c["h"].astype(np.float64)
    weg = c["weg"] & np.isin(c["soort"], (6, 9)) & (a < 0.97)
    Hn = np.floor(Hp * (1 - a) + Hr * a + 0.5).astype(np.int32)
    Hn = np.where(weg, c["weg_hp"], Hn)
    hs = ZN.hash01(X, Z, 92)
    PAD = Tg.id("minecraft:dirt_path")
    WATER = Tg.id("minecraft:water")
    STEEN = Tg.id("minecraft:stone")
    opp_ids = {i: Tg.id(n) for i, n in enumerate(PL.OPP)}
    onder_ids = {i: Tg.id(PL.ONDER[n.split(":")[1]]) for i, n in enumerate(PL.OPP)}
    gras = Tg.id("minecraft:short_grass")
    bloem = [Tg.id("minecraft:pink_tulip"), Tg.id("minecraft:allium"), Tg.id("minecraft:oxeye_daisy")]
    n = 0
    for i in range(T):
        for k in range(T):
            if not natuur[i, k] or a[i, k] >= 0.999:
                continue
            hn = int(Hn[i, k])
            if hn == grond[i, k] and a[i, k] > 0.97 and not kanaal[i, k]:
                continue
            echt = hs[i, k] < a[i, k] and top_id[i, k] >= 0 and not kanaal[i, k]
            # bottom of the new shell: 4 under the lowest neighbour (8 at the tile edge)
            buren = [Hn[a_, b_] for a_, b_ in ((i - 1, k), (i + 1, k), (i, k - 1), (i, k + 1)) if 0 <= a_ < T and 0 <= b_ < T]
            laag = min(buren + [hn]) - (4 if len(buren) == 4 else 10)
            vol[i, 1:, k] = -1
            vol[i, max(1, laag):hn + 1, k] = STEEN
            if weg[i, k]:
                top, ond = PAD, Tg.id("minecraft:dirt")
            elif echt:
                top = top_id[i, k]
                ond = onder_id[i, k] if onder_id[i, k] >= 0 else STEEN
                if hn >= ZEE and Tg.pal[top][0] == "minecraft:light_blue_terracotta":   # old sea floor now dry: sand
                    top, ond = Tg.id("guhs:roze_zand"), Tg.id("minecraft:white_terracotta")
            else:
                top, ond = opp_ids[int(c["opp"][i, k])], onder_ids[int(c["opp"][i, k])]
                if hn < ZEE:
                    top, ond = Tg.id("minecraft:sand"), Tg.id("minecraft:sandstone")
            vol[i, max(1, hn - 3):hn, k] = ond
            vol[i, hn, k] = top
            if hn < ZEE:
                vol[i, hn + 1:ZEE + 1, k] = WATER
            elif not weg[i, k]:
                p = plant_id[i, k]
                if echt and p >= 0 and Tg.pal[p][0] in PLANT and Tg.pal[p][0] not in HOOG_PLANT:
                    vol[i, hn + 1, k] = p
                elif not echt and Tg.pal[top][0] == "minecraft:grass_block":
                    r = ZN.hash01(np.array([X[i, k]]), np.array([Z[i, k]]), 93)[0]
                    if r < 0.07:
                        vol[i, hn + 1, k] = gras
                    elif r < 0.09:
                        vol[i, hn + 1, k] = bloem[int(r * 1000) % 3]
            n += 1
    if n and not droog:
        pad = os.path.join(UIT, f"t_{tx}_{tz}.nbt")
        Tg.schrijf(pad)
        staat[f"{tx},{tz}"] = _hash(pad)
    return n


def main(droog=False):
    t0 = time.time()
    st_pad = STAAT
    staat = json.load(open(st_pad, encoding="utf-8")) if os.path.exists(st_pad) else {}
    gewijzigd = []
    for tx, tz, zone in tegels():
        n = verwerk(tx, tz, zone, staat, droog)
        if n:
            gewijzigd.append((tx, tz, n))
        elif f"{tx},{tz}" in staat and not droog:      # nothing to blend any more: put the original back
            org = os.path.join(ORIG, f"t_{tx}_{tz}.nbt")
            if os.path.exists(org):
                shutil.copyfile(org, os.path.join(UIT, f"t_{tx}_{tz}.nbt"))
            staat.pop(f"{tx},{tz}")
    if not droog:
        json.dump(staat, open(st_pad, "w", encoding="utf-8"), indent=0, sort_keys=True)
    print(f"meng_vl: {len(gewijzigd)} zone-6/7 tegels gemengd ({time.time() - t0:.0f} s): "
          + " ".join(f"{tx},{tz}" for tx, tz, _ in gewijzigd))
    return gewijzigd


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true")
    main(ap.parse_args().droog)
