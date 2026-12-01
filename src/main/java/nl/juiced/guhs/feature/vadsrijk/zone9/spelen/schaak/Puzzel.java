package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.schaak;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** One chess puzzle: white moves, mate in {@code n}; the only solution. Made and checked by tools/vadsrijk/zone9/schaakkeur.py. */
public record Puzzel(int nr, int n, List<String> stukken, String zet, @Nullable String antwoord, @Nullable String mat) {
    private static final String BESTAND = "/data/guhs/vadsrijk_z9/schaak.json";
    private static List<Puzzel> alle;

    /** The start position. */
    public char[] bord() {
        char[] b = new char[64];
        for (String s : stukken) {
            b[Schaakregels.vak(s.substring(1))] = s.charAt(0);
        }
        return b;
    }

    public static synchronized List<Puzzel> alle() {
        if (alle == null) {
            List<Puzzel> l = new ArrayList<>();
            try (InputStream in = Puzzel.class.getResourceAsStream(BESTAND)) {
                if (in == null) {
                    throw new IllegalStateException("missing " + BESTAND);
                }
                for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                    JsonObject o = e.getAsJsonObject();
                    List<String> st = new ArrayList<>();
                    o.getAsJsonArray("stukken").forEach(x -> st.add(x.getAsString()));
                    l.add(new Puzzel(o.get("nr").getAsInt(), o.get("n").getAsInt(), List.copyOf(st), o.get("zet").getAsString(),
                            o.has("antwoord") ? o.get("antwoord").getAsString() : null, o.has("mat") ? o.get("mat").getAsString() : null));
                }
            } catch (java.io.IOException ex) {
                throw new IllegalStateException(BESTAND, ex);
            }
            alle = List.copyOf(l);
        }
        return alle;
    }

    public static int aantal() {
        return alle().size();
    }

    /** @param nr 1.. */
    public static Puzzel van(int nr) {
        return alle().get(nr - 1);
    }
}
