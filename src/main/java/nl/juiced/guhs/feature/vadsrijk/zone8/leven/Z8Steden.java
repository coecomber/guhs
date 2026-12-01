package nl.juiced.guhs.feature.vadsrijk.zone8.leven;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import nl.juiced.guhs.feature.vadsrijk.ritme.Steden;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Zone 8's towns for the three town tables (slice leven): the shared tables read these lists, so nobody else edits them. Town ids: z8_hert,
 * z8_zwaan, z8_beer, z8_das, z8_veld, z8_driesprong. Texts {@code vadsrijk.stadsleven.stad.<id>}, {@code vadsrijk.uritme.stad|krant.*.<id>},
 * ten lines {@code roddel.z8.0..9}, {@link #RODDEL} lines per town ({@code vadsrijk.z8leven.roddel.<id>.<n>}); sounds
 * {@code vr.stad.muziek.<id>_1/_2} and {@code vr.stad.sfeer.<id>}: all made by tools/features/vadsrijk_z8leven.py.
 */
public final class Z8Steden {
    /** Town id -> its kern area (in a fixed order). */
    public static final Map<String, String> GEBIED;
    /** stadsleven.Steden: town id -> its areas. */
    public static final Map<String, Set<String>> STADSLEVEN;
    /** stadsmuziek.StadsMuziek: town id -> its areas (two tunes each). */
    public static final Map<String, Set<String>> MUZIEK;
    /** Towns of {@link #MUZIEK} by the sea or the lake (the wave bed). */
    public static final Set<String> GOLFJES = Set.of("z8_beer", "z8_zwaan");
    /** Gossip lines per town. */
    public static final int RODDEL = 8;

    static {
        Map<String, String> g = new LinkedHashMap<>();
        g.put("z8_hert", "z8_hertenburcht");
        g.put("z8_zwaan", "z8_zwanenburcht");
        g.put("z8_beer", "z8_berenburcht");
        g.put("z8_das", "z8_dassenburcht");
        g.put("z8_veld", "z8_toernooiveld");
        g.put("z8_driesprong", "z8_driesprong");
        GEBIED = Collections.unmodifiableMap(g);
        Map<String, Set<String>> m = new LinkedHashMap<>();
        g.forEach((id, gebied) -> m.put(id, Set.of(gebied)));
        STADSLEVEN = Collections.unmodifiableMap(m);
        MUZIEK = STADSLEVEN;
    }

    private Z8Steden() {
    }

    private static Supplier<BlockPos> plek(String id) {
        return () -> Z8WereldPlekken.plek(id);
    }

    /**
     * ritme.Steden: day/night towns (a method: that class is still loading when it asks): the area's box, from y 58 up (the dungeon and
     * the Orde van de Mol lie below), a notice board, and the night market in De Driesprong and on the Bear's market.
     */
    public static List<Steden.Stad> ritme() {
        return List.of(stad("z8_hert", "z8_hert", null), stad("z8_zwaan", "z8_zwaan", null), stad("z8_beer", "z8_beer_plein", "z8_beer_markt"),
                stad("z8_das", "z8_das_poort", null), stad("z8_veld", "z8_scorebord", null), stad("z8_driesprong", "z8_driesprong", "z8_markt"));
    }

    private static Steden.Stad stad(String id, String bord, @Nullable String markt) {
        Z8WereldPlekken.Gebied g = Z8WereldPlekken.GEBIEDEN.stream().filter(k -> k.id().equals(GEBIED.get(id))).findFirst().orElseThrow();
        return new Steden.Stad(id, 8, g.x1(), g.z1(), g.x2(), g.z2(), 58, 400, Steden.Vorm.DOOS, plek(bord), markt == null ? null : plek(markt),
                List.of(g.id()));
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

    /** A gossip line of this town's own order (half of the time), or null = the general pool {@code roddel.z8}. */
    @Nullable
    public static String roddel(String stad, RandomSource r) {
        return GEBIED.containsKey(stad) && r.nextBoolean() ? Z8LevenRegistry.L + "roddel." + stad + "." + r.nextInt(RODDEL) : null;
    }
}
