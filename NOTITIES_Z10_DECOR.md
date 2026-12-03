# Zone 10, slice decor: the per-player looks of De Holle Berg (branch 125-z10-decor, from d7076383c)

Everything here is drawn by the CLIENT from the viewer's own `Z10Stand` (plus two side-quest bits of its own); the server's blocks never change,
nobody else sees it (Z10_CONTRACT 5). Sources: hall NOTITIES (hal2 VRAAG grate, hal3 niches/bell/kettle, hal5 VERZOEK grey layer, hal67 beams /
campfire / cat flap / doors), BOUWPLAN10 2.6-2.8 and 4 ("Licht en grauw"), BESLOTEN B5.

## HERVATTEN (pauze 2026-12-03, PC uit)
- **Af (code geschreven, gecompileerd op 1 fout na die al verbeterd is):** alles uit hoofdstuk 2: zone10/decor/{Z10Decor, Z10DecorPayload, Z10Poort,
  Z10Wachtlampen, Z10DecorGameTests}, client/{Z10DecorClient, ClientLaag, KathedraalGrauw, DecorTekenaar}; regels `z10-decor` in Z10HallenRegistry
  (register + payloads), Z10HallenClient.init, tools/features/__init__.py (VERZOEK); TF-module vadsrijk_zone10_decor.py; Z10_IDS.md kopje "decor" (al bijgeschreven in guhs_vw_tools).
- **Bezig:** de eerste testronde liep nog (gestart, niet afgewacht): log `guhs_vw_tools/z10decor/gametest1.log` (onvolledig). Compile-log
  `guhs_vw_tools/z10decor/compile1.log` had 1 fout (`mc.level.random` protected) -> al vervangen door `getRandom()`, nog NIET opnieuw gecompileerd.
  Na de compile nog aangepast (ook nog niet gecompileerd): poortlaag-tempo (`poortNa`) en de roosterflood (vlakken x +0/+2/+4, stopt aan de rand).
- **Precies verder:** (1) `rm -rf .gradle/configuration-cache`; (2) `GUHS_SLOTS=2 bash C:/Users/Juiced/Documents/MineScapeStory/guhs_vw_tools/gradle_slot.sh
  C:/Users/Juiced/Documents/MineScapeStory/guhs_vw_z10_decor compileJava kaartPak runGameTestServer --offline -Pgt=Z10Decor,Z10Contract
  > guhs_vw_tools/z10decor/gametest2.log 2>&1`; (3) fouten oplossen (vermoedelijk API-kleinigheden in de client of de tests `plekken`/`poort`);
  (4) hoofdstuk 5 aanvullen met de uitslag; (5) WIP-commit vervangen door een gewone commit "z10 decor: ..." (niet amenden: nieuwe commit) en verslag.
- **Laatste testcommando:** zie (2); laatste log: gametest1.log (afgebroken door de pauze).
- **VERZOEKEN:** zie hoofdstuk 7 (wand-ankers zone10_wand_1..21, TF-regel, echte doorgang grote deuren = VRAAG hal67, Z10Stand-bits, wachtlamp-helper voor verhaal).

## 1. Files
| file | what |
|---|---|
| `zone10/decor/Z10Decor.java` | places, the PLAN (flags -> what is drawn; pure, the tests read it), hall 5's pink -> grey map, the two bits (di2, di5) + payload send, dev command |
| `zone10/decor/Z10DecorPayload.java` | `guhs:vr_zone10_decor` (one int) |
| `zone10/decor/Z10Poort.java` | geometry of the great doors (the hal67 frame: origin 5653,-2926, heading 162; slab a 6.5..9.5, b -25..25, y 90..126) and of the open leaves |
| `zone10/decor/Z10Wachtlampen.java` | the four watch-lamp beams as pure math of the game time (server + client) |
| `zone10/decor/Z10DecorGameTests.java` | `-Pgt=Z10Decor` (6 tests) |
| `zone10/decor/client/Z10DecorClient.java` | ticks, block layers, fog, particles, sounds on change |
| `zone10/decor/client/ClientLaag.java` | the general per-viewer block layer (the Hal3/Hal4/zone-7 drawbridge technique, made general) |
| `zone10/decor/client/KathedraalGrauw.java` | hall 5 grey (palette swap in the client's chunk copy) |
| `zone10/decor/client/DecorTekenaar.java` | per frame, near only: steentjes in the niches, the lamp beams |
| `tools/features/vadsrijk_zone10_decor.py` | the slice's TF module (empty: no assets, no texts) |
| shared, one line each, marked `z10-decor` | `Z10HallenRegistry.register` + `.payloads`, `Z10HallenClient.init`, `tools/features/__init__.py` (VERZOEK) |

## 2. What is drawn (per viewer)
| what | where | shut / grey | open / warm | technique |
|---|---|---|---|---|
| hall 5 grey | the whole oval `zone10_kathedraal` | pink concrete/terracotta/glass -> light grey / grey twins; the froglight cores stay pink (grauw met roze puntjes) | after `zone10_hart`: pink again (a few chunks per tick) | palette swap, see 3 |
| fog per hall | halls 5, 6, 7 (only the halls that colour back) | the land's hall fog drained to grey by the grauw grade (2/3/4 -> 44/66/88 %) | 0 after hart / duim_om / klaar; halls 6 and 7 a little warmer | `ViewportEvent.ComputeFogColor`, LOW (after the land's colour) |
| grate (smokkelluik) | the free cross-section at `zone10_rooster` (5344,57,-2642), else 2 or 4 into the tunnel | iron bars (waterlogged in the water) | after `zone10_smokkelroute`: gone | block layer; the flood stops when the plane is not a closed mouth (then nothing is drawn) |
| cat flap | the contract's box at `zone10_kattenluik`, middle layer x 5645 | 3 x 3 dark oak trapdoors standing up (blocks) | after `zone10_luik_open`: free | block layer |
| great doors | the slab (5 500 cells) | as built (the tiles are shut); if the tiles ever leave the slab free, the client draws it shut | after `zone10_poort_open`: the slab's door cells become invisible BARRIER cells (no rubber-banding against the server's door), the two leaves stand out on the square along the passage walls (b +-22..25, a 6.5 -> -18.5), same pattern (iron bands, seams), the cat flap a hole in the tip | block layer, 900 cells per 5 ticks while it changes |
| watch lamps | `zone10_wachtlamp_1..4` (hal6) | 4 pale cones, sweep +-70 deg away from the fortress, 18 deg down, 10 s there and back, clipped on the first solid block | after `zone10_duim_om`: still and dim | per frame, within 96 |
| hall 7 campfire | `zone10_kampvuur_grenspoort` | unlit (cold), a little white ash + smoke | after `zone10_klaar`: the built lit fire, a burst of flame + sound | block layer |
| Gelukssteentjes | niches `zone10_wand_1..21` (x 5215, rows 87/85/83, z -2962..-2950) | - | each laid-back steentje (`inWand(n)`): a pebble of the stone of its hall (granite, prismarine, tuff, cobbled deepslate, calcite, polished andesite, smooth basalt) | per frame, within 40, real block light |
| mine bell | under the chain of the frame over the ploeghuis door (5204,91,-2956) | - | after `zone10_di2_bel` (bit of `Z10DecorPayload`): a hanging bell (client block + its block entity), rings once when it comes | block layer |
| boorkop kettle | the cauldron in the ploeghuis corner (5213,82,-2950) | an empty cauldron (built) | after `zone10_di5_boorworm`: full of soup, steam (cloud puffs) | block layer |

Sounds when something opens or warms while you are near: trapdoor (grate, flap), iron door (great doors), fire charge (campfire), amethyst
resonate (hall 5 pink, if you are in hall 5), bell, brewing (kettle).

## 3. Hall 5: why a palette swap (the cheapest working technique)
- The hall's pink is five vanilla blocks (`pink_concrete`, `pink_terracotta`, `magenta_terracotta`, `pink_stained_glass`, `magenta_stained_glass`,
  hal_5_bouw.py's `ROZE`/`GLAS`). Their models have no tint index, so the Littekens way (a per-player block tint) cannot recolour them without
  retiling the hall with own tinted blocks (hal5's tiles, 116 k cells) and a block colour hook. A post shader would grey the whole screen (the
  players, the NPCs, the lava) and the code base has no post chain.
- So the client swaps them, in its OWN copy of the chunk sections only, for their grey twins (`Z10Decor.GRIJS`): opaque for opaque, glass for glass,
  no light either way (test `kleuren`), so no light update, no heightmap change, nothing for the server. When a chunk of the hall arrives
  (`ChunkEvent.Load`, before its first mesh: no flash of pink), and when the flag changes (6 chunks per tick). A section is only walked when its
  palette holds a pink block (`maybeHas`) and only re-meshed when something changed; only columns inside the hall's oval. Every swapped cell is
  remembered per chunk (the hall has grey blocks of its own: Mika gear, the persleidingen), so colouring back restores exactly those.
- FPS: nothing per frame. Per arriving chunk of the hall: one palette check per section, a 4 096-cell walk only for sections with pink.

## 4. FPS notes (lesson 1.5.2)
- No entities, no loops over entities. Per frame only: up to 21 pebbles (within 40 of the wall) and 4 cones of 8 sides (within 96, each a
  ~36-step block lookup for the clip). Everything else is client blocks (zero cost per frame, in the chunk mesh) checked twice a second, and
  only near their spot (96; the gate 160).
- The great doors are the one big thing: ~11 000 cells (slab + leaves) once, 900 per 5 ticks (about 3 s) with client light updates; then a
  check once a second while within 160. Watch the FPS once when `zone10_poort_open` flips next to the gate.
- The fog is one colour change per frame.

## 5. Tests
`GUHS_SLOTS=2 gradle_slot.sh <worktree> compileJava kaartPak runGameTestServer --offline -Pgt=Z10Decor,Z10Contract`
(log `guhs_vw_tools/z10decor/gametest1.log`): see the report. Tests (batch `z10_decor`): `bits` (di2/di5 + dev, send only on change, one int,
client hook), `plan` (flags -> what is drawn, flap cells in the contract's door box), `plekken` (niches in hall 3 at the wall, bell/kettle at the
ploeghuis, fire in hall 7, lamps in hall 6), `kleuren` (grey twins one to one, same light/sight), `poort` (slab cells, none in the flap, leaves
outside the slab, frame round trip), `wachtlampen` (lit in front, dark behind, sweeps). The drawing itself is client side: check it in the client.

## 6. Leftovers / not in this slice
- Hall 6 has no campfire; its colouring back is the warmer fog. "Rook uit de toppen" (smoke from the peaks after the raid), the moving press thumbs
  and the drills that stop with candy heads (hal5) are not drawn (client decor of hal67/hal5 or a later decor round).
- The great doors open only visually: the server's door blocks stay, the barrier cells stop you (smooth), the way through stays the cat flap.
  See VERZOEKEN for a real per-player passage.
- The open leaves appear (spread over ~3 s), they do not swing; the scene `poort_open` (verhaal) carries the moment.

## 7. VERZOEKEN
| aan | wat | waarom | stand |
|---|---|---|---|
| integrator | `tools/features/__init__.py`: `vadsrijk_zone10_decor` before the contract (done here, marked `z10-decor VERZOEK`) | the slice's TF module in the pipeline | in this branch |
| integrator / hal3 | add the plekken `zone10_wand_1..21` (the niche cells, list in Z10_IDS "decor"; hal3's NOTITIES has them too) to `hal3.json` (or contract) | `Z10Decor.nis(n)` prefers the anchor, falls back to the built positions | open |
| integrator | `Z10Stand` has no bits for side quests: decor sends its own `Z10DecorPayload` (di2, di5). If more per-player side-quest looks come, fold them into Z10Stand (one int more) | one state packet | info |
| hal67 (+ contract) | a real per-player passage through the open great doors needs the slab FREE in the tiles plus a per-player door that is not a box (the slab is diagonal; a `Z10Deuren` box would catch the square in front). The client already draws the slab shut for whoever has no `zone10_poort_open` when the tiles are free | now the doors open visually only (invisible barrier cells) | VRAAG |
| verhaal | `Z10Wachtlampen.ziet(x, y, z, tijd)` says which lamp's beam is on a spot (no walls; ray-trace from `bron(n)` for cover). `Z10Haken.sluip` sees you once anyway, so nothing is needed now; if the beams should catch you, ask the integrator to make the helper shared (rule 2) | hq07 | info |

## 8. In the test client (Dutch)
`/guhs vadsrijk zones open 10`, opnieuw inloggen, dan `/guhs vadsrijk zone10wereld plek <id>`; vlaggen omzetten met
`/guhs vadsrijk zone10verhaal vlag <vlag>`, stand bekijken met `/guhs vadsrijk zone10decor stand`.
- `zone10_hartplatform`: hal 5 grauw (grijs kristal, roze stipjes van de froglights); `zone10verhaal vlag zone10_hart` -> wordt roze (in een paar
  tellen), weer uit -> grijs. Let op de mist (grijzer, dan roze-ig). F3: FPS op de hartbrug zoals voorheen?
- `zone10_rooster` (of `zone10_smokkelkade`): tralies in de monding van de geul; `vlag zone10_smokkelroute` -> weg.
- `zone10_kattenluik`: het luikje (houten klep) dicht; `vlag zone10_luik_open` -> open. `vlag zone10_poort_open` -> de grote deuren weg, de twee
  vleugels buiten op het plein (staan ze goed langs de doorgang? botst er iets?); loop tegen de opening: onzichtbare muur, geen geschok.
- `zone10_kampvuur_grenspoort`: koud kampvuur met wat as; `vlag zone10_klaar` -> vlammen, warm.
- `zone10_meter` / de buitenwerken (`zone10_sluip`): vier draaiende lichtbundels; `vlag zone10_duim_om` -> stil en zwak.
- `zone10_gelukswand`: `/guhs vadsrijk zone10decor wand 0` -> 21 steentjes in de nisjes (nog eens: weg). Mooi genoeg als steentje?
- `zone10_ploeghuis`: `/guhs vadsrijk zone10decor bel` -> de bel boven de deur (klinkt), `... ketel` -> de ketel vol soep met stoom.
