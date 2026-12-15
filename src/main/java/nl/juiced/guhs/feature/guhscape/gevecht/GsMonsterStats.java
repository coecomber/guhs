package nl.juiced.guhs.feature.guhscape.gevecht;

/**
 * Guhscape combat (contract golf 3): the fighting numbers of a monster (MECHANIEK 6.1). {@code aanval .. magie} are its levels,
 * {@code verdSteek .. verdMagie} its defence bonuses per attack kind. The max hit belongs to the attack, not to the monster.
 */
public record GsMonsterStats(String naamSleutel, int gevechtsLevel, int maxHp, int aanval, int kracht, int verdediging,
                             int boog, int magie, int verdSteek, int verdHak, int verdPlet, int verdBoog, int verdMagie) {

    /** The defence bonus against this kind of attack. */
    public int verdBonus(GsAanvalType t) {
        return switch (t) {
            case STEEK -> verdSteek;
            case HAK -> verdHak;
            case PLET, ONWEERBAAR -> verdPlet;
            case BOOG -> verdBoog;
            case MAGIE -> verdMagie;
        };
    }
}
