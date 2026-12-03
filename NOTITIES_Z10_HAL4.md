# Zone 10 hall 4 Het Vergeten Rijk (slice hal4, branch 125-z10-hal4)

De Koningslaan (variant A) with the statue of B as its end, built on the land (125-z10 = ae8d73721) as map tiles.

## Build and check
```
python tools/vadsrijk/zone10/hal_4.py [--droog] [--geen-pass] [--geen-keur]     # ~2 min, one process ~2-3 GB
python tools/vadsrijk/zone10/hal_4_foto.py <map> [--klad] [hal4_breed hal4_ooghoogte hal4_eerste_koning hal4_schaal ...]
```
- Builds from the LAND's 30 tiles (tx 74..78, tz -48..-43), copied once from git (`ae8d73721`) to `tools/vadsrijk/_cache/hal4_basis/`:
  rerunnable and idempotent. Writes only the changed tiles (24), then verbind + vrijpad on them, and `plekken/hal4.json`.
- Rules inside the generator (`handhaaf`): the hall's cavity = the air connected to the lane (flood fill on the land tiles); new blocks only
  in the cavity or at most 2 into its skin; a carve never opens the mountain's empty inside (refilled until closed: the corridor start at
  the wall needs 6 blocks back each run). The whole window is hollowed (only blocks with a see-through neighbour stay).
- Checks (log `guhs_vw_tools/z10hal4/bouw.log`, `keur.txt`):
  - walk without jumping (kit keuring) from the secret stair (TRAPMUUR): all 38 walking anchors reached running, 0 errors;
  - with the heel door box filled the lane is NOT reached from the stair (the door is the only way in): JA;
  - light >= 7 on every route cell (20 079 stand cells: lane, stairs, plinth top of Ikwil III, mantelpad, sleeve stair, bowl, store room,
    kitchen, guard house, the dig, the paths, the corridor, the land's stair in this window): min 7;
  - tile diff against the land: 309 535 cells changed, all inside the hall's oval (rho <= 1.08) except 15 on the secret stair
    (its lights and the kerf sign); 0 in other halls.
- `bereik10.py` (land's walk graph over all zone-10 tiles, `guhs_vw_tools/z10hal4/bereik10.log`) says hall 4 "not reached": its
  `PASS_WOORD` contains `"air"`, which also matches `..._stairs`, so every stair block reads as a hole (the plinth stairs of Ikwil III).
  With stairs as solid (`bereik10_trapfix.log`, a scratch monkeypatch, nothing changed in the land's tool): the lane is REACHED from the
  entrance plaza via Schacht 13, and without Schacht 13 hall 4 is cut off (good). Its point `vergeten_zij` (a 0, b -60) now lies in the
  base of a column (the side floor round it is reached). See VERZOEKEN.
- Gametests: `Z10Hal4GameTests` (anchors in hall 4, special areas, the door box and its way back, the drawn door) + `Z10ContractGameTests`;
  log `guhs_vw_tools/z10hal4/gametest*.log`.

## Files (all own)
| file | what |
|---|---|
| `tools/vadsrijk/zone10/hal_4.py` | the hall: window, lane, statietrappen, kings, heel door, First King, kitchen, empty plinth, guard house, dig, gates, columns, ruins, tablets, paths, echo stage, stars, light, rules, writer, checks, hal4.json |
| `tools/vadsrijk/zone10/hal_4_beeld.py` | the statue generator: `Beeld` (a local frame on a Venster; ellipsoids, tapered capsules, boxes, columns with folds; fold-stripe and band materials), cat heads (cheeks, muzzle, nose, eyes open/closed, ears, whiskers), crowns, `zittende_koning`, `staande_koning`, a 5x7 stone font |
| `tools/vadsrijk/zone10/hal_4_foto.py` | pictures with foto10 (the approved renders' ray tracer + hall light, exposure 1.9 as the approved renders) |
| `src/main/resources/data/guhs/vadsrijk/zone10/plekken/hal4.json` | generated: 43 anchors (+ `wat`), 4 areas |
| `zone10/hallen/Z10Hal4.java` | the look of the heel door (9 cells in the middle of the door box), the list of hall-4 anchors |
| `zone10/hallen/client/Z10Hal4Client.java` | draws the heel door shut per viewer (client blocks only, flag `zone10_hiel_open`; like the drawbridge of zone 7) |
| `zone10/hallen/Z10Hal4GameTests.java` | `-Pgt=Z10Hal4` |
| shared: `zone10/hallen/client/Z10HallenClient.java` | one line `Z10Hal4Client.init();   // z10-hal4` |

## What stands where (hall frame a along the axis toward the north-west, b to the left; lane y 14, side floors y 20)
- **De Koningslaan**: dark paving, a polished runner with chiseled borders, a lattice of glowing tiles (light-blue glass over sea lanterns)
  and two glowing edge lines; a cornice on the 6-high lane edge. Statietrappen (half steps) at a -70, -2 and 125 on both sides.
- **Six seated kings** (pairs at a -104, -38.5, +32; b +-50 = their seat front; plinths from the lane edge back to the rising wall, top
  y 28): Ikwil VI (+b) and V (-b) at the entrance end, IV/III, II/I toward the First King. Cats: ears, gold eyes with slit pupils, calcite
  muzzle and whiskers, crown with a glowing jewel, a tail round the plinth, paws with toes; dark robe with folds, a tuff cape, stone fur
  (stone bricks/andesite), a gold bowl on the lap held by both paws: radius 21 (VI, a pond), 18, 15.5, 13, 11, 9 (I). In front of every
  plinth a stele (world-aligned) with a gold/calcite relief of his deed and the inscription sign, two braziers with soul fire.
- **The heel door** (Ikwil III, -b, pair 2): the land's stair reaches the wall at (5007, 31, -2902); from there a 3-wide corridor (half
  steps, 31 -> 29) runs 49 blocks through his throne (gang door de troon) to the cell behind the door box; the box `zone10_hiel` +-1 is
  free air (Z10Barrieres); out through the outer side of his right paw onto the plinth top (stand 29); stairs down along +a to the side
  floor. Gold lintel and chiseled jambs. `Z10Hal4Client` draws a stone door in the box's middle for whoever has not knocked.
- **Koning Wiewil** (a 90, on the axis; white stone: calcite / polished diorite / smooth quartz): round plinth r 31 (top 21) with a
  balustrade, a frieze of little gold bowls and a grand stair to the lane; standing, robe with deep folds and a hem, gold belt and clasp,
  arms raised in wide sleeves, closed content eyes, a circlet; the bowl (a pan, rim y 178 = 4 under the lowest ceiling over it, r 25).
  **Mantelpad**: 3 wide, half steps (slope 0.30), 2.7 turns round the robe from the plinth top, 5 rest landings, diorite balustrade with
  soul lanterns, ends at a door into the right sleeve; a spiral stair inside the sleeve (14 per turn) up to the bowl floor (y 170); inside
  the bowl `WIE WIL ER NOG` on the inner rim with a half-chiselled `IK` in front; a ledge at rim height (half steps up) and a small pulpit
  through the front of the rim with an iron-bar railing: the uitkijkpunt `zone10_schaal` (y 178) looks down the whole lane.
- **De Koninklijke Voorraadkamer** inside his plinth (13 x 11, y 14..18): empty shelves, three open barrels with signs GOUD / MEER GOUD /
  NOG, the note (INVENTARIS: NIKS. GET. IKWIL VI / plus een kruimel. / Weg.), a glass vitrine on a pedestal; `zone10_schat_voorraadkamer`
  is the free floor in front of it (SchatKistjes puts the chest there). Reached through **the third old gate** at the back of the plinth
  (+a; chiseled frame, a stone Mika head with gold eyes above).
- **Het Koningsvuur**: a lit soul campfire on the lane 20 in front of his stair, a ring of low seats.
- **Het Keukentje** behind him (a 147): a roofless ruin of mud bricks, a cold hearth (cauldron, coal; no campfire: every campfire is a
  checkpoint), the cooks' table with empty pots, shelves with jars, the kitten's corner (a worn blanket, a tiny empty bowl), the charcoal
  drawing at knee height on the back wall (a kitten whose crown slides over its ears); steentje 11 under it.
- **De lege zevende sokkel** at the start of the lane (a -150, on the axis): a king's plinth with nobody on it, the stone cushion with gold
  tassels and the small round dent with five points, 15 stairs up from the lane, the sign KONING IKWIL DE ZEVENDE. **Het wachthuisje**
  (7 x 7, door to the lane, the aflosrooster on the wall, a stool, a spear) and **Juffrouw Stoffer's dig** (lectern, barrel with her one
  warm lantern, a crate, carpets) on the lane beside it.
- **Oude poorten 1 and 2**: free-standing gateways on the side floors (a 70, b +-62) with a stone Mika head on both faces; paved paths with
  soul lanterns from the stairs past the gates to the back of the First King.
- **Columns**: 8 floor-to-ceiling (r 6.5, base, capital), two broken (drum on the floor); cold crystals on them.
- **Ruins** of the old town in the side-floor gaps (6; the kings fill most of the side floors), tablets 1-4 and 7 in them.
- **Echospel**: a flat round stage (r 6, calcite ring) on the lane at a -2 between the second and third pair (`zone10_echospel` = the
  middle; the bells stand 3.2 in front).
- **Light**: lane glow, soul fire at every king's feet, soul lanterns on paths and the mantelpad, ~2 200 sea-lantern stars in the ceiling
  above y 110, 90 crystals (light-blue glass round a sea lantern) on the upper walls, and hidden light blocks: ~970 as a soft skin in
  front of the statues (else they are black in the game) and ~2 000 on routes. One warm light only: Stoffer's lantern. No lava.

## Deviations from the design / renders
- Positions: the contract guessed the First King at a 146; the ceiling there is ~160, so he stands at a 90 (rim y 178, 164 above the
  lane instead of ~175) and the pairs moved to a -104 / -38.5 / +32 (the heel door at a -21.5 fixed Ikwil III). All anchors are new (hal4.json).
- **zone10_trap_onder moved** from the side floor (4988, 20, -2890) to the corridor behind the door (4966, 29, -2872): the land's last leg
  (an open ramp to the side floor) went round the door; now the stair runs through the throne and the door is the only way in (checked).
  The land's ramp is inside the throne now. Z10Barrieres sends a shut-out player there (outside the box, 4 from it).
- Wiewil in white stone (the approved render had all statues dark): the giver stands out at the end of the lane; the Ikwils have dark robes,
  grey fur and gold.
- The mantelpad ends in a stair inside the right sleeve (the raised arms leave no outside way to the bowl); the bowl has a ledge and a
  pulpit (the rim would hide the lane).
- Wachthuisje and the dig stand on the lane: the side floors at the entrance end are closed in by the plinths of VI and V (those two
  pockets, a < -131, are not reachable and stay empty).
- The story reliefs are the six steles (bowls growing, guhs leaving, a cracked heart, an arrow down, two bowls, a bowl and a question)
  and the kitchen drawing; no murals on the far walls (BOUWPLAN 8.1: simple far walls).
- Few ruins (6) and two gates on the side floors: the kings take most of the side floor.

## VERZOEKEN
| aan | wat | waarom | stand |
|---|---|---|---|
| verhaal | the exact spots of its hall-4 ids are in hal4.json: `zone10_nogsteeds`, `_stoffer`, `_galmvijf`, `_bikkel_rijk`, `_poortbeeld_1..3` (on the floor in front of each gate; the stone heads are decor above), `_krijtje`, `_wachtpost`, `_vaandel`, `_tablet_1..7`, `_lessenaar` | the offsets from the contract anchors landed inside statues | done here, check |
| verhaal | the third gate / store room is open air; if the room must stay shut until vr2, a per-player `Z10Deuren` row on the passage (3 wide, y 14..17, at `zone10_oude_poort_3` -2 along the gate's axis) | "de poort gaat open als je niets pakt" | open |
| spelen (via coordinator) | `zone10_echospel` added (new id, asked for) | Het Echospel | done |
| integrator | `zone10_trap_onder` overridden (see above); tiles written: tx 74..78 x tz -48..-43 (24 of 30); 15 cells on the land's stair (lights, kerf sign BIKKELTJE WAS HIER) | merge | open |
| integrator | one line in the shared `Z10HallenClient.init` (`// z10-hal4`) | the heel door per viewer | open |
| land / integrator | `bereik10.klassen`: match `minecraft:air` / `cave_air` exactly instead of the word `air` (it hits `_stairs`), and move the test point `vergeten_zij` off the column (e.g. a 0, b -45) | hall slices use stairs | open |

## Look at this in the test client (zones open 10, `/guhs vadsrijk zone10wereld plek <id>`)
1. `zone10_trap_onder`: the corridor through the throne, the door (shut until `zone10_hiel_open`, open after), coming out on Ikwil III's plinth.
2. `zone10_koningslaan`: walk the lane; are the kings readable (faces, whiskers, crowns, bowls) and is the light right (F3 light level)?
3. `zone10_eerste_koning`: the mantelpad (half steps, landings), the sleeve stair, the bowl and the pulpit (`zone10_schaal`).
4. `zone10_keukentje`, `zone10_voorraadkamer`, `zone10_lege_sokkel`, the gates.
5. FPS in the lane with 16 chunks (many glass/lantern inlays, ~3 000 hidden light blocks, big statues as shells).
