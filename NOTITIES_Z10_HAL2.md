# Zone 10 hall 2 De Glimgrot (slice hal2, branch 125-z10-hal2 from ae8d73721)

BOUWPLAN10 2.3 + 2.3.1, 3, 4, 7, 8; render `renders-holleberg/hal2_glimgrot.png`. Built on top of the land; only my region changed.

## Build
```
python tools/vadsrijk/zone10/hal_2.py            # ~40 s: design, hidden lights, tiles of my region, verbind + vrijpad, plekken/hal2.json
python tools/vadsrijk/zone10/hal_2_check.py --licht [--kaart out.png]   # anchors, fluids, forbidden blocks, reach, half steps, rails, light
python tools/vadsrijk/zone10/hal_2_diff.py [commit]                      # tile diff: cells changed outside my region (must be 0)
python tools/vadsrijk/zone10/hal_2_foto.py [--klad] [wijd woud waterval steiger]   # pictures -> renders-holleberg/bouw/hal2_*.png
```
How: `maak10.Bouwer` gives every tile's FULL volume (rock not hollowed) exactly as the land made it (checked: identical except the
land's verbind pass); `hal_2.py` lays its edits on it, hollows and colours it like the land (rock = the hall's own palette), and pastes
ONLY my region (hall 2 + 24 blocks round it + gallery 2-3 + 14; never gallery 1-2 + 14 outside the hall, never Onderdak + 10, never Dieptal + 3;
plus two 5-wide rail strips to hal1's last and hal3's first rail)
into the CURRENT tile, so other slices' work in a shared tile stays. Rerunnable: a second run rewrites ~7 tiles (unconnected fences)
and verbind connects them again: same end state. Needs `tools/vadsrijk/_cache/z10_basis.npz` + `z10_plan.npz` (copied from the land
worktree; never rebuild them from my tiles).

## What is built (world coordinates)
- **Terrain:** the land cut the lake off straight on its west side (a 17-block underwater wall under a 64 plateau); now a wavy west
  shore with a sloping bed and a beach everywhere (1 up per 3 blocks, never above the land). Lake = still source water, top block 56.
- **Route (half steps, paved deepslate tiles, edges polished deepslate, rises as slabs):** gallery 1-2 mouth (5245,62,-2507) -> De
  Duistere Steiger (quay 60) -> west path along the shore (59..62, bridge over the waterfall stream at z -2662) -> Zwammenwoud ->
  gallery 2-3 mouth (5198,62,-2776); east path steiger -> smokkelkade (58); side paths to the pool, the woud landing, the island top;
  gallery 2-3 paved in the middle on the land's half-block floor. 2866 route cells, all steps <= 0.5, all lit >= 7.
- **De Duistere Steiger** (town area): raised quay square x 5249..5277, z -2548..-2535, stand 60, quay wall into a dug harbour; three
  piers (x 5254/5263/5272) flush at 60 on posts; a stone ledge under them (stand 57, from the west beach): **steentje 4** under the middle
  pier, Ome Scharrel, kiezel 1; three smuggler boats (hull in the water layer), barrels/pots, an unlit candle; Duister's dark lean-to
  (west), Glimoog's stool (east pier head), the campfire `zone10_kampvuur_steiger` (5270,60,-2539) with log benches, sign DE DUISTERE
  STEIGER / Licht uit, graag.
- **Het Vleermuizeneiland:** rock arch (r 9, 15 high) with moss and nests, hay nest on the ground with **steentje 5**, landing + half-step
  path from the south; Ploeter (+ lamp), Vlerk under the arch. Reed islet (riet, glimpaddenstoel), rock point with the old smuggler's post.
- **Het Zwammenwoud** (NW shore): ~34 giant mushrooms of blocks (cyan geestpaddenstoel_hoed/steel + glowing leaves rim, pink
  guhpaddenstoel_hoed + pearlescent rim, red mushroom block + ochre rim, dark warped wart + sea-lantern rim), stems never on the route,
  caps over the route >= 5 high; small glimpaddenstoel (no tick); three fallen stems (zwamhout, crimson_stem); Dauwtje's clearing;
  four spore-pot spots and five glimzwam finds; a landing on the lake.
- **The waterfall** (west wall, z -2663..-2659): a rough grotto cut into the wall, a 5-wide curtain of `guhs:pp_waterval` (the Piep
  Paradijs' no-tick, no-collision waterfall block: no flowing water anywhere) from a notch at 92..94 down into a still pool (bed 51),
  light from below (sea lanterns/froglights in the bed), glow moss on the wet cliff; the stream (still water) to the lake under the
  path bridge. Behind the curtain **the hollow** (stand 57): **schat_waterval**, **steentje 6**, old barrels; from it a stair inside the
  rock (four flights of 9, 2 wide, landings, light blocks) up to **De Druppelrand** (5138,93,-2665), a balcony beside the notch.
- **The inflow grate (west):** the land's bars exposed above the pool (the river held back behind them), a deepslate frame with the
  bowl of Nogdieper, four thin seeping curtains (pp_waterval).
- **The Smokkelgeul's start:** the land's channel was a pipe under the shore rock; now an open canal (water to 56, free air above) from
  the lake to the grate spot `zone10_rooster` (5344,57,-2642) and 5 blocks on into the tunnel mouth (free water/air, as the contract
  wants; the tunnel, the siphon and the door box are untouched). Portal frame + bowl emblem on the wall (the opening stays free).
  **De smokkelkade** (south side of the canal, stand 58): bollards, crates, a soul lantern, sign VERBODEN TE VAREN. Op last van de Duim.
  The boat start `zone10_smokkelboot_rooster` = (5336,57,-2643) on the canal at the quay. The grey **Mika patrol boat** on the lake at
  the canal mouth (brief vingerhoed on it).
- **Light:** mushroom lamps along the paths, 138 hidden light blocks (computed: every route cell >= 7), glowing fish = sea pickles in
  schools and a light trail from the piers to the island (`zone10_lichtspoor`), resting froglights deep in the lake; the land's
  ceiling placeholders replaced by loose glow-moss patches (glimmos / warped wart / moss, a few lights) and a tiny cat with a crown in
  lights above the lake. Grauw stays the client's job (rooster + patrol boat are the grey spots).
- **Lorrielijn:** 574 rails on bielzenhout, trestles where low, from **(5234,63,-2506)** (straight on from hal1's last rail (5234,63,-2505) on
  the rim), over the path from gallery 1-2 on a small trestle bridge (rails at 66, 3 free above the path), then along the east shore
  (bridge over the canal at x 5340, 4 free above the water), the north rim, up gallery 2-3 (east side) to **(5190,82,-2823)**, heading north: the next rail is Dieptal's first (5190,82,-2824) (hal3). For
  those last 4 rails my region has a 5-wide strip x 5188..5192, z -2823..-2820 (inside Dieptal + 3; only the rails change there).
- **Gallery 2-3:** paved middle, lanterns on posts, a bench, **de echokamer** (round room off the west wall, sign ROEP MAAR), glimerts
  (amethyst buds) round `zone10_mijn_glimerts`.

## Checks (all on the written tiles; logs: this file + hal_2_check output)
- anchors (stand/feet/head, campfire block), fluids (no water next to air or a passable block), forbidden blocks in my region: OK
- reach on foot (walk + swim, steps of 1): all anchors + the end of gallery 2-3 from the mouth of gallery 1-2: OK
- route: blocks as designed, every step <= 0.5; rails continuous, on full blocks, head room, never on the route; light >= 7: OK
- tile diff against ae8d73721: 21 tiles, 0 cells changed outside my region. vrijpad: 0 removals. leak: 0.
- Gametests: `kaartPak runGameTestServer -Pgt=Z10ContractGameTests,VastelandGameTests`: **All 8 required tests passed** (log
  `guhs_vw_tools/z10hal2/gametest1.log`; kaartPak 3920 tiles -> 20.12 MB).

## Anchors (plekken/hal2.json) and areas
Existing ids set exactly: zone10_glimgrot, _steiger, _kampvuur_steiger, _vleermuiseiland, _zwammenwoud, _waterval (now the pool shore;
the land had it on the inflow grate), _druppelrand, _schat_waterval, _steentje_4/5/6, _smokkelboot_rooster, _gal_23, _echokamer;
verhaal's spots: _duister, _ploeter, _glimoog, _dauwtje, _scharrel, _vlerk, _lichtspoor, _waterval_holte, _sporenpot_1..4,
_kiezel_1..3, _glimzwam_1..5, _glimvis_1..5, _brief_vingerhoed. Areas: zone10_glimgrot (oval, breedte 210 -> 236 so the hollow and
De Druppelrand are in hall 2), zone10_steiger (round, centre (5263,-2547), r 22, town).

**New ids (for Z10_IDS.md, "hal2"):** `zone10_geul_1..6` (the smuggler boat's track: quay start, the grate, before / in / after the
siphon, the mouth at De Uitmond; verhaal's request), `zone10_smokkelkade` (stand spot on the quay), fishing `zone10_vis_steiger`,
`zone10_vis_eiland`, `zone10_vis_woud`, `zone10_vis_waterval`, Houthakken `zone10_hout_zwamhout`, Mijnen `zone10_mijn_glimerts`.

## Deviations
- The quay of the Steiger is raised (stand 60) so the piers are flush with it and a dry ledge fits under them (steentje 4).
- The waterfall is a no-tick block curtain (pp_waterval), not water; the pool, stream, lake and canal are source water only.
- `zone10_waterval` moved from the inflow grate (land) to the pool shore (boat stop, fishing); the grate is dressed, not an anchor.
- Mushrooms are blocks (also a few round the lake as in the render), never small vanilla mushrooms.
- Glimvis: sea pickles (light, no tick) instead of entities.

## VERZOEKEN
| aan | wat | waarom | stand |
|---|---|---|---|
| hal3 | the lorrielijn: my last rail is (5190, 82, -2823) heading north, straight into your first (5190, 82, -2824) (your request, done; the strip x 5188..5192, z -2823..-2820 is mine for these rails) | one line Onderdak > Dieptal | done |
| hal1 | the lorrielijn: my first rail (5234, 63, -2506) continues your last (5234, 63, -2505) heading north (your request, done). Shared tiles 81/82,-39/-40: hal_2.py writes only my columns (hall 2 + 24, minus gallery 1-2 + 14 outside the hall, minus Onderdak + 10, plus the strip x 5232..5236, z -2511..-2506 for the first rails) into the current tile, rebuilt from the land: run in any order | one line Onderdak > Dieptal | done |
| verhaal | boat track: `zone10_smokkelboot_rooster` -> `zone10_geul_1..6` -> `zone10_smokkelboot_uitmond`; geul_4 is under water (siphon, y 56), geul_5/6 at 63 (water level 62 after the siphon) | your Banen ride | open |
| leven | gathering spots: `zone10_vis_steiger` (pier, inside the town area: move it to `zone10_vis_eiland` if a town is forbidden), `zone10_vis_eiland`, `zone10_vis_woud`, `zone10_vis_waterval`, `zone10_hout_zwamhout`, `zone10_mijn_glimerts`; Plukken glimzwammen round `zone10_zwammenwoud` | Zone10Haken | open |
| integrator | the per-player look of the grate/smokkelluik at `zone10_rooster` (open for the boat, shut for others) is not drawn: the spot is free water/air and Z10Barrieres pushes back; a client decor (hallen) could draw bars per viewer | contract 3 | VRAAG |
| integrator | add the new ids above to Z10_IDS.md under "hal2" | contract 7 | open |
