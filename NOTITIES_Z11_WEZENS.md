# HERVATTEN (slice wezens zone 11, branch 126-z11-wezens) - GEPAUZEERD (pc-herstart)
- **Af (gecommit, NIET meer getest na de laatste merge):** 126-z11 = 7d711c04d gemerged (alle vier ringen + verhaal's run1-fixes).
  - Spawners paleis_west: de paleisplekken staan nu in het archief (land3, vloer 113), de rode `spawners`-check van run1 is daarmee opgelost.
  - Stadsrun: `zone11_spawnplekken.py` opnieuw op land3's echte vloeren: alleen straatniveau (straatstenen, nooit `vr_zone11_dak`), niet bij het
    Keizerbeeld (6403,-3284); 39 plekken, 110 figuren, 0 problemen. Stempelkolos-arena r 18 (rotonde); de kolos (tot ~y 124) past onder het ijzeren
    kruis (y 127-128, plafond 129).
  - Bazenboek-rij `zone11_keizer` (vr_zone11_finale_keizer, gebied zone11_schaal, soort verhaal) voor de finale.
  - De vier `_na`-figuren (opa_zucht, edammer, raclette, volgende) dragen de rol van hun persoon; `Z11Figuur.npcId()` strip `_na`, ZICHT krijgt het eigen
    id (met `_na`). Alle castrollen weer via `Npcs.soort` (verhaal registreert eerder, wezens vervangt; verhaal hangt `Z11Zicht.ziet` aan ZICHT en zet de set-tags).
- **Bezig:** de testrun hieronder was gestart en is gestopt voor de pauze.
- **Volgende:** draaien en groen maken:
  `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z11WezensGameTests,Z11BazenGameTests,Z11Contract,BazenboekGameTests,Z11VerhaalGameTests`
  log `guhs_vw_tools/z11wezens/test8.log` (laatste groene eigen run: test5.log, 29/30, de rode was raid's spoilertekst).
  Daarna hash melden aan de integrator.
- **Verzoeken nog open:** zie de tabel onderaan (raid-spoilertekst `vadsrijk.zone11raid.wie.brie`, leven-bazenthema's, verhaal: type-doelen na bevrijding + Geefmandje in hq01/02).

# Zone 11 Het Keizerrijk, slice wezens (+ veldbazen, Mika's, magere beestjes, holle guhs, huisdieren, sets, Geefmandje)

## Wat er is
- **12 wezens** `guhs:vr_zone11_mob_*` (`zone11/wezens/mob/{Z11Wezen,Uitgeholden,Mikas}`), lv 92-99, in de volgorde van `Z11Ids.WEZENS` + `MIKAS`.
  - De zeven **Uitgeholden** (VULLEN): de balk is een **vulmeter** (`Z11Wezen.plaatje`: roze die volloopt; `vulling()`), het model is ECHT doorzichtig (texture-alpha
    ~0,6 + `entityTranslucent`, de kleur kruipt er per klap in: renderkleur van bleek naar roze), vol = `<naam>_vol` + plop, kleur tot in de oortjes, knuffelwolk, zin.
    Holschaap (kudde draait mee, kuddestoot), Leegkraai (duik, stille kras = STIL), Pijpslang (buis rammelt, knijp: drie keer springen), Pluisspook (zweeft, stofwolk,
    zuigt), Posterschim (plak = 10 % minder schade tot een vriend knuffelt; leus = STIL), Holhond (apport: sleurt de verste mee; VOLGENDE-kegel), Holle Wachter
    (schaalslag; afgifte: traag ervoor, een gave in zijn schaal = 6 s dubbel).
  - De vijf **Mika's** (VLUCHT, rookpluim): Dorpsteller (1, 2, 3, tik + traag), Pompknecht (sleutel-kegel, stoomkraan), Klerk (formulieren), Stempelaar
    (AFGEKEURD), Grijper (grijphaak trekt 6 blokken; gave in de haak = 6 s verbaasd, dubbel).
  - **Bevrijd land per speler (B4):** elk wezen kent zijn land (`ring()`: 1..4, 11..14 = restgrauw-hoekje, gesynct). `magDoel(p)` = nee voor wie dat land vrij heeft
    (doel wordt meteen losgelaten, eigen Aggro/TerugSlaan-doelen slaan hem over); de client tekent hem dan vol en verbergt het naamplaatje. Mika's **buigen** in
    bevrijd land (houding `buig`, een zin alleen aan hem, eens per minuut per speler).
- **Spawners** `z11wezens:zone11w_<plek>#<soort>` (`Z11WezensSpawners`), plekken als DATA (`Z11WezensPlekken`, json van `zone11_spawnplekken.py`). Land I open
  lucht, al het andere een band (`grot(y-2, y+4)`) rond de vloer (Grauwhoven per terras, zodat er niets op daken spawnt). Nooit in stad/rust/leeg/baas, nooit
  binnen 12 van een zone-11-kampvuuranker. **Per speler:** kern `Spawners.TELT` (VERZOEK, zie onder): een spawner telt alleen spelers die zijn land niet vrij
  hebben; restgrauw-spawners tot `zone11_restgrauw_<n>_vrij`. Aantallen: zie `Z11WezensGameTests.JACHT` (6 per gevraagde soort, 8 voor hq08 en hq15) en `REST`.
- **Niet-vijanden** `guhs:vr_zone11_figuur_<holle_guh|gegrepen_guh|magere_blub|mager_muisje>` (`figuren/Z11Beestje`, `Z11Beestjes`): lichte figuren op bestaande
  modellen (bezette guh uit de renders; `pp_npc_blub`; `pieppiepmuisje`), nooit de echte Blub of het tambare muisje. Ze staan op `figuren` uit de json (110 plekken:
  dorpen, Wachtrijplein, overlopen, de twaalf kooien `zone11_kooi_<n>`) zolang er iemand binnen 56 blokken is (noSave). **Geven:** holle guh = koekje, sok, neuriën (16 ticks ertussen) ->
  `zone11:voer_holle_guh`; muisje/Blub/gegrepen guh = een gave (koekje uit het Geefmandje of een kaasknabbel) -> `voer_muisje|voer_blub|voer_gegrepen_guh`.
  Per speler (`extra("zone11wezens").vol`, sync `Z11VoerPayload`): een holle guh blijft gevuld als een quest erom vroeg (anders 10 min), beestjes 20 min rond
  (dan weer hongerig, zodat een latere quest ze ook kan vragen). Bevrijd land: alles rond voor hem; een gave telt toch als een quest erom vraagt (nooit vast).
- **Geefmandje** `guhs:vr_zone11_geefmandje` (`Z11Geefmandje`): koekje/sok/bloem, max 5 elk, in CUSTOM_DATA (`zone11_koekje|sok|bloem`, `zone11_keuze`; zo kunnen
  raid/finale/verhaal hem op id lezen en een int verlagen). Rechtsklik = inhoud, bukken + rechtsklik = wat je eerst geeft. Vult bij elk kamp/kampvuur (binnen 9 blokken
  van een anker, vanzelf elke 2 s; ook wie er geen heeft krijgt er een), bij `zone11_binnen` (eerste keer binnen) en met de actie `zone11_geefmand:vul`.
- **Buit** (`loot/Z11Loot`): Verzetsset (land I+II) en Bevrijdersset (land III+IV), elk 6 stukken per klasse (`_r/_j/_m`), 5 sieraden, 6 wapens;
  niet open: Veldbazenset (4, `z11sets:veldbazenset`), Welgenoeg (4 per klasse, `z11sets:welgenoeg_ridder|jager|magier`, ids `zone11_raid_welgenoeg_*`, benoemd).
  Setbonussen `loot/Z11Sets`. Items: `vr_zone11_<set>_<stuk>_<k>`, `vr_zone11_<sieraad|wapen>`, `vr_zone11_raid_welgenoeg_<stuk>_<k>`, `vr_zone11_veldbazenset_*`.
- **Huisdieren** (`Z11Huisdieren`, actie `zone11_huisdier:<id>`): bloeilammetje, pompmuisje, stempelpootje, kleurvlekje, roze_maantje (+ `maantje`). Rijen in
  `AltijdBonus`.
- **Cast** (`figuren/Z11Figuren`): `vr_zone11_npc_<rol>` via `Npcs.soort(npc-id, type)`: kaarsvet (+ leermeester_koken), ploeter, opa_zucht, tuitje, pikhouweel,
  kwast -> moeder_kwast, nogsteeds, krabbel, leerdammer, edammer, volgende -> mevrouw_volgende, kind_verrekijker (geen npc), bezette_guh (per kijker
  `bezette_guh_bevrijd` in bevrijd land; geen npc: voor figuranten), mika_pompknecht (gruyere, raclette, pompknecht), mika_klerk (stilton, halloumi),
  mika_stempelaar (comte), mika_grijper (manchego, grijper), mika_dorpsteller (geen npc). Terug uit zone 10 (`ZONE10`, hun zone-10-figuur): fluister,
  wisselpost, moos, bertrand2, pikkie, hendel, drukduim. Geen model (gewone guh met kleren, NpcDef van verhaal): de rest.
- **Veldbazen** (`zone11/wezens/bazen`): De Uitgeholde Kudde (Leegwol + 12 schapen, lv 93), De Grote Pomp (lv 95), De Stempelkolos (lv 97), De Vingerwacht (lv 98),
  arena's `zone11bazen:<id>` op hun PLEK-id (`zone11_kudde`, `zone11_grote_pomp`, `zone11_stempelkolos`, `zone11_vingerwacht`). Mechanieken SPELEN11 2 (zie de
  klassen). Melding `zone11:<kudde|pomp|kolos|vingerwacht>_vol` eenmaal voor iedereen die meedeed. Buit `Z11BazenLoot`. Bazenboek-rijen (+ de drie raidrijen
  `zone11raid_<baas>` zodra de raid-entiteiten bestaan). Actie `zone11_veldbaas:<id>` (ook `pomp`, `kolos`): de baas nu, als hij weg is.

## Afspraken met andere slices (strings)
- **verhaal:** opvrolijk-doelen op mijn types (`guhs:vr_zone11_mob_<soort>`) of gebieden; **na het bevrijden** spawnen ze alleen nog in `zone11_restgrauw_<n>`:
  een zijquest die na de bevrijding kan, moet het TYPE vragen (of `gebied:zone11_restgrauw_<n>` erbij), niet alleen `gebied:zone11_land2` enz.
  Voer: meld-doelen `zone11:voer_holle_guh|voer_muisje|voer_blub|voer_gegrepen_guh` met een aantal. Veldbazen: `zone11:*_vol` of BAAS-doel op het type.
  Huisdieren: `zone11_huisdier:<id>`. Geefmandje: `zone11_geefmand:vul` (bv. in hq01/hq02). De pluiskoek is van verhaal.
- **raid:** Grijpers op id `guhs:vr_zone11_mob_grijper` (gave in de haak werkt overal); Welgenoeg-tabel `z11sets:welgenoeg_<ridder|jager|magier>`;
  Geefmandje op id + CUSTOM_DATA; Bazenboek-rijen staan er al (hun `Regels`: raid).
- **finale:** Geefmandje op id; Roze Maantje via `zone11_huisdier:roze_maantje` (hq18, verhaal).
- **kleur:** de npc-set-tag gebruik ik NIET voor mijn figuren: ze wisselen zelf per kijker (vol/rond) op `Z11Stand.Client`.

## Spiekregels
- `/guhs vadsrijk zone11wezens spawn <soort> [lv] [elite] | alle | vol | figuur <soort> | voer vergeet | mand | tp <plek> | set <set> | sieraden | wapens
  | huisdieren | loot <soort> | cast | castfiguur <rol> | plekken | spawners | opruimen`
- `/guhs vadsrijk zone11bazen naar <kudde|grote_pomp|stempelkolos|vingerwacht> | reset | fase | vol | info | stoot | bel | storm | knik | kraan | zuig
  | druppel | lek | stempel | kussen | koekje | beweeg`
- Land bevrijd testen: `/guhs vadsrijk zone11 vlag zone11_ring1_vrij true` (wezens daar vol + vallen niet aan, Mika's buigen, spawners slapen voor jou).

## Modellen
`PYTHONPATH="tools;tools/features" python -B tools/features/zone11_modellen.py [alleen=wezens|bazen|pets|npc|figuren|iconen]` leest de opgeslagen conceptmodellen
(`renders-keizerrijk/_bron/wezens/modellen`). Ronde 13: echte doorzichtigheid (`echt_doorzichtig`: de gaatjes weer dicht, zachte alpha), De Grote Pomp stil
vrolijker (`vrolijker`: warm pastel i.p.v. roestbruin), het magere muisje duidelijker (grijs met ribbels + de client tekent het op 0,6 breed). De vijf Vinger-beelden
zijn kopieen van de bestaande modellen (Piepvel, Ringeling, Brie, Wijsneus, Drukduim C) in steen, geschaald naar 3 / 4 / 4,4 / 4,4 / 7 blokken.

## VERZOEKEN
| aan | bestand | wat | waarom | stand |
|---|---|---|---|---|
| integrator (kern) | `kern/mob/Spawners.java` | `public static final List<BiPredicate<Spawner, ServerPlayer>> TELT` + in `spelerBinnen` een speler overslaan als niet alle `TELT` ja zeggen (staat al in mijn branch, `// z11-wezens VERZOEK`) | BESLOTEN B4: spawners in bevrijd land tellen alleen spelers die het land niet bevrijdden | open |
| verhaal | `quests_zone11.json` | zijquests die na `grauw_weg_<n>` nog kunnen: opvrolijk-doel op het TYPE (of ook `gebied:zone11_restgrauw_<n>`) | na bevrijding spawnen de gevraagde soorten alleen nog in het restgrauwe hoekje | open |
| verhaal | `quests_zone11.json` | geef het Geefmandje met `zone11_geefmand:vul` in hq01 of hq02 (ik geef hem ook bij `zone11_binnen` en bij elk kamp) | hq02 vraagt drie gaven | open |
| leven | `GeluidPlan.BAAS_THEMAS` | thema's `kudde`, `grote_pomp`, `stempelkolos`, `vingerwacht` | nu het algemene thema | open |
| land3 | `land3.json` | `zone11_stempelkolos` op de vloer van de stempelzaal, het Stempelpaleis en de terrassen; daarna draai ik `zone11_spawnplekken.py` opnieuw | de stadsplekken staan nu op de oude tegels | open |
| raid | `vadsrijk.zone11raid.wie.brie` | "Generaal Brie van Bluf" breekt `Z8Contract.geenSpoiler` (de zone-8-onthulling) | rood in mijn testrun, niet mijn tekst | open |
| integrator | `Z11ContractGameTests.WACHT` | `loot` en `bazen` weg (in mijn branch, na de merge: alleen nog boek, ftb, quests) | geleverd | gedaan |
