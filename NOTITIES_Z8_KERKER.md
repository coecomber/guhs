# Zone 8, slice "bazen en kerker" (branch 120-z8-kerker)

Veldbazen De Roestige Reus en De draak met heimwee (Gloei), kerker De Kroonruïne met De Deurwachters, De Kruimelwacht en Het Lege Harnas.

## Waar staat wat
| Deel | Bestand |
|---|---|
| Basis van de bazen (slapen, mechaniek-objecten, melding) | `zone8/bazen/Z8Baas.java` |
| Veldbazen | `zone8/bazen/RoestigeReus.java`, `DraakHeimwee.java`, plekken `Z8BazenPlekken` |
| Logeerschaap per speler, zitplek | `NachtSchaap.java`, `Z8Zit.java` |
| Buit (ook van de kerker), effecten | `Z8BazenLoot.java`, `Z8BazenEffecten.java` |
| Kerker (poort, deuren, lift, stoelen, wezens) | `zone8/kerker/Kroonruine.java`, toegang `Z8KerkerToegang`, plekken `Z8KerkerPlekken`, sjabloon `KroonBouw` |
| Kerkerbazen | `zone8/kerker/baas/*` |
| Kamers bouwen | `tools/vadsrijk/zone8/kroonkerker.py` (`keur`, `foto MAP`, `sjabloon`) |
| Modellen uit de concepten | `tools/vadsrijk/zone8/bazenmodellen.py` (schrijft geo + textuur in de resources) |
| Animaties, iconen, teksten | `tools/features/vadsrijk_z8kerker.py` |
| Tests | `Z8BazenGameTests`, `Z8KerkerGameTests` |

## Regels die je moet weten
- **Slapende bazen:** Reus en Harnas hebben geen balk, geen muziek en nemen geen schade tot iemand ze wakker maakt (Reus: op zijn teen zitten; Harnas: rechtsklik).
  Een robot of commando roept dus eerst `maakWakker(p)`.
- **Nooit opgeslagen:** een baas die uitlaadt is weg, de arena maakt een verse. De opgevrolijkte Reus zit tot de arena hem terug wil (20 min) en komt ook terug na uitladen.
- **Niets kan vastlopen:** gewrichten komen na 4 gemiste kansen los, een schaap loopt na een minuut zelf naar huis, de Deurwachters geven het na 30 s op, het Harnas vindt zichzelf na 3 keer.
- **Deuren:** drie rijen in `Z8Deuren`. Poort per speler (klik). De twee NA U-deuren staan open zolang hun baas opgevrolijkt is; wie hem het laatste uur
  versloeg klikt erdoor, van achteren mag iedereen altijd terug, en een deur gaat nooit dicht op iemand.
- **Bouw:** normaal in de tegels (`kroonkerker.bouw(W)` na `ruine.bouw(W)`); ontbreekt het merkblok (5270,46,-312) dan zet het spel dezelfde blokken uit het sjabloon.
  Verander je `kroonkerker.py`, draai dan ook `sjabloon`.

## Spiekregels
- `/guhs vadsrijk z8bazen naar reus|draak`, `reset`, `zet reus|draak` (los, hier), `wakker`, `smeer`, `fase`, `blij`, `schaap aan|uit`, `info`
- `/guhs vadsrijk z8kerker naar <wachtkamer|trap|zaal_a|zaal_b|wachtrij|hal|tafel|lift|ruine>`, `baas <deurwachters|kruimels|harnas>`, `mechaniek`, `fase`, `blij`,
  `deur <id> open|dicht`, `open`, `dicht`, `vergeet`, `bouw`, `info`
- Reus: `/tp 5140 90 -758`. Gloei: `/tp 5236 80 -714`. Kerker: ruïne 5330 68 -278, trap omlaag, wachtkamer 5328 60 -312.
