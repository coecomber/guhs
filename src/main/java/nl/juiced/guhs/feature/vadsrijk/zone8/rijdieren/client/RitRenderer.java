package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.client;

import javax.annotation.Nullable;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.client.EconomieClient;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist.KistEntity;

/** Zone 8: the mounts' renderer for a ride on a line or in the lists: a lean in the bends, nose along the slope; a ghost is see-through. */
public class RitRenderer extends EconomieClient.RijdierRenderer {
    private static final DataTicket<float[]> KANTEL = DataTicket.create("guhs_z8_rit_kantel", float[].class);
    private static final DataTicket<Boolean> GEEST = DataTicket.create("guhs_z8_rit_geest", Boolean.class);

    public RitRenderer(EntityRendererProvider.Context context, RijdierSoort soort) {
        super(context, soort);
    }

    @Override
    public void addRenderData(RijdierEntity r, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
        super.addRenderData(r, related, state, partialTick);
        state.addGeckolibData(GEEST, r instanceof KistEntity k && k.geest());
        if (r instanceof LijnEntity e && e.baan() != null) {
            float neus = (float) Math.toDegrees(Math.atan(e.baan().helling(e.st.s)));
            state.addGeckolibData(KANTEL, new float[] {Mth.lerp(partialTick, e.leunO, e.leun), e.st.hup > 0 ? neus + 4 : neus});
        }
    }

    @Override
    protected void applyRotations(RenderPassInfo<LivingEntityRenderState> info, PoseStack poseStack, float nativeScale) {
        super.applyRotations(info, poseStack, nativeScale);
        float[] k = info.getGeckolibData(KANTEL);
        if (k != null) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(-k[0]));
            poseStack.mulPose(Axis.XP.rotationDegrees(k[1]));
        }
    }

    @Override
    public int getRenderColor(RijdierEntity r, @Nullable Void related, float partialTick) {
        return r instanceof KistEntity k && k.geest() ? 0x78C8ECFF : super.getRenderColor(r, related, partialTick);
    }

    @Override
    public RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
        return state.getOrDefaultGeckolibData(GEEST, false) ? RenderTypes.entityTranslucent(texture) : super.getRenderType(state, texture);
    }
}
