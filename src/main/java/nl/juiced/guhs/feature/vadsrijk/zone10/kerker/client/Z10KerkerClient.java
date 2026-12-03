package nl.juiced.guhs.feature.vadsrijk.zone10.kerker.client;

import java.util.function.Function;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.MijnRit;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.DiepsteGat;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Knipperlicht;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Z10KerkerBaas;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Zone 10, slice kerker, the client: the three bosses of De Diepe Mijn (Knipperlicht only drawn while he is in the light or flickers; Het
 * Diepste Gat shrinks with every vein; all have a happy model), the objects (little lights that blink, the hook, cracks, veins, carts,
 * pumps), Kiezelbaard (grey kneeling, grey standing, warm brown after the soup), the roots of the Bergeshart in the ceiling (grey, pink for
 * whoever cheered up the heart: Z10Stand) and the three ride vehicles (only seat 0 draws one). Models and textures:
 * tools/vadsrijk/zone10/kerker/modellen.py.
 */
public final class Z10KerkerClient {
    static final DataTicket<Integer> STAND = DataTicket.create("guhs_vr_zone10kerker_stand", Integer.class);
    static final DataTicket<Float> SCHAAL = DataTicket.create("guhs_vr_zone10kerker_schaal", Float.class);

    private Z10KerkerClient() {
    }

    public static Identifier tex(String naam) {
        return Guhs.id("textures/vadsrijk/zone10/kerker/" + naam + ".png");
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Z10KerkerRegistry.KNIPPERLICHT.get(), c -> new Baas<>(c, 1.3f, b -> b.geplofd() ? 1 : 0,
                    "vr_zone10_kerker_baas_knipperlicht", "vr_zone10_kerker_baas_knipperlicht_blij"));
            e.registerEntityRenderer(Z10KerkerRegistry.STUTREUS.get(), c -> new Baas<>(c, 1.5f, b -> b.geplofd() ? 1 : 0,
                    "vr_zone10_kerker_baas_stutreus", "vr_zone10_kerker_baas_stutreus_blij"));
            e.registerEntityRenderer(Z10KerkerRegistry.DIEPSTE_GAT.get(), c -> new Baas<>(c, 1.0f, b -> b.geplofd() ? 1 : 0,
                    "vr_zone10_kerker_baas_diepste_gat", "vr_zone10_kerker_baas_diepste_gat_blij"));
            e.registerEntityRenderer(Z10KerkerRegistry.DWAALLICHT.get(), c -> new Ding(c, 1f, d -> d.stand() == 1 ? 1 : 0,
                    new String[] {"vr_zone10_kerker_dwaallicht", "vr_zone10_kerker_dwaallicht_aan"}, new String[] {"vr_zone10_kerker_dwaallicht", "vr_zone10_kerker_dwaallicht_aan"}));
            e.registerEntityRenderer(Z10KerkerRegistry.LAMPHAAK.get(), c -> new Ding(c, 1f, "vr_zone10_kerker_lamphaak"));
            e.registerEntityRenderer(Z10KerkerRegistry.SCHEUR.get(), c -> new Ding(c, 1f, "vr_zone10_kerker_scheur"));
            e.registerEntityRenderer(Z10KerkerRegistry.ADER.get(), c -> new Ding(c, 1f, "vr_zone10_kerker_ader"));
            e.registerEntityRenderer(Z10KerkerRegistry.KAR.get(), c -> new Ding(c, 1f, "vr_zone10_kerker_kar"));
            e.registerEntityRenderer(Z10KerkerRegistry.POMP.get(), c -> new Ding(c, 1f, "vr_zone10_kerker_pomp"));
            e.registerEntityRenderer(Z10KerkerRegistry.KIEZELBAARD.get(), c -> new Ding(c, 1f, d -> Math.max(0, Math.min(2, d.stand())),
                    new String[] {"vr_zone10_kerker_kiezelbaard_knielt", "vr_zone10_kerker_kiezelbaard", "vr_zone10_kerker_kiezelbaard_warm"},
                    new String[] {"vr_zone10_kerker_kiezelbaard_knielt", "vr_zone10_kerker_kiezelbaard", "vr_zone10_kerker_kiezelbaard_warm"}));
            e.registerEntityRenderer(Z10KerkerRegistry.WORTELS.get(), c -> new Ding(c, 1f, d -> Z10Stand.Client.vlag(Z10Ids.VLAG_HART) ? 1 : 0,
                    new String[] {"vr_zone10_kerker_wortels", "vr_zone10_kerker_wortels_roze"}, new String[] {"vr_zone10_kerker_wortels", "vr_zone10_kerker_wortels_roze"}));
            e.registerEntityRenderer(Z10KerkerRegistry.RIT.get(), Rit::new);
        });
    }

    /** A model that follows a number: geo[stand] + tex[stand]; the animations are the first geo's. */
    static class StandModel<T extends GeoAnimatable> extends DefaultedEntityGeoModel<T> {
        private final String[] geo, tex;

        StandModel(String[] geo, String[] tex) {
            super(Guhs.id(geo[0]));
            this.geo = geo;
            this.tex = tex;
        }

        private int i(GeoRenderState state, int n) {
            return Math.max(0, Math.min(n - 1, state.getOrDefaultGeckolibData(STAND, 0)));
        }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return Guhs.id("entity/" + geo[i(state, geo.length)]);
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return tex(tex[i(state, tex.length)]);
        }
    }

    /** A boss with a happy model; Knipperlicht hidden in the dark, Het Diepste Gat shrinking. */
    static class Baas<T extends Z10KerkerBaas> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        private final Function<T, Integer> stand;

        Baas(EntityRendererProvider.Context ctx, float schaal, Function<T, Integer> stand, String... namen) {
            super(ctx, new StandModel<T>(namen, namen));
            this.stand = stand;
            withScale(schaal);
            withRenderLayer(new AutoGlowingGeoLayer<T, Void, LivingEntityRenderState>(this));
            this.shadowRadius = 1.2f;
        }

        @Override
        protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(T b) {
            return b.getBoundingBox().inflate(4);
        }

        @Override
        public void addRenderData(T b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(STAND, stand.apply(b));
            float s = 1;
            if (b instanceof Knipperlicht k && !k.zichtbaar()) {
                s = 0;
            } else if (b instanceof DiepsteGat g && !g.geplofd()) {
                s = 1.0f - g.grootte() * 0.12f;
            }
            state.addGeckolibData(SCHAAL, s);
        }

        @Override
        public void submit(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
            float s = state.getOrDefaultGeckolibData(SCHAAL, 1f);
            if (s <= 0.001f) {
                return;
            }
            poseStack.pushPose();
            if (s != 1) {
                poseStack.scale(s, 1, s);
            }
            super.submit(state, poseStack, collector, camera);
            poseStack.popPose();
        }
    }

    /** One of the objects or figures (Z3Doel). */
    static class Ding extends GeoEntityRenderer<Z3Doel, LivingEntityRenderState> {
        private final Function<Z3Doel, Integer> stand;

        Ding(EntityRendererProvider.Context ctx, float schaal, String naam) {
            this(ctx, schaal, d -> 0, new String[] {naam}, new String[] {naam});
        }

        Ding(EntityRendererProvider.Context ctx, float schaal, Function<Z3Doel, Integer> stand, String[] geo, String[] tex) {
            super(ctx, new StandModel<Z3Doel>(geo, tex));
            this.stand = stand;
            withScale(schaal);
            withRenderLayer(new AutoGlowingGeoLayer<Z3Doel, Void, LivingEntityRenderState>(this));
            this.shadowRadius = 0.4f;
        }

        @Override
        public void addRenderData(Z3Doel d, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(STAND, stand.apply(d));
        }
    }

    /** The vehicle of a ride (seat 0 only). */
    static class Rit extends GeoEntityRenderer<MijnRit, EntityRenderState> {
        static final String[] NAMEN = {"vr_zone10_kerker_lorrie", "vr_zone10_kerker_emmer", "vr_zone10_kerker_kooi", "vr_zone10_kerker_kooi"};

        Rit(EntityRendererProvider.Context ctx) {
            super(ctx, new StandModel<MijnRit>(NAMEN, NAMEN));
            this.shadowRadius = 0.6f;
        }

        @Override
        protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(MijnRit r) {
            return r.getBoundingBox().inflate(3);
        }

        @Override
        public void addRenderData(MijnRit r, @Nullable Void related, EntityRenderState state, float partialTick) {
            state.addGeckolibData(STAND, Math.floorMod(r.baan(), NAMEN.length));
            state.addGeckolibData(SCHAAL, r.toon() ? 1f : 0f);
        }

        @Override
        public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
            if (state.getOrDefaultGeckolibData(SCHAAL, 1f) <= 0.001f) {
                return;
            }
            super.submit(state, poseStack, collector, camera);
        }
    }
}
