package nl.juiced.guhs.feature.vadsrijk.zone10.leven;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.ritme.Steden;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10's towns for the three town tables (slice leven): the shared tables read these lists, so nobody else edits them (SPELEN10 10,
 * BESLOTEN S7).
 * <ul>
 *   <li>{@code zone10_onderdak}: the resistance town of hall 1: town life, its two tunes (accordion, wooden flute, knitting needles), day and
 *   night with the newspaper "Het Kiertje" on the board by the post; its own rhythm (lamps, soup, the knitting hour: {@link Z10Ritme}).</li>
 *   <li>{@code zone10_dorp_dieptal}: the miners' village of hall 3: town life, the miners' choir as its two tunes, day and night with "De
 *   Ploegwissel" at the ploeghuis; the shift change every two game hours ({@link Z10Ritme}).</li>
 *   <li>{@code zone10_steiger}: De Duistere Steiger in De Glimgrot: town life only (no music there: BESLOTEN S7, its streek is
 *   {@link Z10Leven#STREKEN}).</li>
 * </ul>
 * Texts {@code vadsrijk.stadsleven.stad.<id>}, {@code vadsrijk.uritme.stad|krant.*.<id>}, ten lines {@code roddel.z10.0..9}; sounds
 * {@code vr.stad.muziek.<id>_1/_2} and {@code vr.stad.sfeer.<id>}: tools/features/vadsrijk_zone10_leven.py.
 */
public final class Z10Steden {
    public static final String ONDERDAK = "zone10_onderdak", DIEPTAL = "zone10_dorp_dieptal", STEIGER = "zone10_steiger";
    /** stadsleven.Steden: town id -> its areas. */
    public static final Map<String, Set<String>> STADSLEVEN = vast(ONDERDAK, DIEPTAL, STEIGER);
    /** stadsmuziek.StadsMuziek: town id -> its areas (two tunes each). */
    public static final Map<String, Set<String>> MUZIEK = vast(ONDERDAK, DIEPTAL);

    private Z10Steden() {
    }

    private static Map<String, Set<String>> vast(String... ids) {
        Map<String, Set<String>> m = new LinkedHashMap<>();
        for (String id : ids) {
            m.put(id, Set.of(id));
        }
        return java.util.Collections.unmodifiableMap(m);
    }

    /** ritme.Steden: day/night towns (a method: that class is still loading when it asks): the area's box as an ellipse, the board. */
    public static List<Steden.Stad> ritme() {
        List<Steden.Stad> l = new ArrayList<>();
        stad(l, ONDERDAK, "zone10_post");
        stad(l, DIEPTAL, "zone10_ploeghuis");
        return l;
    }

    private static void stad(List<Steden.Stad> l, String id, String bord) {
        Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(id);
        if (g == null) {
            return;
        }
        var k = g.kern();
        BlockPos midden = new BlockPos((k.minX() + k.maxX()) / 2, 76, (k.minZ() + k.maxZ()) / 2);
        int minY = k.laag() != null && k.laag().heeftY() ? k.laag().minY() : 40, maxY = k.laag() != null && k.laag().heeftY() ? k.laag().maxY() : 160;
        l.add(new Steden.Stad(id, 10, k.minX(), k.minZ(), k.maxX(), k.maxZ(), minY, maxY, Steden.Vorm.OVAAL,
                () -> {
                    BlockPos b = Z10WereldPlekken.plek(bord);
                    return b != null ? b : midden;
                }, null, List.of(id)));
    }

    @Nullable
    public static String muziekStad(String gebied) {
        for (Map.Entry<String, Set<String>> e : MUZIEK.entrySet()) {
            if (e.getValue().contains(gebied)) {
                return e.getKey();
            }
        }
        return null;
    }
}
