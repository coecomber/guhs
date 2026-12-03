# Zone 10, slice hal3: Dieptal, the old miners' town (branch 125-z10-hal3, from ae8d73721)

Hall 3 Dieptal (BOUWPLAN10 2.4), De Lichtschacht + De Platte Top, the gallery 3-5, built on the land's tiles. Brief: `guhs_vw_tools/Z10_HALLEN_BRIEF.md`.

## 1. Build
```
python tools/vadsrijk/zone10/hal_3.py [--droog] [--geen-pass] [--geen-licht]   # ~1.5 min: 19 tiles + hal3.json + checks + verbind/vrijpad
python tools/vadsrijk/zone10/hal_3_foto.py [--klad] [breed ooghoogte put gelukswand top]   # renders-holleberg/bouw/hal3_*.png
```
- **Idempotent:** every run starts from the LAND's tiles (git `ae8d73721`, extracted once to `tools/vadsrijk/_cache/hal3_basis/`), so a rerun gives
  byte-identical tiles (checked: md5 of all 19 tiles equal after a second run). Only tiles that differ from the land are written.
- The land's tiles are 1-block shells: `hal_3_wereld.Vol.open_lucht` floods the hall air; any other air is rock void. What we cut into the rock gets a
  new skin (`hal_3.huid`: the material of the nearest old skin block) and is hollowed again where something changed.
- Report of the last run: `tools/vadsrijk/_cache/hal3_rapport.txt`.

| file | what |
|---|---|
| `zone10/hal_3.py` | main: order of the parts, skin + hollow, tiles, `PL/hal3.json`, checks |
| `zone10/hal_3_wereld.py` | the hall box (x 5016..5271, z -3136..-2777, y 0..319) as one volume from the land's tiles |
| `zone10/hal_3_kit.py` | hall frame (a along, b across: b > 0 = west wall), terrace levels, ramps in half steps, rail shapes, rasterising |
| `zone10/hal_3_paden.py` | the ramps (searched so they never touch the Lorrierace rails) |
| `zone10/hal_3_baan.py` | De Lorrietoren + the Lorrierace rails on trestles |
| `zone10/hal_3_dorp.py` | ploeghuis + De Gelukswand, kampvuur, koor, smidse, houses, numbered shafts, Schacht 13, Spaarschacht |
| `zone10/hal_3_put.py` | De Put, Schacht Nul (+ the kerker's template), the lorrielijn station, gallery 3-5, terrace rails/carts/lanterns/crystals/Persleiding |
| `zone10/hal_3_schacht.py` | De Lichtschacht (stair + liftkooi), the shaft house, De Platte Top (thumbprint, nests, treasure) |
| `zone10/hal_3_check.py` | walk graph (half steps), light |
| `zone10/hal_3_foto.py` | pictures (foto10 + lantern/campfire/light lamps) |
| `zone10/hallen/Z10Hal3.java` | the liftkooi ride (right-click the cage) |
| `zone10/hallen/client/Z10Hal3Client.java` | the per-player closed gate of Schacht Nul (client only) |
| `zone10/hallen/Z10Hal3GameTests.java` | `-Pgt=Z10Hal3`: anchors of hal3.json win and lie right, the lift's ends |

**Dependencies (read only, from the other worktrees until the integrator merges; the integrator merges BOTH):**
- spelen `tools/vadsrijk/zone10/spelen/lorriebaan.py` (`data()`): the Lorrierace track. Snapshot `zone10/hal_3_lorriebaan.json` is used when the module is
  missing. If spelen changes the track: rerun `hal_3.py` (the rails follow).
- kerker `tools/vadsrijk/zone10/kerker/diepemijn.py` (`poort(W)`): De Mijnpoort, the dungeon door and the cage box of Schacht Nul (x 5100..5114, z
  -3046..-3018, y 18..41) are stamped as they are (via an adapter `hal_3_put.PoortW`); our skin, hollowing and lights stay out of that box.
  Missing module = not stamped (the game stamps `schacht_nul.nbt` itself).

## 2. What is built (frame a/b of vorm10.FR["dieptal"]; terraces 34/46/58/70/82/94 by |b| 26/36/46/56/66)
- **Ramps (half steps, slope 0.5, 4 wide, 24 + landing 4):** west Put>46 (a -40..-16), 46>58 (-66..-90), 58>70 (-40..-16), 70>82 (-12..12), 82>94
  (26..2, lands at the Lichtschacht); east Put>46 (-40..-16), 46>58 (-20..4), 70>82 (-2..22), 82>94 (-40..-16). The land's two ramps (82>70 south,
  70>58 north, east) and the two shelves (south 82, north 58) are kept and used.
- **De Lorrietoren** (5110, -3000) in the north of De Put: 7 x 7 timber tower 34..93 with a square spiral of stairs (5 turns), doors at 34 and 58
  (bridge to the north shelf), platform 11 x 11 at stand 94 with railing, head frame with a wheel. `zone10_lorrietoren` = (5110, 94, -3000), so the
  spelen track (anker) stays where it is. **Lorrierace rails:** 778 rails (spine + three chords, the gaps empty) on a plank bed, trestle bents of
  dark oak (every 6; over De Put 11, inside the Boorworm arena 16), ties every 7; the last stretch along the foot of terrace 46 runs in a groove.
- **Ploeghuis** (east, 82, a 0): stone/timber facade 15 wide, hall 13 x 9 cut into the rock, long table, lectern, barrels, a free corner for the
  boorkop kettle (di5); **De Gelukswand** on the back wall in a raised alcove: 21 niches (3 rows of 7) under the signs VOOR WAT / KWIJT IS. Bell frame
  over the door (the bell itself is per player after di2: not built). **Kampvuur** `zone10_kampvuur_dieptal` in front with log benches, the choir's
  benches north of it, Emmentaler's spot south.
- **Smidse** (east, 70, a -28): open forge cut into the rock: brick hearth with a campfire and a chimney, anvil, lit blast furnace, smithing table,
  grindstone, quench cauldron, crystal. **Houses:** 8 miners' cave houses (facade, door, windows, awning, lantern; bed, barrel, table inside).
  **Shafts 1..12:** timber-framed mouths with a glowing number sign, dark at the end. **Schacht 13** (land's mouth, west 58): frame, signs
  (GESLOTEN / GEVAARLIJK), rubble heaps beside the free door box. **Spaarschacht** (west, 46, a 44): timbered gallery 16 deep, a chamber with 4
  chests and crystals, a side niche with Knarretje (old lorrie) on a rail stub.
- **De Put:** broken crater rim (r 8..10), a half-collapsed bore tunnel just south of the middle, an old rail (steentje 8), props + lanterns at the edges
  only (the arena stays open; the Boorworm's steunbalken are the bazen slice's entities). **Schacht Nul:** the kerker's passage stamped; in front an old
  oak frame with a carved face on the gable, the two gate leaves torn open beside it, rubble at the foot, the head frame of the old cage with its wheel
  above. The door box x 5109..5113, z -3017..-3015, y 34..37 stays free air.
- **Lorrielijn station** on the south shelf (82): rails from the end of gallery 2-3 (first rail (5190, 82, -2824)) to a buffer (5181, 82, -2849), a slab
  platform with a roof on posts, board STATION DIEPTAL.
- **Terraces:** a rail line along the back of every terrace (1284 rails, broken at ramps and buildings), Mika carts (grey: cauldron + crystal) at
  kar_1..3 and 14 miners' carts (composter / barrel), lantern posts on every edge (190), 21 crystal veins (amethyst, clusters) on the risers of 70, 82
  and the 94 strip (Verzamelen: kristalerts), the grey **Persleiding** along the east wall at y 106 to the north.
- **De Bovenste Trede:** a timber balcony on the west 94 strip (a -20) over terrace 82.
- **De Lichtschacht:** the land's round shaft became a square well 9 x 9 (x 5072..5080, z -2907..-2899) from 94 to 262: a stair of 2 wide along the
  walls (5 stairs per side, 2 x 2 landings in the corners, 9 turns, 168 stairs), railing on the inner edge, shroomlights in the walls every 10, the
  liftkooi in the middle (cages of iron bars with a grate at 94 and 262, a chain all the way, a winch wheel in the shaft house). **Ride:** right-click
  the cage (bars, grate, chain) at either end: camera scene along the shaft (140 ticks), then you stand in the other cage (`Z10Hal3`).
- **De Platte Top:** a shaft house over the hole (cobble foot, plank walls, pyramid roof, door east), the thumbprint (oval 26 x 18 with ridges, east of
  the house, depth in HALF blocks so you walk in without jumping), the loose stone (cobblestone) of the treasure, steentje 21 in the print, the lookout
  at the print's rim, three cold empty nests (rings of bone and dark logs, coarse dirt, two copper "scales", an opening to walk in) on the plateau.
- **Gallery 3-5:** lantern posts every 12 on both sides, two benches, a little chapel with a sock and a candle, chalk signs SOEP > / < SOEP.
- **Light** (BOUWPLAN10 4): warm lanterns, campfires, the forge; 571 hidden light blocks (level 15, 2 above the floor) so that EVERY reached floor cell in
  the hall, the shaft and the gallery has >= 7 (checked). No lava. Grauw: the Mika carts and the Persleiding.

## 3. Anchors (`PL/hal3.json`, 56; "gebouwd": true)
Real spots for: zone10_dieptal, _put, _schacht_nul (= land), _lorrietoren (= contract), _ploeghuis, _gelukswand, _mijnbel (under the bell, stand 82),
_smidse, _spaarschacht, _kampvuur_dieptal, _bovenste_trede, _lichtschacht (= land: the passage at 94), _platte_top, _schat_platte_top,
_steentje_7/8/9/21, _drakennest_1..3 (moved onto the plateau: the land's flank spots were 80-100 blocks away on cliffs), _gal_35; npc's
_pikhouweel, _bikkel (terrace 46 at the Spaarschacht, as hq04 says), _hamerteen, _mozzarel (looks at a wall), _emmentaler, _kiezelbaard (in the
ploeghuis by De Gelukswand), _remmeloos (tower top), _piekeltje, _koor; story spots (verhaal's EIGEN ids, exact here) _kar_1..3, _staking,
_koor_plek, _lunch_1..3, _kist_1..4, _inspectie, _knarretje, _opateken_1..3, _steenwortel_1..2, _erts_1..5, _brief_meetlat.
Area: `zone10_dorp_dieptal` re-centred on the real town (rond 5205, -2950, r 31, y 66..112, stad).

## 4. Checks (own logs in `guhs_vw_tools/z10hal3/`)
- **Walking (hal_3_check.loop):** graph of stand cells with half-block heights, up at most HALF a block (no jump), down at most 3. All 56 anchors are
  reached from BOTH gallery ends (2-3 at the south shelf, 3-5) and lead back: 0 faults. (With jumps allowed the graph reaches the whole outer
  mountain too: the plateau's natural rim.)
- **Light:** 0 reached floor cells darker than 7.
- **verbind / vrijpad** on the 19 tiles (run by hal_3.py); a second run changes nothing.
- **Door boxes** puin and Schacht Nul: free air (report line).
- **Tiles written (16):** t_78_-46, t_79_-49..-45, t_80_-49..-44, t_81_-47..-44 (tiles equal to the land are put back to the land's version).
  Cell diff against the land: every changed cell lies in the hall oval (+12), gallery 3-5, the shaft column or on De Platte Top (checked; 0
  outside). The lorrielijn station's first rails lie on the last 6 blocks of gallery 2-3 (where it meets the shelf).
- **Gametests:** see 7.

## 5. Deviations
- The Lorrierace track (spelen) assumes a ring-shaped amphitheatre; the real terraces are bands along the long walls. So the track is a trestle
  spiral high over the terraces and De Put (render: "schraagbruggen"), and its last ~45 blocks (finish (5174, 35, -2933)) run along the foot of terrace
  46 in a groove cut into the riser (rails at y 35..37 next to the Put floor). No tracks were moved.
- No cross bridges over De Put: the trestle track fills the hall's middle; the tower bridge (58) is the only one.
- Bikkel stands on terrace 46 (hq04 text) and not in the ploeghuis; Kiezelbaard has the spot in the ploeghuis by the wall.
- The bell of the mijnbel is not built (per player after di2): only the frame. The boorkop kettle (di5) neither: its corner stays free.
- The dragon nests are on the plateau near its rim (the flank spots of the land were not walkable).
- Houses 2 and 3 (east 70 at a 6 / 22) were dropped for the ramp 70 > 82.
- The per-player rubble of Schacht 13 is NOT drawn (brief: land/contract door, free air). The Schacht Nul gate IS drawn per player (client ghost
  blocks, see 6).

## 6. Java
- `Z10Hal3` (registered by one line in `Z10HallenRegistry.register`): the liftkooi ride (RijkScene + landing like the zone-3 lifts). Lang
  `vadsrijk.zone10hallen.hal3.lift.{titel,omhoog,omlaag}` (TF `vadsrijk_zone10_hallen.py` section `_hal3`, and in nl_nl/en_us).
- `Z10Hal3Client` (one line in `client/Z10HallenClient.init`, marked `z10-hal3`): while the viewer's `zone10_schacht_nul` is off, the client shows a
  closed oak gate with a carved face in the front row of the door box (z -3015); on: air again. Client-side blocks only.

## 7. Tests
- `GUHS_SLOTS=2 gradle_slot.sh ... compileJava kaartPak runGameTestServer --offline -Pgt=Z10Hal3,Z10Contract` (log `guhs_vw_tools/z10hal3/gametest1.log`):
  **All 9 required tests passed** (z10_contract 6 + its extra, z10_hal3 2: `plekken`, `liftkooi`). BUILD SUCCESSFUL.
- After the test run only tool-side fixes followed (skin only next to our own cuts, no hidden lights at the hall-5 end of gallery 3-5, unchanged
  tiles back to the land's): hal3.json identical, tiles re-checked with the Python checks (walking 0 faults, light 0 dark, idempotent).

## 9. In the test client (Dutch)
`/guhs vadsrijk zones open 10`, log in again, then `/guhs vadsrijk zone10wereld plek <id>`:
- `zone10_ploeghuis` (De Gelukswand: the 21 niches, the signs), `zone10_kampvuur_dieptal`, `zone10_smidse`, `zone10_spaarschacht`, `zone10_schacht13`.
- `zone10_lorrietoren`: climb the tower (or come over the bridge from the north shelf at 58), look over the trestles; is the track too dense for you?
- `zone10_put`: the crater and the bore tunnel; `zone10_schacht_nul`: the gate (closed for you until `zone10_schacht_nul`; `/guhs vadsrijk zone10kerker open`
  should open it), the kerker's passage behind it.
- `zone10_lichtschacht`: walk the stair a few turns, then right-click the cage (ride up) and on top right-click it again (ride down).
- `zone10_platte_top`: the shaft house, the thumbprint, the three nests. `zone10_bovenste_trede`: the balcony.
- Walk the ramps (no jump anywhere): from the south shelf down the east side to De Put and up the west side to 94.
- FPS: the trestle forest and 1284 terrace rails (F3 on the south shelf).


## 8. VERZOEKEN
| aan | wat | waarom | stand |
|---|---|---|---|
| integrator | merge `125-z10-spelen` (lorriebaan.py) and `125-z10-kerker` (diepemijn.py) next to this branch; rerun `hal_3.py` after the merge if either changed | the rails and the Schacht Nul passage are built from their code | open |
| integrator | new ids `zone10_wand_1..21` as plekken (the 21 niches of De Gelukswand, all at x 5215: n 1..7 = y 87, z -2962, -2960, ..., -2950; n 8..14 = y 85; n 15..21 = y 83; the niche is the air cell, it opens to the west; also in `_cache/hal3_rapport.txt`) | so a client renderer (verhaal/leven) can draw the laid-back steentje in its own niche per player | open (not in hal3.json) |
| verhaal / leven | draw the per-player things of Dieptal: the stone in niche n (Z10Stand.Client.inWand(n)), the bell after di2, the boorkop kettle after di5 | the world blocks never change | open |
| leven (ambacht) | ambacht spots: crystal veins (21) on the risers of 70/82/94 (list in `B.kristalplekken`, printed on request), mining spots for zingend erts = `zone10_erts_1..5` | BOUWPLAN10 3.3 | open |
| hal2 / hal1 / rijden | the lorrielijn rails in gallery 2-3 should meet ours: first rail (5190, 82, -2824), 8 to the right (east) of the gallery axis walking into Dieptal | one line of rails Onderdak > Dieptal | open |
| kerker | your stamp is used as is; you may drop the "the game stamps it" fallback once this branch is merged | | info |
