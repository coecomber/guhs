package nl.juiced.guhs.feature.vadsrijk.zone8.bazen.client;

import java.util.function.Function;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.DraakHeimwee;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.RoestigeReus;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8BazenRegistry;

/**
 * Zone 8, slice bazen, the client: De Roestige Reus (sleeping / awake / happy model on the same bones, greased screws, no sword while he
 * bows, lies or sits, no name plate while he is a statue), Gloei (sad / happy, no sheep in his arms while he counts) and the objects.
 */
public final class Z8BazenClient {
    static final DataTicket<Integer> STAND = DataTicket.create("guhs_vr_z8_stand", Integer.class);
    static final DataTicket<Integer> BITS = DataTicket.create("guhs_vr_z8_bits", Integer.class);

    private Z8BazenClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z8BazenClient::renderers);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderNameTagEvent.CanRender e) -> {
            if (e.getEntity() instanceof RoestigeReus r && (r.houding() == RoestigeReus.SLAAPT || r.geplofd())) {
                e.setCanRender(TriState.FALSE);   // (a statue has no name plate)
            }
        });
    }

    public static Identifier tex(String naam) {
        return Guhs.id("textures/vadsrijk/zone8/bazen/" + naam + ".png");
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Z8BazenRegistry.REUS.get(), Reus::new);
        e.registerEntityRenderer(Z8BazenRegistry.DRAAK.get(), Draak::new);
        e.registerEntityRenderer(Z8BazenRegistry.OLIEKAN.get(), c -> new Doel(c, "vr_z8_baas_oliekan", 0.9f));
        e.registerEntityRenderer(Z8BazenRegistry.SMEERPUNT.get(), c -> new Doel(c, "vr_z8_baas_smeerpunt", 1.2f));
        e.registerEntityRenderer(Z8BazenRegistry.SCHAAP.get(), c -> new Doel(c, "vr_z8_baas_schaap", 0.95f));
        e.registerEntityRenderer(Z8BazenRegistry.NACHTSCHAAP.get(), c -> new Doel(c, "vr_z8_baas_schaap", 0.85f));
        e.registerEntityRenderer(Z8BazenRegistry.ZITPLEK.get(), NoopRenderer::new);
    }

    /** A model that follows a number: names[stand] = model + texture; the animations are the first one's. */
    public static class StandModel<T extends LivingEntity & GeoEntity> extends DefaultedEntityGeoModel<T> {
        private final String[] namen;

        public StandModel(String... namen) {
            super(Guhs.id(namen[0]));
            this.namen = namen;
        }

        private String naam(GeoRenderState state) {
            int i = state.getOrDefaultGeckolibData(STAND, 0);
            return namen[Math.max(0, Math.min(namen.length - 1, i))];
        }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return Guhs.id("entity/" + naam(state));
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return tex(naam(state));
        }
    }

    static class Reus extends GeoEntityRenderer<RoestigeReus, LivingEntityRenderState> {
        Reus(EntityRendererProvider.Context ctx) {
            super(ctx, new StandModel<>("vr_z8_baas_reus", "vr_z8_baas_reus_slaapt", "vr_z8_baas_reus_blij"));
            withScale(1.6f);
            withRenderLayer(new AutoGlowingGeoLayer<RoestigeReus, Void, LivingEntityRenderState>(this));
            this.shadowRadius = 2.6f;
        }

        @Override
        public void addRenderData(RoestigeReus r, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            int h = r.houding();
            state.addGeckolibData(STAND, h == RoestigeReus.SLAAPT ? 1 : h == RoestigeReus.ZIT ? 2 : 0);
            state.addGeckolibData(BITS, r.gesmeerdBits() | (h == RoestigeReus.BUIGT || h == RoestigeReus.LIGT || h == RoestigeReus.ZIT ? 1 << 10 : 0));
        }

        @Override
        protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(RoestigeReus r) {
            return r.getBoundingBox().inflate(9, 4, 9);   // (his arms, and the length of him when he lies)
        }

        private static final String[] PUNTEN = {"knie_l", "knie_r", "schouder_l", "schouder_r", "nek_l", "nek_r", "nek_achter"};

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
            int b = info.getOrDefaultGeckolibData(BITS, 0);
            for (int i = 0; i < PUNTEN.length; i++) {
                if ((b & 1 << i) == 0) {
                    bones.ifPresent("olie_" + PUNTEN[i], s -> s.skipRender(true));
                }
            }
            if ((b & 1 << 10) != 0) {
                bones.ifPresent("zwaard", s -> s.skipRender(true));
            }
        }
    }

    static class Draak extends GeoEntityRenderer<DraakHeimwee, LivingEntityRenderState> {
        Draak(EntityRendererProvider.Context ctx) {
            super(ctx, new StandModel<>("vr_z8_baas_draak", "vr_z8_baas_draak_blij"));
            withScale(1.6f);
            this.shadowRadius = 1.8f;
        }

        @Override
        public void addRenderData(DraakHeimwee d, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(STAND, d.geplofd() ? 1 : 0);
            state.addGeckolibData(BITS, d.telt() ? 1 : 0);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
            if (info.getOrDefaultGeckolibData(BITS, 0) != 0) {
                bones.ifPresent("schaap", s -> s.skipRender(true).skipChildrenRender(true));
            }
        }
    }

    /** A boss with a happy model (the dungeon's). */
    public static class Baas<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        private final Function<T, Integer> stand;

        public Baas(EntityRendererProvider.Context ctx, float schaal, Function<T, Integer> stand, String... namen) {
            super(ctx, new StandModel<T>(namen));
            this.stand = stand;
            withScale(schaal);
            withRenderLayer(new AutoGlowingGeoLayer<T, Void, LivingEntityRenderState>(this));
            this.shadowRadius = 1.2f;
        }

        @Override
        protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(T b) {
            return b.getBoundingBox().inflate(4);   // (loose pieces, halberds)
        }

        @Override
        public void addRenderData(T b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(STAND, stand.apply(b));
        }
    }

    /** One of the objects (Z3Doel). */
    public static class Doel extends GeoEntityRenderer<Z3Doel, LivingEntityRenderState> {
        public Doel(EntityRendererProvider.Context ctx, String naam, float schaal) {
            super(ctx, new DefaultedEntityGeoModel<Z3Doel>(Guhs.id(naam)) {
                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return tex(naam);
                }
            });
            withScale(schaal);
            withRenderLayer(new AutoGlowingGeoLayer<Z3Doel, Void, LivingEntityRenderState>(this));
            this.shadowRadius = 0.4f;
        }
    }
}
