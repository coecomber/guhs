# Zone 11, slice kleur: "het grauw trekt weg" per speler + het grauwe Oog (branch 126-z11-kleur, van 3886d0b47)

## HERVATTEN
- **Klaar:** alle vier lagen (A tint, B decor, C npc-sets, E mist/filter), de golf, het Oog in alle zones + de Burcht in de verte, de bitset,
  `tint11.py`, de proef (`/guhs vadsrijk zone11kleur proef`), gametests `Z11Kleur` (5: tintPerVlag, decorPerKijker, npcSetPerKijker, bitsUitZ11Stand, oogMaatPerZone).
- **Merge 126-z11 (26bcbb906) gedaan** en gelijkgetrokken: ALLE vlaggen komen uit `Z11Stand` (Z11Ids-namen: `zone11_ring<n>_vrij`, `zone11_poort<n>`,
  `keizer_verslagen`, `zone11_schaal_vol`, `vleugels_*`). Geen eigen vlag-sync meer: de client leest `Z11Stand.Client` (BIJ = de golf op het omslaan),
  de server `Z11Stand.van` + `Z11Stand.BIJ_VLAG`. Het enige eigen pakketje is dev: `vr_zone11_kleur_proef` (midden van het proefdorp). Littekens houdt
  zijn eigen `Littekens.Vlag` (niet meer in mijn bits).
- Golfbegin = contractplekken `zone11_dorpspomp_stilleveen`, `zone11_pomp_zuid`, `zone11_omroeptoren`, `zone11_kazerne`, `zone11_schaal`
  (`Z11Kleur.BRON`), anders de poort.
- **tint11 (verzoek land):** alleen de plankolommen (`mine`) en de ring van het plan; zie 4.
- **Vervolg (merge 126-z11 5699d87d2):** poortdeur_n / vatting_n draaien naar de echte poorthoek (`Z11DecorBlok.poortYaw`, uit
  `Z11Ring.POORT_HOEK` = land.json `poorten.hoek`; de `facing` van het blok telt niet meer voor die soorten: niets hoeft opnieuw geplaatst);
  vatting op de maat van land.json (straal 7,6 / 8,1, kern 6,6 / 7,0); WELGENOEG (na_2) en de offerschalen per kijker zonder eigen blok
  (`client/Z11Ankers`, op de ankers `zone11_bord` en `zone11_offerschaal_<n>`); decorsoort `moestuin`; golf ring II vanaf `zone11_hoofdkraan`;
  de reiskaart per speler (`client/Z11Kaart`, een regel in ReiskaartScherm).
- **Laatste ronde (merge 126-z11 398709fb6, VERHAAL11 9.5):** het Keizerbeeld (sjaal na ring III, na de finale twee sjaals + krijtkroontje;
  `Z11Ankers` op `zone11_beeld_keizer`, beeld = anker - 8 z); Knus' vierde sok in elke ring (ring I aan de vatting van poort 1, ring II aan de
  jaknikker het dichtst bij `zone11_hoofdkraan`, ring III aan de grote toeter van Halloumi `zone11_grote_toeter`, ring IV over het duimzegel van
  De Duimpoort) en na de finale op het Oog (WereldLucht, `lucht_sok.png`); De Grauwe Einder nu ook in de Keizerrijk-lucht (oostelijke horizon),
  vanaf het troonbalkon (`zone11_troonbalkon`, 50-90 blokken) na de eigen finale weg, met stukjes land die heel ver omhoog vallen.
- **Bezig:** niets.
- **Volgende:** alleen op verzoek van de integrator.
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z11Kleur,Z11Contract`
  log `guhs_vw_tools/z11kleur/t4.log` (na merge 398709fb6 + laatste ronde): 12/12 groen (Z11Kleur 5 + Z11Contract). compileJava schoon (c3.log).
- **Verzoeken:** zie onderaan.

## 1. Bestanden
| bestand | wat |
|---|---|
| `zone11/kleur/Z11Kleur.java` | bits uit `Z11Stand` (eigen indeling, geen eigen sync), omslag-controle (haak `Z11Stand.BIJ_VLAG` + 1x per seconde), de golf op de server (start, `vrijOp` per plek), `zetRing` / `zetPoort` (via `Z11Stand.zet`), `BRON` (golfbegin per ring = contractplekken), `Client` (wat deze client weet) |
| `zone11/kleur/Z11KleurPayloads.java` | alleen `vr_zone11_kleur_proef` (dev: midden van het proefdorp) |
| `zone11/kleur/Z11Golf.java` | de golf als pure wiskunde (server en client dezelfde straal): snel tot vlak voor de speler, langzaam over hem heen, dan naar de verre kant; 18 s |
| `zone11/kleur/Z11Ring.java` | ringen (zelfde formule als `vorm11.py`), poorten, `mengsel` (24-blokkenovergang over een muur), `nabij` (rand van de zone) |
| `zone11/kleur/Z11TintBlok.java` | de tintblokken (laag A); `ring` 1-5, `kleur` (verf 0-15, dak 0-7), `vorm` (bloem, gewas 0-3); niets tikt |
| `zone11/kleur/Z11Palet.java` | grauw en bevrijd palet per land en laag (puur) |
| `zone11/kleur/Z11DecorBlok.java` | `vr_zone11_decor[soort,ring,facing]` (laag B), onzichtbaar; `vrijVoor` / `zichtbaar` = het plan (puur) |
| `zone11/kleur/Z11NpcSets.java` | laag C: tag `zone11_set:<ring>:voor|na`, `magZien` (via `RingZichtMixin`), opnieuw kijken bij een vlag en tijdens de golf |
| `zone11/kleur/Z11OogMaat.java` | het Oog (maat per zone, glad over 200 blokken, knipper na de finale) en de Burcht in de verte (puur) |
| `zone11/kleur/Z11Proef.java` | het proefdorp |
| `zone11/kleur/Z11KleurRegistry.java` | blokken, blokentiteit, payloads, events, dev-opdracht |
| `zone11/kleur/Z11KleurGameTests.java` | `-Pgt=Z11Kleur`: tintPerVlag, decorPerKijker, npcSetPerKijker (twee spelers), bitsUitZ11Stand, oogMaatPerZone |
| `zone11/kleur/client/Z11KleurClient.java` | init (tints, renderer, gui-lagen, config, events) |
| `client/Z11Tinten.java` | de tintbronnen per laag (lezen `Client.vrijOp` + `Z11Palet`) |
| `client/Z11GolfClient.java` | de golf: secties met tintblokken van die ring herbouwen achter het front (max 8 per frame), roze strook bij de camera, terugval (witte flits + "De vads komt terug...") |
| `client/Z11DecorRenderer.java`, `client/Z11DecorClient.java` | laag B tekenen; geluid/deeltjes dichtbij; poortdeuren zwaaien open (3 s) |
| `client/Z11Sfeer.java` | laag E: grauwe mist + licht grauwfilter per land, warm na bevrijden, overgang 24 blokken |
| `client/Z11KleurConfig.java` | opties `keizerrijkFilter`, `keizerrijkGolf` (ook in het menu, tab Instellingen) |
| `wereld/client/WereldLucht.java` | (gedeeld, mijn deel gemarkeerd `z11-kleur`) het Oog i.p.v. het roze maantje, de Burcht in de verte, de starende maan in scènes blijft grauw |
| `tools/features/vadsrijk_zone11_kleur.py` | TF-module: blockstates, modellen, texturen (blok, decor, lucht), teksten. Los draaien: `PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone11_kleur.py` |
| `tools/vadsrijk/zone11/tint11.py` | de omzetter voor de landbouwers (zie 4) |

## 2. Wat er per speler verandert
- **A tint:** gras (gras 0, aarde 1, bloemspikkels 2), aarde, blad (kale bleke takken 0, blad 1, bloesem 2), bloem (steel 0, kroonblaadjes 1: grijze knopjes > roze/geel/wit/blauw), gewas (stengels 0, aren/koppen 1), verf (pleister in de eigen kleur), dak + dakplaat, leiding (metaal 0, bloesem 1). Overlaag = een tweede vlak met eigen tintindex; grauw krijgt die tint alfa 0 en wordt dus weggeknipt (cutout). Kost: alleen een herbouw van de secties met die ring, nooit per frame.
- **De golf:** verhaal zet de vlag met `Z11Stand.zet` (actie `zone11_golf:<n>`); de client ziet het omslaan in `Z11Stand.Client.BIJ` en rekent de golf zelf uit (zelfde `Z11Kleur.golfVoor` als de server). Client: lijst van secties met tintblokken van die ring + afstand tot het begin; bij het front: herbouw (max 8 per frame), nog een keer als het front voorbij de sectie is. Bij login: alles meteen goed (geen golf). Terugval: optie uit, sluipen (overslaan), of < ~20 fps in de eerste 2 s.
- **B decor** (`soort`): poster (MAGER IS MOOI > kindertekening), buis_bloesem (hele buis > gebroken met bloesem), pomp (pompt > stil met bloemen, bloesemfonteintje), jaknikker (knikt binnen 64 > stil met bloempot), wiek (draait binnen 64 > stil, roze zeil), lampje (donker > aan met gloed), fontein (droog > water met bloesem), torenbaan (grijs > ringkleur), poortdeur_1..4 (dicht > zwaait open), vatting_1..4 (lege steen met zacht embleem > gouden ring, fel), bord (WELGENOEG. > Wie wil er nog?), schaal_vol (niets > roze vlak r 118, op `zone11_schaal_vol`), keizerrug (grauwe kam r 122-134 > weg), toeter (toetert soms > bloemen), moestuin (niets > gewassen op elk kaal bed + wat water in de plankpaden, op schakelaar `zone11_moestuin_<ring>`; ring = tuinnummer). Zichtbaar binnen 64; pomp/jaknikker/wiek/poorten/vatting/torenbaan/schaal 160; rug 400.
- **C npc-sets:** tag `zone11_set:<ring>:voor` / `:na`. Ook ops zien alleen hun eigen set (anders snap je in de testclient niets).
- **E:** mist dichterbij en ontkleurd in grauw land, lichter en warm in bevrijd land; grauwfilter = dunne grijze waas over het scherm (onder de HUD), uit te zetten. Het proefdorp telt als land I binnen 70 blokken.
- **Het Oog (WereldLucht):** grauw (`lucht_oog.png`) tot `keizer_verslagen`; maat per zone 11/13/16/20/26/60; in zone 11 vast laag in het noordoosten boven de Burcht, dag en nacht; na de finale het roze maantje (11, in zone 11 20 boven de Schaal), knippert 1x per nacht. Scènes met de starende maan: altijd grauw.
- **Zonder eigen blok (`client/Z11Ankers`):** na_2: zodra `zone11_welgenoeg` aan is hangt een geverfde plank WEL over het NOOIT-bordje bij
  `zone11_bord` (het bordje wordt op zijn tekst gevonden); offerschalen: een gave in de schaal op schakelaar `zone11_offerschaal_<n>`, na ring IV
  loopt elke schaal over van bloemen.
- **Reiskaart** (de getekende kaart van het hele continent; een aparte wereldkaart bestaat in de code niet): elk niet bevrijd land van het
  Keizerrijk onder een grauwe waas, bevrijd groen met een roze gloed (de Burcht roze na de finale).
- **De Burcht in de verte:** silhouet aan de horizon (grauw / avondlicht) vanaf het hele continent ten westen van x 6550, van 250 tot 3400 blokken, zacht in- en uitvagend.

## 3. Proef in de testclient
1. `/guhs vadsrijk zone11kleur proef` (in een testwereld: maakt 69 x 69 x 17 leeg rond je).
2. `/guhs vadsrijk zone11kleur ring 1 vrij` (de golf vanaf de pomp; nog eens = opnieuw), `... ring 1 grauw`.
3. `/guhs vadsrijk zone11kleur poort 1 open|dicht`, `... golf <n>`, `... alles grauw`, `... stand`.
4. Het Oog: `... ring 5 vrij` (= keizer_verslagen, ook Vahoegje!) / `... ring 5 grauw`; ergens in het Vadsrijk 's nachts omhoog kijken. De volle Schaal: `... schaal vol|leeg` (`zone11_schaal_vol`).
5. Opties: Vadsrijk-menu > Instellingen > Grauwfilter / Kleurgolf.

## 4. tint11.py (voor de landbouwers)
Als laatste stap na het schrijven van de tegels:
```
python tools/vadsrijk/zone11/tint11.py                       # alle zone-11-tegels (tx 85..106, tz -63..-40)
python tools/vadsrijk/zone11/tint11.py --tegels 95_-50 96_-50 [--droog]
# of in Python: sys.path += [tools/vadsrijk/zone11]; import tint11; tint11.tint(tegels=[(95, -50)])
```
Alleen zone 11's EIGEN kolommen: het landplan `plan11.laad()` (`tools/vadsrijk/_cache/z11_plan.npz`, `mine`; zonder plan schrijft hij niets),
ring = de ring van het plan (= `vorm11.ring_van`: muren met wiebel, 5 = r <= 156 of de troonburcht). Opnieuw draaien kan altijd.
Controle 2026-12-08 op de gemergde tegels (126-z11 45fcfc828, kopie): 40 499 blokken in 30 133 kolommen, 0 kolommen buiten zone 11;
tweede keer 0 blokken. (De extra kolommen t.o.v. de eerste versie liggen in het westen, x 5440..6081: die vielen buiten de oude KX/KZ.)
Afspraken (bouw in de BEVRIJDE kleur, het wordt vanzelf grauw):
- `grass_block` > gras; `dirt/coarse_dirt/rooted_dirt/farmland/mud/podzol` (alleen waar zichtbaar) > aarde; alle `*_leaves` (geen azalea) > blad;
- bloemen > bloem (vorm 0 tulp roze: poppy/tulpen/torchflower; 1 madeliefje geel: dandelion/oxeye/bluet/sunflower; 2 bol wit: allium/lilac/peony; 3 klokjes blauw: lily_of_the_valley/blue_orchid/cornflower);
- gewassen > gewas (wheat 0, carrots 1, potatoes 2, beetroots 3) (tikken niet meer);
- `<kleur>_concrete` (niet light_gray/gray) > verf met die kleur (white 13, pink 0, red 1, yellow 2, blue 3, lime/green 4, purple 5, orange 6, light_blue 9, cyan 8, magenta 11, brown 12, black 14);
- daktrappen/-platen van brick 0 rood, cherry 1 roze, nether_brick/red_nether_brick 2 donkerrood, acacia 3 oranje, bamboo 4 geel, prismarine 5 blauw, mossy_cobblestone 6 groen, deepslate_tile 7 bruin > dak / dak_plaat;
- `light_gray_concrete` buiten de kom (r >= 121) > leiding (de Vadsleidingen van `bouw11.py`; de `gray_concrete`-banden blijven).
- Decor (laag B) zet de bouwer zelf: `guhs:vr_zone11_decor[soort=...,ring=...,facing=...]` (zie 2; voor poortdeur/vatting/torenbaan is `ring` het muurnummer).

## Besloten zonder vraag
- (na de merge) Eén bron: `Z11Stand`; mijn eerdere eigen bitset-sync is weg (Littekens/vleugels zitten al elders). Golfbegin: de contractplekken; proefdorp: de pomp. 18 s.
- Ring 5 (Burcht-tint, rug weg, Oog roze) = `keizer_verslagen`; de volle Schaal (decor) = `zone11_schaal_vol`.
- Een omslag in de eerste 2 s na inloggen is geen golf (dan alles meteen).
- Dak = trap (+ dakplaat) met eigen `kleur` 0-7; verf `kleur` 0-15.
- Grauwfilter = dunne grijze waas (geen post-shader: de code heeft geen post-chain), aan/uit in Instellingen; kleurgolf aan/uit (uit = flits).
- npc-sets gelden ook voor ops in creative.
- Dag-index voor het knipperen = speltijd / 24000.

## Verzoeken
| aan | bestand | wat | stand |
|---|---|---|---|
| integrator | `VadsrijkFeature`, `VadsrijkClient` | één regel register/payloads/init (staat erin, `z11-kleur VERZOEK`) | in branch |
| integrator | `mixin/RingZichtMixin` | één regel: `Z11NpcSets.magZien` (staat erin) | in branch |
| integrator | `menu/client/InstellingenPaneel` | twee AanUit-regels (Grauwfilter, Kleurgolf) (staat erin) | in branch |
| integrator | `tools/features/__init__.py` | `vadsrijk_zone11_kleur` in FEATURES (staat erin, achteraan; het zone-11-contract moet als laatste) | in branch |
| contract | Z11Stand | lees ringen/keizer uit Z11Stand (contract-verzoek): gedaan, geen dubbele sync | klaar |
| verhaal | - | aan het begin van `grauw_weg_n`: `Z11Stand.zet(p, Z11Ids.ringVrij(n), true)` (actie `zone11_golf:<n>`); kleur tekent de golf vanzelf | open |
| finale | - | `keizer_verslagen` en `zone11_schaal_vol` met `Z11Stand.zet`: Oog roze, rug weg, golf ring 5, Schaal vol | open |
| land1..4 | tegels | na het bouwen `tint11.py` draaien; decorblokken zelf zetten | open |
| integrator | `npc/client/ReiskaartScherm` | een regel `Z11Kaart.teken(g, sx(0), sy(0))` na de mist (`z11-kleur VERZOEK`, staat erin) | in branch |
| land2 | `land2.py` moestuin() | zet `guhs:vr_zone11_decor[facing=south,ring=<n>,soort=moestuin]` op het anker `zone11_moestuin_<n>` (midden, op bedhoogte + 1 = Y) | open |
| land1/land2/land4 | poortdeur/vatting | niets: de hoek komt nu uit de poortgegevens, `facing` mag blijven wat het is | klaar |
| geluid (leven) | - | muziek per land/vlag (4.1 E) niet gedaan: leest `Z11Kleur.Client.vrij(n)` | open |
