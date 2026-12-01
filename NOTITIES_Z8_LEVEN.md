# Z8-leven: ambacht, muziek, stadsleven van Het Ridderrijk

## Wat er is
- **Ambacht** (`ambacht/Zone8Haken`): 17 plekken lv 60-80 (4 erts, 4 hout, 4 kruid, 5 vis; T6/T7-materialen, geen T8, geen nieuwe kern) en twee
  bijenweiden (honingschuur lv 63 molenhoning, wachttoren lv 72 dakhoning). Zone 8, dus los van het Paradijs (99). Vier eigen ankers
  (`z8_amb_*`: kliffen, diep bos), de rest is `Z8WereldPlekken`. Nooit in een stad, minstens 10 van de rondvaart van de zwanen (test op tegels).
- **Leermeesters**: stonden er al (verhaal); getest dat ze in De Driesprong staan met een optie.
- **Sierrecepten**: 8 blokken `vr_z8_sier_*` (3 vaandels, soepkom, schild, lansenrek, molshoop, harnasje), recepten `post_z8_*` (Smeden 60-75), gaan
  naar huis met de Post (ThuisWaren). De quest-aandenkens zelf blijven items; soepkom, molshoop en harnasje zijn hun blokversie.
- **Muziek** (`tools/vadsrijk/geluid/ridderrijk.py`): 7 gebiedsthema's, 12 stadsdeuntjes, 8 baasthema's met laatste fase en fanfare, Brie vals
  (fase 2), galop (halte 1), finalefilm (105 s, op de klok van `Z8Films`), stinger ridderslag. Streng fase 3 = een zachte fluit, Brie fase 3 = een viool.
  `GeluidSpeler.extra` speelt film en galop (client, `Z8LevenClient`); stopt vanzelf bij overslaan.
- **Sfeer**: bedden `toernooi` (veld) en `burcht` (raid), losse geluiden (vaandel, hoefjes, hoorn, klink, gejuich, meeuw), per stad een mengsel.
- **Stadsleven**: zes steden in stadsleven, muziek, geroezemoes, ritme (dag/nacht, krant met 6 berichten per stad, nachtmarkt in De Driesprong en
  op de Berenmarkt), roddel.z8 (10) + 8 per orde. `stadsleven/Ridders`: publiek op de tribunes (overdag, juicht harder als er een spel loopt) en
  twee wachters per burchtpoort die buigen voor ridders van hun orde (Das: na de Ronde Tafel), hooguit eens per minuut.
- **Beestjes**: konijntjes, vlinders, eendjes, kikkers, visjes, otter in heuvels, akkers en meer (NlBeestjes mag nu ook in zone 8 buiten de steden, niet bij de
  veldbazen; geen wilde kuddes), 8 vaste plekjes.

## Muziek opnieuw maken
SoundFont GeneralUser GS (niet in de repo, 32 MB): `GUHS_SF2=<pad>`, dan
`python tools/vadsrijk/geluid/maak_muziek.py ridder z8_ reus draak deurwachters kruimels harnas stempel streng brie` (let op: `reus` pakt ook klodderreus mee) en
`python tools/vadsrijk/geluid/ridderrijk_sfeer.py`. Daarna `PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_z8leven.py`.
Verandert de finalefilm van lengte? Dan `FINALE` in ridderrijk.py mee (test `Z8LevenGameTests.muziek`).

## Gedeelde bestanden geraakt
GeluidPlan, GeluidRegistry, GeluidSpeler (`extra`), StadsMuziekSpeler, Geroezemoes, VInt (bed raid), Groep/StadsLeven/Babbels, NlBeestjes, ThuisWaren, Recepten,
AmbachtPlekken (case 8), Z8RaidMuziek (GELEEND leeg, Streng 3 fasen), Z8Verhaal.slag (stinger).

## Spiekregels
`/guhs vadsrijk z8leven plekken` en `z8leven tp <groep>`; `/guhs vadsrijk leven spawn publiek|wacht`; `/guhs vadsrijk geluid baas brie`, `gebied ridder_velden`, `stinger ridderslag`.

## Met oren en ogen te keuren
Alle muziek (niet door een mens beluisterd), de buiging (emote AAIEN als buiging), drukte op de tribunes, de 8 sierblokken.
