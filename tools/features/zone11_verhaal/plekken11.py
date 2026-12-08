"""Zone 11 Het Keizerrijk, slice verhaal: WHERE the story's people and things are, as data for PL/verhaal.json (key "verhaal"; the world's
reader Z11WereldPlekken only reads "plekken", so nothing here ever overrides a land slice's id). Every spot is RELATIVE to an anchor of the world
(an id of contract.json / land.json / land1..4.json): (anchor, dx, dy, dz). When a land slice puts the very same id in its own json (for example
"zone11_kaarsvet" or "zone11_heg"), that exact spot wins (Z11VerhaalPlekken). So a moved village moves its people along.

  NPC    id -> (anchor, dx, dy, dz)                      the cast (Z11Npcs gives looks and sets)
  POI    id -> (anchor, dx, dy, dz)                      story spots of our own (an anchor id itself is a poi too)
  MELD   list of M(...)                                   melds done at one or more places: walk there ("loop"), right-click an object there
                                                          ("klik", Vindbaar), or click a person ("npc"); with its lines (teksten11.MELD_ZIN)
  VONDST soort -> V(...)                                  finds: an object you right-click that gives a quest item ("geef") or counts a teller
Side quests add theirs in plekken11_zij.py (same helpers).
"""


def M(quest, meld, soort, plekken, n=None, zin=None, spreker="", item="", stand="grond", hoog=0.0, schakelaar=None, map="", na="", scene="",
      keuze="", open="", straal=0, tip="", namen=None, geef="", liever=""):
    """One meld at its places.
    quest/meld   the quest (id) and its objective "zone11:<meld>"
    soort        "loop" | "klik" | "npc" (plekken = npc ids)
    plekken      the spots, in any order; the same spot twice = twice there
    n            how many count (default: len(plekken)); fewer = any n of them (the offering bowls)
    zin          the Dutch line(s) said at each spot (list, the last one repeats; or one string); teksten11 keys them
    spreker      the npc whose name says the line ("" = the narrator)
    item, stand, hoog   the look of the object you click (VondstLook; "" = only a mark)
    schakelaar   per spot: a Z11Stand switch that goes on there (or a list of them, None = none)
    map          a Questlog map that also gets the spot (a teller of another quest counts it too)
    na           a quest action once the objective is complete (e.g. "zone11_golf:1")
    scene        a scene played instead of the line (it melds at its end)
    keuze        a question first (teksten11.KEUZE id): only the right answer counts
    open         a quest that must be done before the spot is there
    straal       walking radius (loop; default 5)
    tip, namen   the Vindbaar texts: "Rechtsklik: <tip>" and a short name per spot ("Volgende: <naam>")
    geef         a quest item (vr_zone11_npc_<id>) given at each spot
    liever       an action of another slice: when it is in the tree, the spot calls it instead of counting (that slice melds)
    """
    if isinstance(zin, str):
        zin = [zin]
    if isinstance(schakelaar, str):
        schakelaar = [schakelaar]
    return dict(quest=quest, meld=meld, soort=soort, plekken=list(plekken), n=n or len(plekken), zin=zin or [], spreker=spreker, item=item,
                stand=stand, hoog=hoog, schakelaar=schakelaar or [], map=map, na=na, scene=scene, keuze=keuze, open=open, straal=straal, tip=tip,
                namen=namen or {}, geef=geef, liever=liever)


def V(doel, plekken, item, tip, namen, geef="", stand="grond", hoog=0.0, kleur="FFE08A", schaal=1.0, open="", zin=None):
    """A find: doel = the objective (a verzamel item "guhs:vr_zone11_npc_<x>" or "teller:<map>"), plekken = {id: (anchor, dx, dy, dz)},
    item = the object's look, geef = the quest item a find gives (verzamel), zin = what the narrator says per find (list per spot or one)."""
    if isinstance(zin, str):
        zin = [zin]
    return dict(doel=doel, plekken=plekken, item=item, tip=tip, namen=namen, geef=geef, stand=stand, hoog=hoog, kleur=kleur, schaal=schaal, open=open,
                zin=zin or [])


# ===== the people ==================================================================================================================
NPC = {
    # ring I
    "zone11_kaarsvet": ("zone11_kaarskelder", 2, 0, 1),
    "zone11_kramer": ("zone11_kaarskelder", -4, 0, 2),
    "zone11_leermeester_koken": ("zone11_kaarskelder", 4, 0, -2),
    "zone11_ploeter": ("zone11_uitmond", 3, 0, 2),
    "zone11_opa_zucht": ("zone11_dorpspomp_zuchtdorp", 3, 0, 2),
    "zone11_opa_zucht_na": ("zone11_dorpspomp_zuchtdorp", 3, 0, 2),
    "zone11_edammer": ("zone11_dorpspomp_zuchtdorp", -3, 0, 1),
    "zone11_edammer_na": ("zone11_zuchtdorp", 14, 0, -10),
    "zone11_tuitje": ("zone11_dorpspomp_zuchtdorp", 1, 0, -3),
    "zone11_oma_plooi": ("zone11_grauwbroek", 4, 0, 3),
    "zone11_vlot": ("zone11_grauwbroek", -6, 0, 2),
    "zone11_strijk": ("zone11_stilleveen", 6, 0, -4),
    "zone11_bel": ("zone11_holle_hoeve", 6, 0, 4),
    "zone11_voor": ("zone11_holle_hoeve", -6, 0, -2),
    "zone11_bertrand2": ("zone11_zuchtdorp", -10, 0, 12),
    "zone11_moos": ("zone11_huisje_moos", 1, 0, 2),
    "zone11_pikkie": ("zone11_huisje_moos", -1, 0, 2),
    # ring II
    "zone11_pikhouweel": ("zone11_lekke_buis", 2, 0, 2),
    "zone11_lekje": ("zone11_lekke_buis", -3, 0, 3),
    "zone11_spaak": ("zone11_lekke_buis", 5, 0, -2),
    "zone11_leermeester_smeden": ("zone11_lekke_buis", -5, 0, -3),
    "zone11_wiekje": ("zone11_pluismolen", 5, 0, 3),
    "zone11_gruyere": ("zone11_pomp_zuid", 4, 0, 3),
    "zone11_raclette": ("zone11_kaasgasketels", 3, 0, 2),
    "zone11_raclette_na": ("zone11_kaasgasketels", 3, 0, 2),
    "zone11_comte": ("zone11_stempelfabriek", 3, 0, 2),
    # ring III
    "zone11_kwast": ("zone11_kleurkelder", 2, 0, 1),
    "zone11_stoffer": ("zone11_stempelpaleis", 5, 0, 4),
    "zone11_stilton": ("zone11_stempelpaleis", -5, 0, 3),
    "zone11_leerdammer": ("zone11_loket", 2, 0, 3),
    "zone11_halloumi": ("zone11_omroeptop", 2, 0, 0),
    "zone11_volgende": ("zone11_wachtrijplein", 6, 0, 4),
    "zone11_volgende_na": ("zone11_wachtrijplein", -4, 0, -3),
    "zone11_kluif": ("zone11_wachtrijplein", 10, 0, -6),
    "zone11_knipsel": ("zone11_paleisdak", 2, 0, 1),
    "zone11_wisselpost": ("zone11_grauwhoven", 3, 0, 3),
    "zone11_krabbel": ("zone11_poortkamer", -3, 0, 2),
    # ring IV, the Burcht
    "zone11_nogsteeds": ("zone11_laatste_tree", 2, 0, 2),
    "zone11_bolle": ("zone11_laatste_tree", -3, 0, 2),
    "zone11_piepvel": ("zone11_laatste_tree", 4, 0, -2),
    "zone11_manchego": ("zone11_kazerne", 3, 0, 3),
    "zone11_drukduim": ("zone11_poort4", 3, 0, 2),
    "zone11_fluister": ("zone11_poortkamer", 2, 0, 2),
    "zone11_hendel": ("zone11_poortkamer", 4, 0, -2),
    "zone11_ringeling": ("zone11_kampvuur_schaalrand", 2, 0, 2),
    "zone11_wijsneus": ("zone11_kampvuur_schaalrand", -2, 0, 2),
    "zone11_brie": ("zone11_kampvuur_schaalrand", 4, 0, 0),
}

# ===== the story's own spots =======================================================================================================
POI = {
    # ring I
    "zone11_heg": ("zone11_dorpspomp_zuchtdorp", -10, 0, 6),
    "zone11_rij_zuchtdorp": ("zone11_dorpspomp_zuchtdorp", 2, 0, -2),
    "zone11_deur_moos": ("zone11_huisje_moos", 0, 0, -1),
    "zone11_kelder_tafel": ("zone11_kaarskelder", -1, 0, -2),
    "zone11_feest_soeppan": ("zone11_kaarskelder", 3, 0, -2),
    "zone11_feest_sokken": ("zone11_uitmond", 2, 0, 4),
    "zone11_feest_lampjes": ("zone11_kelder_zuchtdorp", 1, 0, 1),
    "zone11_feest_accordeon": ("zone11_holle_hoeve", 10, 0, 6),
    "zone11_geefronde": ("zone11_stilleveen", 0, 0, 5),
    "zone11_rij_stilleveen": ("zone11_dorpspomp_stilleveen", 3, 0, -2),
    # the four ring settings: a spot just outside each gate (the setting itself hangs above the passage; you hold the ring up)
    "zone11_vatting_1": ("zone11_poort1_buiten", 0, 0, 0),
    "zone11_vatting_2": ("zone11_poort2_buiten", 0, 0, 0),
    "zone11_vatting_3": ("zone11_poort3_buiten", 0, 0, 0),
    "zone11_vatting_4": ("zone11_poort4_buiten", 0, 0, 0),
    # ring II
    "zone11_pluiszak": ("zone11_pluismolen", 3, 0, 2),
    "zone11_leidingpaneel_zuid": ("zone11_pomp_zuid", -3, 0, 3),
    "zone11_stempelkast": ("zone11_stempelfabriek", -3, 0, 3),
    "zone11_schrijftafel": ("zone11_stempelfabriek", 5, 0, -4),
    "zone11_ketel_1": ("zone11_kaasgasketels", -6, 0, 0),
    "zone11_ketel_2": ("zone11_kaasgasketels", 0, 0, -6),
    "zone11_ketel_3": ("zone11_kaasgasketels", 6, 0, 0),
    "zone11_ploeg_noord": ("zone11_pomp_noord", 4, 0, 0),
    "zone11_ploeg_oost": ("zone11_pomp_oost", -4, 0, 0),
    "zone11_ploeg_pomp": ("zone11_grote_pomp", 0, 0, 5),
    "zone11_hoofdkraan": ("zone11_pomp_zuid", 2, 0, -3),
    # ring III
    "zone11_roze_krijt_1": ("zone11_grauwhoven", 6, 0, 2),
    "zone11_kelderluik": ("zone11_kleurkelder", 2, 6, 2),
    "zone11_stempelspel": ("zone11_loket", 0, 0, 2),
    "zone11_aanvraag_een": ("zone11_stempelpaleis", -6, 0, -4),
    "zone11_beeld_keizer": ("zone11_wachtrijplein", 0, 0, -6),
    "zone11_dak_krabbel": ("zone11_wachtrijplein", 26, 3, -14),
    "zone11_rapportblad_1": ("zone11_wachtrijplein", 12, 0, -8),
    "zone11_toeter_tas": ("zone11_wachtrijplein", 34, 0, -20),
    "zone11_posterplein_1": ("zone11_wachtrijplein", -6, 0, 6),
    "zone11_posterplein_2": ("zone11_loket", 18, 0, 12),
    "zone11_posterplein_3": ("zone11_omroeptoren", 18, 0, -12),
    "zone11_grote_toeter": ("zone11_omroeptop", -1, 0, 1),
    "zone11_potjes": ("zone11_kleurkelder", -2, 0, 2),
    # ring IV and the Burcht
    "zone11_kazernedeur": ("zone11_kazerne", 6, 0, 6),
    "zone11_eerste_kom": ("zone11_hongertrappen", -3, 0, 2),
    "zone11_spinhol": ("zone11_offerschaal_5", 3, -1, 4),
    "zone11_toren_drukduim": ("zone11_poort4", 0, 0, 0),
}

# ===== the melds at places (main line) =============================================================================================
_H = "zone11_hq"
MELD = [
    M(_H + "01_lampje", "kelderlampje", "klik", ["zone11_kelder_zuchtdorp", "zone11_kelder_grauwbroek", "zone11_kelder_kruimelkuil"],
      zin=["Je klopt drie keer op een luikje onder een ton. Er gaat een kier open. Twee ogen. Je geeft het lampje. Het luikje gaat dicht. Door de spleten "
           "zie je het lampje aangaan. Iemand fluistert: \"Dank je.\" Dat woord hoor je hier niet vaak.",
           "Je klopt drie keer op een luikje tussen de slootjes. Er gaat een kier open, en er komt een beetje water uit. Twee natte ogen. Je geeft het lampje. "
           "Onder de grond gaat het aan. \"Dank je,\" klinkt het, heel zacht, met een bubbel.",
           "Je klopt drie keer op een luikje in de kuil. Een stemmetje: \"Is het van Kaarsvet? Dan is het echt.\" Een handje pakt het lampje. Het luikje "
           "gaat dicht. Je hoort giechelen. Dat had je hier niet verwacht."],
      item="minecraft:spruce_trapdoor", stand="ligt", schakelaar=["zone11_lampje_zuchtdorp", "zone11_lampje_grauwbroek", "zone11_lampje_kruimelkuil"],
      tip="drie keer kloppen en het lampje geven",
      namen={"zone11_kelder_zuchtdorp": "de kelder van Zuchtdorp", "zone11_kelder_grauwbroek": "de kelder van Grauwbroek",
             "zone11_kelder_kruimelkuil": "de kelder van Kruimelkuil"}),
    M(_H + "01_lampje", "holle_guh", "loop", ["zone11_heg"], straal=5, tip="vanaf de heg naar de pomp kijken",
      zin="Bij de pomp staan twintig guhs in een rij. Ze zijn grijs en dun. Drie van ze zijn nog iets anders: bleek, en je kunt een beetje door ze heen kijken. "
          "Ze staan niet in de rij. Ze zíjn de rij. Een Mika met een boekje roept: \"Volgende. Zucht.\" De guh zucht in de pomp. De pomp slurpt. \"Volgende.\""),
    M(_H + "02_zuchtdorp", "poster_moos", "klik", ["zone11_deur_moos"], item="minecraft:paper", stand="muur", hoog=1.2, tip="de poster lostrekken",
      namen={"zone11_deur_moos": "het derde huisje, de deur met de deuk"},
      zin="Je trekt de poster los. MAGER IS MOOI. Eronder, op de deur, met krijt, in kinderhandschrift: PIKKIE EN FLAPOOR WONEN HIER. En een tekening van een "
          "knuffel met één flaporen-oor. Het krijt is bijna weg. Iemand heeft er elke dag omheen gepoetst. Voorzichtig. Opa Zucht, natuurlijk."),
    M(_H + "03_afgifteboek", "boekwissel", "npc", ["zone11_edammer"], tip="het boekje ruilen (klik op Edammer)", na="zone11_brief:dubbel",
      zin=["Opa Zucht zucht. Een lange, diepe, prachtige zucht. Edammer draait zich met een ruk om. \"Wat was DAT? Dat was minstens een dubbele!\" Hij schrijft. "
           "Jij ruilt. Hij merkt het pas als hij omslaat. \"Driehonderd gram bloem... Kluitje boter... Dit is geen afgifte. Dit is... pannenkoek?\" Hij kijkt heel "
           "lang naar het recept. Hij houdt het."]),
    M(_H + "03_afgifteboek", "afgiftedag", "klik", ["zone11_kelder_tafel"], item="minecraft:writable_book", stand="ligt", tip="het Afgifteboek lezen",
      namen={"zone11_kelder_tafel": "de tafel in De Kaarskelder"},
      zin="GROTE AFGIFTEDAG. Alle zes de dorpen. Op het plein van Stilleveen. Ieder dorp geeft het dubbele aan de Grote Dorpspomp. Wie niet zucht, wordt "
          "meegenomen door de Grijpers. Wie te vrolijk is, ook. Opmerking in de kantlijn, klein: \"Wat is te vrolijk? Vragen aan Krabbel.\" Krabbel heeft "
          "geantwoord: \"Niet relevant.\""),
    M(_H + "04_deelfeest", "pomp_leeg", "loop", ["zone11_dorpspomp_stilleveen"], straal=7, na="zone11_golf:1", tip="naar de Grote Dorpspomp kijken",
      zin="De Grote Dorpspomp slurpt. Er komt niks. Hij slurpt harder. Niks. Edammer tikt tegen de meter. \"Leeg? Hoe kan het leeg zijn? Iedereen geeft toch?\" "
          "\"Ja,\" zegt Kaarsvet. \"Aan elkaar.\" De pomp hoest. Hij rammelt. En dan loopt er iets de verkeerde kant op door de buis, terug het dorp in. Roze."),
    M(_H + "06_pluismolen", "pluiszak", "klik", ["zone11_pluiszak"], item="minecraft:bundle", tip="de zak bekijken",
      namen={"zone11_pluiszak": "de deur van De Pluismolen"},
      zin="Een jutezak vol grauwe pluis. Op de zak een stempel: ZWAMZOET. EERSTE OOGST. En eronder, met de hand: \"van de Pink, met de groeten.\" Je kent dat dorp. "
          "Het was het eerste waar je kwam. Het is nu roze. Deze pluis is van lang geleden. Hij is hier nog steeds niet op."),
    M(_H + "06_pluismolen", "leiding_volgen", "loop", ["zone11_pomp_zuid"], straal=10, tip="de buis volgen naar Pompstation Zuid",
      zin="Je loopt over de buis. Hij bromt onder je voeten. Hier, bij Pompstation Zuid, komt hij samen met drie andere. Alles stroomt naar het midden. Naar de muur. "
          "Naar binnen."),
    M(_H + "07_kaasgas", "stempel_lenen", "klik", ["zone11_stempelkast"], item="minecraft:piston", tip="de stempel LANGE VINGER lenen",
      namen={"zone11_stempelkast": "de stempelkast van De Stempelfabriek"},
      zin="Achter een bureau staat Stempelmeester Comté. Hij buigt zich over een stempel voor stempels. Hij kijkt niet op. Jij pakt de stempel LANGE VINGER uit de kast. "
          "Hij is zwaar en een beetje warm. Comté mompelt: \"Gestempeld. Gestempeld. Wie stempelt de stempel?\""),
    M(_H + "07_kaasgas", "order", "klik", ["zone11_schrijftafel"], item="minecraft:paper", stand="ligt", keuze="order", tip="de order schrijven en stempelen",
      namen={"zone11_schrijftafel": "de schrijftafel achter in De Stempelfabriek"},
      zin="Je stempelt. LANGE VINGER. Het staat er. Het ziet er heel echt uit. Het is ook een beetje echt: hij zou het zelf gezegd kunnen hebben."),
    M(_H + "07_kaasgas", "order_geven", "npc", ["zone11_raclette"], tip="de order geven (klik op Raclette)",
      zin="Raclette leest de order. Hij leest hem nog een keer. Hij ruikt eraan. \"Een order. Een echte order.\" Hij drukt hem tegen zijn borst en smelt een beetje. "
          "\"Uit. Ik mag ze uitzetten. Weet je hoe lang ik al... weet je hoe warm het hier...\" Hij zet zijn helm af. Er stroomt kaas uit. Hij lacht."),
    M(_H + "07_kaasgas", "ketels_uit", "klik", ["zone11_ketel_1", "zone11_ketel_2", "zone11_ketel_3"], item="guhs:molen_tandwiel", stand="muur", hoog=1.0,
      tip="het wiel van de ketel dichtdraaien",
      namen={"zone11_ketel_1": "de westelijke ketel", "zone11_ketel_2": "de noordelijke ketel", "zone11_ketel_3": "de oostelijke ketel"},
      zin=["Het wiel piept. Je draait. Raclette draait mee aan de andere kant. De ketel sist en zwijgt.",
           "Het tweede wiel zit vast. Raclette smelt er een beetje op. Nu draait het. Sss... stil.",
           "De derde. Het laatste vuurtje gaat uit. Het wordt koud. Raclette rilt van geluk."]),
    M(_H + "08_kranen", "ploeg", "loop", ["zone11_ploeg_noord", "zone11_ploeg_oost", "zone11_ploeg_pomp"], straal=6, tip="het fluitje blazen",
      namen={"zone11_ploeg_noord": "Pompstation Noord", "zone11_ploeg_oost": "Pompstation Oost", "zone11_ploeg_pomp": "De Grote Pomp"},
      zin=["Je blaast op het fluitje. Uit een buis steekt een helm. Dan nog een. Dan twintig. \"Ploeg Noord staat klaar!\" fluistert iemand. Ze stonden er al.",
           "Fuuut. Uit de schaduw onder de tank stappen mijnwerkers. Een houweel op elke schouder. \"Ploeg Oost. We hebben soep meegenomen. Voor na.\"",
           "Bij De Grote Pomp blaas je het fluitje. De ploeg zit al tussen de poten van de jaknikker. \"Eindelijk. We zaten hier al uren te knikken.\""]),
    M(_H + "08_kranen", "op_drie", "klik", ["zone11_hoofdkraan"], item="guhs:molen_tandwiel", stand="muur", hoog=1.2, keuze="op_drie", scene="op_drie",
      tip="de hoofdkraan dichtdraaien, op drie", namen={"zone11_hoofdkraan": "de hoofdkraan van Pompstation Zuid"}),
    M(_H + "08_kranen", "stilte", "loop", ["zone11_pomp_zuid"], straal=12, na="zone11_golf:2", tip="luisteren",
      zin="Het is stil. Niet leeg-stil. Echt stil. Je hoort voor het eerst iets anders: een vogeltje. Het zit op een schoorsteen. Het weet ook niet waarom het er is. "
          "Het zingt maar wat."),
    M(_H + "09_wijsvingerpoort", "kelderluik", "klik", ["zone11_kelderluik"], item="minecraft:oak_trapdoor", stand="ligt", tip="op het luik met het verfspatje kloppen",
      namen={"zone11_kelderluik": "achter de oude bakkerij"},
      zin="Achter de oude bakkerij ligt een luik in de straat. Grijs, zoals alles. Behalve één spatje. Roze. Je klopt. Er gaat een kier open, en er komt licht uit. "
          "Echt licht. Rood en geel en blauw. \"Snel,\" zegt een stem. \"Kleur lekt.\""),
    M(_H + "10_formulier", "koekje_klerk", "npc", ["zone11_leerdammer"], tip="hem iets geven door het luikje (klik op Leerdammer)",
      zin="Het luikje gaat bijna dicht. Je schuift er iets doorheen. Het luikje stopt. Achter het glas kijkt Leerdammer naar wat er ligt. Hij pakt het op. Hij draait "
          "het om. Hij zoekt een stempel. Er is geen stempel voor. \"Dit... staat niet op mijn lijst.\" \"Het is voor jou.\" \"Voor... mij?\" Veertig jaar loket. Hij "
          "pakt een stempel, de grootste, en ramt hem op alles wat er ligt. GOEDGEKEURD. GOEDGEKEURD. GOEDGEKEURD. Hij huilt een beetje. Het stempelkussen ook."),
    M(_H + "10_formulier", "aanvraag_een", "klik", ["zone11_aanvraag_een"], item="minecraft:paper", stand="ligt", na="zone11_geheim:zone11_geheim_aanvraag_een",
      tip="de oudste aanvraag lezen", namen={"zone11_aanvraag_een": "helemaal onderin het archief"},
      zin="Een vel, geel en zacht van ouderdom. Bovenaan een oud stempel: KEUKEN VAN NOGDIEPER. Het vel is een aanvraag, ingevuld in hanenpoten. AANVRAAG: één "
          "knabbel. AANVRAGER: (geen naam, een klein pootafdrukje). REDEN: honger. Eronder, in een andere hand, heel deftig: AFGEWEZEN. ER IS NIKS. En nog verder "
          "eronder, later, in de hanenpoten, hard gekrast: dan pak ik het zelf."),
    M(_H + "11_krabbel", "besluit", "loop", ["zone11_beeld_keizer"], straal=8, scene="besluit", tip="naar het besluit luisteren"),
    M(_H + "11_krabbel", "achtervolging", "loop", ["zone11_dak_krabbel"], straal=8, tip="Krabbel achterna over de daken",
      zin=["Je rent. Een poster waait in je gezicht: WACHT OP UW BEURT. Een Holhond blaft in een steegje. Boven je, op de daken, rent een piepklein figuurtje met een "
           "veel te grote veer. \"Niet oprapen! Dat is geheim! Dat is... ook geheim! Alles is geheim! Ik weet niet eens meer wat níet geheim is!\" Papiertjes "
           "dwarrelen naar beneden."]),
    M(_H + "11_krabbel", "tas", "klik", ["zone11_toeter_tas"], item="minecraft:bundle", stand="zweef", hoog=1.5, tip="de tas van de toeter pakken",
      namen={"zone11_toeter_tas": "een toeterpaal ten oosten van het plein"},
      zin="De rapportentas hangt aan een toeter. Hij is gescheurd. Er vallen nog meer papiertjes uit: geen rapporten. Briefjes. Kleine, gevouwen, met kleurpotlood. "
          "\"Lieve Keizer.\" Op elk briefje staat dezelfde stempel. NIET RELEVANT. Van de daken in de verte roept een piepstemmetje: \"Die waren voor de prullenbak! "
          "Ik had ze nog niet weggegooid! Ik kon het niet!\" Dan is hij weg, naar de Burcht."),
    M(_H + "12_omroep", "liedje", "klik", ["zone11_grote_toeter"], item="minecraft:goat_horn", stand="zweef", hoog=1.0, keuze="liedje", scene="liedje_mo",
      tip="het liedje van Mo spelen", namen={"zone11_grote_toeter": "de grote toeter boven in De Omroeptoren"}),
    M(_H + "12_omroep", "kleur_open", "loop", ["zone11_potjes"], straal=6, na="zone11_golf:3", tip="de potjes opendoen",
      zin="Moeder Kwast staat tussen haar potjes. Ze trilt. \"Mag het?\" Jij knikt. Ze draait het eerste dekseltje los. Het rood van de bakkerij. Dan het geel van de "
          "school. Dan alles tegelijk. De potjes springen open als vuurwerk."),
    M(_H + "13_lange_vingerpoort", "overloop", "loop", ["zone11_offerschaal_1", "zone11_offerschaal_2", "zone11_offerschaal_3"], straal=6,
      tip="even rusten op de overloop",
      namen={"zone11_offerschaal_1": "de eerste overloop", "zone11_offerschaal_2": "de tweede overloop", "zone11_offerschaal_3": "de derde overloop"},
      zin=["Je rust op de eerste overloop. Er staat een lege schaal. In de rand gekrast: AFGIFTE. Je hijgt. Nog negenhonderd treden.",
           "De tweede overloop. Weer een schaal. Weer leeg. Iemand heeft er ooit een knoop in gelegd. Hij is grauw geworden.",
           "De derde. Je kijkt achterom. De stad ligt onder je, en verder de pompen, en verder de dorpen. Het ziet er van hier al anders uit."]),
    M(_H + "14_hongertrappen", "offerschaal", "klik", [f"zone11_offerschaal_{i}" for i in range(1, 11)], n=5, item="minecraft:bowl",
      schakelaar=[f"zone11_offerschaal_{i}" for i in range(1, 11)], map="zone11_offerschaal", tip="iets in de schaal leggen om te geven",
      namen={f"zone11_offerschaal_{i}": f"de {w} overloop" for i, w in enumerate(["eerste", "tweede", "derde", "vierde", "vijfde", "zesde", "zevende", "achtste",
                                                                                   "negende", "tiende"], 1)},
      zin="In de schaal staat gekrast: AFGIFTE. Je legt er een bloem in. De schaal weet niet wat hij moet doen. Hij weegt. Hij weegt nog eens. Er gaat geen lampje aan, "
          "er klinkt geen bel. Er ligt gewoon een bloem in een schaal. Dat is alles. Het is genoeg."),
    M(_H + "14_hongertrappen", "herinnering", "loop", ["zone11_laatste_trede"], straal=5, scene="de_eerste_kom", tip="op de laatste trede blijven staan"),
    M(_H + "15_grijpkazerne", "kazerne_open", "klik", ["zone11_kazernedeur"], item="minecraft:iron_door", stand="muur", hoog=0.0, na="zone11_golf:4",
      tip="de grote kazernedeuren openduwen", namen={"zone11_kazernedeur": "de grote deuren van De Grijpkazerne"},
      zin="De grote deuren van de kazerne zijn zwaar. Manchego legt zijn haak ertegen. Dan nog een haak. Dan zijn helm. Samen duwen jullie. De deuren zwaaien open naar "
          "de trap, en het licht valt naar binnen, op tien guhs die net uit een kooi zijn gekropen. Ze knipperen."),
]

# ===== finds (Vindbaar): an object you right-click =================================================================================
VONDST = {
    "feestgoed": V("guhs:vr_zone11_npc_feestgoed",
                   {"zone11_feest_soeppan": ("zone11_kaarskelder", 3, 0, -2), "zone11_feest_sokken": ("zone11_uitmond", 2, 0, 4),
                    "zone11_feest_lampjes": ("zone11_kelder_zuchtdorp", 1, 0, 1), "zone11_feest_accordeon": ("zone11_holle_hoeve", 10, 0, 6)},
                   "minecraft:cauldron", "het feestgoed pakken",
                   {"zone11_feest_soeppan": "de soeppannen in De Kaarskelder", "zone11_feest_sokken": "de kist sokken bij Ploeter aan De Uitmond",
                    "zone11_feest_lampjes": "de lampjes in de kelder van Zuchtdorp", "zone11_feest_accordeon": "de accordeon in de schuur van Holle Hoeve"},
                   geef="feestgoed",
                   zin=["Drie soeppannen, in elkaar gestapeld. Ze rammelen als je ze optilt. Kaarsvet: \"Niet rammelen. Wel meenemen.\"",
                        "Een kist sokken uit Onderdak, met een briefje van Knus: \"Voor wie er komt. Plus één.\" Ploeter: \"Hij was nat. Ik heb hem uitgewrongen. De sokken niet.\"",
                        "Een mand vol lampjes, elk in een sokje. Uit de kelder klinkt: \"Neem maar. Wij hebben er nu een.\"",
                        "In de schuur van Holle Hoeve staat een accordeon onder een zeil. Je tilt hem op. Hij zucht. Heel lang. Dan piept hij."]),
    "rapportblad": V("guhs:vr_zone11_npc_rapportblad",
                     {"zone11_rapportblad_1": ("zone11_wachtrijplein", 12, 0, -8), "zone11_rapportblad_2": ("zone11_wachtrijplein", 18, 0, -14),
                      "zone11_rapportblad_3": ("zone11_wachtrijplein", 24, 0, -6), "zone11_rapportblad_4": ("zone11_wachtrijplein", 30, 0, -16),
                      "zone11_rapportblad_5": ("zone11_wachtrijplein", 22, 0, -22)},
                     "minecraft:paper", "het blad oprapen",
                     {"zone11_rapportblad_1": "een steegje bij het plein", "zone11_rapportblad_2": "een dakgoot", "zone11_rapportblad_3": "een toeterpaal",
                      "zone11_rapportblad_4": "een trap tussen twee terrassen", "zone11_rapportblad_5": "een vensterbank"},
                     geef="rapportblad", stand="ligt",
                     zin=["Een blad van het rapport: \"Meterstand: Zijdeland: roze. Vadswatt: roze.\"",
                          "Nog een blad: \"Ridderrijk: nul. Berg: nul. Dorpen: roze. Pompen: roze.\"",
                          "Een blad vol doorgestreepte zinnen: \"Hoe zeg ik dit tegen hem.\" Doorgestreept. Nog eens. En nog eens.",
                          "\"De Duim houdt een deur open. Vrijwillig. Ik heb het woord opgezocht.\"",
                          "\"Hij vroeg vanochtend of ik ooit iets gekregen heb. Ik zei: een ganzenveer. Toen zei hij niks meer. Heel lang.\""]),
    "roze_krijt": V("teller:zone11_roze_krijt",
                    {"zone11_roze_krijt_1": ("zone11_grauwhoven", 6, 0, 2), "zone11_roze_krijt_2": ("zone11_grauwhoven", 40, 0, -20),
                     "zone11_roze_krijt_3": ("zone11_wachtrijplein", 30, 0, 20), "zone11_roze_krijt_4": ("zone11_kleurkelder", -70, 6, 30),
                     "zone11_roze_krijt_5": ("zone11_kleurkelder", -20, 6, 10)},
                    "minecraft:pink_dye", "het krijtpijltje volgen",
                    {"zone11_roze_krijt_1": "net binnen De Wijsvingerpoort", "zone11_roze_krijt_2": "een ringstraat", "zone11_roze_krijt_3": "achter het Plein van de Wachtrij",
                     "zone11_roze_krijt_4": "een steegje naar het oosten", "zone11_roze_krijt_5": "de hoek van de oude bakkerij"},
                    stand="ligt", kleur="FF9AD0",
                    zin=["Laag op een stoeprand, waar een Mika nooit kijkt: een piepklein roze pijltje. Het wijst de stad in.",
                         "Weer een pijltje, onder een poster. MAGER IS MOOI, staat erboven. Het pijltje wijst er stiekem van weg.",
                         "Een pijltje op een traptree. Iemand heeft er een hartje achter getekend. Bijna weggepoetst. Bijna.",
                         "Het pijltje wijst een steegje in. Het steegje ruikt naar brood. Heel lang geleden brood.",
                         "Het laatste pijltje. Het wijst naar beneden. Naar een luik met een verfspatje."]),
}

# ===== the lookouts (8; the uitkijk kern + the book) ================================================================================
UITKIJK = ["zone11_rietkop", "zone11_watertoren", "zone11_schoorsteen", "zone11_omroeptop", "zone11_paleisdak", "zone11_trede900", "zone11_duimtoren",
           "zone11_troonbalkon"]
