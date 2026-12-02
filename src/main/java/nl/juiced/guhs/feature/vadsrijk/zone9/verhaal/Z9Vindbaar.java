package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;

/**
 * 1.11.6 "Vindbaar" in zone 9 (looks: data/guhs/vadsrijk/vondsten/z9.json; existing items and blocks, no new models). The old finder
 * stays {@link Z9Vondsten} (strips, treasures, letters, secrets: those stay hidden and unchanged); this only adds:
 * <ul>
 *   <li>the find quests ({@link Z9VerhaalPlekken#VONDST}): objects you right-click ({@link Z9Vondsten#vind}); the apples are a collect
 *   objective, so their objective is the item; the signs of nobody and the footprints are already in the world (no object of our own);</li>
 *   <li>objectives with several places (hedge, building spots, baskets, the seven Blubs, reading spots): the nearest one still to do;</li>
 *   <li>the one-place objectives: only a look in the data. Story order: {@link Vondsten#IN_VOLGORDE}.</li>
 * </ul>
 * Texts never name what is still hidden (Doornguhsje before her castle is found, the word under the dog-ear, the culprits).
 */
final class Z9Vindbaar {
    static final Map<String, String> DOEL = Map.of("z9_appel", "guhs:vr_z9_npc_appel");
    /** Objectives that may be done in any order (Z9Haken.LOS): quest -> objective indexes ({@link Vondsten#groep}). */
    static final Map<String, Integer[]> GROEP = Map.of("z9_bi1_huizen", new Integer[] {0, 1, 2});

    private Z9Vindbaar() {
    }

    static String doel(String soort) {
        return DOEL.getOrDefault(soort, "teller:" + soort);
    }

    /** True = this find kind is clicked now: the old glitter and finding by walking stay off. */
    static boolean klik(String soort) {
        VondstLook l = VondstLook.van(doel(soort));
        return l != null && !l.vanzelf();   // (registered at startup by registreer)
    }

    static void registreer() {
        Vondsten.IN_VOLGORDE.add("z9_");
        GROEP.forEach(Vondsten::groep);
        Z9VerhaalPlekken.VONDST.forEach((soort, plekken) -> Vondsten.vondst(doel(soort), soort, plekken, (p, sl, id, b) -> Z9Vondsten.vind(p, sl, soort, id, b)));
        plekken("z9:heg", "z9_heg_", 3, "heg_");
        plekken("z9:huis_wolf", "z9_bouw_", 3, "bouw_");
        plekken("z9:mandje", "z9_mandje_", 3, "mandje_");
        Vondsten.doelwit("z9:handdoek", p -> lijst(p, Z9Haken.BLUBS, true, "handdoek_"));
        Vondsten.doelwit("z9:voorlezen", p -> lijst(p, Z9Haken.VOORLEES, false, "voorlees_"));
    }

    private static void plekken(String doel, String poi, int n, String gehad) {
        Vondsten.doelwit(doel, p -> {
            Map<String, BlockPos> m = new LinkedHashMap<>();
            for (int i = 1; i <= n; i++) {
                BlockPos b = Z9VerhaalPlekken.poi(poi + i);
                if (b != null && !Z9Haken.gehad(p, gehad + i)) {
                    m.put("" + i, b);
                }
            }
            return m;
        });
    }

    /** NPCs (where they stand) or pois by id, done once the one-off moment gehad + id is there. */
    private static Map<String, BlockPos> lijst(ServerPlayer p, List<String> ids, boolean npc, String gehad) {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        for (String id : ids) {
            BlockPos b = npc ? Z9VerhaalPlekken.NPC.get(id) : Z9VerhaalPlekken.poi(id);
            if (b != null && !Z9Haken.gehad(p, gehad + id) && (!npc || Z9Zicht.ziet(p, id))) {
                m.put(id, b);
            }
        }
        return m;
    }
}
