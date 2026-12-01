package nl.juiced.guhs.feature.vadsrijk.zone9.leven;

import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import nl.juiced.guhs.feature.vadsrijk.ritme.Steden;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;

/**
 * Zone 9's town (De Boekenlegger) for the three town tables (slice leven): the shared tables read these lists, so nobody else edits them.
 * Town id: {@code z9_boekenlegger} (the only town: no tale is one). Texts {@code vadsrijk.stadsleven.stad.<id>},
 * {@code vadsrijk.uritme.stad|krant.*.<id>}, ten lines {@code roddel.z9.0..9} (verhaal's); sounds {@code vr.stad.muziek.<id>_1/_2} and
 * {@code vr.stad.sfeer.<id>}: tools/features/vadsrijk_z9leven.py.
 */
public final class Z9Steden {
    public static final String BOEKENLEGGER = "z9_boekenlegger";
    /** stadsleven.Steden: town id -> its areas. */
    public static final Map<String, Set<String>> STADSLEVEN = Map.of(BOEKENLEGGER, Set.of(BOEKENLEGGER));
    /** stadsmuziek.StadsMuziek: town id -> its areas (two tunes each). */
    public static final Map<String, Set<String>> MUZIEK = STADSLEVEN;

    private Z9Steden() {
    }

    /** ritme.Steden: day/night towns (a method: that class is still loading when it asks): the village's circle, the notice board by the post office. */
    public static List<Steden.Stad> ritme() {
        Z9WereldPlekken.Gebied g = Z9WereldPlekken.GEBIEDEN.stream().filter(k -> k.id().equals(BOEKENLEGGER)).findFirst().orElseThrow();
        return List.of(new Steden.Stad(BOEKENLEGGER, 9, g.kern().minX(), g.kern().minZ(), g.kern().maxX(), g.kern().maxZ(), 58, 400, Steden.Vorm.OVAAL,
                () -> Z9WereldPlekken.plek("z9_post_deur"), null, List.of(BOEKENLEGGER)));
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
