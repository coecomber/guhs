# Zone 11, slice rijden: Ploegos, Pompdraisine (+ draisinenet), Formulierenvlieger (A + B), Vahoegje 0.37 + vleugelregel (2026-12-08)

## HERVATTEN
- **Branch** `126-z11-rijden` (vanaf 26bcbb906 = zone 10 af + contract). Worktree `guhs_vw_z11_rijden`.
- **Af:** zie hieronder (alles gebouwd); `-Pgt=Z11Rijden,Z11Contract` 20/20 groen (13 eigen), log `guhs_vw_tools/z11rijden/test3.log`.
- **Bezig:** niets.
- **Volgende:** na de merge van `126-z11-land` niets te doen voor het net (Draisinenet leest dan zelf `land.json` "leidingen"); wel even
  `/guhs vadsrijk zone11rijden net lijst` in de testclient. Verzoeken hieronder.
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z11Rijden,Z11Contract`,
  log `guhs_vw_tools/z11rijden/test3.log`. Gedeelde rijdiercode gewijzigd: de integrator draait best ook eens
  `-Pgt=VadsrijkRijdieren,VadsrijkTRijdier,Continent,Z7Rijdieren,Z8Rijdieren,Z10Rijdieren,VahoegjeGroei` (niet gedaan: alleen eigen tests).

## Rijdieren (SPELEN11 4, BESLOTEN S4)
| | A (quest) | B (te verdienen, eigen model) | Beweging |
|---|---|---|---|
| Ploegos | bruine os (`zone11_rijdier:ploegos`, Boer Voor) | `bloesemos` (3 sterren Geefronde) | 300 %, TANDEM (tweede zadel achterop) + STEVIG |
| Pompdraisine | houten draisine (`pompdraisine`, Monteur Spaak) | `bloeidraisine` (3 sterren Leidingpuzzel) | grond 252 % (`BUIS`, `DRAISINE_GROND` 0,84: net boven de Vadsfiets buiten de weg, anders breken de zone-7-tests); op het net 23 blok/s (lv 1), +10 % met een tweede pomper; TANDEM (achterbankje) |
| Formulierenvlieger | grijze formulieren (`formulierenvlieger`, Knipsel) | `kindertekeningvlieger` (3 sterren Posterplakken) | 300 %, ZWEEFT met eigen valsnelheid 0,055 (schaapje 0,08) en een snellere glij (getSpeed x 0,16 in de lucht) |

- **Snelheid:** `VAHOEGJE` 0,37 = de Guhwolf (gedeeld snelste); geen zone-11-rijdier sneller op de grond (test `snelheid`, op elk level, ook
  alle oudere rijdieren behalve de Vadsfiets op de weg). Het net is de snelste weg van allemaal (1,15 blok/tick > Vahoegje op het vasteland ~1,0).
- **B-vormen:** meld `zone11spel:<spel>:ster3` (spel = geefronde, leidingpuzzel, posterplakken) of de actie `zone11_rijdier:<b-id>`.
- **Lenen:** `zone11_rijdier:verzetsdraisine` (een Pompdraisine waar je staat), `zone11_rijdier:proefvlieger` (de vlieger voor de questsprong).
- **Vliegersprong** (rq_vlieger): op een Formulierenvlieger (eigen of geleend) vanaf de top van De Omroeptoren (`zone11_omroeptop`, binnen 14
  blok, niet lager dan 6 onder de top) 40 blok zweven zonder te landen = meld `zone11:vliegersprong`.
- **Modellen:** de goedgekeurde concepten (`renders-keizerrijk/_bron/wezens/modellen`, blad1); `tools/features/z11rijdieren/maak_bron.py`
  rekent elke draaiing EEN keer om (figuren9.rond) en gooit doorzichtige vlakken weg (de randen van het vliegervel). Zitplekken uit
  `g_rij11.py` (y/16 + 0,04; z = -z/16): os 2,08 / 0,16 (tweede 2,08 / -0,90), draisine 0,99 / 0,475 (achterbank 0,99 / -0,475), vlieger 0,915 / 0,125.
  Tweede zitplek per soort: nieuw `RijdierEntity.ZIT2`. Geen glowmasks.

## Het draisinenet (BOUWPLAN11 2.2, 2.6, 9.2; BESLOTEN B8)
- **Data** = die van land: `PL/land.json` sleutel `leidingen` (per buis `spoor` [x,y,z] op railhoogte, elke 4e cel; `hellingen`, `trappen`).
  Zolang die er niet is: de momentopname `data/guhs/vadsrijk/zone11/rijdieren/draisinenet.json` (`tools/features/z11rijdieren/maak_net.py`,
  gemaakt van land 83c20f3de). Een gat > 8 blok in de lijn = een muur: elke buis wordt per ring een eigen baan (`pers_1_2` = buis pers_1, ring II).
- **Haltes** = de hellingen (opritten bij stations en Lekke Buis) en de oversteektrappen; **wissels** = waar twee banen van dezelfde ring
  binnen 3 blok komen (o.a. rivier_zw eindigt op pers_2 bij Pompstation Zuid).
- **Per speler na hq08** (`zone11_hq08_kranen` klaar; dev: `net open`). Daarvoor stapt niemand op (regel `draisine.dicht`).
- **De wagen** (`vr_zone11_draisinewagen`, onzichtbaar, nooit bewaard): speler -> Pompdraisine -> wagen. De server rijdt (leest de toetsen),
  de client rekent zelf mee uit baan/plek/snelheid (vloeiend). W = pompen (daarna rolt hij door), S = remmen, achterom kijken + W = keren,
  A/D = links/rechts bij de volgende wissel (100 ticks onthouden), spatie bij een halte = eraf (je staat met je draisine op het plateau),
  sluipen = lopend afstappen op de buis. Einde baan (rooster in de muur, begin van de buis, of rots over de rails) = draaischijf (30 ticks) en
  omgekeerd. Rijdier-xp loopt gewoon door (niet bij geleende).
- **Eigen Pompdraisine:** rij hem tot binnen 2,5 blok van een halte (oprit/trap omhoog) en hij gaat vanzelf op de rails; na het afstappen
  pas weer op als je 5 blok weg was.
- **Gratis verzetsdraisines:** per kamp een geparkeerde Pompdraisine zonder eigenaar (tag `zone11_verzetsdraisine`) op de halte van dat land
  die het dichtst bij het kamp ligt (of anker `zone11_draisine_<kamp>` als een land-slice die zet); alleen als iemand binnen 64 blok is, weg
  boven 96, nooit bewaard, alleen als zone 11 open is. Rechtsklik = een geleende draisine (lv 1, geen tandembonus, geen xp) op het net.
  Ook de actie `zone11_draisine:<kamp|buis|baan>` (bv. de rol van Monteur Spaak).
- **Uitloggen halverwege** = wagen en draisine weg, jij op de dichtstbijzijnde halte van die baan (anders van die ring).
- **rq_draisine** ("rij hem een keer over het hele buizennet van de gordel"): elke baan van ring II voor 80 % gereden (vakken van 16 blok,
  per speler bewaard in `extra("zone11rijden")`) = meld `zone11:draisine_rit` (een keer bij het afmaken, en opnieuw bij elk opstappen daarna,
  zodat een later aangenomen quest hem ook ziet).

## Vahoegje: de vleugelregel (ronde 13 + 15, BOUWPLAN11 6.1, SPELEN11 4.1)
- `Vahoegje.magVliegen(p, x, y, z)`: op het vasteland (`Continent.op`: zone 6-11, niemandsland, Piep Paradijs, raidzakken) de vlag
  `vleugels_vasteland`, elders (kamp, eilanden, de zee ertussen) `vleugels_eilanden`. Server leest `Z11Stand`, client `Z11Stand.Client`.
- `Vleugels.bereken`: eilanden = boeken zone1..zone5 allemaal `Voltooiing.tel(p, boek).vol()` (precies wat het boek toont), vasteland =
  zone6..zone11 (`BoekIndeling.vleugelZone`; Piep Paradijs telt niet). Elke 100 ticks per speler in het Vadsrijk + bij inloggen; zet met
  `Z11Stand.zet` als het verschilt (aan = een paarse regel). Een boek dat later groeit zet de vlag weer uit.
- `RijdierEntity`: vliegen alleen met `magNuVliegen()` (elke 5 ticks); anders een landrijdier: spatie vasthouden = vleugels uit, een meter
  omhoog en terug; vloog hij een verboden lucht in: hij daalt zacht (max 0,1 per tick, geen valschade) en landt (`daalt()`).
- De regel (max 1 per minuut): "Vahoegje kent deze lucht nog niet. Zwamzoet: 87 %. ... Kijk in de Gids, bladzijde Vleugels." met alleen de
  zones van die groep die nog niet vol zijn; bij spatie vasthouden (12 ticks) of als hij een verboden lucht in vloog.

## Muren (BOUWPLAN11 2.6)
Niets van mij nodig: de contractrijen houden alles tegen. Test `muren`: boven muur 1-3 op elke 5 graden (top+2, top+40, y 300) dicht, achter
elke muur dicht; een Formulierenvlieger, Rotsbok of Glimrups boven muur 1 of achter muur 1 = teruggezet en van zijn rijdier af; met
`vleugels_vasteland` is het plafond weg maar het land erachter niet (alleen de poortvlag).

## Spiekregels
`/guhs vadsrijk zone11rijden rijd <ploegos|pompdraisine|formulierenvlieger|bloesemos|bloeidraisine|kindertekeningvlieger>` · `quest <arg>` ·
`alle` · `weg` · `net open|dicht|lijst|gordel|halte <id>|kamp <kaarskelder|lekke_buis|kleurkelder|laatste_tree>` · `vleugels reken` ·
`vleugels <eilanden|vasteland> <true|false>` (de boekcontrole zet hem binnen 5 tellen terug) · `status`.
Zone 11 open: `/guhs vadsrijk zones open 11` + opnieuw inloggen; plekken `/guhs vadsrijk zone11 plek <id>`.

## Besloten zonder vraag
- Het net rijdt op een **eigen wagen langs de baan-data** (zoals zone 8's BaanZitje, maar bestuurd), niet op de railblokken zelf: per speler
  te sluizen (hq08), draaischijf, wissels en uitloggen zijn dan zeker, en het werkt al voordat de tegels er zijn. De draisine rijdt OP de wagen.
- Haltes = de hellingen EN de oversteektrappen van land (beide hebben een plateau op dekhoogte).
- Gratis draisine van **De Kaarskelder**: de halte van land I het dichtst bij het kamp (de oversteektrap van pers_2 bij De Grenspoort, ~290
  blok van de kelder): land I heeft geen oprit bij het kamp. Kleurkelder en Laatste Tree: land III/IV hebben nog geen haltes (zie verzoek).
- Draaischijf ook waar de rails de rots in lopen (de buizen uit De Holle Berg en De Grauwe Kammen): wagen stopt voor vaste blokken.
- Wissel zonder keuze: rechtdoor; aan het eind van een baan met een wissel: de rechtste tak.
- Formulierenvlieger: eigen valsnelheid 0,055 en glij x0,16 (van de Omroeptoren, 100 hoog, ~600 blok ver).
- Avondroze Vahoegje (B) en het eindmodel: van finale (zie verzoek); ik registreer de vacht niet (zonder model zou hij kapot tekenen).
- `RijdierEntity.travel` doet niets als het rijdier zelf ergens op zit (de wagen plaatst hem); hij kijkt dan de kant van zijn voertuig op.

## Verzoeken
- **land:** op- en afritten (of oversteektrappen) bij **De Kleurkelder** (oostkust-buis, ring III) en **Kamp Laatste Tree** (noordwest-buis,
  ring IV): nu hebben ring III en IV geen haltes, dus staat de gratis draisine van die kampen op de dichtstbijzijnde halte van een ander land.
  Optioneel een anker `zone11_draisine_<kamp>` in `land.json` (plek op het plateau) als je een andere halte wilt dan de dichtste.
  Na de merge leest het net `land.json` "leidingen" zelf; houd die sleutel en het formaat (`spoor`, `hellingen`, `trappen`).
- **verhaal:** rq_ploegos beloning `zone11_rijdier:ploegos`; rq_draisine: doel `meld zone11:draisine_rit`, beloning `zone11_rijdier:pompdraisine`,
  Monteur Spaak kan de rol `zone11_draisine:lekke_buis` krijgen (meteen op het net); rq_vlieger: een klikding of Knipsel bovenop De Omroeptoren
  met `zone11_rijdier:proefvlieger`, doel `meld zone11:vliegersprong`, beloning `zone11_rijdier:formulierenvlieger`. Boekrijen voor de
  rijdieren (B in een `later`-rij): `Z11Rijdieren.heeftB(p, "<id>")`.
- **spelen:** bij 3 sterren `NpcApi.meld(p, "zone11spel", "<spel>:ster3")` (geefronde, leidingpuzzel, posterplakken), naast `:ster`.
  Nieuwe meldwaarden horen in `Z11Ids.MELD_SPEL`-uitleg: verzoek aan het contract.
- **finale:** het eindmodel van Vahoegje en de B-vorm **Avondroze Vahoegje** (bron: Verkenningsboek zone 11 op 100 %): als vacht met eigen
  model (`Uiterlijk.eigenModel(RijdierSoort.VAHOEGJE, "avondroze_vahoegje", ...)`, geo `vr_eco_vahoegje_avondroze_vahoegje`); de concepten
  staan al in `renders-keizerrijk/_bron/wezens/modellen/rijdier_vahoegje*`. Mijn `magVliegen` werkt met elk model.
- **integrator:** `economie/client/RijdierScherm`: de Formulierenvlieger is 6,3 hoog (voorbeeld kleiner tekenen, zoals de Glimrups-uitzondering).
