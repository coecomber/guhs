package nl.juiced.guhs.feature.vadsrijk.zone6.verhaal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;

/**
 * 1.11.6 "Vindbaar", zone 6: every find of a side quest is an object you click ({@link Vondsten#vondst}), and every place where you
 * stand or click for a story objective has a mark and a tip ({@link Vondsten#doelwit}). The looks are in
 * {@code data/guhs/vadsrijk/vondsten/z6.json}. A mark shows only when the story really waits for it ({@link Z6Haken#wachtOp}: zone 6
 * counts in story order), so never at the second noria while the first still stands still.
 */
public final class Z6Vindbaar {
    public static final String SOEP_DOEL = "z6_soep:kom";
    /** Objective -> the place where it happens (QuestPlek: "poi:" / "npc:"). Its spot id is always {@link #PLEK}. */
    public static final Map<String, String> PLEKKEN = new LinkedHashMap<>();
    public static final String PLEK = "plek";

    static {
        // the objectives that ARE a poi: something happens when you stand there
        for (String poi : List.of("z6_klus_dadels", "z6_klus_water", "z6_klus_tapijten", "z6_spiegelzaal", "z6_dak_1", "z6_dak_2", "z6_dak_3", "z6_mikakamp",
                "z6_feest", "z6_tuin_1", "z6_tuin_2", "z6_tuin_3", "z6_noria_1", "z6_noria_2", "z6_noria_3", "z6_waterval_1", "z6_waterval_2", "z6_waterval_3",
                "z6_ziedershuisje", "z6_grot_schat")) {
            PLEKKEN.put("poi:" + poi, "poi:" + poi);
        }
        PLEKKEN.put("z6:bobbeltje", "poi:z6_bobbeltje");
        PLEKKEN.put("z6:wormelien", "poi:z6_wormelien_zicht");
        PLEKKEN.put("z6:toren", "poi:z6_torenvoet");
        PLEKKEN.put("z6_sterrenwacht:kompas", "poi:z6_sterrenwacht_ingang");
        for (Z6Haken.PuzzelPlek pp : Z6Haken.PUZZEL_PLEKKEN) {   // the star puzzles: beacons, telescope, exam, the cave song
            PLEKKEN.put(pp.meld(), "poi:" + pp.poi());
        }
        PLEKKEN.put("z6:bultguh", "npc:z6_hobbel");
        PLEKKEN.put("z6:geweven", "npc:z6_knoopje");
        PLEKKEN.put("z6_bron:opgevrolijkt", "npc:z6_bron");
        for (String k : List.of("kardemom", "pistache", "lokum")) {
            PLEKKEN.put("z6_puzzel:afdingen_" + k, "npc:z6_" + k);
        }
    }

    private Z6Vindbaar() {
    }

    static void registreer() {
        Z6VerhaalPlekken.VONDST.forEach((soort, plekken) -> Vondsten.vondst(soort, plekken, (p, sl, id, b) -> Z6Haken.vind(p, sl, soort, id, b)));
        PLEKKEN.forEach((doel, plek) -> Vondsten.doelwit(doel, p -> {
            BlockPos b = Z6Haken.wachtOp(p, doel) ? pos(p, plek) : null;
            return b == null ? Map.of() : Map.of(PLEK, b);
        }));
        Vondsten.doelwit(SOEP_DOEL, Z6Vindbaar::zonderSoep);
    }

    /** z6_s15: the refugees who have no soup yet. */
    private static Map<String, BlockPos> zonderSoep(ServerPlayer p) {
        CompoundTag soep = Questlog.map(p, Z6Haken.SOEP);
        Map<String, BlockPos> m = new LinkedHashMap<>();
        for (int i = 1; i <= 3; i++) {
            String id = "z6_vluchteling_" + i;
            BlockPos b = soep.getBooleanOr(id, false) ? null : pos(p, "npc:" + id);
            if (b != null) {
                m.put(id, b);
            }
        }
        return m;
    }

    private static BlockPos pos(ServerPlayer p, String plek) {
        return QuestPlek.pos(p.level() instanceof ServerLevel sl ? sl : null, plek);
    }
}
