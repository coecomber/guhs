package nl.juiced.guhs.feature.guhguhgo;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.annotation.Nullable;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 1.13.1 GuhGuh GO: the server config {@code serverconfig/guhs-guhguhgo.toml} (or {@code defaultconfigs/} for new worlds).
 * The link is on only when {@link #AAN} is true AND the key file exists with a key of at least 16 characters: without the
 * file (dev, singleplayer, any other server) the feature is silently off. The key is re-read at most once a minute, so a
 * new key works without a restart.
 */
public final class GoConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue AAN;
    public static final ModConfigSpec.ConfigValue<String> SLEUTEL_BESTAND;
    public static final ModConfigSpec.ConfigValue<String> API;
    public static final ModConfigSpec.IntValue POLL_SECONDEN;

    public static final String STANDAARD_BESTAND = "/etc/guhs/go-mc.sleutel";
    public static final String STANDAARD_API = "http://127.0.0.1:8787";
    public static final int STANDAARD_POLL = 60;
    private static final long HERLEES_MS = 60_000;

    /** Gametests: replace the key and the API url (null = the config). */
    @Nullable
    static volatile String testSleutel, testApi;

    private static volatile String sleutel;
    private static volatile long gelezen = Long.MIN_VALUE / 2;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        AAN = b.comment("GuhGuh GO-koppeling: prestaties in de app GuhGuh GO geven titels en knuffels op deze server.",
                        "Werkt alleen als het sleutelbestand hieronder bestaat (anders staat hij stil uit).")
                .define("aan", true);
        SLEUTEL_BESTAND = b.comment("Bestand met de gedeelde sleutel (dezelfde als MC_SLEUTEL_FILE van de GuhGuh GO-API; min. 16 tekens).")
                .define("sleutelBestand", STANDAARD_BESTAND);
        API = b.comment("Waar de GuhGuh GO-API draait (alleen lokaal: de API accepteert de mod alleen vanaf 127.0.0.1).")
                .define("api", STANDAARD_API);
        POLL_SECONDEN = b.comment("Hoe vaak (seconden) de server nieuwe beloningen ophaalt voor wie online is (ook meteen na inloggen).")
                .defineInRange("pollSeconden", STANDAARD_POLL, 15, 600);
        SPEC = b.build();
    }

    private GoConfig() {
    }

    static boolean aan() {
        try {
            return !SPEC.isLoaded() || AAN.get();
        } catch (RuntimeException e) {
            return true;
        }
    }

    static String api() {
        String t = testApi;
        if (t != null) {
            return t;
        }
        try {
            String a = SPEC.isLoaded() ? API.get() : STANDAARD_API;
            return a.endsWith("/") ? a.substring(0, a.length() - 1) : a;
        } catch (RuntimeException e) {
            return STANDAARD_API;
        }
    }

    static int pollTicks() {
        try {
            return 20 * (SPEC.isLoaded() ? POLL_SECONDEN.get() : STANDAARD_POLL);
        } catch (RuntimeException e) {
            return 20 * STANDAARD_POLL;
        }
    }

    /** The shared key, or null when the link is off (config off, no file, too short). Cheap: the file is read once a minute. */
    @Nullable
    static String sleutel() {
        if (!aan()) {
            return null;
        }
        String t = testSleutel;
        if (t != null) {
            return t.isEmpty() ? null : t;
        }
        long nu = System.currentTimeMillis();
        if (nu - gelezen < HERLEES_MS) {
            return sleutel;
        }
        String s = null;
        try {
            String pad = SPEC.isLoaded() ? SLEUTEL_BESTAND.get() : STANDAARD_BESTAND;
            Path p = Path.of(pad);
            if (Files.isRegularFile(p)) {
                s = Files.readString(p, StandardCharsets.UTF_8).trim();
                if (s.length() < 16) {
                    s = null;
                }
            }
        } catch (Exception e) {
            s = null;   // (unreadable: off, silently)
        }
        sleutel = s;
        gelezen = nu;
        return s;
    }

    /** Is the link on (a key is there)? */
    static boolean actief() {
        return sleutel() != null;
    }

    /** Gametests: forget the cached key. */
    static void vergeet() {
        gelezen = Long.MIN_VALUE / 2;
        sleutel = null;
    }
}
