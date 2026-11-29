package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;

/**
 * Het Piep Paradijs, slice leven: every spot this slice uses. The world is the wereld slice's: its spots
 * ({@code piep.wereld.PpPlekken}, ids {@code pp_*}) are read by name (reflection, null-safe) and win over the fallback coordinates
 * below (renders-paradijs/RENDERS_PARADIJS.md). An NPC / find / little spot of our own hangs on one of those spots (anchor + offset),
 * unless the world has a spot with exactly our id ({@code pp_npc_<naam>}, {@code pp_vondst_<kind>_<n>}, or the poi id itself).
 * NPCs snap to the floor of their own column at runtime (Npcs.zet).
 */
public final class PpLevenPlekken {
    private PpLevenPlekken() {
    }

    /** The wereld slice's spots (empty while it is not in the tree). */
    static final Map<String, BlockPos> WERELD = lees();
    /** Placeholders: RENDERS_PARADIJS.md + _bron/pindeling.py. */
    static final Map<String, BlockPos> NOOD = new LinkedHashMap<>();

    /** Every poi of this slice (quests, the book, rest spots). */
    public static final Map<String, BlockPos> POI = new LinkedHashMap<>();
    public static final Map<String, BlockPos> NPC = new LinkedHashMap<>();
    /** Finds per kind, only while their quest runs ({@link #VONDST_QUEST}). */
    public static final Map<String, Map<String, BlockPos>> VONDST = new LinkedHashMap<>();
    public static final Map<String, String> VONDST_QUEST = new LinkedHashMap<>();
    /** The quarters of the book ("Plekjes"), the picnic blankets, the secrets: id -> spot. */
    public static final Map<String, BlockPos> WIJKEN = new LinkedHashMap<>();
    public static final Map<String, BlockPos> KLEEDJES = new LinkedHashMap<>();
    public static final Map<String, BlockPos> GEHEIMEN = new LinkedHashMap<>();

    /** Distance at which a spot objective / a quarter / a find counts. */
    public static final double POI_STRAAL = 6, POI_HOOGTE = 9, VIND_STRAAL = 2.6, VIND_HOOGTE = 6;

    static {
        nood("pp_muisjesplein", 4800, 66, -1432);
        nood("pp_raadhuisje", 4800, 66, -1452);
        nood("pp_molen", 4812, 66, -1410);
        nood("pp_kaasmarkt", 4788, 66, -1440);
        nood("pp_theewijkje", 4782, 68, -1530);
        nood("pp_theetuin", 4714, 69, -1500);
        nood("pp_wortelholletjes", 4800, 68, -1260);
        nood("pp_kraamkamer", 4912, 65, -1252);
        nood("pp_wensboom", 4950, 66, -1372);
        nood("pp_blub_oever", 5046, 65, -1394);
        nood("pp_zangkom", 5088, 64, -1400);
        nood("pp_badhuis", 5038, 64, -1322);
        nood("pp_vakantiehoekje", 5080, 66, -1258);
        nood("pp_boomgaard", 5060, 67, -1530);
        nood("pp_paddenstoelen", 4906, 68, -1566);
        nood("pp_bloemenvelden", 4890, 68, -1190);
        nood("pp_wolkenweide", 5160, 69, -1270);
        nood("pp_plonsjesrots", 4920, 65, -1346);
        nood("pp_bellendraaknest", 4920, 68, -1594);
        nood("pp_sluierval_grotje", 4929, 68, -1654);
        nood("pp_picknick_1", 4688, 66, -1374);
        nood("pp_picknick_2", 4812, 66, -1446);
        nood("pp_picknick_3", 4958, 66, -1370);
        nood("pp_picknick_4", 4786, 68, -1530);
        nood("pp_picknick_5", 5046, 67, -1548);
        nood("pp_picknick_6", 5024, 64, -1342);
        nood("pp_picknick_7", 4966, 66, -1136);
        nood("pp_picknick_8", 4784, 70, -1276);
        for (String id : NOOD.keySet()) {
            POI.put(id, wereld(id));
        }
        // little spots of our own, on an anchor
        poi("pp_kaasfontein", "pp_muisjesplein", 3, 0, 0);
        poi("pp_wiegje", "pp_kraamkamer", 4, 0, 5);
        poi("pp_bubbelei", "pp_kraamkamer", -5, 0, 5);
        poi("pp_hangmat", "pp_vakantiehoekje", 3, 0, 3);
        poi("pp_bad", "pp_badhuis", 0, 0, 6);
        poi("pp_deurtje_1", "pp_wortelholletjes", -24, 2, 4);
        poi("pp_deurtje_2", "pp_wortelholletjes", 20, 1, 30);
        poi("pp_deurtje_3", "pp_wortelholletjes", 40, 0, -38);
        poi("pp_westpoort", "pp_picknick_1", -24, 0, -18);

        for (String id : new String[] {"pp_muisjesplein", "pp_raadhuisje", "pp_molen", "pp_kaasmarkt", "pp_theewijkje", "pp_wortelholletjes",
                "pp_kraamkamer", "pp_wensboom", "pp_plonsjesrots", "pp_blub_oever", "pp_zangkom", "pp_badhuis", "pp_vakantiehoekje", "pp_boomgaard",
                "pp_paddenstoelen", "pp_bloemenvelden", "pp_wolkenweide"}) {
            WIJKEN.put(id, POI.get(id));
        }
        for (int i = 1; i <= 8; i++) {
            KLEEDJES.put("pp_picknick_" + i, POI.get("pp_picknick_" + i));
        }
        for (String id : new String[] {"pp_sluierval_grotje", "pp_bellendraaknest", "pp_theetuin"}) {
            GEHEIMEN.put(id, POI.get(id));
        }

        // the mice
        npc("pp_oma_piep", "pp_theewijkje", 3, 2);
        npc("pp_kaasje", "pp_raadhuisje", 0, 1);
        npc("pp_poortmuis", "pp_westpoort", 4, 0);
        npc("pp_molenaar", "pp_molen", 2, 3);
        npc("pp_kaasboer", "pp_kaasmarkt", 1, 2);
        npc("pp_theemuis", "pp_theewijkje", -3, -2);
        npc("pp_wortelmuis", "pp_wortelholletjes", 2, 2);
        npc("pp_paddenmuis", "pp_paddenstoelen", 2, 2);
        npc("pp_lampenmuis", "pp_wensboom", -3, 2);
        // the Blubs
        npc("pp_zangmeester", "pp_zangkom", 0, 3);
        npc("pp_koor_do", "pp_zangkom", -5, -3);
        npc("pp_koor_re", "pp_zangkom", -3, -5);
        npc("pp_koor_mi", "pp_zangkom", 0, -6);
        npc("pp_koor_fa", "pp_zangkom", 3, -5);
        npc("pp_koor_sol", "pp_zangkom", 5, -3);
        npc("pp_badmeester", "pp_badhuis", 3, 2);
        npc("pp_visblub", "pp_blub_oever", -2, 2);
        // the guhs and the babies
        npc("pp_kraamzuster", "pp_kraamkamer", 1, 3);
        npc("pp_babyguh", "pp_kraamkamer", 4, 6);
        npc("pp_babyguh2", "pp_kraamkamer", -2, 7);
        npc("pp_babymuis", "pp_kraamkamer", 1, 8);
        npc("pp_fruitguh", "pp_boomgaard", 2, 1);
        npc("pp_imker", "pp_boomgaard", -8, 6);
        npc("pp_bloemenguh", "pp_bloemenvelden", 2, 2);
        npc("pp_vakantieguh", "pp_vakantiehoekje", -2, 1);
        npc("pp_herder", "pp_wolkenweide", 0, 2);

        vondst("pp_herinnering", "pp_oma", "pp_wensboom", 8, -7, "pp_wortelholletjes", -16, -8, "pp_muisjesplein", -9, 6);
        vondst("pp_spaken", "pp_molen", "pp_molen", 8, 4, "pp_molen", -7, 9, "pp_muisjesplein", 6, 12);
        vondst("pp_kopjes", "pp_thee", "pp_theewijkje", 12, 8, "pp_theewijkje", -14, 10, "pp_theewijkje", 6, -18, "pp_theewijkje", -10, -14);
        vondst("pp_bloemspoor", "pp_eenhoorn1", "pp_bloemenvelden", 10, -8, "pp_bloemenvelden", 18, 2, "pp_bloemenvelden", 8, 14, "pp_bloemenvelden", -12, 12);
        vondst("pp_lampjes", "pp_feetje1", "pp_wensboom", 7, 3, "pp_wensboom", -8, 1, "pp_wensboom", 3, -10, "pp_wensboom", -5, -9, "pp_wensboom", 0, 5);
    }

    private static void nood(String id, int x, int y, int z) {
        NOOD.put(id, new BlockPos(x, y, z));
    }

    /** The world's spot of this id, else the placeholder. */
    private static BlockPos wereld(String id) {
        BlockPos b = WERELD.get(id);
        return b != null ? b : NOOD.get(id);
    }

    private static void poi(String id, String anker, int dx, int dy, int dz) {
        BlockPos b = WERELD.get(id);
        POI.put(id, b != null ? b : POI.get(anker).offset(dx, dy, dz));
    }

    private static void npc(String id, String anker, int dx, int dz) {
        BlockPos b = WERELD.get("pp_npc_" + id.substring(3));
        NPC.put(id, b != null ? b : POI.get(anker).offset(dx, 0, dz));
    }

    private static void vondst(String soort, String quest, Object... plekken) {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        for (int i = 0; i + 2 < plekken.length; i += 3) {
            int n = i / 3 + 1;
            BlockPos b = WERELD.get("pp_vondst_" + soort.substring(3) + "_" + n);
            m.put(soort.substring(3) + "_" + n, b != null ? b : POI.get((String) plekken[i]).offset((int) plekken[i + 1], 0, (int) plekken[i + 2]));
        }
        VONDST.put(soort, m);
        VONDST_QUEST.put(soort, quest);
    }

    @Nullable
    public static BlockPos poi(String id) {
        return POI.get(id);
    }

    /** Is the wereld slice in this tree? */
    public static boolean metWereld() {
        return !WERELD.isEmpty();
    }

    /** Every public static {@code Map<String, BlockPos>} of the wereld slice's PpPlekken, ids "pp_*". */
    private static Map<String, BlockPos> lees() {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        try {
            Class<?> c = Class.forName("nl.juiced.guhs.feature.vadsrijk.piep.wereld.PpPlekken");
            for (Field f : c.getFields()) {
                if (Modifier.isStatic(f.getModifiers()) && f.get(null) instanceof Map<?, ?> x) {
                    x.forEach((k, v) -> {
                        if (k instanceof String s && s.startsWith("pp_") && v instanceof BlockPos b) {
                            m.putIfAbsent(s, b);
                        }
                    });
                }
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            // (the wereld slice is not in this tree: the placeholders)
        }
        return m;
    }
}
