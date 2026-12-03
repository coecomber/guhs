package nl.juiced.guhs.feature.vadsrijk.zone10.wezens.client;

import java.util.Set;

import javax.annotation.Nullable;

import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderFrame;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.figuren.Z10Figuren;

/**
 * A member of the zone-10 cast (Z10Figuur): the NPC guh renderer (quest markers and every hook keep working) with its own model
 * {@code vr_zone10_npc_<rol>}. Maarschalk Drukduim is drawn cheered up (sitting, socks over his thumbs: {@code vr_zone10_npc_drukduim_blij})
 * for a viewer whose raid flag {@code zone10_duim_om} is on. The head follows who it looks at, a little.
 */
public class Z10FiguurRenderer extends GuhRenderer {
    private static final Set<String> KIJKT_NIET = Set.of("kristalreus", "vlerk");
    static final DataTicket<String> NAAM = DataTicket.create("guhs_vr_zone10_figuur", String.class);
    private final String rol;
    private final float breed;
    private final GeoModel<GuhEntity> model;

    public Z10FiguurRenderer(EntityRendererProvider.Context context, String rol) {
        super(context);
        this.rol = rol;
        Z10Figuren.Maat m = Z10Figuren.maat(rol);
        this.breed = m.breed();
        withScale(m.schaal());
        DefaultedEntityGeoModel<GuhEntity> eigen = new DefaultedEntityGeoModel<>(Guhs.id("vr_zone10_npc_" + rol));
        this.model = new GeoModel<>() {
            private String naam(GeoRenderState state) {
                return state.getOrDefaultGeckolibData(NAAM, rol);
            }

            @Override
            public Identifier getModelResource(GeoRenderState state) {
                return Guhs.id("entity/vr_zone10_npc_" + naam(state));
            }

            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                return Guhs.id("textures/entity/vr_zone10_npc_" + naam(state) + ".png");
            }

            @Override
            public Identifier getAnimationResource(GuhEntity guh) {
                return blij() ? Guhs.id("entity/vr_zone10_npc_" + rol + "_blij") : eigen.getAnimationResource(guh);
            }

            @Override
            public Identifier[] getAnimationResourceFallbacks(GuhEntity guh) {
                return eigen.getAnimationResourceFallbacks(guh);
            }

            @Override
            public void addAdditionalStateData(GuhEntity guh, Object related, GeoRenderState state) {
                eigen.addAdditionalStateData(guh, related, state);
            }

            @Override
            public BakedGeoModel getBakedModel(Identifier id) {
                return eigen.getBakedModel(id);
            }

            @Override
            public Animation getBakedAnimation(GuhEntity guh, String name) {
                return super.getBakedAnimation(guh, name);
            }
        };
    }

    /** Drukduim after this viewer's raid: the cheered-up look. */
    private boolean blij() {
        return "drukduim".equals(rol) && Z10Stand.Client.vlag(Z10Ids.VLAG_DUIM_OM);
    }

    @Override
    public GeoModel<GuhEntity> getGeoModel() {
        return model == null ? super.getGeoModel() : model;
    }

    @Override
    protected float getShadowRadius(LivingEntityRenderState state) {
        return breed * 0.45f * state.scale * state.ageScale;
    }

    @Override
    public void addRenderData(GuhEntity guh, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
        super.addRenderData(guh, related, state, partialTick);
        state.addGeckolibData(NAAM, blij() ? rol + "_blij" : rol);
        GuhRenderFrame frame = GuhRenderer.frame(state);
        if (frame != null) {
            frame.clothes.clear();   // (the guh's clothes have no place here: their own are in the model)
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
        if (!KIJKT_NIET.contains(rol)) {
            LivingEntityRenderState s = info.renderState();
            float yaw = Mth.clamp(s.yRot, -35f, 35f) * Mth.DEG_TO_RAD, pitch = Mth.clamp(s.xRot, -18f, 18f) * Mth.DEG_TO_RAD;
            bones.ifPresent("hoofd", b -> b.setRotY(b.getRotY() - yaw).setRotX(b.getRotX() - pitch));
        }
    }
}
