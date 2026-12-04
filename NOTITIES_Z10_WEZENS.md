# STAND (2026-12-03, na de pauze)
- Af. Testrun 3 groen: `-Pgt=Z10WezensGameTests,Z10BazenGameTests,Z10Contract,Z8Contract,VadsrijkQuestWezens,VadsrijkHuisdieren,Bazenboek` = 34/34 (log scratchpad/z10wezens/test3.log).
- Laatste fixes: de Kristalreus stond na het opstaan weer op uit zijn zit (later-taak zet nu alleen STAAT vanuit LIG); Bergeshart-test breekt eerst alle korsten.
- Vervolg (verhaal 44774e16e): `Z10Figuren.ZICHT` (`List<BiPredicate<ServerPlayer, String npcId>>`, in `Z10Figuur.broadcastToPlayer`; verhaal's `Z10Zicht.verbind` voegt zich toe) en
  rollen `zone10_bikkel_rijk` = opa_gruis, `zone10_emmentaler_na` = mika_boorploeg, `zone10_drukduim_poort` = drukduim. Testrun 5 (`Z10WezensGameTests,Z10BazenGameTests,Z10Contract`) 17/17 groen.
- Integratie (125-z10 0982a00f8 gemerged, alle zeven hallen): de spawnplekken staan nu op de ECHTE vloeren: `tools/features/zone10_spawnplekken.py` leest de tegels
  (looprooster van bereik10: bereikbaar vanaf Onderdak, geen sprongen, geen lava), zoekt per plek de beste vloer bij het gewenste punt binnen het eigen WILDE gebied
  (nooit stad/rust/baas/kade/leeg, 3 van lava, 12 van een kampvuur), band y-4..y+6 waarin kern's zoekactie van boven in 45 %%+ (meestal 96-100 %%) van de kolommen
  op zo'n vloer landt, en schrijft `data/guhs/vadsrijk/zone10/wezens/spawnplekken.json` (31 plekken). Java leest dat (`Z10WezensPlekken.OP_DE_VLOER`); zonder het
  bestand de oude vormpunten. Opnieuw draaien als een hal zijn vloer verandert. Hal 6: alles op de vloer 78 rond de vesting (niet op de kade, niet in de gracht,
  niet op de dekken van De Buitenwerken). Testrun 6 (`Z10WezensGameTests,Z10Contract`) 13/13 groen.
- Open: de VERZOEKEN onderaan; de id-lijst onderaan kopieert de integrator naar Z10_IDS.md.

# Zone 10 De Holle Berg, slice wezens + bazen (branch 125-z10-wezens)

## Wat er is
- **15 wezens** `guhs:vr_zone10_mob_*` (`zone10/wezens/mob/{Z10Wezen,BergWezens,Persknechten}`), lv 84-91, in de volgorde van `Z10Ids.WEZENS`.
  ONTVADST (grauw, korst springt eraf, kleur terug, knuffelwolkje) of KNECHT (Persknecht: zucht, rent weg met armen omhoog, rookpluim). Zinnen
  `vadsrijk.zone10wezens.afloop.<naam>.<n>.<deel>`. Korte lijn (`Z10Wezen.KORT` = 14 voorbij de spawncirkel); in stad/rust/baas/leeg stopt elke jacht.
  - Grotvleermuis: duik (schaduw + rode cirkel 1 s), piepgil (paarse kegel, scherm wiebelt 2 s via `WiebelPayload`, alleen bij Effecten: Vol).
  - Kristalkruiper: knijpt, rolt op (van voren 80 % minder), 3 splinters in een waaier. Stofmot: stofwolk (3 s blind), trekt naar wie licht vasthoudt.
  - Boorkever: boort de wand in, rots barst 1,5 s ervoor, komt elders boven; stormt in een lijn. Echootje: ZACHTE na-echo (licht + geluid, nooit schade), zweeft weg.
  - Rotsrol: rolt (stofspoor), tegen een muur 3 s duizelig = dubbele schade. Lavasalamander: lavadruppels (1,5 s), warme ring. ALLEEN hal 5/6 (kathedraal, gal_56, pers_buiten).
  - Persknecht (druk + traag), Stoker (briket + warme plek), Stempelaar (AFGEKEURD: 3 s 10 % minder schade; een vriendje haalt het weg met rechtsklik op de speler),
    Boorknecht (kegel; per speler weg na `zone10_hart`: niet zichtbaar, geen doel).
  - Extra voor andere slices (alleen het type, ze spawnen het zelf): `lichtmotje` (kerker), `grauwe_druppel` (Bergeshart), `grauw_gruisje` (Diepste Gat).
    `oude_bok`: vredig tot je hem aanspreekt (rechtsklik) of slaat; 1 spawner in `zone10_flank_oost` (rq_rotsbok).
- **Spawners** `z10wezens:zone10w_<plek>#<soort>` (`Z10WezensPlekken`): punten IN de gebieden van `Z10WereldPlekken` (een fractie van het hal-ovaal, een fractie langs een
  galerijstrook, of een anker), hoogte van een anker van die hal, altijd `grot(y-10, y+16)` binnen de y van het gebied. Schuift dus mee als land/hallen hun json schrijven.
  Max 8 per soort per gebied. `Spawners.VERBODEN`: in zone 10 alles wat `Z10WereldPlekken.veilig` is en binnen 10 van een zone-10-kampvuuranker.
- **Buit** (`loot/Z10Loot`, ~6 % boven zone 9): sets Stut (Ridder), Smokkel (Jager), Zoem (Magier) 6 stuks uit de wezens; 5 sieraden; 6 wapens
  (pikzwaard, mijnhamer, lorrieboog, spijkerkruisboog, zoemvork, kaarsvetstaf). Niet in de open pool: Bergwerk (veldbazen, `z10sets:bergwerk`), Mijnkoning (4, kerker:
  `z10sets:mijnkoning`), Persvilt (4 per klasse, raid: `Z10Loot.persviltTabel(klasse)` = `z10sets:persvilt_ridder|jager|magier`). Setbonussen `loot/Z10Sets`.
- **Huisdieren** (`Z10Huisdieren`, actie `zone10_huisdier:<id>`): mijnkanarie, **lichtpitje** (naamcheck: "Glimwormpje" bestaat al 2x als wezen; de actie snapt ook
  `glimwormpje`), kristalslakje, grotvleermuisje, salamandertje. Kunstjes: zie de klasse. Altijd-bonus: rijen in `AltijdBonus` (zone 10).
- **Figuren van de cast** (`figuren/Z10Figuren`): entity-types `vr_zone10_npc_<rol>`, via `Npcs.soort(npc-id, type)` (zie hieronder). Drukduim per kijker opgevrolijkt
  (`vr_zone10_npc_drukduim_blij`) zodra `zone10_duim_om` aan is.
- **Bazen** (`zone10/bazen`): De Grote Boorworm (arena `zone10bazen:boorworm` op `zone10_put`, lv 87, ligt onder de grond tot iemand het midden van De Put instapt),
  De Kristalreus (arena `zone10bazen:kristalreus` op `zone10_reuzenbed`, lv 89, slaapt tot je hem aantikt), Het Bergeshart (los gevecht, lv 89, op `zone10_hartplatform`).
  Mechanieken volgens SPELEN10 2 en 3; geen mechaniek is nodig om verder te komen. Buit `Z10BazenLoot` (Bergwerk-stuk, benoemde items `zone10_baas_*`, trofee).
  Bazenboek: rijen `zone10_boorworm`, `zone10_kristalreus`, `zone10_bergeshart` (+ regel: alleen tijdens hq06) en, als hun entity bestaat, `zone10_kerker_<baas>`
  en `zone10_raid_<baas>` (kerker en raid hoeven GEEN rij meer toe te voegen, alleen hun `Regels`).

## Afspraken met andere slices (strings)
- **verhaal:** actie `zone10_hart:start` start het Bergeshart-gevecht voor die speler (en wie op het platform staat). Na het opvrolijken krijgt iedereen die meedeed
  de melding `zone10:hart_klaar` en roep ik `zone10_scene:hartslag` aan (de HAAK voor de scene met de hele berg; die scene meldt `zone10:hartslag` en zet
  `zone10_hart`). Zonder die actie zet ik `zone10_hart` zelf. Opvrolijk-doel: `guhs:vr_zone10_baas_bergeshart`.
- **verhaal, huisdieren:** `zone10_huisdier:mijnkanarie|lichtpitje|kristalslakje|grotvleermuisje|salamandertje` (`glimwormpje` mag ook).
- **verhaal, figuren (VOORSTEL, zeg het als het anders moet):** knus = verzetsleider; dichtbij, fluister = verzetslid0; wisselpost, kwartiermeester = verzetslid1;
  moos, dunnetje, bertrand = vluchteling; pikkie = vluchtelingkind; duister, ploeter = smokkelaar; glimoog = glimvisser0; dauwtje, kaarsvet = glimvisser1;
  bikkel, kiezelbaard = opa_gruis; hamerteen, leermeester_smeden = smid; pikhouweel, remmeloos = mijnwerker0; piekeltje, koor = mijnwerker1; mozzarel, klepje =
  mika_opzichter; emmentaler, parmezaan, ricotta, feta = mika_boorploeg; nogsteeds = steenwacht; drukduim = drukduim; persknecht, hendel = persknecht;
  galmvijf = galmvijf; kristalreus = kristalreus; vlerk = vlerk. Geen model (gewone guh met kleren): kolenpan, wolsok, bank, kramer, scharrel, stoffer, zoemtoon,
  poortbeeld_1..3, knarsbeen, kwark, steil, leermeester_koken. Maak gewoon NpcDef's (kleren leeg, maat 1).
- **raid:** Drukduim C als model: `geckolib/models/entity/vr_zone10_npc_drukduim(.geo.json)` + `_blij`, textuur `textures/entity/vr_zone10_npc_drukduim(_blij).png`,
  animaties idem (idle, walk, blij, praat). Persvilt: `Z10Loot.persviltTabel(klasse)` (string-id's hierboven). Raidbazen-rij in Bazenboek staat er al.
- **kerker:** wezens op id (`guhs:vr_zone10_mob_lichtmotje|grauw_gruisje|boorkever|rotsrol|stofmot|kristalkruiper`); kerkerset `z10sets:mijnkoning`; rijen in Bazenboek staan er al.

## Spiekregels
- `/guhs vadsrijk zone10wezens alle | blij | spawn <soort> [lv] [elite] | tp <plek> | set stut|smokkel|zoem|bergwerk|mijnkoning|persvilt_r|_j|_m | sieraden | wapens
  | huisdieren | loot <soort> | wiebel | figuren | figuur <rol> | plekken | spawners | opruimen`
- `/guhs vadsrijk zone10bazen naar boorworm|kristalreus|hart | reset | hart | wakker | fase | blij | duik | boor | kandij | sputter | stamp | kniel | trek | vals | toon
  | korst | lek | warm`
- Zone 10 open in een testwereld: `/guhs vadsrijk zones open 10`, opnieuw inloggen.

## Modellen
`tools/features/zone10_modellen.py` (helper, geen feature): draait de conceptcode van renders-holleberg in het geheugen met stof/hartjes/stoom als no-op
(deeltjes in het spel), rekent draaiingen een keer om (X*Y*Z -> Z*Y*X), pakt texturen in. `PYTHONPATH="tools;tools/features" python -B tools/features/zone10_modellen.py [alleen=wezens|bazen|pets|npc|iconen|uiterlijken]`.
Teksten: `vadsrijk_zone10_wezens.py` en `vadsrijk_zone10_bazen.py` (standalone: alleen de teksten). Persknecht wordt op 0,68 getekend (1,9 hoog: past door een deur van 2).

## VERZOEKEN
| aan | bestand | wat | waarom | stand |
|---|---|---|---|---|
| integrator | `zone10/Z10Ids` | `HUISDIEREN`: `glimwormpje` -> `lichtpitje` | de naamcheck botst ("Glimwormpje" is al twee wezens); de actie accepteert beide woorden | open |
| integrator | `kern/loot/ZonePools.zoneVan` | twee cijfers: `zone10_baas_*`/`zone10_raid_*`/`zone10_kerker_*` en `z10raid_*` geven nu `charAt(1)-'0'` (63 of 1) | LootOpruimen zou zone-10-bazenbuit als "te hoog" of zone 1 zien | open |
| verhaal | `quests_zone10.json` | opvrolijk-doelen op mijn soorten/gebieden (tabel SPELEN10 1.3; `zone10_kathedraal` voor hq06: `guhs:vr_zone10_mob_persknecht|guhs:vr_zone10_mob_boorknecht|guhs:vr_zone10_mob_boorkever`) | de test `spawners` controleert de aantallen | open |
| leven | `GeluidPlan.BAAS_THEMAS` | thema's `boorworm`, `kristalreus`, `bergeshart` | nu de stand-ins `stoomwals`, `zoutkolos`, `algemeen` | open |

## Nieuwe id's (voor Z10_IDS.md onder "wezens + bazen"; de integrator kopieert ze, ik schrijf niet in guhs_vw_tools)
- Spawners `z10wezens:zone10w_<plek>#<soort>`; plekken `gal12_a|b`, `glim_eiland|noord|west|woud`, `gal23_a|b`, `dieptal_west|oost|noord|zuid`, `gal35_a|b`, `rijk_1..4`, `kath_a..e`, `gal56_a|b`, `pers_1..4`, `gal67_a|b`, `bok`.
- Buittabellen `z10wezens:<soort>` (+ `_elite`), `z10wezens:wapens`; sets `z10sets:bergwerk`, `z10sets:mijnkoning`, `z10sets:persvilt_ridder|jager|magier`.
- Items `vr_zone10_mob_<stuk>`, wapens `vr_zone10_<pikzwaard|mijnhamer|lorrieboog|spijkerkruisboog|zoemvork|kaarsvetstaf>`, benoemd `vr_zone10_baas_<boorkopknots|koppelingboog|moertje|neuriestaf|reuzenpleister|snurkkristal>` (types `zone10_baas_*`), trofeeen `vr_zone10_baas_trofee_boorworm|kristalreus`.
- Arena's `zone10bazen:boorworm|kristalreus`; bazenboek `zone10_boorworm|kristalreus|bergeshart`, `zone10_kerker_<baas>`, `zone10_raid_<baas>`.
- Baasvoorwerpen `vr_zone10_baas_<koppeling|steunbalk|kandijkist|uitlaat|boorbitje|zingkristal|korst|persleiding|warm_lantaarn|warm_soep|warm_sjaal|warm_glimvis>`.
- Huisdieren `vr_zone10_huisdier_<mijnkanarie|lichtpitje|kristalslakje|grotvleermuisje|salamandertje>`; figuren `vr_zone10_npc_<rol>` (lijst hierboven).
- Lang `vadsrijk.zone10wezens.*`, `vadsrijk.zone10bazen.*`.
