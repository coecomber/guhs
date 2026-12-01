# Zone 9 Het Opengeslagen Boek: the world (slice wereld)

## Build
- `python tools/vadsrijk/zone9/maak9.py [--npz] [--geen-tegels]` (~2 min with tiles, ~35 s without, ~1 GB, takes `guhs_vw_tools/tegels.lock`): plan9 (cached,
  `_cache/z9_plan.pkl`; the mainland's columns in `_cache/z9_basis.npz`) -> columns -> sprookje_01..13 -> decor9 -> boekenlegger -> land9 -> margebos -> green -> blocks of decor9 (and of
  spelen9 / figuren9 once `spelplek9` / `dingen9_plek` are merged: they are called when the module exists) -> 156 tiles -> return portal -> verbind, vrijpad, verbind.
- Then `poi9.py` (spots on the real tiles), `loopcheck9.py --tegels`, `audit9.py`, `foto9.py <map> --tegels <names>`.
- `letters9.py` only when the text changes (needs Georgia); a build reads `letters9.json`. `papiertje9.py` (block `vr_z9_papiertje`), `biomen9.py`: run once, idempotent.

| File | What |
|---|---|
| `plan9.py` | heights, water, letters, ribbon, paths, ink as pure numpy; `klimcheck` on the columns |
| `paden9.json`, `letter_e.json` | the found paths / the shape of the E (data, so nothing is searched again) |
| `land9.py` | bridges, inkpot + quill, E, page edges, crevice, pencil lamps, spots, trees, blades, paper things |
| `decor9.py` | places `decor_vox.VAST` (02-07, 11-13) without cutting through a builder's block or a letter |
| `poi9.py` | the ONE alias table (`Z9Aliassen`, `guhs_vw_tools/Z9_ALIAS.json`), `Z9WereldPlekken`, `Z9Wegen`, `POI_Z9.md` |
| `ankers9.json`, `lijsten9.json` | all builders' anchors / doors, moving things (world coordinates) |

## Choices
- Half steps: `plan9.omlaag` = the greatest function under the wanted height with slope <= .5; the tales' fields are fixed. 03, 06 and 07 lie so close together that there the diagonal counts
  double (L1). Between 03 and 07 (5729,-1289) 2.4 blocks do not fit: a little wall there, both fields are reached.
- 09: the page cannot come down from Guhbin's field (103) to the bay (63) in 37 blocks, so behind the egg is a paper cliff with one ledge (646 columns you cannot run to). Its stair is the
  north side: the bay is level with the fold there (`z9_09_pad_2`).
- Nature outside the cover keeps whole blocks; only a flat ring of 14 round the cover, the roads and the ribbon are in half steps. Cover ramps every 34 blocks.
- Inkpot: field y 99 (IDS guessed 96), quill top 161; the quill stands upright with a spiral of half steps (4.85 turns), the vane looks south-west.
- E: foot 93, top 98 with a golden stair (IDS: 100).
- Ink: level pools behind paper sills; the streams stop at paths and at the ribbon. Cliff end: dry ink blocks, no fall.
- Spine crevice (`z9_rug`): a low passage in the foot of the left page, 8 north of bridge 2 (5918..5891, 65, -1201), because the old spot lay in the water.
- Dog-ear: an empty square of 58 (no letters, blades, trees); folded part 88, corner 87.5 (slice decor9 draws the flap).
- Calcite of the mainland is grass inside the box (white patches looked like snow); the mainland's own plants and trees rule outside the book.
- Biome ink = the pot + 6 blocks along both streams + `z9_inkt`, never west of x 5952.

## Part B, not done here (same lines as z8-wereld): after the merge of 120-z8-wereld
`maak_kaart.py` (choices + "9", `if a.zone == "9"`, `zone9(a)` after zone8: `subprocess.run([sys.executable, HIER/zone9/maak9.py])`), `java_vl.py` (drop S from the list),
`zweefcheck.ZONES` + `"9": (87, -26, 98, -14)`. Done in this branch: `VastelandVorm`, `VastelandGameTests` (one line, sits next to z8's line: trivial conflict), `terugportalen.py` + txt + patch,
`WereldPatch.PORTALEN`, `stapjes.py`, `bereikcheck.py`, `funderingcheck.py`.

## Cheat lines
`/guhs vadsrijk zones open 9`, log in again; `/guhs vadsrijk z9wereld plek <id>`; overview `/tp 5950 260 -1000`; ribbon `/tp 5918 70 -936`; quill `z9_inktpot_top`; `/guhs vadsrijk z9decor ezelsoor true`.
