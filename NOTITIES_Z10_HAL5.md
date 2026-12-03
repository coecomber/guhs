# Zone 10 hal 5 "De Kristalkathedraal" (slice hal5, branch 125-z10-hal5 from ae8d73721)

Built on the land's hall shell (420 x 300, ledges y 70, chasm floor 6 with still lava 6..11, rock pillar r ~14 to 70, vault to 250),
design BOUWPLAN10 2.6 / 3 / 4 / 7 / 8.1, VERHAAL10 4.6 / 6.5 / 7 / 13.5, SPELEN10 2.2 / 3 / 8.3, renders hal5_kristalkathedraal +
hal5_ooghoogte. Only vanilla blocks, nothing that ticks (no budding amethyst, no small mushrooms, no vines, no sand/gravel, no
dripstone, no flowing fluids), no entities, no new ids, no Java blocks (so no line in `Z10HallenRegistry.register`).

## 1. How to build
```
python tools/vadsrijk/zone10/hal_5.py [--droog] [--geen-pass]   # ~45 s: tiles + verbind + vrijpad + plekken/hal5.json
python tools/vadsrijk/zone10/hal_5_check.py [--kaart x.png]      # ~30 s: fluids, skin, walking, half steps, light (+ top-down plan)
python tools/vadsrijk/zone10/hal_5_foto.py [--klad] [breed ooghoogte nis vuur balkon]   # renders-holleberg/bouw/hal5_*.png
```
| file | what |
|---|---|
| `hal_5.py` | window tx 76..83 x tz -54..-49; base = the LAND's tiles (`git show ae8d73721:...` -> `_cache/hal5_land`), so every run starts from the land and is idempotent; only this slice's columns (hall-5 oval + 8 into the walls, gallery 5-6 + 6; never hall 6, never gallery 3-5 outside the oval) are merged into the CURRENT tiles, every other cell of a shared tile stays as it is (another slice's work survives a rerun); a tile is only written when it changes. Skin: the hall's air = the land's air component of the dome (label); "dicht" closes the hollow inside of the mountain wherever it would show, "uithollen" removes blocks enclosed by opaque blocks or the hollow inside (the tiles stay a shell). |
| `hal_5_bouw.py` | the build (below), plekken/hal5.json, a light pass (glowing inlays where a route cell would stay < 7) |
| `hal_5_check.py` | the checks on the written tiles |
| `hal_5_foto.py` | pictures with foto10 (the approved renders' ray tracer) |
| `src/.../zone10/hallen/Z10Hal5GameTests.java` | gametest `kathedraal` (batch `z10_hal5`) |

## 2. What is built (world coordinates)
- **Het Bergeshart** (5091.5, -3281.5): hexagonal spire y 71..206 (r 8 -> 10.6 at 92 -> 8 at 150 -> point), core pearlescent froglight behind
  pink stained glass, magenta glass on the facet edges; 10 side crystals branching from y 84..140 (never over the arena), small crystals
  round its foot (not on the south/arena side), iron collars at y 99..101 and 106..107 where the drill booms go in.
- **The platform** (round, middle 5091.5, -3263.5, r 31.5, stand 71) on the pillar, flaring out over the lava (basalt underside, a band
  of glowing dots in its rim face). Dark tiles with a loose grid of glowing inlays; the **arena of the heart fight** round
  `zone10_hartplatform` (5091, 71, -3251): free and flat to r 14+ (the heart's foot is 22 away), floor rings at r 7 (white, with 4
  glowing spots = the warm spots), r 11 (black, 3 iron sockets at 30/150/270 deg = the pipes) and r 14 (amethyst = the edge),
  matching Z10BazenPlekken (HART_STRAAL 14, pipes at 11, warm spots at 7). Wall railing with lantern posts round the deck.
- **De Hartbrug** x 5087..5095 (walk 5088..5094), z -3232..-3158: flat deck at stand 70, half step 70 -> 70.5 -> 71 onto the platform,
  three arches on two piers in the lava (z -3212, -3192), wall railings with lantern posts every 8, glowing dots in both deck sides, a
  calcite centre line with inlays; the forecourt meets the ring path on the south rim. **Steentje 13** (5094, 70, -3205) under the
  railing.
- **De Mikabrug** (x 5089..5093, north rim -> platform): the drill crew's grey catwalk (stand 71, slab onto the ledge), two blackstone
  trestles into the lava, gap in the platform railing.
- **Ring path** round the whole chasm on the ledges (4 wide, 6..10 from the chasm's edge, white calcite edges, glowing inlays every ~5,
  crystal lamps outside every ~12) + spokes: gallery 3-5 mouth (past the campfire), the bridge forecourt, the stage, the bed, the tower
  feet, the Mika catwalk, gallery 5-6.
- **Eight pink crystal columns** out of the lava at the rim up into the vault (hex, glow rings every 9 + a glowing vein on every other
  face, capital flaring into the vault) at 10, 55, 100, 140, 215, 250, 290 deg from the middle, plus the west column (4979.5, -3263.5)
  with **De Zuiltrap**: a spiral of half steps (r 8.3..11.6, pitch 24, slope <= 0.47 on the inside so never a full step) from a landing
  at ledge level (`zone10_zuiltrap` 4970, 70, -3263) to the top (170); railing with glowing posts; **Het Hartbalkon** (4994, 155,
  -3266: a white balcony on a crystal bracket facing the heart, uitkijkpunt); **steentje 15** on the top step (4974, 170, -3256);
  **the rups** (`zone10_rups` 4984, 110, -3272, a small crystal beside the step, 40 up).
- **Three Mika drill towers** (`zone10_boortoren_1..3`: 4972,70,-3302 / 5205,70,-3340 / 5190,70,-3210): blackstone lattice 7x7 to 113
  with braces, a grey winch house 114..120, a boom (grey, iron collars every 10) from the winch house into the heart ending in a drill
  bit inside the crystal; at the foot on the path side the **boorkop** (an iron/blackstone drill head on a slab cradle) with the anchor
  in front, a lantern post, the engine house on the far side; **Persleidingen** (grey pipes on legs, y 80): towers 1 and 2 straight
  into the nearest wall, tower 3 along the north side of gallery 5-6 toward hall 6 (it stops where hall 6's columns begin, at about
  (5298, 91, -3186): VERZOEK hal67). Boorknechten exactly: `zone10_parmezaan`, `zone10_ricotta`, `zone10_feta` next to the drill heads.
- **De Kristalreus' bed** (`zone10_reuzenbed` 4928, 70, -3212; west rim): a flush mosaic of pink shards with a calcite pillow (r ~9.5),
  the fight circle r 16 kept clear, a ring of leaning shards (r 18..24) with an opening toward the chasm (spoke to the ring path),
  crystals hanging from the vault over it. **Steentje 14** (4913, 70, -3211) at the head end.
- **Kristalstemmen stage** (`zone10_kristalstemmen` 4986, 71, -3150; south-west rim, a round stage r 5.5 with a slab ring): seven white
  crystals (calcite/quartz with glowing grains, lilac tops, amethyst cluster tips; heights 8..14) in an arc at r 11 toward the heart,
  `zone10_kristal_1..7` at their feet (the game aims at +3); **Zoemtoon** (`zone10_zoemtoon` 4992, 70, -3162) hides between crystals 3
  and 4. Spawner check: wezens' `kath_e` point (~5048, -3145) is 60 away.
- **Campfire** `zone10_kampvuur_kathedraal` (5105, 70, -3142): south rim between the gallery 3-5 mouth and the bridge; basalt ring,
  log benches, barrels, lantern post, a sign ("Even zitten. Het hart klopt nog. Langzaam.").
- **Eight drill holes** (kk3) carved 2 high into the foot of the walls, a glowing patch in the floor in front: `zone10_boorgat_1..8`
  (the stand cell in front of each; vondst radius 3): 4993,-3113 / 5068,-3110 / 4891,-3176 / 4931,-3326 / 5063,-3425 / 5233,-3411 /
  5284,-3275 / 5209,-3162 (all y 70).
- **Gloeimos** (plukken, BOUWPLAN10 3.3): four patches of moss block + moss carpet + glow lichen on the ledges, off the paths, round
  (5135,70,-3400), (5232,70,-3290), (4930,70,-3300), (5000,70,-3125).
- **Crystals**: eight big spires out of the lava (45..95 high, with 2 side crystals each), ~70 clusters on the ledges near the routes
  (small near the path, bigger further out). Far walls and the vault stay the land's plain rock with its glowing dots (FPS, 8.1).
- **Galerij 5-6**: a 6-wide paved path up the ramp (half-step floor of the land kept, glowing inlays every ~4 on full blocks only),
  lantern posts both sides every 7, the grey pipe of tower 3 along the north side, chalk signs ("< SOEP (Kolenpan, Onderdak)", "Niet
  roepen. Ze horen alles. - het verzet"); **Het Laatste Kampvuur** on the north side halfway: campfire `zone10_kampvuur_laatste_vuur`
  (5268, 74, -3197), `zone10_laatste_vuur` (5267, 74, -3195), a wool A-frame tent against the north side (open at the hall end), the
  kettle (water cauldron under a crossbar on two fence posts, a chain down to it), spruce benches, barrels, two lantern posts, sign
  "HET LAATSTE KAMPVUUR / laatste warme plek voor de Pers". `zone10_gal_56` (5252, 72, -3198) on the path.
- **Light** (BOUWPLAN10 4): pink from the heart, columns and crystals, white/amber lanterns on the routes, the lava below; no lava
  touched (still source blocks 6..11; piers, trestles, columns and spires stand in it); the chasm stays sealed.

## 3. Anchors and areas (`plekken/hal5.json`, "gebouwd": true)
Anchors: zone10_bergeshart, _hartplatform, _hartbrug, _kathedraal (5060,70,-3164, south ring path), _boortoren_1..3, _reuzenbed,
_zuiltrap, _hartbalkon, _kampvuur_kathedraal, _kristal_1..7, _kristalstemmen, _steentje_13..15, _laatste_vuur,
_kampvuur_laatste_vuur, _gal_56; exact spots of verhaal's own ids (allowed by Z10VerhaalPlekken: "a hall slice that puts the very same id
... wins"): npc zone10_zoemtoon, _parmezaan, _ricotta, _feta; poi zone10_rups; finds zone10_boorgat_1..8. Not set (verhaal's relative
default is fine): zone10_kristalreus (bed + 4 south, on the bed), zone10_emmentaler_na (campfire +5,-3, free floor).
Areas: zone10_kathedraal (the land's oval, unchanged), zone10_hartbrug (now an OVAL round bridge + platform: 5091,-3232, richting 90,
128 x 68, y 60..130, rust), zone10_reuzenbed (round r 24 at the bed, baas), zone10_gal_56 (strip A->B, half 15), zone10_laatste_vuur
(round r 13 at the camp, rust).

## 4. Checks (`_cache/hal5_check.txt`)
- fluids: 0 fluid cells with air beside or under them; no lava above y 11.
- skin: the hall's air is one closed space (13.4 M cells as in the land); the only cells of the mountain's hollow inside in it are the
  82 carved drill-hole cells (a leak would add millions).
- walking (runs, steps <= 1, from the gallery 3-5 mouth): 37/38 anchors reached; the 38th is `zone10_bergeshart` (inside the crystal,
  by design). Crystal feet and campfires are checked from a free cell next to them.
- half steps: 0 full-block rises inside the built routes (bridge, platform, catwalk, spiral stair, balcony, paths, stage, gallery).
  The "route heads" list (~53) is only the tops of the stair's glowing railing posts and stand cells on decoration next to a route.
- light: 99.9 % of 13 112 route cells >= 7 (median 12); the ~18 dark cells are single cells at the gallery 5-6 end and next to the
  stair column. Anchors: drill holes 14, towers 11-12, balcony 9, bridge 13, arena 14, stage 14, steentjes 8-12.
- tile diff: 35 tiles (tx 76..82, tz -54..-49), 115 945 cells changed, 0 cells outside this slice's columns; tiles 2.91 -> 3.20 MB
  (.nbt), 910 k -> 987 k blocks.
- verbind + vrijpad on the written tiles (vrijpad removes nothing).
- Gametests: see 6.

## 5. Deviations from the design / renders
- The heart stands on the NORTH half of the platform and the fight arena is the south half (the wezens heart is a 5.3-block entity at
  `zone10_hartplatform`; with the built crystal on the anchor the fight would happen inside it). The bridge arrives at the arena.
- The towers stand on the rim (BOUWPLAN10 2.6, contract anchors) and reach the heart with long booms clamped into it (render: towers
  close to the heart). Their pipes: towers 1 and 2 go straight into the nearest wall, tower 3 along gallery 5-6 (BOUWPLAN: "through the
  east wall to hall 6").
- Het Hartbalkon is a balcony on the stair column at 155 (contract guess 150 over the chasm); the stair goes on to 170 for steentje 15
  (the vault over the column is 183..208, so 200 was not possible).
- Kristalreus' niche: built of shards on the west rim instead of carved into the wall (no carving into the shell).
- The column crystals are opaque pink with glowing rings/veins (only the heart uses glass), for FPS.
- Grauw before hq06 / pink after (BOUWPLAN10 2.6 "per speler"): the blocks show the restored pink; the per-player grey needs a client
  colour layer for hall 5 (`Z10Stand.grauw(p, 5)`), which no slice has yet (VERZOEK below). Moving drills / stopped drills with candy
  heads are client decor of other slices.

## 6. Tests
`GUHS_SLOTS=2 gradle_slot.sh ... compileJava kaartPak runGameTestServer --offline -Pgt=Z10Hal5GameTests,Z10ContractGameTests`
(log `guhs_vw_tools/z10hal5/gametest1.log`): **all 8 required tests passed** (z10_hal5.kathedraal + the Z10Contract tests, incl. `plekken`:
anchors in their areas, steentjes 13..15 in hall 5).

## 7. VERZOEKEN
| to | what | why |
|---|---|---|
| integrator / hallen | a per-player grey layer (or decor swap) for hall 5 until `zone10_hart`: Z10Stand.grauw(p, 5) is 2 before, 0 after; nobody draws it yet | BOUWPLAN10 2.6 / 4.1 "grauw met roze puntjes tot hq06" |
| hal67 | tower 3's grey Persleiding (r 1.6, y ~91) stops at the edge of hall 6's columns near (5298, 91, -3186), along the north side of gallery 5-6 (offset 10 north of the axis): continue it into the Pers if you like | "Persleidingen door de oostwand naar hal 6" |
| leven | gloeimos patches for the plukken group (moss_block floor) round (5135,70,-3400), (5232,70,-3290), (4930,70,-3300), (5000,70,-3125); use own anchors (Zone10Haken.EIGEN) or zone10_kathedraal / zone10_boortoren_2 / zone10_boortoren_1 / zone10_kristalstemmen as the group's spot | BOUWPLAN10 3.3 (lv 76) |
| wezens | the hall's spawner points (`kath_a..e`) all land on ledges; `kath_d` (5139,-3174) is on the main route by the bridge head (fine, wild) | info |
| verhaal | Zoemtoon, the boorknechten, the rups and the 8 drill holes have exact spots in hal5.json (same ids as your table) | so the relative defaults are not used |
