package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.client;

import java.util.function.Function;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;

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
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen.GrotePomp;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen.Stempelkolos;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen.UitgeholdeKudde;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen.Vingerwacht;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen.Z11BazenRegistry;

/**
 * Zone 11, the field bosses, the client: Leegwol (see-through while hollow, almost invisible in phase 3; filled = {@code leegwol_vol}), De Grote
 * Pomp (stopped = {@code grote_pomp_stil}, with the nest), De Stempelkolos (the heart stamp after), De Vingerwacht (the living statue's stone
 * model) and their objects (the sheep hollow or filled, a tap open or shut, a leak with a flower in it, a desk with a biscuit, the statue that
 * is alive drawn by the boss, the plinths in bloom).
 */
public final class Z11BazenClient {
    static final DataTicket<String> LOOK = DataTicket.create("guhs_vr_zone11_baaslook", String.class);
    static final DataTicket<Float> ALPHA = DataTicket.create("guhs_vr_zone11_baasalpha", Float.class);
    private static final String MAP = "vadsrijk/zone11/bazen/";

    private Z11BazenClient() {
    }

    static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Z11BazenRegistry.KUDDE.get(), c -> new Baas<UitgeholdeKudde>(c, "kudde", 2.0f,
                    b -> b.geplofd() ? "leegwol_vol" : "leegwol_hol", b -> b.geplofd() ? 1f : b.leeg() ? 0.22f : 0.72f));
            e.registerEntityRenderer(Z11BazenRegistry.GROTE_POMP.get(), c -> new Baas<GrotePomp>(c, "grote_pomp", 2.4f,
                    b -> b.geplofd() ? "grote_pomp_stil" : "grote_pomp_vadst", b -> 1f));
            e.registerEntityRenderer(Z11BazenRegistry.STEMPELKOLOS.get(), c -> new Baas<Stempelkolos>(c, "stempelkolos", 2.0f,
                    b -> b.geplofd() ? "stempelkolos_hart" : "stempelkolos_vadst", b -> 1f));
            e.registerEntityRenderer(Z11BazenRegistry.VINGERWACHT.get(), c -> new Baas<Vingerwacht>(c, "vingerwacht", 1.4f,
                    b -> "vinger" + b.beeld(), b -> 1f));
            Z11BazenRegistry.DOELEN.forEach((naam, t) -> e.registerEntityRenderer(t.get(), c -> new Doel(c, naam)));
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderNameTagEvent.CanRender e) -> {
            if (e.getEntity() instanceof Z3Doel d && (d.getType() == Z11BazenRegistry.BEELD.get() || d.getType() == Z11BazenRegistry.SOKKEL.get()
                    || d.getType() == Z11BazenRegistry.HERDERSBEL.get() && d.stand() != 0)) {
                e.setCanRender(TriState.FALSE);
            }
        });
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/" + MAP + naam + ".png");
    }

    /** The look of an object (by its kind, number and state); null = not drawn (the statue that is alive: the boss draws it). */
    @Nullable
    static String look(String naam, Z3Doel d) {
        return switch (naam) {
            case "kudde_schaap" -> d.stand() == 0 ? "schaap_hol" : "schaap_vol";
            case "grote_pomp_kraan" -> d.stand() == 0 ? "kraan" : "kraan_dicht";
            case "grote_pomp_lek" -> d.stand() == 0 ? "lek" : "lek_bloem";
            case "stempelkolos_lessenaar" -> d.stand() == 0 ? "lessenaar" : "lessenaar_koekje";
            case "vingerwacht_beeld" -> d.stand() == 2 ? null : "vinger" + Math.max(0, Math.min(4, d.nummer));
            case "vingerwacht_sokkel" -> "vingersokkel" + Math.max(0, Math.min(4, d.nummer)) + (d.stand() != 0 ? "_bloei" : "");
            case "kudde_herdersbel" -> "herdersbel";
            case "grote_pomp_druppel" -> "druppel";
            case "stempelkolos_inktkussen" -> "inktkussen";
            default -> naam;
        };
    }

    static class Model<T extends LivingEntity & GeoEntity> extends DefaultedEntityGeoModel<T> {
        private final String standaard;

        Model(String anim, String standaard) {
            super(Guhs.id(MAP + anim));
            this.standaard = standaard;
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

    static class Baas<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        private final Function<T, String> look;
        private final Function<T, Float> alpha;

        Baas(EntityRendererProvider.Context ctx, String anim, float schaduw, Function<T, String> look, Function<T, Float> alpha) {
            super(ctx, new Model<>(anim, anim));
            this.look = look;
            this.alpha = alpha;
            this.shadowRadius = schaduw;
            withRenderLayer(new Gloed<>(this));
        }

        @Override
        public void addRenderData(T b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(LOOK, look.apply(b));
            state.addGeckolibData(ALPHA, alpha.apply(b));
        }

        @Override
        public int getRenderColor(T b, @Nullable Void related, float partialTick) {
            int k = super.getRenderColor(b, related, partialTick);
            float a = alpha.apply(b);
            return a >= 1f ? k : (k & 0x00FFFFFF) | ((int) (a * 255) << 24);
        }

        @Override
        public @Nullable net.minecraft.client.renderer.rendertype.RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
            if (state.getOrDefaultGeckolibData(ALPHA, 1f) < 1f && !state.isInvisible) {
                return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture);
            }
            return super.getRenderType(state, texture);
        }

        @Override
        protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(T b) {
            return b.getBoundingBox().inflate(5);
        }
    }

    /** One of the fights' objects. */
    static class Doel extends GeoEntityRenderer<Z3Doel, LivingEntityRenderState> {
        private final String naam;

        Doel(EntityRendererProvider.Context ctx, String naam) {
            super(ctx, new Model<>(naam, naam));
            this.naam = naam;
            this.shadowRadius = 0.4f;
            withRenderLayer(new Gloed<>(this));
        }

        @Override
        public void addRenderData(Z3Doel d, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            String l = look(naam, d);
            state.addGeckolibData(LOOK, l == null ? "" : l);
            state.addGeckolibData(ALPHA, "schaap_hol".equals(l) ? 0.72f : 1f);
        }

        @Override
        public int getRenderColor(Z3Doel d, @Nullable Void related, float partialTick) {
            int k = super.getRenderColor(d, related, partialTick);
            return "kudde_schaap".equals(naam) && d.stand() == 0 ? (k & 0x00FFFFFF) | (0xB8 << 24) : k;
        }

        @Override
        public @Nullable net.minecraft.client.renderer.rendertype.RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
            if (state.getOrDefaultGeckolibData(ALPHA, 1f) < 1f && !state.isInvisible) {
                return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture);
            }
            return super.getRenderType(state, texture);
        }

        @Override
        public boolean shouldRender(Z3Doel d, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) {
            return look(naam, d) != null && super.shouldRender(d, f, x, y, z);
        }
    }

    /** The glowing parts, additive on top. */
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
            if (Z11WezensClient.bestaat(g)) {
                getRenderer().submitRenderTasks(info, collector.order(1), GuhRenderTypes.eyes(g));
            }
        }
    }
}
