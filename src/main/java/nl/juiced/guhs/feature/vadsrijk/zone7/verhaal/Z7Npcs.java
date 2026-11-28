package nl.juiced.guhs.feature.vadsrijk.zone7.verhaal;

import static nl.juiced.guhs.entity.GuhClothes.*;

import java.lang.reflect.Field;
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
 * The NPC guhs of Vadswatt (zone 7, 55): the cast (Tandje, Klinkhamer, Hoogehoed, the radguhs Rap and Ren, Fluisterpoot, Mo), the
 * ward-chain givers and their helpers, the monteurs of the Stoomstapper, the shops/bank/stable, the side-quest guhs, the travel
 * NPCs, the profession teachers, the hub NPCs of u-huizen ({@code kk_poort_vadswatt}) and u-gilden ({@code bond_bord_vadswatt}),
 * ten townsfolk and five guards. Look (VASTELAND_REVAMP ronde 7): wild inventors with goggles and odd caps, mechanics in overalls,
 * posh town guhs with tall hats; the Knokkel Fluisterpoot is a Mika with oorwarmers. Names, lines and "where" texts:
 * tools/features/vadsrijk_u_z7verhaal.py; spots: {@link Z7VerhaalPlekken}.
 * <p>Roles: zone 1's shop roles (winkel, markt, juwelier, smid, stal), {@code kampwacht}. Travel goes through extra choices
 * ({@link Z7VerhaalRegistry#reizen}).
 */
public final class Z7Npcs {
    private static boolean klaar;

    private Z7Npcs() {
    }

    private static void npc(String id, float yaw, GuhVariant v, Gedrag g, @Nullable String rol, GuhClothes... kleren) {
        npc(id, yaw, v, g, rol, 1f, kleren);
    }

    private static void npc(String id, float yaw, GuhVariant v, Gedrag g, @Nullable String rol, float maat, GuhClothes... kleren) {
        BlockPos plek = Z7VerhaalPlekken.NPC.get(id);
        if (plek == null) {
            throw new IllegalStateException("no spot for zone-7 npc " + id);
        }
        Npcs.voegToe(new NpcDef(id, plek, yaw, v, List.of(kleren), g, rol, maat));
    }

    public static synchronized void init() {
        if (klaar) {
            return;
        }
        klaar = true;
        NpcPlekken.NPC.putAll(Z7VerhaalPlekken.NPC);
        // (POIs only for the tracker: Z7Haken counts them itself, in story order, with its own radius)
        QuestPlek.POI.putAll(Z7VerhaalPlekken.POI);
        QuestPlek.GEBIED.putAll(Z7VerhaalPlekken.GEBIED_DOEL);
        vulTracker("GEBIED_DOEL", Z7VerhaalPlekken.GEBIED_DOEL);
        vulTracker("KAMPVUUR", Z7VerhaalPlekken.KAMPVUUR);

        // --- the cast ---------------------------------------------------------------------------------------------------------------
        npc("z7_klinkhamer", 180, GuhVariant.BOUWVAKKERGUH, Gedrag.STAAN, null, 1.1f, BUILDER_HELMET, KAASMIJN_OVERALL, TIMMER_GEREEDSCHAPSRIEM);
        npc("z7_tandje", 90, GuhVariant.TIMMERGUH, Gedrag.STAAN, null, 1.1f, BALLONBRIL, KAASMIJN_OVERALL, TIMMER_GEREEDSCHAPSRIEM);
        npc("z7_hoogehoed", 0, GuhVariant.BURGEMEESTERGUH, Gedrag.STAAN, null, 1.15f, KERMIS_HOED, BURGEMEESTERSSJERP, MONOCLE);
        npc("z7_rap", 0, GuhVariant.RACEGUH, Gedrag.STAAN, null, 0.9f, RACEBRIL, SPELEN_ZWEETBANDJE, SPELEN_SPORTSHIRTJE);
        npc("z7_ren", 0, GuhVariant.RACEGUH, Gedrag.STAAN, null, 0.9f, RACEBRIL, KEGELGROT_ZWEETBANDJE, CIRCUIT_RACEPAK);
        npc("z7_fluisterpoot", 270, GuhVariant.KRUIMEL_MIKA, Gedrag.ZITTEN, null, 1.05f, ELFTOCHT_OORWARMERS, KERMIS_HOED, BLACK_BOWTIE);
        npc("z7_mo", 270, GuhVariant.DJGUH, Gedrag.STAAN, null, KERMIS_HOED, VADSPARADE_JASJE, VADSPARADE_TROMMELTJE);
        // --- ward chains ---------------------------------------------------------------------------------------------------------------
        npc("z7_gietmeester", 90, GuhVariant.OPA_GUH, Gedrag.STAAN, null, 1.05f, TIMMER_HELMPJE, GRILL_SCHORT, KNUS_SJAALTJE);
        npc("z7_peddel", 270, GuhVariant.VISGUH, Gedrag.STAAN, null, PIRATE_HAT, VISVEST);
        npc("z7_piepklep", 180, GuhVariant.STERRENKIJKERGUH, Gedrag.STAAN, null, 1.05f, BALLONBRIL, DOCTOR_COAT, KAPSEL_PLUISBOL);
        npc("z7_buisje", 180, GuhVariant.STEMPELGUH, Gedrag.STAAN, null, 0.95f, KARRETJES_CONDUCTEURSPETJE, BIEB_VEST);
        npc("z7_bougie", 270, GuhVariant.BOERINNEGUH, Gedrag.STAAN, null, 1.1f, BOERDERIJ_HOEDJE, BZG_OVERALL, BOERDERIJ_ZAKDOEK);
        npc("z7_sluiswachter", 0, GuhVariant.CHOCO, Gedrag.STAAN, null, VISSERSHOEDJE, RAINCOAT);
        npc("z7_kraanmeester", 270, GuhVariant.BOUWVAKKERGUH, Gedrag.STAAN, null, BUILDER_HELMET, SAFETY_VEST);
        npc("z7_spoeltje", 270, GuhVariant.NORMAL, Gedrag.STAAN, null, 0.9f, DUIKBRIL, DOCTOR_COAT);
        npc("z7_veertje", 270, GuhVariant.BOERINNEGUH, Gedrag.STAAN, null, STRAW_HAT, OVERALLS);
        npc("z7_wiekje", 180, GuhVariant.OPA_GUH, Gedrag.STAAN, null, BALLONPET, BALLONBRIL, WINTER_SCARF);
        // --- the Stoomstapper monteurs -----------------------------------------------------------------------------------------------
        npc("z7_moer", 270, GuhVariant.MIJNGUH, Gedrag.STAAN, null, 1.05f, MIJNLAMPJE, KAASMIJN_OVERALL, TIMMER_GEREEDSCHAPSRIEM);
        npc("z7_bout", 90, GuhVariant.MIJNGUH, Gedrag.STAAN, null, 1.1f, KAASMIJN_HELM, KAASMIJN_OVERALL, KAASMIJN_ZAKDOEK);
        // --- services ---------------------------------------------------------------------------------------------------------------------
        npc("z7_bankier", 0, GuhVariant.GOLDEN, Gedrag.STAAN, null, KERMIS_HOED, MONOCLE, BLACK_BOWTIE);
        npc("z7_schroefje", 270, GuhVariant.THEEGUH, Gedrag.STAAN, "winkel", GOLF_PET, SMUL_SCHORT);
        npc("z7_veerkracht", 90, GuhVariant.MINT, Gedrag.STAAN, "markt", KERMIS_HOED, KERMIS_JASJE);
        npc("z7_tandsteen", 180, GuhVariant.SNOW, Gedrag.STAAN, "juwelier", MONOCLE, DETECTIVE_VERGROOTGLAS, SHOWSTER_STRIK);
        npc("z7_klinknagel", 270, GuhVariant.CHOCO, Gedrag.STAAN, "smid", 1.15f, BUILDER_HELMET, GRILL_SCHORT);
        npc("z7_zuiger", 270, GuhVariant.CHOCO, Gedrag.STAAN, "stal", 1.1f, JOCKEY_PET, JOCKEY_JASJE, RACEBRIL);
        // --- side quests -----------------------------------------------------------------------------------------------------------------
        npc("z7_kruimelwiel", 180, GuhVariant.BAKKERGUH, Gedrag.STAAN, null, BAKKERSMUTSJE, BAKKERSSCHORTJE);
        npc("z7_hoge_pet", 90, GuhVariant.KAPPERGUH, Gedrag.STAAN, null, KERMIS_HOED, KAPPERSCAPE, MONOCLE);
        npc("z7_roetje", 180, GuhVariant.ROOKGUH, Gedrag.SLENTER, null, 0.85f, PIET_BERET, OVERALLS);
        npc("z7_kopergraaf", 0, GuhVariant.MIJNGUH, Gedrag.STAAN, null, 1.15f, MIJNLAMPJE, KAASMIJN_OVERALL, MIJNWERKERSLAARSJES);
        npc("z7_bliksem", 270, GuhVariant.STERRENKIJKERGUH, Gedrag.STAAN, null, KAPSEL_HANENKAM, BALLONBRIL, RAINCOAT);
        // --- travel ------------------------------------------------------------------------------------------------------------------------
        npc("z7_propeller", 0, GuhVariant.BALLONGUH, Gedrag.STAAN, null, BALLONPET, BALLONBRIL, VADSPARADE_JASJE);
        npc("z7_boegbeeld", 180, GuhVariant.VISGUH, Gedrag.STAAN, null, 1.1f, PIRATE_HAT, RAINCOAT, WINTER_SCARF);
        npc("z7_mastwachter", 90, GuhVariant.BALLONGUH, Gedrag.STAAN, null, BALLONPET, SAFETY_VEST);
        // --- profession teachers ----------------------------------------------------------------------------------------------------------
        npc("z7_leermeester_smeden", 90, GuhVariant.CHOCO, Gedrag.STAAN, null, 1.1f, TIMMER_HELMPJE, GRILL_SCHORT, BALLONBRIL);
        npc("z7_leermeester_naaien", 180, GuhVariant.KAPPERGUH, Gedrag.STAAN, null, KAPSEL_KNOTJES, KAPPERSCAPE, MONOCLE);
        npc("z7_leermeester_koken", 0, GuhVariant.GRILLGUH, Gedrag.STAAN, null, GRILL_KOKSMUTS, GRILL_SCHORT);
        npc("z7_leermeester_brouwen", 0, GuhVariant.THEEGUH, Gedrag.STAAN, null, DUIKBRIL, WIZARD_ROBE);
        npc("z7_leermeester_imkeren", 270, GuhVariant.GOLDEN, Gedrag.STAAN, null, BZG_STROHOED, BZG_OVERALL);
        // --- hubs ---------------------------------------------------------------------------------------------------------------------------
        npc("kk_poort_vadswatt", 270, GuhVariant.SNOW, Gedrag.STAAN, null, 1.05f, KNIGHT_HELMET, ROYAL_CAPE, MONOCLE);
        npc("bond_bord_vadswatt", 90, GuhVariant.MINT, Gedrag.STAAN, null, BIEB_HOED, BIEB_VEST);
        // --- townsfolk: inventors, mechanics, posh hats -------------------------------------------------------------------------------------
        GuhVariant[] bk = {GuhVariant.NORMAL, GuhVariant.BLOESEMGUH, GuhVariant.BOUWVAKKERGUH, GuhVariant.CHOCO, GuhVariant.STERRENKIJKERGUH,
                GuhVariant.MINT, GuhVariant.GOLDEN, GuhVariant.BLOESEMGUH, GuhVariant.VISGUH, GuhVariant.SNOW};
        GuhClothes[][] bc = {{BALLONBRIL, DOCTOR_COAT, KAPSEL_PLUISBOL}, {KERMIS_HOED, SHOWSTER_STRIK, MONOCLE}, {BUILDER_HELMET, KAASMIJN_OVERALL},
                {GOLF_PET, OVERALLS}, {DUIKBRIL, KAPSEL_HANENKAM, DOCTOR_COAT}, {KARRETJES_CONDUCTEURSPETJE, BIEB_VEST},
                {KERMIS_HOED, BLACK_BOWTIE, MONOCLE}, {TUINHOEDJE, TUINSCHORTJE}, {VISSERSHOEDJE, VISVEST}, {RACEBRIL, SAFETY_VEST}};
        for (int i = 1; i <= 10; i++) {
            npc("z7_burger_" + i, i * 36, bk[i - 1], Gedrag.SLENTER, null, bc[i - 1]);
        }
        // --- the guards at the campfires ------------------------------------------------------------------------------------------------------
        GuhVariant[] wk = {GuhVariant.CHOCO, GuhVariant.GOLDEN, GuhVariant.NORMAL, GuhVariant.SNOW, GuhVariant.MINT};
        for (int i = 1; i <= 5; i++) {
            npc("z7_wacht_" + i, 90 * (i % 4), wk[i - 1], Gedrag.STAAN, "kampwacht", 1.05f, VADSPARADE_SJAKO, KNIGHT_ARMOUR, ELFTOCHT_OORWARMERS);
        }
    }

    @SuppressWarnings("unchecked")
    private static void vulTracker(String veld, Map<String, BlockPos> m) {
        try {
            Field f = NpcPlekken.class.getField(veld);
            ((Map<String, BlockPos>) f.get(null)).putAll(m);
        } catch (ReflectiveOperationException | ClassCastException e) {
            // (not in this tree)
        }
    }
}
