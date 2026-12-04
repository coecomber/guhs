# Zone 10, the finishing slice (afwerking): what the other slices left "not done" (branch 125-z10-afwerking, from 125-z10 e4667ee07)

All per viewer and client side where it is story-dependent (the server's blocks never change), with the decor slice's tools (ClientLaag,
the palette swap of KathedraalGrauw made general as PaletWissel, client-only figures like NisSteentjes).

## What is where
| item | files | what |
|---|---|---|
| 1 smoke + warm air | `zone10/decor/Z10Wereldstand` (plan, places), `decor/client/WereldstandClient` | after `zone10_duim_om`: signal smoke from six peaks round the Pers (seen from outside the halls, within 480), cosy smoke from three cracks in the thumbprint on De Platte Top, warm fog + a line once ("Uit de spleten komt warme lucht...") and rising ash on the top; before: a cold snowflake now and then from the cracks |
| 2 thumbs | `decor/client/PersDuimen` | within 64 (horizontal) of the Pers and before `zone10_duim_om`: the three built thumbs become invisible barrier cells in the viewer's chunk copy (no light update; collision stays) and are drawn per frame from their own block models, lifted 3.2 and pressed down every 10 s (BOEM + dust); ~3000 quads for all three; far away or after the raid: the built blocks again (still) |
| 2 drills | `WereldstandClient` | before `zone10_hart`: pink crystal dust where each bit enters the heart, smoke over the winch houses, a grinding sound (within 40/64); after: still, the drill heads at the foot and the bits at the heart pink and white (client blocks) |
| 3 hall 6 warm | `PaletWissel` + `WereldstandClient` | after `zone10_duim_om`: every sea lantern in hall 6's oval glows as a shroomlight and the grey panes in front of the wall lamps turn orange (same light, same shape); a campfire with three seats on De Kade (5295,78,-3152), two lanterns in Het Duimtuintje; the decor slice's warmer fog was already there |
| 4 world changes | `WereldstandClient`, `decor/client/Smokkelbootjes` | refugees in De Vluchthoek (2 after hq01, +2 after the heart, +3 after hq08; vluchteling/vluchtelingkind models, client-only NlBeest figures within 56), a seller + goods + a sign at each of the three stalls of hall 7 after hq08, four strike signs in front of the ploeghuis after hq03 until the heart (new decor bit `STAKING`), three smuggler boats with a lantern on a round over the lake of De Glimgrot at night after hq02 |
| 5 film music | `tools/vadsrijk/geluid/holleberg_films.py`, `zone10/afwerking/{Z10Films, client/Z10FilmMuziek}` | five original cues on the work song (koningslaan 54 s, keukenkatje 27 s, hartslag 38 s, poort_open 17 s, troonzaal10 27 s), `vr.zone10afwerking.film.<scene>`, played through `GeluidSpeler.extra` like zone 8's films; koningslaan (a text panel) is recognised by the zone-10 scene panel near `zone10_koningslaan` |
| 6 deco + cosmetics | `zone10/afwerking/{Z10Sier, Z10Sierkleding}`, `tools/features/zone10_afwerking_sier.py` | six deco blocks + the Duimkoekje as T7 recipes lv 61..79 (Smeden; Bergsoep and Duimkoekje Koken), home by the Post; Vingerhoedje (hat), Duimafdrukjes (trail), Lamp van Knipperlicht (aura, blinks kort-kort-kort-lang while you stand still) from the raid's flags and a new 5 % roll in Knipperlicht's chest |
| 7 chores | | `zone10_wand_1..21` in hal3.json (+ hal_3_dorp.py); ids copied into Z10_IDS.md; `standInThema()` gone from the zone-10 bosses and the kerker bosses (their own themes exist); the disc: one per stack, lore "Past in een jukebox." |

Shared lines (marked `z10-afwerking`): `Z10HallenRegistry`, `Z10HallenClient`, `Z10DecorClient.init`, `Z10Decor` (bit STAKING), `DecorTekenaar.quads`
(package-private now), `beestjes/NlBeest.client`, `ambacht/Recepten`, `scheiding/ThuisWaren`, `kleding/client/Effecten`, `kerker/Z10KerkerLoot`,
`leven/Z10LevenRegistry.schijf` (stack 1), `zone10_verhaal/teksten10.py` (lore line), `tools/features/__init__.py`, mineable tags.

## Rebuild
`PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone10_afwerking.py` (texts, sounds.json, the sier assets);
music: `export GUHS_SF2=.../guhs_vw_tools/sf2/GeneralUser-GS.sf2; PYTHONPATH=tools/vadsrijk/geluid python tools/vadsrijk/geluid/holleberg_films.py`.
Positions were read from the tiles with `guhs_vw_tools/z10afwerking/{toppen,meer,plekken,duim}.py`.

## In the test client (Dutch)
`/guhs vadsrijk zones open 10`, opnieuw inloggen; vlaggen met `/guhs vadsrijk zone10verhaal vlag <vlag>`, stand met `/guhs vadsrijk zone10decor stand`.
- `plek zone10_pers_kade`, dan naar het dak of de buitenwerken: persen de duimen (BOEM elke 10 s)? FPS? `vlag zone10_duim_om`: duimen stil, lampen warm, kampvuur op de kade.
- `plek zone10_platte_top` met `zone10_duim_om`: rook uit drie spleten, warme mist, het zinnetje; buiten de berg: rook uit de toppen.
- `plek zone10_boortoren_1`: stof en geknars; `vlag zone10_hart`: stil, snoepkoppen (roze-wit) aan de voet en bij het hart.
- `plek zone10_vluchthoek` met hq01 / hart / `zone10_klaar`: 2 / 4 / 7 vluchtelingen. `plek zone10_kampvuur_grenspoort` met `zone10_klaar`: kraampjes.
- `zone10decor staking` (zonder hq03) bij `zone10_ploeghuis`: vier stakingsborden. `vlag zone10_smokkelroute`, `/time set 18000`, `plek zone10_steiger`: drie bootjes met een lampje.
- De films: `/guhs vadsrijk zone10verhaal scene <id>` (of de echte momenten) en luister. De deco: creative tab en de Smeden/Koken-lijst lv 60-80.

## Not done
- The thumbs' motion is drawn, not simulated: nothing on the server moves; walking into the raised part does nothing (it is a picture).
- The great doors still open only visually (decor's VRAAG stands).
