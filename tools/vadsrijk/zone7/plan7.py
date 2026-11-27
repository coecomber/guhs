"""Zone 7 "Vadswatt" (Het Vadswattse Land): placement, areas, the planned spots and the contraption anchors.

The kit (zone7/kit = the approved concept generator of renders-vadswatt/_bron + the organic city plan of
renders-vadswatt/_bron/outlines/stadlayout.py) works in LOCAL coordinates relative to De Grote Vadscentrale (0, 0):
x east, z south, y = real game y (street level Y0 = 64). World = local + (DX, DZ); both are multiples of 64, so a local
tile (lx, lz) is world tile (lx + DX/64, lz + DZ/64).

Placement (VASTELAND_REVAMP ronde 11 + 14-15): north-east of the Zijdeland, the canal (the river of Saffraanpoort) along the
south and west of the city is the border with the Zijdeland, the countryside lies north and east. The canal runs at local
z 238..262 = world z -1234..-1210, north of zone 6's coast (zone-6 tiles end at z -1152, its land at ~-1114); the Zuidweg
from the Ophaalbrug (world x 3840) runs south to Saffraanpoort (3762, -846). A strip of dunes south of the canal (local
z 262..319) is zone 7's tile margin but belongs to the Zijdeland side (zone gate: VadsrijkZones.Z7 box ends at the canal).
"""
import math

DX, DZ = 3840, -1472                 # world = local + (DX, DZ)
T, HOOG = 64, 320
LX0, LX1, LZ0, LZ1 = -320, 639, -576, 319          # local tile box (inclusive blocks)
TX0, TX1 = (LX0 + DX) // T, (LX1 + DX) // T          # world tiles 55..69
TZ0, TZ1 = (LZ0 + DZ) // T, (LZ1 + DZ) // T          # world tiles -32..-19
Y_MIN, Y_MAX = 0, 262
VENSTER = (LX0, Y_MIN, LZ0, LX1 + 1, Y_MAX, LZ1 + 1)  # the one local window (= all tiles)
LEVELS = (62, 70)
GATE_Z = 250                          # local z of the canal centre at the bridge: the zone gate line (Java box ends here)
WEST_GATE_X = -255                    # the west canal centre

RAND = 44                             # outer coast (north, east, west): the land sinks into the sea over this many blocks


def wereld(x, y, z):
    return (int(round(x)) + DX, int(y), int(round(z)) + DZ)


def lokaal(x, y, z):
    return (x - DX, y, z - DZ)


# areas: id, x1, z1, x2, z2 (LOCAL), biome, NL name, levels, town? -- FIRST MATCH WINS (the zone itself last)
GEBIEDEN = [
    ("z7_proefveld", 296, -474, 474, -296, "vadswatt_proefveld", "Het Proefveld", (68, 70), False),
    ("z7_kopermijn", -200, -520, -60, -400, "vadswatt_kopermijn", "De Kopermijn", (66, 68), False),
    ("z7_vadswatt", -236, -262, 256, 240, "vadswatt_stad", "Vadswatt", (62, 64), True),
    ("z7_hoeves", 100, -330, 540, -140, "vadswatt_hoeves", "De Vadshoeves", (64, 66), False),
    ("z7_zijdeoever", LX0, 251, LX1, LZ1, "vadswatt_oever", "De Zijde-oever", (62, 62), False),
    ("z7_land", LX0, LZ0, LX1, LZ1, "vadswatt", "Het Vadswattse Land", (62, 70), False),
]

# ------------------------------------------------------------------------------------------------ planned spots (LOCAL)
# (x, y or None = ground, z). The builders record what they really build (bouw7.plek) and those win; poi7 snaps onto stand
# blocks. y values are stand positions (the air block a player stands in).
P = {}


def _p(pid, x, y, z):
    P[pid] = (x, y, z)


Y0 = 64
for k, v in {
    # the crossing from the Zijdeland
    "zuidweg_zijdeland": (0, None, 312), "brughoofd": (0, None, 270), "ophaalbrug": (0, 64, 250),
    "ophaalbrug_scharnier": (0, 64, 238), "zuidpoort": (0, 64, 226), "zuidpoort_klok": (0, 86, 222),
    "poortplein": (0, 64, 206),
    # centre
    "centrale_plein": (0, 64, 52), "centrale_deur": (0, 67, 46), "centrale_guhrad": (0, 96, 30),
    "centrale_koepel": (0, 130, -4), "kerker_ingang": (0, 67, -4),
    "uitkijk_duinen": (-70, None, 300), "uitkijk_centrale_dak": (0, 150, -4),
}.items():
    _p(k, *v)

# contraption anchors (centre of the reserved footprint; see ZONE7_PLEKKEN.md for size + facing)
ANKERS = {
    # id: (x, y, z, facing, reserved half sizes (dx, dy, dz), what) -- laid out per guhs_vw_tools/CONTRA_IDS.md ([soort]):
    # the anchor block guhs:vw_contraptie[soort=..,facing=..] builds its own frame and draws the moving parts.
    "raderkade_1": (72, 66, 234, "south", (8, 14, 3), "[raderkade] waterrad 1: anker in de achterwand van de nis (15 breed, 3 diep, water tot y 62, lucht tot y+15) in de kade voor de zuidmuur"),
    "raderkade_2": (99, 66, 234, "south", (8, 14, 3), "[raderkade] waterrad 2"),
    "raderkade_3": (126, 66, 234, "south", (8, 14, 3), "[raderkade] waterrad 3"),
    "raderkade_4": (153, 66, 234, "south", (8, 14, 3), "[raderkade] waterrad 4"),
    "poortwachter": (-19, 62, 250, "south", (11, 24, 5), "[poortwachter] tot de knieen in het kanaal W van de brug, kijkt naar de aankomers; zwengel van het lierhuisje (pijler W van hem) op x-8, y+10"),
    "ophaalbrug_deel": (0, 65, 244, "south", (6, 4, 6), "het ophaalbare deel van de brug (12 lang, scharnier aan de noordkade z 238); nu statisch"),
    "stoomgeisers": (-30, 64, 74, "south", (11, 20, 11), "[stoomgeisers] vrij rond plein (r 13.5) bij de Klokspits; orgel achteraan (noord)"),
    "klokspits_parade": (-70, 80, 98, "south", (6, 6, 6), "automatenparade in de Klokspits (geen contraptie-soort; plek gereserveerd)"),
    "hemelorrery": (120, 87, -147, "south", (13, 12, 13), "[hemelorrery] dak van de aula-rotonde van de Academie (massief r 9.5, vrij tot +12)"),
    "raderlift": (-97, 62, 250, "south", (12, 17, 9), "[raderlift] onderbekken = het kanaal bij de sluis; bovenaquaduct (water y 77 = y+15, 3 breed langs x, z-1..z+1) loopt naar +x, bovenbekken x+31..x+35"),
    "bubbelbatterijen": (31, 67, -25, "north", (9, 24, 7), "[bubbelbatterijen] op het bordes van de Centrale (N van het schip), meters naar het noorden"),
    "vadsschroef": (-252, 62, 150, "west", (22, 20, 4), "[vadsschroef] inlaat in het westkanaal; klimt oostwaarts naar de terrastank (water y+11) buiten de muur, duiker door de muur naar het stadsreservoir"),
    "stoomcarrousel": (38, 64, 92, "south", (10, 16, 10), "[stoomcarrousel] midden op het Marktplein (vrij rond 21 breed)"),
    "zonnekroon": (545, None, -470, "south", (22, 30, 22), "[zonnekroon] vlakke wei r 48 in het NO-platteland; ontvangsttoren op het anker"),
    "stormvanger": (175, None, -420, "south", (11, 60, 11), "[stormvanger] afgevlakte top van de weerheuvel, niets erboven"),
    "windvlieger_1": (385, None, -239, "south", (12, 52, 24), "[windvlieger] lierhuisje 1 op de windrug, vlieger waait naar +z"),
    "windvlieger_2": (437, None, -211, "south", (12, 52, 24), "[windvlieger] lierhuisje 2"),
    "windvlieger_3": (489, None, -183, "south", (12, 52, 24), "[windvlieger] lierhuisje 3"),
    "guhrad": (0, 96, 30, "south", (24, 26, 6), "[guhrad] het reuzen-Guhrad voor de zuidgevel van de Centrale: GEEN statisch rad meer in de tegels (de contraptie tekent het)"),
    "tram_ring": (0, 110, 0, "up", (131, 2, 131), "zweeftramkabel op een ring r 131 rond (0,0), y +46 (110); masten + kabel statisch, geen cabines"),
    "tram_perron": (93, 108, 93, "up", (9, 2, 9), "tramperron +44 op de Radertoren van het Raderstation"),
    "vadsschip": (60, 62, -562, "north", (6, 8, 20), "[vadsschip] ligplaats van het grote vadskracht-stoomschip in de Noordhaven: "
                 "anker = midden van de ligplaats op het wateroppervlak (y 62), boeg naar het noorden (open zee); ligplaats 40 lang "
                 "(z), 12 breed (x), diepgang 7 (bodem y 52); pieren aan weerszijden (x-12..x-9 en x+11..x+14)"),
}

# the steamship's departure: waypoints (LOCAL x, y, z) over open water from the berth to the edge of the sea (ZeeVulling ends at
# world z -2304); the ship sails north, a gentle bend east
SCHIP_ROUTE = [(60, 62, -562), (60, 62, -600), (64, 62, -660), (78, 62, -730), (100, 62, -790), (120, 62, -828)]

# campfires (zonekaart: Zijde-oever, Hoevepoort, Oostweg, Noordweg + the Poortplein in town)
KAMPVUREN = {
    "kampvuur_zijdeoever": (-60, None, 300),
    "kampvuur_poortplein": (-14, 64, 200),
    "kampvuur_hoevepoort": (262, None, -186),
    "kampvuur_oostweg": (480, None, 60),
    "kampvuur_noordweg": (70, None, -500),
}
for k, v in KAMPVUREN.items():
    _p(k, *v)

# landmarks (stand spot in front)
for k, v in {
    "wijstoren": (-92, 64, -52), "wijstoren_top": (-92, 141, -70),
    "raderstation": (100, 64, 84), "academie": (140, 64, -128), "gieterij": (-125, 64, -140),
    "klokspits": (-70, 64, 106), "markt": (38, 64, 112), "binnenhaven": (-150, 64, 140), "sluis": (-97, 64, 214),
    "vadsspiraal": (160, 64, -20), "tweelingtorens": (-152, None, 20), "hoogkas": (-62, 64, -156), "glazen_passage": (0, 64, -66),
    "meermast": (150, 64, 166), "stadhuis": (52, 64, -80), "buispostkantoor": (78, 64, 150), "koekjesbakkerij": (-72, 64, 136),
    "pijpensteeg": (32, 64, 180), "mijnpoort": (0, None, -270), "oostpoort": (264, None, 0), "hoevepoort": (240, None, -146),
    "teslatoren": (330, None, -425), "zeppelinwrak": (430, None, -410), "kopermijn_ingang": (-150, None, -456),
    "knabbelhoeve": (300, None, -195), "pluishoeve": (430, None, -255), "wortelhoeve": (-90, None, -360),
    "raderhoeve": (150, None, -212), "weerheuvel": (175, None, -405), "windpark": (424, None, -200),
    "stuwdam": (-300, None, 300),
}.items():
    _p(k, *v)


def gebied(x, z):
    """First area (LOCAL x/z) that holds this point."""
    for g in GEBIEDEN:
        if g[1] <= x <= g[3] and g[2] <= z <= g[4]:
            return g
    return None


def plekken_md(pad, echte=None):
    """ZONE7_PLEKKEN.md for the contraption agent (plan values, or the real snapped ones when given)."""
    def w(x, y, z):
        X, Y, Z = wereld(x, 0 if y is None else y, z)
        return f"{X}, {'grond' if y is None else Y}, {Z}"
    r = ["# ZONE7_PLEKKEN: Vadswatt (zone 7) in world coordinates", "",
         "Written by the zone-7 world slice (`tools/vadsrijk/zone7/plan7.py`, branch `111-vw-zone7`).",
         ("**Status: REAL** values from the built tiles (poi7.py)." if echte else
          "**Status: PLAN** (written before the long tile build). Positions of buildings may still move a few blocks; "
          "the anchors below are reserved (kept free of houses/streets) at exactly these spots."), "",
         "## Frame", "",
         f"- World = local + ({DX}, {DZ}); local (0, 0) = the centre of De Grote Vadscentrale. y is never shifted.",
         f"- Street level: stand y **{Y0}** (pavement top block y {Y0 - 1}). Canal water surface y 62 (= the open sea).",
         f"- Tile box (zone-7 map tiles): world x **{LX0 + DX}..{LX1 + DX}**, z **{LZ0 + DZ}..{LZ1 + DZ}** "
         f"(tiles tx {TX0}..{TX1}, tz {TZ0}..{TZ1}), ~960 x 896.",
         f"- Zone gate (Java `VadsrijkZones.Zone.Z7`): x {WEST_GATE_X + DX}..{LX1 + DX}, z {LZ0 + DZ}..{GATE_Z + DZ} "
         "(north of the canal centre and east of the west canal); the dune strip south/west of the canal counts as the Zijdeland.",
         f"- Facing: north = -z, south = +z (towards the Zijdeland), east = +x.", "",
         "## Contraption anchors", "",
         "Centre of the reserved space, facing, and the half sizes (dx, dy, dz) of the box kept free around it. "
         "`grond` = the y of the ground there (see the real file after the build).", "",
         "| id | world x, y, z | facing | half size | what |", "|---|---|---|---|---|"]
    bron = echte or {}
    for k, (x, y, z, f, hs, wat) in ANKERS.items():
        pos = bron.get("anker_" + k)
        pos_s = f"{pos[0]}, {pos[1]}, {pos[2]}" if pos else w(x, y, z)
        r.append(f"| `{k}` | {pos_s} | {f} | {hs[0]}, {hs[1]}, {hs[2]} | {wat} |")
    r += ["", "## Changes since the first REAL version (2026-11-27 morning, the one VadswattAnkers copied)", "",
          "The anchors were re-laid to the frame rules of CONTRA_IDS.md. Sync VadswattAnkers to the table above:",
          "- raderkade_1..4: z -1229 -> -1238, y 63 -> 66 (anchor in the niche back wall; canal from z -1234; niche air to y+15).",
          "- poortwachter: x 3814 -> 3821, y 60 -> 62 (canal water surface y 62, bottom y 56; pier + winch house at x 3805..3808).",
          "- raderlift: facing EAST -> SOUTH (upper tub along x at z -1223..-1221, water surface y 77; lower basin = canal y 62).",
          "- bubbelbatterijen: (3886, 65, -1512) -> (3871, 67, -1497) on the Centrale terrace, facing SOUTH -> NORTH.",
          "- vadsschroef: x 3596 -> 3588, facing EAST -> WEST (the screw climbs east; terrace tank x 3603..3609, water y 73; it no "
          "longer crosses the wall: the outlet runs through a culvert at z -1318..-1315).",
          "- stoomcarrousel y 65 -> 64; zonnekroon y 77 -> 64 (flattened meadow); stormvanger y 98 -> 84 (flattened hill top); "
          "windvlieger_1..3: y 78/81/92 -> 72/75/86 and facing NORTH -> SOUTH (kites fly to +z).",
          "- guhrad: no static wheel/cradle in the tiles any more (the GUHRAD contraption draws it)."]
    r += ["", "## Vadsschip: berth and departure route", "",
          "`anker_vadsschip` = the centre of the berth on the water surface (y 62), bow facing NORTH (open sea). Berth 40 long "
          "(along z), 12 wide (along x), draught 7 (sea floor y 52 in the harbour basin). Piers on both sides, the Noordhaven quay to the "
          "south. Departure route (world x, y, z waypoints over open water, the last one at the edge of the sea):", "",
          "| # | world x, y, z |", "|---|---|"]
    for i, (x, y, z) in enumerate(SCHIP_ROUTE):
        X, Y, Z = wereld(x, y, z)
        r.append(f"| {i} | {X}, {Y}, {Z} |")
    r += ["", "## Landmarks, gates, campfires", "", "| id | world x, y, z |", "|---|---|"]
    for k, (x, y, z) in sorted(P.items()):
        pos = bron.get(k)
        r.append(f"| `{k}` | {pos[0]}, {pos[1]}, {pos[2]} |" if pos else f"| `{k}` | {w(x, y, z)} |")
    r += ["", "## Areas (local boxes -> world)", "", "| id | name | world x1..x2, z1..z2 | levels |", "|---|---|---|---|"]
    for g in GEBIEDEN:
        r.append(f"| `{g[0]}` | {g[6]} | {g[1] + DX}..{g[3] + DX}, {g[2] + DZ}..{g[4] + DZ} | {g[7][0]}-{g[7][1]} |")
    r.append("")
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(r))


if __name__ == "__main__":
    import sys
    plekken_md(sys.argv[1] if len(sys.argv) > 1 else "ZONE7_PLEKKEN.md")
