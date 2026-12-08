"""1.11 STAPJES: half steps on every built walking route of the Vadsrijk map tiles (user rule, LEESMIJ_BOUWREGELS.md §3).

The user: "use half slabs / stairs at every bridge, building entrance etc., so there is always half a block of difference: as a player
it feels much better to just run over it than to jump every time and lose all your speed. Also retroactively." Plain nature (grass,
dirt, rock, sand hillsides, cliffs, forest floor, beaches) keeps its full-block steps.

What the pass does, per tile with an 8-block halo from the neighbour tiles (like verbind.py / vrijpad.py, idempotent):
  * it finds every 1-block RISE on a built route: a standable full-height surface A next to a standable full-height surface B that
    is exactly one block higher (4 directions), where
      - B is ROUTE material (path blocks, klinkers, planks, bricks, tiles, polished/smooth/cut stone, marble, concrete, copper, the
        mod's building blocks; gravel / cobblestone / coarse dirt / packed mud / sandstone only between route blocks) and B
        CONTINUES on the high side (the next cell is route at the same height or higher, or a door): so curbs, planter rims, wall
        tops and benches are left alone;
      - A is route material too, or A is natural ground at a NARROW route head (bridge head, entrance, path start: the step line is
        at most 7 cells long);
      - both cells are on the walk network (tools/vadsrijk/_cache/bereikt_vloer.npz from bereikcheck.py; without it the material
        rules alone decide) and not in a puzzle box (bereik_doelen.json);
  * it fixes the rise with, in this order:
      (a) B's top block becomes a STAIR of the same material, facing up the route (its low half toward A). This never adds height,
          never blocks headroom and never makes any other step worse; a full-block staircase becomes a real staircase this way;
      (b) otherwise (B carries a door, a carpet, deco, or has no matching stair) a stair is put ON A in front of B, facing B, when A
          has 3 blocks of headroom, it is not an NPC/POI stand spot and no other neighbour of A would get a step that is too high;
      (a'/b') a bottom slab instead when the material only has a slab;
    material: stone bricks -> stone brick stairs, planks -> their stairs, deepslate, sandstone, copper (vw_messing_trap), the mod's
    *_trap blocks, ...; route blocks without a stair of their own use a close match (FALLBACK);
  * the stairs it places get the vanilla shape (straight / inner / outer corners) from their neighbours;
  * 2-block rises on a route are only REPORTED (TWEE): a wall or a design choice; fix those in the generator.
Every change goes into the ledger tools/vadsrijk/stapjes_log.json (position, old state, new state): `--patch` turns it into the
live stamp patches data/guhs/vadsrijk/patch/stapjes_<zone>.json + .stempel.nbt (group `/guhs vadsrijk patch stapjes`).

    python tools/vadsrijk/stapjes.py                            # all tiles
    python tools/vadsrijk/stapjes.py --zones kamp,z1,z2,z3,z4,z5   # the tiles of these zone boxes (indeling.TEGELS)
    python tools/vadsrijk/stapjes.py --alleen 4,-6;5,-6          # these tiles
    python tools/vadsrijk/stapjes.py --droog --rapport           # count only, write STAPJES_RAPPORT.md
    python tools/vadsrijk/stapjes.py --patch                     # (re)build the live stamp patches from the ledger
maak_kaart.py runs it after verbind/vrijpad on every tile written in that run (stapjes.na_sinds); the zone makers run it themselves
when started directly. Heavy tile writing: one tile at a time (memory-limited machines), never in parallel with another generator.
"""
import argparse
import collections
import json
import os
import sys
import time

import numpy as np
from scipy import ndimage

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import verbind as VB  # noqa: E402
import bereikcheck as BC  # noqa: E402
import indeling as IN  # noqa: E402

T, HOOG = VB.T, VB.HOOG
H = 8                                   # halo (edge-run length + neighbours of neighbours)
ROOT = VB.ROOT
LOG = os.path.join(HIER, "stapjes_log.json")
BEREIKT = os.path.join(HIER, "_cache", "bereikt_vloer.npz")
RAPPORT = os.path.join(ROOT, "STAPJES_RAPPORT.md")
PATCHES = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "patch")
MOD_BS = os.path.join(VB.RES, "assets", "guhs", "blockstates")
MAX_KOP = 7                             # natural A only at a step line of at most this many cells (a route head)

# 0 N (-z), 1 E (+x), 2 S (+z), 3 W (-x)
D4 = [(0, -1), (1, 0), (0, 1), (-1, 0)]
NAAM = ["north", "east", "south", "west"]

# vanilla 26.1.2 stairs / slabs (blockstates of the client jar)
V_TRAP = set("""acacia andesite bamboo_mosaic bamboo birch blackstone brick cherry cobbled_deepslate cobblestone crimson cut_copper
dark_oak dark_prismarine deepslate_brick deepslate_tile diorite end_stone_brick exposed_cut_copper granite jungle mangrove
mossy_cobblestone mossy_stone_brick mud_brick nether_brick oak oxidized_cut_copper pale_oak polished_andesite polished_blackstone_brick
polished_blackstone polished_deepslate polished_diorite polished_granite polished_tuff prismarine_brick prismarine purpur quartz
red_nether_brick red_sandstone resin_brick sandstone smooth_quartz smooth_red_sandstone smooth_sandstone spruce stone_brick stone
tuff_brick tuff warped waxed_cut_copper waxed_exposed_cut_copper waxed_oxidized_cut_copper waxed_weathered_cut_copper
weathered_cut_copper""".split())
V_SLAB = V_TRAP | {"cut_red_sandstone", "cut_sandstone", "smooth_stone", "petrified_oak"}

# route classification on the short block name
NATUUR = 0
TWIJFEL = 1                             # route only between route blocks (paths mix these in; nature uses them too)
ROUTE = 2
PAD_WOORDEN = ("dirt_path", "klinker", "circuit_", "_weg", "straat", "stoep", "plavei")
BOUW_WOORDEN = ("planks", "planken", "brick", "baksteen", "bakstenen", "tiles", "tegel", "polished", "gepolijst", "smooth_", "cut_",
                "chiseled_", "quartz", "marmer_gepolijst", "messing", "lakhout", "vadshout", "bleekhout",
                "bielzenhout", "kegelbaanhout", "wolkjeshout", "purpur", "prismarine", "steen_tegels", "parket", "vloer")
TWIJFEL_WOORDEN = ("gravel", "cobblestone", "cobbled_", "coarse_dirt", "packed_mud", "sandstone", "stripped_", "rooted_dirt",
                   "mika_steen", "zandsteen", "_steen", "stenen", "marmer",
                   "gladde_", "copper")   # copper: also zone 7's onion domes (uikoepel); gladde_knuffelsteen is also the cliff rock of zone 4's Mysterie-eiland (kust.LAND)
NOOIT = ("dakpan", "_dak", "dak_", "koepel", "kroonlijst", "lichtlijst", "zuil", "muur", "wall", "glass", "glas", "ruit", "wool", "wolblok",
         "wolkenblok", "tentdoek",
         "powder", "basalt", "leaves", "blad", "log", "_wood", "hoed", "stam", "kaarsenrand", "lamp", "froglight", "lantern",
         "shroomlight", "glowstone", "sea_lantern", "ice", "ijs", "snow", "sneeuw", "slime", "slijm", "honey", "gezicht",
         "pilaar", "pillar", "hek", "fence", "door", "deur", "trapdoor", "luik", "bed", "chest", "kist", "barrel", "table", "tafel")

# route blocks without a stair of their own -> a close stair/slab material (stairs block id without "_stairs"/"_trap")
FALLBACK = {
    "minecraft:dirt_path": "minecraft:spruce", "minecraft:coarse_dirt": "minecraft:spruce", "minecraft:rooted_dirt": "minecraft:spruce",
    "minecraft:gravel": "minecraft:cobblestone", "minecraft:packed_mud": "minecraft:mud_brick", "minecraft:smooth_stone": "minecraft:stone",
    "minecraft:quartz_bricks": "minecraft:quartz", "minecraft:chiseled_stone_bricks": "minecraft:stone_brick",
    "guhs:knuffelklinkers": "guhs:knuffelsteen",
}

AANGEHECHT = ("wall_torch", "wall_sign", "wall_hanging_sign", "ladder", "button", "lever", "wall_banner", "tripwire_hook", "vine",
              "lichen", "wandluchter", "_wand", "item_frame", "cocoa", "wall_skull", "wall_head", "fan", "amethyst_cluster", "bud")
VERVANGBAAR = ("minecraft:short_grass", "minecraft:fern", "minecraft:snow")   # (b) may replace these in A's feet cell


def splits(s):
    return VB.splits(s)


def kort(s):
    return s.split("[")[0].split(":")[-1]


class Materialen:
    """Block -> its stair / slab (vanilla names, the mod's *_trap / *_plaat from the worktree blockstates), route kind."""

    def __init__(self):
        self.mod_trap, self.mod_plaat = {}, {}
        try:
            namen = {f[:-5] for f in os.listdir(MOD_BS) if f.endswith(".json")}
        except OSError:
            namen = set()
        for n in namen:
            for suf, doel in (("_trap", self.mod_trap), ("_plaat", self.mod_plaat)):
                if n.endswith(suf):
                    basis = n[:-len(suf)]
                    for vol in (basis, basis + "_planken", basis + "_blok", basis + "_stenen", basis + "_bakstenen"):
                        if vol in namen:
                            doel.setdefault("guhs:" + vol, "guhs:" + n)
                    doel.setdefault("guhs:" + basis, "guhs:" + n)
        self._c = {}

    def _vanilla(self, k, lijst):
        """vanilla stair/slab base for short name k (or None)."""
        kand = [k]
        for pre in ("cracked_", "chiseled_", "infested_"):
            if k.startswith(pre):
                kand.append(k[len(pre):])
        for c in list(kand):
            if c.endswith("_planks"):
                kand.append(c[:-7])
            if c.endswith("bricks"):
                kand.append(c[:-1])
            if c.endswith("_tiles"):
                kand.append(c[:-1])
            if c.endswith("_block"):
                kand.append(c[:-6])
            for suf in ("_wood", "_log", "_hyphae", "_stem"):
                if c.endswith(suf):
                    kand.append(c[:-len(suf)].replace("stripped_", ""))
            if c in ("quartz_pillar", "quartz_bricks"):
                kand.append("quartz")
            if c.endswith("copper_block") or c == "copper_block":
                kand.append(c.replace("copper_block", "cut_copper").replace("_cut_copper", "_cut_copper"))
            if c.startswith("waxed_") and c.endswith("copper"):
                kand.append(c.replace("copper", "cut_copper"))
            if c == "copper":
                kand.append("cut_copper")
            if c == "purpur_block":
                kand.append("purpur")
        for c in kand:
            if c in lijst:
                return c
        return None

    def trap(self, naam):
        """the stair block id for full block `naam`, or None."""
        n = naam.split("[")[0]
        if n.startswith("guhs:"):
            if n in self.mod_trap:
                return self.mod_trap[n]
        else:
            v = self._vanilla(kort(n), V_TRAP)
            if v:
                return "minecraft:" + v + "_stairs"
        f = FALLBACK.get(n)
        if f:
            return f + ("_trap" if f.startswith("guhs:") else "_stairs") if (f.startswith("guhs:") or kort(f) in V_TRAP) else None
        return None

    def trap_van_plaat(self, naam):
        """the stair of a slab's material (X_slab -> X_stairs, guhs:X_plaat -> guhs:X_trap), or None."""
        n = naam.split("[")[0]
        if n.startswith("guhs:") and n.endswith("_plaat"):
            t = n[:-6] + "_trap"
            return t if t in set(self.mod_trap.values()) else None
        k = kort(n)
        if k.endswith("_slab") and k[:-5] in V_TRAP:
            return "minecraft:" + k[:-5] + "_stairs"
        return None

    def plaat(self, naam):
        n = naam.split("[")[0]
        if n.startswith("guhs:"):
            return self.mod_plaat.get(n)
        v = self._vanilla(kort(n), V_SLAB)
        return "minecraft:" + v + "_slab" if v else None

    def soort(self, naam):
        n = naam.split("[")[0]
        if n in self._c:
            return self._c[n]
        k = kort(n)
        if any(w in k for w in NOOIT) and not k.endswith(("_planks", "_planken")):
            r = NATUUR
        elif "copper" in k:
            r = NATUUR            # zone 7's cut copper is its roofs and onion domes (vpalet kkoper*, uikoepel)
        elif any(w in k for w in PAD_WOORDEN) or any(w in k for w in BOUW_WOORDEN):
            r = ROUTE
        elif any(w in k for w in TWIJFEL_WOORDEN):
            r = TWIJFEL
        else:
            r = NATUUR
        self._c[n] = r
        return r


def trap_staat(blok, facing, shape="straight"):
    return f"{blok}[facing={facing},half=bottom,shape={shape},waterlogged=false]"


def plaat_staat(blok):
    return f"{blok}[type=bottom,waterlogged=false]"


# ------------------------------------------------------------------------------------------------ the walk network (bereikcheck)
class Bereik:
    def __init__(self, pad=BEREIKT):
        self.ok = os.path.exists(pad)
        self.per = {}
        if not self.ok:
            print("stapjes: geen _cache/bereikt_vloer.npz (draai bereikcheck.py): alleen de materiaalregels beslissen", flush=True)
            return
        d = np.load(pad)
        x, y, z = d["x"], d["y"], d["z"]
        sleutel = (x // T).astype(np.int64) * 100000 + (z // T).astype(np.int64)
        orde = np.argsort(sleutel, kind="stable")
        sleutel = sleutel[orde]
        self.x, self.y, self.z = x[orde], y[orde], z[orde]
        grens = np.flatnonzero(np.diff(sleutel)) + 1
        starts = np.concatenate([[0], grens])
        ends = np.concatenate([grens, [len(sleutel)]])
        for s, e in zip(starts, ends):
            k = int(sleutel[s])
            self.per[k] = (s, e)

    def venster(self, t):
        """bool volume (T+2H, HOOG, T+2H): feet cell reached (window coords), or None when there is no data for this area."""
        if not self.ok:
            return None
        tx, tz = t
        w = np.zeros((T + 2 * H, HOOG, T + 2 * H), bool)
        for ex in (-1, 0, 1):
            for ez in (-1, 0, 1):
                se = self.per.get((tx + ex) * 100000 + (tz + ez))
                if se is None:
                    continue
                s, e = se
                xs = self.x[s:e] - tx * T + H
                zs = self.z[s:e] - tz * T + H
                ys = self.y[s:e].astype(np.int64)
                m = (xs >= 0) & (xs < T + 2 * H) & (zs >= 0) & (zs < T + 2 * H) & (ys >= 0) & (ys < HOOG)
                w[xs[m], ys[m], zs[m]] = True
        return w


def puzzel_dozen():
    try:
        with open(os.path.join(HIER, "bereik_doelen.json"), encoding="utf-8") as f:
            d = json.load(f)
    except (OSError, ValueError):
        return []
    uit = []
    for p in d.get("puzzels", []):
        x, y, z = p["pos"]
        r = max(p.get("breed", 9), p.get("diep", 9)) + 4
        uit.append((x - r, y - 8, z - r, x + r, y + 16, z + r))
    return uit


# ------------------------------------------------------------------------------------------------ helpers on the window
def sch(a, ox, oy, oz):
    """out[x, y, z] = a[x + ox, y + oy, z + oz] (False / 0 outside)."""
    uit = np.zeros_like(a)
    X, Y, Z = a.shape
    xs0, xs1 = max(0, -ox), min(X, X - ox)
    ys0, ys1 = max(0, -oy), min(Y, Y - oy)
    zs0, zs1 = max(0, -oz), min(Z, Z - oz)
    if xs0 < xs1 and ys0 < ys1 and zs0 < zs1:
        uit[xs0:xs1, ys0:ys1, zs0:zs1] = a[xs0 + ox:xs1 + ox, ys0 + oy:ys1 + oy, zs0 + oz:zs1 + oz]
    return uit


class Luts:
    """Per global palette id: movement class, route kind, stair/slab, flags (grown with TG.pal)."""

    def __init__(self, TG, M):
        self.TG, self.M = TG, M
        self.n = 0
        self.cls, self.soort, self.lucht, self.vervang, self.hecht, self.trap_d = [], [], [], [], [], []

    def bij(self):
        for s in self.TG.pal[self.n:]:
            n = s.split("[")[0]
            c = BC.klasse(s) if n not in VB.LUCHT else BC.AIR
            self.cls.append(c)
            self.soort.append(self.M.soort(s) if c in (BC.SOLID, BC.SLAB, BC.STAIR) else NATUUR)
            self.lucht.append(n in ("minecraft:air", "minecraft:cave_air"))
            self.vervang.append(n in ("minecraft:air", "minecraft:cave_air") or (n in VERVANGBAAR and splits(s)[1].get("layers", "1") == "1"))
            self.hecht.append(any(w in kort(n) for w in AANGEHECHT))
            fac = -1
            if c == BC.STAIR:
                f = splits(s)[1].get("facing")
                fac = NAAM.index(f) if f in NAAM else -1
            self.trap_d.append(fac)
        self.n = len(self.TG.pal)
        return (np.array(self.cls, np.uint8), np.array(self.soort, np.uint8), np.array(self.lucht, bool), np.array(self.vervang, bool),
                np.array(self.hecht, bool), np.array(self.trap_d, np.int8))


def vorm(get, x, y, z, facing):
    """vanilla StairBlock.getStairsShape for a bottom stair at (x, y, z) facing `facing` (0..3); get(x, y, z) -> state string."""
    def trap_info(s):
        if not (s.split("[")[0].endswith("_stairs") or s.split("[")[0].endswith("_trap")):
            return None
        p = splits(s)[1]
        if p.get("facing") not in NAAM:
            return None
        return NAAM.index(p["facing"]), p.get("half", "bottom")

    def kan(face):
        dx, dz = D4[face]
        i = trap_info(get(x + dx, y, z + dz))
        return i is None or i[0] != facing or i[1] != "bottom"
    dx, dz = D4[facing]
    voor = trap_info(get(x + dx, y, z + dz))
    if voor and voor[1] == "bottom" and voor[0] % 2 != facing % 2 and kan((voor[0] + 2) % 4):
        return "outer_left" if voor[0] == (facing + 3) % 4 else "outer_right"
    achter = trap_info(get(x - dx, y, z - dz))
    if achter and achter[1] == "bottom" and achter[0] % 2 != facing % 2 and kan(achter[0]):
        return "inner_left" if achter[0] == (facing + 3) % 4 else "inner_right"
    return "straight"


# ------------------------------------------------------------------------------------------------ one tile
def pas_tegel(TG, L, M, t, bereik, puzzels, poi, tel, voorbeelden, droog=False, oud_per=None):
    v_core = TG.dicht(t)
    if v_core is None:
        return []
    w = VB.venster(TG, t, H)
    cls_l, soort_l, lucht_l, vervang_l, hecht_l, trapd_l = L.bij()
    C = cls_l[w]
    PAS = np.isin(C, BC.PASSABLE) & (C != BC.WATER)     # standing: dry (steps under water do not matter)
    VOL = C == BC.SOLID
    HALF = np.isin(C, (BC.SLAB, BC.STAIR))
    p1, p2 = sch(PAS, 0, 1, 0), sch(PAS, 0, 2, 0)
    staan_vol = VOL & p1 & p2                     # a full-height floor block with 2 free cells over it
    staan_half = HALF & p1 & p2
    staan = staan_vol | staan_half
    # route: ROUTE blocks + slabs/stairs; TWIJFEL blocks only with >= 3 route floors in a 5x3x5 box around them. Judged on the
    # blocks as the GENERATOR wrote them (cells this pass changed before are put back from the ledger): so a second run sees the
    # same routes and changes nothing (idempotent)
    x0, z0 = t[0] * T - H, t[1] * T - H
    wo = w
    if oud_per:
        lijst = [c for ex in (-1, 0, 1) for ez in (-1, 0, 1) for c in oud_per.get((t[0] + ex, t[1] + ez), ())]
        if lijst:
            wo = w.copy()
            for (X, y, Z, s, nw) in lijst:
                if 0 <= X - x0 < wo.shape[0] and 0 <= Z - z0 < wo.shape[2] and TG.pal[w[X - x0, y, Z - z0]] == nw:
                    wo[X - x0, y, Z - z0] = TG.id(s)      # (only where the tile still holds what this pass put there)
            cls_l, soort_l, lucht_l, vervang_l, hecht_l, trapd_l = L.bij()
    Co = cls_l[wo]
    PASo = np.isin(Co, BC.PASSABLE)
    HALFo = np.isin(Co, (BC.SLAB, BC.STAIR))
    staan_o = (((Co == BC.SOLID) | HALFo) & sch(PASo, 0, 1, 0) & sch(PASo, 0, 2, 0))
    S = soort_l[wo]
    r2 = staan_o & ((S == ROUTE) | HALFo)
    steun = ndimage.uniform_filter(r2.astype(np.float32), size=(5, 3, 5), mode="constant") * 75
    route = r2 | (staan_o & (S == TWIJFEL) & (steun >= 2.5))
    R = bereik.venster(t) if bereik is not None else None
    if R is not None:
        bereikt = sch(R, 0, 1, 0)                 # floor block at y: feet y + 1 reached
    else:
        bereikt = np.ones_like(PAS)
    TD = trapd_l[w]
    # ROOFS and DOMES are no route (climbable, so the walk network reaches them): a floor with open sky above it over a ROOM: a
    # shell of at most 2 blocks, then air down to a floor that is a reached walk cell or a built (route) floor, 4..22 below.
    # Tower spirals (covered), bridges (water / a drop under them) and the hollowed terrain skin (its inner shell is natural
    # rock nobody reaches) stay routes.
    PASa = np.isin(C, BC.PASSABLE)
    vrij_boven = np.flip(np.logical_and.accumulate(np.flip(PASa, axis=1), axis=1), axis=1)
    open_lucht = sch(vrij_boven, 0, 1, 0)
    LUCHTc = C == BC.AIR
    kamervloer = staan & (route | (bereikt if R is not None else np.zeros_like(PAS)))
    rij = sch(LUCHTc, 0, -3, 0)
    kamer = np.zeros_like(rij)
    for k in range(4, 23):
        kamer |= rij & sch(kamervloer, 0, -k, 0)
        rij &= sch(LUCHTc, 0, -k, 0)
    DAK = open_lucht & kamer
    LU = lucht_l[w]

    def get(x, y, z):
        if 0 <= x < w.shape[0] and 0 <= z < w.shape[2] and 0 <= y < HOOG:
            return TG.pal[w[x, y, z]]
        return "minecraft:air"

    def in_puzzel(x, y, z):
        X, Z = x + x0, z + z0
        return any(a <= X <= d and b <= y <= e and c <= Z <= f for (a, b, c, d, e, f) in puzzels)

    # surfaces in half blocks of a floor block: full -> 2y+2, bottom slab / stair -> 2y+1 (front)
    zet = {}                                      # (x, y, z) window -> new state
    redenen = {}
    kandidaten = []
    twee = []
    platen = []
    kern = np.zeros_like(PAS)
    kern[H - 1:T + H + 1, :, H - 1:T + H + 1] = True
    for d, (dx, dz) in enumerate(D4):
        # B at (x, y, z), A at (x - dx, y - 1, z - dz)
        A_vol = sch(staan_vol, -dx, -1, -dz)
        A_trap = sch(staan_half & (TD == d), -dx, -1, -dz)       # a stair run going up toward B that stops one step short
        A_ok = (A_vol | A_trap) & sch(bereikt & ~DAK, -dx, -1, -dz)
        A_route = sch(route, -dx, -1, -dz)
        # B continues on the high side: the next cell is standable route at the same height or 1 higher (or a half below)
        verder = np.zeros_like(PAS)
        for oy in (0, 1):        # (not 2: a stair must never face a 2-block wall)
            verder |= sch(staan & route, dx, oy, dz)
        Bok = staan_vol & route & bereikt & verder & ~DAK
        # TWEE: a 2-block rise between two route floors (A at y - 2, nothing standable between): a 2-step stair when the step
        # line is narrow (a path / stair head) and there is room, else reported
        T2 = Bok & sch(staan_vol & route & bereikt & ~DAK, -dx, -2, -dz) & ~sch(staan, -dx, -1, -dz) & kern
        for (x, y, z) in np.argwhere(T2):
            twee.append((int(x), int(y), int(z), d))
        # slab -> slab one block higher (a slab "staircase" with a full-block step): the LOWER slab becomes a stair of its
        # material facing up (its front half stays where the slab was, its back half meets the higher slab)
        SL = staan_half & (C == BC.SLAB) & route & bereikt & ~DAK
        P3 = SL & sch(SL, dx, 1, dz) & sch(verder, dx, 1, dz)
        P3[:H] = P3[-H:] = False
        P3[:, :, :H] = P3[:, :, -H:] = False
        for (x, y, z) in np.argwhere(P3):
            platen.append((int(x), int(y), int(z), d))
        P = Bok & A_ok
        if not P.any():
            continue
        P[:H, :, :] = P[-H:, :, :] = False        # B in the halo: the neighbour tile decides... unless A is in our core
        P[:, :, :H] = P[:, :, -H:] = False
        Pa = P.copy()
        # pairs with B in the halo but A (b-placement) in the core are decided here too
        Ph = Bok & A_ok & kern & ~Pa
        for (x, y, z) in np.argwhere(Pa | Ph):
            kandidaten.append((int(x), int(y), int(z), d, bool(A_route[x, y, z]), bool(Pa[x, y, z])))
    if not kandidaten and not twee and not platen:
        return []
    kand_set = {(x, y, z, d) for (x, y, z, d, _, _) in kandidaten}

    def kop_lengte(x, y, z, d):
        """length of the step line through B along the perpendicular (same relation, same height)."""
        px, pz = D4[(d + 1) % 4]
        n = 1
        for s in (1, -1):
            k = 1
            while k <= H and (x + s * k * px, y, z + s * k * pz, d) in kand_set:
                n += 1
                k += 1
        return n

    def oppervlak(x, y, z):
        """surfaces (half blocks) of the standable floors in column (x, z) near y: list of values."""
        uit = []
        for yy in range(max(1, y - 3), min(HOOG - 3, y + 3)):
            if staan_vol[x, yy, z]:
                uit.append(2 * yy + 2)
            elif staan_half[x, yy, z]:
                uit.append(2 * yy + 1)
        return uit

    def b_mag(ax, ay, az, d):
        """a stair can stand on floor A (ax, ay, az) facing d: feet cell free, 3 headroom, no neighbour gets a too high step."""
        fy = ay + 1
        if not vervang_l[w[ax, fy, az]] or not (PAS[ax, fy + 1, az] and PAS[ax, fy + 2, az]):
            return False
        if (ax + x0, fy, az + z0) in poi:
            return False
        sA = 2 * fy
        bx, bz = ax - D4[d][0], az - D4[d][1]           # behind the stair: a floor at about the same height (no stub on a ledge)
        if not (0 <= bx < w.shape[0] and 0 <= bz < w.shape[2]) or not any(sA - 1 <= s <= sA + 1 for s in oppervlak(bx, fy, bz)):
            return False
        for e in range(4):
            if e == d:
                continue
            nx, nz = ax + D4[e][0], az + D4[e][1]
            if not (0 <= nx < w.shape[0] and 0 <= nz < w.shape[2]):
                return False
            if any(sA - 2 <= s < sA for s in oppervlak(nx, fy, nz)):
                return False
            if hecht_l[w[nx, fy, nz]]:
                return False
        return True

    def a_mag(x, y, z):
        if not LU[x, y + 1, z] or not PAS[x, y + 2, z]:
            return False
        for e in range(4):
            nx, nz = x + D4[e][0], z + D4[e][1]
            if hecht_l[w[nx, y, nz]]:
                return False
        return True

    def vlak_verder(x, y, z, d):
        nx, nz = x + D4[d][0], z + D4[d][1]
        return bool(staan[nx, y, nz] and route[nx, y, nz])
    # B continues at its own height (or a half lower), or the block beyond it (one higher) becomes a stair in the same direction
    # too (chains resolved from the top): never a stair whose tall half still faces a full-block step (a 1:1 slope partly done)
    geldig = set(kand_set)
    while True:
        weg = {c for c in geldig if not vlak_verder(*c) and (c[0] + D4[c[3]][0], c[1] + 1, c[2] + D4[c[3]][1], c[3]) not in geldig}
        if not weg:
            break
        geldig -= weg

    def keten_ok(x, y, z, d):
        return (x, y, z, d) in geldig

    # choose per B one facing: the one where the route goes on up, else the longest step line
    perB = collections.defaultdict(list)
    for (x, y, z, d, a_route, b_kern) in kandidaten:
        perB[(x, y, z)].append((d, a_route, b_kern))
    for (x, y, z), lijst in perB.items():
        bruikbaar = []
        for (d, a_route, b_kern) in lijst:
            dx, dz = D4[d]
            if in_puzzel(x, y, z):
                continue
            if not a_route and kop_lengte(x, y, z, d) > MAX_KOP:
                tel["natuur_lang"] += 1
                continue
            hoger = any(s > 2 * y + 2 for s in oppervlak(x + dx, y + 1, z + dz))
            if not keten_ok(x, y, z, d):
                tel["keten"] += 1
                continue
            bruikbaar.append((not hoger, -kop_lengte(x, y, z, d), d, b_kern))
        if not bruikbaar:
            continue
        bruikbaar.sort()
        _, _, d, b_kern = bruikbaar[0]
        dx, dz = D4[d]
        ax, ay, az = x - dx, y - 1, z - dz
        sB = TG.pal[w[x, y, z]]
        trap_b, plaat_b = M.trap(sB), M.plaat(sB)
        hoger = any(s > 2 * y + 2 for s in oppervlak(x + dx, y + 1, z + dz)) or any(
            s > 2 * y + 2 for e in range(4) if e != (d + 2) % 4 for s in oppervlak(x + D4[e][0], y + 1, z + D4[e][1]))
        if a_mag(x, y, z) and (trap_b or (plaat_b and not hoger)):
            if not b_kern:
                continue                                          # B is the neighbour tile's: it does (a) itself
            zet[(x, y, z)] = ("trap", trap_b, d) if trap_b else ("plaat", plaat_b, d)
            redenen[(x, y, z)] = "a"
            continue
        # (b): on A, in front of B
        if not (H <= ax < T + H and H <= az < T + H):
            continue
        if (ax, ay + 1, az) in zet or (ax, ay, az) in zet or C[ax, ay, az] != BC.SOLID:
            continue                                              # (b) only on a full block that stays a full block
        if not b_mag(ax, ay, az, d):
            tel["geen_plek"] += 1
            if not a_mag(x, y, z):
                tel["waarom: boven B " + TG.pal[w[x, y + 1, z]].split("[")[0]] += 1
            elif not trap_b:
                tel["waarom: geen trap voor " + sB.split("[")[0]] += 1
            else:
                tel["waarom: plaat, maar hoger"] += 1
            if len(voorbeelden["geen_plek"]) < 2000:
                voorbeelden["geen_plek"].append((x + x0, y + 1, z + z0, NAAM[d]))
            continue
        sA = TG.pal[w[ax, ay, az]]
        mat = trap_b or M.trap(sA)
        if mat:
            zet[(ax, ay + 1, az)] = ("trap", mat, d)
        else:
            pl = plaat_b or M.plaat(sA)
            if not pl:
                tel["geen_materiaal"] += 1
                if len(voorbeelden["geen_materiaal"]) < 2000:
                    voorbeelden["geen_materiaal"].append((x + x0, y + 1, z + z0, sB.split("[")[0]))
                continue
            zet[(ax, ay + 1, az)] = ("plaat", pl, d)
        redenen[(ax, ay + 1, az)] = "b"
    for (x, y, z, d) in platen:
        if (x, y, z) in zet or in_puzzel(x, y, z):
            continue
        mat = M.trap_van_plaat(TG.pal[w[x, y, z]])
        if not mat:
            tel["plaat_geen_trap"] += 1
            continue
        zet[(x, y, z)] = ("trap", mat, d)
        redenen[(x, y, z)] = "b3"
    # 2-block rises: B becomes a stair (a) AND a stair goes on A in front of it (b): 4 half steps
    twee_set = set(twee)

    def kop2(x, y, z, d):
        px, pz = D4[(d + 1) % 4]
        n = 1
        for sg in (1, -1):
            k = 1
            while k <= H and (x + sg * k * px, y, z + sg * k * pz, d) in twee_set:
                n += 1
                k += 1
        return n
    for (x, y, z, d) in twee:
        dx, dz = D4[d]
        ax, ay, az = x - dx, y - 2, z - dz
        b_kern = H <= x < T + H and H <= z < T + H
        a_kern = H <= ax < T + H and H <= az < T + H
        if not (b_kern or a_kern) or in_puzzel(x, y, z):
            continue
        sB, sA = TG.pal[w[x, y, z]], TG.pal[w[ax, ay, az]]
        trap_b = M.trap(sB)
        mat_a = trap_b or M.trap(sA)
        reden = None
        if not (vlak_verder(x, y, z, d) or (x + dx, y + 1, z + dz, d) in geldig):
            reden = "plek"
        elif kop2(x, y, z, d) > MAX_KOP:
            reden = "lang"
        elif not trap_b or not mat_a:
            reden = "materiaal"
        elif not a_mag(x, y, z) or C[ax, ay, az] != BC.SOLID or not b_mag(ax, ay, az, d):
            reden = "plek"
        elif (ax, ay, az) in zet or ((x, y, z) in zet and zet[(x, y, z)][2] != d):
            reden = "plek"
        if reden:
            if b_kern:
                tel["twee"] += 1
                tel["twee_" + reden] += 1
                if len(voorbeelden["twee"]) < 4000:
                    voorbeelden["twee"].append((x + x0, y + 1, z + z0, NAAM[d], reden))
            continue
        if b_kern and (x, y, z) not in zet:
            zet[(x, y, z)] = ("trap", trap_b, d)
            redenen[(x, y, z)] = "a2"
            tel["twee_gemaakt"] += 1
        if a_kern and (ax, ay + 1, az) not in zet:
            zet[(ax, ay + 1, az)] = ("trap", mat_a, d)
            redenen[(ax, ay + 1, az)] = "b2"
    if not zet:
        return []
    # write the new blocks into the window (stairs straight first), then the vanilla shapes
    for (x, y, z), (soort, blok, d) in zet.items():
        s = trap_staat(blok, NAAM[d]) if soort == "trap" else plaat_staat(blok)
        w[x, y, z] = TG.id(s)
    for (x, y, z), (soort, blok, d) in zet.items():
        if soort == "trap":
            vm = vorm(get, x, y, z, d)
            if vm != "straight":
                w[x, y, z] = TG.id(trap_staat(blok, NAAM[d], vm))
    nieuw = w[H:H + T, :, H:H + T]
    oud = v_core
    wijz = []
    for (x, y, z) in zet:
        lx, lz = x - H, z - H
        if 0 <= lx < T and 0 <= lz < T and nieuw[lx, y, lz] != oud[lx, y, lz]:
            X, Z = lx + t[0] * T, lz + t[1] * T
            wijz.append((X, y, Z, TG.pal[oud[lx, y, lz]], TG.pal[nieuw[lx, y, lz]], redenen[(x, y, z)]))
    if wijz and not droog:
        TG.schrijf(t, nieuw.copy(), extra=TG.nbt(t))
        TG.cache[t] = nieuw.copy()
    elif wijz:
        TG.cache[t] = nieuw.copy()            # dry run: neighbours see it too (counts like a real run), nothing on disk
    return wijz


# ------------------------------------------------------------------------------------------------ zones / ledger
_KEIZER = None


def in_keizer(x, z):
    """z11-land: VastelandVorm.inKeizer (the KX/KZ outline, tools/vadsrijk/zone11/keizergrens.py) for the columns zone 10 and 11 share."""
    global _KEIZER
    if _KEIZER is None:
        import re
        from matplotlib.path import Path
        src = open(os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "indeling", "VastelandVorm.java"),
                   encoding="utf-8").read()
        kx = [int(v) for v in re.search(r"int\[\] KX = \{([^}]*)\}", src).group(1).split(",")]
        kz = [int(v) for v in re.search(r"int\[\] KZ = \{([^}]*)\}", src).group(1).split(",")]
        _KEIZER = Path(np.stack([kx, kz], 1))
    return bool(_KEIZER.contains_point((x + .5, z + .5)))


def zone_van(x, z):
    a0, b0, a1, b1 = IN.TEGELS["z11"]
    c0, d0, c1, d1 = IN.TEGELS["z10"]
    if c0 <= x // T <= c1 and d0 <= z // T <= d1 and x // T >= 85 and in_keizer(x, z):
        return "z11"                 # z11-land: in the shared tiles (tx 85..90) the Keizerrijk is zone 11 (VadsrijkZones.zoneVan does the same)
    for k in ("kamp", "z1", "z2", "z3", "z4", "z5", "z6", "z7", "z8", "z9", "z10", "z11"):
        a0, b0, a1, b1 = IN.LAND[k]
        if a0 <= x <= a1 and b0 <= z <= b1:
            return k
    tx, tz = x // T, z // T
    for k in ("kamp", "z1", "z2", "z3", "z5", "z4", "z6", "z7", "z8", "z9", "z10", "z11"):
        a0, b0, a1, b1 = IN.TEGELS[k]
        if a0 <= tx <= a1 and b0 <= tz <= b1:
            return k
    return "vl" if tx >= VL_TX0 else "zee"


VL_TX0 = 50          # 1.11 Het Grote Vasteland: the mainland tiles (vasteland/plan_vl.py TX0..) outside the zone 6/7 boxes = "vl"


def tegels_van_zones(zones, alle):
    gekozen = set()
    for (tx, tz) in alle:
        binnen = [k for k, (a0, b0, a1, b1) in IN.TEGELS.items() if a0 <= tx <= a1 and b0 <= tz <= b1]
        if binnen and all(k in zones for k in binnen):
            gekozen.add((tx, tz))
        elif not binnen and "vl" in zones and tx >= VL_TX0:
            gekozen.add((tx, tz))
    return gekozen


def log_pad(map_):
    return LOG if os.path.abspath(map_) == os.path.abspath(VB.UIT) else os.path.join(map_, "_stapjes_log.json")


def lees_log(map_=VB.UIT):
    try:
        with open(log_pad(map_), encoding="utf-8") as f:
            return json.load(f).get("cellen", {})
    except (OSError, ValueError):
        return {}


def schrijf_log(cellen, map_=VB.UIT):
    regels = ['{"_uitleg": "GENERATED by tools/vadsrijk/stapjes.py: every cell the half-step pass changed, \\"x,y,z\\": [state before '
              '(what the live world generated), state after, a|b]. stapjes.py --patch turns this into the live stamp patches.",',
              ' "cellen": {']
    keys = sorted(cellen, key=lambda k: tuple(int(v) for v in k.split(",")))
    for i, k in enumerate(keys):
        regels.append(f'  "{k}": {json.dumps(cellen[k])}' + ("," if i < len(keys) - 1 else ""))
    regels.append(" }}")
    with open(log_pad(map_), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(regels) + "\n")


def naloop(tegels=None, map_=VB.UIT, praat=True, droog=False, rapport=False, zones=None, met_bereik=True, verbind_na=True):
    t0 = time.time()
    TG = VB._Tegels(map_)
    a9, b9, c9, d9 = IN.TEGELS["z9"]                # z9-wereld: built in half steps by its own builders (zone9/loopcheck9.py proves it)
    alle = [(tx, tz) for tx, tz, _ in TG.TL.tegels(map_) if not (a9 <= tx <= c9 and b9 <= tz <= d9)]
    lijst = alle if tegels is None else [t for t in tegels if t in set(alle)]
    if zones:
        z = tegels_van_zones(zones, alle)
        lijst = [t for t in lijst if t in z]
    # z8-wereld VERZOEK: zone 8 is built in half steps by its own builders (zone8/loopcheck8.py proves it, there AND back); this pass would
    # turn merlons, parapets and dais rims of the castles into stairs (burcht_beer.DOOS, burcht_das.DOOS, the two northern ones, the field)
    a0, b0, a1, b1 = IN.TEGELS["z8"]
    lijst = [t for t in lijst if not (a0 <= t[0] <= a1 and b0 <= t[1] <= b1)]
    # z10-land: De Holle Berg and Het Keizerrijk are built in half steps by their own builders (galleries, stair and ramps in slabs;
    # bereik10.py checks the route); natural rock keeps its full steps, the halls and towns come with their own steps
    for k in ("z10", "z11", "z11_noord"):
        a0, b0, a1, b1 = IN.TEGELS[k]
        lijst = [t for t in lijst if not (a0 <= t[0] <= a1 and b0 <= t[1] <= b1)]
    lijst.sort(key=lambda t: (t[1], t[0]))          # row by row: the LRU cache keeps the 3 rows of neighbours
    M = Materialen()
    L = Luts(TG, M)
    bereik = Bereik() if met_bereik else None
    puzzels = puzzel_dozen()
    poi = VB.poi_cellen()
    tel = collections.Counter()
    voorbeelden = collections.defaultdict(list)
    log = lees_log(map_)
    oud_per = collections.defaultdict(list)
    for k, v in log.items():
        X, y, Z = (int(q) for q in k.split(","))
        oud_per[(X // T, Z // T)].append((X, y, Z, v[0], v[1]))
    per_zone = collections.Counter()
    per_zone_soort = collections.Counter()
    alle_wijz = []
    herschreven = 0
    for i, t in enumerate(lijst):
        wijz = pas_tegel(TG, L, M, t, bereik, puzzels, poi, tel, voorbeelden, droog=droog, oud_per=oud_per)
        if wijz:
            herschreven += 1
        for (x, y, z, a, b, r) in wijz:
            zn = zone_van(x, z)
            per_zone[zn] += 1
            per_zone_soort[(zn, r[0])] += 1
            alle_wijz.append((x, y, z, a, b, r))
            k = f"{x},{y},{z}"
            if k in log:
                log[k] = [log[k][0], b, r]                  # keep the first 'before' state (the live one)
                oud_per[(x // T, z // T)].append((x, y, z, log[k][0], b))
            else:
                log[k] = [a, b, r]
                oud_per[(x // T, z // T)].append((x, y, z, a, b))
        if praat and i % 50 == 49:
            print(f"  stapjes: {i + 1}/{len(lijst)} tegels, {len(alle_wijz)} blokken ({time.time() - t0:.0f} s)", flush=True)
    if droog:
        os.makedirs(os.path.join(HIER, "_cache"), exist_ok=True)
        with open(os.path.join(HIER, "_cache", "stapjes_droog.json"), "w", encoding="utf-8") as f:
            json.dump(alle_wijz, f)
    if not droog and alle_wijz:
        log = {k: v for k, v in log.items() if v[0] != v[1]}
        schrijf_log(log, map_)
    if praat:
        zs = ", ".join(f"{k} {per_zone[k]} (a {per_zone_soort[(k, 'a')]}, b {per_zone_soort[(k, 'b')]})" for k in sorted(per_zone))
        print(f"stapjes: {len(lijst)} tegels bekeken, {herschreven} {'zouden worden ' if droog else ''}herschreven, "
              f"{len(alle_wijz)} stapjes{' (droog)' if droog else ''}: {zs or '-'}; niet: geen plek {tel['geen_plek']}, geen materiaal "
              f"{tel['geen_materiaal']}, natuur-rand te lang {tel['natuur_lang']}; 2-hoog op een route: {tel['twee_gemaakt']} als 2-traps trap, {tel['twee']} gemeld (lang {tel['twee_lang']}, materiaal {tel['twee_materiaal']}, plek {tel['twee_plek']}) "
              f"({time.time() - t0:.0f} s)", flush=True)
    if verbind_na and not droog and alle_wijz:
        # fences/walls/panes next to a block that became a stair connect differently: the connection pass on those tiles
        VB.naloop(sorted({(x // T, z // T) for (x, y, z, *_r) in alle_wijz}), map_, praat=praat, werkers=2)
    if rapport:
        if droog and not alle_wijz and log:
            # a dry run that finds nothing new: report everything the ledger holds (all runs so far) + this run's leftovers
            alle_wijz = []
            for k, v in lees_log(map_).items():
                x, y, z = (int(q) for q in k.split(","))
                if zones and (x // T, z // T) not in tegels_van_zones(zones, [(x // T, z // T)]):
                    continue
                alle_wijz.append((x, y, z, v[0], v[1], v[2]))
                per_zone[zone_van(x, z)] += 1
                per_zone_soort[(zone_van(x, z), v[2][0])] += 1
            droog = "ledger"
        schrijf_rapport(alle_wijz, per_zone, per_zone_soort, tel, voorbeelden, droog, len(lijst))
    return alle_wijz


def schrijf_rapport(wijz, per_zone, per_zone_soort, tel, vb, droog, n_tegels):
    r = ["# STAPJES_RAPPORT: half steps on the built walking routes (tools/vadsrijk/stapjes.py)", "",
         f"GENERATED {time.strftime('%Y-%m-%d %H:%M')}"
         f"{' (all steps in the ledger stapjes_log.json; a dry run found nothing new)' if droog == 'ledger' else ' (dry run)' if droog else ''}: "
         f"{n_tegels} tiles, {len(wijz)} blocks.",
         "(a) = the higher route block became a stair, (b) = a stair/slab put on the lower block in front of it.", "",
         "| zone | stapjes | (a) | (b) |", "|---|---|---|---|"]
    for k in sorted(per_zone):
        r.append(f"| {k} | {per_zone[k]} | {per_zone_soort[(k, 'a')]} | {per_zone_soort[(k, 'b')]} |")
    r += ["", f"Not fixed: no room for a stair {tel['geen_plek']}, no material {tel['geen_materiaal']}; natural step line too long "
          f"(left alone, nature) {tel['natuur_lang']}.", f"2-block rises on a route: {tel['twee_gemaakt']} made into a 2-step stair; "
          f"{tel['twee']} reported (step line longer than {MAX_KOP} = a wall/terrace edge: {tel['twee_lang']}, no material "
          f"{tel['twee_materiaal']}, no room {tel['twee_plek']}).", ""]
    # examples: clusters of changes (one per 24x24 area), the biggest first
    groep = collections.defaultdict(list)
    for (x, y, z, a, b, rr) in wijz:
        groep[(zone_van(x, z), x // 24, z // 24)].append((x, y, z, b))
    r += ["## Biggest spots per zone (look in the dev client: /tp x y z)", ""]
    for zn in sorted({k[0] for k in groep}):
        g = sorted(((len(v), v) for k, v in groep.items() if k[0] == zn), key=lambda q: -q[0])[:8]
        r.append(f"### {zn}")
        r.append("")
        for n, v in g:
            x, y, z, b = v[len(v) // 2]
            r.append(f"- {x} {y} {z}: {n} blocks (e.g. {b.split('[')[0]})")
        r.append("")
    waarom = sorted(((v, k) for k, v in tel.items() if k.startswith("waarom: ")), reverse=True)[:25]
    if waarom:
        r += ["## Why no stair could go in (top reasons)", ""] + [f"- {v}x {k[8:]}" for v, k in waarom] + [""]
    for titel, k in (("2-block rises on a route, not changed (x y z, up-direction, why)", "twee"), ("No room for a stair", "geen_plek"),
                     ("No stair material", "geen_materiaal")):
        lst = vb.get(k, [])
        if not lst:
            continue
        r += [f"## {titel} (first {min(len(lst), 60)} of {tel[k]})", ""]
        for e in lst[:60]:
            r.append("- " + " ".join(str(v) for v in e))
        r.append("")
    with open(RAPPORT, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(r) + "\n")
    print(f"  {os.path.relpath(RAPPORT, ROOT)}")


# ------------------------------------------------------------------------------------------------ live stamp patches
PATCH_ZONES = ("kamp", "z1", "z2", "z3", "z4", "z5", "z6")   # (zone 7 + the mainland are new land: their chunks generate from
                                                              #  the new tiles; a live stamp there would only find sea)


def maak_patches(map_=VB.UIT, droog=False):
    """data/guhs/vadsrijk/patch/stapjes_<zone>.json + .stempel.nbt from the ledger: only cells whose tile still holds the
    'after' state (a later regen may have changed them). Beleid 'stapjes' (WereldStempel): a cell changes only when it still holds
    the generated block (the 'before' state); an added stair (before = air) only on a solid floor; never a block entity."""
    sys.path.insert(0, os.path.join(HIER, "wereld"))
    sys.path.insert(0, os.path.join(HIER, "kamp"))
    import gzip
    import struct
    import nbtsnel
    log = lees_log(map_)
    TG = VB._Tegels(map_)
    groepen = collections.defaultdict(list)
    weg = 0
    for k in sorted(log, key=lambda k: tuple(int(v) for v in k.split(","))):
        x, y, z = (int(v) for v in k.split(","))
        oud, nw = log[k][0], log[k][1]
        v = TG.dicht((x // T, z // T))
        if v is None or TG.pal[v[x % T, y, z % T]] != nw:
            weg += 1
            continue
        zn = zone_van(x, z)
        if zn not in PATCH_ZONES:
            continue
        groepen[zn].append((x, y, z, oud, nw))
    namen = []
    for zn in PATCH_ZONES:
        cel = groepen.get(zn, [])
        naam = f"stapjes_{zn}"
        if not cel:
            continue
        namen.append(naam)
        cel.sort(key=lambda c: (c[0] >> 4, c[2] >> 4, c[1], c[0], c[2]))
        palet = {}
        pos, oud, nieuw = [], [], []
        for (x, y, z, a, b) in cel:
            pos += [x, y, z]
            oud.append(palet.setdefault(a, len(palet)))
            nieuw.append(palet.setdefault(b, len(palet)))
        chunks = {(c[0] >> 4, c[2] >> 4) for c in cel}
        print(f"  patch {naam}: {len(cel)} cellen in {len(chunks)} chunks, palet {len(palet)}", flush=True)
        if droog:
            continue
        s, named = nbtsnel._str, nbtsnel._named
        body = b"\x0a" + s("")
        body += named(3, "versie") + struct.pack(">i", 1)
        body += named(9, "palet") + bytes([8]) + struct.pack(">i", len(palet)) + b"".join(s(p) for p in palet)
        for nm, arr in (("pos", pos), ("oud", oud), ("nieuw", nieuw)):
            body += named(11, nm) + struct.pack(">i", len(arr)) + np.asarray(arr, ">i4").tobytes()
        body += named(9, "nbt") + bytes([10]) + struct.pack(">i", 0)
        body += b"\x00"
        with open(os.path.join(PATCHES, naam + ".stempel.nbt"), "wb") as f:
            f.write(gzip.compress(body, compresslevel=9, mtime=0))
        js = {"_uitleg": "1.11 stapjes (GENERATED by tools/vadsrijk/stapjes.py --patch from stapjes_log.json): the half steps on the "
                         "built walking routes of this zone, put into the already generated world. Beleid 'stapjes': a cell only changes "
                         "when it still holds the generated block (the 'oud' state); an added stair (oud = air) only where the cell is "
                         "still air/grass and the floor under it is still there; never a block entity.",
              "soort": "stempel", "dimensie": "guhs:vadsrijk",
              "beschrijving": f"halve stapjes op de looproutes van {zn} (trappen bij bruggen, ingangen en lange trappen)",
              "gebied": zn, "beleid": "stapjes", "stempel": naam + ".stempel.nbt", "cellen": len(cel)}
        with open(os.path.join(PATCHES, naam + ".json"), "w", encoding="utf-8", newline="\n") as f:
            f.write(json.dumps(js, indent=2, ensure_ascii=False) + "\n")
    print(f"stapjes --patch: {sum(len(v) for v in groepen.values())} cellen in {len(namen)} patches ({', '.join(namen)}); "
          f"{weg} uit het logboek staan niet meer zo in de tegels (overgeslagen)")
    return namen


def terug(doos, materiaal=None, map_=VB.UIT):
    """Put the ledger cells inside doos (x0, z0, x1, z1) back to their state before the pass (only those whose before/after state
    contains `materiaal`, when given), when the tile still holds the pass's state; drop them from the ledger. For a spot where the
    pass got it wrong: fix the rule, run this, then the pass again on those tiles."""
    log = lees_log(map_)
    TG = VB._Tegels(map_)
    x0, z0, x1, z1 = doos
    per = collections.defaultdict(list)
    for k, v in list(log.items()):
        x, y, z = (int(q) for q in k.split(","))
        if not (x0 <= x <= x1 and z0 <= z <= z1):
            continue
        if materiaal and materiaal not in v[0] and materiaal not in v[1]:
            continue
        per[(x // T, z // T)].append((x, y, z, v[0], v[1], k))
    n = 0
    for t, lijst in sorted(per.items()):
        w = TG.dicht(t)
        if w is None:
            continue
        w = w.copy()
        for (x, y, z, oud, nw, k) in lijst:
            if TG.pal[w[x % T, y, z % T]] == nw:
                w[x % T, y, z % T] = TG.id(oud)
                n += 1
            del log[k]
        TG.schrijf(t, w, extra=TG.nbt(t))
        TG.cache[t] = w
    schrijf_log(log, map_)
    print(f"stapjes --terug: {n} cellen teruggezet in {len(per)} tegels: {';'.join(f'{a},{b}' for a, b in sorted(per))}")
    return sorted(per)


def dak_terug(map_=VB.UIT):
    """Put back every ledger cell that sits on a roof/dome (the DAK rule of pas_tegel, judged on the current tiles); returns the
    tiles. (For cells made before the roof rule existed.)"""
    log = lees_log(map_)
    TG = VB._Tegels(map_)

    def blok(x, y, z):
        v = TG.dicht((x // T, z // T))
        return "minecraft:air" if v is None else TG.pal[v[x % T, y, z % T]]

    def kl(x, y, z):
        s = blok(x, y, z)
        return BC.AIR if s.split("[")[0] in VB.LUCHT else BC.klasse(s)

    M = Materialen()

    def is_dak(x, y, z):          # floor block at y (the DAK rule of pas_tegel, with a built floor as the room floor)
        if any(kl(x, yy, z) not in BC.PASSABLE for yy in range(y + 1, HOOG)):
            return False
        for k in range(3, 23):
            c = kl(x, y - k, z)
            if c == BC.AIR:
                continue
            if k < 4 or c not in (BC.SOLID, BC.SLAB, BC.STAIR):
                return False
            return M.soort(blok(x, y - k, z)) == ROUTE or c != BC.SOLID
        return False
    weg = []
    for k, v in log.items():
        x, y, z = (int(q) for q in k.split(","))
        vloer_y = y if v[2].startswith("a") or v[2] == "b3" else y - 1
        if is_dak(x, vloer_y, z):
            weg.append((x, y, z, v[0], v[1], k))
    per = collections.defaultdict(list)
    for c in weg:
        per[(c[0] // T, c[2] // T)].append(c)
    for t, lijst in sorted(per.items()):
        w = TG.dicht(t).copy()
        for (x, y, z, oud, nw, k) in lijst:
            if TG.pal[w[x % T, y, z % T]] == nw:
                w[x % T, y, z % T] = TG.id(oud)
            del log[k]
        TG.schrijf(t, w, extra=TG.nbt(t))
        TG.cache[t] = w
    schrijf_log(log, map_)
    print(f"stapjes --dak-terug: {len(weg)} cellen op daken/koepels teruggezet in {len(per)} tegels: "
          f"{';'.join(f'{a},{b}' for a, b in sorted(per))}")
    return sorted(per)


# ------------------------------------------------------------------------------------------------ hooks
def na(tegels=None, map_=VB.UIT):
    """Run naloop in its own process (the zone makers have kit modules with clashing names on sys.path)."""
    import subprocess
    cmd = [sys.executable, os.path.abspath(__file__), "--map", map_]
    if tegels is not None:
        tegels = list(tegels)
        if not tegels:
            return
        cmd.append("--alleen=" + ";".join(f"{a},{b}" for a, b in tegels))
        if len(cmd[-1]) > 20000:
            cmd.pop()
    subprocess.run(cmd, cwd=ROOT, check=True)


def na_sinds(t0, map_=VB.UIT):
    """Run the pass on every tile written since time t0. Skipped when GUHS_VERBIND_LATER=1 (maak_kaart runs it at the end)."""
    if os.environ.get("GUHS_VERBIND_LATER") == "1":
        return
    sys.path.insert(0, os.path.join(HIER, "audit"))
    import tegellezer as TL
    tegels = [(tx, tz) for tx, tz, p in TL.tegels(map_) if os.path.getmtime(p) >= t0 - 1]
    if tegels:
        na(tegels, map_)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--alleen", default=None, help="tx,tz;tx,tz;...")
    ap.add_argument("--zones", default=None, help="kamp,z1,...,z7,vl: only the tiles of these zone boxes (indeling.TEGELS); "
                    "vl = the mainland tiles outside every box (tx >= 50)")
    ap.add_argument("--map", default=VB.UIT)
    ap.add_argument("--droog", action="store_true", help="count only, write nothing")
    ap.add_argument("--rapport", action="store_true", help="write STAPJES_RAPPORT.md")
    ap.add_argument("--zonder-bereik", action="store_true", help="ignore _cache/bereikt_vloer.npz (material rules only)")
    ap.add_argument("--terug", default=None, help="x0,z0,x1,z1[,materiaal]: put the pass's cells in this box back (see terug())")
    ap.add_argument("--dak-terug", action="store_true", help="put back the ledger cells that sit on roofs/domes")
    ap.add_argument("--patch", action="store_true", help="(re)build the live stamp patches stapjes_<zone> from the ledger")
    a = ap.parse_args()
    if a.patch:
        maak_patches(a.map, droog=a.droog)
        return
    if a.dak_terug:
        dak_terug(a.map)
        return
    if a.terug:
        d = a.terug.split(",")
        terug(tuple(int(v) for v in d[:4]), d[4] if len(d) > 4 else None, a.map)
        return
    tegels = None
    if a.alleen:
        tegels = [tuple(int(v) for v in s.split(",")) for s in a.alleen.split(";") if s.strip()]
    zones = set(a.zones.split(",")) if a.zones else None
    naloop(tegels, a.map, droog=a.droog, rapport=a.rapport, zones=zones, met_bereik=not a.zonder_bereik)


if __name__ == "__main__":
    main()
