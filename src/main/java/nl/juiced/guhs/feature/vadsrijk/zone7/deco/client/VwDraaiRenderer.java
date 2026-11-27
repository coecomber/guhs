package nl.juiced.guhs.feature.vadsrijk.zone7.deco.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone7.deco.VwAnim;
import nl.juiced.guhs.feature.vadsrijk.zone7.deco.VwBlok;
import nl.juiced.guhs.feature.vadsrijk.zone7.deco.VwDefs;
import nl.juiced.guhs.feature.vadsrijk.zone7.deco.VwDraaiBlok;
import nl.juiced.guhs.world.GuhTime;

/**
 * Draws the moving parts of the Vadswatt deco blocks ({@link VwDraaiBlok}): standalone block models
 * (models/block/vadswatt/*, {@link VwDefs#DELEN}) turned per frame from the game time ({@link VwAnim}), so it is all
 * client-side and costs a few model submits per block. In stilte ({@link VwBlok#AAN} false) everything stands still and
 * nothing glows.
 */
public class VwDraaiRenderer implements BlockEntityRenderer<VwDraaiBlok.Leeg, VwDraaiRenderer.State> {
    private static final Map<String, StandaloneModelKey<BlockStateModelPart>> DELEN = new HashMap<>();

    static {
        for (String n : VwDefs.DELEN) {
            DELEN.put(n, new StandaloneModelKey<>(() -> "guhs:block/vadswatt/" + n));
        }
    }

    public static class State extends BlockEntityRenderState {
        String id = "";
        BlockState bs;
        BlockPos pos = BlockPos.ZERO;
        double t;
        long dag;
        boolean regen;
        int licht;
    }

    public VwDraaiRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        for (Map.Entry<String, StandaloneModelKey<BlockStateModelPart>> e : DELEN.entrySet()) {
            event.register(e.getValue(), SimpleUnbakedStandaloneModel.simpleModelWrapper(Guhs.id("block/vadswatt/" + e.getKey())));
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(VwDraaiBlok.Leeg be, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        BlockState bs = be.getBlockState();
        state.bs = bs;
        state.id = bs.getBlock() instanceof VwBlok b ? b.def.id() : "";
        state.pos = be.getBlockPos();
        Level level = be.getLevel();
        state.t = level == null ? 0 : (level.getGameTime() % 2_400_000L) + partialTick;
        state.dag = level == null ? 6000 : GuhTime.timeOfDay(level);
        state.regen = level != null && level.getRainLevel(partialTick) > 0.2f;
        state.licht = state.lightCoords;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector c, CameraRenderState camera) {
        if (s.bs == null || s.id.isEmpty()) {
            return;
        }
        boolean aan = VwBlok.aan(s.bs);
        double t = aan ? s.t : 0;
        float fase = VwAnim.fase(s.pos);
        pose.pushPose();
        // the block's facing (models are authored facing north), around the block centre
        if (s.bs.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(-yRot(s.bs.getValue(BlockStateProperties.HORIZONTAL_FACING))));
            pose.translate(-0.5, -0.5, -0.5);
        }
        switch (s.id) {
            case "vw_dakventilator" -> draai(pose, c, s, "vw_dakventilator_schoepen", 8, 11, 8, Axis.YP, (float) (t * 14 + fase * 57));
            case "vw_dakwindroos" -> {
                float a = (float) (t * 7 + 120 * Math.sin(t * 0.01 + fase));
                for (int k = 0; k < 3; k++) {
                    draai(pose, c, s, "vw_dakwindroos_blad", 8, 9, 3, Axis.ZP, a + k * 120);
                }
            }
            case "vw_propellerbloem" -> {
                float a = (float) (t * 9 + fase * 57);
                for (int k = 0; k < 3; k++) {
                    draai(pose, c, s, "vw_propellerbloem_blad_a", 8, 11, 4.7, Axis.ZP, a + k * 120);
                    draai(pose, c, s, "vw_propellerbloem_blad_b", 8, 11, 4.7, Axis.ZP, a + k * 120 + 60);
                }
            }
            case "vw_schoorsteenkap" -> draai(pose, c, s, "vw_schoorsteenkap_kap", 8, 8, 8, Axis.YP, (float) (t * 5 + fase * 57));
            case "vw_windwijzer" -> draai(pose, c, s, "vw_windwijzer_vaan", 8, 8, 8, Axis.YP, aan ? VwAnim.windHoek(s.t, s.pos) : 0);
            case "vw_regenpijpturbine" -> draai(pose, c, s, "vw_regenpijpturbine_rotor", 8, 8, 8, Axis.YP, (float) (t * (s.regen ? 24 : 3) + fase * 57));
            case "vw_regenton" -> draai(pose, c, s, "vw_regenton_rad", 8, 8, 0, Axis.ZP, (float) (-t * 3 - fase * 57));
            case "vw_waslijnkatrol" -> draai(pose, c, s, "vw_waslijnkatrol_wiel", 8, 8, 9, Axis.ZP, (float) (t * 2.5 + fase * 57));
            case "vw_automaatvogeltje" -> vogel(pose, c, s, t, fase);
            case "vw_sproeibloembak" -> {
                for (int arm = 0; arm < 2; arm++) {
                    pose.pushPose();
                    pose.translate((arm == 0 ? -4.5 : 4.5) / 16.0, 0, 0);
                    draai(pose, c, s, "vw_sproeibloembak_arm", 8, 11, 8, Axis.YP, aan ? VwAnim.sproeiHoek(arm, s.t, s.pos) : (arm == 0 ? 180 : 0));
                    pose.popPose();
                }
            }
            case "vw_vadsklok" -> klok(pose, c, s, aan);
            case "vw_zonnebloempaneel" -> zonnebloem(pose, c, s, aan);
            case "vw_buizenpost" -> {
                if (aan) {
                    buizenpost(pose, c, s);
                }
            }
            default -> {
            }
        }
        pose.popPose();
    }

    private static int yRot(Direction f) {
        return switch (f) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
    }

    private static void model(PoseStack pose, SubmitNodeCollector c, String deel, int licht) {
        StandaloneModelKey<BlockStateModelPart> k = DELEN.get(deel);
        if (k == null) {
            return;
        }
        c.submitBlockModel(pose, Sheets.cutoutBlockSheet(), List.of(Minecraft.getInstance().getModelManager().getStandaloneModel(k)),
                BlockModelRenderState.EMPTY_TINTS, licht, OverlayTexture.NO_OVERLAY, 0);
    }

    /** A part turned by `hoek` degrees around an axis through (px, py, pz) (px, block coordinates). */
    private static void draai(PoseStack pose, SubmitNodeCollector c, State s, String deel, double px, double py, double pz, Axis as, float hoek) {
        pose.pushPose();
        pose.translate(px / 16.0, py / 16.0, pz / 16.0);
        pose.mulPose(as.rotationDegrees(hoek));
        pose.translate(-px / 16.0, -py / 16.0, -pz / 16.0);
        model(pose, c, deel, s.licht);
        pose.popPose();
    }

    /** The clockwork bird: looks around, now and then pecks. */
    private static void vogel(PoseStack pose, SubmitNodeCollector c, State s, double t, float fase) {
        float yaw = (float) (38 * Math.sin(t * 0.035 + fase) + (Math.sin(t * 0.011 + fase) > 0.7 ? 25 * Math.sin(t * 0.4) : 0));
        float pik = Math.sin(t * 0.013 + fase * 2) > 0.85 ? (float) (28 * Math.abs(Math.sin(t * 0.45))) : 0;
        pose.pushPose();
        pose.translate(8 / 16.0, 7 / 16.0, 6 / 16.0);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pik));
        pose.translate(-8 / 16.0, -7 / 16.0, -6 / 16.0);
        model(pose, c, "vw_automaatvogeltje_kop", s.licht);
        pose.popPose();
    }

    /** The clock: dial 1, 3 or 5 blocks across in the plane at the back of the anchor, hands from the time of day. */
    private static void klok(PoseStack pose, SubmitNodeCollector c, State s, boolean loopt) {
        int maat = s.bs.hasProperty(VwBlok.MAAT) ? s.bs.getValue(VwBlok.MAAT) : 2;
        float schaal = maat * 2 - 1;
        double uren, minuten;
        if (loopt) {
            double tod = s.dag + (s.t - Math.floor(s.t));
            uren = ((tod / 1000.0) + 6) % 12;
            minuten = (tod % 1000) * 60 / 1000.0;
        } else {
            uren = 10 + 10 / 60.0;
            minuten = 10;
        }
        pose.pushPose();
        pose.translate(0.5, 0.5, 1.0);
        pose.scale(schaal, schaal, 1);
        pose.translate(-0.5, -0.5, -1.0);
        model(pose, c, "vw_vadsklok_plaat", s.licht);
        draai(pose, c, s, "vw_vadsklok_uur", 8, 8, 14.5, Axis.ZP, (float) (uren / 12 * 360));
        draai(pose, c, s, "vw_vadsklok_minuut", 8, 8, 14.2, Axis.ZP, (float) (minuten / 60 * 360));
        pose.popPose();
    }

    /** The sun flower: by day open and turned to the sun (the heart glows), at dusk and night a bud that waits for the east. */
    private static void zonnebloem(PoseStack pose, SubmitNodeCollector c, State s, boolean aan) {
        double hoek = (s.dag + (s.t - Math.floor(s.t))) / 24000.0 * Math.PI * 2;   // 0 = sunrise (east), pi/2 noon
        double hoogte = Math.sin(hoek);
        float open = aan ? (float) Math.max(0, Math.min(1, (hoogte + 0.05) / 0.25)) : 0;
        Vector3f naar;
        if (open >= 0.35f) {
            naar = new Vector3f((float) Math.cos(hoek), (float) Math.max(0.2, hoogte), 0.0f);
        } else if (aan) {
            naar = new Vector3f(1f, -0.25f, 0f);
        } else {
            naar = new Vector3f(0f, -0.3f, -1f);
        }
        naar.normalize();
        float wieg = aan ? (float) (2.5 * Math.sin(s.t * 0.05 + VwAnim.fase(s.pos))) : 0;
        Quaternionf q = new Quaternionf().rotationTo(new Vector3f(0, 0, -1), naar).rotateZ((float) Math.toRadians(wieg));
        pose.pushPose();
        pose.translate(8 / 16.0, 19 / 16.0, 8 / 16.0);
        pose.mulPose(q);
        if (open >= 0.35f) {
            float sch = 0.55f + 0.45f * open;
            pose.scale(sch, sch, 1);
        }
        pose.translate(-8 / 16.0, -19 / 16.0, -8 / 16.0);
        if (open >= 0.35f) {
            model(pose, c, "vw_zonnebloempaneel_kop_open", s.licht);
            model(pose, c, "vw_zonnebloempaneel_hart", LightCoordsUtil.FULL_BRIGHT);
        } else {
            model(pose, c, "vw_zonnebloempaneel_kop_dicht", s.licht);
        }
        pose.popPose();
    }

    /** Glowing capsules shooting through the tube: one every {@link #BUIS_PERIODE} blocks, along the run (from lower to higher x+y+z). */
    public static final int BUIS_PERIODE = 9;
    private static final double BUIS_SNEL = 0.3;

    private static void buizenpost(PoseStack pose, SubmitNodeCollector c, State s) {
        Direction van = null, naar = null;
        for (int i = 0; i < 6; i++) {
            if (!s.bs.getValue(VwBlok.KANT[i])) {
                continue;
            }
            Direction d = VwBlok.RICHTING[i];
            int stap = d.getStepX() + d.getStepY() + d.getStepZ();
            if (stap < 0 && van == null) {
                van = d;
            } else if (stap > 0 && naar == null) {
                naar = d;
            } else if (van == null) {
                van = d;
            } else if (naar == null) {
                naar = d;
            }
        }
        if (van == null && naar == null) {
            return;
        }
        double g = s.t * BUIS_SNEL - (s.pos.getX() + s.pos.getY() + s.pos.getZ());
        double u = g - Math.floor(g / BUIS_PERIODE) * BUIS_PERIODE;
        if (u >= 1) {
            return;
        }
        Direction kant;
        double r;
        if (u < 0.5) {
            if (van == null) {
                return;
            }
            kant = van;
            r = 0.5 - u;
        } else {
            if (naar == null) {
                return;
            }
            kant = naar;
            r = u - 0.5;
        }
        pose.pushPose();
        pose.translate(0.5 + kant.getStepX() * r, 0.5 + kant.getStepY() * r, 0.5 + kant.getStepZ() * r);
        if (kant.getAxis() == Direction.Axis.X) {
            pose.mulPose(Axis.YP.rotationDegrees(90));
        } else if (kant.getAxis() == Direction.Axis.Y) {
            pose.mulPose(Axis.XP.rotationDegrees(90));
        }
        pose.translate(-0.5, -0.5, -0.5);
        model(pose, c, "vw_buizenpost_capsule", LightCoordsUtil.FULL_BRIGHT);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(VwDraaiBlok.Leeg be) {
        BlockState bs = be.getBlockState();
        double groot = bs.hasProperty(VwBlok.MAAT) ? bs.getValue(VwBlok.MAAT) : 1;
        return new AABB(be.getBlockPos()).inflate(groot);
    }
}
