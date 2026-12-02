"""
1.11.6 "Vindbaar", no-man's-land + Het Piep Paradijs: the small models of the quest objects (vr_nl_*, vr_pp_*; block textures only), the
look files data/guhs/vadsrijk/vondsten/{nl,pp}.json and their texts (vadsrijk.vondst.*, real English in en_us + overlay
tools/lang/en/c490_vr_vindbaar_nlpp.json). The quest texts themselves: vadsrijk_nl_leven.py, vadsrijk_pp_leven.py (EN tables there).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_vindbaar_nlpp.py
"""
import json
import os

A = os.path.join("src", "main", "resources", "assets", "guhs")
DATA = os.path.join("src", "main", "resources", "data", "guhs", "vadsrijk", "vondsten")
V = "vadsrijk.vondst."


def box(fr, to, tex, rot=None):
    e = {"from": fr, "to": to, "faces": {k: {"texture": "#" + tex} for k in ("north", "south", "east", "west", "up", "down")}}
    if rot:
        e["rotation"] = {"angle": rot[1], "axis": rot[0], "origin": rot[2]}
    return e


# on the floor a "ground" model is drawn at twice its size: scale 0.5 + 2 up = standing on the floor at block size (VondstClient.maak)
DISPLAY = {"ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]}, "fixed": {"scale": [1, 1, 1]},
           "gui": {"rotation": [30, 225, 0], "scale": [0.9, 0.9, 0.9]},
           "thirdperson_righthand": {"translation": [0, 3, 1], "scale": [0.4, 0.4, 0.4]},
           "firstperson_righthand": {"translation": [1, 3, 1], "scale": [0.5, 0.5, 0.5]}}


def model(tex, *elementen):
    t = {k: "minecraft:block/" + v for k, v in tex.items()}
    t["particle"] = next(iter(t.values()))
    return {"textures": t, "elements": list(elementen), "display": DISPLAY}


MODELLEN = {
    "vr_nl_dobber": model({"rood": "red_concrete", "wit": "white_concrete", "stok": "stripped_oak_log"},
                          box([5, 0, 5], [11, 3, 11], "wit"), box([4, 3, 4], [12, 6, 12], "wit"), box([4, 6, 4], [12, 9, 12], "rood"),
                          box([5, 9, 5], [11, 11, 11], "rood"), box([7, 11, 7], [9, 16, 9], "stok")),
    "vr_nl_veertje": model({"wit": "white_wool", "roze": "pink_wool", "schacht": "birch_planks"},
                           box([7.5, 1, 0], [8.5, 2, 16], "schacht"), box([4, 1.2, 4], [7.5, 1.8, 9], "wit"), box([5, 1.2, 9], [7.5, 1.8, 13], "wit"),
                           box([6, 1.2, 13], [7.5, 1.8, 15], "roze"), box([8.5, 1.2, 4], [12, 1.8, 9], "wit"), box([8.5, 1.2, 9], [11, 1.8, 13], "wit"),
                           box([8.5, 1.2, 13], [10, 1.8, 15], "roze"), box([5.5, 1.2, 2.5], [10.5, 1.8, 4], "wit")),
    "vr_nl_bloemetjes": model({"steel": "lime_concrete", "roze": "pink_concrete", "licht": "pink_concrete_powder", "hart": "yellow_concrete"},
                              *[e for x, z, h, kl in ((8, 8, 11, "roze"), (4, 6, 7, "licht"), (11, 11, 8, "licht"), (11, 5, 9, "roze"), (5, 11, 9, "roze"))
                                for e in (box([x - .5, 0, z - .5], [x + .5, h, z + .5], "steel"), box([x - 2.5, h, z - 1], [x + 2.5, h + 1, z + 1], kl),
                                          box([x - 1, h, z - 2.5], [x + 1, h + 1, z + 2.5], kl), box([x - 1, h + 1, z - 1], [x + 1, h + 1.6, z + 1], "hart"))]),
    "vr_pp_herinnering": model({"goud": "gold_block", "plaat": "pink_concrete_powder", "wit": "white_concrete", "hout": "cherry_planks"},
                               box([2, 1, 7], [14, 3, 9], "goud"), box([2, 13, 7], [14, 15, 9], "goud"), box([2, 3, 7], [4, 13, 9], "goud"),
                               box([12, 3, 7], [14, 13, 9], "goud"), box([4, 3, 7.6], [12, 13, 8.4], "plaat"), box([6, 5, 7.3], [10, 9, 8.7], "wit"),
                               box([5.5, 9, 7.3], [7.2, 11, 8.7], "wit"), box([8.8, 9, 7.3], [10.5, 11, 8.7], "wit"), box([4, 0, 5], [12, 1, 11], "hout")),
    "vr_pp_spaak": model({"hout": "stripped_oak_log", "donker": "spruce_planks", "band": "iron_block"},
                         box([6.5, 1, 0], [9.5, 4, 16], "hout"), box([5.5, 0, 0], [10.5, 5, 3], "donker"), box([6, 0.5, 11], [10, 4.5, 12.5], "band"),
                         box([6, 0.5, 5], [10, 4.5, 6.5], "band")),
    "vr_pp_kopje": model({"wit": "white_concrete", "blauw": "light_blue_concrete", "thee": "brown_concrete", "goud": "gold_block"},
                         box([2, 0, 2], [14, 1, 14], "wit"), box([1.5, 0.6, 1.5], [14.5, 1.2, 14.5], "blauw"), box([5, 1, 5], [11, 3, 11], "wit"),
                         box([4, 3, 4], [12, 7, 5], "wit"), box([4, 3, 11], [12, 7, 12], "wit"), box([4, 3, 5], [5, 7, 11], "wit"),
                         box([11, 3, 5], [12, 7, 11], "wit"), box([3.8, 7, 3.8], [12.2, 8, 5], "goud"), box([3.8, 7, 11], [12.2, 8, 12.2], "goud"),
                         box([3.8, 7, 5], [5, 8, 11], "goud"), box([11, 7, 5], [12.2, 8, 11], "goud"), box([5, 5.5, 5], [11, 6, 11], "thee"),
                         box([12, 6, 7.3], [14.5, 7, 8.7], "blauw"), box([13.5, 3.5, 7.3], [14.5, 6, 8.7], "blauw"), box([12, 3, 7.3], [14.5, 4, 8.7], "blauw")),
    "vr_pp_hoefje": model({"roze": "pink_concrete", "licht": "pink_concrete_powder", "wit": "white_concrete_powder", "hart": "yellow_concrete"},
                          box([2, 0, 3], [5, 1.4, 14], "roze"), box([11, 0, 3], [14, 1.4, 14], "roze"), box([4, 0, 1], [12, 1.4, 4], "licht"),
                          *[e for x, z in ((3.5, 12.5), (3.5, 7.5), (5.5, 2.5), (10.5, 2.5), (12.5, 7.5), (12.5, 12.5))
                            for e in (box([x - 2, 1.4, z - 1], [x + 2, 2.6, z + 1], "wit"), box([x - 1, 1.4, z - 2], [x + 1, 2.6, z + 2], "wit"),
                                      box([x - .7, 2.6, z - .7], [x + .7, 3.2, z + .7], "hart"))]),
    "vr_pp_lampje": model({"lamp": "redstone_lamp", "dak": "pink_concrete", "hout": "cherry_planks", "goud": "gold_block"},
                          box([4, 0, 4], [12, 1.5, 12], "hout"), box([5, 1.5, 5], [11, 9, 11], "lamp"), box([3.5, 9, 3.5], [12.5, 10.5, 12.5], "dak"),
                          box([5, 10.5, 5], [11, 12, 11], "dak"), box([7, 12, 7], [9, 13.5, 9], "goud")),
    "vr_pp_eitje": model({"blauw": "light_blue_concrete_powder", "wit": "white_concrete_powder", "roze": "pink_concrete_powder"},
                         box([5, 0, 5], [11, 1.5, 11], "wit"), box([4, 1.5, 4], [12, 8, 12], "blauw"), box([4.5, 8, 4.5], [11.5, 11, 11.5], "blauw"),
                         box([5.5, 11, 5.5], [10.5, 13, 10.5], "wit"), box([3.8, 3, 6], [12.2, 5, 8], "roze"), box([7.5, 5.5, 3.8], [9.5, 7.5, 12.2], "wit")),
}

# item -> (Dutch, English) name (nobody ever has one)
NAMEN = {"vr_nl_dobber": ("Rood dobbertje", "Red Float"), "vr_nl_veertje": ("Pluimveertje", "Plume Feather"),
         "vr_nl_bloemetjes": ("Bosje bloemetjes", "Bunch of Flowers"), "vr_pp_herinnering": ("Herinnering", "Memory"),
         "vr_pp_spaak": ("Houten spaak", "Wooden Spoke"), "vr_pp_kopje": ("Theekopje", "Teacup"), "vr_pp_hoefje": ("Bloemenhoefje", "Flower Hoofprint"),
         "vr_pp_lampje": ("Uitgegaan lampje", "Unlit Little Lamp"), "vr_pp_eitje": ("Bubbeleitje", "Bubble Egg")}

# objective -> (look, (tip nl, tip en), {spot: (place nl, place en)})
MERK = {"item": "", "stand": "grond"}
NL = {
    "teller:z7_nl_dobber": ({"item": "guhs:vr_nl_dobber", "kleur": "FF5050", "schaal": 0.8}, ("dobbertje oprapen", "pick up the float"),
                            {"dobber_1": ("het strandje oostelijk van de steiger", "the little beach east of the jetty")}),
    "teller:z7_nl_bloemen": ({"item": "guhs:vr_nl_bloemetjes", "kleur": "FF9AC8"}, ("bloemetjes plukken", "pick the flowers"),
                             {"bloemen_1": ("zuidoostkant van de bloemenweide", "south-east side of the flower meadow"),
                              "bloemen_2": ("noordwestkant van de bloemenweide", "north-west side of the flower meadow"),
                              "bloemen_3": ("bij de bijenkorf", "by the beehive")}),
    "teller:z7_nl_veren": ({"item": "guhs:vr_nl_veertje", "kleur": "FFFFFF"}, ("veertje oprapen", "pick up the feather"),
                           {"veren_1": ("in de stal, op de waterbak", "in the stable, on the water trough"),
                            "veren_2": ("achter de noordmuur van de stal", "behind the stable's north wall"),
                            "veren_3": ("het gras ten noorden van de stal", "the grass north of the stable")}),
    "poi:z7_nl_kist": ({"item": "minecraft:chest", "kleur": "FFC860", "schaal": 1.5, "hoog": -0.56}, ("kist met dadels oppakken", "pick up the chest of dates"),
                       {"kist": ("het zandstrandje links van de grote brug, zuidoever", "the sandy bank left of the big bridge, south side")}),
    "poi:z7_nl_uitkijktoren": (dict(MERK, kleur="FFD24A"), ("boven op de toren rondkijken", "look around on top of the tower"),
                               {"plek": ("boven op de uitkijktoren", "on top of the lookout tower")}),
    **{f"poi:z7_nl_baan_{i}": (dict(MERK, kleur="9AFF9A"), ("erlangs rijden op je Pluimguh", "ride past on your Plumeguh"), {f"z7_nl_baan_{i}": p})
       for i, p in ((1, ("de slalom", "the slalom")), (2, ("de westbocht", "the west bend")), (3, ("het zuidelijke rechte stuk", "the south straight")),
                    (4, ("de start", "the start")))},
}
PP = {
    "teller:pp_herinnering": ({"item": "guhs:vr_pp_herinnering", "kleur": "FFD24A", "schaal": 0.8, "plek": {"herinnering_1": {"dx": -1.2}}},
                              ("herinnering bekijken", "look at the memory"),
                              {"herinnering_1": ("onder de Wensboom", "under the Wensboom"),
                               "herinnering_2": ("zuidkant van de Muisjesheuvels", "south side of the Muisjesheuvels"),
                               "herinnering_3": ("achter de groene kaaskraam", "behind the green cheese stall")}),
    "teller:pp_spaken": ({"item": "guhs:vr_pp_spaak", "kleur": "C8966A"}, ("spaak oprapen", "pick up the spoke"),
                         {"spaken_1": ("in de Muisjesmolen", "inside the Muisjesmolen"),
                          "spaken_2": ("achter de gele kaaskraam", "behind the yellow cheese stall"),
                          "spaken_3": ("achter de lichtblauwe kaaskraam", "behind the light blue cheese stall")}),
    "teller:pp_kopjes": ({"item": "guhs:vr_pp_kopje", "kleur": "9AD8FF", "schaal": 0.8}, ("kopje oprapen", "pick up the teacup"),
                         {"kopjes_1": ("het oostelijke kopjeshuisje", "the eastern teacup house"),
                          "kopjes_2": ("het zuidelijke kopjeshuisje", "the southern teacup house"),
                          "kopjes_3": ("het noordoostelijke kopjeshuisje", "the north-eastern teacup house"),
                          "kopjes_4": ("het westelijke kopjeshuisje", "the western teacup house")}),
    "teller:pp_bloemspoor": ({"item": "guhs:vr_pp_hoefje", "kleur": "FF9AC8"}, ("bloemenhoefje bekijken", "look at the flower hoofprint"),
                             {"bloemspoor_1": ("vlak bij Madelief", "close to Madelief"),
                              "bloemspoor_2": ("noordwesthoek van de bloemenvelden", "north-west corner of the flower fields"),
                              "bloemspoor_3": ("westkant van de bloemenvelden", "west side of the flower fields"),
                              "bloemspoor_4": ("zuidwesthoek van de bloemenvelden", "south-west corner of the flower fields")}),
    "teller:pp_lampjes": ({"item": "guhs:vr_pp_lampje", "kleur": "FFF09A", "plek": {"lampjes_1": {"dx": 1.2}, "lampjes_2": {"dx": 1.5}, "lampjes_5": {"hoog": -0.5}}},
                          ("lampje aansteken", "light the little lamp"),
                          {"lampjes_1": ("onder de Wensboom", "under the Wensboom"),
                           "lampjes_2": ("naast het lampenmuisje", "next to the lamp mouse"),
                           "lampjes_3": ("oostkant van het Wensboomeiland", "east side of the Wensboom island"),
                           "lampjes_4": ("het water bij het picknickkleed", "the waterside by the picnic blanket"),
                           "lampjes_5": ("het lelie-eilandje", "the lily island")}),
    "poi:pp_wensboom": (dict(MERK, kleur="FF9AC8"), ("een wens doen (kom dichtbij)", "make a wish (come close)"), {"plek": ("de Wensboom", "the Wensboom")}),
    "poi:pp_plonsjesrots": (dict(MERK, kleur="9AF0E0"), ("rustig rondkijken", "look around quietly"), {"plek": ("de Plonsjesrots", "the Plonsjesrots")}),
    **{f"poi:pp_deurtje_{i}": (dict(MERK, kleur="FFC860"), ("naambordje lezen", "read the nameplate"), {f"pp_deurtje_{i}": p})
       for i, p in ((1, ("het westelijke deurtje", "the western little door")), (2, ("het zuidelijke deurtje", "the southern little door")),
                    (3, ("het noordoostelijke deurtje", "the north-eastern little door")))},
    "poi:pp_bellendraaknest": (dict(MERK, kleur="C8A0FF", puzzel=True), ("het nest bekijken", "look at the nest"),
                               {"pp_bellendraaknest": ("het kaasknabbelbergje", "the cheese nibble heap")}),
    "pp:wieg": (dict(MERK, kleur="FFB8D8"), ("sluipen naast het wiegje, op en neer", "sneak next to the cradle, up and down"), {"plek": ("het wiegje", "the cradle")}),
    "pp:warm": ({"item": "guhs:vr_pp_eitje", "kleur": "9FE0FF"}, ("vlak naast het eitje blijven staan", "stay right next to the egg"),
                {"plek": ("het bubbeleitje", "the bubble egg")}),
    "pp:rust_bad": (dict(MERK, kleur="9AD8FF"), ("stil liggen in het water", "lie still in the water"), {"plek": ("het bubbelbad", "the bubble bath")}),
    "pp:rust_hangmat": (dict(MERK, kleur="FFC8A0"), ("drie tellen stil blijven staan", "stand still for three seconds"),
                        {"hangmat_1": ("de westelijke hangmat", "the western hammock"), "hangmat_2": ("de oostelijke hangmat", "the eastern hammock")}),
    "pp:plonsje_gevoerd": (dict(MERK, kleur="9AF0E0"), ("sta stil met een hapje in je hand", "stand still with a snack in your hand"),
                           {"plek": ("de Plonsjesrots", "the Plonsjesrots")}),
    "pp:geaaid_wolkenschaapje": ({"item": "", "stand": "zweef", "kleur": "FFFFFF"}, ("wolkenschaapje aaien", "pet the cloud sheep"),
                                 {"wolkenschaapje": ("de Wolkenweide", "the Wolkenweide")}),
    "pp:geaaid_pluiseenhoorntje": ({"item": "", "stand": "zweef", "kleur": "FF9AC8"}, ("heel rustig aaien", "pet very calmly"),
                                   {"pluiseenhoorntje": ("de wei ten westen van de bloemenvelden", "the meadow west of the flower fields")}),
    "pp:geaaid_bellendraakje": ({"item": "", "stand": "zweef", "kleur": "C8A0FF"}, ("Bellendraakje aaien", "pet the Bellendraakje"),
                                {"bellendraakje": ("een Bellendraakje", "a Bellendraakje")}),
    "pp:geaaid_glimfeetje": ({"item": "", "stand": "zweef", "kleur": "FFF09A"}, ("Glimfeetje aaien", "pet the Glimfeetje"),
                             {"glimfeetje": ("een Glimfeetje", "a Glimfeetje")}),
    "pp:bel_geplopt": ({"item": "", "stand": "zweef", "kleur": "9FE0FF"}, ("zeepbel ploppen", "pop the soap bubble"),
                       {"bel": ("een zeepbel", "a soap bubble"), "bellendraakje": ("bij het Bellendraakje", "by the Bellendraakje")}),
}


# Plonsje got something it does not eat (PpPlonsje.lustNiet)
BAH = [
    ("Plonsje snuffelt aan %s, trekt zijn neusje op en blaast een bel. Liever een Piepkers, Piepkaasje, kaasknabbels of iets dat je zelf gekookt hebt!",
     "Plonsje sniffs at %s, wrinkles his nose and blows a bubble. Rather a Piepkers, Piepkaasje, cheese nibbles or something you cooked yourself!"),
    ("Plonsje likt aan %s. 'Blub?' Dat is geen hapje. Een Piepkers (bloesemboomgaard), Piepkaasje, kaasknabbels of zelfgekookt eten wel!",
     "Plonsje licks %s. 'Blub?' That is no snack. A Piepkers (blossom orchard), Piepkaasje, cheese nibbles or home-cooked food is!"),
    ("Plonsje kijkt naar %s, dan naar jou, dan weer weg. Zijn buikje knort. Piepkers? Piepkaasje? Kaasknabbels? Iets uit je eigen pannetje?",
     "Plonsje looks at %s, then at you, then away. His tummy rumbles. Piepkers? Piepkaasje? Cheese nibbles? Something from your own little pan?"),
]


def _lees(p):
    with open(p, encoding="utf-8") as f:
        return json.load(f)


def _schrijf(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(o, f, indent=2, ensure_ascii=False)
        f.write("\n")


def teksten():
    t = {"item.guhs." + k: v for k, v in NAMEN.items()}
    t.update({"vadsrijk.pp_wezens.plonsje.bah.%d" % i: v for i, v in enumerate(BAH, 1)})
    for d in (NL, PP):
        for doel, (_look, tip, plekken) in d.items():
            s = doel.replace(":", ".")
            t[V + "tip." + s] = tip
            for id, x in plekken.items():
                t[V + "plek." + s + "." + id] = x
    return t


def main():
    for id, m in MODELLEN.items():
        _schrijf(os.path.join(A, "models", "item", id + ".json"), m)
        _schrijf(os.path.join(A, "items", id + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + id}})
    for naam, d in (("nl", NL), ("pp", PP)):
        _schrijf(os.path.join(DATA, naam + ".json"), {k: v[0] for k, v in d.items()})
    t = teksten()
    for taal, i in (("nl_nl", 0), ("en_us", 1)):
        p = os.path.join(A, "lang", taal + ".json")
        o = _lees(p)
        for k, v in t.items():
            o[k] = v[i]
        _schrijf(p, o)
    p = os.path.join("tools", "lang", "en", "c490_vr_vindbaar_nlpp.json")
    en = _lees(p) if os.path.exists(p) else {}
    en.update({k: v[1] for k, v in t.items()})
    import vadsrijk_nl_leven
    import vadsrijk_pp_leven
    en.update({**vadsrijk_nl_leven.EN, **vadsrijk_pp_leven.EN})   # (so apply_en.py keeps them)
    _schrijf(p, dict(sorted(en.items())))
    print(len(MODELLEN), "models,", len(NL) + len(PP), "looks,", len(t), "texts")


if __name__ == "__main__":
    main()
