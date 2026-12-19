"""
The 2.4 features (minigames and rare structures), one module each. Every module may define:
  build(h)            make its resources: h is make_v2 (w, lang, save, structure, Structure, mc, ... all of it)
  ftb(fq)             add FTB quests: fq is make_ftbquests (q, item, adv, structure, ...)
  BONES               extra guh model bones for clothes (make_guh_variants format)
  clothes(rng, v)     textures of its guh clothes: {clothes id: {swatch: painter}} (v is make_guh_variants)
  variants(rng, v)    extra guh variant textures: {id: (fur colour or None, {swatch: painter})} (like make_guh_variants.variants)
  CLOTHES             ids of its guh clothes (item models; same ids as the GuhClothes enum, lower case)
  icons(ic)           item icons of its guh clothes: {clothes id: image} (ic is make_clothes_icons)
  FTB_CHAPTER, FTB_SECTION, FTB_PORTRAIT, and (bbq2) FTB_SECTIES, FTB_LINEAIR, FTB_SLOT: where its FTB quests land (make_ftbquests.py)
"""
import importlib

FEATURES = ['beauty', 'race', 'meppen', 'disco', 'golf', 'smul', 'vissen', 'eilanden', 'kaasmijn', 'bibliotheek', 'evenementen', 'emotes', 'onderwater', 'guheinde', 'gatenkaas', 'kaasmoeras', 'vadswoud', 'barbecuether', 'spiesburcht', 'diepzee',
            # 2.8 (Knuffeldal): phase 1, then the phase-2 features (append only: the 2000+i variant seeds of the older modules must not change)
            'knuffeldal', 'bakkerij', 'creche', 'theehuis', 'kapper', 'boerderij', 'tuintjes', 'sterrenwacht', 'ballon', 'kamperen', 'knuffelbad',
            'wereldleven',
            # 2.8.1 (Piep)
            'piep',
            # 2.9 (De Grote Guhspelen): phase 1 (spelen), then the phase-2 slices (append only, see above)
            'spelen', 'kleding', 'gids', 'klassiekers', 'sjoelen', 'doolhof', 'katapult', 'knabbelspelen', 'guhpolder', 'elftocht',
            'circuit', 'beroepen',
            # 2.10 (Lieve vadsjes van elkaar)
            'band', 'huisje', 'klusjes', 'speelgoed', 'guhkamer', 'samen', 'favorietjes',
            # 3.0 (Guhverhalen): the fundament, then the ten slices (append only, see above)
            'verhaal', 'timmerguh', 'balto', 'balto_slee', 'mewtwo', 'hemel', 'guhwaii', 'guhwaii_spellen', 'vogels',
            'waterdiertjes', 'landdiertjes',
            # 3.0.x: the Guhdex tab Verhalen
            'gids_verhalen',
            # 1.1.2: the Guhmension placement rebalance (guaranteed minigames/landmarks, story tag): after everything else
            'plaatsing',
            # 1.2.0: the texts of the NL/EN switch and of what the server used to resolve (lang only)
            'taal',
            # 1.2.0: the Wilde-guhweerder
            'weerder',
            # 1.2.5: the Guhoven (bakes on guh power)
            'guhoven',
            # 1.2.8: het Bleekwoud
            'bleekwoud',
            # guhpixel: the kern, then its nine slices (each a stub until its slice fills it in)
            'guhpixel', 'guhpixel_lobby', 'guhpixel_grap1', 'guhpixel_grap2', 'guhpixel_among', 'guhpixel_guhkade', 'guhpixel_kantoor',
            'guhpixel_bioscoop', 'guhpixel_reisbureau', 'guhpixel_parkour',
            # bbq2 (CONTRACT_130 5.1): the skelet and its helper library, the three foundations, then the 27 slices (append only, see above).
            # They stand AFTER guhpixel (released in 1.3.0, before bbq2): the index seeds a module's variant and clothes textures
            # (make_guh_variants.py: 2000 + i, 1000 + i), and textures that are out in the world must not change
            'bbq2', 'vadskracht', 'verhaal_motor', 'wereld', 'bank', 'tech_bronnen', 'tech_buizen', 'tech_machines', 'tech_vloeistof', 'tech_bezorg',
            'tech_klusjes', 'tech_quests', 'paleizen', 'bestaand', 'fossiel_mijn', 'sausdieren', 'camping_markt', 'toren_peper', 'ring', 'ring_h1',
            'ring_h2', 'ring_h3', 'ring_h4', 'ring_h5', 'ring_h6', 'ring_sausuman', 'guhrio', 'guhrio_w1', 'guhrio_w2', 'guhrio_w3',
            'guhrio_beloning',
            # bbq2 phase 3 (append only): the winks at the older stories
            'ring_knipogen',
            # verhalenpad: het Guhpad (the stories open the worlds; lang, hidden advancements, two pictures, FTB lock quests)
            'guhpad',
            'oude_scenes',    # bbq2 verhalenpad: oude-scenes (append only, see above)
            'snuffel',   # verhalenpad: snuffel-kern (Het Snuffeleiland; append only, see above)
            'snuffel_steiger',   # verhalenpad: snuffel-steiger (the dock and the opening; after snuffel)
            'snuffel_dorp',   # verhalenpad: snuffel-dorp (the island and the first series; after 'snuffel': it writes eiland.json again)
            # biomes3 (merged into 1.4.0 after bbq2; append only; bio_wereld wraps the Guhmensie's final_density, so no module that
            # writes the Guhmensie's terrain may come after it): the kern, then its slices, the blocks first (nothing here may
            # depend on its index: variant and clothes painters take their rng from bio_lib.rng)
            'bio', 'bio_blokken_dal', 'bio_blokken_wolk', 'bio_wereld', 'bio_dieren', 'bio_kompas', 'bio_bouw_dal', 'bio_bouw_meer',
            'bio_bouw_wolk1', 'bio_bouw_wolk2', 'bio_systemen',
            # 1.4.2 (append only, see above): the Rookguh-vlucht of the Knabbelring
            'ring_vlucht',
            # 1.4.2: Het Knabbelpark (park-kern, then park-plekjes in the same module; append only)
            'park',
            'park_plek_a',   # <park-a> 1.4.2: five random plekjes of the park (append only)
            'park_plek_b',   # 1.4.2 park-plekjes b (after 'park': it writes the texts and models of its plekjes)
            # einde2 (the Guheinde expansion): what the update shares (the post-pass hook), then its seventeen slices (append only)
            'einde2', 'einde2_biomes', 'einde2_biomeguhs', 'einde2_mikas', 'einde2_zwevers', 'einde2_appa', 'einde2_vetbootje', 'einde2_vesting', 'einde2_deco',
            'einde2_bouw_lucht', 'einde2_bouw_water', 'einde2_bouw_aarde', 'einde2_bouw_vuur', 'einde2_bouw_zij1', 'einde2_bouw_zij2',
            'einde2_sponsguh_wezens', 'einde2_bouw_bikinibodem', 'einde2_bouw_schelpenstad',
            'einde2_cast_team', 'einde2_cast_volk', 'einde2_cast_schurk',
            'einde2_geestmodellen', 'einde2_geestenwereld',
            # einde2 phase B + C (CONTRACT_E2_B 1.2): the story state, then the ten slices (this order = the order of the FTB sections)
            'einde2_verhaal', 'einde2_h1_lucht', 'einde2_h2_water', 'einde2_h3_aarde', 'einde2_h4_vuur', 'einde2_geest_spel', 'einde2_zij',
            'einde2_reizen', 'einde2_audio', 'einde2_trap5_machines', 'einde2_trap5_ballon',
            # einde2 Sponsguh (CONTRACT_E2_C 1.2): the skelet, then the nine slices (this order = the story order of the FTB chain)
            'einde2_sp_verhaal', 'einde2_sp_cast', 'einde2_sp_d1_start', 'einde2_sp_d1_stad', 'einde2_sp_d1_recept', 'einde2_sp_d2_heen',
            'einde2_sp_d2_weg', 'einde2_sp_d2_finale', 'einde2_sp_audio', 'einde2_sp_zij',
            # 1.6.0 Op Safari! (append only, see above): the kern of the safari park
            'safari', 'safari_dieren',   # (safari_park is NOT a feature: the package safari_park/ shadows safari_park.py; the park is built on its own)
            # 1.6.0 step 2 (append only)
            'safari_blokken', 'safari_camera', 'safari_lobby', 'safari_verblijf', 'safari_rit', 'safari_quests',
            # 1.6.0: De Eeuwige Knabbelvelden (append only)
            'knabbelvelden',
            # 1.6.0 deel 2: de Bouwhulp (F8 kern; append only)
            'bouwhulp',
            # 1.6.0 deel 2 F9: vormstaf, kwasten, blauwdrukken (append only)
            'bouwhulp_gereedschap',
            # 1.6.0 deel 2 F10: de Beverbeek (F10a: worldgen; it only adds its own region term and biome entry, idempotently, so
            # its place after bio_wereld is the state F10a's standalone run left), then the helper texts (F10b)
            'safari_beverbeek', 'bouwhulp_helpers',
            # 1.6.0 G1: the gaps of the design audit (append only)
            'safari_g1',
            # 1.6.0 F1b: het safari-busstation in de Guhmension (append only)
            'safari_busstation',
            # 1.6.0 test round 5, fix slice FX-B: its texts (append only)
            'safari_fxb',
            # 1.6.0 test round 5 FX-C: the verblijfsbord and the Bouwkeet explained (texts; after the slices whose keys it rewrites)
            'bouwhulp_fxc',
            # 1.6.2: Roep naar mij always (append only)
            'roep162',
            # 1.6.2: the Beverguh + the knaagdier outfit (append only)
            'beverbeek_guhs',
            # 1.6.4: the verblijfsbord's family dialog (append only)
            'familie164',
            # 1.7.0 Onder de Wol: the kern (the underground of the Guhmension; LAST of the modules that touch its terrain), then its creatures (append only)
            'onderwol', 'onderwol_wezens',
            # 1.7.0 ronde 26: the FEET slot (slofjes, laarsjes, kaassaus- and lavalopers; append only: its rng is 1000+index)
            'voetjes', 'golf18',
            # 1.7.0 Onder de Wol: the underground buildings, part 1 (framework onderwol_bouw.py; append only)
            'onderwol_structuren1',
            # 1.7.0 rondes 41-43: the cave minigames Schatgraven, Glimwormvangen, Lichtjespuzzel (append only)
            'grotspellen',
            # 1.7.0 Onder de Wol, minigames2: Karretjes-wissels + de Kegelgrot (append only)
            'mijnspellen',
            # 1.7.0 Onder de Wol, rounds 32-43: het Vadsmijnstadje (guh villagers under the ground; append only)
            'onderwol_stadje',
            # 1.7.0 Onder de Wol: the underground buildings, part 3 (r17-r24; after part 1, whose dorp side pool it extends; append only)
            'onderwol_structuren3',
            # 1.7.0 ontwerpronde 22: the old underground structures in the layer stone of their depth (patches only; append only)
            'onderwol_oud',
            # 1.7.0 Onder de Wol: the underground buildings, part 2 (onderwol_structuren2; after onderwol_structuren1, whose dorp pool it extends; append only)
            'onderwol_structuren2',
            # 1.7.0 ronde 45-47: working vadskracht in new copies of old structures (patches their templates; after every module
            # that writes them: guh_village (make_structures + beroepen), kaasmijn, boerderij, spiesburcht, bestaand, paleizen; append only)
            'vadskracht_oud',
            # 1.8.0 Guhdromenland (test build): the Blub-guh (append only)
            'blub',
            # 1.8.0 Guhdromenland: the dream NPCs, the Sterrenvisje and the glas met een restje (append only)
            'droomwezens',
            # 1.8.0 Guhdromenland F: the story of Snoes (texts, hidden advancements, the FTB chapter guhs_dromen; append only)
            'snoesverhaal',
            # 1.8.0: the Guhdex pages of Guhdromenland and the Blub-meterkaart (append only)
            'dexdromen',
            # 1.8.0: the dream's feel (sky, fade, island music, NPC voices; append only)
            'droomsfeer',
            # 1.8.0 Guhdromenland: more boxes, the tuck-in items, the islanders' lists (reads the island templates; append only)
            'droomspul',
            # 1.8.0: roze graan of the Zingende Weide (seeds from the pink grass, crop, broodje, koekje, hooibaal; append only)
            'rozegraan',
            # 1.8.0 playtest 2: the droomkistje of the droomweer (append only)
            'droomweer',
            # 1.8.0: the Guhvilla (append only)
            'guhvilla',
            # 1.8.0 U2: guh slaapkleding + the droompyjama (append only)
            'slaapkleding',
            # 1.8.0 U1: the droomwinkeltje of the Zandguh (append only)
            'droomwinkel',
            # 1.8.0 U3: the Dirigent in the Koorkom (append only)
            'dirigent',
            # 1.8.0 U2: the Gezelschapshoek of Guhpixel (append only)
            'guhpixel_gezel',
            # 1.8.0 (vadskracht): the hamsterbuis network (append only)
            'hamsterbuis',
            # 1.8.0 vadskracht: de Mega-knuffelcentrale + export bij guh-villagers (append only)
            'centrale',
            # 1.8.0 vadskracht: de Kaaskas + de Guh-sorteerband (append only)
            'kaaskas',
            # 1.8.0 vadskracht: de Koepel (mega-oven, weerstation, sterrenkoepel, draaimolen, wolkenvanger; append only)
            'koepel',
            # 1.8.0 vadskracht: Knabbelketel, Knuffelsteen-generator, Saustank, Sausbuis, Wolkenantennes (append only)
            'vadsbasis',
            # 1.8.0 V3-V5: the Fossiel-broedmachine and the oerguhs (append only)
            'fossiel',
            # 1.8.0 Vadskracht: the Kaasraket and the Kaasmaan (append only)
            'raket',
            # 1.8.0 vadskracht: de Fabriekshal (wol, bouwblokken, kleurstof; append only)
            'fabriek',
            # 1.8.1: de maagwand (append only)
            'maagwand',
            # 1.8.1: de frituurlijn (append only)
            'frituur',
            # 1.8.1: De Guhsnackbar (append only)
            'snackbar',
            # 1.8.1: the stalls of the bigger guh kermis (append only)
            'kermiskraam',
            # 1.8.1: the turning kermis rides (append only)
            'kermisritten',
            # 1.8.1: Botsguhs + Spookguhhuis (append only)
            'kermisritten2',
            # 1.8.1: de kermis-uitbouw (the template; Java: feature/kermisuitbouw; append only)
            'kermisuitbouw',
            # 1.9 POC: De Erfenis (the plots dimension + texts; Java: feature/erfenis; append only)
            'erfenis',
            # 1.9 POC: De Erfenis, de wereldkaart (texts only; Java: feature/erfenis/kaart; append only)
            'erfenis_kaart',
            # 1.9 Een opknapper!: koppeling (Erfhekje, Leverkist, Dorpszender, brief, zakjes; Java: feature/erfenis/koppeling)
            'erfenis_koppeling',
            # 1.9: De Erfenis, het Sherlock-verhaal (texts, dialogue speakers, the cast's looks; Java: feature/erfenis/sherlock; append only)
            'erfenis_sherlock',
            # 1.9 Een opknapper!: the FTB chapter guhs_erfenis (advancements + stat names; Java: feature/erfenis/ftb; append only)
            'erfenis_ftb',
            # 1.9 Een opknapper!: deco (decowinkel, paden/hekjes trekken, Knusheid-mijlpalen en titels; Java: feature/erfenis/Deco*)
            'erfenis_deco',
            # 1.9 Een opknapper!: afwerking (postcards, Sherlock's rewards in the village; Java: feature/erfenis/Afwerking)
            'erfenis_afwerking',
            # 1.10 Het Vadsrijk: kern first, then one generator per slice (CONTRACT_VADSRIJK.md; append only)
            'vadsrijk_kern', 'vadsrijk_klassen', 'vadsrijk_wezens', 'vadsrijk_bazen', 'vadsrijk_wereld', 'vadsrijk_npc', 'vadsrijk_economie',
            # 1.10 fix round 1: the combat feel (Java: feature/vadsrijk/kern/beleving)
            'vadsrijk_beleving',
            # 1.10 zone 2 "De Splinterpieken": one generator per slice
            'vadsrijk_z2_systemen',
            'vadsrijk_z2_wezens',
            'vadsrijk_momenten',
            'vadsrijk_z2_wereld',
            'vadsrijk_z2_npc',
            'vadsrijk_z2_bazen',
            'vadsrijk_z3_bazen',
            # 1.10 fix round 2: one biome per area (Java: feature/vadsrijk/biomen)
            'vadsrijk_biomen',
            # 1.10 fix round 2, G-MOUNTS: the mount system (Pluimguh, Wolkenschaapje, Slakkie, icons, texts); after economie + momenten
            'vadsrijk_rijdieren',
            # 1.10 fix round 2, G-PETS: the pets (chibi boss animations, the grey klodder texture, texts); after the boss slices
            'vadsrijk_huisdieren',
            # 1.10 N-EXTRA: critters around the pink Vahoegnir, his rest/visits (pink mouse texture, texts)
            'vadsrijk_vriendjes',
            # 1.10 fix round 2, I-VOLTOOIING: the Verkenningsboek (zone completion) texts
            'vadsrijk_voltooiing',
            # 1.10 zone 3 "De Schemerwortel": one generator per slice
            'vadsrijk_z3_npc',
            # 1.10 fix round 2, I-AUDIO: town music + town ambience (Java: feature/vadsrijk/stadsmuziek; OGGs from vadsrijk_stadsmuziek_geluid.py)
            'vadsrijk_stadsmuziek',
            # 1.10 zone 3 "De Schemerwortel", z3-systemen (Java: feature/vadsrijk/zone3/systemen)
            'vadsrijk_z3_systemen',
            # 1.10 zone 3 "De Schemerwortel", z3-wereld: sky textures + texts (Java: feature/vadsrijk/zone3/wereld)
            'vadsrijk_z3_wereld',
            # 1.10 zone 3 "De Schemerwortel": z3-wezens (Java: feature/vadsrijk/zone3/wezens)
            'vadsrijk_z3_wezens',
            # 1.10 T-WERELD: the connected world layout W-3 (viewpoints, barrier messages, harbour names; Java: feature/vadsrijk/indeling)
            'vadsrijk_t_wereld',
            # 1.10 T-DIALOOG: the Vadsrijk talking screen (Java: feature/vadsrijk/dialoog)
            'vadsrijk_t_dialoog',
            # 1.10 T-GELUID: area music, boss themes, stingers, ambience (Java: feature/vadsrijk/geluid; OGGs from tools/vadsrijk/geluid)
            'vadsrijk_t_geluid',
            # 1.10 night round T, T-MODELS: showcase models (Grauwe Klodderreus) + showroom texts; model kit v2 = vadsrijk_t_modelkit.py
            'vadsrijk_t_models',
            # 1.10 zone 4 "De Lampionkust", T-Z4BOOT: the Zeilbootje (Java: feature/vadsrijk/zone4/boot); after vadsrijk_rijdieren
            'vadsrijk_t_z4boot',
            # 1.10 zone 4 "De Lampionkust": t-z4wezens (Java: feature/vadsrijk/zone4/{wezens,bazen})
            'vadsrijk_t_z4wezens',
            # 1.10 night round T, t-ambacht: the Ambachten / professions (Java: feature/vadsrijk/ambacht)
            'vadsrijk_t_ambacht',
            # T-Z5WEZENS: zone-5 combat (Java: feature/vadsrijk/zone5/wezens)
            'vadsrijk_t_z5wezens',
            # 1.10 night round T, T-RIJDIER: mount looks, 3 new land mounts, pet roles (Java: feature/vadsrijk/rijdier); after vadsrijk_rijdieren
            'vadsrijk_t_rijdier',
            # 1.10 night round T, T-ITEMS: itemisatie 2.0 (Java: feature/vadsrijk/items); keep after vadsrijk_kern (it renames the stats)
            'vadsrijk_t_items',
            # 1.10 night round T, T-Z4WERELD: zone 4 "De Lampionkust" biomes + area names (Java: feature/vadsrijk/zone4/wereld)
            'vadsrijk_t_z4wereld',
            # 1.10 night round T, T-Z5WERELD: zone 5 Hoogvads: the building blocks + biomes/area names (Java: feature/vadsrijk/zone5/wereld)
            'vadsrijk_t_z5blokken',
            'vadsrijk_t_z5wereld',
            # U-Z6WERELD: zone 6 "Het Zijdeland": the Zijdeland building blocks (Java: feature/vadsrijk/zone6/wereld/Z6Blokken)
            'vadsrijk_u_z6blokken',
            'vadsrijk_u_z6wereld',   # U-Z6WERELD: zone 6 biomes + area names + barrier texts
            # 1.10 night round T: puzzles + secrets zone 1-3 (T-PUZZELS; Java: feature/vadsrijk/puzzels)
            'vadsrijk_t_puzzels',
            # T-Z5VERHAAL: 1.10 zone 5 "Hoogvads", the story (Java: feature/vadsrijk/zone5/verhaal)
            'vadsrijk_t_z5verhaal',
            # 1.10 night round T, T-OPSLAG: knapzak, materiaaltas, bank, HUD additions (Java: feature/vadsrijk/opslag)
            'vadsrijk_t_opslag',
            # 1.10 round U, U-HUD: party frames, emotes, HUD editor (Java: feature/vadsrijk/hud)
            'vadsrijk_u_hud',
            # 1.10 round U, U-LEVEN-RITME: day/night in towns, weather, emote reactions, Pluizenblaadje (Java: feature/vadsrijk/ritme)
            'vadsrijk_u_leven_ritme',
            # 1.10 T-KLEDING: Kledingkast, wings, capes, accessories, effects (Java: feature/vadsrijk/kleding)
            'vadsrijk_t_kleding',
            # 1.10 night round T, T-LUCHTSCHIP: the scheduled airship (model), the far silhouettes, texts (Java: feature/vadsrijk/luchtschip)
            'vadsrijk_t_luchtschip',
            # 1.10 night round T, T-KARAKTER: character slots + game modes texts (Java: feature/vadsrijk/karakter)
            'vadsrijk_t_karakter',
            # 1.10 round U, U-TOETSEN: key overview in the pause menu (Java: feature/vadsrijk/toetsen)
            'vadsrijk_u_toetsen',
            # 1.10 night round T: zone 4 "De Lampionkust", the story (Java: feature/vadsrijk/zone4/verhaal)
            'vadsrijk_t_z4verhaal',
            # 1.10 night round T, T-IMKER: the secret zone-3 boss De Mika-imker (Java: feature/vadsrijk/imker)
            'vadsrijk_t_imker',
            # T-WOLKWAL: zone-5 leftovers (Wolkwacht-ridder model, moving whale tips, panoramas; Java: feature/vadsrijk/zone5/wolkwal)
            'vadsrijk_t_wolkwal',
            # 1.10 night round T, T-Z4DIEREN: Ouwe Dobber (giant turtle) + guh kites (Java: feature/vadsrijk/zone4/dieren)
            'vadsrijk_t_z4dieren',
            # 1.10 round U, U-AMBACHT2: the Ambachten grow with zones 4/5 (T4/T5), Gilde story, Knutselwinkel, Opdrachtenbord, Meesterschort; after vadsrijk_t_ambacht + vadsrijk_t_kleding
            'vadsrijk_u_ambacht2',
            # 1.10.4: the real, shared gathering blocks (ore veins, stumps, bushes, fishing + dive spots; Java: ambacht/GrondstofBlok + Grondstoffen)
            'vadsrijk_grondstoffen',
            # T-DROOM: zone-5 finale phase DROOM, de Grauwe Droom (Java: feature/vadsrijk/zone5/droom)
            'vadsrijk_t_droom',
            # 1.10 U-OVERGANG: sea-band biomes between the zones + the epic viewpoint names (Java: biomen.VadsrijkBiomen, indeling.ZeeVulling)
            'vadsrijk_u_overgang',
            # 1.10 round U, U-DECO: stair floor boards texts (Java: feature/vadsrijk/udeco)
            'vadsrijk_u_deco',
            # 1.10 round U, U-ZICHTBAAR: looks of capes/gloves/jewellery on the player (Java: feature/vadsrijk/zichtbaar)
            'vadsrijk_u_zichtbaar',
            # 1.10 round U, U-LUCHTSCHIP: closed-line explanations, may-I-board state, board line (Java: feature/vadsrijk/luchtschip)
            'vadsrijk_u_luchtschip',
            # 1.10 round U, U-RUITERS: ambient guhs riding Pluimguhs, texts (Java: feature/vadsrijk/ruiters; routes: tools/vadsrijk/ruiters/routes.py)
            'vadsrijk_u_ruiters',
            # 1.10 round U, U-SPECS: specialisations + new job advancements + gear compare texts (Java: feature/vadsrijk/klassen/spec);
            # after vadsrijk_klassen (it overrides a few of its texts)
            'vadsrijk_u_specs',
            # 1.10 round U, U-TABS: Het Vadsrijk-menu (one screen, main tabs; Java: feature/vadsrijk/menu)
            'vadsrijk_u_tabs',
            # 1.10 round U, U-AUDIO2: boss phase music + fanfares, world point sounds, NPC voices (Java: feature/vadsrijk/geluid)
            'vadsrijk_u_audio2',
            # 1.10 round U, U-SITE: live map opt-out texts (Java: feature/vadsrijk/web)
            'vadsrijk_u_site',
            # 1.10 round U, U-GILDEN: Knuffelbonden (guilds), Bondenvallei, castles - texts (Java: feature/vadsrijk/gilden)
            'vadsrijk_u_gilden',
            # 1.10 round U, U-HUIZEN: player housing, Het Knuffelkwartier (dimension + texts; Java: feature/vadsrijk/huizen)
            'vadsrijk_u_huizen',
            # U-GROTTEN: one atmosphere cave per zone (Java: feature/vadsrijk/grotten; the map side is tools/vadsrijk/grotten)
            'vadsrijk_u_grotten',
            # U-GROTKERKER: every cave a repeatable mini-dungeon (Java: feature/vadsrijk/grotkerker); after vadsrijk_u_grotten + vadsrijk_t_rijdier
            'vadsrijk_u_grotkerker',
            'vadsrijk_w_grot',   # W-INT
            # 1.10 round U integration, V-INT: texts of the glue between the round-U slices (Java: feature/vadsrijk/vint)
            'vadsrijk_v_int',
            'vadsrijk_xprem',   # 1.10.4 xp-rem: xp brake popup + dungeon 'Nog N over' line
            # 1.10 round U, U-TAPIJT: the flying carpet (zone 6; Java: feature/vadsrijk/tapijt); after vadsrijk_t_rijdier
            'vadsrijk_u_tapijt',
            'vadsrijk_u_z6muziek',   # U-Z6MUZIEK: zone-6 music + ambience (after u_audio2)
            'vadsrijk_u_z7muziek',   # Z7-ambacht: zone-7 music + ambience + Vadswatt town life texts (after u_z6muziek)
            'vadsrijk_u_geroezemoes',   # U-GEROEZEMOES: guh crowd murmur beds + one-shots (Java: feature/vadsrijk/geluid)
            # U-Z6VERHAAL: 1.10 zone 6 "Het Zijdeland", the story (Java: feature/vadsrijk/zone6/verhaal)
            'vadsrijk_u_z6verhaal',
            'vadsrijk_u_z7verhaal',   # Z7-verhaal: zone 7 Vadswatt, the story (Java: feature/vadsrijk/zone7/verhaal)
            'vadsrijk_nl_leven',   # Z7-leven (round 3): life in no-man's-land between zone 6 and 7 (Java: feature/vadsrijk/niemandsland)
            'vadsrijk_pp_leven',   # piep-leven: Het Piep Paradijs, residents + little quests + book page (Java: feature/vadsrijk/piep/leven)
            # U-Z6WEZENS: zone-6 creatures, bosses, dungeon, loot, the Bultguh (Java: feature/vadsrijk/zone6/{wezens,bultguh}); after
            # vadsrijk_t_rijdier (tack texture) and BEFORE vadsrijk_t_vfx (it merges the vfx_* anims into our vr_z6_baas_* files)
            'vadsrijk_u_z6wezens',
            # 1.10 round U, U-Z6RAID: the raid De Sterrendovende Toren (Java: feature/vadsrijk/zone6/raid); after t_vfx + t_kleding (uses their helpers)
            'vadsrijk_u_z6raid',
            'vadsrijk_u_z7raid',   # Z7-raid: De Wijstoren, raid van de stilte (Java: feature/vadsrijk/zone7/raid)
            # 1.10 round U, U-OPSLAGVIP: "Binnenkort!" storage tabs + the WORD GUH VIP++ parody (Java: feature/vadsrijk/opslag)
            'vadsrijk_u_opslagvip',
            # 1.10 round U, U-QUESTLOPEN: the admin main-line walker (texts only)
            'vadsrijk_u_questlopen',
            # 1.10 round U, U-LEVEN-STAD: town life zones 1-6 (texts, blue blob texture, playground props; Java: feature/vadsrijk/stadsleven)
            'vadsrijk_u_leven_stad',
            # 1.10 round W, W-SCHEPEN: boarding on foot (walk on / click the pier tip / the safety net); after vadsrijk_u_luchtschip
            'vadsrijk_w_schepen',
            # 1.10 round X, X-ZONE1: the zone gate texts (Java: feature/vadsrijk/zonepoort)
            'vadsrijk_x_zone1',
            # 1.10 round Y, Y-VITRINE: the Vadsrijk-vitrine trophy block (model, emblem, texts; Java: feature/vadsrijk/vitrine)
            'vadsrijk_y_vitrine',
            # Vadswatt (zone 7) VW-CONTRA: the moving vadskracht machines' anchor block + texts (Java: feature/vadsrijk/contra)
            'vadsrijk_vw_contra',
            # 1.10 round Y, Y-FTB: the compact FTB chapter Het Vadsrijk + its survival deco rewards (Java: feature/vadsrijk/ftb)
            'vadsrijk_y_ftb',
            'vadsrijk_u_z7wezens',   # Z7-wezens: zone-7 creatures, field bosses, loot, pets (Java: feature/vadsrijk/zone7/wezens); before t_vfx
            # 1.10 T-VFX: VFX kit v1 + boss bouwdoos (Java: feature/vadsrijk/vfx); merges vfx_* anims into the boss animation files,
            # so it must stay AFTER every boss/model slice (t-models too)
            'vadsrijk_t_vfx',
            # 1.10.4 Ambachten in het verhaal: Meester Knutsel's islet lesson + two craft steps per zone (quests_ambacht.json, lang only)
            'vadsrijk_ambacht_verhaal',
            # 1.10.4: T6 in Het Zijdeland (zone-6 gathering, T6 jewellery/Koken) + the islet's klaverhoning (after t_ambacht + u_ambacht2)
            'vadsrijk_ambacht_t6',
            'vadsrijk_ambacht_t7',   # Z7-ambacht: T7 in Vadswatt (zone-7 gathering, T7 jewellery/Koken, Raderkern; after t6)
            'vadsrijk_ambacht_80',   # 1.11: per-spot levels on the continent, top materials, recipes to level 80, Meesterproeven (after t7)
            # 1.10.10 Guhwinter: kern (pepernoot, tags, texts; Java: feature/guhwinter; API: guhs_winter/CONTRACT.md), then the slices (append only)
            'guhwinter_kern',
            'guhwinter_hoentjes',   # the waterhoentje + alpine hoentje (feature/guhwinter/hoentjes)
            'guhwinter_tekenen',   # drawing editor, 2x2 drawing, kerstboom, Kerstalbum (feature/guhwinter/tekenen)
            'guhwinter_npc',   # the Winterplein's guhs (feature/guhwinter/npc)
            'guhwinter_plein',   # the winter plaza, frame, arrival, anchors (feature/guhwinter/plein)
            'guhwinter_spellen',   # race, schaatsrondje, oliebollen, shop, hidden pepernoten (feature/guhwinter/spellen)
            'guhwinter_verhaal',   # the 3-chapter winter story + its 3 deco blocks (feature/guhwinter/verhaal)
            'guhwinter_lootjes',   # Het Grote Boek, the draw, the creative plots, the Surprise (feature/guhwinter/lootjes)
            # 1.10.10 economie: golden star looks, the zandhoopje + its spots on the dream islands, the texts (feature/droomzand)
            'economie1110',
            'slijmhuisje',   # 1.10.10: Het Slijmhuisje, a house for one guh slime + its chore (feature/slijmhuisje)
            'erfenis_muziek',   # 1.10.10: the Erfenis Muziekdoosje's dance tune (feature/erfenis/ErfenisMuziek)
            'vadswatt_deco',   # 1.11 Vadswatt: the zone-7 deco blocks guhs:vw_* (feature/vadsrijk/zone7/deco)
            'vadsrijk_piepcape',   # 1.11: the Piepcape, Graaf Piepvel's joke cape (feature/vadsrijk/piepcape)
            'vk_survival',   # Z7-survival 1.11: survival vadskracht T1-T3 (feature/vksurvival)
            'vadsrijk_z7rijdieren',   # Z7-rijdieren: the four zone-7 mounts (feature/vadsrijk/zone7/rijdieren)
            'vadsrijk_vahoegje_rijdier',   # Vahoegje groeit: the grown Vahoegje as a flying mount (reads the pet model)
            'vadsrijk_pp_ambacht',   # piep-ambacht: the crafts, sounds and cheese mill of Het Piep Paradijs (after vadsrijk_ambacht_80)
            'vadsrijk_z7kerker',   # Z7-kerker: Het Hart van de Centrale + De Kopermijn (feature/vadsrijk/zone7/kerker)
            'vadsrijk_pp_wereld',   # piep-wereld: the Paradise's zone-only deco blocks guhs:pp_* (feature/vadsrijk/piep/wereld)
            'vadsrijk_pp_wezens',   # piep-wezens: Het Piep Paradijs, creatures + Knuffelalbum + pets + Pluiseenhoorn (feature/vadsrijk/piep/wezens)
            # zone 8 Het Ridderrijk: one module per slice (keep at the end: the variant seeds), slice 0 last (the shared tables win)
            'vadsrijk_z8verhaal', 'vadsrijk_z8wezens', 'vadsrijk_z8kerker', 'vadsrijk_z8raid', 'vadsrijk_z8rijdieren',
            'vadsrijk_z8spelen', 'vadsrijk_z8wapen', 'vadsrijk_z8beweging', 'vadsrijk_z8leven',
            'vadsrijk_z8contract',
            # zone 9 Het Opengeslagen Boek: likewise, its contract module last
            'vadsrijk_z9verhaal', 'vadsrijk_z9figuren', 'vadsrijk_z9spullen', 'vadsrijk_z9decor', 'vadsrijk_z9wezens',
            'vadsrijk_z9spelen', 'vadsrijk_z9rijdieren', 'vadsrijk_z9leven', 'vadsrijk_z9contract',
            # zone 10 De Holle Berg: likewise (module names vadsrijk_zone10_*: "z10" reads as zone 1 in the tools), its contract module last
            'vadsrijk_zone10_verhaal', 'vadsrijk_zone10_wezens', 'vadsrijk_zone10_bazen', 'vadsrijk_zone10_kerker', 'vadsrijk_zone10_raid',
            'vadsrijk_zone10_rijden', 'vadsrijk_zone10_spelen', 'vadsrijk_zone10_leven', 'vadsrijk_zone10_hallen',
            'vadsrijk_zone10_decor',   # z10-decor VERZOEK: the decor slice's module, before the contract
            'vadsrijk_zone10_afwerking',   # z10-afwerking: the finishing slice (film music, deco recipes, cosmetics, decor texts)
            'vadsrijk_zone10_contract',
            # zone 11 Het Keizerrijk: likewise (vadsrijk_zone11_*, never z11), its contract module last
            'vadsrijk_zone11_land', 'vadsrijk_zone11_kleur', 'vadsrijk_zone11_land1', 'vadsrijk_zone11_land2', 'vadsrijk_zone11_land3',
            'vadsrijk_zone11_land4', 'vadsrijk_zone11_verhaal', 'vadsrijk_zone11_wezens', 'vadsrijk_zone11_raid', 'vadsrijk_zone11_finale',
            'vadsrijk_zone11_rijden', 'vadsrijk_zone11_spelen', 'vadsrijk_zone11_leven', 'vadsrijk_zone11_afwerking', 'vadsrijk_zone11_wiki',
            'vadsrijk_zone11_contract',
            'guhguhgo',   # 1.13.1: the link with the app GuhGuh GO (texts only; feature/guhguhgo; append only)
            ]


def modules():
    return [importlib.import_module(f"features.{name}") for name in FEATURES]
