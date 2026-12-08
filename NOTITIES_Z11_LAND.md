# Zone 11 Het Keizerrijk: the land (slice land, branch 126-z11-land, base 3886d0b47)

## HERVATTEN
- **Klaar:** the whole ground of zone 11 in 517 tiles (land I-IV, Kammen, coast, four walls with towers/merlons/gates/empty ring
  settings, Burcht shell + throne castle, Schaal, six Vadsleidingen with track, roads, street grid, great stair + aisles, Kaarsvet's
  cellar shell, trees); `126-z11` merged (03b1f8c9c, no conflicts); after it: `Z11Wereld.BIOMEN` (keizerrijk, keizerrijk_schaal;
  "biomen" out of WACHT), return portals in three camps (Kaarskelder, Lekke Buis, Laatste Tree), the six villages and the Plein van de Wachtrij, De Grenspoort's door slab air in the
  tiles, kleur's tint11 run, stapjes.zone_van uses inKeizer in the shared tiles, land.json in the contract format.
- **Bezig:** niets.
- **Volgende:** a rebuild = `python tools/vadsrijk/zone11/alles11.py` (order matters: maak11 wipes our columns, so portals, door
  slab and tint come after it).
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline
  -Pgt=Z11LandGameTests,Z11ContractGameTests,Z8ContractGameTests,VastelandGameTests,VadsrijkGrootteGameTests,VadsrijkPatchGameTests`,
  log `guhs_vw_tools/z11land/gametest3.log`: 29 tests, 28 green; the one red is `elkeVeiligeZoneHeeftEenPortaal` for zone 10's
  `zone10_steiger` and `zone10_dorp_dieptal` only (zone 11's towns all have a portal now).
- **Verzoeken:** section 7.

## 1. Build (all in tools/vadsrijk/zone11; one process at a time, ~4 min in all)
```
python tools/vadsrijk/zone11/bescherm11.py   # once: the Keizerrijk columns zone 10's slices built on later (hall 7's square): never written
python tools/vadsrijk/zone11/plan11.py --beeld   # ~70 s: heights, classes, network per column (_cache/z11_plan.npz)
python tools/vadsrijk/zone11/maak11.py       # ~2 min: the 517 tiles (+ _cache/z11_leidingen.json: the pipes' track)
python tools/vadsrijk/zone11/plekken11.py    # data/guhs/vadsrijk/zone11/plekken/land.json
python tools/vadsrijk/zone11/alles11.py      # all of it in order, + portals, door slab, tint11, diff11 --herstel, checks
checks: bereik11.py (reach without jumping), diff11.py (only zone-11 columns changed vs 3886d0b47)
pictures: kaart11.py <png> [--box ..] [--snede x1,z1,x2,z2,y1,y2], foto11.py <map> [--klad] z11_overzicht z11_ring1 ...
```
Needs `_cache/z10_plan.npz` + `z10_basis.npz` from zone 10's land slice (copied from guhs_vw_z10_land; plan10 must NOT be rerun on
the current tiles, see NOTITIES_Z10_LAND 2). Rerun-safe: maak11 reads the committed tile, rebuilds only `mine` columns (plan10 soort 2
minus bescherm11) plus wall heads in the sea next to our coast, and puts every other column back exactly (also after hollowing).

| file | what |
|---|---|
| `vorm11.py` | (zone 10's part unchanged) + the ring function `ring_van(x, z)` (1-4 land, 5 Burcht + Schaal: r <= 156 or the throne castle), `ring_kaart()`, terraces `stad_niveau`, treads `trap_niveau`, `kom`, `burcht_ring`, `burcht_torens`, `muur_voet`, `muur_top`, TROON |
| `lay11.py` | layout: villages, fields, plots of land II-IV, roads, the six pipes, the stair (axis, profile, landings) |
| `plan11.py` | columns: mine, ring, H (half blocks), class, network, no-tree mask, plot ids |
| `bouw11.py` | pipes (track levels on straight cells for vanilla ascending rails), trees, cellar |
| `maak11.py` | the tiles: ground, ditches, cellar, trees, pipes, walls/towers/gates/panels, Burcht/throne/Duimpoort, gate passages, deck/rails/stairs |
| `plekken11.py`, `bereik11.py`, `diff11.py`, `kaart11.py`, `foto11.py`, `bescherm11.py` | data and checks |

## 2. What is there (world coordinates; y = stand height)
- **Land I** (y ~86-100): zone 10's hills kept, odd knobs flattened; six flat village floors (Zuchtdorp 48, Grauwbroek 44 in a
  polder of 112 with still-water ditches one block deep, Stilleveen 54, Mageroord 40, Holle Hoeve 40, Kruimelkuil 40 on the floor of
  a pit 7 deep, r 88, with an orchard of pale trees east of the village), 10 fields (dirt/coarse dirt furrows), the meadow of De
  Uitgeholde Kudde (r 70), De Rietkop (rock head, top ~104) by De Uitmond, a sunken road from zone 10's bank (5737,65,-2648) up to
  Kaarsvet's cellar, roads (5 wide, half steps) between the Grenspoort square, villages, cellar and gate 1. Bare trees: stripped
  pale oak with a few persistent pale-oak leaves at the branch tips (the tint source for kleur: invisible grey until freed).
- **Kaarsvet's cellar** (zone 10 did not build it): room 15 x 11 x 5, floor y 81 under (5752,-2712), open stair (3 wide) up to the
  plain at z -2698, smoke hole at (5757,-2715). Empty: land1 furnishes.
- **Land II** flat y 100, paved; lanes from gate 1 past the stations to gate 2 and Pompstation Oost.
- **Land III** 8 terraces of 3 (104-125), a ring street (5) on the outer edge of every terrace, radial streets (7) every 6 degrees
  (gates 2 and 3 open onto one) with 6 half steps at every terrace edge; four round special plots (Loket, Stempelpaleis, Plein van de
  Wachtrij, Omroeptoren) flattened at the terrace of their centre; 288 city plots (the blocks between the streets).
- **Land IV** 11 treads of 2 (128-150); the great stair (20 wide; axis from just inside gate 3 radial, across, radial into De
  Duimpoort): 11 rises of 4 half steps, 10 landings ~13 apart (offering bowl spots in land.json); aisles (5 wide) every 12 degrees so
  every tread is walkable; the path round the castle at r 191 to Kamp Laatste Tree; De Vingerwacht's own terrace (+2) with a spur;
  De Grijpkazerne strip (r 166-184, th 204-218) with a forecourt to the stair; the Duimtoren plot.
- **Walls 1-3** level tops (122 / 130 / 160), stand from the ground (or the sea floor, up to 24 into the sea), merlons on the outer
  edge, a round tower (r 9, +12) every 110 blocks of wall (not within 34 of the gate), at each gate two gate towers (+16) and a
  panel above the passage with the EMPTY RING SETTING (a round groove r 6.6-8.6, centre left solid for the emblem). Gate passages
  are air (17 x 15 / 17 x 19 / 17 x 25; gate 2 ramps 100 -> 104 and gate 3 125 -> 128 inside the passage).
- **Burcht** (rough, solid shell: hollow tile skin; regenerate from vorm11 when carving): ring r 118-156 y 146-212 + merlons, 8
  towers r 11 to 240 with roofs to 250; the throne castle (frame at r 137, 45 deg; 68 x 76 to 250, two towers to 272 + roofs, the
  high tower to 292 + roof to 302, the small gold crown 302-305), a balcony slab y 175 over the bowl, a door stub. De Duimpoort:
  gate towers to 230, arch 176-196, panel with the ring setting (centre y 214), passage 18 x 26 from r 173 in to De Poortkamer
  (rough room, r 126-146, y 150-176).
- **De Lege Schaal** r 120, rim 150, bottom 70: bands of smooth stone / polished andesite with slabs (smooth), grey concrete floor.
- **Vadsleidingen** (5 thick on trestles every 8, 3 free cells under): pers_1, pers_2 out of the mountain face north of the
  Grenspoort square, rivier_zw / rivier_z (through Kruimelkuil) / oostkust as intakes on the bank, noordwest out of the Kammen;
  through the village pumps (5 villages; pers_2 passes none) and the stations, through the walls (iron-bar collar on both faces; the
  track stops 3 before every wall), over the castle ring and down a spout into the bowl. Deck = top slab, rail on it (shapes computed,
  ascending only on straight cells). Crossing stairs (stone brick stairs, 3 wide) every ~60 cells in land I/II where free; slab ramps
  next to every station/camp in land II. Track points every 4 cells in land.json `leidingen`.

## 3. Checks (logs guhs_vw_tools/z11land/)
- maak: 517 tiles, leaks 0. `diff11`: 517 tiles changed, ~1.53 M columns, **0 columns that are not zone 11's**.
- `bereik11` (stand heights in half blocks, a step only if <= 1/2, head room, no swimming): see maak6.log; with the gate passages
  taken out land I / II / III / IV / Poortkamer are separate; zone 10's De Uitmond and the Grenspoort square join the network.
- `plan11`: network steps > 1/2: 0.
- stapjes.py: a dry run over the 517 tiles (opt-in hack, reverted) suggested 27 000 stairs, 98 % on wall merlons, towers, the bowl,
  the rim and the tread risers (not routes); the routes themselves are half steps by construction (plan) and proven (bereik11).
  So stapjes is NOT run on zone 11 (it would turn merlons and the bowl into stairs); the land builders' own buildings: their checks.

## 4. land.json (data/guhs/vadsrijk/zone11/plekken/land.json, "gebouwd": true)
- `plekken`: 80 ids of contract.json the land knows (gates + outside spots, walls, camps + their campfires, villages + pumps,
  stations, city plazas, the Kleurkelder (cellar floor = plot floor - 6, land3 digs it), stair foot/top, 10 offering bowls, trede900,
  plots of land IV, De Poortkamer, raid/finale entrance spots in it, the balcony, the Schaal, the crown).
- `gebieden`: 32 areas with the real shapes (contract's soort/lv/ring/biome kept); `zone11_kammen` a box west of x 5735 (it
  overlapped land II); the land rings and wall bands left to the contract.
- `muren`: contract format + `lijn` (the real line every 8 blocks); `wiebel` is the real max wobble (19 for walls 1-3; the contract
  had 4 for walls 2 and 3), `koppen` the two ends in the water; Muur 4 = straal 160 (gate box over the gate towers, behind = r < 154).
- `kammen`: outline (92 points) + vanafY (land I's highest ground + 6, at least 112).
- extra: `percelen` (land1 21, land2 8, land3 288 + 4 plazas, land4 7), `leidingen` (track, stops, stairs, ramps), `poorten` (door
  plane centre at the outer face, width/height/angle, ring-setting centre and radii), `ringvorm` (centre, radii, wobble formula).

## 5. Plots for the builders (see land.json `percelen` for all)
| land | plot | where (x, y, z) | size |
|---|---|---|---|
| 1 | 6 villages | Zuchtdorp (5935,~91,-3010), Grauwbroek (6060,..,-2760), Stilleveen (6330,..,-2840), Mageroord (6610,..,-2900), Holle Hoeve (5805,..,-3300), Kruimelkuil (6240,..,-2620) | r 48/44/54/40/40/40, flat; pump spot on the pipe |
| 1 | Kaarskelder, Poortvuur, meadow, orchard, Rietkop, 10 fields | see land.json | |
| 2 | stations + factories + Lekke Buis | Grote Pomp r 44, Zuid/Noord 40, Oost 38, Stempelfabriek 36, Pluismolen 28, Kaasgasketels 36, Lekke Buis 20; y 100 | flat paved |
| 3 | 4 plazas + 288 city plots | Loket r 26, Paleis r 36, Wachtrij r 32, Omroep r 16; plots ~13 deep between streets, per terrace; bakery (Kleurkelder), school, Pommel marked | |
| 4 | stair, Laatste Tree r 14, Vingerwacht r 24 (+2), Grijpkazerne strip, Duimtoren r 9, Poortkamer, Burcht | | |

## 6. Besloten zonder vraag
- The pipes' start points moved to where a pipe can come from (mountain face next to the protected square; river/sea intakes on our
  own bank; out of the Kammen); rivier_z goes through Kruimelkuil so five villages have a pump on a pipe (pers_2 serves none).
- The stair axis bends: radial out of gate 3 and radial into De Duimpoort (the render's straight line met the gates at 48 deg).
- Land IV gets aisles every 12 deg so the treads of 2 are walkable in half steps; the rest of each riser stays a full 2-block step.
- Trees: stripped pale oak trunks (bleke stammen) + a few persistent pale-oak leaves at the tips (for the tint: grey-invisible).
- Grauwbroek lies in a flat polder so its ditches are still water; Kruimelkuil's pit is 7 deep, r 88, the village on its floor.
- The Kleurkelder anchor is the cellar floor 6 under the city plot nearest (6640,-3420) (land3 builds the bakery and digs it).
- Return portals also in the six villages and on the Plein van de Wachtrij (stad areas; the user rule "every safe zone a portal").
- Wall ends (`koppen`) = the last point of the wall inside zone 11's box (the barrier rows only work there); the walls run on into the
  sea up to 24 blocks past it. Muur 4 data: straal 156 (outer face), gate spot r 158.
- Muur 1 runs along De Grauwe Kammen to the north coast (buried where the Kammen are higher); `zone11_kammen` area = box x < 5735.
- stapjes.py not run (see 3).

## 7. Verzoeken
- **kleur:** tint11.py also converts grass in columns outside zone 11's own (inside the KX/KZ outline: the mountain foot by the
  Grenspoort square, the river bank): 221 columns; `diff11.py --herstel` puts them back (alles11 does it). Better: limit tint11 to
  `_cache/z11_plan.npz` "mine" (or `VadsrijkZones` logic).
- **land3:** De Kleurkelder's return portal (`zone11_terugportaal_kleurkelder`) comes with the cellar (add it to
  `terugportalen.py` STEDEN/GEBIED + `WereldPatch.PORTALEN` like the other three).
- **land1 / land3:** a return portal stands in every village floor and on the Plein van de Wachtrij (14 from the centre; frame
  positions in `terugportalen.txt`): build round it (the user rule: every safe town has a portal; the gametest checks it).
- **zone 10 (integrator):** `elkeVeiligeZoneHeeftEenPortaal` also names `zone10_steiger` and `zone10_dorp_dieptal` (not ours).
- **contract:** `Muur.wiebel` should be the real wobble (19 for walls 1-3, in land.json); a wobble-aware ring area (vorm "ring" with
  the wall formula, `ringvorm` in land.json) would put the land/stad/trappen borders on the real wall lines. The Kammen barrier:
  `kammen.vanafY` from land.json.
- **kleur:** tint11's ring uses 158 for the castle; vorm11.ring_van uses 156 + the throne-castle box (ring 5). Roads contain some
  coarse_dirt (would become tint aarde); the bowl floor is light/gray concrete below y 74 (r < 121).
- **land1..land4:** the Burcht, walls and towers are solid shapes stored as a hollow skin: carving into them exposes the void; fill
  what you open (or regenerate solids from vorm11). Plots: land.json `percelen`; keep the pipes' footprint (track + trestles) free.
- **rijden:** the draisine track per pipe in land.json `leidingen` (spoor = [x, y, z] rail cells every 4, stops = rail ends before
  walls, hellingen = ramp tops at the stations).
