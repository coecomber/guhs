package nl.juiced.guhs.feature.vadsrijk.zone10.afwerking;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

/**
 * Zone 10, the finishing slice: the music of the five films of zone 10 that had none (NOTITIES_Z10_LEVEN "Niet gedaan"). Scene id (as in
 * {@code Z10Verhaal.SCENES}) -> sound event id (without "guhs:"; sounds.json via tools/features/zone10_afwerking_muziek.py, the music via
 * tools/vadsrijk/geluid/holleberg_films.py: original cues on the zone's leitmotif "Een, twee, hak! Een, twee, soep!"). Plain data, safe on the
 * server; the client plays it ({@code client.Z10FilmMuziek}).
 */
public final class Z10Films {
    public static final String VOOR = "vr.zone10afwerking.film.";
    /** The five films with music, in story order. */
    public static final List<String> FILMS = List.of("koningslaan", "keukenkatje", "hartslag", "poort_open", "troonzaal10");
    /** scene id -> sound id */
    public static final Map<String, String> MUZIEK = new LinkedHashMap<>();

    static {
        for (String f : FILMS) {
            MUZIEK.put(f, VOOR + f);
        }
    }

    private Z10Films() {
    }

    /** The music of this scene, or null when it has none. */
    @Nullable
    public static String muziek(@Nullable String sceneId) {
        return sceneId == null ? null : MUZIEK.get(sceneId);
    }

    /** Does it loop? None of them: each is a cue as long as its film (the text panel of koningslaan gets ~50 s, then silence). */
    public static boolean lus(@Nullable String sceneId) {
        return false;
    }
}
