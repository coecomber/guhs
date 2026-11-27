package nl.juiced.guhs.feature.vadsrijk.contra.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Bouwwerken;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraBlokEntity;

/**
 * 15 Bubbelbatterijen by the Centrale: five glass battery towers (frame: glass, copper bands, teal caps, spikes and the gauge lamps,
 * real copper bulbs). Drawn: the bubbling vads inside, as high as the tower's fill level (0..4, block entity), and sparks that
 * jump between the spikes of two FULL neighbouring towers.
 */
final class BatterijenModel extends Model {
    /** Neighbouring towers that can arc. */
    private static final int[][] PAREN = {{0, 1}, {0, 2}, {1, 3}, {2, 4}, {3, 4}};

    @Override
    void bouw() {
    }

    private static float niveau(int t, int vulling) {
        int h = Bouwwerken.TORENS[t][3];
        return 1 + (h - 2) * vulling / (float) ContraBlokEntity.VOL;
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float tt = s.t + s.fase;
        boolean fijn = t.dichtbij(72);
        for (int i = 0; i < Bouwwerken.TORENS.length; i++) {
            int[] d = Bouwwerken.TORENS[i];
            int v = s.vulling[i];
            if (v <= 0) {
                continue;
            }
            float r = d[2] / 10f - 1.15f, top = niveau(i, v) + (float) Math.sin(tt * 2.3f + i) * 0.12f;
            t.zuil(d[0], d[1], 1, top, r, 10, alfa(VADS, 0.38f), alfa(VADS, 0.6f));
            t.zuil(d[0], d[1], 1, top, r * 0.45f, 6, alfa(VADS_WIT, 0.3f), alfa(VADS_WIT, 0.5f));
            t.halo(d[0], top, d[1], r * 1.6f, alfa(VADS, 0.45f));
            if (fijn) {
                for (int b = 0; b < 7; b++) {
                    float sn = hash(i * 31 + b);
                    float f = (tt * (0.22f + 0.2f * sn) + b / 7f) % 1f;
                    float a = sn * 6.28f + tt * 0.7f;
                    float rr = r * 0.7f * hash(i * 31 + b + 99);
                    t.blokje(d[0] + (float) Math.cos(a) * rr, 1 + f * (top - 1), d[1] + (float) Math.sin(a) * rr, 0.08f + 0.06f * sn, VADS_WIT);
                }
            }
        }
        for (int p = 0; p < PAREN.length; p++) {
            int a = PAREN[p][0], b = PAREN[p][1];
            if (s.vulling[a] < ContraBlokEntity.VOL || s.vulling[b] < ContraBlokEntity.VOL) {
                continue;
            }
            int slot = (int) Math.floor(tt / 1.1f + p * 0.37f);
            float in = tt - (slot - p * 0.37f) * 1.1f;
            if (hash(slot * 13 + p) < 0.5f || in > 0.28f) {
                continue;
            }
            int[] da = Bouwwerken.TORENS[a], db = Bouwwerken.TORENS[b];
            float ax = da[0], ay = da[3] + 7, az = da[1], bx = db[0], by = db[3] + 7, bz = db[1];
            float[] pts = new float[7 * 3];
            int seed = slot * 7 + p * 101 + (int) (in * 20);
            for (int k = 0; k <= 6; k++) {
                float f = k / 6f, boog = 4 * f * (1 - f) * 1.8f;
                float j = (k == 0 || k == 6) ? 0 : 0.6f;
                pts[k * 3] = ax + (bx - ax) * f + (hash(seed + k) - 0.5f) * j;
                pts[k * 3 + 1] = ay + (by - ay) * f + boog + (hash(seed + k + 50) - 0.5f) * j;
                pts[k * 3 + 2] = az + (bz - az) * f + (hash(seed + k + 80) - 0.5f) * j;
            }
            t.bliksem(pts, 0.35f, alfa(VADS, 0.6f));
            t.bliksem(pts, 0.12f, VADS_WIT);
            t.halo(ax, ay, az, 1.2f, alfa(VADS, 0.6f));
            t.halo(bx, by, bz, 1.2f, alfa(VADS, 0.6f));
        }
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        float tt = s.t + s.fase;
        for (int i = 0; i < Bouwwerken.TORENS.length; i++) {
            int v = s.vulling[i];
            if (v > 0 && level.getRandom().nextFloat() < 0.12f) {
                int[] d = Bouwwerken.TORENS[i];
                float r = d[2] / 10f - 1.3f;
                Vec3 w = s.wereld(d[0] + (level.getRandom().nextFloat() - 0.5f) * r, niveau(i, v), d[1] + (level.getRandom().nextFloat() - 0.5f) * r);
                level.addParticle(ParticleTypes.END_ROD, w.x, w.y, w.z, 0, 0.02, 0);
            }
        }
        int slot = (int) Math.floor(tt / 1.1f);
        if (slot != s.be.geluidFase && hash(slot * 13) >= 0.5f) {
            s.be.geluidFase = slot;
            boolean vol = true;
            for (int i = 0; i < ContraBlokEntity.TORENS; i++) {
                vol &= s.vulling[i] >= ContraBlokEntity.VOL;
            }
            if (vol) {
                Vec3 w = s.wereld(0, 22, -3);
                level.playLocalSound(w.x, w.y, w.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.AMBIENT, 0.15f, 1.9f, false);
            }
        }
    }
}
