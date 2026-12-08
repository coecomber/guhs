"""Zone 11 Het Keizerrijk, slice verhaal: the texts that are not a quest or a person (VERHAAL11 2-5, 7, 9-11): where-phrases, items, scenes,
choices, the 28 Kinderbriefjes, the 5 letters, treasures, secrets, the Gids, titles, the book's rows and the short lines Java says.
Read by tools/features/vadsrijk_zone11_verhaal.py. Dutch (en_us gets the same Dutch); no long dashes.
"""

# ===== where (the tracker's "bij ... in ...") ======================================================================================
PLEK_POI = {
    "zone11_kampvuur_kaarskelder": "bij het kampvuur in De Kaarskelder",
    "zone11_kelder_zuchtdorp": "bij het krijtvlammetje van de verstopte kelder in Zuchtdorp",
    "zone11_heg": "bij de heg aan de rand van Zuchtdorp, met zicht op de pomp",
    "zone11_rij_zuchtdorp": "bij de rij guhs voor de dorpspomp van Zuchtdorp",
    "zone11_dorpspomp_zuchtdorp": "onder de dorpspomp van Zuchtdorp",
    "zone11_deur_moos": "bij de deur met de deuk, het derde huisje van Zuchtdorp",
    "zone11_kelder_tafel": "aan de tafel in De Kaarskelder",
    "zone11_feest_soeppan": "bij de soeppannen in De Kaarskelder",
    "zone11_geefronde": "op het dorpsplein van Stilleveen",
    "zone11_rij_stilleveen": "bij de rij voor de Grote Dorpspomp van Stilleveen",
    "zone11_dorpspomp_stilleveen": "bij de Grote Dorpspomp van Stilleveen",
    "zone11_vatting_1": "voor De Ringvingerpoort, onder de lege vatting met het sterretje",
    "zone11_vatting_2": "voor De Wijsvingerpoort, onder de stenen vinger die STIL wijst",
    "zone11_vatting_3": "voor De Lange-Vingerpoort, onder het gebeitelde kaasje",
    "zone11_vatting_4": "voor De Duimpoort, onder het stenen duimzegel",
    "zone11_kampvuur_lekke_buis": "bij het kampvuur in de lege leiding van Kamp Lekke Buis",
    "zone11_pluiszak": "bij de deur van De Pluismolen",
    "zone11_pomp_zuid": "bij Pompstation Zuid",
    "zone11_leidingpaneel_zuid": "bij het wandpaneel van Pompstation Zuid",
    "zone11_stempelkast": "bij de stempelkast in De Stempelfabriek",
    "zone11_schrijftafel": "aan de schrijftafel achter in De Stempelfabriek",
    "zone11_ketel_1": "bij de ketels van De Kaasgasketels",
    "zone11_ploeg_noord": "bij Pompstation Noord",
    "zone11_hoofdkraan": "bij de hoofdkraan van Pompstation Zuid",
    "zone11_roze_krijt_1": "net binnen De Wijsvingerpoort, laag op de stoeprand",
    "zone11_kelderluik": "bij het luik met het verfspatje, achter de oude bakkerij van Grauwhoven",
    "zone11_kampvuur_kleurkelder": "bij het kampvuur in De Kleurkelder",
    "zone11_stempelspel": "aan Het Grote Loket",
    "zone11_aanvraag_een": "helemaal onderin het archief van Het Stempelpaleis",
    "zone11_beeld_keizer": "bij het beeld van de Keizer op het Plein van de Wachtrij",
    "zone11_dak_krabbel": "op de daken ten oosten van het Plein van de Wachtrij",
    "zone11_rapportblad_1": "op de straten en daken rond het Plein van de Wachtrij",
    "zone11_toeter_tas": "bij een toeterpaal ten oosten van het Plein van de Wachtrij",
    "zone11_posterplein_1": "op het Plein van de Wachtrij, bij de posters",
    "zone11_grote_toeter": "bij de grote toeter boven in De Omroeptoren",
    "zone11_potjes": "bij de potjes in De Kleurkelder",
    "zone11_offerschaal_1": "bij de lege offerschaal op de eerste overloop van De Hongertrappen",
    "zone11_kampvuur_laatste_tree": "bij het kampvuur van Kamp Laatste Tree",
    "zone11_laatste_trede": "op de laatste trede, voor De Duimpoort",
    "zone11_kazernedeur": "bij de grote deuren van De Grijpkazerne",
    "zone11_finale_ingang": "bij de trap naar beneden in De Poortkamer",
    "zone11_troonbalkon": "op het troonbalkon boven de Lege Schaal",
    "zone11_laatste_tree": "in Kamp Laatste Tree",
}
PLEK_GEBIED = {
    "zone11_kaarskelder": "in De Kaarskelder, op de noordoever naast De Uitmond",
    "zone11_zuchtdorp": "in Zuchtdorp, achter De Grenspoort",
    "zone11_huisje_moos": "bij het derde huisje van Zuchtdorp",
    "zone11_stilleveen": "op het dorpsplein van Stilleveen",
    "zone11_poort1": "bij De Ringvingerpoort in de eerste muur",
    "zone11_lekke_buis": "in Kamp Lekke Buis, in de Pompgordel",
    "zone11_pluismolen": "bij De Pluismolen, in de Pompgordel",
    "zone11_stempelfabriek": "in De Stempelfabriek, in de Pompgordel",
    "zone11_grauwhoven": "in Grauwhoven, net binnen de tweede muur",
    "zone11_loket": "bij Het Grote Loket in Grauwhoven",
    "zone11_stempelpaleis": "in Het Stempelpaleis in Grauwhoven",
    "zone11_wachtrijplein": "op het Plein van de Wachtrij in Grauwhoven",
    "zone11_omroeptoren": "in De Omroeptoren van Grauwhoven",
    "zone11_hongertrappen": "aan de voet van De Hongertrappen, net binnen de derde muur",
    "zone11_laatste_trede": "op de laatste trede, voor De Duimpoort",
    "zone11_kazerne": "in De Grijpkazerne, boven aan De Hongertrappen",
    "zone11_poort4": "bij De Duimpoort, boven aan De Hongertrappen",
    "zone11_land1": "in het grauwe land buiten de dorpen",
    "zone11_land2": "in de Pompgordel",
    "zone11_stad": "in de straten van Grauwhoven",
    "zone11_trappen": "op De Hongertrappen",
}
KAMPVUUR_NAAM = {"zone11_kaarskelder": "De Kaarskelder", "zone11_poortvuur": "Het Poortvuur", "zone11_zuchtdorp": "Zuchtdorp",
                 "zone11_stilleveen": "Stilleveen", "zone11_lekke_buis": "Kamp Lekke Buis", "zone11_pomp_oost": "Pompstation Oost",
                 "zone11_kleurkelder": "De Kleurkelder", "zone11_laatste_tree": "Kamp Laatste Tree", "zone11_schaalrand": "De Schaalrand"}
UITKIJKEN = {"zone11_rietkop": "De Rietkop", "zone11_watertoren": "De watertoren van Stilleveen", "zone11_schoorsteen": "De hoogste schoorsteen",
             "zone11_omroeptop": "De top van De Omroeptoren", "zone11_paleisdak": "Het dak van Het Stempelpaleis", "zone11_trede900": "De negenhonderdste trede",
             "zone11_duimtoren": "De Duimtoren", "zone11_troonbalkon": "Het troonbalkon"}

# ===== quest items and keepsakes (vr_zone11_npc_<id>): (name, texture, lore) ==========================================================
QUEST_ITEMS = {
    "lampje": ("Kelderlampje", "minecraft:item/lantern", "Eén per kelder. Meer valt op."),
    "kookboekje": ("Kookboekje van Kaarsvet", "minecraft:item/writable_book", "Driehonderd gram bloem. Een kluitje boter. Geen enkele zucht."),
    "feestgoed": ("Feestgoed", "minecraft:item/cake", "Voor het Deelfeest. Soep, sokken, lampjes, een accordeon die piept."),
    "rapportblad": ("Rapportblad van Krabbel", "minecraft:item/paper", "Meterstand: roze. Doorgestreept. Nog eens."),
    "grauwe_brief": ("Grauwe brief uit Nooitgenoeg", "minecraft:item/paper", "Koud. Plat. De laatste."),
    "kleurpotloodje": ("Kleurpotloodje", "minecraft:item/stick", "Zeven briefjes gevonden. Er zit nog een puntje aan. Precies genoeg voor één antwoord."),
    "brievenbusje": ("Brievenbusje", "minecraft:item/bundle", "Veertien briefjes. Het busje is klein. Het past er toch in."),
    "stapeltje_briefjes": ("Stapeltje briefjes", "minecraft:item/paper", "Eenentwintig. Lieve Keizer, lieve Keizer, lieve Keizer."),
    "precies_kroontje": ("Een kroontje dat precies past", "minecraft:item/gold_nugget", "Te klein. Precies goed."),
}

# ===== the four walls: the line at an empty setting without the ring (VERHAAL11 4, per wall the raid's place) =====================
RING_GEEN = {
    1: "Boven de poort zit een lege vatting met een sterretje erin gekrast. Er past een ring in. Een hele dunne, van een hertogin. Die heb je nog niet. "
       "Hij ligt in het Zijdeland, bij een toren die de sterren uitdoet (De Sterrendovende Toren, zone 6).",
    2: "Boven de poort wijst een stenen vinger naar beneden: STIL. In zijn nagel zit een lege vatting. Er past de ring van een kanselier in. Die heb je nog niet. "
       "Hij ligt in Vadswatt, boven in een toren vol toeters (De Wijstoren, zone 7).",
    3: "In de poort is een kaasje gebeiteld. Midden in het kaasje zit een lege vatting. Er past de ring van een generaal in. Die heb je nog niet. "
       "Brie, de generaal, heeft hem nog, in het Ridderrijk (zone 8). Hij geeft hem aan wie hem eerlijk verslaat.",
    4: "Op de deuren drukt een stenen duim, zo groot als een huis. In de duimnagel zit een lege vatting. Er past de ring van een maarschalk in. Die heb je nog niet. "
       "Hij zit in De Holle Berg, aan de duim van wie De Grote Pers bedient (zone 10).",
}
RING_LIJN = "Je houdt de ring omhoog. De vatting gloeit even. Maar het verzet is nog niet zover. Maak eerst het land hiervoor af."

# ===== choices on the talking screen (Z11Keuze): id -> (lines, options, good index (-1: all good), line after a wrong one) ===========
KEUZE = {
    "order": (["Je doopt de pen in de inkt. Hoe onderteken je de order van de generaal?"],
              ["Getekend: Brie (Generaal, Winnaar).", "Getekend: Brie (Generaal, Een Beetje Winnaar).",
               "Getekend: Brie (die eigenlijk nog nooit iets gewonnen heeft, maar dat geeft niet)."], -1, ""),
    "op_drie": (["Door alle buizen tegelijk klinkt de stem van Pikhouweel, hol en blikkerig: \"Eén...\" Bong, antwoorden de houwelen. \"Twee...\" Bong.",
                 "Je handen liggen op de hoofdkraan. Wanneer draai je?"],
                ["Nu! Snel!", "Ik wacht op drie.", "Ik draai vast een beetje, alvast."], 1,
                "\"Ho! Nee! Dat was twee!\" galmt Pikhouweel door de buizen. \"Ik tel nog eens. Langzamer. Voor de Mika's.\""),
    "liedje": (["De grote toeter is koud. Halloumi kijkt met grote ogen. Het liedje van Muzikant Mo begint met drie tonen. Hoe ging het ook alweer?"],
               ["Tuut. Tuut. Tuuuut. (hoog, hoog, laag)", "Toe-tie-toe. (laag, hoog, laag)", "Tie-tie-toe-tie. (hoog, hoog, laag, hoog)"], 1,
               "Er komt een geluid uit als een koe met hik. Halloumi piept. \"Dat... was het niet. Ik weet het. Ik heb het gehoord. Uit de Wijstoren. Lang geleden. Probeer nog eens.\""),
}
KEUZE_UIT = {   # what follows a good answer (per option when all are good)
    "order": ["\"AAN ALLE KETELS. UIT. Getekend: Brie (Generaal, Winnaar).\" Het stempel staat er schuin op. Dat staat stoerder.",
              "\"AAN ALLE KETELS. UIT. Getekend: Brie (Generaal, Een Beetje Winnaar).\" Eerlijk. Hij zou het goedkeuren.",
              "\"AAN ALLE KETELS. UIT. Getekend: Brie (die eigenlijk nog nooit iets gewonnen heeft, maar dat geeft niet).\" Raclette zal later zeggen: \"Dat... klinkt echt als hem.\""],
}

# ===== scenes: id -> (title, subtitle, lines). Ours: the main line's moments, the walls, the waves, the throne room, after the raid.
# The finale's (hapje .. na_de_aftiteling) are played by the finale slice; vahoegje_groot, vleugels, bloeiwegen and na_de_aftiteling have a
# text fallback here for when it is not in the tree. =====================================================================================
SCENES = {
    "deelfeest": ("Stilleveen", "wat groeit, lekt niet", [
        "Het plein staat vol. Zes dorpen. Grijs, dun, stil. Edammer staat op een kist met zijn kookboek. \"Eerste dorp! Zuchten!\"",
        "Niemand zucht. Opa Zucht staat op. Hij laat één zucht ontsnappen, zijn zevenhonderdste, maar niet in de pomp. Hij blaast hem in de accordeon. Het ding piept. Het is een liedje.",
        "Kaarsvet zet een pan soep op de eerste tafel. \"Wie wil er nog?\" Niemand weet wat ze moeten zeggen. Dan zegt een heel klein stemmetje achterin: \"Ik.\" Het is Tuitje.",
        "Dan zegt iedereen het."]),
    "op_drie": ("De Pompgordel", "op drie", [
        "Door alle buizen tegelijk klinkt de stem van Pikhouweel, hol en blikkerig: \"Eén...\" Uit vier stations, heel ver weg, antwoorden houwelen op de buis: bong. \"Twee...\" Bong.",
        "Pompmeester Gruyère komt de trap op rennen. Er zitten gaten in zijn jas, zijn helm, zijn plan. \"Wie heeft er aan mijn kranen...\"",
        "\"DRIE!\"",
        "Vier kranen tegelijk. Een zucht door de hele gordel. De jaknikkers stoppen, één voor één, van het westen naar het oosten, als dominostenen. "
        "De laatste knikt nog één keer. Ja. Dan niet meer."]),
    "besluit": ("Grauwhoven", "het besluit", [
        "Krabbel klimt op een kist onder het beeld van de Keizer. Hij is zo klein dat je alleen zijn veer ziet. Hij leest piepend voor, door een toeter die te groot is.",
        "\"Besluit van de Keizer. Wegens twee nullen. Iedereen geeft het dubbele. Wie lacht, geeft het driedubbele. Wie...\" Hij stopt. Hij leest het voor zichzelf. "
        "\"Wie... deelt... wordt...\" Hij kijkt op. Hij ziet jou. Hij ziet je kleur.",
        "\"U bent die ridder. Van de rapporten. Van de Pink, de Ring, de Wijs, de Lange en de Duim. U staat in al mijn rapporten.\" Hij rent weg."]),
    "liedje_mo": ("Grauwhoven", "uit elke toeter", [
        "Je blaast. Uit de grote toeter komt het liedje van Mo, een beetje vals. Halloumi piept van schrik. Dan zet hij langzaam alle knoppen omhoog.",
        "Uit elke toeter in de stad. Op elk plein, in elke straat, boven de wachtrij. Iedereen kijkt omhoog.",
        "In de zigzagrij op het plein staat iemand al veertig jaar. Mevrouw Volgende. Ze tikt met haar voet. Eén keer. Twee keer. Ze stapt uit de rij. Ze danst. "
        "Alleen. Dan niet meer alleen.",
        "Onder de stad vliegt het luik van De Kleurkelder open."]),
    "de_eerste_kom": ("Herinnering", "als hij vol is", [
        "Je bent een piepklein grijs katje met rode Mika-oogjes en een kroon die over je oren valt. Je loopt. Achter je ligt een lege laan met koningen van steen. "
        "Voor je ligt niks. De rand van de wereld.",
        "Je bent moe. Je hebt honger. Je hebt altijd honger.",
        "Je gaat zitten, op kale grond. Je krabt met je pootjes een kuiltje. Een heel klein kuiltje. Zo groot als een bordje.",
        "\"Als hij vol is,\" zeg je tegen niemand, \"heb ik nooit meer honger.\"",
        "Je kijkt in het kuiltje. Het is leeg. Je krabt het groter.",
        "Het beeld schuift. Het kuiltje is een kom. De kom is een meer. Het katje is een kat. De kat is een bergketen. De kom is nog steeds leeg.",
        "Terug op de trap. Voor je, achter De Duimpoort, maalt het spinnen. Grrr... grrr."]),
    # --- the four walls: WHICH ring of WHICH raid (VERHAAL11 5.1; user rule) ---
    "ringpoort1": ("Keizersring van de Ringvinger", "uit De Sterrendovende Toren, de raid van het Zijdeland (zone 6)", [
        "Je houdt de ring omhoog. Hij springt uit je hand, de lege vatting in boven de poort. De vatting gloeit lichtblauw, als een ster die net aangaat.",
        "Een flits, warm, als de troonzaal maar dan anders: het Zijdeland. De Moederoase. Hertogin Ringeling zit aan het water, de vijf sterrenbakens branden weer. "
        "Ze telt haar tenen. Negen ringen.",
        "Dit is de ring die je kreeg toen je haar De Sterrendovende Toren uit hielp. De raid van zone 6. Hij was van haar kleinste teen.",
        "Uit de ring springen vijf sterretjes naar de torens van de muur. Op elke toren gaat een baken aan. De deuren draaien open op de maat van het aangaan.",
        "Ringeling (haar stem, van heel ver): \"Eentje minder. Mijn tenen voelen zo licht.\""]),
    "ringpoort2": ("Keizersring van de Wijsvinger", "uit De Wijstoren, de raid van Vadswatt (zone 7)", [
        "Je houdt de ring omhoog. Hij vliegt naar de stenen vinger boven de poort en schuift om zijn knokkel. De vinger gloeit lila.",
        "Een flits, warm: Vadswatt. De Wijstoren. Uit alle toeters komt het liedje van Muzikant Mo. Kanselier Wijsneus fluit mee, vals.",
        "Dit is de ring die je kreeg toen jullie De Wijstoren stil kregen. De raid van zone 7. Hij zat om de vinger die alles aanwees.",
        "De stenen vinger, die naar beneden wees (STIL), draait langzaam omhoog en wijst naar de lucht. Alle posters op de poort laten los en dwarrelen weg.",
        "Wijsneus (zijn stem, van heel ver): \"Kijk. Daar. Dat is de lucht. Die was er altijd al.\""]),
    "ringpoort3": ("Keizersring van de generaal", "gegeven door Brie, in het Ridderrijk (zone 8)", [
        "Je houdt de ring omhoog. Hij is zo dun dat je hem bijna niet ziet. Hij springt in de vatting midden in het gebeitelde kaasje. De vatting gloeit goud. De ring rammelt.",
        "Een flits, warm: het Ridderrijk. Het toernooiveld. Brie poetst medailles naast Scheidsrechter Uilke. Op zijn borst één medaille: \"Voor het Eerlijk Toegeven\".",
        "Deze ring kreeg je niet in een raid. Brie gaf hem je zelf, met een traan, toen hij toegaf dat hij nooit iets gewonnen had. Hij had hem jaren opgepoetst. Tot hij zo dun werd.",
        "Even gebeurt er niks. Dan, klik. Uit de torens blazen kaastoeters een fanfare, compleet vals. De poort gaat open.",
        "Brie (zijn stem, van heel ver): \"Hij past! Nou ja. Bijna. Dat is ook passen!\""]),
    "ringpoort4": ("Keizersring van de Duim", "uit De Grote Pers, de raid van De Holle Berg (zone 10)", [
        "Je houdt de ring omhoog. Hij vliegt naar de duimnagel van het stenen zegel op de deuren. Het zegel gloeit oranje. Maar het laat niet los.",
        "Een flits, warm: De Holle Berg. De Grote Pers staat stil. Maarschalk Drukduim staat aan de koekjespers, met sokken van Knus over zijn duimen.",
        "Dit is de ring die Drukduim afgaf toen jullie De Grote Pers stillegden. De raid van zone 10. Hij zat om de sterkste duim van het rijk.",
        "Dan stapt Drukduim zelf het beeld in. Hij trekt een sok van zijn duim en legt zijn echte duim in de stenen afdruk. Hij past precies. "
        "\"Ik. Ken. Deze. Afdruk. Hij is. Van mij. Gemaakt. Van steen.\"",
        "Het zegel breekt in tweeën. Drukduim zet zijn schouder tegen de deur. \"Ik. Hou. Hem. Open.\""]),
    # --- the four waves: the grey pulls away, the land turns green and pink, the guhs round (VERHAAL11 5.2; user rule) ---
    "grauw_weg_1": ("De Bezette Dorpen", "de vads komt terug", [
        "De stilte. Alles stopt. Ver weg, achter de muren, hapert het malen. Grrr... gr... Een tel niks.",
        "Het hart. Op de Grote Dorpspomp van Stilleveen springt een roze vonk op. De pomp spuugt een fontein van bloesem.",
        "De golf. Vanaf de pomp rolt een roze golf over het land. Waar hij komt, wordt het gras groen. Bloemen springen open, roze en geel en wit. De daken krijgen hun kleur terug.",
        "De golf rolt over Zuchtdorp. Op de deur met de deuk wordt het krijt weer fel: PIKKIE EN FLAPOOR WONEN HIER.",
        "Over de weg lopen Mager Moos en Pikkie het dorp in, met Flapoor. Opa Zucht staat op van zijn bankje. Hij zucht niet. Hij giechelt.",
        "In alle kelders tegelijk gaan lampjes aan. Dan de luiken open. Dan de ramen.",
        "De guhs. Magere guhs worden rond, plop, plop, plop. Holle guhs krijgen kleur van binnen uit. Iedereen springt: \"VAHOEG!\" Mika's vluchten in poefjes.",
        "De Vadsleiding naar de muur barst open en loopt vol bloesem.",
        "De muur. De golf botst tegen de eerste muur en stopt. De muur blijft grauw. Achter de muur maalt het spinnen. Het Oog kijkt."]),
    "grauw_weg_2": ("De Pompgordel", "de buizen bloeien", [
        "De stilte. Alles stopt. Het malen hapert, een tel.",
        "Het hart. Op de hoofdkraan van Pompstation Zuid springt een roze vonk op.",
        "De golf. Langs elke buis springt een rij bloemen open, de hele gordel door, als een lont. Vanaf Zuid, naar Noord, naar Oost, naar De Grote Pomp.",
        "De jaknikkers staan stil. Uit de schoorstenen komen roze rookringen.",
        "In de tanks groeit gras. Bij De Kaasgasketels staat Raclette in een vest. Hij zwaait.",
        "Over een buis rijdt de eerste draisine, met twee mijnwerkers die pompen en zingen: \"Eén, twee, hak.\"",
        "De guhs. Mijnwerkers worden rond, Pompknechten vluchten in poefjes, Pijpslangen worden groen. Iedereen roept \"VAHOEG!\" door de buizen, en het galmt.",
        "Het pluis bij de molen wordt wit en zacht.",
        "De muur. De golf botst tegen de tweede muur en stopt. Die blijft grauw. Erachter maalt het spinnen. Het Oog kijkt."]),
    "grauw_weg_3": ("Grauwhoven", "kleur lekt", [
        "De stilte. De toeters zwijgen. Het malen hapert.",
        "Het hart. Boven op De Omroeptoren springt een roze vonk uit de grote toeter.",
        "De golf. Uit De Kleurkelder spuiten de potjes omhoog als vuurwerk. De kleur valt als regen over de stad.",
        "Elke muur krijgt zijn oude kleur terug. De bakkerij rood. De school geel. Het huis van mevrouw Pommel blauw.",
        "De posters vliegen op als duiven en worden kindertekeningen. Een koe. Een zon. Een guh.",
        "De wachtrij lost op in een polonaise. Mevrouw Volgende voorop.",
        "Het beeld van de Keizer op het plein krijgt van iemand een sjaal om.",
        "De guhs. Grijze guhs worden rond en gekleurd. Klerken vluchten in poefjes. Holhonden kwispelen. \"VAHOEG!\" uit elke toeter.",
        "De muur. De golf botst tegen de derde muur en stopt. Die blijft grauw. Achter de muur ligt de trap. Het Oog kijkt."]),
    "grauw_weg_4": ("De Hongertrappen", "tot hier", [
        "De stilte. Alles stopt. Het malen hapert, langer dan ooit.",
        "Het hart. Bij de kazernedeuren, boven aan de trap, springt een roze vonk op.",
        "De golf rolt van boven naar beneden, de trap af. Elke offerschaal op elke overloop loopt over van bloemen, honderd treden per tel.",
        "De treden worden groen. Duizend treden, groen.",
        "Holle Wachters gaan zitten en vallen in slaap, met een bloem in hun schaal.",
        "De guhs uit de kooien worden rond. Magere Blubs worden bol en rollen de trap af van plezier.",
        "Dan rolt een tweede, kleinere golf terug omhoog, tegen de burchtmuur.",
        "Hij stopt. De Burcht blijft grauw.",
        "Achter de muur beweegt de rug. \"Nog niet.\""]),
    # --- the throne room after every ring (VERHAAL11 3.3) ---
    "troonzaal11_1": ("Burcht Nooitgenoeg", "de troonzaal", [
        "Een mager grauw pootje op een leuning. Het kroontje in tegenlicht. Hofschrijver Krabbel leest de meterstand.",
        "\"Meterstand, heer. De dorpen... roze.\"",
        "Tik-tik-tik-tik-tik. \"Roze. Is geen. Stand.\"",
        "\"Nee heer. Maar het staat er.\""]),
    "troonzaal11_2": ("Burcht Nooitgenoeg", "de troonzaal", [
        "Een mager grauw pootje op een leuning. Het kroontje in tegenlicht.",
        "\"De pompen... staan stil. Er komt... bloesem uit de buis, heer. Moet ik de bloesem wegen?\"",
        "Het pootje tikt niet.",
        "Buiten hapert het spinnen."]),
    "troonzaal11_3": ("Burcht Nooitgenoeg", "de troonzaal", [
        "Een mager grauw pootje op een leuning. Door de ramen van de troonzaal spelen de toeters van de stad het liedje van Muzikant Mo.",
        "Krabbel neuriet heel even mee. Hij schrikt van zichzelf. \"Pardon, heer.\"",
        "Het pootje gaat naar het kroontje. Het voelt eraan."]),
    "troonzaal11_4": ("Burcht Nooitgenoeg", "de troonzaal", [
        "Krabbel leest niks voor. Hij staat met een leeg vel.",
        "\"Heer... er is niks meer om te tellen. Alles is... gegeven.\"",
        "Een heel lange stilte.",
        "Dan, voor het eerst, beweegt de kam rond de Schaal. Het hele land trilt.",
        "Burcht Nooitgenoeg."]),
    # --- after the first raid clear (VERHAAL11 5.3) ---
    "piepvel_vrij": ("De Kale Kerker", "een cape met muisjes", [
        "Graaf Piepvel staat in zijn hemdje op de trap van de Kale Kerker.",
        "Iemand van het verzet legt een gebreide cape om hem heen. Van Knus. Grijs met een rode draad. Er zitten muisjes op geborduurd, scheef.",
        "\"Voor mij? Met... muisjes erop? Die ik niet... die gewoon... erop zitten?\"",
        "Hij piept. Een echte muis klimt op zijn schouder. Hij laat hem zitten."]),
    "vijf_vingers": ("De Poortkamer", "een hand", [
        "In de Poortkamer staan ze voor het eerst samen: Piepvel, Ringeling, Brie, Wijsneus, Drukduim. Vijf Vingers. Ze weten niet wat ze moeten doen.",
        "Drukduim steekt zijn hand uit, met vijf vingers. Ze leggen hun handen erop.",
        "\"Een. Hand,\" zegt hij.",
        "Brie: \"Wat een prachtig moment! Ik zou er een medaille voor maken, maar ik doe dat niet meer.\""]),
    "troondeur": ("De Troondeur", "vanaf hier alleen", [
        "De troondeur staat open. Drukduim houdt hem. Achter de deur: een balkon, de Schaal, en het spinnen.",
        "Fluister: \"Vanaf hier...\" (ze fluistert nog zachter) \"...ga je alleen. Wij wachten. Wij zijn er. Dat is ook iets.\"",
        "Vahoegje snuffelt aan de troondeur. Hij wil erdoor. Hij weet iets. Hij is een draakje. Hij weet het toch.",
        "Iedereen uit de groep krijgt zijn eigen weg naar beneden. Ieder alleen. Zo moet het."]),
    # --- the finale slice's scenes: our text fallback only ---
    "vahoegje_groot": ("De volle Schaal", "groot genoeg", [
        "Vahoegje springt in de volle Schaal en duikt onder. Er komen roze belletjes boven. Heel veel.",
        "Dan komt er een kop boven, en nog een stuk nek, en vleugels, en nog meer vleugels. Hij is groot. Groot genoeg om op te zitten.",
        "Hij schudt zich uit als een hond en iedereen op het balkon is roze en nat. Hij gaat voor je liggen. Hij kijkt over zijn schouder. Hij wacht."]),
    "vleugels": ("Vahoegje", "de lucht die je kent", [
        "Een grote schaduw. Vahoegnir, de moeder-draak, landt op de burchtmuur. Ze is roze en enorm. Vahoegje piept en duikt tegen haar aan.",
        "Vahoegnir: \"Kijk eens aan. Groot genoeg om iemand te dragen. Ik droeg ooit niemand. Ik had het moeten doen.\"",
        "\"Hij is nu van jou, ridder. Klim maar op. Op de grond haalt niemand hem in. Niemand. Hooguit even hard.\"",
        "Vahoegje spreidt zijn vleugels. Hij springt. Hij komt een meter van de grond. Hij ploft terug. Hij kijkt beteuterd.",
        "Vahoegnir (lacht, warm): \"Nog niet, kleintje. Een draak vliegt alleen boven land dat hij kent. Elk hoekje. Elk kampvuur. Elk verstopt knuffeltje.\"",
        "\"En hij kent het land zoals jij het kent. Ken jij een land helemaal, dan kent hij de lucht erboven.\"",
        "Rijden: Vahoegje loopt overal, zo snel als het snelste rijdier dat er is.",
        "Vliegen boven de eilanden: heb je de eerste 5 zones (Zwamzoet tot en met Hoogvads) allemaal op 100 %% in je Verkenningsboek, dan vliegt hij boven die vijf zones.",
        "Vliegen boven het vasteland: heb je alle zones van het vasteland op 100 %%, dan vliegt hij ook overal op het vasteland. Waar je nog bent, zie je in de Gids op de bladzijde Vleugels.",
        "\"Deze ene keer draag ik jullie. Ik ken de weg. Ik ken alle wegen.\""]),
    "bloeiwegen": ("Het Keizerrijk", "De Bloeiwegen", [
        "Vahoegnir draagt jou en Vahoegje, die zich aan haar staart vasthoudt, over de Burcht. Over de groene trap. Over de stad vol kleur, waar Mevrouw Volgende nog steeds danst.",
        "Over de bloeiende buizen van de Pompgordel, waar guhs op draisines rijden. Over de dorpen, waar Pikkie met Flapoor op het dak van het derde huisje zit en zwaait.",
        "De Vadsleidingen zijn overal dood en vol bloesem. Ze lopen als roze lijnen over de hele wereld, naar het westen. Op de kaart heten ze nu De Bloeiwegen.",
        "Een roze golf rolt over de wereldkaart naar links: De Holle Berg, het Opengeslagen Boek, het Ridderrijk, Vadswatt, het Zijdeland, Hoogvads, de eilanden. Tot aan Knuffelkamp.",
        "Vahoegnir zet je af bij de poortmond van De Holle Berg, aan de kant van Onderdak, en vliegt door naar het zuidoosten, naar een vulkaan aan de horizon."]),
    "na_de_aftiteling": ("Knuffelkamp", "nog eentje", [
        "Avond op Knuffelkamp. Het kampvuur. Kok Knapperkorst bakt koekjes. Boven het water hangen twee manen. Eén is roze, met een gezichtje.",
        "Uit de bosjes komt een klein mager katje met rode Mika-oogjes en een kroontje dat precies past. Het heeft een halve koek bij zich. Die is op. Het steekt zijn pootje uit.",
        "\"...Nog eentje?\"",
        "Kok: \"Natuurlijk, lieverd. Ze zijn een beetje zwart aan de onderkant. Dat hoort zo.\""]),
}
SCENE_EXTRA = {
    "na_de_aftiteling.briefjes": "Naast het katje ligt een stapeltje briefjes met kleurpotlood. Het katje leest. Het lacht. Voor het eerst. Het is een heel klein lachje. "
                                 "Je hoort het bijna niet.",
}
# the four field bosses, the raid and the finale while their slice is not in the tree (a stand-in at the spot, like zone 10)
STAND = {
    "kudde": "(De Uitgeholde Kudde is er nog niet: de herderin belt, de schapen blaten één keer, en lopen dan achter haar aan. Zolang de wezens er niet zijn, telt dit.)",
    "pomp": "(De Grote Pomp komt nog niet tot leven. Lekje drukt op een knop die er niet is. De pomp knikt nee. Zolang de bazen er niet zijn, telt dit.)",
    "kolos": "(De Stempelkolos slaapt nog. Stilton stempelt hem zelf een hartje op zijn voet. Zolang de bazen er niet zijn, telt dit.)",
    "vingerwacht": "(De Vingerwacht staat nog stil. Nogsteeds legt een bloem bij elk beeld. Zolang de bazen er niet zijn, telt dit.)",
    "raid": "(Het Hof van Nooitgenoeg is nog niet open. Fluister fluistert: \"Doe maar alsof. Ik vertel het niemand.\" Zolang de raid er niet is, telt dit.)",
    "finale": "(De Lege Schaal is nog niet af. Krabbel: \"Ik... ik schrijf alvast op dat het goed afliep. Dat mag. Het is een rapport.\" Zolang de finale er niet is, telt dit.)",
    "geefronde": "(De Geefronde staat nog niet klaar. Je deelt een pan soep uit aan de eerste tafel. Iedereen doet het na. Dat telt.)",
    "leidingpuzzel": "(Het paneel is nog niet af. Je draait drie buisstukken op de gok. Er klotst iets. Dat telt.)",
    "stempelspel": "(Het Stempelspel is nog niet af. Leerdammer stempelt zelf drie formulieren AFGEWEZEN. Volgende. Dat telt.)",
    "posterplakken": "(Het Posterplakken is nog niet af. Je plakt één tekening over MAGER IS MOOI. Iemand plakt er nog een naast. Dat telt.)",
}

# ===== the 28 Kinderbriefjes (VERHAAL11 7): n -> (text, where it lay) =================================================================
BRIEFJES = {
    1: ("Lieve Keizer. Waarom heb je zon kleine kroon. Wil je mijn muts. Die is groot. Tuitje.", "in de pomp van Zuchtdorp"),
    2: ("Lieve Keizer. In onze sloot woont een kikker. Hij heet ook Keizer. Hij is groen. Wil je hem zien? Hij springt. Groet Wiebel.", "in een sloot van Grauwbroek"),
    3: ("Beste Keizer. Mijn opa zegt dat je altijd honger hebt. Ik ook soms. Dan eet ik een boterham. Heb je een boterham. Zo niet hier is een halve. "
        "(er zit een kruimel in het briefje)", "op het plein van Stilleveen"),
    4: ("Beste Keizer, mijn opa zegt dat de zee vroeger blauw was. Kan je hem terug kleuren? Ik help. Ik heb een blauw potlood. Een stompje. Jaap.", "op de kade van Mageroord"),
    5: ("Keizer!! Mijn muis is dun. Jouw schuld. Sorry dat ik boos ben. Hier is een kusje voor je. X.", "in de schuur van Holle Hoeve"),
    6: ("Lieve Keizer, ik heb een steentje gevonden met een gezicht. Het lijkt op jou maar dan blij. Ik leg hem op de vensterbank voor als je langs komt.", "in Kruimelkuil"),
    7: ("Lieve Keizer. Ik tel schaapjes als ik niet kan slapen. Ze zijn allemaal grijs. Kun jij slapen? Tel maar mee. Een, twee, drie. Lammert.", "in de grauwe weide"),
    8: ("Lieve Keizer, mijn papa hakt in een buis. Hij zegt dat alles hier naartoe gaat. Naar jou. Wil je zeggen dat je het hebt? Dan weet hij dat het aankomt. "
        "Groetjes Kiezeltje.", "in Kamp Lekke Buis"),
    9: ("Aan de Keizer. Wie is jouw mama. Ik vraag het omdat iedereen een mama heeft. Groetjes Pip.", "in een lege tank bij Pompstation Zuid"),
    10: ("Keizer. Er zit een vogeltje op de schoorsteen. Het zingt niks. Net als ik. Wij zijn vrienden. Wil je ook vriend zijn? Kruis aan: ja / ja. Toos.",
         "bij Pompstation Noord"),
    11: ("Lieve Keizer, de muisjes in het wiel rennen de hele dag. Waarom? Mogen ze ook eens zitten? Ik vraag het namens de muisjes. Ze kunnen niet schrijven. Lenie.",
         "bij Pompstation Oost"),
    12: ("Lieve Keizer, wij hebben een feest. Je mag komen. Je moet wel delen. Dat is de regel. Liefs de hele klas van juf Pommel.", "in een buis bij De Stempelfabriek"),
    13: ("Lieve Keizer. Ik heb een kussen gemaakt van pluis. Het is grijs maar zacht. Wil je het? Je hoofd is groot dus ik heb er twee gemaakt. Wolletje.",
         "bij De Pluismolen"),
    14: ("Keizer, het is hier altijd warm. Mama zegt dat komt door de ketels. Ik vind het fijn. Het is het enige warme hier. Mag het blijven? Sorry. Bram.",
         "bij De Kaasgasketels"),
    15: ("Lieve Keizer. Wil je ook een tekening? Ik heb er een van een koe. Groetjes Pommeltje 6 jaar.", "in een toeterbus op het Plein van de Wachtrij"),
    16: ("Keizer. Mag het weer kleur worden. Alleen de dinsdag. Dan mag jij de rest. Groet Fien.", "bij Het Grote Loket"),
    17: ("Geachte Keizer. Dit is een aanvraag. Ik vraag: één knuffel. Voor u. Reden: u kijkt zo. Handtekening: Truusje. (een stempel van een aardappel)",
         "in Het Stempelpaleis"),
    18: ("Lieve Keizer, de toeter zegt altijd hetzelfde. Ik zing er dan overheen. Heel zacht. Ik denk dat hij het niet merkt. Of wel? Groetjes Pieps.",
         "onder De Omroeptoren"),
    19: ("Lieve Keizer. Wie wil er nog? Ik! Haha. Dat is een spelletje. Jij moet ook ik zeggen.", "in De Kleurkelder, in het laatste potje"),
    20: ("Keizer. In ons straatje is het nog grijs. Ik heb er een bloem getekend. Op de stoep. Hij blijft niet. Ik teken hem morgen weer. Ilse.",
         "in een grijs straatje van Grauwhoven"),
    21: ("Lieve Keizer, ik ben bang in het donker. Mama zegt dat jij ook een maan hebt. Mag hij een beetje aan? Alleen bij mij? Dank je. Nina, 5.",
         "op een terras van Grauwhoven"),
    22: ("Hallo Keizer. Ik ben Bolle. Ik pas op Blubs. Blubs zijn rond als je ze eten geeft. Weet je dat? Probeer maar.", "bij het badje van Kamp Laatste Tree"),
    23: ("Beste Keizer, de beelden op het terras lijken op mensen die verdrietig zijn. Zijn het jouw vrienden? Ze mogen bij ons spelen. Wij hebben een bal. Joep.",
         "bij De Vingerwacht"),
    24: ("Lieve Keizer, ik heb je getekend als poesje. Je hebt een strik. Je mag hem houden.", "in een Grijperhaak bij De Grijpkazerne"),
    25: ("Keizer. Ik ben nooit bang voor jou geweest. Wel een beetje. Ik denk dat jij ook een beetje bang bent. Daarom pak je alles. Mijn moeder zegt dat ik dat niet "
         "mag zeggen. Ik zeg het toch. Lotje 8.", "op een trede van De Hongertrappen"),
    26: ("Lieve Keizer. Duizend treden is heel veel. Ik ben bij de honderdste gestopt. Ik heb daar een kruimel neergelegd. Als je naar beneden komt, ligt hij er nog. Wim.",
         "in een grijs hoekje van De Hongertrappen"),
    27: ("Keizer, hier is een tekening van jou. Je bent heel groot. Ik ben heel klein. Maar kijk: ik sta naast je. Zie je mij? Rechtsonder. Femke.",
         "op een overloop van De Hongertrappen"),
    28: ("Lieve Keizer. Dit is het laatste briefje. Ik denk dat je ze nooit krijgt. Ik schrijf ze toch. Je weet maar nooit. Liefs, iedereen.",
         "boven aan De Hongertrappen"),
}
BRIEFJE_BELONING = {7: "kleurpotloodje", 14: "brievenbusje", 21: "stapeltje_briefjes"}

# ===== the 5 letters "Uit Nooitgenoeg" (VERHAAL11 10): id -> (name, 3 lines, where) ================================================
BRIEVEN = {
    "dubbel": ("Brief: Dubbel", ["Een koude envelop, tussen de bladzijden van het Afgifteboek.",
                                 "\"Aan alle tellers. Er is een gat. Twee. Vul het. Met alles. Ik wil. Het. Niet. Zien.\"",
                                 "Geen naam. Een kroontje."], "Zuchtdorp, in het Afgifteboek van Edammer"),
    "ketel": ("Brief: Ketel", ["Op het bureau van Raclette, onder een plankje kaas.",
                               "\"Aan de ketelmeester. De generaal meldt: overwinning. Stoken tot nader order. Nader order volgt. Krabbel.\"",
                               "Eronder, een jaar later, nog een keer: \"Nader order volgt nog steeds. Krabbel.\""], "De Kaasgasketels, op het bureau van Raclette"),
    "loket": ("Brief: Loket", ["In het laatje van Leerdammer, onder honderd stempels.",
                               "\"Instructie voor loketten. Artikel 1: niets goedkeuren. Artikel 2: zie artikel 1. Artikel 3 (vervallen): 'tenzij iemand iets brengt'.\"",
                               "Artikel 3 is doorgestreept. Door de Keizer zelf, met één nagel."], "Het Grote Loket, in het laatje van Leerdammer"),
    "grijp": ("Brief: Grijp", ["Op het rooster van Manchego, aan een spijker.",
                               "\"Lijst van te grijpen. 1. Wie deelt. 2. Wie lacht. 3. Wie zingt. 4. Wie een ridder helpt. 5. De ridder.\"",
                               "Achter nummer vijf, heel klein: \"(Niet gelukt.)\""], "De Grijpkazerne, op het rooster van Manchego"),
    "verlanglijstje": ("Brief: Verlanglijstje", ["Onder een vloerplank van het troonbalkon. Het oudste papier van het rijk, met kleine klauwtjes.",
                                                 "\"Verlanglijstje. 1. Iets.\"",
                                                 "Er staat verder niks. Een heel klein vlekje: een kruimel. Hij is er heel lang geleden opgevallen en nooit weggeveegd."],
                       "het troonbalkon, onder een vloerplank"),
}

# ===== the 5 treasures (VERHAAL11 9.4): id -> (name, text) ============================================================================
SCHATTEN = {
    "zone11_schat_pomp": ("Onder de pomp van Zuchtdorp", "Een weckpot vol giechels, verstopt door kinderen. Op het etiket: \"Voor als het weer mag. Niet opendoen voor het mag.\" "
                          "Het mag."),
    "zone11_schat_schoorsteen": ("In de hoogste schoorsteen", "\"Het was hier warm. Ik heb er gewoond. Nu is het koud. Ik ga naar beneden. Groetjes, een ooievaar.\" "
                                 "Eronder oude munten met een pomp erop."),
    "zone11_schat_dossier": ("Dossier SCHAT (VERBODEN)", "Een kist met de stempel AFGEWEZEN, open. Er zit echt een schat in. Iemand had de aanvraag om hem te openen "
                             "afgewezen, en toen nooit meer gekeken."),
    "zone11_schat_grijphaak": ("In een Grijperhaak", "Een haak die al driehonderd jaar iets vastheeft: een kistje munten, en een briefje: \"Gegrepen in het Zijdeland. "
                               "Weet niet meer van wie. Sorry.\""),
    "zone11_schat_troonkussen": ("Onder het troonkussen", "Een stenen kussen met een deukje, net als de lege zevende sokkel in Nogdieper. Eronder een kroontje-doosje, leeg, "
                                 "met een etiket: \"KROON. GEPAKT. NOGDIEPER.\" En alles wat hij nooit weggooide. Je mag er één ding uit kiezen."),
}

# ===== the 4 secrets of the book (VERHAAL11 9): id -> (name, hint, text when found) ===================================================
GEHEIMEN = {
    "zone11_geheim_eerste_kom": ("De Eerste Kom", "Onder de onderste trede zit iets los.",
                                 "Een kuiltje in de grond, zo groot als een bordje. Er staat iets in gekrast, met kleine klauwtjes: MIJN. Het is leeg."),
    "zone11_geheim_spinhol": ("Het Spinhol", "Tussen twee overlopen kun je op je buik in de rots kruipen.",
                              "Je ligt op je buik in een spleet. Je hoort het spinnen van heel dichtbij, als een hart. Middenin het malen, heel zacht: \"...nog eentje.\""),
    "zone11_geheim_kam_ademt": ("De kam ademt", "Op het dak van het paleis kijkt een kind door een verrekijker.",
                                "Je kijkt door de verrekijker. De grauwe kam achter de burchtmuur gaat heel langzaam op en neer. Een kind naast je: \"Mama, de berg ademt.\" "
                                "Een moeder, verderop: \"Stil, schat. Bergen ademen niet.\""),
    "zone11_geheim_aanvraag_een": ("Aanvraag Nummer Eén", "Wie vroeg het eerst?",
                                   "Helemaal onderin het archief: de oudste aanvraag van het rijk. Eén knabbel. Reden: honger. Afgewezen."),
}
GEHEIM_VERBORGEN = "???: Wie vroeg het eerst?"
GEHEIM_NA = {
    "zone11_geheim_eerste_kom": "Er ligt een kruimel in. Jij legde hem er niet in. Niemand weet van wie.",
    "zone11_geheim_spinhol": "Een tevreden, zacht spinnen. En een snurkje.",
}

# ===== the Gids (Avonturiersgids pages): id -> (title, text) =========================================================================
GIDS = {
    "zone11_keizerrijk": ("Het Keizerrijk", "Achter De Holle Berg ligt het Keizerrijk: plat, grauw en stil. Vier muren liggen er als ringen omheen, steeds hoger, rond de "
                          "Lege Schaal. Elke muur gaat open met een Keizersring en het verhaal van het land ervoor. Geen levelslot: de levels zijn advies (92 tot 100)."),
    "zone11_dorpen": ("De Bezette Dorpen", "Zes guh-dorpjes aan een Vadsleiding: Zuchtdorp, Grauwbroek, Stilleveen, Mageroord, Holle Hoeve en Kruimelkuil. Elke zucht gaat "
                      "de dorpspomp in. Het verzet woont in kelders. Kelderguh Kaarsvet brengt lampjes: één per kelder. Holle guhs geef je drie dingen."),
    "zone11_pompgordel": ("De Pompgordel", "Pompstations, tanks en fabrieken achter de eerste muur. Hier wordt alle vads van de wereld geperst en doorgestuurd. Het "
                          "verzet woont in Kamp Lekke Buis, een lege leiding. Na de bevrijding bloeien de buizen en rijden er draisines overheen."),
    "zone11_grauwhoven": ("Grauwhoven", "De grauwe hoofdstad achter de tweede muur: loketten, stempels, formulieren, een wachtrij van veertig jaar en de Keizerlijke "
                          "Omroep. Volg het roze krijt naar De Kleurkelder van Moeder Kwast."),
    "zone11_hongertrappen": ("De Hongertrappen", "Duizend treden naar de Burcht, achter de derde muur. Op elke overloop een lege offerschaal. Kamp Laatste Tree is "
                             "het laatste verzetskamp. Boven staan de Grijpkazerne en De Duimpoort."),
    "zone11_uitgeholden": ("De Uitgeholden", "Graad 5: grauwe omhulsels die alleen nog bevelen volgen. Je ziet een lege balk die volloopt met kleur: elke klap vult hem. "
                           "Vol is opgevrolijkt. Holle guhs zijn geen vijanden: geef ze drie keer iets."),
    "zone11_vingers": ("De Vingers", "Vijf dossiers uit het archief: De Pink (kaal), De Ring (telt haar tenen), De Wijs (wijst te veel), De Lange (onbetrouwbaar?) en "
                       "De Duim (betrouwbaar, deur). Onderaan elk dossier hetzelfde handschrift: nooit tevreden."),
    "zone11_burcht": ("Burcht Nooitgenoeg", "De Burcht is de rand van de Lege Schaal. Achter De Duimpoort ligt De Poortkamer: daar begint de raid Het Hof van "
                      "Nooitgenoeg (1 tot 10 spelers). Wie het hof leeg heeft, gaat alleen verder naar beneden."),
    "zone11_lege_schaal": ("De Lege Schaal", "Een kom zo groot als een meer. Hij is vol. Voor jou. Het Oog is roze, overal. Krabbel schrijft het steeds opnieuw op: VOL."),
    "zone11_reizen": ("Reizen in het Keizerrijk", "Met de smokkelboot van Ploeter van het rooster naar De Uitmond, of door het kattenluik van De Grenspoort. Daarna: "
                      "de kampvuren, de draisines over De Bloeiwegen, en de reiskaart (Het Keizerrijk landt je bij het verste kamp dat voor jou open is)."),
    "zone11_vleugels": ("Vleugels", "Vahoegje loopt overal zo snel als het snelste rijdier. Vliegen doet hij alleen boven land dat jij helemaal kent: zones 1 tot en met 5 "
                        "op 100 %% in je Verkenningsboek voor de eilanden, alle zones van het vasteland op 100 %% voor het vasteland. Kijk in je Verkenningsboek "
                        "welke zone nog niet vol is."),
}
TIPS = {"zone11_drie": ("Drie keer geven", "Een Uitgeholde vraagt niks. Geef hem toch iets. Drie keer.")}

# ===== titles (gui.guhs.titels.naam / .hint) =========================================================================================
TITELS = {
    "vr_kruimeldief": ("Kruimeldief (eerlijk)", "Voerde de muisjes onder de pompen (Het Keizerrijk)"),
    "vr_liedjesvanger": ("Liedjesvanger", "Ving de liedjes van de Leegkraaien (Het Keizerrijk)"),
    "vr_gelukbrenger": ("Gelukbrenger", "Vond wie het steentje met een gezicht hoorde (Het Keizerrijk)"),
    "vr_smeltend": ("Smeltend", "Maakte fondue met Raclette (Het Keizerrijk)"),
    "vr_volgende": ("Volgende!", "Hielp de wachtrij van Grauwhoven (Het Keizerrijk)"),
    "vr_hondenvriend": ("Hondenvriend", "Leerde de Holhonden geven (Het Keizerrijk)"),
    "vr_archivaris": ("Archivaris", "Vond de vijf dossiers van de Vingers (Het Keizerrijk)"),
    "vr_omroeper": ("Omroeper", "Zond de verzoekjes van Grauwhoven uit (Het Keizerrijk)"),
    "vr_hoekjesverver": ("Hoekjesverver", "Verfde de hoekjes die de golf vergat (Het Keizerrijk)"),
    "vr_schalenvuller": ("Schalenvuller", "Vulde alle tien de offerschalen (Het Keizerrijk)"),
    "vr_pinkvriend": ("Pinkvriend", "Bracht de cape van Graaf Piepvel terug (Het Keizerrijk)"),
    "vr_omgekeerd": ("Omgekeerd", "Leerde de Grijpers aangeven (Het Keizerrijk)"),
    "vr_kruimelgever": ("Kruimelgever", "Legde een kruimel in De Eerste Kom (Het Keizerrijk)"),
    "vr_welgenoeg": ("Welgenoeg", "Spijkerde een nieuw woord op de Burcht (Het Keizerrijk)"),
    "vr_hand_in_hand": ("Hand in Hand", "Bracht de vijf Vingers samen (Het Keizerrijk)"),
    "vr_postbode_van_het_keizerrijk": ("Postbode van het Keizerrijk", "Bezorgde de 28 Kinderbriefjes (Het Keizerrijk)"),
    "vr_postgeheim_van_het_keizerrijk": ("Postgeheim van het Keizerrijk", "Vond de vijf Grauwe brieven van het Keizerrijk"),
    "vr_wie_wil_er_nog": ("Wie wil er nog?", "Speelde het verhaal van Het Keizerrijk uit"),
    "vr_deurenopener": ("Deurenopener", "Versloeg Het Hof van Nooitgenoeg (Het Keizerrijk)"),
}

# ===== the book page's own rows and the short lines Java says (key after "vadsrijk.zone11verhaal.") =================================
BOEK = {
    "cat.briefjes": "Kinderbriefjes", "cat.schat": "Schatten", "cat.brieven": "Brieven", "cat.spelen": "Spellen", "cat.bevrijd": "Bevrijd",
    "cat.raid": "Raid en eindbaas", "cat.geheim": "Geheimen",
    "briefje.naam": "Kinderbriefje %s", "briefje.hint": "Ergens in %s, na De hofschrijver",
    "baas.kudde": "De Uitgeholde Kudde", "baas.pomp": "De Grote Pomp", "baas.kolos": "De Stempelkolos", "baas.vingerwacht": "De Vingerwacht",
    "baas.raid": "Het Hof van Nooitgenoeg", "baas.hint.raid": "De raid achter De Duimpoort (1 tot 10 spelers)",
    "baas.keizer": "De Grauwe Keizer-Mika", "baas.hint.keizer": "Helemaal alleen, in De Lege Schaal",
    "spel.geefronde": "De Geefronde (1 ster)", "spel.hint.geefronde": "Op het dorpsplein van Stilleveen",
    "spel.leidingpuzzel": "De Leidingpuzzel (1 ster)", "spel.hint.leidingpuzzel": "Op de wandpanelen van de pompstations",
    "spel.stempelspel": "Het Stempelspel (1 ster)", "spel.hint.stempelspel": "Aan Het Grote Loket",
    "spel.posterplakken": "Posterplakken (1 ster)", "spel.hint.posterplakken": "Op de pleinen van Grauwhoven",
    "bevrijd.1": "De Bezette Dorpen bevrijd", "bevrijd.2": "De Pompgordel bevrijd", "bevrijd.3": "Grauwhoven bevrijd", "bevrijd.4": "De Hongertrappen bevrijd",
    "bevrijd.hint": "Het verhaal van deze ring",
    "dier.bloeilammetje": "Bloeilammetje", "dier.hint.bloeilammetje": "Quest 'De Uitgeholde Kudde' (Holle Hoeve)",
    "dier.pompmuisje": "Pompmuisje", "dier.hint.pompmuisje": "Quest 'Muisjes in het wiel' (Pompstation Oost)",
    "dier.stempelpootje": "Stempelpootje", "dier.hint.stempelpootje": "Quest 'Een stempel die wegliep' (Het Stempelpaleis)",
    "dier.kleurvlekje": "Kleurvlekje", "dier.hint.kleurvlekje": "Quest 'Een vlek die niet weg wil' (De Kleurkelder)",
    "dier.roze_maantje": "Roze Maantje", "dier.hint.roze_maantje": "Het verhaal van Het Keizerrijk uitspelen",
    "dier.ploegos": "De Ploegos", "dier.hint.ploegos": "Quest 'Een os die weer wil ploegen' (Holle Hoeve)",
    "dier.pompdraisine": "De Pompdraisine", "dier.hint.pompdraisine": "Quest 'Over de buizen' (Kamp Lekke Buis)",
    "dier.formulierenvlieger": "De Formulierenvlieger", "dier.hint.formulierenvlieger": "Quest 'Een vlieger van formulieren' (Het Stempelpaleis)",
    "dier.vahoegje": "Vahoegje (groot)", "dier.hint.vahoegje": "Het verhaal van Het Keizerrijk uitspelen",
    "dier.bloesemos": "De Bloesemos", "dier.hint.bloesemos": "Drie sterren in De Geefronde",
    "dier.bloeidraisine": "De Bloeidraisine", "dier.hint.bloeidraisine": "Drie sterren in De Leidingpuzzel",
    "dier.kindertekeningvlieger": "De Kindertekeningvlieger", "dier.hint.kindertekeningvlieger": "Drie sterren in Posterplakken",
}
ZEG = {
    "zegt": "%s: %s",
    "aankomst": "Het Keizerrijk. Hier is het stil. Niet rustig-stil. Leeg-stil. Ver weg maalt iets, heel langzaam, als een molensteen. Grrr... grrr... Het klinkt bijna als spinnen.",
    "burcht": "Aan de rand van de wereld staat een burcht. Hij is ver weg en toch heel groot. Erboven hangt de tweede maan. Hier is hij niet klein en niet roze. Hij is grauw. "
              "En hij kijkt naar jou.",
    "grauwhoven": "Grauwhoven. Alles is grijs. De straten, de lucht, de guhs. Op elke muur een poster. DELEN IS DOM. MAGER IS MOOI. WACHT OP UW BEURT. Overal toeters op "
                  "palen. Uit de toeters komt niks. Ze luisteren.",
    "begroeting": "Iemand roept: \"Wie wil er nog?\" En het hele dorp roept terug: \"IK!\"",
    "kaarsvet.a": "Kaarsvet: Ploeter zette je af? Dan ben je welkom. Wie door het water komt, is nat en eerlijk.",
    "kaarsvet.b": "Kaarsvet: Door het kattenluik? Dan heeft Klepje je weer niet gezien. Goed zo.",
    "extra.kaarsvet_steentje": "Je hebt een steentje in je zak. Met een gezicht. Pas op: hier vallen dingen uit zakken. Dat is hier de wind.",
    "extra.opa_ridder": "Een ridder? Uit het westen? Daar eten ze soep met Mika's, zeggen ze. Ik geloof er niks van. Vertel nog eens.",
    "extra.pikhouweel_mijn": "Kiezelbaard laat zeggen: hak op de maat. Ook buizen. Vooral buizen.",
    "extra.stoffer_boek": "Na dat boek zonder slotzinnen ben ik streng. Hier heeft elk formulier een slot. Het slot is altijd AFGEWEZEN.",
    "extra.raclette_brie": "Brie poetst medailles. Op een toernooiveld. Hij is gelukkig. ...Gelukkig? De generaal? Mag dat?",
    "extra.halloumi_wijsneus": "De kanselier zat hier vroeger. Hij wees naar de knop en zei: \"Stil.\" Hij is weg. Iemand zei dat hij nu fluit. Kan dat?",
    "ring.lijn": "Je houdt de ring omhoog. De vatting gloeit even. Maar het verzet is nog niet zover. Maak eerst het land hiervoor af.",
    "ring.gekregen": "De Keizersring zit in de vatting. De poort is open. Voor jou.",
    "golf": "Het grauw trekt weg.",
    "klaar.titel": "Wie wil er nog?", "klaar.onder": "Het Keizerrijk",
    "klaar": "Het verhaal van het Keizerrijk is uit. Het Oog is roze. Overal.",
    "binnen": "Het Keizerrijk staat nu op je reiskaart. Je landt bij het verste kamp dat voor jou open is.",
    "pluiskoek": "In je tas zit een pluiskoek. Een beetje zwart aan de onderkant. Hij zit er al heel lang.",
    "briefje.gevonden": "Kinderbriefje %s van %s.", "briefje.beloning.7": "Zeven briefjes. In de tas zit nog een kleurpotloodje. Er zit nog een puntje aan.",
    "briefje.beloning.14": "Veertien briefjes. Je vindt er een klein brievenbusje bij. Het past er nog in. Allemaal.",
    "briefje.beloning.21": "Eenentwintig briefjes. Je bindt ze samen met een draadje van Knus.",
    "briefje.alle": "Achtentwintig briefjes. Alle kinderen van het Keizerrijk. Lieve Keizer, lieve Keizer, lieve Keizer.",
    "brief.naam": "Uit Nooitgenoeg",
    "schat.titel": "Een schat!",
    "eerste_kom.kruimel": "Je legt er een kruimel in. Gewoon. Omdat het kan.",
    "spinhol.na": "Een tevreden, zacht spinnen. En een snurkje.",
    "hulp": "Een bewoner komt kijken. \"Lukt het niet? Geeft niks. Ik doe het met je samen.\" Het telt.",
    "reis.dicht": "Daar kun je nog niet heen. Ga er eerst zelf een keer naartoe.",
    "reis": "Je komt aan in het Keizerrijk, bij het verste kamp dat voor jou open is.",
    "reis.kaarskelder": "Je komt aan in De Kaarskelder. Ploeter knikt. Kaarsvet zet een lampje bij.",
    "reis.lekke_buis": "Je komt aan in Kamp Lekke Buis. Het galmt. Iemand roept: \"Soep!\"",
    "reis.kleurkelder": "Je komt aan in De Kleurkelder. Iemand doet snel de deur dicht. Kleur lekt.",
    "reis.laatste_tree": "Je komt aan in Kamp Laatste Tree. Nogsteeds kijkt naar de deur. Hij knikt.",
    "optie.boot": "Met de smokkelboot terug naar het rooster", "optie.reis.kaarskelder": "Naar De Kaarskelder",
    "optie.reis.lekke_buis": "Naar Kamp Lekke Buis", "optie.reis.kleurkelder": "Naar De Kleurkelder", "optie.reis.laatste_tree": "Naar Kamp Laatste Tree",
    "optie.reiskaart": "De reiskaart",
    "optie.draisine": "Een draisine lenen voor de buizen",
    "knop.opnieuw": "De Schaal opnieuw", "knop.vleugels": "De vleugels opnieuw",
    "na.vahoegje": "Vahoegje snuffelt aan je tas. Er zit een pluiskoek in. Hij wil hem niet. Hij weet voor wie hij is.",
}
