# Zone 8, slice wapen: het eigen wapenschild

Code: `feature/vadsrijk/zone8/wapen` (+ `client`), tekenscherm = `guhwinter/tekenen` met `Doel.WAPEN` (32 x 32). Generator: `tools/features/vadsrijk_z8wapen.py`
(los: `python tools/features/vadsrijk_z8wapen.py`). Test: `-Pgt=Z8Wapen,TekenenGameTests,Z8Contract`.

## Hoe het werkt
- Een wapen per account, in `guhs:vr_z8_wapens` (dus NIET in Guhwinters TekeningenData: een oudere modversie zou een 32 x 32 tekening weigeren en dan alle
  Sinterklaastekeningen kwijt zijn). Het account-UUID is het id; daarom hoeft er niets in `KledingPayloads.Uiterlijk`.
- Elke client krijgt bij het inloggen de lijst (wie heeft een wapen, welke versie, armschild aan, ridder sinds) en vraagt plaatjes een voor een op als ze
  getekend worden. 2 texturen per wapen (uitgeknipt 32 x 32 en kaap 256 x 128), hooguit 96 wapens = 192 texturen.
- Tekenen: quest-actie `z8_wapen:teken` (Verfje), later Garderobe (O) > Rug > "Je wapenschild: Teken". Begin = boterham. Vijf uitsnedes; de tekening zelf blijft heel.
- Te zien op: Wapenmantel (`kaap:wapen`), armschild (Garderobe aan/uit, alleen in het Vadsrijk, niet met iets in je andere hand), `wapen_*`-bones van elk
  GeckoLib-rijdier (eerste passagier), lanswimpel, blok `vr_z8_wapenvaandel`.
- Vaandels: poort = vlag `z8_hert|zwaan|beer`; zaal = zelf ophangen (klik of hurken eronder, per personage); rij van eer = alle accounts met wapen en minstens een
  ridderslag, op volgorde van ridderslag; `mol` = vlag `z8_mol_boven`.
- Trompetje: 20 foute aankondigingen; binnen 9 blokken van npc `z8_trompetje` (om de 5 min), en met trompetten bij een burchtpoort voor wie drie ordes heeft
  (een keer per bezoek, niet binnen 5 min).
- Geen verberg/meld/wis-systeem; alleen een klein OP-commando `z8wapen wis <naam>`.

## Spiekregels (dev-client)
1. `/guhs vadsrijk zones open 8`, opnieuw inloggen.
2. `/guhs vadsrijk z8wapen teken`: tekenen, vormen wisselen, opslaan. Daarna O (Garderobe) > Rug > Wapenmantel.
3. `/guhs vadsrijk z8wapen ridder hert` (zwaan, beer), `hang hert`, `los`, `roep`, `lijst`, `wis <naam>`.
4. `/guhs vadsrijk z8wapen zet`: zet de vaandels op alle plekken van Z8WereldPlekken (als de kaart ze nog niet heeft); of zet het blok in creative
   (`/give @s guhs:vr_z8_wapenvaandel`, hurk-klik = volgende soort).

## Met ogen te keuren (niet zonder client te bewijzen)
Plek en stand van armschild en lanswimpel, plaatje op de mantel, doek van het vaandel (wapperen, afstand tot de muur), figuren in het tekenscherm bij GUI 2/3/4.

## Gevonden en meegenomen
`Garderobe.poort(p)`: wie Het Piep Paradijs had gevonden zag alle kledingstukken van elke zone (poort 90), dus ook de Wapenmantel terwijl zone 8 dicht is. Nu
`VERBORGEN + open zone`.
