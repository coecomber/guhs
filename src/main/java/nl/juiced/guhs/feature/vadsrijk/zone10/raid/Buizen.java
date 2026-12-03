package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 10 raid, stop 3: the glass tubes of De Buizenpost ({@code data/guhs/vadsrijk/zone10/raid/buizen.json}, written by
 * tools/vadsrijk/zone10/raid/pers_bouw.py from the same lines it builds the glass round). Points are local to {@link Z10RaidPlekken#anker()}.
 * A segment ends at a switch ({@code links}/{@code rechts}: the tube takes the side you look at), at the next segment ({@code volgende}), or at
 * a way out ({@code uit}). Stamps ({@code stempels}: AFGEKEURD, out of the wall in turns) and postage stamps ({@code zegels}) sit at an arc
 * length on a segment.
 */
public final class Buizen {
    public record Seg(String id, Vec3[] punten, double[] weg, @Nullable String links, @Nullable String rechts, @Nullable String volgende,
            @Nullable Vec3 uit) {
        public double lengte() {
            return weg[weg.length - 1];
        }

        public boolean wissel() {
            return links != null && rechts != null;
        }

        /** The local spot at arc length s. */
        public Vec3 op(double s) {
            s = Mth.clamp(s, 0, lengte());
            int i = 0;
            while (i < weg.length - 2 && weg[i + 1] < s) {
                i++;
            }
            double l = weg[i + 1] - weg[i];
            double f = l <= 1e-6 ? 0 : (s - weg[i]) / l;
            return punten[i].lerp(punten[i + 1], f);
        }

        /** The direction of travel at arc length s (unit). */
        public Vec3 richting(double s) {
            Vec3 a = op(Math.max(0, s - 0.5)), b = op(Math.min(lengte(), s + 0.5));
            Vec3 d = b.subtract(a);
            return d.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : d.normalize();
        }
    }

    public record Plek(String seg, double s) {
    }

    public static final Map<String, Seg> SEGMENTEN = new LinkedHashMap<>();
    public static final List<Plek> STEMPELS = new ArrayList<>(), ZEGELS = new ArrayList<>();
    public static final String START = "start", VAL = "val";
    /** Blocks per tick in a tube. */
    public static final double VAART = 0.55;

    static {
        laad();
    }

    private Buizen() {
    }

    static void laad() {
        SEGMENTEN.clear();
        STEMPELS.clear();
        ZEGELS.clear();
        try (InputStream in = Buizen.class.getResourceAsStream("/data/guhs/vadsrijk/zone10/raid/buizen.json")) {
            if (in == null) {
                return;
            }
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("segmenten").entrySet()) {
                JsonObject s = e.getValue().getAsJsonObject();
                List<Vec3> p = new ArrayList<>();
                for (JsonElement q : s.getAsJsonArray("punten")) {
                    p.add(vec(q.getAsJsonArray()));
                }
                double[] weg = new double[p.size()];
                for (int i = 1; i < p.size(); i++) {
                    weg[i] = weg[i - 1] + p.get(i).distanceTo(p.get(i - 1));
                }
                SEGMENTEN.put(e.getKey(), new Seg(e.getKey(), p.toArray(new Vec3[0]), weg, tekst(s, "links"), tekst(s, "rechts"), tekst(s, "volgende"),
                        s.has("uit") ? vec(s.getAsJsonArray("uit")) : null));
            }
            for (String lijst : new String[] {"stempels", "zegels"}) {
                for (JsonElement q : o.getAsJsonArray(lijst)) {
                    JsonArray a = q.getAsJsonArray();
                    (lijst.equals("stempels") ? STEMPELS : ZEGELS).add(new Plek(a.get(0).getAsString(), a.get(1).getAsDouble()));
                }
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("zone10raid: buizen.json unreadable: {}", e.toString());
        }
    }

    @Nullable
    private static String tekst(JsonObject o, String k) {
        return o.has(k) ? o.get(k).getAsString() : null;
    }

    private static Vec3 vec(JsonArray a) {
        return new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
    }

    @Nullable
    public static Seg seg(String id) {
        return SEGMENTEN.get(id);
    }

    /** The spot in the world (local + the anchor's block middle). */
    public static Vec3 wereld(Vec3 lokaal) {
        Vec3 a = Vec3.atBottomCenterOf(Z10RaidPlekken.anker());
        return a.add(lokaal);
    }

    /** Is a stamp out of the wall now (in turns, each its own beat)? */
    public static boolean stempelUit(int i, long nu) {
        return Math.floorMod(nu + i * 17L, 50) < 18;
    }

    /** Left of the way you go = the direction you look at (a switch: true = the left tube). */
    public static boolean kiestLinks(Vec3 richting, Vec3 kijk) {
        return kijk.x * richting.z - kijk.z * richting.x > 0;
    }
}
