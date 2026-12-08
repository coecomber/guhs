# Zone 11, slice land1: ring I De Bezette Dorpen (branch 126-z11-land1, base 45fcfc828 + merges of 126-z11 edcecae82, caef1f5f1)

## HERVATTEN
- **Klaar:** generator `tools/vadsrijk/zone11/land1.py` (+ `land1_kit.py` window/writer, `land1_bouw.py` pieces, `land1_check.py` checks,
  `land1_foto.py` pictures) writes ring I on the land's tiles (six villages with 82 houses, pumps, 9 cellars, the Deelfeest square, the
  water tower, barn, boats, sheds, crops + scarecrows, De Kaarskelder furnished, De Rietkop lookout, Het Poortvuur, the Kudde meadow,
  De Ringvingerpoort's emblem/numeral/name/decor doors/ring setting, light along the roads), then verbind + vrijpad, tint11 (last), and
  puts every column outside ring I back to the land's tile (the shared passes touch neighbours). `PL/land1.json` (anchors + Moos's area).
  Gametests `zone11/land1/Z11Land1GameTests` (3).
- **Bezig:** niets.
- **Volgende:** alleen op verzoek van de integrator (merge 126-z11 als hij het zegt; daarna `python tools/vadsrijk/zone11/land1.py` opnieuw).
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z11Land,Z11Contract`,
  log `guhs_vw_tools/z11land1/gametest3.log`: **13/13 groen** (Z11Land1 3, Z11Land 3, Z11Contract 7).
- **Verzoeken:** hoofdstuk 6.

## 1. Bouwen (one process at a time; ~1 min)
```
python tools/vadsrijk/zone11/land1.py            # all sites + road light, passes, tint11, herstel, PL/land1.json
python tools/vadsrijk/zone11/land1.py --alleen stilleveen --droog     # one site, nothing written
python tools/vadsrijk/zone11/land1_check.py     # diff vs 45fcfc828 (only ring I + wall 1 at gate 1), light on the village floors, reach of every land1 anchor
python tools/vadsrijk/zone11/bereik11.py ; python tools/vadsrijk/zone11/diff11.py      # the land's checks (still green)
python tools/vadsrijk/zone11/land1_foto.py <map> [--klad] land1_zuchtdorp land1_stilleveen ...
```
Needs `tools/vadsrijk/_cache/z11_plan.npz` (+ z10_plan/z10_basis/z11_bescherm; copied from guhs_vw_z11_land, gitignored).
**Rerun-safe:** every site has its own window and its own column REGION (never overlapping); the writer starts every region cell from the
land's tile at BASIS (git show 45fcfc828) + what we draw, every cell outside the region keeps the current tile. After the passes and tint11
every column outside ring I (and wall 1 within 40 of the gate) is put back to BASIS (`land1_kit.herstel_buiten`). Two runs give the same
blocks (checked; the nbt bytes may differ in order). The hollow skin: air not connected to the sky becomes a marker before drawing, so a
dug cellar shows earth (or wall stone above the ground), never the void.

| site | region | what |
|---|---|---|
| zuchtdorp | r 78 + its fields | 16 houses, pump (pers_1) + Opa Zucht's bench, the hedge (pale moss + pale-oak leaves: the leaves appear when freed), the village fire, Moos's house (3rd: poster decor on the door), Bertolt's sleeping bag, 2 cellars, sighs, crops + |
| grauwbroek | r 74 | 14 houses, pump (rivier_zw), 2 cellars, 4 plank jetties over the polder ditches (bathtubs, Vrouw Vlot, fishing) |
| stilleveen | r 84 + fields | 18 houses, the Grote Dorpspomp (big basin), the square (r 18) + the Deelfeest field across the pipe: 6 long tables with benches, 4 stalls (soep, sokken, lampjes, koekjes), the feestbel, the Deelfeest fire, the water tower (spiral of half steps, gallery, tank), 1 cellar, scarecrow 3 |
| mageroord | r 70 + field | 12 houses, pump (oostkust), 6 upturned boats on the coast side (the first propped up: its cellar underneath), the shed with the yoke, scarecrow 2 |
| holle_hoeve | r 70 + fields | 10 houses, pump (noordwest), the barn (red plaster, brown gambrel roof, hay, open doors), a broken yard fence, 1 cellar, scarecrow 1, furrow spots, the Kammen foot (mining spot) |
| kruimelkuil | r 70 + field | 12 houses on the pit floor, pump (rivier_z), 2 cellars, the haystack, 3 hive spots in the orchard, scarecrow 4 |
| kaarskelder | cellar + r 37 round De Rietkop | De Kaarskelder furnished (campfire under the smoke hole, benches, rug, table + lampje decor, soup pans, Lontje's counter, bed, mailbox, Walm's cooking corner, crates, candle shelf); De Rietkop timber lookout (spiral, deck at the rock head's height) |
| poortvuur | r 12 round its fire | paved round, lit campfire, benches, signpost (Zuchtdorp/Grauwbroek, De Kaarskelder, Holle Hoeve) |
| kudde | r 75 | a broken fence/stone ring round the meadow (gaps at roads), the gate with Herderin Bel's bell under a beam |
| poort1 | wall 1 within 40 of the gate | decor `poortdeur_1` at the door plane, decor `vatting_1` (4 under the setting's centre), a light-blue terracotta star in the panel, the numeral I in quartz under it, a name board outside |
| weg_<tx>_<tz> | ring-I road columns not in a site | invisible light (15) every ~6 on the road band |

Houses: round guh houses (r 3.5-4.5, centre on a block corner), stone plinth, plaster in the FREED colour (concrete -> tint verf), a
flattened roof of two shallow stair rings + slab cap (brick/cherry/acacia/bamboo/red_nether_brick -> tint dak), spruce door on an axis
facing the village middle, three boarded windows (grey pane + two open spruce trapdoors outside), a poster decor on every second house,
cobblestone chimneys, a little interior (light 11, barrel, table). Light: invisible light 15 on a staggered 6-grid over every village floor
(99 % of the floor stand cells >= 7), in every house, cellar, tower, the barn; the roads: see `weg_*`.

## 2. land1.json (data/guhs/vadsrijk/zone11/plekken/land1.json, "gebouwd": true)
`plekken`: 109 anchors (stand cells). Overrides of the contract/land ids: the six villages, `zone11_dorpspomp_*` (the stand cell beside the
pump), `zone11_kelder_*` (the hatch: a real spruce trapdoor in the ground, a ladder down into a 3 x 3 cellar; an unlit white candle = the
chalk flame next to it), `zone11_briefje_1..7`, `zone11_kampvuur_{kaarskelder,poortvuur,zuchtdorp,stilleveen}` (a campfire block each),
`zone11_kaarskelder`, `zone11_poortvuur`, `zone11_rietkop`, `zone11_watertoren`, `zone11_huisje_moos`, `zone11_schat_pomp`. The verhaal ids
(same id wins over its relative spot): opa_zucht(+_na), edammer, tuitje, oma_plooi, vlot, strijk,
bel, voor, bertrand2, moos, pikkie, heg, rij_zuchtdorp, rij_stilleveen, deur_moos, feest_lampjes/accordeon,
kelder2_*, zuchtje_1..10, zuchten_vrij, hooi_1..3, juk, voor_1..3, badkuip_1..3, liedje_1..5, vogelverschrikker_1..4, muizenkoning.
Spelen: geefronde, geeftafel_1..6, geefkraam_1..4 (+ the feestbel block). `gebieden`: `zone11_huisje_moos` moved onto the real house.
`land1`: what each anchor is (`wat`), the houses per village, the cellars, site numbers, and `kelderplekken`: De Kaarskelder lies on
zone 10's side of the line (only the `Z11Ids.RAND` ids may be anchors there: Z11ContractGameTests.plekken), so Kaarsvet, Lontje, Walm,
the table (Afgifteboek) and the soup pans stand at verhaal's own spots relative to `zone11_kaarskelder` (5752, 81, -2710) and the furniture
is built round exactly those cells (bed and mailbox too).

## 3. Checks (logs guhs_vw_tools/z11land1/)
- `land1_check.py` (check.txt): diff vs 45fcfc828: 84 tiles, ~37 000 changed columns, **0 outside ring I** (wall 1 at the gate allowed);
  light on the six village floors 98.8-99.6 % >= 7 (the rest: in the shade of walls, between basin and houses); reach: **all land1
  anchors** from De Uitmond without a jump.
- `bereik11.py`: 376/376, walls separate, zone 10's side joined. `diff11.py`: not zone 11's: 0.
- verbind/vrijpad: in the run log (run*.log).

## 4. Tests
`-Pgt=Z11Land,Z11Contract` (Z11Land1GameTests: land1AnkersEnData, land1KeldersEnPompen, land1GrauwEnNietsGroeit; Z11LandGameTests;
Z11ContractGameTests): gametest3.log 13/13 green. (gametest2: Z11Contract.plekken failed on cellar anchors in zone 10's columns: fixed
with `kelderplekken`.)

## 5. Besloten zonder vraag
- The houses are round but small (r 3.5-4.5) and the villages are scattered (deterministic greedy placement on free floor), doors face the
  village middle; the "flattened" roof = two stair rings + a slab cap, no cone.
- Boarded windows = open spruce trapdoors on the outside (they stay boarded after freeing; the plaster and roofs change colour).
- Posters only as decor (`vr_zone11_decor[soort=poster]`), one per second house + Moos's door.
- The pump: a riser of pipe concrete (tint leiding) from the Vadsleiding down to an iron body, decor `pomp` in front of it, a dry stone
  basin with decor `fontein`; the treasure anchor `zone11_schat_pomp` stands at the pump's foot (SchatKistjes: stand next to it).
- The chalk flame = an unlit white candle next to every hatch (no chalk texture on grass).
- The Deelfeest field lies on the far side of the pipe from the pump (the first free 27-wide spot 13..33 from the pipe), so the pipe's
  trestles never stand between the tables.
- De Rietkop's rock head is zone 10's mountain foot (ring 0, not ours): the lookout is a timber tower on ring I's edge next to it, deck at
  the rock head's height.
- Scarecrow: fence post, purple coat (tint), white head, a light weighted pressure plate as the too small crown.
- The Kudde meadow: a broken fence (gaps every 36 degrees and at the roads); the bell hangs under a beam at the gate (`zone11_kudde_hek`).
- Campfires: Kaarskelder and Poortvuur lit, Zuchtdorp and Stilleveen unlit (lit by the player: Kampvuren); none in a village's middle
  chunk (Z11LandGameTests counts "fire" there).
- The gate decor `poortdeur_1` / `vatting_1` face `west` (the gate looks south-west at 222 degrees; the decor block knows only four
  directions: see Verzoeken).
- Road light: every ~6 on the road band (ring I roads are long and lie open: grey is colour and fog, not dark).
- The fields' furrows are full-block ridges (land's design): the furrow anchors stand in the low furrows.

## 6. Verzoeken
| aan | wat | waarom | stand |
|---|---|---|---|
| kleur | `vr_zone11_decor` poortdeur/vatting: a free yaw (or 8 directions) for the gates at 222/246/204/228 degrees | the doors now draw square to `west` in a diagonal passage | open |
| verhaal | the ring-I spots are real now in `land1.json` (same ids win): nothing to change; `zone11_kelder_*` = the hatch cell (knock on it), `zone11_deur_moos` = the door's lower cell, `zone11_liedje_*` = 2 above a door step, `zone11_zuchtje_*` = 1 above free floor | Vindbaar spots | open |
| spelen | `zone11_geefronde` + `zone11_geeftafel_1..6` (the table top slab cell) + `zone11_geefkraam_1..4` (floor in front of the stall) and the feestbel block (facing along the square) | Geefronde | open |
| wezens | rerun `zone11_spawnplekken.py` (land1.json is "gebouwd"); `zone11_kudde` stays the land's arena point; the herdersbel hangs at `zone11_kudde_hek` (new id) | spawners, veldbaas I | open |
| leven | ambacht spots (new ids): `zone11_pluk_wortels` (Holle Hoeve field, 62), `zone11_hout_bleek` (pale trees near Zuchtdorp, 64), `zone11_imkerplek` + `zone11_korf_1..3` (orchard of Kruimelkuil, after hq04, 68), `zone11_vis_sloot` (Grauwbroek jetty, 72), `zone11_mijn_kammen` (Kammen foot near Holle Hoeve, 74); De Uitmond fishing = zone 10's column (use `zone11_uitmond`) | BOUWPLAN 3.3 | open |
| integrator | new ids for Z11_IDS (written there under "land1"): `zone11_kudde_hek`, `zone11_feestbel`, `zone11_poort1_bord`, `zone11_muizenkoning`, the ambacht ids above; the cellar's bed/mailbox only as `land1.kelderplekken` (RAND) | | open |
