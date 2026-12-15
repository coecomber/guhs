package nl.juiced.guhs.feature.guhscape.ritme.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeMika;

/**
 * The ritme-Mika: the user's own model (inspiration/guhscape models/ritme_mika, copied to geckolib/models/entity/gs_ritme_mika.geo.json,
 * textures/entity/gs_ritme_mika.png and its animations): a seated automaton Mika (5x5) with a pharaoh headdress, a fake beard, a
 * glowing core, wrist runes and a metronome tail. Drawn at its own size; the core, runes and eyes glow ({@code _glowmask}).
 */
public class RitmeMikaRenderer extends GeoEntityRenderer<RitmeMika, LivingEntityRenderState> {
    public RitmeMikaRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<RitmeMika>(Guhs.id("gs_ritme_mika")));
        this.shadowRadius = 2.2f;
        withRenderLayer(new AutoGlowingGeoLayer<RitmeMika, Void, LivingEntityRenderState>(this));
    }

    /** No name above his head (the menu line and the HUD name him, as in the genre). */
    @Override
    public boolean shouldShowName(RitmeMika mika, double afstandSq) {
        return false;
    }
}
