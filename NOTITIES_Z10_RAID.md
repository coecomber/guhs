# Zone 10, slice raid: De Grote Pers (branch 125-z10-raid)

## HERVATTEN (pauze 2026-12-03)
- **Af (gecommit als WIP):** alle Java in `zone10/raid/**` (kern Z10Raid met rij/checkpoints/wipe/clear/HUD, 4 delen: Gracht, Knarsbeen, Buizenpost+Kwark, Drukduim; kussens als LeenItem; Persknecht; client renderers + HUD), `Z10RaidGameTests` (10 tests), Bazenboek-rijen (VERZOEK-marker) + `Regels`, generator `tools/vadsrijk/zone10/raid/pers_bouw.py` (16 nbt-stukken + `buizen.json`, eigen controle groen), modellen `tools/vadsrijk/zone10/raid/modellen.py` (5 modellen), TF-module `tools/features/vadsrijk_zone10_raid.py` (standalone gedraaid: assets, animaties, items, 235 teksten in nl_nl/en_us), id's onderaan `guhs_vw_tools/Z10_IDS.md` (kopje raid).
- **Compile:** `compileJava --offline -q` groen (log `guhs_vw_tools/z10raid/compile3.log`).
- **Nog NIET getest:** de gametests zijn nooit gedraaid (de run wachtte op een slot en is gestopt voor de pauze; `guhs_vw_tools/z10raid/test1.log` is leeg).
- **Volgende stappen:** 1) `rm -rf .gradle/configuration-cache`; `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z10RaidGameTests,Z10Contract,BazenboekGameTests > ../guhs_vw_tools/z10raid/test1.log`; 2) fouten fixen (te verwachten zwakke plekken: mock-speler in de Buiskoker (startRiding), intro-blokkade van schade bij net gespawnde bazen, Kussen-zwaartekracht in tests); 3) commit "z10 raid: ..." (geen WIP); 4) eindverslag aan de coordinator.
- **Open VERZOEKEN:** zie de tabel onderaan (wezens: Bazenboek-rijen; hal6: anker `zone10_raid_ingang` + kussen op de kade; verhaal: Fluister/Hendel niet zelf plaatsen, scenes als rij, titel vr_duimbreed; leven: raidmuziek; kleding: Vingerhoedje + Duimafdrukjes).

Aanbevolen lv 90, geen minimum, 1-10 spelers, solo kan. Vier delen = vier haltes (elke halte = checkpoint). Ontwerp: SPELEN10 5, VERHAAL10 4.9 + 5, BOUWPLAN10 6.

| Halte | Deel | Wat | Klaar als |
|---|---|---|---|
| 1 | De Gracht | brug over de lavagracht = onderkant van de eerste Duim (elke 8 s, solo 12 s, BOEM; 2 s schaduw); 3 drukventielen (vasthouden = rechtermuisknop ingedrukt, 3 s); een klap laat een half gedraaid ventiel terugspringen; kussen onder de pers = PFOEF, 12 s hangen; golven Persknechten (4 soorten) | 3 ventielen dicht |
| 2 | De Persvloer | Knokkel Knarsbeen op zijn loopbrug (onraakbaar); KNARS = linkerpers, KNARS KNARS = rechter, drie = alles (roze tegel of naast een kussen); kandij uit de kratten, ruilen tegen kristallen op de band (solo 6, 2-3: 8, anders 10): de tweede Duim plakt, hij komt kijken (20 s raakbaar, max een derde per keer) | hij zit (oliekannetje van wie het meest ruilde) |
| 3 | De Buizenpost | rit in een postkoker door glazen buizen; bij een wissel kiest de buis de kant waar je naar kijkt; postzegels (ster, geen buit); AFGEKEURD-stempel = terug naar de laatste wissel. De Postkamer: Kwark is onraakbaar; de derde Duim zakt (90 s, solo 120 s); 3 noodremmen vasthouden | 3 noodremmen (Kwark geeft zich over, de brief valt de valbuis in) |
| 4 | Drukduim | woord per tel, bij de punt komt het: "Ik. Plet. Jou." (groep 3+: twee cirkels), "Ik. Plet. Alles." (alleen naast een kussen; een kussen beschermt 2), "Ik. Druk. Door." (muur; op een kussen of in de lucht gaat hij onder je door), "Deur. Dicht." (knechten uit de andere deuren), "Tel." (duw buiten een kussenkring). Zacht: elk platgedrukt kussen = laag, bij 10 (solo 6) zit hij 8 s, dubbele schade. Fase 2 (60 %) "Twee. Nullen.": twee zinnen door elkaar (goud = linkerduim, blauw = rechterduim) + wijzers uit De Grote Meter. Fase 3 (25 %): plafond zakt een blok per 10 s, elk kussen 5 s uitstel; op de vloer = wipe. Bij 10 %: "Ik. Kan. Niet. ...Meer." | hij zit |

## Kussens (de kern)
Iedereen krijgt bij de start en bij elk nieuw deel een groot kussen van Knus (`vr_zone10_raid_kussen`, een `LeenItem`: verdwijnt buiten de raid, nooit laten vallen). Rechtermuisknop = neerleggen waar je kijkt (of voor je voeten). Een nieuw kussen uit een kussenmand: na 20 s (solo in deel 4: 12 s). Een kussen is een halve stap hoog en vast (je kunt erop staan). Een klap drukt het plat.

## Waar
- Plek: zak ver buiten de kaart, anker (12000, 100, -12000) (`Z10RaidPlekken`, contract). Vier kamers van west naar oost: Gracht x -166..-80, Persvloer x -72..-12, Buizenpost (mond x -10..8, buizenhal x 9..61, Postkamer x 62..98 op y 30), arena Drukduim midden x 140 (straal 22).
- Bouwwerk: `tools/vadsrijk/zone10/raid/pers_bouw.py` -> `data/guhs/structure/vadsrijk/zone10/raid/pers_<i>_<j>.nbt` (16 stukken van 48, 144k blokken, 450 kB) + `data/guhs/vadsrijk/zone10/raid/buizen.json` (de buislijnen; Java leest ze, `Buizen`). Een stuk per 5 ticks geplaatst zodra iemand binnen 200 blokken van het kussen op de kade komt (of `zone10raid bouw`). De generator controleert sta-plekken, valhekken en vrije buizen.
- Ingang: het grote kussen op de kade = plek `zone10_raid_ingang` (5304, 78, -3166 tot hal 6 de echte zet), straal 2,2, 3 tellen. Wachtzaal = de kade zelf (Fluister + Hendel, rij, plek in de rij). Uitgang: lichtzuil midden in de arena na de clear, `[Uit de raid stappen]`, `/guhs vadsrijk zone10raid verlaat`.
- Bewegende dingen zijn entiteiten met blokmodellen (BOUWPLAN10 8.3): `Pers` (de Duimen, de plaat van De Grote Pers), `RaidDing` (mand, ventiel, krat, kristal, noodrem), `Kussen`, `Buiskoker`. Bazen + Persknecht: GeckoLib (`tools/vadsrijk/zone10/raid/modellen.py` uit de conceptkit `renders-holleberg/_bron/wezens`, door `geckodraai`).

## Modellen (van deze slice; afspraak met wezens)
`vr_zone10_raid_drukduim` (+ `_blij` na de clear), `vr_zone10_raid_knarsbeen`, `vr_zone10_raid_kwark`, `vr_zone10_raid_persknecht` (eigen kopie van de goedgekeurde Persknecht). De NPC-vormen in de wereld (Drukduim op de kade na de raid, Knarsbeen met oliekan, Kwark die post sorteert) zijn NIET van mij (verhaal/wezens).

## Commando's (`/guhs vadsrijk zone10raid ...`)
`verlaat` (iedereen) | `bouw` | `tp start|1..4` | `start <n>` (nepguhs) | `halte <1..4>` | `baas <2..4>` | `zin <plet_jou|plet_alles|druk_door|deur_dicht|tel>` | `zacht` | `wipe` | `klaar` | `stop` | `kussen` | `loot [baas]` | `items` | `open [dicht]` | `scenes` | `info`

## Vaste afspraken
- Toegang: `zone10_hq07_pers` klaar (`Questlog.klaarLees`) of actie `zone10_raid:open`; nooit een level. `extra("zone10raid")`: clear, clears, fase (1-4), scenes (nog te spelen).
- Na de eerste clear: `Keizersringen.geef(p, "duim")` + ring-item `vr_zone10_raid_keizersring`, titel `vr_duimbreed` (`Cosmetica.geefTitel`; Titels-rij alleen als verhaal hem nog niet had), meld `zone10:raid_klaar` (elke clear), vlag `zone10_duim_om` via `Z10Stand.zet` (elke clear, idempotent), `Z10RaidHaken.KLAAR`, en na 6 s een aanroep `zone10_scene:ring+brief_zit+eerste_ding` (verhaal speelt ze; ook na uitloggen).
- Buit: Persvilt-set (4 stuks, Legendarisch, lv 90; 2 = +24 Verdediging +240 Vads, 4 = +10 % schade tegen bazen), elke clear een stuk (eerst wat je mist), Knarsbeen/Kwark 30 %. Zeldzaam (5 %, niet bij de eerste clear): vlaggen `zone10raid:vingerhoedje` en `zone10raid:duimafdrukjes` (zie verzoeken).
- Muziek: geleend van De Rijdende Burcht (`Z10RaidMuziek.GELEEND`: knarsbeen = stempel, kwark = streng, drukduim = brie) tot leven `vr.zone10raid.muziek.*` levert; dan GELEEND leegmaken.
- Fluister (`zone10_fluister`) en Hendel (`zone10_hendel`) zijn van de raid-slice (rol `zone10raid_heraut`, als guh: GROTGUH met sjaaltje, MIJNGUH met sjaal; Hendel hoort een opgevrolijkte Persknecht te zijn, maar NPC's zijn guhs).

## VERZOEKEN
| aan | bestand | wat | waarom | stand |
|---|---|---|---|---|
| wezens+bazen | `bazenboek/Bazenboek` | drie rijen `los("zone10raid_knarsbeen|kwark|drukduim", 10, "vr_zone10_raid_baas_<id>", "zone10_pers_buiten", "raid", "zone10raid:<id>", null)` (staan al in mijn tak met `// zone10-raid VERZOEK`; de Regels-rijen + PAS_NA staan in `Regels`, die zijn van mij) | Bazen-tab | in mijn tak |
| hal6 | `PL/hal6.json`, tegels | anker `zone10_raid_ingang` op het grote kussen op de kade (een kussenblok van roze wol, 3x3, vrij erboven), ruimte voor Fluister en Hendel 3 blokken ten westen ervan (z +-3) | de raid start op dat anker | open |
| verhaal | NPC's | `zone10_fluister` en `zone10_hendel` NIET zelf plaatsen (de raid doet dat, `Z10RaidHeraut`); hq07 klaar = raid open (geen actie nodig); speel `zone10_scene:<a+b+c>` als rij af (ring, brief_zit, eerste_ding) | dubbele NPC's | open |
| verhaal | titels | `vr_duimbreed` hoort in de titel-lijst van de zone; ik zet de taalregel `gui.guhs.titels.naam.vr_duimbreed` = "Duimbreed" ook (zelfde tekst) | | open |
| leven | `sounds.json`, `GeluidPlan` | `vr.zone10raid.muziek.knarsbeen[_2]`, `.kwark[_2]`, `.drukduim[_2][_3]` (SPELEN10 9) | nu geleend van zone 8 | open |
| kleding (integrator) | `kleding/Cosmetica` + `vadsrijk_t_kleding.py` | hoed Vingerhoedje (accessoire) en spoor Duimafdrukjes, bron = vlag in `gezien` `zone10raid:vingerhoedje` / `zone10raid:duimafdrukjes` | SPELEN10 5.5 zeldzame cosmetica | open |
| integrator | `Z10ContractGameTests` / FTB | niets: `extra("zone10raid")` clear/clears zoals afgesproken | | - |

## Niet gezien door een mens
Alles: geen client gedraaid. Vooral bekijken: de Pers zelf (licht, maat, de lavagracht), de Duim die op het kussen hangt (PFOEF), de lopende kristallen op de banden (schokkerig? ze worden per tick verschoven), de rit door de buizen (glas, snelheid 11 b/s, wissels), de grote woorden van Drukduim midden in beeld, de plaat van De Grote Pers die zakt, de modellen van Knarsbeen en Kwark (nieuw in de kit getekend) en Drukduim (6,6 hoog).
