"""Zone 7 "Vadswatt" (Het Vadswattse Land): placement, areas, the planned spots and the contraption anchors.

The kit (zone7/kit = the approved concept generator of renders-vadswatt/_bron + the organic city plan of
renders-vadswatt/_bron/outlines/stadlayout.py) works in LOCAL coordinates relative to De Grote Vadscentrale (0, 0):
x east, z south, y = real game y (street level Y0 = 64). World = local + (DX, DZ); both are multiples of 64, so a local
tile (lx, lz) is world tile (lx + DX/64, lz + DZ/64).

Placement: the approved continent layout (guhs1100-avontuur/wereldkaart/vadsrijk_continent_schets3.png, Z7_SCHUIF -448):
Vadswatt lies ~450 blocks north of the Zijdeland on the mainland; the land in between (the river De Vadsstroom, its bridge,
the roads) is the continent slice's (111-vw-land). The city keeps its wall with a water moat (south canal + west canal) and
the Zuidpoort/Ophaalbrug over it; the moat drains to the sea on the north coast (west canal) and south out of the tiles (a
stream at local x ~370 that the continent's Vadswatt stream continues). The Noordhaven faces the open sea to the north.
Outer edges: north = coast; west/south/east = natural grass/hills that end at the tile edge at y 64..70 (stand) for the
continent's blend.
"""
import math

DX, DZ = 3840, -1920                 # world = local + (DX, DZ)   (continent layout: was -1472, 448 = 7 tiles north)
T, HOOG = 64, 320
LX0, LX1, LZ0, LZ1 = -320, 639, -576, 319          # local tile box (inclusive blocks)
TX0, TX1 = (LX0 + DX) // T, (LX1 + DX) // T          # world tiles 55..69
TZ0, TZ1 = (LZ0 + DZ) // T, (LZ1 + DZ) // T          # world tiles -39..-26
Y_MIN, Y_MAX = 0, 262
VENSTER = (LX0, Y_MIN, LZ0, LX1 + 1, Y_MAX, LZ1 + 1)  # the one local window (= all tiles)
LEVELS = (62, 70)
RAND = 44                             # the north coast: the land sinks into the sea over this many blocks
RAND_LAND = 40                        # west/south/east: the terrain eases to the edge height over this many blocks
RAND_Y = 65                           # ... the top block y at those edges (stand 66; hills keep 63..69)
MOAT_UIT_X = (364, 382)               # the moat's south outflow stream leaves the tiles here (local x range at z 319)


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
    ("z7_zijdeoever", LX0, 251, LX1, LZ1, "vadswatt_oever", "De Zuidoever", (62, 62), False),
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
    # the south gate over the moat
    "zuidweg_zuidrand": (0, None, 314), "brughoofd": (0, None, 270), "ophaalbrug": (0, 64, 250),
    "ophaalbrug_scharnier": (0, 64, 238), "zuidpoort": (0, 64, 226), "zuidpoort_klok": (0, 86, 222),
    "poortplein": (0, 64, 206),
    # centre
    "centrale_plein": (0, 64, 52), "centrale_deur": (0, 67, 46), "centrale_guhrad": (0, 96, 30),
    "centrale_koepel": (0, 130, -4), "kerker_ingang": (0, 67, -4),
    "uitkijk_zuidoever": (-70, None, 300), "uitkijk_centrale_dak": (0, 150, -4),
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
    "kampvuur_zuidoever": (-60, None, 300),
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
         "- **Relocated (continent layout, schets3):** the whole zone moved 448 blocks NORTH (world z - 448; x unchanged): every "
         "position below is the new one. The contraption code reads `Z7WereldPlekken` (`anker_*`) live.",
         f"- Street level: stand y **{Y0}** (pavement top block y {Y0 - 1}). Canal water surface y 62 (= the open sea).",
         f"- Tile box (zone-7 map tiles): world x **{LX0 + DX}..{LX1 + DX}**, z **{LZ0 + DZ}..{LZ1 + DZ}** "
         f"(tiles tx {TX0}..{TX1}, tz {TZ0}..{TZ1}), ~960 x 896.",
         f"- Zone gate (Java `VadsrijkZones.Zone.Z7`): the whole tile box x {LX0 + DX}..{LX1 + DX}, z {LZ0 + DZ}..{LZ1 + DZ}.",
         "- Facing: north = -z, south = +z, east = +x.", "",
         "## For the continent slice (111-vw-land): edges, moat, roads", "",
         f"- **North edge** (z {LZ0 + DZ}): coast; the land sinks into the sea over the last {RAND} blocks; the Noordhaven "
         f"(x {wereld(0, 0, 0)[0]}..{wereld(120, 0, 0)[0]}) faces open sea to the north. Keep the sea north of z {LZ0 + DZ}.",
         f"- **West / south / east edges**: natural grass land (dirt below, stone deeper); over the last {RAND_LAND} blocks the "
         f"terrain eases to a top block y {RAND_Y} (stand y {RAND_Y + 1}), with gentle noise of +-2 (no straight steps, no water, no "
         "walls). Blend your land to that.",
         f"- **Exits**: the Zuidweg leaves the south edge at x {wereld(0, 0, 0)[0]} (dirt path, 7 wide, z {LZ1 + DZ}); the "
         f"Oostweg leaves the east edge at z {wereld(0, 0, 40)[2]} (x {LX1 + DX}); the moat's outflow stream leaves the south edge at "
         f"x {wereld(MOAT_UIT_X[0], 0, 0)[0]}..{wereld(MOAT_UIT_X[1], 0, 0)[0]} (water surface y 62, ~3 deep): continue it as the "
         "Vadswatt stream to De Vadsstroom.",
         f"- **City moat** (inside the tiles, a city feature): the south canal at z {wereld(0, 0, 238)[2]}..{wereld(0, 0, 262)[2]} "
         f"from the west canal to x {wereld(360, 0, 0)[0]}; the west canal at x ~{wereld(-266, 0, 0)[0]}..{wereld(-244, 0, 0)[0]} "
         f"running north to the coast. Water surface y 62. The Zuidpoort + Ophaalbrug cross it at x {wereld(0, 0, 0)[0]}.", "",
         "## Contraption anchors", "",
         "Centre of the reserved space, facing, and the half sizes (dx, dy, dz) of the box kept free around it. "
         "`grond` = the y of the ground there (see the real file after the build).", "",
         "| id | world x, y, z | facing | half size | what |", "|---|---|---|---|---|"]
    bron = echte or {}
    for k, (x, y, z, f, hs, wat) in ANKERS.items():
        pos = bron.get("anker_" + k)
        pos_s = f"{pos[0]}, {pos[1]}, {pos[2]}" if pos else w(x, y, z)
        r.append(f"| `{k}` | {pos_s} | {f} | {hs[0]}, {hs[1]}, {hs[2]} | {wat} |")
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
