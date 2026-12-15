package nl.juiced.guhs.feature.guhscape.client.instellingen;

/**
 * Guhscape settings: the camera options, read by kern's {@code GsCamera}: zoom limits (blocks from your guh), the turning speed
 * with the mouse (middle button drag) and with the arrow keys (as a factor), and whether the middle button turns at all.
 */
public final class GsCameraOpties {
    private GsCameraOpties() {
    }

    public static double zoomMin() {
        return Math.min(GsInstellingLijst.getal(GsInstellingLijst.ZOOM_MIN), GsInstellingLijst.getal(GsInstellingLijst.ZOOM_MAX) - 2);
    }

    public static double zoomMax() {
        return GsInstellingLijst.getal(GsInstellingLijst.ZOOM_MAX);
    }

    /** Factor on the mouse-drag speed (1 = normal). */
    public static float muis() {
        return GsInstellingLijst.getal(GsInstellingLijst.DRAAI_MUIS) / 100f;
    }

    /** Factor on the arrow-key speed (1 = normal). */
    public static float pijltjes() {
        return GsInstellingLijst.getal(GsInstellingLijst.DRAAI_PIJL) / 100f;
    }

    public static boolean middelknop() {
        return GsInstellingLijst.aan(GsInstellingLijst.MIDDELKNOP);
    }
}
