# Zone 10, slice hal1: the foot, the poortmond, Onderdak (hall 1) and gallery 1-2 (branch 125-z10-hal1, from 125-z10 ae8d73721)

## Build
```
python tools/vadsrijk/zone10/hal_1.py [--droog] [--geen-pass] [--geen-keur] [--npz file]   # ~1 min, then verbind + vrijpad on the 19 tiles
python tools/vadsrijk/zone10/hal_1_diff.py [base]      # tile-diff proof: every changed cell lies in the slice's columns (default base = land ae8d73721)
python tools/vadsrijk/zone10/hal_1_foto.py <map> [--klad] [--npz f] [breed oog poortmond galerij galerij_noord terras]
python tools/vadsrijk/zone10/bereik10.py               # the land's walk check (main route, hall 4 only via Schacht 13, no way out)
```
- Needs the land's caches `tools/vadsrijk/_cache/z10_basis.npz` + `z10_plan.npz` (copied from `guhs_vw_z10_land`, gitignored) for `land_massa`.
- **Idempotent and merge-friendly:** the build always starts from the LAND's tiles (`git show ae8d73721:...` into `_cache/hal1_land`) and writes
  only its own columns (`hal_1_kit.masker()`: hall 1 + ~10 blocks of wall, the gate mouth + the square in front, the bee spot and road end,
  gallery 1-2 up to the rim of De Glimgrot) into the CURRENT tiles. Integrator: after merging other slices into shared tiles
  (t_81/82_-39/-40 with hall 2), just rerun `hal_1.py`. Tiles: 79,-36;79,-35;80,-38;80,-37;80,-36;80,-35;81,-40..-35;82,-40..-36;83,-38;83,-37.
- **Hollow mountain:** the land's pre-hollow rock (maak10.Bouwer) tells where tile air is "inside the rock"; every cell carved or opened gets a
  rock skin behind it (`huid`), and the build also closes the land's own skin gaps in its columns (there were holes at the foot near
  5181,73,-2254 into the hollow ground: 38 cells closed).

## What is built (files: `hal_1.py` main, `hal_1_kit.py` IO/mask/light, `hal_1_stad.py` the town, `hal_1_foto.py`, `hal_1_diff.py`)
- **Foot (outside):** paved square r 16.5 at y 76 (mossy stone bricks, half overgrown, blended to the ground), sign board "DE HOLLE BERG",
  campfire `zone10_kampvuur_voet` with log seats, bench, lantern posts; a road in half steps (dirt path + spruce slabs) from the end of the
  mainland path (5128,-2231) to the square, trees taken out of its corridor; the **imkerplek** (5 beehives on a shelf against a dry-stone wall
  facing south, flower bed, "KORVEN / Niet aaien.") with its own path.
- **Poortmond:** stone-brick Nogdieper arch ring round the opening with a chiseled keystone (two cauldrons = the worn bowls), worn stone path,
  three WELKOM-mats (`guhs:deurmat_welkom`) + sign "WELKOM. VOETEN VEGEN. SOEP?", Bertrand's sleeping bag outside, Oma Dunnetje's spot in
  the sun, yellow/light-blue wool banners on both walls (like the render), first lanterns ~25-35 in, **steentje 2** in a crevice at eye height
  in the east wall where the daylight stops (a stone-brick step in front, so it is reached running).
- **Lorriestation** (west side of the passage): platform, roof on posts, two parked ore carts, a **bell** (`Z10Hal1`: right-click =
  `zone10_rijdier:verzetslorrie`, null-safe), sign; anchor `zone10_lorrie_start`.
- **Lorrielijn:** 269 real rails (`minecraft:rail`, correct shapes incl. ascending) from the station through its own gap in the verzetsmuur,
  along the west foot of the hall (b ~31.5), into gallery 1-2 on x 5234 (3 from the west wall), y 76 -> 63, ending at **(5234, 63, -2505)** on the
  rim of De Glimgrot: **hall 2 continues the line from there**. Sleepers (stripped spruce) under every other rail.
- **Verzetsmuur** (axis-aligned across the passage end, z -2311/-2310): carts, beams, barrels, hay, baskets; the gate (posts + beam,
  "ONDERDAK"), a rail gap ("LORRIES rechts houden"), chalk signs (ONDERDAK. NIEMAND SLAAPT HIER KOUD. / ook jij niet, BERTRAND. / SOEP > /
  WACHTWOORD: (opgegeten)); a walkway on the inside with stairs (Dichtbij stands on it), Dichtbij's guard hut.
- **Plaza** (r 15.5 round the campfire `zone10_kampvuur_onderdak`): brick/packed-mud/granite rings, benches, posts. **De Soepketel** west of it
  (giant kettle r 2.6 on three campfires, ladle, roof, soup bell, two long tables of 7), **Het Breihuis** (2 floors, white banners = maps,
  wool balls, rocking chair; Knus inside), **Het Onderdekentje** (2 floors, inn), **post** (+ postzuil) and **bank** (iron vault) near the gate,
  **Kwartiermeester's kiosk**, **market** (4 stalls, Breiwol = wool), **smithy corner** (leermeester smeden), **De Raad** (round table, 8 stools,
  red/yellow canopy, "Wie praat, breit mee."), 7 small houses, the land's return portal untouched.
- **De Vluchthoek** (NE end by the gallery): 5 pup tents (tent cloth), 3 bunks (`guhs:stapelbedje`, `zone10_bed_1..3`), blankets, a board "WIE ER
  NOG KOMT"; **steentje 1** beside the middle bunk.
- **Terraces:** 9 stair flights (4 half steps each, some built out from the lower floor where the terrace is narrow), 3-wide plank boardwalks
  along every terrace 80/84/88/92 on both sides (built out over the lower terrace, fence + lanterns on the hall side), **11 rooms cut into the
  risers** (round door frames, window, shroomlight, bed, barrel, lantern), 6 washing lines (`guhs:vw_waslijn`).
- **Two rock pillars** (approved render; moved off the portal: hall (-46,-36) and (40,-36)).
- **Het Kraaiennest:** 9x9 timber tower with a square spiral of half steps to the balcony at y 100 (end-rod telescope towards the gate), and
  **De Lampenmansbrug** (3 wide, railing, hung on chains) to **the lamp crown** over the plaza (ring deck at 100 on four chains, lanterns under
  it, the lamp man's barrel and sign); **steentje 3** lies on the crown ("bovenop de hoogste lantaarnketting"), reached on foot.
- **Lanterns on chains:** 285 from the dome on 6 heights (88..132 + the highest row), in small bundles; 30 street posts + plaza/route posts.
- **Gallery 1-2:** lantern posts both sides, a hanging line on the axis, chalk arrows "SOEP >" / "< SOEP" on the walls, two benches, the sock
  chapel (niche, red/white wool sock, candles, "Voor wie nog loopt."), **the bat nest** in the ceiling of a low side cave in the west wall
  (`zone10_vleermuisnest`, reached on foot), the four wool tracks `zone10_spoor_1..4` on the floor towards it.
- **Light (BOUWPLAN10 4):** warm only (lanterns, campfires, shroomlight); block light >= 7 checked on every walking route (streets, both
  squares, road, passage, gallery, boardwalks, stairs, round every anchor): 1696 hidden `light[level=10]` blocks where the decor is too dark;
  74 route cells stay just under 7. No lava, no flowing water, no small mushrooms/vines/sand/gravel/dripstone.

## Checks (last run)
- `hal_1.py` walk check (zone8 kit keuring, running only = half steps, there and back): **anchors 40, faults 0**; every wooden door reached on
  both sides (24); no floating parts. Unreached covered floors are roofs, pillar flare ledges and the top terrace 96 (no route).
- `hal_1_diff.py`: 18 tiles changed, **0 cells outside the slice's columns**. `bereik10.py`: main route plaza -> halls 1,2,3,5,6,7 -> Grenspoort
  -> land I all REACHED; hall 4 only via Schacht 13; no way out of the halls.
- Gametests `compileJava kaartPak runGameTestServer -Pgt=Z10Hal1,Z10Contract`: **All 8 required tests passed** (log
  `guhs_vw_tools/z10hal1/gametest1.log`; two runs wrote into it, the second one lost the gradle lock: the line that counts is the GameTestServer one).

## Anchors (PL/hal1.json, 42)
World anchors: zone10_voet, _kampvuur_voet, _imkerplek, _deurmat, _verzetsmuur, _onderdak (hub), _kampvuur_onderdak, _soepkeuken, _herberg,
_breihuis, _post, _bank, _marktkraam, _vluchthoek, _kraaiennest, _gal_12, _steentje_1..3. Story spots with the verhaal ids (exact, they win over
Z10VerhaalPlekken.EIGEN): npc zone10_knus, _dichtbij, _kolenpan, _wolsok, _moos, _dunnetje, _pikkie, _wisselpost, _bertrand, _kwartiermeester,
_bank, _kramer, _leermeester_smeden, _leermeester_koken; poi _bed_1..3, _ketel, _lorrie_start, _vleermuisnest; vondsten _spoor_1..4.
Kept from the land: zone10_poortmond, zone10_terugportaal. Areas: unchanged (contract/land shapes fit the build). No new ids.

## Deviations
- The lorry station (zone10_lorrie_start) is by the poortmond on the west wall where the rails start (rijden notes), not "aan de oostkant van
  het plein" (verhaal's where-text): see VERZOEKEN.
- Rails run on the west side (the gate passage and gallery 1-2 are both on the west side); the land's gate passage cut the west terrace 80 band
  deeper (b up to ~39) than its formula; the boardwalks follow the real edges.
- Pillars moved (render positions overlapped the land's return portal); the verzetsmuur is axis-aligned across the passage end instead of the
  render's stone wall with two round towers; holwoningen are rooms cut into the 4-high risers (the terraces are 80..96 every 4, not 82..100).
- Steentje 3 lies on the lamp crown at y 100 (contract guess 140): on foot via the Kraaiennest and the bridge.
- vrijpad takes out one hanging lantern (the Breihuis door, 5267,79,-2390) after every run: harmless, the content is stable.

## VERZOEKEN
| aan | wat | waarom |
|---|---|---|
| verhaal | where-text `zone10_lorrie_start`: "bij het lorriestation in de poortmond, aan het begin van de lorrielijn (luid de bel)" | the station stands by the poortmond |
| hal2 | continue the lorrielijn from (5234, 63, -2505) (north, ascending/flat) through De Glimgrot towards gallery 2-3 | rails end on the hall-2 rim |
| rijden | the bell of the station calls `zone10_rijdier:verzetslorrie` (Z10Hal1); the line has 269 rails in hall 1 + gallery 1-2 (> 150 needs hall 2/3 too) | lent lorrie |
| integrator | rerun `hal_1.py` after merging slices that share tiles 81/82,-39/-40 with hall 2 (it only rewrites its own columns) | binary tiles |

## Spiekregels
`/guhs vadsrijk zones open 10` + relog; `/guhs vadsrijk zone10wereld plek zone10_onderdak` (also _poortmond, _kraaiennest, _steentje_3,
_lorrie_start, _vleermuisnest, _imkerplek, _vluchthoek). Look at: the plaza at eye height (lanterns, crown), the Kraaiennest spiral + bridge,
the terraces (stairs, boardwalks, rooms), the station bell, the gallery chapel and bat nest, the gate square outside at day and night.
