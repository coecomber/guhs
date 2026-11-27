package nl.juiced.guhs.feature.vadsrijk.contra.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * 12 Windvlieger: a big rotor kite high above the farmland (place three), on a cable to its onion-dome winch house (the frame).
 * The kite sways and bobs in the wind (+z is downwind), its three rotors spin, glow beads run down the cable to the house.
 */
final class WindvliegerModel extends Model {
    private static final float HOOG = 44f, VER = 14f, TOP_Y = nl.juiced.guhs.feature.vadsrijk.contra.Bouwwerken.LIER_Y;
    private Mesh vlieger, rotor, kabel;

    @Override
    void bouw() {
        Voxels v = vox();
        // two long copper spars with cross pieces, pink sail panels with white stripes between
        v.blok(-12, 0, -3, 11, 0, -3, CU).blok(-12, 0, 2, 11, 0, 2, CU);
        for (int x = -12; x <= 11; x += 6) {
            v.blok(x, 0, -3, x, 0, 2, CUB);
        }
        for (int x = -11; x <= 10; x++) {
            if ((x + 12) % 6 == 0) {
                continue;
            }
            v.blok(x, 0, -2, x, 0, 1, (x / 2) % 2 == 0 ? ROZE : WOL);
        }
        // rotor masts and a little gondola with a winch eye underneath
        for (int x : new int[]{-9, 0, 9}) {
            v.blok(x, 1, 0, x, 2, 0, GOUD);
        }
        v.blok(-1, -2, -1, 0, -1, 0, CUB).zet(0, -3, 0, GOUD);
        vlieger = Mesh.bouwer().voxels(v, 0.5f, 0, 0, 0).klaar();
        Voxels r = vox();
        for (int i = 0; i < 3; i++) {
            double a = Math.PI * 2 * i / 3;
            r.lijn(0.5, 0.5, 0.5, 0.5 + 7 * Math.cos(a), 0.5, 0.5 + 7 * Math.sin(a), 0, i == 0 ? GOUD : CU);
        }
        r.zet(0, 0, 0, GOUD);
        rotor = Mesh.bouwer().voxels(r, 0.5f, 0.5f, 0, 0.5f).klaar();
        kabel = Mesh.bouwer().staaf(0, 0, 0, 0, 1, 0, 0.1f, DONKER, 0xFF4A3A30, 0).klaar();
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float tt = s.t + s.fase;
        float x = (float) Math.sin(tt * 0.23f) * 3.5f, y = HOOG + (float) Math.sin(tt * 0.37f) * 1.5f, z = VER + (float) Math.sin(tt * 0.17f) * 1.5f;
        float rol = (float) Math.sin(tt * 0.31f) * 10f, stamp = -12f + (float) Math.sin(tt * 0.41f) * 4f, gier = (float) Math.sin(tt * 0.13f) * 8f;
        t.push().zet(x, y, z).draaiY(gier).draaiX(stamp).draaiZ(rol).deel(vlieger);
        for (int i = -1; i <= 1; i++) {
            t.push().zet(i * 4.5f, 1.6f, 0).draaiY(tt * (600f + i * 40f)).deel(rotor).pop();
        }
        t.pop();
        // the cable: sagging line from the dome to the kite's eye (computed in the same pose)
        Matrix4f m = new Matrix4f().translate(x, y, z).rotateY((float) Math.toRadians(gier)).rotateX((float) Math.toRadians(stamp))
                .rotateZ((float) Math.toRadians(rol));
        Vector3f oog = m.transformPosition(new Vector3f(0, -1.4f, 0));
        int n = t.dichtbij(140) ? 14 : 6;
        float px = 0, py = TOP_Y, pz = 0;
        for (int i = 1; i <= n; i++) {
            float f = (float) i / n;
            float qx = oog.x * f, qy = TOP_Y + (oog.y - TOP_Y) * f - 4f * f * (1 - f) * 3f, qz = oog.z * f;
            float dx = qx - px, dy = qy - py, dz = qz - pz;
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            t.push().zet(px, py, pz).richt(dx, dy, dz).schaal(1, len, 1).deel(kabel).pop();
            px = qx;
            py = qy;
            pz = qz;
        }
        if (t.dichtbij(160)) {
            for (int i = 0; i < 5; i++) {
                float f = 1 - ((tt * 0.12f + i / 5f) % 1f);
                float bx = oog.x * f, by = TOP_Y + (oog.y - TOP_Y) * f - 12f * f * (1 - f), bz = oog.z * f;
                t.blokje(bx, by, bz, 0.22f, VADS);
            }
            t.halo(0, TOP_Y + 0.3f, 0, 1.2f, alfa(VADS, 0.5f));
        }
    }
}
