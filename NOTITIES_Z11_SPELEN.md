# Zone 11, slice spelen (branch 126-z11-spelen)

## HERVATTEN
- **Af:** de vier spellen (Geefronde, Leidingpuzzel, Stempelspel, Posterplakken) op de kern van zone 8, startblokken, quest-actie, npc-keuzes, sterren, beloningen, meldingen, per-kijker plakpleinen, TF-module (modellen, texturen, teksten), blokuitleg, gametests `Z11SpelenGameTests`.
- **Bezig:** niets.
- **Volgende:** wachten op land1..3 (echte ankers en startblokken, zie "Plekken"); de gebruiker kijkt in de client (zie "Kijken in de client").
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z11Spelen,Z11Contract`, log `guhs_vw_tools/z11spelen/test3.log` (na merge 126-z11 40faeac80; leidingSamen zet nu zelf de paneel-ankers, de echte van land2 wonnen anders): **All 16 required tests passed** (9 Z11SpelenGameTests + 6 Z11Contract + 1 default), 2026-12-08.
- **Verzoeken:** zie onderaan.

## De kern
- Alles draait op de kern van zone 8 (`Potje`, `SpelSoort`, `SpelProp`, `LeenItem`, `Spelinvoer`, `Z8SpelKern.nieuw/stop/potje/bezig`), niets gekopieerd of gewijzigd; zoals zone 10: niet `registreer` (dat is het toernooi), elk spel eindigt met een eigen uitslag (`Z11Potje.af`) en gaat als KLAAR uit de kern: geen lintjes, geen xp, geen borden. Geen verzoek aan `Z8SpelKern` nodig.
- `Z11Potje`: sterren 1-3, records en sterren per speler (`Z11SpelData`, `extra("zone11spelen")`), drie keer geen ster terwijl een quest wacht (of gestart via de questactie) = iemand helpt en het telt als 1 ster (Tuitje, Pikhouweel, Leerdammer, Moeder Kwast). Alle props van een potje ziet alleen wie meespeelt (`SpelProp.ziet`).
- `Z11Spelen`: inschrijven (alleen = meteen; met anderen binnen 40 blokken of de party binnen 200: 15 tellen), per spel en plek (station zuid/oost/noord, plein 1..3).

## Starten (alles met strings)
- **Startblokken** (`Z11SpelBlok`, geen item, geen botsing, onbreekbaar; FACING wijst naar waar de speler staat): `guhs:vr_zone11_spel_feestbel` (Geefronde), `vr_zone11_spel_paneel` (Leidingpuzzel; de muur staat ACHTER het blok), `vr_zone11_spel_loketbel` (Stempelspel, op de toonbank), `vr_zone11_spel_plakemmer` (Posterplakken). Welk station/plein: het dichtstbijzijnde anker. Het paneelblok onthoudt zelf waar de puzzel hangt (ook zonder anker).
- **Questactie** `zone11_spel:<spel>[:<plek>]` (verhaal): met de verhaalregel (3x mis = hulp); verder dan 64 blokken van het spel: alleen een zin waar het is (niemand wordt het land over gezet).
- **Npc-keuzes** (`QuestMotor.EXTRA`, alleen als je binnen 48 blokken van het spel staat): Speel / Doe mee / Begin nu bij `zone11_kaarsvet` (Geefronde), `zone11_pikhouweel` (Leidingpuzzel), `zone11_leerdammer` (Stempelspel), `zone11_kwast` (Posterplakken).
- **Wanneer open:** Geefronde vanaf hq04 (bezig of klaar). Leidingpuzzel Zuid vanaf hq06, Oost en Noord na hq06 (of r2_4 bezig/klaar). Stempelspel na hq09 of met hq10/r3_1. Posterplakken na hq09 of met hq12/r3_2.

## Meldingen (Z11_IDS 6)
- Na elk potje `zone11spel:<spel>:gespeeld`, bij 1 ster of meer `:ster` (boek: 1 ster per spel).
- Verhaal: `zone11:geefronde` na ELKE gespeelde Geefronde (hq04: mislukken mag). `zone11:leidingpuzzel` bij elke opgeloste puzzel; zolang r2_4 loopt telt elk station maar een keer voor r2_4 (wat je voor r2_4 deed telt niet). `zone11:loket` bij 1 ster of meer in het Stempelspel (hq10). `zone11:wachtrij_hulp` per goedgekeurd formulier, alleen zolang r3_1 loopt (r3_1 "help 6 guhs"). `zone11:posters` bij elk vol plein (hq12); `zone11:posters_wijk` een keer per plein zolang r3_2 loopt (r3_2: drie wijken).
- Per speler: opgeloste puzzel = `Z11Stand.zetSchakelaar(p, "zone11_moestuin_<n>")` (zuid 1 = de tuin van Kamp Lekke Buis, oost 2, noord 3; land2 tekent de tuin en het water).

## Beloningen (cosmetisch, een keer)
- Drie sterren: Geefronde `zone11_rijdier:bloesemos`, Leidingpuzzel `zone11_rijdier:bloeidraisine`, Posterplakken `zone11_rijdier:kindertekeningvlieger` (rijden, null-veilig; de vlag `zone11_spel_<spel>_drie` blijft staan), Stempelspel: sierblok Stempelrekje (`vr_zone11_spel_stempelrek`).

## De vier spellen
- **De Geefronde** (max 4, 90 s): zes lange tafels (een per dorp), een wolkje met de wens (soep, sokken, lampje, koekje; plaatje + naam). Pak bij de kraam (rechtsklik, max 2 dingen), klik op het wolkje. Elke 20 s slurpt de pomp: wensen ouder dan 8 s worden grijs (een punt minder). Samen: ieder eigen kramen, gooien = rechtsklik op een speler met de gave, doorgegeven telt dubbel. Sterren 8/14/20.
- **De Leidingpuzzel** (max 4, geen tijdsdruk, 10 min): paneel 5x5 (Zuid), 6x6 (Oost), 7x7 (Noord), samen 7x7 met stroken per speler. Rechtsklik draait rechtsom, linksklik linksom (kijk naar een stuk). Water laat zien hoe ver je bent. Elke dag andere puzzels (Europe/Amsterdam, zelfde voor iedereen). hq06 de eerste keer: 5x5 met precies drie foute stukken. Sterren: 3 als je niet meer dan het minimum + 2 draait, 2 tot 2x + 4, anders 1. Bij een quest en heel veel draaien zet Pikhouweel om de 8 draaien een stuk goed.
- **Het Stempelspel** (max 2, 90 s): formulier met kleur, vorm, woord schuift over de toonbank (19 s, steeds 1,5 s sneller, nooit onder 7 s). Vier stempels op het rek: GOEDGEKEURD, AFGEWEZEN, IN BEHANDELING, NIET RELEVANT (kleur + teken + naam). Reglement: 3 basisregels, elk volgend formulier een regel erbij (7 extra, volgorde per potje; later wint; "nooit twee naast elkaar" altijd als laatste; "rood alleen op dinsdag" leest de echte weekdag). Fout of te laat = AFGEWEZEN + "het had moeten zijn". Samen: speler 1 aan het loket (ziet het formulier), speler 2 bij het reglementbord (ziet alleen het reglement, kan niet stempelen). Klik op het bord: reglement in de chat. Sterren 3/6/9.
- **Posterplakken** (max 4, 5 min): tien borden met MAGER IS MOOI in een kring (straal 9) om een toeterpaal, het Oogje draait (14 s per rondje) met een lichtwig op de grond (26 graden elke kant, tot 13,5 blokken). Hou rechtsklik 1 s op een bord buiten het licht. In het licht kun je niet beginnen; komt het licht terwijl je plakt: scheurt eraf en het Oogje 2 s sneller (minstens 6 s). Fluitje (leenitem): het Oogje draait 3 s naar wie fluit. Sterren op tijd: 4 min / 2 min / 70 s.
- **Plakpleinen per kijker** (`Aanplakborden`): buiten het spel staan op elk plein 10 borden twee keer (MAGER voor wie het plein niet af heeft, de tekening voor wie wel), plus paal en slapend Oogje; gemaakt als er een speler binnen 64 blokken is, weg als niemand er is, nooit opgeslagen. Klik op een bord: een zinnetje.

## Plekken (ankers; alles volgt het anker; NIEUWE id's voor land1..3)
- `zone11_geefronde` (land1): midden van het plein van Stilleveen, waar je begint. Zonder echte tafels zet het spel ze zelf: tafels op x -7/0/+7, z -5 en -11 (5 lang, langs x), kramen op z +4,5 (x -4,5 .. +4,5); vrij vlak nodig x -10..+10, z -13..+6. Bouwt land1 zelf lange tafels/kramen: ankers `zone11_geeftafel_1..6` (midden van het tafelblad, volgorde Zuchtdorp, Grauwbroek, Stilleveen, Mageroord, Holle Hoeve, Kruimelkuil) en `zone11_geefkraam_1..4` (soep, sokken, lampjes, koekjes; vloer voor de kraam); dan zet het spel alleen de wolkjes (1,9 boven het anker) en zwevende plaatjes. De pomp: `zone11_dorpspomp_stilleveen` (binnen 40 blokken; anders 17 naar het noorden). Feestbel ergens aan de rand van het plein.
- `zone11_leidingpaneel_zuid/oost/noord` (land2): het blok `vr_zone11_spel_paneel` aan de voet van een vlakke muur in elk pompstation, FACING naar de speler. De puzzel hangt op het muurvlak 0,42 achter het blokmidden, van 0,85 tot ~5,2 boven de vloer, 4,4 breed (7x7: stukken 0,62); de kraan links en de tuit rechts net naast het paneel. Vrije vloer 4 blokken voor het blok. Terugval: `zone11_pomp_<station>`. De moestuinen: schakelaars `zone11_moestuin_1..3` (zuid/oost/noord).
- `zone11_stempelspel` (land3): waar je voor het loket staat (vloer). FACING van een `vr_zone11_spel_loketbel` binnen 4 blokken wijst naar die plek (dus het loket ligt tegen FACING in). De toonbank: blad op +1,0; het formulier schuift 1,35 voor je over x -2,4..+2,4 (op +1,02), de stempels staan 0,75 voor je; het reglementbord 3,6 links van je. Terugval `zone11_loket`.
- `zone11_posterplein_1..3` (land3): midden van drie pleinen (1 Bakkersplein, 2 Schoolplein, 3 Torenplein op weg naar De Omroeptoren). Een vlak, vrij rond plein met straal 14 (de borden op straal 9, het licht tot 13,5); paal + Oogje staan op het anker (props, geen blokken). De plakemmer aan de rand. Terugval: naast het Plein van de Wachtrij, Het Grote Loket, De Omroeptoren.
- Spiekregel: `/guhs vadsrijk zone11spelen plekken`.

## Spiekregels
- `/guhs vadsrijk zones open 11`, opnieuw inloggen; `/guhs vadsrijk zone11spelen open` (alles open), `snel` (niet wachten), `naar <spel> [plek]`, `start <spel> [plek]`, `stop`, `wis`, `dag <n>` (andere puzzels, andere weekdag), `plekken`.

## Kijken in de client (gebruiker)
- Leidingpuzzel: draaien de stukken de goede kant op (rechtsklik = met de klok mee), en zit de arm van een bocht waar de wateraansluiting zegt? Zo niet: `Leidingpuzzel.ROL` omkeren (bocht een stap mis = model gespiegeld: dan in de TF-module de bocht-armen links/rechts wisselen).
- Plaatjes op de wolkjes, kramen en borden: staan ze rechtop en niet gespiegeld (de VAHOEGJE-tekening heeft tekst)?
- Het licht van het Oogje op de grond: wijst het de kant op van het oog?

## Besloten zonder vraag
- Starten met eigen startblokken (vindbaar, klikbaar) + questactie + npc-keuze (alleen dichtbij); geen teleport van ver.
- Het reglement staat in de spel-HUD van de kern (zelfde kader als elk spel) en in de chat bij een klik op het bord; geen apart scherm.
- Posterplakken: in het licht kun je niet beginnen (geen straf); alleen gezien worden TIJDENS het plakken scheurt en versnelt. De borden staan in een kring om de paal (props), niet op echte muren: zo werkt het licht eerlijk.
- hq06 "drie buisstukken": de eerste keer bij Zuid met hq06 bezig een 5x5 met precies drie foute stukken.
- r2_4 / r3_2 tellen per station / plein een keer, alleen zolang de quest loopt (dus wat je voor hq06 / hq12 deed, doe je voor r2_4 / r3_2 opnieuw; spellen zijn herspeelbaar).
- r3_1 telt via `zone11:wachtrij_hulp` per goedgekeurd formulier (zes = zes guhs geholpen).
- Moestuin zuid = de tuin van Kamp Lekke Buis (hq06-tekst wint), oost 2, noord 3.
- Stempelspel max 2 (een leest, een stempelt); de andere drie max 4.
- Beloning Stempelspel: sierblok Stempelrekje (de B-vormen gaan naar de drie andere spellen, SPELEN11 4).

## VERZOEKEN
- **land1:** anker `zone11_geefronde` in `PL/land1.json` (+ optioneel `zone11_geeftafel_1..6`, `zone11_geefkraam_1..4`), het blok `vr_zone11_spel_feestbel` aan de rand van het plein; vrije ruimte zie "Plekken".
- **land2:** ankers `zone11_leidingpaneel_zuid/oost/noord` + het blok `vr_zone11_spel_paneel` (FACING naar de speler) voor een vlakke muur in elk pompstation; de drie moestuinen tekenen per schakelaar `zone11_moestuin_1..3` (met wat water-decor van het station naar de tuin).
- **land3:** anker `zone11_stempelspel` + `vr_zone11_spel_loketbel` op de toonbank van Het Grote Loket; ankers `zone11_posterplein_1..3` (vrij plein straal 14) + `vr_zone11_spel_plakemmer` aan de rand. Op die pleinen geen eigen posters of muren in de kring.
- **verhaal:** quests wachten op de meldingen hierboven (hq04 `zone11:geefronde`, hq06 `zone11:leidingpuzzel`, r2_4 3x `zone11:leidingpuzzel`, hq10 `zone11:loket`, r3_1 6x `zone11:wachtrij_hulp`, hq12 `zone11:posters`, r3_2 3x `zone11:posters_wijk`); het boek leest `zone11spel:<spel>:ster`; de npc's Kaarsvet, Pikhouweel, Leerdammer en Kwast staan bij hun spel (of niet: de startblokken werken altijd). Een questactie `zone11_spel:<spel>` mag, maar hoeft niet.
- **rijden:** actie `zone11_rijdier:bloesemos` / `bloeidraisine` / `kindertekeningvlieger` geeft de B-vorm (spelen roept hem een keer bij drie sterren; vlag `zone11_spel_<spel>_drie` blijft).
- **integrator:** `scheiding/ThuisWaren.mag` kent nu het Stempelrekje (`Z11SpelenRegistry.DECO`), een lus met `// z11-spelen VERZOEK` (in deze branch, zoals zone 10), zodat het naar huis mag.
