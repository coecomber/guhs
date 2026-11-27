package nl.juiced.guhs.feature.vadsrijk.contra.client;

import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * Extra: het reuzen-Guhrad on the south front of De Grote Vadscentrale: a giant wheel (radius 21) with twelve guh gondolas that
 * stay level, glowing pearl spokes, a pink guh face on the hub that stays upright, and lights chasing round the rim. One turn per
 * 90 s. Anchor = the hub; the axle (frame) goes back (-z) into the facade.
 */
final class GuhradModel extends Model {
    private static final float R = 21f;
    private static final int BAKJES = 12;
    private Mesh rad, gezicht, bakje;

    @Override
    void bouw() {
        Voxels v = vox();
        v.ringZ(-2, -2, 0, 0, 20.2, 21.6, GOUD).ringZ(1, 1, 0, 0, 20.2, 21.6, GOUD);
        v.ringZ(-2, -2, 0, 0, 13.4, 14.4, CU).ringZ(1, 1, 0, 0, 13.4, 14.4, CU);
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16, c = Math.cos(a), s = Math.sin(a);
            for (int z : new int[]{-2, 1}) {
                v.lijn(2.5 * c, 2.5 * s, z + 0.5, 20.5 * c, 20.5 * s, z + 0.5, 0, i % 2 == 0 ? PAREL : CU);
            }
        }
        for (int i = 0; i < BAKJES; i++) {
            double a = Math.PI * 2 * i / BAKJES;
            v.lijn(20.9 * Math.cos(a), 20.9 * Math.sin(a), -1.5, 20.9 * Math.cos(a), 20.9 * Math.sin(a), 1.5, 0, CUB);   // (where the gondolas hang)
        }
        v.ringZ(-3, 2, 0, 0, 0, 3.2, CUB);
        rad = Mesh.bouwer().voxels(v, 1f, 0, 0, 0).klaar();
        Voxels g = vox();
        g.ringZ(0, 0, 0, 0, 0, 3.0, ROZE);
        g.zet(-2, 0, 1, ZWART).zet(1, 0, 1, ZWART).zet(-3, -2, 1, MAGENTA).zet(2, -2, 1, MAGENTA);
        g.blok(-3, 2, 0, -2, 4, 0, ROZE).blok(1, 2, 0, 2, 4, 0, ROZE);
        gezicht = Mesh.bouwer().voxels(g, 0.5f, 0, 0, 0).klaar();
        Voxels b = vox();
        b.blok(-2, -5, -2, 1, -5, 1, CU).blok(-2, -4, -2, 1, -3, -2, ROZE_BETON).blok(-2, -4, 1, 1, -3, 1, ROZE_BETON);
        b.blok(-2, -4, -1, -2, -3, 0, GOUD).blok(1, -4, -1, 1, -3, 0, GOUD);
        b.blok(-1, -4, -1, 0, -3, 0, ROZE).zet(-1, -2, -1, MAGENTA).zet(0, -2, 0, MAGENTA);
        b.blok(-2, -1, -2, 1, -1, 1, MAGENTA).blok(-1, 0, -1, 0, 0, 0, GOUD);
        bakje = Mesh.bouwer().voxels(b, 0.5f, 0, 0, 0).klaar();
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float tt = s.t + s.fase;
        float hoek = tt * 4f;
        t.push().draaiZ(-hoek).deel(rad).pop();
        t.push().zet(0, 0, 3.05f).deel(gezicht).pop();
        for (int i = 0; i < BAKJES; i++) {
            double a = Math.toRadians(i * 360f / BAKJES - hoek);
            float x = (float) Math.cos(a) * (R - 0.1f), y = (float) Math.sin(a) * (R - 0.1f);
            float wieg = (float) Math.sin(tt * 1.1f + i) * 4f;
            t.push().zet(x, y, 0).draaiZ(wieg).deel(bakje).pop();
        }
        if (t.dichtbij(160)) {
            for (int i = 0; i < 24; i++) {
                double a = Math.toRadians(i * 15 - hoek);
                boolean aan = ((int) (tt * 4) + i) % 3 == 0;
                t.blokje((float) Math.cos(a) * 21.8f, (float) Math.sin(a) * 21.8f, 2.1f, 0.25f, aan ? VADS_WIT : VADS_SCHEMER);
            }
            t.halo(0, 0, 2.2f, 4f, alfa(VADS, 0.35f));
        }
    }
}
