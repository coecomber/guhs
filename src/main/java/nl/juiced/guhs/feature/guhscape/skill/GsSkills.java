package nl.juiced.guhs.feature.guhscape.skill;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.ui.GsUiPayloads;

/**
 * Guhscape: per-player skill XP (in tenths, MECHANIEK 12) in {@code GsSpelerData.skillsTag()} under the skill id. Every change is
 * synced to the client (all 23 at once, tiny); a gain also sends an XP drop and, on a level up, a game message.
 */
public final class GsSkills {
    /** Levenspunten starts at level 10 (MECHANIEK 5.9). */
    public static final int START_LEVENSPUNTEN = 10;

    private GsSkills() {
    }

    // ---- reading --------------------------------------------------------------------------------------------------------------

    /** XP in tenths. */
    public static long tienden(ServerPlayer p, GsSkill s) {
        return tienden(GsSpelerData.van(p).skillsTag(), s);
    }

    static long tienden(CompoundTag t, GsSkill s) {
        long start = s == GsSkill.LEVENSPUNTEN ? GsXp.xpVoor(START_LEVENSPUNTEN) * 10 : 0;
        return t.getLongOr(s.id(), start);
    }

    /** XP in whole XP. */
    public static long xp(ServerPlayer p, GsSkill s) {
        return tienden(p, s) / 10;
    }

    public static int level(ServerPlayer p, GsSkill s) {
        return s.beschikbaar() ? GsXp.levelTienden(tienden(p, s)) : 1;
    }

    /** All 23 in tenths (index = ordinal). */
    public static long[] alle(ServerPlayer p) {
        CompoundTag t = GsSpelerData.van(p).skillsTag();
        long[] a = new long[GsSkill.AANTAL];
        for (GsSkill s : GsSkill.values()) {
            a[s.ordinal()] = tienden(t, s);
        }
        return a;
    }

    /** The sum of all levels (Bouwen counts as 1). */
    public static int totaalLevel(long[] tienden) {
        int som = 0;
        for (GsSkill s : GsSkill.values()) {
            som += s.beschikbaar() ? GsXp.levelTienden(tienden[s.ordinal()]) : 1;
        }
        return som;
    }

    /** The combat level (MECHANIEK 5.8, the OSRS formula). */
    public static int gevechtsLevel(long[] tienden) {
        int def = lv(tienden, GsSkill.VERDEDIGING), hp = lv(tienden, GsSkill.LEVENSPUNTEN), geb = lv(tienden, GsSkill.GEBED);
        double basis = 0.25 * (def + hp + Math.floor(geb / 2.0));
        double melee = 0.325 * (lv(tienden, GsSkill.AANVALLEN) + lv(tienden, GsSkill.KRACHT));
        double afstand = 0.325 * Math.floor(3 * lv(tienden, GsSkill.BOOGSCHIETEN) / 2.0);
        double magie = 0.325 * Math.floor(3 * lv(tienden, GsSkill.MAGIE) / 2.0);
        return (int) Math.floor(basis + Math.max(melee, Math.max(afstand, magie)));
    }

    private static int lv(long[] t, GsSkill s) {
        return GsXp.levelTienden(t[s.ordinal()]);
    }

    // ---- writing --------------------------------------------------------------------------------------------------------------

    /**
     * Adds XP. {@code xp} is the base XP at RATE 1 (content tables, MECHANIEK 12.2); the gain is {@code xp * GsXp.RATE}. Sends the
     * sync + an XP drop, and on a level up a game message (GsBericht). Bouwen (not playable yet) and non-positive XP: nothing.
     */
    public static void geefXp(ServerPlayer p, GsSkill s, double xp) {
        geefXp(p, s, xp, false);
    }

    /** {@code vast} = true: no RATE (XP lamps, rewards already designed as final numbers). */
    public static void geefXp(ServerPlayer p, GsSkill s, double xp, boolean vast) {
        if (!s.beschikbaar() || !(xp > 0)) {
            return;
        }
        CompoundTag t = GsSpelerData.van(p).skillsTag();
        long oud = tienden(t, s);
        long erbij = Math.round(xp * (vast ? 1.0 : GsXp.RATE) * 10.0);
        long nieuw = Math.min(GsXp.MAX_TIENDEN, oud + erbij);
        if (nieuw <= oud) {
            return;
        }
        t.putLong(s.id(), nieuw);
        int lvOud = GsXp.levelTienden(oud), lvNieuw = GsXp.levelTienden(nieuw);
        sync(p);
        GsUiPayloads.stuur(p, new GsUiPayloads.XpDrop(s.ordinal(), nieuw - oud, lvNieuw > lvOud ? lvNieuw : 0));
        if (lvNieuw > lvOud) {
            GsBericht.stuur(p, Component.translatable(lvNieuw >= GsXp.MAX_LEVEL ? "guhscape.bericht.level_99" : "guhscape.bericht.level_omhoog",
                    s.naam(), lvNieuw), GsBericht.LEVEL);
        }
    }

    /** Sets a skill's XP (whole XP; dev command, tests). Synced, no drop, no message. */
    public static void zetXp(ServerPlayer p, GsSkill s, long xp) {
        GsSpelerData.van(p).skillsTag().putLong(s.id(), Math.max(0, Math.min(GsXp.MAX_XP, xp)) * 10);
        sync(p);
    }

    /** Everything back to the start (Levenspunten 10, the rest 1). */
    public static void reset(ServerPlayer p) {
        CompoundTag t = GsSpelerData.van(p).skillsTag();
        for (GsSkill s : GsSkill.values()) {
            t.remove(s.id());
        }
        sync(p);
    }

    public static void sync(ServerPlayer p) {
        long[] a = alle(p);
        List<Long> l = new ArrayList<>(a.length);
        for (long v : a) {
            l.add(v);
        }
        GsUiPayloads.stuur(p, new GsUiPayloads.Skills(l));
    }
}
