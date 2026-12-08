package nl.juiced.guhs.feature.vadsrijk.zone11.kleur.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import nl.juiced.guhs.feature.vadsrijk.indeling.VastelandVorm;
import nl.juiced.guhs.feature.vadsrijk.npc.ReiskaartIndeling;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Kleur;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Ring;

/**
 * Zone 11 kleur: the travel map (the drawn map of the whole continent, the Vadsrijk's world map) per player (BOUWPLAN11 4.1 E): every land of
 * Het Keizerrijk the viewer has not freed lies under a grey veil, a freed land is green with a pink blush (the Burcht pink once the Keizer is
 * satisfied). The shape: the Keizerrijk's ground ({@code VastelandVorm.inKeizer}) cut into rings ({@link Z11Ring}), as runs of image pixels
 * worked out once; drawing is a few hundred fills. Called with one line from {@code npc.client.ReiskaartScherm} (after the mist).
 */
public final class Z11Kaart {
    private static final int RIJ = 2;
    /** {y, x0, x1, ring} in image pixels. */
    private static List<int[]> runs;

    private Z11Kaart() {
    }

    private static List<int[]> runs() {
        if (runs != null) {
            return runs;
        }
        List<int[]> uit = new ArrayList<>();
        float s = ReiskaartIndeling.S;
        int ix0 = (int) Math.floor(ReiskaartIndeling.px(Z11Ring.MIN_X)), ix1 = (int) Math.ceil(ReiskaartIndeling.px(Z11Ring.MAX_X));
        int iy0 = (int) Math.floor(ReiskaartIndeling.py(Z11Ring.MIN_Z)), iy1 = (int) Math.ceil(ReiskaartIndeling.py(Z11Ring.MAX_Z));
        for (int iy = iy0; iy < iy1; iy += RIJ) {
            double z = ReiskaartIndeling.Z0 + (iy + RIJ / 2.0) / s;
            int start = -1, ring = 0;
            for (int ix = ix0; ix <= ix1; ix++) {
                double x = ReiskaartIndeling.X0 + (ix + 0.5) / s;
                int r = ix < ix1 && VastelandVorm.inKeizer(x, z) ? Z11Ring.ring(x, z) : 0;
                if (r != ring) {
                    if (ring > 0) {
                        uit.add(new int[] {iy, start, ix, ring});
                    }
                    ring = r;
                    start = ix;
                }
            }
        }
        runs = uit;
        return uit;
    }

    /** Draws the veil / the colour over the map; (ox, oy) = the screen position of image pixel (0, 0). */
    public static void teken(GuiGraphicsExtractor g, int ox, int oy) {
        int bits = Z11Kleur.Client.bits();
        for (int[] r : runs()) {
            boolean vrij = Z11Kleur.vrij(bits, r[3]);
            int kleur = vrij ? (r[3] == 5 ? 0x60FF8CC8 : 0x4E86D06A) : 0x8C8A8690;
            g.fill(ox + r[1], oy + r[0], ox + r[2], oy + r[0] + RIJ, kleur);
        }
    }
}
