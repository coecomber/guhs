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
 * below (guhs_vw_tools/PIEP_IDS.md). A resident stands on one of the world's standing spots; a find / little spot of our own hangs on one
 * of its places (anchor + offset), unless the world has a spot with exactly our id ({@code pp_vondst_<kind>_<n>} or the poi id itself).
 * NPCs snap to the floor of their own column at runtime (Npcs.zet).
 */
public final class PpLevenPlekken {
    private PpLevenPlekken() {
    }

    /** The published spots (PIEP_IDS.md), for when the class is not in the tree. */
    static final Map<String, BlockPos> NOOD = new LinkedHashMap<>();
    /** The wereld slice's spots (empty while it is not in the tree). */
    static final Map<String, BlockPos> WERELD = new LinkedHashMap<>();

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
        nood("pp_muisjesplein", 4800, 66, -1426);
        nood("pp_raadhuisje", 4800, 66, -1450);
        nood("pp_molen", 4808, 66, -1413);
        nood("pp_kaasmarkt", 4794, 66, -1432);
        nood("pp_theewijkje", 4782, 68, -1526);
        nood("pp_theetuin", 4714, 71, -1497);
        nood("pp_wortelholletjes", 4810, 67, -1268);
        nood("pp_kraamkamer", 4912, 65, -1243);
        nood("pp_kraamkamer_binnen", 4912, 65, -1252);
        nood("pp_kraamkamer_speelweide", 4912, 65, -1234);
        nood("pp_wensboom", 4950, 66, -1373);
        nood("pp_blub_oever", 5045, 64, -1406);
        nood("pp_zangkom", 5086, 66, -1400);
        nood("pp_zangkom_podium", 5094, 67, -1400);
        nood("pp_badhuis", 5040, 65, -1323);
        nood("pp_badhuis_bad", 5040, 65, -1319);
        nood("pp_vakantiehoekje", 5080, 66, -1262);
        nood("pp_hangmat_1", 5065, 66, -1257);
        nood("pp_hangmat_2", 5093, 66, -1251);
        nood("pp_boomgaard", 5062, 67, -1542);
        nood("pp_bijenkorf_2", 5068, 68, -1552);
        nood("pp_paddenstoelen", 4896, 68, -1572);
        nood("pp_bloemenvelden", 4924, 68, -1174);
        nood("pp_wolkenweide", 5156, 69, -1272);
        nood("pp_plonsjesrots", 4920, 65, -1346);
        nood("pp_bellendraaknest", 4920, 68, -1589);
        nood("pp_sluierval_grotje", 4929, 74, -1647);
        nood("pp_picknick_1", 4688, 69, -1374);
        nood("pp_picknick_2", 4814, 66, -1448);
        nood("pp_picknick_3", 4959, 64, -1367);
        nood("pp_picknick_4", 4784, 68, -1519);
        nood("pp_picknick_5", 5046, 69, -1556);
        nood("pp_picknick_6", 5022, 64, -1336);
        nood("pp_picknick_7", 4966, 69, -1140);
        nood("pp_picknick_8", 4782, 70, -1274);
        // the world's standing spots our residents and little spots use
        nood("pp_koor_1", 5093, 67, -1404);
        nood("pp_koor_2", 5092, 67, -1402);
        nood("pp_koor_3", 5092, 67, -1398);
        nood("pp_koor_4", 5093, 67, -1396);
        nood("pp_koor_5", 5096, 67, -1400);
        nood("pp_npc_badmeester", 5030, 65, -1320);
        nood("pp_npc_bloemen", 4920, 69, -1208);
        nood("pp_npc_boomgaard", 5054, 66, -1538);
        nood("pp_npc_burgemuis", 4803, 66, -1450);
        nood("pp_npc_dirigent", 5083, 66, -1404);
        nood("pp_npc_ingang_west", 4676, 67, -1394);
        nood("pp_npc_kaaskraam_1", 4784, 66, -1425);
        nood("pp_npc_kraamzuster", 4908, 65, -1241);
        nood("pp_npc_molenaar", 4805, 66, -1414);
        nood("pp_npc_oma_piep", 4802, 69, -1513);
        nood("pp_npc_paddenstoel", 4890, 68, -1566);
        nood("pp_npc_theepot_2", 4776, 68, -1518);
        nood("pp_npc_vakantie_1", 5076, 66, -1250);
        nood("pp_npc_visser", 5012, 64, -1358);
        nood("pp_npc_weide", 5148, 69, -1276);
        nood("pp_npc_wensboom", 4943, 66, -1375);
        nood("pp_npc_wortel_4", 4800, 67, -1283);
        nood("pp_npc_wortel_5", 4779, 70, -1256);
        nood("pp_npc_wortel_8", 4835, 65, -1298);
        nood("pp_npc_wortel_9", 4790, 69, -1221);
        nood("pp_npc_wortel_6", 4822, 68, -1235);
        nood("pp_npc_kaaskraam_4", 4815, 66, -1440);
        nood("pp_molen_binnen", 4808, 66, -1407);
        nood("pp_npc_kaaskraam_2", 4785, 66, -1440);
        nood("pp_npc_kaaskraam_3", 4816, 66, -1425);
        nood("pp_npc_kopje_1", 4820, 67, -1516);
        nood("pp_npc_kopje_2", 4780, 69, -1500);
        nood("pp_npc_kopje_4", 4818, 68, -1564);
        nood("pp_npc_kopje_5", 4742, 70, -1536);
        nood("pp_pluk_1", 4906, 69, -1210);
        nood("pp_pluk_2", 4890, 69, -1194);
        nood("pp_pluk_3", 4900, 69, -1180);
        nood("pp_pluk_4", 4874, 69, -1166);
        nood("pp_wezen_glimfee", 4954, 65, -1370);
        nood("pp_lelie_eilandje", 4986, 64, -1366);
        WERELD.putAll(lees());
        for (String id : NOOD.keySet()) {
            POI.put(id, wereld(id));
        }
        // little spots of our own, on an anchor
        poi("pp_kaasfontein", "pp_muisjesplein", 0, 0, 0);
        poi("pp_wiegje", "pp_kraamkamer_binnen", 0, 0, 0);
        poi("pp_bubbelei", "pp_kraamkamer_speelweide", 3, 0, 0);
        poi("pp_hangmat", "pp_hangmat_1", 0, 0, 0);
        poi("pp_bad", "pp_badhuis_bad", 0, 0, 0);
        poi("pp_deurtje_1", "pp_npc_wortel_5", 0, 0, 0);
        poi("pp_deurtje_2", "pp_npc_wortel_9", 0, 0, 0);
        poi("pp_deurtje_3", "pp_npc_wortel_8", 0, 0, 0);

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

        // the mice, the Blubs, the guhs: the world's own standing spots
        npc("pp_oma_piep", "pp_npc_oma_piep", 0, 0);
        npc("pp_kaasje", "pp_npc_burgemuis", 0, 0);
        npc("pp_poortmuis", "pp_npc_ingang_west", 0, 0);
        npc("pp_molenaar", "pp_npc_molenaar", 0, 0);
        npc("pp_kaasboer", "pp_npc_kaaskraam_1", 0, 0);
        npc("pp_theemuis", "pp_npc_theepot_2", 0, 0);
        npc("pp_wortelmuis", "pp_npc_wortel_4", 0, 0);
        npc("pp_paddenmuis", "pp_npc_paddenstoel", 0, 0);
        npc("pp_lampenmuis", "pp_npc_wensboom", 0, 0);
        npc("pp_zangmeester", "pp_npc_dirigent", 0, 0);
        npc("pp_koor_do", "pp_koor_1", 0, 0);
        npc("pp_koor_re", "pp_koor_2", 0, 0);
        npc("pp_koor_mi", "pp_koor_5", 0, 0);
        npc("pp_koor_fa", "pp_koor_3", 0, 0);
        npc("pp_koor_sol", "pp_koor_4", 0, 0);
        npc("pp_badmeester", "pp_npc_badmeester", 0, 0);
        npc("pp_visblub", "pp_npc_visser", 0, 0);
        npc("pp_kraamzuster", "pp_npc_kraamzuster", 0, 0);
        npc("pp_fruitguh", "pp_npc_boomgaard", 0, 0);
        npc("pp_bloemenguh", "pp_npc_bloemen", 0, 0);
        npc("pp_vakantieguh", "pp_npc_vakantie_1", 0, 0);
        npc("pp_herder", "pp_npc_weide", 0, 0);
        npc("pp_imker", "pp_bijenkorf_2", 0, 0);
        // the babies on the play meadow
        npc("pp_babyguh", "pp_kraamkamer_speelweide", -1, 1);   // (1.11.4: was (-2, 1), in the grass: nobody could click it)
        npc("pp_babyguh2", "pp_kraamkamer_speelweide", 1, -2);
        npc("pp_babymuis", "pp_kraamkamer_speelweide", 2, 1);   // (1.11.4: was (0, 2), in a flower)

        // the finds lie on the world's own reachable stand spots (the blanket: two blocks south of it)
        vondst("pp_herinnering", "pp_oma", "pp_wensboom", 0, 0, "pp_npc_wortel_6", 0, 0, "pp_npc_kaaskraam_4", 0, 0);
        vondst("pp_spaken", "pp_molen", "pp_molen_binnen", 0, 0, "pp_npc_kaaskraam_2", 0, 0, "pp_npc_kaaskraam_3", 0, 0);
        vondst("pp_kopjes", "pp_thee", "pp_npc_kopje_1", 0, 0, "pp_npc_kopje_2", 0, 0, "pp_npc_kopje_4", 0, 0, "pp_npc_kopje_5", 0, 0);
        vondst("pp_bloemspoor", "pp_eenhoorn1", "pp_pluk_1", 0, 0, "pp_pluk_2", 0, 0, "pp_pluk_3", 0, 0, "pp_pluk_4", 0, 0);
        vondst("pp_lampjes", "pp_feetje1", "pp_wensboom", 0, 0, "pp_npc_wensboom", 0, 0, "pp_wezen_glimfee", 0, 0, "pp_picknick_3", 0, 2, "pp_lelie_eilandje", 0, 0);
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
        NPC.put(id, POI.get(anker).offset(dx, 0, dz));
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
            java.lang.reflect.Method plek = c.getMethod("plek", String.class);
            for (String id : NOOD.keySet()) {
                if (!m.containsKey(id) && plek.invoke(null, id) instanceof BlockPos b) {
                    m.put(id, b);
                }
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            // (the wereld slice is not in this tree: the placeholders)
        }
        return m;
    }
}
