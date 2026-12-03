# Zone 10, slice spelen (branch 125-z10-spelen)

## Stand (2026-12-03, af)
- Laatste run (na 6 spelers): `-Pgt=Z10Spelen`: All 8 required tests passed (log logs/test3.log in dezelfde map). Daarvoor `-Pgt=Z10Spelen,Z10Contract`: **All 14 required tests passed** (7 Z10SpelenGameTests + 6 Z10Contract + 1 default). Log: C:/Users/Juiced/AppData/Local/Temp/claude/9315d5c7bc494c38/e5287690-15b1-4a7d-848f-a2e858a772d4/scratchpad/z10spelen/logs/test2.log
- De eerdere rode `lorrierace`-test: de sterrengrenzen komen van de baan zelf (robot); op de korte testbaan was de koorde niet sneller dan de veilige weg, en de oude terugval (`drie = twee - 20`) maakte drie sterren onhaalbaar. Nu: drie sterren = het beste robotplan x 1,06 (altijd haalbaar), twee >= drie + 10, een >= twee + 20; de testbaan heeft een echte bocht om af te snijden.

## De kern
- Alles draait op de kern van zone 8 (`Potje`, `SpelSoort`, `SpelProp`, `Spelinvoer`, `Stopreden`, `Z8SpelKern.nieuw/stop/potje/bezig`), niets gekopieerd of gewijzigd. Zoals zone 9 deel B: niet `registreer` (dat is het toernooi), elk spel eindigt met een eigen uitslag (`Z10Potje.af`) en gaat dan als KLAAR uit de kern: geen lintjes, geen beker, geen xp, geen toernooiborden. Geen verzoek aan `Z8SpelKern` nodig.
- `Z10Potje`: sterren 1-3, records en sterren per speler (`Z10SpelData`, `extra("zone10spelen")`), drie keer geen ster terwijl een quest een ster vraagt (of gestart via de questactie) = iemand van de berg helpt (Remmeloos, Galmvijf, Zoemtoon, Drukduim) en het telt als 1 ster.
- Inschrijven zit in `Z10Spelen` (de kern kent alleen zone-8-spellen): alleen = meteen; met anderen binnen 40 blokken (of de party binnen 200) 15 tellen om mee te doen (zelfde npc-keuze of questactie), "Begin nu" bij de npc.

## Haken voor verhaal (alles met strings)
- Actie `zone10_spel:<lorrierace|echospel|kristalstemmen|koekjespers>` start het spel met de verhaalregel (drie keer mis = hulp).
- Npc-keuzes (`QuestMotor.EXTRA`): "Speel ...", "Doe mee met ...", "Begin nu" bij `zone10_remmeloos`, `zone10_galmvijf`, `zone10_zoemtoon`, `zone10_drukduim`. De npc's zelf zijn van verhaal.
- Meldingen na elk potje: `zone10spel:<spel>:gespeeld`, en `zone10spel:<spel>:ster` bij 1 ster of meer. Quests di1, vr5, kk1, gp2 wachten daarop.
- `zone10:koekjes`: elke bak koekjes die je in De Vluchthoek weggeeft (rechtsklik met het item `vr_zone10_spel_koekjesbak` binnen 16 blokken van `zone10_vluchthoek`). gp2 "breng 3 bakken" telt dus drie van deze meldingen.
- Wanneer open: Lorrierace en Echospel altijd; Kristalstemmen na het hart (`zone10_hart`, of hq06 klaar, of kk1 loopt/klaar); Koekjespers na de raid (`zone10_duim_om`, of gp2 loopt/klaar).

## Beloningen (cosmetisch, een keer)
- Drie sterren Lorrierace: actie `zone10_rijdier:stoomlorre` (rijden, null-veilig) + vlag `zone10_spel_lorrierace_drie`.
- Drie sterren Kristalstemmen: actie `zone10_rijdier:lila_glimrups` + vlag `zone10_spel_kristalstemmen_drie`.
- Drie sterren Echospel: sierblok Echobelletje (`vr_zone10_spel_echobel`). Drie sterren Koekjespers: Koekjesschaal (`vr_zone10_spel_koekjesschaal`).
- Koekjespers: 1 tot 3 bakken koekjes per potje (1 + hartjes/8, minstens 1 hartje). Bak weggeven in De Vluchthoek: een zinnetje, hartjes, de melding, en een keer per dag een Duimkoekje (`vr_zone10_spel_duimkoekje`) voor thuis.

## De vier spellen
- **Lorrierace** (max 6: drie banen 1,3 blok naast elkaar, twee rijen op de start, de klok van de tweede rij loopt vanaf de startlijn, dus met een rollende start: een paar ticks voordeel op ~45 s; beslist 2026-12-03): lorrie (SpelProp waar je in zit) over de baan van terras 94 om De Put heen naar de bodem (~430 blokken, 3 wissels). S remt, A/D zet de volgende wissel (de koorde-kant = kort met een gat van 3, de andere kant of niets = veilig), spatie hupt. Te hard in een bocht of in het gat = 2 s stof, terug op de laatste wissel. Sterren op tijd uit de robot (`Lorriebaan.grenzen`, opvragen met `/guhs vadsrijk zone10spelen grenzen`; geschat 1/2/3 ster = ~1597/1022/894 ticks, robot alles kort ~843, alles veilig ~973). Alleen: tegen je eigen geest (beste rit, alleen jij ziet hem). Na afloop of halverwege weg: lorrie weg, jij op de toren ("Remmeloos hijst je lorrie terug").
- **Echospel** (max 4): vijf kristalbellen in een halve kring (elk eigen kleur EN vorm, licht op = lichte textuur), rij van 3 tot 12, fout = de echo lacht en een korter; drie keer lachen = klaar. Klik op een bel (of kijk ernaar en klik). Samen: bellen verdeeld, alleen je eigen bel telt. Sterren 7, 9, 12.
- **Kristalstemmen** (max 4): zeven kristallen (`zone10_kristal_1..7`), elke dag anders vals (zelfde voor iedereen, Europe/Amsterdam). Kijk naar een kristal, muiswiel (= hotbarvakje, server leest het) of klik links lager / rechts hoger. Hulp: zweving (sneller = verder af) + twee kringen van deeltjes (alleen voor de spelers). Even vasthouden op de goede toon = roze gloed + zingt mee. Sterren op tijd (90 s / 3 min / 6 min).
- **Koekjespers** (max 2): band met deeg, klik als het gele pijltje op het groen staat (balk in de actiebalk, ook het deeg onder de pers). Perfect = hartje, te vroeg = pannenkoek, te laat = duimafdruk. 60 s, sneller. Sterren 7, 13, 20 hartjes. Ping-correctie tot 4 ticks.

## Plekken (ankers; alles volgt het anker)
- `zone10_lorrietoren`: de start. De hele baan schuift mee met dit anker (de json kent `ankerPos` 5110, 94, -3000). **Voor hal3:** `python tools/vadsrijk/zone10/spelen/lorriebaan.py` maakt de baan in het kader van het Dieptal-ovaal van contract.json; `lorriebaan.rails()` geeft elk railblok (x, y, z, vorm) van de ruggengraat en de drie koorden (gaten leeg). Verandert de vorm van Dieptal: getallen bovenin het script aanpassen en opnieuw draaien (bochten >= 9, robot-test `lorriebaan`). De baan loopt los van de looproutes (halve stapjes gelden niet voor rails).
- `zone10_echospel` (NIEUW, voor hal4; anders `zone10_koningslaan`): waar je staat; de bellen staan 3,2 blok voor je in een halve kring, gericht naar de dichtstbijzijnde `zone10_koningsvoet_n`. Vlakke vloer van straal 5 nodig.
- `zone10_kristal_1..7`: de voet van elk kristal (het midden telt op +3). `zone10_kristalstemmen` (NIEUW, optioneel, hal5): waar je komt te staan als je van ver begint (anders `zone10_hartplatform`).
- `zone10_koekjespers`: midden van pers 1. Band langs +x van -8,5 tot +4,5 op hoogte +0,75; band 2 vier blokken naar -z; de speler staat 2,5 naar +z en kijkt naar het noorden. Vrij vlak nodig: x -9..+5, z -6..+3 (de pers en de band zijn SpelProps, geen blokken).
- `zone10_vluchthoek`: De Vluchthoek (bakken weggeven, 16 blokken).

## Spiekregels
- `/guhs vadsrijk zones open 10` en opnieuw inloggen; `/guhs vadsrijk zone10spelen open` (alles open zonder quest), `snel` (niet op anderen wachten)
- `/guhs vadsrijk zone10spelen naar <spel>`, `start <spel>`, `stop`, `wis` (records, sterren, geest, eenmalige beloningen), `dag <n>` (andere kristallen), `grenzen` (robottijden Lorrierace)

## VERZOEKEN
- integrator: `scheiding/ThuisWaren.mag` kent de drie sierblokken (`Z10SpelenRegistry.DECO`), een lus met `// zone10-spelen VERZOEK` (al gedaan in deze branch), zodat ze naar huis mogen.
- hal3 (land/hallen): de rails van de Lorrierace leggen langs `lorriebaan.rails()` (of de baan opnieuw maken met de echte terrassen) en `zone10_lorrietoren` op de echte toren zetten.
- hal4: anker `zone10_echospel` in `PL/hal4.json` (vlakke plek aan de voeten van drie koningen). hal5: de zeven `zone10_kristal_n` op de voet van de kristallen; optioneel `zone10_kristalstemmen`. hal6: vrije plek voor de pers en banden rond `zone10_koekjespers` (zie boven).
- rijden (AFGESPROKEN met 125-z10-rijden 6a3927870): actie `zone10_rijdier:stoomlorre` (eerste keer 3 sterren Lorrierace) resp. `zone10_rijdier:lila_glimrups` (eerste keer 3 sterren Kristalstemmen) geeft de B-vorm, geen nieuwe meldwaarden (spelen roept hem een keer aan bij drie sterren; de vlag `zone10_spel_<spel>_drie` blijft staan voor wie de actie pas later krijgt).
- verhaal: quests di1 / vr5 / kk1 / gp2 wachten op `zone10spel:<spel>:ster`; gp2 telt 3 x `zone10:koekjes`; de npc's Remmeloos, Galmvijf, Zoemtoon, Drukduim staan bij hun spel.

## Bewuste keuzes / VRAAG
- BESLIST (coordinator 2026-12-03): Lorrierace 6 spelers in twee rijen (gedaan); na de finish terug naar de toren (blijft).
- Kristalstemmen telt alleen gestemd als je de goede toon 0,8 s vasthoudt terwijl je kijkt (anders is het blind doordraaien).
