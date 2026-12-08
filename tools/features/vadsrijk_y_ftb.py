"""
1.10 "Het Vadsrijk", round Y, slice Y-FTB: the compact FTB chapter "Het Vadsrijk" and its survival rewards.

The chapter (user decision 2026-11-10) has 14 quests, any character and any game mode counts:
  1      Word rekruut van De Knuffelorde       the Knuffelkamp training done (hq05_klodderreus)
  2-7    Zone N uitgespeeld                    the zone's last main quest handed in
  8      De Sterrendovende Toren verslagen     the first raid clear
  9-14   Alle geheimpjes van zone N            every secret, lost knuffel and puzzle of the zone's Verkenningsboek page
plus five small "Zone N is open!" quests (N = 2..6) that stay invisible until the server opens that zone
(/guhs vadsrijk zones open <n>): the quests of zone N (and the raid behind zone 6) hang behind them with
hide_until_deps_complete, so with openZones = 1 the book shows only the recruit, zone 1 and its secrets: no spoilers.

Every task is a hidden advancement guhs:quest/vr_ftb_<x> that the Java grants (feature/vadsrijk/ftb/VrFtb). Every reward is ONE
decoration block for your own world (no kaasknabbels, no xp, no resources): a little trophy per zone, a raid trophy, a recruit
pennant and a "Geheimpjesdoosje" per zone. They cannot be placed in the Vadsrijk, and FTB rewards cannot be claimed there
(feature/vadsrijk/ftb/FtbClaimRegel + mixin/FtbClaimMixin).

The models use vanilla block textures only (no new pictures). Ids start with "vadsrijk_trofee_" and NOT with "vr_": a "vr_"
item counts as a Vadsrijk item (kern, kleding, ...).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_y_ftb.py
"""
import json
import os

P = "vadsrijk_trofee_"
T = "vadsrijk.ftb."
K = "guh:normal"

ZONES = {1: ("De Knuffelzwammen", "The Snuggle Shrooms"), 2: ("De Splinterpieken", "The Splinter Peaks"),
         3: ("De Schemerwortel", "The Duskroot"), 4: ("De Lampionkust", "The Lantern Coast"), 5: ("Hoogvads", "Highchonk"),
         6: ("Het Zijdeland", "The Silklands"), 7: ("Vadswatt", "Vadswatt"),
         8: ("Het Ridderrijk", "Het Ridderrijk"), 9: ("Het Opengeslagen Boek", "Het Opengeslagen Boek"),
         10: ("De Holle Berg", "De Holle Berg"), 11: ("Het Keizerrijk", "Het Keizerrijk")}   # Z7-verhaal: + zone 7; z8, z9; z10-verhaal; z11-verhaal
# the last main quest of each zone (zone 9 has none: the thirteen closing lines, Z9Stand.alle; the Java finds it from the quest data too, VrFtb.eindQuest; a gametest compares both)
EIND = {1: "hq12_schaduw", 2: "z2_hq12_hartsplinter", 3: "z3_hq15_hoogvads", 4: "z4_hq07_opstijgpier", 5: "z5_hq10_stormrand",
        6: "z6_hq10_moederoase", 7: "z7_hq05_wijstoren", 8: "z8_hq05_ronde_tafel", 10: "zone10_hq08_grenspoort", 11: "zone11_hq18_thuis"}
REKRUUT_QUEST = "hq05_klodderreus"

FACES = ("north", "south", "east", "west", "up", "down")


def doos(van, tot, tex, rot=None):
    el = {"from": list(van), "to": list(tot), "faces": {f: {"texture": "#" + tex} for f in FACES}}
    if rot:
        el["rotation"] = rot
    return el


def draai(as_, hoek, oorsprong):
    return {"angle": hoek, "axis": as_, "origin": list(oorsprong)}


# ---- the blocks: id -> dict(nl, en, lore_nl, lore_en, light, sound, render, tex {var: vanilla texture}, elements) -------------
def _rekruut():
    return dict(nl="Rekruutvaantje", en="Recruit Pennant",
                tex={"hout": "oak_planks", "paal": "stripped_birch_log", "vlag": "pink_wool", "streep": "white_wool", "knop": "gold_block"},
                el=[doos((5, 0, 5), (11, 1, 11), "hout"),
                    doos((7.5, 1, 7.5), (8.5, 14, 8.5), "paal"),
                    doos((8.5, 8, 7.75), (15, 14, 8.25), "vlag"),
                    doos((8.5, 10.5, 7.7), (15, 11.5, 8.3), "streep"),
                    doos((7, 14, 7), (9, 16, 9), "knop")],
                light=0, sound="WOOL")


def _zone1():
    return dict(nl="Knuffelzwamlampje", en="Snuggle Shroom Lamp",
                tex={"steel": "mushroom_stem", "hoed": "pink_wool", "gloed": "shroomlight", "stip": "white_wool"},
                el=[doos((6, 0, 6), (10, 7, 10), "steel"),
                    doos((4, 6.5, 4), (12, 7, 12), "gloed"),
                    doos((3, 7, 3), (13, 11, 13), "hoed"),
                    doos((5, 11, 5), (11, 12.5, 11), "hoed"),
                    doos((4, 9, 2.9), (6, 10, 3.1), "stip"),
                    doos((10, 8, 12.9), (12, 9, 13.1), "stip"),
                    doos((12.9, 9, 6), (13.1, 10, 8), "stip"),
                    doos((7, 12.5, 7), (9, 12.6, 9), "stip")],
                light=12, sound="WOOL")


def _zone2():
    return dict(nl="Splinternaaldjes", en="Splinter Needles",
                tex={"sneeuw": "snow", "blauw": "blue_ice", "ijs": "packed_ice"},
                el=[doos((3, 0, 3), (13, 2, 13), "sneeuw"),
                    doos((7, 2, 7), (9, 15, 9), "blauw"),
                    doos((7.5, 15, 7.5), (8.5, 16, 8.5), "blauw"),
                    doos((4, 2, 5), (6, 10, 7), "ijs"),
                    doos((10, 2, 9), (12, 12, 11), "ijs"),
                    doos((5, 2, 10), (7, 7, 12), "blauw"),
                    doos((10, 2, 4), (11.5, 6, 5.5), "blauw")],
                light=4, sound="GLASS")


def _zone3():
    return dict(nl="Schemerwortellantaarn", en="Duskroot Lantern",
                tex={"wortel": "mangrove_log", "stam": "dark_oak_log", "licht": "verdant_froglight_side", "dak": "mangrove_planks"},
                el=[doos((2, 0, 7), (14, 1.5, 9), "wortel"),
                    doos((7, 0, 2), (9, 1.5, 14), "wortel"),
                    doos((6.5, 1, 6.5), (9.5, 7, 9.5), "stam"),
                    doos((5, 7, 5), (11, 12, 11), "licht"),
                    doos((4, 12, 4), (12, 13, 12), "dak"),
                    doos((6, 13, 6), (10, 14, 10), "dak"),
                    doos((7.5, 14, 7.5), (8.5, 16, 8.5), "wortel")],
                light=13, sound="WOOD")


def _zone4():
    return dict(nl="Lampionvliegertje", en="Lantern Kite",
                tex={"voet": "bamboo_planks", "stok": "bamboo_block", "lampion": "orange_wool", "rand": "red_wool", "vlieger": "pink_wool",
                     "staart": "yellow_wool"},
                el=[doos((5, 0, 5), (11, 1, 11), "voet"),
                    doos((7.5, 1, 7.5), (8.5, 12, 8.5), "stok"),
                    doos((5.5, 2.5, 5.5), (10.5, 3, 10.5), "rand"),
                    doos((5, 3, 5), (11, 8, 11), "lampion"),
                    doos((5.5, 8, 5.5), (10.5, 8.5, 10.5), "rand"),
                    doos((8.5, 9, 7.75), (14.5, 15, 8.25), "vlieger", draai("z", 45, (11.5, 12, 8))),
                    doos((8.5, 11.75, 7.7), (14.5, 12.25, 8.3), "staart", draai("z", 45, (11.5, 12, 8)))],
                light=13, sound="WOOL")


def _zone5():
    return dict(nl="Hoogvads-roosvenstertje", en="Highchonk Rose Window",
                tex={"voet": "smooth_stone", "steen": "quartz_block_side", "goud": "gold_block", "roze": "magenta_stained_glass",
                     "blauw": "light_blue_stained_glass"},
                el=[doos((3, 0, 6), (13, 1, 10), "voet"),
                    doos((2, 1, 7), (14, 2, 9), "steen"),
                    doos((2, 12, 7), (14, 13, 9), "steen"),
                    doos((2, 2, 7), (3, 12, 9), "steen"),
                    doos((13, 2, 7), (14, 12, 9), "steen"),
                    doos((3, 2, 7.5), (8, 7, 8.5), "roze"),
                    doos((8, 2, 7.5), (13, 7, 8.5), "blauw"),
                    doos((3, 7, 7.5), (8, 12, 8.5), "blauw"),
                    doos((8, 7, 7.5), (13, 12, 8.5), "roze"),
                    doos((7.5, 2, 7.25), (8.5, 12, 8.75), "goud"),
                    doos((3, 6.5, 7.25), (13, 7.5, 8.75), "goud"),
                    doos((5, 13, 7), (11, 14, 9), "steen"),
                    doos((7, 14, 7), (9, 15.5, 9), "goud")],
                light=6, sound="GLASS", render="minecraft:translucent")


def _zone6():
    return dict(nl="Sterrentorentje", en="Little Star Tower",
                tex={"voet": "cut_sandstone", "toren": "sandstone_top", "band": "gold_block", "kop": "chiseled_sandstone", "ster": "glowstone"},
                el=[doos((4, 0, 4), (12, 2, 12), "voet"),
                    doos((5, 2, 5), (11, 11, 11), "toren"),
                    doos((4.5, 6, 4.5), (11.5, 7, 11.5), "band"),
                    doos((6, 11, 6), (10, 13, 10), "kop"),
                    doos((6.5, 13.25, 7.5), (9.5, 16.25, 8.5), "ster", draai("z", 45, (8, 14.75, 8))),
                    doos((7.5, 13.25, 6.5), (8.5, 16.25, 9.5), "ster", draai("x", 45, (8, 14.75, 8)))],
                light=10, sound="STONE")


def _zone7():
    """Z7-verhaal: a little copper Guhrad on a brass foot, with a pink glowing hub."""
    return dict(nl="Koperen Guhradje", en="Little Copper Chonkwheel",
                tex={"voet": "cut_copper", "rad": "copper_block", "spaak": "exposed_copper", "kern": "pink_stained_glass", "as": "gold_block"},
                el=[doos((4, 0, 5), (12, 2, 11), "voet"),
                    doos((7, 2, 7.5), (9, 4, 8.5), "as"),
                    doos((3, 4, 7.25), (13, 5, 8.75), "rad"),
                    doos((3, 14, 7.25), (13, 15, 8.75), "rad"),
                    doos((2, 5, 7.25), (3, 14, 8.75), "rad"),
                    doos((13, 5, 7.25), (14, 14, 8.75), "rad"),
                    doos((7.5, 5, 7.5), (8.5, 14, 8.5), "spaak"),
                    doos((3, 9, 7.5), (13, 10, 8.5), "spaak"),
                    doos((6.5, 8, 7), (9.5, 11, 9), "kern")],
                light=7, sound="COPPER")


def _zone8():
    """z8: a little knight's helmet with a plume, on a round table."""
    return dict(nl="Helmpje van Drie Ordes", en="Helmpje van Drie Ordes",
                tex={"tafel": "stripped_oak_log", "rand": "dark_oak_planks", "staal": "iron_block", "vizier": "polished_blackstone", "pluim": "red_wool",
                     "pluim2": "yellow_wool", "goud": "gold_block"},
                el=[doos((2.5, 0, 2.5), (13.5, 2, 13.5), "tafel"),
                    doos((3.5, 2, 3.5), (12.5, 2.5, 12.5), "rand"),
                    doos((4.5, 2.5, 4.5), (11.5, 9, 11.5), "staal"),
                    doos((5, 9, 5), (11, 10.5, 11), "staal"),
                    doos((5.5, 5.5, 4.2), (10.5, 6.5, 4.6), "vizier"),
                    doos((7.5, 3, 4.2), (8.5, 5.5, 4.6), "goud"),
                    doos((7, 10.5, 7), (9, 14, 11), "pluim"),
                    doos((7, 14, 8), (9, 16, 13), "pluim2")],
                light=0, sound="METAL")


def _zone9():
    """z9: a little open book on a lectern foot, with a red ribbon and one golden line."""
    return dict(nl="Boekje Dat Open Bleef", en="Boekje Dat Open Bleef",
                tex={"kaft": "dark_oak_planks", "blad": "white_wool", "blad2": "bone_block_side", "inkt": "blue_terracotta", "goud": "gold_block", "lint": "red_wool"},
                el=[doos((5, 0, 5), (11, 2, 11), "kaft"),
                    doos((7, 2, 7), (9, 6, 9), "kaft"),
                    doos((1, 6, 3), (15, 7, 13), "kaft"),
                    doos((1.5, 7, 3.5), (7.5, 8.5, 12.5), "blad"),
                    doos((8.5, 7, 3.5), (14.5, 8.5, 12.5), "blad"),
                    doos((7.5, 7, 3.5), (8.5, 8, 12.5), "blad2"),
                    doos((2.5, 8.5, 5), (6.5, 8.7, 5.75), "inkt"),
                    doos((2.5, 8.5, 7), (6, 8.7, 7.75), "inkt"),
                    doos((2.5, 8.5, 9), (6.5, 8.7, 9.75), "inkt"),
                    doos((9.5, 8.5, 5), (13.5, 8.7, 5.75), "inkt"),
                    doos((9.5, 8.5, 7), (13, 8.7, 7.75), "inkt"),
                    doos((9.5, 8.5, 9.5), (13.5, 8.8, 10.5), "goud"),
                    doos((7.6, 2, 12.5), (8.4, 8.2, 13.1), "lint")],
                light=5, sound="WOOD")


def _zone10():
    """z10-verhaal: a little hollow mountain with a lantern in its door and one flat top."""
    return dict(nl="Holle Bergje", en="Holle Bergje",
                tex={"rots": "stone", "rots2": "andesite", "sneeuw": "snow_block", "deur": "dark_oak_planks", "licht": "glowstone", "roze": "pink_wool"},
                el=[doos((2, 0, 2), (14, 3, 14), "rots2"),
                    doos((3, 3, 3), (13, 7, 13), "rots"),
                    doos((4, 7, 4), (12, 10, 12), "rots"),
                    doos((5, 10, 5), (9, 13, 9), "rots2"),
                    doos((9, 10, 7), (12, 12, 10), "rots"),
                    doos((5, 13, 5), (9, 13.5, 9), "sneeuw"),
                    doos((6.5, 0.5, 1.6), (9.5, 4.5, 2.1), "deur"),
                    doos((7.5, 2, 1.4), (8.5, 3, 1.6), "licht"),
                    doos((10, 7, 10), (11, 8, 13.1), "roze")],
                light=7, sound="STONE")


def _zone11():
    """z11-verhaal: a little bowl, full and pink, with a tiny golden crown that fits exactly."""
    return dict(nl="Vol Schaaltje", en="Vol Schaaltje",
                tex={"voet": "polished_andesite", "schaal": "smooth_stone", "vol": "pink_wool", "kroon": "gold_block", "edel": "red_wool"},
                el=[doos((5, 0, 5), (11, 1, 11), "voet"),
                    doos((3, 1, 3), (13, 3, 13), "schaal"),
                    doos((2, 3, 2), (14, 6, 14), "schaal"),
                    doos((3, 5.5, 3), (13, 6.2, 13), "vol"),
                    doos((6.5, 6.2, 6.5), (9.5, 7.5, 9.5), "kroon"),
                    doos((6.5, 7.5, 6.5), (7.25, 8.5, 7.25), "kroon"),
                    doos((8.75, 7.5, 6.5), (9.5, 8.5, 7.25), "kroon"),
                    doos((6.5, 7.5, 8.75), (7.25, 8.5, 9.5), "kroon"),
                    doos((8.75, 7.5, 8.75), (9.5, 8.5, 9.5), "kroon"),
                    doos((7.6, 7.2, 6.3), (8.4, 8, 6.5), "edel")],
                light=6, sound="STONE")


def _raid11():
    """z11-verhaal: the trophy of Het Hof van Nooitgenoeg: a grabbing hook that cannot grab any more, a knitted sock hangs in it."""
    return dict(nl="Volle Haak", en="Volle Haak",
                tex={"voet": "polished_deepslate", "ijzer": "iron_block", "staal": "chain", "sok": "red_wool", "sok2": "light_gray_wool"},
                el=[doos((5, 0, 5), (11, 2, 11), "voet"),
                    doos((7.5, 2, 7.5), (8.5, 13, 8.5), "ijzer"),
                    doos((8.5, 12, 7.5), (12, 13, 8.5), "ijzer"),
                    doos((11, 9, 7.5), (12, 12, 8.5), "ijzer"),
                    doos((9.5, 8, 7.5), (11.5, 9, 8.5), "ijzer"),
                    doos((9.75, 4.5, 7), (11.25, 8, 9), "sok"),
                    doos((9.6, 7, 6.9), (11.4, 7.75, 9.1), "sok2"),
                    doos((7.25, 2, 7.25), (8.75, 2.5, 8.75), "staal")],
                light=2, sound="METAL")


def _raid10():
    """z10-verhaal: the trophy of De Grote Pers: an iron thimble with a knitted sock pulled over a thumb."""
    return dict(nl="Vingerhoed met Sok", en="Vingerhoed met Sok",
                tex={"voet": "polished_deepslate", "ijzer": "iron_block", "rand": "chain", "sok": "red_wool", "sok2": "white_wool"},
                el=[doos((4, 0, 4), (12, 2, 12), "voet"),
                    doos((5, 2, 5), (11, 9, 11), "ijzer"),
                    doos((5.5, 9, 5.5), (10.5, 11, 10.5), "ijzer"),
                    doos((4.75, 2, 4.75), (11.25, 3, 11.25), "rand"),
                    doos((6.5, 11, 6.5), (9.5, 15, 9.5), "sok"),
                    doos((6.4, 12.5, 6.4), (9.6, 13.25, 9.6), "sok2")],
                light=2, sound="METAL")


def _raid8():
    """z8: the trophy of De Rijdende Burcht: a medal of biscuit on a little wheel."""
    return dict(nl="Medaille voor het Eerlijk Toegeven", en="Medaille voor het Eerlijk Toegeven",
                tex={"wiel": "dark_oak_planks", "as": "iron_block", "koek": "orange_terracotta", "kruim": "brown_terracotta", "lint": "white_wool", "lint2": "black_wool"},
                el=[doos((4, 0, 4), (12, 2, 12), "wiel"),
                    doos((7, 2, 7), (9, 3, 9), "as"),
                    doos((4.5, 3, 7), (11.5, 10, 9), "koek"),
                    doos((3.5, 4.5, 7.25), (12.5, 8.5, 8.75), "koek"),
                    doos((6, 5, 6.75), (7, 6, 9.25), "kruim"),
                    doos((9, 7, 6.75), (10, 8, 9.25), "kruim"),
                    doos((6.5, 10, 7.5), (8, 15, 8.5), "lint"),
                    doos((8, 10, 7.5), (9.5, 15, 8.5), "lint2")],
                light=3, sound="METAL")


def _raid7():
    """Z7-verhaal: the trophy of De Wijstoren (the raid of silence): a brass horn that plays Mo's song."""
    return dict(nl="Omroeptoetertje", en="Little Broadcast Horn",
                tex={"voet": "polished_deepslate", "messing": "gold_block", "koper": "copper_block", "roze": "pink_wool"},
                el=[doos((4, 0, 4), (12, 2, 12), "voet"),
                    doos((7, 2, 7), (9, 8, 9), "koper"),
                    doos((6.5, 8, 6.5), (9.5, 10, 9.5), "messing"),
                    doos((5.5, 10, 5.5), (10.5, 12, 10.5), "messing"),
                    doos((4, 12, 4), (12, 14, 12), "messing"),
                    doos((5, 13.5, 5), (11, 14, 11), "roze")],
                light=5, sound="COPPER")


def _raid():
    return dict(nl="Sterrendovende trofee", en="Stardousing Trophy",
                tex={"voet": "polished_blackstone", "goud": "gold_block", "edel": "amethyst_block", "ring": "diamond_block"},
                el=[doos((4, 0, 4), (12, 2, 12), "voet"),
                    doos((7, 2, 7), (9, 6, 9), "goud"),
                    doos((5.5, 5, 5.5), (10.5, 6, 10.5), "goud"),
                    doos((4.5, 6, 4.5), (11.5, 12, 11.5), "goud"),
                    doos((2.5, 8, 7.5), (4.5, 11, 8.5), "goud"),
                    doos((11.5, 8, 7.5), (13.5, 11, 8.5), "goud"),
                    doos((7, 8, 4), (9, 10, 4.5), "edel"),
                    doos((6.5, 12, 6.5), (9.5, 12.75, 9.5), "ring"),
                    doos((7.25, 12.75, 7.25), (8.75, 13.5, 8.75), "edel")],
                light=4, sound="METAL")


# the "Geheimpjesdoosje" of each zone: one model, its lid and gem in the zone's colours
GEHEIM_KLEUR = {1: ("pink_wool", "amethyst_block"), 2: ("light_blue_wool", "diamond_block"), 3: ("purple_wool", "emerald_block"),
                4: ("orange_wool", "copper_block"), 5: ("white_wool", "lapis_block"), 6: ("yellow_wool", "raw_gold_block"),
                7: ("magenta_wool", "oxidized_copper"), 8: ("red_wool", "iron_block"), 9: ("pink_terracotta", "gold_block"),
                10: ("gray_wool", "amethyst_block"), 11: ("magenta_terracotta", "gold_block")}


def _geheim(n):
    deksel, edel = GEHEIM_KLEUR[n]
    return dict(nl=f"Geheimpjesdoosje van zone {n}", en=f"Little Secrets Box of zone {n}",
                tex={"kist": "spruce_planks", "deksel": deksel, "slot": "gold_block", "edel": edel},
                el=[doos((4, 0, 5), (12, 5, 11), "kist"),
                    doos((3.5, 5, 4.5), (12.5, 7, 11.5), "deksel"),
                    doos((7, 3, 4.5), (9, 5.5, 5), "slot"),
                    doos((7, 7, 7), (9, 8, 9), "edel")],
                light=0, sound="WOOD")


def blokken():
    """id (without the guhs: prefix) -> spec, in creative-tab order."""
    b = {P + "rekruut": _rekruut()}
    for n, f in enumerate((_zone1, _zone2, _zone3, _zone4, _zone5, _zone6, _zone7, _zone8, _zone9, _zone10, _zone11), 1):
        b[P + f"zone{n}"] = f()
    b[P + "raid"] = _raid()
    b[P + "raid7"] = _raid7()   # Z7-verhaal
    b[P + "raid8"] = _raid8()   # z8
    b[P + "raid10"] = _raid10()   # z10-verhaal
    b[P + "raid11"] = _raid11()   # z11-verhaal
    for n in range(1, 12):
        b[P + f"geheim{n}"] = _geheim(n)
    # the tooltip line
    b[P + "rekruut"].update(lore_nl="Beloning: rekruut van De Knuffelorde in Het Vadsrijk",
                            lore_en="Reward: recruit of the Snuggle Order in The Chonkdom")
    for n in range(1, 12):
        b[P + f"zone{n}"].update(lore_nl=f"Beloning: Zone {n} van Het Vadsrijk uitgespeeld",
                                 lore_en=f"Reward: Zone {n} of The Chonkdom completed")
        b[P + f"geheim{n}"].update(lore_nl=f"Beloning: alle geheimpjes van zone {n} van Het Vadsrijk gevonden",
                                   lore_en=f"Reward: every secret of zone {n} of The Chonkdom found")
    b[P + "raid7"].update(lore_nl="Beloning: De Wijstoren van Het Vadsrijk verslagen", lore_en="Reward: The Pointing Tower of The Chonkdom defeated")
    b[P + "raid10"].update(lore_nl="Beloning: De Grote Pers van Het Vadsrijk verslagen", lore_en="Beloning: De Grote Pers van Het Vadsrijk verslagen")
    b[P + "raid11"].update(lore_nl="Beloning: Het Hof van Nooitgenoeg van Het Vadsrijk verslagen",
                           lore_en="Beloning: Het Hof van Nooitgenoeg van Het Vadsrijk verslagen")
    b[P + "raid8"].update(lore_nl="Beloning: De Rijdende Burcht van Het Vadsrijk verslagen", lore_en="Beloning: De Rijdende Burcht van Het Vadsrijk verslagen")
    b[P + "raid"].update(lore_nl="Beloning: De Sterrendovende Toren van Het Vadsrijk verslagen",
                         lore_en="Reward: The Stardousing Tower of The Chonkdom defeated")
    return b


def bounds(spec):
    """The (x0, y0, z0, x1, y1, z1) box around every element (rotated ones: their unrotated box), clamped to the block."""
    lo, hi = [16.0] * 3, [0.0] * 3
    for e in spec["el"]:
        for i in range(3):
            lo[i] = min(lo[i], e["from"][i])
            hi[i] = max(hi[i], e["to"][i])
    return tuple(max(0.0, v) for v in lo) + tuple(min(16.0, v) for v in hi)


# ---- the texts -------------------------------------------------------------------------------------------------------------
def teksten():
    """key -> (nl, en)."""
    t = {}
    for bid, s in blokken().items():
        t[f"block.guhs.{bid}"] = (s["nl"], s["en"])
        t[f"block.guhs.{bid}.lore"] = (s["lore_nl"], s["lore_en"])
    t[T + "claim.vadsrijk"] = ("Beloningen claim je in je eigen wereld, niet in het Vadsrijk.",
                               "You claim rewards in your own world, not in The Chonkdom.")
    t[T + "plaats.vadsrijk"] = ("Dit pronkstuk is voor je eigen wereld. In het Vadsrijk past het niet.",
                                "This showpiece is for your own world. It does not belong in The Chonkdom.")
    return t


# ---- the FTB quests (make_ftbquests: ftb(fq), FTB_SECTIES, FTB_DEPS, FTB_VELDEN) ---------------------------------------------
FTB_CHAPTER = "guhs_vadsrijk"
FTB_PORTRAIT = "guh:golden"
FTB_SECTIES = [
    ("vr_orde", "De Knuffelorde", "guh:normal", ["vr_ftb_rekruut"] + [f"vr_ftb_poort{n}" for n in range(2, 12)]),
    ("vr_avontuur", "Het avontuur", "guh:golden", [f"vr_ftb_zone{n}" for n in range(1, 12)] + ["vr_ftb_raid", "vr_ftb_raid7"]
     + ["vr_ftb_z7_veldbazen", "vr_ftb_z7_huisdieren", "vr_ftb_z7_slakje"]
     + ["vr_ftb_raid8", "vr_ftb_z8_veldbazen", "vr_ftb_z8_huisdieren"] + ["vr_ftb_z9_wolf", "vr_ftb_z9_huisdieren"]
     + ["vr_ftb_raid10", "vr_ftb_zone10_veldbazen", "vr_ftb_zone10_huisdieren"]
     + ["vr_ftb_raid11", "vr_ftb_zone11_veldbazen", "vr_ftb_zone11_huisdieren"]),   # z11-verhaal   # z8; z10-verhaal; Z7-verhaal: + Vadswatt's field bosses, pets and the take-home snail
    ("vr_geheimpjes", "Geheimpjes", "guh:choco", [f"vr_ftb_geheimen{n}" for n in range(1, 12)]),
]
# the only real dependencies of the chapter: what lies in a zone hangs behind that zone's "is open!" quest (the zone gate)
FTB_DEPS = {}
for _n in range(2, 12):
    FTB_DEPS[f"vr_ftb_zone{_n}"] = [f"vr_ftb_poort{_n}"]
    FTB_DEPS[f"vr_ftb_geheimen{_n}"] = [f"vr_ftb_poort{_n}"]
FTB_DEPS["vr_ftb_raid"] = ["vr_ftb_poort6"]
FTB_DEPS["vr_ftb_raid7"] = ["vr_ftb_poort7"]
for _k in ["vr_ftb_z7_veldbazen", "vr_ftb_z7_huisdieren", "vr_ftb_z7_slakje"]:
    FTB_DEPS[_k] = ["vr_ftb_poort7"]
# z8: the raid's quest (its name and text) only shows once zone 8's story is done (no spoiler); the rest behind the gate
FTB_DEPS["vr_ftb_raid8"] = ["vr_ftb_zone8"]
for _k in ["vr_ftb_z8_veldbazen", "vr_ftb_z8_huisdieren"]:
    FTB_DEPS[_k] = ["vr_ftb_poort8"]
for _k in ["vr_ftb_z9_wolf", "vr_ftb_z9_huisdieren"]:
    FTB_DEPS[_k] = ["vr_ftb_poort9"]
# z10-verhaal: the raid's quest only after zone 10's story reached the Pers (its trophy needs hq07); the rest behind the gate
FTB_DEPS["vr_ftb_raid10"] = ["vr_ftb_poort10"]
for _k in ["vr_ftb_zone10_veldbazen", "vr_ftb_zone10_huisdieren"]:
    FTB_DEPS[_k] = ["vr_ftb_poort10"]
# z11-verhaal: the raid's quest only once zone 11's story is past De Duimpoort... the gate is enough (its name is no spoiler); the rest behind it
for _k in ["vr_ftb_raid11", "vr_ftb_zone11_veldbazen", "vr_ftb_zone11_huisdieren"]:
    FTB_DEPS[_k] = ["vr_ftb_poort11"]
# extra FTB Quests fields per quest
FTB_VELDEN = {k: {"hide_dependency_lines": True} for k in (["vr_ftb_rekruut", "vr_ftb_raid", "vr_ftb_raid7", "vr_ftb_raid8", "vr_ftb_z8_veldbazen", "vr_ftb_z8_huisdieren", "vr_ftb_z9_wolf", "vr_ftb_z9_huisdieren", "vr_ftb_raid10", "vr_ftb_zone10_veldbazen", "vr_ftb_zone10_huisdieren", "vr_ftb_raid11", "vr_ftb_zone11_veldbazen", "vr_ftb_zone11_huisdieren"] + ["vr_ftb_z7_veldbazen", "vr_ftb_z7_huisdieren", "vr_ftb_z7_slakje"]
                                                           
                                                           + [f"vr_ftb_{s}{n}" for s in ("zone", "geheimen") for n in range(1, 12)]
                                                           + [f"vr_ftb_poort{n}" for n in range(2, 12)])}
for _k in FTB_DEPS:
    FTB_VELDEN[_k]["hide_until_deps_complete"] = True
for _n in range(2, 12):
    FTB_VELDEN[f"vr_ftb_poort{_n}"].update(invisible=True, size=0.75)

# the Vadsrijk-vitrine of slice y-vitrine (110-y-vitrine): the trophy cabinet for your base, given with the recruit quest
# (that item lives on the y-vitrine branch; integration merges both)
VITRINE = "guhs:vr_vitrine"
CLAIM_REGEL = ("&7Beloning: een pronkstuk voor je eigen wereld. Claimen doe je thuis, in de Guhmensie of de gewone wereld; in het "
               "Vadsrijk zelf kan het niet.")
ELK = "Met welk karakter of in welke modus maakt niet uit: één keer is genoeg."


def ftb(fq):
    q, adv, met, item = fq.q, fq.adv, fq.met, fq.item
    q("vr_ftb_rekruut", "Word rekruut van De Knuffelorde",
      "Vind de ingestorte ordetempel in de Guhmensie en stap door het portaal. Op &dKnuffelkamp&r leert Sergeant Pluizebol je het vak: "
      "rond je opleiding af door de Klodderreus op te vrolijken. " + ELK + "\n\n" + CLAIM_REGEL,
      f"guhs:{P}rekruut", [met(adv("vr_ftb_rekruut"), "Opleiding op Knuffelkamp af")], rewards=((f"guhs:{P}rekruut", 1), (VITRINE, 1)), shape="gear")
    for n in range(2, 12):
        q(f"vr_ftb_poort{n}", f"Zone {n} is open!",
          f"De Knuffelorde vliegt nu ook naar &d{ZONES[n][0]}&r. De quests van zone {n} staan nu in dit hoofdstuk.",
          "minecraft:filled_map", [met(adv(f"vr_ftb_poort{n}"), f"Zone {n} is open")], rewards=(), shape="diamond")
    for n in range(1, 12):
        q(f"vr_ftb_zone{n}", f"Zone {n} uitgespeeld",
          (f"Breng in &d{ZONES[n][0]}&r alle dertien slotregels terug. Elk sprookje een einde, in elke volgorde. " if n == 9 else
           f"Speel het verhaal van &d{ZONES[n][0]}&r helemaal uit, tot en met de laatste hoofdquest. ") + ELK + "\n\n" + CLAIM_REGEL,
          f"guhs:{P}zone{n}", [met(adv(f"vr_ftb_zone{n}"), f"Zone {n} uitgespeeld")], rewards=((f"guhs:{P}zone{n}", 1),),
          shape="hexagon")
    q("vr_ftb_raid", "De Sterrendovende Toren verslagen",
      "Klim met je groep naar de top van &dDe Sterrendovende Toren&r, de raid van zone 6, en vrolijk &dHertogin Ringeling&r op. "
      "De eerste keer telt. " + ELK + "\n\n" + CLAIM_REGEL,
      f"guhs:{P}raid", [met(adv("vr_ftb_raid"), "De Toren verslagen")], rewards=((f"guhs:{P}raid", 1),), shape="gear")
    q("vr_ftb_raid7", "De Wijstoren verslagen",
      "Klim met je groep (of heel dapper alleen) De Wijstoren in, de raid van zone 7, en vrolijk &dKanselier Wijsneus&r op. "
      "De eerste keer telt. " + ELK + "\n\n" + CLAIM_REGEL,
      f"guhs:{P}raid7", [met(adv("vr_ftb_raid7"), "De Wijstoren verslagen")], rewards=((f"guhs:{P}raid7", 1),), shape="gear")
    # Z7-verhaal (wezens' request): Vadswatt's field bosses, its 8 pets and the take-home Tandwielslakje (a survival task)
    q("vr_ftb_z7_veldbazen", "Vadswatt: de veldbazen",
      "Stel &dDe Ontspoorde Stoomwals&r af (overdag op De Vadshoeves) en versla &dDe Vonkenkoningin&r ('s nachts bij de Grote Teslatoren). "
      + ELK, "minecraft:copper_block", [met(adv("vr_ftb_z7_veldbazen"), "Beide veldbazen van Vadswatt")], rewards=(), shape="hexagon")
    q("vr_ftb_z7_huisdieren", "Vadswatt: alle huisdieren",
      "Verzamel de acht huisdieren van Vadswatt: vier automaatjes en vier stadsdiertjes. Je Verkenningsboek (B) zegt waar ze vandaan komen. "
      + ELK, "minecraft:lead", [met(adv("vr_ftb_z7_huisdieren"), "Acht huisdieren van Vadswatt")], rewards=())
    q("vr_ftb_z7_slakje", "Het Tandwielslakje thuis",
      "Heb je het Tandwielslakje (de eerste Stoomwals-overwinning)? Dan ligt er thuis een &dOpwindsleuteltje&r in je inventaris. "
      "Zet het slakje met een rechtsklik op of naast je akker: gewassen in de buurt groeien iets sneller.",
      "minecraft:clock", [met(item("guhs:tandwielslakje_sleutel"), "Een Opwindsleuteltje")], rewards=())
    # z8: zone 8's raid, field bosses and pets
    q("vr_ftb_raid8", "De Rijdende Burcht verslagen",
      "Rijd met je groep (of heel dapper alleen) achter &dDe Rijdende Burcht&r aan, de raid van zone 8, en vrolijk iedereen aan boord op. "
      "De eerste keer telt. " + ELK + "\n\n" + CLAIM_REGEL,
      f"guhs:{P}raid8", [met(adv("vr_ftb_raid8"), "De Burcht verslagen")], rewards=((f"guhs:{P}raid8", 1),), shape="gear")
    q("vr_ftb_z8_veldbazen", "Het Ridderrijk: de veldbazen",
      "Vrolijk &dDe Roestige Reus&r op (op de kale heuvel, ga maar op zijn voet zitten) en &dde draak met heimwee&r (bij het drakenpension). " + ELK,
      "minecraft:iron_block", [met(adv("vr_ftb_z8_veldbazen"), "Beide veldbazen van het Ridderrijk")], rewards=(), shape="hexagon")
    q("vr_ftb_z8_huisdieren", "Het Ridderrijk: alle huisdieren",
      "Verzamel de vijf huisdieren van het Ridderrijk: het Schildknaapje, het Zwaankuiken, het Berenwelpje, het Hertenkalfje en het Dassenjong. " + ELK,
      "minecraft:lead", [met(adv("vr_ftb_z8_huisdieren"), "Vijf huisdieren van het Ridderrijk")], rewards=())
    # z9: the field boss and the two pets (no raid, no dungeon)
    q("vr_ftb_z9_wolf", "De Grote Boze Wolf",
      "Vrolijk &dDe Grote Boze Wolf&r op, op het veld bij de drie huizen in Het Opengeslagen Boek. Zijn neus zit dicht. " + ELK,
      "minecraft:hay_block", [met(adv("vr_ftb_z9_wolf"), "De wolf ruikt weer")], rewards=(), shape="hexagon")
    q("vr_ftb_z9_huisdieren", "Het Opengeslagen Boek: de huisdieren",
      "Verzamel de twee huisdieren van Het Opengeslagen Boek: het Boekenwurmpje (alle strookjes) en het Schaakpionnetje (het reuzenschaakbord). " + ELK,
      "minecraft:lead", [met(adv("vr_ftb_z9_huisdieren"), "Twee huisdieren van Het Opengeslagen Boek")], rewards=())
    # z10-verhaal: zone 10's raid, field bosses and pets
    q("vr_ftb_raid10", "De Grote Pers verslagen",
      "Bestorm met je groep (of heel dapper alleen) &dDe Grote Pers&r, de raid van zone 10, en vrolijk &dMaarschalk Drukduim&r op. "
      "De eerste keer telt. " + ELK + "\n\n" + CLAIM_REGEL,
      f"guhs:{P}raid10", [met(adv("vr_ftb_raid10"), "De Grote Pers verslagen")], rewards=((f"guhs:{P}raid10", 1),), shape="gear")
    q("vr_ftb_zone10_veldbazen", "De Holle Berg: de veldbazen",
      "Stop &dDe Grote Boorworm&r in De Put van Dieptal en vrolijk &dDe Kristalreus&r op in De Kristalkathedraal. " + ELK,
      "minecraft:amethyst_block", [met(adv("vr_ftb_zone10_veldbazen"), "Beide veldbazen van De Holle Berg")], rewards=(), shape="hexagon")
    q("vr_ftb_zone10_huisdieren", "De Holle Berg: alle huisdieren",
      "Verzamel de vijf huisdieren van De Holle Berg: de Mijnkanarie, het Glimwormpje, het Kristalslakje, het Grotvleermuisje en het Salamandertje. " + ELK,
      "minecraft:lead", [met(adv("vr_ftb_zone10_huisdieren"), "Vijf huisdieren van De Holle Berg")], rewards=())
    # z11-verhaal: zone 11's raid, field bosses and pets
    q("vr_ftb_raid11", "Het Hof van Nooitgenoeg verslagen",
      "Bestorm met je groep (of heel dapper alleen) &dHet Hof van Nooitgenoeg&r, de raid van zone 11, en vrolijk &dOpper-Grijper Pecorino&r op. "
      "De eerste keer telt. " + ELK + "\n\n" + CLAIM_REGEL,
      f"guhs:{P}raid11", [met(adv("vr_ftb_raid11"), "Het Hof van Nooitgenoeg verslagen")], rewards=((f"guhs:{P}raid11", 1),), shape="gear")
    q("vr_ftb_zone11_veldbazen", "Het Keizerrijk: de veldbazen",
      "Vrolijk de vier veldbazen van het Keizerrijk op: &dDe Uitgeholde Kudde&r, &dDe Grote Pomp&r, &dDe Stempelkolos&r en &dDe Vingerwacht&r. " + ELK,
      "minecraft:pink_wool", [met(adv("vr_ftb_zone11_veldbazen"), "Vier veldbazen van het Keizerrijk")], rewards=(), shape="hexagon")
    q("vr_ftb_zone11_huisdieren", "Het Keizerrijk: alle huisdieren",
      "Verzamel de vijf huisdieren van het Keizerrijk: het Bloeilammetje, het Pompmuisje, het Stempelpootje, het Kleurvlekje en het Roze Maantje. " + ELK,
      "minecraft:lead", [met(adv("vr_ftb_zone11_huisdieren"), "Vijf huisdieren van het Keizerrijk")], rewards=())
    for n in range(1, 12):
        q(f"vr_ftb_geheimen{n}", f"Alle geheimpjes van zone {n}",
          (f"Vind in &d{ZONES[n][0]}&r alle geheimen, schatten, brieven en verloren strookjes. Je" if n == 9 else
           f"Vind in &d{ZONES[n][0]}&r alle geheimen, schatten, brieven en Kinderbriefjes. Je" if n == 11 else
           f"Vind in &d{ZONES[n][0]}&r alle geheimen, schatten, brieven en Gelukssteentjes. Je" if n == 10 else
           f"Vind in &d{ZONES[n][0]}&r alle geheimen, verloren knuffels en puzzels. Je") + f" &dVerkenningsboek&r (B) houdt bij wat je nog "
          f"mist. " + ELK + "\n\n" + CLAIM_REGEL,
          f"guhs:{P}geheim{n}", [met(adv(f"vr_ftb_geheimen{n}"), f"Geheimpjes van zone {n}")], rewards=((f"guhs:{P}geheim{n}", 1),))


def wiki_verborgen(open_zones=1):
    """The quest keys a player does not see yet while zones 1..open_zones are open (tools/wiki_site/gamedata.py leaves them out)."""
    weg = ([] if open_zones >= 6 else ["vr_ftb_raid"]) + ([] if open_zones >= 7 else ["vr_ftb_raid7"] + ["vr_ftb_z7_veldbazen", "vr_ftb_z7_huisdieren", "vr_ftb_z7_slakje"])
    weg += [] if open_zones >= 8 else ["vr_ftb_raid8", "vr_ftb_z8_veldbazen", "vr_ftb_z8_huisdieren"]
    weg += [] if open_zones >= 9 else ["vr_ftb_z9_wolf", "vr_ftb_z9_huisdieren"]
    weg += [] if open_zones >= 10 else ["vr_ftb_raid10", "vr_ftb_zone10_veldbazen", "vr_ftb_zone10_huisdieren"]
    weg += [] if open_zones >= 11 else ["vr_ftb_raid11", "vr_ftb_zone11_veldbazen", "vr_ftb_zone11_huisdieren"]   # z11-verhaal
    for n in range(max(2, open_zones + 1), 12):
        weg += [f"vr_ftb_zone{n}", f"vr_ftb_geheimen{n}", f"vr_ftb_poort{n}"]
    return weg


def advancement_namen():
    return (["vr_ftb_rekruut", "vr_ftb_raid", "vr_ftb_raid7", "vr_ftb_z7_veldbazen", "vr_ftb_z7_huisdieren", "vr_ftb_raid8", "vr_ftb_z8_veldbazen", "vr_ftb_z8_huisdieren", "vr_ftb_z9_wolf", "vr_ftb_z9_huisdieren", "vr_ftb_raid10", "vr_ftb_zone10_veldbazen", "vr_ftb_zone10_huisdieren", "vr_ftb_raid11", "vr_ftb_zone11_veldbazen", "vr_ftb_zone11_huisdieren"] + [f"vr_ftb_zone{n}" for n in range(1, 12)]
            + [f"vr_ftb_geheimen{n}" for n in range(1, 12)] + [f"vr_ftb_poort{n}" for n in range(2, 12)])


# ---- the resources ----------------------------------------------------------------------------------------------------------
def bestanden():
    """{path under src/main/resources: json object}: advancements, block models, blockstates, item models, loot tables."""
    out = {}
    for a in advancement_namen():
        out[f"data/guhs/advancement/quest/{a}.json"] = {"criteria": {"done": {"trigger": "minecraft:impossible"}}}
    for bid, s in blokken().items():
        tex = {k: f"minecraft:block/{v}" for k, v in s["tex"].items()}
        tex["particle"] = tex[next(iter(s["tex"]))]
        model = {"parent": "minecraft:block/block"}
        if s.get("render"):
            model["render_type"] = s["render"]
        model.update(textures=tex, elements=s["el"])
        out[f"assets/guhs/models/block/{bid}.json"] = model
        out[f"assets/guhs/blockstates/{bid}.json"] = {"variants": {
            f"facing={f}": {"model": f"guhs:block/{bid}", **({"y": y} if y else {})}
            for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}
        out[f"assets/guhs/models/item/{bid}.json"] = {"parent": f"guhs:block/{bid}"}
        out[f"assets/guhs/items/{bid}.json"] = {"model": {"type": "minecraft:model", "model": f"guhs:item/{bid}"}}
        out[f"data/guhs/loot_table/blocks/{bid}.json"] = {"type": "minecraft:block", "pools": [{
            "rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"guhs:{bid}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
    return out


def build(h):
    for pad, obj in bestanden().items():
        h.w(os.path.join(h.R, *pad.split("/")), obj)
    for k, (nl, en) in teksten().items():
        h.lang(k, en, nl)


def _schrijf(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _direct():
    r = os.path.join("src", "main", "resources")
    for pad, obj in bestanden().items():
        _schrijf(os.path.join(r, *pad.split("/")), obj)
    t = teksten()
    for taal, i in (("nl_nl", 0), ("en_us", 1)):
        p = os.path.join(r, "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update({k: v[i] for k, v in t.items()})
        _schrijf(p, data)
    print(f"vadsrijk_y_ftb: {len(blokken())} blocks, {len(advancement_namen())} advancements, {len(t)} texts")
    for bid, s in blokken().items():
        print(f"  {bid}: box {bounds(s)}")


if __name__ == "__main__":
    _direct()
