# HERVATTEN (pause 2026-12-03 ~17:45)
- **Done (commit 38f43fe30 + this WIP commit):** all 776 tiles of zone 10 + 11 land (built, verbind/vrijpad run, return portal stamped),
  land.json, Keizerzone polygon, nevel ways, biomes, hall fog, maak_kaart/terugportalen/WereldPatch/stapjes/indeling wiring, checks
  (bereik10 all REACHED + secrets OK, diff10 OK, 0 leaks), renders in renders-holleberg/bouw/ (6 pictures + top-down map).
- **In progress:** the fix for the only failing gametest (`z10contract.plekken`: "steentje 9 in hall 3: 4"): the stair area
  `zone10_vergeten_trap` in land.json now starts inside the rock (plekken10.py `stair[1:]`), committed in this WIP, NOT yet re-tested.
- **Next steps:** (1) `rm -rf .gradle/configuration-cache`; (2) `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <this tree> kaartPak runGameTestServer
  --offline -Pgt=Z10ContractGameTests,VastelandGameTests > ../guhs_vw_tools/z10land/gametest2.log` (it was queued and stopped for the pause;
  that log is empty); (3) if green, fill section 7 run 2 and report to the coordinator. Nothing else open in the slice.
- **Last test run:** `-Pgt=VastelandGameTests,VadsrijkGrootteGameTests,VadsrijkBiomenGameTests,Z10ContractGameTests,Z8ContractGameTests`,
  log `guhs_vw_tools/z10land/gametest1.log`: 20 tests, 1 failed (the steentje-9 one above), kaartPak 20.09 MB.
- **Open VERZOEKEN:** see section 8 (indeling z11 boxes; zone-11 barriers: coast, above walls, Grauwe Kammen, east flank) and the rows
  added under "land" in guhs_vw_tools/Z10_CONTRACT.md hoofdstuk 8.

# Zone 10 De Holle Berg + zone 11 Het Keizerrijk: the land (slice land, branch 125-z10-land)

Land only: the massif, the seven halls as rough spaces, galleries, gates, the secret ways, the river tunnels, the Keizerrijk ground
with the four ring walls as plain outlines. No buildings, NPCs or decor. Built on `125-z10` (contract 1c2a7b398 merged).

## 1. The mass test (BOUWPLAN10 8.4) and the choice

Four tiles round hall 1 (t_81..82_-38..-37), `tools/vadsrijk/zone10/massa10.py`. Pack bytes = KaartPak's own encoding (dense grid of
the used layers, deflate 9), emulated in Python.

| tile | .nbt bytes | blocks | pack bytes |
|---|---|---|---|
| zone-8 average (300 tiles) | 104 967 | 39 106 | 5 741 |
| zone-8 heaviest | 211 145 | 78 233 | 34 900 |
| hall-1 tile SOLID (every rock block stored) | ~1 820 000 | ~640 000 | ~128 000 (22x zone-8) |
| hall-1 tile, skin only, first try (tile edges not hollowed, per-block material noise) | ~168 000 | ~60 000 | ~31 600 (5.5x) |
| hall-1 tile, skin only, final (hollowed with a 1-block halo, rock picked per 3x2x3 patch) | ~53 700 | ~16 300 | ~11 600 (2x) |

All 776 written tiles: pack 2.22 MB -> 4.39 MB (**+2.2 MB** on the ~16 MB map pack), .nbt in the repo 18.4 -> 27.6 MB. Writing all
776 tiles takes ~2-3 min (one process, ~2 GB).

**Choice (the user: "die berg uit een soort generator, blokjes individueel plaatsen is gekkenwerk"):** the rock comes from a
generator, and no rock mass is stored. `vorm10.py` / `vorm11.py` are the generator (shape data: heightmap + halls + galleries + ways as
formulas, from the approved render scripts); the tiles keep only the skin (every block with a see-through neighbour), exactly like every
other zone of the continent: zones 1-9 are hollow shells too (`wereld/tegels.py hol()`; the game's chunk generator only lays bedrock).
A Java runtime rock generator (approach B as written in 8.4) would save at most ~2 MB more (the skin is ~1 block per column, the same
size as a heightmap) but would make the mountain invisible to every Python checker (bereikcheck, verbind, stapjes, the render pipeline
and the wiki map all read the tiles) and add a second source of truth in `KaartFeature`. So: B in spirit (generated, no mass stored),
the existing tile pipeline as the carrier. If the user still wants the rock filled in-game (it only matters if blocks could be
broken), a fill pass in `KaartFeature` for these tiles can be added later without changing the tiles.

## 2. Build
```
python tools/vadsrijk/zone10/basis10.py --opnieuw   # once: the committed land as columns (_cache/z10_basis.npz, reads origin's tiles!)
python tools/vadsrijk/zone10/plan10.py --opnieuw    # ~2 min: zone-11 ground, mountain heightmap, hollow ceilings (_cache/z10_plan.npz)
python tools/vadsrijk/zone10/maak10.py              # ~2-3 min: 776 tiles + verbind + vrijpad (or: maak_kaart.py --zone 10)
python tools/vadsrijk/zone10/plekken10.py           # data/guhs/vadsrijk/zone10/plekken/land.json (anchors, area shapes)
python tools/vadsrijk/stadsleven/terugportalen.py --stad zone10_onderdak   # the Onderdak return portal (maak_kaart --zone 10 runs all four)
python tools/vadsrijk/zone10/biomen10.py            # biome json's + names (idempotent)
python tools/vadsrijk/zone11/keizergrens.py --schrijf   # VastelandVorm KX/KZ = the new Keizerzone (hand edit of two arrays only)
checks: bereik10.py (walk/swim graph), diff10.py (tile diff), massa10.py [--totaal], kaart10.py <png>, foto10.py <map> <names>
```
IMPORTANT: `basis10.py` reads the tiles in the worktree. Rebuild it only from the ORIGINAL land (git stash/checkout the tiles of
origin/main first), never from tiles maak10 already wrote. maak10 copies the committed columns it does not rebuild, so run a full
rebuild on top of `git checkout origin/main -- <tegels>` of the 776 tiles (list: `_cache/z10_maak.log`).

| file | what |
|---|---|
| `zone10/ruis10.py` | the render scripts' noise (hash3, vnoise, ruis, sm), copied so the shapes match the renders |
| `zone10/vorm10.py` | De Holle Berg: layout (hall frames, galleries, gates), the massif (berg.py variant A + "32 rock above every hall"), hall floors/ceilings, ways (stair, ramps, Schacht Nul, shaft), De Platte Top |
| `zone11/vorm11.py` | Het Keizerrijk: rings, walls, gates (zl.py variant B), the ground per land, De Grauwe Kammen, the river border |
| `zone10/plan10.py` | the columns: soort (0 keep / 1 mountain / 2 Keizerrijk / 3 new river channel), top, ground under the mountain |
| `zone10/maak10.py` | the tiles (halo-hollowed shell), fluids, tunnels, glow placeholders, ring walls, leak check |
| `zone11/keizergrens.py` | the Keizerzone polygon for VastelandVorm from the new ground |

## 3. What exists now (all coordinates world; y = stand height unless said)

**De Holle Berg.** Silhouette A (De Zaagrug) on the real ground: 1 073 000 columns, peaks to y 317, snow above ~236 (+-14) on the
gentler faces and on every top above ~256, warm grey rock on our side, greyer tuff/basalt on the Keizer side, the low foot keeps the
committed surface (grass, trees above the new ground stay). Every column over a hall or gallery has >= 33 blocks of rock above the
ceiling (crowns kept on top: the raised roofs get the render's ridge noise). Nothing above y 317.

| hall | floor | as built |
|---|---|---|
| 1 Onderdak (5246,-2371) | 76, side terraces 80..100 every 4 | ceiling dome to 152; warm shroomlight dots in the ceiling; the return portal (5217,76,-2362) |
| 2 De Glimgrot (5242,-2643) | lake of still water, surface block y 56 (bed 46); shores 57..64 | three islands (bat island to 62, reed islet 59, rock point 70); blue/lilac dots (sea lantern, pearlescent froglight) |
| 3 Dieptal (5145,-2931) | Put 34; terraces 46/58/70/82/94 (bands along both long walls, 10 wide) | north end shelf 58 (gallery 3-5), south end shelf 82 (gallery 2-3); half-step ramps 82->70->58 on the east side (b < 0) |
| 4 Het Vergeten Rijk (4918,-2871) | laan 14 (26 either side of the axis), side floors 20, edges rise to 60 | two half-step ramps 20 -> 14 (local a = -60 and +60, east side); cold blue dots; ONLY via the secret stair |
| 5 De Kristalkathedraal (5091,-3268) | rim ledges 70; chasm floor 6 with still lava 6..11 | rock pillar (radius ~16) to 70 in the middle with a pearlescent-froglight placeholder for the Bergeshart; spire ceiling to 250 |
| 6 De Grote Pers (5381,-3141) | 78 | (no lava moat yet: that is the hall-6 slice's; see 6) |
| 7 De Grenspoort (5559,-2957) | 90 | the gate passage 48 wide, 64 high arch, out to the square (r 70, y 90) on the Keizer side |

Galleries (floors in half blocks = bottom slabs of the rock, slope <= .43; one shroomlight per 20 in the ceiling): 1-2 76->62, 2-3
62->82, 3-5 58->70, 5-6 70->78, 6-7 78->90, widths 26/24/26/28/30. Between the two rim points a gallery floor is a rock ramp (no step
where a hall's wobbly edge cut deeper). Entrance mouth (5179,-2277) y 76, 28 wide x 34 high arch, plaza r 40 at y 76.

**Secret ways.** Schacht 13: 6 x 6 mouth in the riser of terrace 58 (5091,-2941), deepslate-tile stair 3 wide 3 high (half steps)
-> the wall of hall 4 at (5007,-2902) y 31 -> down to the side floor y 20 at (4988,-2890) = `zone10_trap_onder`. The heel door
(4966,29,-2876) is free air (the king statue is the hall-4 slice's). Schacht Nul: 7 wide x 4 high mouth, 14 deep, in the NORTH END
wall of De Put (5111,34,-3015) (the Put is a long trench along the hall axis; its north end is the wall facing the kerker box).
De Lichtschacht: round shaft r 3.2 from terrace 94 (door at (5082,94,-2906)) straight up to De Platte Top (flat y 262, r ~30, a
thumbprint is NOT pressed in yet: `vorm10.duimafdruk` is ready but unused, so the shaft top and the plateau stay simple).

**The river.** The big river and its north branch are under the mountain now. Inflow: the river meets the west foot at (4914,-2640);
a tunnel (bed 57, still water to 62, 4 air above, 10 wide) runs to the west wall of De Glimgrot (5140,-2642) and ends in a fixed iron
grate (3 thick, the hall side dry: the waterfall is the hall-2 slice's). The Smokkelgeul: from the lake (Glimgrot local a 0, b -50)
through a cut in the east shore, the per-player grate spot at the hall wall (5344,57,-2642) = FREE water/air (contract), then a
6-wide tunnel (bed 50): water 50..56 with air to 60, a 20-block siphon (water to the rock, no air pocket) halfway, then water to 62
with air to 66, out under a rock overhang (raised to y 76 over the last 40 blocks) into the river at De Uitmond (mouth (5730,-2635);
anchor `zone10_uitmond` (5736,65,-2649) on the north bank, `zone10_smokkelboot_uitmond` (5734,63,-2636) on the water). The north
branch: buried by the mountain and filled by the Keizerrijk ground (it no longer shows north of the mountain).

**Het Keizerrijk.** 1 716 000 columns of new ground (the old placeholder plateau and wall are gone): land I y ~88-98 (andesite/tuff/
stone, a little coarse dirt), land II flat 100 (polished andesite), land III terraces of 3 (104..125, stone bricks), land IV steps of 2
(128..150, polished deepslate), De Lege Schaal (6380,-3640) r 120 rim 150 floor 70 (calcite/diorite bands, grey concrete floor), the
coast (rocky grey, cliffs near the bowl), De Grauwe Kammen (x < ~5950, z < ~-3370, also the strip north of the mountain to the north
coast): a rugged plateau y ~130..175 with vertical walls >= 30 above land I. The square outside De Grenspoort is level y 90 (r 70).
The river is the south border; east of its real end (x 6380) a new channel (z -2490..-2477, bed 58, still water to 62) runs to the
east coast. Walls (plain, one material each, full height, gap at the gate with a lintel): Muur 1 r 620 stone bricks 22 high 8 thick
(gate 17 wide 15 high at 222 deg), Muur 2 r 440 polished andesite 26/8 (246 deg, 19 high), Muur 3 r 290 deepslate bricks 32/10 (204
deg, 25 high), Muur 4 = the castle ring r 118..156 y 146..212 polished blackstone bricks (De Duimpoort 228 deg, 18 x 26). No towers,
merlons, gate buildings yet. Walls stop at the coast and at the mountain; Muur 1 runs over De Grauwe Kammen.

## 4. Checks (own logs in guhs_vw_tools/z10land/)
- `diff10.py`: 776 changed tiles, tx 73..107, tz -63..-34: zones 1-9 and Het Piep Paradijs untouched (OK).
- leak check in maak10 (fluid next to air, also across tile edges via the halo): 0 in 776 tiles.
- verbind: 140 blocks set (the inflow grate), vrijpad: 0.
- `bereik10.py` (walk graph on the written tiles: steps of 1 with head room, swimming): entrance plaza -> halls 1, 2, 3 (south shelf
  82 and north shelf 58), 5, 6, 7 -> the square outside De Grenspoort -> land I: all one component. Hall 4 (side floor AND laan): only
  through Schacht 13 (without the stair cells it is cut off). Without the two gate passages and with the gully door shut, the halls
  reach neither the entrance plaza nor the Grenspoort square (no hole, no tunnel, no shaft way out). The gully with its door open joins
  the lake and De Uitmond (the smuggler route works for the boat).
- Build limit: top max 317.9 -> highest block y 317.
- Gametests: see 7.

## 5. Ids, anchors, areas (data: `data/guhs/vadsrijk/zone10/plekken/land.json`, "gebouwd": true)
Anchors written by the land (the rest stays the contract's until the halls write theirs): zone10_poortmond, _voet, _poort,
_kattenluik (5645,90,-2929), _luik_buiten, _poortplein_buiten, _schacht13 (5091,58,-2941), _vergeten_trap, _trap_onder
(4988,20,-2890), _hiel (4966,29,-2876), _schacht_nul (5111,34,-3015), _lichtschacht (5082,94,-2906), _platte_top (5087,262,-2903),
_schat_platte_top, _steentje_21 (on De Platte Top), _rooster (5344,57,-2642), _smokkelboot_rooster (5312,57,-2658),
_uitmond (5736,65,-2649), _smokkelboot_uitmond (5734,63,-2636), _waterval (5140,63,-2643: the inflow grate), _terugportaal
(5217,76,-2360), and on the real ground: _imkerplek, _flank_oost, _kaarsvet_kelder, _drakennest_1..3.
Areas re-shaped by the land: zone10_poortmond, _voet, _vergeten_trap (the real stair, y 16..66), _smokkelgeul (the real tunnel),
_uitmond (r 22 round the real anchor), _poort (the gate passage). Halls and galleries keep the contract's ovals/strips (they match).
Biomes: `vadsrijk_holleberg`, `vadsrijk_holleberg_voet`, `vadsrijk_holleberg_keizerkant` (Z10Wereld.BIOMEN; "biomen" out of
Z10ContractGameTests.WACHT); json + name only for zone 11: `vadsrijk_keizerrijk`, `vadsrijk_keizerrijk_schaal`.

## 6. Deviations from the renders / design
- Dieptal: the render's ends ramped steeply up to 94 where both galleries arrive; now flat landing shelves (south 82, north 58) and two
  rough ramps on the east terraces so the route walks over the terraces. The terraces are bands along the long walls (render), not
  full rings; terrace 94 is only a 3-4 wide strip in the middle of each long wall.
- Gallery ends moved to the real hall floors: 1-2 ends at 62 (not 64), 2-3 starts at 62 and ends at 82 (not 86), 3-5 starts at 58 (not 56).
- Hall 5's chasm floor is flat y 6 (render: 6..12 noisy) so the lava 6..11 is everywhere still and closed.
- Hall 6: no lava moat (26..29) yet; hall 4: no statues, so the stair ends on the side floor 27 blocks from the heel spot.
- The secret stair's last leg (wall y 31 -> side floor 20) is a rock ramp in the open hall, not through a statue.
- Schacht Nul sits in the north END wall of De Put (5111,-3015), not at (5150,-2985) (that spot is on the Put's floor in this layout).
- De Uitmond: the real mouth is where the gully meets the river (5730,-2635); the anchor is on the north bank 14 north of it, the
  design spot (5728,-2668) lies 20 further north on land (both stay outside the Keizerzone).
- The north river branch is gone north of the mountain (render: it came out on the Keizer side).
- No waterfall in De Glimgrot (no flowing water allowed in the land): the inflow ends in a grate high in the west wall.
- The Keizerrijk's river border follows the real river (zl.rivier_z lay ~50 north of it); a new channel to the east coast.
- De Grauwe Kammen are a cliff plateau (render: hills), and also cover the land north of the mountain (render: kieszone C land there).
- Snow is generous on the raised roofs over the big halls (the 32-rock rule lifted them above the snow line).
- `vadswatt_c` (a mainland road) now runs into the west flank and stops at the foot; `vadswatt_b` east of x 5170 and the last stretch of
  `s_b` lie under the mountain. No new road in the tiles yet (the plaza slice: BOUWPLAN10 2.1). The nevel ways follow the real ground.

## 7. Tests
- `kaartPak`: 3920 tiles, 293.8 MB -> **20.09 MB** pack in 17.8 s (main ~17.9 MB).
- Run 1 (`guhs_vw_tools/z10land/gametest1.log`): VastelandGameTests, VadsrijkGrootteGameTests (pack == .nbt, placing), VadsrijkBiomenGameTests,
  Z8ContractGameTests, Z10ContractGameTests: 20 tests, 1 failure: `z10contract.plekken` "steentje 9 in hall 3: 4" (the land's stair
  strip started on the terrace where the contract put steentje 9; the strip now starts inside the rock).
- Run 2 (`gametest2.log`): Z10ContractGameTests + VastelandGameTests after that fix: see the report / commit message.

## 8. VERZOEKEN / for the next slices
- **integrator:** `TV/indeling.py` got `z11` (91,-65,108,-33) and `z11_noord` (70,-65,90,-59) (marked `z10-land VERZOEK`): without them
  `maak_kaart --zone vasteland` would overwrite the Keizerrijk tiles. Please keep them (zone 11's contract can rename them).
- **integrator:** shared files touched by the land (as the contract table allows): `VastelandVorm` (KX/KZ only), `VastelandGameTests`
  (the old Keizer-gate tile check -> lake + lava check; biome expectations at (5480,-2280)/(5080,-3200) -> holleberg; new Keizerzone
  asserts), `GrauweNevel` (z10_oostweg / z10_boekweg on the real ground), `WereldPatch.PORTALEN` (+ portaal_zone10_onderdak),
  `TV/maak_kaart.py` (--zone 10), `TV/stadsleven/terugportalen.py` (Onderdak), `TV/stapjes.py` (skips z10/z11), `Z10Wereld.BIOMEN`,
  `Z10WereldClient` (hall fog), `Z10ContractGameTests.WACHT` (- biomen), lang (5 biome names).
- **zone-11 contract:** VastelandVorm.inKeizer is now the WHOLE new Keizerrijk (land I-IV + De Grauwe Kammen + the strip north of the
  mountain) minus De Uitmond, Kaarsvet's cellar, the gate square and zone10_flank_oost. Barrier boxes still needed there: the coast
  (swimming round Muur 1-3), above the walls, De Grauwe Kammen (cliffs alone are not enough with the Knuffelsprong / Rotsbok), and the
  mountain's east flank where Muur 1 meets it. The biome ids keizerrijk / keizerrijk_schaal exist as json + name.
- **hall slices:** every hall floor is rough rock: towns, statues, the moat (hall 6), the waterfall (hall 2), the Bergeshart, De
  Platte Top's thumbprint and the Lichtschacht stair/lift are yours. The glow blocks are placeholders: replace freely. Build your
  half steps yourself (stapjes.py skips z10/z11). The halls are 1-block shells with empty rock behind them: carve only inside the
  hall's own volume, or fill what you open (maak10 hollows; a new tool must hollow with a halo too).
- **kerker:** the kerker box (x 5030..5210, z -3300..-2975, y -40..31) contains the south part of hall 5's chasm (lava y 6..11 down to
  about z -3170): keep >= 16 rock under it. Schacht Nul's mouth ends 14 deep at y 34, (5111,-3015) heading north.
- **verhaal (boat):** the gully water is continuous lake -> rooster spot -> siphon (20 blocks, no air) -> De Uitmond; the door box
  (rooster.x+10 .. uitmond.x-10, z -2650..-2624, y 46..74) is solid rock outside the tunnel.
