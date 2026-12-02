package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Z8Wapens;

/**
 * 1.11.6 "Vindbaar" in zone 8 (looks: data/guhs/vadsrijk/vondsten/z8.json; existing items and blocks, no new models):
 * <ul>
 *   <li>the find quests ({@link Z8VerhaalPlekken#VONDST}): objects you right-click ({@link Z8Haken#vind}); the poem lines on the garden
 *   swans stay "vanzelf" (you sail past them); the feast oats are a collect objective, so their objective is the item;</li>
 *   <li>the four Grauwe brieven of z8_s07 (the fifth, Brie's, only opens after the raid and is not one of them);</li>
 *   <li>objectives with several places (bears to hug, pulleys, mud pools, bowls, stamps, banners, the three Das knights): the nearest one
 *   you still have to do, from the zone's own memory;</li>
 *   <li>the one-place objectives: only a look in the data, their poi or NPC is the spot. Story order: {@link Vondsten#IN_VOLGORDE}.</li>
 * </ul>
 * Progress stays in the old maps; nothing here writes.
 */
final class Z8Vondsten {
    /** Find kinds whose objective is not "teller:&lt;kind&gt;" (a collect objective: the item). */
    static final Map<String, String> DOEL = Map.of("z8_haver", "guhs:vr_z8_npc_haver");
    /** The letters of z8_s07_postgeheim (its text: Das garden, Het Jachtbos, under the toll bridge, the Grensheuvel). */
    static final List<String> BRIEVEN = List.of("hobby", "verslag", "bestelling", "duim");
    static final String BRIEF_QUEST = "z8_s07_postgeheim";
    /**
     * Objectives that may be done in any order (Z8Haken.LOS): quest -> objective indexes. For {@code Vondsten.groep} of the final
     * core (not in a2825c3b8): {@code GROEP.forEach((q, i) -> Vondsten.groep(q, i))}.
     */
    static final Map<String, Integer[]> GROEP = Map.of("z8_he2_proefrit", new Integer[] {0, 1, 2});

    private Z8Vondsten() {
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
        Vondsten.IN_VOLGORDE.add("z8_");
        Z8VerhaalPlekken.VONDST.forEach((soort, plekken) -> Vondsten.vondst(doel(soort), soort, plekken, (p, sl, id, b) -> Z8Haken.vind(p, sl, soort, id, b)));
        Map<String, BlockPos> brief = new LinkedHashMap<>();
        BRIEVEN.forEach(id -> brief.put(id, Z8VerhaalPlekken.BRIEF.get(id)));
        Vondsten.vondst("teller:" + Z8Haken.BRIEVEN, Z8Haken.BRIEVEN, brief, (p, sl, id, b) -> {
            Z8Verhaal.brief(p, id);
            Questlog.kijkLive(p);
        });
        // several places, in any order
        plekken("z8:katrol", "z8_katrol_", 3, (p, i) -> Z8Haken.gehad(p, "katrol_" + i) || beweging(p, "katrol").getBooleanOr("" + i, false));
        plekken("z8:modder", "z8_modder_", 3, (p, i) -> Z8Haken.gehad(p, "modder_" + i));
        plekken("z8:voer_knecht", "z8_kom_", 3, (p, i) -> Z8Haken.gehad(p, "kom_" + i));
        plekken("z8:mol_stamp", "z8_mol_stamp_", 3, (p, i) -> Z8Haken.gehad(p, "stamp_" + i));
        Vondsten.doelwit("z8spel:wapen:vaandel", p -> {
            Map<String, BlockPos> m = new LinkedHashMap<>();
            int geteld = Spelers.data(p).extra(Z8Wapens.DATA).getIntOr("geteld", 0);
            for (int i = 0; i < Z8Wapens.ORDES.size(); i++) {
                BlockPos b = Z8VerhaalPlekken.poi("z8_vaandel_" + Z8Wapens.ORDES.get(i) + "_1");
                if ((geteld & 1 << i) == 0 && b != null) {
                    m.put(Z8Wapens.ORDES.get(i), b);
                }
            }
            return m;
        });
        npcs("z8:omhelzing", Z8Haken.BEREN.stream().sorted().toList(), id -> "omhelsd_" + id);
        npcs("z8:knabbeltest", Z8Haken.KNABBELRIDDERS.stream().sorted().toList(), id -> "knabbel_" + id);
    }

    @FunctionalInterface
    private interface Gedaan {
        boolean al(ServerPlayer p, int i);
    }

    /** "doel" at the pois prefix1..n; the ids are "1".."n". */
    private static void plekken(String doel, String poi, int n, Gedaan gedaan) {
        Vondsten.doelwit(doel, p -> {
            Map<String, BlockPos> m = new LinkedHashMap<>();
            for (int i = 1; i <= n; i++) {
                BlockPos b = Z8VerhaalPlekken.poi(poi + i);
                if (b != null && !gedaan.al(p, i)) {
                    m.put("" + i, b);
                }
            }
            return m;
        });
    }

    /** "doel" at NPCs (where they stand); done once the one-off moment {@code gehad} is there. */
    private static void npcs(String doel, List<String> ids, java.util.function.Function<String, String> gehad) {
        Predicate<String> zichtbaar = id -> Z8VerhaalPlekken.NPC.containsKey(id);
        Vondsten.doelwit(doel, p -> {
            Map<String, BlockPos> m = new LinkedHashMap<>();
            for (String id : ids) {
                if (zichtbaar.test(id) && Z8Zicht.ziet(p, id) && !Z8Haken.gehad(p, gehad.apply(id))) {
                    m.put(id, Z8VerhaalPlekken.NPC.get(id));
                }
            }
            return m;
        });
    }

    private static CompoundTag beweging(ServerPlayer p, String naam) {
        return Spelers.data(p).extra("z8beweging").getCompoundOrEmpty(naam);
    }
}
