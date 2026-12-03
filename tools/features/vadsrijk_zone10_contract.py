"""
Zone 10 De Holle Berg, the contract slice (z10-contract): the texts of the SHARED tables (zone gate, travel map, areas, barriers, book
page title, craft page) and the PROVISIONAL places and areas of the zone as data:
src/main/resources/data/guhs/vadsrijk/zone10/plekken/contract.json (read by Java zone10/wereld/Z10WereldPlekken).
Dutch; en_us gets the same Dutch. Every slice has its own module for its own texts (vadsrijk_zone10_<slice>.py, empty until it starts).
FROZEN: only the integrator changes this file (guhs_vw_tools/Z10_CONTRACT.md).

Places and areas are data, not code: a later source overrides by id (Z10WereldPlekken.BRONNEN: contract, land, hal1..hal7, verhaal, kerker,
raid; one json each under data/guhs/vadsrijk/zone10/plekken/<bron>.json, same format). The numbers here come from
renders-holleberg/RENDERS_HOLLEBERG.md and zone10/BOUWPLAN10.md (halls: middle, direction 0 = east / 90 = north, length x width, floor/ceiling)
and are GUESSED inside the halls: the land and hall slices write their own file with the real spots.

Standalone (from the project root): python tools/features/vadsrijk_zone10_contract.py
"""
import json
import math
import os

RES = os.path.join("src", "main", "resources")
PLEKKEN_JSON = os.path.join(RES, "data", "guhs", "vadsrijk", "zone10", "plekken", "contract.json")

# ---------------------------------------------------------------------------------------------------- the halls (RENDERS_HOLLEBERG)
# nr: (id, cx, cz, richting, lengte, breedte, vloer, plafond)
HALLEN = {
    1: ("zone10_onderdak", 5246, -2371, 67, 170, 120, 76, 152),
    2: ("zone10_glimgrot", 5242, -2643, 102, 290, 210, 62, 176),
    3: ("zone10_dieptal", 5145, -2931, 112, 240, 140, 34, 186),
    4: ("zone10_vergeten_rijk", 4918, -2871, 122, 360, 210, 14, 204),
    5: ("zone10_kathedraal", 5091, -3268, 27, 420, 300, 70, 250),
    6: ("zone10_pers_buiten", 5381, -3141, -78, 260, 180, 78, 196),
    7: ("zone10_grenspoort", 5559, -2957, -18, 160, 110, 90, 172),
}
# the lowest point of a hall (lake bottom, the Put, the lava, the moat) when it lies under its floor
BODEM = {2: 46, 5: 6, 6: 26}


def hal(nr, u, v, y):
    """A spot in hall nr: u along its axis (+ = the direction), v across (+ = left of the direction), y absolute. -> [x, y, z]"""
    _, cx, cz, r, *_ = HALLEN[nr]
    a = math.radians(r)
    dx = u * math.cos(a) - v * math.sin(a)
    dn = u * math.sin(a) + v * math.cos(a)
    return [round(cx + dx), y, round(cz - dn)]


# ---------------------------------------------------------------------------------------------------- places (anchors), all provisional
P = {}


def p(id_, xyz):
    assert id_.startswith("zone10_") and id_ not in P, id_
    P[id_] = list(xyz)


# outside and the gate mouth (5179, -2277, y 76; the square r 40 lies south-south-west of it)
p("zone10_poortmond", (5179, 76, -2277))
p("zone10_voet", (5156, 76, -2245))
p("zone10_kampvuur_voet", (5150, 76, -2240))
p("zone10_deurmat", (5174, 76, -2270))
p("zone10_imkerplek", (5120, 78, -2235))
# hall 1 Onderdak
p("zone10_onderdak", (5246, 76, -2371))                     # the hub: travel map, logging in again, /tp
p("zone10_kampvuur_onderdak", hal(1, 0, -8, 76))
p("zone10_verzetsmuur", (5212, 76, -2300))
p("zone10_breihuis", hal(1, 10, 25, 76))
p("zone10_soepkeuken", hal(1, -12, -22, 76))
p("zone10_herberg", hal(1, 20, -30, 76))
p("zone10_vluchthoek", (5272, 76, -2430))
p("zone10_kraaiennest", (5225, 100, -2320))
p("zone10_terugportaal", hal(1, -25, 10, 76))
p("zone10_post", hal(1, 5, 35, 76))
p("zone10_bank", hal(1, -5, 38, 76))
p("zone10_marktkraam", hal(1, 15, -12, 76))
# hall 2 De Glimgrot (lake 56, shores 62-64)
p("zone10_glimgrot", (5242, 62, -2643))
p("zone10_steiger", (5262, 63, -2530))
p("zone10_kampvuur_steiger", (5268, 63, -2524))
p("zone10_vleermuiseiland", (5225, 60, -2650))
p("zone10_zwammenwoud", (5195, 63, -2735))
p("zone10_waterval", (5150, 62, -2660))
p("zone10_druppelrand", (5146, 92, -2660))
p("zone10_schat_waterval", (5144, 60, -2663))
p("zone10_rooster", (5340, 56, -2640))
p("zone10_smokkelboot_rooster", (5332, 57, -2640))
p("zone10_uitmond", (5728, 72, -2668))
p("zone10_smokkelboot_uitmond", (5722, 70, -2664))
p("zone10_kaarsvet_kelder", (5752, 72, -2706))
# hall 3 Dieptal (bottom 34, terraces 46 58 70 82 94; east wall = village)
p("zone10_dieptal", (5145, 34, -2931))
p("zone10_put", (5150, 34, -2925))
p("zone10_schacht_nul", (5150, 34, -2985))
p("zone10_schacht13", (5091, 58, -2941))
p("zone10_ploeghuis", (5200, 82, -2950))
p("zone10_kampvuur_dieptal", (5195, 82, -2944))
p("zone10_gelukswand", (5203, 82, -2955))
p("zone10_mijnbel", (5198, 90, -2950))
p("zone10_smidse", (5205, 70, -2925))
p("zone10_lorrietoren", (5110, 94, -3000))
p("zone10_bovenste_trede", (5116, 94, -2994))
p("zone10_lichtschacht", (5122, 94, -3006))
p("zone10_spaarschacht", (5085, 46, -2915))
p("zone10_platte_top", (5180, 290, -2990))
p("zone10_schat_platte_top", (5183, 290, -2993))
for i, (x, z) in enumerate(((5155, -3040), (5175, -3030), (5165, -3045)), 1):
    p(f"zone10_drakennest_{i}", (x, 286, z))
# the secret stair and hall 4 Het Vergeten Rijk (lane 14, side floors 20)
p("zone10_vergeten_trap", (5050, 45, -2921))
p("zone10_trap_onder", (5007, 31, -2902))
p("zone10_hiel", (4966, 29, -2876))
p("zone10_vergeten_rijk", (4918, 14, -2871))
p("zone10_koningslaan", (4918, 14, -2871))
# hall 4's axis points north-west (122): u < 0 = towards the entrance and the empty seventh plinth, u > 0 = towards the First King.
# Pairs from the entrance: Ikwil VI (1) and V (2), IV (3) and III (4: the heel door is in his heel), II (5) and I (6).
for i, (u, v) in enumerate(((-90, 38), (-90, -38), (-30, 38), (-30, -38), (30, 38), (30, -38)), 1):
    p(f"zone10_koningsvoet_{i}", hal(4, u, v, 14))
p("zone10_eerste_koning", (4840, 14, -2995))
p("zone10_kampvuur_koningsvuur", (4848, 14, -2985))
p("zone10_schaal", (4840, 185, -2995))
p("zone10_lege_sokkel", (4995, 14, -2745))
p("zone10_wachthuisje", (5003, 14, -2752))
p("zone10_keukentje", (4815, 14, -3020))
p("zone10_oude_poort_1", hal(4, 60, 75, 20))
p("zone10_oude_poort_2", hal(4, -40, -75, 20))
p("zone10_oude_poort_3", (4830, 14, -3005))
p("zone10_voorraadkamer", (4826, 14, -3010))
p("zone10_schat_voorraadkamer", (4823, 14, -3012))
p("zone10_lessenaar", hal(4, -120, 30, 14))
# hall 5 De Kristalkathedraal (rims 70, gorge down to 6, lava 6-11)
p("zone10_kathedraal", (5040, 70, -3180))
p("zone10_kampvuur_kathedraal", (5106, 70, -3142))
p("zone10_hartbrug", (5096, 70, -3200))
p("zone10_bergeshart", (5091, 90, -3268))
p("zone10_hartplatform", (5091, 72, -3255))
p("zone10_reuzenbed", (4950, 70, -3200))
p("zone10_hartbalkon", (5040, 150, -3330))
p("zone10_zuiltrap", (5020, 70, -3300))
for i, xz in enumerate(((4960, -3290), (5215, -3330), (5200, -3175)), 1):
    p(f"zone10_boortoren_{i}", (xz[0], 70, xz[1]))
for i in range(1, 8):   # the seven crystals of Kristalstemmen along the rim
    a = math.radians(20 + i * 40)
    p(f"zone10_kristal_{i}", (round(5091 + 160 * math.cos(a)), 70, round(-3268 - 110 * math.sin(a))))
# gallery 5-6 and hall 6 De Grote Pers (floor 78, moat 26-29)
p("zone10_laatste_vuur", (5266, 74, -3191))
p("zone10_kampvuur_laatste_vuur", (5268, 74, -3193))
p("zone10_pers", (5381, 78, -3141))
p("zone10_pers_kade", (5300, 78, -3172))
p("zone10_raid_ingang", (5304, 78, -3166))
p("zone10_buizenpost_uit", (5306, 78, -3178))
p("zone10_meterzaal", (5395, 78, -3150))
p("zone10_duimtuintje", (5440, 78, -3195))
p("zone10_schat_vingerhoed", (5380, 140, -3140))
p("zone10_koekjespers", (5298, 78, -3160))
# hall 7 De Grenspoort (floor 90; the gate 48 x 64 in the north-east wall, the square r 70 outside it)
p("zone10_grenspoort", (5559, 90, -2957))
p("zone10_kampvuur_grenspoort", (5566, 90, -2950))
p("zone10_poort", (5653, 90, -2926))
p("zone10_kattenluik", (5646, 90, -2928))
p("zone10_luik_buiten", (5662, 90, -2923))
p("zone10_poorttoren", (5640, 122, -2950))
p("zone10_poortplein_buiten", (5690, 90, -2915))
p("zone10_flank_oost", (5730, 110, -2990))
# the galleries (their middles) and the echo room
p("zone10_gal_12", (5245, 70, -2476))
p("zone10_gal_23", (5190, 75, -2798))
p("zone10_echokamer", (5192, 75, -2800))
p("zone10_gal_35", (5121, 63, -3081))
p("zone10_gal_56", (5266, 74, -3191))
p("zone10_gal_67", (5484, 84, -3034))
# the Gelukssteentjes 1..21 (VERHAAL10 7: three per hall, in order); found by zone10_steentje_<n>
STEENTJES = {
    1: (5274, 76, -2433), 2: (5186, 80, -2287), 3: (5246, 140, -2371),
    4: (5262, 60, -2534), 5: (5225, 61, -2652), 6: (5148, 60, -2664),
    7: (5199, 82, -2952), 8: (5146, 34, -2932), 9: (5093, 58, -2942),
    10: tuple(hal(4, -36, -38, 14)), 11: (4814, 14, -3022), 12: (4840, 185, -2997),
    13: (5094, 70, -3215), 14: (4952, 70, -3202), 15: (5022, 200, -3302),
    16: (5302, 72, -3175), 17: (5441, 78, -3196), 18: (5305, 78, -3169),
    19: (5647, 90, -2928), 20: (5640, 130, -2952), 21: (5181, 290, -2991),
}
for n, xyz in STEENTJES.items():
    p(f"zone10_steentje_{n}", xyz)


# ---------------------------------------------------------------------------------------------------- areas (BOUWPLAN10 1.4, first hit wins)
G = []


def ovaal(id_, nr, soort, lv, y=None, biome="holleberg"):
    _, cx, cz, r, lengte, breedte, vloer, plafond = HALLEN[nr]
    lo, hi = y if y else (BODEM.get(nr, vloer) - 6, plafond + 4)
    G.append(dict(id=id_, vorm="ovaal", cx=cx, cz=cz, richting=r, lengte=lengte, breedte=breedte, minY=lo, maxY=hi, soort=soort, lv=lv, hal=nr, biome=biome))


def rond(id_, x, z, straal, soort, lv, y=None, hal_=0, biome="holleberg"):
    lo, hi = y if y else (-2048, 4096)
    G.append(dict(id=id_, vorm="rond", cx=x, cz=z, straal=straal, minY=lo, maxY=hi, soort=soort, lv=lv, hal=hal_, biome=biome))


def strook(id_, punten, half, soort, lv, y, hal_=0, biome="holleberg"):
    G.append(dict(id=id_, vorm="strook", punten=[list(q) for q in punten], half=half, minY=y[0], maxY=y[1], soort=soort, lv=lv, hal=hal_, biome=biome))


def doos(id_, x1, z1, x2, z2, soort, lv, y=None, hal_=0, biome="holleberg"):
    lo, hi = y if y else (-2048, 4096)
    G.append(dict(id=id_, vorm="doos", x1=x1, z1=z1, x2=x2, z2=z2, minY=lo, maxY=hi, soort=soort, lv=lv, hal=hal_, biome=biome))


# outside, the gate mouth, hall 1
strook("zone10_poortmond", [(5168, -2262), (5200, -2306)], 16, "rust", [84, 84], (70, 112), 1)
rond("zone10_voet", 5156, -2245, 40, "rust", [84, 84], biome="holleberg_voet")
ovaal("zone10_onderdak", 1, "stad", [84, 84])
# hall 2 + the smugglers
rond("zone10_steiger", 5262, -2530, 22, "stad", [85, 85], (54, 96), 2)
strook("zone10_smokkelgeul", [(5342, -2640), (5420, -2640), (5560, -2625), (5700, -2650), (5722, -2664)], 5, "rust", [90, 90], (48, 74), 2)
rond("zone10_uitmond", 5728, -2668, 22, "rust", [90, 90], biome="holleberg_keizerkant")
ovaal("zone10_glimgrot", 2, "wild", [85, 86])
strook("zone10_gal_12", [(5245, -2447), (5244, -2506)], 15, "wild", [84, 85], (60, 102))
# hall 3 (the dungeon under it first)
doos("zone10_diepe_mijn", 5030, -3300, 5210, -2975, "kerker", [88, 89], (-40, 31), 3)
rond("zone10_put", 5148, -2930, 42, "baas", [87, 87], (28, 45), 3)
rond("zone10_dorp_dieptal", 5198, -2948, 30, "stad", [86, 86], (66, 112), 3)
strook("zone10_vergeten_trap", [(5087, -2939), (5050, -2921), (5007, -2902), (4966, -2876)], 4, "rust", [87, 87], (25, 66), 4)
ovaal("zone10_dieptal", 3, "wild", [86, 87])
strook("zone10_gal_23", [(5198, -2774), (5182, -2822)], 14, "wild", [85, 86], (58, 112))
# hall 4
rond("zone10_keukentje", 4815, -3020, 16, "rust", [88, 88], (8, 40), 4)
rond("zone10_wachthuisje", 5000, -2749, 12, "rust", [88, 88], (8, 34), 4)
strook("zone10_koningslaan", [(5005, -2732), (4818, -3030)], 26, "rust", [87, 88], (8, 208), 4)
ovaal("zone10_vergeten_rijk", 4, "wild", [87, 88])
strook("zone10_gal_35", [(5128, -3040), (5114, -3122)], 15, "wild", [88, 88], (50, 100))
# hall 5
strook("zone10_hartbrug", [(5100, -3150), (5091, -3268)], 18, "rust", [89, 89], (60, 130), 5)
rond("zone10_reuzenbed", 4950, -3200, 28, "baas", [89, 89], (60, 120), 5)
ovaal("zone10_kathedraal", 5, "wild", [88, 89])
# gallery 5-6, hall 6
rond("zone10_laatste_vuur", 5266, -3191, 12, "rust", [89, 89], (66, 104))
rond("zone10_meterzaal", 5395, -3150, 16, "rust", [90, 90], (74, 120), 6)
rond("zone10_duimtuintje", 5440, -3195, 8, "rust", [90, 90], (70, 100), 6)
rond("zone10_pers_kade", 5300, -3172, 18, "rust", [90, 90], (72, 110), 6)
strook("zone10_gal_56", [(5238, -3204), (5294, -3179)], 16, "wild", [89, 90], (64, 108))
ovaal("zone10_pers_buiten", 6, "wild", [90, 90])
strook("zone10_gal_67", [(5457, -3063), (5511, -3006)], 17, "wild", [90, 91], (72, 122))
# hall 7, the Keizer side
ovaal("zone10_grenspoort", 7, "rust", [91, 91])
strook("zone10_poort", [(5622, -2936), (5704, -2910)], 30, "rust", [91, 91], (84, 160), 7)
rond("zone10_flank_oost", 5715, -2960, 105, "wild", [90, 91], biome="holleberg_keizerkant")
# the rest of the box: flanks, tops, rock
doos("zone10_berg", 4672, -3712, 5823, -2113, "leeg", [84, 92], biome="holleberg")


# ---------------------------------------------------------------------------------------------------- texts (shared tables)
NAMEN = {
    "zone10_voet": "Voor de Holle Berg", "zone10_poortmond": "De poortmond", "zone10_onderdak": "Onderdak", "zone10_steiger": "De Duistere Steiger",
    "zone10_smokkelgeul": "De Smokkelgeul", "zone10_uitmond": "De Uitmond", "zone10_glimgrot": "De Glimgrot", "zone10_gal_12": "De Vleermuizengalerij",
    "zone10_diepe_mijn": "De Diepe Mijn", "zone10_put": "De Put", "zone10_dorp_dieptal": "Het dorp van Dieptal", "zone10_vergeten_trap": "Een oude trap",
    "zone10_dieptal": "Dieptal", "zone10_gal_23": "De Echogalerij", "zone10_keukentje": "Het Keukentje", "zone10_wachthuisje": "Het wachthuisje",
    "zone10_koningslaan": "De Koningslaan", "zone10_vergeten_rijk": "Het Vergeten Rijk", "zone10_gal_35": "De Kristalgalerij",
    "zone10_hartbrug": "De hartbrug", "zone10_reuzenbed": "Het reuzenbed", "zone10_kathedraal": "De Kristalkathedraal",
    "zone10_laatste_vuur": "Het Laatste Kampvuur", "zone10_gal_56": "De Lange Galerij", "zone10_meterzaal": "De Meterzaal",
    "zone10_duimtuintje": "Een warm hoekje", "zone10_pers_kade": "De kade van de Pers", "zone10_pers_buiten": "De Grote Pers",
    "zone10_gal_67": "De Grauwe Galerij", "zone10_grenspoort": "De Grenspoort", "zone10_poort": "De poort", "zone10_flank_oost": "De oostflank", "zone10_berg": "De Holle Berg",
}
TEKSTEN = {
    # the zone gate (ZonePoort): closed until openZones 10
    "vadsrijk.zonepoort.zone.10": "De Holle Berg",
    "vadsrijk.zonepoort.lijn.10": "De weg naar De Holle Berg is nog dicht! Houd Discord in de gaten.",
    "vadsrijk.zonepoort.reis.holle_berg": "De weg naar De Holle Berg is nog dicht! Houd Discord in de gaten.",
    # travel (Reiskaart)
    "vadsrijk.npc.reiskaart.plek.holle_berg": "De Holle Berg",
    "vadsrijk.npc.optie.vlieg.holle_berg": "Naar De Holle Berg (Onderdak)",
    "vadsrijk.npc.optie.vlieg.holle_berg.slot": "Naar De Holle Berg (nog niet)",
    "vadsrijk.npc.reis.slot.holle_berg": "De Holle Berg heeft geen landingsplek. Loop er eerst zelf een keer heen, door de poortmond, tot Onderdak. Daarna brengen we je.",
    "vadsrijk.npc.reis.slot.holle_berg.kort": "Loop er eerst zelf heen",
    # the book page's title (the page itself: verhaal)
    "vadsrijk.voltooiing.zone.zone10": "De Holle Berg",
    # the craft book's spots page (AmbachtBoek)
    "vadsrijk.ambacht.boek.cat.plekken.10": "Plekken in De Holle Berg",
    # the per-player doors (Z10Barrieres via Barrieres.PER_SPELER)
    "vadsrijk.indeling.barriere.zone10_geul": "Het water staat hier tot aan de rots. Alleen de smokkelboot komt erdoor.",
    "vadsrijk.indeling.barriere.zone10_kattenluik": "Het kattenluik zit dicht. Er zit een groot slot in de poort, zo groot als jij.",
    "vadsrijk.indeling.barriere.zone10_puin": "Een berg puin. Er zit een kier in, maar je past er nog niet door.",
    "vadsrijk.indeling.barriere.zone10_hiel": "Een deurtje in de rots. Het zit dicht. Je hoort niks. Of toch?",
    "vadsrijk.indeling.barriere.zone10_schacht_nul": "Een oude houten poort met een gekerfd gezicht. De ogen zijn dicht.",
    "vadsrijk.indeling.barriere.zone10_poort": "De grote deuren zitten dicht. Vier sloten. Vier ringen.",
    # the contract's own: the dev command
    "vadsrijk.zone10.plek.onbekend": "Onbekende plek (zie Z10_IDS.md)",
}
for k, v in NAMEN.items():
    TEKSTEN["vadsrijk.kern.gebied." + k] = v


def plekken():
    namen = [g["id"] for g in G]
    assert len(set(namen)) == len(namen) and all(n in NAMEN for n in namen), "every area once and named"
    os.makedirs(os.path.dirname(PLEKKEN_JSON), exist_ok=True)
    d = {"_": "GENERATED by tools/features/vadsrijk_zone10_contract.py (z10-contract, PROVISIONAL); later sources override by id",
         "gebouwd": False, "plekken": dict(sorted(P.items())), "gebieden": G}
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
    print(f"vadsrijk_zone10_contract: {len(TEKSTEN)} texts, {len(P)} places, {len(G)} areas")


if __name__ == "__main__":
    _direct()
