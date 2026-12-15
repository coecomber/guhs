package nl.juiced.guhs.feature.guhscape.ritme.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeMika;

/**
 * The ritme-Mika: the normal Mika model and texture (geckolib/models/entity/mika.geo.json, textures/entity/mika.png) drawn
 * {@link #SCHAAL} times as large, with its own animations (geckolib/animations/entity/gs_ritme_mika.animation.json: idle and a slam
 * to the left, the middle and the right; made by tools/features/guhscape_ritme.py).
 */
public class RitmeMikaRenderer extends GeoEntityRenderer<RitmeMika, LivingEntityRenderState> {
    public static final float SCHAAL = 3f;

    public RitmeMikaRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<RitmeMika>(Guhs.id("mika")).withAltAnimations(Guhs.id("gs_ritme_mika")));
        withScale(SCHAAL);
        this.shadowRadius = 0.45f * SCHAAL;
    }

    /** No name above his head (the menu line and the HUD name him, as in the genre). */
    @Override
    public boolean shouldShowName(RitmeMika mika, double afstandSq) {
        return false;
    }
}
