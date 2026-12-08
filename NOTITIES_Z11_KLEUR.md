# Zone 11, slice kleur: "het grauw trekt weg" per speler + het grauwe Oog (branch 126-z11-kleur, van 3886d0b47)

## HERVATTEN
- **Klaar:** alle vier lagen (A tint, B decor, C npc-sets, E mist/filter), de golf, het Oog in alle zones + de Burcht in de verte, de bitset,
  `tint11.py`, de proef (`/guhs vadsrijk zone11kleur proef`), gametests `Z11Kleur` (5).
- **Bezig:** niets (wacht op de integrator: merge van `126-z11` zodra het contract er is, dan vlagnamen/plekken gelijk trekken, zie Verzoeken).
- **Volgende:** (na het contract) `Z11Kleur.BRON` laten wijzen naar `Z11WereldPlekken.plek("zone11_golf_<n>")` (of wat Z11_IDS noemt); poortvlaggen
  op de namen uit Z11_IDS; de verhaalslice roept `Z11Kleur.zetRing(p, n, true)` aan het begin van `grauw_weg_n`.
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z11Kleur`
  log `guhs_vw_tools/z11kleur/t1.log`: 6/6 groen (5 eigen + 1). compileJava schoon (c2.log).
- **Verzoeken:** zie onderaan.

## 1. Bestanden
| bestand | wat |
|---|---|
| `zone11/kleur/Z11Kleur.java` | de bitset (bits, versturen bij join/wijziging, 1x per seconde controle), de golf op de server (start, `vrijOp` per plek), `zetRing` / `zetPoort`, `BRON` (golfbegin per ring), `Client` (wat deze client weet; gewone code, zodat de tests het lezen) |
| `zone11/kleur/Z11KleurPayloads.java` | `vr_zone11_kleur_stand` (bits + proefdorp), `vr_zone11_kleur_golf` (ring, begin, afstand, bereik) |
| `zone11/kleur/Z11Golf.java` | de golf als pure wiskunde (server en client dezelfde straal): snel tot vlak voor de speler, langzaam over hem heen, dan naar de verre kant; 18 s |
| `zone11/kleur/Z11Ring.java` | ringen (zelfde formule als `vorm11.py`), poorten, `mengsel` (24-blokkenovergang over een muur), `nabij` (rand van de zone) |
| `zone11/kleur/Z11TintBlok.java` | de tintblokken (laag A); `ring` 1-5, `kleur` (verf 0-15, dak 0-7), `vorm` (bloem, gewas 0-3); niets tikt |
| `zone11/kleur/Z11Palet.java` | grauw en bevrijd palet per land en laag (puur) |
| `zone11/kleur/Z11DecorBlok.java` | `vr_zone11_decor[soort,ring,facing]` (laag B), onzichtbaar; `vrijVoor` / `zichtbaar` = het plan (puur) |
| `zone11/kleur/Z11NpcSets.java` | laag C: tag `zone11_set:<ring>:voor|na`, `magZien` (via `RingZichtMixin`), opnieuw kijken bij een vlag en tijdens de golf |
| `zone11/kleur/Z11OogMaat.java` | het Oog (maat per zone, glad over 200 blokken, knipper na de finale) en de Burcht in de verte (puur) |
| `zone11/kleur/Z11Proef.java` | het proefdorp |
| `zone11/kleur/Z11KleurRegistry.java` | blokken, blokentiteit, payloads, events, dev-opdracht |
| `zone11/kleur/Z11KleurGameTests.java` | `-Pgt=Z11Kleur`: tintPerVlag, decorPerKijker, npcSetPerKijker (twee spelers), bitsetSync, oogMaatPerZone |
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
- **De golf:** server zet de vlag (`zetRing`), stuurt eerst `Golf` en dan de `Stand`. Client: lijst van secties met tintblokken van die ring + afstand tot het begin; bij het front: herbouw (max 8 per frame), nog een keer als het front voorbij de sectie is. Bij login: alles meteen goed (geen golf). Terugval: optie uit, sluipen (overslaan), of < ~20 fps in de eerste 2 s.
- **B decor** (`soort`): poster (MAGER IS MOOI > kindertekening), buis_bloesem (hele buis > gebroken met bloesem), pomp (pompt > stil met bloemen, bloesemfonteintje), jaknikker (knikt binnen 64 > stil met bloempot), wiek (draait binnen 64 > stil, roze zeil), lampje (donker > aan met gloed), fontein (droog > water met bloesem), torenbaan (grijs > ringkleur), poortdeur_1..4 (dicht > zwaait open), vatting_1..4 (lege steen met zacht embleem > gouden ring, fel), bord (WELGENOEG. > Wie wil er nog?), schaal_vol (niets > roze vlak r 118), keizerrug (grauwe kam r 122-134 > weg), toeter (toetert soms > bloemen). Zichtbaar binnen 64; pomp/jaknikker/wiek/poorten/vatting/torenbaan/schaal 160; rug 400.
- **C npc-sets:** tag `zone11_set:<ring>:voor` / `:na`. Ook ops zien alleen hun eigen set (anders snap je in de testclient niets).
- **E:** mist dichterbij en ontkleurd in grauw land, lichter en warm in bevrijd land; grauwfilter = dunne grijze waas over het scherm (onder de HUD), uit te zetten. Het proefdorp telt als land I binnen 70 blokken.
- **Het Oog (WereldLucht):** grauw (`lucht_oog.png`) tot `keizer_verslagen`; maat per zone 11/13/16/20/26/60; in zone 11 vast laag in het noordoosten boven de Burcht, dag en nacht; na de finale het roze maantje (11, in zone 11 20 boven de Schaal), knippert 1x per nacht. Scènes met de starende maan: altijd grauw.
- **De Burcht in de verte:** silhouet aan de horizon (grauw / avondlicht) vanaf het hele continent ten westen van x 6550, van 250 tot 3400 blokken, zacht in- en uitvagend.

## 3. Proef in de testclient
1. `/guhs vadsrijk zone11kleur proef` (in een testwereld: maakt 69 x 69 x 17 leeg rond je).
2. `/guhs vadsrijk zone11kleur ring 1 vrij` (de golf vanaf de pomp; nog eens = opnieuw), `... ring 1 grauw`.
3. `/guhs vadsrijk zone11kleur poort 1 open|dicht`, `... golf <n>`, `... alles grauw`, `... stand`.
4. Het Oog: `... ring 5 vrij` (= keizer_verslagen, ook Vahoegje!) / `... ring 5 grauw`; ergens in het Vadsrijk 's nachts omhoog kijken.
5. Opties: Vadsrijk-menu > Instellingen > Grauwfilter / Kleurgolf.

## 4. tint11.py (voor de landbouwers)
Als laatste stap na het schrijven van de tegels:
```
python tools/vadsrijk/zone11/tint11.py                       # alle zone-11-tegels (tx 85..106, tz -63..-40)
python tools/vadsrijk/zone11/tint11.py --tegels 95_-50 96_-50 [--droog]
# of in Python: sys.path += [tools/vadsrijk/zone11]; import tint11; tint11.tint(tegels=[(95, -50)])
```
Alleen kolommen binnen de Keizer-omtrek (`VastelandVorm` KX/KZ) en niet in `bescherm11`'s masker (zone-10 bouw). Opnieuw draaien kan altijd.
Afspraken (bouw in de BEVRIJDE kleur, het wordt vanzelf grauw):
- `grass_block` > gras; `dirt/coarse_dirt/rooted_dirt/farmland/mud/podzol` (alleen waar zichtbaar) > aarde; alle `*_leaves` (geen azalea) > blad;
- bloemen > bloem (vorm 0 tulp roze: poppy/tulpen/torchflower; 1 madeliefje geel: dandelion/oxeye/bluet/sunflower; 2 bol wit: allium/lilac/peony; 3 klokjes blauw: lily_of_the_valley/blue_orchid/cornflower);
- gewassen > gewas (wheat 0, carrots 1, potatoes 2, beetroots 3) (tikken niet meer);
- `<kleur>_concrete` (niet light_gray/gray) > verf met die kleur (white 13, pink 0, red 1, yellow 2, blue 3, lime/green 4, purple 5, orange 6, light_blue 9, cyan 8, magenta 11, brown 12, black 14);
- daktrappen/-platen van brick 0 rood, cherry 1 roze, nether_brick/red_nether_brick 2 donkerrood, acacia 3 oranje, bamboo 4 geel, prismarine 5 blauw, mossy_cobblestone 6 groen, deepslate_tile 7 bruin > dak / dak_plaat;
- `light_gray_concrete` buiten de kom (r >= 121) > leiding (de Vadsleidingen van `bouw11.py`; de `gray_concrete`-banden blijven).
- Decor (laag B) zet de bouwer zelf: `guhs:vr_zone11_decor[soort=...,ring=...,facing=...]` (zie 2; voor poortdeur/vatting/torenbaan is `ring` het muurnummer).

## Besloten zonder vraag
- Bitset in een eigen payload (`vr_zone11_kleur_stand`) met de Littekens-bit erin; de oude `Littekens.Vlag` blijft (de client voedt `Littekens.ontvanger` ook uit de bitset), zodat zone 1 niets merkt. Kan later weg.
- Golfbegin voorlopig de poort van de ring (ring 5: midden van de Schaal); in het proefdorp de pomp. 18 s.
- Ring 5 = `keizer_verslagen` via `Vahoegje.keizer` (vlag of gezien `vahoegje:keizer`).
- Poortvlaggen voorlopig `zone11_poort<n>_open`.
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
| contract | Z11_IDS | vlagnamen bevestigen: `zone11_ring<n>_vrij`, `zone11_poort<n>_open`, `vleugels_eilanden`, `vleugels_vasteland`; plek-id's voor het golfbegin (`zone11_golf_<n>`?) | open |
| verhaal | - | aan het begin van `grauw_weg_n`: `Z11Kleur.zetRing(p, n, true)` (of de vlag + `Z11Kleur.stuur(p, false)`); de scène zelf (camera) is van verhaal; optioneel `Z11Kleur.BRON.put(n, (p, r) -> plek)` | open |
| finale | - | bij de finale `keizer_verslagen` zetten (Vahoegje doet dat al) en daarna `Z11Kleur.stuur(p, false)`: Oog roze, Schaal vol, rug weg, golf ring 5 | open |
| land1..4 | tegels | na het bouwen `tint11.py` draaien; decorblokken zelf zetten | open |
| wereldkaart/reiskaart | - | "gekleurd vlak per speler" (4.1 E) niet gedaan: leest `Z11Kleur.Client.vrij(n)` | open |
| geluid (leven) | - | muziek per land/vlag (4.1 E) niet gedaan: leest `Z11Kleur.Client.vrij(n)` | open |
