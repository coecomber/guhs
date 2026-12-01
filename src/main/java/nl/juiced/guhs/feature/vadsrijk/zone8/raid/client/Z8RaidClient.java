package nl.juiced.guhs.feature.vadsrijk.zone8.raid.client;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.client.EconomieClient;
import nl.juiced.guhs.feature.vadsrijk.hud.client.HudIndeling;
import nl.juiced.guhs.feature.vadsrijk.zone8.raid.Brie;
import nl.juiced.guhs.feature.vadsrijk.zone8.raid.BurchtKnecht;
import nl.juiced.guhs.feature.vadsrijk.zone8.raid.RaidDecor;
import nl.juiced.guhs.feature.vadsrijk.zone8.raid.RaidDoel;
import nl.juiced.guhs.feature.vadsrijk.zone8.raid.Stempel;
import nl.juiced.guhs.feature.vadsrijk.zone8.raid.Streng;
import nl.juiced.guhs.feature.vadsrijk.zone8.raid.Z8RaidRegistry;

/**
 * Zone 8, slice raid, the client: the renderers (GeckoLib models from tools/vadsrijk/zone8/raid/modellen.py, written by
 * tools/features/vadsrijk_z8raid.py as {@code vr_z8raid_<model>}; textures in textures/vadsrijk/z8raid/) and the raid HUD.
 * A number in the render state picks model + texture of the things that change their look.
 */
public final class Z8RaidClient {
    private static final DataTicket<Integer> GETAL = DataTicket.create("guhs_vr_z8_getal", Integer.class);
    private static final String[] RIDDER = {"ridder_hert", "ridder_zwaan", "ridder_beer", "ridder_mika"};

    private Z8RaidClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z8RaidClient::renderers);
        Z8RaidHud.init();
        HudIndeling.registreer("z8raid", "vadsrijk.uhud.deel.z8raid", (w, h) -> nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud.standaardPlek("z8raid", w, h));
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/vadsrijk/z8raid/" + naam + ".png");
    }

    /** Model + texture by number: {@code modellen[i]} (geckolib entity model vr_z8raid_*), {@code texturen[i]}. */
    private static <T extends Entity & GeoAnimatable> DefaultedEntityGeoModel<T> model(String anims, String[] modellen, String[] texturen) {
        Identifier[] pad = new Identifier[modellen.length];
        for (int i = 0; i < modellen.length; i++) {
            pad[i] = new DefaultedEntityGeoModel<T>(Guhs.id("vr_z8raid_" + modellen[i])).getModelResource(null);
        }
        return new DefaultedEntityGeoModel<T>(Guhs.id("vr_z8raid_" + anims)) {
            private int i(GeoRenderState state, int n) {
                return Math.max(0, Math.min(n - 1, state == null ? 0 : state.getOrDefaultGeckolibData(GETAL, 0)));
            }

            @Override
            public Identifier getModelResource(GeoRenderState state) {
                return pad[i(state, pad.length)];
            }

            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                return tex(texturen[i(state, texturen.length)]);
            }
        };
    }

    private static <T extends Entity & GeoAnimatable> DefaultedEntityGeoModel<T> model(String naam) {
        return model(naam, new String[] {naam}, new String[] {naam});
    }

    static class Levend<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        private final float ruim;

        Levend(EntityRendererProvider.Context ctx, com.geckolib.model.GeoModel<T> m, float schaal, float schaduw, float ruim) {
            super(ctx, m);
            withScale(schaal);
            this.shadowRadius = schaduw;
            this.ruim = ruim;
        }

        @Override
        protected AABB getBoundingBoxForCulling(T e) {
            return super.getBoundingBoxForCulling(e).inflate(ruim);
        }
    }

    static class Los<T extends Entity & GeoAnimatable> extends GeoEntityRenderer<T, EntityRenderState> {
        private final float ruim;

        Los(EntityRendererProvider.Context ctx, com.geckolib.model.GeoModel<T> m, float schaal, float schaduw, float ruim) {
            super(ctx, m);
            withScale(schaal);
            this.shadowRadius = schaduw;
            this.ruim = ruim;
        }

        @Override
        protected AABB getBoundingBoxForCulling(T e) {
            return super.getBoundingBoxForCulling(e).inflate(ruim);
        }

        @Override
        public void addRenderData(T e, @Nullable Void related, EntityRenderState state, float partialTick) {
            state.addGeckolibData(DataTickets.ENTITY_BODY_YAW, Mth.rotLerp(partialTick, e.yRotO, e.getYRot()));
        }
    }

    /** An object of the raid: its look by {@code stand}. */
    static class Ding extends Levend<RaidDoel> {
        Ding(EntityRendererProvider.Context ctx, com.geckolib.model.GeoModel<RaidDoel> m, float schaal, float ruim) {
            super(ctx, m, schaal, 0, ruim);
        }

        @Override
        public void addRenderData(RaidDoel d, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(GETAL, getal(d.stand()));
        }

        int getal(int stand) {
            return stand;
        }
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Z8RaidRegistry.STEMPEL.get(), ctx -> new Levend<Stempel>(ctx, model("stempel"), 1.0f, 1.4f, 1));
        e.registerEntityRenderer(Z8RaidRegistry.STRENG.get(), ctx -> new Levend<Streng>(ctx, model("streng"), 1.15f, 1.4f, 1.5f));
        e.registerEntityRenderer(Z8RaidRegistry.BRIE.get(), ctx -> new Levend<Brie>(ctx, model("brie", new String[] {"brie", "brie_masker"}, new String[] {"brie", "brie_masker"}),
                1.25f, 1.0f, 2) {
            @Override
            public void addRenderData(Brie b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
                state.addGeckolibData(GETAL, b.masker() ? 1 : 0);
            }
        });
        e.registerEntityRenderer(Z8RaidRegistry.KNECHT.get(), ctx -> new Levend<BurchtKnecht>(ctx, model("knecht"), 0.95f, 0.5f, 1));
        e.registerEntityRenderer(Z8RaidRegistry.WIEL.get(), ctx -> new Ding(ctx, model("wiel", new String[] {"wiel", "wiel_geel"}, new String[] {"wiel", "wiel_geel"}), 3f, 8));
        e.registerEntityRenderer(Z8RaidRegistry.HENDEL.get(), ctx -> new Ding(ctx, model("hendel", new String[] {"hendel", "hendel_wandel"},
                new String[] {"hendel", "hendel_wandel"}), 1f, 1));
        e.registerEntityRenderer(Z8RaidRegistry.LOPER.get(), ctx -> new Ding(ctx, model("loper"), 0.9f, 1));
        e.registerEntityRenderer(Z8RaidRegistry.KANON.get(), ctx -> new Ding(ctx, model("kanon"), 1.1f, 1.5f));
        e.registerEntityRenderer(Z8RaidRegistry.RIDDER.get(), ctx -> new Ding(ctx, model("ridder", new String[] {"ridder"}, RIDDER), 1.0f, 1) {
            @Override
            int getal(int stand) {
                return stand >= 4 ? stand - 4 : stand;
            }
        });
        e.registerEntityRenderer(Z8RaidRegistry.SPRONG.get(), ctx -> new Ding(ctx, model("sprong", new String[] {"zwaan", "kabelpaal", "bram"},
                new String[] {"zwaan", "kabelpaal", "bram"}), 1.2f, 6));
        e.registerEntityRenderer(Z8RaidRegistry.PAARD.get(), ctx -> new EconomieClient.RijdierRenderer(ctx, RijdierSoort.RIDDERPAARD) {
            @Override
            protected AABB getBoundingBoxForCulling(nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity e2) {
                return super.getBoundingBoxForCulling(e2).inflate(2);
            }
        });
        String[] decor = new String[RaidDecor.SOORTEN.length];
        for (int i = 0; i < decor.length; i++) {
            decor[i] = "decor_" + RaidDecor.SOORTEN[i];
        }
        e.registerEntityRenderer(Z8RaidRegistry.DECOR.get(), ctx -> new Los<RaidDecor>(ctx, model("decor", decor, decor), 1.25f, 0, 6) {
            @Override
            public void addRenderData(RaidDecor d, @Nullable Void related, EntityRenderState state, float partialTick) {
                super.addRenderData(d, related, state, partialTick);
                state.addGeckolibData(GETAL, d.soort());
            }
        });
    }
}
