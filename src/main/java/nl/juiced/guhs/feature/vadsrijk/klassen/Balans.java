package nl.juiced.guhs.feature.vadsrijk.klassen;

import nl.juiced.guhs.feature.vadsrijk.kern.Aanvalstempo;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klasse;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klassen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;

/**
 * Fix round 1 (gevecht): the skill damage multipliers of the 3 classes in one place (units: the class's weapon damage per
 * second, {@code Spelers.wapenSchade}), and the sustained single-target DPS table the gametest checks
 * (target melee 100 / ranged 70 / magic 85, see NOTITIES_FIX_GEVECHT.md).
 */
public final class Balans {
    // Knuffelridder
    // 1.11.1 balansronde (XP_BALANS_111.md "klassen"): an ult comes back once per 45 s (Vahoege Plof 25 s) instead of every ~8 s. The
    // classes lived off their ult for 10 % (Ridder) to 40 % (Jager) of their damage, so the damage ults hit harder (Sterrenschot 4 -> 11,
    // Meteoorguh 5 -> 14) and Pluizenregen (x1.2), Knuffelpijl (x1.2), Vuurbal (2.8 -> 3) and Drievuur's ball (0.65 -> 0.75) give a little back: every
    // spec loses about the same (6-23 %) and the Pluisjager, the lowest, loses no more than the others.
    public static final double KUSSENKLAP = 1.5, STORMSPRONG = 1.3, VAHOEGE_PLOF = 3;
    /** Vahoege Plof: the group's heal (share of max Vads; with Reuzenkussen twice) and the stun in ticks. */
    public static final double PLOF_HEAL = 0.25, PLOF_HEAL_EXTRA = 0.20;
    public static final int PLOF_VERDOOFD = 80, PLOF_VAHOEG = 160;
    // Pluisjager
    public static final double PLUIZENREGEN = 0.72, KNUFFELPIJL = 2.4, STERRENSCHOT = 11, SALVO = 0.7, PLAKBOM = 0.8;
    // Vadsmagier
    public static final double VUURBAL = 3.0, GLITTERBLINK = 1.2, METEOOR = 14;
    /** Drievuur: a ball's share of the Vuurbal, and (1.11.1) what the 2nd and 3rd ball of one cast still do to the SAME target. */
    public static final double DRIEVUUR = 0.75, DRIEVUUR_ZELFDE = 0.35;
    public static final int VUURBAL_CD = 90;

    private Balans() {
    }

    /**
     * Sustained single-target DPS units (1 = only basic attacks) of a class: basic + the damaging non-ult skills' multiplier per
     * second of their cooldown (energy and ult ignored; AoE counted once). Rolsalto = one guaranteed crit (+~0.55 of a bow
     * shot) per 8 s.
     */
    public static double eenheden(String klasse) {
        return switch (klasse) {
            case Klassen.JAGER -> 1 + 3 * PLUIZENREGEN / 6.0 + KNUFFELPIJL / 7.0 + 0.55 * 1.1 / 8.0;
            case Klassen.MAGIER -> 1 + VUURBAL / (VUURBAL_CD / 20.0);
            default -> 1 + KUSSENKLAP / 3.0 + STORMSPRONG / 8.0;
        };
    }

    /**
     * Expected single-target DPS of a class at a level with a Gewoon weapon of that level (no gear stats, no tree): weapon
     * rating x class factor x main stat x expected crit x element damage x {@link #eenheden}.
     */
    public static double dps(String klasse, String wapenType, int level) {
        Klasse k = Klassen.ofRidder(klasse);
        BasisType t = BasisTypes.van(wapenType);
        Stats s = k.basis(level).kopie().plus(t.statsOp(level));
        Schade.Soort soort = Aanvalstempo.schadeSoort(t);
        double hoofd = switch (soort) {
            case AFSTAND -> s.get(Stat.BEHENDIGHEID);
            case MAGIE -> s.get(Stat.WIJSHEID);
            default -> s.get(Stat.KRACHT);
        };
        double krit = Math.min(100, s.get(Stat.KRITIEK)) / 100.0 * (0.5 + s.get(Stat.KRITIEKSCHADE) / 100.0);
        double element = t.element() == nl.juiced.guhs.feature.vadsrijk.kern.Element.GEEN ? 1 : 1 + s.get(Stat.ELEMENTSCHADE) / 100.0;
        return t.schadeOp(level) * Aanvalstempo.klasseFactor(soort) * Schade.hoofdFactor(hoofd) * (1 + krit) * element * eenheden(klasse);
    }
}
