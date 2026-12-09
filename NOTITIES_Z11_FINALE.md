# Zone 11, slice finale: De Lege Schaal (branch 126-z11-finale)

## HERVATTEN
- **Af:** kopie per speler (bouwer in Java), De Grauwe Keizer-Mika in vier fasen, plat/steuntje/opties, herspelen, de gave + scenes hapje / wie_wil_er_nog / het_oog / klein_katje, vlaggen + meldingen, vahoegje_groot + vleugels (eigen scene met uitlegpaneel en veertjes), rit + bloeiwegen (wereldkaart-golf), aftiteling + na_de_aftiteling, katje op Knuffelkamp, kop in de wereld, Vahoegje-eindvorm A + B Avondroze, modellen, teksten, gametests.
- **Bezig:** niets; 126-z11 (93c19abf1: o.a. verhaal, rijden, land4, leven) is ingemerged; muziek van leven speelt (baas per fase, `vr.zone11leven.finale.gave|bloeiwegen|aftiteling|na` via `GeluidSpeler.extra` in `client/Z11FinaleHud.muziek`). Laatste test t6: Z11Finale + Z11Contract 15/15 groen.
- **Volgende:** wat de gebruiker in de client ziet (zie "Niet gezien door een mens").
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z11FinaleGameTests,Z11VerhaalGameTests,Z11Contract` > `guhs_vw_tools/z11finale/t5.log`: alle 8 finale-tests + Z11Contract groen; 3 van de 6 Z11Verhaal-tests rood op dingen buiten de finale (r2_6 gever `zone11_lekje`, rijdier-hints ploegos/pompdraisine/formulierenvlieger, "NPC is a zone-11 guh" voor 22 npc's): integratie verhaal/rijden/wezens. (t4: 14/14 voor de merge.)
- **Verzoeken:** zie onderaan.

## Wat er is (Java `zone11/finale/**`, `rijdier/VahoegjeGroei`)
| Klasse | Wat |
|---|---|
| `Z11FinaleKom` | de vorm van de kopie (kom 240 breed, 80 diep, vlakke bodem r 58, wand, rand met de rug van de Keizer en zijn nek, toren met balkon op B+100, wenteltrap van halve stapjes (0,5 per blok op de binnenrand), helling naar de bodem, muurtje + barrier rond de arena, zes tuiten waarvan twee dood en in bloei) + de plekken; `Bouwer` bouwt een slot in ~90 tikken |
| `Z11FinaleOpslag` | welke slots staan (bit per slot, versie) |
| `Z11Finale` | sessies (slot per speler), in/uit, aankomst (gebied `zone11_schaal`), plat (`Haken.FLAUW` + `CHECKPOINT_KIEZER`), de gave, klaar, HUD-payload, de troondeur |
| `Z11FinaleKeizer` | de baas (Z3Baas-motor), vier fasen op mechaniek: De Greep (4 kranen vasthouden 3 s, buizen grijpen + zuigen, poot met 2 s schaduw, liggende poot 2 s raakbaar), Het Oog (zoeklicht: traag + grijs + 10 % minder, lantaarn + spiegel = roze straal, 4 treffers, poot gooit spiegels om), De Lege Maag (6 s inademen / 6 s rust, 4 warme plekjes krimpen, gaven uit de mand, Vahoegjes mand vult), Het Laatste Pootje (geen schade, open poot schuift naar je toe, hints na 8/20/40 s, koek in je hand) |
| `Z11FinaleDing`, `Z11Figuur` | dingen van blokmodellen / GeckoLib-figuren (Keizer, kop, katje, Vahoegje, Vahoegnir), per kijker zichtbaar |
| `Z11FinaleScenes` | alle scenes + de nawereld (vahoegje_groot -> vleugels, rit -> bloeiwegen -> Onderdak, aftiteling -> na_de_aftiteling, herinneringen) |
| `Z11FinaleWereld` | de kop bij het troonbalkon (anker land4, ademt, een oog per minuut), het katje op Knuffelkamp ('s avonds, rent weg, "...nog eentje?"), de troondeur |
| `client/Z11FinaleClient`, `Z11FinaleHud` | renderers, HUD-blok, grijs/rand, ondertitels, vleugelpaneel, wereldkaart met roze golf, aftiteling |
| `rijdier/VahoegjeGroei` | `eindvorm()` (A eigen zit, B Avondroze met eigen model), `avondroze(p)` (boek zone 11 op 100 %) |

Tools: `tools/features/z11finale/maak_bron.py` (eenmalig: modellen uit `renders-keizerrijk/_bron/wezens` via de kit; katje met rode Mika-oogjes), `tools/features/vadsrijk_zone11_finale.py` (assets, animaties, teksten; vervangt `vr_eco_vahoegje.*` van `vadsrijk_vahoegje_rijdier.py`, staat erna in FEATURES).

## Spiekregels
- `/guhs vadsrijk zones open 11`, opnieuw inloggen. `/guhs vadsrijk zone11finale start` (bouwt slot 0 bij de eerste keer, ~5 s) | `fase <1..4>` | `plat` | `geef` | `sla` | `klaar` | `reset` | `scene <vahoegje_groot|vleugels|bloeiwegen|aftiteling|na_de_aftiteling>` | `bouw <slot>` | `info`. Iedereen: `verlaat`, `optie <grijs|flits|steuntje>`, `opnieuw`.
- De kopie: slot 0 = (14152, 100, -13836) (x 15000 - 1024 + 176, z -13500 - 512 + 176). Balkon op y 200.
- `/guhs vadsrijk huisdier vahoegje keizer` blijft werken (VahoegjeGroei).

## Besloten zonder vraag
- De kopie wordt in Java uit vormen gebouwd (geen nbt): een kom is een formule; ~200k blokken per slot, eenmalig, een paar kolommen per tik.
- Wenteltrap om een toren in het noorden van de kom (balkon bovenop = troonbalkon), daarna een rechte helling; overal halve stapjes, leuning + barrier.
- De kop van de Keizer ligt aan de zuidrand van de bodem (de poten op de vloer), de rug is een ring van grauwe wol met roze ondertoon op de rand, de nek loopt de zuidwand af. De kranen staan aan de voet van de levende buizen op de vloer (de tuiten zitten 80 blokken hoger).
- Fasen op mechaniek: de balk wacht op 70 / 40 / 10 % tot de mechaniek klaar is (zoals SPELEN11: "dan springt hij erheen").
- Raken: zijn kop altijd voor 50 %, de liggende poot 150 %, na een spiegeltreffer 4 s 200 %, in de rust van de Lege Maag 100 %; in het zoeklicht x0,9.
- Geven = rechtermuisknop op de open poot met een lege hand of de pluiskoek; elk ander ding in je hand = "Je wapen helpt hier niet." De koek gaat uit je tas (verhaal-verzoek; niet bij herspelen).
- De Geefmandje-gaven in de Lege Maag zijn een teller van het gevecht (4), de mand van Vahoegje vult hem en roept `zone11_geefmand:vul` aan (null-veilig); het item zelf wordt niet gelezen.
- Toegankelijkheid: chatknoppen bij binnenkomst + `optie`-commando (er is geen algemeen menu); schermschudden wordt nergens gebruikt.
- De vleugelscene speelt in de wereld zodra hq18 actief is (of een minuut na de finale als er geen hq18 is), na Krabbel; zo vallen de meldingen `vahoegje`/`vleugels` op een actieve quest.
- `rit` meld ik zelf (gebied `zone11_laatste_tree` in na de vleugels, op Vahoegje of te voet; verhaal meldt hem ook op de plek), daarna meteen `bloeiwegen` en neerzetten bij `zone10_onderdak`. De vleugelteksten volgen de regel van rijden: vasteland = `Continent.op` (vleugels_vasteland), elders vleugels_eilanden; waar het niet mag een sprongetje met de vleugels en zacht zakken.
- Het katje op Knuffelkamp: een figuur voor iedereen met `zone11_klaar` of de aftiteling gezien; 's nachts (dagtijd 12500-23400) en tijdens `na_de_aftiteling`.
- Muziek: per fase `vr.geluid.baas.keizer[_oog|_maag|_pootje]` (stil tot leven ze maakt).

## Verzoeken
| aan | bestand | wat | waarom | stand |
|---|---|---|---|---|
| land4 | `PL/land4.json` | plek `zone11_keizer_kop` (kop bij het troonbalkon), optioneel `zone11_finale_terug` | zonder anker geen kop | `zone11_keizer_kop` geleverd (6413,212,-3751); `_terug` nog open (nu `zone11_troonbalkon`) |
| integrator (Knuffelkamp) | `wereld/WereldPlekken` | plek `zone11_katje` naast het kampvuur van Kok Knapperkorst (`kampvuur_kamp`), op de grond | nu: kampvuur -3, +2 op de hoogtekaart | open |
| verhaal | quests hq17/hq18 | hq17: raid_klaar, Krabbel, meld `finale_klaar` (mijn), Krabbel; hq18: `vahoegje`, `vleugels`, `rit`, `bloeiwegen` (mijn), Onderdak, Kok; acties `zone11_finale:start|vahoegje|vleugels|bloeiwegen`, `zone11_aftiteling` | handdruk | af (gemerged, test `handdrukHq17Hq18`) |
| verhaal | pluiskoek | uit de tas bij het geven | verhaal vroeg het | af: ik haal er een uit de tas (niet bij herspelen) |
| verhaal | `Z11Gids` | bladzijde Herinneringen: knop `zone11_finale:opnieuw` en `zone11_finale:scene:<id>`; bladzijde Vleugels mag `Z11FinaleScenes.vleugelStand` niet aanroepen (andere slice), maar dezelfde rekensom (Voltooiing per zone 1..11) | herspelen (S9) | open |
| wezens | `bazenboek/Bazenboek` | rij voor `vr_zone11_finale_keizer` (gebied `zone11_schaal`, soort finale) | Bazen-tab | open |
| leven | `sounds.json`, `GeluidPlan` | `vr.geluid.baas.keizer`, `keizer_oog`, `keizer_maag`, `keizer_pootje` (SPELEN11 9) | finale-muziek | af (gemerged, aangesloten) |
| integrator (kleding) | `kleding/Cosmetica` | hoed Precies Passend Kroontje (bron: `Z11FinaleData.klaar`) | SPELEN11 6.7 | open |
| rijden | `RijdierSoort.VAHOEGJE` | hitbox/zit passen bij het nieuwe model (3,3 hoog, zadel op 2,05; `VahoegjeGroei.ZIT_Y/ZIT_Z` via `Uiterlijk.eigenModel(VAHOEGJE, "")`) | het oude model was kleiner | open |

## Niet gezien door een mens
Alles: geen client gedraaid. Vooral bekijken: de kom (maat, licht, de rug op de rand), de wenteltrap (halve stapjes, leuning), de kop op schaal 5 en zijn rode ogen die gloeien, de buizen (blokketting) en de kranen, het Oog (blokken) en de spiegels, de warme plekjes, de roze vulling, het katje en Vahoegje (nieuw model, zit), het vleugelpaneel, de wereldkaart met de golf, de aftiteling. Balans (HP 15500 + 470 x lv, schaal 11) is niet gespeeld.
