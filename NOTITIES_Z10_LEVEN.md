# HERVATTEN (pauze 2026-12-03 ~23:00)
- **Klaar:** alle audio (holleberg.py, holleberg_sfeer.py, 71 OGG's, gerenderd), TF `vadsrijk_zone10_leven.py` gedraaid (sounds.json, lang, jukebox_song),
  Java: GeluidPlan (zone 10), Z10Leven, Z10Steden, Z10Ritme, Z10LevenRegistry, Zone10Haken, NlBeestjes/NlBeest/BeestjesRegistry/NlBeestjesClient,
  Z10LevenGameTests; VERZOEK-regels in StadsMuziek en Z10RaidMuziek. **compileJava slaagt** (log `guhs_vw_tools/z10leven/compile1.log`, 0 errors).
- **Bezig:** nog GEEN gametest gedraaid.
- **Volgende stappen:** (1) `rm -rf .gradle/configuration-cache`; `GUHS_SLOTS=2 bash C:/Users/Juiced/Documents/MineScapeStory/guhs_vw_tools/gradle_slot.sh
  C:/Users/Juiced/Documents/MineScapeStory/guhs_vw_z10_leven kaartPak runGameTestServer --offline -Pgt=Z10Leven,Z10Contract,Geluid,VadsrijkBeestjes,StadsMuziek
  > ../guhs_vw_tools/z10leven/gametest1.log 2>&1`. (2) Let op `ambachtOpEchteTegels` (traag; de log-regel `[zone10-leven ambacht-tegel]` geeft spots per groep):
  groepen met te weinig spots -> straal/anker/Eis in `Zone10Haken.PLEKKEN` bijstellen (vooral zone10_mijn_zingend (Eis.GANG), zone10_mijn_kristal, gloeimos).
  (3) Rood in `muziek`/`steden`/`beestjes` fixen. (4) Commit "z10 leven: ..." (niet-WIP) en rapport.
- **Laatste testcommando:** alleen compileJava (`compile1.log`). VERZOEKEN: onderaan.

# Zone 10, slice leven: muziek, stadsleven, ambacht en beestjes van De Holle Berg (branch 125-z10-leven, van d7076383c)

## Wat er is
- **Muziek** (`tools/vadsrijk/geluid/holleberg.py`; BESLOTEN S7, SPELEN10 9). Leidmotief = **het werklied** van de mijnwerkers ("Eén, twee, hak! Eén, twee,
  soep!"); het slaapliedje *Slaap maar, berg* is dezelfde wijs, traag in 3/4. Naar het oosten trager en lager; geen guh-thema.
  - Stadsdeuntjes: `zone10_onderdak_1/_2` (accordeon, houten fluitje, breinaalden tik-tik; _2 een avondwals), `zone10_dorp_dieptal_1/_2` (het mannenkoor met
    houwelen; _2 het soepcouplet met tuba). De Duistere Steiger is een stad zonder deuntjes.
  - Gebiedsthema's (alleen deze vier hallen, de rest is geluid): `holleberg_vergeten` (neuriënd koor, fragmenten) en `_wijs` (na hq05, vlag `zone10_koningsvuur`:
    het hele slaapliedje), `holleberg_kathedraal` (het zoemen van het hart op een A) en `_warm` (na hq06, `zone10_hart`), `holleberg_pers` (BOEM ... BOEM; stil na
    `zone10_duim_om`), `holleberg_diepe_mijn` (de kerker, ook in zijn kopie buiten de kaart). De varianten per speler: `Z10Leven.plekStreek` in
    `GeluidPlan.PLEK_STREKEN` leest `Z10Stand.Client` (de server ziet de gewone).
  - Bazen (thema + `_fase` + fanfare): `boorworm`, `kristalreus`, `bergeshart` (wezens: hun `standInThema` valt nu vanzelf weg, `Z10Baas.muziek` kiest het eigen
    thema), `knipperlicht`, `stutreus`, `diepste_gat` (kerker, idem), `knarsbeen`, `kwark`, `drukduim` (raid: `vr.zone10raid.muziek.<baas>[_n]` via
    `GeluidPlan.alias`; Drukduim fase 2 = zijn fase-lus "twee melodieën tegelijk", fase 3 = `drukduim_zacht`, traag en dan zacht).
  - Muziekschijf *Slaap maar, berg* (105,4 s): het aandenken van hq06 (`vr_zone10_npc_muziekschijf`, van verhaal) speelt in een jukebox: `Z10LevenRegistry.schijf`
    zet `JUKEBOX_PLAYABLE` via `ModifyDefaultComponentsEvent` op het item-id (geen aanroep van verhaal); song `guhs:zone10_slaap_maar_berg`.
- **Sfeer** (`holleberg_sfeer.py`, numpy): bedden `glimgrot` (druppels, verre waterval, glazen belletjes), `mijn` (warm: verre houwelen, lorries), `rijk` (koud,
  oud), `kristal` (het zoemen, lava diep onder), `pers` (grauw: dreunen, stoom, kettingen), `grauw` (bijna stil); alle zes `binnenBed` (geen dag/nacht, geen
  krekels). Los: glasbel, houweel, lorrie, steen, zoem, stoom, boem, ketting, brei, soepbel, mijnbel (druppel_1..3 zijn de bestaande). Steden: haardvuur-bed
  (`StadsMuziek.BED`, VERZOEK-regel), eigen sfeermengsels.
- **Stadsleven** (`Z10Steden`): Onderdak, Dieptal (dorp) en De Duistere Steiger in stadsleven (wandelaars, roddel.z10, de krant); Onderdak en Dieptal ook in ritme
  (krant "Het Kiertje" bij de post, "De Ploegwissel" bij het ploeghuis, 6 berichten elk) en stadsmuziek. `Z10Ritme`: Onderdak 07:00 kettingen omhoog (ratel,
  Dichtbij gaapt), 12:00 en 18:00 de soepbel (Kolenpan: "Wie wil er nog?", twee tellen later heel Onderdak: "IK!"), 20:00-22:00 breiuur (een kring van vijf
  breiers rond het kampvuur, tikkende naalden; Knus leest de namen voor van wie er sinds 07:00 binnenkwam), 22:00 kettingen omlaag (Bertrand gaat buiten liggen).
  Dieptal: om de twee speluren de ploegwissel: de mijnbel en het koor van zes figuren op `zone10_koor_plek` (een gedeeld model `vr_zone10_npc_mijnwerker1`,
  nootjes boven hun hoofd) 40 s lang. Figuren = `BeestjesRegistry.FIGUUR` (`vr_zone10_leven_figuur`: NlBeest op guh-maat, tracking 8 chunks, nooit bewaard,
  alleen als er iemand binnen 56 blokken is). Regels: chat (Onderdak, zeldzaam) of actiebalk (koor).
- **Ambacht** (`ambacht/Zone10Haken`, B1): 14 groepen lv 60-80 + de korven: steenwortel (terras 46, 60), glimzwam (Zwammenwoud, 68), gloeimos x4 (de mosranden
  van hal 5, 74-78, eigen ankers op de punten van hal5), kristalerts (de aders in de terraswanden 70/82/94, 64), glimerts (galerij 2-3, 70), zingend erts (in de
  oude schachten bij Schacht 13: steen onder, een rotsdak binnen 4, 78), zwamhout (66), vis eiland 64 / woud 72 / waterval 80 (de steiger is stad, dus het
  eiland), korven aan de voet (molenhoning, 62). Regels per groep (`PlekWereld.REGELS`): nooit in een stad, bazenarena of kerker, nooit op of naast een rail,
  nooit binnen 2 van een vondst/steentje/lunch/kar/kristal (`NIET_OP`), op het eigen terras (HOOGTE 4, behalve kristal en zingend: alle terrassen), erts altijd
  op ECHTE steen (`PlekWereld.steen`), kristal naast amethist, gloeimos op mos.
- **Beestjes** (`NlBeestjes`, alleen op vaste plekjes, `Z10Leven.VAST`, 16): in de berg zoekt een groepje zijn vloer of water bij de hoogte van zijn plek (niet de
  hoogtekaart). Nieuwe soorten (modellen = de huisdieren van wezens10): VLEERMUISJES (vleermuisnest, Vleermuizeneiland), LICHTPITJES (Zwammenwoud, Koningslaan,
  zuiltrap), KRISTALSLAKJES (terras 46, wachthuisje, kristalstemmen), KANARIES (terras 58; slapen 's nachts), SALAMANDERTJES (hartbrug, Duimtuintje), GLIMVISJES
  (meer bij het woud, onder de waterval); buiten aan de voet vlinders en konijntjes. Goedkoop: vliegers op een vaste kromme, kruipers elke tweede tick; geen
  losse groepjes in de berg, niets bij De Put of in de kerker/raid.

## Muziek opnieuw maken
`export GUHS_SF2=C:/Users/Juiced/Documents/MineScapeStory/guhs_vw_tools/sf2/GeneralUser-GS.sf2`, dan `python tools/vadsrijk/geluid/holleberg.py [deel van naam |
groep]` en `python tools/vadsrijk/geluid/holleberg_sfeer.py [namen]`; daarna `PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone10_leven.py`.
Verandert de schijf van lengte: `SCHIJF_LENGTE` in die TF-module. Renderlog: `guhs_vw_tools/z10leven/`.

## Gedeelde bestanden geraakt
Van mij voor zone 10 (contract): `GeluidPlan` (thema's, bazen, bedden, `ZONE10` zonder vadswatt-thema, alias `vr.zone10raid.muziek.`, `DRUKDUIM_ZACHT`),
`sounds.json`, `beestjes/**` (NlBeestjes zone-10-soorten, NlBeest.maak met type, BeestjesRegistry.FIGUUR, NlBeestjesClient), `stukken.py`.
**VERZOEK-regels (`// z10-leven VERZOEK`)**: `stadsmuziek/StadsMuziek` (bed haardvuur voor Onderdak en Dieptal), `zone10/raid/Z10RaidMuziek.GELEEND = Map.of()`
(de raid speelt nu zijn eigen thema's).

## Spiekregels
`/guhs vadsrijk zones open 10` + opnieuw inloggen. `/guhs vadsrijk zone10leven plekken | tp <groep> | ploeg | moment op|soep|brei|neer | stand`;
`/guhs vadsrijk geluid baas boorworm` (of kristalreus, bergeshart, knipperlicht, stutreus, diepste_gat, knarsbeen, kwark, drukduim), `gebied holleberg_vergeten`,
`bed glimgrot`; `/guhs vadsrijk beestjes lijst`; `/time set 13900` (breiuur), `/time set 5950` (soep). Jukebox: het aandenken uit hq06 erin.

## Met oren en ogen te keuren (niets door een mens beluisterd)
Alle muziek (vooral het koor van Dieptal: GM-"oohs" is geen echte tekst; het werklied als leidmotief; Drukduim fase 3), de schijf in een jukebox, de bedden
(glimgrot en kristal), het koor van zes mijnwerkers bij de ploegwissel (staan ze goed in de boog, kijken ze naar Het Koor?), de breikring rond het kampvuur van
Onderdak (20:00), de vleermuisjes en lichtpitjes (maat 0,6-0,7), de glimvisjes in het meer.

## Niet gedaan / open
- Films (koningslaan, keukenkatje, hartslag, poort_open, troonzaal10) hebben geen eigen muziek (niet in de opdracht van deze ronde).
- Per speler: vluchtelingen erbij na hq01/06/08, kraampjes bij de Grenspoort na hq08, stakingsbordjes in Dieptal na hq03, smokkelbootlichtjes 's nachts,
  de draaiende wachtlampen, het grauw/warme kampvuur en het kattenluik van hal 7, het steentje in nis n, de bel na di2 en de ketel na di5 (hal3/hal67-verzoeken
  aan "verhaal / leven"): nog niet getekend.
- Sierrecepten (Mijnbelletje, Spaarschachtkist, Vispotje, Onderdekentje, Bergsoep, Duimkoekje, Knus-sokken): nog niet.

## VERZOEKEN
| aan | bestand | wat | waarom | stand |
|---|---|---|---|---|
| integrator | `stadsmuziek/StadsMuziek` | regel `case "kandijkom", "zone10_onderdak", "zone10_dorp_dieptal" -> haardvuur` (staat al in mijn branch) | geen bries in een berg | in 125-z10-leven |
| raid | `zone10/raid/Z10RaidMuziek` | `GELEEND = Map.of()` (staat al in mijn branch; de javadoc mag mee) | de eigen raidmuziek bestaat nu | in 125-z10-leven |
| wezens + bazen, kerker | `standInThema()` | mag weg (of blijven: `Z10Baas.muziek` neemt nu het eigen thema) | opruimen | open |
| integrator | `Z10_IDS.md` | mijn kopje onderaan (gedaan) | | gedaan |
| verhaal | `teksten10.py` | de lore van `muziekschijf` mag zeggen dat hij in een jukebox past; `stacksTo(16)` mag 1 worden | het is nu een echte plaat | open |
