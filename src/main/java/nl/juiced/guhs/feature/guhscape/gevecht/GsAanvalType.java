package nl.juiced.guhs.feature.guhscape.gevecht;

/**
 * Guhscape combat (contract golf 3): the kind of an attack. STEEK / HAK / PLET are the three melee kinds (stab, slash, crush), BOOG
 * is ranged, MAGIE magic, ONWEERBAAR typeless (no protection prayer helps, the accuracy roll uses the crush defence).
 */
public enum GsAanvalType { STEEK, HAK, PLET, BOOG, MAGIE, ONWEERBAAR;

    /** Melee (steek, hak, plet)? */
    public boolean melee() {
        return this == STEEK || this == HAK || this == PLET;
    }

    /** The index in an attack/defence bonus array (steek, hak, plet, magie, afstand). ONWEERBAAR: plet. */
    public int bonusIndex() {
        return switch (this) {
            case STEEK -> 0;
            case HAK -> 1;
            case PLET, ONWEERBAAR -> 2;
            case MAGIE -> 3;
            case BOOG -> 4;
        };
    }
}
