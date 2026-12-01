package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal.client;

import javax.annotation.Nullable;

import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderFrame;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.verhaal.Z8Figuren;

/**
 * A figure of zone 8 (Z8Figuur): the NPC guh renderer (so the quest markers and every hook keep working) with its own model
 * {@code vr_z8_npc_<soort>}. The guh clothes are not drawn.
 */
public class Z8FiguurRenderer extends GuhRenderer {
    private final GeoModel<GuhEntity> model;

    public Z8FiguurRenderer(EntityRendererProvider.Context context, String soort) {
        super(context);
        Z8Figuren.Maat m = Z8Figuren.SOORTEN.get(soort);
        this.shadowRadius = m.breed() * 0.45f;
        withScale(m.schaal());
        DefaultedEntityGeoModel<GuhEntity> eigen = new DefaultedEntityGeoModel<>(Guhs.id("vr_z8_npc_" + soort));
        Identifier textuur = Guhs.id("textures/entity/vr_z8_npc_" + soort + ".png");
        this.model = new GeoModel<>() {
            @Override
            public Identifier getModelResource(GeoRenderState state) {
                return eigen.getModelResource(state);
            }

            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                return textuur;
            }

            @Override
            public Identifier getAnimationResource(GuhEntity guh) {
                return eigen.getAnimationResource(guh);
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
                return eigen.getBakedAnimation(guh, name);
            }
        };
    }

    /** (During GuhRenderer's own constructor ours does not exist yet: then the plain guh model.) */
    @Override
    public GeoModel<GuhEntity> getGeoModel() {
        return model == null ? super.getGeoModel() : model;
    }

    @Override
    public void addRenderData(GuhEntity guh, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
        super.addRenderData(guh, related, state, partialTick);
        GuhRenderFrame frame = GuhRenderer.frame(state);
        if (frame != null) {
            frame.clothes.clear();   // (the guh's clothes have no place on a bear, a mole or a suit of armour)
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
        // (nothing of the guh's bones: heads of these models are called "hoofd" and move by their own animation)
    }
}
