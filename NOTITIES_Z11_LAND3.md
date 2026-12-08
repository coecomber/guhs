# Zone 11 Het Keizerrijk, slice land3: ring III Grauwhoven (126-z11-land3, base 45fcfc828, 126-z11 merged up to caef1f5f1)

## HERVATTEN
- **Klaar:** the whole city on the land's ground: 736 grey houses of 3-5 storeys on the 288 plots (freed colours, tint11), Het Grote Loket
  (20 hatches, benches, the open booth of Leerdammer, the Stempelspel's bell), Het Stempelpaleis (rotunda = De Stempelkolos' hall with
  AFGEWEZEN in the floor and the iron arm, the archive 30 high full of cabinets with ladders, Stoffer's desk, Dossier SCHAT, switchback
  stair to the roof lookout with a telescope), Plein van de Wachtrij (zigzag queue to the loketje, the Keizer's statue with the one-block
  gold crown, toeters), De Omroeptoren (100 high, square half-step spiral, landings at 142/162/182/202, Halloumi's button room at 202,
  platform 222 with the big iron toeter), the red bakery over De Kleurkelder (hall 13 high, walls of glowing jars `vr_zone11_potjes`,
  campfire, bed, counter, return portal), the yellow school, Mrs Pommel's blue house, three poster squares (flat r 14 + half-step cone),
  Krabbel's roof route (3 flat roofs, plank bridges, a stair), the draisine stop by De Kleurkelder (land3.json "leidingen"), 130 posters /
  70 lampjes / 53 toeters near the routes, hidden street light (level >= 7), 115 anchors in `plekken/land3.json`, own block + TF module,
  gametests `Z11Land3GameTests` (6). De Lange-Vingerpoort's gatehouse and decor are land4's (not in our mask).
- **Merged:** 126-z11 = 1fb73bfab (land1, land2, land4) with a cell merge (`land3_celmerge.py`: ring-III columns ours, the rest theirs; then
  every non-ring-III column of our tiles as 126-z11 has it).
- **Bezig:** niets.
- **Volgende:** only on request (the user looks in the test client; see "Kijken").
- **Rebuild:** `python tools/vadsrijk/zone11/land3.py` (~2.5 min; needs `tools/vadsrijk/_cache/z11_plan.npz` + `z10_plan.npz` + `z10_basis.npz`
  + `z11_leidingen.json` copied from `guhs_vw_z11_land/tools/vadsrijk/_cache/`; it caches the land's tiles from git BASIS itself).
  Check alone: `python tools/vadsrijk/zone11/land3_check.py`. Pictures: `python tools/vadsrijk/zone11/land3_foto.py <map> [--klad] [names]`.
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline
  -Pgt=Z11Land3GameTests,Z11ContractGameTests,Z11LandGameTests`, log `guhs_vw_tools/z11land3/test1.log`: 16/16 green.
  bereik11 (log `guhs_vw_tools/z11land3/bereik11.log`): gates shut I/II/III/IV/Poortkamer all separate (no way round a wall); the only
  misses are the 169 land3 plot centres it takes from land.json (they lie inside houses now: see Verzoeken); land3_check: 114/114.
- **Verzoeken:** section 6.

## 1. Files
| file | what |
|---|---|
| `tools/vadsrijk/zone11/land3.py` | the build in order: places -> houses -> decor + light -> anchors -> write -> verbind, vrijpad -> portal (terugportalen) -> tint11 -> herstel -> check |
| `land3_basis.py` | window (tiles 92..105 x -63..-51, y 60..251: the CURRENT tiles, ring III's own columns from the land at BASIS), owned mask M (ring III of the plan, minus Muur 2 within 40 of gate 2 (land2) and minus Muur 3 within 40 of gate 3 and De Lange-Vingerpoort's gatehouse frame a -15..14, |b| <= 25 (land4)), ground made solid below the plan's floor, hollow + write only M columns (touched = new, untouched = the land's column), `snapshot` + `herstel` (after verbind/tint every non-M column of our tiles back as it was before the run) |
| `land3_celmerge.py` | after `git merge 126-z11`: conflicting tiles merged per column (ring III ours, the rest theirs) |
| `land3_stad.py` | plots (connected plot cells), splitting into row houses (8-12 along the arc, sometimes a 2-wide alley), the house: stone ground floor, coloured concrete upper floors, band + cornice, black-pane windows with grey concrete behind, iron doors, two-tier mansard roofs of roof stairs/slabs, chimneys; flat walkable roofs for the roof route |
| `land3_plekken.py` | gate 3, Loket, Stempelpaleis, Wachtrijplein, Omroeptoren (+ `spiraal`), bakery + Kleurkelder, school/Pommel, poster squares (`zoek_plein`, `regrade`), draisine stop, roof route, land3.json |
| `land3_licht.py` | decor near the routes (budget 130 posters, 70 lampjes, 45 kerb toeters + 8 plaza toeters), hidden light blocks on every street/square cell darker than 7 (flood fill) |
| `land3_anker.py` | every anchor on a reached stand cell (reach graph over the window, bereik11's rules); groups by rule; the story's relative spots (snapshot of verhaal.json) snapped |
| `land3_check.py` | on the written tiles: reach of every land3.json anchor from the Plein van de Wachtrij without jumping, light on the streets, decor counts, diff vs the land (only M columns) |
| `land3_foto.py` | pictures (foto10's ray tracer) |
| `tools/features/vadsrijk_zone11_land3.py` | `vr_zone11_potjes` blockstate/model/texture, texts |
| Java `zone11/land3/` | `Z11Potjes` (block, FACING, colour per jar), `Z11Land3Registry`, `client/Z11Land3Client` (tint per jar), `Z11Land3GameTests` |

## 2. Where things are (stand y)
Loket (6175,116,-3330), Stempelspel spot (6187,116,-3345) + bell (6189,117,-3346); Stempelpaleis entrance (6039,113,-3635), Stempelkolos hall
centre (6015,113,-3640) r 18, archive x 5992..6038 z -3618..-3564 floor 113, roof 145, lookout (6035,145,-3614); Wachtrijplein (6390,113,-3269),
statue (6403,-3284) crown y 140; Omroeptoren door (6115,122,-3480), Halloumi (6102,202,-3477), top (6107,222,-3477); bakery door ~(6655,119,-3418),
cellar hatch (6640,119,-3413), Kleurkelder floor 101, campfire (6651,101,-3422), portal frame (6642,101,-3427) axis z; poster squares 1 (6679,119,-3462)
Bakkersplein, 2 (6335,116,-3301) Schoolplein, 3 (6131,116,-3375) Torenplein; draisine stop (6626,132,-3408); roof route (6459..6545, -3278..-3325, roofs 121).
Spiek: `/guhs vadsrijk zone11 plek zone11_kleurkelder` (etc.), `/guhs vadsrijk zones open 11`.

## 3. Besloten zonder vraag
- Houses face outward onto their own ring street; the backs rise over the next terrace's street (with windows above it). One house per
  8-12 blocks of arc, a 2-wide dead-end alley in ~1 of 6 gaps (the grey alleys of briefje 20 and the hoekjes).
- Windows: a black glass pane in the face with grey (vanilla, untinted) concrete behind; fake doors are iron (house insides are the void).
- Roofs: two-tier mansards of roof stairs/slabs, mostly deepslate tile ("zwarte daken", tint 7) and brick; walls coloured concrete (tint verf)
  over a stone ground floor: grey until ring III is freed, then the old colours.
- Posters/lampjes/toeters only within ~40-60 of the plazas, the gates, the tower and the bakery (budget ~250 decor in the ring, BOUWPLAN 4.2 B
  said ~150: the plaza and the gates needed more); far walls stay plain. The toeter decor draws its own pole (no collision).
- Light: hidden `minecraft:light` (13) blocks 1-2 above the street wherever the block light would be < 7; the lamps themselves are the kleur decor
  (dark while grey, glow when freed); real lanterns only inside (archive).
- The Stempelpaleis: the rotunda IS the stamp hall (r 18, 16 high; wezens' arena is r 16 round `zone11_stempelkolos`); the archive is a
  separate hall south of it (door between), on the slope: its floor stays at 113, its outer walls go down to the lower terraces.
- The bakery of the story = the plot `stad_5_3210` over De Kleurkelder (red). The land's second "bakkerij" plot near the plaza is an ordinary house.
- De Kleurkelder: an axis-aligned hall (floor 101, 13 high) under the bakery and under the next terrace (2 blocks of cover everywhere), entered
  by an 18-step stair through the shop's floor (an open iron trapdoor as the hatch, pink + magenta carpet as the paint splash). The cellar is
  open (no per-player lock): it is a rust area; the story's "knock on the hatch" is verhaal's meld at `zone11_kelderluik`.
- The jars: one own block `vr_zone11_potjes` (5 jars, colour per jar from the position, light 6, faces lit), always full (no per-viewer state).
- Poster squares: the search keeps 8 away from every special place and pipe; a flat disc r 14 at the centre's terrace level and a cone of half
  steps round it (never steeper than half a block per block), so every street that meets it is a ramp.
- Krabbel's roof route: 3 plots on the plaza's terrace east of it (2 storeys, flat roofs at 121), spruce bridges over the radial streets.
- Ambacht: BOUWPLAN11 3.3 has no gathering spot in ring III (the city is no field); none built.
- Return portal: placed by land3 (the search of terugportalen.py needs a street square); its line in terugportalen.txt + patch json.

## 4. Checks and tests (logs in guhs_vw_tools/z11land3/)
- `land3_check.py` (after the build, log maak12.log): reach 114/114 anchors without jumping from the Plein van de Wachtrij (+ the portal POI);
  light >= 7 on 89426/89504 street stand cells (the 78 others: inside the archive between the cabinets); diff vs 126-z11 (1fb73bfab):
  105341 columns changed, 0 outside ring III's mask.
- gametests `Z11Land3GameTests` (6) + `Z11Contract` + `Z11Land`: 16/16 green (test1.log).

## 5. Kijken in de testclient
- De Kleurkelder: the jars (colours per jar, the glow), the portal, the stair from the bakery (does it read as a secret hatch?).
- The city from the Omroeptoren top (FPS with F3), and at eye level in the streets round the plaza (posters, toeters, lampjes, light at night).
- Het Stempelpaleis: the stamp hall with De Stempelkolos (does the boss fit under the iron cross?), the archive's ladders, the roof lookout.

## 6. Verzoeken
| aan | wat | waarom | stand |
|---|---|---|---|
| rijden | the stop by De Kleurkelder (a platform on the oostkust pipe's deck + a 3-wide stone brick stair down to the street, on the side away from the bakery): `land3.json` "leidingen" -> "oostkust" -> "hellingen" `[["helling_kleurkelder", x, y, z]]` (same key structure as land.json; spoor/stops/trappen empty: the track itself is land's) and the anchor `zone11_draisine_kleurkelder` (stand cell on the platform, for the free draisine). Please read `land3.json` "leidingen" too (merge with land.json's per pipe) | land.json is land's file | open |
| land (bereik11) | `bereik11.doelen()` takes every land3 plot centre (`percelen.land3`): those now lie inside houses; read `plekken/land3.json` for ring III instead | the land's check would report them | open |
| integrator | `terugportalen.py` STEDEN/GEBIED + `WereldPatch.PORTALEN`: `zone11_kleurkelder` (in branch, `z11-land3 VERZOEK`) | De Kleurkelder's return portal | in branch |
| verhaal | the exact anchors are in `land3.json` (same ids win): npc's kwast, stoffer, stilton, leerdammer, halloumi, volgende(_na), kluif, knipsel; all ring-III pois of your list (+ `zone11_loketraam`, `zone11_kelderluik`, `zone11_grote_toeter`, `zone11_potjes`, ...) and briefje 15-21 | | done (data) |
| spelen | `zone11_stempelspel` + bell, `zone11_posterplein_1..3` + glue buckets (FACING to the centre) | | done |
| wezens | `zone11_stempelkolos` = the hall's floor centre (r 18 clear, 16 high) | | done |
