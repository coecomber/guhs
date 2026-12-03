package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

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
 * The people of De Holle Berg (VERHAAL10 13). Names, lines and "where": tools/features/zone10_verhaal/npcs10.py; spots: {@link Z10VerhaalPlekken}
 * (relative to the world's anchors); who sees whom: {@link Z10Zicht}. Looks (blad5_npcs, Drukduim C): a figure model of {@link Z10Figuren}
 * by {@link #FIGUUR}, else a plain guh in clothes (Mika's: the Mika guh).
 */
public final class Z10Npcs {
    /** npc -> the figure it wears (tools/features/zone10_verhaal/figuren10.py). */
    static final Map<String, String> FIGUUR = Map.ofEntries(
            Map.entry("zone10_knus", "verzetsleider"), Map.entry("zone10_duister", "smokkelaar"), Map.entry("zone10_bikkel", "oudste"),
            Map.entry("zone10_bikkel_rijk", "oudste"), Map.entry("zone10_kiezelbaard", "oudste"), Map.entry("zone10_hamerteen", "smid"),
            Map.entry("zone10_leermeester_smeden", "smid"), Map.entry("zone10_mozzarel", "opzichter"), Map.entry("zone10_emmentaler", "boorploeg"),
            Map.entry("zone10_emmentaler_na", "boorploeg"), Map.entry("zone10_parmezaan", "boorploeg"), Map.entry("zone10_ricotta", "boorploeg"),
            Map.entry("zone10_feta", "boorploeg"), Map.entry("zone10_moos", "vluchteling"), Map.entry("zone10_dunnetje", "vluchteling"),
            Map.entry("zone10_pikkie", "kind"), Map.entry("zone10_nogsteeds", "steenwacht"), Map.entry("zone10_pikhouweel", "mijnwerker0"),
            Map.entry("zone10_piekeltje", "mijnwerker1"), Map.entry("zone10_remmeloos", "mijnwerker1"), Map.entry("zone10_koor", "mijnwerker0"),
            Map.entry("zone10_dichtbij", "verzet0"), Map.entry("zone10_wisselpost", "verzet1"), Map.entry("zone10_kwartiermeester", "verzet1"),
            Map.entry("zone10_kramer", "verzet0"), Map.entry("zone10_glimoog", "visser0"), Map.entry("zone10_ploeter", "visser1"),
            Map.entry("zone10_drukduim", "drukduim"), Map.entry("zone10_drukduim_poort", "drukduim"), Map.entry("zone10_persknecht", "persknecht"),
            Map.entry("zone10_hendel", "persknecht"), Map.entry("zone10_galmvijf", "echootje"), Map.entry("zone10_salamandertje", "salamandertje"),
            Map.entry("zone10_kristalreus", "kristalreus"));
    private static boolean klaar;

    private Z10Npcs() {
    }

    private static void npc(String id, float yaw, GuhVariant v, Gedrag g, @Nullable String rol, float maat, GuhClothes... kleren) {
        BlockPos plek = Z10VerhaalPlekken.NPC.get(id);
        if (plek == null) {
            com.mojang.logging.LogUtils.getLogger().warn("zone10 verhaal: no spot (anchor missing) for npc {}", id);
            return;
        }
        Npcs.voegToe(new NpcDef(id, plek, yaw, v, List.of(kleren), g, rol, maat));
        String f = FIGUUR.get(id);
        if (f != null) {
            Npcs.soort(id, Z10Figuren.TYPES.get(f));
        } else if (Z10Zicht.ids().contains(id)) {
            Npcs.soort(id, Z10Figuren.GUH);
        }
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
        NpcPlekken.NPC.putAll(Z10VerhaalPlekken.NPC);
        // (POIs only for the tracker: Z10Haken counts them itself, in story order, with its own radius)
        QuestPlek.POI.putAll(Z10VerhaalPlekken.POI);
        QuestPlek.GEBIED.putAll(Z10VerhaalPlekken.GEBIED_DOEL);
        NpcPlekken.GEBIED_DOEL.putAll(Z10VerhaalPlekken.GEBIED_DOEL);
        NpcPlekken.KAMPVUUR.putAll(Z10VerhaalPlekken.KAMPVUUR);

        // --- hal 1 Onderdak --------------------------------------------------------------------------------------------------------------------
        npc("zone10_knus", 180, GuhVariant.NORMAL, 0.9f, KAASMIJN_HELM, MIJNLAMPJE, KNUS_SJAALTJE);
        npc("zone10_dichtbij", 90, GuhVariant.NORMAL, 1.1f, BESTAAND_WACHTERSHELM);
        npc("zone10_kolenpan", 270, GuhVariant.CHOCO, 1.2f, CHEF_HAT, GRILL_SCHORT);
        npc("zone10_wolsok", 180, GuhVariant.SNOW, 1.05f, KAPSEL_KNOTJES, CHRISTMAS_SWEATER);
        npc("zone10_moos", 0, GuhVariant.MAGER, 1f, CAMPINGMARKT_RUGZAK);
        zit("zone10_dunnetje", 90, GuhVariant.MAGER, 0.9f, BABYMUTSJE, KNUS_SJAALTJE);
        zit("zone10_pikkie", 0, GuhVariant.MAGER, 0.6f, BABYMUTSJE);
        npc("zone10_wisselpost", 90, GuhVariant.NORMAL, 1f, MIJNLAMPJE, KARRETJES_CONDUCTEURSPETJE);
        zit("zone10_bertrand", 0, GuhVariant.OPA_GUH, 1f, SLAAPMUTSJE);
        npc("zone10_kwartiermeester", 0, GuhVariant.NORMAL, 1f, BOSWACHTERSHOED);
        npc("zone10_bank", 270, GuhVariant.GOLDEN, 1.05f, MONOCLE);
        npc("zone10_kramer", 180, GuhVariant.MINT, Gedrag.STAAN, "winkel", 1f, KNUS_SJAALTJE);
        npc("zone10_leermeester_smeden", 180, GuhVariant.CHOCO, 1.05f, TIMMER_HELMPJE, GRILL_SCHORT);
        npc("zone10_leermeester_koken", 90, GuhVariant.SNOW, 1.05f, SMUL_BAKKERSMUTS, SMUL_SCHORT);
        // --- hal 2 De Glimgrot -------------------------------------------------------------------------------------------------------------------
        npc("zone10_duister", 180, GuhVariant.NORMAL, 1f, SCHAT_OOGKLEPJE);
        zit("zone10_ploeter", 0, GuhVariant.NORMAL, 0.75f, MIJNLAMPJE);
        zit("zone10_glimoog", 180, GuhVariant.OPA_GUH, 1f, VISSERSHOEDJE, MONOCLE);
        npc("zone10_dauwtje", 0, GuhVariant.MINT, 1f, LICHTJES_PADDENSTOELHOEDJE);
        npc("zone10_scharrel", 0, GuhVariant.KAASMOT, 1.3f, BIEB_LEESBRIL);
        npc("zone10_kaarsvet", 270, GuhVariant.MAGER, 1f, BIEB_HOED, KNUS_SJAALTJE);
        npc("zone10_vlerk", 0, GuhVariant.GHOST, 1.6f, WINTER_SCARF);
        // --- hal 3 Dieptal ---------------------------------------------------------------------------------------------------------------------------
        npc("zone10_pikhouweel", 0, GuhVariant.MIJNGUH, 1.15f, KAASMIJN_HELM, KAASMIJN_OVERALL);
        zit("zone10_bikkel", 270, GuhVariant.OPA_GUH, 1f, KAASMIJN_HELM, MIJNLAMPJE);
        npc("zone10_bikkel_rijk", 0, GuhVariant.OPA_GUH, 1f, KAASMIJN_HELM, MIJNLAMPJE);
        npc("zone10_hamerteen", 270, GuhVariant.CHOCO, 1.15f, BUILDER_HELMET, GRILL_SCHORT);
        npc("zone10_mozzarel", 90, GuhVariant.KRUIMEL_MIKA, 1.1f, POLICE_CAP);
        npc("zone10_emmentaler", 90, GuhVariant.KRUIMEL_MIKA, 1.15f, BUILDER_HELMET);
        npc("zone10_emmentaler_na", 0, GuhVariant.KRUIMEL_MIKA, 1.15f, BUILDER_HELMET);
        zit("zone10_kiezelbaard", 270, GuhVariant.GROTGUH, 1.05f, KONING_KROON);
        npc("zone10_remmeloos", 90, GuhVariant.NORMAL, 1f, BALLONBRIL, BALLONPET);
        npc("zone10_piekeltje", 0, GuhVariant.MIJNGUH, 0.85f, KAASMIJN_HELM);
        npc("zone10_koor", 0, GuhVariant.MIJNGUH, 1f, KAASMIJN_HELM, KAASMIJN_ZAKDOEK);
        // --- hal 4 Het Vergeten Rijk ----------------------------------------------------------------------------------------------------------------
        npc("zone10_nogsteeds", 180, GuhVariant.GROTGUH, 1.4f, KNIGHT_HELMET);
        npc("zone10_stoffer", 90, GuhVariant.SNOW, 0.95f, BIEB_LEESBRIL, BIEB_HOED);
        npc("zone10_galmvijf", 180, GuhVariant.GHOST, 0.7f);
        for (String b : List.of("zone10_poortbeeld_1", "zone10_poortbeeld_2", "zone10_poortbeeld_3")) {
            npc(b, 0, GuhVariant.GROTGUH, 0.8f, KONING_KROON);
        }
        // --- hal 5 De Kristalkathedraal ------------------------------------------------------------------------------------------------------------
        npc("zone10_zoemtoon", 0, GuhVariant.STARRY, 0.6f, STERRENCAPE);
        npc("zone10_parmezaan", 0, GuhVariant.KRUIMEL_MIKA, 1f, BUILDER_HELMET, OVERALLS);
        zit("zone10_ricotta", 0, GuhVariant.KRUIMEL_MIKA, 1f, BUILDER_HELMET, OVERALLS);
        npc("zone10_feta", 0, GuhVariant.KRUIMEL_MIKA, 0.95f, BUILDER_HELMET, OVERALLS);
        zit("zone10_kristalreus", 0, GuhVariant.GROTGUH, 2.4f);
        // --- hal 6 De Grote Pers --------------------------------------------------------------------------------------------------------------------
        zit("zone10_drukduim", 270, GuhVariant.KRUIMEL_MIKA, 3f, KNUS_SJAALTJE);
        npc("zone10_drukduim_poort", 90, GuhVariant.KRUIMEL_MIKA, 3f, KNUS_SJAALTJE);
        npc("zone10_knarsbeen", 270, GuhVariant.KRUIMEL_MIKA, 1.3f, BUILDER_HELMET);
        npc("zone10_kwark", 270, GuhVariant.KRUIMEL_MIKA, 0.7f, BIEB_LEESBRIL);
        npc("zone10_persknecht", 270, GuhVariant.KRUIMEL_MIKA, 1.1f, BUILDER_HELMET, OVERALLS);
        npc("zone10_fluister", 90, GuhVariant.NORMAL, 1f, KNUS_SJAALTJE);
        npc("zone10_hendel", 90, GuhVariant.KRUIMEL_MIKA, 1.1f);
        npc("zone10_salamandertje", 0, GuhVariant.NORMAL, 0.4f);
        // --- hal 7 De Grenspoort ---------------------------------------------------------------------------------------------------------------------
        npc("zone10_klepje", 90, GuhVariant.KRUIMEL_MIKA, 0.85f, SAFARI_VERREKIJKER);
        npc("zone10_steil", 180, GuhVariant.NORMAL, 1f, BOSWACHTERSHOED);
    }
}
