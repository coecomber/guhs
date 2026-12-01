# Zone 8, slice raid: De Rijdende Burcht (branch 120-z8-raid)

Aanbevolen lv 80, geen minimum, 1-10 spelers, solo kan. Vier delen in zes haltes (elke halte = checkpoint).

| Halte | Deel | Wat | Klaar als |
|---|---|---|---|
| 1 | 1 De achtervolging | leenpaarden naast de burcht, rennend decor; het wiel met gele verf is los; hooi en kramen (springen), kaaskogels; balk "weg naar het veld" | genoeg wielen eraf (solo 4, 2-3 = 6, 4+ = 8), dan naar zwaan / kabel / Bram rijden |
| 2 | 2 Machinekamer | loopbanden: hendel = 8 tellen Wandelen; alle banden tegelijk; stoom, duwbanden, knechten; Nummer Elf zet de eerste (vlag `z8_elf`) | 3 rondes |
| 3 | 2 Kanonnenzaal | naast een kaaskanon staan = omdraaien; stinkkazen, "de rijpste", knechten; salvo op het karton | alle kanonnen om |
| 4 | 2 Medaillefabriek | tussenbaas De Grote Stempel (Nog Eentje: knuffel, solo bukken; Voor Iedereen = onderbreken) | verslagen |
| 5 | 3 Sergeant Streng | brulgolf (springen), rij ridders (knabbel aanbieden), exercitie; fase 3 zacht | verslagen |
| 6 | 4 Brie's Grote Bluf | aankondiging 2,6 s: friemelt = bluf (blijven staan), stil = echt; medailles = Trots; fase 3 alleen eerlijk | verslagen |

## Waar
- Plek: midden (-12000, 100, -12000). **Een bouwwerk**: de rijdende Etagetaart zelf, buiten (achtervolging) en binnen (dekken). Sjabloon `data/guhs/structure/vadsrijk/zone8/raid/burcht_<i>_<j>.nbt`
  (24 stukken, 533 kB), generator `tools/vadsrijk/zone8/raid/burcht_rijdend.py` (gebruikt `tools/vadsrijk/zone8/kit` + `burcht_das.py` van burchten-zuid; staat die nog niet in de boom, dan pakt hij `../guhs_vw_z8_burchtz`).
  Wordt een stuk per 5 ticks geplaatst zodra iemand binnen 200 blokken van De Opstelplaats komt (of `z8raid bouw`).
- Ingang: hoefijzer = plek `z8_opstelplaats` (straal 3,4), geen eigen deur. Uitgang: lichtzuil na de clear, `[Uit de raid stappen]` in de chat, `/guhs vadsrijk z8raid verlaat`.
- Modellen: `tools/vadsrijk/zone8/raid/modellen.py` -> `modellen/` (uit renders-ridders/wezens/_bron), assets + teksten: `tools/features/vadsrijk_z8raid.py`.

## Commando's (`/guhs vadsrijk z8raid ...`)
`verlaat` (iedereen) | `bouw` | `tp start|1..6` | `start <n>` (nepguhs) | `halte <1..6>` | `baas <4..6>` | `mech <wat>` | `fase <2|3>` | `elf` | `wipe` | `klaar` | `stop` | `open [dicht]` | `scenes` | `loot [baas|zeldzaam]` | `items` | `info`
- `mech`: wiel; Stempel: klang, medaille; Streng: brul, rij; Brie: kanonnen, draak, vloer, onzichtbaar, wapen, overgave, bluf, eerlijk, pop.

## Vaste afspraken
- Toegang: vlag `zone8_klaar` of actie `z8_raid:open`; nooit een level. `extra("z8raid")`: clear, clears, fase (1-4), scenes (boolean: nog te spelen).
- Na de eerste clear: een aanroep `z8_scene:medaille+brief+knabbel+troonzaal8` (beweging), na 6 s, ook na uitloggen.
- Muziek: geleend van de Wijstoren (`Z8RaidMuziek.GELEEND` leegmaken als slice leven `vr.z8raid.muziek.*` levert).
- Lijnrijder: raid gebruikt `RaidRit` (zelfde drie methodes) met een eigen paard: vrij rond de burcht rijden, niet vooruit geduwd. Het paard van rijden past hier niet (dat rijdt vanzelf).
- Wachtkamer = De Opstelplaats zelf (rij, plek in de rij in beeld).

## Niet gezien door een mens
Alles: geen client gedraaid. Vooral bekijken: draairichting van de wielen, rennend decor (vloeiend?), zithoogte op het paard, friemel- en staartanimatie van Brie, licht in de dekken.

## Na de merge
- Draai `-Pgt=Z8RaidGameTests,Z8Contract,BazenboekGameTests,VadsrijkZ7RaidGameTests`: de laatste drie reparaties + de nieuwe test `burchtSjablonen` zijn alleen los gecompileerd (javac), nog niet gedraaid (geen gradle-slot, 2,5 uur gewacht).
- `RaidRit` naar `Lijnrijder` (120-z8-rijden): niet klein. Lijnrijder rijdt vanzelf vooruit langs een lijn; hier sta je stil ten opzichte van de burcht en rijd je vrij rond (heen, terug, om de burcht heen). Voorstel: zo laten. Wel klein: het uiterlijk van het eigen Ridderpaard op `Raidpaard`.
- `Z8RaidBaas.hogeZone()` staat aan; de HP van raidbazen loopt via `VadsrijkBaas.levenFactor` (baasZone 8 = x5), zoals zone 6 en 7.
