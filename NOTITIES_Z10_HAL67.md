# Zone 10 halls 6 + 7 (slice hal67, branch 125-z10-hal67 from ae8d73721)

Hall 6 De Grote Pers (the OUTSIDE of Drukduim's fortress; the raid is an instance elsewhere), the gallery 6-7 and hall 7 De Grenspoort
with the outside gate square, built on the land's tiles. Design: BOUWPLAN10 2.7, 2.8, 2.9, 3, 4, 7, 8; VERHAAL10 4.7, 4.8, 6.6, 6.7, 7, 9.2.

## Build (rerunnable, idempotent: a second run gives the same tile bytes)
```
python tools/vadsrijk/zone10/hal_6_maak.py [--keur] [--droog] [--geen-pass]   # ~40 s, ~1.5 GB: tiles + hal6.json + hal7.json + verbind + vrijpad
python tools/vadsrijk/zone10/hal_6_foto.py <map> [--klad] hal6_breed hal6_kade hal6_meterzaal hal6_duimtuintje hal6_gevel hal6_gracht hal7_breed hal7_poort hal7_plein
python tools/vadsrijk/zone10/hal_6_bloem.py       # assets + texts of the lava flower (also via tools/features/vadsrijk_zone10_hallen.py)
```
| file | what |
|---|---|
| `hal_6_kit.py` | (writer, since the integration: start from the CURRENT tile and write only our own cells = where our build differs from the land; a cell another slice changed to another block is kept and logged) window over tiles tx 82..89 x tz -52..-45 (zone-8 kit Venster), cells of our region read from the land's commit ae8d73721 (git show), the mountain's inside -> rock marker (flood fill of real air from the halls/galleries/square, only pure air conducts), writer: only our region changes, drawn enclosed blocks -> air, visible marker -> the hall's rock (maak10 palettes "pers"/"poort"), untouched tiles keep the basis bytes |
| `hal_6.py` | hall 6 (world-axis): moat, fortress, gate towers, gate + raised drawbridge, three press frames, quay, stair under the quay, Meterzaal, outworks, Duimtuintje, cranes, road, light |
| `hal_7.py` | hall 7 + gallery 6-7 + outside square: gate (rotated with the passage, parallel to the face), cat flap, ring locks, two gate towers (cone roofs), Poorttoren + lookout, inner square, stalls, gallery decor, Vadsleidingen |
| `hal_6_maak.py` | main; region, areas (GEBIEDEN6/7), walk check (zone-8 keuring) and a block-light check on every reached stand cell |
| `hal_6_foto.py` | pictures with foto10 (light blocks drawn as soft lamps) |

Region (only here tiles change): hall 6 oval x1.08, hall 7 oval x1.08, gallery 6-7 strip +4, the gate passage +5, the square r 74, the box of the
gate tower/lookout. Checked: 28 tiles changed, 177 030 cells, 0 cells outside the region.

## What is where (world blocks, stand height)
**Hall 6** (floor 78). Fortress x 5341..5421, z -3201..-3091, walls to 124 (roof stand 125), pilasters every 10, arches in the moat, cold lamps
behind glass, two gate towers on the west front (caps of deepslate tiles to 154), gate z -3150..-3143 with portcullis and the raised
drawbridge. Moat 14 wide all round (air 30..77, still SOURCE lava 26..29, blackstone 25; parapet walls on the outer edge; oven slits orange in
the walls). Three press frames over the roof at z -3177/-3146/-3115 (pillars to 171, beam 166..172), the thumb (iron, nail of quartz) half
down in its roof slot with pink glow (static; the client may move them).
- **De Kade** (west, x ~5285..5325): paving, raid cushion `zone10_raid_ingang` (5321,78,-3146) = 3x3 pink wool flush in the quay, free 3 west
  of it (Fluister/Hendel at z +-3), sign. Crates TE VERZENDEN + the end of the buizenpost tube (`zone10_buizenpost_uit` 5314,78,-3112,
  `zone10_steentje_18` on the crate 5315,79,-3109, half step up). Koekjespers `zone10_koekjespers` (5309,78,-3196): free flat x -9..+5,
  z -6..+3 (spelen's request), Drukduim +4. Stair under the quay (entrance 5322..5325,-3089) down 45 half steps along the moat wall to the
  lava ledge (stand 33, parapet 2 high): `zone10_salamander_moeder`, `zone10_steentje_16`.
- **De Buitenwerken** (hq07): sign SLUIPEN VERBODEN at the foot (5371,78,-3260), scaffold stair up to 95, the deck on the big Persleiding over
  the moat, wall galleries on the north and east face (deck 94), 4 watch lamps (`zone10_wachtlamp_1..4`, the client turns the beams),
  dark niches, side door -> Meterzaal (`zone10_sluip` 5419,95,-3154). Side path A: stair up the east face to the roof, the reserve thimble
  (`zone10_schat_vingerhoed` 5407,125,-3188). Side path B: plank bridge to the bastion of Het Duimtuintje.
- **De Meterzaal** (x 5390..5414, z -3166..-3142, floor 95, to 121): De Grote Meter on the west wall (9 dials; RIDDERRIJK at zero, "natte
  verf"; signs), 41 scratches + KLOPT. NIET. on the north wall, Kwark's desk, waste bin (`zone10_dictaat`), the door made for Drukduim
  (south wall, closed iron), the mouth of the buizenpost (`zone10_buizenpost`). New anchor `zone10_meter` (in front of the meter).
- **Het Duimtuintje** (bastion 5431..5444, -3201..-3187, garden 95): low door with a thumbprint, iron grates over the moat, beds of the own
  lava flower `guhs:vr_zone10_hal6_lavabloem` (no collision, light 6, not burnable, no survival rule), the flat-sat stone, NIET. AANKOMEN.,
  `zone10_steentje_17`.
- Road round the south of the moat to gallery 6-7, two cranes, crates; `zone10_pers` (5380,78,-3066) is on that road (the hall centre is
  now the fortress).

- **The Persleiding of drill tower 3** (hal5 slice, 1fcb564bc, ends at (5301.4,91,-3186.8) at the gallery 5-6 mouth): continued in hall 6 at
  the same height and look (radius 1.6, light grey concrete + polished andesite, iron rings every 9, legs of polished blackstone) over the
  quay and the moat into the fortress' west wall at (5343,91,-3187) (`hal_6.leiding_hal5`). It starts at hal5's real end (~5293,90,-3191),
  so after the merge the two parts join without a gap.

**Gallery 6-7**: every ~18 blocks a pair of cold lamp posts, a bench (one is a little shrine with a sock and a candle), chalk signs
(GRENSPOORT >, NOG EVEN.); `zone10_gal_67`.

**Hall 7** (floor 90). The gate: a slab a 6.5..9.5 in the gate frame (parallel to the mountain face, which is at a = 4), dark leaves with
iron bands, from 127 up an iron-bar transom (grey daylight, the view out), four ring locks on the hall face (big one at 94..102 above the
flap, three small round it). **Cat flap** = the contract's door box x 5644..5646, y 90..92, z -2930..-2928 is FREE AIR, every other cell
of the slab is solid (the only way through the door is that box). Two round gate towers with cone roofs in front of the door, crenellated
lintel between them (silhouette B, small). **De Poorttoren** (north tower): doorway west, square spiral to 123 (lamps in the newel), a
corridor through the rock to a little lookout with slits in the outer face (`zone10_poorttoren` 5656,123,-2956, `zone10_steentje_20`).
Inner square: campfire `zone10_kampvuur_grenspoort` (5592,90,-2945), ring of benches, sign TOT ZIENS. TOT GAUW. TOT SOEP., three empty
refugee stalls, cold lamp posts, road from the gallery; `zone10_afscheid`, `zone10_drukduim_poort`, `zone10_klepje` (+ stool),
`zone10_mand`, `zone10_ringslot`, `zone10_steentje_19` + `zone10_brief_krabbel` in the flap niche (hall side). Outside: paving round the
gate (land's ground stays), three Vadsleidingen out of the face to the edge of the square (r ~64), two lamp posts.

## Areas (hal6.json / hal7.json, same ids)
meterzaal (round r 15, y 92..140), duimtuintje (r 9, y 90..104), pers_kade (strip along the quay, half 21, y 72..112), pers_buiten (oval
266 x 186), gal_67 (the real strip), grenspoort (oval 166 x 114), **zone10_poort** (the land's strip, half 26 -> 33: the lookout lies in
the rock north of the passage, so steentje 20 counts for hall 7).

## Checks
- Gametests (`guhs_vw_tools/z10hal67/test1.log`): `-Pgt=Z10Hal67,Z10Contract` = **9/9 passed** (Z10Hal67: lavabloem, plekken;
  Z10Contract: all six incl. `plekken`). (The tower-3 pipe was added after that run: tiles only, the anchors and areas did not change.)
- Walk check (zone-8 keuring, run in half steps there and back, from the gallery 5-6 mouth and the gallery 6-7 mouths): every anchor of
  hall 6 (24) and hall 7 (12) reached; only the campfire anchor is a block (by design). (`--keur`)
- Block light on every reached stand cell: hall 6 92.8 % >= 7 (the dark rest: the outer floors of the outworks = shadows for sneaking, and
  the gallery 5-6 mouth, not ours), hall 7 98.5 % (the rest: the edges of gallery 6-7). Light = invisible light blocks (level 15 every 7,
  one above the floor) + the lamps.
- Lava: still source blocks only, in closed basins (moat, the bastion shaft); nothing burnable within 8 blocks of it (the stair under the
  quay is stone; wood only on the decks 60+ above the lava).
- Land check `bereik10.py`: route plaza -> halls 1, 2, 3, 5 -> **7** -> Grenspoort square -> land I all one component. Its probe "pers"
  (the hall centre 5381,78,-3141) is now inside the fortress, so it prints "not reached" for that probe only (the route through hall 6
  is fine: hall 7 is reached through it).
- stapjes.py skips zone 10 (land); every built route is in stair blocks/slabs (keuring proves running both ways).
- Tile idempotency: two runs, same bytes (md5).

## Deviations
- The gate is closed in the tiles (the approved render shows it open): the big doors only open per player after all four rings (client).
  The view to the grey Keizerrijk is through the iron-bar transom over the doors and from De Poorttoren.
- De Meterzaal is 27 high (fits under the fortress roof), not "torenhoog"; 9 dials instead of a whole wall.
- The thumbs are static blocks (BOUWPLAN 8.3: the client may animate them); the moat is open (not covered with grates), with parapets.
- The buizenpost is a glass tube Meterzaal -> over the moat -> quay; the ride itself is the verhaal/raid slice's (Banen).

## VERZOEKEN
| aan | wat | waarom |
|---|---|---|
| integrator | new ids in hal6.json: `zone10_meter` (stand spot in front of De Grote Meter), `zone10_wachtlamp_1..4` (the four watch lamps, block positions) | verhaal/leven can use them for the meter and the turning beams |
| verhaal | exact spots set in hal6/hal7.json with your ids: knarsbeen, kwark, persknecht, salamandertje, drukduim, sluip, dictaat, buizenpost, salamander_moeder, brief_kladje, brief_brie_liegt, klepje, drukduim_poort, ringslot, afscheid, mand, brief_krabbel | they win over the EIGEN offsets |
| verhaal / leven | the turning watch-lamp beams (client) at `zone10_wachtlamp_*`; the grey/warm campfire (per player) at `zone10_kampvuur_grenspoort`; the closed look of the cat flap per player (the box is free air) | design 2.7/2.8 |
| integrator | tools/features/vadsrijk_zone10_hallen.py: section `_hal67` calls hal_6_bloem.build(h) (lang `block.guhs.vr_zone10_hal6_lavabloem`, prefix `vadsrijk.zone10hallen.`) | the lava flower in the full pipeline |
| land | `bereik10.py` probe "pers" should move to the road (5380,78,-3066) | the hall centre is now the fortress |
