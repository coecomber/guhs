# Zone 8, slice spelen (branch 120-z8-spelen)

Spelkern, taartgevecht, boog, valken, drakenpension, Gouden Knabbelbeker, Lintjeskraam, Grote Vierkamp. Java `zone8/spelen/{kern,taart,schieten,pension,beker,client}`, teksten en modellen `tools/features/vadsrijk_z8spelen{,_tekst}.py` (bron van de draak: `tools/vadsrijk/z8spelen_bron`).

## De kern (voor rijden en anderen)
- Een spel = `SpelSoort` (12 velden) + een `Potje`-subklasse; `Z8SpelKern.registreer(soort)` en `Z8SpelKern.bijNpc(npc, spel)` uit je eigen Registry. Inschrijven (alleen als er anderen binnen 40 blokken of partyleden in de buurt zijn, 15 s), aftellen 3 s, stoppen, opruimen, sterren, lintjes, borden, beker, meldingen en de Vierkamp komen vanzelf.
- `Potje`: `klaarzetten`, `plaats` (met `naar` + `leen`), `tik`, `duur`, `eind`, `gebruik / losgelaten / klik / klikDing`, `hud` + `regel`, `magOp`, `verlaat`, `naUitslag`, `opgeruimd`, `maak`/`weg` (entities gaan vanzelf weg). Verplaats een speler alleen met `naar` (anders stopt de kern hem als "teleport"); beweegt het spel hem zelf (rijden): elke tick `verplaatst(d)`.
- `SpelProp` (`vr_z8_spelprop`): ding met model, textuur, animatie, schaal, kantel, rol, per speler zichtbaar (`ziet`), klikbaar. `LeenItem`: verdwijnt overal vanzelf. `RitmeSpel`: puur ritmespel (ook het Blub-koortje draait erop).
- Lintjeskraam uitbreiden: `Kraam.voegToe(new Kraam.Waar(id, prijs, heeft, geef))` + tekst `vadsrijk.z8spelen.kraam.<id>` met "(<prijs> lintjes)".
- Stopredenen: weglopen, uitloggen, flauwvallen, teleport, dimensie, scene, personage, serverstop, zelf, fout. Altijd hetzelfde opruimen; gametest `opruimen`.

## Plekken (SpelPlekken)
Alles uit `Z8WereldPlekken`; extra ankers van veld/pension worden gebruikt zodra de wereld ze kent: `z8_schietbaan_1..5`, `z8_valkplatform`, `z8_bavarois`, `z8_pension` (staat 8 ten zuiden van het midden), `z8_schubje`, `z8_pension_erf`, `z8_snuffel_1..4`. Anders een plek ten opzichte van een bekende. Alleen de taart heeft vaste getallen (midden 5180.5, 64, -404.5): `TaartKaart` volgt `veld.reuzentaart` precies (nagelopen op de blokken van 120-z8-veld: elke ring, trap en start heeft vloer en hoofdruimte). Verandert de taart, dan ook `TaartKaart`.

## Spiekregels
- `/guhs vadsrijk zones open 8`, dan `/guhs vadsrijk z8spel tour` (elke keer de volgende plek)
- `/guhs vadsrijk z8spel <taart|boog|valk|pension|vierkamp> start`, `... win`, `... ster <0-3>`, `z8spel stop`, `stand`, `reset`, `snel` (niet op anderen wachten), `lintjes <n>`, `kraam`
- Npc's (verhaal): Bavarois, Mispoes (boog + valk), Handschoen, Schubje, Uilke (Vierkamp, stand, weekbord, borden), Madam Lint, de medaillepoetser na de raid (tip), de Minnestreel (extra couplet).

## Bewuste keuzes
- Geen dagkap op de beker en geen dagkap op lintjes (opdracht); na 10 potjes van een spel de helft. Pension: lintjes een keer per dag.
- Elk punt gaat los naar wie achterstaat: de drie staan nooit meer dan 1 punt uit elkaar. Nergens een getal, alleen balken.
- "Gast kiezen" telt mee in het gastenboek met 1 ster minder. De staartstrik uit SPELEN 8 is een spoor (`spoor:drakenvonkjes`): spelers hebben geen staart.
- Valk: ligt er een ballon dicht bij je kijklijn (6 graden), dan vliegt Duikje daarheen; anders 28 blokken vooruit.
- Dasridders: twee gedaantes op dezelfde plek, per kijker zichtbaar (`z8_onthuld`); gedrag en teksten volgen wie het potje startte, en zinnen krijgt alleen wie de onthulling zag.
- De draken op het erf verschijnen pas als `Z8WereldPlekken.GEBOUWD` waar is.

## Voor anderen
- wereld/veld: zet per spel een bord `guhs:vr_z8_spelbord` (facing) bij de spelleider: taart, banen, lijst, zeepkist, en een bij het scorebord.
- wapen: `Z8SpelData.get(server).podium()` = wiens vaandel nu op het erepodium hangt (een uur na een Vierkamp).
- verhaal: npc-rol leeg laten (de keuzes komen via `QuestMotor.EXTRA`); boekpagina zone8 krijgt vanzelf "Het Toernooi" (6) en "meesters" (telt niet mee).
- integrator: `kleding/client/Effecten.java` heeft drie regels van ons (`// z8-spelen VERZOEK`).
