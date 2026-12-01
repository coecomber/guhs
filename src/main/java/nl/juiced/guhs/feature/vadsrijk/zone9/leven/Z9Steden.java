package nl.juiced.guhs.feature.vadsrijk.zone9.leven;

import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import nl.juiced.guhs.feature.vadsrijk.ritme.Steden;

/**
 * Zone 9's town (De Boekenlegger) for the three town tables (slice leven; empty until then, z9-contract): the shared tables read these
 * lists, so nobody else edits them. Town id: {@code z9_boekenlegger} (the only town: no tale is one). Adding it needs its lang keys
 * ({@code vadsrijk.stadsleven.stad.<id>}, {@code vadsrijk.uritme.stad|krant.titel.<id>}), ten lines {@code roddel.z9.0..9} and, for
 * {@link #MUZIEK}, the sounds {@code vr.stad.muziek.<id>_1/_2} and {@code vr.stad.sfeer.<id>}.
 */
public final class Z9Steden {
    /** stadsleven.Steden: town id -> its areas. */
    public static final Map<String, Set<String>> STADSLEVEN = Map.of();
    /** stadsmuziek.StadsMuziek: town id -> its areas (two tunes each). */
    public static final Map<String, Set<String>> MUZIEK = Map.of();

    private Z9Steden() {
    }

    /** ritme.Steden: day/night towns (a method: that class is still loading when it asks). */
    public static List<Steden.Stad> ritme() {
        return List.of();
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
