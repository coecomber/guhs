package nl.juiced.guhs.feature.vadsrijk.zone10.bazen.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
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
import net.minecraft.util.TriState;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderTypes;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone10.bazen.Bergeshart;
import nl.juiced.guhs.feature.vadsrijk.zone10.bazen.GroteBoorworm;
import nl.juiced.guhs.feature.vadsrijk.zone10.bazen.Kristalreus;
import nl.juiced.guhs.feature.vadsrijk.zone10.bazen.Z10BazenRegistry;

/**
 * Zone 10, the bosses, the client: De Grote Boorworm (stopped = {@code boorworm_blij}; nothing drawn while he is under the ground), De
 * Kristalreus (the drill in his shoulder goes when that bit is out; cheered up = {@code kristalreus_blij}), Het Bergeshart (pink only while it
 * gets its colour) and their objects; what glows has a {@code _glowmask} texture. No name plate while a boss waits or is gone.
 */
public final class Z10BazenClient {
    static final DataTicket<String> LOOK = DataTicket.create("guhs_vr_zone10_baaslook", String.class);
    static final DataTicket<Integer> BITJES = DataTicket.create("guhs_vr_zone10_bitjes", Integer.class);
    private static final String MAP = "vadsrijk/zone10/bazen/";
    private static final Map<Identifier, Boolean> BESTAAT = new ConcurrentHashMap<>();

    private Z10BazenClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Z10BazenRegistry.BOORWORM.get(), c -> new Baas<GroteBoorworm>(c, "boorworm", 1f, 2.4f) {
                @Override
                String look(GroteBoorworm b) {
                    return b.houding() == GroteBoorworm.STIL ? "boorworm_blij" : "boorworm";
                }
            });
            e.registerEntityRenderer(Z10BazenRegistry.KRISTALREUS.get(), c -> new Baas<Kristalreus>(c, "kristalreus", 1f, 2.0f) {
                @Override
                String look(Kristalreus b) {
                    return b.houding() == Kristalreus.BLIJ ? "kristalreus_blij" : "kristalreus";
                }

                @Override
                public void addRenderData(Kristalreus b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
                    super.addRenderData(b, related, state, partialTick);
                    state.addGeckolibData(BITJES, b.bitjes());
                }

                @Override
                public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
                    if ((info.getOrDefaultGeckolibData(BITJES, 0) & 4) != 0) {
                        bones.ifPresent("boor", s -> s.skipRender(true).skipChildrenRender(true));
                    }
                }
            });
            e.registerEntityRenderer(Z10BazenRegistry.BERGESHART.get(), c -> new Baas<Bergeshart>(c, "bergeshart", 1f, 2.0f) {
                @Override
                String look(Bergeshart b) {
                    return b.houding() == Bergeshart.KLEUR ? "bergeshart_blij" : "bergeshart_grauw";
                }
            });
            Z10BazenRegistry.DOELEN.forEach((naam, t) -> e.registerEntityRenderer(t.get(), c -> new Doel(c, naam)));
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderNameTagEvent.CanRender e) -> {
            if (e.getEntity() instanceof GroteBoorworm w && (w.isInvisible() || w.geplofd()) || e.getEntity() instanceof Kristalreus r && (r.houding() == Kristalreus.LIG
                    || r.geplofd()) || e.getEntity() instanceof Bergeshart h && h.geplofd()) {
                e.setCanRender(TriState.FALSE);
            }
        });
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/" + MAP + naam + ".png");
    }

    static boolean bestaat(Identifier id) {
        return BESTAAT.computeIfAbsent(id, i -> Minecraft.getInstance().getResourceManager().getResource(i).isPresent());
    }

    /** A model that follows its look; the animations are the boss's own file. */
    static class Model<T extends LivingEntity & GeoEntity> extends DefaultedEntityGeoModel<T> {
        private final String standaard;

        Model(String anim) {
            super(Guhs.id(MAP + anim));
            this.standaard = anim;
        }

        private String naam(GeoRenderState state) {
            return state.getOrDefaultGeckolibData(LOOK, standaard);
        }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return Guhs.id("entity/" + MAP + naam(state));
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return tex(naam(state));
        }
    }

    abstract static class Baas<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        Baas(EntityRendererProvider.Context ctx, String anim, float schaal, float schaduw) {
            super(ctx, new Model<>(anim));
            withScale(schaal);
            this.shadowRadius = schaduw;
            withRenderLayer(new Gloed<>(this));
        }

        abstract String look(T b);

        @Override
        public void addRenderData(T b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(LOOK, look(b));
        }

        @Override
        protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(T b) {
            return b.getBoundingBox().inflate(5);
        }
    }

    /** One of the fights' objects. */
    static class Doel extends GeoEntityRenderer<Z3Doel, LivingEntityRenderState> {
        Doel(EntityRendererProvider.Context ctx, String naam) {
            super(ctx, new Model<>(naam));
            this.shadowRadius = 0.4f;
            withRenderLayer(new Gloed<>(this));
        }
    }

    /** The glowing parts (crystals, lamps, the glowing coupling), additive on top. */
    static class Gloed<T extends LivingEntity & GeoEntity> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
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
