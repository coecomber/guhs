package nl.juiced.guhs.feature.vadsrijk.contra.client;

import org.joml.Vector3f;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * 10 De Raderlift: a rotating boat lift between the upper aqueduct (water y+14) and the lower basin (y 0). Two SLENDER curved
 * arms (half a block thick) carry two water tubs that stay level; every 42 s it turns half a round in 12 s (soft start and stop),
 * so the tubs swap places. One tub carries a little boat with a guh. The pylon at x-7 is the frame.
 */
final class RaderliftModel extends Model {
    private static final float AS_X = -7f, AS_Y = nl.juiced.guhs.feature.vadsrijk.contra.Bouwwerken.LIFT_AS_Y,
            ARM = nl.juiced.guhs.feature.vadsrijk.contra.Bouwwerken.LIFT_ARM, RUST = 30f, DRAAI = 12f;
    private static final float[] ARM_X = {-5.25f, 4.75f};
    private Mesh arm, as, bak, boot;

    @Override
    void bouw() {
        Voxels v = vox();
        // one curved arm (both ends) in the YZ plane, half a block thick, with a gold hub
        for (int kant = -1; kant <= 1; kant += 2) {
            double px = 0, pz = 0;
            for (int i = 1; i <= 30; i++) {
                double u = i / 30.0, r = 15 * u, a = Math.toRadians(28 * Math.sin(Math.PI * u)) * kant;
                double y = kant * r * Math.cos(a), z = r * Math.sin(a);
                v.lijn(0.5, px, pz, 0.5, y, z, 0, CU);
                px = y;
                pz = z;
            }
            v.ringX(0, 0, kant * 15, 0, 0, 1.6, GOUD);
        }
        v.ringX(0, 0, 0, 0, 0, 4.2, GOUD).ringX(0, 0, 0, 0, 0, 2.5, CUB);
        arm = Mesh.bouwer().voxels(v, 0.5f, 0.5f, 0, 0).klaar();
        as = Mesh.bouwer().staaf(AS_X + 0.5f, 0, 0, ARM_X[1] + 0.4f, 0, 0, 0.9f, GOUD, 0xFFFFFFFF, 0).klaar();
        // a tub: water surface at y 0 (+0.4 when drawn), teal walls with a gold rim, gates at the ends
        Voxels b = vox();
        b.blok(-8, -3, -3, 7, -3, 2, CUOB);
        b.blok(-8, -2, -3, 7, 0, -3, CUOB).blok(-8, -2, 2, 7, 0, 2, CUOB);
        b.blok(-8, 1, -3, 7, 1, -3, GOUD).blok(-8, 1, 2, 7, 1, 2, GOUD);
        b.blok(-8, -2, -2, -8, -1, 1, GOUD).blok(7, -2, -2, 7, -1, 1, GOUD);
        b.blok(-7, -2, -2, 6, -1, 1, BLAUW_GLAS);
        bak = Mesh.bouwer().voxels(b, 0.5f, 0, 0, 0).klaar();
        Voxels bo = vox();
        bo.blok(-3, 0, -1, 2, 0, 0, EIK).blok(-4, 1, -1, 3, 1, 0, EIK).zet(-4, 1, -1, DONKER).zet(3, 1, 0, DONKER);
        bo.blok(-1, 1, -1, 0, 3, 0, ROZE).zet(-1, 3, -1, ROZE).zet(0, 4, 0, MAGENTA).zet(-1, 4, -1, MAGENTA);
        bo.zet(-1, 2, 1, ZWART).zet(0, 2, 1, ZWART);
        boot = Mesh.bouwer().voxels(bo, 0.5f, 0, 0, 0).klaar();
    }

    /** The arm angle (degrees) at time tt: half a turn per cycle, soft start and stop. */
    static float hoek(float tt) {
        float cyc = RUST + DRAAI;
        int k = (int) Math.floor(tt / cyc);
        float f = tt - k * cyc;
        return (k % 2) * 180f + 180f * zacht((f - RUST) / DRAAI);
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float tt = s.t + s.fase;
        float th = hoek(tt);
        t.push().zet(0, AS_Y, 0).draaiX(th);
        t.deel(as);
        for (float ax : ARM_X) {
            t.push().zet(ax, 0, 0).deel(arm).pop();
        }
        for (int kant = 0; kant < 2; kant++) {
            t.push().zet(-0.25f, kant == 0 ? ARM : -ARM, 0).draaiX(-th).zet(0, 0.4f, 0).deel(bak);
            if (kant == 0) {
                t.push().zet(0.5f, -0.4f, -0.1f).deel(boot).pop();
            }
            t.pop();
        }
        t.pop();
        if (t.dichtbij(64)) {
            t.halo(0, AS_Y, 0, 1.6f, alfa(VADS, 0.4f + 0.2f * (float) Math.sin(tt * 2)));
        }
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        float tt = s.t + s.fase;
        float cyc = RUST + DRAAI, f = tt % cyc;
        if (f < RUST) {
            return;
        }
        double th = Math.toRadians(hoek(tt));
        for (int kant = 0; kant < 2; kant++) {
            float r = kant == 0 ? ARM : -ARM;
            Vector3f p = new Vector3f(0, (float) Math.cos(th) * r + AS_Y, (float) Math.sin(th) * r);
            if (level.getRandom().nextFloat() < 0.5f) {
                Vec3 w = s.wereld((level.getRandom().nextFloat() - 0.5f) * 8, p.y - 1.4f, p.z + (level.getRandom().nextFloat() - 0.5f) * 2.5f);
                level.addParticle(ParticleTypes.FALLING_WATER, w.x, w.y, w.z, 0, 0, 0);
            }
        }
        if (f > RUST && f - RUST < 0.1f && s.be.geluidFase != (int) (tt / cyc)) {
            s.be.geluidFase = (int) (tt / cyc);
            Vec3 w = s.wereld(AS_X, AS_Y, 0);
            level.playLocalSound(w.x, w.y, w.z, SoundEvents.PISTON_EXTEND, SoundSource.AMBIENT, 0.8f, 0.5f, false);
        }
    }
}
