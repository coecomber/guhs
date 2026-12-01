package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import static nl.juiced.guhs.entity.GuhClothes.*;

import java.util.List;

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
 * The people of Het Opengeslagen Boek (VERHAAL9 11). Names, lines and "where": tools/vadsrijk/zone9/verhaal9_npcs.py; spots:
 * {@link Z9VerhaalPlekken}; who sees whom: {@link Z9Zicht}. The looks come from the slice figuren, by npc id
 * ({@code Npcs.soort} in its own registry, which runs after this one); what is here (a plain guh in clothes) is what you see without it.
 */
public final class Z9Npcs {
    private static boolean klaar;

    private Z9Npcs() {
    }

    private static void npc(String id, float yaw, GuhVariant v, Gedrag g, @Nullable String rol, float maat, GuhClothes... kleren) {
        BlockPos plek = Z9VerhaalPlekken.NPC.get(id);
        if (plek == null) {
            throw new IllegalStateException("no spot for zone-9 npc " + id);
        }
        Npcs.voegToe(new NpcDef(id, plek, yaw, v, List.of(kleren), g, rol, maat));
        if (Z9Zicht.ids().contains(id)) {
            Npcs.soort(id, Z9VerhaalRegistry.GUH);
        }
    }

    private static void npc(String id, float yaw, GuhVariant v, GuhClothes... kleren) {
        npc(id, yaw, v, Gedrag.STAAN, null, 1f, kleren);
    }

    private static void npc(String id, float yaw, GuhVariant v, float maat, GuhClothes... kleren) {
        npc(id, yaw, v, Gedrag.STAAN, null, maat, kleren);
    }

    private static void zit(String id, float yaw, GuhVariant v, float maat, GuhClothes... kleren) {
        npc(id, yaw, v, Gedrag.ZITTEN, null, maat, kleren);
    }

    public static synchronized void init() {
        if (klaar) {
            return;
        }
        klaar = true;
        NpcPlekken.NPC.putAll(Z9VerhaalPlekken.NPC);
        // (POIs only for the tracker: Z9Haken counts them itself, in story order, with its own radius)
        QuestPlek.POI.putAll(Z9VerhaalPlekken.POI);
        QuestPlek.GEBIED.putAll(Z9VerhaalPlekken.GEBIED_DOEL);
        NpcPlekken.GEBIED_DOEL.putAll(Z9VerhaalPlekken.GEBIED_DOEL);
        NpcPlekken.KAMPVUUR.putAll(Z9VerhaalPlekken.KAMPVUUR);

        // --- De Boekenlegger ---------------------------------------------------------------------------------------------------------------
        npc("z9_kantlijn", 90, GuhVariant.SNOW, 1.05f, BESTAAND_WACHTERSHELM, BIEB_VEST, MONOCLE);
        npc("z9_voetnoot", 90, GuhVariant.STEMPELGUH, 0.85f, POLICE_CAP, CAMPINGMARKT_RUGZAK, BIEB_LEESBRIL);
        npc("z9_zetfout", 180, GuhVariant.CHOCO, Gedrag.STAAN, "winkel", 1f, DETECTIVE_PET, GRILL_SCHORT);
        npc("z9_garen", 180, GuhVariant.KAPPERGUH, 1f, BIEB_HOED, KAPPERSCAPE, BIEB_LEESBRIL);
        npc("z9_leeslamp", 90, GuhVariant.THEEGUH, 1.15f, THEEMUTSJE, SMUL_SCHORT);
        npc("z9_kolom", 180, GuhVariant.SNOW, 1.1f, KNIGHT_HELMET, ROYAL_CAPE, MONOCLE);
        npc("z9_hoofdletter", 0, GuhVariant.GOLDEN, 1.1f, KERMIS_HOED, MONOCLE, BLACK_BOWTIE);
        // --- 1 the tower, 2 Doornguhsje -------------------------------------------------------------------------------------------------------
        npc("z9_vlechtje", 0, GuhVariant.GOLDEN, KAPSEL_VLECHTJES, ROYAL_CAPE);
        npc("z9_optijd", 200, GuhVariant.NORMAL, KONING_KROON, KONING_MANTEL);
        npc("z9_huurder", 90, GuhVariant.MINT, 0.6f, BIEB_HOED, KNUS_SJAALTJE);
        npc("z9_geeuw", 0, GuhVariant.SNOW, SLAAPMUTSJE, PYJAMA_PAKJE);
        npc("z9_wekker", 0, GuhVariant.GOLDEN, 0.6f, BALLONPET);
        zit("z9_doornguhsje", 0, GuhVariant.BLOESEMGUH, 1f, SLAAPMUTSJE, NACHTJAPONNETJE);
        // --- 3 the bigguhs, 4 Guhbin Hood ---------------------------------------------------------------------------------------------------------
        npc("z9_wafel", 0, GuhVariant.NORMAL, 0.9f, BAKKERSMUTSJE, OVERALLS);
        npc("z9_peperkoek", 0, GuhVariant.CHOCO, 0.95f, CHEF_HAT, OVERALLS);
        npc("z9_kaas", 0, GuhVariant.GOLDEN, STRAW_HAT, OVERALLS);
        npc("z9_wolf", 90, GuhVariant.CHOCO, 1.8f, BALTO_WOLFSOORTJES, WINTER_SCARF);
        npc("z9_guhbin", 180, GuhVariant.MINT, BOSWACHTERSHOED, RING_ELFENMANTEL);
        npc("z9_kleinejan", 180, GuhVariant.CHOCO, 2.4f, BOSWACHTERSHOED, OVERALLS);
        zit("z9_tukje", 0, GuhVariant.CHOCO, 1.2f, SLAAPMASKER, WIZARD_ROBE);
        // --- 5 the ball, 6 the grandma --------------------------------------------------------------------------------------------------------------
        npc("z9_guhcinderella", 180, GuhVariant.SNOW, SHOWSTER_TIARA, ROYAL_CAPE);
        npc("z9_schoenlepel", 0, GuhVariant.GOLDEN, KONING_KROON, KONING_MANTEL, RED_BOWTIE);
        npc("z9_poef", 180, GuhVariant.SNOW, 1.1f, WIZARD_HAT, WIZARD_ROBE);
        npc("z9_truffel", 270, GuhVariant.CHOCO, OORSTRIKJE_ROZE, KERMIS_JASJE);
        npc("z9_roodguhpje", 0, GuhVariant.NORMAL, 0.85f, ROYAL_CAPE, PLUKMANDJE);
        zit("z9_wolfbed", 0, GuhVariant.CHOCO, 1.7f, SLAAPMUTSJE, BIEB_LEESBRIL);
        npc("z9_stamppot", 90, GuhVariant.SNOW, 1.1f, THEEMUTSJE, KNUS_SJAALTJE, SMUL_SCHORT);
        npc("z9_kiek", 180, GuhVariant.BOSWACHTERGUH, BOSWACHTERSHOED, SAFARI_VERREKIJKER, MIKAJAGER_VEST);
        // --- 7 the Blubs ------------------------------------------------------------------------------------------------------------------------------
        npc("z9_sneeuwguhtje", 180, GuhVariant.SNOW, OORSTRIKJE_ROZE, BADJASJE);
        npc("z9_nat", 180, GuhVariant.MINT, 0.8f, BADMUTSJE, ZWEMBAND);
        npc("z9_natter", 180, GuhVariant.MINT, 0.8f, SNORKEL, ZWEMBAND);
        npc("z9_natst", 180, GuhVariant.MINT, 0.8f, DUIKBRIL, ZWEMBAND);
        npc("z9_plons", 180, GuhVariant.MINT, 0.8f, RAIN_HAT);
        npc("z9_spetter", 180, GuhVariant.MINT, 0.8f, BADMUTSJE);
        npc("z9_drup", 180, GuhVariant.MINT, 0.8f, WOLKENMUTS, RAINCOAT);
        npc("z9_handdoek", 180, GuhVariant.CHOCO, 0.8f, HANDDOEK_TULBAND, BADJASJE);
        npc("z9_spiegel", 0, GuhVariant.STERRENKIJKERGUH, 1.2f, MONOCLE, KONING_KETTING);
        npc("z9_kijkmij", 0, GuhVariant.GOLDEN, 1.6f, ROYAL_CROWN, ROYAL_CAPE);
        // --- 8 the Kikkerblub, 9 Het Lelijke Guhje -------------------------------------------------------------------------------------------------------
        npc("z9_kikkerblub", 180, GuhVariant.MINT, 1.1f, ORANGE_CROWN);
        npc("z9_stuiter", 0, GuhVariant.BLOESEMGUH, SHOWSTER_TIARA, ELFTOCHT_TRUITJE);
        npc("z9_hein", 0, GuhVariant.CHOCO, 1.1f, KNIGHT_HELMET, KNIGHT_ARMOUR);
        npc("z9_lelijk", 90, GuhVariant.MAGER, 0.9f, KNUS_SJAALTJE);
        npc("z9_kwaak", 90, GuhVariant.SNOW, 1.2f, ZONNEHOEDJE, KNUS_SJAALTJE);
        npc("z9_koor", 270, GuhVariant.GOLDEN, 0.8f, KOORSTRIKJE);
        npc("z9_reiger", 90, GuhVariant.OPA_GUH, 1.1f, BIEB_LEESBRIL, KOORSTRIKJE, KNUS_SJAALTJE);
        // --- 10 the Guheizer --------------------------------------------------------------------------------------------------------------------------------
        npc("z9_guheizer", 0, GuhVariant.GOLDEN, 1.2f, ROYAL_CROWN);
        npc("z9_sleep", 0, GuhVariant.SNOW, 0.85f, PIET_BERET, VADSPARADE_JASJE);
        npc("z9_slip", 0, GuhVariant.CHOCO, 0.85f, PIET_BERET, VADSPARADE_JASJE);
        npc("z9_niks", 270, GuhVariant.KRUIMEL_MIKA, 1f, MONOCLE);
        npc("z9_noppes", 180, GuhVariant.KRUIMEL_MIKA, 0.95f, BIEB_LEESBRIL);
        npc("z9_zegthet", 0, GuhVariant.NORMAL, 0.6f);
        // --- 11 Guhland ----------------------------------------------------------------------------------------------------------------------------------------
        npc("z9_alice", 0, GuhVariant.NORMAL, 0.9f, OORSTRIKJE_MINT, KERMIS_JASJE);
        npc("z9_haas", 0, GuhVariant.SNOW, MONOCLE, KERMIS_STRIK);
        npc("z9_hoedenguh", 270, GuhVariant.CHOCO, 1.6f, WITCH_HAT, KERMIS_JASJE);
        npc("z9_grijnsguh", 90, GuhVariant.GHOST, 1f);
        npc("z9_hartenguhgin", 0, GuhVariant.BLOESEMGUH, 1.3f, ROYAL_CROWN, ROYAL_CAPE);
        zit("z9_remise", 90, GuhVariant.OPA_GUH, 1f, BIEB_HOED, BIEB_LEESBRIL);
        npc("z9_pietje", 0, GuhVariant.SNOW, 0.7f);
        // --- 12 the Gelaarsde Guh, 13 Repelguhtje ------------------------------------------------------------------------------------------------------------
        npc("z9_gelaarsd", 0, GuhVariant.CHOCO, PIRATE_HAT, ROYAL_CAPE, REGENLAARSJES);
        npc("z9_markies", 0, GuhVariant.NORMAL, KONING_KROON, KERMIS_JASJE);
        npc("z9_grootspraak", 0, GuhVariant.CHOCO, 2.4f, KNIGHT_HELMET);
        npc("z9_links", 0, GuhVariant.SNOW, TIMMER_HELMPJE, GRILL_SCHORT);
        npc("z9_repelguhtje", 0, GuhVariant.MINT, 0.75f, FEESTHOEDJE, STRIPED_SWEATER);
        npc("z9_vlasje", 270, GuhVariant.GOLDEN, KAPSEL_VLECHTJES, TUINSCHORTJE);
        npc("z9_nogmeer", 90, GuhVariant.KONING, 1.2f, ROYAL_CROWN, KONING_KETTING);
        npc("z9_nogmeer_bezoek", 0, GuhVariant.KONING, 1.2f, ROYAL_CROWN, KONING_KETTING);
        npc("z9_nogmeer_tuin", 0, GuhVariant.KONING, 1.2f, TUINHOEDJE, KONING_KETTING);
        for (String id : List.of("z9_nogmeer_bezoek", "z9_nogmeer_tuin")) {
            Npcs.soort(id, () -> Npcs.type("z9_nogmeer"));   // (the same king: whatever body figuren gives him)
        }
    }
}
