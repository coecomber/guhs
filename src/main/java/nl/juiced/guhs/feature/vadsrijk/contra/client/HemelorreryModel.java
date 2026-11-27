package nl.juiced.guhs.feature.vadsrijk.contra.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

/**
 * 11 Het Hemelorrery on the Academie roof: four round guh-planets on slender brass arms orbit a glowing vadssun (smooth balls,
 * not blocks): Knabbelster (cheese yellow with holes), Pluisbol (pink fluff, with a little guh moon of its own), Ringguh (banded,
 * with a tilted ring) and Grote Wortel (an orange carrot-shaped planet with a green tuft). Each its own speed; every planet looks
 * outward with a guh face. The pedestal (y 0..5) is the frame; the hub starts at y 6.
 */
final class HemelorreryModel extends Model {
    /** Per planet: orbit radius, arm height, planet height, size, period (s). */
    private static final float[][] BAAN = {{4f, 6.8f, 8.0f, 0.75f, 18f}, {6.5f, 7.25f, 9.2f, 1.0f, 30f}, {9f, 6.5f, 8.4f, 1.05f, 46f}, {11.5f, 7.0f, 9.6f, 0.8f, 70f}};
    private static final float ZON_Y = 8.7f;
    private final Mesh[] arm = new Mesh[4], planeet = new Mesh[4];
    private Mesh zon, maan, ring, as, tandwiel;

    @Override
    void bouw() {
        for (int i = 0; i < 4; i++) {
            float[] b = BAAN[i];
            Mesh.Bouwer m = Mesh.bouwer();
            m.staaf(0.3f, b[1], 0, b[0], b[1], 0, 0.14f, GOUD, 0xFFFFFFFF, 0);
            m.staaf(b[0], b[1], 0, b[0], b[2] - b[3] * 0.85f, 0, 0.11f, GOUD, 0xFFFFFFFF, 0);
            m.bol(b[0], b[1], 0, 0.13f, 0.13f, 0.13f, 6, 8, GOUD, (x, y, z) -> 0xFFFFFFFF, 0);
            m.bol(0, b[1], 0, 0.42f, 0.12f, 0.42f, 6, 12, GOUD, (x, y, z) -> 0xFFFFE9A0, 0);
            arm[i] = m.klaar();
        }
        // Knabbelster: cheese yellow, darker holes
        float[][] gaten = {{0.2f, 0.7f, 0.7f}, {-0.6f, 0.3f, 0.7f}, {-0.3f, -0.6f, -0.7f}, {0.5f, -0.2f, -0.8f}, {-0.8f, 0.5f, -0.2f}, {0.1f, -0.9f, 0.3f}, {-0.2f, 0.95f, -0.1f}};
        Mesh.Bouwer k = Mesh.bouwer().bol(0, 0, 0, BAAN[0][3], BAAN[0][3], BAAN[0][3], 12, 18, WIT, (x, y, z) -> {
            for (float[] g : gaten) {
                float d = (x - g[0]) * (x - g[0]) + (y - g[1]) * (y - g[1]) + (z - g[2]) * (z - g[2]);
                if (d < 0.09f) {
                    return 0xFFE0A030;
                }
            }
            return 0xFFFFD84A;
        }, 0);
        gezicht(k, BAAN[0][3]);
        planeet[0] = k.klaar();
        // Pluisbol: pink fluff (wool grain)
        Mesh.Bouwer p = Mesh.bouwer().bol(0, 0, 0, BAAN[1][3], BAAN[1][3] * 0.96f, BAAN[1][3], 12, 18, WOL,
                (x, y, z) -> ARGB.color(255, 255, 150 + (int) (25 * y), 205), 0);
        gezicht(p, BAAN[1][3]);
        planeet[1] = p.klaar();
        Mesh.Bouwer mn = Mesh.bouwer().bol(0, 0, 0, 0.32f, 0.32f, 0.32f, 8, 12, WIT, (x, y, z) -> 0xFFE8E0F4, 0);
        gezicht(mn, 0.32f);
        maan = mn.klaar();
        // Ringguh: lavender with teal bands
        Mesh.Bouwer r = Mesh.bouwer().bol(0, 0, 0, BAAN[2][3], BAAN[2][3], BAAN[2][3], 12, 18, WIT,
                (x, y, z) -> Math.abs(Math.sin(y * 7)) > 0.75 ? 0xFF6FC9C0 : 0xFFB89BEA, 0);
        gezicht(r, BAAN[2][3]);
        planeet[2] = r.klaar();
        ring = Mesh.bouwer().ring(0, 1.55f, 2.35f, 36, WIT, (x, y, z) -> Math.sin(Math.atan2(z, x) * 9) > 0 ? 0xFFFFD27A : 0xFFFF9AD5, 0).klaar();
        // Grote Wortel: an orange carrot planet with ribs, a green tuft on top
        float w = BAAN[3][3];
        Mesh.Bouwer wo = Mesh.bouwer().bol(0, 0, 0, w, w * 1.7f, w, 14, 18, TERRA,
                (x, y, z) -> Math.abs(Math.sin(y * 9)) > 0.9 ? 0xFFE07020 : 0xFFFF9A3C, 0);
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * 2 * i / 5;
            float lx = (float) Math.cos(a) * 0.22f, lz = (float) Math.sin(a) * 0.22f;
            wo.bol(lx, w * 1.7f + 0.35f, lz, 0.14f, 0.5f, 0.14f, 6, 8, GROEN, (x, y, z) -> 0xFF5BCB4A, 0);
        }
        gezicht(wo, w);
        planeet[3] = wo.klaar();
        // the vadssun: glows by itself
        zon = Mesh.bouwer().bol(0, 0, 0, 1.45f, 1.45f, 1.45f, 14, 20, WIT,
                (x, y, z) -> Math.abs(Math.sin((x + z) * 5)) > 0.85 ? 0xFFFFFFFF : 0xFFFFB6E4, 15).klaar();
        as = Mesh.bouwer().staaf(0, 6f, 0, 0, ZON_Y - 1.2f, 0, 0.3f, GOUD, 0xFFFFFFFF, 0).klaar();
        tandwiel = Mesh.bouwer().ring(6.05f, 0.5f, 1.45f, 24, GOUD, (x, y, z) -> Math.sin(Math.atan2(z, x) * 12) > 0 ? 0xFFFFE070 : 0xFFC89030, 0).klaar();
    }

    /** A guh face looking along +x: two dark eyes and pink cheeks on the surface. */
    private static void gezicht(Mesh.Bouwer b, float r) {
        float e = r * 0.13f;
        for (int s = -1; s <= 1; s += 2) {
            b.bol(r * 0.92f, r * 0.2f, s * r * 0.3f, e * 0.7f, e, e, 6, 8, ZWART, (x, y, z) -> 0xFF201820, 0);
            b.bol(r * 0.86f, -r * 0.12f, s * r * 0.5f, e * 0.5f, e * 0.7f, e * 1.1f, 6, 8, WIT, (x, y, z) -> 0xFFFF7FB8, 0);
        }
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float tt = s.t + s.fase;
        t.deel(as);
        t.push().draaiY(tt * 12f).deel(tandwiel).pop();
        for (int i = 0; i < 4; i++) {
            float[] b = BAAN[i];
            float hoek = tt * 360f / b[4] + i * 77f;
            float wieg = (float) Math.sin(tt * 0.9f + i) * 0.08f;
            t.push().draaiY(hoek).deel(arm[i]);
            t.push().zet(b[0], b[2] + wieg, 0);
            if (i == 2) {
                t.push().draaiX(18).draaiY(tt * 6f).deel(ring).pop();
            }
            t.deel(planeet[i]);
            if (i == 1) {
                t.push().draaiY(tt * 360f / 7f).zet(1.8f, 0.25f, 0).draaiY(-90).deel(maan).pop();
            }
            t.pop().pop();
        }
        float puls = 0.85f + 0.15f * (float) Math.sin(tt * 2.1f);
        t.push().zet(0, ZON_Y, 0).draaiY(tt * 20f).schaal(puls, puls, puls).deel(zon, 0xF000F0, -1).pop();
        t.halo(0, ZON_Y, 0, 3.4f * puls, alfa(VADS, 0.45f));
        if (t.dichtbij(80)) {
            // a dotted orbit hint: one glow bead per orbit that runs ahead of its planet
            for (int i = 0; i < 4; i++) {
                float[] b = BAAN[i];
                double a = Math.toRadians(-(tt * 360f / b[4] + i * 77f) - 25);
                t.blokje((float) (Math.cos(a) * b[0]), b[2] - 0.2f, (float) (Math.sin(a) * b[0]), 0.06f, VADS_ZACHT);
            }
        }
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        if (level.getRandom().nextFloat() < 0.15f) {
            Vec3 w = s.wereld((level.getRandom().nextFloat() - 0.5f) * 2.5f, ZON_Y + (level.getRandom().nextFloat() - 0.5f) * 2.5f, (level.getRandom().nextFloat() - 0.5f) * 2.5f);
            level.addParticle(ParticleTypes.END_ROD, w.x, w.y, w.z, 0, 0.01, 0);
        }
    }
}
