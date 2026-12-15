package nl.juiced.guhs.feature.guhscape.skill.berg;

import javax.annotation.Nullable;

import net.minecraft.util.StringRepresentable;

/**
 * The kinds of rock for Mijnbouw (SKILLS.md §12, numbers from MECHANIEK.md 4.5): Mijnbouw level, success chance at level 1 / 99
 * in 256ths (4.1, the pickaxe changes how OFTEN you roll, not the chance), base XP per ore, game ticks (0.6 s) before an empty rock
 * is full again, and the ore it gives. Every rock gives one ore and is then empty for EVERYBODY (shared, 4.5), except
 * krabbelsteen (a quarry: never empty). The gem vein gives a random rough gem.
 */
public enum GsRots implements StringRepresentable {
    KOPER("koper", 1, 100, 350, 17.5, 4, "gs_erts_koper"),
    TIN("tin", 1, 100, 350, 17.5, 4, "gs_erts_tin"),
    KLEI("klei", 1, 128, 400, 5, 2, "gs_klei"),
    KRABBEL("krabbel", 1, 200, 400, 5, 0, "gs_krabbelsteen"),
    IJZER("ijzer", 15, 96, 350, 35, 9, "gs_erts_ijzer"),
    ZILVER("zilver", 20, 25, 200, 40, 100, "gs_erts_zilver"),
    KOOL("kool", 30, 16, 100, 50, 50, "gs_steenkool"),
    GOUD("goud", 40, 7, 75, 65, 100, "gs_erts_goud"),
    EDELSTEEN("edelsteen", 40, 10, 80, 65, 100, "gs_ruw_saffier");

    public final String id;
    public final int level, laag, hoog;
    public final double xp;
    /** Game ticks (0.6 s) before an emptied rock is full again; 0 = never empty. */
    public final int terugGsTicks;
    /** The ore it gives (the gem vein: see {@link #edelsteen}). */
    public final String erts;

    GsRots(String id, int level, int laag, int hoog, double xp, int terugGsTicks, String erts) {
        this.id = id;
        this.level = level;
        this.laag = laag;
        this.hoog = hoog;
        this.xp = xp;
        this.terugGsTicks = terugGsTicks;
        this.erts = erts;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    /** Server (game) ticks before it is full again. */
    public int terugTicks() {
        return terugGsTicks * 12;
    }

    public boolean raaktLeeg() {
        return terugGsTicks > 0;
    }

    /** The chance one roll gives an ore at this Mijnbouw level (MECHANIEK.md 4.1). */
    public double kans(int lv) {
        return kans(laag, hoog, lv);
    }

    /** MECHANIEK.md 4.1: linear between laag (lv 1) and hoog (lv 99), in 256ths, level capped at 120. */
    public static double kans(int laag, int hoog, int lv) {
        int l = Math.max(1, Math.min(120, lv));
        return Math.min(1.0, (1 + Math.floor((laag * (99.0 - l) + hoog * (l - 1.0)) / 98.0 + 0.5)) / 256.0);
    }

    /** Lang key of the rock's name ("Koperrots"). */
    public String naamSleutel() {
        return "gui.guhs.guhscape.berg.rots." + id;
    }

    /** The gem vein: which rough gem (saffier 1/2, smaragd 1/4, robijn 1/6, diamant 1/12; {@code r} in 0..1). */
    public static String edelsteen(double r) {
        if (r < 0.5) {
            return "gs_ruw_saffier";
        }
        if (r < 0.75) {
            return "gs_ruw_smaragd";
        }
        if (r < 0.9167) {
            return "gs_ruw_robijn";
        }
        return "gs_ruw_diamant";
    }

    @Nullable
    public static GsRots van(String id) {
        for (GsRots r : values()) {
            if (r.id.equals(id)) {
                return r;
            }
        }
        return null;
    }

    /** Pickaxes (MECHANIEK.md 4.2): the best one you carry is used; a better one rolls more often. */
    public enum Houweel {
        BRONS("gs_brons_houweel", 1, 8),
        IJZER("gs_ijzer_houweel", 1, 7),
        STAAL("gs_staal_houweel", 6, 6),
        KOBALT("gs_kobalt_houweel", 21, 5),
        ROOSSTAAL("gs_roosstaal_houweel", 31, 4),
        STERRIJZER("gs_sterrijzer_houweel", 41, 3),
        WORMTAND("gs_wormtand_houweel", 61, 2);

        public final String item;
        /** Mijnbouw level to use it; game ticks per roll. */
        public final int level, ticks;

        Houweel(String item, int level, int ticks) {
            this.item = item;
            this.level = level;
            this.ticks = ticks;
        }

        @Nullable
        public static Houweel van(String itemId) {
            for (Houweel h : values()) {
                if (h.item.equals(itemId)) {
                    return h;
                }
            }
            return null;
        }
    }
}
