package nl.juiced.guhs.feature.vadsrijk.zone10.afwerking;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.gametest.framework.GameTestHelper;
import nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.Z10Verhaal;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10, the finishing slice: the music of the five films. Every film of {@link Z10Films} is a scene of zone 10's story, its sound id is in
 * sounds.json (streamed) and the .ogg it names is on the classpath. The playing itself is client side (not testable here).
 * Run: {@code runGameTestServer -Pgt=Z10AfwerkFilm}.
 */
public class Z10AfwerkFilmGameTests {
    private static final String B = "z10_afwerk_film";

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static JsonObject sounds() {
        try (InputStream in = Z10AfwerkFilmGameTests.class.getResourceAsStream("/assets/guhs/sounds.json")) {
            return in == null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return new JsonObject();
        }
    }

    private static boolean bestaat(String pad) {
        try (InputStream in = Z10AfwerkFilmGameTests.class.getResourceAsStream(pad)) {
            return in != null && in.read() >= 0;
        } catch (Exception e) {
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, ?> scenes() {
        try {
            Field f = Z10Verhaal.class.getDeclaredField("SCENES");
            f.setAccessible(true);
            return (Map<String, ?>) f.get(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return Map.of();
        }
    }

    /** The five films: real scenes of the story, each with a streamed sound whose file exists. */
    @GuhTest(template = "empty", batch = B)
    public static void muziek(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        eis(fout, "the five films", Z10Films.FILMS.equals(List.of("koningslaan", "keukenkatje", "hartslag", "poort_open", "troonzaal10"))
                && Z10Films.MUZIEK.keySet().equals(new java.util.LinkedHashSet<>(Z10Films.FILMS)));
        eis(fout, "no music for an unknown scene", Z10Films.muziek("poortmond") == null && Z10Films.muziek(null) == null);
        Map<String, ?> scenes = scenes();
        JsonObject snd = sounds();
        for (String f : Z10Films.FILMS) {
            String id = Z10Films.muziek(f);
            eis(fout, f + " is a scene of Z10Verhaal", scenes.containsKey(f));
            eis(fout, f + ": id " + id, id != null && id.startsWith("vr.zone10afwerking.film."));
            JsonObject e = id != null && snd.has(id) ? snd.getAsJsonObject(id) : null;
            eis(fout, id + " in sounds.json", e != null);
            if (e == null) {
                continue;
            }
            for (JsonElement s : e.getAsJsonArray("sounds")) {
                JsonObject o = s.getAsJsonObject();
                String naam = o.get("name").getAsString();
                eis(fout, id + " streamed", o.has("stream") && o.get("stream").getAsBoolean());
                eis(fout, naam + ".ogg on the classpath", naam.startsWith("guhs:") && bestaat("/assets/guhs/sounds/" + naam.substring(5) + ".ogg"));
            }
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }
}
