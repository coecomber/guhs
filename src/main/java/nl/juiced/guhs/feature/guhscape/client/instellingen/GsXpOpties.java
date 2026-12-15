package nl.juiced.guhs.feature.guhscape.client.instellingen;

import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape settings: the XP-drop options, read by the interface's {@code GsXpDruppels}: on/off, which skills, how fast they rise,
 * where (right by the minimap, the middle, the left), and the total counter above them.
 */
public final class GsXpOpties {
    public static final int RECHTS = 0, MIDDEN = 1, LINKS = 2;

    private GsXpOpties() {
    }

    public static boolean aan() {
        return GsInstellingLijst.aan(GsInstellingLijst.XP_AAN);
    }

    public static boolean skillAan(GsSkill s) {
        return GsInstellingen.aan(GsInstellingLijst.XP_SKILL + "." + s.id(), true);
    }

    static void zetSkill(GsSkill s, boolean aan) {
        if (aan) {
            GsInstellingen.wis(GsInstellingLijst.XP_SKILL + "." + s.id());
        } else {
            GsInstellingen.zetAan(GsInstellingLijst.XP_SKILL + "." + s.id(), false);
        }
    }

    /** Show this drop? (drops on, and this skill not switched off) */
    public static boolean toon(GsSkill s) {
        return aan() && skillAan(s);
    }

    /** How long one drop rises (ms): slow / normal / fast. */
    public static long duur() {
        return switch (GsInstellingLijst.getal(GsInstellingLijst.XP_SNELHEID)) {
            case 0 -> 2700;
            case 2 -> 1100;
            default -> 1800;
        };
    }

    public static int positie() {
        return GsInstellingLijst.getal(GsInstellingLijst.XP_POSITIE);
    }

    /** The total-XP counter above the drops. */
    public static boolean teller() {
        return aan() && GsInstellingLijst.aan(GsInstellingLijst.XP_TELLER);
    }
}
