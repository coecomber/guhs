# Z9-leven: ambacht, muziek, stadsleven van Het Opengeslagen Boek

Basis: 120-z9 8b782efeb + 120-z8 2346920cb (z8-leven) gemerged.

## Wat er is
- **Ambacht** (`ambacht/Zone9Haken`, VERHAAL9 6.4): 11 plekken lv 60-80 (4 kruid 60/64/70/76, bladgoud op drie kafthoeken 80, 4 vis 60/68/72/76) en twee bijenweiden (64 molenhoning,
  74 dakhoning). T6/T7-materialen, geen T8, geen nieuwe kern of vis of honing (zelfde keuze als zone 8; inktvisje, vlekbaars en perkamenthoning uit VERHAAL9 zijn dus alleen sfeer). Nooit in een
  sprookjeskring + 2, in De Boekenlegger, op een letter, het lint, een pad of een dak: `PlekWereld.REGELS` (nieuw: regel per groep, positie t.o.v. het anker, dus ook op gekopieerde tegels te
  testen). De vijver van Het Lelijke Guhje ligt in zijn vak: daarom het kanaaltje ernaast. Drie eigen ankers (`z9_amb_*`), de rest `Z9WereldPlekken`. Rij van zone 9 in de Plekken-tab is
  onzichtbaar zolang openZones < 9. `PlekWereld.grond` kent papiergras.
- **Recepten** (Recepten/Eten/Brouwsels): post_z9_leeslint 62, boekensteun 66, kaftgordijn 70, inktpotlamp 77 (Z9Sier via de Post), Neuzensoep 63, Thee van Zes Uur 67, Pannenkoek van Honderd
  Jaar 75 (getallen van bestaande T7-gerechten).
- **Leermeesters**: Boekbinder Garen (Smeden) en Waardin Leeslamp (Koken) stonden er al (verhaal); getest dat ze een optie hebben en T7 mogen.
- **Muziek** (`tools/vadsrijk/geluid/boek.py`): 9 gebiedsthema's (pagina dag/nacht, vouw, inkt, doornhaag, en per groep sprookjes: huisjes, hof, water, wonder), 2 stadsdeuntjes, de wolf in drie
  fasen (`wolf`, `wolf_oma` als hij breit, `wolf_fase`; `GroteBozeWolf.muziek()` geeft `vr.z9baas.muziek.wolf[_2|_3]`, `GeluidPlan.alias` leest ze), fanfare, stingers `slotregel` (bij elke
  slotregel, even lang als de vleugels) en `ezelsoor`. Leidmotief = Het Slotlied ZONDER slotnoot; de stinger geeft hem terug, ezelsoor speelt het lied af, wolf fase 3 heeft het op een hoorn.
- **Sfeer** (`boek_sfeer.py`): bedden `papier`, `papiernacht` (ook voor kamers in het boek), `inkt`, `dut`; los: ritsel, omslaan, krabbel, inktdrup, snurk, pers.
- **Stadsleven**: De Boekenlegger in stadsleven, muziek, geroezemoes, ritme (dag/nacht, krant Het Losse Blaadje met 6 berichten, bord bij de post); roddel.z9 (verhaal) loopt vanzelf mee.
  `stadsleven/Lezers`: voorlezer met luisteraars (zes verhaaltjes zonder einde, ook 's nachts met gapen). Geen nachtmarkt (dorp van straal 26, kampvuur op het plein).
- **Beestjes** (NlBeestjes): nieuwe soorten VOUWVOGELTJES, KAASMEESJES, WURMPJES (modellen van wezens9 en het bestaande kaasmeesje, alleen in het boek); 18 vaste plekjes bij de sprookjes en langs
  de beek, losse groepjes alleen buiten de kringen. Niet bij Doornguhsje (geen hint) en niet in De Boekenlegger. 's Nachts slapen vogels, vlinders en konijntjes en komen de wurmpjes.
  Niets is aanklikbaar of telt voor een quest.

## Muziek opnieuw maken
`GUHS_SF2=<GeneralUser-GS.sf2>` (staat in `guhs_vw_tools/sf2`), dan `python tools/vadsrijk/geluid/boek.py [deel van naam]` en `python tools/vadsrijk/geluid/boek_sfeer.py`; daarna
`PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_z9leven.py`. (Niet `maak_muziek.py wolf`: dat pakt galmwolf mee.)

## Gedeelde bestanden geraakt
GeluidPlan, GeluidRegistry, Geroezemoes, PlekWereld, AmbachtPlekken (case 9), AmbachtSchermen (rij verbergen), Recepten, Eten, Brouwsels, NlBeestjes, Groep/StadsLeven, GroteBozeWolf (muziek), Z9Verhaal
(stinger bij ezelsoor), VadsrijkAmbachtTegelGameTests, stukken.py.

## Spiekregels
`/guhs vadsrijk z9leven plekken`, `z9leven tp <groep>`; `/guhs vadsrijk leven spawn voorlees` (in De Boekenlegger); `/guhs vadsrijk geluid baas wolf`, `gebied boek_papier`, `stinger slotregel`;
`/guhs vadsrijk z9decor slot <sleutel> true` (stinger + vleugels samen); `/guhs vadsrijk ritme nacht|dag`.

## Met oren en ogen te keuren
Alle muziek en sfeer (niet door een mens beluisterd), de maat van de vouwvogeltjes (0,3), de voorlezer op het plein, de iconen van de drie gerechten.
