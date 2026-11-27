package nl.juiced.guhs.feature.vadsrijk.contra.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Bouwwerken;

/**
 * 14 Stoomgeisers on the plaza by the Klokspits: six vads fountains on a ring erupt one after another (a wave running round, one
 * every 1.4 s), then De Grote Geiser in the middle shoots up twice as high; the floor lamp in front of each jet lights up when it
 * is its turn (all flash for the big one). The steam organ at the back plays a note per jet (and a chord for the big one) and
 * puffs steam. Basins, nozzles, lamp tiles and organ are the frame; the jets and the light are drawn.
 */
final class StoomgeisersModel extends Model {
    private static final float CYCLUS = 12f, STAP = 1.4f, KLEIN = 2.6f, GROOT_START = 8.8f, GROOT = 3.0f;
    private static final float[] TOON = {0.707f, 0.794f, 0.891f, 0.944f, 1.06f, 1.19f};

    /** Height of a jet {@code tau} seconds after its start (0 = quiet). */
    private static float hoogte(float tau, float duur, float max) {
        if (tau < 0 || tau > duur) {
            return 0;
        }
        float op = duur * 0.16f, af = duur * 0.3f;
        if (tau < op) {
            return max * zacht(tau / op);
        }
        if (tau > duur - af) {
            return max * (1 - zacht((tau - (duur - af)) / af));
        }
        return max * (0.94f + 0.06f * (float) Math.sin(tau * 23));
    }

    @Override
    void bouw() {
    }

    private void straal(Tekenaar t, float x, float z, float h, float r, boolean fijn, float tau) {
        if (h <= 0.05f) {
            return;
        }
        t.zuil(x, z, 1f, 1f + h, r, fijn ? 8 : 5, alfa(VADS, 0.55f), alfa(VADS_WIT, 0.75f));
        t.zuil(x, z, 1f, 1f + h * 1.02f, r * 0.45f, 5, alfa(VADS_WIT, 0.7f), VADS_WIT);
        t.halo(x, 1f + h, z, r * 3.2f, alfa(VADS, 0.6f));
        if (fijn) {
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * 2 * i / 8 + tau;
                float f = (tau * 1.7f + i * 0.125f) % 1f;
                float rr = r + f * 1.8f, y = 1f + h - f * f * h * 0.6f;
                t.blokje(x + (float) Math.cos(a) * rr, y, z + (float) Math.sin(a) * rr, 0.09f, VADS_ZACHT);
            }
        }
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float c = (s.t + s.fase) % CYCLUS;
        boolean fijn = t.dichtbij(64);
        float groot = c - GROOT_START;
        boolean grootAan = groot >= -0.6f && groot <= GROOT;
        for (int i = 0; i < 6; i++) {
            int[] g = Bouwwerken.geiser(i), l = Bouwwerken.lamp(i);
            float tau = c - i * STAP;
            straal(t, g[0], g[1], hoogte(tau, KLEIN, 7f), 0.38f, fijn, tau);
            boolean beurt = tau >= -STAP && tau <= KLEIN;
            float licht = grootAan ? 0.6f + 0.4f * (float) Math.abs(Math.sin(groot * 9)) : beurt ? (tau < 0 ? 0.5f : 1f) : 0.12f;
            int k = alfa(VADS, licht);
            float q = 0.47f;
            t.kwad(new float[]{l[0] - q, 0.03f, l[1] - q}, new float[]{l[0] + q, 0.03f, l[1] - q}, new float[]{l[0] + q, 0.03f, l[1] + q},
                    new float[]{l[0] - q, 0.03f, l[1] + q}, k, k, k, k);
            if (beurt && fijn) {
                t.halo(l[0], 0.2f, l[1], 0.9f, alfa(VADS, 0.5f * licht));
            }
        }
        straal(t, 0, 0, hoogte(groot, GROOT, 15f), 0.75f, fijn, groot);
        if (!grootAan && groot < 0 && groot > -2.5f) {
            // the big one gurgles before it goes
            t.halo(0, 1.2f, 0, 1.5f + (float) Math.sin(c * 20) * 0.3f, alfa(VADS, 0.5f));
        }
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        float c = (s.t + s.fase) % CYCLUS;
        int ronde = (int) Math.floor((s.t + s.fase) / CYCLUS);
        for (int i = 0; i <= 6; i++) {
            float start = i < 6 ? i * STAP : GROOT_START, duur = i < 6 ? KLEIN : GROOT;
            float tau = c - start;
            int[] g = Bouwwerken.geiser(i);
            if (tau >= 0 && tau < duur) {
                int sleutel = ronde * 10 + i;
                if (s.be.geluidFase < sleutel || s.be.geluidFase > sleutel + 1000) {
                    s.be.geluidFase = sleutel;
                    Vec3 o = s.wereld(0, 6, -12);
                    if (i < 6) {
                        level.playLocalSound(o.x, o.y, o.z, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.AMBIENT, 1.2f, TOON[i], false);
                    } else {
                        for (float p : new float[]{0.707f, 0.891f, 1.06f}) {
                            level.playLocalSound(o.x, o.y, o.z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.AMBIENT, 1.0f, p, false);
                        }
                    }
                    Vec3 w = s.wereld(g[0], 1.2f, g[1]);
                    level.playLocalSound(w.x, w.y, w.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.AMBIENT, i < 6 ? 0.35f : 0.7f, 1.4f, false);
                    for (int x = -3; x <= 3; x++) {
                        Vec3 p = s.wereld(x, 4 + (3 - Math.abs(x)) + 2.2f, -12);
                        level.addParticle(ParticleTypes.CLOUD, p.x, p.y, p.z, 0, 0.06, 0);
                    }
                }
                if (level.getRandom().nextFloat() < 0.5f) {
                    float h = i < 6 ? 7 : 15;
                    Vec3 w = s.wereld(g[0] + (level.getRandom().nextFloat() - 0.5f), 1 + h * (0.7f + 0.3f * level.getRandom().nextFloat()), g[1] + (level.getRandom().nextFloat() - 0.5f));
                    level.addParticle(ParticleTypes.SPLASH, w.x, w.y, w.z, 0, 0, 0);
                }
            }
        }
    }
}
