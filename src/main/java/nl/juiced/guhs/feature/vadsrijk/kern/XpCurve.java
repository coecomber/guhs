package nl.juiced.guhs.feature.vadsrijk.kern;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;

/**
 * 1.11.1 (balansronde): the one-time conversion of saved xp totals to the new curve of {@link Levels}. A level is derived from the
 * total, so a steeper curve would lower everyone; instead every total (generic, per class) and the xp bank move along: same level,
 * same share of the bar, never a level up or down.
 * <p>It runs when a {@link SpelerData} is READ ({@code SpelerData.deserialize}), so it also covers offline players, the inactive
 * character slots ({@code account_karakter}) and the archive: each of those is its own SpelerData tag with its own version.
 * <ul>
 *   <li>{@code xpcurve} (the save's version, {@link #VERSIE}) is written with every save: a converted save is never converted again;</li>
 *   <li>{@code extra.xp_oud} keeps the old totals ({@code gxp}, {@code k_<class>}, {@code bank_g}, {@code bank_k_<class>}) for a
 *   roll-back;</li>
 *   <li>an OLDER jar drops {@code xpcurve} but keeps {@code extra.xp_oud}: such a save already holds new totals, so it is never
 *   converted twice (what was earned on the old jar stays as it is).</li>
 * </ul>
 * <b>Roll-back:</b> an older jar reads the new totals on the old curve and shows too high a level from lv 41 on. Put back a backup of
 * {@code world/players/data} from before the update, or restore the numbers of {@code extra.xp_oud} and remove that compound and
 * {@code xpcurve}.
 */
public final class XpCurve {
    /** The curve version of a save (0 = before 1.11.1). */
    public static final int VERSIE = 1;
    /** {@code SpelerData.extra} compound with the old totals. */
    public static final String OUD = "xp_oud";
    /** The soft caps per highest entered zone (ZonePoort.TOP + CAP_EXTRA), for the levels' worth of the bank; zone 6+ = none. */
    private static final int[] CAP = {22, 22, 32, 52, 58, 62};

    private XpCurve() {
    }

    /** The xp needed for level -> level + 1 up to 1.11.0. */
    public static int oudeStap(int level, double schaal) {
        double x = (40 + 25 * Math.pow(level, 1.6)) * schaal;
        if (level > 66) {
            x *= 1.0 + 0.05 * (level - 66);
        }
        return (int) Math.max(1, Math.round(x));
    }

    /** The old total needed to reach a level (tests, the roll-back). */
    public static long oudTotaal(int level, double schaal) {
        long t = 0;
        for (int l = 1; l < level; l++) {
            t += oudeStap(l, schaal);
        }
        return t;
    }

    /** One old total on the new curve: the same level and the same share of the bar (rounded down; a full cap stays a full cap). */
    public static long nieuw(long oud, boolean generiek) {
        double schaal = generiek ? Levels.SCHAAL_GENERIEK : Levels.SCHAAL_KLASSE;
        int max = generiek ? Levels.MAX_GENERIEK : Levels.MAX;
        long rest = Math.max(0, oud), t = 0;
        for (int l = 1; l < max; l++) {
            int was = oudeStap(l, schaal), wordt = generiek ? Levels.xpVoorGeneriek(l) : Levels.xpVoor(l);
            if (rest < was) {
                return t + rest * wordt / was;
            }
            rest -= was;
            t += wordt;
        }
        return t;
    }

    /** The bank above a soft cap {@code cap} (0 = no cap any more: above the old total {@code totaalOud}): the same levels' worth. */
    static long nieuweBank(long pot, int cap, long totaalOud, boolean generiek) {
        if (pot <= 0) {
            return pot;
        }
        double schaal = generiek ? Levels.SCHAAL_GENERIEK : Levels.SCHAAL_KLASSE;
        long vanaf = cap > 0 ? oudTotaal(cap, schaal) : Math.max(0, totaalOud);
        return Math.max(0, nieuw(vanaf + pot, generiek) - nieuw(vanaf, generiek));
    }

    /** Converts a just read save. {@code versie} = its {@code xpcurve} (0 when missing). True = converted now. */
    static boolean migreer(SpelerData d, int versie) {
        if (versie >= VERSIE || d.extra.containsKey(OUD)) {
            return false;   // (the old totals kept but no version: an older jar ran in between, the totals are new ones already)
        }
        if (d.generiekXp <= 0 && d.xp.isEmpty()) {
            return false;   // a new character
        }
        CompoundTag oud = new CompoundTag();
        oud.putInt("versie", VERSIE);
        oud.putLong("gxp", d.generiekXp);
        d.xp.forEach((k, v) -> oud.putLong("k_" + k, v));
        CompoundTag poort = d.extra.get("zonepoort");
        if (poort != null) {
            int zone = Math.max(1, poort.getIntOr("hoogste", 0));
            int cap = zone < CAP.length ? CAP[zone] : 0;
            Map<String, Long> nieuw = new HashMap<>();
            for (String k : poort.keySet()) {
                boolean g = k.equals("g");
                if (!g && !k.startsWith("k_")) {
                    continue;
                }
                long pot = poort.getLongOr(k, 0L);
                oud.putLong("bank_" + k, pot);
                nieuw.put(k, nieuweBank(pot, cap, g ? d.generiekXp : d.xp.getOrDefault(k.substring(2), 0L), g));
            }
            nieuw.forEach(poort::putLong);
        }
        d.generiekXp = nieuw(d.generiekXp, true);
        d.xp.replaceAll((k, v) -> nieuw(v, false));
        d.extra.put(OUD, oud);
        return true;
    }
}
