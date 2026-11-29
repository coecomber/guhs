"""[113-land] Het niemandsland: the small built things on the mainland between the zones (test client 3 feedback, Ronde 19).

  * the 6<->7 spots: caravan rest, bridge-keeper's cottage, fishing jetty, flower meadow with a hive post + picnic blanket, ruined
    lookout tower, overturned cart; small campfires along the other roads; old Imperial boundary posts; a picnic spot, funny
    signposts and a bench with a view (ids + coordinates: guhs_vw_tools/NIEMANDSLAND.md, mirrored in POI below);
  * lamp posts along every mainland road between zones: every 24 blocks, alternating left/right, in the style of the nearest
    zone (Zijdeland: palm-wood post + brass oil lamp; Vadswatt: copper post + vw_sierlantaarn; no-man's-land: spruce post +
    lantern + a small distance sign). Never on the hidden paradise trails (tunnel_w, tunnel_z, pas_no);
  * the hidden paradise entrances: a waterfall curtain in front of the west tunnel mouth (open 2 blocks above the river water
    for the Zeilbootje: BootEntity looks for water one block above its feet), glow-berry vine curtains, mossy stone-brick mouth
    aprons, an overturned half-overgrown signpost "P..p P..rad..s" where each trail turns into stepping stones.

Everything is a pure function of the plan (plan_vl.kolom with the spot pads VLAKKEN) and is built once per run as a sparse
world-coordinate block map; maak_vl pastes the part inside each tile. Run via maak_vl.py (never on its own).
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.dirname(HIER))
import plan_vl as PL  # noqa: E402
import zeenaad as ZN  # noqa: E402

# ---- the published spots (stand y = ground + 1). NEVER rename an id (NIEMANDSLAND.md) -------------------------------------
POI = {
    "nl_karavaanrust": (3698, 65, -1236), "nl_karavaanrust_bultguh": (3704, 65, -1231), "nl_karavaanrust_guh": (3693, 65, -1231),
    "nl_brugwachter": (3890, 66, -1361),
    "nl_vissersplek": (4008, 65, -1434), "nl_vissersplek_stek": (4008, 62, -1428),
    "nl_bloemenweide": (3760, 66, -1505), "nl_bloemenweide_slaper": (3759, 66, -1504), "nl_bloemenweide_bijenkorf": (3767, 66, -1511),
    "nl_uitkijktoren": (4150, 67, -1300), "nl_uitkijktoren_top": (4150, 81, -1300),
    "nl_omgevallen_kar": (4294, 69, -1428), "nl_omgevallen_kar_knuffel": (4297, 69, -1426),
    "nl_kampvuur_saffraanweg": (4566, 69, -622), "nl_kampvuur_lange_vinger": (5568, 68, -816),
    "nl_kampvuur_oostweg": (4729, 78, -2020), "nl_kampvuur_noordweg": (4572, 70, -2706),
    "nl_kampvuur_keizerweg": (5980, 92, -2484), "nl_kampvuur_grauwe_weg": (5538, 85, -3190),
    "nl_kampvuur_kleinweg": (5788, 77, -1786),
    "nl_grenspaal_saffraanweg": (4415, 73, -683), "nl_grenspaal_oostweg": (4916, 74, -2152),
    "nl_grenspaal_kleinweg": (5859, 74, -1665), "nl_grenspaal_keizerweg": (6058, 95, -2623),
    "nl_grenspaal_noordweg": (4696, 71, -2892),
    "nl_picknickplek": (4597, 71, -1920), "nl_wegwijzer_kruispunt": (3862, 65, -1314),
    "nl_wegwijzer_saffraan": (4322, 73, -725), "nl_uitzichtbank": (3819, 65, -1400),
    # the Pluimguh stable (coordinator request): the west door of the barn, the stable master, the training track (start at its
    # east end, then counter-clockwise: north, west, south)
    "nl_pluimguhstal": (3651, 66, -1300), "nl_pluimguhstal_meester": (3649, 66, -1305),
    "nl_pluimguhstal_baan": (3646, 66, -1300), "nl_pluimguhstal_baan_1": (3622, 66, -1313),
    "nl_pluimguhstal_baan_2": (3598, 66, -1300), "nl_pluimguhstal_baan_3": (3622, 66, -1287),
}
KAMPVUREN = [k for k in POI if k.startswith("nl_kampvuur_")]
GRENSPALEN = [k for k in POI if k.startswith("nl_grenspaal_")]

# the tower stands 3 north of its door spot
TOREN = (4150, -1303)
BRUGHUIS = (3896, -1361)

# ---- level pads: (x, z, radius, shoulder, ground top y) ---------------------------------------------------------------------
VLAKKEN = [
    (3696, -1236, 13, 6, 64),                        # karavaanrust (+ the tent and the wagon)
    (BRUGHUIS[0], BRUGHUIS[1], 6, 4, 65),            # brugwachtershuisje
    (3760, -1505, 5, 8, 65),                         # bloemenweide
    (TOREN[0], TOREN[1], 5, 4, 66),                  # uitkijktoren
    (4294, -1428, 4, 4, 68),                         # omgevallen kar
    (4597, -1920, 4, 3, 70),                         # picknickplek
    (3819, -1400, 2, 2, 64),                         # uitzichtbank
    (3622, -1300, 28, 8, 65),                        # Pluimguh stable: the training track + paddock
    (3658, -1300, 9, 5, 65),                         # Pluimguh stable: the barn
    (3862, -1314, 1, 2, 64),                         # wegwijzer kruispunt
    (4322, -725, 1, 2, 72),                          # wegwijzer saffraan
] + [(POI[k][0], POI[k][2], 3, 3, POI[k][1] - 1) for k in KAMPVUREN] \
  + [(POI[k][0], POI[k][2], 1, 2, POI[k][1] - 1) for k in GRENSPALEN]

LANG = "vadsrijk.vasteland.nl."
# sign texts (Dutch; en_us gets the same Dutch). Key -> 4 lines ("" = empty line)
TEKST = {
    "tol": ["TOL", "3 knabbels", "(of een glimlach)", "doorlopen mag altijd"],
    "paradijs": ["P..p", "P..rad..s", "", ""],
    "grens": ["Grens van het", "Grauwe Keizerrijk", "anno Grauw de 1e", "(niet verzetten)"],
    "kruis_noord": ["Vadswatt", "die kant op", "(stoom en koper)", ""],
    "kruis_zuid": ["Het Zijdeland", "die kant op", "(zand in je sokken)", ""],
    "kruis_oost": ["Niks.", "Echt niks.", "Loop maar door.", "(sst)"],
    "saffraan_oost": ["Kieszone A", "(nog in aanbouw)", "kom later terug", ""],
    "saffraan_noord": ["Keizerzone?", "NEE.", "", ""],
    "saffraan_west": ["Het Zijdeland", "zandjes, zijde", "en sterke thee", ""],
    "picknick": ["Niet de eendjes", "voeren", "(behalve met", "knabbels)"],
    "uitzicht": ["Bankje met", "uitzicht", "op De Vadsstroom", "zit lekker, njeg"],
    "karavaan": ["Karavaanrust", "water, schaduw", "en een kampvuurtje", "welkom, reiziger!"],
    "pluimstal": ["Pluimguh-stal", "veren, hooi en", "een flinke draf", "vahoeg!"],
    "pluimbaan": ["Trainingsbaan", "linksom rijden", "om de pluimpaaltjes", "niet knabbelen"],
}


# =============================================================================================================================
# helpers
# =============================================================================================================================
class Bouw:
    """A sparse world-coordinate block map (later sets win) + sign block entities."""

    def __init__(self):
        self.b = {}
        self.be = {}

    def zet(self, x, y, z, st):
        self.b[(int(math.floor(x)), int(y), int(math.floor(z)))] = st

    def leeg(self, x, y, z):
        self.zet(x, y, z, "minecraft:air")

    def doos(self, x0, y0, z0, x1, y1, z1, st):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.zet(x, y, z, st)

    def bord(self, x, y, z, st, sleutel, glow=False):
        self.zet(x, y, z, st)
        regels = TEKST[sleutel]
        msgs = [{"translate": f"{LANG}{sleutel}.{j + 1}", "fallback": t} if t else {"text": ""} for j, t in enumerate(regels)]
        leeg = {"messages": [{"text": ""}] * 4, "color": "black", "has_glowing_text": False}
        self.be[(int(math.floor(x)), int(y), int(math.floor(z)))] = {
            "id": "minecraft:sign", "is_waxed": True, "front_text": {"messages": msgs, "color": "black", "has_glowing_text": glow},
            "back_text": leeg}

    def bord_tekst(self, x, y, z, st, regels):
        """A sign with plain text (names + distances)."""
        self.zet(x, y, z, st)
        msgs = [{"text": t} for t in (list(regels) + ["", "", "", ""])[:4]]
        leeg = {"messages": [{"text": ""}] * 4, "color": "black", "has_glowing_text": False}
        self.be[(int(math.floor(x)), int(y), int(math.floor(z)))] = {
            "id": "minecraft:sign", "is_waxed": True, "front_text": {"messages": msgs, "color": "black", "has_glowing_text": False},
            "back_text": leeg}


class Grond:
    """The plan columns of a small box (plan_vl.kolom: roads + pads included)."""

    def __init__(self, x0, z0, x1, z1):
        self.x0, self.z0 = int(x0), int(z0)
        xs = np.arange(int(x0), int(x1) + 1, dtype=np.float64)
        zs = np.arange(int(z0), int(z1) + 1, dtype=np.float64)
        X, Z = np.meshgrid(xs, zs, indexing="ij")
        self.X, self.Z = X, Z
        self.c = PL.kolom(X, Z)

    def _ik(self, x, z):
        return int(math.floor(x)) - self.x0, int(math.floor(z)) - self.z0

    def h(self, x, z):
        i, k = self._ik(x, z)
        return int(self.c["h"][i, k])

    def land(self, x, z):
        i, k = self._ik(x, z)
        return self.c["soort"][i, k] == 0 and self.c["w"][i, k] < 0

    def water(self, x, z):
        i, k = self._ik(x, z)
        return self.c["w"][i, k] >= 0

    def weg(self, x, z):
        i, k = self._ik(x, z)
        return bool(self.c["weg"][i, k])

    def opp(self, x, z):
        i, k = self._ik(x, z)
        return PL.OPP[int(self.c["opp"][i, k])]

    def veld(self, naam, x, z):
        i, k = self._ik(x, z)
        return self.c[naam][i, k]


def h01(x, z, seed):
    return float(ZN.hash01(np.array([float(x)]), np.array([float(z)]), seed)[0])


RICHTING = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
TEGEN = {"north": "south", "south": "north", "west": "east", "east": "west"}
ROT = {"south": 0, "west": 4, "north": 8, "east": 12}       # standing sign rotation that faces that way


def kardinaal(dx, dz):
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


def naar_weg(x, z):
    """Direction (cardinal) from (x, z) to the nearest road sample + that sample index."""
    W = PL.wegen()
    d, j = W["boom"].query([x + 0.5, z + 0.5])
    px, pz = W["xz"][j]
    return kardinaal(px - x - 0.5, pz - z - 0.5), int(j)


def bloemen_mix(hs):
    lijst = ["minecraft:poppy", "minecraft:dandelion", "minecraft:oxeye_daisy", "minecraft:cornflower", "minecraft:azure_bluet",
             "minecraft:allium", "minecraft:pink_tulip", "minecraft:white_tulip", "minecraft:lily_of_the_valley",
             "minecraft:pink_petals[facing=north,flower_amount=4]", "minecraft:pink_petals[facing=east,flower_amount=3]",
             "minecraft:short_grass", "minecraft:short_grass"]
    return lijst[int(hs * len(lijst)) % len(lijst)]


def log_bank(B, x, y, z, as_, lang=3, soort="minecraft:stripped_spruce_log"):
    dx, dz = (1, 0) if as_ == "x" else (0, 1)
    for t in range(lang):
        B.zet(x + dx * t, y, z + dz * t, f"{soort}[axis={as_}]")


def lantaarnpaal(B, x, y, z, hoog=2, paal="minecraft:spruce_fence", lamp="minecraft:lantern[hanging=false,waterlogged=false]"):
    for t in range(hoog):
        B.zet(x, y + t, z, paal)
    B.zet(x, y + hoog, z, lamp)


def tuintje(B, G, cx, cz, r, seed, dicht=0.35, gras_top=True):
    """Grass + flowers on the land columns of a disc (not on roads/water); the top becomes grass_block when gras_top."""
    for x in range(int(cx - r), int(cx + r) + 1):
        for z in range(int(cz - r), int(cz + r) + 1):
            if (x - cx) ** 2 + (z - cz) ** 2 > r * r or not G.land(x, z) or G.weg(x, z):
                continue
            g = G.h(x, z)
            if gras_top:
                B.zet(x, g, z, "minecraft:grass_block[snowy=false]")
            hs = h01(x, z, seed)
            if hs < dicht:
                B.zet(x, g + 1, z, bloemen_mix(h01(x, z, seed + 1)))


# =============================================================================================================================
# 6 <-> 7: the caravan rest
# =============================================================================================================================
def karavaanrust(B):
    cx, y, cz = POI["nl_karavaanrust"]
    g = y - 1
    G = Grond(cx - 16, cz - 16, cx + 16, cz + 16)
    # the desert turns green here: a lawn with flowers to the north, sand + coarse dirt round the fire
    for x in range(cx - 14, cx + 15):
        for z in range(cz - 14, cz + 15):
            d = math.hypot(x - cx, z - cz)
            if d > 14 or not G.land(x, z) or G.weg(x, z):
                continue
            gg = G.h(x, z)
            hs = h01(x, z, 301)
            groen = 0.35 + (cz - z) / 28.0           # greener to the north
            if d < 3.2:
                B.zet(x, gg, z, ["minecraft:coarse_dirt", "minecraft:gravel", "minecraft:dirt_path", "minecraft:coarse_dirt"][int(hs * 4)])
            elif hs < groen:
                B.zet(x, gg, z, "minecraft:grass_block[snowy=false]")
                if h01(x, z, 302) < 0.22 and d > 4:
                    B.zet(x, gg + 1, z, bloemen_mix(h01(x, z, 303)))
    # the fire (the travel campfire spot) with a ring of stones
    B.zet(cx, y, cz, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    for dx, dz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        B.zet(cx + dx, g, cz + dz, "minecraft:cobblestone")
    # log benches (north + west) and a stool by the caravan guh
    log_bank(B, cx - 1, y, cz - 3, "x")
    log_bank(B, cx - 3, y, cz - 1, "z")
    B.zet(cx - 6, y, cz + 4, "minecraft:spruce_log[axis=y]")
    # the tent (north-west, opening east to the fire): an A-frame of white + pink canvas
    tx0, tx1, tz = cx - 11, cx - 7, cz - 6
    for x in range(tx0, tx1 + 1):
        stof = "minecraft:pink_wool" if (x - tx0) % 2 else "minecraft:white_wool"
        B.zet(x, y, tz - 2, stof)
        B.zet(x, y, tz + 2, stof)
        B.zet(x, y + 1, tz - 1, stof)
        B.zet(x, y + 1, tz + 1, stof)
        B.zet(x, y + 2, tz, "minecraft:white_wool")
        for dz in (-1, 0, 1):
            B.leeg(x, y, tz + dz)
        B.leeg(x, y + 1, tz)
    for dz in (-2, -1, 0, 1, 2):                      # the closed back
        B.zet(tx0 - 1, y, tz + dz, "minecraft:white_wool")
    for dz in (-1, 0, 1):
        B.zet(tx0 - 1, y + 1, tz + dz, "minecraft:white_wool")
    B.zet(tx0 - 1, y + 2, tz, "minecraft:white_wool")
    B.zet(tx1 + 1, y + 2, tz, "minecraft:spruce_fence")      # the front pole tip
    B.zet(tx0, y, tz, "minecraft:red_carpet")                # bedroll + pillow
    B.zet(tx0 + 1, y, tz, "minecraft:red_carpet")
    B.zet(tx0, y, tz - 1, "minecraft:white_carpet")
    B.zet(tx0 + 2, y + 1, tz, "minecraft:lantern[hanging=true,waterlogged=false]")
    # the parked caravan wagon (south-west): a plank bed on wheels under a canvas hood, full of crates
    wx0, wx1, wz0, wz1 = cx - 12, cx - 9, cz + 3, cz + 5
    for x in range(wx0, wx1 + 1):
        for z in range(wz0, wz1 + 1):
            B.zet(x, y, z, "minecraft:spruce_slab[type=top,waterlogged=false]")
        B.zet(x, y + 1, wz0, "minecraft:white_wool")
        B.zet(x, y + 1, wz1, "minecraft:white_wool")
        B.zet(x, y + 2, wz0, "minecraft:white_wool")
        B.zet(x, y + 2, wz1, "minecraft:white_wool")
        B.zet(x, y + 3, wz0 + 1, "minecraft:white_wool")
    for x in (wx0, wx1):
        B.zet(x, y, wz0 - 1, "minecraft:dark_oak_trapdoor[facing=north,half=bottom,open=true,powered=false,waterlogged=false]")
        B.zet(x, y, wz1 + 1, "minecraft:dark_oak_trapdoor[facing=south,half=bottom,open=true,powered=false,waterlogged=false]")
    B.zet(wx0 + 1, y + 1, wz0 + 1, "minecraft:barrel[facing=up,open=false]")
    B.zet(wx0 + 2, y + 1, wz0 + 1, "minecraft:barrel[facing=up,open=false]")
    B.zet(wx1 + 1, y, wz0 + 1, "minecraft:spruce_fence")       # the shaft
    B.zet(wx1 + 2, y, wz0 + 1, "minecraft:spruce_fence")
    # crates + the bultguh's hitching post, water trough and hay
    for dx, dy in ((5, 0), (6, 0), (5, 1)):
        B.zet(cx + dx, y + dy, cz - 5, "minecraft:barrel[facing=up,open=false]")
    B.zet(cx + 7, y, cz - 5, "minecraft:hay_block[axis=x]")
    bx, bz = POI["nl_karavaanrust_bultguh"][0], POI["nl_karavaanrust_bultguh"][2]

    def op(x, z):                    # (on the local ground: the rest's pad ends here)
        return G.h(x, z) + 1
    B.zet(bx + 2, op(bx + 2, bz - 2), bz - 2, "minecraft:spruce_fence")
    B.zet(bx + 2, op(bx + 2, bz - 2) + 1, bz - 2, "minecraft:spruce_fence")
    B.zet(bx + 3, op(bx + 3, bz), bz, "minecraft:water_cauldron[level=3]")
    B.zet(bx + 3, op(bx + 3, bz + 1), bz + 1, "minecraft:water_cauldron[level=3]")
    B.zet(bx + 3, op(bx + 3, bz + 3), bz + 3, "minecraft:hay_block[axis=y]")
    # lantern post + the welcome sign at the trail end (east side, facing the trail)
    lantaarnpaal(B, cx + 4, y, cz - 3)
    B.bord(cx + 9, y, cz - 2, f"minecraft:spruce_sign[rotation={ROT['east']},waterlogged=false]", "karavaan")
    # keep the stand spots free
    for k in ("nl_karavaanrust_bultguh", "nl_karavaanrust_guh"):
        x, yy, z = POI[k]
        B.leeg(x, yy, z)
        B.leeg(x, yy + 1, z)


# =============================================================================================================================
# 6 <-> 7: the bridge-keeper's cottage (south-east head of De Vadsstroombrug)
# =============================================================================================================================
def brugwachter(B):
    px, y, pz = POI["nl_brugwachter"]      # porch spot
    g = y - 1
    G = Grond(px - 12, pz - 14, px + 16, pz + 12)
    x0, x1, z0, z1 = px + 2, px + 8, pz - 3, pz + 3            # main body 7 x 7
    top_w = g + 4                                              # walls up to here
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            rand = x in (x0, x1) or z in (z0, z1)
            B.zet(x, g, z, "minecraft:mossy_cobblestone" if rand and h01(x, z, 311) < 0.4 else
                  ("minecraft:cobblestone" if rand else "minecraft:spruce_planks"))
            for yy in range(g - 3, g):
                B.zet(x, yy, z, "minecraft:cobblestone")
            for yy in range(g + 1, top_w + 1):
                if not rand:
                    B.leeg(x, yy, z)
                    continue
                hoek = x in (x0, x1) and z in (z0, z1)
                if hoek:
                    st = "minecraft:stripped_spruce_log[axis=y]"
                elif yy == g + 1:
                    st = "minecraft:spruce_planks"
                elif yy in (g + 2, g + 3) and ((x in (x0, x1) and (z - z0) in (2, 4)) or (z in (z0, z1) and (x - x0) in (2, 4))):
                    st = "minecraft:glass_pane"
                else:
                    st = "minecraft:white_terracotta" if yy < top_w else "minecraft:stripped_spruce_log[axis=x]" if z in (z0, z1) \
                        else "minecraft:stripped_spruce_log[axis=z]"
                B.zet(x, yy, z, st)
    # the door (west wall, facing the road)
    B.zet(x0, g + 1, pz, "minecraft:spruce_door[facing=east,half=lower,hinge=left,open=false,powered=false]")
    B.zet(x0, g + 2, pz, "minecraft:spruce_door[facing=east,half=upper,hinge=left,open=false,powered=false]")
    B.zet(x0, g + 3, pz, "minecraft:spruce_planks")
    # pitched roof along x (ridge over z = pz), dark oak, with overhang + gable fill
    for t in range(5):
        yy = top_w + 1 + t
        for x in range(x0 - 1, x1 + 2):
            if t < 4:
                B.zet(x, yy, z0 - 1 + t, "minecraft:dark_oak_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]")
                B.zet(x, yy, z1 + 1 - t, "minecraft:dark_oak_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]")
            else:
                B.zet(x, yy, pz, "minecraft:dark_oak_slab[type=bottom,waterlogged=false]")
        for x in (x0, x1):
            for z in range(z0 + t, z1 - t + 1):
                if t < 4 and z0 + t < z < z1 - t:
                    B.zet(x, yy, z, "minecraft:spruce_planks")
    B.zet(x0, top_w + 2, pz, "minecraft:spruce_trapdoor[facing=west,half=bottom,open=true,powered=false,waterlogged=false]")  # attic hatch
    # chimney with smoke
    for yy in range(g + 1, top_w + 6):
        B.zet(x1 - 1, yy, z0 + 1, "minecraft:bricks")
    B.zet(x1 - 1, top_w + 6, z0 + 1, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    # inside: a table, a chair, a bed corner, a lantern, a barrel of toll knabbels
    B.zet(x0 + 2, g + 1, z0 + 2, "minecraft:spruce_fence")
    B.zet(x0 + 2, g + 2, z0 + 2, "minecraft:spruce_pressure_plate[powered=false]")
    B.zet(x0 + 3, g + 1, z0 + 2, "minecraft:spruce_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]")
    B.zet(x1 - 1, g + 1, z1 - 1, "minecraft:red_bed[facing=north,occupied=false,part=head]")
    B.zet(x1 - 1, g + 1, z1, "minecraft:spruce_planks")
    B.zet(x1 - 1, g + 1, z1 - 2, "minecraft:red_bed[facing=north,occupied=false,part=foot]")
    B.zet(x0 + 1, g + 1, z1 - 1, "minecraft:barrel[facing=up,open=false]")
    B.zet(x0 + 1, g + 2, z1 - 1, "minecraft:potted_red_tulip")
    B.zet(px + 5, top_w, pz, "minecraft:lantern[hanging=true,waterlogged=false]")
    # the porch (spot) with two posts and a slab roof
    for x in range(px - 1, x0):
        for z in range(pz - 2, pz + 3):
            B.zet(x, g, z, "minecraft:spruce_planks")
            B.leeg(x, g + 1, z)
            B.zet(x, g + 3, z, "minecraft:spruce_slab[type=top,waterlogged=false]")
    for z in (pz - 2, pz + 2):
        B.zet(px - 1, g + 1, z, "minecraft:spruce_fence")
        B.zet(px - 1, g + 2, z, "minecraft:spruce_fence")
    B.zet(px - 1, g + 2, pz + 2, "minecraft:spruce_fence")
    B.zet(px - 1, g + 3, pz - 2, "minecraft:lantern[hanging=false,waterlogged=false]")
    # the round toll turret on the south-east corner (stone, a little cone roof)
    tx, tz = x1 + 1, z1 + 1
    for x in range(tx - 3, tx + 4):
        for z in range(tz - 3, tz + 4):
            d = math.hypot(x - tx, z - tz)
            if d > 2.6:
                continue
            for yy in range(g - 2, g + 1):
                B.zet(x, yy, z, "minecraft:cobblestone")
            for yy in range(g + 1, g + 7):
                if d > 1.6:
                    B.zet(x, yy, z, "minecraft:stone_bricks" if h01(x, z + yy, 312) < 0.7 else "minecraft:mossy_stone_bricks")
                else:
                    B.leeg(x, yy, z)
            r_dak = 2.6
            for t, yy in enumerate(range(g + 7, g + 10)):
                if d <= r_dak - t * 0.9:
                    B.zet(x, yy, z, "minecraft:dark_oak_planks" if d > r_dak - t * 0.9 - 1.0 else "minecraft:air")
    B.zet(tx, g + 10, tz, "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]")
    B.zet(tx - 2, g + 3, tz, "minecraft:glass_pane")
    B.zet(tx, g + 3, tz + 2, "minecraft:glass_pane")
    # the toll bar (raised: a red/white pole straight up) and the toll sign at the bridge head
    bx, bz = px - 6, pz - 5
    if G.land(bx, bz) and not G.weg(bx, bz):
        gb = G.h(bx, bz)
        B.zet(bx, gb + 1, bz, "minecraft:spruce_log[axis=y]")
        for t in range(2, 7):
            B.zet(bx, gb + t, bz, "minecraft:red_terracotta" if t % 2 else "minecraft:white_terracotta")
        B.bord(bx + 1, gb + 1, bz + 1, f"minecraft:spruce_sign[rotation={ROT['west']},waterlogged=false]", "tol")
    # a little flower garden along the north side
    for x in range(x0, x1 + 1):
        z = z0 - 1
        if G.land(x, z):
            B.zet(x, G.h(x, z) + 1, z, bloemen_mix(h01(x, z, 313)))


# =============================================================================================================================
# 6 <-> 7: the fishing jetty on the north bank of De Vadsstroom
# =============================================================================================================================
def vissersplek(B):
    ex, ey, ez = POI["nl_vissersplek"]        # jetty end (stand); the deck is at ey - 1
    dek = ey - 1
    G = Grond(ex - 10, ez - 16, ex + 10, ez + 8)
    # find the shore: walking north from the end, the first land column
    z_kust = ez
    while z_kust > ez - 14 and G.water(ex, z_kust):
        z_kust -= 1
    # the jetty: x ex-2 .. ex+1, from the shore (z_kust) to the end platform
    for z in range(z_kust + 1, ez + 5):
        breed = (ex - 3, ex + 2) if z >= ez + 1 else (ex - 2, ex + 1)
        for x in range(breed[0], breed[1] + 1):
            B.zet(x, dek, z, "minecraft:spruce_planks")
            B.leeg(x, dek + 1, z)
            B.leeg(x, dek + 2, z)
        if (z - z_kust) % 3 == 0 or z == ez + 4:              # piles down to the river bed
            for x in (breed[0], breed[1]):
                bed = G.h(x, z) if G.water(x, z) else dek - 1
                for yy in range(bed + 1, dek):
                    B.zet(x, yy, z, "minecraft:spruce_log[axis=y]")
    for z in range(z_kust + 2, ez):                             # a railing on the east side
        B.zet(ex + 1, dek + 1, z, "minecraft:spruce_fence")
    # the end platform: a bench facing the water, a fish barrel, a lantern post, a tackle crate
    B.zet(ex - 3, dek + 1, ez + 4, "minecraft:spruce_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]")
    B.zet(ex - 2, dek + 1, ez + 4, "minecraft:spruce_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]")
    B.zet(ex + 2, dek + 1, ez + 1, "minecraft:barrel[facing=up,open=false]")
    lantaarnpaal(B, ex + 2, dek + 1, ez + 4)
    B.zet(ex - 3, dek + 1, ez + 1, "minecraft:spruce_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]")
    # the walk up the bank: planks at deck level until the bank is higher, then on the ground with a stair on every rise
    vorige = dek
    for z in range(z_kust, z_kust - 8, -1):
        if not G.land(ex, z):
            break
        niveau = max(dek, G.h(ex, z))
        niveau = min(niveau, vorige + 1)
        for x in range(ex - 2, ex + 2):
            if not G.land(x, z):
                continue
            gx = G.h(x, z)
            for yy in range(gx, niveau):
                B.zet(x, yy, z, "minecraft:cobblestone")
            if niveau > vorige:
                B.zet(x, niveau, z, "minecraft:spruce_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]")
            else:
                B.zet(x, niveau, z, "minecraft:spruce_planks")
            for yy in range(niveau + 1, max(gx, niveau) + 3):
                B.leeg(x, yy, z)
        vorige = niveau
    # lily pads + reeds around the jetty, a drying rack on the bank
    for x in range(ex - 9, ex + 10):
        for z in range(ez - 4, ez + 8):
            if G.water(x, z) and abs(x - ex) > 3 and h01(x, z, 321) < 0.07:
                B.zet(x, PL.ZEE + 1, z, "minecraft:lily_pad")
            if G.land(x, z) and not G.weg(x, z) and abs(x - ex) > 3 and h01(x, z, 322) < 0.18:
                gx = G.h(x, z)
                if gx <= PL.ZEE + 2:
                    B.zet(x, gx + 1, z, "minecraft:sugar_cane[age=0]" if h01(x, z, 323) < 0.5 else "minecraft:short_grass")
                    if h01(x, z, 323) < 0.5:
                        B.zet(x, gx + 2, z, "minecraft:sugar_cane[age=0]")
    rx, rz = ex - 4, z_kust - 2
    if G.land(rx, rz) and G.land(rx + 2, rz):
        gr = max(G.h(rx, rz), G.h(rx + 2, rz))
        for x in (rx, rx + 2):
            for yy in range(G.h(x, rz) + 1, gr + 3):
                B.zet(x, yy, rz, "minecraft:spruce_fence")
        B.zet(rx + 1, gr + 2, rz, "minecraft:spruce_fence")
        B.zet(rx + 1, gr + 1, rz, "minecraft:spruce_trapdoor[facing=south,half=top,open=true,powered=false,waterlogged=false]")


# =============================================================================================================================
# 6 <-> 7: the flower meadow with the hive post and the picnic blanket
# =============================================================================================================================
def bloemenweide(B):
    cx, y, cz = POI["nl_bloemenweide"]
    g = y - 1
    G = Grond(cx - 20, cz - 20, cx + 20, cz + 20)
    for x in range(cx - 18, cx + 19):
        for z in range(cz - 18, cz + 19):
            d = math.hypot(x - cx, z - cz) * (0.85 + 0.3 * h01(x // 4, z // 4, 331))
            if d > 17 or not G.land(x, z) or G.weg(x, z):
                continue
            gg = G.h(x, z)
            B.zet(x, gg, z, "minecraft:grass_block[snowy=false]")
            if math.hypot(x - cx, z - cz) < 3.4:
                continue
            hs = h01(x, z, 332)
            if hs < 0.62 - d * 0.02:
                kies = h01(x, z, 333)
                if kies < 0.06 and h01(x, z, 334) < 0.5:
                    hoog = ["minecraft:peony", "minecraft:lilac", "minecraft:rose_bush"][int(h01(x, z, 335) * 3)]
                    B.zet(x, gg + 1, z, f"{hoog}[half=lower]")
                    B.zet(x, gg + 2, z, f"{hoog}[half=upper]")
                else:
                    B.zet(x, gg + 1, z, bloemen_mix(kies))
    # the checkered picnic blanket, a cake, a basket (decorated pot) and a pink-and-white parasol-ish shade
    for x in range(cx - 2, cx + 2):
        for z in range(cz - 1, cz + 2):
            B.zet(x, y, z, "minecraft:red_carpet" if (x + z) % 2 else "minecraft:white_carpet")
    B.zet(cx + 1, y, cz + 1, "minecraft:cake[bites=2]")
    B.zet(cx + 2, y, cz - 1, "minecraft:decorated_pot[cracked=false,facing=north,waterlogged=false]")
    B.leeg(cx - 1, y, cz + 1)
    # the hive post (bee nest on an oak post, a little roof)
    hx, hy, hz = POI["nl_bloemenweide_bijenkorf"]
    B.zet(hx, hy, hz, "minecraft:oak_log[axis=y]")
    B.zet(hx, hy + 1, hz, "minecraft:oak_log[axis=y]")
    B.zet(hx, hy + 2, hz, "minecraft:bee_nest[facing=west,honey_level=3]")
    B.zet(hx, hy + 3, hz, "minecraft:oak_slab[type=bottom,waterlogged=false]")
    # flowering azalea bushes round the edge
    for k in range(7):
        a = k * 2 * math.pi / 7 + 0.4
        x, z = int(cx + math.cos(a) * 13), int(cz + math.sin(a) * 13)
        if G.land(x, z) and not G.weg(x, z):
            B.zet(x, G.h(x, z) + 1, z, "minecraft:flowering_azalea" if k % 2 else "minecraft:azalea")


# =============================================================================================================================
# 6 <-> 7: the ruined lookout tower
# =============================================================================================================================
def uitkijktoren(B):
    tx, tz = TOREN
    dx_, y, dz_ = POI["nl_uitkijktoren"]
    g = y - 1
    VLOER = POI["nl_uitkijktoren_top"][1] - 1          # the top floor (stand y on it = nl_uitkijktoren_top)
    G = Grond(tx - 14, tz - 14, tx + 14, tz + 14)
    R_UIT = 3.6
    # (2026-11-29, Luc: the top could not be reached.) The old spiral ran over a ring whose four corners were wall (only diagonal
    # ways through) and its first stair sat under the door arch. Now: a full square ring of 16 cells round the 3x3 pillar, half a
    # block up per cell (slabs, so also in the corners), the door cell flat, the well over the last steps open.
    steen = ["minecraft:stone_bricks", "minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks",
             "minecraft:andesite"]

    def mat(x, yy, z):
        return steen[int(h01(x * 3 + yy, z, 341) * len(steen))]
    # the broken side (north-east): the wall top drops there
    def kapot(x, z):
        a = math.atan2(z - tz, x - tx)
        return -1.9 < a < -0.6

    def soort(x, z):
        """'pilaar' / 'ring' (the stair) / 'muur' / None (outside): 7 x 7 without the corners."""
        ax, az = abs(x - tx), abs(z - tz)
        m = max(ax, az)
        return "pilaar" if m <= 1 else "ring" if m == 2 else "muur" if m == 3 and min(ax, az) <= 2 else None
    cellen = [(x, z) for x in range(tx - 4, tx + 5) for z in range(tz - 4, tz + 5)]
    # the ring in walking order, from the door cell (south) clockwise
    ring = sorted([q for q in cellen if soort(*q) == "ring"],
                  key=lambda q: (math.atan2(q[1] - tz, q[0] - tx) - math.pi / 2) % (2 * math.pi))
    n = len(ring)
    stappen = 2 * (VLOER - g)                    # half blocks from the ground floor (g) to the top floor (VLOER)
    put = {ring[k % n] for k in range(stappen - 7, stappen)}                      # the open well over the last steps
    for x, z in cellen:
        wat = soort(x, z)
        if wat is None:
            continue
        for yy in range(g - 3, g + 1):
            B.zet(x, yy, z, "minecraft:cobblestone" if yy < g else "minecraft:mossy_cobblestone" if h01(x, z, 342) < 0.3
                  else "minecraft:cobblestone")
        if wat == "muur":
            # (the broken side: ragged, but never so low that you step off the stair by accident)
            top = VLOER - 1 if not kapot(x, z) else VLOER - int(h01(x, z, 343) * 2)
            for yy in range(g + 1, top + 1):
                B.zet(x, yy, z, mat(x, yy, z))
            for yy in range(top + 1, VLOER + 2):
                B.leeg(x, yy, z)
        elif wat == "pilaar":
            for yy in range(g + 1, VLOER + 1):
                B.zet(x, yy, z, "minecraft:stone_bricks")
        else:
            for yy in range(g + 1, VLOER + 1):
                B.leeg(x, yy, z)
    # the stair: step k (1..) has its top half a block above step k - 1
    for k in range(1, stappen + 1):
        x, z = ring[k % n]
        B.zet(x, g + (k + 1) // 2, z, f"minecraft:stone_brick_slab[type={'bottom' if k % 2 else 'top'},waterlogged=false]")
    # the top floor: the whole disc at VLOER except the well; battlements on the outer cells
    for x, z in cellen:
        wat = soort(x, z)
        if wat is None or (x, z) in put or (x, z) == ring[stappen % n]:
            continue                                             # (the last step is part of the floor)
        if wat == "muur" and kapot(x, z):
            continue                                             # the collapsed edge
        if (x, z) == (dx_, dz_) or (x, z) == (tx, tz):
            B.zet(x, VLOER, z, "minecraft:spruce_planks")
        elif wat != "muur" and h01(x, z, 344) < 0.15:
            B.zet(x, VLOER, z, "minecraft:spruce_slab[type=top,waterlogged=false]")      # a loose board
        else:
            B.zet(x, VLOER, z, "minecraft:spruce_planks" if wat != "muur" else mat(x, VLOER, z))
        if wat == "muur" and (x, z) != (dx_, dz_):
            if int(math.degrees(math.atan2(z - tz, x - tx)) // 30) % 2 == 0:
                B.zet(x, VLOER + 1, z, mat(x, VLOER + 1, z))
    # the doorway (south): 2 high + an arch
    B.leeg(dx_, g + 1, dz_)
    B.leeg(dx_, g + 2, dz_)
    B.zet(dx_, g + 3, dz_, "minecraft:stone_brick_stairs[facing=north,half=top,shape=straight,waterlogged=false]")
    for t in (1, 2):                                            # the doorstep path to the outside
        if G.land(dx_, dz_ + t):
            B.zet(dx_, G.h(dx_, dz_ + t), dz_ + t, "minecraft:gravel" if t == 2 else "minecraft:cobblestone")
    # arrow slits
    for yy in (g + 5, g + 9):
        for ax, az in ((tx + 3, tz), (tx - 3, tz), (tx, tz - 3)):
            if not kapot(ax, az):
                B.leeg(ax, yy, az)
    # rubble and vines outside
    for x in range(tx - 9, tx + 10):
        for z in range(tz - 9, tz + 10):
            d = math.hypot(x - tx, z - tz)
            if d <= R_UIT + 0.3 or d > 9 or not G.land(x, z) or G.weg(x, z) or abs(x - dx_) + abs(z - dz_) < 3:
                continue
            hs = h01(x, z, 345)
            gg = G.h(x, z)
            if hs < 0.16 and (kapot(x, z) or hs < 0.07):
                B.zet(x, gg + 1, z, ["minecraft:mossy_cobblestone", "minecraft:cobblestone_slab[type=bottom,waterlogged=false]",
                                     "minecraft:stone_brick_slab[type=bottom,waterlogged=false]", "minecraft:mossy_stone_bricks",
                                     "minecraft:stone_brick_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]"][int(h01(x, z, 346) * 5)])
            elif hs < 0.3:
                B.zet(x, gg + 1, z, "minecraft:fern" if h01(x, z, 347) < 0.5 else "minecraft:short_grass")
    for x, z in cellen:
        d = math.hypot(x - tx, z - tz)
        if R_UIT - 0.6 <= d <= R_UIT and h01(x, z, 348) < 0.5:
            f = kardinaal(x - tx, z - tz)                        # vines on the outer face
            vx, vz = x + RICHTING[f][0], z + RICHTING[f][1]
            if not G.land(vx, vz):
                continue
            zijde = TEGEN[f]
            lang = 3 + int(h01(x, z, 349) * 7)
            for yy in range(VLOER - 6 - lang, VLOER - 5):
                if yy > G.h(vx, vz) + 1:
                    B.zet(vx, yy, vz, f"minecraft:vine[{zijde}=true]")


# =============================================================================================================================
# 6 <-> 7: the overturned cart (it rolled off the paradise trail down towards the river)
# =============================================================================================================================
def omgevallen_kar(B):
    cx, y, cz = POI["nl_omgevallen_kar"]
    g = y - 1
    W = PL.wegen()
    wi = [w[0] for w in PL.WEGEN].index("tunnel_w")
    p = W["xz"][W["wid"] == wi]
    j = int(np.argmin(np.hypot(p[:, 0] - cx, p[:, 1] - cz)))
    sx, sz = p[j]
    G = Grond(min(cx, sx) - 12, min(cz, sz) - 12, max(cx, sx) + 12, max(cz, sz) + 12)
    # the cart on its side: the plank bed stands up as a wall, one wheel up, one flat on the ground
    for x in range(cx - 2, cx + 2):
        B.zet(x, y, cz - 2, "minecraft:spruce_planks")
        B.zet(x, y + 1, cz - 2, "minecraft:spruce_planks" if x != cx + 1 else "minecraft:spruce_slab[type=bottom,waterlogged=false]")
        B.zet(x, y, cz - 1, "minecraft:spruce_slab[type=bottom,waterlogged=false]" if x in (cx - 2, cx + 1) else "minecraft:air")
    B.zet(cx - 2, y + 2, cz - 2, "minecraft:dark_oak_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]")
    B.zet(cx + 2, y, cz - 4, "minecraft:dark_oak_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]")
    B.zet(cx - 3, y, cz - 3, "minecraft:dark_oak_trapdoor[facing=east,half=bottom,open=true,powered=false,waterlogged=false]")
    B.zet(cx + 2, y, cz - 2, "minecraft:stripped_spruce_log[axis=x]")          # the broken shafts
    B.zet(cx + 3, y, cz - 2, "minecraft:stripped_spruce_log[axis=x]")
    # spilled cargo: sacks, a barrel on its side, hay, a pumpkin, melons
    vracht = [(-1, 1, "minecraft:brown_wool"), (-3, 0, "minecraft:barrel[facing=east,open=false]"), (0, 2, "minecraft:hay_block[axis=x]"),
              (-2, 2, "minecraft:pumpkin"), (2, 1, "minecraft:melon"), (-4, 1, "minecraft:brown_wool")]
    for dx, dz, st in vracht:
        x, z = cx + dx, cz + dz
        if G.land(x, z) and (x, z) != (POI["nl_omgevallen_kar_knuffel"][0], POI["nl_omgevallen_kar_knuffel"][2]):
            B.zet(x, G.h(x, z) + 1, z, st)
    kx, ky, kz = POI["nl_omgevallen_kar_knuffel"]
    B.leeg(kx, ky, kz)
    B.leeg(kx, ky + 1, kz)
    # wheel ruts + a dropped sack from the trail down to the cart
    L = math.hypot(cx - sx, cz - sz)
    for t in np.arange(3, max(L - 3, 3), 1.0):
        for o in (-1, 1):
            x = sx + (cx - sx) * t / L + o * (cz - sz) / L
            z = sz + (cz - sz) * t / L - o * (cx - sx) / L
            if G.land(x, z) and not G.weg(x, z) and h01(x, z, 351) < 0.7:
                B.zet(x, G.h(x, z), z, "minecraft:coarse_dirt")
    x, z = sx + (cx - sx) * 0.5, sz + (cz - sz) * 0.5
    if G.land(x, z):
        B.zet(x, G.h(x, z) + 1, z, "minecraft:brown_wool")


# =============================================================================================================================
# small campfires, boundary posts, the picnic spot, signposts, the bench
# =============================================================================================================================
def kampvuurtje(B, pid):
    x, y, z = POI[pid]
    g = y - 1
    G = Grond(x - 6, z - 6, x + 6, z + 6)
    hs = h01(x, z, 361)
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if dx * dx + dz * dz <= 5 and G.land(x + dx, z + dz) and not G.weg(x + dx, z + dz):
                B.zet(x + dx, G.h(x + dx, z + dz), z + dz, "minecraft:coarse_dirt" if h01(x + dx, z + dz, 362) < 0.6 else "minecraft:gravel")
    B.zet(x, y, z, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    log_bank(B, x - 1, y, z - 2, "x", soort="minecraft:oak_log" if hs < 0.5 else "minecraft:stripped_spruce_log")
    log_bank(B, x - 2, y, z - 1, "z", 2)
    if hs < 0.5:                                                     # a bedroll + a pack
        B.zet(x - 1, y, z + 2, "minecraft:red_carpet")
        B.zet(x, y, z + 2, "minecraft:red_carpet")
        B.zet(x - 2, y, z + 2, "minecraft:barrel[facing=up,open=false]")
    else:                                                            # a pot on the side + a lantern on a stick
        B.zet(x - 2, y, z + 1, "minecraft:cauldron")
        lantaarnpaal(B, x - 2, y, z + 2, 1)
    B.leeg(x + 2, y, z)
    B.leeg(x + 2, y + 1, z)


def grenspaal(B, pid):
    x, y, z = POI[pid]
    f, _ = naar_weg(x, z)                     # the plaque faces the road
    ux, uz = RICHTING[f]
    px, pz = x - ux, z - uz                   # the post stands one block away from the road side of the spot
    G = Grond(px - 3, pz - 3, px + 3, pz + 3)
    gp = G.h(px, pz)
    for yy in range(gp - 2, gp + 1):
        B.zet(px, yy, pz, "minecraft:cobbled_deepslate")
    B.zet(px, gp + 1, pz, "minecraft:cobbled_deepslate")
    B.zet(px, gp + 2, pz, "minecraft:cracked_deepslate_bricks")
    B.zet(px, gp + 3, pz, "minecraft:deepslate_bricks")
    B.zet(px, gp + 4, pz, "minecraft:chiseled_deepslate")
    B.zet(px, gp + 5, pz, "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]")
    B.bord(px + ux, gp + 3, pz + uz, f"minecraft:dark_oak_wall_sign[facing={f},waterlogged=false]", "grens")   # (above a guh's head)
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1)):
        xx, zz = px + dx, pz + dz
        if (xx, zz) != (x, z) and G.land(xx, zz) and not G.weg(xx, zz) and h01(xx, zz, 371) < 0.6:
            B.zet(xx, G.h(xx, zz) + 1, zz, "minecraft:moss_carpet")
    achter = TEGEN[f]
    vx, vz = px - ux, pz - uz
    if G.land(vx, vz):
        for yy in range(G.h(vx, vz) + 2, gp + 4):
            B.zet(vx, yy, vz, f"minecraft:vine[{f}=true]")
    del achter


def picknickplek(B):
    x, y, z = POI["nl_picknickplek"]
    G = Grond(x - 8, z - 10, x + 8, z + 6)
    tuintje(B, G, x, z - 2, 5, 381, 0.12, gras_top=False)
    tz = z - 3
    for dx in (-1, 0, 1):
        B.zet(x + dx, y, tz, "minecraft:oak_fence")
        B.zet(x + dx, y + 1, tz, "minecraft:white_carpet" if dx else "minecraft:red_carpet")
        B.zet(x + dx, y, tz - 1, "minecraft:oak_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]")
        B.zet(x + dx, y, tz + 1, "minecraft:oak_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]")
    B.zet(x + 2, y, tz - 1, "minecraft:barrel[facing=up,open=false]")
    B.zet(x - 3, y, tz + 1, "minecraft:composter[level=0]")
    B.bord(x - 3, y, tz - 1, f"minecraft:oak_sign[rotation={ROT['south']},waterlogged=false]", "picknick")
    # the shade tree (an oak) north-east of the table
    bx, bz = x + 4, tz - 3
    if G.land(bx, bz):
        gb = G.h(bx, bz)
        for yy in range(gb + 1, gb + 6):
            B.zet(bx, yy, bz, "minecraft:oak_log[axis=y]")
        for dy in range(3, 7):
            r = 2 if dy < 6 else 1
            for dx in range(-r - (1 if dy == 4 else 0), r + 1 + (1 if dy == 4 else 0)):
                for dz in range(-r, r + 1):
                    if abs(dx) == abs(dz) == r + (1 if dy == 4 else 0) or (dx == 0 and dz == 0 and dy < 6):
                        continue
                    B.zet(bx + dx, gb + dy + 1, bz + dz, "minecraft:oak_leaves")
    B.leeg(x, y, z)
    B.leeg(x, y + 1, z)


def wegwijzer(B, pid, borden):
    x, y, z = POI[pid]
    for t in range(3):
        B.zet(x, y + t, z, "minecraft:spruce_fence")
    B.zet(x, y + 3, z, "minecraft:spruce_fence")
    for (f, hoogte, sleutel) in borden:
        ux, uz = RICHTING[f]
        B.bord(x + ux, y + hoogte, z + uz, f"minecraft:spruce_wall_sign[facing={f},waterlogged=false]", sleutel)


def uitzichtbank(B):
    x, y, z = POI["nl_uitzichtbank"]
    P_, HW, RID, boom = PL.rivieren()
    _d, j = boom.query([x, z])
    f = kardinaal(P_[j][0] - x, P_[j][1] - z)          # the bench faces the river
    ux, uz = RICHTING[f]
    sx, sz = -uz, ux                                      # along the bench
    achter = TEGEN[f]
    for t in (0, 1):
        B.zet(x + sx * t, y, z + sz * t, f"minecraft:spruce_stairs[facing={achter},half=bottom,shape=straight,waterlogged=false]")
    for t in (-1, 2):
        B.zet(x + sx * t, y, z + sz * t, f"minecraft:spruce_trapdoor[facing={kardinaal(sx * t, sz * t) if t else f},half=bottom,open=true,powered=false,waterlogged=false]")
    G = Grond(x - 5, z - 5, x + 5, z + 5)
    for t in range(-2, 4):                                 # a flower bed behind it
        xx, zz = x + sx * t - ux * 2, z + sz * t - uz * 2
        if G.land(xx, zz) and not G.weg(xx, zz):
            B.zet(xx, G.h(xx, zz) + 1, zz, bloemen_mix(h01(xx, zz, 391)))
    lx, lz = x - sx * 2 - ux, z - sz * 2 - uz
    if G.land(lx, lz):
        lantaarnpaal(B, lx, G.h(lx, lz) + 1, lz)
    bx, bz = x + sx * 3 - ux, z + sz * 3 - uz
    if G.land(bx, bz):
        B.bord(bx, G.h(bx, bz) + 1, bz, f"minecraft:spruce_sign[rotation={ROT[f]},waterlogged=false]", "uitzicht")


# =============================================================================================================================
# 6 <-> 7: the Pluimguh stable (coordinator request): a barn with stalls, a fenced paddock and an oval training track with a
# slalom of plume posts, on the green side west of the caravan rest
# =============================================================================================================================
STAL_BAAN = (3622, -1300, 24.0, 13.0)        # oval track: centre x, z, half axes (x, z)


def _ovaal(x, z):
    cx, cz, a, b = STAL_BAAN
    return math.hypot((x - cx) / a, (z - cz) / b)


def pluimguhstal(B):
    cx, cz, a, b = STAL_BAAN
    G = Grond(cx - 32, cz - 22, cx + 50, cz + 22)
    y = POI["nl_pluimguhstal_baan"][1]
    g = y - 1
    breed = 0.15                                                   # the track: |oval radius - 1| < breed
    # 1. the training track (coarse dirt + path, flat on the pad: no rises) with posts along its outer edge
    rand_n = 0
    for x in range(int(cx - a - 6), int(cx + a + 7)):
        for z in range(int(cz - b - 6), int(cz + b + 7)):
            if not G.land(x, z) or G.weg(x, z):
                continue
            r = _ovaal(x, z)
            gg = G.h(x, z)
            if abs(r - 1) < breed:
                B.zet(x, gg, z, ["minecraft:coarse_dirt", "minecraft:dirt_path", "minecraft:rooted_dirt",
                                 "minecraft:coarse_dirt"][int(h01(x, z, 501) * 4)])
                B.leeg(x, gg + 1, z)
                B.leeg(x, gg + 2, z)
            elif 1 + breed <= r < 1 + breed + 0.05 and abs(x - (cx + a)) > 4:
                rand_n += 1
                if rand_n % 5 == 0:                                # a low rail post every few blocks
                    B.zet(x, gg + 1, z, "minecraft:spruce_fence")
            elif r < 1.45 or (x > cx + a - 2 and abs(z - cz) < 12):
                B.zet(x, gg, z, "minecraft:grass_block[snowy=false]")      # (a green meadow round the stable)
                hs = h01(x, z, 502)
                if hs < 0.10 and not (1 + breed <= r < 1 + breed + 0.05):
                    B.zet(x, gg + 1, z, "minecraft:short_grass" if hs < 0.07 else bloemen_mix(h01(x, z, 505)))
    # 2. the slalom: plume posts on the north straight (a fence with a pink-and-white plume), ride round them
    for k, x in enumerate(range(int(cx - 14), int(cx + 15), 6)):
        z = int(round(cz - b))
        gg = G.h(x, z)
        B.zet(x, gg + 1, z, "minecraft:spruce_fence")
        B.zet(x, gg + 2, z, "minecraft:pink_wool" if k % 2 else "minecraft:white_wool")
    # 3. the paddock in the infield: an oval fence ring (4-connected), a gate to the east, hay and a trough inside
    ring = set()
    for x in range(int(cx - a), int(cx + a + 1)):
        for z in range(int(cz - b), int(cz + b + 1)):
            r = math.hypot((x - cx) / (a - 7), (z - cz) / (b - 5))
            if 0.93 <= r < 1.12:
                ring.add((x, z))
    # thin to a 4-connected line: keep cells with an outside neighbour
    lijn = {(x, z) for x, z in ring if any(math.hypot((x + dx - cx) / (a - 7), (z + dz - cz) / (b - 5)) >= 1.12
                                          for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))}
    poort = (int(cx + a - 7), int(cz))
    for x, z in lijn:
        if (x, z) == poort:
            B.zet(x, G.h(x, z) + 1, z, "minecraft:spruce_fence_gate[facing=east,in_wall=false,open=false,powered=false]")
        elif G.land(x, z):
            B.zet(x, G.h(x, z) + 1, z, "minecraft:spruce_fence")
    for dx, dz, st in ((-6, -2, "minecraft:hay_block[axis=x]"), (-5, -2, "minecraft:hay_block[axis=x]"),
                       (-6, -2, None), (4, 2, "minecraft:water_cauldron[level=3]"), (5, 2, "minecraft:water_cauldron[level=3]"),
                       (-1, 1, "minecraft:hay_block[axis=y]")):
        if st:
            x, z = int(cx + dx), int(cz + dz)
            B.zet(x, G.h(x, z) + 1, z, st)
    B.zet(int(cx - 6), G.h(int(cx - 6), int(cz - 2)) + 2, int(cz - 2), "minecraft:hay_block[axis=z]")
    # 4. the barn: x 3652..3664, z -1305..-1295, an aisle along x with open doors at both ends, 3 stalls a side, a hay loft
    #    under a gambrel roof, a plume crest on the west gable
    x0, x1, z0, z1 = 3652, 3664, -1305, -1295
    zm = (z0 + z1) // 2
    top = g + 4
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            rand = x in (x0, x1) or z in (z0, z1)
            B.zet(x, g, z, "minecraft:cobblestone" if rand else
                  ("minecraft:spruce_planks" if abs(z - zm) <= 1 else "minecraft:coarse_dirt"))
            for yy in range(g - 3, g):
                B.zet(x, yy, z, "minecraft:cobblestone")
            for yy in range(g + 1, top + 1):
                if not rand:
                    B.leeg(x, yy, z)
                    continue
                deur = x in (x0, x1) and abs(z - zm) <= 1 and yy <= g + 3
                if deur:
                    B.leeg(x, yy, z)
                    continue
                hoek = x in (x0, x1) and z in (z0, z1)
                if hoek or (z in (z0, z1) and (x - x0) % 4 == 0):
                    st = "minecraft:stripped_spruce_log[axis=y]"
                elif yy == g + 1:
                    st = "minecraft:spruce_planks"
                elif yy == g + 2 and z in (z0, z1):
                    st = "minecraft:spruce_trapdoor[facing=" + ("north" if z == z0 else "south") + \
                         ",half=top,open=true,powered=false,waterlogged=false]"      # (stall window shutters)
                else:
                    st = "minecraft:red_terracotta" if yy < top else "minecraft:stripped_spruce_log[axis=x]"
                B.zet(x, yy, z, st)
        # the door lintels
    for x in (x0, x1):
        for z in range(zm - 1, zm + 2):
            B.zet(x, g + 4, z, "minecraft:stripped_spruce_log[axis=z]")
    # stalls: dividers every 4 along x on both sides of the aisle, hay in each, a trough
    for side, zr in ((-1, range(z0 + 1, zm - 1)), (1, range(zm + 2, z1))):
        for x in range(x0 + 4, x1, 4):
            for z in zr:
                B.zet(x, g + 1, z, "minecraft:spruce_fence")
        for x in range(x0 + 1, x1):
            if (x - x0) % 4 == 2:
                zz = z0 + 1 if side < 0 else z1 - 1
                B.zet(x, g + 1, zz, "minecraft:hay_block[axis=x]")
            if (x - x0) % 4 == 3:
                zz = z0 + 1 if side < 0 else z1 - 1
                B.zet(x, g + 1, zz, "minecraft:water_cauldron[level=3]")
    # the loft floor + gambrel roof (dark oak), ridge along x
    for x in range(x0, x1 + 1):
        for z in range(z0 + 1, z1):
            if abs(z - zm) > 1:
                B.zet(x, top, z, "minecraft:spruce_slab[type=top,waterlogged=false]")
    profiel = [(-6, 0), (-5, 1), (-4, 2), (-3, 3), (-2, 3), (-1, 4), (0, 4), (1, 4), (2, 3), (3, 3), (4, 2), (5, 1), (6, 0)]
    for x in range(x0 - 1, x1 + 2):
        for dz, dy in profiel:
            z = zm + dz
            yy = top + 1 + dy
            if dz == 0:
                st = "minecraft:dark_oak_slab[type=bottom,waterlogged=false]"
            else:
                f = "south" if dz < 0 else "north"
                st = f"minecraft:dark_oak_stairs[facing={f},half=bottom,shape=straight,waterlogged=false]"
            B.zet(x, yy, z, st)
            if x in (x0, x1):                                   # gable walls
                for yv in range(top + 1, yy):
                    B.zet(x, yv, z, "minecraft:red_terracotta")
    B.zet(x0, top + 3, zm, "minecraft:white_wool")               # (loft hatch area)
    # the plume crest over the west gable: a fan of pink and white wool "feathers"
    for i, (dz, dy) in enumerate(((0, 6), (-1, 6), (1, 6), (-2, 7), (2, 7), (0, 7), (-1, 8), (1, 8), (0, 9))):
        B.zet(x0 - 1, top + dy, zm + dz, "minecraft:pink_wool" if i % 3 else "minecraft:white_wool")
    # outside: hay stack, a feather bin, lamps, signs, a flower strip
    for dx, dy in ((0, 0), (1, 0), (0, 1)):
        B.zet(x1 + 2, g + 1 + dy, z1 + 1 + dx, "minecraft:hay_block[axis=y]")
    B.zet(x1 + 2, g + 1, z0 - 1, "minecraft:composter[level=4]")
    lantaarnpaal(B, x0 - 2, g + 1, zm - 3)
    lantaarnpaal(B, x1 + 2, g + 1, zm + 3)
    B.bord(x0 - 2, g + 1, zm + 3, f"minecraft:spruce_sign[rotation={ROT['west']},waterlogged=false]", "pluimstal")
    sx, sy, sz = POI["nl_pluimguhstal_baan"]
    B.bord(sx + 1, sy, sz + 4, f"minecraft:spruce_sign[rotation={ROT['west']},waterlogged=false]", "pluimbaan")
    for x in range(x0, x1 + 1):
        for z in (z0 - 1, z1 + 1):
            if G.land(x, z) and not G.weg(x, z) and h01(x, z, 503) < 0.5 and x != x1 + 2:
                B.zet(x, G.h(x, z) + 1, z, bloemen_mix(h01(x, z, 504)))
    # keep the spots free
    for pid in ("nl_pluimguhstal", "nl_pluimguhstal_meester", "nl_pluimguhstal_baan", "nl_pluimguhstal_baan_1",
                "nl_pluimguhstal_baan_2", "nl_pluimguhstal_baan_3"):
        x, yy, z = POI[pid]
        B.leeg(x, yy, z)
        B.leeg(x, yy + 1, z)


# =============================================================================================================================
# lamp posts along the mainland roads between zones (Ronde 19: every 24 blocks, alternating sides, zone style)
# =============================================================================================================================
GEEN_LAMP = {"tunnel_w", "tunnel_z", "pas_no"}           # the hidden paradise trails stay dark
LAMP_STAP = 24
STIJL_BEREIK = 160                                       # within this many blocks of a zone box: that zone's lamp style
EINDEN = {"saffraan_a": ("Het Zijdeland", "Kieszone A"), "a_s": ("Kieszone A", "Kleine zone"),
          "zijde_vadswatt": ("Het Zijdeland", "Vadswatt"), "vadswatt_b": ("Vadswatt", "Kieszone B"),
          "vadswatt_c": ("Vadswatt", "Kieszone C"), "b_keizer": ("Kieszone B", "Keizerzone"),
          "c_keizer": ("Kieszone C", "Keizerzone"), "s_b": ("Kleine zone", "Kieszone B"),
          "karavaanpad": ("de grote weg", "Karavaanrust"), "zijde_noord": ("Het Zijdeland", "de grote weg"),
          "stalpad": ("de karavaanweg", "Pluimguh-stal")}


def doos_afstand(x, z, b):
    return math.hypot(max(b[0] - x, x - b[2], 0), max(b[1] - z, z - b[3], 0))


def lamp_stijl(x, z):
    d6, d7 = doos_afstand(x, z, PL.Z6), doos_afstand(x, z, PL.Z7)
    if d6 < STIJL_BEREIK and d6 <= d7:
        return "zijde"
    if d7 < STIJL_BEREIK:
        return "vadswatt"
    return "niemand"


def lamp(B, x, y, z, stijl, as_, bord=None, op_leuning=False):
    """One lamp post with its foot block at y (the first block above the ground / the railing)."""
    if stijl == "zijde":            # Het Zijdeland: a date-palm post with the brass oil lamp of zone 6's roads
        hoog = 2 if op_leuning else 3
        for t in range(hoog):
            B.zet(x, y + t, z, "guhs:dadelpalm_hek")
        B.zet(x, y + hoog, z, "guhs:messing_lantaarn[hanging=false]")
    elif stijl == "vadswatt":       # Vadswatt: a copper post with the pink-glow double lantern (vw_sierlantaarn)
        yy = y
        if not op_leuning:
            B.zet(x, yy, z, "minecraft:waxed_cut_copper")
            yy += 1
        for t in range(2 if op_leuning else 3):
            B.zet(x, yy + t, z, "minecraft:waxed_copper_bars")
        B.zet(x, yy + (2 if op_leuning else 3), z, f"guhs:vw_sierlantaarn[aan=true,axis={as_}]")
    else:                           # no-man's-land: a spruce post, a lantern and a small distance sign
        hoog = 2 if op_leuning else 3
        for t in range(hoog):
            B.zet(x, y + t, z, "minecraft:spruce_fence")
        B.zet(x, y + hoog, z, "minecraft:lantern[hanging=false,waterlogged=false]")
        if bord is not None:
            f, regels = bord
            ux, uz = RICHTING[f]
            B.bord_tekst(x + ux, y + 1, z + uz, f"minecraft:spruce_wall_sign[facing={f},waterlogged=false]", regels)


def lampen(B):
    W = PL.wegen()
    kand = []          # (road, lamp k, try, x, z, sample j, side, tangent)
    for wi, (naam, soort, hw0, pts, hoofd) in enumerate(PL.WEGEN):
        if naam in GEEN_LAMP:
            continue
        idx = np.nonzero(W["wid"] == wi)[0]
        n = len(idx)
        for k, j0 in enumerate(range(LAMP_STAP // 2, n - 6, LAMP_STAP)):
            zij = 1 if k % 2 == 0 else -1
            for t, dj in enumerate((0, 1, -1, 2, -2, 3, -3, 4, -4)):
                jj = j0 + dj
                if not 1 <= jj < n - 1:
                    continue
                j = idx[jj]
                x, z = W["xz"][j]
                tx_, tz_ = W["xz"][idx[jj + 1]] - W["xz"][idx[jj - 1]]
                l = math.hypot(tx_, tz_) or 1
                nx, nz = -tz_ / l, tx_ / l
                hw = float(W["hw"][j])
                off = hw + (1.0 if W["brug"][j] else 2.0)
                kand.append((naam, k, t, x + nx * off * zij, z + nz * off * zij, int(j), zij, tx_ / l, tz_ / l))
    if not kand:
        return 0
    X = np.array([[math.floor(q[3])] for q in kand], np.float64)
    Z = np.array([[math.floor(q[4])] for q in kand], np.float64)
    c = PL.kolom(X, Z)
    gekozen = {}
    for a, q in enumerate(kand):
        naam, k, t, x, z, j, zij, tx_, tz_ = q
        if (naam, k) in gekozen:
            continue
        xi, zi = int(math.floor(x)), int(math.floor(z))
        if min(doos_afstand(xi, zi, PL.Z6), doos_afstand(xi, zi, PL.Z7)) < 16 or PL.in_zonedoos(xi, zi):
            gekozen[(naam, k)] = None
            continue
        hp = int(W["hp"][j])
        if bool(W["brug"][j]):
            # on a bridge: on the railing line (deck hp, railing at hp + 1)
            if c["w"][a, 0] < 0 and c["soort"][a, 0] not in (2, 3, 7):
                continue
            gekozen[(naam, k)] = (xi, hp + 2, zi, True, j, zij, tx_, tz_)
            continue
        if c["soort"][a, 0] != 0 or c["w"][a, 0] >= 0 or (c["weg"][a, 0] and c["weg_d"][a, 0] < c["weg_hw"][a, 0] + 0.9):
            continue
        g = int(c["h"][a, 0])
        if abs(g - hp) > 2:
            continue
        gekozen[(naam, k)] = (xi, g + 1, zi, False, j, zij, tx_, tz_)
    n = 0
    for (naam, k), v in gekozen.items():
        if v is None:
            continue
        x, y, z, leuning, j, zij, tx_, tz_ = v
        stijl = lamp_stijl(x, z)
        as_ = "x" if abs(tx_) >= abs(tz_) else "z"
        bord = None
        if stijl == "niemand" and naam in EINDEN and not leuning:
            s = float(W["s"][j])
            idx = np.nonzero(W["wid"] == W["wid"][j])[0]
            L = float(W["s"][idx[-1]])
            a_, b_ = EINDEN[naam]
            f = kardinaal(tz_ * zij, -tx_ * zij)          # back towards the road (minus the side normal)
            bord = (f, [f"{b_} {int(round((L - s) / 10.0) * 10)}", f"{a_} {int(round(s / 10.0) * 10)}"])
        lamp(B, x, y, z, stijl, as_, bord, op_leuning=leuning)
        n += 1
    return n


# =============================================================================================================================
# the hidden paradise entrances
# =============================================================================================================================
def _buren4(m):
    r = np.zeros_like(m)
    r[1:] |= m[:-1]
    r[:-1] |= m[1:]
    r[:, 1:] |= m[:, :-1]
    r[:, :-1] |= m[:, 1:]
    return r


def _bes(x, y, z, seed, kans):
    return "true" if h01(x * 7 + y, z, seed) < kans else "false"


def paradijs_ingangen(B):
    W = PL.wegen()
    for naam in ("tunnel_w", "tunnel_z"):
        wi = [w[0] for w in PL.WEGEN].index(naam)
        idx = np.nonzero(W["wid"] == wi)[0]
        p = W["xz"][idx]
        rr, ri, ro = PL.ring_maat(p[:, 0], p[:, 1])
        binnen = np.nonzero(rr < ro - 0.5)[0]
        if not len(binnen):
            continue
        jm = int(binnen[0])                       # the outer mouth (the roads start outside)
        mx, mz = p[jm]
        hp = int(W["hp"][idx[jm]])
        x0, z0 = int(mx) - 18, int(mz) - 18
        G = Grond(x0, z0, x0 + 36, z0 + 36)
        c = G.c
        soort = c["soort"]
        holte = np.isin(soort, (8, 10))
        buiten = ~np.isin(soort, (4, 8, 10)) & (c["rr"] > c["ro"] - 3)
        doek = buiten & _buren4(holte)
        plafond = hp + PL.TUNNEL_HOOG + 1
        boven = plafond + 3
        rots = soort == 4
        # 1. the curtain (west: water; south: glow-berry vines) in front of the whole opening + a mossy lip above it
        for i, k in zip(*np.nonzero(doek)):
            x, z = int(G.X[i, k]), int(G.Z[i, k])
            nat = c["w"][i, k] >= 0
            vloer = int(c["weg_hp"][i, k]) if c["weg"][i, k] else int(c["h"][i, k])
            onder = PL.ZEE + 3 if nat else vloer + 1          # (the Zeilbootje: no water in the 2 blocks above the river)
            if naam == "tunnel_w":
                for yy in range(onder, boven + 1):
                    B.zet(x, yy, z, "minecraft:water")
            else:
                laag = max(boven - 3 - int(h01(x, z, 401) * 3), vloer + 3)
                for yy in range(boven, laag - 1, -1):
                    if yy == laag:
                        B.zet(x, yy, z, f"minecraft:cave_vines[age=25,berries={_bes(x, yy, z, 402, 0.35)}]")
                    else:
                        B.zet(x, yy, z, f"minecraft:cave_vines_plant[berries={_bes(x, yy, z, 402, 0.25)}]")
            B.zet(x, boven + 1, z, "minecraft:mossy_cobblestone")
            B.zet(x, boven + 2, z, "minecraft:mossy_stone_bricks" if h01(x, z, 403) < 0.5 else "minecraft:moss_block")
        # 2. vines down the cliff face beside the curtain + azalea tufts on the lip
        rand = buiten & ~doek & _buren4(rots)
        for i, k in zip(*np.nonzero(rand)):
            x, z = int(G.X[i, k]), int(G.Z[i, k])
            if math.hypot(x - mx, z - mz) > 11 or h01(x, z, 404) > 0.75:
                continue
            for f, (ux, uz) in RICHTING.items():
                a, b = i + ux, k + uz
                if 0 <= a < rots.shape[0] and 0 <= b < rots.shape[1] and rots[a, b]:
                    lang = 4 + int(h01(x, z, 405) * 9)
                    grond = int(c["h"][i, k]) if c["w"][i, k] < 0 else PL.ZEE
                    for yy in range(max(boven + 2 - lang, grond + 2), boven + 3):
                        B.zet(x, yy, z, f"minecraft:vine[{f}=true]")
                    break
        lip = buiten & _buren4(doek) & ~doek
        for i, k in zip(*np.nonzero(lip)):
            x, z = int(G.X[i, k]), int(G.Z[i, k])
            if h01(x, z, 406) < 0.6:
                B.zet(x, boven + 1, z, "minecraft:flowering_azalea_leaves" if h01(x, z, 407) < 0.5 else "minecraft:azalea_leaves")
        # 3. glow-berry vines just inside the mouth, along the walls (never lower than 2 above the walkway)
        binnenrij = holte & _buren4(doek)
        for i, k in zip(*np.nonzero(binnenrij)):
            x, z = int(G.X[i, k]), int(G.Z[i, k])
            if soort[i, k] == 10 or c["weg_d"][i, k] < 1.6:
                continue
            vloer = int(c["weg_hp"][i, k])
            laag = max(plafond - 1 - int(h01(x, z, 408) * 3), vloer + 3)
            for yy in range(plafond - 1, laag - 1, -1):
                B.zet(x, yy, z, "minecraft:cave_vines[age=25,berries=true]" if yy == laag else "minecraft:cave_vines_plant[berries=true]")
        # 4. the overturned, half-overgrown signpost "P..p P..rad..s" where the trail turns into stepping stones
        buit = np.nonzero(rr > ro + 1)[0]
        if not len(buit):
            continue
        js = int(buit[np.argmin(np.abs(rr[buit] - (ro[buit] + 72)))])
        sx, sz = p[js]
        tx_, tz_ = p[min(js + 1, len(p) - 1)] - p[max(js - 1, 0)]
        l = math.hypot(tx_, tz_) or 1
        nx, nz = -tz_ / l, tx_ / l
        bx, bz = int(math.floor(sx + nx * 3.5)), int(math.floor(sz + nz * 3.5))
        H = Grond(bx - 4, bz - 4, bx + 4, bz + 4)
        if not H.land(bx, bz):
            bx, bz = int(math.floor(sx - nx * 3.5)), int(math.floor(sz - nz * 3.5))
            H = Grond(bx - 4, bz - 4, bx + 4, bz + 4)
        gb = H.h(bx, bz)
        as_ = "x" if abs(tx_) >= abs(tz_) else "z"
        ux, uz = (1, 0) if as_ == "x" else (0, 1)
        paal = [(bx + ux * t, bz + uz * t) for t in range(3)]
        for t, (xx, zz) in enumerate(paal):                    # the fallen post, mossy
            B.zet(xx, gb + 1, zz, f"minecraft:stripped_spruce_log[axis={as_}]")
            if t:
                B.zet(xx, gb + 2, zz, "minecraft:moss_carpet")
        rot = (ROT[kardinaal(tx_, tz_)] + 2) % 16                 # leaning, half turned away
        B.bord(bx - ux, gb + 1, bz - uz, f"minecraft:spruce_sign[rotation={rot},waterlogged=false]", "paradijs")
        for da, db in ((0, 1), (1, -1), (-1, 1), (2, 1), (-2, -1), (1, 2)):
            xx, zz = bx + da * ux + db * uz, bz + da * uz + db * ux
            if H.land(xx, zz) and not H.weg(xx, zz) and (xx, zz) not in paal:
                B.zet(xx, H.h(xx, zz) + 1, zz, "minecraft:fern" if h01(xx, zz, 409) < 0.5 else "minecraft:moss_carpet")
    return True


# =============================================================================================================================
# the whole map, per tile
# =============================================================================================================================
_BOUW = None


def bouwsels():
    """{(tx, tz): ([(i, y, k, state)], {(i, y, k): nbt})}, built once."""
    global _BOUW
    if _BOUW is not None:
        return _BOUW
    B = Bouw()
    lampen(B)                       # first: the spots overwrite a lamp that would stand in them
    paradijs_ingangen(B)
    karavaanrust(B)
    brugwachter(B)
    vissersplek(B)
    bloemenweide(B)
    uitkijktoren(B)
    omgevallen_kar(B)
    for pid in KAMPVUREN:
        kampvuurtje(B, pid)
    for pid in GRENSPALEN:
        grenspaal(B, pid)
    picknickplek(B)
    wegwijzer(B, "nl_wegwijzer_kruispunt", [("north", 2, "kruis_noord"), ("south", 1, "kruis_zuid"), ("east", 2, "kruis_oost")])
    wegwijzer(B, "nl_wegwijzer_saffraan", [("east", 2, "saffraan_oost"), ("north", 1, "saffraan_noord"), ("west", 2, "saffraan_west")])
    uitzichtbank(B)
    pluimguhstal(B)
    uit = {}
    for (x, y, z), st in B.b.items():
        if PL.in_zonedoos(x, z):
            continue                # (never in a zone's own tile)
        uit.setdefault((x // PL.T, z // PL.T), ([], {}))[0].append((x % PL.T, y, z % PL.T, st))
    for (x, y, z), nbt in B.be.items():
        if (x // PL.T, z // PL.T) in uit:
            uit[(x // PL.T, z // PL.T)][1][(x % PL.T, y, z % PL.T)] = nbt
    _BOUW = uit
    return uit


VERBIND_WOORDEN = ("fence", "_wall", "bars", "pane", "dadelpalm_hek")


def plak(tx, tz, v, extra, P):
    """Pastes the no-man's-land blocks of tile (tx, tz) into its volume; True when it holds connecting blocks."""
    stuk = bouwsels().get((tx, tz))
    if not stuk:
        return False
    blokken, be = stuk
    verbindt = False
    for i, y, k, st in blokken:
        if not 0 <= y < v.shape[1]:
            continue
        v[i, y, k] = 0 if st == "minecraft:air" else P(st)
        naam = st.split("[")[0]
        if any(w in naam for w in VERBIND_WOORDEN) and "sign" not in naam:
            verbindt = True
    extra.update(be)
    return verbindt


def vlak_masker(X, Z):
    """Columns of the spot pads (+2): no trees/plants from the generic planting there."""
    m = np.zeros(X.shape, bool)
    for vx, vz, r, berm, hg in VLAKKEN:
        if X.min() > vx + r + 2 or X.max() < vx - r - 2 or Z.min() > vz + r + 2 or Z.max() < vz - r - 2:
            continue
        m |= np.hypot(X - vx, Z - vz) < r + 2
    return m


def lang_sleutels():
    """{key: Dutch text} of every sign line (nl_nl and en_us get the same Dutch)."""
    return {f"{LANG}{k}.{j + 1}": t for k, regels in TEKST.items() for j, t in enumerate(regels) if t}


if __name__ == "__main__":
    import argparse
    import json
    import time
    ap = argparse.ArgumentParser()
    ap.add_argument("--lang", action="store_true", help="add the sign keys to nl_nl.json + en_us.json (same Dutch)")
    a = ap.parse_args()
    if a.lang:
        root = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
        for naam in ("nl_nl.json", "en_us.json"):
            pad = os.path.join(root, "src", "main", "resources", "assets", "guhs", "lang", naam)
            d = json.load(open(pad, encoding="utf-8"))
            nieuw = {k: t for k, t in lang_sleutels().items() if d.get(k) != t}
            d.update(nieuw)
            with open(pad, "w", encoding="utf-8", newline="\n") as f:
                json.dump(d, f, ensure_ascii=False, indent=2)
                f.write("\n")
            print(naam, len(nieuw), "sleutels")
    else:
        t0 = time.time()
        b = bouwsels()
        print(len(b), "tegels,", sum(len(v[0]) for v in b.values()), "blokken,", sum(len(v[1]) for v in b.values()), "borden",
              f"({time.time() - t0:.0f} s)")
