# Zone 8 Het Ridderrijk, slice verhaal (120-z8-verhaal)

## Wat waar
- **Data:** `tools/vadsrijk/zone8/verhaal8_npcs.py` (mensen, zinnen voor en na), `verhaal8_quests.py` (43 quests), `tools/features/vadsrijk_z8verhaal.py` (de rest en het schrijven).
- **Plekken:** `tools/vadsrijk/zone8/verhaalplek8.py` (relatief aan de ankers van de bouwers) schrijft het GENERATED-blok van `Z8VerhaalPlekken`. Plekken van de wereld zelf komen live uit `Z8WereldPlekken`.
  - Nu geprikt met `--ankers ../guhs_vw_z8_wereld/tools/vadsrijk/zone8/ankers8.json` (826d3565a), **niet op blokken gesnapt**.
  - Golf 2: `python tools/vadsrijk/zone8/verhaalplek8.py --cache tools/vadsrijk/_cache/z8/wereld.npz` (zelfde vorm als de z7-cache: v, pal, b).
- **Figuren:** `tools/vadsrijk/zone8/verhaalfiguren8.py` maakt vijf sprekende figuren waar wezens geen uiterlijk voor heeft (`vr_z8_npc_<soort>`: Das-ridder met helm, Streng met vizier dicht, Dapper, Het Lege Harnas, Gloei). De leiders, de Mollen, Brie en Elf krijgen hun model van de slice wezens (`Z8NpcRenderer`, op npc-id); onze per-speler-entiteit `vr_z8_npc` pakt diezelfde renderer bij naam (reflectie). Zonder wezens zijn het in deze branch gewone guhs.
- **Voor de onthulling geen gezicht:** alle Das-npc's hebben hun helm op; `z8_streng` heeft daarom een dicht vizier.
- **Java:** `Z8Npcs` (92), `Z8Zicht` (wie ziet wie), `Z8Figuur/Z8Guh/Z8Figuren`, `Z8Haken` (klikken, plekken, vondsten), `Z8Verhaal` (scenes als tekst-terugval onder `z8verhaal.na.scene.*`; de echte teksten `z8verhaal.scene.*` zijn van beweging; vlaggen, brieven), `Z8Keuze` (vragen met antwoorden), `Z8Posten` (kleinigheden), `Z8Reizen`, `Z8Boek`, `Z8Gids`.

## Besluiten onderweg
- **Trompetje** staat twee keer: `z8_trompetje` (altijd, bij de steekspelbaan: spelleider, hq03, finale) en `z8_trompetje_poort` (poortboog, tot hq01 af is).
- **Keurig en Recht** komen voor hq03 als `z8_keurig_veld` / `z8_recht_veld` op het veld; hun echte plek blijft voor de Das-keten.
- **z8_onthuld** gaat aan bij de melding `z8:finale` (de helm is eraf); inleveren van hq04 is het vangnet.
- **Brieven:** `hobby` en `bestelling` hebben voor de onthulling een versie zonder naam; `duim` is pas na de onthulling te vinden, `bluf` en `goed` na de raid.
- **Ambachtquests:** `vr_z8_npc_taaie_bast` / `vlas` vallen bij het hakken/plukken van T6+ in zone 8 (haak op `MateriaalTas.GEGEVEN`); de riem naai je met een keuze bij Leermeester Draadje. Geen `Keten`, geen `verhaalRecept` (dat eist de vaste tabel van AmbachtVerhaal). Geen niveau-eis.
- **Praatstappen met dezelfde NPC midden en eind** (Uilke hq01, Bram hq05): `Z8Haken.midden` telt alleen de stap die aan de beurt is.
- **De Mol:** soort `zij` (de xp-test eist 0,75 level van soort geheim), de eerste `auto`, geen uitroepteken; het touwtje start hem; in het boek een rij "???: Onder de streep".
- **De Roestige Reus en Dapper:** de Reus heeft geen eigen NPC (het beeld is van bazen; zijn zin staat klaar in `vadsrijk.z8verhaal.na.reus`). Dapper is een figuur (ridderpaard A, klein).
- **Herbergen:** Driesprong De Dubbele Kin, Beer De Dikke Pot (stond al op het bord), Hert **De Halve Fluister**, Zwaan **De Laatste Regel** (`vadsrijk.z8verhaal.herberg.*`). De Das heeft geen herberg.
- **Reus:** dertien blokken; "vier passen teen" werd "een hele pas teen".
- Sierdingen (broodmes, molhelm, posttas, ...) zijn nu aandenkens (items met een zin), nog geen uiterlijk of blok.

## Vooruit op andere slices
- Ontbreekt `z8_scene`, `z8_baan`, `z8_kerker`, een veldbaas of een rijdier: de melding komt toch (tekst), niets loopt vast. Test `allesZonderAndereSlices`.
- Spelen: het boek onthoudt `z8spel`-meldingen zelf (`extra("z8verhaal").spel`); `:ster3` telt ook als `:ster1`.
- Raid: zet `z8_brie_om`; wij zetten hem anders na 5 tellen op `extra("z8raid").clear`.

## Spiekregels
- `/guhs vadsrijk zones open 8`, `/guhs vadsrijk z8verhaal klaarzetten [level]`, `quest <id>`, `stap`, `ketens`, `vlag <vlag>`, `tp <npc|poi_x>`, `scene <id> [tekst]`, `brief <id>`, `vergeet`.
- Tests: `-Pgt=Z8Verhaal,Z8Tracker,Z8Contract,VadsrijkFtb,VadsrijkVoltooiing`.
