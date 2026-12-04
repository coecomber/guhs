# Zone 10 De Holle Berg, slice z10-steentjes (125-z10-steentjes): Vindbaar

Aanleiding: "de gelukssteentjes zijn zo te zien alleen nog particles? Graag echt een object/block voor maken." Regels: `guhs1100-avontuur/VINDBAAR.md`.
Ik werk voor de verhaal-slice (`zone10/verhaal/**`, `tools/features/vadsrijk_zone10_verhaal.py` + `zone10_verhaal/`) en `vondsten/zone10.json`.

## Wat nu een echt voorwerp is (per speler, client-only, gloed + zwevend teken, rechtsklik)
- **De 21 Gelukssteentjes**: een gekerfd kiezeltje van de steen van zijn hal (graniet, prismarien, tuf, deepslate, calciet, andesiet, basalt: dezelfde
  stenen als de nisjes van de decor-slice), elk met zijn eigen gezichtje uit VERHAAL10 7 bovenop. #11 klein en rond met grote ogen en twee piepkleine oortjes,
  #17 plat en breed met een grote duimafdruk, #10-12 bleker (oud, bijna glad). Zonder quest: binnen 24 blokken ligt hij er met gloed en teken
  (`Vondsten.altijd`, doel `zone10:steentje`); met `zone10_ga3_gelukswand` zijn ze het doel (`zone10:gelukswand`, vanaf 72 blokken, teken vanaf 32): de
  tracker gaat naar het dichtstbijzijnde steentje ("Volgende: het Keukentje", "Nog: ..."), en naar De Gelukswand zodra je er een draagt dat nog niet ligt
  (rechtsklik op de wand = de vraag om terug te leggen). Het oude glinsteren + oprapen door erheen te lopen is weg.
- **Vondsten van quests** (waren `vanzelf`, maar zone 10 had geen loper: ze werden in het spel NOOIT gevonden, alleen in de tests): plukjes wol (on3),
  de kerfstenen van opa (hq04, 3 tekens: schaaltje/kroontje/pijl; #1 hangt op de noordkant van de rots), kleitabletten (vr1), boorgaten op de wand (kk3),
  glimzwammen (on2, rq_glimrups), steenwortels (on2), glimvissen die boven de steigertjes springen (gl1), zingend erts (di2: het echte amethist in de wand
  krijgt het teken), drakennesten (ga1: het echte nest). Allemaal rechtsklik.
- **Grauwe brieven** (ga2): zolang ga2 loopt een envelop die je aanklikt, tracker naar de dichtstbijzijnde; zonder ga2 blijven het geheimen (oud: erheen lopen).
- **Flapoor** (on3, de grijze knuffel `guhs:knuffel_asguh`) en de **glimmende kiezels** (gl3): aanklikken in plaats van erheen lopen.
- Modellen: `guhs:vr_zone10_vd_<id>` (`Z10Vindbaar.MODELLEN`, geregistreerd in `Z10VerhaalRegistry`, nooit aan een speler gegeven), getekend door
  `tools/features/zone10_verhaal/vindbaar10.py` (textures `textures/item/vadsrijk/vondst/zone10_*.png`).

## Voor de decor-slice (De Gelukswand, een steentje in elk nisje)
- `Z10Vindbaar.steentje(n)` = `guhs:vr_zone10_vd_steentje_<n>`: item + blokmodel van steentje n. Model: 8x3x7 px (n=17: 10x2x8, n=11: 6x3x6 + oortjes), gezicht op
  de bovenkant, onderkant op y 0 van het model; `display.ground` = translation [0,2,0], scale 0.5 (VondstClient tekent "ground" 2x: dan ligt de onderkant op
  de plek). Tekenen in een nis: `ItemStack(BuiltInRegistries.ITEM.getValue(Z10Vindbaar.steentje(n)))` met de item-renderer (FIXED of GROUND), of de quads van
  het model; de hal-kleur is dezelfde als jullie `STEEN[]`.

## Audit van de 43 quests (Vindbaar)
Alles wat te vinden of op een plek te doen is, heeft nu een teken + tip ("Hier: ..." of "Rechtsklik: ..."); doelen met meer plekken gaan naar de
dichtstbijzijnde die je mist met een echte plaatsnaam per plek. Praten (NPC heeft "?"), kampvuren, wezens (VondstWezens, spawnplekken van de wezens-slice) en
hele gebieden hebben geen eigen teken nodig (gecontroleerd in `Z10VindbaarGameTests.elkeVondstHeeftVoorwerpTipEnPlek`).
- **Echte fouten gevonden op de geschreven tegels:**
  - rq_rotsbok: de 4 bokken hingen 7 tot 16 blokken boven elke vloer (de meld wil je binnen 5 omhoog/omlaag: nooit te halen, softlock). Nu richels 4 boven de
    beloopbare oostflank (`PL/verhaal.json`: bok_1 5723 94 -2989, bok_2 5719 94 -3000, bok_3 5728 94 -2969, bok_4 5704 94 -2977; gezocht met een loopgraaf
    vanaf Steil). Tekst: "ga eronder staan".
  - di4: `zone10_koor_plek` (hal3) hing over de rand van terras 82 (vloer 12 lager); nu 5204 82 -2942 naast het koor. (Telde wel, binnen 5 van de rand.)
  - De vondsten van zone 10 waren `vanzelf` zonder loper (zie boven): on2, on3, gl1, di2, vr1, kk3, ga1, hq04, rq_glimrups waren niet te halen in het spel.
- **Teksten herschreven** (wat, welke handeling, waar): hq03 wissel (terrassen per kar), hq04 tekens (geen "witte glinsters"), hq05 sokkels, hq06 boortorens,
  on2 zwammen/wortels, on3 wol + Flapoor (het nest ligt onderaan de galerij, niet in het plafond), gl1 glimvissen, gl2 sporenpotjes, gl3 kiezels (onder de
  steiger, smokkelkade, waterval), rq_mijnlorre smeren, di2 erts, di3 lunch (terras 70, 58, 46), di6 kisten, vr1 tabletten, kk3 boorgaten, rq_rotsbok, ga1
  nesten (op De Platte Top, niet op de flank), ga2 brieven, ga3 steentjes.
- **Nieuw getekend / gevolgd:** on4 sokken (tracker naar de dichtstbijzijnde die nog geen sokken heeft, Nogsteeds pas als hij wakker is), vr2 poorten (de
  volgende poort), en een teken + tip op elk doel dat een klik op een persoon is (wachtwoord, raadsel, soep, pakje, sok, Kaarsvet) en op de vier spellen.

## Niet gedaan / onzeker
- Plaatsnamen zijn gekozen uit de dichtstbijzijnde benoemde ankers en de hal-teksten; niet in de client gezien.
- Boorgaten 1-5, 7, 8 hangen op de wand die de tegels naast de plek tonen; boorgat 6 heeft geen wand ernaast (draait nu los op zijn plek).
- Opa's tekens 2 en 3 staan als rechtopstaand steentje op de vloer (geen rotswand direct naast de plek).
- `stand: "ligt"` = precies op de plek, liggend, niet draaiend: de kern kent het woord niet, maar doet precies dat voor elke andere stand dan grond/muur/zweef/water.
