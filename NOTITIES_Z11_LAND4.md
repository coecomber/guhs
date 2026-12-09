# Zone 11, slice land4: ring IV De Hongertrappen + Burcht Nooitgenoeg + De Lege Schaal (branch 126-z11-land4)

## HERVATTEN
- **Klaar:** generator `tools/vadsrijk/zone11/land4.py` (+ `land4_kit/_trap/_kamp/_burcht`) op de grond van land (BASIS `edcecae82` = 126-z11 met
  de tint11-fix): de trapdetails (10 overlopen met lege offerschaal, bloembak, bank, donkere lantaarns), trede900, De Eerste Kom, Het Spinhol,
  De Vingerwacht (vijf beelden), Kamp Laatste Tree, De Grijpkazerne, De Duimtoren, het poortgebouw van De Lange-Vingerpoort, de buitenkant van de
  Burcht, De Duimpoort, De Poortkamer, de wenteltrap + galerij (tralies) tot de troonburcht, de troonzaal, de troon op het balkon, de wenteltrap
  omlaag naar het terras aan de Schaalrand, de tuiten, decor (keizerrug, schaal_vol, lampjes, vattingen, poortdeuren, torenbanen), licht,
  `PL/land4.json` (82 plekken + 2 gebieden), het blok `vr_zone11_offerschaal` (Java + TF + blokuitleg), gametests `Z11Land4GameTests`.
- **Bezig:** niets.
- **Volgende:** wat de gebruiker in de testclient ziet (onderaan); verzoeken opvolgen als de integrator ze toewijst.
- **Laatste test:** `GUHS_SLOTS=2 bash ../guhs_vw_tools/gradle_slot.sh <worktree> kaartPak runGameTestServer --offline
  -Pgt=Z11Land4GameTests,Z11LandGameTests,Z11ContractGameTests`, log `guhs_vw_tools/z11land4/t2.log` (na merge 126-z11 = 40faeac80): **13/13 groen**. Testchunks staan op 31000 (land1..3 en hun tests plaatsen op 27000: in de gezamenlijke run overschreven ze elkaar, zo kwam `zone11_eerste_kom` rood in run1).
- **Verzoeken:** hoofdstuk 6.

## 1. Bouwen (een proces tegelijk)
```
python tools/vadsrijk/zone11/land4.py            # ~1,5 min: venster uit BASIS, binnenkant gevuld (maak11), bouwen, licht, uithollen,
                                                 #   alleen land4-kolommen schrijven, verbind + vrijpad + tint11, rest terug, land4.json
python tools/vadsrijk/zone11/land4.py --snel     # zelfde, maar het gevulde venster uit _cache/land4_W.* (na een eerste volle run)
python tools/vadsrijk/zone11/land4.py --droog    # niets schrijven (alleen land4.json en _cache/land4_W_na.*)
python tools/vadsrijk/zone11/land4_bereik.py     # bereik zonder springen (67/67) + Muur 4 dicht = De Poortkamer los
python tools/vadsrijk/zone11/diff11.py --basis edcecae82    # 0 kolommen buiten zone 11
python tools/vadsrijk/zone11/land4_foto.py <map> [--klad] [land4_trappen land4_burcht land4_vingerwacht land4_kamp land4_duimpoort land4_kazerne]
PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone11_land4.py     # blockstate, model, teksten van de offerschaal
```
- **Herdraaibaar:** altijd vanaf BASIS (git show in `_cache/land4_basis`), dus twee keer draaien schrijft hetzelfde. Mijn kolommen = `land4_kit.masker()`:
  plan11 `mine` met ring 4 of 5, plus het poortgebouw van De Lange-Vingerpoort (poortframe a -14..13, |b| <= 24, ook de buitenhelft van Muur 3).
- **Holle huid:** `vast()` vult eerst de binnenkant van alle vaste vormen in mijn kolommen opnieuw met de eigen blokken van land (maak11 voor het
  uithollen), daarna wordt gebouwd en weer uitgehold. Daardoor heeft alles wat ik uithak (kamers, trappen, gaten) echte wanden.
- **Gedeelde passes:** verbind/vrijpad/tint11 werken per tegel; daarna zet `herstel_buiten` elke kolom buiten mijn masker terug zoals die voor
  de run was (land had de ijzeren kragen van de buizen niet verbonden: verbind deed dat ook in ring 3; dat blijft nu zoals land het liet).
- Het terugportaal van Kamp Laatste Tree (`PORTAAL`-doos) wordt nooit geschreven.

## 2. Wat er staat (wereldcoordinaten; y = voetcel)
| plek | wat |
|---|---|
| De Hongertrappen | 10 overlopen: `vr_zone11_offerschaal[nr=k]` aan de binnenkant (7 van de as) op een vloertje van blackstone, bloembak (gras + bloemen = tint: grauw tot ring IV vrij), stenen bank aan de buitenkant, 4 lantaarnpalen met decor `lampje` (ring 4: donker, gloed na `grauw_weg_4`) |
| trede900 | overloop 8: uitkijkbaai aan de buitenkant met borstwering, bord "TREDE 900", `zone11_trede900` (6212,144,-3489), `zone11_bloem_4` op mos |
| De Eerste Kom | onder de tree van de onderste trede (128 > 130), 3,4 graden naast de trapvoet: kuiltje van twee halve stapjes voor de tree, opening met de losgerolde steen, tunnel 2 hoog, holletje 3 x 3 met het kuiltje (`zone11_eerste_kom` 6126,127,-3545) |
| Het Spinhol | spleet (1,5 hoog: bukken) in de tree naast de trap tussen overloop 5 en 6, kamertje erachter; `zone11_spinhol` = voor de spleet |
| De Vingerwacht | terras (land, r 24, y 136): ring van tegels, handje in het midden; vijf grauwe Mika-beelden in een halve cirkel op r 27,5 achter de sokkels van wezens (200, 235, 270, 305, 340 graden: Pink 8, Ringvinger 10, Lange Vinger 12, Wijsvinger 11, Duim 14 hoog), elk met eigen kenmerk en een naambord |
| Kamp Laatste Tree | rotsblok aan de burchtkant, tent ertegen (bed = rustplek), kampvuur met zitplekken (6241,142,-3766: buiten het chunk dat de landtest op "fire" doorzoekt), soepketel van de Aangever, kraampje (winkeltje), Blubbadje (stil water in een stenen rand) |
| De Grijpkazerne | loods r 165-185, th ~199-213 (frame 206 graden) tegen de burchtring (massa tot het dak), 12 hangkooien aan kettingen (`zone11_kooi_1..12` = voetcel in de kooi), haakrek langs de achterwand, open poort in de lange buitenwand met halve stapjes, de grote deuren (dicht) aan de kant van de trap, de Grijperhaak naast de deur met de schat in zijn krul |
| De Duimtoren | ronde toren r 6,5 naast De Duimpoort, deur aan de poortkant, wenteltrap van halve stapjes, open top met kantelen op y 182 |
| De Lange-Vingerpoort | kaasembleem (reliëf) in de ringvatting, III, decor `vatting_3`, `poortdeur_3`, `torenbaan` op de poorttorens, naamborden binnen en buiten |
| De Duimpoort | duimafdruk (reliëf) in de ringvatting, IV, `vatting_4`, `poortdeur_4` (met het stenen zegel, per kijker), torenbanen, naamborden, bord BURCHT / NOOIT / GENOEG (drie bordjes: na_2 spijkert de plank over het middelste) |
| Burcht buiten | banden en schietgaten in de ringmuur, kroonlijst onder de kantelen, 20 steunberen, banden en gaten op de 8 torens, raamrijen op de troonburcht |
| De Poortkamer | vloer met patroon, loper, kussen = 3 x 3 roze wol in de vloer (`zone11_raid_ingang`), Fluister/Hendel ernaast, kussenmand, banken, vier zuilen met lampjes (ring 5), trapje omlaag naar de tralies boven de Schaal (`zone11_finale_ingang`, straal 120, buiten de Schaalbarriere), Krabbel bovenaan |
| galerij | wenteltrap in de ring (150 > 176), dan een gang langs de binnenkant (r 121-125, y 176) van 234 tot 27 graden: de eerste 40 blokken een lange tralierij, verder elke 7 blokken een venster met tralies |
| troonburcht | gang in de troonburcht, troonzaal (a -31..-7, 15 hoog, zuilen, loper), twee deuren naar het balkon, de troon tegen de gevel: stenen kussen, eronder de lege cel voor de schat (`zone11_schat_troonkussen`), `zone11_troonbalkon`, `zone11_finale_terug`; wenteltrap 176 > 140 |
| terras Schaalrand | onder het balkon, y 140, op een bastion: kampvuur `zone11_kampvuur_schaalrand`, banken, bloembakken (ring 5: na de finale), plekken voor Ringeling, Wijsneus, Brie, het fotomoment |
| Schaal | vijf tuiten kregen een uitlopende mond en een grauwe druppel; een zesde (dode) tuit op 120 graden; decor `keizerrug` (6380,212,-3640) en `schaal_vol` (6380,136,-3640: het roze vlak ligt dan op ~137 = de wand bij r 118) |
| draisinehalte | (verzoek rijden) platform op spoorhoogte op de noordschouder van de noordwestbuis (x 6184..6186, z -3682..-3679, voet 153) waar het pad van Kamp Laatste Tree onder de buis door gaat, trap van halve stapjes naar het noorden (tot 142, west van het pad); `zone11_draisine_laatste_tree` (6185,153,-3680); land4.json `leidingen.noordwest.trappen` = [["trap", 6185, 153, -3679]] (zelfde vorm als land.json; `spoor`/`stops`/`hellingen` leeg: die blijven van land) |
| Keizerskop | `zone11_keizer_kop` (6413,212,-3751): onderkant van de kin op de binnenrand van de burchtring, 73 graden, naast de troonburcht (tussen gevel en toren) |
| licht | onzichtbaar licht (15) op een raster van 6 + nazien met een lichtberekening: geen loopvlak in mijn kolommen onder 7 (behalve de lege kom) |

## 3. Controles (allemaal groen)
- `land4_bereik.py`: 67/67 plekken bereikt vanaf de trapvoet zonder springen (dingen waar je naast staat binnen 4); met De Duimpoort dicht is De
  Poortkamer los van land IV, en alles erachter (galerij, troonzaal, balkon, terras) is een geheel (18/18).
- `bereik11.py` (land): 376/376, alle muren dicht = gescheiden.
- `diff11.py --basis edcecae82`: 0 kolommen die niet van zone 11 zijn; eigen controle: 0 kolommen buiten het land4-masker.
- verbind/vrijpad: 0 lantaarns/kettingen uit de looplijnen (kooikettingen hangen aan een beugel van tralies, het haakrek is een balk).
- Plaatjes: `renders-keizerrijk/bouw/land4_*.png`.

## 4. Tests
`Z11Land4GameTests` (`-Pgt=Z11Land4GameTests`): land4Plekken (alle plekken die anderen lezen, briefjes 22-28 in ring IV, kin binnen de kom op de
ring, finale-ingang buiten de barriere), land4Offerschalen (elke overloop zijn schaal met het juiste nr op steen), land4PoortkamerTroonSchaal (kussen
roze wol met ruimte, troonkussen met lege cel, twee kampvuren, keizerrug + schaal_vol, vloeren). Uitslag: 13/13 groen samen met Z11Land + Z11Contract.

## 5. Besloten zonder vraag
- **De Lange-Vingerpoort:** het poortgebouw (Muur 3 binnen de poorttorens, ook de buitenhelft) is van land4 (de opdracht); de rest van Muur 3 niet.
- **Galerij = de route:** de galerij met tralies loopt als gang door de hele ring tot de troonburcht; zo komt wie na de finale op het balkon staat
  lopend terug naar De Poortkamer. Wenteltrappen (rond, halve stapjes) in plaats van rechte trappen (de ringen staan schuin op het raster).
- **De troon op het balkon** (de schat ligt onder het kussen = op het balkon, de anker van land lag daar al); de middendeur van land is dicht,
  twee deuren ernaast. Het terras voor het kampvuur Schaalrand hangt onder het balkon op y 140 (de volle Schaal ligt op ~137).
- **De kop van de Keizer** ligt niet precies bij het balkon: tussen de troonburcht en toren 67,5 is aan de binnenrand net plek (73 graden).
- **Keizerrug en volle Schaal** = elk een decorblok in het midden van de Schaal (de renderer van kleur tekent de hele ring / het hele vlak rond
  het blok); de rug op y 212 (bovenop de ring), de Schaal op y 136.
- **De Grijpkazerne** blijft links van buis pers_1 (th 216): de loods eindigt 5 blokken ervoor, de deuren kijken over de buis heen naar de trap.
  De schat zit in de krul van een Grijperhaak die naast de deur tot de grond hangt (bij een haak boven de deur sta je er niet binnen 4 blokken bij).
- **Kooien:** de gegrepen guhs hangen in 12 kooien; plekken `zone11_kooi_<n>` (voetcel in de kooi).
- **Offerschaal:** een echt blok met `nr`; klik = `Vondsten.pak(p, "zone11:offerschaal", "zone11_offerschaal_<nr>")` (gedeelde Vindbaar-code, geen
  slicecode), anders een regel (leeg / "het is genoeg" als de schakelaar al aan staat). Geen eigen weergave per kijker (bloem erin) in deze slice.
- **Lantaarns zonder licht:** decor `lampje` (kleur) naast een paal; het echte licht is onzichtbaar (`light`), zodat de paden nooit donker zijn.
- **Mijnplekken** (ambacht): drie plekken met losse treestenen op een tree, buiten de routes: `zone11_ambacht4_1..3` (nieuwe id's, zie verzoek).
- **Kampvuur Laatste Tree** op 6241,142,-3766 (de test van land zoekt "fire" in het chunk van `zone11_laatste_tree`; een kampvuur is geen vuur).

## 6. Verzoeken
| aan | wat | waarom | stand |
|---|---|---|---|
| wezens | de gegrepen guhs op `zone11_kooi_1..12` (land4.json) zetten in plaats van rond `zone11_kazerne` (r 4..22); kazerne-spawners `kazerne_a..c` liggen op (-10,20), (-20,-5), (3,27) van het anker: de loods is ~40 x 20 (frame 206 graden), controleer of die in de loods vallen | de figuren hangen dan in de kooien | open |
| kleur | `poortdeur_<n>` en `vatting_<n>` hebben alleen 4 richtingen; De Duimpoort staat op 228 graden (De Lange-Vingerpoort op 204): een vrije hoek (bv. 16 standen of een hoek in de blokentiteit) zodat de deurvleugels niet schuin door de poortwanden steken | beeld | open |
| kleur | soort `bord` tekent "WELGENOEG." / "Wie wil er nog?"; het bord bij De Duimpoort is nu drie gewone bordjes BURCHT / NOOIT / GENOEG; voor na_2 (BURCHT WELGENOEG per speler op `zone11_welgenoeg`) een decor over het middelste bordje (anker `zone11_bord`) | na_2 per speler | open |
| verhaal | de exacte plekken staan in land4.json (zelfde id's: `zone11_eerste_kom`, `zone11_spinhol` (voor de spleet; bukken in de spleet), `zone11_kazernedeur`, `zone11_badje`, `zone11_bord`, npc's, briefjes 22-28, `zone11_vatting_3/4`); de offerschaal klikt `zone11:offerschaal` via Vondsten.pak | klik op het echte blok telt | open |
| leven / integrator | nieuwe id's `zone11_ambacht4_1..3` (mijnen: oude treestenen), `zone11_kooi_1..12`, `zone11_winkel_laatste_tree`, `zone11_bed_laatste_tree`, `zone11_finale_terug` (al genoemd door finale) | ambacht, wezens | open |
| rijden | halte gebouwd (zie 2): lees naast `land.json` ook `land4.json` "leidingen" (alleen `noordwest.trappen`, 1 halte) of neem het anker `zone11_draisine_laatste_tree`; de halte ligt ~100 blokken langs het pad van het kamp | gratis draisine Laatste Tree | open |
| afwerking | de offerschaal per kijker vullen (bloem erin na `zone11_offerschaal_<n>`, bloembak na ring IV vrij): de schakelaars bestaan | beleving | open |
| integrator | `tools/wiki_site/blokuitleg.py` kreeg `vr_zone11_offerschaal` (zonder verhaal, geen hq14-spoiler) | blokuitleg | in branch |

## 7. Wat de gebruiker in de testclient moet bekijken
`/guhs vadsrijk zones open 11`, opnieuw inloggen, dan `/guhs vadsrijk zone11 plek <id>`:
- `zone11_hongertrappen` (de trap op: overlopen, schalen, lantaarns, banken, bloembakken grauw), `zone11_trede900`, `zone11_eerste_kom`
  (de losse steen naast de trapvoet, links), `zone11_spinhol`;
- `zone11_vingerwacht` (de vijf beelden), `zone11_laatste_tree` (tent tegen de rots, badje), `zone11_kazerne` (kooien, deuren, haak met schat);
- `zone11_poort4_buiten` (De Duimpoort: duimafdruk, IV, deuren per kijker), `zone11_duimtoren` (wenteltrap, uitzicht);
- `zone11_raid_ingang` (De Poortkamer), de wenteltrap naar de galerij (tralies over de Schaal), helemaal rond naar de troonzaal en het balkon
  (`/guhs vadsrijk zone11 vlag zone11_schaal_vol true` voor het balkon), de wenteltrap naar het terras `zone11_kampvuur_schaalrand`;
- de rug van de Keizer op de ring en de volle Schaal (`/guhs vadsrijk zone11kleur schaal vol`), de lampjes na `zone11kleur ring 4 vrij`.
