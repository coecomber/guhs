package nl.juiced.guhs.feature.vadsrijk.contra.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Bouwwerken;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * 07 De Raderkade: one giant copper/gold water wheel in the canal before the south wall (place four). It turns with the water (one
 * turn per 14 s), dipping ~3 blocks into the canal; a pink guh face on the hub stays upright; the caught vads runs as glow beads
 * along the axle (frame) into the generator house behind the quay wall, whose dome then glows. Radius 8.5, 3.75 wide, centre
 * {@link Bouwwerken#RAD_Y} above the anchor.
 */
final class RaderkadeModel extends Model {
    private static final float SCHAAL = 0.625f;
    private Mesh rad, gezicht;

    @Override
    void bouw() {
        Voxels v = vox();
        // two gold rims
        v.ringZ(-3, -2, 0, 0, 11.6, 13, GOUD).ringZ(1, 2, 0, 0, 11.6, 13, GOUD);
        // spokes in both rim planes
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            double c = Math.cos(a), s = Math.sin(a);
            for (int z : new int[]{-3, 2}) {
                v.lijn(2.5 * c, 2.5 * s, z + 0.5, 11.6 * c, 11.6 * s, z + 0.5, 0, CU);
            }
        }
        // the paddles (radial boards across the full width)
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * (i + 0.5) / 12;
            double c = Math.cos(a), s = Math.sin(a);
            for (int z = -3; z <= 2; z++) {
                v.lijn(8.5 * c, 8.5 * s, z + 0.5, 13.6 * c, 13.6 * s, z + 0.5, 0, CUO);
            }
        }
        // the hub: a short copper drum with a gold collar
        v.ringZ(-4, 3, 0, 0, 0, 3.1, CUB).ringZ(-1, 0, 0, 0, 3.1, 4.2, GOUD);
        rad = Mesh.bouwer().voxels(v, SCHAAL, 0, 0, 0).klaar();

        Voxels g = vox();
        g.ringZ(0, 0, 0, 0, 0, 3.2, ROZE);
        g.zet(-2, 0, 1, ZWART).zet(1, 0, 1, ZWART).zet(-2, 1, 1, ZWART).zet(1, 1, 1, ZWART);
        g.zet(-3, -2, 1, MAGENTA).zet(2, -2, 1, MAGENTA);
        g.blok(-3, 2, 0, -2, 4, 0, ROZE).blok(1, 2, 0, 2, 4, 0, ROZE);
        gezicht = Mesh.bouwer().voxels(g, SCHAAL, 0, 0, 0).klaar();
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float tt = s.t + s.fase;
        float hoek = tt * 360f / 14f;
        t.push().zet(0, Bouwwerken.RAD_Y, 0);
        t.push().draaiZ(-hoek).deel(rad).pop();
        t.push().zet(0, 0, 4 * SCHAAL + 0.05f).deel(gezicht).pop();
        t.pop();
        if (t.dichtbij(96)) {
            // vads running along the axle into the generator house
            for (int i = 0; i < 4; i++) {
                float f = (tt * 0.5f + i / 4f) % 1f;
                t.blokje(0, Bouwwerken.RAD_Y, -1.5f - f * 5.5f, 0.18f, VADS);
            }
            float puls = 0.7f + 0.3f * (float) Math.sin(tt * 1.6f + s.fase);
            t.halo(0, 10.4f, -8.5f, 2.2f * puls, alfa(VADS, 0.55f));
        }
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        if (level.getRandom().nextFloat() < 0.6f) {
            float x = (level.getRandom().nextFloat() - 0.5f) * 12, z = (level.getRandom().nextFloat() - 0.5f) * 3.5f;
            Vec3 w = s.wereld(x, 0.1f + level.getRandom().nextFloat() * 0.6f, z);
            level.addParticle(level.getRandom().nextBoolean() ? ParticleTypes.SPLASH : ParticleTypes.FALLING_WATER, w.x, w.y, w.z, 0, 0.1, 0);
        }
    }
}
