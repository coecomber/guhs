package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.Map;

import javax.annotation.Nullable;

import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape combat: what a piece of equipment does (MECHANIEK 5.1). {@code bonus} has {@link #AANTAL} numbers: attack steek, hak,
 * plet, magie, afstand; defence steek, hak, plet, magie, afstand; kracht, afstandskracht, magieschade (%), gebed.
 * {@code wapen}: only for the weapon slot. {@code bereik}: extra reach for bows (0 = the kind's own). {@code spec}: the special
 * attack id ({@link GsSpec}) or null. {@code munitie}: for arrows, which bows may shoot them (the bow's max metal tier, see
 * {@link #pijlTier}).
 */
public record GsItemStats(GsVak vak, int[] bonus, Map<GsSkill, Integer> eisen, @Nullable GsWapenSoort wapen, boolean tweehandig,
                          @Nullable String spec, int pijlTier) {
    public static final int AANTAL = 14;
    public static final int A_STEEK = 0, A_HAK = 1, A_PLET = 2, A_MAGIE = 3, A_AFSTAND = 4, V_STEEK = 5, V_HAK = 6, V_PLET = 7,
            V_MAGIE = 8, V_AFSTAND = 9, KRACHT = 10, AFSTANDSKRACHT = 11, MAGIESCHADE = 12, GEBED = 13;

    public GsItemStats {
        if (bonus.length != AANTAL) {
            throw new IllegalArgumentException("bonus needs " + AANTAL + " numbers");
        }
    }

    public static int[] b(int aSteek, int aHak, int aPlet, int aMagie, int aAfstand, int vSteek, int vHak, int vPlet, int vMagie, int vAfstand,
            int kracht, int afstandskracht, int magieschade, int gebed) {
        return new int[] {aSteek, aHak, aPlet, aMagie, aAfstand, vSteek, vHak, vPlet, vMagie, vAfstand, kracht, afstandskracht, magieschade, gebed};
    }

    public static GsItemStats pantser(GsVak vak, int[] bonus, Map<GsSkill, Integer> eisen) {
        return new GsItemStats(vak, bonus, eisen, null, false, null, 0);
    }

    public static GsItemStats wapen(GsWapenSoort soort, int[] bonus, Map<GsSkill, Integer> eisen, boolean tweehandig, @Nullable String spec) {
        return new GsItemStats(GsVak.WAPEN, bonus, eisen, soort, tweehandig, spec, 0);
    }
}
