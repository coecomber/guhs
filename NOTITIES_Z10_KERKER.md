# Zone 10, slice kerker: De Diepe Mijn (branch 125-z10-kerker)

## HERVATTEN (pauze 2026-12-03, WIP-commit)
- **Af (nog nooit gecompileerd!):** bouwscript + sjabloon `diepe_mijn.nbt` + `PL/kerker.json` (keuring: alle loopdelen zonder sprong, rots-check
  tegen land 0 fouten); Java `zone10/kerker/**` (DiepeMijn run, MijnBouw, Toegang, MijnRit/MijnBanen, MijnLeen, 3 bazen, Loot, Mobs, Commando,
  Registry, Client), gametests `Z10KerkerGameTests` (bouw, toegang, solo, wipe, knipperlicht, stutreus, diepsteGat); modellen (`modellen.py`,
  21 geo + png), TF-module (animaties, iconen, 157 teksten, al in nl_nl/en_us), `DungeonDeur.EXTRA` (VERZOEK-marker), Z10_IDS.md bijgewerkt.
- **Bezig:** eerste `compileJava` stond in de wachtrij voor een slot en is afgebroken voor de pauze: log
  `C:/Users/Juiced/AppData/Local/Temp/claude/9315d5c7bc494c38/e5287690-15b1-4a7d-848f-a2e858a772d4/scratchpad/kerker/logs/compile1.log` (leeg, geen uitslag).
- **Volgende stappen:** (1) `rm -rf .gradle/configuration-cache`; `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <wt> compileJava --offline -q`
  (eigen logmap), compileerfouten fixen (verwacht: kleine API-namen, bv. GeckoLib `submit`-signatuur, SoundEvents); (2) daarna
  `... kaartPak runGameTestServer --offline -Pgt=Z10KerkerGameTests,Z10Contract`; (3) fixen, commit "z10 kerker: De Diepe Mijn ...";
  (4) eindverslag. Na wijziging aan `diepemijn.py`: `python tools/vadsrijk/zone10/kerker/diepemijn.py keur` en `sjabloon`; aan modellen:
  `modellen.py` en dan `PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone10_kerker.py`.
- **Laatste test:** geen (nog niets gedraaid in gradle).
- **Open VERZOEKEN:** zie tabel hieronder (DungeonDeur.EXTRA, set Mijnkoning + wezens + Bazenboek bij wezens/bazen, `zone10_kerker:open` +
  kaartje + Kiezelbaard in ploeghuis bij verhaal, baasthema's bij leven, poort Schacht Nul per kijker, VRAAG min_y).

De kerker van De Holle Berg: de verlaten guh-mijn van Nogdieper onder De Put in Dieptal (SPELEN10 4, BOUWPLAN10 2.4 + 6, VERHAAL10 6.3b + 9.3).
1-5 spelers, lv 88-89, ~20 minuten. Drie bazen: Knipperlicht, De Stutreus, Het Diepste Gat (met Mijnkoning Kiezelbaard).

## BELANGRIJK: de dimensie begint op y 0
`dimension_type/vadsrijk.json` heeft `min_y 0`. Het ontwerp (y 30 > -30, Het Diepste Gat onder de lava van hal 5 met 16 rots ertussen)
kan dus niet. De mijn loopt nu van de Put (y 34) naar y 2, en Het Diepste Gat ligt zo dicht bij het Bergeshart als de rots toelaat:
noordelijk van Dieptal, onder de rand van de Kathedraal, elke uitgehakte cel minstens 16 blokken (opzij) van elke lavakolom van het land
(`diepemijn.py rots` rekent dat na met `vorm10.py` van de land-slice: kleinste afstand 19,2, minstens 26 rots onder elke vloer erboven).
Zie VRAAG 1 onderaan.

## Waar staat wat
| Deel | Bestand |
|---|---|
| De run (Dungeon via DungeonRij: deur, wachtrij, instantie per groep, cooldown), delen, checkpoints, wipe, pompen, Kiezelbaard, klikken | `zone10/kerker/DiepeMijn.java` |
| Blokken (sjabloon plaatsen; wat een groep verandert: hekken, lampen, water + schot, stutten, licht) | `MijnBouw.java` |
| Toegang Schacht Nul (vlag `zone10_schacht_nul`, actie `zone10_kerker:open|dicht`, Bikkel neuriet) | `Z10KerkerToegang.java` |
| Ritten (grote lorrie, emmerlift, liftkooi) | `MijnBanen.java` (sporen), `MijnRit.java` (zitje, zoals BaanZitje) |
| Leendingen (lamp, stut, kom soep) | `MijnLeen.java` |
| Bazen | `baas/Z10KerkerBaas`, `Knipperlicht`, `Stutreus`, `DiepsteGat` |
| Buit | `Z10KerkerLoot.java` |
| Wezens (van de wezens-slice, op id; anders zone-7 invallers) | `Z10KerkerMobs.java` |
| Plekken (zelfde getallen als het bouwscript) | `Z10KerkerPlekken.java`, `PL/kerker.json` |
| Client (bazen, dingen, ritten, wortels roze per kijker) | `client/Z10KerkerClient.java` |
| Tests | `Z10KerkerGameTests.java` (batches `zone10_kerker_*`) |
| Mijn bouwen | `tools/vadsrijk/zone10/kerker/diepemijn.py` (`keur`, `sjabloon`, `plan`, `rots`) |
| Modellen | `tools/vadsrijk/zone10/kerker/modellen.py` (blokjesmodellen; Kiezelbaard = conceptguh Opa Gruis van steen) |
| Animaties, iconen, teksten | `tools/features/vadsrijk_zone10_kerker.py` |

## De route (looprichting, loophoogtes)
De Mijnpoort (34, buiten de kerker, aan het eind van de Schacht Nul-tunnel van het land) - kerkerdeur (DungeonDeur, thema koper) -
De Schachttrap (34 > 26, halve stapjes) - **1 De Lampenkamer** (26: lamprek, namen, briefje, station) - **2 De Lorrietrechter** (rit rond een
pilaar, 26 > 17, hup over het gat) - **De Donkere Zaal** (17, Knipperlicht, 8 koperen lampen) - hek - **3 De Stuttengang** (17 > 12, stutten,
liedregels) - **De Steunzaal** (12, De Stutreus, stapel stutten) - hek - **4 De Natte Gang** (12 > 10, water tot je knieen, 3 pompen) -
emmerlift (rit, 10 > 2) - **5 Het Diepste Gat** (2: het gat, 4 rails met karren, ertstroon, archiefnis met het kaartje, soepketel, liftkooi).
Elk loopdeel is zonder sprong te lopen (keuring: heen en terug); de twee ritten en de liftkooi zijn geen looproute (BOUWPLAN10 7).
Checkpoints: ingang, voet trechter, achter hek 1, achter hek 2, voet schacht (nooit in een arena).

## Regels die je moet weten
- **Een groep tegelijk** (DungeonRij): de mijn is de prive-instantie van de groep. Wie niet bij de groep hoort en binnen staat, staat buiten de deur.
- **Wipe:** niemand van de groep levend in de zaal van een begonnen gevecht, 3 tellen: dat deel begint opnieuw (baas vers, lampen aan,
  stutten weg), teller +1, geen limiet. Flauwvallen = wakker op het checkpoint van de groep.
- **Achterblijvers** (terug door de deur, gevallen): na 10 s naar het checkpoint gehaald.
- **Niets wordt opgeslagen:** een herstart begint opnieuw; wezens van een oude run worden geweigerd (run-tag).
- **Leendingen** verdwijnen vanzelf buiten de run. De lamp tot na Knipperlicht; reservelamp aan de lantaarn in de gang naar De Donkere Zaal.
- **Per speler** (Z10Stand): `zone10_schacht_nul` (open), `zone10_kerker_klaar` (eerste clear). Het kaartje: Questlog-vlag `zone10_geheim_kaartje`.
  Melding `zone10:kerker_open` bij het openen, `zone10:kerker_klaar` bij elke clear.
- **Bouw:** normaal in de tegels van het land; ontbreekt het merkblok (5100, 24, -3062) dan zet het spel het sjabloon. Verander je `diepemijn.py`,
  draai dan `sjabloon` (schrijft ook `PL/kerker.json`).

## Spiekregels
- `/guhs vadsrijk zone10kerker open|dicht|vergeet`, `naar <mijnpoort|binnen|lampenkamer|station|trechter|donkere_zaal|stuttengang|steunzaal|natte_gang|emmerlift|diepste_gat|liftkooi>`,
  `start` (jij bent de groep), `deel <lampenkamer..klaar>` (spring), `baas`, `mechaniek`, `fase`, `blij`, `wipe`, `pomp`, `bouw`, `rust`, `info`
- Zone 10 open: `/guhs vadsrijk zones open 10` en opnieuw inloggen. Mijnpoort: `/tp 5108 34 -3028`. Lampenkamer: `/tp 5102 26 -3056`.

## Afspraak met land (tegels)
- De land-slice graaft `schacht_nul_pad()` (5 breed, 4 hoog, vloer 34) van (5113.5, -3008.9) tot (5108.3, -3021.9). Daar begint De Mijnpoort
  (x 5104..5112, z -3030..-3018, vloer 34). Mijn sjabloon raakt de tunnel niet verder dan z -3018 en zet daar alleen lucht.
- Graag in `maak10.py`, na het uithollen van de hallen en voor het hol maken: `import diepemijn; diepemijn.bouw(W)` met een venster dat
  x 5080..5190, z -3180..-3010, y 0..44 dekt (zoals `kroonkerker.bouw(W)` in zone 8). Lukt dat niet: het spel zet het sjabloon zelf.
- De rots onder Dieptal en de Kathedraalrand moet er dan wel zijn (tot y 0): het land houdt nu alles boven y 0 vol behalve de hallen.

## VERZOEKEN
| aan | bestand | wat precies | waarom | stand |
|---|---|---|---|---|
| integrator | `dungeon/DungeonDeur.java` | `EXTRA` (lijst deuren buiten de gegenereerde DungeonDeurData) + een lus in `deuren()`; in deze branch al gedaan met `// z10-kerker VERZOEK` | de deur van Schacht Nul staat niet in `vadsrijk_w_grot.py`; zo hoeft de generator niet mee | in branch |
| integrator / gebruiker | `dimension_type/vadsrijk.json` | GEEN wijziging gedaan. Zie VRAAG 1 | min_y 0 | vraag |
| wezens + bazen | `items/**`, set-tabel | kerkerset **Mijnkoning** als tabel `z10wezens:mijnkoning` (4 stukken: koperen helm met kristallamp, leren schort met gekerfde steentjes, wanten, laarzen; basistypen `zone10_kerker_*` zodat ZonePools ze buiten de open wereld houdt). Mijn kist roept hem op naam aan (null-veilig: anders een extra poolstuk) | `items/**` (sets) is van hen | open |
| wezens + bazen | wezens | `vr_zone10_mob_lichtmotje` (vliegt naar lampen), `grauw_gruisje` (rolsteentje), `stofmot`, `boorkever`, `rotsrol`, `kristalkruiper` op die id's; tot dan zone-7 invallers | de mijn gebruikt ze | open |
| wezens + bazen | `bazenboek/Bazenboek` + `Regels` | rijen `zone10kerker_knipperlicht`, `_stutreus`, `_diepste_gat` (entity `vr_zone10_kerker_baas_<id>`, plek `zone10_diepe_mijn`, soort dungeon) | het Bazenboek | open |
| verhaal | quests | roep `zone10_kerker:open` na hq05 (Bikkel). Doet niemand het: wie hq05 af heeft en bij Schacht Nul komt, krijgt het moment toch | toegang | open |
| verhaal | boek / gids / vondsten | geheim `zone10_geheim_kaartje` = `Questlog.vlag(p, "zone10_geheim_kaartje")` (gezet bij het blikje achter de troon). Kristalijn-regel, Juffrouw Stoffer | VERHAAL10 9.3 | open |
| verhaal / hal3 | npc's Dieptal | Kiezelbaard in het ploeghuis naast Bikkel als `Z10Stand.vlag(p, "zone10_kerker_klaar")`; extra couplet werklied | SPELEN10 4.5 | open |
| leven | `geluid/GeluidPlan` | baasthema's `knipperlicht`, `stutreus`, `diepste_gat` (nu leen ik `kruimels`, `deurwachters`, `harnas` van zone 8) | muziek | open |
| integrator | `DungeonDeur.Thema` | een eigen deurthema `mijn` (eikenhout met gekerfd gezicht) via `vadsrijk_w_grot.py` | nu het koperen deurtje van zone 7 | wens |
| verhaal / integrator | Z10Barrieres `zone10_schacht_nul` | wie tekent de dichte poort per kijker? (de doos is lucht in de tegels). Ik heb het niet gedaan: zie VRAAG 3 | per-speler deur | vraag |

## Nog niet gedaan / open
- Per-speler dicht beeld van de poort van Schacht Nul (alleen de barriere werkt; de tegel is lucht).
- Cosmetisch *Lamp van Knipperlicht* (draagbaar, knippert als je stilstaat): niet gebouwd (cosmetica-systeem is niet van mij).
- Renders van de mijn voor de gebruiker: niet gemaakt (de gebruiker kijkt in de testclient).

## VRAGEN
1. **VRAAG (min_y):** de Vadsrijk-dimensie begint op y 0, het ontwerp ging tot y -30. Ik heb de mijn op y 2..34 gebouwd en Het Diepste Gat naast
   (niet onder) de lava gelegd. Voorstel: zo laten. Alternatief: `min_y -64` voor de dimensie (raakt de live wereld: onder y 0 komt dan leegte,
   alle tegels en hoogtekaarten blijven werken, maar het is een wereldbrede wijziging).
2. **VRAAG (deur):** de kerkerdeur gebruikt het koperen thema van De Kopermijn. Voorstel: later een eigen thema `mijn`.
3. **VRAAG (poort Schacht Nul):** wie tekent de dichte poort per kijker? Voorstel: hal3 (die bouwt De Put), met `Z10Stand.Client.vlag("zone10_schacht_nul")`.
