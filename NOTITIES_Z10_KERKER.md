# Zone 10, slice kerker: De Diepe Mijn (branch 125-z10-kerker)

## STAND (2026-12-03 avond)
Af en getest: `-Pgt=Z10KerkerGameTests,Z10Contract`: **All 9 required tests passed** (log
`C:/Users/Juiced/AppData/Local/Temp/claude/9315d5c7bc494c38/e5287690-15b1-4a7d-848f-a2e858a772d4/scratchpad/kerker/logs/test7.log`). De kopie-tests
draaien in een test (`deDiepeMijn`: bouw, solo van deur tot liftkooi, wipe, drie bazen) met geforceerde chunks: de kopie is een instantie.

## BESLUIT gebruiker (VRAAG 1, 2026-12-03): de mijn is een KOPIE buiten de kaart
- De Diepe Mijn staat als kopie op **x 11957..12043+, z -13577..-13436, y 100..167** (`Z10KerkerPlekken.OX/OY/OZ` = 6862, 100, -10406 t.o.v.
  de bouwgetallen in `diepemijn.py`). De raidzak van zone 10 is 12000, -12000 +-512: 966 blokken ertussen. Een groep tegelijk (DungeonRij).
- In de berg blijft alleen **Schacht Nul**: De Mijnpoort (eind van de land-tunnel, vloer 34), de kerkerdeur (z -3031), een gangetje en een
  liftkooi boven een donkere schacht (doos x 5105..5111, z -3042..-3032, y 20..39 = gebied `zone10_diepe_mijn` in `PL/kerker.json`).
  Sjabloon `schacht_nul.nbt` (land mag hem in de tegels stempelen: `diepemijn.poort(W)`; anders zet het spel hem).
- **Vrij voor de integrator:** de oude doos x 5030..5210, z -3300..-2975, y -40..31, behalve die kleine doos van Schacht Nul.
- Op het rooster van de kooi: de rit "heel diep omlaag" (`MijnBanen.AFDAAL`, met Darkness) en dan naar de kopie (bovenaan De Schachttrap).
  Terug: de liftkooi onderin Het Diepste Gat (rit omhoog), dan uit de groep en voor de deur van Schacht Nul.
- In de kopie is het echt diep: boven Het Diepste Gat een schacht tot een glazen plafond met lava erop (de bodem van de kloof van de
  Kathedraal) en roze licht van het Bergeshart door de spleten.
- `Continent.op` kent de kopie (VERZOEK-marker): rijdieren en sprongen zoals op het continent.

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
In de berg: De Mijnpoort (34, buiten de kerker, eind van de Schacht Nul-tunnel van het land) - kerkerdeur (DungeonDeur, thema koper) -
gangetje - liftkooi op een rooster (rit heel diep omlaag). In de kopie (loophoogtes hieronder zijn bouwgetallen, in het spel +100):
De Schachttrap (34 > 26, halve stapjes) - **1 De Lampenkamer** (26: lamprek, namen, briefje, station) - **2 De Lorrietrechter** (rit rond een
pilaar, 26 > 17, hup over het gat) - **De Donkere Zaal** (17, Knipperlicht, 8 koperen lampen) - hek - **3 De Stuttengang** (17 > 12, stutten,
liedregels) - **De Steunzaal** (12, De Stutreus, stapel stutten) - hek - **4 De Natte Gang** (12 > 10, water tot je knieen, 3 pompen) -
emmerlift (rit, 10 > 2) - **5 Het Diepste Gat** (2: het gat, 4 rails met karren, ertstroon, archiefnis met het kaartje, soepketel, liftkooi terug naar Schacht Nul; erboven een schacht tot het lavaplafond van de Kathedraal).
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
- **Bouw:** de kopie zet het spel zelf (`diepe_mijn.nbt` op `Z10KerkerPlekken.SJABLOON`, als het merkblok mist: bij de start van een run, `naar`,
  `bouw`). Schacht Nul: in de tegels van het land, anders `schacht_nul.nbt` (merkblok 5106, 24, -3041). Verander je `diepemijn.py`, draai dan
  `sjabloon` (schrijft beide sjablonen en `PL/kerker.json`). Let op: een al geplaatste kopie wordt niet vanzelf vernieuwd (`zone10kerker bouw`).

## Spiekregels
- `/guhs vadsrijk zone10kerker open|dicht|vergeet`, `naar <mijnpoort|binnen|aankomst|lampenkamer|station|trechter|donkere_zaal|stuttengang|steunzaal|natte_gang|emmerlift|diepste_gat|liftkooi>`,
  `start` (jij bent de groep), `deel <lampenkamer..klaar>` (spring), `baas`, `mechaniek`, `fase`, `blij`, `wipe`, `pomp`, `bouw`, `rust`, `info`
- Zone 10 open: `/guhs vadsrijk zones open 10` en opnieuw inloggen. Mijnpoort: `/tp 5108 34 -3028`. Kopie (aankomst): `/tp 11970 134 -13439`.

## Afspraak met land (tegels)
- De land-slice graaft `schacht_nul_pad()` (5 breed, 4 hoog, vloer 34) van (5113.5, -3008.9) tot (5108.3, -3021.9). Daar begint De Mijnpoort
  (x 5104..5112, z -3030..-3018, vloer 34). Mijn sjabloon raakt de tunnel niet verder dan z -3018 en zet daar alleen lucht.
- Graag in `maak10.py`, na het uithollen van de hallen en voor het hol maken: `import diepemijn; diepemijn.poort(W)` (alleen Schacht Nul: x 5100..5114,
  z -3046..-3018, y 18..41). Lukt dat niet: het spel zet `schacht_nul.nbt` zelf. De mijn zelf hoort NIET in de tegels (kopie buiten de kaart).

## VERZOEKEN
| aan | bestand | wat precies | waarom | stand |
|---|---|---|---|---|
| integrator | `dungeon/DungeonDeur.java` | `EXTRA` (lijst deuren buiten de gegenereerde DungeonDeurData) + een lus in `deuren()`; in deze branch al gedaan met `// z10-kerker VERZOEK` | de deur van Schacht Nul staat niet in `vadsrijk_w_grot.py`; zo hoeft de generator niet mee | in branch |
| integrator | `indeling/Continent.java` | `|| Z10KerkerPlekken.inMijn(x, y, z)` (in branch, `// z10-kerker VERZOEK`) | de kopie telt als continent | in branch |
| integrator | gebied/doos | de oude kerkerdoos (x 5030..5210, z -3300..-2975, y -40..31) is vrij behalve Schacht Nul (x 5105..5111, z -3042..-3032, y 20..39) | kopie buiten de kaart | info |
| leven | `vint/VInt` of `GeluidPlan.PLEK_STREKEN` | een eigen streek/muziek voor de kopie (`Z10KerkerPlekken.inMijn`) | nu speelt er de muziek van "buiten de kaart" | open |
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
1. **BESLIST (min_y):** kopie buiten de kaart (zie bovenaan).
2. **VRAAG (deur):** de kerkerdeur gebruikt het koperen thema van De Kopermijn. Voorstel: later een eigen thema `mijn`.
3. **VRAAG (poort Schacht Nul):** wie tekent de dichte poort per kijker? Voorstel: hal3 (die bouwt De Put), met `Z10Stand.Client.vlag("zone10_schacht_nul")`.
