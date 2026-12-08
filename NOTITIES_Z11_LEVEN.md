# Zone 11, slice leven: muziek, geluid, stadsleven, ambacht en beestjes van Het Keizerrijk (branch 126-z11-leven, van 5699d87d2)

## HERVATTEN (gepauzeerd 2026-12-08, PC-herstart)
- **Klaar (gecommit):** muziek `TV/geluid/keizerrijk.py` (50 stukken, gerenderd, OGG's in de branch) + sfeer `keizerrijk_sfeer.py` (6 bedden, 22 losse);
  GeluidPlan (5 gebiedsthema's, 8 bazen + fase + fanfare, 6 bedden, binnenBed, alias `vr.zone11raid.muziek.*`, CAMEMBERT_GESMOLTEN, KEIZER_FASEN);
  `Z11Leven` (grijs = EXTRA voor ELK zone-11-gebied, ook `zone11_kaarskelder` (kelderbed) en `zone11_uitmond`; bevrijd per speler via PLEK_STREKEN);
  `Z11Steden`, `Z11Ritme` (momenten + rij/dansers met set-tags), `Z11LevenRegistry` (geluiden incl. `vr.geluid.baas.keizer_oog|_maag|_pootje`
  + `camembert_gesmolten`, finale-stukken, schijven, payload, stadsleven-tag, Schaalvissen, dev-opdracht), `Z11LevenPayload`, `ambacht/Zone11Haken`,
  NlBeest/NlBeestjes (bevrijd land, set-tag), `GeluidGameTests.streken` slaat zone 11 over zolang dicht (zoals zone 10), VERZOEK-regels in
  `Z11RaidMuziek` (GELEEND leeg) en `Verzamelen`, TF `vadsrijk_zone11_leven.py` (gedraaid), `Z11LevenGameTests` (8 tests), `Z11_IDS.md` kopje.
  **126-z11 (40faeac80) is gemerged** (9976add47; lang via langmerge, TF opnieuw gedraaid: geen verschil).
- **Bezig:** compileren na de merge. De eerste compile (voor de merge) gaf 1 fout (dubbelzinnige methodereferentie, opgelost in 3e commit);
  de tweede compile kreeg geen gradle-slot voor de pauze (gestopt, `compile2.log` leeg). NOG NIETS GETEST.
- **Volgende:** 1) `rm -rf .gradle/configuration-cache`; `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> compileJava --offline -q`
  (log `guhs_vw_tools/z11leven/compile3.log`; GEEN `timeout` eromheen: de slotwachttijd telt mee, de eerste run werd zo afgebroken), fouten fixen.
  2) `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z11Leven,Z11Contract,Geluid,StadsMuziek,VadsrijkBeestjes`
  (log `guhs_vw_tools/z11leven/gametest1.log`). 3) Notities + verslag aan de integrator.
- **Laatste test:** geen (alleen compile1.log: 1 fout, opgelost).
- **Open / voor de integrator:**
  - `GeluidGameTests.streken` rood op 126-z11 ("zone11_kaarskelder"): in mijn branch opgelost op twee manieren (test slaat zone 11 over zolang dicht;
    en EXTRA heeft een streek voor elk zone-11-gebied incl. de kelders) - nog niet getest.
  - Finale-muziek `vr.geluid.baas.keizer`, `keizer_oog`, `keizer_maag`, `keizer_pootje`: gemaakt, in sounds.json, geregistreerd (finale noemt ze al
    zo in `Z11FinaleKeizer.muziek()`). Gave/bloeiwegen/aftiteling/na = `vr.zone11leven.finale.<stuk>`: de finale-slice moet ze nog afspelen (verzoek).
  - Raidmuziek: eigen thema's camembert (3 fasen, 3 = gesmolten), mascarpone (2), pecorino (3); `Z11RaidMuziek.GELEEND = Map.of()` (VERZOEK-regel).
  - Merge 126-z11: gedaan (40faeac80).
- **Verzoeken:** onderaan.

## Muziek opnieuw maken
`export GUHS_SF2=C:/Users/Juiced/Documents/MineScapeStory/guhs_vw_tools/sf2/GeneralUser-GS.sf2`, dan `python tools/vadsrijk/geluid/keizerrijk.py [deel van naam | groep]`
en `python tools/vadsrijk/geluid/keizerrijk_sfeer.py [namen]`; daarna `PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone11_leven.py`.
Verandert een schijf van lengte: `SCHIJVEN` in die TF-module. Renderlog: `guhs_vw_tools/z11leven/muziek_render.log`.

## Wat er is
- **Muziek** (SPELEN11 9). Grauw land: GEEN muziek, alleen sfeer. Bevrijd (per speler, `zone11_ring<N>_vrij`): land I `keizerrijk_akkers`
  (fluitje + accordeon), land II `keizerrijk_gordel` (stilte, vogels, ver weg "Een, twee, hak!" van zone 10 op een draisine), land III
  `keizerrijk_stad` (variaties op het liedje van Muzikant Mo, `Z7RaidMo.LIED`), land IV `keizerrijk_trap` (koor zonder woorden, de trap op),
  de Schaal na de eigen finale `keizerrijk_schaal` (het guh-thema, zacht: het enige guh-thema buiten de finale). Een restgrauw-hoekje blijft
  grauw tot `zone11_restgrauw_<N>_vrij`. Overgang: de spelers van geluid faden zelf (thema 3 s + 6 s, bed 3 s).
  - Stadsdeuntjes (alleen bevrijd; grauw = niets): elk dorp een eigen lied (`zone11_<dorp>_1`) + het gedeelde dorpsfeest (`_2`); Stilleveen
    voor r1_8 een viool zonder snaren (`zone11_stilleveen_stil`), na r1_8 zijn eigen lied (`zone11_stilleveen_zingt`, motief STIL); Grauwhoven
    (`zone11_wachtrijplein`): Mo's lied als Wachtrijpolonaise en als wals.
  - Bazen (thema + `_fase` + fanfare): `kudde` (valse herdersfluit), `grote_pomp` (tuba's in een ja-ritme), `stempelkolos` (typemachine als
    slagwerk), `vingerwacht` (vijf instrumenten, een per Vinger; de fanfare = een akkoord van alle vijf), raid `camembert` (te deftig menuet,
    stempel op elke maatstreep; fase 3 = `camembert_gesmolten`), `mascarpone` (ontstemd, sleutels, Brie's kaastoeter ver weg), `pecorino`
    (de malende bas van het spinnen; fase 3 alle snaren schrapen), finale `keizer` (motief KEIZER, mineur, malende bas).
  - **Voor de finale-slice:** fase 1 = `guhs:vr.geluid.baas.keizer` (gewoon het baasthema, + `_fase`), fase 2-4 = `guhs:vr.geluid.baas.keizer_oog`,
    `keizer_maag`, `keizer_pootje` (laat de Keizer ze per fase noemen in `muziek()`, GeluidSpeler kruist ze); de gave en daarna:
    `vr.zone11leven.finale.gave` (~2 min: het speeldoosje vindt het guh-thema, de steden van alle zones komen laag voor laag erbij),
    `vr.zone11leven.finale.bloeiwegen` (~85 s), `vr.zone11leven.finale.aftiteling` (~2 min 15: thema + medley Mo, Werklied, Stilleveen, de
    kater in majeur), `vr.zone11leven.finale.na` (~20 s fluitje; het kampvuur is van de scene). Afspelen als DE muziek:
    `GeluidSpeler.extra(id, false)` (client) of per speler een geluidspakket. Constante: `Z11LevenRegistry.finaleId(stuk)`.
  - Raid: `Z11RaidMuziek.GELEEND = Map.of()` (VERZOEK-regel in raid's bestand); `GeluidPlan.alias` leest `vr.zone11raid.muziek.*`.
  - Muziekschijven: de aandenkens van verhaal `vr_zone11_npc_muziekschijf_stilleveen` (r1_8, *Stilleveen zingt*, 80 s) en `_grauwhoven`
    (r3_8, *Goedemorgen Grauwhoven*, 85 s) spelen in een jukebox (`ModifyDefaultComponentsEvent`, op item-id).
- **Sfeer** (`keizerrijk_sfeer.py`): `keizer_grauw` (land I: zachte wind, zuchten, slurpende pompen, ver malen), `keizer_pompen` (land II:
  tsjoek... tsjoek), `keizer_omroep` (land III: de Omroep traag en laag, papier, een verre toeter), `keizer_spinnen` (land IV + Burcht: het
  spinnen), `keizer_hapert` (land IV bevrijd: vogels, het spinnen hapert), `keizer_kelder` (De Kaarskelder, De Kleurkelder: warm, lampjesbelletje).
  Grauwe bedden tellen als `binnenBed` (geen vogels, geen krekels: het grauw is dag en nacht hetzelfde). Bevrijd land I-III: bed `weide`.
- **Stadsleven** (`Z11Steden`, `Z11Ritme`): de zes dorpen en het Wachtrijplein in het gedeelde stadsleven (wandelaars, katten, roddels
  `roddel.z11`), maar ELKE stadsleven-entiteit die in zone 11 binnenkomt krijgt `zone11_set:<ring>:na` (EntityJoinLevelEvent, voor de tracker):
  alleen wie bevrijdde ziet ze. Grauwe kijkers zien de stille rij (voor-set, `vr_zone11_npc_bezette_guh`, 5 per dorp bij de pomp, 8 op het
  Wachtrijplein, schuift elke 10 min een plek op); bevrijde kijkers dansers rond de pomp (na-set, `_bevrijd`), om 12:00 de Wachtrijpolonaise (10
  in een lange rij). Momenten per speler: 07:00 rij/luiken, 12:00 afgifte/soep (Stilleveen lange tafels), 19:00 Stilleveen zingt (na r1_8: regel
  + de eerste maten op bellen bij de pomp, alleen voor jou), 20:00 binnen/dorpsfeest (elke avond een ander dorp); Grauwhoven: elk heel uur de
  Omroep (grauw), 08:00 Radio Guh (na r3_8: jingle + verzoekje van de dag, 5 soorten x 3). Kranten "Het Zuchtje" (Zuchtdorp) en "Het Volgende
  Nummer" (Grauwhoven).
- **Ambacht** (`Zone11Haken`, BOUWPLAN11 3.3, cap 80): plukken wortels 62 / pluis 70, hout bleekhout 64, mijnen schroot x3 66 / kammen 74 /
  treden x3 78, vissen Uitmond 64 / sloot 72, imkeren boomgaard Kruimelkuil 68 (pas na hq04: `Zone11Haken.voor`, VERZOEK-regels in
  `Verzamelen`). Regels: alleen wild land (of het water van De Uitmond buiten de rustcirkel), niet binnen 6 van een dorp/kamp/arena, niet op een
  route (pad, plaat, trap, grind, kinderkopjes) of naast een Vadsleiding/rail, Kammen alleen de rand. **De volle Schaal** (na `zone11_schaal_vol`,
  Vissen 80): hengel gebruiken aan de Schaal (binnen muur 4, y 120-175) = na 3-7 s een *Schaalvisje* (sier: tropische vis met naam, geen
  materiaal, geen xp). Geen water nodig (de volle Schaal is per speler decor).
- **Beestjes**: NlBeestjes leeft ook in zone 11 land I-IV (niet in arena's, muren, Kammen, Schaal, restgrauw), maar alleen rond spelers die DAT
  land bevrijdden, en elk lid krijgt `zone11_set:<ring>:na` voor het de wereld in gaat: wie grauw is ziet ze niet. Vaste plekjes: vlinders in de
  boomgaard en bij de molen, konijntjes op de akker, eendjes in de sloot.

## Gedeelde bestanden geraakt
Van mij (contract): `geluid/GeluidPlan` (lijsten, binnenBed, alias zone11raid, CAMEMBERT_GESMOLTEN, KEIZER_FASEN), `sounds.json`, `beestjes/**`
(NlBeest.maak met tag, NlBeestjes zone 11), `roddel.z11.*`. Test aangepast: `GeluidGameTests.streken` slaat zone 11 over zolang hij dicht is
(zoals zone 10). **VERZOEK-regels (`// z11-leven VERZOEK`)**: `zone11/raid/Z11RaidMuziek` (`GELEEND = Map.of()`), `ambacht/Verzamelen`
(2 regels: `Zone11Haken.voor` in `inBuurt` en `doeOogst`).

## Spiekregels
`/guhs vadsrijk zones open 11` + opnieuw inloggen. `/guhs vadsrijk zone11 vlag zone11_ring1_vrij true|false` (wissel grauw/bevrijd en luister),
`/guhs vadsrijk zone11leven plekken | tp <groep> | moment ochtend|radio|middag|zingt|avond|omroep|rij | stand | vis`;
`/guhs vadsrijk geluid baas kudde` (grote_pomp, stempelkolos, vingerwacht, camembert, mascarpone, pecorino, keizer), `fase keizer`,
`gebied keizerrijk_stad`, `bed keizer_omroep`, `stad zone11_stilleveen_zingt_1`; `/time set 1000|2000|6000|13000|14000`.

## Besloten zonder vraag
- Grauwe bedden = binnenBed (geen krekels/vogels in het grauw); bevrijd land I-III krijgt het bestaande `weide`-bed.
- Elk dorp: eigen lied + een GEDEELD dorpsfeest als tweede deuntje (scheelt 5 bestanden); Stilleveen heeft voor r1_8 een "viool zonder snaren".
- Roddels 9 en 10 van SPELEN11 10.4 (na hq12 / na hq17: Mevrouw Volgende, het katje) vervangen door twee zonder spoiler: wandelaars staan al in
  bevrijd land I en Babbels kent geen quest-voorwaarde.
- Stadsleven-entiteiten krijgen de na-tag via `EntityJoinLevelEvent` (geen regel in StadsLeven nodig).
- Ambacht-id's: groepen `zone11_pluk_pluis`, `zone11_mijn_schroot_1..3`, `zone11_mijn_treden_1..3`, `zone11_vis_uitmond`, `zone11_korf_boomgaard`
  (ankers van land1/2/4); bloesem langs de Bloeiwegen (78) NIET: geen anker en de Bloeiwegen zijn van de finale.
- Schaalvissen als eigen mechaniek (hengel aan de Schaal) i.p.v. een ambachtgroep: de Schaal heeft geen echt water.
- Een Pompgordel-draisine-decor en de Aangevers met soep (SPELEN11 10.3) niet gedaan: draisines zijn van rijden/kleur, Aangevers van spelen/verhaal.

## Niet gedaan / open
- De stad (land3) is nog niet gemerged: Grauwhoven gebruikt het gebied/anker `zone11_wachtrijplein`; ambachtplekken van de stad volgen na de merge.
- Moeder Kwast die elke dag een andere muur schildert (decor per dag): niet (kleur/afwerking).
- Niets is door een mens beluisterd.

## VERZOEKEN
| aan | bestand | wat | waarom | stand |
|---|---|---|---|---|
| raid / integrator | `zone11/raid/Z11RaidMuziek` | `GELEEND = Map.of()` (staat in mijn branch) | de eigen raidmuziek bestaat | in 126-z11-leven |
| integrator | `ambacht/Verzamelen` | 2 regels `Zone11Haken.voor(p, g)` (staan in mijn branch) | de korven pas na hq04 | in 126-z11-leven |
| finale | `zone11/finale/**` | de Keizer noemt per fase `guhs:vr.geluid.baas.keizer`, `keizer_oog`, `keizer_maag`, `keizer_pootje`; gave/bloeiwegen/aftiteling/na = `vr.zone11leven.finale.<stuk>` | muziek van de finale | open |
| integrator | `Z11_IDS.md` | mijn kopje onderaan | | gedaan |
