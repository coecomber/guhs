# NOTITIES zone 11, slice 0 "contract11" (branch 126-z11, worktree guhs_vw_z11)

## HERVATTEN
- **Klaar:** Z11Ids, Z11Stand(+Payload), Z11Deuren, Z11Barrieres, Z11Contract, wereld/Z11WereldPlekken (+ PL/contract.json via TF vadsrijk_zone11_contract.py), stubs voor alle slices (kleur, land1..4, verhaal, wezens, raid, finale, rijdieren, spelen, leven, afwerking, wereld=land), Zone11Haken, Z11Steden, Z11Reizen/VerhaalPlekken/Gids, Z11Raid/RaidPlekken/RaidHaken, Z11FinalePlekken; gedeelde tabellen tot 11 (zie Z11_CONTRACT 4); tools (xpbalans, indeling, zweef/fundering/stapjes/bereikcheck, reiskaart-art assert, FEATURES + 15 lege TF-modules); docs guhs_vw_tools/Z11_CONTRACT.md + Z11_IDS.md; Z11ContractGameTests; Z8/Z10/Voltooiing-tests aangepast.
- **Bezig:** -
- **Volgende (integrator):** verzoeken in Z11_CONTRACT 8 opvolgen; na land: kaartplaat (TF vadsrijk_reiskaart_art.py) opnieuw, CONTINENT_AF pas bij de release.
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <wt> kaartPak runGameTestServer --offline -Pgt=Z11Contract,Z10Contract,Z9Contract,Z8Contract,VadsrijkVoltooiing` -> 34/34 groen, log `guhs_vw_tools/z11contract/test2.log` (test1: poortkamer-gebied achter poort4 + Z10-test X+2000 = oude raidzak: opgelost).
- **Verzoeken:** zie Z11_CONTRACT.md hoofdstuk 8 (land: land.json, plaat grote deuren vrij in de tegels, wereld-stubs overnemen, terugportalen, stapjes; kleur: Z11Stand.Client lezen; verhaal: vlaggen via Z11Stand.zet; wiki: nevel_java.json).

## Besloten zonder vraag
1. **Zonegrens in de gedeelde kolommen (tx 85..90):** `VadsrijkZones.zoneVan` = Z11 alleen waar `VastelandVorm.inKeizer` (zoals de land-slice van zone 10 het Keizerrijk tekende). De Uitmond, De Kaarskelder, het plein buiten De Grenspoort en de oostflank blijven zone 10 (`Z11Ids.RAND`): ze zijn de twee ingangen en waren al bereikbaar in zone 10. Daarom is `hub(11)` / de reiskaartplek **Zuchtdorp** (het eerste dorp in zone 11 zelf) en niet De Kaarskelder; de terugval na uitloggen is per speler het kamp van het verste open land (`Z11Stand.kamp`, De Kaarskelder voor land I).
2. **Muren zonder gaten:** behalve de poortdoorgang, het plafond, de kustkoppen en de Kammen (zoals gevraagd) is ook **het land achter elke muur** per speler dicht tot zijn poortvlag (`zone11_achter_muur<n>`, op straal - dik/2 - wiebel - 2). Zo kan niemand een muur omzeilen, ook niet als de echte muurlijn wiebelt of een kustkop verkeerd geschat is.
3. **Muur 4 = burchtring:** poort 4 opent De Poortkamer en de ring binnen de burchtmuur; de kom (straal 118) en het troonbalkon pas met `zone11_schaal_vol` (de eigen finale). Geen plafond boven Muur 4 (de binnenkant is toch dicht).
4. **Gebieden voor doelen die de docs dubbel noemen:** `zone11_grauwhoven` en `zone11_hongertrappen` (doelen in hq09/hq13) zijn smalle banden net binnen muur 2 en 3; de hele ringen heten `zone11_stad` en `zone11_trappen` (BOUWPLAN11 1.3). `zone11_dorpen` (BOUWPLAN11) = de zes dorpsgebieden apart (doelen vragen `zone11_zuchtdorp`, `zone11_stilleveen`).
5. **`zone11_vlot`** (cast) wint van `zone11_vrouw_vlot` (hq03-doel).
6. **Meldingen van de zijquests**, `voer_*` (het nieuwe doelsoort voer als meld-doel met aantal), `*_vol` van de veldbazen, `raid_klaar`, `finale_klaar`: het contract gaf ze een naam (VERHAAL11 6 noemt geen meld-id's).
7. **Schatten, geheimen, de figuren zonder vijand** (`vr_zone11_figuur_<id>`), `zone11_welgenoeg`, `zone11_restgrauw_<n>_vrij`, de 30 decorschakelaars, `avondroze_vahoegje`: namen van het contract.
8. **BoekIndeling.MAX_ZONE 12 -> 11**: het continent eindigt bij zone 11, dus geen "???"-rij 12 onder "Het vasteland" meer. `vleugelZone(n)` = 6..11 (Het Piep Paradijs telt niet, ronde 15).
9. **Raid- en finalekopie:** raid x 15000 z -12000 (+-512), finale x 15000 z -13500 (+-1024 x +-512, 18 slots van 336). Vrij van zone 8/10's kopieen.
10. **Geefmandje** van wezens, **pluiskoek** van verhaal (beide op id gebruikt door raid/finale).
11. **GrauweNevel:** het HELE Keizerrijk (`z11`, `z11_vak`) wordt speelbaar bij openZones 11; de binnenringen zitten per speler achter de muren (niet achter nevel). De strook ten noorden van de berg (buiten de tegels van zone 11) blijft nevel.
12. **`Wachtrijen.RAIDS` + "zone11"**, maar **niet** in `Vahoegje.RAIDS`: `Z8ContractGameTests` slaat "zone11" over bij "grows Vahoegje".
13. **Grote deuren van De Grenspoort:** een per-speler-rij met de exacte plaatvorm uit `Z10Poort` (zonder het kattenluik), open met `zone10_poort_open`. De plaat zelf moet land vrijmaken in de tegels (verzoek); `Z10DecorClient` hoeft daarvoor niet te veranderen.
14. **`VoltooiingTitels.CONTINENT_AF`** blijft false (Nerd pas bij de echte release).

## Log
- 2026-12-08: contract gebouwd, commit 8f7885ae1 (z11 contract); compile `guhs_vw_tools/z11contract/compile*.log`.
