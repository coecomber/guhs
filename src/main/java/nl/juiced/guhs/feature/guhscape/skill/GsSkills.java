package nl.juiced.guhs.feature.guhscape.skill;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;

/**
 * STUB by the kern slice (CONTRACT_POC.md API, signatures exact); at the merge THE UI SLICE'S VERSION WINS. XP in tenths in
 * {@link GsSpelerData#skillsTag()}, a rough OSRS-like curve, RATE 5, Levenspunten start at 10. No XP drops, no sync.
 */
public final class GsSkills {
    private static final double RATE = 5.0;

    private GsSkills() {
    }

    public static void geefXp(ServerPlayer p, GsSkill s, double xp) {
        if (!s.beschikbaar() || !(xp > 0)) {
            return;
        }
        CompoundTag t = GsSpelerData.van(p).skillsTag();
        int oud = level(p, s);
        t.putLong(s.id(), tienden(t, s) + Math.round(xp * RATE * 10));
        int nieuw = level(p, s);
        if (nieuw > oud) {
            GsBericht.stuur(p, "Njeg! Je " + s.id() + "-level is nu " + nieuw + ".");
        }
    }

    public static int level(ServerPlayer p, GsSkill s) {
        long xp = tienden(GsSpelerData.van(p).skillsTag(), s) / 10;
        int lv = 1;
        while (lv < 99 && xp >= xpVoor(lv + 1)) {
            lv++;
        }
        return lv;
    }

    private static long tienden(CompoundTag t, GsSkill s) {
        long start = s == GsSkill.LEVENSPUNTEN ? xpVoor(10) * 10 : 0;
        return t.getLongOr(s.id(), start);
    }

    private static long xpVoor(int lv) {
        double pts = 0;
        for (int i = 1; i < lv; i++) {
            pts += Math.floor(i + 300 * Math.pow(2, i / 7.0));
        }
        return (long) Math.floor(pts / 4);
    }
}
