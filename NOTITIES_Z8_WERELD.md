# Zone 8 Het Ridderrijk: the world (slice wereld)

## Build
- `python tools/vadsrijk/zone8/maak8.py --npz` (~5 to 8 min, ~3 GB, takes `guhs_vw_tools/tegels.lock`): plan8 (cached, `_cache/z8_plan.pkl`) -> columns -> the four
  castles -> the veld modules -> bridges, arch, lamps, sign posts -> green -> tiles t_71..90_-13..1 -> the six return portals -> verbind, vrijpad, verbind.
  `maak_kaart.py --zone 8` calls the same.
- The strip: `python tools/vadsrijk/vasteland/maak_vl.py --alleen "67,-13;...;70,-2"` (hooks `O8.kolom / masker / plak` of `overgang8.py` inside `maak_vl.bouw`).
- After that: `poi8.py` (spots onto the real tiles -> Z8WereldPlekken.java, POI_Z8.md, guhs_vw_tools/ZONE8_PLEKKEN.md), `audit8.py` (the proofs of BOUWPLAN 4.4 and
  `guhs_vw_tools/tegels_ridders.txt`), `loopcheck8.py [--tegels]`, `foto8.py <map> [--tegels] <names>`.

| File | What |
|---|---|
| `plan8.py` | heights, water, roads, surfaces as pure numpy; roads `WEGEN`, fields `AKKERS`, hills; starts from `plan_vl.kolom` (unchanged) |
| `overgang8.py` | the strip x 4330..4543 (pattern runs on into the box) |
| `land_bouw.py`, `land_groen.py` | the world's own buildings; fields, trees, plants |
| `ankers8.json`, `lijsten8.json` | all builders' anchors / banners, doors, figures, moving things (world coordinates; for verhaal, beweging, wapen) |
| `biomen8.py` | 12 biome json's + names |
| `tegelwereld.py` | the written tiles as a window (checks, pictures) |

## Choices
- Sea floor and coast line are the mainland's; only De Berenkuil digs its bay. So `overgang.py` does NOT know z8 (its clamp would make a seam with the mainland
  tiles next to the box). `meng_vl` also not: the plan comes in with a mask of 48 blocks from the west, north and east edge.
- `VastelandVorm`: the kieszone A field is gone. By hand: `java_vl.py` with today's caches gives other RIJEN at the west coast (x ~3200) than the committed file
  (present before this slice; nothing to do with zone 8), so regenerating would move the west barrier. java_vl.py itself no longer writes A.
- Roads: own grading (slope <= .27 per block, half steps), 3 to 5 wide. The mainland's three roads are met at their own height: Saffraanweg (4544, stand 71), tunnel path
  (4954,-832, stand 80), zone-9 road (5575,-832, stand 70). The mainland's Saffraanweg past x 4544 is replaced; it bends to the gate arch (4575,-642) and Het Gewei's west gate.
- Added to the render's roads: `noord` (zone-9 road -> Valkenklif -> pension), a bridge over the north arm (5700..5640,-818), paths to strand, Jachtbos, Reus, posts, Grensheuvel.
- `zone9` road goes round the EAST side of the Grensheuvel (the render's line went through the hill and the lake's shore); Grensheuvel 92, Valkenklif 89 at (5414,-786).
- Field corners moved a little (the render's fields lay under the Honingschuur's pad and the Beer arena's rim): `plan8.AKKERS`; z8_akker_n follows.
- Pension z -782 (gate -744), De Tolhuisje's pad 68 (level with the road). Posts' heights: `buitenposten.Y` set from the land.
- Return portals: every safe town must have one (test `elkeVeiligeZoneHeeftEenPortaal`), so six: `terugportalen.STEDEN` z8_*.
- `stapjes.py` skips the z8 tiles completely: every builder makes half steps itself; the pass turns merlons and dais rims into stairs.

## Not here
Figures, horses, the moving swans / cable cars, the kerker under the ruin (solid rock y 0..60 at x 5270..5390, z -360..-240: free to carve in the window, after `ruine.bouw`),
the Reus (bare hill 5140,84,-770).

## Cheat lines
`/guhs vadsrijk zones open 8`, `/guhs vadsrijk z8wereld plek <id>`, `z8wereld gebied`; overview: /tp 5180 180 -300, strip /tp 4330 90 -700.
