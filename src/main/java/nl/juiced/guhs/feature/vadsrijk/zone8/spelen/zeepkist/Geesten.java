package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.Z3Data;
import nl.juiced.guhs.storage.GuhSavedData;

/** Zone 8, the race: the recorded rides ("ghosts"): every player's own best, and this week's fastest (guhs:vr_z8_geesten). */
public final class Geesten extends SavedData {
    /** A place every this many ticks. */
    public static final int ELKE = 4;
    private static final double SCHAAL = 20;

    /** A ride: whose, how long (ticks), the look, the places (s and lat x 20, alternating). */
    public record Geest(String naam, int ticks, String look, int[] plekken) {
        public double s(double t) {
            return lees(t, 0);
        }

        public double lat(double t) {
            return lees(t, 1);
        }

        private double lees(double t, int k) {
            int n = plekken.length / 2;
            if (n == 0) {
                return 0;
            }
            double f = Mth.clamp(t / ELKE, 0, n - 1);
            int i = Math.min(n - 1, (int) f), j = Math.min(n - 1, i + 1);
            return Mth.lerp(f - i, plekken[i * 2 + k], plekken[j * 2 + k]) / SCHAAL;
        }

        CompoundTag tag() {
            CompoundTag t = new CompoundTag();
            t.putString("naam", naam);
            t.putInt("ticks", ticks);
            t.putString("look", look);
            t.putIntArray("p", plekken);
            return t;
        }

        static Geest lees(CompoundTag t) {
            return new Geest(t.getStringOr("naam", "?"), t.getIntOr("ticks", 0), t.getStringOr("look", ""), t.getIntArray("p").orElse(new int[0]));
        }
    }

    private final Map<UUID, Geest> eigen = new HashMap<>();
    @Nullable
    private Geest week;
    private String welkeWeek = "";

    static final SavedDataType<Geesten> TYPE = GuhSavedData.tagType("vr_z8_geesten", Geesten::new, Geesten::laad, Geesten::bewaar);

    public static Geesten get(MinecraftServer server) {
        return GuhSavedData.get(server.overworld(), TYPE, "guhs_vr_z8_geesten");
    }

    /** s / lat of one place, as stored. */
    public static int pak(double v) {
        return (int) Math.round(v * SCHAAL);
    }

    @Nullable
    public Geest eigen(UUID id) {
        return eigen.get(id);
    }

    @Nullable
    public Geest week() {
        return welkeWeek.equals(Z3Data.week()) ? week : null;
    }

    /** A finished ride: 1 = a new own best, 2 = also this week's fastest, 0 = neither. */
    public int zet(UUID id, Geest g) {
        int uit = 0;
        Geest oud = eigen.get(id);
        if (oud == null || g.ticks < oud.ticks) {
            eigen.put(id, g);
            uit = 1;
        }
        Geest w = week();
        if (w == null || g.ticks < w.ticks) {
            week = g;
            welkeWeek = Z3Data.week();
            uit = 2;
        }
        if (uit > 0) {
            setDirty();
        }
        return uit;
    }

    public void vergeet(UUID id) {
        eigen.remove(id);
        setDirty();
    }

    CompoundTag bewaar() {
        CompoundTag t = new CompoundTag(), e = new CompoundTag();
        eigen.forEach((id, g) -> e.put(id.toString(), g.tag()));
        t.put("eigen", e);
        if (week != null) {
            t.put("week", week.tag());
            t.putString("welke", welkeWeek);
        }
        return t;
    }

    static Geesten laad(CompoundTag t) {
        Geesten g = new Geesten();
        CompoundTag e = t.getCompoundOrEmpty("eigen");
        for (String k : e.keySet()) {
            try {
                g.eigen.put(UUID.fromString(k), Geest.lees(e.getCompoundOrEmpty(k)));
            } catch (IllegalArgumentException ex) {
                // (a broken id: that ghost is gone)
            }
        }
        if (t.contains("week")) {
            g.week = Geest.lees(t.getCompoundOrEmpty("week"));
            g.welkeWeek = t.getStringOr("welke", "");
        }
        return g;
    }
}
