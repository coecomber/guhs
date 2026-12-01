# Zone 9, slice rijden (branch 120-z9-rijden)

Java: `zone9/rijdieren/**`; tools: `tools/features/vadsrijk_z9rijdieren.py` (animaties, iconen, teksten) + `tools/features/z9rijdieren/` (ingepakte modellen, `maak_bron.py`).

| | Beweging | Hoe |
|---|---|---|
| Pompoenkoets | gewoon: 335 %, sprong 0,45 (~1,35 blok), stap 2 | actie `z9_rijdier:pompoenkoets` |
| Voorleesboek | precies het tapijt: `Eigenschap.GLIJDT` = TapijtEntity + TapijtFysica, dezelfde getallen (bewust, staat in de test) | actie `z9_rijdier:voorleesboek`, alleen met alle 13 slotregels (`Z9Stand.alle`; de actie controleert het zelf), nooit bij de stal |

- **Modellen:** goedgekeurde conceptmodellen; `maak_bron.py` rekent elke draaiing EEN keer om (figuren9.zyx via `rond`). Die bestanden dus NIET nog eens omzetten bij de integratortaak voor zone 8. Aanpassingen: koets + twee muizen als losse bones (muis van dingen9, 0,8 hoog, halve textuur); boek 12 pixels lager (de natuurkunde zweeft al), zadel 11 pixels naar achteren en de losse bladzijden 3 naar voren (ruiter zichtbaar), letters elk een bone.
- **Muizen:** `Muizen` (pure plek per tick, alleen client: `RijdierEntity.CLIENT_TIK`) en `KoetsRenderer` zet de bones op die wereldplek: naast de koets op de grond, langs een muur erachter, geen plek = niet getekend. Niet in het rijdierscherm, op een standbeeld of verder dan 48 blokken.
- **Geluiden (client):** koets: bel bij roepen, geratel, piepende muizen, kaas-plof bij landen, BONG om 12 en 24 uur (dan klopt de klok). Boek: ritselt bij opstijgen, vliegen en landen, verliest letters (enchant-deeltjes in plaats van de glinsters van het tapijt).
- **Gedeelde bestanden:** `RijdierSoort` (2 regels), `EconomieClient` (renderer met soort; KoetsRenderer), `RijdierScherm` (1 getal, VERZOEK: het boek is breder dan het voorbeeldvak), `tapijt/{Tapijt (tip alleen voor het tapijt), TapijtEntity (zitPlek, geluiden), client/TapijtClient (ruiter kantelt om het midden, ook als hij achterop zit), client/TapijtRenderer (soort)}`.
- **Geen vachten, patronen of tuig** (`Uiterlijk.zonderGarderobe`): niet gevraagd. Een vacht erbij = een variant + textuur, verder niets.
- Dev: `/guhs vadsrijk z9rijdieren rijd <id> | quest <id> | alle | weg | status`.
- Tests: `-Pgt=Z9Rijdieren,VadsrijkTapijt,Z8Rijdieren`.
- Beelden: `guhs_vw_tools/z9_rijden_beelden/` (echte modelbestanden, GeckoLib-volgorde).
