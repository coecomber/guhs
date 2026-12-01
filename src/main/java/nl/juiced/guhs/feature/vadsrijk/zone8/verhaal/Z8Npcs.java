package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import static nl.juiced.guhs.entity.GuhClothes.*;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef.Gedrag;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPlekken;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;

/**
 * The people of Het Ridderrijk (VERHAAL 11): the field and De Driesprong, the three ordes, the Das, the sword, the pension, the eight
 * outposts, the hidden Orde van de Mol, the strip. Names, lines and "where": tools/vadsrijk/zone8/verhaal8_npcs.py; spots:
 * {@link Z8VerhaalPlekken}; who sees whom: {@link Z8Zicht}. The raid's two guhs (z8raid_*) are the raid slice's.
 */
public final class Z8Npcs {
    private static boolean klaar;

    private Z8Npcs() {
    }

    private static void npc(String id, float yaw, GuhVariant v, Gedrag g, @Nullable String rol, float maat, GuhClothes... kleren) {
        BlockPos plek = Z8VerhaalPlekken.NPC.get(id);
        if (plek == null) {
            throw new IllegalStateException("no spot for zone-8 npc " + id);
        }
        Npcs.voegToe(new NpcDef(id, plek, yaw, v, List.of(kleren), g, rol, maat));
        if (Z8Zicht.ids().contains(id)) {
            Npcs.soort(id, Z8Figuren.GUH);
        }
    }

    private static void npc(String id, float yaw, GuhVariant v, Gedrag g, GuhClothes... kleren) {
        npc(id, yaw, v, g, null, 1f, kleren);
    }

    /** A guh that the wezens slice draws with its own model (client.Z8NpcRenderer, by npc id): no clothes, the size is the click box. */
    private static void uiterlijk(String id, float yaw, float maat) {
        npc(id, yaw, GuhVariant.NORMAL, Gedrag.STAAN, null, maat);
    }

    /** A figure with its own model (Z8Figuren). */
    private static void figuur(String id, String soort, float yaw, Gedrag g) {
        npc(id, yaw, GuhVariant.NORMAL, g, null, 1f);
        Npcs.soort(id, Z8Figuren.TYPES.get(soort));
    }

    public static synchronized void init() {
        if (klaar) {
            return;
        }
        klaar = true;
        NpcPlekken.NPC.putAll(Z8VerhaalPlekken.NPC);
        // (POIs only for the tracker: Z8Haken counts them itself, in story order, with its own radius)
        QuestPlek.POI.putAll(Z8VerhaalPlekken.POI);
        QuestPlek.GEBIED.putAll(Z8VerhaalPlekken.GEBIED_DOEL);
        NpcPlekken.GEBIED_DOEL.putAll(Z8VerhaalPlekken.GEBIED_DOEL);
        NpcPlekken.KAMPVUUR.putAll(Z8VerhaalPlekken.KAMPVUUR);

        // --- the field and De Driesprong -----------------------------------------------------------------------------------------------
        npc("z8_trompetje", 180, GuhVariant.GOLDEN, Gedrag.STAAN, null, 1.05f, VADSPARADE_SJAKO, VADSPARADE_JASJE, RED_BOWTIE);
        npc("z8_trompetje_poort", 90, GuhVariant.GOLDEN, Gedrag.STAAN, null, 1.05f, VADSPARADE_SJAKO, VADSPARADE_JASJE, RED_BOWTIE);
        npc("z8_dubbelkin", 90, GuhVariant.CHOCO, Gedrag.STAAN, null, 1.25f, BESTAAND_WACHTERSHELM, BESTAAND_WACHTERSMANTEL);
        npc("z8_uilke", 180, GuhVariant.OPA_GUH, Gedrag.ZITTEN, null, 1.05f, BIEB_HOED, BIEB_LEESBRIL, BIEB_VEST);
        npc("z8_minnestreel", 45, GuhVariant.MINT, Gedrag.STAAN, PIET_BERET, STRIPED_SWEATER, KNUS_SJAALTJE);
        npc("z8_verfje", 270, GuhVariant.SNOW, Gedrag.STAAN, PIET_BERET, OVERALLS);
        npc("z8_haverbuik", 90, GuhVariant.BOERINNEGUH, Gedrag.STAAN, "stal", 1.15f, BOERDERIJ_HOEDJE, OVERALLS, BOERDERIJ_ZAKDOEK);
        figuur("z8_dapper", "dapper", 0, Gedrag.STAAN);
        npc("z8_deukje", 180, GuhVariant.MIJNGUH, Gedrag.STAAN, "smid", 1.1f, KNIGHT_HELMET, GRILL_SCHORT);
        npc("z8_schuimkraag", 180, GuhVariant.BAKKERGUH, Gedrag.STAAN, null, 1.15f, SMUL_BAKKERSMUTS, SMUL_SCHORT);
        npc("z8_hinkepoot", 270, GuhVariant.STEMPELGUH, Gedrag.STAAN, KARRETJES_CONDUCTEURSPETJE, CAMPINGMARKT_RUGZAK);
        npc("z8_babbel", 90, GuhVariant.SNOW, Gedrag.STAAN, THEEMUTSJE, KNUS_SJAALTJE, HEART_GLASSES);
        npc("z8_meetlint", 90, GuhVariant.STERRENKIJKERGUH, Gedrag.STAAN, MONOCLE, SAFETY_VEST, TIMMER_GEREEDSCHAPSRIEM);
        npc("z8_juich", 180, GuhVariant.NORMAL, Gedrag.STAAN, PARTY_HAT, ORANGE_SHIRT, ELFTOCHT_SJAAL);
        npc("z8_juich_veld", 180, GuhVariant.NORMAL, Gedrag.STAAN, PARTY_HAT, ORANGE_SHIRT, ELFTOCHT_SJAAL);
        npc("z8_bavarois", 180, GuhVariant.BAKKERGUH, Gedrag.STAAN, BAKKERSMUTSJE, BAKKERSSCHORTJE, MEELSTRIKJE);
        npc("z8_mispoes", 0, GuhVariant.MINT, Gedrag.STAAN, BOSWACHTERSHOED, MIKAJAGER_VEST, EYEPATCH);
        npc("z8_handschoen", 180, GuhVariant.BOSWACHTERGUH, Gedrag.STAAN, SLAAPMASKER, BOSWACHTERSJAS);
        npc("z8_badkuip", 180, GuhVariant.BADMEESTERGUH, Gedrag.STAAN, null, 1.1f, BADMUTSJE, CIRCUIT_RACEPAK, RACEBRIL);
        npc("z8_schubje", 180, GuhVariant.THEEGUH, Gedrag.STAAN, null, 1.1f, GRILL_KOKSMUTS, GRILL_SCHORT, KNUS_SJAALTJE);
        npc("z8_stokbrood", 270, GuhVariant.BAKKERGUH, Gedrag.STAAN, CHEF_HAT, CHEF_JACKET);
        npc("z8_kantelaar", 180, GuhVariant.SNOW, Gedrag.STAAN, null, 1.05f, KNIGHT_HELMET, ROYAL_CAPE, MONOCLE);
        npc("z8_schatkist", 90, GuhVariant.GOLDEN, Gedrag.STAAN, KERMIS_HOED, MONOCLE, BLACK_BOWTIE);
        npc("z8_vaandelkramer", 180, GuhVariant.CHOCO, Gedrag.STAAN, "winkel", 1f, CAMPINGMARKT_HOEDJE, CAMPINGMARKT_HALSDOEK, VADSPARADE_JASJE);
        npc("z8_lint", 0, GuhVariant.BLOESEMGUH, Gedrag.STAAN, SHOWSTER_TIARA, SHOWSTER_SJERP, SHOWSTER_STRIK);
        // --- the Hert --------------------------------------------------------------------------------------------------------------------
        uiterlijk("z8_loof", 45, 1.6f);
        npc("z8_twijg", 135, GuhVariant.HERTGUHTJE, Gedrag.STAAN, null, 0.95f, BLOESEMKRANSJE, BOSWACHTERSJAS);
        npc("z8_mikpunt", 225, GuhVariant.MINT, Gedrag.STAAN, BOSWACHTERSHOED, BOSWACHTERSJAS, DETECTIVE_VERGROOTGLAS);
        npc("z8_suizebol", 225, GuhVariant.CHOCO, Gedrag.STAAN, RACEBRIL, KAPSEL_KUIFJE, KNUS_SJAALTJE);
        npc("z8_nootje", 135, GuhVariant.BEVERGUH, Gedrag.STAAN, null, 0.8f, KNAAGDIER_MUTS, CAMPINGMARKT_RUGZAK);
        npc("z8_hertwacht", 135, GuhVariant.MINT, Gedrag.STAAN, RING_ELFENMANTEL, BESTAAND_WACHTERSHELM);
        npc("z8_hertwacht_2", 135, GuhVariant.CHOCO, Gedrag.STAAN, RING_ELFENMANTEL, BESTAAND_WACHTERSHELM);
        npc("z8_hertwacht_3", 135, GuhVariant.NORMAL, Gedrag.STAAN, RING_ELFENMANTEL, BESTAAND_WACHTERSHELM);
        // --- the Zwaan -------------------------------------------------------------------------------------------------------------------
        uiterlijk("z8_odette", 100, 2.2f);
        npc("z8_satijn", 180, GuhVariant.SNOW, Gedrag.STAAN, SHOWSTER_TIARA, ROYAL_CAPE, KOORSTRIKJE);
        npc("z8_pirouet", 180, GuhVariant.SNOW, Gedrag.STAAN, KAPSEL_KNOTJES, GUHWAII_HULAROKJE, HEMEL_WOLKENVLEUGELTJES);
        npc("z8_komma", 90, GuhVariant.STERRENKIJKERGUH, Gedrag.ZITTEN, PIET_BERET, BIEB_LEESBRIL, KNUS_SJAALTJE);
        npc("z8_veerman", 90, GuhVariant.VISGUH, Gedrag.STAAN, RAIN_HAT, RAINCOAT);
        npc("z8_waterlelie", 0, GuhVariant.BLOESEMGUH, Gedrag.SLENTER, TUINHOEDJE, TUINSCHORTJE);
        // --- the Beer ----------------------------------------------------------------------------------------------------------------------
        uiterlijk("z8_bram", 0, 2.4f);
        npc("z8_omhelm", 180, GuhVariant.CHOCO, Gedrag.STAAN, null, 1.3f, KNIGHT_HELMET, KNIGHT_ARMOUR, WINTER_SCARF);
        npc("z8_bouillon", 0, GuhVariant.CHOCO, Gedrag.STAAN, null, 1.2f, CHEF_HAT, SMUL_SCHORT, KNUS_SJAALTJE);
        npc("z8_ketting", 270, GuhVariant.CHOCO, Gedrag.STAAN, null, 1.2f, BUILDER_HELMET, OVERALLS);
        npc("z8_zoutbaard", 180, GuhVariant.VISGUH, Gedrag.STAAN, null, 1.2f, PIRATE_HAT, VISVEST);
        npc("z8_branding", 180, GuhVariant.CHOCO, Gedrag.STAAN, null, 1.15f, RAIN_HAT, RAINCOAT, WINTER_SCARF);
        npc("z8_bertus", 90, GuhVariant.CHOCO, Gedrag.ZITTEN, null, 1.35f, SLAAPMUTSJE, SMUL_SLABBETJE);
        GuhClothes[][] beren = {{VISSERSHOEDJE, VISVEST}, {WINTER_SCARF, KNIGHT_ARMOUR}, {SMUL_SLABBETJE, BOERDERIJ_HOEDJE}, {GRILL_HALSDOEK, GRILL_SCHORT},
                {KNIGHT_HELMET, KNUS_SJAALTJE}, {THEEMUTSJE, KNUS_SJAALTJE}};
        for (int i = 1; i <= 6; i++) {
            npc("z8_knuffelbeer_" + i, i * 60, GuhVariant.CHOCO, Gedrag.SLENTER, null, 1.25f, beren[i - 1]);
        }
        // --- the Das -----------------------------------------------------------------------------------------------------------------------
        uiterlijk("z8_brie", 315, 2.2f);
        uiterlijk("z8_brie_na", 180, 2.2f);
        figuur("z8_streng", "streng_dicht", 90, Gedrag.STAAN);
        uiterlijk("z8_streng_na", 180, 1.8f);
        figuur("z8_keurig", "piekenier", 90, Gedrag.STAAN);
        figuur("z8_keurig_veld", "piekenier", 315, Gedrag.STAAN);
        figuur("z8_recht", "piekenier", 0, Gedrag.STAAN);
        figuur("z8_recht_veld", "piekenier", 315, Gedrag.STAAN);
        figuur("z8_stijf", "piekenier", 315, Gedrag.STAAN);
        npc("z8_grasmat", 90, GuhVariant.KRUIMEL_MIKA, Gedrag.STAAN, STRAW_HAT, TUINSCHORTJE);
        uiterlijk("z8_elf", 90, 1.7f);
        uiterlijk("z8_elf_na", 315, 1.7f);
        for (int i = 1; i <= 3; i++) {
            figuur("z8_knecht_" + i, "piekenier", 90 * i, Gedrag.STAAN);
        }
        // --- the sword, the pension, the outposts, the forest, the strip ---------------------------------------------------------------------
        npc("z8_korstje", 270, GuhVariant.GOLDEN, Gedrag.STAAN, null, 1.05f, BESTAAND_WACHTERSHELM, BAKKERSSCHORTJE);
        figuur("z8_gloei", "gloei", 180, Gedrag.STAAN);
        npc("z8_plakpoot", 180, GuhVariant.GOLDEN, Gedrag.STAAN, BZG_STROHOED, BZG_OVERALL);
        npc("z8_nietsaandehand", 0, GuhVariant.CHOCO, Gedrag.ZITTEN, null, 1.15f, SLAAPMUTSJE, KNIGHT_ARMOUR);
        npc("z8_porselein", 180, GuhVariant.SNOW, Gedrag.STAAN, THEEMUTSJE, ROYAL_CAPE);
        npc("z8_plonsveer", 270, GuhVariant.SNOW, Gedrag.STAAN, TIMMER_HELMPJE, TIMMER_GEREEDSCHAPSRIEM, RAINCOAT);
        npc("z8_blaadje", 180, GuhVariant.HERTGUHTJE, Gedrag.STAAN, null, 0.9f, SAFARI_VERREKIJKER, RING_ELFENMANTEL);
        npc("z8_vonkstil", 180, GuhVariant.MINT, Gedrag.STAAN, STERRENCAPE, HEMEL_AUREOOLTJE);
        figuur("z8_gepast", "piekenier", 90, Gedrag.STAAN);
        figuur("z8_stram", "piekenier", 180, Gedrag.STAAN);
        npc("z8_zoek", 270, GuhVariant.NORMAL, Gedrag.STAAN, null, 0.8f, KNIGHT_HELMET, GUH_BACKPACK);
        npc("z8_snurkema", 90, GuhVariant.SNOW, Gedrag.ZITTEN, null, 1.1f, SLAAPMUTSJE, KNIGHT_ARMOUR);
        npc("z8_ruiltje", 90, GuhVariant.CHOCO, Gedrag.STAAN, null, 1.05f, HANDDOEK_TULBAND, CAMPINGMARKT_RUGZAK, KNUS_SJAALTJE);
        npc("z8_spoorzoek", 0, GuhVariant.BOSWACHTERGUH, Gedrag.STAAN, null, 1.1f, MIKAJAGER_HOED, DETECTIVE_VERGROOTGLAS, MIKAJAGER_VEST);
        npc("z8_nergens", 90, GuhVariant.OPA_GUH, Gedrag.STAAN, BALTO_SNEEUWMUTS, KNIGHT_ARMOUR, WINTER_SCARF);
        figuur("z8_harnas", "harnas", 180, Gedrag.STAAN);
        // --- the Orde van de Mol ------------------------------------------------------------------------------------------------------------
        uiterlijk("z8_graafgraaf", 0, 1.3f);
        uiterlijk("z8_graafgraaf_na", 180, 1.3f);
        uiterlijk("z8_kluit", 90, 1.4f);
        uiterlijk("z8_rechtdoor", 0, 1.4f);
        uiterlijk("z8_donker", 270, 1.4f);
        // --- the teachers -------------------------------------------------------------------------------------------------------------------
        npc("z8_leermeester_smeden", 180, GuhVariant.CHOCO, Gedrag.STAAN, null, 1.1f, TIMMER_HELMPJE, GRILL_SCHORT);
        npc("z8_leermeester_naaien", 180, GuhVariant.KAPPERGUH, Gedrag.STAAN, KAPSEL_VLECHTJES, KAPPERSCAPE, BIEB_LEESBRIL);
        npc("z8_leermeester_brouwen", 180, GuhVariant.THEEGUH, Gedrag.STAAN, DUIKBRIL, WIZARD_ROBE);
        npc("z8_leermeester_imkeren", 180, GuhVariant.GOLDEN, Gedrag.STAAN, BZG_STROHOED, BZG_OVERALL);
    }

    /** (tests) */
    static Map<String, BlockPos> plekken() {
        return Z8VerhaalPlekken.NPC;
    }
}
