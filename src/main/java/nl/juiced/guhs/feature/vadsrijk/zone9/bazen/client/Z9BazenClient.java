package nl.juiced.guhs.feature.vadsrijk.zone9.bazen.client;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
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
import nl.juiced.guhs.feature.vadsrijk.zone9.bazen.GroteBozeWolf;
import nl.juiced.guhs.feature.vadsrijk.zone9.bazen.Z9BazenRegistry;

/**
 * Zone 9, the field boss, the client: De Grote Boze Wolf (four looks on one skeleton; the cloud of the sneeze only while he sneezes, not
 * drawn while he is behind a house, no name plate while he waits, hides or sits) and his objects.
 */
public final class Z9BazenClient {
    static final DataTicket<Integer> STAND = DataTicket.create("guhs_vr_z9_stand", Integer.class);
    static final DataTicket<Boolean> NIEST = DataTicket.create("guhs_vr_z9_niest", Boolean.class);
    private static final String MAP = "vadsrijk/zone9/bazen/";

    private Z9BazenClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Z9BazenRegistry.WOLF.get(), Wolf::new);
            e.registerEntityRenderer(Z9BazenRegistry.DAKSTUK.get(), c -> new Doel(c, 1f, "dakstuk_wafel", "dakstuk_kaas", "dakstuk_peperkoek"));
            e.registerEntityRenderer(Z9BazenRegistry.ZAKDOEK.get(), c -> new Doel(c, 1.1f, "zakdoek"));
            e.registerEntityRenderer(Z9BazenRegistry.KLUWEN.get(), c -> new Doel(c, 1.1f, "kluwen"));
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderNameTagEvent.CanRender e) -> {
            if (e.getEntity() instanceof GroteBozeWolf w && (w.houding() == GroteBozeWolf.WACHT || w.houding() == GroteBozeWolf.WEG || w.geplofd())) {
                e.setCanRender(TriState.FALSE);
            }
        });
    }

    /** A model that follows a number: names[stand] = model + texture; the animations are {@code anim}'s. */
    static class StandModel<T extends LivingEntity & GeoEntity> extends DefaultedEntityGeoModel<T> {
        private final String[] namen;

        StandModel(String anim, String... namen) {
            super(Guhs.id(MAP + anim));
            this.namen = namen;
        }

        private String naam(GeoRenderState state) {
            int i = state.getOrDefaultGeckolibData(STAND, 0);
            return namen[Math.max(0, Math.min(namen.length - 1, i))];
        }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return Guhs.id("entity/" + MAP + naam(state));
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return Guhs.id("textures/" + MAP + naam(state) + ".png");
        }
    }

    static class Wolf extends GeoEntityRenderer<GroteBozeWolf, LivingEntityRenderState> {
        Wolf(EntityRendererProvider.Context ctx) {
            super(ctx, new StandModel<>("wolf", "wolf", "wolf_oma", "wolf_leeg", "wolf_sjaal"));
            withScale(1.36f);
            this.shadowRadius = 1.6f;
        }

        @Override
        public void addRenderData(GroteBozeWolf w, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(STAND, w.kleed());
            state.addGeckolibData(NIEST, w.niest());
        }

        @Override
        protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(GroteBozeWolf w) {
            return w.getBoundingBox().inflate(4);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
            if (!info.getOrDefaultGeckolibData(NIEST, false)) {
                bones.ifPresent("adem", s -> s.skipRender(true));
            }
        }
    }

    /** One of his objects (Z3Doel); several names = its stand picks. */
    static class Doel extends GeoEntityRenderer<Z3Doel, LivingEntityRenderState> {
        private final boolean standen;

        Doel(EntityRendererProvider.Context ctx, float schaal, String... namen) {
            super(ctx, new StandModel<>(namen[0], namen));
            this.standen = namen.length > 1;
            withScale(schaal);
            this.shadowRadius = 0.4f;
        }

        @Override
        public void addRenderData(Z3Doel d, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(STAND, standen ? d.stand() : 0);
        }
    }
}
