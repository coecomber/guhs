#!/usr/bin/env python3
"""1.11.6 "Vindbaar", zones 1 + 2: the quest objects (looks, small item models, texts) and the texts / targets of older objectives
that were unclear or did not match the map (OUD, DOEL_PLEK: also read by vadsrijk_npc.py and vadsrijk_z2_npc.py).

    python tools/features/vadsrijk_vondst_z12.py      (from the project root) writes everything below into src/main/resources
"""
import json
import os

T, PL = "vadsrijk.vondst.tip.", "vadsrijk.vondst.plek."

# ---------------------------------------------------------------------------------------------------------------------------
# looks (VondstLook): "muur" = exactly at the spot (the middle of the model is at pos + hoog), so no floor search can move it
# ---------------------------------------------------------------------------------------------------------------------------
ROZE, PAARS, GOUD, BLAUW = "FF7AB8", "B06CFF", "FFD24A", "7AD7FF"


def ding(item, schaal=1.0, hoog=None, **m):
    """One of our own models (16 px = one block, standing on its floor)."""
    return {"item": "guhs:vr_vondst_" + item, "stand": "muur", "schaal": schaal, "hoog": round(0.5 * schaal if hoog is None else hoog, 3), **m}


def merk(kleur=GOUD, hoog=0.4, **m):
    """Only the mark and the tip: the thing is already there."""
    return {"item": "", "stand": "muur", "kleur": kleur, "hoog": hoog, **m}


Z1 = {
    # (the plushes are real blocks of the map: the mark and the click are on them)
    "knuffel": merk(ROZE),
    "aanwijzing": {"item": "", "stand": "muur", "kleur": PAARS, "puzzel": True, "plek": {
        # (it lies in the pit of the stall, between the barrels: high enough to click over them)
        "pluisplukje": ding("pluisplukje", 0.9, 0.6, gebied="gebied:zwamzoet"),
        "pootjes": ding("pootjes", 1.0, 0.57, gebied="gebied:haven"),
        "vermomming": ding("vermomming", 1.0, 0.57, gebied="gebied:sporenwoud"),
        "krassen": ding("strootje", 1.0, 0.57, gebied="gebied:druipgrotten"),
        "uitkijkpost": ding("kijker", 1.0, 0.57, gebied="gebied:zwamzoet")}},
    "quiz:elementen": merk(hoog=0.3),
    "opruimen:verkocht": merk(hoog=0.3),
    "opruimen:ontmanteld": merk(hoog=0.3),
    "knuffelkamp": merk(),
    "klodderweide": merk(),
    "sporenwoud": merk(),
    "druipgrotten": merk(),
    "zwamtempel:deur": merk(hoog=1.2, dx=2.0, dz=-3.1),
    # (no mark on Akim and none on the deer's clearing: they would give the secret away before its step)
    "poi:tempelpoort": merk(hoog=1.2, dx=2.0, dz=-3.1),
    "poi:dobberhoed": merk(hoog=0.2),
    "poi:tuba": merk(hoog=1.9),
    "poi:litteken_weide": {"item": "", "stand": "grond", "kleur": PAARS},
    "poi:litteken_woud": {"item": "", "stand": "grond", "kleur": PAARS},
    "poi:kristalkamer": merk(PAARS),
    "poi:hert_lantaarn_1": ding("lantaarn", 1.2, kleur=GOUD),
    "poi:hert_lantaarn_2": ding("lantaarn", 1.2, kleur=GOUD),
    "poi:hert_lantaarn_3": ding("lantaarn", 1.2, kleur=GOUD, dx=-1.0),
}
_IJS = ["snow", "pinguh", "wolk", "mint", "normal", "teckel", "starry", "choco", "glitter", "rainbow"]
Z2 = {
    # (a plush that sticks out of the ice; a plush model is 0.8 of a block in this view, 12.5 px high)
    "teller:z2_knuffels": {"item": "guhs:knuffel_snow", "stand": "muur", "kleur": ROZE, "schaal": 1.1, "hoog": 0.3,
                           "plek": {f"ijs_{i + 1}": {"item": "guhs:knuffel_" + s} for i, s in enumerate(_IJS)}},
    "teller:z2_aanwijzingen": {"item": "", "stand": "muur", "kleur": PAARS, "puzzel": True, "plek": {
        "olievlek": ding("olievlek", 1.5, gebied="gebied:z2_splinterkloof"),
        "bouwtekening": ding("bouwtekening", 1.1, gebied="gebied:z2_splinterkloof"),
        "boorgaten": ding("boorgat", 1.4, gebied="gebied:z2_galmhellingen"),
        # (the spot itself is on the awning over the workshop's yard: the bin stands under it, by the wall next to the door)
        "boorschema": ding("prullenbak", 0.9, -2.55, dx=-1.0, dz=-1.0, gebied="gebied:z2_kandijkom"),
        "warme_spleet": ding("spleet", 1.2, gebied="gebied:z2_splinterkloof")}},
    "z2_kandijkom|z2_kandijkom_dok": merk(hoog=0.3),
    "z2_galmhellingen": merk(),
    "poi:z2_meer_scheur": merk(BLAUW),
    "poi:z2_schaatsvijver": merk(BLAUW),
    "poi:z2_naald_do": {"item": "", "stand": "grond", "kleur": BLAUW},
    "poi:z2_naald_re": {"item": "", "stand": "grond", "kleur": BLAUW},
    "poi:z2_naald_mi": {"item": "", "stand": "grond", "kleur": BLAUW},
    "poi:z2_wolfje": ding("wolfje", 0.9, kleur=BLAUW),
    "poi:z2_gondel_top": merk(hoog=0.3),
}

# (quest, objective index) -> the explicit target (QuestPlek) it now has
DOEL_PLEK = {
    ("hq03b_elementen", 0): "npc:trainer_magier", ("hq03c_opruimen", 0): "npc:kok", ("hq03c_opruimen", 1): "npc:rekruteerder",
    ("hq04_kampvuur", 0): "poi:kampplein", ("hq07_littekens", 0): "poi:litteken_weide", ("hq08_sporenwoud", 0): "poi:litteken_woud",
    ("hq10_zwamtempel", 1): "poi:tempelpoort", ("hq11_opperzwam", 0): "poi:tempelpoort", ("k01_dobber", 0): "poi:dobberhoed",
    ("z06_tulpen", 0): "poi:litteken_weide", ("z07_tuba", 0): "poi:tuba", ("z09_kristal", 0): "poi:kristalkamer",
    ("z15_lichtjes", 0): "poi:kampvuur_weide_1", ("z15_lichtjes", 1): "poi:kampvuur_woud_1", ("z15_lichtjes", 2): "poi:grotkamp",
    ("rijdier_knuffelhert", 0): "poi:hert_lantaarn_1", ("rijdier_knuffelhert", 1): "poi:hert_lantaarn_2",
    ("rijdier_knuffelhert", 2): "poi:hert_lantaarn_3",
    ("geheim_spion", 0): "gebied:zwamzoet",
    ("z2_geheim_boormeester", 0): "gebied:z2_splinterkloof",
}

# ---------------------------------------------------------------------------------------------------------------------------
# new texts: (Dutch, English)
# ---------------------------------------------------------------------------------------------------------------------------
NIEUW = {}


def tip(doel, nl, en):
    NIEUW[T + doel.replace(":", ".")] = (nl, en)


def plek(doel, **namen):
    for id, v in namen.items():
        NIEUW[PL + doel.replace(":", ".") + "." + id] = v


tip("knuffel", "verloren knuffel oppakken", "pick up the lost plushie")
plek("knuffel",
     vuurtoren=("bij de vuurtoren van Knuffelkamp", "by Camp Snuggle's lighthouse"),
     tentje=("in het gras ten oosten van het kampvuur van Knuffelkamp", "in the grass east of Camp Snuggle's campfire"),
     plein=("westkant van Zwamzoet, ten noorden van de smidse", "west side of Shroomsbury, north of the smithy"),
     steeltje=("noordoosthoek van Zwamzoet", "northeast corner of Shroomsbury"),
     haven=("oostkant van De Haven", "east side of the Harbor"),
     slaapheuvel=("midden in de Klodderweide, bij de grote heuvel", "in the middle of the Blob Meadow, by the big hill"),
     weidevijver=("oostkant van de Klodderweide, voorbij het kampvuur", "east side of the Blob Meadow, past the campfire"),
     holle_boom=("noorden van het Sporenwoud", "north of the Sporewood"),
     druipnis=("zuidelijke ingang van de Druipgrotten", "south entrance of the Drip Caves"),
     tempeltrap=("trap van de Zwamtempel", "stairs of the Shroom Temple"))
tip("aanwijzing", "aanwijzing bekijken", "inspect the clue")
plek("aanwijzing",
     pluisplukje=("onder de kaaskraam van Akim, in Zwamzoet", "under Akim's cheese stall, in Shroomsbury"),
     pootjes=("pakhuis van De Haven", "warehouse of the Harbor"),
     vermomming=("holle paddenstoel in het Sporenwoud", "hollow mushroom in the Sporewood"),
     krassen=("kristalkamer in de Druipgrotten", "crystal chamber in the Drip Caves"),
     uitkijkpost=("bovenop de oostzwam van Zwamzoet", "on top of Shroomsbury's east shroom"))
tip("quiz:elementen", "met Opa Sterrenstof praten en zijn vraag beantwoorden", "talk to Grandpa Stardust and answer his question")
tip("opruimen:verkocht", "met de kok praten en een oud stuk verkopen", "talk to the cook and sell an old piece")
tip("opruimen:ontmanteld", "met de sergeant praten en een oud stuk ontmantelen", "talk to the sergeant and salvage an old piece")
for _d in ("knuffelkamp", "klodderweide", "sporenwoud", "druipgrotten", "z2_galmhellingen"):
    tip(_d, "kampvuur aansteken (rechtsklik op het vuur)", "light the campfire (right-click the fire)")
tip("zwamtempel:deur", "rechtsklik op de grote deur", "right-click the great door")
tip("poi:tempelpoort", "de grote tempeldeur", "the great temple door")
tip("poi:dobberhoed", "het hoedje van Visser Dobber", "Fisher Bobber's hat")
tip("poi:tuba", "de tuba van Muzikant Mo", "Musician Mo's tuba")
tip("poi:litteken_weide", "het litteken bekijken (loop erheen)", "inspect the scar (walk up to it)")
tip("poi:litteken_woud", "het litteken bekijken (loop erheen)", "inspect the scar (walk up to it)")
tip("poi:kristalkamer", "de verborgen kristalkamer", "the hidden crystal chamber")
for _i in (1, 2, 3):
    tip(f"poi:hert_lantaarn_{_i}", "lantaarn aansteken (kom erbij staan)", "light the lantern (stand next to it)")
tip("teller:z2_knuffels", "knuffel uit het ijs bevrijden", "free the plushie from the ice")
plek("teller:z2_knuffels",
     ijs_1=("zuidoosten van het meer, bij de ijsschotsen", "southeast of the lake, by the ice floes"),
     ijs_2=("noorden van het meer, bij de scheur", "north of the lake, by the crack"),
     ijs_3=("westen van het meer", "west of the lake"),
     ijs_4=("noordwesten van het meer", "northwest of the lake"),
     ijs_5=("noordoosten van het meer", "northeast of the lake"),
     ijs_6=("zuidwesten van het meer", "southwest of the lake"),
     ijs_7=("helemaal in het noorden van het meer", "the far north of the lake"),
     ijs_8=("oosten van het meer", "east of the lake"),
     ijs_9=("helemaal in het westen van het meer", "the far west of the lake"),
     ijs_10=("midden op het meer", "middle of the lake"))
tip("teller:z2_aanwijzingen", "boorspoor bekijken", "inspect the drill track")
plek("teller:z2_aanwijzingen",
     olievlek=("bij de boortoren in het oosten van de Splinterkloof", "by the drill tower in the east of the Splinter Gorge"),
     bouwtekening=("bij de boortoren in het westen van de Splinterkloof", "by the drill tower in the west of the Splinter Gorge"),
     boorgaten=("voet van het lawinepad op de Galmhellingen", "foot of the avalanche path on the Echo Slopes"),
     boorschema=("bij de werkplaats van de uitvinder in Kandijkom", "by the inventor's workshop in Sugarbowl"),
     warme_spleet=("bodem van de Splinterkloof, bij de trap in het midden", "bottom of the Splinter Gorge, by the stairs in the middle"))
tip("z2_kandijkom|z2_kandijkom_dok", "met Stuurguh Zeppie naar Kandijkom vliegen", "fly to Sugarbowl with Pilotguh Zeppy")
tip("poi:z2_meer_scheur", "de scheur bekijken (loop erheen)", "inspect the crack (walk up to it)")
tip("poi:z2_schaatsvijver", "op het ijs gaan staan", "stand on the ice")
for _n in ("do", "re", "mi"):
    tip("poi:z2_naald_" + _n, f"zingen: {_n} (kom bij de naald staan)", f"sing: {_n} (stand by the spire)")
tip("poi:z2_wolfje", "het wolfje (loop er rustig heen)", "the little wolf (walk up to it gently)")
tip("poi:z2_gondel_top", "met Gondelguh Kabeltje praten en de gondel nemen", "talk to Gondolaguh Cable and take the gondola")

# ---------------------------------------------------------------------------------------------------------------------------
# older texts that were unclear or wrong: (Dutch, English)
# ---------------------------------------------------------------------------------------------------------------------------
OUD = {}
Q = "vadsrijk.npc.q."


def oud(q, wat, nl, en):
    OUD[Q + q + "." + wat] = (nl, en)


def doel(q, i, nl, en):
    oud(q, f"doel.{i}", nl, en)


doel("hq01_welkom", 0, "Loop naar het kampvuur op het kampplein, midden in Knuffelkamp",
     "Walk to the campfire on the camp square, in the middle of Camp Snuggle")
doel("hq02_pad", 0, "Kies een klasse bij Zuster Zachtjes, bij het tempeltje in het zuidwesten",
     "Choose a class with Sister Softly, by the little temple in the southwest")
doel("hq03_poppen", 0, "Mep 6 keer op een trainingspop op het trainingsveld (linkermuisknop)",
     "Bop a training dummy on the training field 6 times (left mouse button)")
doel("hq03b_elementen", 0, "Praat met Opa Sterrenstof op het trainingsveld en beantwoord zijn elementenvraag",
     "Talk to Grandpa Stardust on the training field and answer his element question")
doel("hq03c_opruimen", 0, "Praat met Kok Knapperkorst en verkoop een oud stuk in zijn kampwinkeltje",
     "Talk to Cook Crispycrust and sell an old piece at his camp shop")
doel("hq03c_opruimen", 1, "Praat met Sergeant Pluizebol en ontmantel een oud stuk in de kampsmidse",
     "Talk to Sergeant Fluffball and salvage an old piece at the camp smithy")
doel("hq04_kampvuur", 0, "Steek het kampvuur op het kampplein aan (rechtsklik op het vuur)",
     "Light the campfire on the camp square (right-click the fire)")
doel("hq05_klodderreus", 0, "Vrolijk de Grauwe Klodderreus op bij de kampvijver, in het oosten van Knuffelkamp",
     "Cheer up the Gray Blob Giant by the camp pond, in the east of Camp Snuggle")
doel("hq06_zwamzoet", 0, "Vlieg naar Zwamzoet: praat met Kapitein Wolkewiet op de oostelijke steiger",
     "Fly to Shroomsbury: talk to Captain Cloudwhistle on the east pier")
doel("hq06_zwamzoet", 1, "Meld je bij Grootmeester Vadsvoet in de ordetempel, bovenop de hoogste zwam (neem de lift)",
     "Report to Grandmaster Chonkfoot in the Order temple, on top of the tallest shroom (take the lift)")
doel("hq07_littekens", 0, "Onderzoek het litteken: loop naar de grijze plek in het zuiden van de Klodderweide",
     "Investigate the scar: walk to the gray patch in the south of the Blob Meadow")
doel("hq07_littekens", 1, "Vrolijk 8 wezens op in de Klodderweide, ten oosten van Zwamzoet",
     "Cheer up 8 creatures in the Blob Meadow, east of Shroomsbury")
doel("hq07_littekens", 2, "Verzamel 5 plukjes grauwe pluis van wezens in de Klodderweide",
     "Collect 5 tufts of gray fluff from creatures in the Blob Meadow")
doel("hq08_sporenwoud", 0, "Onderzoek het litteken: loop naar de grijze plek in het zuiden van het Sporenwoud",
     "Investigate the scar: walk to the gray patch in the south of the Sporewood")
doel("hq08_sporenwoud", 1, "Vrolijk 12 wezens op in het Sporenwoud, ten westen van Zwamzoet",
     "Cheer up 12 creatures in the Sporewood, west of Shroomsbury")
doel("hq08_sporenwoud", 2, "Praat met Boswachter Mos bij het kampvuur aan de oostrand van het Sporenwoud",
     "Talk to Ranger Moss by the campfire on the east edge of the Sporewood")
doel("hq09_druipgrotten", 0, "Ga naar de Druipgrotten, ten noordwesten van Zwamzoet", "Go to the Drip Caves, northwest of Shroomsbury")
doel("hq09_druipgrotten", 1, "Vrolijk 12 wezens op in de Druipgrotten", "Cheer up 12 creatures in the Drip Caves")
doel("hq09_druipgrotten", 2, "Praat diep in de Druipgrotten met Mijnwerker Mopje en loop samen naar het kampvuur bij de grotingang",
     "Talk to Miner Giggles deep in the Drip Caves and walk together to the campfire by the cave entrance")
doel("hq10_zwamtempel", 0, "Ga naar de berg van de Zwamtempel, in het noordoosten", "Go to the mountain of the Shroom Temple, in the northeast")
doel("hq10_zwamtempel", 1, "Loop naar de grote tempeldeur, bovenop de berg", "Walk to the great temple door, on top of the mountain")
doel("hq10_zwamtempel", 2, "Praat met Tempelwachter Steeltje bij de grote tempeldeur", "Talk to Temple Guard Stalky by the great temple door")
doel("hq11_opperzwam", 0, "Rechtsklik op de grote deur van de Zwamtempel, bovenop de berg",
     "Right-click the great door of the Shroom Temple, on top of the mountain")
doel("hq11_opperzwam", 1, "Vrolijk 15 wezens op in de Zwamtempel", "Cheer up 15 creatures in the Shroom Temple")
doel("hq11_opperzwam", 2, "Vrolijk de Opperzwam op, diep in de Zwamtempel", "Cheer up the Overshroom, deep in the Shroom Temple")
doel("hq12_schaduw", 0, "Breng het Mika-speldje naar Grootmeester Vadsvoet in de ordetempel van Zwamzoet",
     "Take the Mika pin to Grandmaster Chonkfoot in Shroomsbury's Order temple")
doel("k01_dobber", 0, "Zoek het rode hoedje van Visser Dobber bij de vuurtoren, in het noordwesten van Knuffelkamp (loop erheen)",
     "Find Fisher Bobber's red hat by the lighthouse, in the northwest of Camp Snuggle (walk up to it)")
doel("k02_uitzicht", 0, "Klim naar de vuurtoren op het klif, in het noordwesten van Knuffelkamp",
     "Climb up to the lighthouse on the cliff, in the northwest of Camp Snuggle")
doel("z01_wolletjes", 0, "Verzamel 6 bolletjes wol van wezens in de Klodderweide", "Collect 6 balls of wool from creatures in the Blob Meadow")
doel("z02_zwamtaart", 0, "Verzamel 5 zwamhoedjes van wezens in het Sporenwoud", "Collect 5 Little Shroom Caps from creatures in the Sporewood")
doel("z03_knuffels", 0, "Vind de 10 verloren knuffels (rechtsklik op een knuffel)", "Find the 10 lost plushies (right-click a plushie)")
oud("z03_knuffels", "tekst", "Kleine Kiki's tien knuffels zijn 'op avontuur' gegaan en liggen verspreid over het hele Vadsrijk. Zoek ze en pak ze op "
    "met rechtsklik!", "Little Kiki's ten plushies have gone 'on an adventure' and are scattered all over the Chonkdom. Find them and pick them up "
    "with a right-click!")
oud("z03_knuffels", "bezig", "Heb je ze al? Rechtsklik op een knuffel, dan heb je hem!", "Found them yet? Right-click a plushie and it's yours!")
oud("z03_knuffels", "aanbod.1", "Ze liggen overal. In het kamp, in de stad, in de wei, in het bos, bij de grotten... Wil jij ze zoeken en oppakken? "
    "Pleeeease?", "They're everywhere. In the camp, in the town, in the meadow, in the woods, by the caves... Will you find them and pick them up? "
    "Pleeeease?")
doel("z04_inspiratie", 0, "Klim bovenop de Klodderkijk, de rotsnaald in het noordoosten van de Klodderweide",
     "Climb to the top of the Blob Lookout, the rock spire in the northeast of the Blob Meadow")
doel("z04_inspiratie", 1, "Klim bovenop de Zwamnaald, de rotsnaald in het westen van het Sporenwoud",
     "Climb to the top of the Shroom Spire, the rock spire in the west of the Sporewood")
doel("z04_inspiratie", 2, "Klim bovenop de Haventand, de rotsnaald ten oosten van De Haven",
     "Climb to the top of the Harbor Tooth, the rock spire east of the Harbor")
doel("z05_post", 0, "Geef Oma Truus haar brief, op een bankje bij het plein van Zwamzoet", "Give Granny Trudy her letter, on a bench by Shroomsbury's square")
doel("z05_post", 1, "Geef Smid Hamerbol zijn brief, in de smidse van Zwamzoet", "Give Smith Hammerhead his letter, in Shroomsbury's smithy")
doel("z05_post", 2, "Geef Havenmeester Ankertje een brief, in het havenmeesterhuisje aan de westkant van Zwamzoet",
     "Give Harbormaster Anchor a letter, in the harbormaster's hut on the west side of Shroomsbury")
doel("z06_tulpen", 0, "Bekijk het litteken: loop naar de grijze plek in het zuiden van de Klodderweide",
     "Inspect the scar: walk to the gray patch in the south of the Blob Meadow")
doel("z06_tulpen", 1, "Vrolijk 10 wezens op in de Klodderweide", "Cheer up 10 creatures in the Blob Meadow")
doel("z07_tuba", 0, "Vind de gouden tuba bij de picknickplek in het zuidwesten van het Sporenwoud (loop erheen)",
     "Find the golden tuba by the picnic spot in the southwest of the Sporewood (walk up to it)")
oud("z07_tuba", "tekst", "Muzikant Mo heeft zijn tuba laten liggen bij een picknick diep in het Sporenwoud, helemaal in het zuidwesten.",
    "Musician Mo left his tuba behind at a picnic deep in the Sporewood, way down in the southwest.")
doel("z08_pluis", 0, "Verzamel 8 plukjes grauwe pluis van wezens, overal in het Vadsrijk", "Collect 8 tufts of gray fluff from creatures, anywhere in the Chonkdom")
doel("z09_kristal", 0, "Vind de verborgen kristalkamer, diep in het noordwesten van de Druipgrotten",
     "Find the hidden crystal chamber, deep in the northwest of the Drip Caves")
doel("z09_kristal", 1, "Verzamel 3 druppelkristallen van wezens in de Druipgrotten", "Collect 3 Droplet Crystals from creatures in the Drip Caves")
doel("z10_rammel", 0, "Praat met Ridder Rammel bij de zuidpoort en loop samen naar het eerste kampvuur van de Klodderweide",
     "Talk to Sir Rattle by the south gate and walk together to the first campfire of the Blob Meadow")
doel("z11_slijmgel", 0, "Verzamel 6 verse slijmdruppels van wezens in de Klodderweide", "Collect 6 Fresh Slime Drops from creatures in the Blob Meadow")
doel("z12_kleuren", 0, "Vrolijk 15 wezens op in de Klodderweide, ten oosten van Zwamzoet", "Cheer up 15 creatures in the Blob Meadow, east of Shroomsbury")
doel("z13_snurk", 0, "Vrolijk een elite op in de Klodderweide (een groot wezen met een gloeiende naam)",
     "Cheer up an elite in the Blob Meadow (a big creature with a glowing name)")
doel("z14_kistjes", 0, "Verzamel 4 kistjes van Kees van wezens in de Druipgrotten", "Collect 4 of Ted's Little Chests from creatures in the Drip Caves")
doel("z15_lichtjes", 0, "Steek een kampvuur aan in de Klodderweide (rechtsklik op het vuur)", "Light a campfire in the Blob Meadow (right-click the fire)")
doel("z15_lichtjes", 1, "Steek een kampvuur aan in het Sporenwoud (rechtsklik op het vuur)", "Light a campfire in the Sporewood (right-click the fire)")
doel("z15_lichtjes", 2, "Steek een kampvuur aan bij de Druipgrotten (rechtsklik op het vuur)", "Light a campfire by the Drip Caves (right-click the fire)")
doel("z16_verstoppertje", 0, "Vind Tap tussen de reuzenpaddenstoelen midden in het Sporenwoud (rechtsklik op Tap)",
     "Find Tap among the giant mushrooms in the middle of the Sporewood (right-click Tap)")
doel("z17_koning", 0, "Vrolijk Koning Klodder op in zijn arena, midden in de Klodderweide", "Cheer up King Blob in his arena, in the middle of the Blob Meadow")
doel("z18_premie_woud", 0, "Vrolijk 25 wezens op in het Sporenwoud, ten westen van Zwamzoet", "Cheer up 25 creatures in the Sporewood, west of Shroomsbury")
doel("z19_premie_grotten", 0, "Vrolijk 25 wezens op in de Druipgrotten, ten noordwesten van Zwamzoet",
     "Cheer up 25 creatures in the Drip Caves, northwest of Shroomsbury")
doel("z20_premie_tempel", 0, "Vrolijk 25 wezens op in de Zwamtempel, op de berg in het noordoosten",
     "Cheer up 25 creatures in the Shroom Temple, on the mountain in the northeast")
doel("rijdier_hoedhupper", 0, "Vind de Schaapjeswei, in het zuidoosten van de Klodderweide", "Find the Lamb Meadow, in the southeast of the Blob Meadow")
doel("rijdier_hoedhupper", 1, "Verzamel 5 wortelzwammen van wezens in het Sporenwoud", "Collect 5 Root Shrooms from creatures in the Sporewood")
for _i, _nl, _en in ((0, "in het zuidoosten van", "in the southeast of"), (1, "midden in", "in the middle of"),
                     (2, "in het noordwesten van", "in the northwest of")):
    doel("rijdier_knuffelhert", _i, f"Ga bij de lantaarn staan om hem aan te steken, bij de lichtstraal {_nl} het Sporenwoud",
         f"Stand next to the lantern to light it, by the lightbeam {_en} the Sporewood")
doel("rijdier_knuffelhert", 3, "Volg de glimmende hoefjes naar de verborgen open plek, in het westen van het Sporenwoud",
     "Follow the glowing little hoofprints to the hidden clearing, in the west of the Sporewood")
doel("geheim_spion", 0, "Vind de vijf aanwijzingen (rechtsklik erop): in Zwamzoet, De Haven, het Sporenwoud en de Druipgrotten",
     "Find the five clues (right-click them): in Shroomsbury, the Harbor, the Sporewood and the Drip Caves")
doel("geheim_spion", 1, "Ontmasker Akim de Kaasguh bij zijn kaaskraam, aan de westkant van het plein van Zwamzoet (rechtsklik op hem)",
     "Unmask Akim the Cheese Guh at his cheese stall, on the west side of Shroomsbury's square (right-click him)")
OUD["vadsrijk.npc.plek.poi.kristalkamer"] = ("in het verste noordwestelijke hoekje van de Druipgrotten, diep onder de grond",
                                             "in the farthest northwest corner of the Drip Caves, deep underground")

# zone 2 (the map is smaller since the rebuild: several directions were still those of the old map)
doel("z2_hq01_splinterpieken", 0, "Vlieg met Stuurguh Zeppie vanuit De Haven naar Kandijkom (praat met hem)",
     "Fly with Pilotguh Zeppy from the Harbor to Sugarbowl (talk to him)")
doel("z2_hq01_splinterpieken", 1, "Praat met Cafébaas Mallow in het chocomelkcafé aan de zuidwestkant van het plein van Kandijkom",
     "Talk to Café Owner Mallow in the cocoa café on the southwest side of Sugarbowl's square")
doel("z2_hq02_kandijkom", 0, "Praat met Burgemeester Kandij aan de noordkant van het plein van Kandijkom",
     "Talk to Mayor Candy on the north side of Sugarbowl's square")
doel("z2_hq02_kandijkom", 1, "Meld je bij Kapitein Kwarts van de Kristalwacht, bij het questbord aan de noordoostkant van het plein van Kandijkom",
     "Report to Captain Quartz of the Crystal Guard, by the quest board on the northeast side of Sugarbowl's square")
doel("z2_hq03_galmhellingen", 0, "Steek het kampvuur aan bij Berggids Klimpoot (rechtsklik op het vuur): door de oostpoort van Kandijkom, dan het pad "
     "omhoog naar de westrand van de Galmhellingen", "Light the campfire by Mountain Guide Climbpaw (right-click the fire): through Sugarbowl's East Gate, "
     "then up the path to the western edge of the Echo Slopes")
for _i, _nl, _en in ((1, "Schaatser Zwier: rechtsklik op het grauwe kristal midden op het ijs van het meer",
                      "Skater Swirl: right-click the gray crystal in the middle of the lake's ice"),
                     (2, "Visser Snoek: rechtsklik op het grauwe kristal bij de ijsschotsen in het zuiden van het meer",
                      "Fisher Pike: right-click the gray crystal by the ice floes in the south of the lake"),
                     (3, "Knuffelmaker Pluk: rechtsklik op het grauwe kristal aan de westkant van het ijs",
                      "Plushmaker Pip: right-click the gray crystal on the west side of the ice"),
                     (4, "Kleine IJsje: rechtsklik op het grauwe kristal op het eilandje midden in het meer, naast Wak",
                      "Little Icy: right-click the gray crystal on the little island in the middle of the lake, next to Holey")):
    doel("z2_hq06_versteend", _i, "Bevrijd " + _nl, "Free " + _en)
doel("z2_hq07_onder_het_ijs", 2, "Loop naar de grote scheur in het ijs, in het noorden van het Bevroren Knuffelmeer",
     "Walk to the big crack in the ice, in the north of the Frozen Snuggle Lake")
doel("z2_hq08_splinterkloof", 0, "Praat met Kloofwachter Touwtje bij de brede hangbrug naar de Spiegelburcht, in het oosten van de Splinterkloof",
     "Talk to Gorge Keeper Ropey by the wide rope bridge to the Mirror Keep, in the east of the Splinter Gorge")
oud("z2_hq08_splinterkloof", "bezig", "De Splinterkloof ligt in het noorden. Eerst Kloofwachter Touwtje, bij de brede hangbrug in het oosten van de kloof.",
    "The Splinter Gorge is in the north. First Gorge Keeper Ropey, by the wide rope bridge in the east of the gorge.")
oud("z2_hq08_splinterkloof", "aanbod.0", "De kloof ligt in het noorden. Ga de geode uit naar het noorden en volg het pad omhoog. In het oosten van de kloof, "
    "bij de brede hangbrug, staat Kloofwachter Touwtje.", "The gorge is in the north. Leave the geode heading north and follow the path up. In the east of "
    "the gorge, by the wide rope bridge, stands Gorge Keeper Ropey.")
doel("z2_hq08_splinterkloof", 3, "Loop naar de grote Mika-boortoren in het oosten van de Splinterkloof",
     "Walk to the big Mika Drill Tower in the east of the Splinter Gorge")
oud("z2_hq10_spiegelburcht", "bezig", "Over de brede hangbrug naar het noorden, en dan de trap op naar de Spiegelburcht.",
    "Across the wide rope bridge to the north, and then up the stairs to the Mirror Keep.")
oud("z2_hq10_spiegelburcht", "aanbod.0", "Volg de kloof naar het noorden, over deze brede hangbrug, en dan de trap omhoog. Heel ver omhoog. Je ziet de "
    "burcht glinsteren.", "Follow the gorge north, across this wide rope bridge, and then up the stairs. Way, way up. You'll see the keep sparkling.")
doel("z2_hq12_hartsplinter", 0, "Breng de roze hartsplinter naar Ordemeester Kristalijn in de Kristalkapel, op het bovenste terras in het noordwesten van "
     "Kandijkom", "Bring the pink heart splinter to Order Master Crystalline in the Crystal Chapel, on the top terrace in the northwest of Sugarbowl")
doel("z2_s03_knuffels", 0, "Bevrijd de 10 knuffels uit het ijs van het Bevroren Knuffelmeer, ten westen van Kandijkom (rechtsklik op een knuffel)",
     "Free the 10 plushies from the ice of the Frozen Snuggle Lake, west of Sugarbowl (right-click a plushie)")
oud("z2_s03_knuffels", "tekst", "De knuffels van Kleine Vlokje (gebreid door Knuffelmaker Pluk) zitten vast in het ijs van het Bevroren Knuffelmeer. Ze steken "
    "er nog net bovenuit: rechtsklik erop, dan breek je ze voorzichtig los.", "Little Flake's plushies (knitted by Plushmaker Pip) are stuck in the ice of "
    "the Frozen Snuggle Lake. They're still just sticking out: right-click one, and you'll carefully break it free.")
oud("z2_s03_knuffels", "bezig", "Ze steken met hun koppie uit het ijs van het meer in het westen!",
    "Their little heads are sticking out of the ice of the lake in the west!")
oud("z2_s03_knuffels", "aanbod.0", "Mijn knuffels gingen schaatsen op het meer. Zonder mij! En toen... krak. Nu zitten ze vast in het ijs.",
    "My plushies went skating on the lake. Without me! And then... crack. Now they're stuck in the ice.")
oud("z2_s03_knuffels", "aanbod.1", "Ze zitten overal op het meer. Alleen hun koppie steekt er nog uit. Bevrijd je ze? Pleeeease?",
    "They're all over the lake. Only their little heads are sticking out. Will you free them? Pleeeease?")
for _i, _id, _nl, _en in ((0, "do", "lage naald (do)|lage zingende naald|in het westen van de Galmhellingen, ten zuiden van Klimpoots kampvuur",
                           "low spire (do)|low singing spire|in the west of the Echo Slopes, south of Climbpaw's campfire"),
                          (1, "re", "middelste naald (re)|middelste zingende naald|in het zuidwesten van de Galmhellingen",
                           "middle spire (re)|middle singing spire|in the southwest of the Echo Slopes"),
                          (2, "mi", "hoge naald (mi)|hoge zingende naald|in het noordoosten van de Galmhellingen",
                           "high spire (mi)|high singing spire|in the northeast of the Echo Slopes")):
    (_a, _b, _w), (_ea, _eb, _ew) = _nl.split("|"), _en.split("|")
    doel("z2_s05_echokoor", _i, f"Ga bij de {_a} staan om te zingen: {_w}", f"Stand by the {_ea} to sing: {_ew}")
    OUD["vadsrijk.npc.plek.poi.z2_naald_" + _id] = (f"bij de {_b}, {_w}", f"by the {_eb}, {_ew}")
OUD["vadsrijk.npc.plek.poi.z2_brug_1"] = ("op de brede hangbrug in het oosten van de Splinterkloof, bij Kloofwachter Touwtje",
                                          "on the wide rope bridge in the east of the Splinter Gorge, by Gorge Keeper Ropey")
_TRAP, _TRAP_EN = "onderaan de trap midden in de kloof (recht ten noorden van Kandijkom)", "at the foot of the stairs in the middle of the gorge (straight north of Sugarbowl)"
doel("z2_rijdier_guhwolf", 0, "Zoek het huilende wolfje op de bodem van de Splinterkloof, " + _TRAP,
     "Find the howling little wolf at the bottom of the Splinter Gorge, " + _TRAP_EN)
oud("z2_rijdier_guhwolf", "bezig", "Het wolfje zit op de bodem van de Splinterkloof, onderaan de trap midden in de kloof. Breng het veilig hier!",
    "The little wolf is at the bottom of the Splinter Gorge, at the foot of the stairs in the middle of the gorge. Bring it here safely!")
OUD["vadsrijk.npc.plek.poi.z2_wolfje"] = ("op de bodem van de Splinterkloof, " + _TRAP, "at the bottom of the Splinter Gorge, " + _TRAP_EN)
doel("z2_s23_gondel", 0, "Praat met Gondelguh Kabeltje (noordoostkant van Kandijkom) en neem de gondel naar het bovenste station",
     "Talk to Gondolaguh Cable (northeast side of Sugarbowl) and take the gondola to the top station")
doel("z2_geheim_boormeester", 0, "Vind de vijf boorsporen (rechtsklik erop): in de Splinterkloof, op de Galmhellingen en in Kandijkom",
     "Find the five drill tracks (right-click them): in the Splinter Gorge, on the Echo Slopes and in Sugarbowl")
_HAL = "in de noordwand tegenover de trap midden in de kloof"
_HAL_EN = "in the north wall opposite the stairs in the middle of the gorge"
doel("z2_geheim_boormeester", 1, "Versla de Mika-boormeester in de verborgen boorhal op de bodem van de Splinterkloof, " + _HAL,
     "Defeat the Mika Drill Master in the hidden drill hall at the bottom of the Splinter Gorge, " + _HAL_EN)
oud("z2_geheim_boormeester", "bezig", "Vijf boorsporen, en dan de verborgen boorhal op de bodem van de kloof, tegenover de trap in het midden.",
    "Five drill tracks, and then the hidden drill hall at the bottom of the gorge, opposite the stairs in the middle.")
OUD["vadsrijk.npc.plek.poi.z2_boorhal"] = ("in de verborgen boorhal op de bodem van de Splinterkloof, " + _HAL + " (zoek de spleet waar warme lucht uit komt)",
                                           "in the hidden drill hall at the bottom of the Splinter Gorge, " + _HAL_EN + " (look for the crack where warm air comes out)")
OUD["vadsrijk.npc.plek.baas.z2_splinterkloof"] = ("in de verborgen boorhal op de bodem van de Splinterkloof, " + _HAL,
                                                  "in the hidden drill hall at the bottom of the Splinter Gorge, " + _HAL_EN)
OUD["vadsrijk.z2npc.aanwijzing.alle"] = ("Alle vijf de boorsporen wijzen naar de bodem van de Splinterkloof, tegenover de trap in het midden. De boorhal staat "
                                         "open!", "All five drill tracks point to the bottom of the Splinter Gorge, opposite the stairs in the middle. The "
                                         "drill hall is open!")
OUD["vadsrijk.z2npc.aanwijzing.warme_spleet"] = (
    "Op de bodem van de Splinterkloof, tegenover de trap in het midden, blaast warme lucht uit een spleet. Je hoort gebrom. En heel zacht... een kaastoeter. "
    "Hier is iets verborgen.", "At the bottom of the Splinter Gorge, opposite the stairs in the middle, warm air blows from a crack. You hear humming. And "
    "very softly... a cheese horn. Something is hidden here.")
NIEUW["vadsrijk.npc.plek.poi.kampvuur_woud_1"] = ("bij het eerste kampvuur aan de oostrand van het Sporenwoud, ten westen van Zwamzoet",
                                                  "by the first campfire on the east edge of the Sporewood, west of Shroomsbury")

# ---------------------------------------------------------------------------------------------------------------------------
# the small models (vanilla block textures; 16 px cube, standing on y 0)
# ---------------------------------------------------------------------------------------------------------------------------
NAMEN = {"pluisplukje": ("Plukje zwarte pluis", "Tuft of Black Fluff"), "pootjes": ("Pootafdrukken", "Paw Prints"),
         "vermomming": ("Gescheurde vermomming", "Torn Disguise"), "strootje": ("Strohoedje-strootje", "Bit of Straw Hat"),
         "kijker": ("Verrekijker van de spion", "The Spy's Spyglass"), "lantaarn": ("Gedoofde lantaarn", "Unlit Lantern"),
         "olievlek": ("Olievlek met pootjes", "Oil Stain with Paw Prints"), "bouwtekening": ("Gescheurde bouwtekening", "Torn Blueprint"),
         "boorgat": ("Boorgat", "Drill Hole"), "prullenbak": ("Volle prullenbak", "Full Trash Bin"), "spleet": ("Warme spleet", "Warm Crack"),
         "wolfje": ("Sneeuwwolfje", "Little Snow Wolf")}   # (the first six: NpcRegistry; the others: Z2NpcRegistry)


def b(x0, y0, z0, x1, y1, z1, t):
    return (x0, y0, z0, x1, y1, z1, t)


def poot(x, z, y, t):
    """One paw print (four toes and a pad), toes to the north."""
    return [b(x, y, z, x + 3, y + 0.3, z + 2.4, t)] + [
        b(x - 0.6 + 1.15 * i, y, z - 1.8 + (0 if i in (1, 2) else 0.7), x + 0.2 + 1.15 * i, y + 0.3, z - 0.7 + (0 if i in (1, 2) else 0.7), t)
        for i in range(4)]


ZW, GR, LG, WI, RO = "black_concrete", "gray_concrete", "light_gray_wool", "white_wool", "pink_wool"
WC, IJ, HO, GO = "white_concrete", "iron_block", "hay_block_side", "gold_block"
MODELLEN = {
    "pluisplukje": [b(5, 0, 5, 11, 7, 11, "black_wool"), b(3, 0, 6, 6, 4, 10, "black_wool"), b(10, 0, 4, 13, 5, 8, "black_wool"),
                    b(6, 6, 6, 10, 12, 10, "black_wool"), b(7, 11, 7, 9, 15, 9, "gray_wool"), b(4, 3, 9, 7, 8, 12, "gray_wool"),
                    b(9, 5, 4, 12, 9, 7, "gray_wool")],
    "pootjes": poot(2, 11, 0, ZW) + poot(9, 8, 0, ZW) + poot(3, 4, 0, ZW) + poot(11, 2.5, 0, ZW),
    "vermomming": [b(2, 0, 3, 14, 2, 13, "brown_wool"), b(4, 2, 5, 12, 4, 11, "brown_wool"), b(1, 0, 6, 3, 1, 10, "brown_wool"),
                   b(13, 0, 9, 16, 1, 12, "brown_wool"), b(4, 4, 6, 6, 9, 8, RO), b(10, 4, 6, 12, 9, 8, RO),
                   b(4.5, 5, 5.7, 5.5, 8, 6, "magenta_wool"), b(10.5, 5, 5.7, 11.5, 8, 6, "magenta_wool"), b(6, 4, 10, 8, 4.6, 12, WI)],
    "strootje": [b(3, 0, 2, 4, 0.3, 12, ZW), b(6, 0, 1, 7, 0.3, 13, ZW), b(9, 0, 2, 10, 0.3, 14, ZW), b(12, 0, 4, 13, 0.3, 13, ZW),
                 b(4, 0.3, 7, 12, 1.5, 13, HO), b(6, 1.5, 8, 10, 4, 12, HO), b(5.8, 1.5, 7.8, 10.2, 2.5, 12.2, "red_wool"),
                 b(11, 0.3, 4, 15, 0.8, 5, HO), b(2, 0.3, 9, 3, 0.8, 14, HO)],
    "kijker": [b(7.5, 0, 2, 8.5, 9, 3, "dark_oak_planks"), b(3, 0, 11, 4, 9, 12, "dark_oak_planks"), b(12, 0, 11, 13, 9, 12, "dark_oak_planks"),
               b(3.5, 8, 2.5, 12.5, 9, 11.5, "dark_oak_planks"), b(6.5, 9, 1, 9.5, 12, 8, GR), b(6, 8.5, 8, 10, 12.5, 14, GR),
               b(5.5, 8, 13, 10.5, 13, 14.5, GO), b(6, 8.5, 14.5, 10, 12.5, 15, "light_blue_concrete"), b(6, 8.5, 0.5, 10, 12.5, 1.5, GO)],
    "lantaarn": [b(4, 0, 4, 12, 1, 12, ZW), b(5, 1, 5, 11, 8, 11, "light_gray_concrete"), b(4.5, 1, 4.5, 5.5, 8, 5.5, ZW),
                 b(10.5, 1, 4.5, 11.5, 8, 5.5, ZW), b(4.5, 1, 10.5, 5.5, 8, 11.5, ZW), b(10.5, 1, 10.5, 11.5, 8, 11.5, ZW), b(4, 8, 4, 12, 9, 12, ZW),
                 b(6, 9, 6, 10, 10.5, 10, ZW), b(7, 10.5, 7.5, 9, 13, 8.5, IJ)],
    "olievlek": [b(2, 0, 4, 14, 0.4, 13, ZW), b(4, 0, 2, 12, 0.4, 4, ZW), b(1, 0, 6, 2, 0.4, 11, ZW), b(14, 0, 6, 15, 0.4, 10, ZW),
                 b(5, 0, 13, 11, 0.4, 14, ZW)] + poot(4, 10, 0.4, GR) + poot(9, 6, 0.4, GR) + [b(6, 0.4, 3, 8, 0.6, 4, "light_gray_concrete")],
    "bouwtekening": [b(1, 0, 3, 15, 0.5, 13, "blue_concrete"), b(0, 0, 3, 2, 1.8, 13, "light_blue_concrete"), b(4, 0.5, 5, 12, 0.8, 5.5, WC),
                     b(4, 0.5, 11, 12, 0.8, 11.5, WC), b(4, 0.5, 5, 4.5, 0.8, 11, WC), b(11.5, 0.5, 5, 12, 0.8, 11, WC),
                     b(5.5, 0.5, 7, 7, 0.8, 9.5, WC), b(7.5, 0.5, 7, 9, 0.8, 9.5, WC), b(9.5, 0.5, 7, 11, 0.8, 9.5, WC), b(13, 0.5, 4, 14, 0.8, 6, WC)],
    "boorgat": [b(4, 0, 4, 12, 0.5, 12, ZW), b(2, 0, 3, 4, 2.5, 13, "snow"), b(12, 0, 3, 14, 2.5, 13, "snow"), b(4, 0, 2, 12, 2.4, 4, "snow"),
                b(4, 0, 12, 12, 2.4, 14, "snow"), b(0, 0, 6, 2, 1, 10, "snow"), b(14, 0, 7, 16, 1, 11, "snow"), b(5, 0.5, 5, 11, 0.8, 11, GR),
                b(6, 0.8, 6, 10, 1, 10, ZW)],
    "prullenbak": [b(3, 0, 3, 13, 1, 13, GR), b(3, 1, 3, 4, 10, 13, IJ), b(12, 1, 3, 13, 10, 13, IJ), b(4, 1, 3, 12, 10, 4, IJ), b(4, 1, 12, 12, 10, 13, IJ),
                   b(2.5, 10, 2.5, 13.5, 11.5, 3.5, GR), b(2.5, 10, 12.5, 13.5, 11.5, 13.5, GR), b(2.5, 10, 3.5, 3.5, 11.5, 12.5, GR),
                   b(12.5, 10, 3.5, 13.5, 11.5, 12.5, GR), b(4, 1, 4, 12, 9, 12, WC), b(5, 9, 5, 9, 12.5, 9, WI), b(8, 9, 8, 11.5, 12, 11.5, "yellow_concrete"),
                   b(7.9, 10, 7.8, 11.6, 10.6, 11.7, "orange_concrete"), b(9.2, 9, 4.5, 11, 13.5, 5, WC)],
    "spleet": [b(1, 0, 6, 15, 0.6, 10, ZW), b(3, 0, 4, 9, 0.6, 6, ZW), b(8, 0, 10, 14, 0.6, 12, ZW), b(2, 0.6, 7.2, 14, 0.9, 8.8, "magma"),
               b(4, 0.6, 5, 8, 0.9, 6, "magma"), b(0, 0, 8, 2, 3, 13, "tuff"), b(13, 0, 3, 16, 3.5, 7, "tuff"), b(2, 0, 11, 7, 2, 14, "tuff"),
               b(9, 0, 1, 13, 2.2, 4, "tuff")],
    "wolfje": [b(5, 2.5, 5, 11, 7.5, 14, LG), b(5, 0, 5, 6.8, 2.5, 6.8, LG), b(9.2, 0, 5, 11, 2.5, 6.8, LG), b(5, 0, 12, 6.8, 2.5, 13.8, LG),
               b(9.2, 0, 12, 11, 2.5, 13.8, LG), b(4.5, 5, 0.5, 11.5, 11.5, 6, WI), b(6.5, 5.5, -1, 9.5, 8, 0.5, WI), b(7.4, 7, -1.3, 8.6, 8, -0.9, RO),
               b(5.3, 8.4, 0.2, 6.5, 9.8, 0.6, ZW), b(9.5, 8.4, 0.2, 10.7, 9.8, 0.6, ZW), b(4.8, 11.5, 2.5, 6.8, 14, 4, LG), b(9.2, 11.5, 2.5, 11.2, 14, 4, LG),
               b(5.3, 11.7, 2.3, 6.3, 13.2, 2.6, RO), b(9.7, 11.7, 2.3, 10.7, 13.2, 2.6, RO), b(6.8, 5.5, 14, 9.2, 8, 18, WI)],
}


def model(id):
    el, tex = [], {}
    for x0, y0, z0, x1, y1, z1, t in MODELLEN[id]:
        tex[t] = "minecraft:block/" + t
        u = [0, 0, max(1, min(16, round(max(x1 - x0, z1 - z0)))), max(1, min(16, round(max(y1 - y0, 1))))]
        el.append({"from": [round(v, 2) for v in (x0, y0, z0)], "to": [round(v, 2) for v in (x1, y1, z1)],
                   "faces": {r: {"uv": u, "texture": "#" + t} for r in ("north", "south", "east", "west", "up", "down")}})
    return {"textures": {"particle": "minecraft:block/" + MODELLEN[id][0][6], **tex}, "elements": el,
            "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 2, 0], "scale": [0.8, 0.8, 0.8]},
                        "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]}, "fixed": {"scale": [1, 1, 1]}}}


for _id, _v in NAMEN.items():
    NIEUW["item.guhs.vr_vondst_" + _id] = _v


# ---------------------------------------------------------------------------------------------------------------------------
def bestanden():
    d = {"data/guhs/vadsrijk/vondsten/z1.json": Z1, "data/guhs/vadsrijk/vondsten/z2.json": Z2}
    for id in NAMEN:
        d[f"assets/guhs/models/item/vr_vondst_{id}.json"] = model(id)
        d[f"assets/guhs/items/vr_vondst_{id}.json"] = {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_vondst_{id}"}}
    return d


def build(h):
    for p, o in bestanden().items():
        h.w((h.D + p[len("data/guhs"):]) if p.startswith("data/") else (h.A + p[len("assets/guhs"):]), o)
    for k, (nl, en) in {**OUD, **NIEUW}.items():
        h.lang(k, en, nl)


def _schrijf(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _direct():
    r = os.path.join("src", "main", "resources")
    for p, o in bestanden().items():
        _schrijf(os.path.join(r, *p.split("/")), o)
    for taal, i in (("nl_nl", 0), ("en_us", 1)):
        p = os.path.join(r, "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        for k, v in OUD.items():
            assert k in d, k
            d[k] = v[i]
        for k in NIEUW:   # (new keys: one block at the end)
            d.pop(k, None)
        d.update({k: v[i] for k, v in NIEUW.items()})
        _schrijf(p, d)
    for f in ("quests.json", "quests_z2.json"):
        p = os.path.join(r, "data", "guhs", "vadsrijk", "npc", f)
        with open(p, encoding="utf-8") as fh:
            d = json.load(fh)
        for q in d["quests"]:
            for n, x in enumerate(q["doelen"]):
                if (q["id"], n) in DOEL_PLEK:
                    x["plek"] = DOEL_PLEK[q["id"], n]
        _schrijf(p, d)
    # the English overlay (tools/lang/en): changed texts where they are, new ones in their own file
    en = os.path.join("tools", "lang", "en")
    rest = {k: v[1] for k, v in {**OUD, **NIEUW}.items()}
    eigen = "c512_vr_vindbaar_z12.json"
    for f in sorted(os.listdir(en)):
        if f.endswith(".json") and f != eigen:
            p = os.path.join(en, f)
            with open(p, encoding="utf-8", newline="") as fh:
                s = fh.read()
            d = json.loads(s)
            raak = [k for k in d if k in rest]
            for k in raak:
                nieuw = rest.pop(k)
                s = s.replace(json.dumps(k) + ": " + json.dumps(d[k], ensure_ascii=False), json.dumps(k) + ": " + json.dumps(nieuw, ensure_ascii=False))
                assert json.loads(s)[k] == nieuw, (f, k)
            if raak:
                with open(p, "w", encoding="utf-8", newline="") as fh:
                    fh.write(s)
    _schrijf(os.path.join(en, eigen), rest)
    print(f"vadsrijk_vondst_z12: {len(NIEUW)} new + {len(OUD)} changed texts, {len(NAMEN)} models")


if __name__ == "__main__":
    _direct()
