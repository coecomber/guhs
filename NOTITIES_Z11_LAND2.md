# Zone 11 land II De Pompgordel (slice land2, branch 126-z11-land2, base 45fcfc828 + merges of 126-z11 up to caef1f5f1)

## HERVATTEN
- **Klaar:** the generator `tools/vadsrijk/zone11/land2.py` (+ `land2_kit.py`, `land2_plan.py`, `land2_stuk.py`) writes ring II on the
  land's tiles: the four pump stations, De Stempelfabriek (with cellar), De Pluismolen, De Kaasgasketels, Kamp Lekke Buis, De
  Wijsvingerpoort's outer face, 76 spots of sheds/tanks/cranes/rails/scrap/pipe pieces in the gordel, lamp posts + 2080 light blocks
  on lanes and sites; then verbind + vrijpad + tint11 on our tiles and a column restore (only ring II columns change).
  `plekken/land2.json` (60 anchors, 2 areas). Checks green (see 3). Pictures in `renders-keizerrijk/bouw/land2_*.png`.
  Gametests `Z11Land2GameTests` (3).
- **Merge 126-z11 (36d31f559: land1 + land4):** the 4 shared tiles (t_91_-52, t_91_-53, t_92_-50, t_92_-51) resolved by a cell merge:
  all tiles taken from 126-z11, then land2.py rerun (it rebuilds only our columns from BASIS + our edits on top of the current tile and
  restores every other column). Our columns now EXCLUDE Muur 1 within 40 blocks of De Ringvingerpoort (land1's; ring_van gives its inner
  half ring 2): 11 columns of the pers_1 wall collar that land1 changed stay land1's. `land2_diff.py` now diffs against 126-z11.
  After the merge: 0 columns outside ours vs 126-z11, land1's columns in the 4 tiles equal 126-z11, land2_bereik 60/60, bereik11 376/376.
- **Merge 126-z11 457f93970** (all four rings + finale; kleur 5ce4037f2 not yet in it): clean; the moestuin decor added, land2.py rerun on
  the current tiles: land2_diff vs 126-z11 = 3 columns (the decor), 0 outside ring II; land2_bereik 60/60.
- **Bezig:** niets.
- **Volgende:** only on request (Verzoeken, section 6). Rebuild = `python tools/vadsrijk/zone11/land2.py` (~45 s; needs
  `tools/vadsrijk/_cache/z11_plan.npz` + `z11_leidingen.json`: see 1).
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline
  -Pgt=Z11Land2GameTests,Z11ContractGameTests,Z11LandGameTests`, log `guhs_vw_tools/z11land2/t1.log`: 13/13 green.

## 1. Build
```
# once per worktree (gitignored caches): copy z10_plan.npz, z10_basis.npz, z11_bescherm.npz, z11_leidingen.json from
# guhs_vw_z11_land/tools/vadsrijk/_cache/ and run   python tools/vadsrijk/zone11/plan11.py   (never plan10)
python tools/vadsrijk/zone11/land2.py [--droog] [--geen-pass] [--geen-tint]   # tiles + land2.json (+ _cache/z11_land2.log)
python tools/vadsrijk/zone11/land2_bereik.py     # every land2.json anchor on foot without jumping from De Uitmond
python tools/vadsrijk/zone11/land2_diff.py       # only ring II columns changed vs BASIS, nothing ticking in ring II
python tools/vadsrijk/zone11/bereik11.py         # the land's own reach check (walls still closed, 376 targets)
python tools/vadsrijk/zone11/land2_foto.py <map> [--klad] land2_gordel land2_grote_pomp land2_poort2 land2_lekke_buis ...
```
| file | what |
|---|---|
| `land2_kit.py` | BASIS = `edcecae82` (126-z11 tiles; the later merges did not touch tiles). Windows from BASIS (git show), the void (air not connected to the sky) = marker; `Bewerking` = the global edit list (later site wins per cell; laid-bare marker = ring II rock / Muur 2 stone); `schrijf` = per tile: current tile, ring II columns back to BASIS + edits, our enclosed full blocks to air, block entities BASIS/current/ours; `momentopname` + `herstel` = columns outside ring II back to how they were before the run (the passes and tint11 also touch the land's iron-bar collars next door) |
| `land2_plan.py` | masks over ring II from plan11 (`EIGEN` = mine & ring 2, `VLAK` = paving at stand 100), the pipes from `_cache/z11_leidingen.json`, ramps/stairs from land.json, what already stands on the paving (cached `_cache/z11_land2_staand.npz`), lanes, the wall; `zoek` = the packer (free rectangle nearest the wanted spot) |
| `land2_stuk.py` | pieces: tank (bands, rim, dome/flat, walk-in door, grass floor, climbing leaves), chimney, hall (window bands, pilasters, flat/sawtooth roof, doors), shed, crane, rails, crates, planter, lamp post (sea lantern), valve wheel, pipe piece (open, slab floor), 3x5 letters |
| `land2.py` | the sites (one window each), the gordel scatter, the light pass, land2.json, main |

## 2. What is there (stand y 100 unless noted)
- **Pompstation Zuid** (6255,-3135): pump house 15x11 (h 9) with the Leidingpuzzel panel `zone11_leidingpaneel_zuid` (6281,100,-3138)
  on its blind back wall, the main tap = an iron valve box with a wheel and a concrete duct up to the Vadsleiding
  (`zone11_hoofdkraan` 6272,100,-3145, `zone11_wiel_zuid` beside it), 3 tanks (r 7/5/4, h 22/16/12, ducts to the pipe), 3 jaknikkers
  (decor), a chimney 30 high, shed, crane, crates, rails, planter (tint flowers), lamps. Gruyere at 6266,-3139.
- **Pompstation Noord** (5905,-3650): pump house with `zone11_leidingpaneel_noord`, **the chimney 64 high** (box 5906..5916 x
  -3674..-3664, door south): a 2-wide stone-brick stair round a 5x5 core, 4 x 5 steps per turn (corner landings every 5, slit windows,
  light), the platform at stand 164 with a parapet, a stork's nest (composter), `zone11_schoorsteen` (5911,164,-3670) and
  `zone11_schat_schoorsteen` (5913,164,-3671); 3 tanks, 2 jaknikkers, shed, moestuin 3, ploeg_noord, wiel_noord, briefje 10.
- **Pompstation Oost** (6705,-3215): pump house with `zone11_leidingpaneel_oost`, **the empty tank** (r 7, h 16, walk-in door, grass
  floor = tint, light inside) with the campfire `zone11_kampvuur_pomp_oost` (6677,100,-3237), log seats, a bed and briefje 11; 2 more
  tanks, the treadmill of the mice (spruce wheel + help pump, `zone11_tredmolen`, `zone11_windmolentje`), 2 jaknikkers, crane,
  moestuin 2, ploeg_oost, wiel_oost.
- **De Grote Pomp** (field boss arena): the plot's centre is under pers_1, so the arena is a free disc r 21 off the pipe, centre
  **(5956,100,-3342)** = `zone11_grote_pomp` (area `zone11_grote_pomp` r 26 there): ring-patterned floor (deepslate pad r 4.5 for the
  boss and its four taps at r 3.8), 4 tanks, 3 chimneys (38-48), crane, valve box with the wheel `zone11_wiel_pomp`, planter (bloem_2),
  ploeg_pomp 5 south of the centre, lamps round it. The pump itself is the boss entity (wezens).
- **De Stempelfabriek** (hall 25x17, sawtooth roof, doors on two sides): four stamp presses (piston on iron frame), conveyor rails, the
  stamp cabinet `zone11_stempelkast`, Comte's desk with the anvil (`zone11_comte`), the rack of long tools (`zone11_vork`), **the cellar**
  (6 half-step stairs down, room 7x6 at stand 94) with the writing table `zone11_schrijftafel` (6062,94,-3163); chimney 34, shed, two
  tanks, a loose pipe piece with briefje 12 inside ("in een buis bij de Stempelfabriek").
- **De Pluismolen**: an octagonal tapered stone mill (16 high, dark wooden cap), the sails = decor `wiek` at stand 114 on the front,
  inside a millstone and sacks; `zone11_pluiszak` at the door, Wiekje outside, the sack heap (`zone11_pluisbaal`, briefje 13), the fluff
  patch (grass + white tufts, fenced) `zone11_amb_pluis`, shed.
- **De Kaasgasketels**: three boilers (r 5, h 12, domes, ducts to the pipe) W / N / E-ish of the plot, each with a fire box (orange glass
  + shroomlight, no fire) and a wheel (`zone11_ketel_1..3` in front of the wheels), Raclette's office (desk, chair, cauldron, sign
  KETELMEESTER), `zone11_raclette` (+ `_na`) at its door, briefje 14 behind the west boiler.
- **Kamp Lekke Buis** (west of the lane through the camp; the return portal at 5866..5874 x -3582..-3578 kept): a sawn-open piece of
  Vadsleiding (light_gray_concrete = pipe tint), 10 across / 8 inside, 25 long, axis along x at z -3566, closed west end with a round
  window, open east end with a doormat (brown carpet) and a sign KAMP LEKKE BUIS; inside a plank floor, three hammocks (birch trapdoors
  + white carpet on fences), the campfire `zone11_kampvuur_lekke_buis` (5860,100,-3567) under a chimney pipe through the roof, the soup
  pot (water cauldron), the shop counter (barrels, lantern; `zone11_lekke_buis_winkel`), a bed, Kaarsvet's little lamp (decor
  `lampje`), light; outside the draisine spot (spare wheel, `zone11_rubber`, `zone11_draisine_start`), moestuin 1, lamps.
  `zone11_lekke_buis` (5861,100,-3566), area r 22 there. NPC spots: pikhouweel, lekje, spaak, leermeester_smeden, aangever_2, sokken_pakje.
- **De Wijsvingerpoort** (outer face, ring II columns only): decor `vatting_2` (block 6192,133,-3219: stone ring + purple finger emblem,
  golden after ringpoort2), "II" in amethyst under the emblem, a name plate WIJSVINGER / POORT (amethyst 3x5 letters on dark stone,
  spanning the two gate towers; the second line is a lintel over the top of the passage), the stone finger pointing down from a fist on
  the panel top with STIL above it, decor `poortdeur_2` on the land's door plane (6193,100,-3222), decor `torenbaan` on both gate
  towers, 26 decor posters on the wall and towers, lamp posts and light on the approach; `zone11_poster_stuk`.
- **Moestuinen** 1 (Lekke Buis), 2 (Oost), 3 (Noord): fenced beds of bare earth (tint) between plank paths, water butt, composter, sign
  MOESTUIN; anchors `zone11_moestuin_1..3` (the centre) carry kleur's decor `vr_zone11_decor[facing=south,ring=<n>,soort=moestuin]`
  (crops on the beds within 7 + water in the plank paths per viewer, switch `zone11_moestuin_<n>`).
- **Gordel** (76 spots on free paving, >= 52 from the sites, 44 apart): sheds, tank pairs, scrap heaps (`zone11_amb_schroot_1..3`),
  cranes with rail strips, pipe-piece stacks, crates with a jaknikker.
- **Light:** sea-lantern lamp posts at the sites + invisible light 15 one above the paving, greedy so every open lane / site floor cell
  (r 50 round each site) has block light >= 7; halls, tanks, chimney, cellar, camp light themselves.
- **Kinderbriefjes** (on reachable floors): 8 in the camp pipe, 9 under the Zuid shed, 10 by the Noord shed, 11 in the empty tank at
  Oost, 12 in the pipe piece at the Stempelfabriek, 13 by the fluff sacks, 14 behind the west boiler.

## 3. Checks (this run)
- `land2_bereik.py`: **60/60** anchors reached on foot without a jump (incl. the chimney top at 164 and the cellar at 94).
- `bereik11.py` (the land's): 376/376 targets, walls still separate the lands, zone 10's side joined.
- `land2_diff.py`: 84 tiles, ~15.3 k columns changed, **0 outside ring II**; nothing ticking in ring II (no vanilla grass/leaves/crops,
  sand, gravel, fire, unwaxed copper, flowing water).
- verbind: ~57 tiles rewritten (states), vrijpad: 1 lantern; unknown blocks: none.
- gametests: **13/13 green** (Z11Land2 3, Z11Land 3, Z11Contract 6 + 1), log `guhs_vw_tools/z11land2/t1.log`.

## 4. Besloten zonder vraag
- The pipes run through the middle of every station plot (land's layout); the stations stand round the pipe: pump house beside it with a
  concrete duct + valve box (the "hoofdkraan" of Zuid, the wheels of the other stations), tanks with ducts to the pipe.
- De Grote Pomp's arena moved off the pipe to (5956,-3342) (pers_1 crosses the plot's centre at deck height 110; a nodding boss under it
  would clip). The area `zone11_grote_pomp` (baas) follows it (r 26). No static giant pump: the boss entity is the pump.
- Kamp Lekke Buis lies just west of the lane through the camp's spot (the lane is the way in), 5 north of the return portal.
- The name plate of the gate: the 3x5 font in amethyst (no tint, a quiet purple even while grey); two lines because the full name does
  not fit between the gate towers; the second line hangs as a lintel over the passage top. The vatting itself (emblem, glow, gold) is
  kleur's decor, so it changes per viewer.
- The Noord chimney is square (11 x 11) so the stair is straight runs of 5 with corner landings (every 5 up; the "overloop om de 16"
  is met by the landings, slit windows every 8 and the dark bands every 16).
- Gardens are built empty (earth = tint); the planted look + water per viewer is a decor request (no own Java renderer: kleur owns the
  per-viewer decor block).
- Ambacht spots are anchors only (leven fills Zone11Haken): pluis patch by the mill, scrap heaps by the sheds.

## 5. New ids (also in Z11_IDS.md under land2)
`zone11_moestuin_1..3` (garden centres), `zone11_schoorsteen_voet`, `zone11_stempelfabriek_kelder`, `zone11_lekke_buis_winkel`,
`zone11_amb_pluis`, `zone11_amb_schroot_1..3`.

## 6. Verzoeken
| aan | wat | stand |
|---|---|---|
| **kleur** | decor soort `moestuin` (kleur 5ce4037f2): placed on the three garden anchors. NOTE: the soort only parses once 126-z11 contains 5ce4037f2 (not yet when merged here: 457f93970) | done (needs kleur in 126-z11) |
| **verhaal** | the exact ring II spots are in `land2.json` (land2 wins over your relative ones): every npc (pikhouweel, lekje, spaak, leermeester_smeden, wiekje, gruyere, raclette(+_na), comte, aangever_2) and poi (pluiszak, leidingpaneel_*, stempelkast, schrijftafel (cellar, y 94), ketel_1..3, ploeg_*, hoofdkraan, pluisbaal, sokken_pakje, wiel_*, draisine_start, vork, tredmolen, windmolentje, rubber, poster_stuk, bloem_2), briefjes 8-14, schoorsteen + schat_schoorsteen, both campfires | info |
| **wezens** | De Grote Pomp's arena = `zone11_grote_pomp` (5956,100,-3342), flat disc r 21, centre pad r 4.5; area r 26 | info |
| **spelen** | the three panels stand (`vr_zone11_spel_paneel`, facing the door) at the foot of a blind smooth-stone wall 7 wide x 7 high, 4+ free floor in front; anchors = the block | done |
| **leven** | ambacht anchors `zone11_amb_pluis` (fluff patch, plukken 70), `zone11_amb_schroot_1..3` (scrap by sheds, mijnen 66); Raclette's fondue / draisines on the pipes (10.3) are yours | open |
| **rijden** | nothing needed; the camp's free draisine can stand at the ramp `helling_lekke_buis` (5913,110,-3574) or at `zone11_draisine_start` | info |
| **kleur** | Golfbegin ring II: `zone11_hoofdkraan` is the real main tap (now you use `zone11_pomp_zuid`, the plot centre under the pipe) | optional |
| **integrator** | new ids (5) in Z11_IDS.md | open |

## 7. In de testclient bekijken
`/guhs vadsrijk zones open 11`, relog. `/guhs vadsrijk zone11 plek zone11_lekke_buis` (camp, portal, garden), `... zone11_schoorsteen_voet`
(climb the 64 stair), `... zone11_grote_pomp` (arena), `... zone11_poort2_buiten` (name plate, finger, posters, the vatting decor; then
`/guhs vadsrijk zone11kleur poort 2 open`), `... zone11_leidingpaneel_zuid` (panel on the wall), `... zone11_kampvuur_pomp_oost` (the
empty tank), `... zone11_schrijftafel` (cellar), `... zone11_pluiszak` (mill sails turning), `... zone11_ketel_1`. Ring II freed:
`/guhs vadsrijk zone11kleur ring 2 vrij` (flowers in planters, grass in the tank, leaves on tanks, pipes blossom, jaknikkers stop).
