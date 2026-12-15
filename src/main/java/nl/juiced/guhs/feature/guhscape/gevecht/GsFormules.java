package nl.juiced.guhs.feature.guhscape.gevecht;

/**
 * Guhscape combat: the pure formulas of MECHANIEK 5 (OSRS-shaped, VAST), no game state, so the game tests can check them exactly.
 * <ul>
 *   <li>effective level = floor(level * prayer factor) + hidden style bonus + 8</li>
 *   <li>attack/defence roll = effective level * (bonus + 64); NPC rolls use (level + 9) * (bonus + 64)</li>
 *   <li>hit chance: AR > DR ? 1 - (DR + 2) / (2 (AR + 1)) : AR / (2 (DR + 1))</li>
 *   <li>max hit (melee and ranged) = floor(0.5 + eff * (strength bonus + 64) / 640)</li>
 * </ul>
 */
public final class GsFormules {
    private GsFormules() {
    }

    /** floor(level * gebed) + stijl + 8. */
    public static int effectief(int level, double gebedFactor, int stijl) {
        return (int) Math.floor(level * gebedFactor + 1e-9) + stijl + 8;
    }

    /** The roll of a player: effective level * (bonus + 64). */
    public static long worp(int effectief, int bonus) {
        return (long) effectief * (bonus + 64);
    }

    /** The roll of an NPC: (level + 9) * (bonus + 64). */
    public static long npcWorp(int level, int bonus) {
        return (long) (level + 9) * (bonus + 64);
    }

    /** Magic defence of a player: floor(0.7 * floor(Magie * gM) + 0.3 * (floor(Verd * gD) + stijlD)) + 8. */
    public static int magieVerdEffectief(int magie, double gebedM, int verd, double gebedD, int stijlD) {
        double m = Math.floor(magie * gebedM + 1e-9), d = Math.floor(verd * gebedD + 1e-9) + stijlD;
        return (int) Math.floor(0.7 * m + 0.3 * d + 1e-9) + 8;
    }

    /** The hit chance from an attack roll and a defence roll (MECHANIEK 5.3). */
    public static double raakKans(double ar, double dr) {
        return ar > dr ? 1 - (dr + 2) / (2 * (ar + 1)) : ar / (2 * (dr + 1));
    }

    /** Melee and ranged max hit: floor(0.5 + eff * (bonus + 64) / 640). */
    public static int maxHit(int effectief, int krachtBonus) {
        return (int) Math.floor(0.5 + effectief * (krachtBonus + 64) / 640.0);
    }

    /** Magic max hit: floor(basis * (1 + magieschade / 100)). */
    public static int maxHitMagie(int basis, int magieschadeProcent) {
        return (int) Math.floor(basis * (1 + magieschadeProcent / 100.0) + 1e-9);
    }

    /** The combat level (MECHANIEK 5.8). */
    public static int gevechtsLevel(int aan, int kr, int verd, int lp, int boog, int mag, int geb) {
        double basis = 0.25 * (verd + lp + Math.floor(geb / 2.0));
        double melee = 0.325 * (aan + kr);
        double afstand = 0.325 * Math.floor(3 * boog / 2.0);
        double magie = 0.325 * Math.floor(3 * mag / 2.0);
        return (int) Math.floor(basis + Math.max(melee, Math.max(afstand, magie)));
    }

    /** Prayer drain resistance: 60 + 2 * prayer bonus. */
    public static int weerstand(int gebedBonus) {
        return 60 + 2 * gebedBonus;
    }

    /** Ticks before a shot lands (bows): 1 + floor((3 + d) / 6). */
    public static int vertragingBoog(int d) {
        return 1 + (3 + d) / 6;
    }

    /** Thrown weapons: 1 + floor(d / 6). */
    public static int vertragingWerp(int d) {
        return 1 + d / 6;
    }

    /** Spells: 1 + floor((1 + d) / 3). */
    public static int vertragingMagie(int d) {
        return 1 + (1 + d) / 3;
    }
}
