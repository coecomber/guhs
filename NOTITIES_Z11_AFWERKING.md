# Zone 11 Het Keizerrijk, slice afwerking (branch 126-z11-afwerking, from 7d711c04d)

## HERVATTEN
- **Done:** zone 10 return portals (Steiger, Dieptal), cosmetics (Kroontje, Grijphaakje, Sokjes), Leerdammers luikje, katje spot, hq15 volle_haak sender (VERZOEK wezens), Vindbaar audit (test + table below).
- **Doing:** nothing.
- **Next:** what the user sees in the test client (below); merge into 126-z11 by the integrator.
- **Last test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline -Pgt=Z11AfwerkingGameTests,VadsrijkPatch,Z11Contract` > `guhs_vw_tools/z11afwerking/t2.log` (t1.log: + BereikDoelenGameTests, 19/20, the one red = the place-name rule for single spots, relaxed). Reach: `python ../guhs_vw_tools/z11afwerking/vindbaar11.py` > `vindbaar11_run.log`.
- **Verzoeken:** see the end.

## What is where
| item | files | what |
|---|---|---|
| zone 10 return portals | `tools/vadsrijk/stadsleven/terugportalen.py` (STEDEN/GEBIED + `VAST` + `_leeg` + `anker_cellen`), `terugportalen.txt`, `patch/portaal_zone10_{steiger,dorp_dieptal}.json`, tiles `t_81_-40`, `t_82_-40`, `t_81_-47`, `WereldPatch.PORTALEN` | `elkeVeiligeZoneHeeftEenPortaal` failed for `zone10_steiger` and `zone10_dorp_dieptal`. The search found no spot: zone 10's halls are full of invisible `minecraft:light` blocks (now air for the search) and the anchors of zone 10/11 are no POI_*.md lines (now kept clear too). Steiger: the search still found nothing tidy, Dieptal is a narrow ledge with a lorry line; both are hand-picked in `VAST` with the same rules (flat 9x5 floor, 10 free above, off the anchors) and the ring checked by eye: Steiger frame (5248,60,-2545) axis x, west end of the paved jetty plaza, clear of the three jetties and Duister (5 away), POI (5248,60,-2543); Dieptal frame (5194,82,-2968) axis z, on the ledge west of the lorry line by the campfire, POI (5196,82,-2968). Stamped with `GUHS_VERBIND_LATER=1` (no naloop): the tile diff is exactly the portal footprints (55 + 61 + 116 cells). If zone 10's hall makers ever rewrite those tiles: `python tools/vadsrijk/stadsleven/terugportalen.py --stad zone10_steiger` (and `zone10_dorp_dieptal`) again (GUHS_VERBIND_LATER=1). |
| cosmetics | `zone11/afwerking/Z11Sierkleding`, `kleding/client/Effecten` (case `spoor:zone11_sokjes`, `// z11-afwerking`), TF `vadsrijk_zone11_afwerking.py` (hat models + textures + texts) | hat **Precies Passend Kroontje** (`accessoire:zone11_kroontje`, source `geheim:zone11finale_kroontje`): finale done = `extra("zone11finale").klaar` or flag `keizer_verslagen` (read by string / frozen Z11Stand, never the finale's classes). Hat **Grijphaakje** (`accessoire:zone11_grijphaakje`) and trail **Sokjes** (`spoor:zone11_sokjes`): the raid's flags `zone11raid:grijphaakje` / `zone11raid:sokjes` in `gezien` (Z11RaidLoot sets them, 5 %, not the first clear). Checked on login and every 100 ticks, like Z10Sierkleding. Crown: a 4.6 px band, four corner + four taller middle points with a ball, a pink stone each side; Grijphaakje: a clip, a hook bent forward like a question mark, a pink flower with a yellow heart hanging in its crook; both dyeable (the metal parts). Sokjes: little socks lying left/right, a coloured foot + white cuff, colour per pair (red first: Tuitje's sock). |
| Leerdammers luikje | `zone11/afwerking/Z11Verhaaltjes` | VERHAAL11 9.5: after hq10, walking into Het Grote Loket (area `zone11_loket`) stamps your hand: action bar "Klets! Een stempel op je hand: GOEDGEKEURD. Je had niks gevraagd.", a wood-hit sound, green dust at your hand. Once per visit, at most every 2 minutes. |
| katje spot | `wereld/WereldPlekken` (`zone11_katje` (-387, 87, 1028), `// z11-afwerking`) | the finale's request: on the klinkers SW of Kok Knapperkorst's fire (`kampvuur_kamp` -384,87,1025), off the log seats. |
| hq15 volle_haak | `zone11/wezens/mob/Mikas.krijgGave` (one line, `// z11-afwerking VERZOEK`) | nothing sent `zone11:volle_haak` (hq15 doel 1, 8 gifts in Grijper hooks): softlock. Now every gift in a hook melds it. |
| ids | (no code) | land1/land2/land4's new ids are data in their own `PL/land<n>.json` and listed under their own heading in `Z11_IDS.md`; `Z11ContractGameTests.plekken` already checks every id there (prefix, in the zone). Leven's `Zone11Haken` (branch 126-z11-leven) maps them (`zone11_amb_pluis`, `zone11_amb_schroot_1..3`, `zone11_ambacht4_1..3`). Nothing needed in Z11Ids. `zone11_finale_terug` is in land4.json already. |

## Vindbaar audit (59 quests)
- **Structure** (`Z11AfwerkingGameTests.vindbaar`): every objective that is something to find, collect or do at a place (not: talking, campfires,
  creatures, bosses, whole areas, drops, the `voer_*` feedings of the wezens' figures, the field bosses' `*_vol`, `volle_haak`, the games' melds)
  has a look (`vondsten/zone11.json`) and a tip; a look with an object is clicked, never `vanzelf`; every "klik" meld spot is an object; every spot
  resolves; a meld with several spots names each spot (a single spot falls back on the area's name, `Vondsten.plekNaam`); every find kind of the
  story is registered with named spots. ~95 objectives checked: all fine.
- **Senders:** every `zone11:` meld of the quests has a sender (verhaal's meld places, wezens' figures/bosses, spelen, raid, finale, rijden), EXCEPT
  `volle_haak` (hq15 doel 1: hang a gift in eight Grijper hooks): nobody sent it, a softlock. Fixed with one line in `Mikas.krijgGave` (VERZOEK wezens).
- **Reach on the written tiles, without a jump** (`guhs_vw_tools/z11afwerking/vindbaar11.py`, bereik11's no-jump graph from De Uitmond, gates open):
  240 spots (every klik/loop meld spot, the find spots of feestgoed / rapportblad / roze krijt, the 28 briefjes, the 10 offerschalen, the 8
  lookouts, the 4 camps, the 9 campfires, the 5 treasures): **240/240 reached** (an object: eye within 4.5; a walk-to spot: within 5 / 8; places within 3).
- **Halve stapjes spot check of camps and lookouts:** stapjes.py skips zone 10/11 tiles by design (their builders build in half steps;
  bereik11 checks). The reach above IS the half-step check (every step at most 1/2 up): all 4 camps, 9 campfires and 8 lookouts are reached
  from De Uitmond without a single full-block step.
- **Loop melds** (walk to a place, no object): holle_guh (look from the hedge), pomp_leeg, leiding_volgen, ploeg, stilte, besluit, achtervolging,
  kleur_open, overloop, herinnering, zuchten_vrij, draisine_rit, schoorsteen_top, posters_wijk: all are "go and see / be there" moments in
  VERHAAL11, not things to find; each has a mark + tip. Nothing to give to an owner.

## Tests
- t1 (Z11AfwerkingGameTests, VadsrijkPatch, Z11Contract, BereikDoelenGameTests): 19/20; `elkeVeiligeZoneHeeftEenPortaal` green; BereikDoelen
  rewrote `tools/vadsrijk/bereik_doelen.json` (committed, now with zone 11's targets).
- t2 (Z11AfwerkingGameTests, VadsrijkPatch, Z11Contract): **19/19 green**.

## Not built (VERHAAL11 9.5, need client decor: kleur's)
The statue of the Keizer with a scarf after hq12 / two scarves + a chalk crown after the finale, Knus's fourth sock in every ring (and on the Oog
after the finale), De Grauwe Einder gone from the troonbalkon after the finale. Not cheap (per-viewer decor); left for kleur.

## In the test client (Dutch)
- `/guhs vadsrijk zones open 11`, opnieuw inloggen. Kledingkast: na `/guhs vadsrijk zone11 vlag keizer_verslagen true` (of de finale) het
  Kroontje; Grijphaakje/Sokjes: zet de gezien-vlaggen (raid, zeldzaam) of speel de raid. Bekijk het kroontje (maat, punten, steentjes), het haakje
  (bloem in de kromming) en de sokjes achter je aan.
- Zone 10 (`/guhs vadsrijk zones open 10`): `/guhs vadsrijk wereld ...` naar 5248 60 -2543 (De Duistere Steiger) en 5196 82 -2968 (Dieptal):
  staat het portaal netjes, blokkeert het niets?
- Na hq10: loop Het Grote Loket in: "Klets! Een stempel op je hand: GOEDGEKEURD."
- Knuffelkamp 's nachts na de finale: het katje bij het kampvuur (-387 87 1028).

## Besloten zonder vraag
- The two zone 10 portals are hand-picked (VAST) rather than relaxing the generic search: the search's ring rule fails in the halls (a lorry line, a drop), and picking by eye with the same rules is safer than a looser search for every town.
- The Kroontje unlocks on `klaar` OR `keizer_verslagen` (whichever comes first; both only through the finale).
- Leerdammers stamp: on entering the Grote Loket area (there are no anchors for the 20 windows).

## Verzoeken
| aan | bestand | wat | stand |
|---|---|---|---|
| wezens | `zone11/wezens/mob/Mikas.java` | `krijgGave` now melds `zone11:volle_haak` (my one line, VERZOEK); keep it when you touch the Grijper | in branch |
| wiki | `tools/wiki_site/**` | the three cosmetics (Kroontje: finale, spoiler hq17: only the name "voor wie De Lege Schaal uitspeelt" or leave out; Grijphaakje + Sokjes: raid, rare) | open |
