# Zone 8, slice rijden: rijdieren, lijnrijder, steekspel, zeepkistenrace (2026-12-01)

Branch `120-z8-rijden` (vanaf het contract 0c664acda). Java: `zone8/rijdieren/**`, `zone8/spelen/{steekspel,zeepkist}/**`; tools: `tools/features/vadsrijk_z8rijdieren.py` + `tools/features/z8rijdieren/`.

## Samenvoegen (integrator)
- `zone8/spelen/kern/**`, `zone8/spelen/beker/Vierkamp.java` en `Z8SpelenRegistry.java` zijn hier een **kopie / stub** van slice spelen: neem altijd hun versie.
- Kleine wijzigingen buiten de eigen mappen, gemerkt `z8-rijden VERZOEK`: `EconomieClient.RijdierRenderer.getModelResource`, `Boot.kiesSoort`, `ContinentGameTests`, `Z7RijdierenGameTests`.
- Databestand `data/guhs/vadsrijk/zone8/zeepkistbaan.json` = kopie van `tools/vadsrijk/zone8/zeepkistbaan.json` (veld); de TF-module kopieert hem opnieuw bij elke build.

## Rijdieren
| | A | B (hoe) | Eigenschap |
|---|---|---|---|
| Ridderpaard | strijdros (quest) | dikke pony (3 sterren steekspel) | 345 %, sprong ~3,4 blok, schrikt niet van de eerste klap |
| Reuzenzwaan | de deftige (quest) | guh-zwaan (tweede ronde ballet: actie `z8_rijdier:reuzenzwaan_b`) | water 0,95 blok/tick (19 blokken/s), land 165 % zonder continentbonus |
| Zeepkist | zeepkrat (quest) | badkuip (3 sterren race) | vlak 100 %, bergaf tot x5, bergop x0,4, S = rem, linkerklik = toeter |

- B is een **vacht met een eigen model** (`Uiterlijk.eigenModel`): `vr_eco_<soort>_<vacht>.geo.json`, eigen zitplek, dezelfde animaties (zelfde botnamen). Geen patronen of tuig: het kleed is voor het wapen.
- Extra vachten: moorkop, goudvos, zuurstok (Lintjeskraam), ridderzadel (quest), zwarte zwaan (level 10), balletroze (8 veren).
- Modellen maken: `python tools/features/z8rijdieren/maak_bron.py <renders-ridders/wezens/_bron>` (pakt de texturen in en maakt de wapenvlakken leeg), daarna de TF-module.

## Lijnrijder (`zone8/rijdieren/lijn`)
`Baan` (gladde lijn, beide kanten dezelfde getallen), `LijnEntity` (eigen client rijdt, server controleert met een budget per tick, `gen()`), `Lijnrijder` (API voor de raid, zie Z8_CONTRACT 9).
Let op: een entiteit waar je op rijdt mag **geen `noSave()`-type** zijn (vanilla weigert dan opstappen); daarom `shouldBeSaved() = false`.

## Steekspel
`SteekRit` (pure sommen, geen Minecraft: te meten met los java), `SteekVeld` (de baan uit `z8_lijstbaan_w/o`, elke richting), `SteekLadder` (12 tegenstanders), `SteekPotje` (op `Potje` van spelen), `SteekpaardEntity` (plek = functie van de tijd), HUD `client/SteekHud`, lans en schild `client/SteekLaag`.
Winkans gewone speler: makkelijk 89 %, midden 56 %, moeilijk 27 %. Meerdere potjes tegelijk mag: wie meedoet ziet alleen zijn eigen paarden.

## Zeepkistenrace
`Zeepkistbaan` (rail, 5 poorten, vaste dingen), `ZeepkistRijden` (pure rit + bots), `ZeepkistPotje`, `KistEntity`, `Geesten` (eigen beste + week), `Baandingen` (bellen, modder, kipguhs, paaltjes; alleen zolang er geracet wordt).
Afwijking van SPELEN: de paaltjes van een poort staan op 2 blokken links en rechts van het midden van de poort, en dat midden ligt niet op de middellijn (je moet dus sturen).

## Testen
`-Pgt=Z8Rijdieren,Steekspel,Zeepkist,Z8Contract`.

## Spiekregels
`/guhs vadsrijk z8rijdier alle` · `geef zeepkist b` · `status` · `lijn` · `veld hier` + `steek [ruiter]` (steekspel op elke vlakke plek van 90 lang) · `race`, `race geest`, `race bijna` · `ladder true` (ladder wissen). Het veld: `/tp @s 5114 64 -351`; de start van de zeepkisten `/tp @s 5192 113 -550`.
