package nl.juiced.guhs.feature.vadsrijk.zone9.figuren.client;

import javax.annotation.Nullable;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone9.figuren.Z9DingBlockEntity;
import nl.juiced.guhs.feature.vadsrijk.zone9.figuren.Z9Dingen;

/**
 * Draws a loose model of zone 9 ({@link Z9Dingen}), turned by its block state, within its own view distance and only when its box is in
 * sight. The double in the fitting mirror ({@code dubbel}, and the outfit {@code pak_*} over it) wears the viewer's own skin and turns as his
 * mirror image when he stands near it.
 */
public class Z9DingRenderer extends GeoBlockRenderer<Z9DingBlockEntity, BlockEntityRenderState> {
    private static final DataTicket<String> SOORT = DataTicket.create("guhs_z9_ding_soort", String.class);
    private static final DataTicket<Float> DRAAI = DataTicket.create("guhs_z9_ding_draai", Float.class);
    private static final DataTicket<Boolean> SMAL = DataTicket.create("guhs_z9_ding_smal", Boolean.class);
    private static final DataTicket<Identifier> HUID = DataTicket.create("guhs_z9_ding_huid", Identifier.class);
    /** A player model is drawn at 15/16. */
    private static final float SPELER = 0.9375f;

    public Z9DingRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public Identifier getModelResource(GeoRenderState state) {
                return Guhs.id("block/vr_z9_ding_" + soort(state));
            }

            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                Identifier huid = state.getGeckolibData(HUID);
                return huid != null ? huid : Guhs.id("textures/entity/vr_z9_ding_" + soort(state) + ".png");
            }

            @Override
            public Identifier getAnimationResource(Z9DingBlockEntity be) {
                return Guhs.id("block/vr_z9_ding_" + be.soort());
            }
        });
    }

    private static String soort(GeoRenderState state) {
        String s = state.getGeckolibData(SOORT);
        return s == null ? "gouden_bal" : s;
    }

    private static boolean dubbel(String soort) {
        return soort.equals("dubbel") || soort.startsWith("pak_");
    }

    @Override
    public void addRenderData(Z9DingBlockEntity be, @Nullable Void related, BlockEntityRenderState state, float partialTick) {
        String soort = be.soort();
        state.addGeckolibData(SOORT, soort);
        float draai = be.draai();
        LocalPlayer p = dubbel(soort) ? Minecraft.getInstance().player : null;
        if (p != null) {
            if (p.position().subtract(Vec3.atBottomCenterOf(be.getBlockPos())).horizontalDistanceSqr() < 36) {
                draai = Mth.wrapDegrees(2 * draai + 180f - p.getViewYRot(partialTick));   // (the mirror stands square on where the block looks)
            }
            if (soort.equals("dubbel")) {
                PlayerSkin huid = p.getSkin();
                state.addGeckolibData(HUID, huid.body().texturePath());
                state.addGeckolibData(SMAL, huid.model() == PlayerModelType.SLIM);
            }
        }
        state.addGeckolibData(DRAAI, draai);
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<BlockEntityRenderState> info) {
        super.adjustRenderPose(info);
        info.poseStack().mulPose(Axis.YP.rotationDegrees(180f - info.getOrDefaultGeckolibData(DRAAI, 0f)));
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<BlockEntityRenderState> info, float widthScale, float heightScale) {
        float s = dubbel(soort(info.renderState())) ? SPELER : 1f;
        super.scaleModelForRender(info, widthScale * s, heightScale * s);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<BlockEntityRenderState> info, BoneSnapshots bones) {
        if (soort(info.renderState()).equals("dubbel")) {
            String weg = info.getOrDefaultGeckolibData(SMAL, false) ? "_breed" : "_smal";
            bones.ifPresent("arm_l" + weg, b -> b.skipRender(true));
            bones.ifPresent("arm_r" + weg, b -> b.skipRender(true));
        }
    }

    @Override
    public int getViewDistance() {
        return 110;
    }

    @Override
    public boolean shouldRender(Z9DingBlockEntity be, Vec3 camera) {
        Z9Dingen.Maat m = Z9Dingen.SOORTEN.get(be.soort());
        return m != null && Vec3.atCenterOf(be.getBlockPos()).closerThan(camera, m.zicht());
    }

    @Override
    public AABB getRenderBoundingBox(Z9DingBlockEntity be) {
        Z9Dingen.Maat m = Z9Dingen.SOORTEN.get(be.soort());
        Vec3 c = Vec3.atBottomCenterOf(be.getBlockPos());
        return m == null ? new AABB(be.getBlockPos()) : new AABB(c.x - m.reikt(), c.y + m.onder(), c.z - m.reikt(), c.x + m.reikt(), c.y + m.boven(), c.z + m.reikt());
    }
}
