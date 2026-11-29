package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Ding;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Staat;

/**
 * The wezens slice's knuffelalbum ({@code piep.wezens.PpAlbum}: rijen(), heeft(p, id), controleer(p)), by name: this tree compiles and
 * runs without it (then the book simply has no Vriendjes yet).
 */
public final class PpAlbumBrug {
    private static final String KLASSE = "nl.juiced.guhs.feature.vadsrijk.piep.wezens.PpAlbum";

    private PpAlbumBrug() {
    }

    /** One species of the album. */
    public record Soort(String id, boolean zeldzaam, String naamKey, String hintKey) {
    }

    public static List<Soort> soorten() {
        List<Soort> l = new ArrayList<>();
        try {
            Object rijen = Class.forName(KLASSE).getMethod("rijen").invoke(null);
            for (Object r : (List<?>) rijen) {
                l.add(new Soort((String) lees(r, "id"), (Boolean) lees(r, "zeldzaam"), (String) lees(r, "naamKey"), (String) lees(r, "hintKey")));
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return List.of();
        }
        return l;
    }

    private static Object lees(Object o, String naam) throws ReflectiveOperationException {
        var m = o.getClass().getMethod(naam);
        m.setAccessible(true);
        return m.invoke(o);
    }

    public static boolean heeft(ServerPlayer p, String soort) {
        try {
            return Boolean.TRUE.equals(Class.forName(KLASSE).getMethod("heeft", ServerPlayer.class, String.class).invoke(null, p, soort));
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    /** Reports {@code pp:album_vol} again when the album is full. */
    public static void controleer(ServerPlayer p) {
        try {
            Class.forName(KLASSE).getMethod("controleer", ServerPlayer.class).invoke(null, p);
        } catch (ReflectiveOperationException | LinkageError e) {
            // (no album in this tree)
        }
    }

    /** The wezens slice's FTB tasks this player has done ({@code PpWezens.FTB}: advancement -> predicate). */
    static List<String> ftb(ServerPlayer p) {
        List<String> l = new ArrayList<>();
        try {
            Object m = Class.forName("nl.juiced.guhs.feature.vadsrijk.piep.wezens.PpWezens").getField("FTB").get(null);
            for (Map.Entry<?, ?> e : ((Map<?, ?>) m).entrySet()) {
                @SuppressWarnings("unchecked")
                Predicate<ServerPlayer> klaar = (Predicate<ServerPlayer>) e.getValue();
                if (klaar.test(p)) {
                    l.add((String) e.getKey());
                }
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            // (no wezens slice in this tree)
        }
        return l;
    }

    /** The "Vriendjes" of the book: every species; a rare variant is shown but never counted. */
    static List<Ding> vriendjes() {
        List<Ding> l = new ArrayList<>();
        for (Soort s : soorten()) {
            l.add(new Ding("vriend_" + s.id(), s.naamKey(), "", s.hintKey(), "", true, p -> heeft(p, s.id()) ? Staat.KLAAR : Staat.NIETS, null, s.zeldzaam()));
        }
        return l;
    }
}
