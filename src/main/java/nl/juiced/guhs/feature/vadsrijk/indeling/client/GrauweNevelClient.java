package nl.juiced.guhs.feature.vadsrijk.indeling.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.client.SkyDraw;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VastelandVorm;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.world.GuhTime;
import org.joml.Matrix4f;

/**
 * Ronde 19, the client side of {@link GrauweNevel}: a dense grey mist wall along the edge of the playable mainland (the land
 * behind it stays vaguely visible), a few drifting wisps near it, and grey fog that thickens when you come close.
 * <p>FPS: the edge is found per 64-block cell with marching squares over {@link GrauweNevel#diepteZicht} (a 17x17 grid, only for cells
 * near the edge, cached, at most {@value #CELLEN_PER_TIK} new cells per tick); the wall is ~4 translucent layers of quads over
 * the edge pieces within {@value #ZICHT} blocks, one draw call; the wisps are at most 2 particles per 2 ticks.
 */
public final class GrauweNevelClient {
    private GrauweNevelClient() {
    }

    static final int CEL = 64, STAP = 4, N = CEL / STAP;
    static final int ZICHT = 176;
    static final int CELLEN_PER_TIK = 6;
    static final int LAGEN = 4;
    /** Fog: from this many blocks inside the edge it starts to thicken. */
    static final float AANLOOP = 40f;

    /** Edge pieces per cell: {x0, z0, x1, z1, nx, nz}* (n = outward, into the nevel). Empty array = no edge. */
    private static final Map<Long, float[]> CACHE = new HashMap<>();
    /** The pieces near the camera (refreshed every 10 ticks). */
    private static float[] zicht = new float[0];
    private static int zichtN;
    private static float kracht, doel;
    private static ClientLevel vorig;
    private static final RandomSource RND = RandomSource.create();

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tik());
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> mist(e));
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> kleur(e));
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent.AfterTranslucentBlocks e) -> teken(e));
    }

    private static boolean actief(Minecraft mc) {
        return mc.level != null && mc.player != null && GrauweNevel.aan && Vadsrijk.in(mc.level);
    }

    // ------------------------------------------------------------------------------------------------ the edge
    private static long sleutel(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
    }

    /** Marching squares over one 64-block cell (world x0/z0 = its corner). */
    static float[] cel(int cx, int cz) {
        int x0 = cx * CEL, z0 = cz * CEL;
        if (!VastelandVorm.inGebied(x0 + CEL / 2.0, z0 + CEL / 2.0) && !VastelandVorm.inGebied(x0, z0) && !VastelandVorm.inGebied(x0 + CEL, z0 + CEL)) {
            return new float[0];
        }
        double mid = GrauweNevel.diepteZicht(x0 + CEL / 2.0, z0 + CEL / 2.0);
        if (Math.abs(mid) > CEL * 0.75 + 12) {
            return new float[0];   // (diepte changes at most ~1 per block: no edge in this cell)
        }
        double[][] d = new double[N + 1][N + 1];
        for (int i = 0; i <= N; i++) {
            for (int j = 0; j <= N; j++) {
                d[i][j] = GrauweNevel.diepteZicht(x0 + i * STAP, z0 + j * STAP);
            }
        }
        List<float[]> stukken = new ArrayList<>();
        double[] px = new double[4], pz = new double[4];
        for (int i = 0; i < N; i++) {
            for (int j = 0; j < N; j++) {
                double a = d[i][j], b = d[i + 1][j], c = d[i + 1][j + 1], e = d[i][j + 1];
                int n = 0;
                double xa = x0 + i * STAP, za = z0 + j * STAP;
                // edges: a-b (z = za), b-c (x = xa + STAP), e-c (z = za + STAP), a-e (x = xa)
                if ((a < 0) != (b < 0)) {
                    px[n] = xa + STAP * a / (a - b);
                    pz[n++] = za;
                }
                if ((b < 0) != (c < 0)) {
                    px[n] = xa + STAP;
                    pz[n++] = za + STAP * b / (b - c);
                }
                if ((e < 0) != (c < 0)) {
                    px[n] = xa + STAP * e / (e - c);
                    pz[n++] = za + STAP;
                }
                if ((a < 0) != (e < 0)) {
                    px[n] = xa;
                    pz[n++] = za + STAP * a / (a - e);
                }
                for (int k = 0; k + 1 < n; k += 2) {
                    double mx = (px[k] + px[k + 1]) / 2, mz = (pz[k] + pz[k + 1]) / 2;
                    // only where the nevel is the real border: on the land / its swimming margin, not in the ring's rock
                    if (!VastelandVorm.vrij(mx, mz) || VastelandVorm.inRing(mx, -64, mz)) {
                        continue;
                    }
                    double gx = ((b - a) + (c - e)) / 2, gz = ((e - a) + (c - b)) / 2, l = Math.hypot(gx, gz);
                    if (l < 1e-6) {
                        continue;
                    }
                    stukken.add(new float[] {(float) px[k], (float) pz[k], (float) px[k + 1], (float) pz[k + 1], (float) (-gx / l), (float) (-gz / l)});
                }
            }
        }
        float[] uit = new float[stukken.size() * 6];
        for (int i = 0; i < stukken.size(); i++) {
            System.arraycopy(stukken.get(i), 0, uit, i * 6, 6);
        }
        return uit;
    }

    private static void tik() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != vorig) {
            vorig = mc.level;
            CACHE.clear();
            zichtN = 0;
            kracht = doel = 0;
        }
        if (!actief(mc) || mc.isPaused()) {
            doel = 0;
            kracht *= 0.9f;
            return;
        }
        Vec3 c = mc.gameRenderer.getMainCamera().position();
        double x = c.x, z = c.z;
        boolean vasteland = VastelandVorm.inGebied(x, z);
        // the fog at the camera
        if (vasteland && VastelandVorm.vrij(x, z)) {
            double d = GrauweNevel.diepteZicht(x, z);
            doel = d >= AANLOOP ? 0f : d >= 0 ? 0.55f * glad((float) (1 - d / AANLOOP)) : 0.55f + 0.45f * Mth.clamp((float) (-d / 16), 0f, 1f);
        } else {
            doel = 0f;
        }
        kracht += (doel - kracht) * 0.08f;
        if (!vasteland && kracht < 0.01f) {
            zichtN = 0;
            return;
        }
        long t = mc.level.getGameTime();
        if (t % 10 == 0) {
            verzamel(x, z);
        }
        if (t % 2 == 0 && zichtN > 0) {
            wisps(mc, c);
        }
    }

    private static float glad(float t) {
        return t * t * (3 - 2 * t);
    }

    /** Collect the edge pieces within {@link #ZICHT} of the camera (computing at most a few new cells). */
    private static void verzamel(double x, double z) {
        if (CACHE.size() > 600) {
            CACHE.clear();
        }
        int r = ZICHT / CEL + 1, ccx = Math.floorDiv((int) x, CEL), ccz = Math.floorDiv((int) z, CEL);
        int nieuw = 0;
        List<float[]> lijst = new ArrayList<>();
        int totaal = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                long k = sleutel(ccx + dx, ccz + dz);
                float[] s = CACHE.get(k);
                if (s == null) {
                    if (nieuw >= CELLEN_PER_TIK) {
                        continue;
                    }
                    s = cel(ccx + dx, ccz + dz);
                    CACHE.put(k, s);
                    nieuw++;
                }
                if (s.length > 0) {
                    lijst.add(s);
                    totaal += s.length;
                }
            }
        }
        float[] uit = zicht.length >= totaal ? zicht : new float[totaal];
        int n = 0;
        double z2 = (double) ZICHT * ZICHT;
        for (float[] s : lijst) {
            for (int i = 0; i < s.length; i += 6) {
                double mx = (s[i] + s[i + 2]) / 2 - x, mz = (s[i + 1] + s[i + 3]) / 2 - z;
                if (mx * mx + mz * mz <= z2) {
                    System.arraycopy(s, i, uit, n, 6);
                    n += 6;
                }
            }
        }
        zicht = uit;
        zichtN = n / 6;
    }

    /** A few slow grey wisps on the edge near the camera. */
    private static void wisps(Minecraft mc, Vec3 c) {
        for (int k = 0; k < 2; k++) {
            int i = RND.nextInt(zichtN) * 6;
            float mx = (zicht[i] + zicht[i + 2]) / 2, mz = (zicht[i + 1] + zicht[i + 3]) / 2;
            double dx = mx - c.x, dz = mz - c.z;
            if (dx * dx + dz * dz > 48 * 48) {
                continue;
            }
            double uit = RND.nextDouble() * 8 - 1;
            double px = mx + zicht[i + 4] * uit + RND.nextGaussian() * 1.5, pz = mz + zicht[i + 5] * uit + RND.nextGaussian() * 1.5;
            double py = c.y - 2 + RND.nextDouble() * 10;
            mc.level.addParticle(RND.nextInt(3) == 0 ? ParticleTypes.CLOUD : ParticleTypes.WHITE_SMOKE, px, py, pz,
                    zicht[i + 4] * -0.01, 0.004, zicht[i + 5] * -0.01);
        }
    }

    // ------------------------------------------------------------------------------------------------ fog
    private static float daglicht(ClientLevel l) {
        float a = GuhTime.celestialAngle(l);
        return Mth.clamp(Mth.cos(a * Mth.TWO_PI) * 2f + 0.5f, 0.18f, 1f);
    }

    private static void mist(ViewportEvent.RenderFog e) {
        Minecraft mc = Minecraft.getInstance();
        if (kracht <= 0.005f || e.getType() != FogType.ATMOSPHERIC || !actief(mc)) {
            return;
        }
        float f = Mth.lerp(kracht, 1f, 0.12f);
        e.setFarPlaneDistance(e.getFarPlaneDistance() * f);
        e.setNearPlaneDistance(e.getNearPlaneDistance() * f * 0.6f);
    }

    private static void kleur(ViewportEvent.ComputeFogColor e) {
        Minecraft mc = Minecraft.getInstance();
        if (kracht <= 0.005f || !actief(mc)
                || e.getCamera().getFluidInCamera() != FogType.ATMOSPHERIC && e.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        float m = Math.min(1f, kracht * 1.2f), d = daglicht(mc.level);
        e.setRed(Mth.lerp(m, e.getRed(), 0.62f * d));
        e.setGreen(Mth.lerp(m, e.getGreen(), 0.63f * d));
        e.setBlue(Mth.lerp(m, e.getBlue(), 0.67f * d));
    }

    // ------------------------------------------------------------------------------------------------ the wall
    /** The mist's alpha at a wall vertex: fades out right at the camera and far away, and billows slowly. */
    private static float alpha(double wx, double wz, int laag, Vec3 cam, float tijd) {
        double dx = wx - cam.x, dz = wz - cam.z, d = Math.sqrt(dx * dx + dz * dz);
        float bij = Mth.clamp((float) ((d - 2) / 10), 0f, 1f);
        float ver = Mth.clamp((float) ((ZICHT - d) / 50), 0f, 1f);
        double golf = Math.sin(wx * 0.045 + wz * 0.031 + tijd * 0.013 + laag * 1.7) * 0.5 + Math.sin(wx * 0.11 - wz * 0.083 - tijd * 0.021 + laag) * 0.5;
        return 0.21f * bij * ver * (float) (0.72 + 0.28 * golf);
    }

    private static void teken(RenderLevelStageEvent.AfterTranslucentBlocks e) {
        Minecraft mc = Minecraft.getInstance();
        if (zichtN == 0 || !actief(mc)) {
            return;
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.position();
        float tijd = mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float dag = daglicht(mc.level);
        float r = 0.64f * dag, g = 0.65f * dag, b = 0.69f * dag;
        float yb = (float) (Math.min(cam.y - 56, 40) - cam.y), ym = 26f, yt = 120f;
        Matrix4f mv = new Matrix4f(e.getModelViewMatrix()).mul(e.getPoseStack().last().pose());
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int leeg = ARGB.colorFromFloat(0f, r, g, b);
        for (int s = 0; s < zichtN; s++) {
            int i = s * 6;
            float nx = zicht[i + 4], nz = zicht[i + 5];
            for (int laag = 0; laag < LAGEN; laag++) {
                float o = 1.5f + laag * 5.5f;
                double ax = zicht[i] + nx * o, az = zicht[i + 1] + nz * o, bx = zicht[i + 2] + nx * o, bz = zicht[i + 3] + nz * o;
                float a0 = alpha(ax, az, laag, cam, tijd), a1 = alpha(bx, bz, laag, cam, tijd);
                if (a0 <= 0.003f && a1 <= 0.003f) {
                    continue;
                }
                int c0 = ARGB.colorFromFloat(a0, r, g, b), c1 = ARGB.colorFromFloat(a1, r, g, b);
                float x0 = (float) (ax - cam.x), z0 = (float) (az - cam.z), x1 = (float) (bx - cam.x), z1 = (float) (bz - cam.z);
                bb.addVertex(x0, yb, z0).setColor(c0);
                bb.addVertex(x1, yb, z1).setColor(c1);
                bb.addVertex(x1, ym, z1).setColor(c1);
                bb.addVertex(x0, ym, z0).setColor(c0);
                bb.addVertex(x0, ym, z0).setColor(c0);
                bb.addVertex(x1, ym, z1).setColor(c1);
                bb.addVertex(x1, yt, z1).setColor(leeg);
                bb.addVertex(x0, yt, z0).setColor(leeg);
            }
        }
        MeshData mesh = bb.build();
        if (mesh != null) {
            SkyDraw.drawNow("Grauwe nevel", RenderPipelines.DEBUG_QUADS, mesh, null, SkyDraw.white(1f), mv);
        }
    }
}
