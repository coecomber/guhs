package nl.juiced.guhs.feature;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.entity.GuhNpcEntity;

/**
 * The big features of 2.4 (the minigames and the rare structures), each in its own package nl.juiced.guhs.feature.*:
 * each one registers its own blocks, items, entities... (register), its network messages (payloads), its creative tab
 * items (creative) and the role of its guh character (role). Resources come from tools/features/*.py.
 */
public final class Features {
    public static void register(IEventBus modBus) {
        Minigames.register();
        Protected.register();
        Protected.add(nl.juiced.guhs.world.VerstopProtection::protectedAt);
        Loaned.register();
        nl.juiced.guhs.quest.Kermis.register();               // 1.2.7: the kermis can't be broken and keeps its sleds
        nl.juiced.guhs.feature.kermisuitbouw.KermisUitbouwFeature.register();   // 1.8.1: the extension of every kermis
        nl.juiced.guhs.feature.knus.Knus.register(modBus);   // 2.8: the shared Knus framework, before every 2.8 feature
        nl.juiced.guhs.feature.beauty.BeautyFeature.register(modBus);
        nl.juiced.guhs.feature.race.RaceFeature.register(modBus);
        nl.juiced.guhs.feature.meppen.MeppenFeature.register(modBus);
        nl.juiced.guhs.feature.disco.DiscoFeature.register(modBus);
        nl.juiced.guhs.feature.golf.GolfFeature.register(modBus);
        nl.juiced.guhs.feature.smul.SmulFeature.register(modBus);
        nl.juiced.guhs.feature.vissen.VissenFeature.register(modBus);
        nl.juiced.guhs.feature.eilanden.EilandenFeature.register(modBus);
        nl.juiced.guhs.feature.kaasmijn.KaasmijnFeature.register(modBus);
        nl.juiced.guhs.feature.bibliotheek.BibliotheekFeature.register(modBus);
        nl.juiced.guhs.feature.evenementen.EvenementenFeature.register(modBus);
        nl.juiced.guhs.feature.emotes.EmotesFeature.register(modBus);
        nl.juiced.guhs.feature.onderwater.OnderwaterFeature.register(modBus);
        nl.juiced.guhs.feature.guheinde.GuheindeFeature.register(modBus);
        nl.juiced.guhs.feature.einde2.Einde2.register(modBus);   // einde2: the Guheinde expansion, see feature/einde2/Einde2
        nl.juiced.guhs.feature.gatenkaas.GatenkaasFeature.register(modBus);
        nl.juiced.guhs.feature.kaasmoeras.KaasmoerasFeature.register(modBus);
        nl.juiced.guhs.feature.vadswoud.VadswoudFeature.register(modBus);
        nl.juiced.guhs.feature.barbecuether.BarbecuetherFeature.register(modBus);
        nl.juiced.guhs.feature.spiesburcht.SpiesburchtFeature.register(modBus);
        // --- 2.8 (Knuffeldal) ---
        nl.juiced.guhs.feature.knuffeldal.KnuffeldalFeature.register(modBus);
        nl.juiced.guhs.feature.bakkerij.BakkerijFeature.register(modBus);
        nl.juiced.guhs.feature.creche.CrecheFeature.register(modBus);
        nl.juiced.guhs.feature.theehuis.TheehuisFeature.register(modBus);
        nl.juiced.guhs.feature.kapper.KapperFeature.register(modBus);
        nl.juiced.guhs.feature.boerderij.BoerderijFeature.register(modBus);
        nl.juiced.guhs.feature.tuintjes.TuintjesFeature.register(modBus);
        nl.juiced.guhs.feature.sterrenwacht.SterrenwachtFeature.register(modBus);
        nl.juiced.guhs.feature.ballon.BallonFeature.register(modBus);
        nl.juiced.guhs.feature.kamperen.KamperenFeature.register(modBus);
        nl.juiced.guhs.feature.knuffelbad.KnuffelbadFeature.register(modBus);
        nl.juiced.guhs.feature.wereldleven.WereldlevenFeature.register(modBus);
        nl.juiced.guhs.feature.piep.PiepFeature.register(modBus);   // 2.8.1 Piep
        // --- 2.9 (De Grote Guhspelen): the shared framework first, then the features ---
        nl.juiced.guhs.feature.spelen.SpelenFeature.register(modBus);
        nl.juiced.guhs.feature.kleding.KledingFeature.register(modBus);
        nl.juiced.guhs.feature.gids.GidsFeature.register(modBus);
        nl.juiced.guhs.feature.titels.TitelsFeature.register(modBus);   // 1.2.6: the titles
        nl.juiced.guhs.feature.sjoelen.SjoelenFeature.register(modBus);
        nl.juiced.guhs.feature.doolhof.DoolhofFeature.register(modBus);
        nl.juiced.guhs.feature.katapult.KatapultFeature.register(modBus);
        nl.juiced.guhs.feature.knabbelspelen.KnabbelspelenFeature.register(modBus);
        nl.juiced.guhs.feature.guhpolder.GuhpolderFeature.register(modBus);
        nl.juiced.guhs.feature.elftocht.ElftochtFeature.register(modBus);
        nl.juiced.guhs.feature.circuit.CircuitFeature.register(modBus);
        nl.juiced.guhs.feature.beroepen.BeroepenFeature.register(modBus);
        // --- 2.10 (Lieve vadsjes van elkaar) ---
        nl.juiced.guhs.feature.band.BandFeature.register(modBus);
        nl.juiced.guhs.feature.huisje.HuisjeFeature.register(modBus);
        nl.juiced.guhs.feature.klusjes.KlusjesFeature.register(modBus);
        nl.juiced.guhs.feature.speelgoed.SpeelgoedFeature.register(modBus);
        nl.juiced.guhs.feature.guhkamer.GuhkamerFeature.register(modBus);
        nl.juiced.guhs.feature.samen.SamenFeature.register(modBus);
        nl.juiced.guhs.feature.favorietjes.FavorietjesFeature.register(modBus);
        // --- 3.0 (Guhverhalen) ---
        nl.juiced.guhs.feature.verhaal.VerhaalFeature.register(modBus);
        nl.juiced.guhs.feature.timmerguh.TimmerguhFeature.register(modBus);
        nl.juiced.guhs.feature.balto.BaltoFeature.register(modBus);
        nl.juiced.guhs.feature.baltoslee.BaltoSleeFeature.register(modBus);
        nl.juiced.guhs.feature.mewtwo.MewtwoFeature.register(modBus);
        nl.juiced.guhs.feature.hemel.HemelFeature.register(modBus);
        nl.juiced.guhs.feature.guhwaii.GuhwaiiFeature.register(modBus);
        nl.juiced.guhs.feature.guhwaiispellen.GuhwaiiSpellenFeature.register(modBus);
        nl.juiced.guhs.feature.vogels.VogelsFeature.register(modBus);
        nl.juiced.guhs.feature.waterdiertjes.WaterdiertjesFeature.register(modBus);
        nl.juiced.guhs.feature.landdiertjes.LanddiertjesFeature.register(modBus);
        // --- 1.2.0 ---
        nl.juiced.guhs.feature.weerder.WeerderFeature.register(modBus);
        // --- 1.2.5 ---
        nl.juiced.guhs.feature.guhoven.GuhovenFeature.register(modBus);
        // --- 1.2.8: het Bleekwoud ---
        nl.juiced.guhs.feature.bleekwoud.BleekwoudFeature.register(modBus);
        nl.juiced.guhs.feature.bio.BioFeature.register(modBus);   // biomes3: the kern and its slices
        nl.juiced.guhs.feature.park.ParkFeature.register(modBus);   // 1.4.2: Het Knabbelpark
        // --- guhpixel: the kern and its nine slices ---
        nl.juiced.guhs.feature.guhpixel.GuhpixelFeature.register(modBus);
        // --- bbq2 ---
        nl.juiced.guhs.feature.vadskracht.VadskrachtFeature.register(modBus);
        nl.juiced.guhs.feature.wereld.WereldFeature.register(modBus);
        nl.juiced.guhs.feature.bank.BankFeature.register(modBus);
        nl.juiced.guhs.feature.techbron.TechbronFeature.register(modBus);
        nl.juiced.guhs.feature.techbuis.TechbuisFeature.register(modBus);
        nl.juiced.guhs.feature.techmachine.TechmachineFeature.register(modBus);
        nl.juiced.guhs.feature.techsaus.TechsausFeature.register(modBus);
        nl.juiced.guhs.feature.vadsbasis.VadsbasisFeature.register(modBus);
        nl.juiced.guhs.feature.techbezorg.TechbezorgFeature.register(modBus);
        nl.juiced.guhs.feature.techklus.TechklusFeature.register(modBus);
        nl.juiced.guhs.feature.techquest.TechquestFeature.register(modBus);
        nl.juiced.guhs.feature.paleizen.PaleizenFeature.register(modBus);
        nl.juiced.guhs.feature.bestaand.BestaandFeature.register(modBus);
        nl.juiced.guhs.feature.fossielmijn.FossielmijnFeature.register(modBus);
        nl.juiced.guhs.feature.sausdieren.SausdierenFeature.register(modBus);
        nl.juiced.guhs.feature.campingmarkt.CampingmarktFeature.register(modBus);
        nl.juiced.guhs.feature.torenpeper.TorenpeperFeature.register(modBus);
        nl.juiced.guhs.feature.ring.RingFeature.register(modBus);
        nl.juiced.guhs.feature.ringh1.RingH1Feature.register(modBus);
        nl.juiced.guhs.feature.ringh2.RingH2Feature.register(modBus);
        nl.juiced.guhs.feature.ringh3.RingH3Feature.register(modBus);
        nl.juiced.guhs.feature.ringh4.RingH4Feature.register(modBus);
        nl.juiced.guhs.feature.ringh5.RingH5Feature.register(modBus);
        nl.juiced.guhs.feature.ringh6.RingH6Feature.register(modBus);
        nl.juiced.guhs.feature.ringsausuman.RingSausumanFeature.register(modBus);
        nl.juiced.guhs.feature.guhrio.GuhrioFeature.register(modBus);
        nl.juiced.guhs.feature.guhriow1.GuhrioW1Feature.register(modBus);
        nl.juiced.guhs.feature.guhriow2.GuhrioW2Feature.register(modBus);
        nl.juiced.guhs.feature.guhriow3.GuhrioW3Feature.register(modBus);
        nl.juiced.guhs.feature.guhriobeloning.GuhrioBeloningFeature.register(modBus);
        nl.juiced.guhs.feature.ringknipoog.RingKnipoogFeature.register(modBus);
        nl.juiced.guhs.feature.guhpad.GuhpadFeature.register(modBus);   // --- verhalenpad: het Guhpad ---
        nl.juiced.guhs.feature.oudescenes.OudeScenesFeature.register(modBus);   // bbq2 verhalenpad: oude-scenes
        nl.juiced.guhs.feature.snuffel.SnuffelFeature.register(modBus);   // verhalenpad: snuffel-kern
        nl.juiced.guhs.feature.snuffelsteiger.SnuffelsteigerFeature.register(modBus);   // verhalenpad: snuffel-steiger
        nl.juiced.guhs.feature.snuffeldorp.SnuffeldorpFeature.register(modBus);   // verhalenpad: snuffel-dorp
        nl.juiced.guhs.feature.ringvlucht.RingVluchtFeature.register(modBus);   // 1.4.2: the Rookguh-vlucht of the Knabbelring
        nl.juiced.guhs.feature.safari.SafariFeature.register(modBus);   // 1.6.0 Op Safari!: Safaripark Vadse Bergen
        nl.juiced.guhs.feature.bouwhulp.blokken.BouwBlokken.register(modBus);   // 1.6.0 deel 2 F11: the building blocks + the Bouwen tab
        nl.juiced.guhs.feature.knabbelvelden.KnabbelveldenFeature.register(modBus);   // 1.6.0: De Eeuwige Knabbelvelden (payloads + creative inside)
        nl.juiced.guhs.feature.bouwhulp.BouwhulpFeature.register(modBus);   // 1.6.0 Op Safari! deel 2: de Bouwhulp (F8 kern)
        nl.juiced.guhs.feature.bouwhulp.GereedschapFeature.register(modBus);   // 1.6.0 deel 2 F9: vormstaf, kwasten, blauwdrukken
        nl.juiced.guhs.feature.bouwhulp.helpers.HelpersFeature.register(modBus);   // 1.6.0 deel 2 F10b: helper + build animals (verblijfsbord Bouwopdracht)
        nl.juiced.guhs.feature.beverbeek.BeverbeekFeature.register(modBus);   // 1.6.0 deel 2 F10a: de Beverbeek (biome, ranger post, aaibever)
        nl.juiced.guhs.feature.onderwol.OnderWolFeature.register(modBus);   // 1.7.0 Onder de Wol: the underground of the Guhmension
        nl.juiced.guhs.feature.onderwol.wezens.OnderWolWezens.register(modBus);   // 1.7.0 Onder de Wol: Grotguh, cave molguh, glimwormpjes
        nl.juiced.guhs.feature.toveren.ToverenFeature.register(modBus);   // 1.7.0 Onder de Wol: Glinsteraltaar, guh enchantments
        nl.juiced.guhs.feature.mijnhulp.MijnhulpFeature.register(modBus);   // 1.7.0 Onder de Wol: Vadsknakker, super vads, Wolkenliftje, Pluisladder, Mijnlampje, terraria
        nl.juiced.guhs.feature.guhvillagers.GuhVillagersFeature.register(modBus);   // 1.7.0: guh villager looks, 4 professions, IJzerguhlem, villagers oppakken
        nl.juiced.guhs.feature.voetjes.VoetjesFeature.register(modBus);   // 1.7.0 (ronde 26): the FEET slot, slofjes, laarsjes, kaassaus- and lavalopers
        nl.juiced.guhs.feature.onderwol.bouw.OnderWolBouw.register(modBus);   // 1.7.0 Onder de Wol: underground buildings (guhs:grot_bouw)
        nl.juiced.guhs.feature.onderwol.structuren3.OnderWolStructuren3.register(modBus);   // 1.7.0 Onder de Wol: underground buildings part 3
        nl.juiced.guhs.feature.onderwol.bouw.OnderWolStructuren2.register();   // 1.7.0 Onder de Wol: underground buildings, part 2
        nl.juiced.guhs.feature.mijnhuisje.MijnhuisjeFeature.register(modBus);   // 1.7.0 Onder de Wol: the Mijn-guhhuisje, the Rugzakzadel, Mijnguh-hulpje
        nl.juiced.guhs.feature.grotspellen.GrotSpellenFeature.register(modBus);   // 1.7.0 Onder de Wol: Schatgraven, Glimwormvangen, Lichtjespuzzel
        nl.juiced.guhs.feature.mijnspellen.MijnspellenFeature.register(modBus);   // 1.7.0 Onder de Wol: Karretjes-wissels + Kegelgrot (minigames2)
        nl.juiced.guhs.feature.onderwol.stadje.Vadsmijnstadje.register(modBus);   // 1.7.0 Onder de Wol: the Vadsmijnstadje (Superkompas entry, its Bijvuller)
        nl.juiced.guhs.feature.techbeurs.TechbeursFeature.register(modBus);   // 1.7.0 (ronde 45-47): the Vadslamp + the Guhtechniek-beurs
        nl.juiced.guhs.feature.vksurvival.VkFeature.register(modBus);   // Z7-survival 1.11: survival vadskracht T1-T3 (koper/messing, kabels, lift, sluizen)
        nl.juiced.guhs.feature.blub.BlubFeature.register(modBus);   // 1.8.0 (Guhdromenland): the Blub-guh (test build)
        nl.juiced.guhs.feature.weer.WeerFeature.register(modBus);   // 1.8.0: the Weer vadser (weather zones, guh-weertjes)
        nl.juiced.guhs.feature.droomblokken.DroomblokkenFeature.register(modBus);   // 1.8.0 (Guhdromenland): droomzand and the dream blocks
        nl.juiced.guhs.feature.dromen.DromenFeature.register(modBus);   // 1.8.0: Guhdromenland (the dream dimension, tucking in, the islands)
        nl.juiced.guhs.feature.slaapzorg.SlaapzorgFeature.register(modBus);   // 1.8.0 (Guhdromenland B): slaapzorg, sleepy guhs, sleeping spots, lullaby, breakfast in bed
        nl.juiced.guhs.feature.bedden.BeddenFeature.register(modBus);   // 1.8.0: the player beds, critter beds and family beds
        nl.juiced.guhs.feature.droombadje.DroombadjeFeature.register(modBus);   // 1.8.0 (Guhdromenland E): het Wolkenbadje (bubble ride, bath things, Snoes' bath)
        nl.juiced.guhs.feature.droomwezens.DroomwezensFeature.register(modBus);   // 1.8.0: the dream NPCs, the sterrenvisje, the glas met een restje
        nl.juiced.guhs.feature.droomplein.DroompleinFeature.register(modBus);   // 1.8.0 (Guhdromenland E): the Droomplein (post, fountain, Wekkerguh look)
        nl.juiced.guhs.feature.herinnering.HerinneringFeature.register();   // 1.8.0: the Herinneringseiland (its herinneringsbelletjes and retro films)
        nl.juiced.guhs.feature.dromen.liedjes.BlubKoortje.register();   // 1.8.0 Guhdromenland: the Slaapliedjesheuvels' Blub-koortje
        nl.juiced.guhs.feature.sterrenveld.SterrenveldFeature.register(modBus);   // 1.8.0: het Sterrenkussenveld (stuiterkussens, vallende sterren)
        nl.juiced.guhs.feature.droomzand.DroomzandFeature.register(modBus);   // 1.10.10 economie: the zandhoopjes on the dream islands
        nl.juiced.guhs.feature.molentje.MolentjeFeature.register(modBus);   // 1.8.0 (Guhdromenland E): Het Maanmolentje (cog puzzle, blowing Blubs, the Zandguh's droomzand)
        nl.juiced.guhs.feature.snoesverhaal.SnoesVerhaalFeature.register(modBus);   // 1.8.0 (Guhdromenland F): the story of Snoes, its finale, the dream weerpotjes
        nl.juiced.guhs.feature.zingendeweide.ZingendeWeideFeature.register(modBus);   // 1.8.0: De Zingende Weide (the Blub biome)
        nl.juiced.guhs.feature.dexdromen.DexDromenFeature.register(modBus);   // 1.8.0: the Guhdex pages of Guhdromenland + the Blub-meterkaart
        nl.juiced.guhs.feature.droomsfeer.DroomsfeerFeature.register(modBus);   // 1.8.0: the dream's feel (island music, NPC voices)
        nl.juiced.guhs.feature.droomspul.DroomspulFeature.register(modBus);   // 1.8.0 (Guhdromenland): more boxes, the tuck-in items, the islanders
        nl.juiced.guhs.feature.frituur.FrituurFeature.register(modBus);   // 1.8.1: de frituurlijn (snacks, patat, snackrecepten, De Vetste Hap)
        nl.juiced.guhs.feature.snackbar.SnackbarFeature.register(modBus);   // 1.8.1: De Guhsnackbar
        nl.juiced.guhs.feature.rozegraan.RozegraanFeature.register(modBus);   // 1.8.0: roze graan (zaadjes, crop, broodje, koekje, hooibaal)
        nl.juiced.guhs.feature.kaaskas.KaaskasFeature.register(modBus);   // 1.8.0 vadskracht: de Kaaskas, het pluisbolletje, de Guh-sorteerband
        nl.juiced.guhs.feature.slaapkleding.SlaapkledingFeature.register(modBus);   // 1.8.0 (U2): sleepy guh clothes + the droompyjama   // 1.8.0 (playtest 2): the droomweer's droomkistje on the Sterrenkussenveld
        nl.juiced.guhs.feature.droomweer.DroomweerFeature.register(modBus);   // 1.8.0 (playtest 2): the droomweer's droomkistje on the Sterrenkussenveld
        nl.juiced.guhs.feature.maagwand.MaagwandFeature.register(modBus);   // 1.8.1: the maagwand (food soft locked behind stomach layers)
        nl.juiced.guhs.feature.koepel.KoepelFeature.register(modBus);   // 1.8.0 (vadskracht): de Koepel (mega-oven, weerstation, sterrenkoepel, draaimolen, wolkenvanger)
        nl.juiced.guhs.feature.fossiel.FossielFeature.register(modBus);   // 1.8.0 (vadskracht): de Fossiel-broedmachine and the oerguhs
        nl.juiced.guhs.feature.raket.RaketFeature.register(modBus);   // 1.8.0 Vadskracht: the Kaasraket and the Kaasmaan
        nl.juiced.guhs.feature.kermiskraam.KermisKraamFeature.register(modBus);   // 1.8.1: the kermis stalls
        nl.juiced.guhs.feature.kermisritten.KermisrittenFeature.register(modBus);   // 1.8.1: the turning kermis rides
        nl.juiced.guhs.feature.droomwinkel.DroomWinkelFeature.register(modBus);   // 1.8.0 (expansion): the Zandguh's droomwinkeltje on the Droomplein
        nl.juiced.guhs.feature.dirigent.DirigentFeature.register(modBus);   // 1.8.0 (uitbreiding): de Dirigent in de Koorkom
        nl.juiced.guhs.feature.vliegdroom.VliegdroomFeature.register(modBus);   // 1.8.0 uitbreiding: de Vliegdroom (Rookguhs, wolkjesringen-parcours)
        nl.juiced.guhs.feature.droomwolkje.DroomwolkjeFeature.register(modBus);   // 1.8.0 (uitbreiding): the own droomwolkje and the droomgasten
        nl.juiced.guhs.feature.kermisritten2.Ritten2Feature.register(modBus);   // 1.8.1: Botsguhs + Spookguhhuis
        nl.juiced.guhs.feature.hamsterbuis.HamsterbuisFeature.register(modBus);   // 1.8.0 (vadskracht): the hamsterbuis network
        nl.juiced.guhs.feature.centrale.CentraleFeature.register(modBus);   // 1.8.0 (vadskracht): de Mega-knuffelcentrale + export bij guh-villagers
        nl.juiced.guhs.feature.fabriek.FabriekFeature.register(modBus);   // 1.8.0 (vadskracht): de Fabriekshal (wol, bouwblokken, kleurstof)
        nl.juiced.guhs.feature.erfenis.ErfenisFeature.register(modBus);   // 1.9 POC: De Erfenis (own base, overview, plots dimension)
        nl.juiced.guhs.feature.erfenis.kaart.KaartFeature.register(modBus);   // 1.9 POC: De Erfenis, de wereldkaart + levende NPC-dorpjes
        nl.juiced.guhs.feature.erfenis.vorm.VormenFeature.register();   // 1.9 "Een opknapper!": de gebouwvormen uit de renders (+ /guhs erfenis vorm)
        nl.juiced.guhs.feature.erfenis.koppeling.KoppelingFeature.register(modBus);   // 1.9 Een opknapper!: koppeling (brief, Erfhekje, Leverkist, Dorpszender; payloads inside)
        nl.juiced.guhs.feature.erfenis.sherlock.SherlockFeature.register(modBus);   // 1.9: De Erfenis, het Sherlock-verhaal
        nl.juiced.guhs.feature.erfenis.ftb.ErfenisFtbFeature.register(modBus);   // 1.9 Een opknapper!: the FTB chapter's quests from the village state
        nl.juiced.guhs.feature.vadsrijk.VadsrijkFeature.register(modBus);   // 1.10 Het Vadsrijk (kern + slices, see CONTRACT_VADSRIJK.md)
        nl.juiced.guhs.feature.slijmhuisje.SlijmhuisjeFeature.register(modBus);   // 1.10.10: Het Slijmhuisje
        nl.juiced.guhs.feature.guhwinter.GuhwinterFeature.register(modBus);   // 1.10.10 Guhwinter (kern + slices, see guhs_winter/CONTRACT.md)
        nl.juiced.guhs.feature.guhscape.GuhscapeFeature.register(modBus);   // 1.14 Guhscape POC: kern (see guhscape/CONTRACT_POC.md)
        nl.juiced.guhs.feature.guhscape.ui.GsUiFeature.register(modBus);   // 1.14 Guhscape POC, slice ui (see guhscape/CONTRACT_POC.md)
        nl.juiced.guhs.feature.guhscape.muziek.GsMuziekFeature.register(modBus);   // 1.14 Guhscape: area music (guhscape/muziek/MUZIEK.md)
        nl.juiced.guhs.feature.guhscape.poppetje.GsPoppetjeFeature.register(modBus);   // 1.14 Guhscape, slice poppetje (player = guh avatar + creator)
        nl.juiced.guhs.feature.guhscape.stad.GsStad.register(modBus);   // 1.14 Guhscape, slice stad: Knabbelstede (guhscape/rapporten/RAPPORT_stad.md)
        nl.juiced.guhs.feature.guhscape.instellingen.GsInstellingenFeature.register(modBus);   // 1.14 Guhscape golf 3: instellingen (tick for the hulpjes)
        nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschool.register(modBus);   // 1.14 Guhscape golf 3: het Guhschool-eiland (guhscape/rapporten/RAPPORT_g3_guhschool.md)
        nl.juiced.guhs.feature.guhscape.skill.dorp.DorpFeature.register(modBus);   // 1.14 Guhscape golf 3, skills-dorp: Landbouw, Kruidenkunde, Dieverij, Behendigheid
        nl.juiced.guhs.feature.guhscape.skill.bos.GsBos.register(modBus);   // 1.14 Guhscape golf 3, skills-bos (Vissen, Koken, Vuurmaken, Pijlmaken, Jagen)
        nl.juiced.guhs.feature.guhscape.quest.GsQuestFeature.register(modBus);   // 1.14 Guhscape golf 3: quests, conversations, farm (RAPPORT_g3_quests.md)
        nl.juiced.guhs.feature.guhscape.skill.berg.GsBerg.register(modBus);   // 1.14 Guhscape golf 3, skills-berg (Mijnbouw, Smeden, Runenmaken, Ambacht)
        nl.juiced.guhs.feature.guhscape.ritme.RitmeFeature.register(modBus);   // 1.14 Guhscape golf 3: ritme arena (guhscape/rapporten/RAPPORT_g3_ritme.md)
        nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtFeature.register(modBus);   // 1.14 Guhscape golf 3: gevecht (guhscape/rapporten/RAPPORT_g3_gevecht.md)
        nl.juiced.guhs.feature.guhscape.riool.RioolFeature.register(modBus);   // 1.14 Guhscape golf 3: riool + Rattenkoning (guhscape/rapporten/RAPPORT_g3_rattenkoning.md)
        nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonsters.register(modBus);   // 1.14 Guhscape golf 4: monsters (guhscape/rapporten/RAPPORT_g4_monsters.md)
        nl.juiced.guhs.feature.guhscape.baas.BaasFeature.register(modBus);   // 1.14 Guhscape golf 4: bazenA (guhscape/rapporten/RAPPORT_g4_bazenA.md)
        nl.juiced.guhs.feature.guhscape.baas2.Baas2Feature.register(modBus);   // 1.14 Guhscape golf 4, bazenB: Molshoop, Zeevads, Opa Dutkrab, Hatsjoerak (RAPPORT_g4_bazenB.md)
        nl.juiced.guhs.feature.guhscape.baas3.Baas3Feature.register(modBus);   // 1.14 Guhscape golf 4: bazenC (guhscape/rapporten/RAPPORT_g4_bazenC.md)
        nl.juiced.guhs.feature.guhguhgo.GuhguhgoFeature.register(modBus);   // 1.13.1: the link with the app GuhGuh GO (titles + plushies)
    }

    public static void payloads(PayloadRegistrar registrar) {
        nl.juiced.guhs.feature.maagwand.MaagwandFeature.payloads(registrar);
        nl.juiced.guhs.feature.beauty.BeautyFeature.payloads(registrar);
        nl.juiced.guhs.feature.race.RaceFeature.payloads(registrar);
        nl.juiced.guhs.feature.meppen.MeppenFeature.payloads(registrar);
        nl.juiced.guhs.feature.disco.DiscoFeature.payloads(registrar);
        nl.juiced.guhs.feature.golf.GolfFeature.payloads(registrar);
        nl.juiced.guhs.feature.smul.SmulFeature.payloads(registrar);
        nl.juiced.guhs.feature.vissen.VissenFeature.payloads(registrar);
        nl.juiced.guhs.feature.eilanden.EilandenFeature.payloads(registrar);
        nl.juiced.guhs.feature.kaasmijn.KaasmijnFeature.payloads(registrar);
        nl.juiced.guhs.feature.bibliotheek.BibliotheekFeature.payloads(registrar);
        nl.juiced.guhs.feature.evenementen.EvenementenFeature.payloads(registrar);
        nl.juiced.guhs.feature.emotes.EmotesFeature.payloads(registrar);
        nl.juiced.guhs.feature.onderwater.OnderwaterFeature.payloads(registrar);
        nl.juiced.guhs.feature.guheinde.GuheindeFeature.payloads(registrar);
        nl.juiced.guhs.feature.einde2.Einde2.payloads(registrar);   // einde2: the Guheinde expansion, see feature/einde2/Einde2
        nl.juiced.guhs.feature.gatenkaas.GatenkaasFeature.payloads(registrar);
        nl.juiced.guhs.feature.kaasmoeras.KaasmoerasFeature.payloads(registrar);
        nl.juiced.guhs.feature.vadswoud.VadswoudFeature.payloads(registrar);
        nl.juiced.guhs.feature.barbecuether.BarbecuetherFeature.payloads(registrar);
        nl.juiced.guhs.feature.spiesburcht.SpiesburchtFeature.payloads(registrar);
        // --- 2.8 (Knuffeldal) ---
        nl.juiced.guhs.feature.knus.Knus.payloads(registrar);
        nl.juiced.guhs.feature.knuffeldal.KnuffeldalFeature.payloads(registrar);
        nl.juiced.guhs.feature.bakkerij.BakkerijFeature.payloads(registrar);
        nl.juiced.guhs.feature.creche.CrecheFeature.payloads(registrar);
        nl.juiced.guhs.feature.theehuis.TheehuisFeature.payloads(registrar);
        nl.juiced.guhs.feature.kapper.KapperFeature.payloads(registrar);
        nl.juiced.guhs.feature.boerderij.BoerderijFeature.payloads(registrar);
        nl.juiced.guhs.feature.tuintjes.TuintjesFeature.payloads(registrar);
        nl.juiced.guhs.feature.sterrenwacht.SterrenwachtFeature.payloads(registrar);
        nl.juiced.guhs.feature.ballon.BallonFeature.payloads(registrar);
        nl.juiced.guhs.feature.kamperen.KamperenFeature.payloads(registrar);
        nl.juiced.guhs.feature.knuffelbad.KnuffelbadFeature.payloads(registrar);
        nl.juiced.guhs.feature.wereldleven.WereldlevenFeature.payloads(registrar);
        nl.juiced.guhs.feature.piep.PiepFeature.payloads(registrar);   // 2.8.1 Piep
        // --- 2.9 (De Grote Guhspelen): the shared framework first, then the features ---
        nl.juiced.guhs.feature.spelen.SpelenFeature.payloads(registrar);
        nl.juiced.guhs.feature.kleding.KledingFeature.payloads(registrar);
        nl.juiced.guhs.feature.gids.GidsFeature.payloads(registrar);
        nl.juiced.guhs.feature.titels.TitelsFeature.payloads(registrar);   // 1.2.6: the titles
        nl.juiced.guhs.feature.sjoelen.SjoelenFeature.payloads(registrar);
        nl.juiced.guhs.feature.doolhof.DoolhofFeature.payloads(registrar);
        nl.juiced.guhs.feature.katapult.KatapultFeature.payloads(registrar);
        nl.juiced.guhs.feature.knabbelspelen.KnabbelspelenFeature.payloads(registrar);
        nl.juiced.guhs.feature.guhpolder.GuhpolderFeature.payloads(registrar);
        nl.juiced.guhs.feature.elftocht.ElftochtFeature.payloads(registrar);
        nl.juiced.guhs.feature.circuit.CircuitFeature.payloads(registrar);
        nl.juiced.guhs.feature.beroepen.BeroepenFeature.payloads(registrar);
        // --- 2.10 (Lieve vadsjes van elkaar) ---
        nl.juiced.guhs.feature.band.BandFeature.payloads(registrar);
        nl.juiced.guhs.feature.huisje.HuisjeFeature.payloads(registrar);
        nl.juiced.guhs.feature.klusjes.KlusjesFeature.payloads(registrar);
        nl.juiced.guhs.feature.speelgoed.SpeelgoedFeature.payloads(registrar);
        nl.juiced.guhs.feature.guhkamer.GuhkamerFeature.payloads(registrar);
        nl.juiced.guhs.feature.samen.SamenFeature.payloads(registrar);
        nl.juiced.guhs.feature.favorietjes.FavorietjesFeature.payloads(registrar);
        // --- 3.0 (Guhverhalen) ---
        nl.juiced.guhs.feature.verhaal.VerhaalFeature.payloads(registrar);
        nl.juiced.guhs.feature.timmerguh.TimmerguhFeature.payloads(registrar);
        nl.juiced.guhs.feature.balto.BaltoFeature.payloads(registrar);
        nl.juiced.guhs.feature.baltoslee.BaltoSleeFeature.payloads(registrar);
        nl.juiced.guhs.feature.mewtwo.MewtwoFeature.payloads(registrar);
        nl.juiced.guhs.feature.hemel.HemelFeature.payloads(registrar);
        nl.juiced.guhs.feature.guhwaii.GuhwaiiFeature.payloads(registrar);
        nl.juiced.guhs.feature.guhwaiispellen.GuhwaiiSpellenFeature.payloads(registrar);
        nl.juiced.guhs.feature.vogels.VogelsFeature.payloads(registrar);
        nl.juiced.guhs.feature.waterdiertjes.WaterdiertjesFeature.payloads(registrar);
        nl.juiced.guhs.feature.landdiertjes.LanddiertjesFeature.payloads(registrar);
        // --- 1.2.0 ---
        nl.juiced.guhs.feature.weerder.WeerderFeature.payloads(registrar);
        nl.juiced.guhs.feature.bio.BioFeature.payloads(registrar);   // biomes3
        nl.juiced.guhs.feature.park.ParkFeature.payloads(registrar);   // 1.4.2
        // --- guhpixel ---
        nl.juiced.guhs.feature.guhpixel.GuhpixelFeature.payloads(registrar);
        // --- bbq2 ---
        nl.juiced.guhs.feature.vadskracht.VadskrachtFeature.payloads(registrar);
        nl.juiced.guhs.feature.wereld.WereldFeature.payloads(registrar);
        nl.juiced.guhs.feature.bank.BankFeature.payloads(registrar);
        nl.juiced.guhs.feature.techbron.TechbronFeature.payloads(registrar);
        nl.juiced.guhs.feature.techbuis.TechbuisFeature.payloads(registrar);
        nl.juiced.guhs.feature.techmachine.TechmachineFeature.payloads(registrar);
        nl.juiced.guhs.feature.techsaus.TechsausFeature.payloads(registrar);
        nl.juiced.guhs.feature.techbezorg.TechbezorgFeature.payloads(registrar);
        nl.juiced.guhs.feature.techklus.TechklusFeature.payloads(registrar);
        nl.juiced.guhs.feature.techquest.TechquestFeature.payloads(registrar);
        nl.juiced.guhs.feature.paleizen.PaleizenFeature.payloads(registrar);
        nl.juiced.guhs.feature.bestaand.BestaandFeature.payloads(registrar);
        nl.juiced.guhs.feature.fossielmijn.FossielmijnFeature.payloads(registrar);
        nl.juiced.guhs.feature.sausdieren.SausdierenFeature.payloads(registrar);
        nl.juiced.guhs.feature.campingmarkt.CampingmarktFeature.payloads(registrar);
        nl.juiced.guhs.feature.torenpeper.TorenpeperFeature.payloads(registrar);
        nl.juiced.guhs.feature.ring.RingFeature.payloads(registrar);
        nl.juiced.guhs.feature.ringh1.RingH1Feature.payloads(registrar);
        nl.juiced.guhs.feature.ringh2.RingH2Feature.payloads(registrar);
        nl.juiced.guhs.feature.ringh3.RingH3Feature.payloads(registrar);
        nl.juiced.guhs.feature.ringh4.RingH4Feature.payloads(registrar);
        nl.juiced.guhs.feature.ringh5.RingH5Feature.payloads(registrar);
        nl.juiced.guhs.feature.ringh6.RingH6Feature.payloads(registrar);
        nl.juiced.guhs.feature.ringsausuman.RingSausumanFeature.payloads(registrar);
        nl.juiced.guhs.feature.guhrio.GuhrioFeature.payloads(registrar);
        nl.juiced.guhs.feature.guhriow1.GuhrioW1Feature.payloads(registrar);
        nl.juiced.guhs.feature.guhriow2.GuhrioW2Feature.payloads(registrar);
        nl.juiced.guhs.feature.guhriow3.GuhrioW3Feature.payloads(registrar);
        nl.juiced.guhs.feature.guhriobeloning.GuhrioBeloningFeature.payloads(registrar);
        nl.juiced.guhs.feature.ringknipoog.RingKnipoogFeature.payloads(registrar);
        nl.juiced.guhs.feature.guhpad.GuhpadFeature.payloads(registrar);   // --- verhalenpad: het Guhpad ---
        nl.juiced.guhs.feature.oudescenes.OudeScenesFeature.payloads(registrar);   // bbq2 verhalenpad: oude-scenes
        nl.juiced.guhs.feature.snuffel.SnuffelFeature.payloads(registrar);   // verhalenpad: snuffel-kern
        nl.juiced.guhs.feature.snuffelsteiger.SnuffelsteigerFeature.payloads(registrar);   // verhalenpad: snuffel-steiger
        nl.juiced.guhs.feature.ringvlucht.RingVluchtFeature.payloads(registrar);   // 1.4.2: the Rookguh-vlucht of the Knabbelring
        nl.juiced.guhs.feature.safari.SafariFeature.payloads(registrar);   // 1.6.0 Op Safari!
        nl.juiced.guhs.feature.bouwhulp.BouwhulpFeature.payloads(registrar);   // 1.6.0 deel 2: de Bouwhulp
        nl.juiced.guhs.feature.bouwhulp.GereedschapFeature.payloads(registrar);   // 1.6.0 deel 2 F9
        nl.juiced.guhs.feature.mijnhulp.MijnhulpFeature.payloads(registrar);   // 1.7.0 Onder de Wol: the Wolkenliftje's ride
        nl.juiced.guhs.feature.grotspellen.GrotSpellenFeature.payloads(registrar);   // 1.7.0 Onder de Wol: the glimworm jar on your back
        nl.juiced.guhs.feature.blub.BlubFeature.payloads(registrar);   // 1.8.0: the Blub-guh's menu
        nl.juiced.guhs.feature.dexdromen.DexDromenFeature.payloads(registrar);   // 1.8.0: the Blub-meterkaart (Guhdex)
        nl.juiced.guhs.feature.weer.WeerFeature.payloads(registrar);   // 1.8.0: the Weer vadser's zones and menu
        nl.juiced.guhs.feature.droomsfeer.DroomsfeerFeature.payloads(registrar);   // 1.8.0: the soft dream fade
        nl.juiced.guhs.feature.kermiskraam.KermisKraamFeature.payloads(registrar);   // 1.8.1: the game stalls
        nl.juiced.guhs.feature.droomwinkel.DroomWinkelFeature.payloads(registrar);   // 1.8.0: the droomwinkeltje's screen and buys
        nl.juiced.guhs.feature.snoesverhaal.SnoesVerhaalFeature.payloads(registrar);   // 1.8.0 playtest: Snoes' story HUD
        nl.juiced.guhs.feature.hamsterbuis.HamsterbuisFeature.payloads(registrar);   // 1.8.0: the hamsterbuis station's screen
        nl.juiced.guhs.feature.erfenis.ErfenisFeature.payloads(registrar);   // 1.9 POC: De Erfenis
        nl.juiced.guhs.feature.erfenis.kaart.KaartFeature.payloads(registrar);   // 1.9 POC: De Erfenis, de wereldkaart
        nl.juiced.guhs.feature.erfenis.sherlock.SherlockFeature.payloads(registrar);   // 1.9: De Erfenis, het Sherlock-verhaal
        nl.juiced.guhs.feature.erfenis.ftb.ErfenisFtbFeature.payloads(registrar);   // 1.9 Een opknapper!: FTB (overview/map opened)
        nl.juiced.guhs.feature.vadsrijk.VadsrijkFeature.payloads(registrar);   // 1.10 Het Vadsrijk
        nl.juiced.guhs.feature.guhwinter.GuhwinterFeature.payloads(registrar);   // 1.10.10 Guhwinter
        nl.juiced.guhs.feature.guhscape.GuhscapeFeature.payloads(registrar);   // 1.14 Guhscape POC: kern
        nl.juiced.guhs.feature.guhscape.ui.GsUiFeature.payloads(registrar);   // 1.14 Guhscape POC, slice ui
        nl.juiced.guhs.feature.guhscape.muziek.GsMuziekFeature.payloads(registrar);   // 1.14 Guhscape: area music
        nl.juiced.guhs.feature.guhscape.poppetje.GsPoppetjeFeature.payloads(registrar);   // 1.14 Guhscape, slice poppetje
        nl.juiced.guhs.feature.guhscape.instellingen.GsInstellingenFeature.payloads(registrar);   // 1.14 Guhscape golf 3: instellingen
        nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschool.payloads(registrar);   // 1.14 Guhscape golf 3: Guhschool
        nl.juiced.guhs.feature.guhscape.skill.dorp.DorpFeature.payloads(registrar);   // 1.14 Guhscape golf 3, skills-dorp
        nl.juiced.guhs.feature.guhscape.skill.bos.GsBos.payloads(registrar);   // 1.14 Guhscape golf 3, skills-bos
        nl.juiced.guhs.feature.guhscape.quest.GsQuestFeature.payloads(registrar);   // 1.14 Guhscape golf 3: quests
        nl.juiced.guhs.feature.guhscape.skill.berg.GsBerg.payloads(registrar);   // 1.14 Guhscape golf 3, skills-berg (make screen)
        nl.juiced.guhs.feature.guhscape.ritme.RitmeFeature.payloads(registrar);   // 1.14 Guhscape golf 3: ritme arena
        nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtFeature.payloads(registrar);   // 1.14 Guhscape golf 3: gevecht
        nl.juiced.guhs.feature.guhscape.riool.RioolFeature.payloads(registrar);   // 1.14 Guhscape golf 3: riool + Rattenkoning
        nl.juiced.guhs.feature.guhscape.baas.BaasFeature.payloads(registrar);   // 1.14 Guhscape golf 4: bazenA
        nl.juiced.guhs.feature.guhscape.baas2.Baas2Feature.payloads(registrar);   // 1.14 Guhscape golf 4, bazenB: boss bar + counter
        nl.juiced.guhs.feature.guhscape.baas3.Baas3Feature.payloads(registrar);   // 1.14 Guhscape golf 4: bazenC
    }

    public static void creative(Consumer<ItemStack> output) {
        nl.juiced.guhs.feature.beauty.BeautyFeature.creative(output);
        nl.juiced.guhs.feature.race.RaceFeature.creative(output);
        nl.juiced.guhs.feature.meppen.MeppenFeature.creative(output);
        nl.juiced.guhs.feature.disco.DiscoFeature.creative(output);
        nl.juiced.guhs.feature.golf.GolfFeature.creative(output);
        nl.juiced.guhs.feature.smul.SmulFeature.creative(output);
        nl.juiced.guhs.feature.vissen.VissenFeature.creative(output);
        nl.juiced.guhs.feature.eilanden.EilandenFeature.creative(output);
        nl.juiced.guhs.feature.kaasmijn.KaasmijnFeature.creative(output);
        nl.juiced.guhs.feature.bibliotheek.BibliotheekFeature.creative(output);
        nl.juiced.guhs.feature.evenementen.EvenementenFeature.creative(output);
        nl.juiced.guhs.feature.emotes.EmotesFeature.creative(output);
        nl.juiced.guhs.feature.onderwater.OnderwaterFeature.creative(output);
        nl.juiced.guhs.feature.guheinde.GuheindeFeature.creative(output);
        nl.juiced.guhs.feature.einde2.Einde2.creative(output);   // einde2: the Guheinde expansion, see feature/einde2/Einde2
        nl.juiced.guhs.feature.vadsrijk.ftb.VrFtbRegistry.creative(output);   // Y-FTB: the deco rewards of the FTB chapter Het Vadsrijk
        nl.juiced.guhs.feature.safari.camera.CameraFeature.creative(output);   // 1.6.0 Op Safari! S1: the safari camera
        nl.juiced.guhs.feature.gatenkaas.GatenkaasFeature.creative(output);
        nl.juiced.guhs.feature.kaasmoeras.KaasmoerasFeature.creative(output);
        nl.juiced.guhs.feature.vadswoud.VadswoudFeature.creative(output);
        nl.juiced.guhs.feature.barbecuether.BarbecuetherFeature.creative(output);
        nl.juiced.guhs.feature.spiesburcht.SpiesburchtFeature.creative(output);
        // --- 2.8 (Knuffeldal) ---
        nl.juiced.guhs.feature.knuffeldal.KnuffeldalFeature.creative(output);
        nl.juiced.guhs.feature.bakkerij.BakkerijFeature.creative(output);
        nl.juiced.guhs.feature.creche.CrecheFeature.creative(output);
        nl.juiced.guhs.feature.theehuis.TheehuisFeature.creative(output);
        nl.juiced.guhs.feature.kapper.KapperFeature.creative(output);
        nl.juiced.guhs.feature.boerderij.BoerderijFeature.creative(output);
        nl.juiced.guhs.feature.tuintjes.TuintjesFeature.creative(output);
        nl.juiced.guhs.feature.sterrenwacht.SterrenwachtFeature.creative(output);
        nl.juiced.guhs.feature.ballon.BallonFeature.creative(output);
        nl.juiced.guhs.feature.kamperen.KamperenFeature.creative(output);
        nl.juiced.guhs.feature.knuffelbad.KnuffelbadFeature.creative(output);
        nl.juiced.guhs.feature.wereldleven.WereldlevenFeature.creative(output);
        nl.juiced.guhs.feature.piep.PiepFeature.creative(output);   // 2.8.1 Piep
        // --- 2.9 (De Grote Guhspelen): the shared framework first, then the features ---
        nl.juiced.guhs.feature.spelen.SpelenFeature.creative(output);
        nl.juiced.guhs.feature.kleding.KledingFeature.creative(output);
        nl.juiced.guhs.feature.gids.GidsFeature.creative(output);
        nl.juiced.guhs.feature.sjoelen.SjoelenFeature.creative(output);
        nl.juiced.guhs.feature.doolhof.DoolhofFeature.creative(output);
        nl.juiced.guhs.feature.katapult.KatapultFeature.creative(output);
        nl.juiced.guhs.feature.knabbelspelen.KnabbelspelenFeature.creative(output);
        nl.juiced.guhs.feature.guhpolder.GuhpolderFeature.creative(output);
        nl.juiced.guhs.feature.elftocht.ElftochtFeature.creative(output);
        nl.juiced.guhs.feature.circuit.CircuitFeature.creative(output);
        nl.juiced.guhs.feature.beroepen.BeroepenFeature.creative(output);
        // --- 2.10 (Lieve vadsjes van elkaar) ---
        nl.juiced.guhs.feature.band.BandFeature.creative(output);
        nl.juiced.guhs.feature.huisje.HuisjeFeature.creative(output);
        nl.juiced.guhs.feature.klusjes.KlusjesFeature.creative(output);
        nl.juiced.guhs.feature.speelgoed.SpeelgoedFeature.creative(output);
        nl.juiced.guhs.feature.guhkamer.GuhkamerFeature.creative(output);
        nl.juiced.guhs.feature.samen.SamenFeature.creative(output);
        nl.juiced.guhs.feature.favorietjes.FavorietjesFeature.creative(output);
        // --- 3.0 (Guhverhalen) ---
        nl.juiced.guhs.feature.verhaal.VerhaalFeature.creative(output);
        nl.juiced.guhs.feature.timmerguh.TimmerguhFeature.creative(output);
        nl.juiced.guhs.feature.balto.BaltoFeature.creative(output);
        nl.juiced.guhs.feature.baltoslee.BaltoSleeFeature.creative(output);
        nl.juiced.guhs.feature.mewtwo.MewtwoFeature.creative(output);
        nl.juiced.guhs.feature.hemel.HemelFeature.creative(output);
        nl.juiced.guhs.feature.guhwaii.GuhwaiiFeature.creative(output);
        nl.juiced.guhs.feature.guhwaiispellen.GuhwaiiSpellenFeature.creative(output);
        nl.juiced.guhs.feature.vogels.VogelsFeature.creative(output);
        nl.juiced.guhs.feature.waterdiertjes.WaterdiertjesFeature.creative(output);
        nl.juiced.guhs.feature.landdiertjes.LanddiertjesFeature.creative(output);
        // --- 1.2.0 ---
        nl.juiced.guhs.feature.weerder.WeerderFeature.creative(output);
        // --- 1.2.5 ---
        nl.juiced.guhs.feature.guhoven.GuhovenFeature.creative(output);
        // --- 1.2.8: het Bleekwoud ---
        nl.juiced.guhs.feature.bleekwoud.BleekwoudFeature.creative(output);
        nl.juiced.guhs.feature.bio.BioFeature.creative(output);   // biomes3
        nl.juiced.guhs.feature.park.ParkFeature.creative(output);   // 1.4.2
        nl.juiced.guhs.feature.safari.lobby.SafariLobby.creative(output);   // 1.6.0 Op Safari! S2
        // --- guhpixel ---
        nl.juiced.guhs.feature.guhpixel.GuhpixelFeature.creative(output);
        nl.juiced.guhs.feature.guhscape.GuhscapeFeature.creative(output);   // 1.14 Guhscape POC: the retro guh-pc
        nl.juiced.guhs.feature.guhscape.stad.GsStad.creative(output);   // 1.14 Guhscape, slice stad: the dakoortje
        nl.juiced.guhs.feature.guhscape.quest.GsQuestFeature.creative(output);   // 1.14 Guhscape golf 3: the quests' gs_* items
        // --- bbq2 ---
        nl.juiced.guhs.feature.vadskracht.VadskrachtFeature.creative(output);
        nl.juiced.guhs.feature.wereld.WereldFeature.creative(output);
        nl.juiced.guhs.feature.bank.BankFeature.creative(output);
        nl.juiced.guhs.feature.techbron.TechbronFeature.creative(output);
        nl.juiced.guhs.feature.techbuis.TechbuisFeature.creative(output);
        nl.juiced.guhs.feature.techmachine.TechmachineFeature.creative(output);
        nl.juiced.guhs.feature.techsaus.TechsausFeature.creative(output);
        nl.juiced.guhs.feature.vadsbasis.VadsbasisFeature.creative(output);
        nl.juiced.guhs.feature.techbezorg.TechbezorgFeature.creative(output);
        nl.juiced.guhs.feature.techklus.TechklusFeature.creative(output);
        nl.juiced.guhs.feature.techquest.TechquestFeature.creative(output);
        nl.juiced.guhs.feature.paleizen.PaleizenFeature.creative(output);
        nl.juiced.guhs.feature.bestaand.BestaandFeature.creative(output);
        nl.juiced.guhs.feature.fossielmijn.FossielmijnFeature.creative(output);
        nl.juiced.guhs.feature.sausdieren.SausdierenFeature.creative(output);
        nl.juiced.guhs.feature.campingmarkt.CampingmarktFeature.creative(output);
        nl.juiced.guhs.feature.torenpeper.TorenpeperFeature.creative(output);
        nl.juiced.guhs.feature.ring.RingFeature.creative(output);
        nl.juiced.guhs.feature.ringh1.RingH1Feature.creative(output);
        nl.juiced.guhs.feature.ringh2.RingH2Feature.creative(output);
        nl.juiced.guhs.feature.ringh3.RingH3Feature.creative(output);
        nl.juiced.guhs.feature.ringh4.RingH4Feature.creative(output);
        nl.juiced.guhs.feature.ringh5.RingH5Feature.creative(output);
        nl.juiced.guhs.feature.ringh6.RingH6Feature.creative(output);
        nl.juiced.guhs.feature.ringsausuman.RingSausumanFeature.creative(output);
        nl.juiced.guhs.feature.guhrio.GuhrioFeature.creative(output);
        nl.juiced.guhs.feature.guhriow1.GuhrioW1Feature.creative(output);
        nl.juiced.guhs.feature.guhriow2.GuhrioW2Feature.creative(output);
        nl.juiced.guhs.feature.guhriow3.GuhrioW3Feature.creative(output);
        nl.juiced.guhs.feature.guhriobeloning.GuhrioBeloningFeature.creative(output);
        nl.juiced.guhs.feature.ringknipoog.RingKnipoogFeature.creative(output);
        nl.juiced.guhs.feature.guhpad.GuhpadFeature.creative(output);   // --- verhalenpad: het Guhpad ---
        nl.juiced.guhs.feature.oudescenes.OudeScenesFeature.creative(output);   // bbq2 verhalenpad: oude-scenes
        nl.juiced.guhs.feature.snuffel.SnuffelFeature.creative(output);   // verhalenpad: snuffel-kern
        nl.juiced.guhs.feature.snuffelsteiger.SnuffelsteigerFeature.creative(output);   // verhalenpad: snuffel-steiger
        nl.juiced.guhs.feature.ringvlucht.RingVluchtFeature.creative(output);   // 1.4.2: the Rookguh-vlucht of the Knabbelring
        nl.juiced.guhs.feature.safari.spullen.SafariSpullen.creative(output);   // 1.6.0 Op Safari! S6: safari blocks + items
        nl.juiced.guhs.feature.safari.kriebel.KriebelBlokken.creative(output);   // round 4 L3: Kriebelhuis + lobby blocks
        nl.juiced.guhs.feature.safari.verblijf.VerblijfFeature.creative(output);   // 1.6.0 Op Safari! S5: verblijfsborden, toys
        nl.juiced.guhs.feature.safari.quests.SafariQuests.creative(output);   // 1.6.0 Op Safari! S4
        nl.juiced.guhs.feature.bouwhulp.BouwhulpFeature.creative(output);   // 1.6.0 deel 2: de Bouwhulp
        nl.juiced.guhs.feature.onderwol.OnderWolFeature.creative(output);   // 1.7.0 Onder de Wol: layers, ores, cave plants
        nl.juiced.guhs.feature.toveren.ToverenFeature.creative(output);   // 1.7.0: Glinsteraltaar + Knuffelboekenkast
        nl.juiced.guhs.feature.mijnhulp.MijnhulpFeature.creative(output);   // 1.7.0 Onder de Wol: the mining helpers
        nl.juiced.guhs.feature.guhvillagers.GuhVillagersFeature.creative(output);   // 1.7.0: the four workstations
        nl.juiced.guhs.feature.mijnhuisje.MijnhuisjeFeature.creative(output);   // 1.7.0 Onder de Wol: the Mijn-guhhuisje, the Rugzakzadel
        nl.juiced.guhs.feature.grotspellen.GrotSpellenFeature.creative(output);   // 1.7.0 Onder de Wol: the cave games' coins, blocks and deco
        nl.juiced.guhs.feature.mijnspellen.MijnspellenFeature.creative(output);   // 1.7.0 Onder de Wol: Karretjes-wissels + Kegelgrot (minigames2)
        nl.juiced.guhs.feature.techbeurs.TechbeursFeature.creative(output);   // 1.7.0 (ronde 45-47): the Vadslamp
        nl.juiced.guhs.feature.vksurvival.VkFeature.creative(output);   // Z7-survival 1.11: survival vadskracht T1-T3
        nl.juiced.guhs.feature.blub.BlubFeature.creative(output);   // 1.8.0: the Blub-guh spawn egg
        nl.juiced.guhs.feature.weer.WeerFeature.creative(output);   // 1.8.0: the Weer vadser and the weerpotjes
        nl.juiced.guhs.feature.droomblokken.DroomblokkenFeature.creative(output);   // 1.8.0: droomzand and the dream blocks
        nl.juiced.guhs.feature.dromen.DromenFeature.creative(output);   // 1.8.0: doos met knabbels, kattenhuisjes, droomkussen
        nl.juiced.guhs.feature.slaapzorg.SlaapzorgFeature.creative(output);   // 1.8.0: the slaapkamer-set, maannachtlampjes, krabpalen
        nl.juiced.guhs.feature.bedden.BeddenFeature.creative(output);   // 1.8.0: the beds
        nl.juiced.guhs.feature.droomwezens.DroomwezensFeature.creative(output);   // 1.8.0: sterrenvisje, its bucket, glas met een restje
        nl.juiced.guhs.feature.droomplein.DroompleinFeature.creative(output);   // 1.8.0: the Droomplein's brievenbusjes and droomwekker
        nl.juiced.guhs.feature.sterrenveld.SterrenveldFeature.creative(output);   // 1.8.0: the stuiterkussens
        nl.juiced.guhs.feature.droomzand.DroomzandFeature.creative(output);   // 1.10.10: the droomzandhoopje
        nl.juiced.guhs.feature.molentje.MolentjeFeature.creative(output);   // 1.8.0: molentandwieltje, blaaskussentje, molenwieken
        nl.juiced.guhs.feature.zingendeweide.ZingendeWeideFeature.creative(output);   // 1.8.0: De Zingende Weide's blocks
        nl.juiced.guhs.feature.droomspul.DroomspulFeature.creative(output);   // 1.8.0: verhuis-/schoenen-/pizzadoos, zeepje, sterlampje, fotootje
        nl.juiced.guhs.feature.frituur.FrituurFeature.creative(output);   // 1.8.1: de frituurlijn
        nl.juiced.guhs.feature.snackbar.SnackbarFeature.creative(output);
        nl.juiced.guhs.feature.rozegraan.RozegraanFeature.creative(output);   // 1.8.0: roze graan
        nl.juiced.guhs.feature.kaaskas.KaaskasFeature.creative(output);   // 1.8.0 vadskracht: Kaaskas + sorteerband
        nl.juiced.guhs.feature.slaapkleding.SlaapkledingFeature.creative(output);   // 1.8.0: sleepy clothes + droompyjama   // 1.8.0: the droomkistje
        nl.juiced.guhs.feature.kermisritten2.Ritten2Feature.creative(output);   // 1.8.1: the two ride anchors
        nl.juiced.guhs.feature.droomweer.DroomweerFeature.creative(output);   // 1.8.0: the droomkistje
        nl.juiced.guhs.feature.koepel.KoepelFeature.creative(output);   // 1.8.0: de Koepel
        nl.juiced.guhs.feature.fossiel.FossielFeature.creative(output);   // 1.8.0: de Fossiel-broedmachine and the fossils
        nl.juiced.guhs.feature.raket.RaketFeature.creative(output);   // 1.8.0 Vadskracht: the Kaasraket
        nl.juiced.guhs.feature.kermiskraam.KermisKraamFeature.creative(output);   // 1.8.1: the kermis stalls and their food
        nl.juiced.guhs.feature.kermisritten.KermisrittenFeature.creative(output);   // 1.8.1: the turning kermis rides
        nl.juiced.guhs.feature.droomwinkel.DroomWinkelFeature.creative(output);   // 1.8.0: the droomkraampje
        nl.juiced.guhs.feature.dirigent.DirigentFeature.creative(output);   // 1.8.0: the dirigeerstokjes
        nl.juiced.guhs.feature.vliegdroom.VliegdroomFeature.creative(output);   // 1.8.0 uitbreiding: the Vlieg-diploma
        nl.juiced.guhs.feature.droomwolkje.DroomwolkjeFeature.creative(output);   // 1.8.0: the "Mijn droomwolkje" brievenbusje
        nl.juiced.guhs.feature.hamsterbuis.HamsterbuisFeature.creative(output);   // 1.8.0: Hamsterknooppunt + hamsterbuis station
        nl.juiced.guhs.feature.centrale.CentraleFeature.creative(output);   // 1.8.0 (vadskracht): de Mega-knuffelcentrale
        nl.juiced.guhs.feature.fabriek.FabriekFeature.creative(output);   // 1.8.0 (vadskracht): de Fabriekshal
        nl.juiced.guhs.feature.erfenis.sherlock.SherlockFeature.creative(output);   // 1.9: Sherlocks vergrootglas
        nl.juiced.guhs.feature.erfenis.ErfenisFeature.creative(output);   // 1.10.10: the Guhdansje music disc
        nl.juiced.guhs.feature.slijmhuisje.SlijmhuisjeFeature.creative(output);   // 1.10.10: Het Slijmhuisje
        nl.juiced.guhs.feature.guhwinter.GuhwinterFeature.creative(output);   // 1.10.10 Guhwinter
    }

    /** Things the minigames only lend you (tools/make_v2.py: the item tag guhs:loaned): they never go into storage. */
    public static final TagKey<Item> LOANED = TagKey.create(Registries.ITEM, nl.juiced.guhs.Guhs.id("loaned"));

    /** Is this a loaned item (a golf club, a fishing rod, a smul bowl, a mep hammer, a leenhouweel...)? */
    public static boolean isLoaned(ItemStack stack) {
        return !stack.isEmpty() && stack.is(LOANED);
    }

    @Nullable
    public static NpcRole role(GuhNpcEntity.Kind kind) {
        return switch (kind) {
            case SHOWGUH -> nl.juiced.guhs.feature.beauty.BeautyFeature.role();
            case RACEGUH -> nl.juiced.guhs.feature.race.RaceFeature.role();
            case MEPGUH -> nl.juiced.guhs.feature.meppen.MeppenFeature.role();
            case DJGUH -> nl.juiced.guhs.feature.disco.DiscoFeature.role();
            case GOLFGUH -> nl.juiced.guhs.feature.golf.GolfFeature.role();
            case SMULGUH -> nl.juiced.guhs.feature.smul.SmulFeature.role();
            case VISGUH -> nl.juiced.guhs.feature.vissen.VissenFeature.role();
            case MIJNGUH -> nl.juiced.guhs.feature.kaasmijn.KaasmijnFeature.role();
            case BIBLIOTHECARIS -> nl.juiced.guhs.feature.bibliotheek.BibliotheekFeature.role();
            case ZEEMEERGUH -> nl.juiced.guhs.feature.onderwater.OnderwaterFeature.role();
            case BOSWACHTERGUH -> nl.juiced.guhs.feature.vadswoud.VadswoudFeature.boswachterguh();
            case KNABBELPLUKKER -> nl.juiced.guhs.feature.vadswoud.VadswoudFeature.knabbelplukker();
            case GRILLGUH -> nl.juiced.guhs.feature.barbecuether.BarbecuetherFeature.role();
            // --- 2.8 (Knuffeldal) ---
            case BURGEMEESTERGUH -> nl.juiced.guhs.feature.knuffeldal.KnuffeldalFeature.burgemeester();
            case COCOTJE -> nl.juiced.guhs.feature.knuffeldal.KnuffeldalFeature.cocotje();
            case BAKKERGUH -> nl.juiced.guhs.feature.bakkerij.BakkerijFeature.role();
            case JUF_KNUFFEL -> nl.juiced.guhs.feature.creche.CrecheFeature.role();
            case THEEGUH -> nl.juiced.guhs.feature.theehuis.TheehuisFeature.role();
            case KAPPERGUH -> nl.juiced.guhs.feature.kapper.KapperFeature.role();
            case BOERINNEGUH -> nl.juiced.guhs.feature.boerderij.BoerderijFeature.role();
            case STERRENKIJKERGUH -> nl.juiced.guhs.feature.sterrenwacht.SterrenwachtFeature.role();
            case BALLONGUH -> nl.juiced.guhs.feature.ballon.BallonFeature.role();
            case OPA_GUH -> nl.juiced.guhs.feature.kamperen.KamperenFeature.role();
            case BADMEESTERGUH -> nl.juiced.guhs.feature.knuffelbad.KnuffelbadFeature.role();
            // --- 2.9 (De Grote Guhspelen) ---
            case SJOELGUH -> nl.juiced.guhs.feature.sjoelen.SjoelenFeature.role();
            case DOOLHOFGUH -> nl.juiced.guhs.feature.doolhof.DoolhofFeature.role();
            case KATAPULTGUH -> nl.juiced.guhs.feature.katapult.KatapultFeature.role();
            case SPELLEIDERGUH -> nl.juiced.guhs.feature.knabbelspelen.KnabbelspelenFeature.role();
            case SCHAATSMEESTERGUH -> nl.juiced.guhs.feature.elftocht.ElftochtFeature.schaatsmeester();
            case STEMPELGUH -> nl.juiced.guhs.feature.elftocht.ElftochtFeature.stempelguh();
            case CIRCUITGUH -> nl.juiced.guhs.feature.circuit.CircuitFeature.role();
            case BRANDWEERGUH, POLITIEGUH, APOTHEKERGUH, BOUWVAKKERGUH -> nl.juiced.guhs.feature.beroepen.BeroepenFeature.role(kind);
            default -> nl.juiced.guhs.feature.verhaal.NpcRollen.rol(kind);   // 3.0: the story characters (null for older kinds)
        };
    }

    private Features() {
    }
}
