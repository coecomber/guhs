# Zone 10, slice rijden: Mijnlorre, Rotsbok, Glimrups (A + B) (2026-12-03)

Branch `125-z10-rijden` (vanaf het contract 1c2a7b398). Java: `zone10/rijdieren/**`; tools: `tools/features/vadsrijk_zone10_rijden.py` (animaties, iconen, teksten) + `tools/features/z10rijdieren/` (ingepakte modellen, glowmasks, `maak_bron.py`).

## Rijdieren
| | A (quest) | B (te verdienen, eigen model) | Beweging |
|---|---|---|---|
| Mijnlorre | houten lorre (`zone10_rijdier:mijnlorre`, Remmeloos) | trap-stoomlorre `stoomlorre` (3 sterren Lorrierace) | 300 %; op paden, treden EN rails x1,18 = 354 %, elders x0,84 = 252 %; op een rail rijdt hij vanzelf (`Spoor`) |
| Rotsbok | ruige witte (`rotsbok`, Steil) | kristalbok `kristalbok` (alle 7 uitkijkpunten) | 330 %, hup ~3 blok, stapt 3 blokken op (HOOGSTAP) |
| Glimrups | groene gloed (`glimrups`, Zoemtoon) | lila kristalrups `lila_glimrups` (3 sterren Kristalstemmen) | 250 %, klimt tegen muren tot 6 blok (KLIMT), gloeit (glowmask + deeltjes) |

- **Snelheid (Z10_CONTRACT 5):** geen van de drie is op welke grond ook sneller dan de Vahoegje (0,36; de test kijkt op level 1 en 10). De Mijnlorre op de weg/rails zit er net onder (0,354). De Vahoegje zelf is NIET aangepast (zone 11 zet hem op 0,37 = Guhwolf).
- **Mijnlorre op rails** (`RijdierSoort.Eigenschap.SPOOR`, `zone10/rijdieren/Spoor`, `RijdierEntity.spoorInput`): elke rail (vanilla of mod, recht, schuin, bocht). Op een rail: W of niets = rijden, S = remhendel (stil), achterom kijken + W = keren, spatie = eraf hupsen (A/D duwen opzij). Einde van het spoor: hij rolt eraf en je stuurt weer. Rails tellen als weg voor zijn snelheid.
- **Glimrups klimverbod** (SPELEN10 7): `RijdierEntity.KLIM_VERBOD` (nieuw, gemeenschappelijk) + `Z10Rijdieren.klimVerbod`: 44 rond `zone10_pers`, 24 rond `zone10_raid_ingang` en `zone10_duimtuintje`, 20 rond `zone10_pers_kade`, en in de gebieden `zone10_duimtuintje`, `zone10_pers_kade`, `zone10_meterzaal`. Geldt ook voor de Tandwielspin. Ankers uit `Z10WereldPlekken` (de hallen verschuiven ze later vanzelf).
- **B** = vacht met eigen model (`Uiterlijk.eigenModel`), zoals zone 8; A en B delen een animatiebestand (zelfde botnamen: wat er maar in een van de twee zit, is in de ander een leeg bot). Glowmask van een B-model: `EconomieClient.GLOED_VACHT` ("soort:vacht"; nieuw), want B heeft een andere UV.
- **Leenlorrie:** `zone10_rijdier:verzetslorrie` (de gratis lorrie van de lorrielijn, BOUWPLAN10 B6) en `zone10_rijdier:knarretje` (de questrit van rq_mijnlorre voordat hij van jou is): een Mijnlorre op level 1, A-uiterlijk, geen rij-xp, weg als je uitstapt. Alleen in het Vadsrijk.
- **Lorrielijn:** rij op een Mijnlorre (eigen of geleend) van hal 1 (poortmond/Onderdak) via hal 2 (Glimgrot) naar hal 3 (Dieptal), met minstens 150 blokken op rails: melding `zone10:lorrielijn` (een keer per rit). Hallen via `Z10WereldPlekken.hal`.
- **Kristalbok:** elke 5 s: alle zeven `Z10Ids.UITKIJK` in `SpelerData.gezien` als `vr_w_uitkijk_<id>` (zoals zone 9 ze zet). Ook via de actie `zone10_rijdier:kristalbok`.
- **Modellen:** de goedgekeurde concepten (`renders-holleberg/_bron/wezens/modellen`, blad1); `maak_bron.py` rekent elke draaiing EEN keer om (figuren9.rond, zyx). Aanpassingen: stoomwolkjes van de stoomlorre weg (deeltjes in de client), Glimrups 8 pixels naar achteren (kop steekt minder uit de hitbox bij het klimmen). Zitplekken uit `g_rij10.py` (y/16 + 0,04; z = -z/16). Hitbox: lorre 1,5 x 1,3, bok 1,2 x 1,9, rups 1,6 x 1,4.
- **Client** (`Z10RijdierenClient`): geratel (op rails harder + klak-klak + vonkjes), stoomwolkjes uit de schoorsteen van de stoomlorre, glimdeeltjes van de rups (lila bij B), mekkeren bij een bokkensprong; regel boven de hotbar bij "op de rails" en bij het klimverbod.

## Testen
`-Pgt=Z10Rijdieren,Z10Contract`. Zie verslag voor de uitslag en de log.

## Spiekregels
`/guhs vadsrijk zone10rijdieren rijd <mijnlorre|rotsbok|glimrups|stoomlorre|kristalbok|lila_glimrups>` (van jou, aan, erop) · `leen` (verzetslorrie) · `quest <arg>` (precies de actie) · `alle` · `weg` · `uitkijk` (zeven uitkijkpunten gezien) · `status` (snelheid, stap, op de rails, klimverbod, lorrielijn-fase). Zone 10 open: `/guhs vadsrijk zones open 10` + opnieuw inloggen; plekken `/guhs vadsrijk zone10wereld plek <id>`.

## VERZOEKEN
- **spelen:** bij 3 sterren `NpcApi.meld(p, "zone10spel", "lorrierace:ster3")` en `"kristalstemmen:ster3"` (naast het bestaande `:ster` voor 1 ster), of de actie `zone10_rijdier:stoomlorre` / `lila_glimrups` aanroepen. Nieuwe meldwaarden = verzoek aan het contract (Z10Ids.SPELMELDINGEN).
- **verhaal:** rq_mijnlorre: de questrit met `zone10_rijdier:knarretje`, doel `meld zone10:lorrielijn`, beloning `zone10_rijdier:mijnlorre`; rq_rotsbok `zone10_rijdier:rotsbok`; rq_glimrups `zone10_rijdier:glimrups`. Uitkijkpunten als `SpelerData.gezien "vr_w_uitkijk_zone10_*"` zetten (zoals zone 9), anders komt de kristalbok niet. Boekrijen voor de rijdieren (Z10_CONTRACT 4: `later`-rij voor B).
- **hallen (hal 1-3) / land:** de lorrielijn = echte rails (`minecraft:rail` mag) van de poortmond via Onderdak en de Glimgrot naar Dieptal; een plek (npc of blok) bij de poortmond die `zone10_rijdier:verzetslorrie` aanroept.
- **integrator:** `economie/client/RijdierScherm` (gemerkt `zone10-rijden VERZOEK`: de Glimrups is lang, voorbeeld 3,3 breed zoals het Voorleesboek).
- **contract 5 / zone 11:** de Vahoegje (0,36) is nu niet de snelste: Guhwolf 0,37 en de Vadsfiets op de weg 0,54. Zone 11 zet hem op 0,37; de Vadsfiets-uitzondering moet dan beslist worden.
