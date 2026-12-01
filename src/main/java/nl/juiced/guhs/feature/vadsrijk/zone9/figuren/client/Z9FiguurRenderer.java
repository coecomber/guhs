package nl.juiced.guhs.feature.vadsrijk.zone9.figuren.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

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
import net.minecraft.util.Mth;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderFrame;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;
import nl.juiced.guhs.feature.vadsrijk.zone9.figuren.Z9Figuren;
import nl.juiced.guhs.feature.vadsrijk.zone9.figuren.Z9Wissels;

/**
 * A figure of zone 9 (Z9Figuur): the NPC guh renderer (quest markers and every hook keep working) with its own model
 * {@code vr_z9_npc_<soort>}; the seven Blubs share {@code vr_z9_npc_blub}. What this viewer sees depends on his closing lines
 * ({@link Z9Stand.Client}): bones are hidden ({@link Z9Wissels}), nothing is swapped. The head follows who it looks at, a little.
 */
public class Z9FiguurRenderer extends GuhRenderer {
    /** Eyes shut, busy, or a head that is more than a head: these do not look round. */
    private static final Set<String> KIJKT_NIET = Set.of("geeuw", "tukje", "doornguhsje", "vlasje", "wolfbed", "grijnsguh", "repelguhtje", "lelijk");
    private final String soort;
    private final float breed;
    private final GeoModel<GuhEntity> model;
    private final Z9Wissels.Wissel wissel;
    private final List<String> andereBlubs = new ArrayList<>();

    public Z9FiguurRenderer(EntityRendererProvider.Context context, String soort) {
        super(context);
        this.soort = soort;
        this.wissel = Z9Wissels.ALLE.get(soort);
        Z9Figuren.Maat m = Z9Figuren.SOORTEN.get(soort);
        this.breed = m.breed();
        withScale(m.schaal());
        boolean blub = Z9Figuren.BLUBS.contains(soort);
        if (blub) {
            for (String b : Z9Figuren.BLUBS) {
                if (!b.equals(soort)) {
                    andereBlubs.add("v_" + b);
                    andereBlubs.add("r_" + b);
                }
            }
        }
        DefaultedEntityGeoModel<GuhEntity> eigen = new DefaultedEntityGeoModel<>(Guhs.id("vr_z9_npc_" + (blub ? "blub" : soort)));
        Identifier textuur = Guhs.id("textures/entity/vr_z9_npc_" + soort + ".png");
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
    protected float getShadowRadius(LivingEntityRenderState state) {
        return breed * 0.45f * state.scale * state.ageScale;
    }

    @Override
    public void addRenderData(GuhEntity guh, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
        super.addRenderData(guh, related, state, partialTick);
        GuhRenderFrame frame = GuhRenderer.frame(state);
        if (frame != null) {
            frame.clothes.clear();   // (the guh's clothes have no place here: their own are in the model)
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
        // (nothing of the guh's bones)
        if (!KIJKT_NIET.contains(soort)) {
            LivingEntityRenderState s = info.renderState();
            float yaw = Mth.clamp(s.yRot, -35f, 35f) * Mth.DEG_TO_RAD, pitch = Mth.clamp(s.xRot, -18f, 18f) * Mth.DEG_TO_RAD;
            bones.ifPresent("hoofd", b -> b.setRotY(b.getRotY() - yaw).setRotX(b.getRotX() - pitch));
        }
        for (String b : andereBlubs) {
            verberg(bones, b);
        }
        if (wissel != null) {
            int i = Z9Ids.SPROOKJES.indexOf(wissel.sprookje());
            for (String b : i >= 0 && Z9Stand.Client.slot(i) ? wissel.voor() : wissel.na()) {
                verberg(bones, b);
            }
        }
    }

    private static void verberg(BoneSnapshots bones, String naam) {
        bones.ifPresent(naam, b -> b.skipRender(true).skipChildrenRender(true));
    }
}
