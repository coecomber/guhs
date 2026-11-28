package nl.juiced.guhs.feature.vadsrijk.contra.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * Z7-STAD: De Zweeftram. The cable and masts are static in the tiles (ring r 131, y 110 round the Centrale); this draws the
 * cabins: copper cabins with pink-lit windows and a gold roof rim, hanging from a trolley with two wheels on the cable. Anchor
 * ({@code tramring}) 3 below the perron of the Radertoren; the ring's centre is at (-92, 5, -92) from it. Ten cabins go round
 * (one turn per ~60 s) once the tram runs for this player; in silence they hang still, one waiting at the perron. The same cabin
 * is the ride vehicle ({@link TramCabineRenderer}).
 */
final class TramModel extends Model {
    static final float R = 131f, MX = -92f, MY = 5f, MZ = -92f, HANG = 4.2f;
    static final int CABINES = 10;
    static final float SNEL = 14f;
    static Mesh cabine, trolley;
    private static Object cabineSet;

    /** The cabin meshes (shared with the ride vehicle). */
    static void zorgCabine() {
        Object s = net.minecraft.client.Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        if (s == cabineSet && cabine != null) {
            return;
        }
        cabineSet = s;
        BlockState koper = CUB, dak = CUO, rand = GOUD, glas = ROZE_GLAS, vloer = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        Voxels v = vox();
        // floor, walls with windows all round, roof (voxels of half a block; x -2..2, y 0..5, z -3..3)
        v.blok(-2, 0, -3, 2, 0, 3, vloer);
        for (int y = 1; y <= 4; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -3; z <= 3; z++) {
                    boolean rand_ = x == -2 || x == 2 || z == -3 || z == 3;
                    if (!rand_) {
                        continue;
                    }
                    boolean hoek = (x == -2 || x == 2) && (z == -3 || z == 3);
                    boolean raam = !hoek && (y == 2 || y == 3);
                    v.zet(x, y, z, raam ? glas : (y == 1 ? CU : koper));
                }
            }
        }
        v.blok(-2, 5, -3, 2, 5, 3, dak);
        v.blok(-2, 5, -3, 2, 5, -3, rand).blok(-2, 5, 3, 2, 5, 3, rand).blok(-2, 5, -3, -2, 5, 3, rand).blok(2, 5, -3, 2, 5, 3, rand);
        v.zet(0, 6, 0, rand);
        // a little guh face on the front: two ears and eyes
        v.zet(-1, 4, 4, ROZE).zet(1, 4, 4, ROZE).zet(-1, 6, 3, ROZE).zet(1, 6, 3, ROZE);
        cabine = Mesh.bouwer().voxels(v, 0.5f, 0.5f, 0, 0.5f).klaar();
        Voxels t = vox();
        // the hanger (from the roof up to the cable) and the trolley with two wheels
        t.blok(0, 0, 0, 0, 3, 0, CU);
        t.blok(-1, 4, -2, 1, 4, 2, koper);
        t.ringX(0, 0, 5, -2, 0, 1.6, GOUD).ringX(0, 0, 5, 2, 0, 1.6, GOUD);
        trolley = Mesh.bouwer().voxels(t, 0.5f, 0.5f, 0, 0.5f).klaar();
    }

    @Override
    void bouw() {
        cabineSet = null;
        zorgCabine();
    }

    /** One cabin with its trolley, floor at the current origin, facing +z. */
    static void tekenCabine(Tekenaar t, boolean licht, float wiebel) {
        t.push().draaiX(wiebel);
        t.deel(cabine);
        t.push().zet(0, 1.65f, 0).deel(trolley).pop();
        t.pop();
        if (licht) {
            t.halo(0, 1.6f, 0, 1.6f, alfa(VADS, 0.35f));
        }
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        zorgCabine();
        float hoek0 = s.stil ? 0f : s.t * SNEL / R;
        double perron = Math.atan2(-MZ, -MX);   // the perron as seen from the ring's centre
        for (int i = 0; i < CABINES; i++) {
            double a = perron + (Math.PI * 2 * i / CABINES) + hoek0;
            float x = MX + R * (float) Math.cos(a), z = MZ + R * (float) Math.sin(a);
            // only the cabins on the near half when far away (cheap)
            if (!t.dichtbij(200) && Math.hypot(x - s.kijk.x, z - s.kijk.z) > 220) {
                continue;
            }
            float yaw = (float) Math.toDegrees(a);
            t.push().zet(x, MY - HANG, z).draaiY(-yaw);
            tekenCabine(t, !s.stil, s.stil ? 0 : (float) Math.sin(s.t * 1.3f + i) * 1.5f);
            t.pop();
        }
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        if (level.getRandom().nextFloat() < 0.1f) {
            float hoek0 = s.t * SNEL / R;
            double a = Math.atan2(-MZ, -MX) + hoek0 + Math.PI * 2 * level.getRandom().nextInt(CABINES) / CABINES;
            Vec3 w = s.wereld(MX + R * (float) Math.cos(a), MY + 0.1f, MZ + R * (float) Math.sin(a));
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, w.x, w.y, w.z, 0, 0, 0);
        }
    }
}
