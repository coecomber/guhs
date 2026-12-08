"""
Zone 11 Het Keizerrijk, the contract slice (z11-contract): the texts of the SHARED tables (zone gate, travel map, areas, walls and gates,
book page title, craft page) and the PROVISIONAL places, areas and walls of the zone as data:
src/main/resources/data/guhs/vadsrijk/zone11/plekken/contract.json (read by Java zone11/wereld/Z11WereldPlekken).
Dutch; en_us gets the same Dutch. Every slice has its own module for its own texts (vadsrijk_zone11_<slice>.py, empty until it starts).
FROZEN: only the integrator changes this file (guhs_vw_tools/Z11_CONTRACT.md).

Places, areas and walls are data, not code: a later source overrides by id (Z11WereldPlekken.BRONNEN: contract, land, land1, land2, land3,
land4, verhaal, raid, finale; one json each under data/guhs/vadsrijk/zone11/plekken/<bron>.json, same format). The numbers here come from
VERHAAL11 2, BOUWPLAN11 1-3 and renders-keizerrijk/RENDERS_KEIZERRIJK.md (variant B/B): the middle of the Schaal (6380, -3640), walls on
radius 620 / 440 / 290 / 150, ground y by ring (I 92, II 100, III terraces 104-126, IV steps 128-150). Spots marked * in VERHAAL11 are
GUESSED: the land slices write their own file with the real spots.

Standalone (from the project root): python tools/features/vadsrijk_zone11_contract.py
"""
import json
import math
import os
import re

RES = os.path.join("src", "main", "resources")
PLEKKEN_JSON = os.path.join(RES, "data", "guhs", "vadsrijk", "zone11", "plekken", "contract.json")
JAVA_VORM = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "indeling", "VastelandVorm.java")

MX, MZ = 6380, -3640                      # the middle of De Lege Schaal
VAK = (5440, -4032, 6847, -2497)          # zone 11's tiles (tx 85..106, tz -63..-40)
Z10 = (4672, -3712, 5823, -2113)          # zone 10's tiles (overlap tx 85..90: there only the Keizerrijk itself is zone 11)
MUUR = {1: 620, 2: 440, 3: 290, 4: 152}


def straal(x, z):
    return math.hypot(x - MX, z - MZ)


def grond(x, z):
    """The ground y by ring (BOUWPLAN11 1.2; provisional)."""
    r = straal(x, z)
    if r > 620:
        return 92
    if r > 440:
        return 100
    if r > 290:
        return 104 + round((440 - r) / 150 * 22)
    if r > 150:
        return 128 + round((290 - r) / 140 * 22)
    return 150


def _keizer():
    try:
        s = open(JAVA_VORM, encoding="utf-8").read()
    except OSError:
        return None
    kx = [int(v) for v in re.search(r"int\[\] KX = \{([-\d, ]+)\}", s).group(1).split(",")]
    kz = [int(v) for v in re.search(r"int\[\] KZ = \{([-\d, ]+)\}", s).group(1).split(",")]
    return kx, kz


KEIZER = _keizer()


def in_keizer(x, z):
    kx, kz = KEIZER
    inn, j = False, len(kx) - 1
    for i in range(len(kx)):
        if (kz[i] > z) != (kz[j] > z) and x < (kx[j] - kx[i]) * (z - kz[i]) / (kz[j] - kz[i]) + kx[i]:
            inn = not inn
        j = i
    return inn


def zone11(x, z):
    """VadsrijkZones.zoneVan == Z11 (mirror)."""
    in_vak = VAK[0] <= x <= VAK[2] and VAK[1] <= z <= VAK[3]
    in_z10 = Z10[0] <= x <= Z10[2] and Z10[1] <= z <= Z10[3]
    return in_vak and (not in_z10 or KEIZER is None or in_keizer(x, z))


def radiaal(x, z, d):
    """The spot d blocks further from the Schaal than (x, z) (negative: closer)."""
    r = straal(x, z)
    return round(x + (x - MX) / r * d), round(z + (z - MZ) / r * d)


# ---------------------------------------------------------------------------------------------------- places (anchors), all provisional
P = {}
# on zone 10's side of the line (VastelandVorm.inKeizer leaves them out; Z11Ids.RAND): zone 10's land slice built them
RAND = {"zone11_uitmond", "zone11_kaarskelder", "zone11_kampvuur_kaarskelder", "zone11_terugportaal_kaarskelder", "zone11_grenspoort_buiten",
        "zone11_poortvuur", "zone11_kampvuur_poortvuur", "zone11_rietkop"}


def p(id_, x, z, y=None, dy=0):
    assert id_.startswith("zone11_") and id_ not in P, id_
    P[id_] = [x, (grond(x, z) if y is None else y) + dy, z]


# ring I: De Bezette Dorpen (VERHAAL11 2; the villages are guesses *)
p("zone11_uitmond", 5736, -2649, 65)                         # = zone10_uitmond (land.json)
p("zone11_kaarskelder", 5752, -2706, 89)                     # = zone10_kaarsvet_kelder (land.json)
p("zone11_kampvuur_kaarskelder", 5754, -2708, 89)
p("zone11_terugportaal_kaarskelder", 5748, -2710, 89)
p("zone11_rietkop", 5744, -2655, 96)
p("zone11_grenspoort_buiten", 5691, -2914, 90)                # = zone10_poortplein_buiten (land.json)
p("zone11_poortvuur", 5700, -2908, 90)
p("zone11_kampvuur_poortvuur", 5702, -2906, 90)
DORPEN = {"zuchtdorp": (5935, -3010), "grauwbroek": (6060, -2760), "stilleveen": (6330, -2840), "mageroord": (6610, -2900),
          "holle_hoeve": (5835, -3290), "kruimelkuil": (6240, -2620)}
for d, (x, z) in DORPEN.items():
    p("zone11_" + d, x, z)
    p("zone11_kelder_" + d, x + 14, z + 9)                    # the hidden cellar with the chalk flame (hq01, r1_1)
    p("zone11_dorpspomp_" + d, x + 3, z - 3)
P["zone11_kruimelkuil"][1] = 86                               # (in a hollow by the river)
p("zone11_kampvuur_zuchtdorp", 5939, -3006)
p("zone11_kampvuur_stilleveen", 6334, -2836)
p("zone11_huisje_moos", 5955, -3016)                         # the third house, the door with the dent (hq02)
p("zone11_schat_pomp", 5938, -3013)
p("zone11_watertoren", 6342, -2852, dy=24)
p("zone11_kudde", 6150, -2930)
p("zone11_restgrauw_1", 5990, -2860)
# Muur 1 with De Ringvingerpoort
p("zone11_poort1", 5918, -3224, 98)
p("zone11_muur1", 5918, -3224, 120)
# ring II: De Pompgordel
p("zone11_lekke_buis", 5880, -3570)
p("zone11_kampvuur_lekke_buis", 5883, -3568)
p("zone11_terugportaal_lekke_buis", 5876, -3574)
p("zone11_grote_pomp", 5985, -3335)
p("zone11_pomp_zuid", 6255, -3135)
p("zone11_pomp_noord", 5905, -3650)
p("zone11_pomp_oost", 6705, -3215)
p("zone11_kampvuur_pomp_oost", 6708, -3212)
p("zone11_schoorsteen", 5909, -3654, dy=64)                   # the chimney of Pompstation Noord, 64 high (lookout + treasure)
p("zone11_schat_schoorsteen", 5910, -3655, dy=63)
p("zone11_stempelfabriek", 6080, -3180)
p("zone11_pluismolen", 6470, -3105)
p("zone11_kaasgasketels", 5925, -3480)
p("zone11_restgrauw_2", 6600, -3080)
for i, (x, z) in enumerate(((6000, -3420), (6640, -3260), (6230, -3150)), 1):
    p(f"zone11_moestuin_{i}", x, z)                           # the kitchen gardens of r2_4 (per player)
# Muur 2 with De Wijsvingerpoort
p("zone11_poort2", 6196, -3227, 100)
p("zone11_muur2", 6196, -3227, 126)
# ring III: Grauwhoven (terraces)
p("zone11_grauwhoven", *radiaal(6196, -3227, -18))           # just inside De Wijsvingerpoort: "loop de stad in"
p("zone11_kleurkelder", 6640, -3420)
p("zone11_kampvuur_kleurkelder", 6643, -3418)
p("zone11_terugportaal_kleurkelder", 6636, -3424)
p("zone11_loket", 6175, -3330)
p("zone11_stempelpaleis", 6015, -3640)
p("zone11_stempelkolos", 6015, -3634)
p("zone11_schat_dossier", 6020, -3645, dy=2)
p("zone11_paleisdak", 6015, -3640, dy=32)
p("zone11_wachtrijplein", 6390, -3265)
p("zone11_omroeptoren", 6105, -3480)
p("zone11_omroeptop", 6105, -3480, dy=100)
p("zone11_restgrauw_3", 6560, -3330)
# Muur 3 with De Lange-Vingerpoort
p("zone11_poort3", 6110, -3520, 128)
p("zone11_muur3", 6110, -3520, 160)
# ring IV: De Hongertrappen
p("zone11_hongertrappen", *radiaal(6110, -3520, -18))         # the foot of the stair, just inside De Lange-Vingerpoort
p("zone11_laatste_tree", 6235, -3765)
p("zone11_kampvuur_laatste_tree", 6238, -3762)
p("zone11_terugportaal_laatste_tree", 6231, -3768)
p("zone11_vingerwacht", 6215, -3455)
p("zone11_kazerne", 6265, -3515)
p("zone11_schat_grijphaak", 6265, -3510, dy=8)
p("zone11_trede900", 6200, -3600)
p("zone11_restgrauw_4", 6150, -3700)
for i in range(10):                                           # the ten overlopen with an empty offering bowl, foot to top
    a = math.radians(205 - i * 4)
    r = 280 - i * 13
    x, z = round(MX + r * math.cos(a)), round(MZ - r * math.sin(a))
    p(f"zone11_offerschaal_{i + 1}", x, z)
# Muur 4 = the burchtring, with De Duimpoort
p("zone11_poort4", 6280, -3529, 150)
p("zone11_muur4", 6280, -3529, 212)
p("zone11_laatste_trede", *radiaal(6280, -3529, 12))
p("zone11_duimtoren", 6269, -3539, 200)
p("zone11_poortkamer", *radiaal(6280, -3529, -12), y=150)
p("zone11_raid_ingang", *radiaal(6280, -3529, -16), y=150)
p("zone11_finale_ingang", *radiaal(6280, -3529, -20), y=150)
p("zone11_burcht", 6380, -3505, 146)
p("zone11_schaal", MX, MZ, 70)
p("zone11_troonbalkon", 6465, -3725, 182)
p("zone11_schat_troonkussen", 6467, -3727, 182)
p("zone11_kampvuur_schaalrand", 6460, -3720, 150)
for n in range(1, 5):                                          # the gates: the spot outside each (where the barrier puts you back)
    g = P[f"zone11_poort{n}"]
    x, z = radiaal(g[0], g[2], 12)
    p(f"zone11_poort{n}_buiten", x, z, y=g[1])
# the 28 Kinderbriefjes: seven per ring, provisional spots round the ring's camps and towns (the land slices move them)
BRIEF_RING = {1: [(5935, -3010), (6060, -2760), (6330, -2840), (6610, -2900), (5835, -3290), (6240, -2620), (6150, -2930)],
              2: [(5880, -3570), (6255, -3135), (5905, -3650), (6705, -3215), (6080, -3180), (6470, -3105), (5925, -3480)],
              3: [(6390, -3265), (6175, -3330), (6015, -3640), (6105, -3480), (6640, -3420), (6560, -3330), (6250, -3380)],
              4: [(6235, -3765), (6215, -3455), (6265, -3515), (6200, -3600), (6150, -3700), (6170, -3540), (6180, -3560)]}
for ring, l in BRIEF_RING.items():
    for i, (x, z) in enumerate(l):
        n = (ring - 1) * 7 + i + 1
        p(f"zone11_briefje_{n}", x + 6, z + 5)

# ---------------------------------------------------------------------------------------------------- areas (BOUWPLAN11 1.3, first hit wins)
G = []


def rond(id_, x, z, r, soort, lv, ring, y=None, biome="keizerrijk", keizer=False):
    lo, hi = y if y else (-2048, 4096)
    G.append(dict(id=id_, vorm="rond", cx=x, cz=z, straal=r, minY=lo, maxY=hi, soort=soort, lv=lv, ring=ring, biome=biome, keizer=keizer))


def band(id_, binnen, buiten, soort, lv, ring, biome="keizerrijk"):
    G.append(dict(id=id_, vorm="ring", cx=MX, cz=MZ, binnen=binnen, buiten=buiten, soort=soort, lv=lv, ring=ring, biome=biome, keizer=True))


def doos(id_, x1, z1, x2, z2, soort, lv, ring, y=None, biome="keizerrijk", keizer=True):
    lo, hi = y if y else (-2048, 4096)
    G.append(dict(id=id_, vorm="doos", x1=x1, z1=z1, x2=x2, z2=z2, minY=lo, maxY=hi, soort=soort, lv=lv, ring=ring, biome=biome, keizer=keizer))


def at(id_):
    return P[id_][0], P[id_][2]


# rest areas and the entrances (zone 10's side of the line; nothing spawns)
rond("zone11_kaarskelder", *at("zone11_kaarskelder"), 14, "rust", [92, 92], 1, (60, 110))
rond("zone11_uitmond", *at("zone11_uitmond"), 22, "rust", [92, 92], 1)
rond("zone11_poortvuur", *at("zone11_grenspoort_buiten"), 50, "rust", [92, 92], 1, (84, 140))
# small quest goals
rond("zone11_huisje_moos", *at("zone11_huisje_moos"), 6, "stad", [92, 92], 1)
rond("zone11_laatste_trede", *at("zone11_laatste_trede"), 6, "rust", [99, 99], 4)
rond("zone11_poortkamer", *at("zone11_poortkamer"), 14, "rust", [99, 99], 5)   # (before the gates: right behind De Duimpoort)
# the gates (rest: nothing spawns in a gate)
for n in range(1, 5):
    lv = {1: [94, 94], 2: [96, 96], 3: [98, 98], 4: [99, 99]}[n]
    rond(f"zone11_poort{n}", *at(f"zone11_poort{n}"), 14, "rust", lv, n + 1 if n < 4 else 5)
# ring I: the six villages (towns: only feeding goals there), the field boss, the Kammen
for d in DORPEN:
    rond("zone11_" + d, *at("zone11_" + d), 45, "stad", [92, 92], 1)
rond("zone11_kudde", *at("zone11_kudde"), 70, "baas", [93, 93], 1)
doos("zone11_kammen", 5440, -4032, 5870, -3380, "leeg", [92, 94], 1)
rond("zone11_restgrauw_1", *at("zone11_restgrauw_1"), 40, "wild", [92, 94], 1)
# ring II
rond("zone11_lekke_buis", *at("zone11_lekke_buis"), 20, "rust", [94, 94], 2)
rond("zone11_grote_pomp", *at("zone11_grote_pomp"), 40, "baas", [95, 95], 2)
rond("zone11_pluismolen", *at("zone11_pluismolen"), 30, "wild", [94, 96], 2)
rond("zone11_stempelfabriek", *at("zone11_stempelfabriek"), 30, "wild", [94, 96], 2)
rond("zone11_kaasgasketels", *at("zone11_kaasgasketels"), 25, "wild", [95, 95], 2)
rond("zone11_restgrauw_2", *at("zone11_restgrauw_2"), 35, "wild", [94, 96], 2)
# ring III
rond("zone11_kleurkelder", *at("zone11_kleurkelder"), 16, "rust", [96, 96], 3)
rond("zone11_loket", *at("zone11_loket"), 25, "rust", [97, 97], 3)
rond("zone11_stempelkolos", *at("zone11_stempelkolos"), 26, "baas", [97, 97], 3)
rond("zone11_stempelpaleis", *at("zone11_stempelpaleis"), 50, "wild", [97, 97], 3)
rond("zone11_wachtrijplein", *at("zone11_wachtrijplein"), 45, "stad", [96, 98], 3)
rond("zone11_omroeptoren", *at("zone11_omroeptoren"), 12, "rust", [98, 98], 3)
rond("zone11_restgrauw_3", *at("zone11_restgrauw_3"), 30, "wild", [96, 98], 3)
# ring IV
rond("zone11_laatste_tree", *at("zone11_laatste_tree"), 20, "rust", [98, 98], 4)
rond("zone11_vingerwacht", *at("zone11_vingerwacht"), 35, "baas", [98, 98], 4)
rond("zone11_kazerne", *at("zone11_kazerne"), 30, "wild", [99, 99], 4)
rond("zone11_restgrauw_4", *at("zone11_restgrauw_4"), 30, "wild", [98, 99], 4)
# the Burcht: De Poortkamer (the raid's way in), the Schaal, the ring
rond("zone11_schaal", MX, MZ, 118, "leeg", [100, 100], 5, biome="keizerrijk_schaal")
band("zone11_burcht", 118, 156, "leeg", [99, 100], 5)
# the walls 1-3 (nothing spawns on them) and the bands just inside a gate ("de stad in", "begin aan de trap")
for n in (1, 2, 3):
    band(f"zone11_muur{n}", MUUR[n] - 6, MUUR[n] + 6, "leeg", [94, 94] if n == 1 else [96, 96] if n == 2 else [98, 98], n)
band("zone11_grauwhoven", 420, 434, "wild", [96, 98], 3)
band("zone11_hongertrappen", 270, 284, "wild", [98, 99], 4)
# the four lands
band("zone11_trappen", 156, 290, "wild", [98, 99], 4)
band("zone11_stad", 290, 440, "wild", [96, 98], 3)
band("zone11_land2", 440, 620, "wild", [94, 96], 2)
band("zone11_land1", 620, 4000, "wild", [92, 94], 1)
# the rest of the zone (the coast, the sea, the cliffs)
doos("zone11_keizerrijk", *VAK, "leeg", [92, 100], 0)

# ---------------------------------------------------------------------------------------------------- walls and De Grauwe Kammen
MUREN = [
    # n, straal, dik, wiebel, bodem, top, breed, hoog, koppen (the ends in the sea; estimated from VastelandVorm.KX/KZ)
    dict(id="zone11_muur1", n=1, straal=620, dik=8, wiebel=19, bodem=98, top=120, poort="zone11_poort1", breed=17, hoog=15,
         koppen=[[6800, -3175], [5895, -4022]]),
    dict(id="zone11_muur2", n=2, straal=440, dik=8, wiebel=12, bodem=100, top=126, poort="zone11_poort2", breed=17, hoog=19,
         koppen=[[6770, -3430], [6140, -4011]]),
    dict(id="zone11_muur3", n=3, straal=290, dik=10, wiebel=4, bodem=128, top=160, poort="zone11_poort3", breed=17, hoog=25,
         koppen=[[6680, -3655], [6440, -3925]]),
    dict(id="zone11_muur4", n=4, straal=152, dik=8, wiebel=4, bodem=150, top=212, poort="zone11_poort4", breed=18, hoog=26, koppen=[]),
]
KAMMEN = dict(punten=[[5440, -4032], [5990, -4032], [5930, -3880], [5870, -3700], [5830, -3520], [5780, -3420], [5700, -3380], [5440, -3380]],
              vanafY=112)

# ---------------------------------------------------------------------------------------------------- texts (shared tables)
NAMEN = {
    "zone11_kaarskelder": "De Kaarskelder", "zone11_uitmond": "De Uitmond", "zone11_poortvuur": "Het Poortvuur", "zone11_huisje_moos": "Het huisje van Moos",
    "zone11_laatste_trede": "De laatste trede", "zone11_poort1": "De Ringvingerpoort", "zone11_poort2": "De Wijsvingerpoort",
    "zone11_poort3": "De Lange-Vingerpoort", "zone11_poort4": "De Duimpoort", "zone11_zuchtdorp": "Zuchtdorp", "zone11_grauwbroek": "Grauwbroek",
    "zone11_stilleveen": "Stilleveen", "zone11_mageroord": "Mageroord", "zone11_holle_hoeve": "Holle Hoeve", "zone11_kruimelkuil": "Kruimelkuil",
    "zone11_kudde": "De grauwe weide", "zone11_kammen": "De Grauwe Kammen", "zone11_restgrauw_1": "Een grauw hoekje", "zone11_lekke_buis": "Kamp Lekke Buis",
    "zone11_grote_pomp": "De Grote Pomp", "zone11_pluismolen": "De Pluismolen", "zone11_stempelfabriek": "De Stempelfabriek",
    "zone11_kaasgasketels": "De Kaasgasketels", "zone11_restgrauw_2": "Een grauw hoekje", "zone11_kleurkelder": "De Kleurkelder",
    "zone11_loket": "Het Grote Loket", "zone11_stempelkolos": "De stempelzaal", "zone11_stempelpaleis": "Het Stempelpaleis",
    "zone11_wachtrijplein": "Plein van de Wachtrij", "zone11_omroeptoren": "De Omroeptoren", "zone11_restgrauw_3": "Een grauw hoekje",
    "zone11_laatste_tree": "Kamp Laatste Tree", "zone11_vingerwacht": "De Vingerwacht", "zone11_kazerne": "De Grijpkazerne",
    "zone11_restgrauw_4": "Een grauw hoekje", "zone11_poortkamer": "De Poortkamer", "zone11_schaal": "De Lege Schaal", "zone11_burcht": "Burcht Nooitgenoeg",
    "zone11_muur1": "Muur 1", "zone11_muur2": "Muur 2", "zone11_muur3": "Muur 3", "zone11_grauwhoven": "Grauwhoven", "zone11_hongertrappen": "De Hongertrappen",
    "zone11_trappen": "De Hongertrappen", "zone11_stad": "Grauwhoven", "zone11_land2": "De Pompgordel", "zone11_land1": "De Bezette Dorpen",
    "zone11_keizerrijk": "Het Keizerrijk",
}
TEKSTEN = {
    # the zone gate (ZonePoort): closed until openZones 11
    "vadsrijk.zonepoort.zone.11": "Het Keizerrijk",
    "vadsrijk.zonepoort.lijn.11": "De weg naar Het Keizerrijk is nog dicht! Houd Discord in de gaten.",
    "vadsrijk.zonepoort.reis.keizerrijk": "De weg naar Het Keizerrijk is nog dicht! Houd Discord in de gaten.",
    # travel (Reiskaart)
    "vadsrijk.npc.reiskaart.plek.keizerrijk": "Het Keizerrijk",
    "vadsrijk.npc.optie.vlieg.keizerrijk": "Naar Het Keizerrijk",
    "vadsrijk.npc.optie.vlieg.keizerrijk.slot": "Naar Het Keizerrijk (nog niet)",
    "vadsrijk.npc.reis.slot.keizerrijk": "Over Het Keizerrijk vliegt geen schip. Ga er eerst zelf een keer heen: met de smokkelboot of door het kattenluik. Daarna brengen we je, stilletjes.",
    "vadsrijk.npc.reis.slot.keizerrijk.kort": "Ga er eerst zelf heen",
    # the book page's title (the page itself: verhaal)
    "vadsrijk.voltooiing.zone.zone11": "Het Keizerrijk",
    # the craft book's spots page (AmbachtBoek)
    "vadsrijk.ambacht.boek.cat.plekken.11": "Plekken in Het Keizerrijk",
    # the walls (Z11Barrieres via Barrieres.PER_SPELER): the empty settings above the gates (VERHAAL11 4)
    "vadsrijk.indeling.barriere.zone11_muur1": "Boven de poort zit een lege vatting met een sterretje erin gekrast. Er past een ring in. Een hele dunne, van een hertogin. Die heb je nog niet. Hij ligt in het Zijdeland, bij een toren die de sterren uitdoet.",
    "vadsrijk.indeling.barriere.zone11_muur2": "Boven de poort zit een lege vatting met een wijsvinger erin gekrast. Er past een ring in, van iemand die altijd wijst. Die heb je nog niet. Hij ligt in Vadswatt, bij een toren vol toeters.",
    "vadsrijk.indeling.barriere.zone11_muur3": "Boven de poort zit een lege vatting met een stukje kaas erin gekrast. Er past een ring in, van een generaal die graag telt. Die heb je nog niet. Hij is in het Ridderrijk. Misschien geeft hij hem, als je hem eerlijk laat zijn.",
    "vadsrijk.indeling.barriere.zone11_muur4": "Op de deuren zit een stenen duimafdruk, zo groot als een deur. Er past een ring in, van een maarschalk. Die heb je nog niet. Hij zit diep in De Holle Berg, onder een grote pers.",
    "vadsrijk.indeling.barriere.zone11_plafond": "De lucht boven de muur is dik en grauw, als pap. Hier kom je niet overheen. Nog niet.",
    "vadsrijk.indeling.barriere.zone11_kammen": "De Grauwe Kammen zijn te steil en te scherp. Hier klimt niemand overheen. Ook geen bok.",
    "vadsrijk.indeling.barriere.zone11_schaal": "Een gladde grauwe kom, zo diep als een berg hoog is. Er ligt iets omheen dat ademt. Niet nu.",
    "vadsrijk.indeling.barriere.zone11_balkon": "Het balkon van de troon. De deur zit dicht. Er hangt een bordje: ALLEEN VOOR WIE GEEFT.",
    # the contract's own: the dev command
    "vadsrijk.zone11.plek.onbekend": "Onbekende plek (zie Z11_IDS.md)",
}
for k, v in NAMEN.items():
    TEKSTEN["vadsrijk.kern.gebied." + k] = v


def controle():
    """Every area once and named; every place in zone 11 (or on the rand); no long dash."""
    namen = [g["id"] for g in G]
    assert len(set(namen)) == len(namen) and all(n in NAMEN for n in namen), "every area once and named"
    if KEIZER is not None:
        for k, (x, y, z) in P.items():
            assert k in RAND or zone11(x, z), f"{k} ({x}, {z}) is not in zone 11"
    for v in TEKSTEN.values():
        assert "—" not in v and "–" not in v, v


def plekken():
    controle()
    os.makedirs(os.path.dirname(PLEKKEN_JSON), exist_ok=True)
    d = {"_": "GENERATED by tools/features/vadsrijk_zone11_contract.py (z11-contract, PROVISIONAL); later sources override by id",
         "gebouwd": False, "plekken": dict(sorted(P.items())), "gebieden": G, "muren": MUREN, "kammen": KAMMEN}
    with open(PLEKKEN_JSON, "w", encoding="utf-8", newline="\n") as f:
        json.dump(d, f, ensure_ascii=False, indent=1)
        f.write("\n")


def build(h):
    plekken()
    for k, v in TEKSTEN.items():
        h.lang(k, v, v)


def _direct():
    plekken()
    for taal in ("nl_nl", "en_us"):
        pad = os.path.join(RES, "assets", "guhs", "lang", f"{taal}.json")
        with open(pad, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        with open(pad, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
    print(f"vadsrijk_zone11_contract: {len(TEKSTEN)} texts, {len(P)} places, {len(G)} areas, {len(MUREN)} walls")


if __name__ == "__main__":
    _direct()
