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
         "minecraft:tall_grass", "minecraft:fern", "minecraft:large_fern", "minecraft:cornflower", "minecraft:azure_bluet",
         # [113-land] the old island moat's sea plants: a kelp column used to count as "not natural", so the blend skipped it
         # and left 50-block pits in the band (e.g. 3264..3270 / 3328..3334, -1152..-1146)
         "minecraft:kelp", "minecraft:kelp_plant", "minecraft:tall_seagrass", "minecraft:sea_pickle"}
HOOG_PLANT = {"minecraft:sugar_cane", "minecraft:tall_grass", "minecraft:large_fern", "minecraft:seagrass", "minecraft:lily_pad",
              "minecraft:kelp", "minecraft:kelp_plant", "minecraft:tall_seagrass", "minecraft:sea_pickle"}
LEEG = {"minecraft:air", "minecraft:cave_air"}
WEGRESTEN = {"minecraft:dirt_path", "minecraft:spruce_stairs", "minecraft:mud_brick_slab", "minecraft:mud_brick_stairs",
             "minecraft:smooth_sandstone_stairs", "guhs:dadelpalm_hek", "guhs:messing_lantaarn"}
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
                if d < BAND * 1.25 or (zone == "z6" and (tx, tz) in weg_tegels_z6()):
                    uit.append((tx, tz, zone))
    return uit


# [113-land] the plan roads that run INTO zone 6 (zijde_noord: the main road on to the Ruinedal; the start of zijde_vadswatt) are
# laid on zone 6's natural ground in zone 6's own road style: smooth sandstone, rose-sandstone edges, a smooth-sandstone stair on
# every rise (half steps), shoulders eased onto the road, a date-palm lamp post with a brass lantern every 24 blocks
Z6_WEGEN = ("zijde_noord", "zijde_vadswatt")
LAMP_STAP = 24


def _z6_samples():
    W = PL.wegen()
    uit = []
    for naam in Z6_WEGEN:
        wi = [w[0] for w in PL.WEGEN].index(naam)
        idx = np.nonzero(W["wid"] == wi)[0]
        p = W["xz"][idx]
        x0, z0, x1, z1 = PL.Z6
        m = (p[:, 0] >= x0) & (p[:, 0] <= x1) & (p[:, 1] >= z0) & (p[:, 1] <= z1)
        uit.append((naam, idx[m], idx))
    return uit


_WT = None


def weg_tegels_z6():
    global _WT
    if _WT is None:
        W = PL.wegen()
        t = set()
        for naam, idx, _alle in _z6_samples():
            for x, z in W["xz"][idx]:
                for dx in (-12, 0, 12):
                    for dz in (-12, 0, 12):
                        xx, zz = int(x + dx), int(z + dz)
                        if PL.in_zonedoos(xx, zz):
                            t.add((xx // T, zz // T))
        _WT = t
    return _WT


def z6_lampen():
    """[(x, z)] lamp posts beside the zone-6 part of the roads (alternating sides, every LAMP_STAP samples)."""
    W = PL.wegen()
    uit = []
    for naam, idx, alle in _z6_samples():
        if naam != "zijde_noord":
            continue
        n = len(alle)
        for k, jj in enumerate(range(LAMP_STAP // 2, n - 4, LAMP_STAP)):
            j = alle[jj]
            x, z = W["xz"][j]
            if not PL.in_zonedoos(int(x), int(z)):
                continue
            tx_, tz_ = W["xz"][alle[min(jj + 1, n - 1)]] - W["xz"][alle[max(jj - 1, 0)]]
            l = float(np.hypot(tx_, tz_)) or 1.0
            zij = 1 if k % 2 == 0 else -1
            off = float(W["hw"][j]) + 1.6
            uit.append((int(np.floor(x - tz_ / l * off * zij)), int(np.floor(z + tx_ / l * off * zij))))
    return uit


def _tg_id(Tg, naam, props=None):
    props = props or {}
    for i, (n, pr) in enumerate(Tg.pal):
        if n == naam and pr == props:
            return i
    Tg.pal.append((naam, dict(props)))
    return len(Tg.pal) - 1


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
    # [113-land] what an earlier blend laid for a plan road (dirt path + its step blocks) is ground again near a plan road
    W_ = PL.wegen()
    dw, _iw = W_["boom"].query(np.c_[X.ravel() + 0.5, Z.ravel() + 0.5], distance_upper_bound=8)
    kor = (~np.isinf(dw)).reshape(X.shape)
    is_rest = np.array([n.split("[")[0] in WEGRESTEN for n in namen])[gi] & kor[:, None, :]
    vreemd = ~(is_nat | is_plant | is_leeg | is_water | is_laag | is_kade | is_rest)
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
    xs_h = (tx * T + np.arange(-1, T + 1)).astype(np.float64)
    zs_h = (tz * T + np.arange(-1, T + 1)).astype(np.float64)
    Xh, Zh = np.meshgrid(xs_h, zs_h, indexing="ij")
    ch = PL.kolom(Xh, Zh)          # (with a 1-block halo: a stair at the tile edge needs the neighbour's road height)
    z6weg = zone == "z6" and bool((ch["weg"] & np.isin(ch["soort"], (6, 9))).any())
    if a.min() >= 0.999 and not z6weg:
        return 0
    c = {k: (v[1:-1, 1:-1] if isinstance(v, np.ndarray) and v.shape == Xh.shape else v) for k, v in ch.items()}
    # near kept columns (buildings, trees) zone 6 wins: no new step next to a wall
    from scipy import ndimage
    # [113-land] (an all-natural tile has no background: scipy then measured the distance to the tile's corner, so the first
    # ~7 rows/columns of such a tile kept zone 6's old island edge: the pits + the seam at 3776,-1152; pad with natural ground)
    afst = np.full(natuur.shape, 1e9) if natuur.all() else         ndimage.distance_transform_edt(np.pad(natuur, 8, constant_values=True))[8:-8, 8:-8]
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
    weg = c["weg"] & np.isin(c["soort"], (6, 9)) & ((a < 0.97) | (zone == "z6"))
    Hn = np.floor(Hp * (1 - a) + Hr * a + 0.5).astype(np.int32)
    Hn = np.where(weg, c["weg_hp"], Hn)
    # [113-land] deep in zone 6 the road's shoulders ease zone 6's own ground onto the road (only small differences: a mesa
    # wall beside the road stays a wall)
    hp_ = c["weg_hp"].astype(np.float64)
    berm = (zone == "z6") & ~weg & (c["weg_d"] < c["weg_hw"] + 0.6 + PL.BERM) & (np.abs(Hr - hp_) <= 5) & (a >= 0.97)
    fb = PL.sstep((c["weg_d"] - c["weg_hw"] - 0.6) / PL.BERM)
    Hn = np.where(berm, np.floor(hp_ + (Hr - hp_) * fb + 0.5).astype(np.int32), Hn)
    ZVLOER, ZRAND = Tg.id("minecraft:smooth_sandstone"), Tg.id("guhs:rozenzandsteen")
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
            if not natuur[i, k] or (a[i, k] >= 0.999 and not weg[i, k] and not berm[i, k]):
                continue
            hn = int(Hn[i, k])
            if hn == grond[i, k] and a[i, k] > 0.97 and not kanaal[i, k] and not weg[i, k]:
                continue
            echt = hs[i, k] < a[i, k] and top_id[i, k] >= 0 and not kanaal[i, k]
            # bottom of the new shell: 4 under the lowest neighbour (8 at the tile edge)
            buren = [Hn[a_, b_] for a_, b_ in ((i - 1, k), (i + 1, k), (i, k - 1), (i, k + 1)) if 0 <= a_ < T and 0 <= b_ < T]
            laag = min(buren + [hn]) - (4 if len(buren) == 4 else 10)
            vol[i, 1:, k] = -1
            vol[i, max(1, laag):hn + 1, k] = STEEN
            if weg[i, k] and zone == "z6":
                top = ZVLOER if c["weg_d"][i, k] < c["weg_hw"][i, k] - 0.6 else ZRAND
                ond = Tg.id("minecraft:sandstone")
            elif weg[i, k]:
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
    if zone == "z6" and z6weg:
        n += z6_trappen_lampen(Tg, vol, tx, tz, ch, Hn, weg, natuur)
    if n and not droog:
        pad = os.path.join(UIT, f"t_{tx}_{tz}.nbt")
        Tg.schrijf(pad)
        staat[f"{tx},{tz}"] = _hash(pad)
    return n


def z6_trappen_lampen(Tg, vol, tx, tz, ch, Hn, weg, natuur):
    """[113-land] Half steps on the zone-6 road (the higher cell of every 1-block rise becomes a smooth-sandstone stair facing
    uphill, like zone 6's own roads) and its lamp posts."""
    n = 0
    hph = ch["weg_hp"]
    wegh = ch["weg"] & np.isin(ch["soort"], (6, 9))
    for i in range(T):
        for k in range(T):
            if not (weg[i, k] and natuur[i, k]):
                continue
            hn = int(Hn[i, k])
            for f, (di, dk) in (("east", (-1, 0)), ("west", (1, 0)), ("south", (0, -1)), ("north", (0, 1))):
                a_, b_ = i + 1 + di, k + 1 + dk          # (halo indices: the lower neighbour lies opposite the facing)
                if wegh[a_, b_] and int(hph[a_, b_]) == hn - 1:
                    vol[i, hn, k] = _tg_id(Tg, "minecraft:smooth_sandstone_stairs",
                                           {"facing": f, "half": "bottom", "shape": "straight", "waterlogged": "false"})
                    n += 1
                    break
    paal = Tg.id("guhs:dadelpalm_hek")
    lamp = _tg_id(Tg, "guhs:messing_lantaarn", {"hanging": "false"})
    for x, z in z6_lampen():
        i, k = x - tx * T, z - tz * T
        if not (0 <= i < T and 0 <= k < T) or weg[i, k] or not natuur[i, k]:
            continue
        g = int(Hn[i, k])
        if np.any(vol[i, g + 1:g + 5, k] >= 0):
            continue
        vol[i, g + 1:g + 4, k] = paal
        vol[i, g + 4, k] = lamp
        n += 1
    return n


def main(droog=False, alleen=None):
    t0 = time.time()
    st_pad = STAAT
    staat = json.load(open(st_pad, encoding="utf-8")) if os.path.exists(st_pad) else {}
    gewijzigd = []
    for tx, tz, zone in tegels():
        if alleen is not None and (tx, tz) not in alleen:
            continue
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
    ap.add_argument("--alleen", default=None, help="tx,tz;tx,tz;... or 'wegen' (the tiles of the plan roads inside zone 6)")
    a_ = ap.parse_args()
    al = None
    if a_.alleen == "wegen":
        al = weg_tegels_z6()
    elif a_.alleen:
        al = {tuple(int(v) for v in q.split(",")) for q in a_.alleen.split(";") if q.strip()}
    main(a_.droog, al)
