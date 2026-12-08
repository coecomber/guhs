package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import static nl.juiced.guhs.entity.GuhClothes.*;

import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef.Gedrag;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPlekken;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * The people of Het Keizerrijk (VERHAAL11 13). Names, lines and "where": tools/features/zone11_verhaal/npcs11.py; spots: {@link Z11VerhaalPlekken}
 * (PL/verhaal.json, relative to the world's anchors); who sees whom: {@link Z11Zicht}. Every one is a {@link Z11Guh} (the set tags, the per-player
 * sight); a slice that registers its own cast figure for an id after us replaces our figure (VERZOEK: it keeps the set tag and asks
 * Z11Zicht.ziet in broadcastToPlayer, as zone 10's Z10Figuren did). Mika's (all named after a cheese) are the Mika guh. Not placed here: the Keizer and the kitten (finale), the Pompknecht
 * and the Grijper (creatures of wezens), Camembert and Pecorino (raid bosses).
 */
public final class Z11Npcs {
    /** Ids of Z11Ids.NPCS that other slices stand in the world (no spot of ours). */
    public static final Set<String> ANDERS = Set.of("zone11_keizer", "zone11_katje", "zone11_pompknecht", "zone11_grijper", "zone11_camembert", "zone11_pecorino");
    /** The raid's heralds (Z11RaidHeraut places them, rol zone11raid_heraut): ours only while the raid slice is not in the tree. */
    public static final Set<String> RAID = Set.of("zone11_fluister", "zone11_hendel", "zone11_drukduim");
    private static boolean klaar;

    /** Is the raid slice (its heralds) in this tree? */
    public static boolean raidSlice() {
        try {
            Class.forName("nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11RaidHeraut");
            return true;
        } catch (ClassNotFoundException | LinkageError ex) {
            return false;
        }
    }

    private Z11Npcs() {
    }

    private static void npc(String id, float yaw, GuhVariant v, Gedrag g, @Nullable String rol, float maat, GuhClothes... kleren) {
        if (RAID.contains(id) && raidSlice()) {
            return;   // (the raid places Fluister, Hendel and Drukduim; hq16's talk steps work by id)
        }
        BlockPos plek = Z11VerhaalPlekken.NPC.get(id);
        if (plek == null) {
            com.mojang.logging.LogUtils.getLogger().warn("zone11 verhaal: no spot (anchor missing) for npc {}", id);
            return;
        }
        Npcs.voegToe(new NpcDef(id, plek, yaw, v, List.of(kleren), g, rol, maat));
        Npcs.soort(id, Z11VerhaalRegistry.GUH);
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
        NpcPlekken.NPC.putAll(Z11VerhaalPlekken.NPC);
        // (POIs only for the tracker: Z11Haken counts them itself, in story order, with its own radius)
        QuestPlek.POI.putAll(Z11VerhaalPlekken.POI);
        Z11WereldPlekken.ALLE.forEach(QuestPlek.POI::putIfAbsent);   // (the world's anchors are story spots too: "poi:zone11_dorpspomp_zuchtdorp")
        QuestPlek.GEBIED.putAll(Z11VerhaalPlekken.GEBIED_DOEL);
        NpcPlekken.GEBIED_DOEL.putAll(Z11VerhaalPlekken.GEBIED_DOEL);
        NpcPlekken.KAMPVUUR.putAll(Z11VerhaalPlekken.KAMPVUUR);
        for (String id : Z11VerhaalPlekken.UITKIJK_IDS) {
            BlockPos b = Z11VerhaalPlekken.poi(id);
            if (b != null) {
                QuestPlek.POI.putIfAbsent(id, b);
            }
        }

        // --- ring I De Bezette Dorpen -------------------------------------------------------------------------------------------------
        npc("zone11_kaarsvet", 270, GuhVariant.MAGER, 1f, BIEB_HOED, KNUS_SJAALTJE);
        npc("zone11_kramer", 180, GuhVariant.MINT, Gedrag.STAAN, "winkel", 1f, CAMPINGMARKT_HOEDJE, KNUS_SJAALTJE);
        npc("zone11_leermeester_koken", 90, GuhVariant.MAGER, 1.05f, SMUL_BAKKERSMUTS, SMUL_SCHORT);
        zit("zone11_ploeter", 0, GuhVariant.NORMAL, 0.75f, MIJNLAMPJE);
        zit("zone11_opa_zucht", 90, GuhVariant.OPA_GUH, 1.15f, WINTER_SCARF);
        npc("zone11_opa_zucht_na", 90, GuhVariant.OPA_GUH, 1.15f, WINTER_SCARF, BLOESEMKRANSJE);
        npc("zone11_edammer", 90, GuhVariant.KRUIMEL_MIKA, 1.1f, BIEB_LEESBRIL, DETECTIVE_JAS);
        npc("zone11_edammer_na", 180, GuhVariant.KRUIMEL_MIKA, 1.1f, CHEF_HAT, SMUL_SCHORT);
        npc("zone11_tuitje", 180, GuhVariant.MAGER, 0.6f, OORSTRIKJE_ROZE);
        npc("zone11_oma_plooi", 90, GuhVariant.SNOW, 0.95f, BIEB_LEESBRIL, THEEMUTSJE);
        npc("zone11_vlot", 270, GuhVariant.MINT, 1f, RAIN_HAT, REGENLAARSJES);
        npc("zone11_strijk", 180, GuhVariant.NORMAL, 1.1f, PIET_BERET, STRIPED_SWEATER);
        npc("zone11_bel", 0, GuhVariant.NORMAL, 1f, BOERDERIJ_HOEDJE, BOERDERIJ_ZAKDOEK);
        npc("zone11_voor", 90, GuhVariant.CHOCO, 1f, STRAW_HAT, OVERALLS);
        zit("zone11_bertrand2", 0, GuhVariant.OPA_GUH, 1f, SLAAPMUTSJE, PYJAMA_PAKJE);
        npc("zone11_moos", 0, GuhVariant.NORMAL, 1f, CAMPINGMARKT_RUGZAK);
        zit("zone11_pikkie", 0, GuhVariant.NORMAL, 0.6f, BABYMUTSJE);
        // --- ring II De Pompgordel ------------------------------------------------------------------------------------------------------
        npc("zone11_pikhouweel", 0, GuhVariant.MIJNGUH, 1.15f, KAASMIJN_HELM, KAASMIJN_OVERALL);
        npc("zone11_lekje", 90, GuhVariant.MAGER, 0.95f, OVERALLS, RAIN_HAT);
        npc("zone11_spaak", 270, GuhVariant.NORMAL, 1f, BALLONBRIL, TIMMER_GEREEDSCHAPSRIEM);
        npc("zone11_leermeester_smeden", 90, GuhVariant.MIJNGUH, 1.05f, TIMMER_HELMPJE, GRILL_SCHORT);
        npc("zone11_wiekje", 180, GuhVariant.SNOW, 1f, SMUL_BAKKERSMUTS, OVERALLS);
        npc("zone11_gruyere", 180, GuhVariant.KRUIMEL_MIKA, 1.25f, BUILDER_HELMET, OVERALLS);
        npc("zone11_raclette", 270, GuhVariant.KRUIMEL_MIKA, 1.3f, FIREFIGHTER_HELMET);
        npc("zone11_raclette_na", 270, GuhVariant.KRUIMEL_MIKA, 1.3f, CHRISTMAS_SWEATER, WINTER_SCARF);
        npc("zone11_comte", 0, GuhVariant.KRUIMEL_MIKA, 1f, POLICE_CAP);
        // --- ring III Grauwhoven ----------------------------------------------------------------------------------------------------------
        npc("zone11_kwast", 180, GuhVariant.SNOW, 1f, PIET_BERET, TUINSCHORTJE);
        npc("zone11_stoffer", 90, GuhVariant.SNOW, 0.95f, BIEB_LEESBRIL, BIEB_HOED);
        npc("zone11_stilton", 270, GuhVariant.KRUIMEL_MIKA, 1f, BIEB_LEESBRIL, MONOCLE);
        npc("zone11_leerdammer", 0, GuhVariant.KRUIMEL_MIKA, 1.2f, BIEB_VEST);
        npc("zone11_halloumi", 90, GuhVariant.KRUIMEL_MIKA, 1.15f, DISCO_KOPTELEFOONTJE);
        npc("zone11_volgende", 180, GuhVariant.OPA_GUH, 0.95f, THEEMUTSJE);
        npc("zone11_volgende_na", 180, GuhVariant.OPA_GUH, 0.95f, THEEMUTSJE, KERMIS_STRIK);
        npc("zone11_kluif", 90, GuhVariant.CHOCO, 1f, SPELEN_FLUITJE, BOSWACHTERSJAS);
        npc("zone11_knipsel", 0, GuhVariant.SNOW, 1f, BALLONPET);
        npc("zone11_wisselpost", 90, GuhVariant.NORMAL, 1f, MIJNLAMPJE, KARRETJES_CONDUCTEURSPETJE);
        npc("zone11_krabbel", 180, GuhVariant.KRUIMEL_MIKA, 0.5f, BIEB_HOED);
        // --- ring IV, the Burcht ---------------------------------------------------------------------------------------------------------
        npc("zone11_nogsteeds", 0, GuhVariant.GROTGUH, 1.4f, KNUS_SJAALTJE);
        npc("zone11_bolle", 90, GuhVariant.NORMAL, 1.2f, BADMUTSJE);
        zit("zone11_piepvel", 270, GuhVariant.KRUIMEL_MIKA, 0.55f, PYJAMA_PAKJE, ROYAL_CAPE);
        npc("zone11_manchego", 180, GuhVariant.KRUIMEL_MIKA, 1.4f, KNIGHT_HELMET);
        npc("zone11_drukduim", 90, GuhVariant.KRUIMEL_MIKA, 3f, KNUS_SJAALTJE);
        npc("zone11_fluister", 180, GuhVariant.SNOW, 0.9f, WINTER_SCARF);
        npc("zone11_hendel", 90, GuhVariant.NORMAL, 1.05f, BESTAAND_WACHTERSHELM, GUH_BACKPACK);
        npc("zone11_ringeling", 180, GuhVariant.GOLDEN, 1f, SHOWSTER_TIARA, KONING_KETTING);
        npc("zone11_wijsneus", 180, GuhVariant.KRUIMEL_MIKA, 1.1f, KONING_MANTEL);
        npc("zone11_brie", 180, GuhVariant.KRUIMEL_MIKA, 1.1f, KNIGHT_HELMET, MIKAMEPPER_MEDAILLE);
    }
}
