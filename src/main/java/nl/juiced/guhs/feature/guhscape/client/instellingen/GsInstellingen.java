package nl.juiced.guhs.feature.guhscape.client.instellingen;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import net.neoforged.fml.loading.FMLPaths;

/**
 * Guhscape settings (client, contract API golf 3): every choice of the player, kept between sessions in
 * {@code config/guhs-guhscape-instellingen.properties} (plain {@code sleutel=waarde} lines, sorted).
 * <p>Other slices only READ: {@link #aan(String, boolean)} and {@link #getal(String, int)}, with their own default; a setting the
 * player never touched gives that default back. The keys and their screen rows are listed in {@link GsInstellingLijst}.
 * Every change is written to disk at once (a handful of lines), so nothing is lost on a crash or a closed window.
 */
public final class GsInstellingen {
    private static final String BESTAND = "guhs-guhscape-instellingen.properties";
    private static final Map<String, String> WAARDEN = new TreeMap<>();
    private static boolean geladen;

    private GsInstellingen() {
    }

    // ---- contract API ---------------------------------------------------------------------------------------------------------

    /** An on/off setting ({@code standaard} when the player never chose). */
    public static boolean aan(String sleutel, boolean standaard) {
        String w = waarde(sleutel);
        if (w == null) {
            return standaard;
        }
        return w.equals("true") || w.equals("aan") || w.equals("1");
    }

    /** A number setting ({@code standaard} when the player never chose, or the file holds rubbish). */
    public static int getal(String sleutel, int standaard) {
        String w = waarde(sleutel);
        if (w == null) {
            return standaard;
        }
        try {
            return Integer.parseInt(w.trim());
        } catch (NumberFormatException e) {
            return standaard;
        }
    }

    // ---- the rest (this slice) ------------------------------------------------------------------------------------------------

    /** A text setting (e.g. a left-click choice), or {@code standaard}. */
    public static String tekst(String sleutel, String standaard) {
        String w = waarde(sleutel);
        return w == null ? standaard : w;
    }

    public static void zetAan(String sleutel, boolean aan) {
        zet(sleutel, aan ? "true" : "false");
    }

    public static void zetGetal(String sleutel, int getal) {
        zet(sleutel, Integer.toString(getal));
    }

    public static void zetTekst(String sleutel, String tekst) {
        zet(sleutel, tekst);
    }

    /** Forget a setting (back to whatever default the reader passes). */
    public static void wis(String sleutel) {
        laad();
        if (WAARDEN.remove(sleutel) != null) {
            bewaar();
        }
    }

    /** All stored keys that start with this prefix (sorted). */
    public static List<String> sleutels(String voorvoegsel) {
        laad();
        List<String> uit = new ArrayList<>();
        for (String s : WAARDEN.keySet()) {
            if (s.startsWith(voorvoegsel)) {
                uit.add(s);
            }
        }
        return uit;
    }

    /** Is this key stored (the player chose something)? */
    public static boolean gekozen(String sleutel) {
        return waarde(sleutel) != null;
    }

    private static String waarde(String sleutel) {
        laad();
        return WAARDEN.get(sleutel);
    }

    private static void zet(String sleutel, String waarde) {
        laad();
        if (waarde.equals(WAARDEN.put(sleutel, waarde))) {
            return;
        }
        bewaar();
    }

    // ---- file -----------------------------------------------------------------------------------------------------------------

    static Path bestand() {
        return FMLPaths.CONFIGDIR.get().resolve(BESTAND);
    }

    /** Reads the file once (later calls do nothing). */
    static synchronized void laad() {
        if (geladen) {
            return;
        }
        geladen = true;
        Path f = bestand();
        if (!Files.isRegularFile(f)) {
            return;
        }
        try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            java.util.Properties p = new java.util.Properties();
            p.load(r);
            for (String s : p.stringPropertyNames()) {
                WAARDEN.put(s, p.getProperty(s).trim().toLowerCase(Locale.ROOT).equals("aan") ? "true" : p.getProperty(s).trim());
            }
        } catch (Exception e) {
            // (a broken file: the defaults hold)
        }
    }

    /** Reads the file again (tests: a "restart" without restarting). */
    static synchronized void herlaad() {
        geladen = false;
        WAARDEN.clear();
        laad();
    }

    private static synchronized void bewaar() {
        try {
            Files.createDirectories(bestand().getParent());
            try (Writer w = Files.newBufferedWriter(bestand(), StandardCharsets.UTF_8)) {
                w.write("# Guhscape-instellingen (Guhs 1.14). Wordt door het spel geschreven; wissen = alles terug naar standaard.\n");
                for (Map.Entry<String, String> e : WAARDEN.entrySet()) {
                    w.write(escape(e.getKey()) + "=" + escape(e.getValue()) + "\n");
                }
            }
        } catch (Exception e) {
            // (read-only config folder: the choice holds for this session)
        }
    }

    /** Properties escaping for the few odd characters a key/value might hold (":" "=" " " "\" "#"). */
    private static String escape(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '\\' || c == '=' || c == ':' || c == '#' || c == '!' || c == ' ') {
                b.append('\\');
            }
            if (c > 0x7e) {
                b.append(String.format("\\u%04x", (int) c));
            } else {
                b.append(c);
            }
        }
        return b.toString();
    }
}
