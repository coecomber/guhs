package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.indeling.VastelandVorm;

/**
 * Where the residents of Het Piep Paradijs live: every row = one group at a place of the world slice ({@code PpPlekken}, read by name
 * so there is no compile dependency; the fallback is the layout of renders-paradijs). The tiers of the design: Pieppiepmuisjes first,
 * then Blubs + guhs + baby guhs, then the fluffies, the water friends and the sheep.
 */
final class PpPlaatsen {
    /** One home: key (unique), place, offset, how far they stroll, species, how many, only at night. */
    record Thuis(String sleutel, String poi, int dx, int dz, int straal, PpSoort soort, int aantal, float schaal) {
        BlockPos plek() {
            return PpPlaatsen.plek(poi).offset(dx, 0, dz);
        }
    }

    /** The layout's coordinates (pindeling.py; y = the render's walking height): used until the world slice has the place. */
    private static final Map<String, BlockPos> RENDER = new HashMap<>();
    private static final Map<String, Optional<BlockPos>> GEVONDEN = new ConcurrentHashMap<>();
    static final List<Thuis> ALLE = new ArrayList<>();

    private static void r(String id, int x, int y, int z) {
        RENDER.put(id, new BlockPos(x, y, z));
    }

    static {
        r("pp_muisjesplein", 4800, 66, -1432);
        r("pp_raadhuisje", 4800, 66, -1457);
        r("pp_molen", 4808, 66, -1405);
        r("pp_kaasmarkt", 4800, 66, -1432);
        r("pp_theewijkje", 4782, 68, -1530);
        r("pp_theetuin", 4714, 69, -1500);
        r("pp_wortelholletjes", 4800, 68, -1260);
        r("pp_kraamkamer", 4912, 65, -1252);
        r("pp_wensboom", 4950, 66, -1380);
        r("pp_blub_oever", 5046, 65, -1394);
        r("pp_zangkom", 5088, 66, -1400);
        r("pp_badhuis", 5038, 65, -1316);
        r("pp_vakantiehoekje", 5080, 66, -1258);
        r("pp_boomgaard", 5060, 67, -1530);
        r("pp_paddenstoelen", 4906, 68, -1566);
        r("pp_bloemenvelden", 4890, 68, -1190);
        r("pp_wolkenweide", 5160, 69, -1270);
        r("pp_plonsjesrots", 4920, 65, -1346);
        r("pp_bellendraaknest", 4920, 68, -1594);
        r("pp_meer", 4950, 64, -1380);
        r("pp_waterlelie_2", 5000, 63, -1399);
        r("pp_anker_plonsje", 4904, 62, -1350);
        r("pp_wezen_eenhoorn", 4850, 70, -1180);

        // first tier: the mice, everywhere in their own quarters
        t("pp_muisjesplein", -5, -2, 9, PpSoort.MUISJE, 4, 3);
        t("pp_kaasmarkt", 8, 6, 8, PpSoort.MUISJE, 3, 1);
        t("pp_raadhuisje", 0, 8, 7, PpSoort.MUISJE, 3, 1);
        t("pp_molen", 5, 5, 8, PpSoort.MUISJE, 3, 1);
        t("pp_theewijkje", 0, 0, 14, PpSoort.MUISJE, 4, 2);
        t("pp_wortelholletjes", -10, 0, 14, PpSoort.MUISJE, 3, 2);
        t("pp_wensboom", 4, 6, 8, PpSoort.MUISJE, 3, 1);
        t("pp_theetuin", 0, 0, 7, PpSoort.MUISJE, 3, 1);
        klein("pp_kraamkamer_speelweide|pp_kraamkamer", 3, 2, 7, PpSoort.MUISJE, 3, 0.62f);
        t("pp_vakantiehoekje", 8, -6, 8, PpSoort.MUISJE, 2, 1);
        // second tier: Blubs, guhs, baby guhs
        t("pp_blub_oever", -6, 4, 14, PpSoort.BLUB, 4, 3);
        t("pp_zangkom", -8, 0, 8, PpSoort.BLUB, 4, 1);
        t("pp_badhuis", 4, -5, 8, PpSoort.BLUB, 3, 1);
        t("pp_vakantiehoekje", 0, 0, 12, PpSoort.GUH, 3, 2);
        t("pp_wolkenweide", -20, 10, 12, PpSoort.GUH, 2, 1);
        t("pp_boomgaard", 10, 12, 12, PpSoort.GUH, 2, 1);
        t("pp_kraamkamer_speelweide|pp_kraamkamer", -2, 0, 7, PpSoort.BABYGUH, 3, 2);
        // third tier: the fluffies
        t("pp_boomgaard", 0, 0, 18, PpSoort.PLUISVINKJE, 3, 2);
        t("pp_boomgaard", -12, 8, 16, PpSoort.PLUISEEKHOORNTJE, 2, 1);
        t("pp_paddenstoelen", 8, -4, 14, PpSoort.PLUISEEKHOORNTJE, 2, 1);
        t("pp_paddenstoelen", -5, 6, 14, PpSoort.PLUISEGELTJE, 3, 2);
        t("pp_wezen_konijn|pp_wortelholletjes", 4, 4, 16, PpSoort.GUH_KONIJNTJE, 3, 2);
        t("pp_wezen_wolkenschaap|pp_wolkenweide", 6, -14, 14, PpSoort.HERTGUHTJE, 3, 1);
        t("pp_bloemenvelden", 10, 6, 16, PpSoort.LIEVEHEERSBEESTJE, 3, 2);
        t("pp_bloemenvelden", -14, 0, 16, PpSoort.KNABBELVLINDERTJE, 4, 2);
        t("pp_theetuin", 2, 2, 6, PpSoort.KNABBELVLINDERTJE, 3, 1);
        // water friends
        t("pp_badhuis", -8, -14, 9, PpSoort.SCHILLY, 2, 1);
        t("pp_badhuis", -2, -24, 8, PpSoort.POEPSCHILLY, 2, 1);
        t("pp_waterlelie_2|pp_blub_oever", 4, 6, 14, PpSoort.GUHXOLOTL, 3, 2);
        t("pp_blub_oever", -30, -16, 18, PpSoort.GUH_EENDJE, 4, 1);
        t("pp_meer", -44, -10, 18, PpSoort.GUH_EENDJE, 4, 1);
        t("pp_meer", 24, 34, 22, PpSoort.KOI, 4, 1);
        t("pp_meer", -26, -44, 20, PpSoort.KOI, 4, 1);
        t("pp_meer", 10, -34, 20, PpSoort.KNABBELKOI, 2, 1);
        t("pp_meer", 34, -16, 20, PpSoort.STERRENVISJE, 4, 1);
        t("pp_meer", -56, 40, 18, PpSoort.KIKKERGUH, 3, 1);
        t("pp_meer", 10, 66, 18, PpSoort.KIKKERGUH, 3, 1);
        t("pp_wezen_wolkenschaap|pp_wolkenweide", 0, 0, 20, PpSoort.WOLKENSCHAAPJE, 3, 2);
        // the new creatures
        t("pp_wezen_eenhoorn|pp_bloemenvelden", 0, 0, 24, PpSoort.PLUISEENHOORNTJE, 3, 1);
        t("pp_bellendraaknest", 0, 0, 9, PpSoort.BELLENDRAAKJE, 3, 1);
        t("pp_anker_plonsje|pp_plonsjesrots", 0, 0, 34, PpSoort.PLONSJE, 1, 1);
        t("pp_bloemenvelden", 6, -6, 18, PpSoort.GLIMFEETJE, 3, 1);
        t("pp_wensboom", 0, 0, 16, PpSoort.GLIMFEETJE, 4, 1);
        t("pp_wolkenweide", -8, -4, 16, PpSoort.GLIMFEETJE, 3, 1);
        t("pp_paddenstoelen", 0, 0, 12, PpSoort.GLIMFEETJE, 2, 1);
    }

    private PpPlaatsen() {
    }

    private static void t(String poi, int dx, int dz, int straal, PpSoort s, int n, int groepen) {
        for (int i = 0; i < groepen; i++) {   // several groups of a kind: round the place
            double a = i * Math.PI * 2 / Math.max(1, groepen);
            int ox = groepen == 1 ? 0 : (int) Math.round(Math.cos(a) * straal * 0.6), oz = groepen == 1 ? 0 : (int) Math.round(Math.sin(a) * straal * 0.6);
            ALLE.add(new Thuis(poi + ":" + s.id() + ":" + ALLE.size(), poi, dx + ox, dz + oz, straal, s, n, 1f));
        }
    }

    private static void klein(String poi, int dx, int dz, int straal, PpSoort s, int n, float schaal) {
        ALLE.add(new Thuis(poi + ":" + s.id() + ":" + ALLE.size(), poi, dx, dz, straal, s, n, schaal));
    }

    /** Inside the basin (the ring's inner edge)? */
    static boolean inBekken(double x, double z) {
        if (Math.abs(x - VastelandVorm.RING_X) > VastelandVorm.RING_RO || Math.abs(z - VastelandVorm.RING_Z) > VastelandVorm.RING_RO) {
            return false;
        }
        double[] r = VastelandVorm.ring(x, z);
        return r[0] <= r[1];
    }

    /** A place of the Paradise: the world slice's {@code PpPlekken} (method {@code plek(String)} or any static map), else the layout. */
    static BlockPos plek(String ids) {
        for (String id : ids.split("\\|")) {   // ("exact|else this one")
            Optional<BlockPos> p = GEVONDEN.computeIfAbsent(id, PpPlaatsen::zoek);
            if (p.isPresent()) {
                return p.get();
            }
        }
        for (String id : ids.split("\\|")) {
            if (RENDER.containsKey(id)) {
                return RENDER.get(id);
            }
        }
        return RENDER.get("pp_wensboom");
    }

    private static Optional<BlockPos> zoek(String id) {
        try {
            Class<?> c = Class.forName("nl.juiced.guhs.feature.vadsrijk.piep.wereld.PpPlekken");
            try {
                Method m = c.getMethod("plek", String.class);
                if (m.invoke(null, id) instanceof BlockPos p) {
                    return Optional.of(p);
                }
            } catch (NoSuchMethodException e) {
                // (then a map)
            }
            for (Field f : c.getFields()) {
                if (Modifier.isStatic(f.getModifiers()) && f.get(null) instanceof Map<?, ?> m && m.get(id) instanceof BlockPos p) {
                    return Optional.of(p);
                }
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            // (not there (yet): the layout)
        }
        return Optional.empty();
    }
}
