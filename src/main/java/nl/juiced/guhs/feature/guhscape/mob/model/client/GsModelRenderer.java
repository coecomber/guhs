package nl.juiced.guhs.feature.guhscape.mob.model.client;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderTypes;
import nl.juiced.guhs.feature.guhscape.mob.model.GsModelData;

/**
 * Guhscape golf 4: the one renderer of every model monster (and of the golf 3 placeholders and Knabbelstede's cow and sheep in their
 * new look). The model is fixed per entity type ({@code geckolib/.../entity/guhscape/<model>}); per entity a {@link Blik} picks the
 * texture, the scale, the hidden bones and a tint. The {@code _glowmask.png} next to a texture is drawn full bright on top. No
 * vanilla death tilt: the model's {@code dood} animation falls over by itself.
 */
public class GsModelRenderer<T extends LivingEntity & GeoAnimatable> extends GeoEntityRenderer<T, LivingEntityRenderState> {
    /** What one entity looks like this frame. {@code kleur}: ARGB tint (-1 = none). */
    public record Blik(GsModelData.Variant variant, Set<String> verborgen, int kleur) {
        public static Blik van(GsModelData.Variant v) {
            return new Blik(v, v.verborgen, -1);
        }
    }

    static final DataTicket<Blik> BLIK = DataTicket.create("guhs_gs_model_blik", Blik.class);
    private static final Map<Identifier, Boolean> BESTAAT = new ConcurrentHashMap<>();

    private final Function<T, Blik> blik;

    public GsModelRenderer(EntityRendererProvider.Context c, String model, Function<T, Blik> blik) {
        super(c, new Model<>(model));
        this.blik = blik;
        GsModelData.Model m = GsModelData.model(model);
        this.shadowRadius = m == null ? 0.4f : Math.max(0.25f, Math.min(1.8f, m.breedte * 0.45f));
        withRenderLayer(new Gloed<>(this));
    }

    @Override
    public void addRenderData(T e, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
        try {
            state.addGeckolibData(BLIK, blik.apply(e));
        } catch (RuntimeException ex) {
            // (an entity of a model the data does not know: drawn as its base)
        }
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> info, float widthScale, float heightScale) {
        Blik b = info.getGeckolibData(BLIK);
        float s = b == null ? 1f : b.variant().schaal;
        super.scaleModelForRender(info, widthScale * s, heightScale * s);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
        Blik b = info.getGeckolibData(BLIK);
        if (b == null) {
            return;
        }
        for (String bot : b.verborgen()) {
            bones.ifPresent(bot, s -> s.skipRender(true).skipChildrenRender(true));
        }
    }

    @Override
    public int getRenderColor(T e, @Nullable Void related, float partialTick) {
        int kleur = super.getRenderColor(e, related, partialTick);
        try {
            int tint = blik.apply(e).kleur();
            if (tint != -1) {
                return (kleur & 0xFF000000) | (tint & 0x00FFFFFF);
            }
        } catch (RuntimeException ex) {
            // (no data: no tint)
        }
        return kleur;
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState state) {
        return 0f;
    }

    static boolean bestaat(Identifier id) {
        return BESTAAT.computeIfAbsent(id, i -> Minecraft.getInstance().getResourceManager().getResource(i).isPresent());
    }

    /** The model of one folder, the texture of the frame's variant. */
    static final class Model<T extends GeoAnimatable> extends DefaultedEntityGeoModel<T> {
        Model(String model) {
            super(Guhs.id("guhscape/" + model));
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            Blik b = state.getGeckolibData(BLIK);
            return b == null ? super.getTextureResource(state) : Guhs.id("textures/entity/guhscape/" + b.variant().texture);
        }
    }

    /** The glowing pixels ({@code <texture>_glowmask.png}), full bright on top. */
    static final class Gloed<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
        Gloed(com.geckolib.renderer.base.GeoRenderer<T, Void, LivingEntityRenderState> r) {
            super(r);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector collector) {
            if (!info.willRender()) {
                return;
            }
            Identifier t = getRenderer().getGeoModel().getTextureResource((GeoRenderState) info.renderState());
            Identifier g = Identifier.fromNamespaceAndPath(t.getNamespace(), t.getPath().replace(".png", "_glowmask.png"));
            if (bestaat(g)) {
                getRenderer().submitRenderTasks(info, collector.order(1), GuhRenderTypes.eyes(g));
            }
        }
    }
}
