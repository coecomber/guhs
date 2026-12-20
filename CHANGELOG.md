# Changelog

All notable changes to Guhs. Versions follow `MAJOR.MINOR.PATCH`.
(The history from before the first public release is in [CHANGELOG-DEV.md](CHANGELOG-DEV.md).)

## 1.14.1 — Minecraft 26.1.2

- **Fixed:** travelling straight from Guhscape or the Snuffeleiland to Het Vadsrijk could put your own survival items in the Vadsrijk inventory. Every place with an inventory of its own now gives everything back before the next one puts anything away.

## 1.14.0 — Minecraft 26.1.2

- **Guhscape:** a whole old-school point-and-click game inside Guhs. Buy the Retro guh-pc in the Guhpixel shop (250 Guhpixel coins), put it down, log in, make your own guh and play in the medieval world Oud-Guhland. Guhscape has its own inventory, skills and progress; your survival things are stored safely while you are logged in and come back when you log out.
- **Controls:** click to walk, right-click for a menu, middle mouse button to look around, scroll to zoom, everything in ticks of 0.6 s. F1-F4 open inventory, prayers, magic and equipment (can be changed; Shift+F = the normal Minecraft key). Many settings, among them hidden roofs, XP drops and helpers.
- **The Guhschool:** a tutorial island with 19 stations that teaches every skill, with a quest tracker (panel, minimap arrow and marker).
- **21 skills to level 99** (Bouwen and Monsterjacht are visible but come later), three quests in Knabbelstede, farming, thieving, agility, hunting, runes and more.
- **Combat:** attack styles and weapon speeds, bows and magic, prayers you can switch per tick, special attacks, food and potions.
- **12 bosses** in their own lairs, from the Rattenkoning in the sewers (a good first one, for practising prayers) to Hatsjoerak, the dragon with a cold. Dozens of other creatures. Guhs are never enemies.
- **The world Oud-Guhland:** Knabbelstede, Tikkerdam, Knorrewoud and the Knaagberg, the Zilte Kust, the Dorre Rand, the Grommarken and islands, with ferries, dungeons and music per area.
- **Not in yet:** a bank, shops, Bouwen and Monsterjacht; a few bosses need tools that can't be found in the world yet.

## 1.13.1 — Minecraft 26.1.2

- **GuhGuh GO link** (only app → Minecraft): `/guhs go koppel` gives a six-character code (valid 10 minutes) to enter in the phone game GuhGuh GO under Trainer → Minecraft koppelen; `/guhs go status` and `/guhs go ontkoppel`. Achievements in the app give six new titles (GuhGuh GO-pionier, Guhjager, Omvadser, Eierbroeder, Maatje voor altijd, and Kastelenridder for later) and a few plushies and bunting (no gameplay power). The server fetches them every minute and right after you log in; a full bag drops the gift at your feet. Off unless the server has the shared key file (server config `guhs-guhguhgo.toml`, default `/etc/guhs/go-mc.sleutel`); all calls run off the server thread with short timeouts, and a down API never lags or crashes the server.

## 1.13.0 — Minecraft 26.1.2

- **Zone 10, De Holle Berg** (lv 84-92): a hollow mountain range with seven giant halls (the resistance town Onderdak, De Glimgrot with its underground lake and smuggling quay, the miners' valley Dieptal, a hidden hall, De Kristalkathedraal, the fortress De Grote Pers and De Grenspoort); 43 quests, 21 Gelukssteentjes for De Gelukswand, the smugglers' boat under the mountain to the outer ring of Het Keizerrijk, 15 creatures, field bosses De Grote Boorworm and De Kristalreus, the Bergeshart fight, the dungeon De Diepe Mijn (lift cage down, three bosses), the raid for 1-10 players, 5 pets, 3 mounts with two looks each (Mijnlorre that drives itself on rails, Rotsbok, Glimrups that climbs walls), four games (Lorrierace for up to 6, Echospel, Kristalstemmen, Koekjespers), town music and the miners' choir, gathering spots and deco recipes, return portals at De Duistere Steiger and Dieptal.
- **Zone 11, Het Keizerrijk** (lv 92-100): four rings around the Lege Schaal (De Bezette Dorpen, De Pompgordel, the capital Grauwhoven, De Hongertrappen), each wall opened by a Keizersring with its own scene; 59 quests; freeing a ring plays a colour wave that turns the grey land green and pink again (houses, plants, round guhs, music, no attacks in freed land), per player and for good; the Geefmandje (cookies, socks, flowers) for quests and the raid; 4 field bosses, the raid for 1-10 players and the solo finale against the Keizer (your own copy, retryable through the Gids); 5 pets, 3 mounts with two looks each (Ploegos for two, Pompdraisine, Formulierenvlieger that glides) and the draisine network over the Vadsleidingen (a resistance draisine to borrow at the camps); four games (Geefronde, Leidingpuzzel, Stempelspel, Posterplakken); music per land (grey and freed), town life, gathering spots and critters in freed land.
- **The continent is complete** (zones 6-11). Both new zones are open to whoever finished Hoogvads; levels are advice. Never-visited land of the new zones is generated fresh.
- **The second moon (het Oog)** is grey and grows towards the east; it turns pink per player after their own finale.
- **Vahoegje** grows up after the finale: a land mount as fast as the Guhwolf (0.37) that flies over zones 1-5 once all five Verkenningsboeken are at 100 %, and over the continent once zones 6-11 are (Het Piep Paradijs does not count); elsewhere a wing hop with a hint. The Gids has a Vleugels page.
- **Verkenningsboek and website:** pages for both zones; the map on guhs.nl shows them.
- **Title Nerd** can be earned now that the continent is complete (every continent page rewarded, Het Piep Paradijs included).

## 1.12.5 — Minecraft 26.1.2

- **Campfire travel:** the travel screen now has a row of zone tabs on top (arrows, a click or the mouse wheel go through the zones) and shows only that zone's campfires below; it opens on the zone you stand in.
- **Vadswatt:** more Automaat-Bezorgers (one more in De Pijpensteeg, het Ertsplein and het Spiraalplein, up to two in the meadows) and the Opwindmuisje now comes along 5% of the time (was 3%).
- **Website:** the no-man's-land of Het Ridderrijk is no longer empty on guhs.nl (the export now builds the book with every zone open).

## 1.12.4 — Minecraft 26.1.2

- **De première (Zwanenburcht):** the swan-ring step now points at Pirouet's lectern on the shore, where the puzzle is, instead of at the jetty (which only offers a boat ride). Clicking the jetty during that step also tells you where to go.
- **Drie vlaggen (Ridderrijk):** the tracker now points at the banners in the great castle halls instead of the gate banners (which do not count), an empty hall banner shows a blank cloth instead of only a rod, and clicking a gate banner during the quest tells you to go inside.
- **De Rijdende Burcht (raid):** in the chase no wheel took damage when the raid was started fresh (the yellow wheel was set up before its part of the world was loaded, so it never came loose). The chase now checks every second that the yellow wheel is loose.

## 1.12.3 — Minecraft 26.1.2

- **Quest tracker:** when the next main quest still waits for another quest (like "Het toernooi begint", which waits for the Ridderpaard quest of Stalmeester Haverbuik), the tracker now shows the step of that quest first, instead of sending you to a quest giver who has nothing for you yet.

## 1.12.2 — Minecraft 26.1.2

- **Day and night field bosses:** Queen Wormelina and De Ontspoorde Stoomwals only come by day, The Salt Colossus and De Vonkenkoningin only at night. When their respawn time is over at the wrong time of day, the arena board and the Bazenboek now say "returns when day breaks / night falls" instead of standing on 0:00.
- **Zone-7 pets:** the Opwindmuisje (Automaat-Bezorgers) and the Stoomkikker (Stoomkevers) now drop 3% of the time instead of 1%.

## 1.12.1 — Minecraft 26.1.2

- **Lag fix:** the turning gear wheels of the Tandwielgang (zone-7 dungeon) moved their spokes to 0,0,0 as invisible displays on every turn (a partial entity load reset their position); tens of thousands piled up next to Zwamzoet and lagged the server for whoever came near. Spokes now keep their data (`Nbt.merge`), leftovers are removed when they load. The melting crystal shards of zone 2 had the same pattern and are fixed too.
- **The very first Guhrad:** whoever found the secret shaft before taking the quest can now complete it (the room counts again while the quest waits).
- **Wijstoren raid:** the middle of floor 3 only takes you out after the reward chests have landed and you stepped away once; chests left behind in the tower are handed over when you leave or come back in through the door.
- **Kiezelgroeve:** 16 ore spots instead of 10 (the quarry floor on the live server is stone now).
- **Blub-koortje:** explains itself: where to stand (a lilac ring), the Blub whose turn it is glows for you, on-the-beat / early / late feedback, sounds on the Players slider, and a longer reach while you sing (two Blubs were out of reach).
- Lookout hints of the Weerheuvel and the Noordvuurtoren no longer say "climb to the top".

## 1.12.0 — Minecraft 26.1.2

- **Zone 8, Het Ridderrijk** (lv 74-82): four castle towns (the Hert, Zwaan, Beer and Das orders), Het Grote Toernooiveld, eight outposts, a hidden fifth castle; 43 quests (7 main), 92 NPC looks, 10 creatures, 5 pets, 3 mounts with two looks each (Ridderpaard, Reuzenzwaan, Zeepkist), field bosses De Roestige Reus and the homesick dragon, the dungeon under De Kroonruïne with three bosses and the Ronde Tafel, the raid for 1-10 players, four tournament games (joust, cake fight, archery with a falcon, soapbox race), the dragon guesthouse, the Gouden Knabbelbeker, your own coat of arms (32x32) on cloak, shield, mount, lance and banners, music, town life and gathering spots.
- **Zone 9, Het Opengeslagen Boek** (lv 79-86): a 606 x 466 open book with thirteen fairy tales and no main line; 32 quests, 67 NPCs, closing lines and pop-up scenery that open per player, 32 lost strips, 7 creatures, the wolf field boss in three phases, 2 pets, the Pompoenkoets and the Voorleesboek (moves like the flying carpet), clothes and deco, chess puzzles and rhythm games, De Boekenlegger rest stop, music and gathering spots.
- **Both zones** are open to whoever finished Hoogvads; levels are advice. Never-visited land of the new zones is generated fresh.
- **Quests you can find:** every "find n" quest in zones 1-7 and the no-man's-land has a real object for each find (posters on walls, hats, letters, feathers, scrap...), visible only to you while you have the quest, with a soft glow and a floating mark. Right-click to pick it up ("Rechtsklik: poster afscheuren"); riding past picks it up by itself, and finds under water still go by themselves.
- **Tracker:** points at the nearest find you still miss ("Volgende: Geiserplein") and lists the rest ("Nog: Klokplein, Tweelinghof"); every find shows what is left. Puzzle quests (the detective trails) show the area first and the exact spot after 5 minutes without a find. Objectives that may be done in any order: the nearest first.
- **Creatures:** for "cheer up" and "collect" objectives the tracker points at the nearest place where those creatures really are, and the creatures your quest still needs get a small mark above their head.
- **Things to click** (valves, cranes, soup bowls, lanterns, levers...): a mark and a tip; multi-place objectives go to the nearest one left.
- **Gathering spots** (Ambachten book, Plekken tab and Verkenningsboek, every zone): the real name once you know the area, the craft and level it needs (red when you are too low), "nog niet geweest / je was hier, nog 1x oogsten / gevonden", coordinates, and a click points the tracker arrow at the nearest full spot. Hidden areas stay hidden.
- **Hoogvads:** the cloud lifts and hatches have a visible mark and tip; the fin ladders reach the floor again (the world was already repaired on the live server).
- **Quest texts** checked against the real places in every zone: wrong directions, places that do not exist (waterfalls, balconies, a table), "zoek de glinsters" replaced by what to do and where.
- **Zone 7 fixes:** the roof route (Station ward and De dakterrasroute) and the crane quest pointed at spots you could not reach: moved to real reachable spots. The Weerheuvel and Noordvuurtoren lookouts stood on a dome and in the lantern of the lighthouse: moved to spots you can stand on (whoever had them keeps them).
- Fixed: the Wardrobe no longer shows clothes of closed zones to players who found Het Piep Paradijs; walking from the Zijdeland to a new zone no longer sends you by airship.

## 1.11.5 — Minecraft 26.1.2

- **The continent is free:** whoever may come there (Hoogvads done) may enter every zone and take every quest, in any order; no level lock on quests, the airship line or De Kopermijn. Levels are advice ("Aanbevolen: level 69"). Quests that follow another quest of the same zone still do.
- **Far under a creature's level** (continent only, dungeons and raids included): up to 3 levels is normal damage, every level below that x 0.9 of the level above it. The level on the nameplate turns orange from 4 and red from 8 levels above yours; a one-time tip explains it.
- The full-album message of the Paradise names the right guh (Burgemuis Kaasje).
- Website: Fingers of zones that are not open yet have no name.

## 1.11.4 — Minecraft 26.1.2

- **Het Raderstation** (zone 7, main quest): the gear springs drop from Poetsers and Bezorgers wherever they are (60 %). They asked for a creature beaten in `z7_vadswatt`, but nothing spawns in the safe town: the silent streets are areas of their own, so the quest could not be done (only in the dungeon behind it).
- **Silent streets:** creatures spawn on street level only (the search from the top put 20-70 % of them on roofs and towers), every street has Dempers and automatons, and the tracker points at the nearest street. All four kinds of Dempers count for Het Stille Bevel.
- **De Vadshoeves:** Vonkjes and Vonkwezens on the fields (two side quests send you there for them); a spawner inside the town border that never worked is moved.
- **NPCs in plants:** a right-click on grass, a flower or a bush with an NPC behind it clicks the NPC.
- The hatch of Het Hart van de Centrale says that it opens in main step 4. A game test checks that every creature quest can be done.

## 1.11.3 — Minecraft 26.1.2

- **Worn jewellery after logging in:** the server now sends the worn pieces at login; before, someone who logged in inside the Vadsrijk saw empty slots until the first creature (nothing was lost).
- **The ruined lookout tower** (no-man's-land): the spiral stair could not be walked (the ring's corners were wall, the door arch blocked the first step). Now half steps all the way up.
- **De Dadelapenbende** (zone 6): the six date baskets stand at real palms beside the walkways (four of the six hung in the air, partly over the water).
- **De Zingende Zoutgrot** (zone 6): the crystal wall opens for whoever played the caravan song (nothing opened it, so the chest could not be reached).

## 1.11.2 — Minecraft 26.1.2

- **Het Piep Paradijs opens** (`GrauweNevel.PARADIJS_OPEN`): a hidden, non-combat zone in the mountain ring (world, residents, four new creatures, knuffelalbum, 25 small quests, Blub choir, own Verkenningsboek page, craft spots 48-75, ambience, pets and the Pluiseenhoorn mount). Found, not announced: hidden on the travel map, the quest board and the wardrobe until found, and in the mist on the website map.
- **Knuffelsprong key:** one press is one jump (key repeats no longer spend the second charge); a long hold or a second tap does.
- Title "Nerd" also asks for the Paradise page. The spyglass guh Vergeetje near the hidden entrance.
- Zijdeland coast: two unnatural shapes made natural.

## 1.11.1 — Minecraft 26.1.2

- **Balance round (owner, XP_BALANS_111.md):** new xp curve from lv 40 (doubles every 16 levels) with a one-time conversion of every stored total (`XpCurve`, level and bar stay, old totals kept in `extra.xp_oud`; an older jar reads inflated levels, so keep a players/data backup); steeper xp brake for creatures, bosses and caves (`Spelers.xpRemVijand`); cave and raid repeat shares; a defeated boss gives xp at most once per 10 minutes; xp bank +50 % (was +100 %); main-quest xp z4 1.10 / z5 .65 / z6 .5 / z7 1.35.
- **Creatures:** HP of zones 3-7 +3 % per level above 30; cave packs and elites x1.5, cave bosses of zones 2-3 x2.
- **Classes:** ult at most once per 45 s (Vahoege Plof 20 s) and stronger, cooldown reduction cap 50 -> 35 %, Drievuur 100/35/35 on one target, per-class compensation.
- **Ambacht:** 20 % more xp per action below craft level 48.
- **Zone 6:** the fourth star puzzle of Sterrenkijkersexamen (Zeemond pier) can open again (it lay outside the story box).
- Title "Nerd" for 100 % of the continent; Slakkie and Wolkwalkalfje in the Verkenningsboek; zone 7 bosses on the wiki; a new world map with the Grauwe nevel as mask.

## 1.11.0 — Minecraft 26.1.2

- **Het Vadsrijk grows a continent:** zone 6 Het Zijdeland (main line shortened) and zone 7 Vadswatt (town, quests, 14 enemy kinds, field bosses, the Kopermijn run, Het Hart van de Centrale, the raid De Wijstoren, 4 mounts, 8 pets), no-man's-land between them, the Grauwe nevel around the open part; the Piep Paradijs stays closed (`GrauweNevel.PARADIJS_OPEN`).
- **Login migration:** zone 5 and 6 main lines 10 -> 5 steps (`HoofdlijnMigratie`); nobody loses or repeats a step.
- **Mounts** +100 points on the continent (not Slakkie), Vadsfiets, Pluimguh stable, Vahoegje grows with raid clears; two C leaps on the continent.
- **Ambacht:** cap 80 while zone 7 is open, own level per continent spot (40-80), unlocks up to 80, Meesterproeven. Meester / Grootmeester stay at 60.
- **Boss xp:** cave bosses of zones 5-7 half a level first, then a quarter (was 86 % / 82 % each run); raid end bosses 50 / 25 %, other raid bosses 25 / 10 %; zone 6 main quests pay full xp.
- **Verkenningsboek:** zones left, category tabs in up to two rows, pets and mounts per zone (not counted), no-man's-land pages under their zone; title for 100 % of the continent. Zone 7 shows in the Bazen tab.
- **Survival:** vadskracht T1-T3 (58 blocks).
- **Wiki:** the whole continent, one spoiler step.

## 1.10.33 — Minecraft 26.1.2

- **Skillboom in the common menu frame (owner: "hij verspringt bij die pagina's"):** `BoomScherm` asked for its own 400 x 423 minimum, which defeated the scale-up; it now takes `MenuClient.kader()` like every other tab. New `klassen/boom/BoomIndeling` (geometry): the tree column is a scissor-clipped view that scrolls by wheel, by dragging the tree or the scroll bar; rows 34-38 px apart; badges beside the tree when there is room; a node is clicked on release and only without a drag; the Done button sits in the title band.
- **Campfire travel from Hoogvads to Vuurtoreneiland or Pierkop put you back on the whale (live: "een zacht wolkje vangt je op"):** `Z5WereldRegistry.vangnet` only asked "on the whale less than 40 s ago, now below y 128, moving down, inside the box", and both campfires lie under the whale. The net now forgets the last safe spot after a teleport (more than 8 blocks in a tick), when the player stands or swims below y 128, or rides / flies (`zelfdeVal`). Also covers the Reisguh and waking at a campfire. New `Z5KampvuurVangnetGameTests` (342 campfire pairs of zones 4-6 against all three nets).
- **Boss cores and kernsplinters (owner, after Luc's "ik krijg ze niet"):** a boss gives its zone's core 25 % of the time (was 15 %) and for certain the first time a player defeats that boss (`AmbachtData "kern_bazen"`; bosses defeated before this version count as new once); a boss kill without a core always gives one kernsplinter; elites give a splinter 10 % of the time (was 3 %). `AmbachtRegistry.KERN_KANS` / `SPLINTER_KANS` / `buit`.

## 1.10.32 — Minecraft 26.1.2

- **Knapzak: 6 rows per vak (owner: "meer rijen, niet grotere stapels"):** `Knapzak.RIJEN = 6`, 54 slots per vak (was 27); the 640 stacks, 7 vakken and 3 free stay. Slot addressing in the save is per tab, so slots 0..26 keep their index and rows 4-6 start empty (a 1.10.31 reader keeps 27..53 in `onleesbaar`). Bank unchanged.
- **Knapzak and Materiaaltas use the same frame as every other menu tab** (owner: "hij verspringt bij die pagina's"): both go through `MenuClient.kader()` again (the "Inventory" label row is dropped there to fit 6 rows in the common frame; the Materiaaltas panel is 16 px tighter). JEI is told the real on-screen rectangle (`GuhsJeiPlugin.registerGuiHandlers`, `Geschaald.echtVlak` / `MenuIndeling.echtVlak`), so its list sits beside the frame or hides; `MenuClient` lets mouse events outside the real frame through to JEI. Verified with real mouse clicks at 1080p GUI 2 (x1.5) and GUI 3 (x1.0) through the new dev commands `rclick` / `rscroll` in `AutoCheck` (script `tools/autocheck/knapzak_klik.txt`).

## 1.10.31 — Minecraft 26.1.2

- **Kapitein Roquefort, fase 3 (owner: "veel te kort, ik ga direct dood, geheel onduidelijk"):** the sinking telegraph is 10 s (`ZINK_TICKS = 200`, was 120), the fase-3 card stays for the whole telegraph, the overlay line counts down every second, and a pink `Vfx.zuil` stands on the wreck for the rest of the fight. Hits count from the moment the deck sank: the first about a second later, the first two 15 %, then 30 %. The red deck circle no longer covers the wreck (it lies 3 blocks down in a pit beside the deck: `roquefort_wrak` = 1686,221,-805, arena 1692,224,-821), the hull rim counts as on the wreck, and from the sinking on the whole wreck counts as the fight (35 of its 105 floor cells lay outside the arena disc). New `VadsrijkZ3RoquefortGameTests` on the real tiles.

## 1.10.30 — Minecraft 26.1.2

- **Knapzak bigger (owner request):** 7 tabs instead of 5 (`Knapzak.MAX_TABS`), 3 free for every character instead of 1 (`GRATIS`), and every slot holds ten normal stacks (640 / 160; unstackables stay 1). A big stack is saved as several vanilla entries with the same slot (the item codec's 99 limit), so old saves load unchanged and a rollback keeps the rest in `onleesbaar`. The menu caps cursor / hotbar / shift-click moves at a normal stack; counts above 99 are drawn small. Bank and Knuffelbond bank unchanged.
- **"Alles ➜ tas"** in the knapzak and "Alles opbergen" in the Materiaaltas share `Materiaaltas.allesOpbergen`, which now also sweeps every tab of the active character's knapzak (was: the 36 inventory slots only), with a feedback line.
- **Korf at 4/4 in a zone (owner request):** a click on a free hive stand opens `KorfWisselScherm`: your hives in that zone with their combs, pick one to remove, a warning that its saved-up honey is lost, and on confirm the old hive is deleted and the new one placed in the same action (`Imkeren.wissel`, server-validated offer). Dev: `/guhs vadsrijk ambacht korfwissel`.
- **Glinstergruis (owner):** a glittering ore spot always gives it (was 35%), a plain ore spot 1 in 5 times (was never); `Verzamelen.zeldzaamMateriaalKans`. Other kinds unchanged (35% on a glittering spot only). Was about 1 per 57 ore harvests, now about 1 per 4.

## 1.10.29 — Minecraft 26.1.2

- **Quest marker sent you from the whale's head to Lampionhaven (live: "De adem van Moeder Wolkwal", ~750 blocks):** `Z4Haken.route` tested "in zone 4" by x/z only, and zone 4's box runs to x 2559 under the west end of Hoogvads, so a player at x < 2560 on the whale with a target at x >= 2560 got "take Windvaan's airship first". New `Z4Haken.opDeKust(x,y,z)` (zone 4's box minus y >= 150 inside zone 5's box) for player and target. Affected every zone-5 step seen from the middle blowhole, Ooggaarde and eye balcony (432 targets in the new `Z5TrackerGameTests`). `QuestStap.inRijk` / `TEST_IN_RIJK`: a test seam so zone routes run on the gametest server.
- **Ambachten zone 5, fishing place 12 had no spots (live: 0 found):** `z5_vis_spuitgat` was anchored at `spuitgat_midden`, a street crossing without water. Now anchored at `spuitgat_zuid`, radius 28, 1 spot (the park fountain at 2586..2588,225,-544..-542), named "de fontein bij het zuidelijke spuitgat"; the changed anchor makes the server rescan it by itself. New test `hoogvadsVisplekkenHebbenWater`.
- Known, not changed: north/south words in Hoogvads texts are flipped versus Minecraft (the "noordelijke" blowhole is at z -495).

## 1.10.28 — Minecraft 26.1.2

- **No chest after Zilverstaart -> Grauwe Droom (live: Luc_Ermeling):** `Z5Droom.tick` read "no chest block at the chest spot" as "chest opened", but on a real server the chest first falls from the sky (`Kistceremonie`), so the player woke within half a second of the defeat; and `Z5Baas.verslagen` started the dream right after handing out Zilverstaart's chest. Now the player only wakes once the chest was seen standing and is gone again (90 s maximum stays), chests left on the cloud and in the Wolkwaldroom are handed over on waking (`BaasKist.lever` / `vanSpeler`), and once per server run for a player who cheered up the dream and comes within 6 blocks of the middle blowhole (also finds chests from before the fix).
- **Vadsrijk menu about 10% smaller** (`MenuIndeling`: at most 80% of the window width, 86% of the height; loose `EcoScherm` screens via `MenuIndeling.los`), crisp whole-pixel steps kept, containers unscaled.
- **Huisdieren tab paged** at 4 x 4 with Vorige / "Pagina x van y" / Volgende (mouse wheel too, opens on the chosen pet's page; `menu/Paginas`); the explanation no longer runs over the icons.
- Layout defects fixed in Karakter, Verkenningsboek, Rijdieren / stal, Ambachten, Instellingen, Ridders, Kledingkast, Materiaaltas, Markt and Premiebord (wrapping, column widths, buttons sized to their labels). Script `tools/autocheck/ui_1027.txt`.
- Known: `Z5DroomGameTests.haakEnWolk` fails (cloud floor count), also before this version.

## 1.10.27 — Minecraft 26.1.2

- **Zone 5 "Het Oog meten" softlock (live: Luc_Ermeling, "ik kan nergens klikken en zie geen grote telescoop"):** zone 5 copies its POIs into the shared map, so the shared ticker `NpcHaken.plekken` could count a zone-5 spot objective before `Z5Haken.plekken`, which then skipped the moment at the spot, the only thing that reports `z5:oog_gemeten`. The shared ticker now skips zone-owned spots (`NpcHaken.EIGEN_POI`), zone 5's reach is 6/10 like the shared one, and swallowed moments are caught up. The quest spot moved from the foot of the tower stair (2706,215,-444) to the dome room (2702,260,-446); a click on the telescope measures, and without a telescope block standing in the dome room measures. New world patch `sterrenwacht_telescoop` (pedestal + `guhs:guh_telescoop` at 2702,260..261,-442; only replaces air). Live: `/guhs vadsrijk patch sterrenwacht_telescoop --echt`.
- **Zone 5 "Proef van de Wolkwacht: de verdwaalde kadet" (live: Kadet Dons picked up, nothing registers):** the ESCORTE objective carried a fixed `plek: npc:z5_kadet_dons`, so the tracker kept pointing at the pier after the pick-up (`QuestStap.doel` now ignores the fixed spot for escorts: NPC before the pick-up, destination while a copy follows), and the arrival only counted within 8 blocks of `academie_oefenplein`, 27 blocks from the hand-in NPC (`Escortes`: arriving within 10 blocks of the hand-in NPC counts too, when its post is within 48 blocks of the destination).
- **Airship Hoogvads -> zone 4 dropped you at the Zuidvin (live: "de boot terug naar zone 4"):** line D's way down is the reversed route shifted 22 blocks, which crosses the south fin's fall-net box, and `Z5Bouw.vangnet` did not exempt airship passengers. It now skips players whose root vehicle is a `LuchtschipEntity` (all lines).
- **Opruimen:** salvaging asks for a confirmation from purple up (was blue); stars or a socketed crystal still ask.

## 1.10.26 — Minecraft 26.1.2

- **Client crash at every zone-5 boss (live: Luc_Ermeling, Hoogvads):** the Donderbuik, Gorgonzola, Zilverstaart and the Grauwe Droom extend `Z3Baas` (so they have the "vfx" controller and `BaasVfx` triggers `vfx_geraakt` / `vfx_fase` / ... on them), but their animation files live under `vadsrijk/zone5/` and `tools/features/vadsrijk_t_vfx.py` only merged the six `vfx_*` animations into `vr_*baas_*` files: GeckoLib then crashes every client that sees the moment (the same defect as the Mika-imker in 1.10.17). The four are now in the tool's `EXTRA` list and have the animations.
- `BaasAnimsGameTests.elkeBaasMetVfxControllerHeeftDeAnimaties` no longer checks a fixed list: it creates every registered `guhs:vr_*` entity, and each one with a "vfx" controller must have all six animations in its file.

## 1.10.25 — Minecraft 26.1.2

- **Workshop screen re-laid out (live: "knoppen rechts onderin buiten beeld, Maak en Nu over de andere knoppen"):** `WerkplaatsScherm` (smeden, koken, ...) was a fixed 340 x 236 panel whose Maatwerk stat buttons and Meesterwerk properties grew down under the fixed Maak bar and past the bottom (and with 1.10.24's scale-up past the window edge). Now 460-560 x 260-330 logical, the recipe list as tall as the panel, the chosen recipe in a clipped box that scrolls (scroll bar), the Maak / Maak 10x bar fixed at the bottom, the timing bar and "Nu!" side by side. Narrow stat buttons show the short name (before the brackets) with the full one as a tooltip.
- **Crisp scale-up:** `MenuIndeling.opschaal(sw, sh, needW, needH, guiScale)` picks the largest k / guiScale (whole real pixel scale), so the pixel font no longer gets uneven strokes (1.10.24 used steps of 0.05: e.g. x1.45). The menu frame scales up while it keeps at least 520 x 300 logical (`RUIM_W/H`): GUI 2 at 1080p -> x1.5. Loose `EcoScherm` screens likewise.
- **Container screens never scale up** (`MenuIndeling.kader(..., opschalen false)`, `VadsrijkMenu.kaderVast`): JEI places its item list from the unscaled panel rectangle, so it was drawn through a scaled-up knapzak / materiaaltas.
- The smid opens on your first piece; Karakter stat names get "…" and a gap before the number; tooltips and click areas respect a scroll clip.
- Dev: `/guhs vadsrijk ambacht werk <ambacht> <recept>` opens the workshop on a recipe; `runAutocheckClient -PautocheckWidth/-PautocheckHeight`; script `tools/autocheck/ui_1024.txt` (workshop, smid, shop, knapzak, menu tabs at GUI 2/3/4).

## 1.10.24 — Minecraft 26.1.2

- **Lantaarnlozen piling up at the top of the Schemerwortel (live: 232 of them at y ~290 above the trunk axis):** the Schorsstad spawners (ring terraces y 81-177) count their mobs only inside `Spawner.gebied()` (y min-6..max+6). The flying Lantaarnloze drifted up the hollow trunk out of that box, was no longer counted, so its spawner refilled, and nothing ever removed the stray. New 5-s sweep `Spawners.buitenBereikWeg`: every non-boss spawner mob outside its own spawner's box goes unless it is fighting (all zones). Gametest `dwalersBuitenHetVakWeg`.
- **Smid screen re-laid out (live: "knoppen met slecht leesbare tekst, knoppen over elkaar"):** logical size 460-540 x 250-320, a 7-wide gear grid that scrolls, 17-20 px buttons, 15 px tabs, prices drawn first with the buttons stopping before them (polijsten, overvadsen, talisman), the tab content in a clipped box that scrolls (`EcoScherm.zetKlip`: buttons outside the clip don't react).
- **Vadsrijk screens scale up with the window:** `MenuIndeling.kader` scales the full-size menu frame up when the window has room (`opschaal`, steps of 0.05, max x2), and loose `EcoScherm` screens (smid, winkel, markt, juwelier, ...) scale to the window (up when there is room, down when it is too small). `MenuClient` now handles any scale != 1 (it was only < 1).
- **Buttons with a too-long label** cut it with "…" and show the full text as a tooltip (`EcoScherm.knop`, `SmidTabs.kort`).

## 1.10.23 — Minecraft 26.1.2

- **Thin grey Vadsrijk NPCs can be talked to again (live: Luc stuck on "De Grauwe Mistbank" and "Soep voor iedereen"):** `GuheindeEvents.onInteract` answered every guh of the `MAGER` variant with the Knabbelkelder's "heb je een kaasknabbel?" line and cancelled the click, so the quest motor never heard it. The refugees of zones 4-6 are `MAGER` guhs (Verdwaalde Nevel, Grijsje, Opa Dun, Vaaltje, Mama Pluis, Mientje, Grauwsnor, Pluisje, the zone-5/6 vluchtelingen): their talk steps showed the white "?" but never counted. Vadsrijk NPCs (`RijkGuh`) are now skipped there. Gametest `echteKlikOpMagereNevel` clicks through the real interaction event (the 1.10.21 test called `QuestMotor.klik` directly and missed this).
- **Flessenpost 5 (Vuurtoreneiland):** it lay inside the hollow island, behind the calcite cliff (2385,66,-515: only two cliff cells within find range). Now on the foam at the foot of that cliff, west side (2377,64,-517), reachable on foot from the dock. Gametest `flessenpostIsTeVinden`.

## 1.10.22 — Minecraft 26.1.2

- **Zone-4 gathering spots complete (live: Vliegereiland wood 1/8, Vuurtoreneiland wood 1/6, Koraalgrot pool 3/4 and ore 5/6):** a group that is still short after its random tries now tries every column of its circle for every kind except hives, in caves and closed rooms too (`PlekWereld.scan`; before: open-world fishing only). The last pass may put spots closer together (`KRAP` 4, fishing `KRAP_WATER` 2): the Koraalgrot pool is a 2-3 wide ring of shore water.
  - Wood groups with too few trees (the Vuurtoreneiland has none, the Vliegereiland 2 at its far edge) take driftwood spots on bare grass, dirt or sand (`PlekWereld.strand`: also knuffelgras and roze zand), never on paths, decks or roofs.
  - A gathering block of an earlier scan counts as free during a rescan, and no spot is put on top of one.
  - Save version 6: incomplete non-hive groups scan once more (also the Wortelgrot wood 4/6 and the Honingmoeras 5/6). Checked against the live terrain: Vliegereiland 8/8, Vuurtoreneiland 6/6, Koraalgrot 4/4 and 6/6, Wortelgrot 6/6, Honingmoeras 6/6. Gametest `scanDrijfhout`.
- **Zone 4 can cook tier 4:** Kok Garnaal in visrestaurant De Blije Bot (Lampionhaven, 1909,66,-489) has a new talk option "Keuken (zelf koken)" that opens the Koken workshop (`HoogvadsGilde.LAMPIONHAVEN`, `Werkplaats.magHier`). Before, Lampionhaven's only workshop (Werkmeester Krul) opened Smeden, so T4 Koken could only be made in Hoogvads' Ambachtsgilde. T5 stays Gilde-only. The zone-5 Gilde teachers' "Leer me koken" no longer says the workshops "open soon". Gametest `lampionhavenKeuken`.
- **IJsgrot entrance marker:** `geheim_ijsgrot_ingang` is the roof hole of the dome (465,114,-1064) instead of the old tunnel mouth above the lake.
- **Schuilnest (zone 5):** `z5w_schuilnest`, `_aankomst`, `_uitluik` and `z5w_leider_meestervermommer` are published on the room floor (y 186); its spawners, leader and drop-in point stood 2 blocks in the air (`NEST_Y` 188 -> 186).
- **Old Hoedhupper name:** the star-field puzzle clue says "Schaapjeswei"; the return quest `rijdier_hoedhupper` (Een eigen Wolkenschaapje) stays, it is live content.
- **Line E:** the wiki's airship stop uses `haven_z5_z6_vertrek`; the zone-6 opening film (after `z5_hq10_stormrand`) waits while zone 6 is closed (`Z6Haken.uitgesteld`, `ZonePoort.serverDicht`). Gametests `VadsrijkKleineDataGameTests`, `zwemtochtWachtOpDePoort`.

## 1.10.21 — Minecraft 26.1.2

- **Bosses from zone 4 on x5 HP** (balans config versie 7, new `[bazen] leven_vanaf_zone4 = 5.0`): every boss of zone 4+ (Z4Baas, Z5Baas, Z6Baas, Z6RaidBaas, and the koraalgrot/wolkengrot/zoutgrot cave bosses via their kerker zone; `VadsrijkBaas.baasZone()`), not their helpers. Live: a lv-56 mage with a +10 Legendarisch staff beat Kootje (89k Vads) in 59 s and the koraalgrot boss in 9 s; a class comparison (same gear, +10) showed knight ~6.3k, mage ~5.6k, archer ~4.9-5.8k dps, so the bosses simply had too few Vads. Adds and interrupt meters sized from the boss (Zeeslurf polyps, Grauwe Droom tendrils, Bouwdoos `onderbreek`, raid `giet`) use `maxVadsZonderZone()` and stay as before. `[bazen] enrage_vanaf_zone4 = 2.0`: their enrage (`Z3Baas.enrageTijd`, raid HUD) and soft woede (`BaasVfx.woedeNa`) come twice as late.
- **Smid stars milder:** `[gevecht] ster_schade = 0.25`: +10 = x1.25 weapon damage (was x1.55), +5 = x1.11; same curve shape, existing items keep their stars.
- **Kootje can't skip the Knuffelregen:** in fase 2 (incl. the 6 s crash window, +50 %) a hit stops just below 25 % (`Vliegervanger.vadsVloer`).
- **Saved bosses keep their HP fraction** when their max Vads changes (`vr_max` in the save); a boss saved before this starts full in fase 1. Gametests `VadsrijkBalansBazenGameTests` (5); `vliegervangerLieren` checks the floor.
- **De Grauwe Mistbank:** Verdwaalde Nevel stood at the boat landing on a narrow step of a steep staircase (26 blocks from and 14 below the grey gate, in thick fog; the `npc_mysterie` alias pointed at `mysterie_strand`), and Luc could not click him. He now stands on flat ground in front of the gate (`mysterie_poort`, fallback 2478,79,-328). Gametest `Z4NevelGameTests`.
- **"Wat bijt er vandaag?"** names its real requirement: the zone-4 fishing spots, Vissen 32 (no vanilla rods in the Vadsrijk).
- **Admin hives:** `/guhs vadsrijk ambacht korven <speler>` lists a player's hives (id, place, zone, combs); `korven weg <speler> <korf>` takes back one hive (`korven weg <speler>` still takes all).
- Gametests: the scan tests that build above their floor (scanBinnen, scanHoningEnRand, scanIjs, weesNodeOpruimen) run in batch `vadsrijk_t_ambacht_b` (they hung over the pier test).

## 1.10.20 — Minecraft 26.1.2

- **De Grote Knuffeltij can be finished:** the six counting points of step 4 ("Vrolijk 6 grauwe knuffels op") were old fallback coordinates, three of them in open sea ~4 blocks above the water, so players stuck at 3/6. They are now the grey knuffels on the live waterline, the find radius is 4, and the texts say to walk past the knuffels where grey fluff drifts. Players keep what they found. Gametest `knuffeltijVanafHetStrand`.
- **Zandherstel only restores real collapses:** a column is repaired only with a hole (the tile's falling block gone) above a pile (sand or set concrete where the tile has air/water). Other differences with the map tiles are later stamp patches (portals, puzzles) that may contain sand or concrete themselves.

## 1.10.19 — Minecraft 26.1.2

- **Nothing falls in Het Vadsrijk:** the zone-4 beaches are pink concrete powder with air under it; lighting a campfire (a block update) made whole beaches collapse onto the islands below (live, right after zones 4-5 opened). A falling block that tries to start in the Vadsrijk is put back where it was, without updating its neighbours (`KernEvents`).
- **Admin repair `/guhs vadsrijk zandherstel <naam> <x1> <z1> <x2> <z2> proef|doe`** (+ `<naam> herstel`): puts the map tiles back where falling blocks changed them (holes, piles, powder that set to concrete in water), in loaded chunks, with a backup in `guhs_patches/zand_<naam>.nbt`. Gametest `ZandHerstelGameTests`.
- **Hives per zone:** 4 hives per zone (the Ambachtseiland's Bijenhofje counts as zone 1) instead of 1-5 in total by Verzamelen level (`Imkeren.PER_ZONE`, `inZone`; a hive remembers its zone). The meadows keep their level gate.
- **Zone 3 can be fished (live: 1 fishing spot in the whole zone):** the Honingmoeras found 1 spot of 6, the Mosvoet waterwheel 0, the honey ponds 0.
  - Fishing groups whose water lies off-centre now try every column of their circle when the random tries find too few (`PlekWereld.scan`, fixed shuffled order), and fishing positions may lie 2 blocks apart (shores are narrow strips; one node per spot at a time).
  - The honey ponds in the Kruinzee are honey blocks: `z3_vis_honingvijver` fishes in honey (`PlekWereld.honing`, also in `Grondstoffen.magHier`; the honey comes back when the spot moves).
  - The Mosvoet waterwheel stands dry: `z3_vis_waterrad` searches 100 blocks around it and is called "de beek bij Mosvoet" (the brook lies 74-100 blocks south).
  - Save version 5: incomplete non-hive groups scan once more (also zone 1's waterfall 1/5, zone 2's warm spring 1/4, the Ambachtseiland pier and pond 2 each). Checked against the live terrain: Honingmoeras 6/6, the brook 5/5, honey ponds 4/4. Gametest `scanHoningEnRand`.

## 1.10.18 — Minecraft 26.1.2

- **Zones 4 and 5 open** (server `openZones = 5`, wiki `--open-zones 5`).
- **Level cap +2 instead of +5** (`ZonePoort.CAP_EXTRA`): the per-player cap is now the top of the highest zone you entered + 2 (22 / 32 / 52 / 58 / 62 / none). Zones 4 (lv 50-56) and 5 (56-60) are narrow: with +5 a zone-3 completionist entered zone 4 at its top (55) and walked through zone 5 above its whole range. Players already above their new cap keep their level; new xp goes to the bank. Admin `/guhs vadsrijk bank <speler> [leeg]` shows or empties someone's soft-cap xp bank.
- **Bosses tougher** (balans config versie 6): `[bazen] leven` 3.4 -> 3.74 (+10 % HP), `[bazen] schade` 1.2 -> 1.4. Only values still at the old defaults move. Live data: a lv-55 mage beat the zone-3 bosses in 10-75 s and fainted only 8 times in zones 1-3 outside one Spiegelwacht.
- **Spiegelwacht mirror capped:** it reflected 40 % of every ranged/magic hit from the front as true damage, uncapped and with the `[mobs] schade` multiplier on top (~81 % of the hit): a lv-48 mage fainted 9 times in 3 minutes at the Spiegelburcht. The mirror is now at most 15 % of the caster's max Vads, without the multiplier, and never for automatic procs (Liedpuls etc.; `Weerkaatsen.gespiegeld/automatisch`). Gametest `spiegelwachtNietDodelijk`.

## 1.10.17 — Minecraft 26.1.2

- **Mika de Imker no longer crashes clients:** every zone-3 boss triggers the shared vfx moments (`vfx_windup`, `vfx_treffer`, `vfx_geraakt`...), which `tools/features/vadsrijk_t_vfx.py` merges into each boss's animation file, but it only picked files named `vr_*baas_*`: the Mika-imker (`vr_z3_imker_mika`) never got them, and GeckoLib crashes the client ("NoSuchElementException ... AnimationTimeline.create") when a triggered animation is missing. Anyone who saw him in a vfx moment crashed, again right after logging back in next to him. The tool now includes him (`EXTRA`) and his file has the six vfx animations. Gametest `BaasAnimsGameTests`.

## 1.10.16 — Minecraft 26.1.2

- **Kruinroofvogel reaches his perch:** his fase-3 perches lie 225-280 blocks from the Kale Kruin, outside every player's ticking range. Mid-flight he entered unloaded chunks and froze, so his pink trail stopped, nothing sat at the perch coordinates from the chat, and the arena, not seeing him, spawned a fresh bird. During the chase he now keeps his own chunk, the perch and (while flying) the route loaded and ticking with a self-expiring ticket (`SceneLaden.BAAS_JACHT`, `Kruinroofvogel.houdGeladen`).

## 1.10.15 — Minecraft 26.1.2

- **Warme kandijsoep (and every craft step) can be found:** the story recipe "Warme kandijsoep (verhaal)" stood at the very bottom of the kitchen's list (~4 pages), right under the plain "Kandijsoep" on page 1, so players cooked the plain soup and the step never counted. `AmbachtSchermen.opVolgorde` puts the story recipes the active step asks for on top (and preselects them); cooking the plain namesake while the step is open gives a hint (`vadsrijk.ambacht.verhaal.verkeerd`). The tracker beams of `amb_keuken_z2`, `amb_keuken_z3` and `amb_smidse_z1` pointed at the square's centre (a monument) instead of the kok/smid guh; `AmbachtVerhaal.WERK_POI` follows the guh once it is placed. Gametest `kandijsoepBovenaan`.
- **Kruinroofvogel chase:** in fase 3 he flees 225-280 blocks to a perch, but the shared zone-2/3 boss engine resets a boss whose arena stays empty for 30 s, so chasing him always reset the fight (a fresh bird on the Kale Kruin). He now waits up to 5 minutes for his fighters (`wachtOpJagers`), they get the perch coordinates in chat and the pink trail stays on; the "snel erbij" Vahoeg bonus only counts players who reach the perch. Gametest `roofvogelWachtOpJagers`.
- **Zone 3 root caves no longer "fall off the world":** `Losknuffelen` rescued everyone below y 20 at once (assuming the lowest floor of the map was ~53), but the caves under the Schemerwortel (Het Hart, Wortelduister, near Baron Bleu and the Wortelwurger) have real floors down to y 3: players were sent back to their campfire. The rescue (and the "Vast?" hint below y 40) now only fires with no floor or fluid under you down to the bottom of the world (`geenVloer`). Gametest `grotbodemIsGeenValUitDeWereld`.
- **Secret treasures get real chests:** every hint said "er staat een kist", but treasures were only a spot to stand on. `SchatKistjes` puts a decorative chest (can't be opened or broken; a click explains) at every treasure of zones 1-6 when a player comes near; the find radius is 4 blocks (was 3) in all zones. Gametest `SchatKistjesGameTests`.
- **Smid:** a "Smidwaren kopen" button opens the smid's shop (verbetersteentjes, pluisdraad, herrolknabbels, rijfluitjes), which existed but nothing opened. The smid screen is wider (up to 440 x 264) and its long lines wrap instead of running over the prices.

## 1.10.14 — Minecraft 26.1.2

- **The secret IJsgrot vein can be reached:** the ore spots of `z2_mijn_ijsgrot` (zone 2, Ambachtenboek "???" entry 10) lay in a sealed hollow under the ice dome's floor and on the outside of its roof: on live none of its 12 positions could be reached from inside. Groups in `PlekWereld.BINNEN` now scan floor - 1 .. floor + 1 around their anchor and only take positions a player can walk to from the anchor (`bereikbaar`: open blocks incl. scaffolding within the radius). Live terrain: 12 positions, all on the dome floor. Save version 4 drops the cached IJsgrot once; its old nodes go back to their original block. Gametest `scanBinnen`.

## 1.10.13 — Minecraft 26.1.2

- **Cave Ambacht spots on the cave floor:** `PlekWereld.scan` searched every column top-down from anchor + 20, so in the five caves it found air pockets in the rock above the cave first. Live: the Zwamgrot ore spot (`grot_zwamgrot_amb_2`) sat 8-14 blocks above the floor inside the ceiling ("no ore at spot 2"), and Wortelgrot/Kristalgrot spots lay 15-20 blocks under the floor or against the ceiling. A group anchored in a cave (`Grotten.op`) now scans bottom-up from floor - 2 to floor + 3, only inside the cave box (`zoekGrotY`). Checked against the live terrain: every position of the Zwamgrot, Wortelgrot and Kristalgrot groups now lies on the floor.
- **Ice fishing:** the Knuffelmeer (zone 2) froze over completely, so `z2_vis_meer_1/2` found 0 spots. Ice right on still water with room above is now an ice-fishing hole (`PlekWereld.wak`, also in `Grondstoffen.magHier`): the node replaces the ice, the ice comes back when the spot moves. Live terrain: 6 + 6 spots. Gametest `scanIjs`.
- **Kristalbos wood:** the crystal trees (trunks of `guh_kristal_blok`) count as trunks, so `z2_hout_kristalbos_*` find their spots (live: 1 -> 8 at Kristalbos 5).
- **Orphan nodes cleaned up:** a node whose spot no longer exists (a rescan found fewer spots) stayed in the world forever and did nothing, like the old fishing spot on the frozen lake. `Grondstoffen.opruimen` (every 30 s) puts the original block back. Gametest `weesNodeOpruimen`.
- **Rescan once:** `PlekWereld` save version 3 drops the cached cave groups and the incomplete non-hive groups, so they rescan with the new rules when a player comes near; old nodes go back to their original block. Gametest `plekkenOpnieuw` extended.
- **No more English on the server:** a dedicated server translates with en_us, so text turned into a string on the server reached Dutch players in English. Fixed: the Erfenis collect toast ("Opgehaald: 12 eggs..."; `Melding.tekst` sends the component as JSON), Opruimen (ontmanteld / op slot / omgesmolten), the shop's "komt per post", the Juwelier, the Markt sale chat and Markt search (Dutch names now match), and the town names in the Knuffelmeter (`Tekst.alsString`/`uitString`). Gametests `ErfenisTaalGameTests`, batch `vadsrijk_taallek`.
- **Missing texts:** the names of the 10 cave Ambacht spots (`vadsrijk.ambacht.groep.grot_*`, e.g. "de ertsvloer in de Zwamgrot"), the Knuffelridder in the party panel, Havenmeester Zandloper's travel line, "De Zingende Zoutgrot" in the Bazen tab and the stable, and the Heraut's "Hoe werkt de toren?" button.
- **Label checks:** `VadsrijkAlleLabelsGameTests` now also covers every gathering group (cave groups included), NPC choices and travel lines, all quest texts and tracker lines, the zone 3-6 secrets, items and the Bazen tab; `ErfenisTaalGameTests.erfenisSleutelsBestaan` checks 400+ Erfenis keys in both languages.

## 1.10.12 — Minecraft 26.1.2

- **Fishing spots at piers and quays:** `PlekWereld.oever` only accepted a full block at the water line (+0..1) with room above, so piers and high quays never counted as a shore: live had 0 spots at De Haven, the Vissteiger (Ambachtseiland), Knuffelmeer 2, the Honingvijver and the Waterrad, and only 1 at a few others. A standable floor (planks and slabs too, 2 free blocks above) up to 3 blocks above the water within 2 blocks now counts as well; the water itself must be open up to that height (never a spot under a pier deck). Gametest `scanSteiger`.
- **Incomplete gathering groups scan again:** the scan cache was keyed only on the anchor. `PlekWereld` now saves a version (`_versie` = 2); loading an older save drops the cached non-hive groups with fewer spots than they want, so they rescan with the new rule when a player comes near (Grondstoffen puts the old node blocks back via `hoort`/`weg`). Complete groups and hive meadows (hives are keyed on spot ids) are kept. Gametest `plekkenOpnieuw`.
- **De Haven fishes at the quay:** `z1_vis_haven` is anchored at `haven_z1_kamp_vertrek` (30, 65, 470) instead of the campfire in the village (100, 65, 452), which was 40+ blocks from the water.
- **"Max hives" says where yours are:** clicking a free stand with the maximum number of hives now also tells you where your hives stand (meadow + x/z of your own stand, `Imkeren.waarZijnKorven`). A player had a full hive on the same Bijenhofje without knowing which stand was hers.
- **Ambachtenboek hint:** the spot hint also names the Verzamelhuisje and the Viswinkel on the Ambachtseiland.
- **Admin: `/guhs vadsrijk ambacht korven weg <speler>`** (gamemasters) takes back all hives of an online player (`Imkeren.allesWeg`: clears AmbachtData `korven`, syncs, prints the count); the rest of their ambacht data stays. Gametest `korvenWeg`.
- **Erfenis: no Bestelguh at the Marktplein:** the Marktplein buildings (L6-L10) use a Bestelbalie as decoration; in the Erfenis it no longer spawns a Bestelguh, and one that already stands there leaves. It told players to link a Banksleutel, which the Erfenis never lets you do (every click on the Marktplein opens the orders of the neighbouring villages).

## 1.10.11 — Minecraft 26.1.2

- **Winterplein: the canal houses can be entered:** the six pastel grachtenhuisjes on the south side (`guhwinter_plein.py` `pand`) had their ground floor (spruce planks) at y31, while their doors stand on the y30 paving, so the floor was 1 block above the doorway and the trim above the door blocked the jump. The ground floor is now at y30 (level with the sill), the room's furniture (table, chair, potted spruce, carpet) moved 1 down with it, and the stray hole in each floor is gone; upper floors, walls, doors and windows are unchanged. `pepernoot_verstop_13` (inside house 5) moved from y32 to y31. New generator self-check `check_deuren`: every door on the plaza templates must have a floor at sill level with 2 free blocks on both sides (all 8 doors pass: 6 canal houses + Krijn & Corine's double door; the frame and the arrival have none). Live worlds: lowered in place with fill/clone (no re-stamp needed).
- **Winterplein: the lootjes plots are clean:** two deco spruces from `bomen_en_lichten` were in the Surprisestraatje plots: (-346, -732) stood inside `bouwveld_0`, and (-329, -733) replaced a piece of `bouwveld_4`'s north fence and hung 14 needles into that plot. A Surprise captures the whole 7x7x7 room (`Inhoud.vang`; spruce blocks are not forbidden), so they would have been in the gifts. Both removed (`WEG_SPARREN`, fence piece back; their spots stay snow-free so the snow noise elsewhere is unchanged). New self-check `check_velden`: every plot's room is empty from its floor to the template top, with the snow floor and the fence ring (one gate) whole. Live worlds: cleared in place with filtered fills (no re-stamp needed).
- **Kerstboom cards on the open sides:** `KerstboomTekeningen.plek` no longer uses the east side, where the cards hung in a 0.45-block gap in front of Krijn & Corine's east wall (card 1 among them). Cards 1-10 hang on the west side (the room side, in front of `kerstboom_voor`) in 2 rows of 5, cards 11-20 alternate north and south in one row of 5; all facing outwards, 2.95 from the trunk, the first row centred 2.4 above the floor, 0.8 apart. Checked against the template (no leaves, walls or furniture touched, open air in front). Gametest `GuhwinterVerhaalGameTests.playtestRonde1` updated.

## 1.10.10 Guhwinter — Minecraft 26.1.2

- **Guhwinter**: a limited winter event on the new Winterplein in the Guhmension, next to the moved Guh portal at spawn. It runs from 24 Nov 2026 to 2 Jan 2027 (Europe/Amsterdam). Phases: Sint, pakjesavond (5 Dec 19:00), Kerst (6 Dec), Oud & Nieuw (26 Dec), over (3 Jan). Package `feature.guhwinter`; the design is in guhswinter/GUHSWINTER.md.
  - **kern**: phases plus a dev date (`/guhs winter datum`), one-shot moments that catch up after downtime (`Guhwinter.opMoment`), the protected plaza (`GuhwinterZone`), the pepernoot currency, event items melting on 3 Jan (tags `guhwinter_smelt(_blok)`), login/phase chat, the Reisguh destination "Winterplein".
  - **plein**: the 75x75 winter square (Krijn & Corine's house, canal, pond, stalls, plots), the arrival at the new portal, the old peak restored, anchors (`data/guhs/guhwinter/ankers.json`). `/guhs winter inrichten` does the one-time setup; on 3 Jan the square becomes the empty party-square frame.
  - **npc**: 23 event guhs (the six, the family, Sinterklaas, Pakjesguhs, Ozovads the horse, the winkelguh) with idle lines per phase and a scene API.
  - **verhaal**: three story chapters (Verdwaalde Sint, Kerst bij Papa & Mama, Oud & Nieuw) with cutscenes, the schoentje, the kerstwandeling, the prikbord, and three permanent reward deco blocks.
  - **lootjes**: Het Grote Boek sign-up (max 8), sign-up through 30 Nov, the draw on 1 Dec 00:00, creative 7x7x7 plots until 5 Dec 18:00, each build captured as a placeable Surprise and delivered on pakjesavond.
  - **tekenen**: a 64x64 drawing editor, hangable 2x2 drawings, one kerstboom drawing per player (cards around the tree), and the Kerstalbum from 26 Dec.
  - **spellen**: Pepernotenrace (arcade runner) and the schaatsrondje with highscore boards, oliebollen bakken, hidden pepernoten, and the pepernoten shop.
  - **hoentjes**: the waterhoentje and alpine hoentje, rare permanent Guhmension birds with Guhdex bonus pages and a NOWAY chat line.
- **Economie: droomzand comes faster** (source `tools/features/economie1110.py`, Java `feature/droomzand`):
  - **Gouden sterretje**: about 1 in 25 droomsterretjes (`VallendeSter.GOUD_KANS`, also the droomweer stars) is golden: gold look (`droomsterretje_goud(_vaag)`), gold sparkles, a happy chime; catching it gives 10 droomzand (`GOUD_ZAND`; the droompyjama's +1 still on top).
  - **Sterrenreeks**: every 10th star caught in a row gives +5 droomzand and "Sterrenreeks! +5" above the hotbar (`sterrenveld/Sterrenreeks`, per player, in memory). A star that fades or falls away uncaught within 20 blocks of you breaks your row.
  - **x3**: concert 1-3 -> 3-9 (`Concert.ZAND_PER_STER`), the Zandguh's bag 3 -> 9 (`Molen.ZANDGUH_ZAND`), droomkistje 2-4 -> 8-12, Vliegdroom diploma 5 -> 15 and daily record 2 -> 6, the big star 3 -> 9. (The concert's daily-prize fallback of 3 is unchanged.)
  - **Droomwinkel cheaper**: weerpotjes 40 -> 25, beds 16 -> 10.
  - **Zandhoopjes**: three unbreakable `droomzandhoopje` heaps on each of the five dream islands (15; spots in `data/guhs/dromen/zandhoopjes.json`, picked by the generator from the island templates: reachable from the arrival, open sky, away from walls, edges and guhs). Right-click in a dream: 3-5 droomzand, once per heap per dream (`DroomReis.sessie`, +1 each time a dream starts from home). A heap you can still scoop sparkles for you alone; otherwise "Dit hoopje heb je al leeggeschept". The heaps are (re)placed on air spots once a second while somebody dreams, so a re-stamped island gets them back. Blokuitleg entry added.
- **Economie: guh slimes**:
  - **Guhslijmbal = slijmbal**: new item tag `guhs:slijmballen` (slime_ball + guh_slimeball), the guh slimeball is also in `c:slime_balls`; the mod's 25 recipes that took `minecraft:slime_ball` take `#guhs:slijmballen` (knuffelblokken, stuiterkussens, blub_badje, blub_bed, glijgoot, guhshampoo, zeepje, bellenblaas, blaaskussentje, springplank, safari_speelbal); new shapeless recipe 1 guh slimeball -> 1 slimeball (for vanilla recipes). The lead / sticky piston alternatives stay.
  - **Knuffelen**: right-click a guh slime with an empty hand (not sneaking) = 1 guh slimeball (put in a pocket slot, not in the empty hand, so you can cuddle the next one right away), hearts and a giggly squish; then 5 minutes "uitgeknuffeld" per slime (saved as `GuhsKnuffelTot`), with a happy hop and "Deze guh-slime is even uitgeknuffeld".
  - **More of them**: Guhmension spawn weight 8 -> 14, groups 1-2 -> 2-4 (overworld unchanged); medium slimes (size 2) now drop 0-1 guh slimeball too.
  - Gametests `EconomieGameTests` (numbers, zandhoopje once per dream, slime cuddle cooldown + save, tag recipes) and `SterrenveldGameTests.goudenSterEnSterrenreeks`.
- **Slijmhuisje** (`feature.slijmhuisje`): a 3x3 house (3 high) for one guh slime. Sneak + right-click a guh slime with an empty hand gives an "Opgepakte guh-slime" (keeps size and name; right-click a block to put it down, or the house to move it in; sneak + empty hand takes it out again). On 4 vadskracht (`VadsGetallen.SLIJMHUISJE`) it makes 1 guh slimeball per 45 s (every size), into a bowl of 16 (full = paused, face content); empty hand on the house takes the bowl. New chore "Slijmpjes verzorgen" (on by default): a huisje guh pets the slime and brings the slimeballs home. Recipe: glass, pink and white wool, Guhdraad. Advancement `techniek/tech_machines_slijmhuisje`, FTB quest `tk_slijmhuisje` (Guh-technologie, tier 1). Look "Zeepbelkoepel": a pink base with a mint plinth and a frosting rim, a round door with a heart and the snoet, a translucent soap-bubble dome with a flower, the slime bouncing on a lavender cushion (BER), a mint bowl that shows its slimeballs.
- **Bouwkeet overhaul** (`feature/bouwhulp`):
  - **Catalogue**: kept the six Java designs (guh_huisje_klein, guh_huis_middel, guh_villa_groot, guh_boerderijtje, guh_rijtje, guh_speeltuintje) plus 12 designs loaded from existing structure files (Kaasfontein, Reuzentaart, Reuzenkaasknabbel, Blokguh, Weebhuisje, Botenhuisje, Villazaal, Eendenvijver, Japans tuintje, Wensboom, Muziektuin, Kampeerplekje; new group "Kaas, snoep & beelden") and 13 brand-new blueprints in the group "Epische bouwwerken" (Reuzenblub, Reuzenpiepje, Guh-luchtballonhaven, Guh-draaimolen, Sterrenwacht, Blubbelbadhuis, Blubseum, Piepnest, Piepmolen, Knuffelkasteel, Theepot-huisje, Treinstationnetje, Boomhuisdorpje; `data/guhs/structure/blauwdruk/<id>.nbt`, registered with `Catalogus.b(id, groep)`). The other 19 are `Catalogus.oud`: out of the list, the creative tab and the safari giftshop (which keeps its other goods), but printed blueprints of them still build. Quest text no longer names a count.
  - **Designs from .nbt**: `Catalogus.s(id, groep, structuur, zonderFundering)` reads `data/<ns>/structure/<pad>.nbt` lazily through the server's StructureTemplateManager (`Ontwerp.uitStructuur`): no air/structure void/jigsaw, no blocks without an item (logged), no block-entity contents, optionally without the ground slab (the render rule: bottom layers >= 45% dirt/grass/stone/pink wool/knuffelgras/bleekmos, per column up to the first real block).
  - **Banksleutel slot** in the Materiaal tab (and a key click on the keet puts it in): key in = linked, key out = unlinked; the tab shows which Bank Guh (position, dimension) and per item how much is in the bank vs. missing. Old click-links keep working and show as "oude koppeling". Order stays inventory, bank, net chests.
  - **Crafting at Bouw!** (`kern/Werkplan`, `Bouwwegen.craftNaar`: shaped/shapeless crafting only): missing items are crafted from what is there, up to 3 steps deep with a loop guard, direct needs reserved first, real yields; leftovers are the build's credit (`Spook.tegoed`, taken first) and come back when it is done or cancelled. The shortage list, the panel, the Materiaal tab and LIJSTJE count craftable items ("12× Eiken trap (worden gemaakt van 3× Eiken stam)").
  - **The 80% rule** (keet builds): with something missing (after crafting and the water rule), "Bouw!" shows how much is there. Below 80% of the block spots it refuses ("Nog niet genoeg spullen: 64% aanwezig, minimaal 80% nodig"); from 80% it asks "Er ontbreekt nog 12%: 143 blokjes blijven open (lucht). Toch bouwen?" and then builds bottom-up, leaving every spot whose material runs out as air (no waiting ghost), and finishes as done with a chat line. Also for Pof!. The keet screen, the ghost panel and LIJSTJE show the percentage (`Spoken.MIN_DEKKING`, `Spoken.dekking`, `Bouwer.tachtigProcent`). Ghosts without a keet (kwasten, printed blueprints, safari helpers) keep the old "alsnog bouwen": missing spots stay ghosts. Gametests `bouwgereedschapTachtigTeWeinig/Genoeg/Alles`.
  - **Potted plants** are built: a flower pot plus the plant (`Materiaal.Kost.extra`).
  - **Water from an infinite source:** a keet only places water source blocks while its places (inventory, bank, net chests) hold at least 2 water buckets (`Materiaal.WATER_EMMERS`); the buckets are never used up. Without them the water stays a missing ghost; the shortage check, the Materiaal tab and LIJSTJE say "Water: 2 emmers water nodig (oneindige bron)". Helpers and tools still place water for free (`Bouwer.oneindigWater`).
  - **Guhslee rails in designs** (for N11 Station): a `slee_rail` anchor costs the rail item of its shape (`SleeRailBlock.itemFor`: sleerail_recht/bocht/helling/drop/kurkentrekker/schans), `slee_rail_part` is free; the builder skips the design's parts and lays them right after their anchor, computed from its facing and shape like `SleeRailItem.place` (so turned or mirrored ghosts stay whole). Gametest `bouwgereedschapSleerail`.
  - Gametests `bouwgereedschapCatalogus`, `StructuurBouwt`, `WerkbankTrappen`, `Pot`, `BankSleutel`.
- **Vadsrijk quest tracker: the lift first.** A target that can only be reached by a lift now gets the lift as its first stop: the tracker line, beam and distance point at the lift ("eerst de kapellift omlaag: het kettinghekje aan de noordrand van het ringdek"), then at the real target once you are inside. The data-driven list is `npc/ViaRoutes`, hooked in last in `QuestStap.ROUTES`. Zone 3 registers its three cells under the Honingtak deck: the Nestkapel (Ordemeester Wasja, only reachable by the kapellift), and café De Zoete Raat and the Raattrossen (from the deck only; a branch path also walks in).
  - The three honey lifts get a name board at both stops ("Kapellift · Omlaag naar de Nestkapel · klik op het hekje"). Clicking the lift's chains, fence ring or honeycomb landing now rides it from up to 7 blocks away.
  - Wasja's where-text and Raatje's hq01 line say where the kapellift is.
  - `tools/vadsrijk/bereikcheck.py --via` lists the targets reached only through a lift or hatch. In zones 3-6 only the Nestkapel needs a route.
- **Erfenis: the Muziekdoosje plays a guhdansje** (`feature/erfenis/ErfenisMuziek`, `slaapzorg/SlaapBlokken.Speeldoos`, emotes `GuhEmotes.startMuziek`): the Muziektent's box (every level L1-L10) was stamped as "playing" (`speelt=1` without a tick) and clicks were cancelled by the dimension, so it never did anything. Now the village's owner right-clicks it and a new 30-second tune plays at the box ("Het Guhdansje": 128 BPM music-box dance in C with plucky bass, light drums and the guh voice; `sounds/muziekdoosje/dansje.ogg`, made by `tools/features/erfenis_muziek_geluid.py`), with notes from the box. Every guh within 15 blocks (the Muziektent's show guhs without AI included) dances (DANSEN / KNUFFELDANSJE, swapping halfway, quiet so only the tune sings), the village's show animals hop along; afterwards everyone goes back to normal. Dancers are collected at the start and every 2.5 s (12 block-tick steps, no per-tick scans). A second click: "Het muziekdoosje speelt al!"; a visitor: only the farmer may wind it up. Outside De Erfenis the box stays the slaapzorg lullaby. The shapes now stamp it quiet (`speelt=0`, also in renders-erfenis/_bron/kern.py) and an old stuck box starts on a click. Gametest `ErfenisMuziekGameTests`; blokuitleg updated.
- **Music disc "Muziekplaat: Guhdansje"** (`guhs:music_disc_dansje`, `ErfenisMuziek.MUZIEKPLAAT`, in the creative tab): the Muziekdoosje's dance tune in a jukebox. Jukebox song `guhs:dansje` ("Guhs - Dansje") on the same sound event `muziekdoosje.dansje`, 31 s, comparator 4; rare, with a grey lore line; a pastel pink label with guh ears and a music note. In `c:music_discs` and the Disco-dynamo's rare discs (`techbron/zeldzame_plaat`, own light show: pastel checkerboard). Found in party chests: Ballonfestival (15% per chest), guh picnic / mini picnic (12%) and the Onder de Wol Grotdisco (25%, a rare structure). Made by `tools/features/erfenis_muziek.py`; wiki: the Muziekdoosje's blokuitleg. Gametest `ErfenisMuziekGameTests.muziekplaatDansje`.
- **Tools**: the full `tools/make_resources.py` runs again. Fixes: compass needles skip the sub-folders of models/item; the kleding, taal and bikinibodem checks are up to date; the opt-in `GUHS_SELFCHECK_WARN=1` reports failing modules instead of stopping. See guhs_winter/INTEGRATIE.md.

## 1.10.9 — Minecraft 26.1.2

- **Ambachtseiland reachable on foot:** the Vadsrijk sea barrier (`Barrieres.VRIJ`) only knew the Knuffelkamp's free area (centre -373,996, half axis 205), which ends at x ~-578. The Ambachtseiland from 1.10.4 (centre -610,1030, land ~-686..-534) and its bridge lay in the "Zoete-Zeestroom", so walkers were pushed back with "Alleen een luchtschip komt hier voorbij". New free area `kamp_ambachtseiland` (centre -610,1030, half axes 110 x 95) covers the islet, the bridge and the Vissteiger; `zoneOp` treats it as the camp (zone 0). Gametest `barrieres` checks plein, bridge, jetty head, Kiezelgroeve, Bijenhofje, Visvijver and the west coast.
- **Quest tracker shows missed craft steps:** `QuestStap.hoofdlijn` skips craft steps the story already went past (`AmbachtVerhaal.gemist`: the islet lesson hq03d-f and the zone steps of older players), so the tracker only pointed at the next main quest elsewhere while the zone gate still asked for them. `NpcVolg.bouw` now adds the first active missed step (`AmbachtVerhaal.eersteGemist`, chain order, so the lesson first) as its own line with distance and light beam, after the main story line. Gametest `bestaandeSpelers` checks it.

## 1.10.8 — Minecraft 26.1.2

- **Blub-Guh-Meter, lopsided bell:** a wild Blub's meter (`BlubTrekking.meter`, also the Droomwinkel) keeps its top at 35, but half of the draws go below it with sigma 13.4 (`METER_SIGMA_LAAG`) and half above with sigma 23.8 (`METER_SIGMA_HOOG`), instead of one sigma of 18. Pure Blub (0) goes from about 1 in 36 to 1 in 200, Volle Guh (100) from about 1 in 5900 to 1 in 300; 20-59 stays about the same, 60+ about doubles, the average goes 35 -> 39. Existing Blubs and the babyblubje inheritance are unchanged. Gametest `blubTrekkingVerdeling` checks the new ends (1 in 200 / 1 in 300) and the two halves.
- **Mijn-guhhuisje mines more natural ground:** `guhs:mijnhuisje_mijnbaar` (source `tools/features/mijnrook.py` MIJNBAAR) gains kristalpegelblok (Onder de Wol caves), kaasmos (Gatenkaas hollows), roze_zand, bloesemmeertje_meerzand + meerslib (normal/licht/diep), kruimelrots (Guheinde), zeegroen_steen (Zingende Weide), gloeikool (Barbecuether) and the Nether's soul_sand, soul_soil, crimson/warped nylium, magma_block and glowstone. Still skipped on purpose: kruimelwolk (cloud), kruimelzandlaag (layer), ice, crystals, plants, trees, bricks. Gametest `mijnhuisjeMijnbaar` covers them.

## 1.10.7 — Minecraft 26.1.2

- **Blubs that stay put stay put:** a tame Blub with Rondvadsen off (`isOrderedToSit`) no longer picks hupsen as a trick of its own (`BlubGuhEntity.zelfTrucKeuzes`); hupsen switched Rondvadsen on and never back, so the Blub walked off afterwards. (`vrijOmHeen` needs room for the hop ring at the Blub's own block height, which a slab floor never has: that is why it never happened on slabs.) Tricks on the spot still happen. Hupsen asked from the menu while it stays put: it stays put again afterwards (`hupsZat`, also saved halfway through as `HupsZat`). The Blub-badje no longer lures a Blub that stays put. Gametest `blubBlijftStaan`.
- **Mijn-guhhuisje residents as picked-up guhs:** four resident slots (2 x 2, right) in the menu show look-alike picked-up guh items (`PickedUpGuhItem.voorbeeld`: only name/tooltip data, marker `MijnVoorbeeld`; refreshed once a second). `MijnhuisjeMenu.clicked` handles those slots on the server only: click / shift-click / hotbar key / Q picks the resident up for real (`MijnhuisjeBlockEntity.pakOp`: out of the house, `PickedUpGuhItem.pickUp`; not when it is unloaded or riding), right-click = moves out and stays (`trekUit`, replaces the little x buttons), a picked-up guh on an empty slot or shift-clicked from the inventory moves in (`MijnhuisjeBlock.zetIn`, shared with right-clicking the block; someone else's guh is refused now instead of popping out at the door, and the item is always used up, also in creative). Screen 244 -> 258 high; the chest/mined lines no longer overlap the Banksleutel slot. Gametest `mijnhuisjeBewonersSlepen`.

## 1.10.6 — Minecraft 26.1.2

- **Mijn-guhhuisje mines more:** `guhs:mijnhuisje_mijnbaar` (source `tools/features/mijnrook.py` MIJNBAAR) gains the ores that were missing (compressed_super_vahoege_vads, kaaskorrelerts, kristalkaas_erts, houtskoolsteen_kaasknabbelerts, fossielmijn_zoutkristalerts, guh_kristal_blok), the natural ground of the Guhmension (knuffelnaad, parelmoer, schildjeszand, wolkenweide_steen(+_blauw/_lila), zalmklei_streep_a/b), the Onder de Wol layers (lichtmosblok, pluiswolblok), the Barbecuether (as_aarde, as_blok, houtskoolsteen, mosterd_blok/_nylium, pindasaus_nylium, roosterijzer(+_pilaar), sate_vlees) and the Guheinde (gebarsten_korst, kaaskorst, klipkaas, koorkorst, kruimelzand, schimmelkaas), plus `#minecraft:terracotta`, `#minecraft:base_stone_nether` and end stone. Gametest `mijnhuisjeMijnbaar`.
- **Among Guhs, smarter Lastig** (`Balans.slimmeMika`, `Balans.langGeheugen`; Normaal unchanged, its NPC-only simulation identical). Smart Mikas (`MikaBrein`): always through a vent after a push when the room has one, out of the empty vent farthest from the sleeper (a task panel room preferred) and straight to a fake task there; hunting a lonely crew guh on foot or through the vents (lights out first, out only where the prey can't see the vent), lights out right before a push, the Knabbelalarm right after one (50%), doors of a small room always shut behind the victim; two Mikas leave a prey to the one that is closer and fake tasks in different rooms; in meetings they vouch for each other now and then (35%, when only one crew guh accused), lie about a room only when nobody saw them for 300 ticks, and pick the scapegoat from this meeting's and earlier meetings' accusations (`Ronde.beschuldigdTotaal`). Tried and dropped (lower Mika win rate): self-reporting when caught beside the sleeper, fewer random sabotages. Long crew memory (`Geheugen`): the last 8 sightings per participant (a sleeper's room: +0.5 for everybody seen there in the last 500 ticks), a round logbook of accusations and vouches (`Ronde.logBeschuldigt/logInstaan`), learning from every vote (`leerVanUitslag`: an innocent out -> its accusers +1.2; a Mika out -> who vouched for it +2.0, its accusers -1.0) and from every pushed guh (`onschuldigen`: its earlier accusers +0.8), liars (`leugenaar`: caught claim or a false push accusation of the listener itself; no decay, belief <= 0.35), what it saw for sure is said again in later meetings, suspicion decay 0.8 -> 0.9, vergisKans 0.07 -> 0.08 (vergeetKans 0.15). Push cooldown on Lastig 1550 -> 1350. NPC-only simulation, Lastig: Mikas win 58% -> 66%, about 12 minutes a round. Gametests `lastigLangGeheugen`, `lastigSlimmeMikas`; `simulatieWinkansen` expects 55-80% on Lastig.
- **Among Guhs: no JourneyMap during a round** (`among/client/KaartBlok`): while the client is in a round in the Guhpixel dimension, JourneyMap's fullscreen map does not open (overlay message `gui.guhs.among.geen_kaart`) and its minimap is switched off in memory by reflection (`MiniMapProperties.enabled` of the preset in use, re-checked every tick); after the round, or on logout, the old value is put back and saved. No compile dependency; without JourneyMap it does nothing.
- **Erfenis orders only ask for deliverable goods:** `Bestelling.maak(..., maakbaar)` picks the tier's own good and the other kinds only from goods the player can deliver (`Omgeving.maakbaar`; on the server `ErfenisEconomie.maakbaar`: in stock, or the output/byproduct of a recipe one of its buildings may use at its level). No own-tier good deliverable: the kinds come from the lower tiers; nothing deliverable at all: the old way. Also for the star order. (A Hoeve L3 with only T1 buildings plus a konijnenren could deliver ~4% of its orders.) Open orders are not rerolled. Gametest `bestellingenAlleenMaakbaar`.

## 1.10.5 — Minecraft 26.1.2

- **Mijn-guhhuisje 5x faster:** `PUNTEN_PER_BLOK` 400 -> 80 (per guh a block per 4 s for free, per second fed; the x4 knabbel multiplier stays). A kaasknabbel lasts 100 blocks instead of 20 (`BLOKKEN_PER_KNABBEL`), so the knabbels eaten per hour stay as before.
- **Big knabbel slot:** the Mijn-guhhuisje's knabbel slot holds up to 9999 (`KNABBEL_STAPEL`, shift-click and placing fill it past 64; taking out by hand goes a normal stack at a time, like the Leverkist). Saved as at most 64 in `Vakken` plus the real count in `Mijn.Knabbels` (the item codec stops at 99); a broken huisje drops it in normal stacks.

## 1.10.4 — Minecraft 26.1.2

- **Ambachten 9 -> 4:** Verzamelen (= mijnen + houthakken + plukken + imkeren; the spot kinds ore/wood/herb/hive keep their own minigame and look, `NodeSoort`), Vissen (+ coral diving), Smeden (= smeden + naaien), Koken (= koken + brouwen). Saved data is migrated once on load (data version 2): per new ambacht the highest old xp total (higher level on the new curve), the furthest story step, mastery moments, the chosen ambacht title, and the rankings (`vr_ambacht_ranglijst`). Zwamzoet has 4 workshop guhs (smid, kok, verzamel, vis) + the board, Kandijkom and Honingtak the smid and the kok; one story chain per ambacht; the Hoogvads Gilde: Koken/Smeden teachers + the Gildemeester (Verzamelen, Vissen).
- **Curve + tiers:** ambacht xp scale 0.33 (3x faster), cap 60; tiers T1 1, T2 12, T3 22, T4 32, T5 40 (T6 48 for zone 6). Recipes, hive gates/counts, story steps (1/6/12/22/32, Gilde 40/48), titles (Leerling 15, Gezel 32) and the half-xp rule (5 levels over a tier's top, never on the highest tier) follow the new scale.
- **Smeden = jewellery:** ring, ketting, oorbel and (new) armband from Smeden 1: Maatwerk (Episch, choose 2) and Meesterwerk (Legendarisch, choose 3 + a property, boss core). A made piece is scaled to 1.05-1.10x (by Vadsigheid) the expected worth of the best jewellery drop of its slot in the zone of its tier. The Maatwerk weapons/armour recipes are removed (items and base types stay registered). A `verhaal:<id>` recipe kind for story items (empty for now).
- **Jewellery rare as loot:** random ring/ketting/oorbel/armband picks weigh 1/5 in every loot-table roll and zone-pool pick (quest rewards, dungeon/cave chests); named boss items unchanged.
- **Koken = potions + food:** the shops (drankjes, algemeen, kampwinkel, Kandijkraam, Honingkraam) sell only the Klein Vadsdrankje (the Kandijkraam keeps the Warme Chocomelk); the better potions, Snelpootjes and Vahoeg are Koken recipes (and can be ordered on the Opdrachtenbord). New players get 5 Klein Vadsdrankjes with their first class.
- **Hiscores:** `ambacht_verzamelen/vissen/smeden/koken/totaal.json`; the old list files (mijnen, houthakken, plukken, imkeren, naaien, brouwen) are still written as copies of their new list.
- **API for other slices:** `AmbachtPlekken.groep(id, zone, poi, NodeSoort, tier, aantal, straal, leegMin, leegMax)` / `korfGroep(...)` add gathering groups at a POI with their own respawn time.
- **Ambachtseiland:** a cosy craft islet west of Knuffelkamp (around -610, 1030; safe area `ambachtseiland`, zone 1), reached over a 63-block wooden bridge from the camp's west coast: a round square with Meester Knutsel's spot, four workshop huts (Smederij, Keuken, Viswinkel, Verzamelhuisje), a Kiezelgroeve with real ore veins, Knuffelbosje, Bloemenwei, Bijenhofje, Visvijver and a Vissteiger. Built into the zone-1 map tiles (`tools/vadsrijk/kamp/ambacht_kaart.py`, run by `maak_kaart.py`; 12 tiles changed), its POIs (`ambacht_*`) are in WereldPlekken / POI_VADSRIJK.md. Not in the zone-1 Verkenningsboek list (existing 100 % books stay at 100 %). NPCs, quests and gathering come in a later step.
- **Knuffelkamp path to the islet:** a 3-wide path (dirt path, knuffelklinkers, a stone-brick edge) straight from the campfire square to the bridge, lamp posts every 8 blocks on alternating sides, a lamp pair at the bridge head and two direction signs ("Naar het Ambachtseiland"); the 6 trees on or next to it are gone.
- **Live patch kind "stempel":** `/guhs vadsrijk patch ambachtseiland [--echt]` and `/guhs vadsrijk patch kamp_pad [--echt]` (or both: `patch ambacht`) put a region of the new tiles into an already generated world cell by cell: dry run by default; only where the cell still holds the generated block, or air/water/plants (the camp path: trees and ground where the generator had them); never a block entity or a player's block; never generates a chunk (reported as "nog niet gegenereerd"); backup of every changed cell first; runs over several ticks (4000 blocks per tick, progress messages) and has no cell cap. Undo: `/guhs vadsrijk patch herstel <file>` (big backups also in steps).
- **Xp brake against much lower targets:** mobs, bosses (also dungeon bosses) and dungeon creatures more than 3 levels below the level of the class that gets the xp give 15 % less per extra level, at least 10 % (class 39 vs a lv-28 mob: 10 %). Quests count as their zone's top level (zone 1: 20, zone 2: 30, zone 3: 50, ...), as do zone-3 contracts/bounties and zone-5 sparring; job advancement quests never brake. It compares with the class level, not the generic level, so levelling a lower class in a lower zone gives full xp (the catch-up bonus still applies), and in a party it is decided per player. A "+N xp (te laag level)" popup shows at most once per 30 s. The xp tally log line also shows how much the brake held back.
- **Xp tally log:** besides the first line 30 minutes after a player's first xp gain and on logout (as in 1.10.3), the line is now also written every 30 minutes without waiting for a new gain (checked every minute) and for every online player when the server stops; the logout write has its own guarded HIGHEST-priority listener, and a gain is counted before the level-up/HUD code runs. Covered by a gametest (several sources, the 30-minute and minute checks, a real logout, the log4j output).
- **Quest xp outliers:** secret quests now give about 0.75 of a level at the level you do them: Wie is Akim de Kaasguh? 2,500 -> 1,030, Het gebrom in de berg (Boormeester) 15,000 -> 3,910 (it was 49 % of a level-39 player's xp in half an hour), De grauwe honing 4,987 -> 8,320. Two zone-1 main quests that gave over 2 levels at the level you hand them in are capped at 1.2 level: Sporen in het woud 1,800 -> 880, Diep in de Druipgrotten 3,540 -> 1,870. A gametest checks that no quest gives more than 1.5 level at the level you hand it in.
- **Dungeons: the last creatures glow.** With 3 or fewer run creatures left they glow (visible through walls) for the dungeon group only, and the quest tracker shows "Nog N over" with an arrow and the distance to the nearest one.
- **Fix: run creatures stuck on one spot** (live: two Kristalnaaldkruipers on exactly 906.5 112 -1131.5 at "nog 2 van 16"): a creature that got out of the cave is now put back on a random free spawn spot of its own room (standable, inside the cave's space, not taken by another creature) and goes after the nearest member at once.
- **Real, shared gathering blocks ("Grondstoffen zie je nu echt"):** every gathering spot except hives is now one real block in the world, the same for everyone (`GrondstofBlok`: `vr_grondstof_erts/hout/kruid/vis/duik`, properties `tier` 1-6, `vol`, `waterlogged`; unbreakable, explosion proof, no loot, never pushed, water never flows into it). Ore = the floor rock under the spot becomes a knuffel ore vein (T1 ijzererts, T2 diamanterts, T3 kopererts, T4 gouderts, T5 a white-blue Hemelzilver recolour; empty = the knuffelsteen with dark dimples); wood = an upright chopping stump (zwamsteel, spruce, dark oak, bamboo, pale oak; empty = a low cut stump with the stripped rings); herbs = a bush (flowering azalea, sweet berries, firefly bush, torchflower, lily of the valley; empty = azalea, bare berry bush, dead bush, torchflower sprout, dead bush); fishing = a pink bobber in ripples, waterlogged in the water surface (empty = calm water); diving = brain coral on the sea floor (empty = dead brain coral). A harvest empties it for everyone for the group's respawn time (`AmbachtPlekken` default 60-120 s, per group via `groep(...)`); full again, it usually moves to another of its 4 positions and the old position gets back the block that was there (stored per node). State in SavedData `guhs:vr_grondstof_nodes` (position, original block, empty-until, rare); placement is lazy (spots near players once a second, max 48 placements a round, loaded chunks only, never on a block entity or a non-natural/built position; a node whose block is gone is placed elsewhere; nodes of re-scanned or removed groups restore their original, deferred until the chunk is loaded). The old per-player timers were in memory only, so nothing to migrate. Glitter: full nodes give soft dust in `Ambacht.kleur` up to 48 blocks (rarer, smaller and greyer when your level is too low; rare spots gold + end rods). The floating per-player drawing (`PlekTekenaar`) is kept only for the hive stands. `/guhs vadsrijk ambacht plekken` also counts the placed blocks; `scan` takes every node out of the world first. Gametests: `VadsrijkGrondstofGameTests`.
- **Ambachten in het verhaal (Meester Knutsel):** the tutorial gets an Ambachtseiland lesson between Opruimen and the campfire (`hq03d_knutsel` -> `hq03e_verzamelen` -> `hq03f_maken`: walk the lantern bridge, gather ore x2 + herbs + a fish, forge a ring, cook a Klein Vadsdrankje; rewards a little coin + 3 Klein Vadsdrankjes); every zone gets a gathering step + a making step in its main chain (`hq10a/b` temple key Smeden 5, `z2_hq06a/b` warm candy soup Koken 12, `z3_hq07a/b` glue potion Koken 22, `z4_hq05a/b` Smeden 32, `z5_hq08a/b` Smeden 40, `z6_hq07a/b` Smeden 48). Data in `quests_ambacht.json` (`tools/features/vadsrijk_ambacht_verhaal.py`), spliced into the questlog by `Quests` (`voeg_na` + `na_patch`); gathering steps use VERZAMEL with bron `houd` (checked, not taken). Story items `vr_amb_verhaal_*` are `Recepten.verhaalRecept`s, makeable only while their step needs them; Klein Vadsdrankje is a Koken 1 recipe. Gathering/making report `ambacht_oogst:<kind>` / `ambacht_maak:<recipe>` (+ `<soort>_<doel>`) to the quests.
- **Zone gate + missed steps:** `ZonePoort.toegang(N)` also needs every craft step of zones <= N-1 (lesson included; `AmbachtVerhaal.ok`); a stored grant for a zone never entered is re-checked, a zone already entered stays open. The gate line gains "✔/✘ ambachtstappen (x/y)", the travel map `eis.kaart_ambacht`, the tracker "Volgende: ambachtstap ..." (missed steps are skipped by the main-story tracker until the gate needs them). Older players past a chain get its first open step as an active quest after login (the lesson as a letter from Meester Knutsel). Craft steps are not Verkenningsboek rows.
- **Ambachtseiland NPCs + spots (`EilandRegistratie`):** Meester Knutsel (POI `ambacht_knutsel`), hut masters on the `.voor` POIs (`amb_smid/kok/vis/verzamel_eiland`, `AmbachtPlekken.werkplaats(..., vast)`), T1 groups with 20-30 s respawn (Kiezelgroeve, Knuffelbosje, Bloemenwei, Bijenhofje hives, Visvijver, Vissteiger); the islet's `guhs:infobord`s show helpful texts by nearest place (`InfobordBlockEntity.LEEG_TEKST`); Verzamelen + Vissen masters in Kandijkom and Honingtak (Imkerguh Zoemie).
- **T6 is on (zone 6, Het Zijdeland; `Zone6Haken`):** `AmbachtXp.MAX_TIER` 5 -> 6 (T6 from 48, cap stays 60; T5's band now ends at 47, so the half-xp rule starts at 53 there). T6 materials (`Materialen`): Sterrengoud (ore), Dadelpalmhout + Wierookhars (wood), Saffraan + Zijdedraad (herbs), Oasekarper / Sterrenschubvis (night) / Zandaal (rain), Saffraanhoning, and the Sterrenkern boss core (zone-6 bosses, 5 splinters, Knutselwinkel). 13 gathering groups via `AmbachtPlekken.groep` at zone-6 POIs (`AmbachtPlekken.plek` case 6): herbs at the Rozenkloof terrace garden, the Kanaalwijk and the mulberry trees of the Palmenkloven; wood in the Palmenkloven palm grove, at the Duinput and the Moederoase; ore in the Zingende Zoutgrot, the salt rocks and the Ruinedal mesas; fish in the Kanaalwijk canals, under the Saffraanbrug, in the Moederoase and at the Zeemond; a bee meadow in the Paradijstuin. T6 block looks: ore = gold flecks with star glints in rose sandstone, wood = a jungle-log stump, herbs = orange tulip (empty: short dry grass). Recipes: T6 jewellery (Smeden 48-51) + Meesterwerk (54, Wierookhars + Sterrenkern) + core from splinters, Koken 48-56 (Saffraanrijst, Dadelstoofpot, Sterrenfeestmaal, Saffraan-Vads/Energiedrank, Sterrenelixer). T6 is made only at the zone-6 teachers in Saffraanpoort (`z6_leermeester_*`: the bazaar smidse, the karavanserai kitchen; they also make T4/T5). The zone-6 craft steps (`z6_hq07a/b`) now ask for 3 Zijdedraad + 2 Sterrengoud (Verzamelen 48) and the compass cord is forged at the bazaar smidse (Smeden 48, T6). T6 orders on the Bestelbord and the masters' "where to gather" only for players who have been in zone 6. The Gilde steps 54/60 stay off (no texts yet). Texts + icons: `tools/features/vadsrijk_ambacht_t6.py` (overlay c482).
- **Islet honey + masters:** the Bijenhofje gives `klaverhoning` (T1), an alternative to the fish of the Klodderpudding and the zwamsteel of the Energiedrankje; the four hut masters face the square centre `ambacht_plein` (`AmbachtPlekken.kijk`, yaw computed when placed, also turns a guh that survived a restart). Gametests: `VadsrijkAmbachtT6GameTests`.

## 1.10.3 — Minecraft 26.1.2

- **Element advantage x1.5 -> x1.25** (also Roze vs ontvadst/versteend; the disadvantage stays x0.7).
- **Fix: jewellery lost on right-click.** Right-clicking a ring/necklace/etc. from the hotbar destroyed the piece that was worn (vanilla ItemStack.use replaced the hand with the emptied stack); the worn piece now comes back into your hand.
- **New travel map:** the airship's Reiskaart (also the Vadsrijk-menu tab) is redrawn: every zone at its real spot and size with its own landscape, the main area names, the campfires you lit and your own position (an arrow that points where you look). Names and campfires only show for zones that are open for you; closed zones stay under a grey mist with their requirement in the hover.
- **Boss xp:** a boss gives at most half a level on your first kill and a tenth of a level on every later kill (Opperzwam, Galmwolf and Spiegelzucht gave 1.2 to 1.5 levels every 5 minutes); dungeon bosses are unchanged.
- **Less main-story xp:** zone 2 x0.75, zones 3, 5 and 6 x0.5 (zone 4 unchanged), so the story alone keeps you slightly below the zone and caves/hunting keep you up (the 75 % Verkenningsboek gate also adds side content with its own xp), plus a server-log line per player every 30 min and on logout with the xp per source (hoofdquest, quest, mob, baas, ...).
- **Fix: double party xp.** Each helper shared the xp of a kill with the whole party again, so a party of two that both hit got twice the xp of every monster and boss. Now everyone gets it exactly once.
- **Verkenningsboek:** every row is numbered, the same numbers as the Geheimen page on guhs.nl.
- **Bosses +50 % HP** (config `[bazen] leven` 1.25 -> 1.9, migrated only when still at the default; balans config versie 4) and a server-log line per boss defeat (time, HP, players, damage per helper).
- **Rarer top loot:** luck now lifts rarity weights only up to Episch (bosses: Guhddelijk 11.5 % -> 1.6 %, Legendarisch 15 % -> 6.4 % per random item; elites 6.9 % -> 1.25 %). Named first-kill rewards unchanged.
- **No useless main stats on weapons:** bonus rolls on a weapon skip the other classes' main stats (bow: no Kracht/Wijsheid, staff: no Kracht/Behendigheid, melee: no Behendigheid/Wijsheid); also for the smith's reroll and Maatwerk's random bonuses. Existing items are unchanged.
- **Druipgrotten:** fewer tunnel mobs (a group every 21 instead of 15 blocks, Knaag groups of 2), slower respawn (45-65 s, knots 60 s), area cap 80 -> 55: the Mopje escort is no longer the hardest part of the zone-1 story.
- **Quest tracker:** the mount return quests (Knuffelhert, Guhwolf, Wolkenschaapje) are no longer added to the tracker by themselves (they could not be unfollowed); pin them in the questlog like any side quest.
- **Fix: the Spiegelburcht's front door never opened** (nothing ever unlocked it). It now opens for anyone who has taken Vrouwe Spiegelzucht's quest (z2_hq11) or finished the castle story; the locked line now points to Prisma.
- **Boss arena boards and dungeon door signs are back:** the respawn board in front of every boss arena ("Back in m:ss" / "is awake") and the name boards over the dungeon doors never appeared after most server restarts (their timer checked the saved game time while being run on the server's own tick counter, which restarts at 0). They now appear reliably, survive chunk unloads and never double up.
- **No more double bosses:** after a boss arena had been unloaded and loaded again, the boss forgot its arena: beaten, it did not report the kill, so a fresh boss spawned at once next to the cheered-up one (no respawn time). The arena now hands the reloaded boss its arena again, a defeat always starts the respawn timer, and the arena never spawns while a beaten copy is still there.
- **Bigger dungeons:** every cave dungeon from zone 2 on is about twice as big: four cave rooms instead of two with long winding tunnels, a sluice gate halfway that stays shut until every lever in the sluice room is pulled, the elite in its own den, then the boss. A run takes about 15-20 minutes and gives about 1.3 level of xp (was 0.8), plus a chest halfway (after cave room 2) with bronze, a piece of gear and ore. The Zwamgrot (zone 1) is unchanged. Admin: `/guhs vadsrijk grotten herbouw <cave> [--echt]` rebuilds an already generated cave underground only (dry run by default, backup first), `/guhs vadsrijk grotten herstel <cave> <file>` undoes it.
- **Leave a dungeon any time:** a "Leave dungeon" button in the inventory while you are in a dungeon group (with a confirmation). The window after the boss stays, but closing it keeps the run open until the normal close timer.
- **Party mates join:** walking into a running dungeon where a member of your party is in the group adds you to that group (if there is room) instead of putting you outside again and again.
- **Fixes:** ice no longer melts in Het Vadsrijk (De Kristalgrot filled with water); cave creatures only spawn on the floor of their cave room and are put back when they get out of the cave; who counts as "in the dungeon" now follows the cave itself (players in a corner of the cave were seen as gone, players on the mountain above it as intruders).
- **Return portals in every town:** every safe town of Het Vadsrijk has a central return portal on its square, built like zone 1's (Zwamzoet's plaza, Knuffelkamp, Kandijkom and its airship dock, Honingtak; the towns of zones 4-6 get theirs in the map for when they open). Shown on the wiki map. Existing worlds get them once via `/guhs vadsrijk patch alle-portalen --echt` (one per town: `portaal_<town>`; undo with `/guhs vadsrijk patch herstel <file>`).
- **Spiegelburcht:** the hall of Vrouwe Spiegelzucht is closed properly. The six mirror niches cut through its outer wall, so you could walk in from the side and the back past the puzzle rooms; the generator closes them and the live world gets the same wall blocks once via `/guhs vadsrijk patch spiegelzaal --echt` (undo: `/guhs vadsrijk patch herstel <file>`).
- **Fix: NPCs in the floor and under the ground** (zone 2): the NPC floor search used the night-darkened light, so after sunset every roofed floor counted as a "dark pocket" and an NPC whose spot was blocked was spawned inside it (hovering, no gravity); it now uses the time-independent light and a blocked spot without a lit floor goes up to the first free floor, never into the rock. Nep-spelers ([NPC]) spawned or teleported with a random offset at the player's height (inside slopes) and in sealed pockets of the hollowed terrain; they now land on free, lit ground. Creatures that fell through a gap of the terrain shell onto the bedrock under the map (outside their spawner's box, so never despawned) are removed every 5 s; guhs, escort copies and nep-spelers stuck in blocks climb out, and ones under the map go back home / to their player.
- **Fix: campfire kampvuur_knuffelmeer_1 (604 100 -986) gone:** the slide puzzle z2_ijsschuif was stamped right over it (the stamp's spot search only checked 3+ blocks above the ground, so the campfire counted as free and became a slide block; the Kristalwacht guard stood in the box too). Puzzle stamps now keep 2 blocks away from every campfire block and NPC spot. Live repair: `/guhs vadsrijk tegelpatch kampvuur_knuffelmeer proef|doe|herstel` puts the tile blocks back (backup in `<world>/guhs_patches/`) and stamps the puzzle again nearby; the campfire keeps its position, so Verkenningsboek ticks stay.
- **Combat balance (damage audit):** a geared lv-35 Pluisjager did 1,800-3,000 per crossbow bolt in zone 2 (one shot per creature, the Galmwolf down in 10-16 s; a lv-35 mage reached 331 Wijsheid against the model's 126). New config section `[gevecht]`: main stat above the balance model (14 + 3.2 x class level) counts at `hoofd_rendement` 0.35; Kritiekschade, Elementschade and Aanvalssnelheid above the class's own base count at 0.4 (`kritiekschade_rendement`, `elementschade_rendement`, `aanvalssnelheid_rendement`); Kritiek is capped at `kritiek_max` 40. Players without gear (the `Balans.dps` model) are unchanged; the character screen shows the effective values. Bosses `[bazen] leven` 1.9 -> 3.4 (balans config versie 5, migrated only when still at the default). Result for that build: ~660 per bolt on a lv-28 Splinterling (2 shots, ~3.4 s; was 1,225 = 1 shot), the Galmwolf ~65 s solo on basic shots (was 16 s).
- **Set armour main stat grows slower:** Kracht, Behendigheid and Wijsheid on armour and jewellery grow 10% of their base per level instead of 15% (`BasisType.hoofdGroei`), for every class and also for gear you already have (stats are recomputed from base type + level). Extra Vads/Verdediging lines keep 15%. A lv-35 Vadsmagiër with Kristal armour: raw Wijsheid 331 -> ~297.
- **Fix: Valkenoog + Verre schoten stacked** (+25 % and +30 % on every long shot, x1.625). A Scherpschutter now only gets Verre schoten; Valkenoog without the spec is unchanged.
- **Campfire travel:** once a zone is at 100 % in the Verkenningsboek, every campfire you lit there is a fast-travel point. Right-clicking such a campfire (the checkpoint still happens; sneak = rest only) opens a small screen with the lit campfires of all your 100 % zones, per zone and named like the book; a click teleports you next to that campfire (short fade, free, 3 s anti-spam). Not in combat, while riding, in a dungeon/raid/boss arena, during an escort or a scene; zones closed for you are left out. Reaching 100 % announces it once (chat + toast).
- **New "Bazen" (Bosses) tab in the Vadsrijk menu:** every boss per open zone (arena, story, secret, dungeon and raid bosses; "???" with its area until you beat it, the next closed zone shows only its requirement) with whether you can fight it right now and why not / what to do (arena respawn "Terug over 12:30", the Boormeester's clues 3/5, the Zwamtempel level, the Spiegelburcht door quest, quest-only fights, dungeon cooldown, raid only), level, respawn time, your kills, fastest kill, first kill, total damage/healing/tanked, the loot it gave you (bronze, gear per rarity, Legendary+ and rare mounts/pets by name) and its rare drops with your dry streak. New per-character stats in `extra("baasstats")`, recorded on every boss defeat (`BaasStats`, chests via `BaasKist.plaats`); kills from before 1.10.3 are seeded from the first-kill keys as "1+".
- **Pity made visible:** the Rijdieren collection shows per not-owned drop mount/colour "Kans: 10 % per kill · zeker na nog N keer" with a pity bar and where it drops (hidden cave/gold colours you already tried for are listed under the swatches); the Huisdieren tab shows the cave pets' 6 % / 25 pity. The miss line now reads "pity n/15 · N more tries until a sure drop" (and the next one is sure at 15/15); a cave pet miss now also says so in chat.

## 1.10.2 — Minecraft 26.1.2

- **Zones 2 and 3 are open:** the ship at the end of zone 1 sails. De Splinterpieken (level 20 to 30) with the crystal town of Kandijkom, and De Schemerwortel (level 30 to 50), the giant tree with the town of Honingtak in its branches and your first mount. At the end of zone 3 the next ship sails soon.
- **To the next zone:** zone N+1 opens for you once you finished zone N's main story AND explored at least 75% of it in the Exploring Book (key B). The captain, the travel map and the quest tracker show your progress; players who already were there keep their access.
- **Level cap per player:** your highest level is the top level of the highest zone you have entered + 5 (25 until you set foot in zone 2, then 35, 55, 61, 65, 70). Extra xp is still banked and paid out double later.
- **Mounts:** the mount return quests (Wolkenschaapje, Knuffelhert, Guhwolf) no longer wait until you own a mount. Riding itself (the mount key and the rijfluitje) is learnt at the Pluimstal in zone 3; mounts you get earlier stay in your stable until then.
- **Kristalklodder mirror:** it reflects at most once per spell, never the automatic Liedpuls, at most 15% of your max Vads, as normal damage (Verdediging counts) and without the creature damage bonus.
- **Tougher creatures and bosses:** every creature and boss in Het Vadsrijk has 25% more health and hits 20% harder.
- **Vadsmagiër fix:** Roze Vuurbal and Meteoorguh always crit (a bug); they now crit by chance like every other skill. Tijdsprongetje halves the Vuurbal cooldown instead of resetting it.
- **Set armour:** the main stat (Kracht, Behendigheid, Wijsheid) on armour and jewellery grows 15% of its base per level instead of 25%, for every class and also for gear you already have.
- **Zwamtempel door:** the big temple door opens again when you click it (it slid shut after 30 seconds while the temple still thought it was open).
- **Turtle island:** the turtle island south-east of zone 1 can be reached by swimming or by boat; the sea current no longer pushes you back.
- **Wake at the nearest campfire:** after fainting you wake at the nearest campfire you have lit (in an open zone), not at the last one you clicked. Boss arenas and the raid keep waking you at their door.
- **Back where you left:** entering Het Vadsrijk again puts you next to the portal you left from, not on the Knuffelkamp pier. At home you come out next to your portal instead of inside it.
- **Stability:** fixed a server crash while the Vadsrijk's ambient critters were cleaned up. Every server-tick hook of Guhs is now guarded: an error is logged and that feature skips the tick, the server keeps running.

## 1.10.1 — Minecraft 26.1.2

- **Balance in Het Vadsrijk:** creatures have more health and hit harder, and you heal slower in the middle of a fight. Ordinary creatures drop less loot, dungeons give much more xp and two pieces in the dungeon chest, and the main quests give a bit less xp. A class that lags behind your highest class gets a catch-up bonus on class xp (shown in the Karakter tab).
- **No more too-strong weapons:** quest rewards, chests and dungeon loot only give gear from your own zone. Gear from zones that are not open yet is cleaned up once.
- **Opruimen:** the tooltip says whether a piece is better or worse than what you wear. Sell old gear in any shop or salvage it into smithing material at the smith (he melts it into upgrade stones and more), with "all worse" buttons, a ⚒ button next to the inventory and **L** to lock a favourite piece. New recruits learn it from Sergeant Pluizebol in a new tutorial step.
- **Escort quests together:** every player (or party) gets their own escort, and the real NPC stays at its post. Standing in the arena when a boss falls also counts for your quest.
- **Druipgrotten:** no more creatures spawning in the rock around the caves or on the hill above them.
- **Its own day and night:** Het Vadsrijk has its own clock, with two thirds day. Sleeping or changing the time in the overworld no longer changes it.
- The ⚔ and ⚑ buttons next to the inventory no longer sit on top of each other.

## 1.10.0 — Minecraft 26.1.2

- **Het Vadsrijk:** a whole new RPG world behind an old portal in the Guhmension. Become a recruit in the Knuffelkamp, pick a class (Knuffelridder, Pluisjager or Vadsmagiër) and fly to the first zone, De Knuffelzwammen (level 1 to 20): the town of Zwamzoet, De Haven, klodders and three world bosses. More zones follow later.
- **Dungeons** with a real door: solo, with your party or through the queue. A **Party tab** in the Vadsrijk menu (H) keeps your party, even after a restart.
- Loot with colours, stars at the smith, sets with bonuses, pets, crafts, an exploring book full of secrets, and a wardrobe of capes and hats.
- **Your own bag:** what you bring from home stays safe at home. FTB rewards are claimed at home, never in the Vadsrijk.
- **For your own world:** the FTB chapter "Het Vadsrijk" with show pieces as rewards, the Vadsrijk display case for your base, and the **Garderobe** (O) to wear your Vadsrijk looks at home (looks only).
- Everything about the Vadsrijk (map, quests, highscores) is on [guhs.nl/vadsrijk](https://guhs.nl/vadsrijk/).
- Also: wild Blub-guhs keep coming to De Zingende Weide, the Gids Minigames tab has the Gezelschapshoek, and a few small fixes.

## 1.9.8 — Minecraft 26.1.2

- **No more holes in the ground:** in the third style the pebble path of the Marktplein (and of the Hoeve, the Kippenhok, the Muziektent and the Guhhutje) sank into the ground and looked like missing blocks. It now lies neatly on top of the ground. Every Erfenis is stamped once more the next time someone walks in, so the old holes heal by themselves.
- **Out of the Akker:** gates and doors in your Erfenis open and close again, so you can always walk out of the fenced Akker (and any other fenced spot) through its gate.
- **Fewer disappearing blocks:** farmland in the Erfenis no longer turns to dirt when you jump on it (the crops on it vanished), and the animals no longer eat the decoration.
- **No bakery scoreboard in the Erfenis:** the baker of your Erfenis bakery no longer drags the Knabbelbakkerij top 3 along with him. That board belongs only to Bakker Korstje in the real Knabbelbakkerij. Old leftover boards disappear by themselves.

## 1.9.7 — Minecraft 26.1.2

- **Terughekje:** a new deco piece (5 Guhlden, from Hoeve level 1) with a real Erfhekje between two flowers. Walk through it (or right-click it) inside your Erfenis and you go back to where you came from. Place, turn and move it like any other deco.
- **Give away or send home from the storage:** click a good in the storage window. Send it to your Leverkist (if that good may go home; the hourly limits still count), or give it away to the Leger des Heilguhs to make room. Giving away always works, asks once more, and gives nothing back.

## 1.9.6 — Minecraft 26.1.2

- No more double villagers in your Erfenis: the marktmeester-Mika behind the counter, the farmer at the coop and friends no longer get a twin when a building is stamped again while its chunk was still loading. Doubles that are already there clean themselves up.
- Sherlock's witnesses no longer get a twin either when you leave and come back.
- The chat now shows in the Erfenis overview too (at the left, in the middle), so you can follow what the others say while you build.
- Clearer, sweeter names: Angora is now **Konijnenpluis**, Pluis **Wolkenpluis**, Was **Bijenwas**, Stof **Lapjes stof** and Dons **Eendendons**.
- Bouwkeet blocks have the Bouwkeet as their icon, so they no longer look like a second Baksteen.

## 1.9.5 — Minecraft 26.1.2

- **More storage in your Erfenis:** the Hoeve and every Opslagschuur hold three times as much.
- **A maximum per good:** one good can no longer fill the whole storage. Building stuff (logs, planks, stone...) may take the most, ordinary farm goods a quarter, dear things (bread, cheese, candles...) the least. The storage window shows how full each good is.
- **Overflow goes home:** is a good at its maximum when you collect? Then the rest goes straight to your Leverkist, if that good may go home (the hourly limits still count). The rest waits in the building.
- **Bigger Leverkist:** six rows instead of three, and every slot holds up to 9,999 of one thing. Breaking a Leverkist no longer spills its contents: they go back into your post and come out in your next Leverkist.

## 1.9.4 — Minecraft 26.1.2

- **Knabbelbaken:** right-click it for a little menu. Switch every effect you have unlocked on or off, several at once, and hide or show the beam (the effects keep working when it's hidden). It also reaches further now: 25 / 40 / 60 / 80 blocks for 1 / 2 / 3 / 4 layers (was 20 / 30 / 40 / 50).
- **Guhvilla:** only its two real eyes upstairs are eyes now. The little windows downstairs and on the sides are proper windows with curtains, and there are flower boxes under the front windows.
- The safari animals' names show up properly again in your guh's chat lines ("Een kleine regenboogschool! Ik smelt..."); 36 animals were missing them.

## 1.9.3 — Minecraft 26.1.2

- A new Houtzagerij (sawmill) no longer costs planks, only a few Guhlden. Only the Houtzagerij makes planks, so if you had spent Opa's planks on other buildings first, you could get stuck. Upgrades still cost planks as before.
- Makelaar Guhrrit no longer brings a new copy of himself for every tutorial step: there is one Guhrrit, and he walks along with you.

## 1.9.2 — Minecraft 26.1.2

- The Erfenis keys moved off O and M so they no longer take over your own keys: the overview is now **F9** and the world map **F10**. If you still had them on O and M, they move over once by themselves; keys you picked yourself stay as they are. You can change both in Options > Controls > Guhs.

## 1.9.1 — Minecraft 26.1.2

Small fixes for Een opknapper!

- Joining a server from the title screen no longer fails.
- Sherlock's witnesses now wait for you at "their" building in your village (Bonnie at the chicken coop, Koos at the village café, Pim by the field...), if you have it.
- Bertha the cow only sings during a village party now: every 20 minutes the bandstand throws a little party of a few minutes.
- Solving "De verschoven paaltjes" now also gets you a thank-you carrot from Pim.
- Moving or turning the Hoeve now takes Opa's cellar along: the old one is filled in and everything you kept in it moves to the new cellar (what doesn't fit comes by post).

## 1.9.0 — Een opknapper! — Minecraft 26.1.2

You've got mail! Makelaar Guhrrit has a bargain for you: an overgrown little farm of your own, building report: *vads*, asking price: one cheese nibble. Fix it up into a cosy guh village. Nothing is reset; your world stays as it is.

### The letter and the gate

- **The makelaar's letter:** about half an hour of play after your first visit to the Guhmension, the Postguh brings a thick envelope. Buy the fixer-upper for **one cheese nibble**.
- **Erfhekje:** the little gate to your inheritance. Put it in your base and walk through it (or right-click it) to go to your plot; going back puts you in front of the gate you used. An extra gate also costs one cheese nibble.
- **Leverkist:** a mailbox treasure chest for your base. Your first one comes with the farm; its little flag goes up when there is post inside, and hoppers and pipes can empty it.
- **Your own village dimension:** every player gets a plot of their own in a quiet, sunny place without weather or monsters. Clear the overgrown patches and open up more land as you go.

### Your village

- **33 buildings with up to 10 levels each** (the Mammoetwei has 3): the Hoeve, chicken coops, sheepfolds, the duck pond, the mill, the bakery, the cheese dairy, the weaving mill, the sawmill, the glassworks, the village café, the bandstand, the guest house and many more. Builders in the Timmerschuur do the work, from one up to three.
- **Production in real time, also while you're away,** with half-products and two-step chains: logs, clay, sand and glass shards go into workshops, residents move into Guhhutjes and work in your buildings.
- **Five palettes:** wood & straw, brick & pink roofs, half-timbering & cuddly details, vads & gold, and pastel crystal & fairy lights. Repaint a building (or the whole village) for free.
- **The overview (O):** look down on your whole village to place, move and rotate buildings, upgrade them, paint them, and see timers above every job.
- **Deco shop, paths and fences:** paths and fences drawn tile by tile (corners and crossings fit by themselves), benches, flowers, lights, fountains, statues and farm pieces, an eraser and a deco shed for what you put away.
- **Knusheid:** the cosier your village, the higher your Knusheid, with milestones and three titles.
- **Postcards:** after the makelaar's tour he goes on holiday and sends postcards for your Kaartjesbord.

### Neighbours and orders

- **The world map (M):** the villages of other players and plenty of neighbour villages that grow by themselves.
- **Orders:** the neighbours place orders, you deliver them with your little carts and earn Guhlden, and sometimes a thank-you deco piece.
- **Handje helpen:** give a friend's village a hand; it speeds up their job that finishes first.

### Sending things home

- **Naar huis sturen:** send what your village makes to your Leverkist: wool, logs, clay, sand, glass shards (smelt them into glass), finished Bouwkeet blocks and even cheese nibbles. It arrives as soon as the chest is loaded, also when you're not there.
- **Fair caps:** building materials have a limit per hour (saved up for up to 8 hours); what doesn't fit waits for the next delivery.
- **Dorpszender:** a Vadszender with a village upgrade that beams vadskracht from your net to the Vadsmast in your village, for the top workshops and the Mammoetwei.

### Er klopt iets niet...

- **Sherlock Guh:** why did that land cost only one nibble? Build a Detectivebureau and a familiar sleuth turns up with the loyal Dokter Vadson. Collect clues in the Speurboekje and solve the cases yourself; solving them brings real rewards for your village.

### Quests

- **New FTB chapter "Een opknapper!"** (after Guhdromenland), with quests that tick themselves off as your village grows. Nothing is locked.

## 1.8.1 — De Maagwand — Minecraft 26.1.2

Good guh food now has to be earned by your stomach, and the Guh Kermis finally got big.

### The stomach wall

- **Five layers:** Milk Tummy, Nibble Stomach, Fryer Stomach, Sauce-Tough Stomach and Indestructible Vads Stomach. Everyone starts on the first layer.
- **Too vadsy?** You burp and keep the item. The message tells you exactly what to eat first.
- **Training food:** 100, 64, 48 and 32 portions, with two or three kinds that count per layer. Every layer opens new food and gives a small bonus.
- **The Guh Tongue:** a living strip left of your inventory with swimming guh cells. Hover over it for your counter, your training food and everything still locked.

### The frying line

- **More from the pan:** double and triple fried cheese nibbles and Patatje Kaassaus.
- **Snack recipes:** cheese croquette, Frikandel Guhspeciaal, bitterguhllen, kaassoufflguh, three more portions of fries and De Vetste Hap.
- **The Guhsnackbar:** the rare building De Patatzak, with the Snackbar Guh, who sells snacks and teaches recipes. Find it with the Snackbar Compass from the vadstemmer.

### The Guh Kermis

- **Every kermis grows by itself** when its Kermis-guh is loaded, and existing kermissen get the extension too. The ground around them is reshaped for it.
- **Rides:** Knabbelbooster, Swing Carousel, Ferris Wheel, Guhtwister, Bumper Guhs and the Spookguhhuis. Riding is free and earns kermis tickets.
- **Food stalls:** churros (15 Kaas Knabbels, or 18 with Guhtella), cotton candy, poffertjes and oliebollen.
- **Game stalls:** Guhtjes vissen, Blikkengooien and Knabbelschieten.

## 1.8.0 — Dromen & Vadskracht — Minecraft 26.1.2

The sleep update. Guhs get tired, yawn and crawl into a box of nibbles at night, and when you sleep next to them you wake up somewhere else entirely. Plus a second big theme: vadskracht, with a whole new floor of machines and a roof full of endgame projects. New land only grows in new chunks; nothing is reset.

### Guhdromenland (the dream dimension)

- **Tuck in and dream:** in the evening, right-click a sleeping spot (box of nibbles, cat house, guh bed, guh nest) to tuck in your tame guh, then sleep in a bed close by. You may choose: sleep normally, or dream together. What you give the guh to hold decides on which island you start.
- **A floating dream world** under an eternal purple-pink dusk with stars, falling stars and a sleepy guh moon, a soft fade when you fall asleep and wake up, and music per island. No building or breaking in the dream (except on your own little cloud), you float gently between the islands, and a Blub bubble catches you if you fall.
- **The Droomplein and six islands:** the Slaapliedjesheuvels (a Blub choir), the Sterrenkussenveld (bouncing cushions and catchable falling stars), the Herinneringseiland (three memory bubbles with little films), the Wolkenbadje (a soap-bubble ride and a giant bath), the Maanmolentje (a gear puzzle and the Zandguh's mill) and the Vliegdroom high above the square (fly on a Rookguh through cloud rings, Vlieg-diploma).
- **A story:** a little guh who can't sleep needs your help. Snoes follows you to whichever bed you sleep in. Progress shows in the top left.
- **On the square:** Droompost mailboxes for fast travel to islands you visited, the Droomfontein, the Wekkerguh (asks before waking you), the Zandguh's **droomwinkeltje** (pay with droomzand) and a daily **droomkistje** at the top of the cushion field.
- **Your own droomwolkje:** after the story every player gets a little cloud island to build on, with friends who may build along. **Droomgasten:** tame guhs of other players who are asleep sometimes visit the square; give them a hug or a nibble and their owner gets a message.
- **New dream creatures:** the Zandguh, the Wekkerguh, Rommelguh, a knitting Oma-guh, pillow-fighting guhs, Badmeester Bubbels and glowing sterrenvisjes. New blocks: droomzand, zeepbelglas, droomzandblok, slaapliedjesgras, maanbloemetjes.

### The Blub-guh

- **A new critter** based on the Blub of Minecraft Dungeons II, squishy, hopping and squeaking. Every Blub has a **Blub-Guh-Meter** from 0 (pure Blub) to 100 (completely guh) that sets its face and ears, five kinds (blue, meadow, carapace, ravine, fungal), pastel tints and a size of 75-125%. Exactly 0 and 100 are rare titles.
- **Tame, breed and dress up:** babies get values between their parents. A wardrobe with bows and eight sleepy clothes, a tricks screen (sit, spin, play dead, big jump, hupsen, hide and seek, lullaby, ear emotes), on your head, pick up, a Blub plushie of your own Blub, hugs with tame guhs, and they do a random trick now and then.
- **Four Blub-only chores** in guh houses: Bellenbesproeier, Knabbelbezorger, Slaapliedjeszanger and Bubbelbadmeester (with the new Blub bubble bath).
- **Guhdex:** pages for the Blub-guh and all new creatures, plus the **meterkaart** (10 boxes per kind, gold boxes for Pure Blub and Volle Guh).
- Wild Blubs only show up for you after a certain story.

### De Zingende Weide

- **A new rare Guhmension biome** in five parts, with pink striped cliffs, sea-green stone, giant **wolkjesbomen** (a full new wood set), pastel crystals, the guh-faced **Guhwand**, pillars with guh ears, **bubbelsap** to bathe in (it makes you bubbly), roaming sparkles by day and rainbow light pillars at night. It can rain here.
- **De Koorkom:** at dusk the Blubs gather and sing. Take a **dirigeerstokje** and conduct them in a rhythm game.
- **Bubbelsap pools** with a little bath house.
- **Roze graan:** shear the pink grass, plant pink seeds, bake pink bread and nibble cookies; guhs and Blubs love the bread.

### Sleeping well

- **Guhs get sleepy** in the evening, look for a sleeping spot by themselves, and can be sung to sleep with a music box or mobile; wake them with breakfast in bed.
- **New beds:** four player beds (Droombed, Guh-hoofdbed, Blub-bed, Wolkenhemelbed), four critter beds (guh & Blub basket, bunk bed, matchbox for muisjes, shell bed for Schilly) and seven multi-block **family beds** plus the **Knuffelnest** for eight guhs, where every critter sleeps in its own spot.
- **Deco:** moon night lights, nightstand, dream catcher, mobile, mask rack, boxes (moving, shoe, pizza), cat houses, scratching posts.
- **Sleepy clothes:** sleep mask, nightgown, moon cap, ear clouds, Blub slippers and a little plushie for guhs, and a **droompyjama** set for you with a small set bonus.

### Guh houses

- **De Guhvilla:** a huge 4x4 guh house for 20 residents with a roomy inside full of the new beds.
- **Bigger, clearer menus** for all guh houses and a **slider** for the chore area (small +10%, medium +20%, large +40%, villa up to 32).

### Weather

- **De Weer vadser:** make your own weather in a zone: sun, rain/snow, thunder and nine guh weathers (fluff snow, bubble shower, nibble drizzle, rainbow weather, heart rain, star rain, cosy mist, blossom wind, dream weather), unlocked with weather jars found all over the mods' places. Radius 10, larger with **Wolkenantennes** (20/35/60) or the **Knabbel-weerstation** (150). Costs vadskracht.

### Vadskracht, part two

- **Generators:** the **Knabbelketel** (burns nibbles, 80 VK), the **Mega-knuffelcentrale** (16 guhs, up to 352 VK, needs care). Guh wheels now give diminishing returns after the first four in one net.
- **Factory hall:** **Knuffelsteen-generator** (cheese sauce + water), **Bouwblokken-fabriek** (pick a block, it makes it in bulk; links to a Bank Guh or chest), **Wolfabriek** (spinning machine and dye bath, with pluis from shearable **Wolkenschaapjes**, the Scheerstal, the Knuffelrecycler, the Wolkenvanger and the new **pluisbolletje** crop), **Kleurmolen** and **Regenboogpers** for every dye, the **Kaaskas** (crops grow much faster), the **Sorteerband**, cheese-sauce pipes and tanks. New guh chores: Kassier, Sorteerder, Scheren and Bloemetjes plukken.
- **Endgame:** the **Mega-oven**, the **Sterrenkoepel** monument, the **Draaimolen**, the **Fossiel-broedmachine** with four prehistoric guhs (Mammoet-guh, T-Guh, Pteroguh, Oer-stokstaartje) that help in guh houses, the **Hamsterbuis** travel net through every dimension, and the **Kaasraket** that builds itself in four steps and flies you to the **Kaasmaan**.
- **Export:** guh villagers buy your bulk products every day for rare things.
- **De Guhtechniek-beurs** grows an annex, the Fabriekshal and the Koepel, showing everything running, also on existing worlds.
- **FTB:** a completely new, much clearer Guh-technologie chapter in four tiers.

### Guhpixel

- **De Gezelschapshoek:** Kussengevecht (pillow fight on a giant bed), Wie is het (guess the guh) and Guh op een rij (four in a row against a bot or a friend).

### Other

- **Effect tooltips:** hover an effect in your inventory to read what it does.
- **Fixes:** big wild guhs no longer suffocate when they spawn in a wall; the Onder de Wol entrance huts no longer appear in lakes and rivers and show up half as often; no more double Rookguhs; and many small things.

## 1.7.4 — Minecraft 26.1.2

- **Family on the enclosure sign:** when you put together the family, you now choose for every species whether a parent is a male or a female, also when they look the same. Two males or two females is fine too.
- **Floating guhs come down:** a tame guh that got stuck floating (it hardly walked and every emote said it was busy) gets its gravity back by itself after two minutes.

## 1.7.3 — Minecraft 26.1.2

- **The Wild Guh Shoo-Sign works again in the Guhmension:** the new cave guhs and molguhs of Onder de Wol (1.7.0) ignored the sign, so wild guhs could pop up in basements and under high roofs inside its area. They now stay out, just like the other wild guhs.

## 1.7.2 — Minecraft 26.1.2

- **Build right next to guh buildings:** the protection of the golf course, the eetfestijn, the Nomguh, the kermis and the other protected guh buildings used to reach up to 12 blocks around them (the box Minecraft keeps for smoothing the land). Now only the building itself is protected, and the other protected buildings keep at most one block around them. Story buildings behind Guhdalf's sluier stay as they are.

## 1.7.1 — Minecraft 26.1.2

- **Rookguh-platform:** a Reis-Rookguh now hovers above your platform. Click it (or the platform) to fly; clicking someone else's makes that platform yours. Platforms put down in 1.7.0 get their Rookguh when their owner comes by.
- **Super Guhrio castle:** a Reis-Rookguh now hovers on the forecourt, next to where the Rookguh puts you down, and flies you to every stop you reached.
- **Fix:** the Superkompas and the guh compasses could freeze a server for a minute in freshly generated, unexplored land. They no longer work out buildings in land that does not exist yet: a fixed spot (such as a guaranteed building) is pointed at straight away, the rest is found once the land is there.

## 1.7.0 — Onder de Wol — Minecraft 26.1.2

Mining in the Guhmension used to mean digging through an endless sea of pink wool. Not any more: under the wool there is now a whole plush underground, with stone layers, ores, caves, cave biomes, buildings, a villager town and five cave minigames, plus a prettier surface, an enchanting altar of our own and a lot of mining helpers. Everything new in the land only grows in new chunks: worlds are not reset, so go exploring a little further out.

### Under the wool

- **Stone layers (Knuffel-lagen):** pink wool on top, then **viltsteen** (Felt Stone, with polished, bricks, tiles, chiseled, stairs, slabs and walls), **knuffelsteen** (Snugglestone, finally in bulk, with pink veins and pastel stripes), **guhkristalsteen** deep down and the unbreakable **knuffelnaad** (Plush Seam) at the bottom. The borders wave and follow the land, under every Guhmension biome.
- **Ores per layer:** every vanilla ore and the guh ores (vads, kaasknabbel, kaaskorrel and the new **pigmenterts** for pastel dyes) have a version in each stone layer; deeper is richer. New: **guhklei** (clay balls for bricks, the block bakes into pink terracotta for the Bouwhulp roofs and plaster) and the rare **Vahoegiet**, only deep in the guhkristalsteen and in geodes.
- **Caves:** winding tunnels, big cheese-hole halls and now and then a gigantic one, plush heart geodes, sauce lakes and sauce falls, cave ponds with a glowing rim, little waterfalls and, in a quarter of the underground, a deep **sauszee** of warm cheese sauce.
- **Six cave biomes:** the Glitterspelonk (glitter vines, glow moss, glitter berries, glimwormpjes), the Pluisgrot (fluff cushions you bounce on), the Slaapgrot (wild guhs asleep: pet them awake), the Knuffelwortelgrot (under forests), the Belletjesgrot (crystals that each play their own note: tap a tune) and the Kristalpegelgrot (pink crystal icicles; mind your head). Each has its own **cheerful cave music**, and the scary vanilla cave sounds are gone from the Guhmension.
- **Nothing hostile under the ground:** monsters no longer spawn by themselves in the Guhmension's caves. Instead: wild guhs, the rare sparkly **Grotguh**, the **Molguh** that pops up out of the stone and sometimes leaves something behind, and glimwormpjes.
- **Op command:** `/guhs grot <naam>` finds the nearest cave biome of a kind (vanilla `/locate biome` misses the thin cave layers).

### Buildings under the ground

- **About twenty new buildings** in caves of their own, common, now and then or rare: from an abandoned guh mine with a random tunnel network to a cuddle dormitory, a mushroom village with houses in the caps, a bathhouse full of warm sauce, a secret cave disco, a giant guh fossil, a surprise party and a huge, very rare old guh temple. With signs, residents, loot, unique deco and here and there guh clothes.
- **Het Mijnguhdorp:** the Mijnguh's village around a warm sauce lake, always one between about 300 and 1000 blocks from the middle of a new world, with a cloud lift up to a little hut above ground.
- **Het Vadsmijnstadje:** an underground town of real guh villagers in a big cave hall, with a Guhrad-centrale on the square.
- The old underground buildings (guh caves, the kaasmijn and the others) now stand in the stone of their depth.

### Guh villagers

- **A new, cuter guh villager model** for grown-ups and children, in both kinds of villages (their trades stay).
- **Four new professions:** the Toverguh (Spreukjesboekjes), the Vadsmonteur (vadskracht machines), the Mijnwerker (layer stones, guhklei, dye; buys ores) and the Kristalslijper (crystal blocks), each with a workstation of its own.
- **De IJzerguhlem:** guh villagers summon a fluffy pink Iron Guhlem instead of an iron golem, by the same rules (iron farms keep working). It drops iron and pluisgras.
- **Pick up villagers:** sneak + right-click with an empty hand picks up any villager, vanilla or guh, with its profession, trades and name.

### Enchanting the guh way

- **Het Glinsteraltaar (Glitter Altar):** the guh enchanting table, powered by **knuffelboekenkasten** (Cuddle Bookshelves). The useful vanilla enchantments plus guh spells, for lapis and levels.
- **Eight guh spells:** Mika-mepper, Pluisval, Glitterzicht, Vadsvlijt, Bakvads, and (only as a book, from the Toverguh or chests) Spaarguhtje, Aaizacht and Kaasknabbelgeur. They come as **Spreukjesboekjes**, the guh enchanted book.
- Unbreaking and mending are never offered for unbreakable gear such as vahoege vads.

### Mining helpers

- **De Vahoege Vadsknakker:** pickaxe, axe, shovel, hoe and shears in one, with a smart right-click.
- **Super vahoege vads:** the netherite step of vads gear, with a Vahoegietstaaf and a rare template from the deepest buildings. All in the Guhmension: no Barbecuether trip needed.
- **Wolkenliftje (Cloud Lift):** jump to float up to the next one, sneak to go down. **Pluisladder:** a rope ladder that unrolls down to the floor by itself. **Mijnlampje:** a helmet lamp that lights up the dark around your guh.
- **Mijn-guhhuisje:** help the Mijnguh (quest Mijnguh-hulpje) and get a little house where up to four of your guhs slowly mine out an area you set with sliders, into a chest or a Bank Guh. With a **Rugzakzadel** a guh carries endless plain ground blocks.

### Five cave minigames

- **Schatgraven, Glimwormvangen, De Lichtjespuzzel, Karretjes-wissels and De Kegelgrot** (real guh bowling), each in a hall deep under a little hut with a Wolkenliftje down. Every game has its own coin (they all work in the claw machine too), a shop with guh clothes, building blocks and deco, highscores in the Guhdex and a top 3 board. The Superkompas finds them in its Minigames tab.

### Chonk power you can see

- **De Vadslamp (Chonk Lamp):** a guh lantern that burns on 1 chonk power: light level 15, and invisible extra light up to about 6 blocks around it, so one lamp lights up a whole cave (never through walls; the light goes when the power goes or the lamp breaks). Recipe: a lantern with two Guhdraad and two glowstone dust; quest "Light with a Little Snoot" in Project 1.
- **De Vadsschakelaar (Chonk Switch):** a switch you put in a line of Guhdraad (a lever on Guhdraad): on, the chonk power goes through; off, everything behind it sleeps.
- **De Guhtechniek-beurs (Guh Technology Fair):** a protected glass exhibition hall on the land of the Guhmension where every part of Guh Technology has a working stand: the sources (the Glowstar Core too), Knabbelbuizen with a Filter Piece and sensors, every machine, every fluid machine and a Scooter Station. Every stand has a sign with its chonk power, a Chonk Switch and a standhouder guh with a joke and the quest that teaches you to build it; in the middle the **Droomfabriek (Dream Factory)** turns cheese nibble plants into fried nibbles and vahoege potions. Looking is fine, taking is not. There is always one 800 to 1500 blocks from the middle of the world, in new terrain, and now and then a rare copy; the Superkompas finds it (tab Knus). New quest "At the Guh Technology Fair".
- **Chonk power in the buildings:** setups that really run, each with a sign "Dit is een ... op N vadskracht" and a lever that gives the building's guh a break (the setup stops):
  - **Het Vadsmijnstadje:** the Guhrad-centrale has two Guhraden back to back (30 chonk power) for 18 Vadslampen along the streets (one guh on a break is too little: every lamp goes out), the Kristalslijper's glasslijperij (a Vadsmolen grinds gravel to sand, a Guhoven bakes it into glass) and an ertslijn at the ore depot (a cart of raw ore over a hopper into a Guhoven, into the miners' chest). The town is not protected, so it only shows the early machines.
  - **The five cave minigame halls:** a Guhrad per hall for the lights and two scoreboard lamps by the host; the games never need the power. In De Kegelgrot the **Kegelzetter (Pin Setter)**, a bridge over the end of the lanes, sets a fresh rack with sparks and a clack; without power its sign says "pauze" and De Guhde sets the pins by hand, so the game keeps working.
  - **Kaasmakerij De Gouden Saus and the Oude wolspinnerij:** the dairy's pump house (two Guhraden, Sauspompen filling eight Sausvaten, a Guhoven grilling saté) and the spinnery's power station (three Guhraden, four mills in the spinning circles, a Guhoven at the tea table).
  - **New copies of older buildings:** the Guhbakkerij on the guh village square (a Guhoven baking potatoes, a Vadsmolen grinding knabbelgraan), the kaasmijn's pump hall (two Sauspompen filling five Sausvaten, a Knabbelaar gnawing a kaasader that grows back, the kaasbrokken through a Knabbelbuis into a chest), in the Barbecuether the Spieskeuken of the spiesburcht (two Guhovens grilling saté and a Vadsmolen), the kitchen of the grillpaleis (a Guhoven and a Sauspomp on frituursaus) and the Grillkoolfabriek in the courtyard of the woonblokken (two Guhraden, pumps on frituursaus and water, the Grillkoolpers and the Frituurautomaat), and the farm's harvest corner (an Oogster over a wheat field and a Plantagebak whose tree the farm's klusjes-guhs chop). Buildings already in your world stay as they are.

### More new things

- **Guh golf: 18 holes.** New golf courses get a back 9, "Rondje Guhmension", with moving obstacles, ramps, loopings and the Big Guh Mouth; it opens once you play the front 9 at par. More golf balls per hole, a golf shop with building blocks and deco, and a golf trophy for all 18 at par. Existing courses keep their 9 holes.
- **Voetjes (Feet):** a seventh wardrobe slot, with pluisslofjes, regenlaarsjes, golfschoentjes, mijnwerkerslaarsjes, **kaassauslopers** (tame guhs walk over every cheese sauce) and **lavalopers** (also over lava).
- **A more cheerful surface:** a quilt of pastel wool, felt gravel, flower meadows, wool boulders, ponds, little waterfalls, fairy rings, fallen logs, brooks from spring to spring, pink beaches, little islands, a cheese patchwork, heart lakes, rainbow hills and the rare new **Bloemenvallei** (Flower Valley) biome. Softer pastel evening skies, too.
- **The Barbecuether has no lava any more:** everything is kaasfrituursaus, and that is harmless now. Lava in chunks that already exist turns into sauce when they load (no reset).
- **Bigger terraria:** build terrariumglas or the new terrariumbodem onto a terrarium in any shape and the critters roam all of it.
- **Rookguh-platform:** finish the Knabbelring journey for a landing place of your own, in any world. From it the Rookguh flies you to every place of your journey, or to the Super Guhrio castle once you finished world 1-1. Players who already finished get it at their next login.
- **Safari:** entering the park (or logging in there) without a safari camera gives you a new one; the disguised guh stands on the real ground and can be clicked through tall grass.
- **FTB Quests:** a new chapter Onder de Wol. **Wiki:** pages for everything above, and every new block you can use has a "Zo werkt het".

### Bug fixes

- **Enchantment tooltips:** a book or item with a guh enchantment now explains what the enchantment does.
- **Fences, panes, walls and garlands connect properly** in every building: fences, walls, glass panes, bars and gates join their neighbours, and the vlaggetjes, feestslingers and seizoensslinger hang along their row, now also in buildings that are placed turned.
- **Kaasmakerij:** the stairs go up to the platform.
- **Cave minigame halls are reachable in survival:** only the hall itself (and its hut) is protected, not the rock around it, and every hall has extra entrances with a door, so digging over from a cave works too. The huts above stand on the ground (some floated).
- **Mine entrance huts:** the roof is whole (stairs on the wall top, a ridge), the doors are free (no barrel in the doorway) and the building tries more spots, so its hut is surely there.

## 1.6.5 — fix — Minecraft 26.1.2

- **Guaranteed buildings stay where they are, for good:** every world now remembers the spot of every guaranteed building (the one copy per world that compasses and /locate point to), not only the newest ones. Nothing moves in this version; it makes sure that a later update that changes the land cannot move them or build a second copy. Server operators: `/guhs bouwcheck gegarandeerd` shows "plek bewaard" for every building and "AllesBewaard: ja" once all spots are saved.

## 1.6.4 — Minecraft 26.1.2

- **Put the family together on a home sign (verblijfsbord):** when you put a sign down, a dialog lets you choose the family: a parent or a little one for each of the four animals, and for species where males and females look different (like the lion's mane, the elephant's tusks or the giraffe's horns) also a male or a female. At least one parent. Change it later with "Familie samenstellen..." on the Family tab: only the animals that change are swapped (with a puff) and their names stay; there are always four.

## 1.6.3 — fix — Minecraft 26.1.2

- **Picked-up guhs are never lost any more:** a picked-up guh lying on the ground no longer burns away in fire or lava and no longer despawns. If its parcel is destroyed anyway (a cactus, an explosion, falling out of the world), the guh goes to the clouds, and the Cuddle Heart (Knuffelhart) can bring it back.
- **Guhs that burned away before this fix come back too:** call it with "Roep naar mij" in the Guhdex. When its parcel is no longer where it lay, it goes to the clouds, and the Cuddle Heart brings it back with its hearts, name, looks and clothes.

## 1.6.2 — Minecraft 26.1.2

- **"Roep naar mij" (Call to me) always works:** wherever your guh is, it comes. A picked-up guh comes out of your pockets, a chest (also from a shulker box in it), a Bank Guh, another guh's backpack or off the ground; a guh in a Guh Wheel stops running; a guh on holiday comes back early (no postcard or souvenir); a guh at the office clocks out (finished shifts are still paid). If it is in the pockets of a player who is offline, it comes as soon as they log in. The Guhdex first tells you what will happen where it is now and asks "Weet je het zeker?". Only a guh in the clouds can't come (the Cuddle Heart can help there).
- **De Eeuwige Knabbelvelden (The Eternal Nibble Fields) take picked-up guhs too:** a guh in a chest, your pockets, a Bank Guh or a backpack is taken out first (the portal screen shows where it is and asks first).
- **...and all your other vadsjes:** every tame critter of the Guhdex tab "Mijn andere vadsjes" (pieppiepmuisjes, Schilly, Poepschilly, fluff squirrels, guh bunnies, guhxolotls and the rest) can retire as well, also when picked up. On your plot they walk about see-through with a little halo, you can pet them, and "Mee naar huis" brings them back as their own item, exactly as they were. The portal screen has a new Kind button to show one kind at a time.
- **Retired guhs and vadsjes leave the Guhdex lists:** they are no longer listed in "Mijn guhs" or "Mijn andere vadsjes", so those stay tidy. A guh keeps its number (never handed out again) and is listed again with it when it comes home through the portal.
- **De Beverbeek (Beaver Brook):**
  - **Rolling hills instead of mountains:** the brook forest now has its own gently rolling terrain (it used to lie on whatever the Guhmension made there, often steep mountains). Only new chunks get the new terrain: the world is not reset.
  - **Wider brooks:** the brooks swell and narrow between 2 and 5 blocks wide, small rivers in the wide stretches, still with the beaver pools and dams.
  - **More trees of our own:** about a quarter of the trees are now guh blossoms, red and orange maples and fluff trees, among the willows, alders and birches.
  - **Wild beavers:** beaver families (a pair, often with one or two little ones) live along the water. They swim, gnaw at tree trunks and carry twigs around. Pet them with a right-click; they can't be tamed or taken. Like the other wild animals they come and go, so they never pile up.
  - **Fewer guhs, and beaver-ish ones:** fewer guhs live in the Beverbeek. The ones born there are often a **Beverguh** (Beaver Guh: chestnut brown, orange buck teeth, a flat scaly tail; a bonus page in the Guhdex) or wear the new **knaagdier outfit**.
  - **Knaagdiermuts and Beverstaart (Rodent Hood and Beaver Tail):** a beaver hood with round ears and buck teeth, and a flat beaver tail. Craftable: 3 brown wool and an orange dye for the hood, 2 brown wool and a leather for the tail.

## 1.6.1 — fix — Minecraft 26.1.2

- **Server freeze fixed:** asking the Beverbeek ranger the way to the safari bus (and the op command `/guhs safari busstation waar`) searched the world for the nearest busstation on the server thread, which could hang a server until it was stopped. The ranger, the Superkompas and the command now only use the stations the world already knows (every station is remembered as soon as its area is loaded, or when an op places one), so nothing is searched any more. The Superkompas also finds a busstation that an op placed by hand.

## 1.6.0 — Op Safari! — Minecraft 26.1.2

A huge safari park full of cute chibi animals, a Kriebelhuis with critters and an aquarium tunnel, a quiet place for retired guhs, and a whole new way of building: ghost building, a Bouwkeet, shape wands, brushes, blueprints, 400+ building blocks and animals that build for you.

### Safaripark Vadse Bergen (Safari Park Fat Hills)

- **A park dimension of its own**, reached by the safari bus from the bus station in the Guhmension. Nine zones (savanna, delta, rainforest, bamboo forest, ice coast, prehistory, Europe, Australia and the Kriebelhuis), fixed and the same for everyone.
- **87 animal species** in a cute chibi guh style, from lions, elephants and penguins to beavers, red pandas, a narwhal and a sabre-tooth tiger, with males, females and little ones, day and night rhythms, sleeping, hiding, herds and special actions (belly sliding penguins, badgers in their tunnel, beavers with branches).
- **The lobby:** the entrance building, giftshop, ranger station, lodge, ijskraam, speeltuin, campfire evenings, petting corner, nine zone experts with badges, the penguin parade and visitor guhs.
- **Getting around:** the guide truck with stops and big safari gates, a canoe trail, a cable car loop and a boat line with jetties.
- **Het Kriebelhuis (The Tickle House):** terrarium, Kriebelzaal, Nachtzaal, Diepzeezaal and a pink glass tunnel under the pond, with 35 small species and Professor Kriebelguh.
- **Spotting:** the safari camera with stars, a Safari tab in the Guhdex, Safari coins, daily missions, side quests in dialogs with a tracker, secrets and the titles Speurneus and Beverbaas.
- **Animals at home:** enclosure signs (Verblijfsborden) bring an animal family to your base, with happiness, toys, gifts, terrarium tanks for small critters and a 7-day cooldown.
- **No danger in the park:** no fall damage, no hunger and no health loss.

### De Eeuwige Knabbelvelden (The Eternal Nibble Fields)

- **A Knabbelportaal** (2×2) opens a big screen where you can send tame guhs into retirement on a pink cheese plain, and bring them home again as a picked-up guh. Visit your own plot to pet them.

### Bouwhulp (Building Help)

- **Ghost building:** everything is first placed as a see-through ghost that you can move, turn and mirror. It shows a shortage list, takes material from your inventory, a linked Bank Guh or (from level 1) every chest on the vadsnet, can build anyway with what is there, and has undo for the last 5 actions.
- **De Bouwkeet (The Building Shed):** a 3×3×3 hub with a crane, levels 0-4 on vadskracht, up to 4 building guhs in hard hats, a progress bar and a little party when a project is done.
- **Tools:** the vormstaf (21 shapes, hollow or filled, plus 4 roofs), capture mode, four brushes (replace, mix, animal patterns unlocked through the safari dex, weathering), the egaliseerder, verfmachine and tunnelboor.
- **Blueprints:** your own blueprints, a catalogue of 25 designs, the Ontwerpbureau (Design Desk) with a server library and likes, and the park buildings as blueprints in the giftshop.
- **407 new building blocks** in their own creative tab "Guhs: Bouwen": vertical slabs and corners, posts and beams, sloped roof parts, 16 pastel bricks and plasters, roof tiles, guh tiles, wallpaper with skirting, plush blocks, stained glass and portholes, window frames and shutters, gutters, chimneys and dormers, and garden and street pieces.
- **Helper animals:** from an enclosure sign's Bouwopdracht tab, your animal family builds things that fit the real terrain: beaver dams with a rising pool, burrows and ponds, tree houses, igloos, hot tubs, zebra paths, planting, demolishing, stepping stones, pouch transport between chests and more. "Bouw passend verblijf" sets down a ghost of a fitting, escape-proof enclosure.
- **De Beverbeek (The Beaver Brook):** a rare new Guhmension brook forest with winding brooks, small waterfalls and wild beaver pools, and now and then a ranger post with Spaander, a beaver you can pet. Only in new chunks.

### Other changes

- **Wilde-guhweerder (Wild Guh Repeller) signs:** the radius steps are now 24, 32, 48, 64 and 128 (default 32).
- **Knabbelkorf:** picked up with silk touch it keeps its bees and honey, like a vanilla beehive.
- **Guhdex:** bigger, with a Safari tab. Every tamed guh has a fixed number (in taming order); a picked-up guh shows its number in your Guhdex, or whose guh it is.
- **Superkompas:** can point to the nearest safari busstation.
- **Wiki:** pages for the safari park, the Kriebelhuis, the Knabbelvelden and all of the Bouwhulp; every block you can use has a "Zo werkt het". New FTB chapter Bouwhulp.

## 1.5.2 — fixes — Minecraft 26.1.2

- **Much better FPS around guhs:** drawing a guh got a lot cheaper, especially guhs wearing clothes. Bases with a few dozen (dressed) guhs dropped to 10-15 fps; the guh model now works out once which of its ~415 bones to show for each look and reuses that, and every piece of clothing only walks its own bones. Guh wheels, office desks and every other place that draws a guh benefit too. The Guhkade cabinets draw their screen once per game tick instead of every frame. Nothing looks different.
- **Huisje (Guh House):** new buttons "Alles aan" and "Alles uit" turn every chore of every resident on or off at once.
- **Chore "Dieren & bijen verzorgen":** also harvests full vanilla beehives and bee nests: honeycomb, or a honey bottle when there is an empty bottle in the chest. The bees stay calm.
- **Pieppiepmuisje:** only hides in its special hiding blocks (flower pots, baskets, barrels, decorated pots...), no longer just somewhere on the ground. Muisjes that are hidden on the ground right now still come out as usual.

## 1.5.1 — fixes — Minecraft 26.1.2

- **Plantagebak (Plantation Bed):** a sapling on the bed no longer grows by itself (while the bed had no vadskracht) or with bone meal (which is no longer used up there). Such a tree made the bed think it was empty for good: "De bak is leeg". A bed with a tree like that on it now takes the tree over by itself, so an axe on the bed or a chore guh fells it as usual.
- **Vahoege-vadsschaar (Vahoege Vads Shears):** cuts the mod's leaves and grasses (Guh Blossom, Palewood, maple, willow, palm, snow spruce, vads wood, fluff tree, marsh grass and more) off as blocks, like vanilla shears. Shears of other mods do too now.

## 1.5.0 — the Guh End update — Minecraft 26.1.2

The Guheinde (Guh End) grows far beyond its main island: new outer islands, **two** big new stories (the Guhvatar and Sponsguh Kaasbroek), a dimension of its own, a town under the void, side places, music and tech tier 5. On the official server the Guheinde is regenerated for 1.5.0. In singleplayer the new islands only grow in Guh End land that was not generated yet, so for the guaranteed buildings you need a fresh Guheinde (or a new world).

### Read this first

- **The Oog van Vadsig (Eye of Chonky) has a fourth ingredient:** guh crystal + cheese nibble + Mika Tear + **grillspiespoeder (grill skewer powder)** from the Skewer Keep in the Guhbarbecuether. Eyes you already have, and filled portal frames, keep working.
- **"Het echte Guheinde" (The Real Guh End)** on the Guh Path now counts the two new stories too: its lock names De Legende van Guh (The Legend of Guh) and Sponsguh Kaasbroek (Spongeguh Cheesepants).
- **The quest book was rebuilt:** the Guh End stories are now four chapters in the group Het Guhpad (The Guh Path). Your progress stays; the chapters replace the old long one by themselves.

### The outer islands

- **Six new biomes:** Holey Cheese Hills, Rind Desert, Crumb Clouds, Blue Cheese Plains, Crystal Cheese Cliffs and the Nibble Chorus Forest, with Crystal Cheese, Nibble Chorus and Crumb Clouds to gather.
- **New creatures:** six biome guhs, Ender Mikas, Cheese Mites, the shy Hidey Guh, Crumb Jellies, four element animals and the Void Whale Guh (only for those who believe).
- **Biome guhs have a trick once tamed:** the Korstguh rolls into a ball, the Duinguh digs in, the Kruimelguh floats down slowly, the Schimmelguh is a lamp, the Kristalguh finds Crystal Cheese Nuggets and the Koorguh sings along with a jukebox. They count for a complete Guhdex (if you already had the Guhkenner title, you keep it).
- **Mika Fortresses** that grow in a different shape every time: open the cells and free six skinny guhs for the title **Vestingbevrijder (Fortress Liberator)**. Watch out for Schuilguhs on the walls, and taste the sorry Mika cook's **Spijtsoep (Sorry Soup)**.
- **Small buildings** all over the islands, and new deco blocks: **Windgong (Wind Chime)**, **Eeuwige vlam (Eternal Flame)**, **Witte lotustegel (White Lotus Tile)** and **Kool (Cabbage)**.
- **A new sky:** the Guh End sky is a lighter pink, with a faint guh-face constellation and a soft guh moon.

### The Legend of Guh (De Legende van Guh)

- **A new big story in four chapters**, from the **Southern Air Temple** via the **Northern Water Tribe** and **Ba Sing Guh** to the **Fire Nation Capital**, and a finale. It begins after you beat the Overlord Mika: keep an eye on the shore near the Nibble Mountain.
- **You are the Guhvatar.** Learn air, water, earth and fire. One key (H): tap to use the power you picked, hold for the **Element Wheel**, which now explains every power:
  - **Luchtsprong (Air Leap):** a high jump, once more in mid-air, and a soft landing.
  - **Over water lopen (Water Walk):** 15 seconds on water; sneak to sink.
  - **Rotszuil (Rock Pillar):** a pillar of rock bursts up where you look (up to 12 blocks) and throws monsters into the air. Look at your feet and it lifts you. Sneak + tap for a **Rotsmuur (Rock Wall)** that shoves monsters back. The rock crumbles after a few seconds, plants come back, and it never breaks anything.
  - **Vuurschicht (Fire Bolt):** a little bolt of fire for monsters that lights campfires and candles, but never sets a block on fire.
  - Guhs, NPCs and animals are never hit.
- **Story help:** every step has a hint with a direction, a light column and a short "look here" scene. Lost after dying or a teleport? Click the glowing **Kaasbol (Cheese Ball)** or pick **★ Verder met het verhaal (On with the story)** in Appa's menu.
- **Together:** friends who ride along in Appa's saddle travel with you and may visit your places as your guests; everyone keeps their own story.
- The story buildings stay hidden in smoke until you get that far. Every scene waits for your click, and minigames, sneaking, chases and duels never hurt you.
- **Keepsakes:** outfits, a Pai Sho Table you can really play, Uncle Miroh's Tea Set, Sokka's Boomerang, the Air Scooter toy for your guhs, a cabbage stall, the title **Guhvatar** and a statue of yourself.

### Appa Guh and Momo Guh

- **Appa Guh** flies you from chapter to chapter (steer yourself, or let him fly), about twice as fast as before, and lands on each building's own landing place. You never take fall damage getting off. **Momo Guh** rides on your shoulder.
- **Appa's menu** (click him, or blow the **Appa-fluitje (Appa Whistle)** on his head) has a fixed order: your own platforms, the gold story row, the four main buildings, the Guhvatar side places (unvisited ones marked "nog niet bezocht" (not visited yet)), and under the heading **Overige plekken (Other places)** Bikinibodem, Schelpenstad, the Void Harbor and the ring race. After the finale all places are on it, visited or not.
- **Yip yip!** Picking a place seats you on Appa and opens a small dialog: friends can climb on first, then you click **Yip yip!** (or **Toch niet** (Never mind)).
- **Your own Appa-platform (Appa Platform):** you get one when the story is done, and you can craft more. Put it in the middle of a sturdy 5x5 floor with 3 blocks of air above; click it to see what is missing. In the Guh End you can whistle for Appa anywhere; in other dimensions only within 20 blocks of your own platform. Flights to another dimension go through the void, with your riders.

### The Spirit World (Geestenwereld)

- **A small dimension of its own**: pastel mist, islands, waterfalls that fall upward. Nothing can hurt you there.
- **The White Lotus** with five trials, each explained in a scene and forgiving (hints after a few mistakes), plus the **Lost Lanterns**, **Koh's Riddles**, **Hei Bai Guh's Acorn**, the **Chakra Path**, mirror ponds, the Spirit Clock and **rare sightings** for your Guhdex. Somewhere in the mist lies an island you cannot reach... yet.
- **Rewards:** the Pai Sho tiles of the White Lotus masters, **De Witte Lotus-tegel (The White Lotus Tile)**, **Masker van Koh (Koh's Mask)**, **Maandruppel (Moon Drop)**, **Gouden boekrol (Golden Scroll)**, **Veer van de witte reiger (White Heron Feather)**, **Knabbelkoor-eikel (Nibble Chorus Acorn)** and **De eerste knabbel (The First Nibble)**.
- After the story you can travel from its meditation stones, and a **Meditation Cushion** takes you there from home.

### Side places

- **Omashguh**, the **Western Air Temple**, the **Fire Temple of Roku Guh**, **Kyoshi Village**, **Wan Shi Guh's Library** and **Lion Turtle Island**, each with its own questline and keepsakes like the **Kristalsnoep-ring (Crystal Candy Ring)**, **Kyoshi-schmink (Kyoshi Makeup)** and the **Schub van de Leeuwschildpad (Scale of the Lion Turtle)**.
- The **Void Harbor** (Leegtehaven): a market of Ender Mika traders, a free ferry to every place you know, an old captain with a tale nobody believes, and a shipwright who builds you the **Vetbootje (Little Grease Boat)**: find the note on the harbour board of a Mika Fortress pier and bring him the materials. It has a chest and two cushions for guhs; pick its colour, sail and name in the **Werfboekje (Shipyard Booklet)** and call it back with the **Vetfluitje (Grease Whistle)**.
- The **Guh Wing Ring Race**: eighteen rings, a landing strip, a record on the wall and the title **Ringenracer (Ring Racer)** for a fast run.

### Sponsguh Kaasbroek (Spongeguh Cheesepants)

- **The second big story of the Guh End**, after the Legend of Guh. Until then pink smoke hides the way; once the Guhvatar story is done, a **Bubbelbrief (Bubble Letter)** with a job advert floats to you, and **Bikinibodem onder de leegte (Bikini Bottom Under the Void)** joins Appa's menu.
- **Two places:** Bikinibodem with De Krokante Knabbel (The Krusty Nibble), De Vetemmer (The Grease Bucket) and the Bellenkom (Bubble Bowl), and far across the void **Schelpenstad (Shell City)**, with De Ruige Kroeg (The Thug Tug) and the loopgraaf (the Trench) on the way.
- **Part 1, "Het geheime recept" (The Secret Recipe), 11 steps:** a job at the grill, jellyfishing with Patguh (with your own **Kwallennetje (Jelly Net)**), a boating exam with Juf Pufguh (Mrs. Puffguh) in her **Lesbootje (Practice Boat)**, a sneaky mission, and a drum game on a big stage.
- **Part 2, "De kroon van koning Neptuguh" (King Neptuguh's Crown), 12 steps:** a road trip in the **Knabbelburgermobiel (Patty Wagon)**, a stand-still game, a moustache disguise, a chase, a very wet minigame, the **Bellenblazer (Bubble Blaster)** (a toy you keep), and a ride home you will not forget.
- **Three side lines in town** (open after your job interview): Sandy-guh's tree dome (karate!), De Vliegende Guhlander (The Flying Guhchman), Zeemeerman and Mosselguh (Mermaid Guh and Barnacle Guh), and a visit to Octo's house.
- **Three own songs:** **Zoete Knabbelzege (Sweet Nibble Victory)**, **Ik ben een Guhfy Guhber (I'm a Guhfy Guhber)** and **Het lied van de loopgraaf (The Song of the Trench)**, plus background music for Bikinibodem, Schelpenstad and the Trench, and tunes for every minigame.
- **Rewards:** the clothes Square Pants with Tie, Krusty Nibble Cap, Patguh's Flower Trunks, Guhfy Guhber Ice Cream Hat, Nibble Chorus Moustache, Plankmika Antennas, Sandy's Air Helmet and Hero Cape; Jelly Jam, the Ghost Lantern and its recipe, **Knabbelburgers (Nibble Patties)** that Mr. Krabguh sells you for 3 cheese nibbles, Sponsguh and Gerrit (Gary) as buddies, and the title **Guhfy Guhber**.
- **The cast:** Sponsguh, Patguh Star, Mr. Krabguh, Pearl, Sandy Guh, Gerrit (Gary), Octo (Squidmika), Octoliam (Squilliam), Plankmika, Karen, Mrs. Puffguh, King Neptuguh, Princess Mindy Guh, Dennis Mika, the Cyclops, David Hasselguh and the Mikas of the Thug Tug.

### Quest book

- The Guh End chapter is split into four chapters in the group **Het Guhpad (The Guh Path)**: 3. **Guheinde: algemeen (Guheinde: general)**, 3.1 **Guheinde: Guhvatar**, 3.2 **Guheinde: Guhvatar extra (Guheinde: Guhvatar extras)** and 3.3 **Guheinde: Sponsguh** (part 1, part 2 and the side lines of Bikinibodem). Each one starts with "Hoe kom je hier?" (How do you get here?).

### Music

- **Own music for the Guh End:** background pieces per area (air, water, earth, fire, the Spirit World, Bikinibodem, Schelpenstad and the Trench) and music under the big moments of both stories. Every maker is credited in the book *De Muziek van het Guheinde* (The Music of the Guh End), which now has two pages for Sponsguh.

### Guh Technology: tier 5

- After the story the **Mechanist Guh** opens his workshop in the Southern Air Temple: a new questline of projects, each one leaving something that works in your own world, and the **Diploma van de Werktuigguh (Mechanist Guh's Diploma)**.
- **New machines:** Chonk Transmitter and Chonk Receiver, Guh Terminal (your bank from anywhere), Order Counter with its Order Guh, Nibble Gate Tube, Home Gate, the four element machines (Air Blower, Water Bearer, Crust Pusher, Fire Basket) and two new sources: the **Enderguh Wheel** and the **Comet Core**.
- **The Peace Balloon (Vredesballon):** the big project after that. Your factory delivers, the Mechanist Guh sews and screws, and you get your own **Heteluchtballon (Hot Air Balloon)** that drifts on the wind, the **Vredesballon-beeldje (Peace Balloon Statuette)** and the title **Vredesbrenger (Peacebringer)**. And tier 6? To be continued...

### Bug fixes

- **Fixed: two Vahoege Vads pieces combine in an anvil again.** Two enchanted pieces of the same vads gear (helmet, chestplate, leggings, boots, sword, pickaxe, axe, shovel, hoe, Vadspaxel or Vahoege-vadsschaar) left the anvil's result slot empty, because the gear never breaks. Now they merge like ordinary tools: equal levels go up one (two helmets with Protection III give Protection IV), otherwise the highest level stays, and enchantments that do not fit or clash are skipped. The XP cost, the "Too Expensive!" limit and renaming work as usual. The gear stays unbreakable.
- **Fixed: you can make pepper soup again.** Pouring a bucket of kaassaus (Bucket of Cheese Sauce) into a Guhbrouwketel (Guh Brewing Cauldron) inside or next to a guh building always said "Geen vuur of emmers naast een guhgebouw, njeg!" (No fire or buckets next to a guh building), so the pepper brew in the Peperteler-guh's kas could not be started. The sauce goes into the cauldron now. Pouring buckets out next to guh buildings is still not allowed.
- **Fixed: the music disc Het Snuffeleiland (1.4.1) now has its own light show on the dance floor.**

## 1.4.4 — Minecraft 26.1.2

Every story scene now waits for you. Same requirements as 1.4.3, no world reset.

- **Click to continue:** after every line of a cutscene the scene stands still: the camera stops, everybody in it rests, and "Click to continue" shows in the corner. One click (left or right mouse button, or space) and it goes on. The parts without talking (flying, chasing, a look over the land) simply play on. This holds for every scene of the mod: The Lord of the Nibble Ring, Super Guhrio, Sniff Island, the old stories of the Guh Path (Baltoguh, Guhtwo, Ohana, the Cloud Chapel, the Grill Guh and the Carpenter Guh) and every scene you watch again from the Guhdex.
- **Narrator cards and picture books** work the same way: the next line appears when you click.
- **Seen it before? Hold to skip.** A scene or narrator card you have already watched to the end can be skipped as a whole by holding the button for a moment ("Hold to skip" shows top right, with a little bar). A scene you see for the first time can never be skipped.
- **On a server everyone clicks for themselves:** your scene only waits for you, and nothing of the story (Sam-guh, the sled of Baltoguh, the Eye over the Ash Field) runs ahead while you are still reading.

## 1.4.3 — Minecraft 26.1.2

Quick fixes in Nibble Park.

- The statue of Joostvadsje now has Suusvadsje beside him, with trapguh sitting between the two of them.
- Lunde is a she: her statue's text now says so.
- The plaques in front of the statues face the path the right way round.

## 1.4.2 — Minecraft 26.1.2

A new park, an easier trip around the Nibble Ring, a tidier Travel Guh menu and a handful of bug fixes. Same requirements as 1.4.1 and no world reset: the new park only grows in chunks that were not generated yet, and the fixes to buildings also mend the copies that already exist.

- **New: Nibble Park (Het Knabbelpark)!** A big pink park in the Guhmension that grows differently every time, like a village: little walks over the hills with hedges, flowers, blossom trees, park benches, guh lanterns and guh litter bins (nyeg!), a fountain square with its own Travel Guh "Knabbelpark" (she always stays there), a statue garden, the deer pen with Fawnguhs and the Park Ranger Guh. Help him for a day and a Fawnguh may come along with you, plus a statuette of your own guh. There is always one within a good walk in new land; the Super Compass shows the way (tab Cozy).
- **Little spots in the park**, a different mix in every park: a duck pond with guh ducklings and a rowboat, The Jolly Chonk Playground (slide, swings, seesaw and a sandbox with a cheese nibble every day), a picnic meadow with the Stall Guh's stall (pay in chonk), a music garden where the guhs dance to the jukebox, a Japanese garden with a red bridge and Nibble Koi, Granny Guh feeding the Pigeonguhs, a lookout tower with telescopes on the highest spot of the park, a puppet theatre where the Guh Kids shout "BEHIND YOU!", a wishing tree where your wish hangs on a little sign, and a "No Mikas allowed" bench with a sulky Mika on it. You can craft the swing, seesaw and slide yourself too.
- **Flying around the Nibble Ring:** finish a chapter and a Travel Smoke Guh hovers at its exit. Click him and he flies you to any place of your journey you have already been to (the next one at the top), also from the Nibble Shire to the Guhbarbecuether and back. Sam-guh flies along, and you always land safely on solid ground, a little way in front of the entrance.
- **The Travel Guh menu has a new layout:** nothing hides behind the buttons any more. Star your favourite places (always on top), move Travel Guhs up and down in your own order (also onto another page) and sort by own order, distance or name. It is all remembered per player.

### Bug fixes

- Place names like Snuggledale and the Guh Fair now really show in the Travel Guh list (they were blank).
- The hole in the deck of the old boat in Nomguh is gone (you could fall in and never get out); also in existing worlds.
- You can get out of every foam bath of the Snuggle Pool again: the foam no longer holds you down and there is a half-height ledge along the edge (also in existing Snuggle Pools).
- Building a barbecue portal and lighting it with a Fire Starter Cube works again in the pit of the Nibble Shire.
- A Bank Guh stored inside another Bank Guh can be taken out again.
- A guh portal makes its Travel Guh only once: picking her up and going through again no longer makes a new one.

## 1.4.1 — Minecraft 26.1.2

Quality of life, small changes and bug fixes for the Guh Path update. Same requirements as 1.4.0 and no world reset: every fix also works in worlds that already exist, and a player who got stuck in 1.4.0 is put right by the update itself.

- **The Lord of the Nibble Ring, the ending:** the Smoke Guhs no longer set you down in the void. You land on solid ground by your own Nibble Shire and nothing can hurt you for the first ten seconds.
- **"Go to the party in the Nibble Shire" can always be completed.** Were you put in the void in 1.4.0? Walk to your Guhdalf in the Guhmension and the party starts. It also works after dying, logging out or respawning, and the hint now says clearly where to go.
- **The Mirror of Guhladriel:** the banks of the cheese sauce river now have white steps, so you can climb out when you fall in. Tree cities that already exist get them too.
- **Sniff Island: your keys on screen.** The keys for Bark, Wag, Sniff and Sit are now shown top left, right under the objective line, as you have bound them.
- **Sniff Island: dogs no longer swim in the sea.** After about 3 seconds the waves put you back where you last stood on land. The pond, the well and the wet edge of the beach are fine. A dog that was stuck behind the roadblock is put back by itself.
- **Master Trufflenose now explains clearly how digging works:** just hold down your left mouse button (as a dog you do not break the block, you dig).
- **Fewer angry Mikas in the open Guhbarbecuether.** About half as many Nether Mikas, Spark Mikas and Skelly Mikas walk around in the open biomes (about 35 around you instead of 70), and the Skelly Mika of the Ash Vale became a little rarer still. The Skewer Keep and the Mika Grill Palace stay as busy as they were.
- **Ash Guhs really live in the Ash Vale now:** about six around you. They were almost never born because it was too dark for them there. Wild Ash Guhs come and go (tamed ones stay, of course).
- **Super Compass: the Tales tab is split per world, just like in the Guhdex** (Guhmension, Guhbarbecuether, Guh End, The Real Guh End), with locks. All the new stories are listed on their own: Sniff Island, every place of the Nibble Ring (what you have not reached yet stays "???") and Super Guhrio's castle.
- **New: the music disc "Sniff Island"** with a cheerful island tune of its own. You get it together with the Guhstation (had you already finished the story? Then talk to Captain Saltsnout), and you hear the tune very softly while the Guhstation's little screen is open.

## 1.4.0 — the Guh Path update — Minecraft 26.1.2

The biggest update so far: a big story in six chapters, a castle you play from the side, thirteen buildings with their own questlines in the Guhbarbecuether, guh machines that run on chonk power, an island where you are a dog, three new biomes in the Guhmension, and the Guh Path that ties the big stories and the worlds together. Same requirements as 1.3.2. Existing worlds and servers keep everything (no world reset): new structures only appear in chunks that were not generated yet, and Sniff Island is a new dimension that the game adds by itself. Everything is per player, so any number of players can do every story and questline on one server. And as always: nothing in this update can hurt you or cost you items.

### Read this first: four rules that change

- **The Guhbarbecuether opens with the stories.** The grill portal only lets you through once you have (1) followed all five big stories of the Guhmension: **Baltoguh and Nomguh**, **Guhtwo and Clone Island**, **The Cloud Chapel**, **Ohana on Guhwai'i** and the new **Sniff Island**, and (2) finished chapter 1 of **The Lord of the Nibble Ring** (Guhdalf's nibble party, which is in the Guhmension). This holds for everyone, also if you have been to the Guhbarbecuether before. If you are in there when the update arrives you may stay as long as you like, and the way back out is never locked; once you are out, you get back in after the stories. Everything you had already done is kept. The portal and Guhdalf tell you exactly which stories you are still missing.
- **The Guheinde (Guh End) opens after the Guhbarbecuether.** The portal in the Nibble Cellar only lets you through once you have followed **The Lord of the Nibble Ring** and **Super Guhrio** and have beaten the **Aangebrande Mika (Burnt Mika)**. A Burnt Mika you summoned before this update counts. The same rule as above for whoever is already inside: stay as long as you like, leaving always works.
- **A Bank Guh holds 256 of each kind of item.** Its screen and tooltip show the count ("n/256"). One upgrade, the **Bodemloos Knabbelmaagje (Bottomless Nibble Belly)**, makes a bank bottomless again and stays on it when you pick the bank up; you earn it from the Inventor Guh in the Guhbarbecuether. Does a bank already hold more than 256 of something? Nothing is lost and you can always take it out; you just cannot add more of that kind until it is under 256 or the bank is upgraded.
- **Guhdraad (Guh Wire) and the Guhoven (Guh Oven) need a real power source.** Guh Wire now carries **vadskracht (chonk power)** and nothing else: redstone into the wire does nothing any more. A Guh Wheel with a guh running in it makes 10 chonk power (15 with a happy guh), a Guh Oven uses 5. Everything on one stretch of wire is one setup, and when a setup asks for more than its sources make, **the whole setup stands still** until you add a source or take a machine off. Look at any wheel, wire or machine to read how your setup is doing ("This setup uses 10/15 chonk power"). An oven or wire that was fed by redstone stands still until it has a real source. Guh Wire still gives a redstone signal while its setup runs, so a Guh Wheel that drives redstone keeps working.

### The Guh Path (Het Guhpad)

- **The big stories open the worlds**: first the Guhmension, then the Guhbarbecuether, then the Guh End (the two locks above). Seven stories count: the five of the Guhmension, The Lord of the Nibble Ring and Super Guhrio. The Carpenter Guh, the Grill Guh, the buildings and Guh Technology are there for the fun of it.
- **A path map in the Guhdex.** The Tales tab starts with the whole Guh Path: a check mark where you are done, a lock where you may not go yet, and what a stop still asks when you point at it. Below it the stories are sorted per world and can be folded open and shut. Big stories carry a little gold star.
- **Mijn verhaal (My Story) on the Super Compass.** The first choice of every tab. It points to the next step of the story you follow, or else to the nearest big story you have not done yet (to the portal when that is in another world).
- **Quest book: a second chapter group, The Guh Path**, at the bottom of the sidebar: Tales of the Guhmension, Tales of the Guhbarbecuether, Tales of the Guh End and The Real Guh End. Each starts with a lock quest that ticks off the stories you have. The story quests moved there from their old chapters; your progress is kept.
- **Het echte Guheinde (The Real Guh End)** is a chapter full of question marks with one counter, "Stories followed". Nobody knows what lies there yet.

### Sniff Island (Het Snuffeleiland)

- **A new story in the Guhmension**, the fifth big one. It starts at a **Steigerhuisje (Dock Cottage)**: a white cottage with a pier at a Deep Guh Sea (Super Compass, Tales tab, or My Story). Your little brother or sister is ill, only a healing flower can help, and Papa has been looking for it for weeks. You sail after him, wash ashore on an island... and wake up as a dog.
- **You are a dog there.** Choose your breed (Shiba, Jack Russell, Dachshund, Corgi, Golden Retriever or Pug, each in three coats), a name and a buddy. Other players see your dog with your name above it. You can sit, wag and bark, and above all **sniff**: hold the sniff key and a scent meter swings harder the closer you get; its color says what you smell. On the spot you dig. Every scent goes into your sniff book.
- **Sniffville and the first sniffing series** (about 30 to 45 minutes): lessons at the sniff school, villagers who have mislaid something, a little tree that grows with every good deed, and an exam without a clock in which you cannot fail. You finish as a **Snuffelpup (Sniff Pup), rank 1 of 5**. The other ranks and the rest of the island come in a later update.
- **Your things are safe.** On the island your own inventory waits for you exactly as it was, and you have it back in the same place when you go home, also after logging out or a server restart. You cannot build or break there and nothing can hurt you.
- **There and back.** The captain at a Dock Cottage sails you over as often as you like. At the end of the series you get the **Guhstation**, a little game console that takes you back to where you last stood on the island. The Memory Card in your hotbar ("Save and go home") or the island's captain brings you home, exactly to where you left. There is no music on the island, only its own sounds.

### The Lord of the Nibble Ring (In de ban van de Knabbelring)

- **The big story of the Guhbarbecuether, in six chapters.** A ring-shaped nibble that makes everyone greedy has to go to Mount Fry. Guhdalf starts it in the Guhmension once you have followed the five stories there and the Grill Guh's barbecue burns again; from chapter 2 on it plays in the Guhbarbecuether, with a real trek between the chapters and rest stops on the way.
- **Easy to follow.** A Journey Map in the Guhdex shows the chapters with "You are here" and "What to do now", an objective line stays on your screen (you can switch it off in the Guhdex), and the Super Compass and Sam-guh always point to the next goal. Sam-guh walks with you the whole way.
- **Real camera scenes** at the big moments, and a story card with a drawn map before each chapter. During a scene you cannot be pushed and nothing can happen to you. Every scene can be watched again from the Guhdex.
- **No spoilers.** The place of a later chapter is hidden behind **Guhdalf's Veil**, a wall of smoke that gently sends you back until your own story gets there; it is not on the Super Compass until then either. The story places are protected against breaking and building.
- **Nobody gets hurt.** Whatever is on the road only shoves you back to your last rest fire. Sneaking, puzzles and a climb make it the hardest questline so far, but failing never costs anything.
- **Afterwards** the places stay open with new chats, you may walk along with a friend who is still on the way, and there are outfits, a title, a statuette and two companions to earn.
- **Where does it start?** In newly generated terrain the big Barbecue Pit with the Grill Guh is the middle of a **Knabbelgouw (Nibble Shire)**. At a big Barbecue Pit that already exists, Guhdalf pitches his camp next to it.
- **Eight small winks**: here and there somebody from an older story walks through the picture.

### Super Guhrio

- **Het Kasteel van de Grote Nether-Mika (Big Nether Mika's Castle)**, in a sauce sea of the Guhbarbecuether: one castle within reach of the middle of the world and only a rare extra one far away. It is in the Super Compass.
- **Six levels played in side view**: A and D to walk, space to jump, S to duck or go down a pipe, W through a door, sprint to run. Question blocks, pipes, moving platforms, a flagpole at the end of every level, and a duel at the very end.
- **No lives.** A fall or a bump puts you back at your last flag. Coins and progress are per player, and several players can be in a level at once.
- **To collect**: three big chonk coins per level (the Guhdex shows which ones you have), secrets and bonus rooms, your own best time per level and for the whole castle next to the server record, and level coins to spend in Pad-guh's shop on outfits and building blocks (a question block, a flagpole and a green pipe that really takes you to another pipe nearby).
- **Guhshi**: you find his egg on the way, ride him in the later levels, and afterwards he can be yours, once per player.

### The Guhbarbecuether's buildings

- **Thirteen buildings, each with somebody who has a short questline for every player and a modest reward**: the **Fossil Dig** (Archaeologist Guh), the **Salt Crystal Mine** (Mineworker Guh), the **Smoke Guh Lighthouse** (Lighthouse Keeper Guh), the **Pepper Garden** (Pepper Grower Guh), the **Grill Campground** (Camp Boss Guh), the **Nether Mika Barter Market** (Market Master Mika), the **Mika Apartments** (Granny Mika), the **Mika Stable** (Stable Hand Guh), the **Mika Bridge Palace** (Toll Keeper Mika), the **Sauce Strider Stable** (Caretaker Guh), the **Old Guh Wheel Power Plant** (Inventor Guh), and two you already know: the **Skewer Keep** now has a Guard Guh and the **Mika Grill Palace** a Plushie Maker Guh. Those two also turn up at keeps and palaces that already stand in your world.
- **Every new building is in the Super Compass** (Barbecue tab) and stands at least once within reach of the middle of the world, in terrain nobody has explored yet. The new buildings are protected against breaking and building; the Skewer Keep and the Grill Palace stay as they were.
- **New creatures**: the **Sausloper (Sauce Strider)**, a long-legged mount that walks on the frying sauce; the bouncing **Sausblubje (Sauce Blubby)**; the **Worstzwijntje (Sausage Piglet)**; and the **Bezorgguhtje (Delivery Guhling)** on its scooter. All sweet.
- **New things from the questlines**: salt crystal (the key to the second tier of Guh Technology), pepper plants and two new Guh Potions, plushie blocks, a bridge building set, a fossil statuette, tents and a big campfire, and several outfits.
- **Six new Guhdex pages** (Sauce Blubby, Sauce Strider, Sausage Piglet, Delivery Guhling, Guhshi and Sam-guh) count for a complete Guhdex. If you already had the title for a full Guhdex, you keep it.

### Guh Technology (Guh-technologie)

- **Guhs make chonk power, guh machines use it.** Sources: the Guh Wheel, the **Knuffelgenerator (Cuddle Generator)** (a big pink cushion your guhs come and lie on), the **Disco-dynamo (Disco Dynamo)** (a dance floor with a turntable), the Blub Stove and the Glowstar Core, plus the **Knabbelbatterij (Nibble Battery)** to store some. There is a maximum per kind of source in one setup; an extra one says "Doesn't count" when you look at it.
- **Every machine has a snoot** that shows how it is doing: asleep without chonk power, happy at work, surprised when it is full.
- **Knabbelbuizen (Nibble Tubes)**: see-through tubes in which you watch your items roll, with a Direction Piece and a Filter Piece. They connect to chests, machines and the Bank Guh.
- **Machines**: the Slurper (picks up loose items), the Harvester, the Nibbler (breaks the block in front of it), the Placer, the **Knutselmachine (Tinker Machine)** for auto-crafting with a Blueprint from the Drawing Table, the **Plantagebak (Plantation Box)** that grows any sapling into a tree within a minute, the Chonk Mill, and an Auto Brewer and Auto Fryer. Machines respect protected buildings and other players' Guh House areas.
- **Sauce on tap**: a Sauce Pump on a sauce source, Sauce Hoses, a Sauce Vat with a tap, and the Grill Coal Press.
- **The Bezorgguhtje (Delivery Guhling)** lives in a Scooter Station and rides between Stop Posts to pick up and drop off, within about 96 blocks.
- **Sensors**: the Stock Meter, the Sniff Sensor, the Guh Clock and the Guh Counter.
- **Four tiers.** The first can be made right away (Guh Wheel, Guh Wire, Guh Oven, Cuddle Generator, Disco Dynamo). The second needs **salt crystal** from the Guhbarbecuether; the third the recipe cards of the Inventor Guh in the Old Guh Wheel Power Plant, who teaches it all in his practice hall; the fourth comes after the Burnt Mika, with the Glowstar Core and **De Grote Knabbelmachine (The Great Nibble Machine)** as the big project at the end. So everything from the second tier on lies behind the grill portal.
- **A quest book chapter of its own, Guh Technology**, built from projects ("Never Bake Yourself Again", "Everything into the Bank by Itself", "Sauce on Tap", "A Factory That Keeps Going"): after every quest or two something works in your own world.
- **New chores for the residents of a Guh House**: refill and empty guh machines (off until you switch it on, and a machine only gets what you have shown it once), plant and chop in Plantation Boxes, and harvest more crops (pumpkin, melon, sugar cane, cocoa, peppers and sprouts).

### The Bank Guh

- **The Hapluikje (Nom Hatch).** Link it to one of your Bank Guhs with a Bank Key, and everything that goes in (by hand, hopper, tube, chore guh or Delivery Guhling) lands in that bank, however far away it stands, even in another dimension. It needs chonk power and only takes things in. When the bank is full for that kind, the hatch refuses and keeps the items.
- **Putting in always works, taking out only through a Filter Piece.** Hoppers and Nibble Tubes can put items into a Bank Guh, up to its limit. Nothing comes out through a hopper, a plain tube or a Stop Post. Only a Nibble Tube with a **Filter Piece** takes items out, and only from a bank with the Bottomless Nibble Belly: the filter's list says what to take, and "leave at least" how much must stay.
- **Nothing gets lost at the limit.** The bank screen, deposit-all, the crafting grid, JEI's "+" and the chores of a Guh House all leave with you (or in the chest) what no longer fits.

### Scenes for the older stories

- **Six older stories each got one short camera scene** (15 to 25 seconds) at their biggest moment: Baltoguh and Nomguh, Guhtwo and Clone Island, Ohana on Guhwai'i, the Cloud Chapel, the Grill Guh and the Carpenter Guh. You see it once, at that moment, and can watch it again from the Guhdex. Were you already past that moment? Then you do not have to redo anything: the scene is simply ready to watch in your Guhdex.

### Three new biomes in the Guhmension

- **Far out, in terrain nobody has visited yet**, lie the **Bloesemmeertje (Blossom Lake)**, the **Klaterdal (Babbledale)** and the **Wolkenweide (Cloud Meadow)**. No Mika spawns in any of them.
- **Blossom Lake**: a calm lake with islands, guh blossom trees on the shore and pink petals on the water. Koi in five colors (take one home in a bucket of water), frogguhs on lily pads and the **Bloesemguh (Blossom Guh)**. At the **Boathouse** the Fisher Guh lends you his rowboat and teaches you the lake in four little lessons; on a rare **Picnic Island** guhs celebrate hanami.
- **Babbledale**: a terraced valley full of brooks and waterfalls, with red and orange maples, guh bamboo and bonsai, and the **Tanukiguh (Tanuki Guh)**. To find: pink torii gates with guh ears, a tea house by a tall waterfall, an arched bridge, stone guh lanterns, a zen corner and stepping stones.
- **Het weebhuisje (The Weeb House)**, sometimes one in a Babbledale. **Evivads and Nielsvads (Evichonk and Nielschonk)** live there. Wave them off when they leave for Japan by balloon, and when they are back everyone who waved gets a present, as often as you like: the Japan Collection of twelve decorations, food for you and your guhs, and four outfits. The house cannot be broken.
- **The Cloud Meadow**: a pale meadow under stacks of floating islets and clouds. A cloud lift takes you up, a cloud stream back down, and a fall there never hurts. **Wolkenschaapjes (Cloud Lambs)** give cloud fluff and wild Cloud Guhs live there. To find: the **Cloud Shepherd's Hut** (four lessons from fluff to cloud blocks), the **Balloon Harbor**, the **Observatory Ruin**, the very rare **Rainbow Bridge**, the **Cloud Castle** (sneak past the sleeping Giant Guh; if he wakes up he only sneezes you outside) and the **Lightning Forge**.
- **New block sets to build with**: Pink Lacquerwood, Smooth Snugglestone, Guh Roof Tiles with a Roof Curl, Shoji Sliding Panels, Tatami Mats, Stone Guh Lanterns, Raked Sand, Potted Bonsai, Babble Moss, Lake Tiles, Cloud Blocks, Thunderclouds, Rainbow Blocks and cloud furniture.
- **The Super Compass has a tab Biomes**: a row per dimension with all its biomes. Pick one and the compass points to the nearest spot and says about how far it is; biomes you have visited get a check mark. The new buildings are on the tabs Cozy and Wonders.
- **Also**: fifty new quests in the chapter The Guhmension, four titles (Weeb, Head in the Clouds, Bless You!, Koi Whisperer), four new destinations at the Travel Agency (twenty in all), and four bonus pages in the Guhdex (Blossom Guh, Tanuki Guh, Koi, Cloud Lamb) that are not needed for a complete Guhdex.
- **On a world that exists already** the three biomes only appear in chunks that were not generated yet.

### Smaller things, and for servers

- **Quest book**: more than 1,100 quests in two chapter groups, with the new chapter Guh Technology in the group Guhs and the big stories in The Guh Path. Packs get the new chapters by themselves; chapters a pack changed are left alone.
- **Everything is in the Guhdex, the quest book and the wiki, in Dutch and English.** One line is the same in both languages on purpose. You will know it when you hear it.
- **Servers**: no world reset and no new start-up flags. The first start with this version takes longer: the mod looks for a place in unexplored terrain for every new building and story place (a couple of minutes on a big world; let it finish). On a world that has been explored far and wide the new buildings stand further out; the Super Compass finds them.
- **For admins**: `/guhs bouwcheck gegarandeerd <dimension>` lists where every guaranteed building landed, `/guhs ringh1 zetkamp` puts Guhdalf's camp at a big Barbecue Pit where you stand (for a pit where players built on every free spot), and `/guhs guhpad gedaan <player> <story|alles>` marks a big story as followed for the Guh Path. A live map should not show the places listed in `data/guhs/kaart/verborgen.json` of the jar: they are the story's surprises.

## 1.3.2 — Minecraft 26.1.2

One new thing: you can go inside your Guh Houses. Same requirements as 1.3.1 and no worldgen changes. The rooms are in a new hidden dimension that the game adds by itself: players do not have to do anything, and existing worlds and servers keep everything (no world reset). Every Guh House that already stands gets its room the first time somebody goes in.

- **New: go inside a Guhhuisje (Guh House).** The house screen has a new button, **Naar binnen (Go inside)**, for the owner and for visitors. Ding-dong, a short fade, and you stand on the doormat of a snug little room on guh scale: the ceiling is low, the beds are tiny and you are suddenly very big. The door inside brings you back to just in front of the house. Small, medium and large houses each have their own room with three, five or eight beds.
- **Everybody has a bed.** Each resident has its own little bed with a name sign, its favourite thing on the bedside table (a favourite you have discovered; a kaasknabbel until then) and a hook for its clothes. At night the residents lie asleep in their beds, softly snoring. Is somebody away? Then the bed is empty and a little note says where your guh is: playing outside, doing a chore (and which one), on holiday, along with you, at the Guhkantoor, in the Guhkamer or on the Guh-parkour. The beds follow when residents move in or out.
- **Somebody is home by day now and then.** Babies take a midday nap in the house and stay in when it rains; of the grown-up residents one in six takes the nap and one in four shelters from the rain (a different few every day). They never drop a chore for it and come out again afterwards.
- **For the owner:** tuck a sleeping guh in (the blanket goes up, a heart, and it sleeps on; once per guh per night), pet it softly, click a bed or name sign to open that guh's dagboekje (Diary) with its hearts and favourites, and read the prikbord (notice board) to see who does which chore. The hearts go to your real guh, also when it is far away at that moment. Visitors may walk around and look; the rest is for the owner.
- **Sleep among your guhs.** The pink logeerbedje (guest bed) is for you. Sleeping in it counts as sleeping in the world the house stands in: the night is skipped with the usual sleeping rule there, the phantom timer is reset, and your spawn point does not change.
- **Safe, as always.** Nothing can be broken, placed, hurt or lost in a room, you do not get hungry there, and if you ever end up outside the room you are put back on the doormat. If the house is picked up while you are inside, you simply stand where it stood. The guhs you see inside are sleepy stand-ins: your real guhs stay exactly where they are.

## 1.3.1 — Minecraft 26.1.2

A small follow-up to the Guhpixel update. Same requirements as 1.3.0, no worldgen changes.

- **New: the Vahoege-vadsschaar (Wahoog Chonk Shears).** Shears that never break: no durability at all. Craft them like ordinary shears, but with two **Vahoege vads** (Wahoog Chonk, the raw vads, not the ingot) instead of iron ingots. They do everything shears do: shear sheep and other shearable animals, cut leaves, cobwebs, wool and vines, carve pumpkins, disarm tripwire, empty beehives and the knabbelkorf, and work in a dispenser. Like the other vads gear you keep them when you die. There is a small quest for them next to the Vadspaxel.
- **New: the Blok vahoege vads (Block of Wahoog Chonk).** A deep purple storage block: nine Vahoege-vadsstaven (Wahoog Chonk Ingots) in a 3x3 make one block, and one block gives the nine ingots back. Mine it with an iron pickaxe or better.
- **The Knabbelbaken (Nibble Beacon) now needs blocks of vahoege vads.** Its pyramid counts only Blokken vahoege vads, for all four layers (3x3, 5x5, 7x7 and 9x9 under the beacon). Blocks of kaasknabbels, the vads ore and gatenkaas no longer count. **A Knabbelbaken that stands on one of those old blocks goes out: rebuild the pyramid with blocks of vahoege vads.** The effects, the range and what each layer unlocks are unchanged.
- **The Nomguh sled trek is a little harder** (the medicine ride and the Sled Sprint against Steele-Mika). The pawsies really get cold now: stop at a fire basket at least once on the way (brake with S, it takes a few seconds), or the sled pups get slower and slower. The warmth bar, a message and a line under the crosshair tell you when. The gusts of wind are stronger and come a bit more often, with a warning arrow and a whoosh from their side: steer against them or you end up in the deep snow. Nothing can hurt you and you lose nothing, as before. Steele-Mika is a little slower on Medium and Hard to keep the race fair. Records on the Sled Sprint boards from before this version were set without the warm-up stop and will be hard to beat.
- **Guh variants are a little rarer**, so a special guh is special again. Mint, choco and snow guhs each turn up about a third less often (about 1 in 14 wild Guhmension guhs is a variant now, it was 1 in 11); the really rare ones (brontosaurus, golden, rainbow, ghost and teckel guhs) are unchanged. The biome guhs are rarer too: about a third of the wild guhs in the Guhpolder is a Pinguh (was half), about a quarter in the Kaasmoeras a Kaasmoerasguh (was 40%) and about a quarter in the Knuffeldal a Pluisguh (was 35%). The guh with the secret note now is 1 in 500 (was 1 in 200). Guhs that are already in your world do not change.
- **The Superkompas remembers where you have been.** Every place you have found now gets the green check mark and a "visited" line in its tooltip, not only the minigame buildings. Places you found before this version get their mark the next time you walk in.
- **The travel agency is easier to find in the Superkompas.** Reisbureau "De Vadsvakantie" is now also listed under Minigames, below the heading Guhpixel, next to the internet café. It stays in the Knus tab as well.
- **One Superkompas entry for the Guhwai'i story.** The crashed capsule is gone from the Verhalen tab: the story is one questline and it starts at the stilt house, so that is where the compass sends you. The capsule itself is still on its hill, and a compass that was already set to it keeps pointing there.
- **Six titles are gone:** Dakhaas (Rooftop Runner), Meest Vadsige Guh (Most Valuable Guh), Onterecht weggestemd (Wrongly Voted Out), Kussenkampioen (Pillow Champion), Speurguh (Sleuth Guh) and Taakjesguh (Task Guh). The `[MVG++]` rank, the parkour reward and the Among Guhs numbers on your stats board are unchanged. If you were wearing one of these titles you now show no title; pick another one in the Guhdex.

## 1.3.0 — the Guhpixel update — Minecraft 26.1.2

A big update. New structures (the Guh internet café and the travel agency) only appear in chunks that were not generated yet.

- **Guhpixel**, a minigame-server parody in its own dimension. Find the **Guh internet café "De Trage Verbinding"** in the Guhmension (it is in the Superkompas) and walk through the giant monitor. After that `/lobby`, `/hub` and `/l` work, and you can craft a **Guhpixel-poort** for home with the Netwerkkabeltje the lobby greeter gives you. In Guhpixel nothing can hurt you, nothing can be broken, and you can never lose an item: during a game your inventory is put away and comes back exactly as it was.
- **The lobby**: a floating plaza with game stalls, ranks (`[GUH]` to `[MVG++]`), guhs that "chat", a parkour over the roofs with a personal best and a world top 3, ten hidden golden knabbels, personal stats boards and the shop of the Verkoper-guh.
- **Six joke games**, each a short questline with a punchline, 100 Guhpixel-muntjes and a keepsake the first time: **Skyblok**, **Bedwars**, **Vadsnite**, the **Guhmon battle**, **Boer zoekt Guh** and the **Among Guhs practice round**.
- **Among Guhs**, the real game: 10 to 15 minutes on the ship De Vadsvaarder, alone with guh crew mates or with friends from the queue. Eight task mini-games, a Mika (or two on Lastig) who pushes guhs asleep, vents, three sabotages, meetings with statements and votes, droomguhs, a logbook and titles. Other players' name tags are hidden behind the ship's walls during a round. Rounds pay muntjes with a daily cap.
- **For home, from the shop**: the **Guhkade** (arcade cabinets with Flappy Guh and Mika-Pong, a top 5 with names on the cabinet, and your guhs come to play), the **Guhkantoor** (a time clock and desks where guhs "work", payslips and quarterly reports) and the **Guhbioscoop** (projector, a screen up to 7x4, seats, popcorn; nine films to unlock).
- **Reisbureau "De Vadsvakantie"**: a second new structure with its own short questline. Send one guh at a time on a trip of 1, 2, 8 or 24 real hours (16 destinations, 4 on offer every day) and collect it at any Reisbalie with a postcard and a souvenir. A guh on holiday is stored safely and can never be lost.
- **Guh-parkour**: Startpaaltje, Finishpaaltje, obstacles (hurdle, springboard, crawl tunnel, slalom posts, seesaw, balance beam, knabbel table) and a scoreboard. Click toys and obstacles into a route and up to four of your guhs run laps.
- **Guhmensie quest book**: the section "De biomen" now has all 19 biomes of the Guhmension (Bleekwoud, Gatenkaasgrotten, Kaasmoeras, Vadswoud, Diepe Guhzee, Knuffeldal, Guhpolder, Sneeuwguhtoendra and Guhwai'i were missing). Progress on the existing quests is kept.
- Everything is in the Guhdex (new tab **Guhpixel**), the FTB quest book (new chapter **Guhpixel**) and the wiki, in Dutch and English.

## 1.2.11 — Minecraft 26.1.2

A small change. Same requirements as 1.2.10, no worldgen changes.

- **Captain Cloudy (Kapitein Wolkje) now asks first.** Clicking him used to put you in the balloon straight away, and his shop was hidden behind sneak + click. Now he opens a little menu: he tells you which loop he flies today and how full your Balloon Stamp Card is, and you choose **All aboard!**, **Your shop (Balloon Coins)** or **How does it work?**. Sneak + click still opens the shop directly.

## 1.2.10 — Minecraft 26.1.2

A small addition. Same requirements as 1.2.9, no worldgen changes.

- **New Guhdex tab: My Other Chonkies (Mijn andere vadsjes).** Next to "My Guhs" there is now a list of all your other tamed critters (Squeaksqueak Mice, Poopshelly, Shelly, the little land animals, the Guhxolotl...), grouped by kind: its name and where it is right now (walking around, sitting, on your shoulder, as an item in a chest or in someone's pockets...). Hover a row for the full place with coordinates. A critter shows up once the game has seen it after this update (it is nearby and loaded, or you carry it as an item).
- **More on the tooltip of a picked-up guh**: its variant and personality, and its hearts with you (the level and how many hearts until the next one; for guhs picked up from this version on), next to the size, HP and saddle that were already there. A picked-up critter (mouse, Shelly, land animals...) now shows what it is when it has a name of its own, and its HP.

## 1.2.9 — Minecraft 26.1.2

A small fix release. Same requirements as 1.2.8, no worldgen changes.

- **Fixed: right-clicking your own tamed guh with an item only petted it.** The client treated almost every item as "a tap is a pet", so the click never reached the guh. Now every item that does something on a guh goes through: tea and cake for a guest at Mrs. Teaspoon's tea party (this made 100 cosiness impossible to reach by serving), the baby bottle and clean diaper for a baby guh, a golden dandelion on a baby guh (vanilla: it stays small), guh armor and a clothing piece you already unlocked. With anything else in your hand a tap is still a pet and holding still opens the Guh menu.
- **Tea party: there is always a guest who asks for tea** until you have poured your first cup, so the plain Nibble Tea you get from the house can always be served.
- **The Great Snug Party: where do you get the six party items?** In Mayor Chonkworth's screen, point at a task to read where to get it and how far you are. The Snug Party List (right-click) now prints the same explanation under every task you still have to do.

## 1.2.8 — Minecraft 26.1.2

A new rare biome, a wood set for the guh palm, an overview in the Guh House and a round of balance changes. Same
requirements as 1.2.7. New worldgen (the Palewood, the changed grand cheese fountain) only appears in newly generated chunks.

### The Palewood

- **New biome: the Palewood (Bleekwoud).** A rare, silent forest in the Guhmension (about 1% of the surface, in patches of roughly 1 to 14 hectares) where all the pink has drained away: pale, almost white trunks, gray-pink leaves, a thick carpet of pale moss with hanging moss, a dim gray sky and a pale haze between the trees. No music plays there and no wild guhs or critters live there.
- **Pale Guhwood**: a complete new wood set: log (with a sleepy guh face in the bark as a variant), stripped log, planks, stairs, slab, fence, fence gate, door, trapdoor, **sign**, leaves and sapling (one sapling: a small tree; four in a square: a big one). Plus Palewood Moss, Palewood Moss Carpet (bonemeal spreads it) and Hanging Palewood Moss.
- **Creaking Guh Heart.** Some trees in the Palewood have a little heart in their trunk. It sleeps by day and wakes up at night (between two pale guhwood logs), with a beating heart and soft creaks, and then calls its own **Creakguh**. Break the heart and its creature crumbles away; it drops cheese resin (the heart itself with Silk Touch). A heart you place yourself between two pale guhwood logs works too.
- **The Creakguh**: a guh made of pale wood with glowing orange eyes. It only moves when nobody is looking at it and freezes the moment you look (creak!). It is a guh, so it is friendly: when it reaches you it gives you a **wooden hug** (a few seconds of Slowness, hearts, a squeak and a creak, never any damage) and then stands still for a while. It can't be hurt while its heart stands, and it crumbles at dawn.
- **Soured Guh Heart and the Creak Mika.** About one heart in five is soured (yellow-green). It calls a **Creak Mika** instead: a wooden Mika that sneaks up the same way and shoves you (a push, no damage, NYEG!). After 8 hits (yours or your aggressive guhs') it has had enough for the night and crumbles back into its tree; a new one comes the next night.
- **Cheese resin**: hit a Creakguh or Creak Mika and cheese resin drips onto the trunk around its heart, with a trail of sparks from the creature to the heart. Nine clumps make a Block of Cheese Resin; smelt a clump into a Cheese Resin Brick; four of those make **Cheese Resin Bricks**, with stairs, slab, wall and a chiseled variant (stonecutter recipes too).
- **Guh Eyeblossom**: a little flower with a guh eye that is closed (gray) by day and opens (orange) at night, one after the other. Can be potted, gives gray or orange dye, and is harmless in suspicious stew (Slow Falling / Night Vision).
- **Two new structures, only in the Palewood** (find them with the Super Compass under Adventure, or with /locate): the **Pale Clearing** (a round clearing full of eyeblossoms, ringed by big trees, with an ancient tree holding a heart high in its trunk and a half-buried chest) and the **Woodcutter's Hut** (the abandoned cabin of the Woodcutter Guh, with his axe still in the stump and his diary on the lectern: every player gets a copy of their own by clicking the lectern).
- **Progress**: 9 new advancements, Guhdex pages for the Creakguh and the Creak Mika (bonus pages: they don't count for "collected everything"), and 12 new FTB quests in the section "The Palewood" (chapter Caves, swamp & forest). Everything can be done by every player on a server.
- Wild guhs no longer spawn inside the Palewood (it is meant to be silent).

### Guh palm wood

- **Guh palm wood set.** The guh palm of Guhwai'i is now a complete wood type: Stripped Guh Palm Log, Guh Palm Stairs, Slab, Fence, Fence Gate, Door, Trapdoor and Sign (standing and on a wall), all in the pale sandy colour of the Guh Palm Planks.
- Strip a Guh Palm Log with an axe to get a Stripped Guh Palm Log. Stripping a Guh Palm Log with Face removes the face too.
- All pieces are crafted with the usual wood recipes from Guh Palm Planks (planks also come from the stripped log), burn as furnace fuel, are mined fastest with an axe and sit next to the Guh Palm Planks in the creative tab.

### Guh House

- **Guh House: "What's Possible Here?"** The Guh House screen has a new little **?** button next to the house name. It opens an overview of what the blue chore area around that house offers right now:
  - **Chores:** every chore with a green *yes*, a yellow *later* or a red *no*, a short reason with a count ("Ripe crops: 3", "Not enough water: 1 of the 3 blocks", "Lights: 2. They go on in the evening...") and how many of your residents can do it. Hover a chore to read exactly what it needs and who can do it (guhs, squeaksqueak mice, Shelly and Poopshelly, Shuckly).
  - **Toys and More:** how many Nibble Balls, Guh Slides, Fluffy Tunnels, Guh Seesaws, Guh Swings, jukeboxes and burning campfires stand in the area (also when that's zero), with a tooltip telling what your residents do with them.
  - The overview refreshes by itself every few seconds (or press Refresh), scrolls with the mouse wheel, and Esc or Back closes only the overview. Only the owner of the house can open it.

### Balance

- **Picking chore:** residents no longer plant new flowers while picking, so flowers don't multiply any more. They still pick a little flower at every flower (which stays put) and the berries, as before.
- **The Enderguh is an endgame guh now.**
  - Enderguhs are no longer born on the Guh Peaks (or anywhere else in the Guhmension).
  - Wild Enderguhs now fly around in the Guh End, but only near players who have beaten Overlord Mika themselves: one comes by now and then, never many at once, and never during the fight.
  - Only a player who has beaten Overlord Mika can tame a wild Enderguh. For everybody else it stays shy (your cheese nibble is not used up).
  - Flying on an Enderguh (also a Wahoog Enderguh, also one you already had) only works for a rider who has beaten Overlord Mika. For everybody else it simply walks, like any big guh, and tells you so with a little hint when you get on.
  - Enderguhs you already have stay yours. Beating Overlord Mika still gives you a tamed Wahoog Enderguh the first time and an Enderguh Egg after that.
  - The Guhdex, the quests, the library book about the Guhmension and its quiz now say where the Enderguh really lives.
  - Quest book: the three Enderguh quests (Enderguh, Dragon Buddy, Chonk Flight) moved from "Guhs & Basics" to the Guh End chapter, in their own little section "Wild Enderguhs" after Overlord Mika. Progress you already made is kept.
  - "Chonk Flight" now counts when you really fly on your Enderguh (or Wahoog Enderguh), not for just getting on. If you already had it, you keep it.
- **Cheese fountains:** the grand cheese fountain's loot is a lot more modest. Its chest now only holds cheese nibbles, a few fried cheese nibbles and a little iron and gold (it used to be a full picnic chest), and the ball on top is a shiny pink ball instead of a ball of chonk ore. Only newly generated fountains change. The small cheese fountain is unchanged (it never had a chest).
- **Aggressive guhs** only attack monsters (also from other mods) and Mikas you can fight. They leave Shellies, Squeaksqueak Mice, critters and all other passive or neutral animals alone, and also the Mikas of minigames and jobs that can't be hurt anyway (the Mika Boss, Crumb Mika, Hedge Mika, Mika Snatcher and Nibble Thief). A guh never goes after another guh or somebody's pet, not even to defend itself. A target that is no longer allowed is dropped right away.
- **Bank Guh:** the crafting recipe is gone again. The Bank Guh only comes from the Hungry Guh at a guh picnic (feed him 10 fried cheese nibbles; one Bank Guh per player), so take good care of it. Its quest now has a proper place in the quest book: a little questline "The Hungry Guh & the Bank Guh" in the Guhmension chapter, right after the structures, with a new follow-up quest "Your Very Own Bank Guh" that explains what it can do. The Hungry Guh no longer tells you that you can craft another one.

## 1.2.7 — Minecraft 26.1.2

The "everyone can finish everything" update: every quest, job and minigame was checked for playing with many players
on one server, forever. Same requirements as 1.2.6. Fixes also repair worlds that already exist.

### Unique things in the world

- **Every quest can be done by everybody on a server.** A lot of things in the world were there for one player only: the
  first one to get there had them, and whoever came later could never finish the quest. That's fixed, also in worlds that
  already exist:
  - **The skinny guhs in the Nibble Cellar stay.** Feeding one used it up (40 in the whole world, and you need six). Now the
    gray guh stays in its cell for the next player, and a colorful guh hops out and runs off. Each skinny guh counts once
    per player ("you already gave this one a nibble"), and cells that were already empty get a skinny guh back when you
    walk into the cellar.
  - **The King Guh.** A tamed king left on the throne no longer keeps the next king away: a new wild King Guh comes after
    one day (it was three). Somebody else's tamed king still tells you the story of the Guh End and knights you. The
    castle's own throne can't be mined anymore, and the Royal Guh Throne has a recipe (gold, purple wool, stripped cherry
    logs). The king's outfit (crown, cape, medallion): the pieces you don't have yet are yours when you tame a King Guh or
    when he knights you, once per player.
  - **The Cloud Guh.** Islands whose Cloud Guh was tamed get a new wild one after a day, it counts the nibbles per
    player, and taming one gives you its cloud hat and cloud collar (once per player, if you didn't have them).
  - **Big Mika** comes back to his hall three days after he was beaten, and everybody within 32 blocks of the fight gets
    the credit (the quest, the advancement and the guhbelly upgrade), not just whoever landed the last hit.
  - **The Hungry Guh** at the picnic no longer disappears: it gives every player one Bank Guh. A second Bank Guh can be
    crafted (a chest with fried cheese nibbles all around it).
  - **The Lost Guh Cake.** Lost the cake after finding it? Walk into a Guh Picnic again and the picnic guhs have another
    one for you.
  - **The portal to the Guh End** counts for everybody who is there when it opens, and for everybody who goes through it
    later (it used to count only for whoever put in the last eye).
  - **The Baltoguh Statuette quest** (put your statuette somewhere nice) could never be completed. Placing the statuette
    (or clicking one that already stands) now does it.
  - **The sunken guh ship** and the **nibble raft** count for everybody who opens the chest or barrel, also when somebody
    else already took the loot.
  - **The Pink Guh Cookie recipe.** Everybody who helps win a Cheese Nibble Nest and doesn't know the recipe yet gets
    their own copy (it was one per nest, ever).
  - **The Pantry Mika's diary.** Click the lectern in the Silent Pantry and you get your own copy, once per player.
  - **Sled parts and Guh Wings.** The Sled Runner and the Guh Jingle Bell were chest loot only and the Guh Wings one pair per
    grease ship: all three have a recipe now (the wings need cheese rind from the Guh End).
  - **Squeaksqueak mice, fluffhogs, guh bunnies and fluff squirrels** get a gentle top-up around players, like the
    birds: when none are around, a new wild one may turn up (they come and go until somebody tames them).
- **Overlord Mika.** Whoever fought along but died or logged off just before the last hit still gets the reward, as soon
  as they are back. And a called-back fight that everybody walked away from ends by itself after 20 minutes, so the
  closed portal back no longer traps the next visitor.
- **Small multiplayer fixes.** The story's Baltoguh is no longer invisible for everybody while one player is out on the
  sled trek; Grandpa Guh only shushes the players listening to *his* story; somebody else's dropped loaner pickaxe no
  longer keeps the Miner Guh from lending you one.

### Snuggledale and the jobs

<!-- fix127b: changelog bullets for 1.2.7 (English, player-facing). The main session merges these into CHANGELOG.md. -->

- **A lost Party Cake can be baked again.** Whoever lost the Party Cake (or another party item) after making it was stuck
  on the Cozyfest forever: Baker Crusty refused to bake a second one. Now the party customer comes back whenever your
  cake is asked for and not in your pockets, and Mayor Chonkworth simply asks for a lost party item again ("make a new
  one, or go fetch it"). The Party Cake can no longer be eaten by accident: not on the party buffet, not at a tea party
  and not by a Crumb Mika.
- **The residents of the Snuggledale town belong to everyone.** Fluffy, Chubbs and the other residents can no longer be
  tamed (not with nibbles, not during a Cheese Shower, not with a Golden Cheese Nibble), hurt or put on a lead, so every player
  can make friends with all of them. A town that already lost a resident gets a new one at its house; a resident somebody
  tamed earlier stays that player's guh.
- **Farmer Haybale's chores work for everyone on the same day.** Petting, brushing and feeding count once per animal *per
  player*, also when somebody else (or the feeding trough) already cared for that animal today, and filling the Guh
  Feeding Trough counts even when it is already full.
- **Inspector Wahoogsby's case is yours alone.** Only the detective of the running case can pick up its sack of nibbles
  (a player still stuck on an old case could take it and leave the real detective stranded), and if your sack is gone the
  Inspector lays a fresh trail when you talk to him.
- **Bob the Guhbuilder's Roof Tiles can be laid in survival.** The town's protection stopped the Roof Tiles from being
  used at all on Bob's roof; they fit on his ghost tiles again.
- **The Guh Watering Can works on the Guh Farm and in the town.** Watering plants inside a protected place was undone at
  once in survival (the water was used up, the plants stayed dry). The same goes for building a Snowman Guh there.
- **A bucket of water on the Guh Washtub works in the Snuggle Pool.** The pool's protection cancelled the click, so guhs
  could only be rinsed with an empty hand.
- **Grandpa Guh counts as a Snuggle Friend.** The collection was stuck at 8 of 9 for everyone; talk to him (again) and he
  is ticked off.
- **Mayor Chonkworth tells you when the Cozyfest has to wait.** If you were in another event (a Cheese Shower, a Chonk Parade)
  with everything handed in, he said nothing and no party started; now he asks you to come back after.
- **Smaller fixes for playing together.** Handing in a ready-made Party Bouquet completes its "made" quest too; the
  "friends" and "besties" quests of two guhs go to both owners and are caught up when you log in; plants growing from a
  guh song and guhs dancing at a jukebox count for everyone nearby (and the guh's owner), not only the nearest player.

### Minigames

- **The Guh Fair keeps its sleds.** A rider who logged out on the roller coaster took the station's sled along (a sled is
  saved with its only rider), and with two sleds per fair the coaster was soon empty for everyone else. Riders now get off
  first when they leave the game. A fair that already lost its sleds gets new ones at the station (the Fair Guh looks after
  that), and a station sled left somewhere along the track rides home by itself and parks at the station.
- **The Guh Fair can't be broken any more**, like the other minigame buildings: no breaking, building or blowing up the
  coaster in survival. Putting your own sled on the rails and riding are still fine. A station piece that lost its finish
  line gets it back.
- **No more waking up inside a hedge of the Guh Maze.** Whoever logged out between the hedges could come back in the
  middle of the next player's maze, stuck in a hedge that can't be broken. When your game stops you are put on the square,
  and anyone who does end up inside a maze hedge is put on the square within a couple of seconds.
- **"Faster Than the Legend" can be earned by everyone, forever.** The quest needed you to beat the world's live track
  record, so the record holder (who never sees a golden ghost), the first racer on an empty board and everyone after a
  very sharp record were locked out. A gold-medal time on any track of the Guh Circuit now counts as the legend's time;
  beating the golden ghost itself still counts too.
- **Shops serve everyone at once.** Every guh character's shop used to help one customer at a time, with no time limit: one
  player with the trading screen open kept the shop shut for the whole server. Now any number of players can trade with
  the same character at the same time. (The Ice Cream Guh still serves one customer at a time, but someone who buys
  nothing for a minute has to let the next one have a go.)
- **The Guh Circuit: one racer per track.** A race on one track no longer keeps the other two busy; Coach Wahoog-Vroom's
  screen shows per track who is racing. On every race track, a race ends after a minute and a half without passing a
  ring, so an idle racer doesn't hold the track.
- **Mini golf, when somebody is waiting**: once another player has asked for the course, the golfer has to keep going (a
  minute without anything happening, or a round of more than fifteen minutes, ends the round) and is told so. Alone,
  a round is as relaxed as before.
- **Hide-and-Guh**: a game ends after half an hour at most, a seeker who stands still for three minutes drops out, and when
  you pick a level while another one is already running you are told which level you joined. The Guhfish contest tells
  joiners its level too.
- **Hula**: a dancer who was teleported away no longer stays "dancing" (unhurtable, and refused by every other game).
  **Surfing**: changing dimension mid-ride no longer drops you at the beach's coordinates in the other dimension.
- **Egg-and-spoon race**: your speed is now averaged over a few ticks, so a calmly walking player on a busy connection no
  longer keeps dropping the egg.
- **Your own guh in the race kart is safe**: it hops off the moment you leave the kart for whatever reason (it could be
  lost when the race guh disappeared with it still on the back seat).
- Small things: lost skates or a lost stamp card come back during the Eleven Guhtowns Tour (and with full pockets they
  wait for a free slot instead of landing on the ground); the one-time Eleven Guhtowns Cross and the fair's first-lap
  prize bag wait until they fit in your pockets; the food fest no longer sends you away with full pockets (what's in your
  hand is kept safe, like at Whack-a-Mika); a lost Whack-a-Mika mallet comes back, and you can't hit others while playing
  it; with the golf club in your hand you can still pet your own guh.

### Other fixes

- **Guhs pick every kind of flower.** The *Picking* chore of a Guh House only knew cheese flowers and pink guh flowers. Now
  a resident picks a bloom at any flower in its area (vanilla ones, tall ones and ours; the flower stays), and what it
  brings home is a flower of a random kind: all of them, the pink guh flower twice as often as the others. (No wither
  roses.)
- **Found while checking a real world:** two Guh Fair sleds riding home at the same time no longer park inside each
  other, and a nibble raft that a cheese pool took a bite out of is still recognised.
- **The pharmacy job with more players.** Snotje is one shared little guh: when one player gave him the kaasmelkdrankje, a
  second player who was busy with the same job heard "he's better already" and was stuck. Now everyone who is on the job
  can give their drankje, and Snotje sniffles again when the next helper talks to the doctor.
- **A guh moved out of its Guh House at night is no longer stuck.** Using "Move Out" on a guh that was asleep inside left
  it invisible and floating, "asleep" in a house it no longer had (so "Call to me" refused it). It comes out properly now,
  and guhs that are already stuck that way free themselves.

## 1.2.6 — Minecraft 26.1.2

- **My Guhs shows where each guh is.** The list in the Guhdex now says where every guh is (its Guh House, wandering, in a
  chest, with you...) instead of its personality; hover a row for the exact spot. The personality is still on the guh's
  own page.
- **New: titles you can pick.** The Guhdex has a new tab, **Titles**: every title in the game, with the ones you've earned
  ready to pick and the others greyed out with a little lock and a hint on how to earn them. Pick one title (click it
  again, or "No title", to show none) and it shows after your name in the player list, **above your head** and **in
  chat**. Until you pick, you keep showing what you had (Hero of Nomguh, or else Snuggle Mayor), and only one title shows
  at a time, no more two titles in a row.
- **Six new titles** next to Hero of Nomguh and Snuggle Mayor: **Friend of Guhtwo** (Clone Island), **Ohana Guh**
  (Guhwai'i), **Cloud Friend** (the Snuggleheart in the Cloud Chapel), **House Builder** (the Carpenter Guh),
  **Over-Chonker** (defeat Overlord Mika) and **Guh Expert** (a full Guhdex). Whoever already did those gets the title
  right away; a newly earned title is announced in chat.

- **The job guhs react to a right-click again.** Since the move to Minecraft 26.1 the little guh in the tree (Fire Chief
  Splashguh's job) and Snotje (the pharmacy's job) ignored every right-click, so those two jobs couldn't be finished. Fixed.
  The little guh in the tree now also says what's in the way (fires still burning, or no job running).
- **No more raw names.** Guhs that a building names itself (Snotje, the Beauty jury, the nurse in Nomguh...) showed text like
  `{"translate": "entity.guhs.beroepen_snotje"}` above their heads; they have their real names again, also in existing worlds.

## 1.2.5 — Minecraft 26.1.2

- **JEI's "+" works in the Bank Guh.** With JEI installed, the "+" on a crafting recipe fills the Bank Guh's crafting grid:
  items come from the Bank Guh first and from your inventory second (shift-click: as many as fit). Missing items are
  shown in red, like at a crafting table.
- **New: the Guh Oven (Guhoven).** A pink furnace with a guh face that needs no fuel: it bakes on guh power. Put it next
  to a running Guh Wheel (any of its blocks) or next to powered Guh Wire, and it smelts like a furnace (same recipes and
  speed, XP, hoppers, comparator). Plain redstone does nothing. Its screen shows a little guh wheel instead of the fuel
  slot. Recipe: 8 cobblestone (or blackstone / cobbled deepslate) around 1 Kaas Knabbel. New FTB quest next to the Guh
  Wheel.
- **The Wild Guh Shoo-Sign also keeps Brococoliefs out.** A Brococolief with a secret note no longer walks up to a player
  inside the area, and one that wanders in poofs away.
- **Rare-find messages can be switched off per Guh House.** The new "!" button next to "Rename" in a Guh House's screen
  turns the chat messages off (and on) when its residents find something rare (marshmallow nibbles, guh crystals...).
  The diary still writes it down.
- **Every roof spot of a new building site can be reached from outside.** On building sites in newly generated
  Knuffeldal towns, no ghost tile of the Timmerguh's dome lies hidden under the top any more: each one shows at least
  one side to the open air, so you can lay it from the scaffolding or the roof. Building sites that already exist stay
  as they are (the Timmerguh still taps in the last 2 spots himself).
- **Getting on a saddled guh is a pet too.** Tapping your saddled guh to ride it now also gives the petting moment
  (the little squish, hearts, the happy sound and a heart on its meter), and you get on just like before.
- **New: "Call to me" in the Guhdex.** On a tamed guh's page in My Guhs, the new button calls that guh over to you,
  wherever it is: far away, in an unloaded chunk or in another dimension (it is loaded first, then hops over with a poof,
  hearts and a happy guh sound). It lands about 2 blocks from you on safe ground, stands up and follows you again. A guh
  that lived in a Guh House moves out (its place and chores are freed), a guest in the Guh Room is checked out, and a
  lead or a ride is let go (the lead goes into your pockets). "Where is ...?" then says it's right by your side. The
  button is grey for a guh that is picked up (in a chest, backpack or pockets), running in a Guh Wheel or up in the
  clouds. Only the owner can call a guh.

## 1.2.4 — Minecraft 26.1.2

- **The Timmerguh finishes the last bits himself.** With 2 or fewer roof spots left, talk to the Timmerguh: those spots
  are tricky to reach, so he taps them in himself and the roof is done. Works for existing building sites too.

## 1.2.3 — Minecraft 26.1.2

- **The Timmerguh's roof can always be finished.** A few ghost tiles of the dome lie right under its top and could only be
  clicked from inside. Now a roof fluff on the roof right next to an open spot lays that spot, and when you talk to the
  Timmerguh while the roof isn't done, little sparkles show where the open spots are.

## 1.2.2 — Minecraft 26.1.2

- **Moving in cheese sauce, for real this time.** 1.2.1 added the movement but in a place Minecraft 26.1 never calls, so
  you were still stuck in kaas saus, stomach acid and the Barbecuether's frying sauce. Now you wade through them slowly,
  like lava (a new test walks a pig through all three).

## 1.2.1 — Minecraft 26.1.2

Small fixes. Same requirements as 1.2.0.

- **Moving in cheese sauce.** You couldn't move at all in kaas saus (cheese sauce) or stomach acid. Now you wade and
  swim through it, slowly, like through lava.
- **Bedrock floor in the Guhmension.** The bottom layer is bedrock instead of netherrack (for land you haven't visited
  yet; existing chunks keep their floor).
- **Tamed guhs are safe.** You can't hurt someone else's tamed guh any more (also not with arrows), and a tamed guh never
  hurts a player.
- **Travel Guhs in buildings stay put.** A Travel Guh that came with a building can't be picked up any more (you couldn't
  put it down in a building again either).

## 1.2.0 — Minecraft 26.1.2

Guhs speaks English! Until now every text in the mod was Dutch, also with Minecraft set to English. Now the whole mod
is in English and in Dutch. Same requirements as 1.1.3 (Minecraft 26.1.2, NeoForge 26.1.2.71+, GeckoLib 5.5.2+,
Java 25).

### A full English translation

- **Everything in English:** item and block names, tooltips, menus, the Guhdex, dialogues and answers, chat messages,
  advancements, the guh menu, the Super Compass, minigame scoreboards, the stories and the books.
- **The guh way, in English.** The guh words have English twins (*vadsig* is *chonky*, *njeg* is *nyeg*, *vahoeg* is
  *wahoog*), the puns are English puns, and the places and characters have English names: Knuffeldal is
  **Snuggledale**, the Guhmaag is the **Guhbelly**, the Guheinde is **the Guh End**, Opper-Mika is **Overlord Mika**,
  kaasknabbels are **cheese nibbles**. Guh, guhs, the Guhmension, Mika and the Guhdex keep their names.
- **The FTB quest book in both languages:** all 13 chapters with their 734 quests, including the chapter and section
  pictures (they have an English version).
- **Signs and books in the buildings** (the Eleven Guhtowns Tour, the golf course, the Guhfish Pond, Guhwai'i, the Mika
  Camp...) are shown in the language of each player, also on a server.

### The language switch

- **Auto** (the default) follows your Minecraft language: Dutch when Minecraft is set to Dutch (`nl_nl`), English
  for every other language.
- **The first time you join** a world or a server after installing, a small screen asks *"Welke taal wil je voor
  Guhs? / Which language for Guhs?"* (in both languages): **Nederlands**, **English** or **Automatisch / Automatic**
  (follows Minecraft). It asks once per installation (`languageChosen` in `config/guhs-client.toml`).
- Change it later with the **language button under your Guhdex** (*Lang* / *Taal*: Auto, NL or EN; the Super
  Compass has one too), or with *Guhs language* in the mod's settings (*Mods* → *Guhs* → *Config*; in the file:
  `language = "AUTO"`, `"NL"` or `"EN"` in `config/guhs-client.toml`). Lost your Guhdex? You get a new one when
  you go to the Guhmension.
- The choice is per player and only on your own computer: on a server, every player reads Guhs in their own language.
  Minecraft's own texts keep following the Minecraft language.

### Good to know

- **Old saves keep their old texts.** Names and lines your world saved before 1.2.0 (band names, diary lines, guh
  house names, ...) stay as they were, in Dutch. Signs in buildings that were already generated before 1.2.0 stay
  Dutch too; buildings in new land get the two-language signs.
- **Chat stays as it was written:** messages you got before switching the language don't change. A sign you look at
  switches at once; a minigame scoreboard switches when it refreshes.
- Some English texts are longer than the Dutch ones: a Guhdex page with a long description uses a smaller font.
- The [wiki](https://guhs.nl/wiki/) uses the new English names too.

### The official server

- **Guhs no longer adds the official server to your server list.** The *Guhs Server* entry (and the
  `addOfficialServer` option in `config/guhs-client.toml`) is gone. Already have it in your list? It stays there.
- The English side of the wiki no longer covers the official server; it's on the Dutch side only.

### Petting

- **A short right-click on your own guh is now only petting.** It no longer makes your guh sit down or stand up: use
  *Sit* / *Stand Up* in the guh menu (hold right-click). A big guh with a saddle still gets ridden with a tap, and
  sneak + right-click still picks it up.
- **Every pet is a sweet moment**, also when today's petting hearts are used up (the hearts still have a daily cap):
  your guh squishes flat and wide with its eyes happily shut, wiggles, pushes its head and a paw up against your
  hand, pink hearts pop up with a happy squeak, and the action bar says *"You pet ...! ♥"*. The first three times it
  also reminds you that holding right-click opens the guh menu.

### Also new

- **Wild Guh Shoo-Sign** (*Wilde-guhweerder* in Dutch): a little pink sign with guh ears and a sleeping guh face
  ("a chonky lives here already") for your house or base. No wild guhs spawn in the area around it (8/16/24/32/48
  blocks, right-click to choose); your own guhs, babies and spawn-egg guhs are welcome, and guhs already there stay.
  *Show the Area* shows it as the same blue dome as the Guh House's chore area. Only the one who placed it changes
  or breaks it. Recipe: 5 pink wool, a cheese nibble and a stick.

### Fixes

- **The Timmerguh's roof works in survival.** Laying a roof fluff on the ghost tiles of the half-built guh house in
  Snuggledale said "the town is so cozy, nothing may change here" and put the tile back (only creative worked).
- **No more raw text keys.** The Timmerguh's little helper (Tappy, *Timmertje* in Dutch) showed
  `entity.guhs.bewoner.timmertje` above his head; 41 block tooltips (the Baltoguh statue, party garlands, the cradle,
  the Chonkiness Scanner...) showed `item.guhs.<name>.lore`; ordinary guhs in the Cloud Chapel showed
  `entity.guhs.guh.normal`. A new test checks every name, tooltip and building text.

## 1.1.3 — Minecraft 26.1.2

A fix for the FTB Quests chapters. Same requirements as 1.1.2.

### FTB Quests: nothing is locked any more

- **No quest waits for "Guh!" any more.** Before, every quest hung (through a chain of lines) behind the very first
  quest. FTB Quests did remember what you had already done, but didn't tick it off: if you claimed "Guh!" late, a whole
  Guhdex of seen guhs could stay at 0 completed. Now every quest ticks itself off as soon as you've done it, in any order,
  also when you did it before (seen guhs, tamed guhs, advancements). Only the stomach sizes in De Guhmaag still come
  after each other.
- **Existing worlds are repaired.** Quests that were stuck at "done, but not ticked off" are ticked off by themselves a
  few seconds after you join (and then every 2 minutes).
- The lines between quests are gone; the section headers still say what comes logically first ("Komt na: ...").

## 1.1.2 — Minecraft 26.1.2

A new balance of the buildings in the Guhmension, after a look at the official server (1,399 buildings in 6 x 6 km:
caves everywhere, the minigames kilometres away). Same requirements as 1.1.1. Only the Guhmension changes (the
overworld stays as it was); in an existing world the new rules apply to land you haven't visited yet.

### Guhmension

- **Every minigame near spawn.** Each minigame now has one guaranteed building **700 to 1500 blocks from 0,0**: the
  Guhcircuit, the Guhdoolhof, the golf course, the race track, the Knabbelspelen, the Mika-Mephal, the Vadsig-Eetfestijn,
  the Beauty-theater, the disco, the kermis, the Verstopguh-huis, the Guhvis-vijver, the sjoelhuisje, the Knabbelkatapult,
  the sterrenwacht, the ballonfestival and the Knuffelbad. They lie spread around spawn, each on a spot where it fits
  (the right biome, flat ground, room), and they go before the ordinary buildings. The ordinary minigame buildings are also
  more common than before (every 32 chunks instead of every 44).
- **Landmarks within reach.** One guaranteed Guhkasteel, Guhdorp, Guhbibliotheek, Kaasmijn, Hemelkapelletje and set of
  Zwevende Eilanden **1500 to 2500 blocks from spawn**; the other copies stay where they were.
- **Story places further out.** The places of the stories (Nomguh, the sleehut, Guhwai'i, the kloon-eiland, the
  Hemelkapelletje, the Vadsig-heiligdom and Mika-kamp, the Knuffeldal town, the Elf-Guhjestocht, the Guhbubbel, Piep's
  nest, the Evil Mika home, the kampeerplekjes, the Guhkasteel and the barbecueput) never lie within **600 blocks** of
  spawn any more, so they feel like a journey. Nomguh is also rarer: about one per Sneeuwguhtoendra, no second one a
  few hundred blocks away.
- **Fewer of the most common buildings.** About half as many guh caves, gatenkaas mine shafts, challenging guh caves,
  mini picnics and quartz statues.
- `/guhs bouwcheck` also reports the guaranteed buildings (how many, how far) and the story building nearest to spawn.

### Wild animals no longer pile up

- Wild animals, critters and Mikas no longer pile up in the world (the same kind of bug as the guhs in 1.1.1; on the
  official server 2,901 zeemeeuwtjes, 2,495 pluisvinkjes, 2,219 guh bees and 1,054 Mikas were loaded). The birds' top-up
  around players only counted 64 blocks and every new flock was saved with its chunk.
- A wild one that a spawner brings while you play (the natural spawner, a mob spawner block, the birds' top-up, a
  ladybird coming to your tuintje) now comes and goes: it isn't saved when its chunk unloads and it despawns when every
  player is more than 128 blocks away (fish: 64), like a vanilla monster. New ones keep coming around you.
- Everything you keep stays exactly as before: tame, named, leashed, from a bucket, bred, placed by a building, Big Mika
  and the other bosses, the muisjes in the buildings. The animals the world is made with stay too, like vanilla cows.
- The birds' top-up also waits when there are 40 birds within 128 blocks, and a tidy-up every 30 s removes far-away wild
  ones of a kind when there are too many (above 200 + 100 per player), also the ones older worlds already saved.

## 1.1.1 — Minecraft 26.1.2

A bugfix for servers. Same requirements as 1.1.0 (Minecraft 26.1.2, NeoForge 26.1.2.71+, GeckoLib 5.5.2+, Java 25).

### Fixes

- **Server freeze in the Guhmension.** Wild guhs in the Guhmension come and go (they despawn when you walk away), but
  the ones in chunks that unloaded before they despawned were saved with the chunk and piled up over time: on the
  official server there were 70,000 entities (58,000 guhs) loaded in the Guhmension, and every step a player took made
  the server walk all of them, until one tick took more than 60 seconds and the watchdog stopped the server.
  Now these wild come-and-go guhs are never written to disk (tamed, named, kept or story guhs are, as before), the
  Guhmension spawner also waits when there are 150 guhs within 128 blocks of you, and a safety net tidies away wild
  guhs far from every player when there are more than 300 (+150 per player) in the Guhmension. Worlds that already
  have too many clean themselves up.
- **Riding loops are impossible.** Nothing can ride itself or something that already rides it any more, also not by a
  forced ride from Guhs or another mod (Minecraft itself doesn't check "rides itself"). A riding loop would freeze the
  server the same way.
- **Server crash from an eekhoorntje.** A pluiseekhoorntje (tamed and following you, or wild) that has just dug a
  knabbel stash crashed the server (`NullPointerException` in its stash goal, "Ticking entity"): the goal was ticked once more after
  the stash was done. Fixed, and the same slip is guarded in the Kikkerguh's tongue, the vadsige guh's snack hunt and
  the huisje/Guhkamer chores.

## 1.1.0 — Minecraft 26.1.2

Minecraft **26.1.2** · NeoForge **26.1.2.71+** (built on 26.1.2.112) · GeckoLib **5.5.2+** · Java **25**. All in-game texts
are in Dutch. Guhs 1.1.x is the 26.1.2 line; **1.0.x stays on Minecraft 1.21.1** (NeoForge 21.1, GeckoLib 4.8+, Java 21)
for packs that stay there.

The same mod as 1.0.0 (all guhs, dimensions, minigames, stories, quests and the Guhdex), ported to Minecraft 26.1.2.
Make a backup before you open a 1.0.0 world with 1.1.0: a world that was opened in 26.1.2 can't go back to 1.21.1.

### Official server

- **The official Guhs server in your server list.** The first time the title screen opens, *Guhs Server*
  (`guhs.nl`, online 24/7) is added once to the top of the multiplayer server list. It happens only once per
  installation (a marker file in `config/` remembers it), so a server you remove never comes back, and nothing is
  added when `guhs.nl`, `play.guhs.nl` or `2.28.142.15` is already in the list. Modpack makers can turn it off
  with `addOfficialServer = false` in `config/guhs-client.toml` (also in the mod list's Config screen).
- **Wiki:** a new page *Play on the official server* (Prism Launcher step by step, rules, commands, common problems).
- **guhs.nl:** the site moves to [guhs.nl](https://guhs.nl/): a new landing page (server address, live status, live
  map, how to join) and the wiki at [guhs.nl/wiki/](https://guhs.nl/wiki/). Old wiki links are sent on to the new place.

### Updating from 1.0.0

- **Worlds:** Guhs' saved data (Bank Guh, top-3 boards, Reisguhs, nests, band, huisjes, Guheinde fight, race ghosts, ...)
  is moved to Minecraft 26.1's new place in the world folder the first time it is needed.
- **FTB Quests:** FTB Quests for 26.1 only reads JSON5 files, so the *Guhs* chapter group (13 chapters, 734 quests) is now
  installed as `config/ftbquests/quests/chapters/guhs_*.json5`, with its texts in `lang/en_us/chapters/` (and in
  `lang/nl_nl/chapters/` when your pack has that folder). The old `.snbt` files of 1.0.x are not read by FTB Quests 26.1
  and are left alone; delete them if you like. Chapters you edit in the quest book are still never overwritten.
- **Spawn eggs** look the same, but are plain textures now (Minecraft 26.1 has no tinted spawn eggs).

### Small differences (Minecraft 26.1 works differently)

- **Fog**: the Vadswoud mist, the Kaasmoeras mist, the Sneeuwstorm blizzard and the Barbecuether smoke use Minecraft 26.1's
  fog (same distances and fade), which has no round or cylinder shapes any more: looking down from high up can be a
  little hazier than in 1.0.0.
- **Skies**: the Guhmension sun, pink moon and pink stars follow 26.1's sky (same day cycle); the night sky is a shade more
  purple near the top. The Guheinde swirl and the Guhpolder guh-snow look the same.
- **Blocks**: cutout textures with half-transparent pixels may render a little more see-through (26.1 picks the render
  layer from the texture). Three models (set tea table, set party buffet, lit Elftocht fire basket) got fixed texture
  coordinates so they load in 26.1.
- **Food and drinks** (kaasmelk, kokosmelk, kaashoning, tea, bakery pastries, warme chocovet, snert, stille knabbel,
  medicine drinks) use 26.1's drinking/eating system: same sounds, times and effects, vanilla's crumbs and timing.
  The Kaasmelkdrankje clears all effects before it heals (26.1 has no "milk-curable" list).
- **Armour and tools** (guh armour, Vads set, Kaashouweel, Leenhouweel, Duikhelm, Knabbelkroon, Guhvleugels) are
  26.1 component items with the same numbers. The Guhvleugels now also show on armour stands and other humanoids.
- **Saddling a guh** still works by right-clicking it with a saddle, but uses Guhs' own saddle (not 26.1's saddle slot),
  so shears don't take it off.
- **Guh villager trades** still come from Guhs itself (two random offers per level, like 1.0.0).
- **Knabbelkristallen** in the Guheinde are their own entity now (same look, beam and fight).
- The **VAHOEG!** emote text disappears when its centre leaves the screen; a few NPCs may show a hurt flash when hit
  (they still take no damage). GUI entity previews and item icons are lit a little brighter (26.1).
- Players are woken up before Guhs teleports them (Guhmaag, Reisguh, verstoppertje, castle gate).

### Fixes

- The katapult advancements *Katapult gevonden*, *Drie sterren* and *Alle sterren* (and their quests) never loaded in
  1.0.0 (their icon had no item); they work now.
- Giant and scaled guhs and Mikas in structures have their proper size again.

### For modpack makers and server owners

- Needs Java 25 (Minecraft 26.1 does too). Install Guhs and GeckoLib on the server **and** every client.
- `/test` ids are `guhs:<class>.<method>` as before; the headless test run is `./gradlew runGameTestServer`.

## 1.0.0 — first public release

Minecraft 1.21.1 · NeoForge 21.1.0+ · GeckoLib 4.8+. All in-game texts are in Dutch.

- **The guh**: a chubby pink plush mouse in every overworld biome, in random sizes. Tame it with kaas knabbels,
  name it, pick it up, ride it with a saddle, and manage it in the guh menu (behaviour, sounds, emotes, wardrobe,
  diary).
- **20+ guh variants** and the **Guhdex** collection book, with tabs for your guhs, the Knuffeldal, minigame
  records, clothes and stories.
- **Hearts & friendship**: a heart meter per tamed guh with three levels, secret favourites, guh friendships,
  **guhhuisjes** (guh-head houses) with ten kinds of chores, toys, the Guhkamer and a diary per guh.
- **Clothes**: 150+ unlockable pieces in seven slots, guh armour and a guh backpack.
- **The Guhmension**: a pink dimension (Block of Kaasknabbels portal) with many biomes (Knuffeldal, Guhpolder,
  Guhwai'i, Sneeuwguhtoendra, Diepe Guhzee, Gatenkaasgrotten, Kaasmoeras, Vadswoud and more), guh villages with
  six guh professions, rare buildings (Guhland, the guh castle, the kermis, floating islands, the Guhramid, ...),
  seasons, events and a super compass.
- **Minigames**: more than twenty, each with a host guh, coins, a shop, an outfit and world top-3 boards.
- **Stories**: four story questlines with talking screens and a story guh per player (Baltoguh en Nomguh,
  het kloon-eiland, het Hemelkapelletje, Guhwai'i), plus the Timmerguh's house-building quest.
- **Dimensions**: your own Guhmaag (pocket dimension), the Guhbarbecuether and the endgame Guheinde with Opper-Mika.
- **Critters**: pieppiepmuisjes, plush turtles, birds, ducklings, butterflies, fireflies, bunnies, hedgehogs,
  squirrels, guhxolotls and more.
- **Blocks & items**: Bank Guh (infinite storage), guh wheel + guh wire (redstone), frying pan, kaas saus fluid,
  vads tools and armour, sled + rails, furniture, food and decoration.
- **FTB Quests**: a self-installing *Guhs* chapter group (13 chapters, 700+ quests, nothing locked).
- **Advancements** in their own tabs.
- Overworld guhs are a little rarer than sheep and cows (but in every biome); story buildings are rare finds.
