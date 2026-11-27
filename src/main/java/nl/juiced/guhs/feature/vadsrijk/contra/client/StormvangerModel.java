package nl.juiced.guhs.feature.vadsrijk.contra.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * 09 De Stormvanger on the weerheuvel: the copper lattice tower is the frame (y 0..28); moving: three coil rings that turn and
 * bob around it, a glowing core inside, a spiky gold crown with a vads orb, and about every 30 s a lightning strike from the sky
 * into the crown (visual only: no damage, no fire) with thunder; small arcs crackle between the rings in between. The glass
 * globe at the foot (frame) has vads swirling inside.
 */
final class StormvangerModel extends Model {
    private static final float[] RING_Y = {8f, 15f, 21f}, RING_R = {5f, 3.9f, 3.0f};
    private static final float KROON_Y = 28f, BOL_X = 6f, BOL_Y = 3.4f;
    private final Mesh[] ring = new Mesh[3];
    private Mesh kroon, orb;

    @Override
    void bouw() {
        for (int i = 0; i < 3; i++) {
            Voxels v = vox();
            double r = RING_R[i] * 2;
            int n = (int) (r * 6);
            for (int k = 0; k < n; k++) {
                double a = Math.PI * 2 * k / n;
                v.zet((int) Math.floor(r * Math.cos(a)), 0, (int) Math.floor(r * Math.sin(a)), (k / 3) % 2 == 0 ? CU : GOUD);
            }
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k + Math.PI / 4;
                v.lijn((r - 1) * Math.cos(a) + 0.5, 0.5, (r - 1) * Math.sin(a) + 0.5, (r - 2) * Math.cos(a) + 0.5, 0.5, (r - 2) * Math.sin(a) + 0.5, 0, ROOSTER);
            }
            ring[i] = Mesh.bouwer().voxels(v, 0.5f, 0, 0, 0).klaar();
        }
        Voxels k = vox();
        k.ringY(0, 0, 0, 0, 2.6, 4.2, GOUD);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            k.lijn(3.4 * Math.cos(a), 0.5, 3.4 * Math.sin(a), 2.4 * Math.cos(a), 4.5, 2.4 * Math.sin(a), 0, GOUD);
            k.zet((int) Math.floor(2.4 * Math.cos(a)), 5, (int) Math.floor(2.4 * Math.sin(a)), ROZE_BETON);
        }
        kroon = Mesh.bouwer().voxels(k, 0.5f, 0, 0, 0).klaar();
        orb = Mesh.bouwer().bol(0, 0, 0, 0.7f, 0.7f, 0.7f, 10, 14, WIT, (x, y, z) -> 0xFFFFC4EE, 15).klaar();
    }

    /** Strike window of slot k (30 s slots): start time. */
    private static float inslag(int k) {
        return k * 30f + 4f + hash(k * 7 + 3) * 18f;
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float tt = s.t + s.fase;
        int k = (int) Math.floor(tt / 30f);
        float sinds = tt - inslag(k);
        boolean slag = sinds >= 0 && sinds < 0.9f;
        float lading = slag ? 1f : Math.max(0, 1 - Math.max(0, sinds) / 4f);   // (glow after a strike, fading)
        for (int i = 0; i < 3; i++) {
            float bob = (float) Math.sin(tt * 0.8f + i * 2.1f) * 0.35f;
            t.push().zet(0, RING_Y[i] + bob, 0).draaiY((i % 2 == 0 ? 1 : -1) * tt * (25f + i * 12f)).deel(ring[i]).pop();
        }
        t.push().zet(0, KROON_Y, 0).draaiY(-tt * 18f).deel(kroon).pop();
        float puls = 0.8f + 0.2f * (float) Math.sin(tt * 3f) + 0.4f * lading;
        t.push().zet(0, KROON_Y + 1.6f, 0).schaal(puls, puls, puls).deel(orb, 0xF000F0, -1).pop();
        // the glowing core inside the lattice
        t.zuil(0, 0, 1, 26, 0.45f, 6, alfa(VADS, 0.35f + 0.4f * lading), alfa(VADS_WIT, 0.5f + 0.5f * lading));
        t.halo(0, KROON_Y + 1.6f, 0, 2.5f + 3f * lading, alfa(VADS, 0.4f + 0.5f * lading));
        if (slag) {
            int seed = k * 131 + (int) (sinds * 14);
            float[] p = new float[9 * 3];
            for (int i = 0; i <= 8; i++) {
                float f = i / 8f, wild = (1 - f) * 5f;
                p[i * 3] = i == 8 ? 0 : (hash(seed + i * 3) - 0.5f) * wild + (hash(k) - 0.5f) * 8f * (1 - f);
                p[i * 3 + 1] = 62 - f * (62 - KROON_Y - 1.6f);
                p[i * 3 + 2] = i == 8 ? 0 : (hash(seed + i * 3 + 1) - 0.5f) * wild + (hash(k + 5) - 0.5f) * 8f * (1 - f);
            }
            t.bliksem(p, 0.55f, alfa(VADS, 0.7f));
            t.bliksem(p, 0.22f, VADS_WIT);
            // the charge runs down to the rings
            for (int i = 0; i < 3; i++) {
                float a = hash(seed + 40 + i) * 6.28f;
                t.balk(0, KROON_Y, 0, (float) Math.cos(a) * RING_R[i], RING_Y[i], (float) Math.sin(a) * RING_R[i], 0.15f, VADS_WIT, alfa(VADS, 0.6f));
            }
        } else if (t.dichtbij(96)) {
            // little crackles between the rings
            int c = (int) Math.floor(tt / 0.4f);
            if (hash(c * 17 + 1) > 0.72f && tt - c * 0.4f < 0.15f) {
                int i = (int) (hash(c * 17 + 2) * 2.99f);
                float a = hash(c * 17 + 3) * 6.28f;
                float x0 = (float) Math.cos(a) * RING_R[i], z0 = (float) Math.sin(a) * RING_R[i];
                float x1 = (float) Math.cos(a + 0.3f) * RING_R[i + (i < 2 ? 1 : -1)], z1 = (float) Math.sin(a + 0.3f) * RING_R[i + (i < 2 ? 1 : -1)];
                float y1 = RING_Y[i + (i < 2 ? 1 : -1)];
                float mx = (x0 + x1) / 2 + (hash(c) - 0.5f), my = (RING_Y[i] + y1) / 2, mz = (z0 + z1) / 2 + (hash(c + 9) - 0.5f);
                t.bliksem(new float[]{x0, RING_Y[i], z0, mx, my, mz, x1, y1, z1}, 0.12f, VADS_WIT);
            }
        }
        if (t.dichtbij(80)) {
            // vads swirling in the glass globe
            for (int i = 0; i < 8; i++) {
                float a = tt * (1.2f + i * 0.13f) + i * 0.8f, r = 1.1f + 0.6f * hash(i);
                float y = BOL_Y + (float) Math.sin(tt * 0.9f + i) * 1.3f;
                t.blokje(BOL_X + (float) Math.cos(a) * r, y, (float) Math.sin(a) * r, 0.12f, VADS);
            }
            t.halo(BOL_X, BOL_Y, 0, 1.6f, alfa(VADS, 0.5f));
        }
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        float tt = s.t + s.fase;
        int k = (int) Math.floor(tt / 30f);
        float sinds = tt - inslag(k);
        if (sinds >= 0 && sinds < 0.9f) {
            if (s.be.geluidFase != k) {
                s.be.geluidFase = k;
                Vec3 w = s.wereld(0, KROON_Y, 0);
                level.playLocalSound(w.x, w.y, w.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.AMBIENT, 1.2f, 1.4f, false);
                level.playLocalSound(w.x, w.y, w.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.AMBIENT, 0.8f, 1.2f, false);
            }
            for (int i = 0; i < 3; i++) {
                Vec3 w = s.wereld((level.getRandom().nextFloat() - 0.5f) * 3, KROON_Y + level.getRandom().nextFloat() * 2, (level.getRandom().nextFloat() - 0.5f) * 3);
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, w.x, w.y, w.z, 0, 0, 0);
            }
        } else if (level.getRandom().nextFloat() < 0.08f) {
            int i = level.getRandom().nextInt(3);
            float a = level.getRandom().nextFloat() * 6.28f;
            Vec3 w = s.wereld((float) Math.cos(a) * RING_R[i], RING_Y[i], (float) Math.sin(a) * RING_R[i]);
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, w.x, w.y, w.z, 0, 0.05, 0);
            if (level.getRandom().nextFloat() < 0.3f) {
                level.playLocalSound(w.x, w.y, w.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.AMBIENT, 0.12f, 2.0f, false);
            }
        }
    }
}
