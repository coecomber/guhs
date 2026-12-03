# Zone 10 De Holle Berg, slice verhaal (125-z10-verhaal)

## HERVATTEN (pauze 2026-12-03, WIP-commit)
- **Af (geschreven, NOG NOOIT GECOMPILEERD):** alle data (43 quests, 53 npc's, teksten, 1588 lang-sleutels, `quests_zone10.json`, `vondsten/zone10.json`,
  advancements, itemmodellen; de generator `python tools/features/vadsrijk_zone10_verhaal.py` loopt groen met zijn eigen toetsen), 20 figuurmodellen
  (`figuren10.py` gedraaid), alle Java in `zone10/verhaal` (Registry, Npcs, Zicht, Guh, Figuren/Figuur + renderer, Plekken, Haken, Vondsten, Verhaal, Keuze,
  Boot, Reizen, Boek, Gids, client), FTB (`VrFtb` ZONES 10, raid10, zone10_veldbazen/huisdieren, trofeeën, `vadsrijk_y_ftb.py`, CHAPTER_VERSION 71,
  `make_ftbquests.py` gedraaid), `xpbalans.py` zone 10 (lv 84,6 in: A 88,7 / B 91,3 / C 91,5), `Banen.voeg` (VERZOEK), WACHT zonder boek/ftb/quests,
  gametests `Z10VerhaalGameTests` + `Z10TrackerGameTests` (robot lv 84), ids onderaan `guhs_vw_tools/Z10_IDS.md`.
- **Rijden-verzoeken (coördinator) verwerkt:** rq_mijnlorre: bij het lorriestation `zone10_rijdier:knarretje` (met rijden; de rit meldt `zone10:lorrielijn`),
  zonder rijden de stand-in; beloningen `zone10_rijdier:mijnlorre|rotsbok|glimrups` (actie_klaar); uitkijkpunten staan als `gezien "vr_w_uitkijk_zone10_*"`;
  boekrijen rijdieren + B-uiterlijken (later, via `Z10Rijdieren.heeftB` per reflectie).
- **Bezig / niet gedaan:** compileren (de eerste `compileJava` stond nog in de rij voor een slot en is gestopt: GEEN uitslag, log
  `build/z10verhaal_logs/compile1.log` is leeg). Daarna tests.
- **Volgende stappen, precies:**
  1. `rm -rf .gradle/configuration-cache; GUHS_SLOTS=2 bash C:/Users/Juiced/Documents/MineScapeStory/guhs_vw_tools/gradle_slot.sh <deze worktree> compileJava --offline -q > build/z10verhaal_logs/compile2.log 2>&1`
     en de compileerfouten oplossen (let op: `Z10VerhaalClient` registerEntityRenderer-cast, `MobEffects.SLOWNESS`, `Categorie.icoon()`, ongebruikte imports).
  2. `... gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z10Verhaal,Z10Tracker,Z10Contract,Z8Contract > build/z10verhaal_logs/test1.log 2>&1`.
  3. Bekend: `VadsrijkVoltooiingGameTests.huisdierenEnRijdieren` telt zone 10 nu mee (boek uit WACHT); de 5 "later"-huisdierrijen tellen in de som tot
     de wezens-slice er is (dan verdwijnen ze vanzelf): verwacht rood in deze branch, groen na de merge met wezens.
  4. Commit "z10 verhaal: ..." en het eindverslag.
- **Laatste testcommando:** geen (nog niet gedraaid).

## Wat waar
- **Data:** `tools/features/zone10_verhaal/npcs10.py` (53 npc's: naam, 3 zinnen, waar; N-zinnen na het hart / de raid / het eind), `quests10.py` (43 quests, xp onderaan),
  `teksten10.py` (waar-teksten, items, scenes, 21 Gelukssteentjes, brieven, schatten, geheimen, sokkels, tabletten, raadsels, Gids, titels),
  `tools/features/vadsrijk_zone10_verhaal.py` (toetsen + schrijven: `quests_zone10.json`, lang `vadsrijk.zone10verhaal.*` + `vadsrijk.npc.*` voor npc's/quests,
  advancements, itemmodellen, `vondsten/zone10.json`). Los draaien: `python tools/features/vadsrijk_zone10_verhaal.py`.
- **Figuren:** `tools/features/zone10_verhaal/figuren10.py` (eenmalig; conceptmodellen uit `renders-holleberg/_bron/wezens/modellen`, X*Y*Z -> Z*Y*X met
  `geckodraai.py`, texturen ingepakt) -> `vr_zone10_npc_<soort>` (20 soorten: verzetsleider, smokkelaar, oudste, smid, opzichter, boorploeg, vluchteling, kind,
  steenwacht, mijnwerker0/1, verzet0/1, visser0/1, drukduim (C, blij), persknecht, echootje, salamandertje, kristalreus). Wie welke draagt: `Z10Npcs.FIGUUR`.
- **Plekken:** `Z10VerhaalPlekken.EIGEN` = elke plek RELATIEF aan een anker (`{soort:id, anker, dx, dy, dz}`); zet een hal-slice hetzelfde id in zijn json,
  dan wint die exacte plek. Geen enkele vaste coördinaat. `PL/verhaal.json` is (nog) niet nodig.
- **Java** (`zone10/verhaal`): `Z10Npcs`, `Z10Zicht` + `Z10Guh` + `Z10Figuren/Z10Figuur` (wie ziet wie, hoe ze eruitzien), `Z10Haken` (klikken, plekken,
  meldingen op meerdere plekken `PLEKKEN`, keuzes, stand-ins, netten), `Z10Vondsten` (steentjes, De Gelukswand, vondsten via Vindbaar, schatten, brieven,
  geheimen), `Z10Verhaal` (acties, 12 scenes, vlaggen via `Z10Stand.zet`, brieven, titels, de herinnering), `Z10Keuze`, `Z10Boot` (smokkelboot),
  `Z10Reizen`, `Z10Boek`, `Z10Gids`, client (`Z10VerhaalClient`: renderers + sepia van de herinnering).

## Besluiten onderweg
- **De raid is geen quest:** hq08 doel 0 = `zone10:raid_klaar` (de raid-slice meldt het, of zijn vlag `zone10_duim_om`: het net meldt dan). hq07 klaar ->
  `zone10_raid:open`. Na de eerste clear (meld of vlag): titel Duimbreed, scenes `ring` (Keizersring van de Duim), `brief_zit`, `eerste_ding`.
- **hq05 klaar** -> `zone10_koningsvuur` + `zone10_kerker:open`; **Schacht Nul**: optie bij Oude Bikkel (neuriet) zet `zone10_schacht_nul` en meldt `kerker_open`.
- **hq06:** nagel -> `zone10_hart:start` (bazen) of stand-in -> `hart_klaar` -> scene `hartslag` (camera) zet `zone10_hart`.
- **hq08:** ringsloten met de ring van de Duim -> `zone10_luik_open`; met alle 4 scene `poort_open` (`zone10_poort_open`; ook later als net). Klaar ->
  `zone10_klaar`, titel, scene `troonzaal10` (camera vanaf de poorttoren naar het oosten).
- **gp2 De Koekjespers** pas na hq08 (de tekst van hq08 zegt al "hij perst koekjes"); Drukduim staat pas op de kade na de raid (`Z10Zicht`).
- **Bikkel staat al achter je:** hq04 levert in bij `zone10_bikkel_rijk` (zichtbaar na het hieldeurtje). Emmentaler verhuist na het hart (`zone10_emmentaler_na`, kk3).
- **Keukenkatje** = een wandelende herinnering: sepia-sluier (client, `Z10Verhaal.HerinneringPayload`), traag lopen, de zinnen in de chat; terugval =
  `/guhs vadsrijk zone10verhaal scene keukenkatje tekst` (het tekstpaneel). De HUD blijft (onder de sluier): `hideGui` verbergt ook onze laag.
- **Smokkelboot** = een GLIJ-baan van zone 8 (`Banen.voeg`, zie VERZOEKEN) over de ankers rooster -> (geul_1..n) -> Uitmond; zonder bochten een rechte lijn.
  `Z10Barrieres.IN_BOOT` zegt ja in die rit. Na hq02 bootjes over het meer (opties bij Duister/Ploeter), na gl6 de boot als vaste route (Duister/Kaarsvet).
- **Gelukssteentjes**: vinden door ernaartoe te lopen (glinster, geen marker), terugleggen bij De Gelukswand (keuze), ga3 telt ook wat al lag. Beloning bij 7/14/21
  gevonden: Steentjeszakje, Kerfmesje, Gelukswandje (aandenkens, nog geen uiterlijk).
- **Vondsten** (Vindbaar, `vanzelf`): spoor (on3), opateken (hq04), tablet (vr1), boorgat (kk3), nest (ga1), glimzwam/steenwortel/glimvis/zingend erts (items).
- **Spelen / veldbazen zonder hun slice:** stand-in bij de plek (tekst + melding); met de slice telt hun eigen melding, en na 3 minuten bij de plek helpt een bewoner.
- **xp:** hoofdlijn 1,0/1,0/1,2/1,0/1,6/1,7/1,3/1,5 x 15.600 (x1,35 Beloningen), zij 1.300 (zwaar 1.950). `xpbalans.py` (lv 84,6 in): A 88,7, B 91,3, C 91,5.
- **Boek:** 200.000 munten; huisdieren/rijdieren via `ZoneBoeken.dieren`; zolang wezens/rijden er niet zijn: eigen "later"-rijen (niet geteld).
- **FTB:** `VrFtb.ZONES` 10, `vr_ftb_raid10`, `vr_ftb_zone10_veldbazen`, `vr_ftb_zone10_huisdieren` (niet `z10_`), trofeeën Holle Bergje + Vingerhoed met Sok,
  geheimen tellen ook `steentjes`; CHAPTER_VERSION 71.

## VERZOEKEN
| bestand | wat | waarom | stand |
|---|---|---|---|
| `zone8/beweging/Banen.java` (gedeeld, zone 8) | `public static Rit voeg(id, soort, punten, uit, snel, hang)` (in deze branch gedaan, `// z10-verhaal VERZOEK`) | de smokkelboot als Banen/BaanZitje-rit | gedaan in branch |
| lang `vadsrijk.z8beweging.baan.start.zone10_boot_*` | 2 sleutels onder het beweging-voorvoegsel (Z8Banen leest ze) | anders een kale sleutel bij het instappen | in mijn TF |
| land | ankers `zone10_geul_1..n` (de bochten van de Smokkelgeul, op het water) | anders vaart de boot een rechte lijn rooster -> Uitmond | open |
| hallen 1-7 | wie een npc of verhaalplek exact wil zetten: hetzelfde id in `hal<n>.json` (bv. `zone10_knus`, `zone10_kar_1`) | de offsets zijn geschat op de contract-ankers | open |
| bazen | `zone10_hart:start` meldt aan het eind `zone10:hart_klaar` | hq06 | open |
| raid | eerste clear: `extra("zone10raid").clear` + `Z10Stand.zet(zone10_duim_om)` en/of meld `zone10:raid_klaar` | hq08 doel 0, scenes, FTB | open |
| kerker | eerste clear: `zone10_kerker_klaar` (Z10Stand) of meld `zone10:kerker_klaar` | Kiezelbaard in het ploeghuis, het kaartje | open |
| rijden (coördinator) | knarretje-rit, beloningen, uitkijk-sleutels, boekrijen | Mijnlorre/Rotsbok/Glimrups, kristalbok | verwerkt (niet getest) |
| leven | stadsroddel `roddel.z10`, muziekschijf *Slaap maar, berg* (nu een aandenken-item `vr_zone10_npc_muziekschijf`) | | open |

## Spiekregels
- `/guhs vadsrijk zones open 10` (en opnieuw inloggen); `/guhs vadsrijk zone10verhaal klaarzetten [level]`, `quest <id>`, `stap`, `vlag <vlag>`,
  `tp <npc|poi_x>`, `scene <id> [tekst]`, `brief <id>`, `steentje <n|0=alle>`, `vergeet`.
- Tests: `-Pgt=Z10Verhaal,Z10Tracker,Z10Contract,Z8Contract`.
