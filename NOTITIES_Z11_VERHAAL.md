# Zone 11 Het Keizerrijk, slice verhaal (126-z11-verhaal, van 26bcbb906)

## HERVATTEN
- **Klaar:** alles van de slice: data (59 quests, 47 npc's, plekken, teksten, 28 briefjes, brieven, schatten, geheimen, Gids, titels, boekrijen) +
  generator, Java (`zone11/verhaal/**`), FTB zone 11 (CHAPTER_VERSION 72, VadsrijkFtbGameTests bijgewerkt), WACHT zonder boek/ftb/quests,
  afgestemd op rijden/spelen/raid (126-z11 baeb41423 / 7bbcc06d5, niet gemerged) en gecontroleerd tegen land/land1/land2/land4.json van 126-z11
  (al mijn ankers bestaan; hun exacte plekken met mijn id's winnen vanzelf).
- **Bezig:** niets.
- **Volgende:** na de merge in 126-z11 de gerichte tests nog eens (met wezens/finale erbij moet de robot 59/59 halen); dan de verzoeken.
- **Laatste test (na merge 126-z11 = 40faeac80):** `-Pgt=Z11Verhaal,Z11Contract`, log `guhs_vw_tools/z11verhaal/t7.log`: alles groen behalve
  `boekEnReizen` (de hints `vadsrijk.voltooiing.hint.rijdier.<ploegos|pompdraisine|formulierenvlieger>` zijn van rijden). Robot 59/59, level 92 -> 98.
  Na de merge: castfiguren van wezens krijgen mijn zichtregel (reflectie op `Z11Figuren.ZICHT`) en de set-tag (elke seconde, `Z11Haken.setTags`);
  een gever biedt zijn volgende quest ook aan terwijl een andere van hem loopt (eigen vraagscherm); Fluister/Hendel/Drukduim staan alleen in de raid
  (tekst en plek van de raid); Gids-knoppen "De Schaal opnieuw" (`zone11_finale:opnieuw`) en "De vleugels opnieuw" (`zone11_finale:scene:vleugels`);
  veldbaas-stand-in ook als de baas bestaat maar niemand `zone11_veldbaas` beantwoordt.
- **Verzoeken:** hoofdstuk 5.

## 1. Wat waar
- **Data** (`tools/features/zone11_verhaal/`): `npcs11.py` (naam, 3 zinnen, waar; N-zinnen per ring, na de raid, na de finale),
  `quests11.py` (18 hoofdquests + de helpers), `quests11_zij.py` (41 zijquests), `plekken11.py` + `plekken11_zij.py` (elke plek RELATIEF aan een
  anker: npc's, pois, de meldingen op plekken `M(...)`, de vondsten `V(...)`), `teksten11.py` + `teksten11_zij.py` (scenes, keuzes, 28 briefjes,
  brieven, schatten, geheimen, Gids, titels, boekrijen, korte zinnen). Generator: `tools/features/vadsrijk_zone11_verhaal.py` (controleert alles
  en schrijft `quests_zone11.json`, `PL/verhaal.json`, `vondsten/zone11.json`, lang, advancements, itemmodellen). Los draaien:
  `python tools/features/vadsrijk_zone11_verhaal.py`.
- **`PL/verhaal.json`**: `"plekken": {}` (leeg: de wereldlezer Z11WereldPlekken leest alleen dat stuk, dus het verhaal overschrijft nooit een id
  van land/land1..4), `"verhaal": {npc, poi, meld, vondst, uitkijk, keuze, items}`. Elke plek `[anker, dx, dy, dz]`; zet een landslice hetzelfde id
  in zijn eigen json, dan wint die exacte plek (`Z11VerhaalPlekken.spot`).
- **Java** (`zone11/verhaal`): `Z11VerhaalPlekken` (leest verhaal.json), `Z11Npcs` (uiterlijk), `Z11Guh` + `Z11Zicht` (wie ziet wie, de twee sets:
  tag `zone11_set:<ring>:voor|na`, de "_na"-figuur antwoordt als dezelfde persoon), `Z11Haken` (klikken, meldingen op plekken als data, de vier
  vattingen, stand-ins, netten, uitkijkpunten), `Z11Verhaal` (scenes, golven, vlaggen, titels, de herinnering), `Z11Vondsten` (vondsten, briefjes,
  offerschalen, brieven, schatten, geheimen), `Z11Pluiskoek`, `Z11Keuze`, `Z11Reizen`, `Z11Boek`, `Z11Gids`, `Z11VerhaalRegistry` (items, entiteit,
  dev-commando's), client `Z11VerhaalClient` (renderer + sepia).

## 2. Besluiten onderweg (Besloten zonder vraag)
- **hq01 OF-voorwaarde:** quest-json kan geen "of" zeggen. hq01 heeft `na = []`; Kaarsvet van zone 11 (`zone11_kaarsvet`) staat alleen voor wie
  `zone10_gl6_meevaren` OF `zone10_hq08_grenspoort` deed (of al een zone-11-quest heeft, of de questrobot); zone 10's `zone10_kaarsvet` (zelfde kelder)
  verdwijnt dan voor die speler (Z10Zicht, regel met `z11-verhaal VERZOEK`): een figuur, een plek.
- **Kaarsvets A/B-eerste zin** (boot of luik) en de 4.0-extra's: een keer in de chat bij de eerste klik.
- **De raid is geen quest:** hq16 klaar -> `zone11_raid:open`. hq17 (gever Verzetsheraut Fluister, inleveren Krabbel) doel 0 = `zone11:raid_klaar`,
  doel 1 Krabbel in De Poortkamer (geeft "de pluiskoek die al in je tas zat"), doel 2 `zone11:finale_klaar` (de finale; mijn goal wacht alleen
  op die melding), doel 3 Krabbel. De VERHAAL-doelen in de Schaal (koek, wie_wil_er_nog) zijn van de finale. hq17 klaar -> `start:` hq18.
- **hq18** (gever Krabbel, auto, inleveren Kok Knapperkorst): vahoegje_groot -> vleugels (gevraagd aan de finale met `zone11_finale:<scene>`;
  zonder finale of zonder melding binnen 3 minuten mijn tekstversie), rit = aankomen in Kamp Laatste Tree, bloeiwegen (zelfde regel; aan het eind
  sta je in Onderdak), gebied zone10_onderdak, praat kok. Klaar: `zone11_klaar`, titel Wie wil er nog?, `zone11_huisdier:roze_maantje`, een nieuwe
  pluiskoek, `zone11_aftiteling` (zonder finale: mijn `na_de_aftiteling`, met de briefjesregel bij 28).
- **Muren:** de vatting is een echt voorwerp (de Keizersring zwevend voor de poort, `zone11_vatting_<n>` = het `poort<n>_buiten`-anker); klik met
  de ring = scene `ringpoort<n>` (camera, titelkaart in de ringkleur, de flits naar de raid en zone), aan het EIND `Z11Stand.zet(zone11_poort<n>)`
  + melding `ring<n>`; zonder ring de regel met waar hij ligt. Net: is de stap al geteld (robot), dan de vlag.
- **Golven:** `zone11_golf:<n>` zet `zone11_ring<n>_vrij` EERST (kleur tekent de golf op het omslaan), dan `grauw_weg_<n>` (camera, 9 regels =
  ~38 s, vliegt van de bron naar de muur, hooguit 120 blokken van de speler), aan het eind melding `grauw_weg_<n>` + advancement. Begin: na
  `pomp_leeg` (hq04), `stilte` (hq08), `kleur_open` (hq12), `kazerne_open` (hq15); troonzaal11_<n> bij het inleveren van die quest.
- **Restgrauw** `zone11_restgrauw_<n>_vrij`: als alle vier de hoofdquests van ring n EN alle zijquests van ring n klaar zijn.
- **Twee sets:** Opa Zucht (zit / staat), Edammer (bij de pomp / met het kookboek), Moos + Pikkie (alleen na), Raclette (helm / vest), Mevrouw
  Volgende (in de rij / dansend). Zonder de kleur-slice beslist `Z11Zicht` zelf op de ringvlag; met kleur alleen kleur (de golf).
- **Meldingen op plekken zijn data** (`M(...)`: loop/klik/npc, vraag eerst, scene, schakelaar, map, item, actie na). Een vraag: 3 keer fout en een
  bewoner helpt. Elke plek een keer (`zone11_gegeven`).
- **Andermans rit of spel op een plek** (`M(..., liever=<actie>)`): staat die slice in de boom, dan roept de plek die actie aan en telt niet zelf
  (die slice meldt): `draisine_rit` -> `zone11_draisine:lekke_buis`, `vliegersprong` (klikplek boven op De Omroeptoren) ->
  `zone11_rijdier:proefvlieger`, `wachtrij_hulp` -> `zone11_spel:stempelspel`, `posters_wijk` (r3_2, drie pleinen) -> `zone11_spel:posterplakken`.
  Zonder die slice telt de plek zelf. Spaak leent een draisine (`zone11_draisine:lekke_buis`). B-rijen van de rijdieren via
  `Z11Rijdieren.heeftB(p, id)` (reflectie).
- **Raid:** Fluister, Hendel en Drukduim zet de raid (`Z11RaidHeraut`); ik alleen als die klasse er niet is. De raid speelt zelf de drie scenes na de
  eerste clear; mijn melding-haak doet dan alleen de boekhouding (advancement, titel vr_deurenopener), zonder raid speel ik ze.
- **Spellen:** mijn verhaalstappen `geefronde`, `leidingpuzzel`, `loket`, `posters` tellen op `zone11spel:<spel>:gespeeld` (vertaling), met
  spelen-slice: `zone11_spel:<spel>` bij aankomst en na 3 minuten helpt een bewoner; zonder: stand-in op de plek. r2_4 en r3_2 vragen
  `zone11spel:<spel>:gespeeld` x3 zelf.
- **Veldbazen:** wachten op `zone11:<kudde|pomp|kolos|vingerwacht>_vol`; met wezens `zone11_veldbaas:<id>` bij de arena, zonder een stand-in.
- **Briefjes** pas na hq11 (per speler), altijd klikbaar (ook zonder quest), gespiegeld in `Questlog.map(zone11_briefje)` voor r3_10 (4) en na_1 (28);
  beloningen 7/14/21 (Kleurpotloodje, Brievenbusje, Stapeltje briefjes). Teksten: de 12 van VERHAAL11 + 16 nieuwe in dezelfde toon.
- **Brieven:** dubbel bij de boekwissel (hq03), ketel na hq06, loket na hq10, grijp na hq14, verlanglijstje na hq17; teller `teller:zone11_brieven`
  (na_4; nieuw tellerid onder mijn kopje in Z11_IDS).
- **Schatten** (per-speler-kist van SchatKistjes, vinden door ernaast te staan): pomp na hq04, schoorsteen met r2_9, dossier na hq10, grijphaak na hq15,
  troonkussen na hq17 (+ keepsake "Een kroontje dat precies past").
- **Geheimen:** eerste_kom (klik in r4_6, of ernaartoe lopen zonder quest), spinhol (bukken bij de spleet), kam_ademt (het uitkijkpunt paleisdak),
  aanvraag_een (hq10 doel 5).
- **Uitkijkpunten:** de acht ankers; De Duimtoren pas na hq16, het troonbalkon pas na hq17.
- **Pluiskoek** `vr_zone11_pluiskoek`: stil in je tas na zone 1's `hq01_welkom` (ook met terugwerkende kracht, een keer), Krabbel (hq17) zorgt dat hij
  er is, de finale neemt hem op id; na hq18 een nieuwe.
- **na_3:** de uitnodigingen gaan via Postguh Wisselpost (Ringeling, Wijsneus en Brie hebben geen eigen npc die ik mag aanspreken in hun zone);
  daarna staan ze aan de rand van de Schaal (Z11Zicht).
- **Xp:** hoofd 13.500 x verhouding (x1,35 Beloningen) = 308.100 json; zij 3.000 / 5.000 (zwaar) = 157.000. `xpbalans.py`: in 92 -> A 97,7,
  B/C 100; keten 0 kills: 97,1 / 99,3; 2 kills: 97,3 / 100.
- **Boek:** 250.000 munten; hoofd 18, zij 41 (zij+rijdier+geheim), briefjes 28, kampvuur 9, uitkijk 8, schat 5, geheim 4, baas 4, raid 2 (raid +
  eindbaas), brieven 5, spelen 4, bevrijd 4; huisdieren/rijdieren getoond, niet geteld (later-rijen zolang wezens/rijden er niet zijn); gebieden
  4 ringen + de Schaal.
- **FTB:** `vr_ftb_zone11`, `vr_ftb_geheimen11`, `vr_ftb_poort11`, `vr_ftb_raid11` (trofee Volle Haak), `vr_ftb_zone11_veldbazen`,
  `vr_ftb_zone11_huisdieren`, trofee zone 11 Vol Schaaltje, geheimen tellen ook `briefjes`; CHAPTER_VERSION 72; `wiki_verborgen` verbergt nu ook
  zone 10 en 11 zolang ze dicht zijn (het bereik liep tot 9).

## 3. Spiekregels
- `/guhs vadsrijk zones open 11` (opnieuw inloggen); `/guhs vadsrijk zone11verhaal klaarzetten [level]` (zone 10 klaar via het luik + vier ringen),
  `quest <id>`, `stap`, `vlag <vlag>`, `tp <npc|poi_x>`, `scene <id> [tekst]`, `brief <id>`, `briefje <n|0=alle>`, `pluiskoek`, `vergeet`.

## 4. Tests
- `-Pgt=Z11Verhaal,Z11Contract,Z8Contract`: zie HERVATTEN.

## 5. VERZOEKEN
| aan | wat | waarom | stand |
|---|---|---|---|
| zone 10 verhaal (gedaan in branch) | `Z10Zicht.REGELS`: `zone10_kaarsvet` alleen zolang Z11Zicht.kaarsvet(p) nee zegt (`// z11-verhaal VERZOEK`) | een Kaarsvet per kelder | in branch |
| land1 | ankers (zelfde id in `land1.json` wint): `zone11_kaarsvet`, `zone11_heg` (heg met zicht op de pomp van Zuchtdorp), `zone11_deur_moos` (de deur met de deuk), `zone11_kelder_tafel`, `zone11_feest_*`, `zone11_kelder2_<dorp>` (de tweede kelders van r1_1; Mageroord: onder een omgekeerde boot), de vogelverschrikkers, badkuipen, hooibalen (`plekken11_zij.py`) | nu geschat op de contractankers | open |
| land2 | `zone11_pluiszak`, `zone11_paneel_zuid` (+noord/oost), `zone11_stempelkast`, `zone11_schrijftafel`, `zone11_ketel_1..3`, `zone11_hoofdkraan`, `zone11_ploeg_*`, de wielen, tredmolen | idem | open |
| land3 | `zone11_kelderluik` (luik met het verfspatje boven De Kleurkelder), `zone11_roze_krijt_1..5`, `zone11_loketraam`, `zone11_aanvraag_een` (archief), `zone11_beeld_keizer`, `zone11_dak_krabbel`, `zone11_rapportblad_1..5`, `zone11_toeter_tas`, `zone11_posterplein`, `zone11_grote_toeter` (boven in De Omroeptoren: een vloer op `zone11_omroeptop`), `zone11_potjes` | idem | open |
| land4 | `zone11_kazernedeur`, `zone11_eerste_kom` (de losse steen onder de onderste trede), `zone11_spinhol` (een spleet tussen twee overlopen waar je in kunt bukken), vloer bij `zone11_troonbalkon` en `zone11_finale_ingang` | idem | open |
| kleur | de npc-sets: tag `zone11_set:<ring>:<voor|na>` staat op mijn `Z11Guh` (ook voor wezens' castfiguren als die mijn id's overnemen, zie wezens) | per kijker | open |
| wezens | de "_na"-figuren (`zone11_opa_zucht_na`, `zone11_edammer_na`, `zone11_raclette_na`, `zone11_volgende_na`) dezelfde rol geven als hun persoon en in `Z11Figuur.npcId()` het "_na" weglaten (nu blijven ze een gewone guh naast een castmodel) | zelfde gezicht in beide sets | open |
| wezens | stuur `zone11:voer_holle_guh` (na de derde gave), `voer_muisje`, `voer_blub`, `voer_gegrepen_guh`, `volle_haak` (gave in een Grijperhaak), `<kudde|pomp|kolos|vingerwacht>_vol`; luister naar `zone11_veldbaas:<id>` (veldbaas nu oproepen); geef castfiguren voor mijn npc-id's alleen met de set-tag (`Z11Zicht.setTag`) en `Z11Zicht.ziet` in broadcastToPlayer, of laat de "_na"-id's en Kaarsvet/Krabbel/Piepvel/Drukduim/de Vingers bij mijn `Z11Guh` | anders zien alle spelers beide sets | open |
| raid | eerste clear: `extra("zone11raid").clear` + `Z11Stand.zet(zone11_raid)` en/of melding `zone11:raid_klaar`; de drie scenes mag de raid zelf vragen met `zone11_scene:piepvel_vrij+vijf_vingers+troondeur` (dan doe ik de boekhouding, niet twee keer); Fluister/Hendel: mijn NpcDef wordt overschreven als jij dezelfde id registreert | hq17 doel 0, FTB raid11, Krabbel en Piepvel zichtbaar | open |
| finale | `zone11_finale:start` (start de kopie); aan het eind `keizer_verslagen` + `zone11_schaal_vol` + melding `zone11:finale_klaar`; neem `vr_zone11_pluiskoek` uit de tas bij het geven; ondersteun `zone11_finale:vahoegje_groot`, `:vleugels`, `:bloeiwegen` en meld aan hun eind `zone11:vahoegje` / `vleugels` / `bloeiwegen` (anders na 3 minuten mijn tekstversie); `zone11_aftiteling` speelt ook `na_de_aftiteling` (met de briefjesregel bij 28 briefjes of na_1 klaar) | hq17, hq18 | open |
| rijden | `zone11_rijdier:<ploegos|pompdraisine|formulierenvlieger>` geeft de A-vorm; mag `zone11:rit` melden bij aankomst op Vahoegje in Kamp Laatste Tree en `zone11:draisine_rit` na de rit over het net (anders tellen mijn loopplekken) | rq-quests, hq18 | open |
| spelen | stuur alleen `zone11spel:<spel>:gespeeld` / `:ster` (niet de verhaalmeldingen `geefronde`/`leidingpuzzel`/`loket`/`posters`: die vertaal ik zelf, anders telt het dubbel); start het spel op `zone11_spel:<spel>` | hq04, hq06, hq10, hq12, r2_4, r3_2 | open |
| leven | stadsmuziek Stilleveen (`r1_8`), de verzoekjes om 08:00 (`r3_8`) zijn alleen tekst bij mij | beleving | open |
| integrator | `VoltooiingTitels.CONTINENT_AF` blijft false tot de release | contract | open |
