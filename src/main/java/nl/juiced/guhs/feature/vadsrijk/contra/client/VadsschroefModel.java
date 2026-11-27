package nl.juiced.guhs.feature.vadsrijk.contra.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Bouwwerken;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * 16 De Vadsschroef: a giant closed Archimedes screw from the west canal (bottom, at the anchor) forward (+z) and up to the drive
 * house with its onion dome (frame) by the reservoir inside the wall. The copper tube turns with a gold double helix on its skin
 * (so it reads as a screw that turns), riveted bands and grated ends; canal water pours from the house's spout into the reservoir.
 */
final class VadsschroefModel extends Model {
    private static final float AX = 0, AY = -0.5f, AZ = 0, BX = 0, BY = Bouwwerken.SCHROEF_Y, BZ = Bouwwerken.SCHROEF_Z;
    /** The spout's lip and where the water lands in the reservoir (surface +6, ring of bars at +6). */
    private static final float TUIT_Y = 7.7f, TUIT_Z = 32.6f, LAND_Y = 6.05f, LAND_Z = 35.2f;
    private Mesh schroef;
    private float lengte;

    @Override
    void bouw() {
        float dx = BX - AX, dy = BY - AY, dz = BZ - AZ;
        lengte = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        int n = Math.round(lengte * 2);
        Voxels v = vox();
        for (int y = 0; y < n; y++) {
            v.cilinderY(0, 0, y, y, 5.0, 0, y % 8 == 3 ? CU : CUB);
            for (int s = 0; s < 2; s++) {
                double a = y * (Math.PI * 2 / 14) + s * Math.PI;
                for (double da = -0.25; da <= 0.25; da += 0.25) {
                    int x = (int) Math.floor(4.6 * Math.cos(a + da)), z = (int) Math.floor(4.6 * Math.sin(a + da));
                    v.zet(x, y, z, s == 0 ? GOUD : CUO);
                }
            }
        }
        v.cilinderY(0, 0, 0, 0, 4.2, 0, ROOSTER).cilinderY(0, 0, n - 1, n - 1, 4.2, 0, ROOSTER);
        v.blok(-1, -2, -1, 0, n + 1, 0, GOUD);
        schroef = Mesh.bouwer().voxels(v, 0.5f, 0, 0, 0).klaar();
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float tt = s.t + s.fase;
        t.push().zet(AX, AY, AZ).richt(BX - AX, BY - AY, BZ - AZ).draaiY(tt * 40f).deel(schroef).pop();
        // the water pouring from the spout into the reservoir (a falling arc), and a soft glow at the intake
        int water = 0xA070B8FF, licht = 0x6090D0FF;
        float golf = (float) Math.sin(tt * 6) * 0.06f;
        float mz = (TUIT_Z + LAND_Z) / 2, my = TUIT_Y + 0.1f + golf;
        t.balk(0, TUIT_Y, TUIT_Z, 0, my, mz, 0.8f, water, licht);
        t.balk(0, my, mz, 0, LAND_Y, LAND_Z, 0.9f, licht, alfa(licht, 0.4f));
        if (t.dichtbij(64)) {
            for (int i = 0; i < 5; i++) {
                float f = (tt * 0.9f + i / 5f) % 1f;
                t.blokje((hash(i) - 0.5f) * 0.5f, TUIT_Y + (LAND_Y - TUIT_Y) * f * f, TUIT_Z + (LAND_Z - TUIT_Z) * f, 0.1f, VADS_WIT);
            }
            t.halo(AX, 0.6f, AZ, 1.5f, alfa(licht, 0.6f));
            t.halo(0, LAND_Y + 0.1f, LAND_Z, 1.4f, alfa(licht, 0.5f));
        }
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        if (level.getRandom().nextFloat() < 0.5f) {
            Vec3 w = s.wereld((level.getRandom().nextFloat() - 0.5f), LAND_Y + 0.2f, LAND_Z + (level.getRandom().nextFloat() - 0.5f));
            level.addParticle(ParticleTypes.SPLASH, w.x, w.y, w.z, 0, 0.1, 0);
        }
        if (level.getRandom().nextFloat() < 0.3f) {
            float f = level.getRandom().nextFloat();
            Vec3 w = s.wereld(AX + (level.getRandom().nextFloat() - 0.5f) * 3, AY + (BY - AY) * f - 2.4f, AZ + (BZ - AZ) * f);
            level.addParticle(ParticleTypes.FALLING_WATER, w.x, w.y, w.z, 0, 0, 0);
        }
    }
}
