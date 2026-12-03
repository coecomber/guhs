"""
Zone 10 De Holle Berg, slice bazen (Java: feature/vadsrijk/zone10/bazen: De Grote Boorworm, De Kristalreus, Het Bergeshart). The models come from
tools/features/zone10_modellen.py (run by vadsrijk_zone10_wezens); this module only has the texts.
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)); own lang prefix vadsrijk.zone10bazen.*, never a long dash.

Standalone (from the project root): PYTHONPATH="tools;tools/features" python -B tools/features/vadsrijk_zone10_bazen.py   (the texts only)
"""
import os
import sys

try:
    from features import zone10_modellen as zm
    from features import vadsrijk_zone10_wezens as zw
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import zone10_modellen as zm
    from features import vadsrijk_zone10_wezens as zw

B = "vadsrijk.zone10bazen."
BAZEN = {
    "boorworm": ("De Grote Boorworm", "Een gehuurde boormachine met een moppermachinist.",
                 "Komt hij boven? Sla de gloeiende koppelingen kapot: dan wordt hij trager. Rode streep = hij boort: lok hem tegen een steunbalk, dan zit hij vast. "
                 "Gaat de cabine open? Pak kandij uit een kist aan de rand en gooi het in zijn uitlaat (loop naar hem toe)."),
    "kristalreus": ("De Kristalreus", "Hij sliep al sinds Wiewil. Toen boorden ze in zijn teen.",
                    "Tik hem aan om hem te wekken. Rolt er een roze ring naar buiten? Spring eroverheen. Knielt hij? Trek een boorbitje uit hem (rechtsklik en blijf staan). "
                    "Neuriet hij vals? Ga in een roze ring bij een kristal staan. Zit hij? Neurie mee: ga naar het kristal dat oplicht."),
    "bergeshart": ("Het Bergeshart", "Koud. Bang. Grauw tot in de punten.",
                   "Sla de grauwe korsten stuk. Lekken er druppels naar de leidingen? Vrolijk ze op voor ze er zijn. "
                   "Wordt het stil en grijs? Ga om de beurt in de vier warme plekken staan tot ze alle vier branden."),
}
OBJECTEN = {"koppeling": "Koppeling", "steunbalk": "Steunbalk", "kandijkist": "Kist van Pikhouweel", "uitlaat": "Uitlaat", "boorbitje": "Boorbitje",
            "zingkristal": "Zingend kristal", "korst": "Grauwe korst", "persleiding": "Persleiding", "warm_lantaarn": "Een lantaarn", "warm_soep": "Een kom soep",
            "warm_sjaal": "Een sjaal", "warm_glimvis": "Een glimvis"}
FLAVOUR = {
    "zone10_baas_boorkopknots": "Ruikt naar kaas en olie. Draait nog na.",
    "zone10_baas_koppelingboog": "Gloeit nog een beetje. Niet aanraken. Wel spannen.",
    "zone10_baas_moertje": "Moertje. Ruikt naar kaas en olie.",
    "zone10_baas_neuriestaf": "Scherf. Neuriet zachtjes als je hem tegen je oor houdt.",
    "zone10_baas_reuzenpleister": "Van zijn teen. Hij heeft een nieuwe.",
    "zone10_baas_snurkkristal": "Maakt geluid als je ernaast slaapt. In mineur.",
}
EFFECT = {
    "zone10_baas_boorkopknots": "elke 10 seconden doet je volgende klap 35%% meer",
    "zone10_baas_koppelingboog": "12%% kans dat je klap nog eens doorgaat (30%% van de klap)",
    "zone10_baas_neuriestaf": "je elementen doen 9%% meer",
    "zone10_baas_reuzenpleister": "in De Holle Berg 8%% minder schade",
    "zone10_baas_snurkkristal": "8%% minder schade van bazen",
}
TEKSTEN = {
    B + "loot.guhddelijk": "%s vond een Guhddelijk stuk: %s!",
    # De Grote Boorworm (Machinist Gorgonzola, the opzichter of zone 5, now with a rented worm)
    B + "slaapt.boorworm": "Er woelt iets onder de grond. Stap in het midden van De Put om hem te wekken.",
    B + "immuun.boorworm": "Hij zit onder de grond. Kijk waar de grond barst.",
    B + "boorworm.tril": "De grond van De Put trilt. Stap in het midden (neem vrienden mee).",
    B + "boorworm.op": "WIE STAAT ER OP MIJN BOORPLEK? ...Iedereen? Dan boor ik onder iedereen door!",
    B + "boorworm.koppeling": "Zijn koppelingen gloeien! Sla ze kapot.",
    B + "boorworm.koppeling.stuk": "Koppeling kapot!",
    B + "boorworm.koppeling.stuk.onder": "Hij wordt trager.",
    B + "boorworm.au.1": "Au! Dat was een HUURKOPPELING!",
    B + "boorworm.au.2": "Nog een? Weet je wat die dingen kosten?",
    B + "boorworm.au.3": "Allemaal stuk. Ik krijg mijn borg NOOIT terug.",
    B + "boorworm.boor": "Opzij! Hier komt een gat!",
    B + "boorworm.balk": "Wie heeft hier een BALK neergezet?!",
    B + "boorworm.vast.kaart": "Vastgelopen!",
    B + "boorworm.vast.kaart.onder": "Hij zit vast in de balk. Nu!",
    B + "boorworm.los": "Los. Eindelijk. Waar was ik?",
    B + "boorworm.wand": "Raak! ...Wacht. Wat valt daar?",
    B + "boorworm.fase2": "Boren",
    B + "boorworm.fase2.onder": "Lok hem tegen een steunbalk!",
    B + "boorworm.fase3": "Oververhit",
    B + "boorworm.fase3.onder": "Kandij in de uitlaat!",
    B + "boorworm.heet": "Pfoe, wat is het hier heet. Cabine open. Even koelen.",
    B + "boorworm.kandij": "Je hebt een handvol kandij. Loop ermee naar de Boorworm!",
    B + "boorworm.kandij.al": "Je handen zijn al plakkerig van de kandij.",
    B + "boorworm.kandij.dicht": "Zijn cabine is dicht. Wacht tot hij oververhit raakt.",
    B + "boorworm.sputter": "Wat? Wie stopt er SNOEP in mijn uitlaat?",
    B + "boorworm.sputter.kaart": "Hij sputtert!",
    B + "boorworm.sputter.kaart.onder": "Gorgonzola moet eruit om te kijken. Nu!",
    B + "boorworm.gorgonzola.kijk": "*(Gorgonzola steekt zijn hoofd naar buiten)* Het ruikt naar... aardbei?",
    B + "boorworm.zucht": "*(de worm valt stil met een zucht van aardbei)*",
    B + "boorworm.gorgonzola.poef": "Dit was een HUURWORM! Ik krijg mijn borg nooit terug! *poef*",
    B + "boorworm.klaar": "De Grote Boorworm ligt stil. De boorkop wordt vast een mooie soepketel.",
    B + "boorworm.weg": "Ik kom terug! Na de lunch! Ik heb lunch, jullie niet! ...Toch?",
    # De Kristalreus
    B + "slaapt.kristalreus": "Hij slaapt. Tik hem aan (rechtsklik) als jullie er klaar voor zijn.",
    B + "immuun.kristalreus": "Hij luistert even niet.",
    B + "kristalreus.tik": "De Kristalreus snurkt. Rechtsklik om hem aan te tikken (neem vrienden mee).",
    B + "kristalreus.op": "NIET. IN. MIJN. TEEN.",
    B + "kristalreus.kniel": "*(hij zakt door één knie)* Au. Mijn... knie.",
    B + "kristalreus.kniel.kaart": "Hij knielt!",
    B + "kristalreus.kniel.kaart.onder": "Trek een boorbitje uit hem (rechtsklik en blijf staan).",
    B + "kristalreus.trek": "Je pakt het boorbitje vast. Blijf staan!",
    B + "kristalreus.trek.bezig": "Trekken... %s%%",
    B + "kristalreus.bitje.0": "Mijn teen! ...O. Dat is beter.",
    B + "kristalreus.bitje.1": "Mijn knie! ...Hm. Dat scheelt.",
    B + "kristalreus.bitje.2": "Mijn schouder. ...Dank je.",
    B + "kristalreus.fase2": "Vals",
    B + "kristalreus.fase2.onder": "Sta bij een kristal met een roze ring.",
    B + "kristalreus.vals": "Mmmmmmm... *(hij neuriet. Vals.)*",
    B + "kristalreus.neurie": "Hij neuriet een valse toon! Snel naar een roze ring!",
    B + "kristalreus.fase3": "Moe",
    B + "kristalreus.fase3.onder": "Neurie mee: ga naar het kristal dat oplicht.",
    B + "kristalreus.moe": "*(hij gaat zitten)* Wiewil zong altijd voor me. Ken jij het liedje?",
    B + "kristalreus.toon": "Hij neuriet toon %s van %s. Welk kristal licht op?",
    B + "kristalreus.toon.mis": "Hij raakt de draad kwijt. Opnieuw, rustig aan.",
    B + "kristalreus.toon.klaar": "Het liedje is rond.",
    B + "kristalreus.blij.1": "...Wiewil zong ook altijd vals. Ik vond het mooi.",
    B + "kristalreus.blij.2": "Welterusten.",
    B + "kristalreus.klaar": "De Kristalreus ligt weer, met zijn hoofd op zijn arm. Hij snurkt in mineur.",
    B + "kristalreus.weg": "Iemand boort altijd wel weer ergens.",
    # Het Bergeshart
    B + "immuun.bergeshart": "Het hart is te koud.",
    B + "hart.op": "...koud... koud... ga weg...",
    B + "hart.koud.0": "...koud...",
    B + "hart.koud.1": "...waarom... zoemt er niemand...",
    B + "hart.koud.2": "...leeg...",
    B + "hart.zoem": "Zoemmm. (Het hart zoemt één keer.)",
    B + "hart.fase2": "Lek",
    B + "hart.fase2.onder": "Vrolijk de druppels op voor ze bij de leidingen zijn!",
    B + "hart.koud": "...het loopt weg... alles loopt weg...",
    B + "hart.lek": "Grauwe druppels lekken uit het hart!",
    B + "hart.opgevangen": "Een druppel haalt de leiding. Het hart wordt weer een stukje grauw.",
    B + "hart.fase3": "Stil",
    B + "hart.fase3.onder": "Ga om de beurt in de vier warme plekken staan.",
    B + "hart.stil": "...stil... zo stil...",
    B + "hart.warm.0": "De lantaarn brandt.",
    B + "hart.warm.1": "De soep dampt.",
    B + "hart.warm.2": "De sjaal is warm.",
    B + "hart.warm.3": "De glimvis gloeit.",
    B + "hart.kleur.kaart": "Even kleur!",
    B + "hart.kleur.kaart.onder": "Het hart wordt warm. Nu!",
    B + "hart.leeg": "...stil. Opgevrolijkt. Maar leeg.",
    B + "hart.klaar": "Het Bergeshart is opgevrolijkt, maar het is leeg. Grijs, met één roze vlekje.",
    B + "hart.mislukt": "Het hart is te koud. Iemand brengt je een kom soep. Probeer het nog eens.",
}


def teksten():
    t = dict(TEKSTEN)
    for k, (naam, onder, tip) in BAZEN.items():
        t[f"entity.guhs.vr_zone10_baas_{k}"] = naam
        t[B + f"baas.{k}"] = naam
        t[B + f"baas.{k}.onder"] = onder
        t[B + f"tip.baas_{k}.titel"] = naam
        t[B + f"tip.baas_{k}"] = tip
        for zone in ("z2bazen", "z3bazen"):               # (the zone-2/3 engine shows these too)
            t[f"vadsrijk.{zone}.tip.{k}.titel"] = naam
            t[f"vadsrijk.{zone}.tip.{k}"] = tip
    t["vadsrijk.kern.beleving.fase.vr_zone10_baas_boorworm.2"] = "Fase 2: Boren"
    t["vadsrijk.kern.beleving.fase.vr_zone10_baas_boorworm.3"] = "Fase 3: Oververhit"
    t["vadsrijk.kern.beleving.fase.vr_zone10_baas_kristalreus.2"] = "Fase 2: Vals"
    t["vadsrijk.kern.beleving.fase.vr_zone10_baas_kristalreus.3"] = "Fase 3: Moe"
    t["vadsrijk.kern.beleving.fase.vr_zone10_baas_bergeshart.2"] = "Fase 2: Lek"
    t["vadsrijk.kern.beleving.fase.vr_zone10_baas_bergeshart.3"] = "Fase 3: Stil"
    for k, nl in OBJECTEN.items():
        t[f"entity.guhs.vr_zone10_baas_{k}"] = nl
    for typ, it in zm.BAAS_ITEMS.items():
        iid, naam = it[0], it[1]
        t["item.guhs." + iid] = naam
        t["vadsrijk.loot." + typ] = naam
        t["vadsrijk.loot." + typ + ".flavour.0"] = "\"" + FLAVOUR[typ] + "\""
        if typ in EFFECT:
            t["vadsrijk.bazen.effect." + typ] = EFFECT[typ]
    for baas, (iid, naam, _k) in zm.TROFEEEN.items():
        t["item.guhs." + iid] = naam
    for k, v in t.items():
        assert "—" not in v and "–" not in v, k
    return t


def build(h):
    for k, v in teksten().items():
        h.lang(k, v, v)   # (en_us gets the same Dutch)


if __name__ == "__main__":
    tt = teksten()
    zw.schrijf_lang(tt)
    print(f"vadsrijk_zone10_bazen: {len(tt)} texts")
