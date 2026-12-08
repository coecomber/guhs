# Zone 11, slice raid: Het Hof van Nooitgenoeg (branch 126-z11-raid)

## HERVATTEN
- **Af:** alles hieronder gebouwd: Java `zone11/raid/**` (vier delen, Geefmandje, Vingers, bazen, Grijpers, wachtrij, beloning, scenes, HUD, client), het hof (`tools/vadsrijk/zone11/raid/hof_bouw.py` -> 22 nbt-stukken), modellen (`tools/vadsrijk/zone11/raid/modellen.py` uit blad2/blad3), TF `vadsrijk_zone11_raid.py` (assets, animaties, items, 281 teksten, `PL/raid.json`), Bazenboek/Regels-rijen, Z11_IDS.md kopje raid.
- **Bezig:** -
- **Volgende:** zie "Open punten"; de mens moet het in de client bekijken.
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z11RaidGameTests,Z11Contract` -> **16/16 groen** (10 raid + 6 contract), log `guhs_vw_tools/z11raid/test3.log`. Let op: in test1 faalde `kerker` een keer op de Vinger/bloem-controle van deel 4 (in test2/test3 groen, de assert is nu in drie delen gesplitst); vermoedelijk een laadvenster van net geforceerde chunks: zie je het weer, verhoog `runAfterDelay` in die test.
- **Verzoeken:** zie onderaan.

## Stand
- `-Pgt=Z11RaidGameTests,Z11Contract` = 16/16 groen (test3.log). Raidtests: schaalPerGroep, binnenKomen, wachtrij, camembert, kerker (+ Mascarpone, Piepvel vrij), pecorino, wipeEnCheckpoint, beloningEenKeer, soloClear (robot van kussen tot clear).
- Tests draaien zonder de blokken (testAnker naast de test; de poorten worden daar als tralies gezet). Het geplaatste hof zelf is alleen door de generator gecontroleerd (`hof_bouw.py`: sta-plekken met hoofdruimte, elke poort een rij tralies met vloer, geen gaten in de vloer), niet in het spel.

Aanbevolen lv 99, geen minimum, 1-10 spelers, solo kan. Vier delen = vier haltes (elke halte = checkpoint). Ontwerp: SPELEN11 5, VERHAAL11 4.5 + 5.3, BOUWPLAN11 2.5 + 7.

| Halte | Deel | Hulp | Wat | Klaar als |
|---|---|---|---|---|
| 1 | De Wachtrij | Hertogin Ringeling | drie zigzagzalen met hekjes; Grijpers aan rails (onraakbaar tot je een gave in hun haak legt: 6 s verbaasd en raakbaar, daarna gooien ze een bloem weg die je weer kunt oprapen); Ringeling laat een sterretje vallen waar een haak landt (2 s, solo 3 s); gegrepen = 3 s aan de haak, een teamgenoot geeft je een sok = terug op je plek, anders achteraan de zaal; solo: eigen sok na 2 s; alle Grijpers van een zaal opgevrolijkt = hekje open; holle guhs in de rij (decor: een gave en ze stappen opzij); het loket van Rijbewaarder Edammer-de-Oudere: een koekje, stempel, "Volgende." | koekje door het luikje |
| 2 | De Loketzaal | Kanselier Wijsneus | Kamerheer Camembert: korst (schade x 0,25); formulier (kleur + vorm boven hem en in de HUD) halen bij het loket in die kleur, stempelen bij de paal met die vorm, aan hem geven: korst open 8 s (x 2); fout = "Afgewezen" + papierlawine; toeters: Wijsneus wijst ("Daar.", 4 s, solo 6 s), 2 s vasthouden = uit; praat hij: kleuren grijs in de HUD + kegel met kleine schade. Fase 2 (50 %): twee formulieren (groep 4+), vormen omgewisseld, Grijpers uit de loketten. Fase 3 (20 %; hij zakt nooit onder 19 % voor die tijd): drie komforen, warm een sok op, geef hem die; 3 = plasje | hij smelt |
| 3 | De Kale Kerker | Generaal Brie van Bluf | gangen; patrouilles met lantaarn (kegel 7,5 blok, zicht via blokken): gezien = terug naar de laatste kooi, geen schade; Brie's leger (4 soldaatjes + kaastoeter) marcheert elke 40 s door de noordgang, alle patrouilles kijken 8 s die kant op; drie cipiers: een koekje en de sleutel valt; 3 sleutels = celdeur open: Sleutelmeester Mascarpone (sleutelsterren = lijnen, glippende sleutels = kleine cirkels; fase 2 (50 %): vier van acht tegels gloeien, de vloer draait); einde: hij geeft de sleutels, zit; Piepvels cel gaat open | Mascarpone zit |
| 4 | De Troondeur | Maarschalk Drukduim (+ Piepvel) | Opper-Grijper Pecorino: Lange arm (lijn 1,5 s), Grijp (2 s, een gave in zijn haak = mislukt, 4 s open x 2), Naar de deur (3 s lijn naar Drukduim: iemand ertussen met een gave in de hand = schild, anders deur dichter), fase 2 (60 %): grijp + lange arm samen, fase 3 (30 %): "De Keizer heeft lange armen" (hele zaal, veilig bij de zes bloemen van hq15 of een zelf neergelegde bloem, 6 s); Piepvel piept + "!" boven zijn hoofd voor elke grote aanval; de deur = enrage (tijd + gemiste deur-aanvallen); einde: hij gaat zitten, de deur gaat open | hij zit |

## Het Geefmandje in de raid
Drie leenstapels `vr_zone11_raid_koekje|sok|bloem` (5 van elk, LeenItem: weg buiten de raid), bijvullen bij een mand van Hendel in elke zaal (20 s wachten). Geven = rechtermuisknop met de gave in je hand: op een Grijper, een cipier, Pecorino, een teamgenoot aan een haak (sok), Edammers loket (koekje), een holle guh, een komfoor (sok wordt warm); in de lucht: bloem neerleggen (deel 4) of jezelf losmaken (solo, sok). Formulieren aan Camembert: rechtermuisknop op hem (hand maakt niet uit).

## Waar
- Zak buiten de kaart, anker (15000, 100, -12000) (`Z11RaidPlekken`, contract). West naar oost: Wachtrij x -230..-36, Loketzaal midden (0, 0, 0), Kerker x 30..160, Troondeur x 180..262. Alles op een vloer (voeten y 0): halve stapjes vanzelf.
- Bouwwerk: `tools/vadsrijk/zone11/raid/hof_bouw.py` -> `data/guhs/structure/vadsrijk/zone11/raid/hof_<i>_<j>.nbt` (22 stukken van 48, 157k blokken). Een stuk per 5 ticks geplaatst zodra iemand binnen 200 blokken van het kussen komt (of `zone11raid bouw`).
- Ingang: het kussen in De Poortkamer = plek `zone11_raid_ingang` (van land4; contract 6291, 150, -3541), straal 2,2, 3 tellen. Wachtzaal = De Poortkamer (Fluister, Hendel, kussenmand, Drukduim in de deur). Uitgang: het licht bij de troondeur na de clear, `[Uit de raid stappen]`, `/guhs vadsrijk zone11raid verlaat`. Uitloggen binnen = Kamp Laatste Tree (Terugkeer, contract).
- Party-rij: `Wachtrijen` case "zone11" -> `Z11Raid.partyInRij` (contract zette de case al).

## Modellen
`vr_zone11_raid_camembert` (+ `_gesmolten`), `_mascarpone` (+ `_zit`), `_pecorino` (+ `_zit`), `_grijper` (eigen kopie van de goedgekeurde Grijper). Elk model zijn eigen animatiebestand (de gesmolten/zittende vorm heeft andere botten). De Vingers gebruiken hun bestaande modellen: Ringeling (z6raid, blij), Wijsneus (z7, blij), Brie (z8raid), Piepvel (z3; na de redding `piepvel_sokken`), Drukduim (zone10raid `drukduim_blij`). De dingen van het hof zijn blokmodellen (client `ding`).

## Commando's (`/guhs vadsrijk zone11raid ...`)
`verlaat` (iedereen) | `bouw` | `tp start|1..4` | `start <n>` (nepguhs) | `halte <1..4>` | `baas <2..4>` | `zaal` | `sleutels` | `wipe` | `stop` | `klaar` | `gaven` | `loot [baas]` | `items` | `open [dicht]` | `scenes` | `info`

## Vaste afspraken
- Toegang: `zone11_hq16_duimpoort` klaar (`Questlog.klaarLees`) of actie `zone11_raid:open`; nooit een level. `extra("zone11raid")`: clear, clears, fase (1-4), scenes.
- Bij elke clear: `Z11Stand.zet(p, "zone11_raid", true)`, `NpcApi.meld(p, "zone11", "raid_klaar")`, `Z11RaidHaken.KLAAR` (VInt bond-xp). Eerste clear: titel `vr_deurenopener`, de Vahoegje-zin (geen groeistap) en de scenes `zone11_scene:piepvel_vrij`, `vijf_vingers`, `troondeur` een voor een (de volgende pas als `RijkScenes.bezig` weer nee zegt). Nooit `keizer_verslagen`, nooit `Vahoegje.RAIDS`.
- Buit: Welgenoeg-set (4 stuks, Legendarisch, lv 99; 2 = +27 Verdediging +270 Vads, 4 = +10 % schade tegen bazen), elke clear een stuk (eerst wat je mist), Camembert/Mascarpone 30 %. Zeldzaam (5 %, niet bij de eerste clear): `zone11raid:grijphaakje`, `zone11raid:sokjes`.
- Muziek: geleend van De Grote Pers (`Z11RaidMuziek.GELEEND`) tot leven `vr.zone11raid.muziek.*` levert.

## Besloten zonder vraag
- **Gaven als drie leenstapels** in plaats van het open-wereld-Geefmandje van wezens: de raid mag de binnenkant van dat item niet lezen (geen code van een andere slice) en moet exact tellen; de namen en het idee (5 van elk, bijvullen bij een mand) zijn hetzelfde.
- **Gegrepen in deel 1 kost geen Vads** (alleen terug naar het begin van de zaal); de golf per zaal = al zijn Grijpers opvrolijken.
- **Gezien in de kerker = terug naar de laatste kooi** die je passeerde (kooien op x 36, 71, 101), geen schade (SPELEN11).
- **Camembert zakt nooit onder 19 %** voor fase 3: het einde zijn de warme sokken, nooit een burst.
- **De troondeur** = tijd (10 min, solo 13) + 12 % (solo 8 %) per gemiste "Naar de deur"; dicht = wipe met de zin van Drukduim.
- **Piepvel** gaat mee als helper (een tweede figuur in deel 4); zijn "!" is een naamlabel boven zijn hoofd + een grote "Piep!" in beeld.
- **Holle guhs in de rij** zijn decor (een gave en ze stappen opzij), niet nodig om door te komen.
- **Drukduim in de deur van De Duimpoort** is een NpcDef van de raid (zoals Fluister en Hendel); zijn model komt van wezens (figuren op npc-id), anders een grote guh.
- **Geen eigen plekken in `PL/raid.json`** (die bron komt na land4 en zou zijn plekken overschrijven); de raid leest optionele plekken van land4 (`zone11_raid_fluister|hendel|drukduim|mand|uit`) en valt anders terug naast `zone11_raid_ingang` / `zone11_poort4`.
- De Bazenboek-rijen staan in mijn tak met `// z11-raid VERZOEK` (lijst is van wezens); Regels-rijen zijn van mij.

## VERZOEKEN
| aan | bestand | wat | waarom | stand |
|---|---|---|---|---|
| land4 | `PL/land4.json`, tegels De Poortkamer | het kussen op `zone11_raid_ingang` (3x3 roze wol, vrij erboven), ruimte voor Fluister en Hendel 3 blokken ten westen (z +-3), Drukduim in de deuropening; optioneel de plekken `zone11_raid_fluister`, `_hendel`, `_drukduim`, `_mand`, `_uit` | de raid start op dat anker en zet de npc's op plek-id | open |
| verhaal | npc's | `zone11_fluister`, `zone11_hendel`, `zone11_drukduim` NIET zelf plaatsen (de raid doet het, `Z11RaidHeraut`, rol `zone11raid_heraut`); praat-doelen van hq16 werken gewoon (quest gaat voor rol); hq16 klaar = raid open; `zone11_scene:<id>` speelt `piepvel_vrij`, `vijf_vingers`, `troondeur` (los na elkaar); wacht op `zone11:raid_klaar` voor hq17 (of vlag `zone11_raid`) | dubbele npc's | open |
| verhaal | titels | `vr_deurenopener` hoort in de titellijst van de zone; ik registreer hem alleen als hij er nog niet is (zelfde tekst "Deurenopener") | | open |
| wezens | `bazenboek/Bazenboek` | drie rijen `los("zone11raid_<baas>", 11, "vr_zone11_raid_baas_<baas>", "zone11_poortkamer", "raid", "zone11raid:<baas>", null)` (staan al in mijn tak met `// z11-raid VERZOEK`) | Bazen-tab | in mijn tak |
| wezens | figuren | `zone11_drukduim` (in de deur), `zone11_hendel`, `zone11_fluister`: hun modellen op npc-id (zoals zone 10) | anders guhs | open |
| leven | `sounds.json`, `GeluidPlan.alias` | `vr.zone11raid.muziek.camembert[_2][_3]`, `.mascarpone[_2]`, `.pecorino[_2][_3]` (SPELEN11 9); dan `Z11RaidMuziek.GELEEND` leegmaken | nu geleend van zone 10 | open |
| afwerking | `kleding/Cosmetica` | hoed Grijphaakje (accessoire) en spoor Sokjes, bron = vlag in `gezien` `zone11raid:grijphaakje` / `zone11raid:sokjes` (zoals `Z10Sierkleding`) | SPELEN11 5.5 | open |
| wiki | site | raidpagina (spoiler: alles na hq14 niet op de site) | | open |

## Niet gezien door een mens
Alles: geen client gedraaid. Vooral bekijken: het hof zelf (de zigzag, de loketzaal, de kerker, de hoge troonzaal met het roze licht achter de deur), de Grijpers aan de rails (hangen ze goed, glijden ze netjes), de Vingers met hun oude modellen op hun plek (Drukduim 6 hoog in de deur), de dingen van blokken (loketten, palen, toeters, komforen, soldaatjes), de formulieren in de HUD, de modellen van Camembert/Mascarpone/Pecorino en hun gesmolten/zittende vorm (wisselt het animatiebestand netjes?).
