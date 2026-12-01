# Zone 9 Het Opengeslagen Boek, slice verhaal (120-z9-verhaal), deel A

## Wat waar
- **Data:** `tools/vadsrijk/zone9/verhaal9_npcs.py` (67 npc's, zinnen voor en na), `verhaal9_quests.py` (32 quests), `tools/features/vadsrijk_z9verhaal.py` (de rest en het schrijven; het toetst ook: geen woord onder het ezelsoor buiten `scene.ezelsoor`, niemand noemt de daders buiten de brieven en `z9_gu2_geven`, geen lange strepen).
- **Plekken:** `tools/vadsrijk/zone9/verhaalplek9.py` schrijft het GENERATED-blok van `Z9VerhaalPlekken`. Ankers: `verhaal9_ankers.json` = uitgerekend uit de scripts van geb1..geb4 (820237776, b037e2f8c, e0fe975d6, 5434757d2), omgezet naar de vorm `z9_<nn>_<plek>` van Z9_IDS 8. **Niet op blokken gesnapt.** Golf 2: `python tools/vadsrijk/zone9/verhaalplek9.py --ankers <aliastabel van wereld9> --cache <npz>`; daarna `vadsrijk_z9verhaal.py`.
  - Nog op geschatte plekken (wereld9): `z9_bouwkoek_1..4`, `z9_bordje_1..5`, `z9_06_kruimel_1..6`, kampvuurblok noordlint (`z9_kampvuur_noordlint`), de zes overige strookjes, drie schatten, duim, letter E. De jachtdoelen `z9_jacht_*` zijn vaste afstanden vanaf een plek; test `elkeStapWieEnWaar` bewaakt dat ze buiten elke kring + 8 liggen.
- **Java** (`zone9/verhaal`): `Z9Npcs`, `Z9Zicht` + `Z9Guh` (wie ziet wie), `Z9Haken` (klikken, plekken, terugval en net voor de spelen), `Z9Vondsten` (vondsten, strookjes, schatten, brieven), `Z9Verhaal` (acties, scenes, slotregels, beloningen), `Z9Keuze`, `Z9Reizen`, `Z9Boek`, `Z9Gids`.

## Besluiten onderweg
- **Gevers** die VERHAAL9 niet noemt: vl1 Prins Op-Tijd, gc2 Poef, sn3 Kijk-Mij, ki2 Stuiter, le1 De Oude Reiger, al1 Haas-op-de-Minuut (Alice staat beneden), re1 Vlasje. Die kregen een of twee nieuwe aanbodzinnen.
- **gebied-doelen** zijn `poi:`-doelen met een eigen straal: een verschoven kamer maakt niets stuk.
- **Praatstappen op volgorde** (`Z9Haken.volgorde`), alleen `z9_bi1_huizen` los.
- **Doornguhsje:** quest `auto`, klik op Geeuw start; hij staat half door de heg (`z9_02_geeuw_buiten`). Heg: sluipen of rechtsklik bij heg 1..3; eruit net zo (naar buiten kijken), plus `z9_02_uitgang`. De veren van spelen9 (`z9_doornheg_*`) doen het klikken; sluipen blijft van verhaal. `z9_doorn_gevonden` komt bij de klik op Geeuw of in de torenkamer.
- **Koning Nog-Meer** is drie npc's (spinkamer, op bezoek, tuin); doel van la2 is `z9_nogmeer_bezoek`.
- **Scenes** wachten op elkaar en op een open gesprek (rij per speler). Slotregel: vlag + titel bij het begin van het tafereel; net elke 5 s voor wie tussendoor uitlogde. Na de dertiende volgt `ezelsoor` vanzelf.
- **Beloningen:** kleding, sier en de vijf titels geeft spullen9 vanzelf bij de slotregels; de quests hebben alleen xp, munten, rijdier en huisdier. Geen eigen titels behalve `vr_kenner_van_het_boek` (boek).
- **Spelen:** zonder actie `z9_spel` telt het doel bij de plek (tekst). Met die actie: niets, behalve het net (3 minuten bij de plek met het doel open = "Dat telt"). Ook het schaakdoel.
- **Gewone zinnen:** VERHAAL9 geeft er een tot drie; tot drie aangevuld, plus N-zinnen voor wie er geen had.
- **Herberg:** Leeslamp vult je vads (zelfde als een rustpunt). Leermeesters: Garen (smidse/naaien), Leeslamp (koken/brouwen).
- **Doornguhsje in het boek:** vier rijen "???: Zzz" (slotregel, twee quests, het dutje) en het geheim; nooit een plek.

- **Winkel:** Drukker Zetfout verkoopt naast de gewone winkel de drie muurblokken van spullen9 (16 voor 1500, per Post naar huis; verschijnt zodra die items bestaan). Spiegelwater: `z9_leen:zwanenvleugels:60`.

## Deel B (gedaan, op 120-z9 539ea56bc)
- FTB: `VrFtb.ZONES` 9, CHAPTER_VERSION 70. Zone 9 "uitgespeeld" = dertien slotregels (`Z9Stand.alle`, geen `eindQuest`); geheimen tellen ook strookjes, schatten en brieven; los: De Grote Boze Wolf, de twee huisdieren. Pronkstukken `vadsrijk_trofee_zone9` (Boekje Dat Open Bleef) en `geheim9`. Geen raid.
- Questrobot: `Z9TrackerGameTests.robot*` op 78 en 60 (zonder wezens wachten 8 quests op een wezen; met wezens moet het er 0 zijn).
- `xpbalans.py` zone 9: in 81,2 uit 83,7 (2 kills per quest), 84,5 (5). Precies BOUWPLAN9 6.
- Gids in `QuestlogScherm`; `Z8Haken.teVoet` vraagt ook `Z9Haken.teVoet`; Veerman Zwanendrift en Grenswacht Nergens zeggen hun regels via `Z9Haken.zone8` (geen code in zone 8).
- `VadsrijkXpRem.questXpPlafond`: rood op 25 `pp_*`-quests, en dat was het op main 8b9dda17e al: test, `quests_pp.json`, `Beloningen.xpFactor` voor zij en `Levels` zijn gelijk; de pp-quests staan op lv 1 met 350-850 xp, level 1 kost 65. Niets aan gedaan.

## Spiekregels
- `/guhs vadsrijk zones open 9`; `/guhs vadsrijk z9verhaal klaarzetten [level]`, `quest <id>`, `stap`, `tp <npc|poi_x|strook_n>`, `slot <sleutel|alle>`, `strook <n|0=alle>`, `scene <id>`, `brief <id>`, `vergeet`.
- Tests: `-Pgt=Z9Verhaal,Z9Tracker,Z9Contract,Z8Contract`.
