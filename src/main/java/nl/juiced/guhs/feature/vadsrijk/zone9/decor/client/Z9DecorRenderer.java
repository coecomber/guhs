package nl.juiced.guhs.feature.vadsrijk.zone9.decor.client;

import java.util.List;

import javax.annotation.Nullable;

import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.client.Z9Vox;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9DecorBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9DecorBlok.Soort;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9DecorRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9DecorStand;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9Vorm;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;

/**
 * Draws what hangs on the four blocks of this slice, from the viewer's own stand: the wings of a decor (meshes, hinged behind the fixed plates),
 * the closing line on its board, the dog-ear ({@link Z9EzelsoorTekening}) and what is seen in the Spiegelwater. Not beyond 160 blocks (board: 48,
 * pool: 32), nothing outside the frustum. A decor is drawn from the middle of its circle ({@link Z9WereldPlekken#SPROOKJES}), so it does not
 * matter where exactly the builders put its block.
 */
public class Z9DecorRenderer implements BlockEntityRenderer<Z9DecorBlok.Anker, Z9DecorRenderer.State> {
    static final double ZICHT = 160, BORD = 48, POEL = 32;
    private static final int GOUD = 0xFFF0C23C, GOUD_RAND = 0xFF6B4408;
    private static final float TEKST = 0.0175f;
    private static final int BREED = 128;

    public static class State extends BlockEntityRenderState {
        Z9DecorBlok.Anker be;
        Soort soort;
        int nr;
        float pt, afstand;
        double tijd;
        final Vector3f kijk = new Vector3f();
        int licht;
        EntityRenderState dubbel;
        Vec3 dubbelOp = Vec3.ZERO;
        float dubbelYaw;
    }

    public Z9DecorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    // ---- culling --------------------------------------------------------------------------------------------------------------------
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRender(Z9DecorBlok.Anker be, Vec3 camera) {
        Soort s = be.soort();
        return s != null && Vec3.atCenterOf(s == Soort.DECOR ? midden(be) : be.getBlockPos())
                .closerThan(camera, s == Soort.SLOTBORD ? BORD : s == Soort.SPIEGEL ? POEL : ZICHT);
    }

    /** The middle of the tale's circle at walking height (the block itself, when it stands somewhere else entirely: building, tests). */
    private static BlockPos midden(Z9DecorBlok.Anker be) {
        int nr = be.nr();
        BlockPos p = be.getBlockPos();
        if (nr < 1) {
            return p;
        }
        Z9WereldPlekken.Sprookje s = Z9WereldPlekken.SPROOKJES.get(nr - 1);
        BlockPos m = new BlockPos(s.x(), s.y(), s.z());
        return p.closerThan(m, 96) ? m : p;
    }

    @Override
    public AABB getRenderBoundingBox(Z9DecorBlok.Anker be) {
        BlockPos p = be.getBlockPos();
        Soort s = be.soort();
        if (s == null) {
            return new AABB(p);
        }
        return switch (s) {
            case SLOTBORD -> new AABB(p).inflate(1, 1, 1);
            case SPIEGEL -> new AABB(p).inflate(7, 4, 7);
            case EZELSOOR -> new AABB(p).inflate(30, 46, 30);
            case DECOR -> doos(be);
        };
    }

    private static AABB doos(Z9DecorBlok.Anker be) {
        Vec3 m = Vec3.atLowerCornerOf(midden(be));
        Z9Vox v = Z9Vox.van(naam(be.nr()));
        AABB b = new AABB(m, m.add(1, 1, 1));
        if (v != null) {
            for (Z9Vox.Deel d : v.delen) {
                if (getoond(d.d, be.nr() - 1, 0)) {
                    double r = straal(d);
                    Vec3 h = m.add(d.d.px(), d.d.py(), d.d.pz());
                    b = b.minmax(new AABB(h, h).inflate(r));
                }
            }
        }
        return b;
    }

    private static final java.util.Map<Z9Vox.Deel, Float> STRAAL = new java.util.WeakHashMap<>();

    private static float straal(Z9Vox.Deel d) {
        return STRAAL.computeIfAbsent(d, q -> q.d.straal());
    }

    private static String naam(int nr) {
        return nr < 10 ? "decor_0" + nr : "decor_" + nr;
    }

    /** How far this part is open for the viewer (0..1). */
    private static float open(Z9Vorm.Deel d, int i, float pt) {
        Z9DecorStand s = Z9DecorClient.STAND;
        return switch (d.groep()) {
            case Z9Vorm.SLOT -> s.vleugel(i, d.wacht(), pt);
            case Z9Vorm.ALLE -> s.waaier(d.wacht(), pt);
            case Z9Vorm.VIERDE -> s.beschuit(pt);
            default -> 1;
        };
    }

    private static boolean getoond(Z9Vorm.Deel d, int i, float pt) {
        return d.groep() == Z9Vorm.WIJZER || d.groep() == Z9Vorm.VIERDE && open(d, i, pt) > 0 || d.groep() < Z9Vorm.VIERDE && (d.toon() || open(d, i, pt) > 0);
    }

    // ---- per frame ------------------------------------------------------------------------------------------------------------------
    @Override
    public void extractRenderState(Z9DecorBlok.Anker be, State s, float partialTick, Vec3 camera, @Nullable ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTick, camera, breaking);
        s.be = be;
        s.soort = be.soort();
        s.nr = be.nr();
        s.pt = partialTick;
        s.dubbel = null;
        Level level = be.getLevel();
        BlockPos p = be.getBlockPos();
        s.tijd = level == null ? 0 : (level.getGameTime() % 240000L) + (double) partialTick;
        s.kijk.set((float) (camera.x - p.getX()), (float) (camera.y - p.getY()), (float) (camera.z - p.getZ()));
        s.afstand = s.kijk.length();
        if (level == null || s.soort == null) {
            return;
        }
        s.licht = switch (s.soort) {
            case DECOR -> LevelRenderer.getLightCoords(level, midden(be).above(34));
            case EZELSOOR -> LevelRenderer.getLightCoords(level, p.above(8));
            default -> s.lightCoords;
        };
        if (s.soort == Soort.SPIEGEL) {
            dubbelganger(be, s, partialTick);
        }
    }

    /** You, upside down under the water, when you stand at (or over) the pool. */
    private static void dubbelganger(Z9DecorBlok.Anker be, State s, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || mc.player.isInWater()) {
            return;
        }
        Vec3 o = mc.player.getPosition(pt), d = o.subtract(Vec3.atLowerCornerOf(be.getBlockPos())).subtract(0.5, 0, 0.5);
        if (d.x * d.x + d.z * d.z > 8.5 * 8.5 || Math.abs(d.y) > 5) {
            return;
        }
        s.dubbel = mc.getEntityRenderDispatcher().extractEntity(mc.player, pt);
        s.dubbel.shadowPieces.clear();
        s.dubbel.nameTag = null;
        s.dubbelOp = new Vec3(d.x + 0.5, SPIEGELVLAK * 2 - d.y, d.z + 0.5);
        s.dubbelYaw = Mth.rotLerp(pt, mc.player.yBodyRotO, mc.player.yBodyRot);
    }

    /** The water in the pool, from the block one above it. */
    private static final float SPIEGELVLAK = -0.12f;

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (s.soort == null || s.be == null) {
            return;
        }
        switch (s.soort) {
            case DECOR -> decor(s, pose, collector);
            case SLOTBORD -> bord(s, pose, collector);
            case EZELSOOR -> Z9EzelsoorTekening.teken(s.be, s, pose, collector);
            case SPIEGEL -> spiegel(s, pose, collector, camera);
        }
    }

    private static float zacht(float t) {
        return t < 0.5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2;
    }

    private static void decor(State s, PoseStack pose, SubmitNodeCollector collector) {
        Z9Vox v = Z9Vox.van(naam(s.nr));
        if (v == null) {
            return;
        }
        BlockPos m = midden(s.be), p = s.be.getBlockPos();
        float mx = m.getX() - p.getX(), my = m.getY() - p.getY(), mz = m.getZ() - p.getZ();
        int i = s.nr - 1;
        Z9Vox.Vel vel = new Z9Vox.Vel(s.licht, s.afstand);
        for (Z9Vox.Deel d : v.delen) {
            if (!getoond(d.d, i, s.pt)) {
                continue;
            }
            float o = open(d.d, i, s.pt), hoek, schaal = 1;
            switch (d.d.groep()) {
                case Z9Vorm.WIJZER -> hoek = wijzer(d.d, i, s);
                case Z9Vorm.VIERDE -> {
                    hoek = 0;
                    schaal = o;
                }
                default -> {
                    hoek = d.d.dicht() + (d.d.open() - d.d.dicht()) * zacht(o);
                    if (o >= 1) {
                        // a breath of wind in the paper; just after opening it still shivers
                        float na = Z9DecorClient.STAND.sinds(i, s.pt) - d.d.wacht() - Z9DecorStand.VLEUGEL;
                        float tril = d.d.groep() == Z9Vorm.SLOT && na >= 0 && na < 60 ? 2.2f * (float) Math.exp(-na * 0.08) * Mth.sin(na * 0.9f) : 0;
                        hoek += 0.35f * Mth.sin((float) (s.tijd * 0.035 + d.d.px())) + tril - 0.4f;
                    }
                }
            }
            vel.deel(d, mx, my, mz, hoek, schaal, s.kijk);
        }
        vel.verstuur(pose, collector);
    }

    /** Five to twelve, always: now and then it tries one tick and falls back. While the closing line comes it makes it to twelve, for a moment. */
    private static float wijzer(Z9Vorm.Deel d, int i, State s) {
        float t = (float) (s.tijd % 100), h = d.dicht();
        if (t > 90) {
            h -= 3.5f * Mth.sin((t - 90) / 10 * Mth.PI);
        }
        float na = Z9DecorClient.STAND.sinds(i, s.pt);
        if (na >= 0 && na < 140) {
            h *= 1 - zacht(Math.clamp(na / 40, 0f, 1f)) + zacht(Math.clamp((na - 110) / 30, 0f, 1f));
        }
        return h;
    }

    // ---- the board ------------------------------------------------------------------------------------------------------------------
    private static final java.util.Map<Integer, List<FormattedCharSequence>> REGELS = new java.util.HashMap<>();
    private static final java.util.Map<Integer, String> TEKSTEN = new java.util.HashMap<>();

    private static List<FormattedCharSequence> regels(int i, Font font) {
        String t = Component.translatable(Z9DecorRegistry.K + "slot." + Z9Ids.SPROOKJES.get(i)).getString();
        if (!t.equals(TEKSTEN.get(i))) {
            TEKSTEN.put(i, t);
            REGELS.put(i, font.split(Component.literal(t), BREED));
        }
        return REGELS.get(i);
    }

    /** The first {@code n} letters of it. */
    private static FormattedCharSequence begin(FormattedCharSequence f, int n) {
        return sink -> {
            int[] k = {0};
            return f.accept((pos, style, c) -> k[0]++ >= n || sink.accept(pos, style, c));
        };
    }

    private static int lengte(FormattedCharSequence f) {
        int[] k = {0};
        f.accept((pos, style, c) -> {
            k[0]++;
            return true;
        });
        return k[0];
    }

    private static void bord(State s, PoseStack pose, SubmitNodeCollector collector) {
        int i = s.nr - 1, n = Z9DecorClient.STAND.letters(i, 999);
        if (n <= 0) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        List<FormattedCharSequence> r = regels(i, font);
        pose.pushPose();
        pose.translate(0.5f, 19f / 16f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(-s.be.getBlockState().getValue(Z9DecorBlok.FACING).toYRot()));
        pose.translate(0, 0, 0.5f / 16f + 0.012f);
        pose.scale(TEKST, -TEKST, TEKST);
        float y = -r.size() * 5f + 0.5f;
        for (FormattedCharSequence f : r) {
            int l = lengte(f);
            if (n > 0) {
                collector.submitText(pose, -font.width(f) / 2f, y, n >= l ? f : begin(f, n), false, Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, GOUD, 0, GOUD_RAND);
            }
            n -= l;
            y += 10;
        }
        pose.popPose();
    }

    // ---- the Spiegelwater -----------------------------------------------------------------------------------------------------------
    private static void spiegel(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Z9Vox v = Z9Vox.van("spiegel");
        if (v != null) {
            // "that is simply a swan; it swims along under us"
            double a = s.tijd * 0.012;
            float x = 0.5f + 3f * (float) Math.cos(a), z = 0.5f + 3f * (float) Math.sin(a);
            Z9Vox.Vel vel = new Z9Vox.Vel(s.licht, s.afstand);
            vel.los(v.delen.get(0), x, SPIEGELVLAK - 0.06f, z, (float) -Math.toDegrees(a), 180);
            vel.verstuur(pose, collector);
        }
        if (s.dubbel != null) {
            float y = (float) Math.toRadians(s.dubbelYaw);
            pose.pushPose();
            pose.translate(s.dubbelOp.x, s.dubbelOp.y, s.dubbelOp.z);
            // (half a turn round the way he looks: upside down, the mirror image of somebody who is the same left and right)
            pose.mulPose(new Quaternionf(new AxisAngle4f(Mth.PI, -Mth.sin(y), 0, Mth.cos(y))));
            Minecraft.getInstance().getEntityRenderDispatcher().submit(s.dubbel, camera, 0, 0, 0, pose, collector);
            pose.popPose();
        }
    }
}
