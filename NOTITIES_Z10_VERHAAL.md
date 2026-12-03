# Zone 10 De Holle Berg, slice verhaal (125-z10-verhaal)

## Stand
- **Getest:** `-Pgt=Z10Verhaal,Z10Tracker,Z10Contract,Z8Contract`: **21/21 groen** (`build/z10verhaal_logs/test7.log`). Alle 43 quests via de echte haken zonder
  andere zone-10-slices (stand-ins); de questrobot (lv 84): 33 gehaald, 10 wachten op de wezens-slice (opvrolijkdoelen), geen problemen, level 88 aan het eind.
- **Integratie (125-z10 17da2f0e0 erin):** `-Pgt=Z10Verhaal,Z10Tracker,VadsrijkVoltooiing,Z10Contract,Z10Wezens`: **26/26 groen**, de robot nu 43/43
  (`build/z10verhaal_logs/int1.log`). Fixes: boek-hints `vadsrijk.voltooiing.hint.rijdier.{mijnlorre,rotsbok,glimrups}`; de trackertest zet de voorgangers
  klaar (1.12.3 `QuestStap.openVoorganger` wees anders naar het luchtschip van zone 1); de volledige test telt een echte veldbaas als de bazen-slice er is.
- **Raid-slice (bf97c46be):** Fluister en Hendel zet de raid zelf (hier geen npc's meer; hq08 doel 0 wijst naar het anker `zone10_raid_ingang`). De raid roept
  `zone10_scene:ring+brief_zit+eerste_ding` aan (ook na uitloggen): `Z10Verhaal.speelRij` speelt de rij en doet de boekhouding (titel Duimbreed, advancement),
  zodat het net (vlag `zone10_duim_om`) ze niet nog eens speelt. De Diepe Mijn wordt een eigen instantie buiten de kaart; de ingang blijft Schacht Nul (de optie
  bij Bikkel), het kaartje komt met de eerste clear (`zone10_kerker_klaar`).
- **Wezens-slice (f6c165d09):** de cast-modellen zijn van wezens (`zone10.wezens.figuren.Z10Figuren`, `vr_zone10_npc_<rol>`, per npc-id via `Npcs.soort`);
  mijn eigen figuren (zelfde concept-modellen, botsende registry-id's) zijn weg. Mijn `Z10Guh` (`vr_zone10_npc`) blijft voor wie niet iedereen ziet; hq06 vraagt
  `persknecht|boorknecht|boorkever` in `zone10_kathedraal`; het Bergeshart: `zone10_hart:start` -> `zone10:hart_klaar` + `zone10_scene:hartslag` (de scene meldt
  `zone10:hartslag` en zet `zone10_hart`; nooit twee keer); huisdieren `zone10_huisdier:<mijnkanarie|glimwormpje(=lichtpitje)|kristalslakje|grotvleermuisje|salamandertje>`.
- **Hal1/hal4:** `zone10_lorrie_start` = het lorriestation in de poortmond (luid de bel; de bel van hal1 roept `zone10_rijdier:verzetslorrie`).
  De derde oude poort naar De Koninklijke Voorraadkamer: per-speler-deur `zone10_voorraad_poort` (3 breed, y 14..17, 2 in van `zone10_oude_poort_3` naar de kamer),
  dicht tot vr2 af is (of de drie raadsels opgelost). Ik heb geen `verhaal.json`: de exacte plekken van hal4.json (zelfde id's) winnen vanzelf (`Z10VerhaalPlekken.spot`).
  Test: `-Pgt=Z10Verhaal,Z10Contract` 11/11 groen (`build/z10verhaal_logs/int2.log`).
- **Kerker-slice (776777cd7):** `zone10_kerker:open` bij Bikkels optie na hq05 (hij neuriet, `zone10_schacht_nul`); de laatste clear zet `zone10_kerker_klaar`
  + meldt `zone10:kerker_klaar`; het kaartje zet hun vlag `zone10_geheim_kaartje` (het boek leest die; mijn net geeft het kaartje alleen als die vlag ontbreekt);
  Kiezelbaard zit naast Bikkel in het ploeghuis zodra `zone10_kerker_klaar` aan is (`Z10Zicht`).
- **Spelen-slice (4fead4615):** di1, vr5, kk1 en gp2 vragen `zone10spel:<spel>:ster` (de spelmenu's zitten bij Remmeloos, Galmvijf, Zoemtoon, Drukduim);
  gp2's drie `zone10:koekjes` meldt spelen per uitgedeelde bak in De Vluchthoek (mijn plek-stand-in alleen zonder spelen).
- **Rijden-slice (6a3927870):** Knarretje-rit, beloningen, uitkijk-sleutels `vr_w_uitkijk_zone10_*`, boekrijen A + B (B per reflectie `Z10Rijdieren.heeftB`).

## Wat waar
- **Data:** `tools/features/zone10_verhaal/npcs10.py` (51 npc's: naam, 3 zinnen, waar; N-zinnen na het hart / de raid / het eind), `quests10.py` (43 quests, xp onderaan),
  `teksten10.py` (waar-teksten, items, scenes, 21 Gelukssteentjes, brieven, schatten, geheimen, sokkels, tabletten, raadsels, Gids, titels),
  `tools/features/vadsrijk_zone10_verhaal.py` (toetsen + schrijven: `quests_zone10.json`, lang `vadsrijk.zone10verhaal.*` + `vadsrijk.npc.*` voor npc's/quests,
  advancements, itemmodellen, `vondsten/zone10.json`). Los draaien: `python tools/features/vadsrijk_zone10_verhaal.py`.
- **Uiterlijk:** de cast-modellen maakt de wezens-slice (zie Stand); hier alleen kleren en varianten voor zonder die slice.
- **Plekken:** `Z10VerhaalPlekken.EIGEN` = elke plek RELATIEF aan een anker (`{soort:id, anker, dx, dy, dz}`); zet een hal-slice hetzelfde id in zijn json,
  dan wint die exacte plek. Geen enkele vaste coördinaat. `PL/verhaal.json` is (nog) niet nodig.
- **Java** (`zone10/verhaal`): `Z10Npcs`, `Z10Zicht` + `Z10Guh` (wie ziet wie), `Z10Haken` (klikken, plekken,
  meldingen op meerdere plekken `PLEKKEN`, keuzes, stand-ins, netten), `Z10Vondsten` (steentjes, De Gelukswand, vondsten via Vindbaar, schatten, brieven,
  geheimen), `Z10Verhaal` (acties, 12 scenes, vlaggen via `Z10Stand.zet`, brieven, titels, de herinnering), `Z10Keuze`, `Z10Boot` (smokkelboot),
  `Z10Reizen`, `Z10Boek`, `Z10Gids`, client (`Z10VerhaalClient`: renderer van `Z10Guh` + sepia van de herinnering).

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
| wezens | `Z10Figuren.ZICHT` (`List<BiPredicate<ServerPlayer,String>>`), gevraagd in `Z10Figuur.broadcastToPlayer` (mijn `Z10Zicht.verbind` voegt zich toe, per reflectie) | anders ziet iedereen Drukduim op de kade voor de raid, Emmentaler twee keer, de Kristalreus en Kiezelbaard te vroeg | open |
| wezens | rollen voor mijn extra npc's: `zone10_bikkel_rijk` -> opa_gruis, `zone10_emmentaler_na` -> mika_boorploeg, `zone10_drukduim_poort` -> drukduim (blij) | zelfde gezicht op de tweede plek | open |
| rijden (coördinator) | knarretje-rit, beloningen, uitkijk-sleutels, boekrijen | Mijnlorre/Rotsbok/Glimrups, kristalbok | verwerkt (niet getest) |
| leven | stadsroddel `roddel.z10`, muziekschijf *Slaap maar, berg* (nu een aandenken-item `vr_zone10_npc_muziekschijf`) | | open |

## Spiekregels
- `/guhs vadsrijk zones open 10` (en opnieuw inloggen); `/guhs vadsrijk zone10verhaal klaarzetten [level]`, `quest <id>`, `stap`, `vlag <vlag>`,
  `tp <npc|poi_x>`, `scene <id> [tekst]`, `brief <id>`, `steentje <n|0=alle>`, `vergeet`.
- Tests: `-Pgt=Z10Verhaal,Z10Tracker,Z10Contract,Z8Contract`.
