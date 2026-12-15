"""Het Guhschool-eiland (Guhscape, Guhs 1.14): the scene. maak_guhschool.py turns it into the mod's structure pieces + data.

A small island off the south-east coast of Oud-Guhland (KAART.md: "Guhschool-eiland"), medieval with guh accents, the same
building style as Knabbelstede (the helpers of tools/guhscape/stad/ks_bouw.py). One looping route of stations, in this order:

  besturing/camera (schooltje, Juf Wijsvinger) -> inventaris (Opa Zakkenvol) -> houthakken + vuurmaken (bosje) ->
  vissen + koken (vijver) -> mijnbouw + smeden (mijngangetje, oven + aambeeld) -> ambacht + pijlmaken (werkplaats) ->
  gevecht: melee (oefenveld) -> boog (schietbaan) -> magie (toverkring) -> rattenhok -> gebed (kapelletje) ->
  runenmaken (rune-altaartje) -> behendigheid (parcoursje) -> landbouw + kruidenkunde (moestuin) -> dieverij (oefenkraampje)
  -> jagen (strikkenveldje) -> bank + questuitleg (bankhuisje) -> bouwen ("komt later": leeg kavel) -> steiger met bootje.

Scene coordinates: x east 0..159, y up (grass top G = 6, sea surface WAT = 5), z south 0..119; north = -z (to the mainland).
Every station has its guide (GIDSEN) and its anchors (ANKERS: where the real skill objects of the other agents go).
"""
import math
import os
import random
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "stad"))
import ks_vol as V  # noqa: E402
import ks_bouw as B  # noqa: E402
from ks_bouw import P, M, st, sl  # noqa: E402

NX, NY, NZ = 160, 30, 120
G = 6            # grass top
WAT = 5          # sea surface (water y 3..5)
BODEM = 2        # sea floor top (sand) far out
R = random.Random(23)

# the island: a rounded rectangle (superellipse p = 3) with a little wobble
CX, CZ, RX, RZ = 80, 60, 68, 46


def d_eiland(x, z):
    dx = abs(x + 0.5 - CX) / RX
    dz = abs(z + 0.5 - CZ) / RZ
    th = math.atan2(z + 0.5 - CZ, x + 0.5 - CX)
    w = 1 + 0.035 * math.sin(3 * th + 0.7) + 0.025 * math.sin(7 * th + 2.1)
    return (dx ** 3 + dz ** 3) ** (1 / 3) / w


def land(x, z):
    return d_eiland(x, z) < 1.0


def strand(x, z):
    return 0.9 <= d_eiland(x, z) < 1.0


# ---------------------------------------------------------------------------------------------------------------------------
# the stations (in route order), their guides and their anchors
# ---------------------------------------------------------------------------------------------------------------------------
# id, name (NL), what you learn
STATIONS = [
    ("besturing", "Schoolplein", "lopen, camera, rechtsklikken, rennen"),
    ("inventaris", "Zakkenhoek", "inventaris, onderzoeken, uitrusting"),
    ("bos", "Splinterbosje", "Houthakken + Vuurmaken"),
    ("vijver", "Aanbrandvijver", "Vissen + Koken"),
    ("mijn", "Bonks Mijngangetje", "Mijnbouw + Smeden"),
    ("werkplaats", "Priegelwerkplaats", "Ambacht + Pijlmaken"),
    ("oefenveld", "Oefenveld", "gevecht: melee, aanvalsstijlen, de driehoek"),
    ("schietbaan", "Schietbaan", "gevecht: Boogschieten"),
    ("toverkring", "Toverkring", "gevecht: Magie"),
    ("rattenhok", "Rattenhok", "gevecht: een echte rat verslaan"),
    ("kapel", "Kapelletje", "Gebed"),
    ("runen", "Runensteentje", "Runenmaken"),
    ("parcours", "Hupsakeebaan", "Behendigheid"),
    ("moestuin", "Moestuintje", "Landbouw + Kruidenkunde"),
    ("kraampje", "Oefenkraampje", "Dieverij"),
    ("strikken", "Strikkenveldje", "Jagen"),
    ("bank", "Bankhuisje", "bank + questlijst"),
    ("bouwen", "Bouwkavel", "Bouwen (komt later)"),
    ("steiger", "Steiger", "het bootje naar Knabbelstede"),
]

# id, station, x, z, yaw (MC: 0 = south, 90 = west, 180 = north, 270 = east)
GIDSEN = [
    ("juf_wijsvinger", "besturing", 120, 82, 0),
    ("opa_zakkenvol", "inventaris", 110, 92, 270),
    ("houthakker_splinter", "bos", 96, 84, 0),
    ("visvrouw_aanbrand", "vijver", 77, 89, 90),
    ("smid_bonk", "mijn", 54, 84, 0),
    ("juffrouw_priegel", "werkplaats", 34, 74, 270),
    ("sergeant_stoerpoot", "oefenveld", 46, 64, 180),
    ("schutter_mikmis", "schietbaan", 62, 64, 180),
    ("tovenaar_sputter", "toverkring", 84, 64, 180),
    ("rattenvanger_piepschuw", "rattenhok", 103, 64, 180),
    ("broeder_mompel", "kapel", 121, 64, 180),
    ("meester_kribbel", "runen", 124, 44, 270),
    ("coach_hupsakee", "parcours", 106, 37, 180),
    ("tuinvrouw_onkruid", "moestuin", 89, 37, 180),
    ("kramer_achterdocht", "kraampje", 79, 31, 0),
    ("jager_stilletjes", "strikken", 63, 31, 0),
    ("juffrouw_kluis", "bank", 48, 31, 0),
    ("timmerguh_morgen", "bouwen", 50, 39, 180),
    ("schipper_roeisnor", "steiger", 39, 15, 90),
]

START = (121, 87)          # where a newcomer appears: on the schoolplein, facing Juf Wijsvinger (north)
START_YAW = 180.0

# anchors: id, station, x, z, y offset above the grass (feet level = 1), what goes there (for the lead / skill agents)
ANKERS = []


def anker(aid, station, x, z, wat, dy=1):
    ANKERS.append((aid, station, x, z, dy, wat))


# ---------------------------------------------------------------------------------------------------------------------------
# terrain
# ---------------------------------------------------------------------------------------------------------------------------
def terrein(S):
    for x in range(NX):
        for z in range(NZ):
            d = d_eiland(x, z)
            rand = x in (0, NX - 1) or z in (0, NZ - 1)
            if d < 1.0:
                S.fill(x, 0, z, x, 2, z, M + "stone")
                S.fill(x, 3, z, x, G - 1, z, M + "dirt")
                if d >= 0.9:
                    S.fill(x, G - 2, z, x, G, z, M + "sand")
                else:
                    S.set(x, G, z, P["gras"])
            else:
                # the sea: a sandy shelf near the shore, deeper further out; water up to WAT
                top = 4 if d < 1.05 else 3 if d < 1.12 else BODEM
                S.fill(x, 0, z, x, 1, z, M + "stone")
                S.fill(x, 2, z, x, top, z, M + "sand")
                for y in range(top + 1, WAT + 1):
                    S.set(x, y, z, M + "barrier" if rand else M + "water")
                if not rand and top == BODEM and R.random() < 0.05:
                    S.set(x, top + 1, z, M + "seagrass")
            if rand and d < 1.0:
                pass


def seg_dist(px, pz, pts):
    best = 1e9
    for (ax, az), (bx, bz) in zip(pts, pts[1:]):
        vx, vz = bx - ax, bz - az
        L2 = vx * vx + vz * vz
        t = 0 if L2 == 0 else max(0, min(1, ((px - ax) * vx + (pz - az) * vz) / L2))
        qx, qz = ax + t * vx, az + t * vz
        best = min(best, math.hypot(px - qx, pz - qz))
    return best


def pad(S, pts, w=3.0, rand=True):
    """A dirt path along a polyline (only on grass/sand at G; the flat island keeps it level)."""
    xs = [p[0] for p in pts]
    zs = [p[1] for p in pts]
    for x in range(int(min(xs) - w), int(max(xs) + w) + 1):
        for z in range(int(min(zs) - w), int(max(zs) + w) + 1):
            if not land(x, z):
                continue
            d = seg_dist(x + 0.5, z + 0.5, pts)
            if d > w / 2:
                continue
            cur = S.get(x, G, z)
            if cur not in (P["gras"], M + "sand"):
                continue
            b = P["pad"]
            if rand and d > w / 2 - 0.8 and R.random() < 0.4:
                b = R.choice([P["grof"], P["grind"], P["pad"]])
            S.set(x, G, z, b)
            if not S.is_air(x, G + 1, z) and "grass" in S.get(x, G + 1, z):
                S.set(x, G + 1, z, "minecraft:air")


def vloer(S, x1, z1, x2, z2, kies):
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            S.set(x, G, z, kies(x, z))


def plein(S, x1, z1, x2, z2):
    def k(x, z):
        if x in (x1, x2) or z in (z1, z2):
            return P["plein2"]
        r = R.random()
        return P["plein"] if r < 0.5 else P["plein3"] if r < 0.7 else P["kassei"] if r < 0.9 else P["mosplein"]
    vloer(S, x1, z1, x2, z2, k)


def strooi(S, x1, z1, x2, z2, kans, blokken):
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if R.random() > kans or S.get(x, G, z) != P["gras"] or not S.is_air(x, G + 1, z):
                continue
            S.set(x, G + 1, z, R.choice(blokken))


# ---------------------------------------------------------------------------------------------------------------------------
# small building helpers (on the flat island)
# ---------------------------------------------------------------------------------------------------------------------------
def huisje(S, x1, z1, x2, z2, voor, dak="dak_bruin", h=5, leem=None, deur=True):
    """A vakwerk house like Knabbelstede's; voor = side with the door and the guh face. Returns the tile in front of the door."""
    y = G + 1
    S.fill(x1, G, z1, x2, G, z2, P["sokkel"])
    B.vakwerk_muren(S, x1, z1, x2, z2, y, h, leem=leem)
    S.fill(x1 + 1, y, z1 + 1, x2 - 1, y + h - 1, z2 - 1, "minecraft:air")
    nok = "z" if voor in ("north", "south") else "x"
    B.zadeldak(S, x1, z1, x2, z2, y + h, dak, nok, voor=voor)
    mx, mz = (x1 + x2) // 2, (z1 + z2) // 2
    if voor == "south":
        if deur:
            B.deur(S, mx, y, z2, "south")
        dpos = (mx, z2 + 1)
        for x in (x1 + 2, x2 - 2):
            B.raam(S, x, y + 2, z2, "south")
    elif voor == "north":
        if deur:
            B.deur(S, mx, y, z1, "north")
        dpos = (mx, z1 - 1)
        for x in (x1 + 2, x2 - 2):
            B.raam(S, x, y + 2, z1, "north")
    elif voor == "east":
        if deur:
            B.deur(S, x2, y, mz, "east")
        dpos = (x2 + 1, mz)
        for z in (z1 + 2, z2 - 2):
            B.raam(S, x2, y + 2, z, "east")
    else:
        if deur:
            B.deur(S, x1, y, mz, "west")
        dpos = (x1 - 1, mz)
        for z in (z1 + 2, z2 - 2):
            B.raam(S, x1, y + 2, z, "west")
    S.set(dpos[0], G, dpos[1], P["kassei"])
    return dpos


def afdak(S, x1, z1, x2, z2, dak="dak_bruin", h=4, nok="x", voor="south", oren=True):
    """An open lean-to/shed: posts at the corners (and every 3), a pitched roof, no walls."""
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if (x in (x1, x2) and (z - z1) % 3 == 0) or (z in (z1, z2) and (x - x1) % 3 == 0) or (x in (x1, x2) and z in (z1, z2)):
                S.fill(x, G + 1, z, x, G + h, z, P["vakwerk"] + "[axis=y]")
    for x in range(x1, x2 + 1):
        S.set(x, G + h, z1, P["vakwerk"] + "[axis=x]")
        S.set(x, G + h, z2, P["vakwerk"] + "[axis=x]")
    for z in range(z1, z2 + 1):
        S.set(x1, G + h, z, P["vakwerk"] + "[axis=z]")
        S.set(x2, G + h, z, P["vakwerk"] + "[axis=z]")
    B.zadeldak(S, x1, z1, x2, z2, G + h + 1, dak, nok, voor=voor, gezicht=False, oren=oren, gevelblok=P["plank"])


def lantaarn(S, x, z):
    B.lantaarnpaal(S, x, G + 1, z)


def bankje(S, x, z, facing, n=2):
    for k in range(n):
        if facing in ("north", "south"):
            S.set(x + k, G + 1, z, st(M + "spruce_stairs", facing))
        else:
            S.set(x, G + 1, z + k, st(M + "spruce_stairs", facing))


def tonnetje(S, x, z):
    S.set(x, G + 1, z, M + "barrel[facing=up,open=false]")


def bloemen(S, x, z):
    if S.get(x, G, z) == P["gras"] and S.is_air(x, G + 1, z):
        S.set(x, G + 1, z, P["roze_bloem"])


# ---------------------------------------------------------------------------------------------------------------------------
# the stations
# ---------------------------------------------------------------------------------------------------------------------------
def schooltje(S):
    """1 + 2: the school (vakwerk, pink roof) on the east, the schoolplein in front, Opa Zakkenvol's corner with the bags."""
    plein(S, 108, 81, 130, 93)
    dpos = huisje(S, 114, 70, 128, 79, "south", dak="dak_roze", h=5)
    # a little bell turret on the ridge
    S.set(121, G + 13, 74, M + "spruce_planks", roof=True)
    S.set(121, G + 14, 74, M + "bell[attachment=floor,facing=south,powered=false]", roof=True)
    # the school board next to the door: a dark board on two posts + a lectern
    for x in (116, 118):
        S.fill(x, G + 1, 80, x, G + 2, 80, M + "spruce_fence")
    S.fill(116, G + 3, 80, 118, G + 3, 80, M + "black_concrete")
    S.set(117, G + 1, 81, M + "lectern[facing=south,has_book=false,powered=false]")
    # the start tile and Juf's pointer spot
    anker("besturing_start", "besturing", START[0], START[1], "starttegel van een nieuwe speler (geen object; hier begint de tracker)")
    anker("besturing_hekje", "besturing", 108, 87, "het 'loop naar het hekje'-doel van Juf Wijsvinger (open poortje)")
    # a little gate in a low fence on the west side of the plein (where the route leaves)
    for z in range(81, 94):
        if z not in (86, 87, 88):
            S.set(107, G + 1, z, M + "spruce_fence")
    S.set(107, G + 1, 86, f"{M}spruce_fence_gate[facing=west,in_wall=false,open=true,powered=false]")
    S.set(107, G + 1, 88, f"{M}spruce_fence_gate[facing=west,in_wall=false,open=true,powered=false]")
    # Opa Zakkenvol's corner: bags (barrels, hay), a crate stack
    for (x, z) in ((109, 90), (109, 91), (109, 92), (110, 93), (111, 93)):
        tonnetje(S, x, z)
    S.set(108, G + 1, 92, M + "hay_block[axis=y]")
    S.set(108, G + 2, 92, M + "barrel[facing=up,open=false]")
    S.set(112, G + 1, 93, M + "chest[facing=north,type=single,waterlogged=false]")
    anker("inventaris_kist", "inventaris", 112, 93, "kistje van Opa Zakkenvol: startspullen (bijltje, tondeldoosje, visnetje)")
    for (x, z) in ((126, 92), (130, 82)):
        lantaarn(S, x, z)
    bankje(S, 124, 92, "north", 3)
    for x in range(114, 129):
        bloemen(S, x, 80) if x not in (116, 117, 118, 121) else None


def bosje(S):
    """3: the little wood with trees for chopping and a fire spot (log pile, stump seats)."""
    for (x, z) in ((88, 74), (95, 73), (102, 75), (91, 79), (99, 80)):
        S.bomen.append(("BOOM", x, G + 1, z))
    for (x, z) in ((87, 93), (94, 96), (101, 93)):
        S.bomen.append(("BOOM", x, G + 1, z))
    S.bomen.append(("EIK", 85, G + 1, 80))
    for i, (x, z) in enumerate(((88, 74), (95, 73), (102, 75), (91, 79), (99, 80), (87, 93), (94, 96), (101, 93))):
        anker(f"bos_boom_{i + 1}", "bos", x, z, "gewone boom (GsBoom BOOM, al echt hakbaar via kern)")
    anker("bos_eik", "bos", 85, 80, "eik (GsBoom EIK, lv 15: 'nog niet' voor beginners)")
    # the fire spot: a ring of cobblestone slabs around an unlit campfire, stump seats, a log pile
    fx, fz = 96, 90
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if (dx, dz) != (0, 0):
                S.set(fx + dx, G, fz + dz, M + "cobblestone")
    S.set(fx, G + 1, fz, M + "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]")
    for (x, z) in ((93, 89), (99, 91)):
        S.set(x, G + 1, z, M + "stripped_oak_log[axis=y]")
    for x in range(90, 93):
        S.set(x, G + 1, 87, M + "oak_log[axis=x]")
    S.set(91, G + 2, 87, M + "oak_log[axis=x]")
    anker("vuurmaken_plek", "bos", 97, 88, "vrije tegels waar je je eerste vuurtje stookt (Vuurmaken)")
    anker("vuurmaken_kampvuur", "bos", fx, fz, "kampvuurtje (uit): Splinters vuurplaats, ook kookvuur als het brandt")
    strooi(S, 84, 70, 106, 82, 0.12, [M + "fern", M + "short_grass", M + "short_grass", P["roze_bloem"]])
    strooi(S, 84, 90, 106, 99, 0.10, [M + "fern", M + "short_grass"])


def vijver(S):
    """4: the pond with a fishing spot (a little jetty) and a cooking fire."""
    cx, cz, rx, rz = 70, 95, 7.5, 5.5
    for x in range(60, 82):
        for z in range(88, 103):
            d = ((x + 0.5 - cx) / rx) ** 2 + ((z + 0.5 - cz) / rz) ** 2
            if d < 1.0:
                S.set(x, G, z, M + "water")
                S.set(x, G - 1, z, M + "water")
                S.set(x, G - 2, z, M + "sand")
            elif d < 1.35 and S.get(x, G, z) == P["gras"]:
                S.set(x, G, z, M + "sand" if R.random() < 0.6 else M + "gravel")
    # lily pads + reeds (reeds only right beside water at the same height: they stand on sand next to the pond)
    for (x, z) in ((66, 97), (73, 99), (75, 94)):
        S.set(x, G + 1, z, M + "lily_pad")
    # the jetty: spruce slabs (bottom) out over the water, level with the grass
    for z in range(89, 93):
        for x in (69, 70, 71):
            S.set(x, G, z, M + "spruce_planks")
    S.set(69, G - 1, 92, M + "spruce_log[axis=y]")
    S.set(71, G - 1, 92, M + "spruce_log[axis=y]")
    anker("vissen_plek", "vijver", 70, 93, "visplekje (borrelt): netvissen, garnaaltjes (op het water, vóór het steigertje)", dy=0)
    anker("vissen_steigertje", "vijver", 70, 92, "waar je staat om te vissen")
    # the cooking spot by the path: a little stone hearth with a lit campfire and a cauldron
    for x in (62, 63, 64):
        S.set(x, G, 86, M + "cobblestone")
    S.set(63, G + 1, 86, M + "campfire[facing=south,lit=true,signal_fire=false,waterlogged=false]")
    S.set(62, G + 1, 86, M + "cobblestone_wall")
    S.set(64, G + 1, 86, M + "cobblestone_wall")
    S.set(65, G + 1, 85, M + "cauldron")
    S.set(61, G + 1, 85, M + "barrel[facing=up,open=false]")
    anker("koken_vuur", "vijver", 63, 86, "kookvuur (brandt): garnaaltjes bakken (Koken)")
    bankje(S, 76, 99, "north", 2)
    S.set(79, G + 1, 98, M + "barrel[facing=up,open=false]")


def mijn(S):
    """5: the little mine: a rocky patch with copper and tin rocks, a mine entrance in a mound, a forge (oven + anvil)."""
    # rocky ground
    for x in range(36, 60):
        for z in range(88, 101):
            if land(x, z) and not strand(x, z) and S.get(x, G, z) == P["gras"] and R.random() < 0.75:
                S.set(x, G, z, R.choice([M + "stone", M + "andesite", M + "gravel", P["grof"], M + "cobblestone"]))
    # the mine entrance: a mound of stone with a timber frame (decor, 2 deep)
    for x in range(38, 46):
        for z in range(95, 102):
            hgt = 3 - int(math.hypot(x - 41.5, (z - 99) * 1.3) / 1.6)
            for y in range(G + 1, G + 1 + max(0, hgt)):
                S.set(x, y, z, R.choice([M + "stone", M + "tuff", M + "granite", M + "stone"]))
    for y in range(G + 1, G + 3):
        S.set(41, y, 96, "minecraft:air")
        S.set(42, y, 96, "minecraft:air")
        S.set(41, y, 97, "minecraft:air")
        S.set(42, y, 97, "minecraft:air")
    for x in (40, 43):
        S.fill(x, G + 1, 96, x, G + 2, 96, M + "spruce_log[axis=y]")
    S.fill(40, G + 3, 96, 43, G + 3, 96, M + "spruce_log[axis=x]")
    S.set(41, G + 1, 98, M + "rail[shape=north_south,waterlogged=false]")
    S.set(42, G + 1, 98, M + "lantern[hanging=false,waterlogged=false]")
    anker("mijn_gangetje", "mijn", 41, 95, "ingang mijngangetje (decor; later eventueel een binnenkant)")
    # the rocks: copper (orange) and tin (grey), small boulders of 1 block on a stone base
    stenen = [("koper", 47, 91, M + "copper_ore"), ("koper", 51, 93, M + "copper_ore"),
              ("tin", 49, 96, M + "tuff"), ("tin", 54, 92, M + "tuff"), ("koper", 56, 96, M + "copper_ore")]
    for i, (soort, x, z, blok) in enumerate(stenen):
        S.set(x, G, z, M + "stone")
        S.set(x, G + 1, z, blok)
        anker(f"mijn_{soort}_{i + 1}", "mijn", x, z, f"{soort}steen (Mijnbouw lv 1); nu een blok-prop, vervang door de echte steen")
    # the forge: an open lean-to north of the path with the oven and the anvil
    afdak(S, 48, 74, 58, 80, dak="dak_donker", h=4, nok="x", voor="east")
    vloer(S, 48, 74, 58, 80, lambda x, z: M + "stone_bricks" if (x + z) % 3 else M + "cobblestone")
    S.set(50, G + 1, 76, M + "blast_furnace[facing=south,lit=true]")
    S.set(51, G + 1, 76, M + "furnace[facing=south,lit=false]")
    S.set(50, G + 2, 76, M + "bricks")
    S.fill(50, G + 3, 76, 50, G + 8, 76, M + "bricks")
    S.set(55, G + 1, 77, M + "anvil[facing=east]")
    S.set(57, G + 1, 75, M + "barrel[facing=up,open=false]")
    S.set(53, G + 1, 75, M + "cauldron")
    S.set(57, G + 1, 79, M + "smithing_table")
    anker("smeden_oven", "mijn", 50, 76, "oven: koper + tin -> brons (Smeden)", dy=1)
    anker("smeden_aambeeld", "mijn", 55, 77, "aambeeld: bronzen dolk smeden (Smeden)", dy=1)


def werkplaats(S):
    """6: Priegel's workshop (Ambacht + Pijlmaken): an open shed with a workbench, a potter's wheel, a fletching table."""
    afdak(S, 22, 66, 30, 76, dak="dak_bruin", h=4, nok="z", voor="east")
    vloer(S, 22, 66, 30, 76, lambda x, z: M + "spruce_planks")
    S.set(24, G + 1, 68, M + "crafting_table")
    S.set(27, G + 1, 68, M + "fletching_table")
    S.set(24, G + 1, 72, M + "stonecutter[facing=east]")
    S.set(24, G + 1, 74, M + "clay")
    S.set(23, G + 1, 74, M + "decorated_pot[cracked=false,facing=east,waterlogged=false]")
    S.set(28, G + 1, 74, M + "loom[facing=west]")
    S.set(23, G + 1, 69, M + "barrel[facing=up,open=false]")
    S.set(23, G + 1, 70, M + "hay_block[axis=y]")
    anker("ambacht_werkbank", "werkplaats", 24, 68, "werkbank: leer/klei (Ambacht)")
    anker("ambacht_pottenbak", "werkplaats", 24, 72, "pottenbakkersschijf (prop = steenzaag): eerste potje (Ambacht)")
    anker("pijlmaken_tafel", "werkplaats", 27, 68, "pijlmakerstafel: pijlschachten snijden, veertjes erop (Pijlmaken)")
    lantaarn(S, 31, 77)


def oefenveld(S):
    """7: Stoerpoot's training field (melee): fenced, straw dummies (no guhs!), a weapon rack."""
    B.hek(S, 38, 48, 54, 61, G + 1, poort=(46, 61, "south"))
    vloer(S, 39, 49, 53, 60, lambda x, z: R.choice([P["grof"], P["pad"], P["grind"], P["grof"]]))
    for i, (px, pz) in enumerate(((42, 52), (46, 52), (50, 52), (42, 56), (50, 56))):
        S.set(px, G + 1, pz, M + "spruce_fence")
        S.set(px, G + 2, pz, M + "hay_block[axis=y]")
        S.set(px, G + 3, pz, M + "target")
        anker(f"oefenveld_pop_{i + 1}", "oefenveld", px, pz, "strooien oefenpop: aanvalsstijlen oefenen (melee)")
    S.fill(52, G + 1, 59, 53, G + 1, 59, M + "spruce_slab[type=top,waterlogged=false]")
    S.set(39, G + 1, 49, M + "barrel[facing=up,open=false]")
    S.set(40, G + 1, 49, M + "grindstone[face=floor,facing=south]")


def schietbaan(S):
    """8: the shooting range (Boogschieten): a stand at the south, targets on hay to the north."""
    vloer(S, 58, 46, 68, 61, lambda x, z: P["gras"])
    for x in range(58, 69):
        for z in (46,):
            S.set(x, G + 1, z, M + "spruce_fence")
    for z in range(46, 61):
        S.set(58, G + 1, z, M + "spruce_fence")
        S.set(68, G + 1, z, M + "spruce_fence")
    for i, x in enumerate((60, 63, 66)):
        S.set(x, G + 1, 48, M + "hay_block[axis=y]")
        S.set(x, G + 2, 48, M + "target")
        anker(f"schietbaan_doel_{i + 1}", "schietbaan", x, 48, "schietschijf (Boogschieten)")
    # the stand: a spruce slab platform, a counter
    for x in range(59, 68):
        S.set(x, G, 58, M + "spruce_planks")
    S.set(59, G + 1, 59, M + "barrel[facing=up,open=false]")
    S.set(67, G + 1, 59, M + "barrel[facing=up,open=false]")
    anker("schietbaan_stand", "schietbaan", 63, 58, "schuttersplek: van hier schiet je op de schijven")


def toverkring(S):
    """9: the magic circle (Magie): a ring of stone slabs, a lectern with a spell book, a straw dummy with a pointy hat."""
    cx, cz = 84, 53
    for x in range(cx - 6, cx + 7):
        for z in range(cz - 6, cz + 7):
            d = math.hypot(x - cx, z - cz)
            if 5.0 <= d < 6.0:
                S.set(x, G, z, M + "polished_andesite")
            elif d < 5.0:
                S.set(x, G, z, M + "moss_block" if R.random() < 0.3 else P["gras"])
    for a in range(0, 360, 60):
        x = cx + int(round(5.5 * math.cos(math.radians(a))))
        z = cz + int(round(5.5 * math.sin(math.radians(a))))
        if z < cz + 4:
            S.set(x, G + 1, z, M + "stone_brick_wall")
            S.set(x, G + 2, z, M + "amethyst_cluster[facing=up,waterlogged=false]")
    S.set(cx, G + 1, cz - 3, M + "spruce_fence")
    S.set(cx, G + 2, cz - 3, M + "hay_block[axis=y]")
    S.set(cx, G + 3, cz - 3, M + "purple_wool")
    S.set(cx - 2, G + 1, cz + 1, M + "lectern[facing=south,has_book=true,powered=false]")
    anker("magie_pop", "toverkring", cx, cz - 3, "oefenpop voor spreuken (Magie)")
    anker("magie_boek", "toverkring", cx - 2, cz + 1, "spreukenboek op de lessenaar: eerste spreuk (Magie)")


def rattenhok(S):
    """10: the rat pen: a low cobblestone-walled pen with a shed; rats come from the combat agent."""
    x1, z1, x2, z2 = 96, 47, 110, 60
    vloer(S, x1, z1, x2, z2, lambda x, z: R.choice([P["grof"], M + "dirt", P["grof"], M + "gravel"]))
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if x in (x1, x2) or z in (z1, z2):
                S.set(x, G + 1, z, M + "cobblestone_wall" if R.random() < 0.7 else M + "mossy_cobblestone_wall")
    S.set(103, G + 1, z2, f"{M}spruce_fence_gate[facing=south,in_wall=true,open=true,powered=false]")
    # a small shed in the corner + cheese crumbs (hay) + a barrel
    S.fill(106, G + 1, 48, 109, G + 2, 50, M + "spruce_planks")
    S.fill(106, G + 1, 49, 108, G + 2, 49, "minecraft:air")
    S.fill(105, G + 3, 47, 110, G + 3, 51, M + "spruce_slab[type=bottom,waterlogged=false]", roof=True)
    S.set(99, G + 1, 50, M + "hay_block[axis=y]")
    S.set(100, G + 1, 48, M + "barrel[facing=up,open=false]")
    S.set(98, G + 1, 55, M + "cauldron")
    anker("rattenhok_midden", "rattenhok", 103, 54, "rattenhok: 3-4 kelderratten (straal 5), monster van de gevecht-agent")


def kapel(S):
    """11: the little chapel (Gebed): stone, open at the front, an altar with candles; a bell turret."""
    x1, z1, x2, z2 = 114, 46, 126, 58
    vloer(S, x1, z1, x2, z2, lambda x, z: P["kerksteen2"] if (x + z) % 2 else P["kerksteen"])
    y = G + 1
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if x in (x1, x2) or z == z1:
                for yy in range(y, y + 5):
                    S.set(x, yy, z, P["kerksteen"] if R.random() < 0.8 else M + "mossy_stone_bricks")
    # windows with guh stained glass
    for z in (50, 54):
        S.fill(x1, y + 1, z, x1, y + 3, z, P["guhraam"])
        S.fill(x2, y + 1, z, x2, y + 3, z, P["guhraam"])
    # front: two pillars and an arch beam, the rest open
    for x in (x1, x2):
        S.fill(x, y, z2, x, y + 4, z2, P["kerksteen"])
    S.fill(x1, y + 4, z2, x2, y + 4, z2, M + "stone_bricks")
    B.zadeldak(S, x1, z1, x2, z2, y + 5, "dak_lei", "z", voor="south", gevel=P["kerksteen"], oren=True)
    # the altar at the back
    S.fill(119, y, 48, 121, y, 48, M + "polished_deepslate")
    S.set(119, y + 1, 48, M + "pink_candle[candles=3,lit=true,waterlogged=false]")
    S.set(121, y + 1, 48, M + "white_candle[candles=2,lit=true,waterlogged=false]")
    S.set(120, y + 1, 48, M + "white_carpet")
    S.set(120, y + 2, 47, P["gezicht_steen"] + "[facing=south,stemming=0]")
    for z in (52, 54, 56):
        S.set(116, y, z, st(M + "spruce_stairs", "north"))
        S.set(117, y, z, st(M + "spruce_stairs", "north"))
        S.set(123, y, z, st(M + "spruce_stairs", "north"))
        S.set(124, y, z, st(M + "spruce_stairs", "north"))
    anker("gebed_altaar", "kapel", 120, 48, "altaar: gebed bijvullen / botjes offeren (Gebed)")
    anker("gebed_graf", "kapel", 112, 60, "plekje om botjes te begraven (vrije grond naast de kapel)")
    # a small graveyard plot west of the chapel with two little stones
    for (x, z) in ((110, 50), (110, 53)):
        S.set(x, G + 1, z, M + "mossy_cobblestone_wall")
        S.set(x, G, z + 1, P["grof"])


def runen(S):
    """12: the rune stone (Runenmaken): a ring of low walls around a lodestone with an amethyst crystal, a pile of blank stones."""
    cx, cz = 132, 44
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            d = math.hypot(x - cx, z - cz)
            if d < 4.5:
                S.set(x, G, z, M + "mossy_stone_bricks" if d >= 3.5 else (M + "chiseled_stone_bricks" if d < 1 else M + "stone_bricks"))
    for (dx, dz) in ((-3, -3), (3, -3), (3, 3), (-3, 3), (0, -4), (4, 0)):
        S.set(cx + dx, G + 1, cz + dz, M + "mossy_stone_brick_wall")
    S.set(cx, G + 1, cz, M + "lodestone")
    S.set(cx, G + 2, cz, M + "amethyst_cluster[facing=up,waterlogged=false]")
    S.set(cx + 2, G + 1, cz + 2, M + "cobblestone_slab[type=bottom,waterlogged=false]")
    S.set(cx - 2, G + 1, cz - 2, M + "smooth_stone_slab[type=bottom,waterlogged=false]")
    anker("runen_altaar", "runen", cx, cz, "rune-altaartje: pluisstenen -> eerste runen (Runenmaken)")
    anker("runen_steenhoop", "runen", cx + 2, cz + 2, "hoopje blanco runensteen (om op te rapen)")


def parcours(S):
    """13: the little agility course (Behendigheid), only half steps: slab up, a balance beam, slab down, stepping stones over a
    ditch, a slab zigzag, the finish flag."""
    # ground
    vloer(S, 100, 20, 124, 31, lambda x, z: P["gras"])
    # 1: up on a slab, a beam of stripped logs (full blocks: top 1.0 above the grass), down on a slab
    S.set(121, G + 1, 29, sl(M + "spruce_slab"))
    for x in range(115, 121):
        S.set(x, G + 1, 29, M + "stripped_spruce_log[axis=x]")
    S.set(114, G + 1, 29, sl(M + "spruce_slab"))
    for x in range(115, 121):
        S.set(x, G + 1, 28, M + "spruce_fence")
        S.set(x, G + 1, 30, M + "spruce_fence")
    # 2: a ditch (water 1 deep) with stepping slabs at grass height
    for x in range(107, 111):
        for z in range(22, 32):
            S.set(x, G, z, M + "water")
            S.set(x, G - 1, z, M + "sand")
    for x in range(107, 111):
        S.set(x, G, 28, sl(M + "spruce_slab", "top") if x % 2 else M + "spruce_planks")
    # 3: a slab zigzag (up half, along, down half)
    for (x, z) in ((105, 28), (104, 27), (104, 26), (103, 25), (103, 24)):
        S.set(x, G + 1, z, sl(M + "oak_slab"))
    S.set(102, G + 1, 23, sl(M + "oak_slab"))
    # the finish: a flag
    S.fill(101, G + 1, 21, 101, G + 4, 21, M + "spruce_fence")
    S.set(101, G + 4, 22, M + "pink_wool")
    S.set(101, G + 3, 22, M + "pink_wool")
    S.set(122, G + 1, 31, M + "hay_block[axis=y]")
    anker("parcours_start", "parcours", 122, 29, "start: op het plankje stappen (Behendigheid)")
    anker("parcours_balk", "parcours", 117, 29, "evenwichtsbalk", dy=2)
    anker("parcours_stapstenen", "parcours", 108, 28, "stapstenen over de sloot")
    anker("parcours_zigzag", "parcours", 104, 26, "zigzag van platen", dy=2)
    anker("parcours_eind", "parcours", 102, 22, "finish bij het vlaggetje (ronde klaar = XP)")


def moestuin(S):
    """14: the vegetable garden (Landbouw) with a herb bed (Kruidenkunde)."""
    x1, z1, x2, z2 = 82, 20, 96, 31
    B.hek(S, x1, z1, x2, z2, G + 1, poort=(89, z2, "south"))
    for x in range(x1 + 1, x2):
        for z in range(z1 + 1, z2):
            S.set(x, G, z, P["pad"])
    gewassen = [M + "wheat[age=5]", M + "carrots[age=7]", M + "potatoes[age=6]", M + "beetroots[age=3]"]
    for i, bx in enumerate((84, 87)):
        for x in range(bx, bx + 2):
            for z in range(z1 + 2, z1 + 6):
                S.set(x, G, z, M + "farmland[moisture=7]")
                S.set(x, G + 1, z, gewassen[i])
        anker(f"landbouw_vak_{i + 1}", "moestuin", bx, z1 + 3, "moestuinvakje: zaaien, wieden, oogsten (Landbouw)")
    # a water channel between the beds
    for z in range(z1 + 2, z1 + 6):
        S.set(86, G, z, M + "water")
    # the herb bed
    for x in range(91, 95):
        for z in range(z1 + 2, z1 + 6):
            S.set(x, G, z, M + "rooted_dirt" if (x + z) % 2 else M + "podzol[snowy=false]")
            S.set(x, G + 1, z, R.choice([M + "fern", M + "allium", M + "azure_bluet", M + "lily_of_the_valley"]))
    anker("kruiden_bed", "moestuin", 92, z1 + 3, "kruidenbedje: kruiden plukken en schoonmaken (Kruidenkunde)")
    S.set(x1 + 1, G + 1, z2 - 1, M + "composter[level=4]")
    S.set(x2 - 1, G + 1, z2 - 1, M + "barrel[facing=up,open=false]")
    # a scarecrow (straw)
    S.set(85, G + 1, 28, M + "spruce_fence")
    S.set(85, G + 2, 28, M + "hay_block[axis=y]")
    S.set(85, G + 3, 28, M + "carved_pumpkin[facing=south]")
    anker("kruiden_tafel", "moestuin", x2 - 1, z2 - 1, "tonnetje/tafel: kruiden mengen tot een drankje (Kruidenkunde)")


def kraampje(S):
    """15: Achterdocht's practice stall (Dieverij: never from guhs, only from stalls, chests and shady Mikas)."""
    kx, kz = 73, 27
    for x in range(kx - 2, kx + 3):
        for z in (kz - 1, kz):
            S.set(x, G + 4, z, M + ("pink_wool" if (x + z) % 2 == 0 else "white_wool"), roof=True)
    for (x, z) in ((kx - 2, kz - 1), (kx + 2, kz - 1), (kx - 2, kz + 1), (kx + 2, kz + 1)):
        S.fill(x, G + 1, z, x, G + 3, z, M + "spruce_fence")
    for x in range(kx - 1, kx + 2):
        S.set(x, G + 1, kz + 1, M + "spruce_slab[type=top,waterlogged=false]")
    S.set(kx - 1, G + 2, kz + 1, M + "cake[bites=2]")
    S.set(kx + 1, G + 2, kz + 1, M + "decorated_pot[cracked=false,facing=south,waterlogged=false]")
    S.set(kx, G + 1, kz - 1, M + "barrel[facing=up,open=false]")
    S.set(kx + 3, G + 1, kz - 1, M + "chest[facing=south,type=single,waterlogged=false]")
    anker("dieverij_kraam", "kraampje", kx, kz + 1, "oefenkraampje: taartje stelen (Dieverij)")
    anker("dieverij_kist", "kraampje", kx + 3, kz - 1, "oefenkistje: openpeuteren (Dieverij)")


def strikken(S):
    """16: the snare meadow (Jagen): tall grass, bushes, a burrow, two snare spots."""
    for x in range(54, 68):
        for z in range(20, 32):
            if S.get(x, G, z) == P["gras"] and S.is_air(x, G + 1, z) and R.random() < 0.35:
                S.set(x, G + 1, z, R.choice([M + "short_grass", M + "fern", M + "short_grass", M + "dandelion"]))
    for (x, z) in ((56, 22), (57, 22), (65, 24), (60, 21)):
        S.set(x, G + 1, z, M + "oak_leaves[distance=7,persistent=true,waterlogged=false]")
    # a burrow: coarse dirt with a hole and two mushrooms
    S.set(61, G, 25, M + "coarse_dirt")
    S.set(62, G, 25, M + "coarse_dirt")
    S.set(61, G, 26, M + "rooted_dirt")
    S.set(62, G + 1, 26, M + "brown_mushroom")
    for i, (x, z) in enumerate(((58, 27), (64, 28))):
        S.set(x, G + 1, z, "minecraft:air")
        S.set(x, G, z, P["grof"])
        anker(f"jagen_strik_{i + 1}", "strikken", x, z, "strikplekje: strik zetten voor een konijn/fazant (Jagen)")
    anker("jagen_hol", "strikken", 61, 25, "konijnenhol (waar de prooi vandaan komt)")


def bank(S):
    """17: the little bank (Juffrouw Kluis): a stone house with a pink roof, an open counter with the bank chest."""
    x1, z1, x2, z2 = 42, 20, 52, 28
    S.fill(x1, G, z1, x2, G, z2, M + "stone_bricks")
    y = G + 1
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if x in (x1, x2) or z in (z1, z2):
                for yy in range(y, y + 5):
                    S.set(x, yy, z, M + "stone_bricks" if R.random() < 0.85 else M + "cracked_stone_bricks")
    S.fill(x1 + 1, y, z1 + 1, x2 - 1, y + 4, z2 - 1, "minecraft:air")
    B.zadeldak(S, x1, z1, x2, z2, y + 5, "dak_roze", "x", voor="east", gevel=M + "stone_bricks", oren=True)
    # the counter: an opening in the south wall with the bank chest behind bars
    S.fill(45, y, z2, 49, y + 2, z2, "minecraft:air")
    S.fill(45, y, z2, 49, y, z2, M + "polished_andesite_slab[type=top,waterlogged=false]")
    S.fill(45, y + 2, z2, 49, y + 2, z2, M + "iron_bars")
    S.set(47, y + 1, z2 - 1, M + "chest[facing=south,type=single,waterlogged=false]")
    S.set(47, y + 3, z2, P["gezicht_steen"] + "[facing=south,stemming=0]")
    for x in range(44, 51):
        S.set(x, G, z2 + 1, M + "polished_andesite")
    anker("bank_loket", "bank", 47, z2 + 1, "bankloket: hier sta je om te bankieren")
    anker("bank_kist", "bank", 47, z2 - 1, "bankkist achter het loket (Bankieren: storten/opnemen)")
    lantaarn(S, 43, 30)


def bouwkavel(S):
    """18: the building plot: an empty fenced plot with a sign post and a pile of planks ("komt later")."""
    x1, z1, x2, z2 = 44, 40, 56, 47
    B.hek(S, x1, z1, x2, z2, G + 1, poort=None)
    S.set(50, G + 1, z1, f"{M}spruce_fence_gate[facing=north,in_wall=false,open=false,powered=false]")
    for x in range(x1 + 1, x2):
        for z in range(z1 + 1, z2):
            S.set(x, G, z, P["grof"] if R.random() < 0.5 else M + "dirt")
    S.fill(46, G + 1, 42, 48, G + 1, 43, M + "oak_planks")
    S.set(47, G + 2, 42, M + "spruce_slab[type=bottom,waterlogged=false]")
    S.set(53, G + 1, 44, M + "scaffolding[bottom=false,distance=0,waterlogged=false]")
    S.set(53, G + 2, 44, M + "scaffolding[bottom=false,distance=0,waterlogged=false]")
    anker("bouwen_kavel", "bouwen", 50, 40, "poortje van het lege kavel: Bouwen komt later (grijs skill-icoon)")


def steiger(S):
    """19: the jetty on the north shore with the little boat (pink sail) to Knabbelstede."""
    sx = 39
    for z in range(6, 22):
        for x in (sx - 1, sx, sx + 1):
            if not land(x, z) or z >= 18:
                S.set(x, G, z, M + "spruce_planks" if z % 4 else M + "stripped_spruce_log[axis=x]")
                for y in range(G + 1, G + 3):
                    if S.get(x, y, z) != "minecraft:air" and "planks" not in S.get(x, y, z):
                        S.set(x, y, z, "minecraft:air")
        if z % 4 == 0 and not land(sx, z):
            for x in (sx - 1, sx + 1):
                S.fill(x, 1, z, x, G - 1, z, M + "spruce_log[axis=y]")
    S.set(sx + 1, G + 1, 7, M + "lantern[hanging=false,waterlogged=false]")
    S.set(sx - 1, G + 1, 7, M + "lantern[hanging=false,waterlogged=false]")
    # the boat: a spruce hull in the water west of the jetty, a mast with a pink sail
    bxo, bzo = 35, 7
    for z in range(bzo, bzo + 7):
        w = 1 if z in (bzo, bzo + 6) else 2
        for x in range(bxo - w + 1, bxo + w):
            S.set(x, WAT, z, M + "spruce_planks")
        S.set(bxo - w, WAT + 1, z, M + "spruce_slab[type=bottom,waterlogged=false]")
        S.set(bxo + w, WAT + 1, z, M + "spruce_slab[type=bottom,waterlogged=false]")
    S.fill(bxo, WAT + 1, bzo + 3, bxo, WAT + 5, bzo + 3, M + "spruce_fence")
    S.fill(bxo - 1, WAT + 3, bzo + 3, bxo + 1, WAT + 5, bzo + 3, M + "pink_wool")
    S.set(bxo, WAT + 6, bzo + 3, M + "white_wool")
    S.set(bxo, WAT + 1, bzo + 1, M + "barrel[facing=up,open=false]")
    anker("steiger_boot", "steiger", bxo, bzo + 3, "het bootje (Instappen -> Knabbelstede)", dy=0)
    anker("steiger_eind", "steiger", sx, 9, "einde van de steiger: hier stap je in")


BOOT = (33, 4, 7, 37, 11, 13)       # the boat's box (x1, y1, z1, x2, y2, z2), for "Instappen"


def paden(S):
    """The main route: start -> west along the south row -> north -> east along the middle row -> north -> west along the north
    row -> the jetty. 3 wide, a dirt path with coarse edges."""
    pad(S, [(107, 87), (80, 87), (60, 87), (33, 87), (33, 64)], 3.0)
    pad(S, [(33, 64), (60, 64), (90, 64), (128, 64), (128, 34)], 3.0)
    pad(S, [(128, 34), (100, 34), (70, 34), (39, 34), (39, 22)], 3.0)
    # side spurs to stations
    pad(S, [(70, 87), (70, 89)], 2.0)            # the pond jetty
    pad(S, [(96, 87), (96, 89)], 2.0)            # the fire spot
    pad(S, [(53, 86), (53, 81)], 2.0)            # the forge
    pad(S, [(33, 71), (31, 71)], 2.0)            # the workshop
    pad(S, [(46, 64), (46, 62)], 2.0)            # the training field gate
    pad(S, [(103, 64), (103, 61)], 2.0)          # the rat pen gate
    pad(S, [(120, 64), (120, 59)], 2.0)          # the chapel
    pad(S, [(128, 44), (131, 44)], 2.0)          # the rune stone
    pad(S, [(89, 34), (89, 32)], 2.0)            # the garden gate
    pad(S, [(73, 34), (73, 30)], 2.0)            # the stall
    pad(S, [(47, 34), (47, 30)], 2.0)            # the bank counter
    pad(S, [(116, 34), (122, 30)], 2.0)          # the course start


def deco(S):
    """Lanterns along the route, a few trees that are only decoration (no: every tree is a GsBoom), flowers, guh accents."""
    for (x, z) in ((80, 85), (60, 85), (35, 80), (35, 66), (70, 62), (95, 62), (126, 52), (110, 36), (80, 36), (56, 36), (41, 24)):
        if S.is_air(x, G + 1, z) and S.get(x, G, z) == P["gras"]:
            lantaarn(S, x, z)
    strooi(S, 14, 14, 146, 106, 0.035, [M + "short_grass", M + "short_grass", P["roze_bloem"], M + "dandelion", M + "poppy"])
    # a few extra trees around the edge (choppable GsBoom too)
    for (x, z) in ((26, 56), (24, 84), (136, 62), (140, 76), (114, 102), (60, 106), (100, 18), (70, 16)):
        if land(x, z) and not strand(x, z):
            S.bomen.append(("BOOM", x, G + 1, z))


def bouw():
    S = V.Scene(NX, NY, NZ)
    terrein(S)
    paden(S)
    schooltje(S)
    bosje(S)
    vijver(S)
    mijn(S)
    werkplaats(S)
    oefenveld(S)
    schietbaan(S)
    toverkring(S)
    rattenhok(S)
    kapel(S)
    runen(S)
    parcours(S)
    moestuin(S)
    kraampje(S)
    strikken(S)
    bank(S)
    bouwkavel(S)
    steiger(S)
    deco(S)
    # nothing may stand on a trunk position or a guide's tile
    for (_, x, y, z) in S.bomen:
        for yy in range(y, y + 7):
            S.set(x, yy, z, "minecraft:air")
        if S.get(x, G, z) != P["gras"]:
            S.set(x, G, z, P["gras"])
    for (_, _, x, z, _) in GIDSEN:
        S.set(x, G + 1, z, "minecraft:air")
        S.set(x, G + 2, z, "minecraft:air")
    return S
