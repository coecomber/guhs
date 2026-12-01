package nl.juiced.guhs.feature.vadsrijk.zone9.decor.client;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.contra.client.Z9Vox;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9DecorBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9DecorStand;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9Vorm;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9Blokken;

/**
 * The folded corner of the right page (58 x 58, {@code vr_z9_ezelsoor} = its middle = the middle of the crease, which runs from the south-west
 * to the north-east). Folded: a sheet that lies north-west of the crease, three blocks above the page (room to crawl under it), bent up at the
 * crease. Open: the corner south-east of the crease is paper, flat on the ground. All heights come from the ground that is really there, so it
 * fits any page the builders make. The golden word and the page number are put on the ground, square by square, ONLY for a viewer with all
 * thirteen lines and an open dog-ear: {@link Z9DecorStand#woord} is 0 for everybody else and then their squares are not even made.
 */
final class Z9EzelsoorTekening {
    static final int MAAT = 58;
    private static final Identifier TEX = Guhs.id("textures/entity/vr_z9_ezelsoor.png");
    /** Half the crease = the depth of the triangle. */
    private static final float DIEP = MAAT / (float) Math.sqrt(2);
    private static final float W = (float) Math.sqrt(0.5);
    private static final int KOL = 20;
    private static final float[] RIJ = rijen();

    private static BlockPos plek;
    private static Z9DecorBlok.Anker van;
    private static long gemeten = Long.MIN_VALUE;
    /** [row][column] heights (from the block's y) of the sheet folded / open. */
    private static float[][] dicht, open;
    @Nullable
    private static Z9Vox.Cellen vel;
    @Nullable
    private static Z9Vox.Cellen[] woord;
    private static Object versie;

    private Z9EzelsoorTekening() {
    }

    private static float[] rijen() {
        java.util.List<Float> l = new java.util.ArrayList<>(java.util.List.of(0f, 0.25f, 0.7f, 1.3f, 2f, 2.8f, 3.6f));
        for (float d = 5.5f; d < DIEP - 1; d += 2f) {
            l.add(d);
        }
        l.add(DIEP);
        float[] r = new float[l.size()];
        for (int i = 0; i < r.length; i++) {
            r[i] = l.get(i);
        }
        return r;
    }

    @Nullable
    static Vec3 plek() {
        return plek == null ? null : Vec3.atCenterOf(plek);
    }

    static void vergeet() {
        plek = null;
        van = null;
        dicht = open = null;
        vel = null;
        woord = null;
        gemeten = Long.MIN_VALUE;
    }

    /** The height of the ground at (x, z): slabs count as half. */
    private static float grond(Level level, int x, int z, float anders) {
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return anders;
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        BlockPos p = new BlockPos(x, y - 1, z);
        BlockState s = level.getBlockState(p);
        VoxelShape v = s.getCollisionShape(level, p);
        return v.isEmpty() ? y : y - 1 + (float) v.max(net.minecraft.core.Direction.Axis.Y);
    }

    /** How high the folded sheet lies above the page, {@code d} from the crease. */
    static float lift(float d) {
        return d < 3.6f ? 5.1f * (float) Math.sqrt(Math.max(0, 1 - (1 - d / 3.6f) * (1 - d / 3.6f))) : 3.4f + 1.7f * (float) Math.exp(-(d - 3.6f) / 8);
    }

    private static float x(float d, float s) {
        return W * (s + d);
    }

    private static float z(float d, float s) {
        return W * (-s + d);
    }

    private static float s(int rij, int kol) {
        return (kol * 2f / KOL - 1) * (DIEP - RIJ[rij]);
    }

    /** Now and then: look at the ground again (chunks come in while you walk). */
    private static void meet(Z9DecorBlok.Anker be) {
        Level level = be.getLevel();
        if (level == null) {
            return;
        }
        long t = level.getGameTime();
        if (be == van && dicht != null && t - gemeten < 200 && t >= gemeten && versie == Z9Vox.versie()) {
            return;
        }
        van = be;
        plek = be.getBlockPos();
        gemeten = t;
        versie = Z9Vox.versie();
        vel = null;
        woord = null;
        dicht = new float[RIJ.length][KOL + 1];
        open = new float[RIJ.length][KOL + 1];
        for (int r = 0; r < RIJ.length; r++) {
            for (int k = 0; k <= KOL; k++) {
                float s = s(r, k), d = Math.min(RIJ[r], DIEP - 0.8f);
                dicht[r][k] = bij(level, x(-d, s), z(-d, s));
                open[r][k] = bij(level, x(d, s), z(d, s));
            }
        }
        // paper does not follow every half step
        glad(dicht);
        glad(open);
        for (int r = 0; r < RIJ.length; r++) {
            for (int k = 0; k <= KOL; k++) {
                float naad = (dicht[0][k] + open[0][k]) / 2;
                dicht[r][k] = r == 0 ? naad : dicht[r][k] + lift(RIJ[r]);
                open[r][k] = (r == 0 ? naad : open[r][k]) + 0.06f;
            }
        }
    }

    /** The ground at (x, z) from the middle of the square, never past its rim (there the page ends in a cliff). */
    private static float bij(Level level, float x, float z) {
        return grond(level, Mth.floor(plek.getX() + Math.clamp(x, -28.5f, 28.5f)), Mth.floor(plek.getZ() + Math.clamp(z, -28.5f, 28.5f)), plek.getY()) - plek.getY();
    }

    private static void glad(float[][] h) {
        for (int keer = 0; keer < 2; keer++) {
            float[][] n = new float[h.length][h[0].length];
            for (int r = 0; r < h.length; r++) {
                for (int k = 0; k < h[0].length; k++) {
                    float som = 0;
                    int aantal = 0;
                    for (int a = Math.max(0, r - 1); a <= Math.min(h.length - 1, r + 1); a++) {
                        for (int b = Math.max(0, k - 1); b <= Math.min(h[0].length - 1, k + 1); b++) {
                            som += h[a][b];
                            aantal++;
                        }
                    }
                    n[r][k] = som / aantal;
                }
            }
            for (int r = 0; r < h.length; r++) {
                h[r] = n[r];
            }
        }
    }

    static void teken(Z9DecorBlok.Anker be, Z9DecorRenderer.State st, PoseStack pose, SubmitNodeCollector collector) {
        meet(be);
        if (dicht == null) {
            return;
        }
        float t = Z9DecorClient.STAND.ezelsoor(st.pt), wo = Z9DecorClient.STAND.woord(st.pt);
        if (t < 1) {
            float u = t < 0.5f ? 2 * t * t : 1 - (float) Math.pow(-2 * t + 2, 2) / 2;
            float[][] c = dicht, o = open;
            int licht = st.licht;
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEX), (p, vc) -> blad(p, vc, c, o, u, licht));
            return;
        }
        Z9Vox.Vel v = new Z9Vox.Vel(st.licht, st.afstand);
        Level level = be.getLevel();
        if (vel == null && level != null) {
            vel = new Z9Vox.Cellen();
            BlockState papier = Z9Blokken.PAPIER.get().defaultBlockState();
            for (int a = 0; a < MAAT; a++) {
                for (int b = MAAT - a; b < MAAT; b++) {
                    vel.cel(a, hoogte(level, a, b) + 0.02f, b, papier, 0);
                }
            }
        }
        v.cellen(vel, -29, 0, -29);
        if (wo > 0) {
            letters(level);
            for (int k = 0; woord != null && k < woord.length; k++) {
                if (wo >= (k + 1) / (float) woord.length) {
                    v.cellen(woord[k], -29, 0, -29);
                }
            }
        }
        v.verstuur(pose, collector);
    }

    /** The ground at (a, b) of the square, from the block's y. */
    private static float hoogte(Level level, int a, int b) {
        return grond(level, plek.getX() - 29 + a, plek.getZ() - 29 + b, plek.getY()) - plek.getY();
    }

    /** The word in strips of four columns (it appears from left to right), the page number last. Only called with {@code woord() > 0}. */
    private static void letters(@Nullable Level level) {
        if (woord != null || level == null) {
            return;
        }
        Z9Vorm vorm;
        try {
            vorm = new Z9Vorm("ezelsoor");
        } catch (java.io.IOException e) {
            woord = new Z9Vox.Cellen[0];
            return;
        }
        java.util.TreeMap<Integer, Z9Vox.Cellen> stroken = new java.util.TreeMap<>();
        for (Z9Vorm.Deel d : vorm.delen) {
            boolean nummer = d.naam().equals("nummer");
            for (int i = 0; i < d.vox().length; i += 4) {
                int a = d.vox()[i], b = d.vox()[i + 2];
                BlockState s = Z9Vorm.staat(vorm.palet.get(d.vox()[i + 3]));
                stroken.computeIfAbsent(nummer ? 99 : a / 4, q -> new Z9Vox.Cellen()).cel(a, hoogte(level, a, b) + 0.045f, b, s, s.is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK) ? 9 : 0);
            }
        }
        woord = stroken.values().toArray(new Z9Vox.Cellen[0]);
    }

    /** The sheet, {@code t} 0 folded .. 1 open: every point swings round the crease, its height goes from the one ground to the other. */
    private static void blad(PoseStack.Pose p, VertexConsumer vc, float[][] dicht, float[][] open, float t, int licht) {
        float fi = Mth.PI * (1 - t), co = Mth.cos(fi), si = Mth.sin(fi);
        int nr = RIJ.length;
        float[][][] v = new float[nr][KOL + 1][3];
        for (int r = 0; r < nr; r++) {
            for (int k = 0; k <= KOL; k++) {
                float s = s(r, k), d = RIJ[r];
                v[r][k][0] = x(d * co, s);
                v[r][k][1] = Mth.lerp(t, dicht[r][k], open[r][k]) + d * si;
                v[r][k][2] = z(d * co, s);
            }
        }
        Vector3f a = new Vector3f(), b = new Vector3f();
        for (int r = 0; r + 1 < nr; r++) {
            for (int k = 0; k < KOL; k++) {
                float[] q0 = v[r][k], q1 = v[r + 1][k], q2 = v[r + 1][k + 1], q3 = v[r][k + 1];
                a.set(q2[0] - q0[0], q2[1] - q0[1], q2[2] - q0[2]);
                b.set(q3[0] - q1[0], q3[1] - q1[1], q3[2] - q1[2]);
                a.cross(b);
                if (a.lengthSquared() < 1e-9f) {
                    continue;
                }
                a.normalize();
                punt(p, vc, q0, 0, 0, a, 1, licht);
                punt(p, vc, q1, 0, 1, a, 1, licht);
                punt(p, vc, q2, 1, 1, a, 1, licht);
                punt(p, vc, q3, 1, 0, a, 1, licht);
                punt(p, vc, q3, 1, 0, a, -1, licht);
                punt(p, vc, q2, 1, 1, a, -1, licht);
                punt(p, vc, q1, 0, 1, a, -1, licht);
                punt(p, vc, q0, 0, 0, a, -1, licht);
            }
        }
    }

    private static void punt(PoseStack.Pose p, VertexConsumer vc, float[] q, float u, float v, Vector3f n, int kant, int licht) {
        vc.addVertex(p, q[0], q[1], q[2]).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(p, n.x * kant, n.y * kant, n.z * kant);
    }
}
