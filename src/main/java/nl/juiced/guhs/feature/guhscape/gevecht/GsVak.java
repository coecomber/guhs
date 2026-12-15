package nl.juiced.guhs.feature.guhscape.gevecht;

/**
 * Guhscape combat: the 11 equipment slots (MECHANIEK 5.1), in the order of the Uitrusting tab. {@code id} is also the lang key part
 * ({@code guhscape.uitrusting.<id>}, the ui slice's names).
 */
public enum GsVak {
    HOOFD("hoofd"), CAPE("cape"), NEK("hals"), MUNITIE("munitie"), WAPEN("wapen"), LIJF("lijf"), SCHILD("schild"), BENEN("benen"),
    HANDEN("handen"), VOETEN("voeten"), RING("ring");

    public static final int AANTAL = values().length;
    public final String id;

    GsVak(String id) {
        this.id = id;
    }

    public static GsVak van(int i) {
        return i >= 0 && i < AANTAL ? values()[i] : null;
    }
}
