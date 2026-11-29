package nl.juiced.guhs.feature.vadsrijk.piep.sfeer.client;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.client.SkyDraw;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepGebied;
import nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepSfeer;
import nl.juiced.guhs.world.GuhTime;

/**
 * Het Piep Paradijs, what you see in the air (client only): the rainbow over the Sluierval, always there but clearer or fainter with the
 * time of day and the weather ({@link PiepSfeer#regenboog}), and a few petals and sparkles round the player.
 * <p>FPS: the arc is one static buffer ({@value #STUKKEN} x 7 coloured quads, made once) and one draw call, only while the camera is within
 * {@value #ZICHT} blocks; its strength is the colour modulator. At most ~1 particle per 2 ticks. Nothing at all outside the Vadsrijk.
 */
public final class PiepSfeerClient {
    static final int STUKKEN = 48, ZICHT = 380;
    /** The arc: its radius to the middle of the band, the band's width, and how deep its feet sink under the spot. */
    static final float STRAAL = 48f, BREED = 7.5f, ZAK = 6f;
    /** From the inside out (violet inside, red outside); the edges fade to nothing. */
    private static final int[] KLEUREN = {0xB98CFF, 0x8E9CFF, 0x7CCBFF, 0x86EBA6, 0xFFF08C, 0xFFC07C, 0xFF8FA0, 0xFF8FD0};
    private static final float[] DEKKING = {0f, 0.75f, 0.95f, 1f, 1f, 1f, 0.85f, 0f};
    private static final RandomSource R = RandomSource.create();

    @Nullable
    private static GpuBuffer boog;
    private static int indices;
    @Nullable
    private static ClientLevel vorig;
    private static float kracht, doel, regenLaatst;
    private static int naRegen, klok;
    private static boolean binnen;
    /** Dev: a fixed strength (-1 = auto). */
    private static float vast = -1;

    private PiepSfeerClient() {
    }

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tik());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent.AfterTranslucentBlocks e) -> teken(e));
    }

    /** The rainbow's strength now (0..1). */
    public static float kracht() {
        return kracht;
    }

    private static void tik() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        LocalPlayer p = mc.player;
        if (l != vorig) {
            vorig = l;
            kracht = doel = regenLaatst = 0;
            naRegen = 0;
            binnen = false;
        }
        if (l == null || p == null || mc.isPaused()) {
            return;
        }
        klok++;
        if (klok % 20 == 0) {
            boolean inRijk = Vadsrijk.in(l);
            binnen = inRijk && PiepGebied.in(p.getX(), p.getY(), p.getZ());
            if (inRijk) {
                float regen = l.getRainLevel(1f);
                if (regen < regenLaatst && regenLaatst > 0.2f) {
                    naRegen = PiepSfeer.NAGLANS;   // (a shower that is ending)
                } else if (naRegen > 0) {
                    naRegen -= 20;
                }
                regenLaatst = regen;
                doel = vast >= 0 ? vast
                        : PiepSfeer.regenboog(GuhTime.timeOfDay(l), regen, l.getThunderLevel(1f), Math.max(0, naRegen) / (float) PiepSfeer.NAGLANS);
            } else {
                doel = 0;
            }
        }
        kracht += (doel - kracht) * 0.04f;
        if (binnen) {
            deeltjes(l, p);
        }
    }

    // ---- petals and sparkles -----------------------------------------------------------------------------------------------------------

    private static void deeltjes(ClientLevel l, LocalPlayer p) {
        long t = GuhTime.timeOfDay(l);
        boolean nacht = t > 12800 && t < 23200;
        if (klok % 4 == 0) {   // a petal drifting down, only under the open sky
            double x = p.getX() + R.nextGaussian() * 11, z = p.getZ() + R.nextGaussian() * 11, y = p.getY() + 4 + R.nextDouble() * 7;
            if (l.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) <= y) {
                l.addParticle(ParticleTypes.CHERRY_LEAVES, x, y, z, 0, 0, 0);
            }
        }
        if (klok % (nacht ? 5 : 16) == 0) {   // a sparkle: rare by day, fairy light at night
            double x = p.getX() + R.nextGaussian() * 10, z = p.getZ() + R.nextGaussian() * 10;
            int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            if (Math.abs(top - p.getY()) < 8) {
                double y = top + 0.4 + R.nextDouble() * 2.4;
                if (nacht) {
                    l.addParticle(R.nextInt(3) == 0 ? ParticleTypes.END_ROD : ParticleTypes.FIREFLY, x, y, z, 0, 0.004, 0);
                } else {
                    l.addParticle(ParticleTypes.WAX_OFF, x, y, z, 0, 0.01, 0);
                }
            }
        }
        if (klok % 3 == 0 && kracht > 0.15f) {   // coloured glints in the spray where the rainbow stands
            BlockPos b = PiepGebied.plek("pp_anker_regenboog");
            if (b != null && p.distanceToSqr(Vec3.atCenterOf(b)) < 56 * 56) {
                int k = KLEUREN[1 + R.nextInt(6)];
                l.addParticle(new DustParticleOptions(k, 0.9f), b.getX() + R.nextGaussian() * 7, b.getY() + 1 + R.nextDouble() * 9, b.getZ() + R.nextGaussian() * 4,
                        0, 0.01, 0);
            }
        }
    }

    // ---- the rainbow -------------------------------------------------------------------------------------------------------------------

    private static void teken(RenderLevelStageEvent.AfterTranslucentBlocks e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || kracht < 0.01f || !Vadsrijk.in(mc.level)) {
            return;
        }
        Vec3 cam = e.getLevelRenderState().cameraRenderState.pos;
        double dx = cam.x - PiepGebied.MX, dz = cam.z - PiepGebied.MZ;
        if (dx * dx + dz * dz > 700.0 * 700) {
            return;
        }
        BlockPos b = PiepGebied.plek("pp_anker_regenboog");
        if (b == null) {
            return;
        }
        double vx = b.getX() + 0.5 - cam.x, vy = b.getY() - ZAK - cam.y, vz = b.getZ() + 0.5 - cam.z;
        double d = Math.sqrt(vx * vx + vz * vz);
        if (d > ZICHT) {
            return;
        }
        float ver = Mth.clamp((float) ((ZICHT - d) / 80), 0f, 1f);
        float bij = Mth.clamp((float) ((Math.abs(vz) + Math.max(0, Math.abs(vx) - STRAAL - 4) - 3) / 22), 0.15f, 1f);   // (never a wall in your face)
        if (boog == null) {
            maak();
        }
        Matrix4f mv = new Matrix4f(e.getModelViewMatrix()).mul(e.getPoseStack().last().pose()).translate((float) vx, (float) vy, (float) vz);
        SkyDraw.draw("Piep Paradijs rainbow", RenderPipelines.DEBUG_QUADS, boog, VertexFormat.Mode.QUADS, indices, null,
                SkyDraw.white(Math.min(1f, kracht) * 0.46f * ver * bij), mv);
    }

    /** The arc round (0, 0, 0) in the x/y plane (you look at it from the lake, to the north), its feet fading into the spray. */
    private static void maak() {
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int s = 0; s < STUKKEN; s++) {
            double a0 = Math.PI * s / STUKKEN, a1 = Math.PI * (s + 1) / STUKKEN;
            for (int k = 0; k + 1 < KLEUREN.length; k++) {
                punt(bb, a0, k);
                punt(bb, a1, k);
                punt(bb, a1, k + 1);
                punt(bb, a0, k + 1);
            }
        }
        MeshData mesh = bb.buildOrThrow();
        indices = mesh.drawState().indexCount();
        boog = SkyDraw.upload("Piep Paradijs rainbow", mesh);
    }

    private static void punt(BufferBuilder bb, double a, int k) {
        float r = STRAAL - BREED / 2 + BREED * k / (KLEUREN.length - 1);
        float voet = Mth.clamp((float) (Math.sin(a) / 0.30), 0f, 1f);
        int c = KLEUREN[k];
        bb.addVertex((float) Math.cos(a) * r, (float) Math.sin(a) * r, 0f).setColor(ARGB.color(Math.round(255 * DEKKING[k] * voet), c >> 16 & 255, c >> 8 & 255, c & 255));
    }

    // ---- dev -----------------------------------------------------------------------------------------------------------------------------

    /** From the geluid packet "piep": info | regenboog:auto|uit|0-100. */
    public static void dev(String wat) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (wat.startsWith("regenboog:")) {
            String s = wat.substring(10);
            try {
                vast = s.equals("auto") ? -1 : s.equals("uit") ? 0 : Mth.clamp(Integer.parseInt(s), 0, 100) / 100f;
            } catch (NumberFormatException ex) {
                vast = -1;
            }
        }
        mc.player.sendSystemMessage(Component.literal("Regenboog: " + (vast >= 0 ? "vast op " + Math.round(vast * 100) + "%" : "auto, nu " + Math.round(doel * 100) + "%")
                + "  |  naglans " + Math.max(0, naRegen) / 20 + " s  |  plek " + PiepGebied.plek("pp_anker_regenboog")
                + (PiepGebied.wereldPlek("pp_muisjesplein") == null ? "  |  (PpPlekken niet gevonden: plekken uit de indeling)" : "")).withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
