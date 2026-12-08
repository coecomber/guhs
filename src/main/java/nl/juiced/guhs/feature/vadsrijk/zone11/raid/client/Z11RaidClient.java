package nl.juiced.guhs.feature.vadsrijk.zone11.raid.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.hud.client.HudIndeling;
import nl.juiced.guhs.feature.vadsrijk.zone11.raid.Camembert;
import nl.juiced.guhs.feature.vadsrijk.zone11.raid.Grijper;
import nl.juiced.guhs.feature.vadsrijk.zone11.raid.HofDing;
import nl.juiced.guhs.feature.vadsrijk.zone11.raid.Mascarpone;
import nl.juiced.guhs.feature.vadsrijk.zone11.raid.Pecorino;
import nl.juiced.guhs.feature.vadsrijk.zone11.raid.Vinger;
import nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11RaidBaas;
import nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11RaidRegistry;

/**
 * Zone 11, slice raid: the client side. The bosses and the Grijper are GeckoLib models (tools/vadsrijk/zone11/raid/modellen.py, written by
 * tools/features/vadsrijk_zone11_raid.py as {@code vr_zone11_raid_<model>}; textures in textures/vadsrijk/zone11raid/; a cheered-up boss switches
 * to its melted / sitting model and that model's own animations); the Vingers use their existing models of zones 3, 6, 7, 8 and 10 (their
 * happy looks); the things of the court (baskets, booths, stamp posts, hooters, stoves, flowers, Brie's soldiers, the hollow guhs, Edammer's
 * desk) are drawn with vanilla block models ({@link Blokken}); the HUD is {@link Z11RaidHud}.
 */
public final class Z11RaidClient {
    private static final DataTicket<Integer> GETAL = DataTicket.create("guhs_vr_zone11raid_getal", Integer.class);
    private static final DataTicket<Integer> SOORT = DataTicket.create("guhs_vr_zone11raid_soort", Integer.class);
    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();

    private Z11RaidClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z11RaidClient::renderers);
        Z11RaidHud.init();
        HudIndeling.registreer("zone11raid", "vadsrijk.uhud.deel.zone11raid",
                (w, h) -> nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud.standaardPlek("zone11raid", w, h));
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/vadsrijk/zone11raid/" + naam + ".png");
    }

    /** Model, texture AND animations by number (0 = the boss, 1 = cheered up: melted / sitting). */
    private static <T extends LivingEntity & GeoAnimatable> DefaultedEntityGeoModel<T> model(String[] modellen) {
        Identifier[] pad = new Identifier[modellen.length], ani = new Identifier[modellen.length];
        for (int i = 0; i < modellen.length; i++) {
            DefaultedEntityGeoModel<T> d = new DefaultedEntityGeoModel<T>(Guhs.id("vr_zone11_raid_" + modellen[i]));
            pad[i] = d.getModelResource(null);
            ani[i] = Guhs.id("entity/vr_zone11_raid_" + modellen[i]);
        }
        return new DefaultedEntityGeoModel<T>(Guhs.id("vr_zone11_raid_" + modellen[0])) {
            private int i(@Nullable GeoRenderState state) {
                return Math.max(0, Math.min(pad.length - 1, state == null ? 0 : state.getOrDefaultGeckolibData(GETAL, 0)));
            }

            @Override
            public Identifier getModelResource(GeoRenderState state) {
                return pad[i(state)];
            }

            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                return tex(modellen[i(state)]);
            }

            @Override
            public Identifier getAnimationResource(T e) {
                return ani[e instanceof Z11RaidBaas b && b.geplofd() ? Math.min(1, ani.length - 1) : 0];
            }
        };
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

        @Override
        public void addRenderData(T e, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(GETAL, e instanceof Z11RaidBaas b && b.geplofd() && !(e instanceof Grijper) ? 1 : 0);
        }
    }

    // ---- the Vingers: their existing models -------------------------------------------------------------------------------------

    /** {model, texture, animations, scale} per Vinger (see Vinger.NAMEN); the second texture = his look after the rescue (Piepvel). */
    static final String[][] VINGERS = {
            {"entity/vr_z6raid_baas_ringeling", "textures/vadsrijk/z6raid/ringeling_blij.png", "entity/vr_z6raid_baas_ringeling", "0.8"},
            {"entity/vr_z7_baas_wijsneus", "textures/vadsrijk/z7raid/wijsneus_blij.png", "entity/vr_z7_baas_wijsneus", "0.8"},
            {"entity/vr_z8raid_brie", "textures/vadsrijk/z8raid/brie.png", "entity/vr_z8raid_brie", "0.8"},
            {"entity/vr_z3_baas_piepvel", "textures/vadsrijk/z3bazen/piepvel.png", "entity/vr_z3_baas_piepvel", "1.0"},
            {"entity/vr_zone10_raid_drukduim_blij", "textures/vadsrijk/zone10raid/drukduim_blij.png", "entity/vr_zone10_raid_drukduim", "0.9"}};

    static class VingerRenderer extends GeoEntityRenderer<Vinger, EntityRenderState> {
        VingerRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DefaultedEntityGeoModel<Vinger>(Guhs.id("vr_z3_baas_piepvel")) {
                private int s(@Nullable GeoRenderState state) {
                    return Math.max(0, Math.min(VINGERS.length - 1, state == null ? 0 : state.getOrDefaultGeckolibData(SOORT, 0)));
                }

                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return Guhs.id(VINGERS[s(state)][0]);
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    int s = s(state);
                    if (s == Vinger.PIEPVEL && state.getOrDefaultGeckolibData(GETAL, 0) == 1) {
                        return Guhs.id("textures/vadsrijk/z3bazen/piepvel_sokken.png");
                    }
                    return Guhs.id(VINGERS[s][1]);
                }

                @Override
                public Identifier getAnimationResource(Vinger v) {
                    return Guhs.id(VINGERS[Math.max(0, Math.min(VINGERS.length - 1, v.soort()))][2]);
                }
            });
            this.shadowRadius = 0.5f;
        }

        @Override
        public void addRenderData(Vinger v, @Nullable Void related, EntityRenderState state, float partialTick) {
            state.addGeckolibData(SOORT, v.soort());
            state.addGeckolibData(GETAL, v.vrij() ? 1 : 0);
        }

        @Override
        protected AABB getBoundingBoxForCulling(Vinger e) {
            return super.getBoundingBoxForCulling(e).inflate(3);
        }
    }

    // ---- things drawn from block models -----------------------------------------------------------------------------------------

    /** One block model, moved / turned / stretched: (x, y, z) = the middle of its bottom, relative to the entity. */
    record Deel(BlockState blok, float x, float y, float z, float sx, float sy, float sz, float draaiY, float draaiX) {
        static Deel van(BlockState b, double x, double y, double z, double sx, double sy, double sz) {
            return new Deel(b, (float) x, (float) y, (float) z, (float) sx, (float) sy, (float) sz, 0, 0);
        }
    }

    static class BlokState extends EntityRenderState {
        final List<Deel> delen = new ArrayList<>();
        final List<BlockModelRenderState> modellen = new ArrayList<>();
        float yaw;
    }

    interface Vorm<T> {
        void vorm(T e, float pt, List<Deel> uit);
    }

    static class Blokken<T extends Entity> extends EntityRenderer<T, BlokState> {
        private final BlockModelResolver blocks;
        private final Vorm<T> vorm;
        private final double ruim;

        Blokken(EntityRendererProvider.Context ctx, Vorm<T> vorm, float schaduw, double ruim) {
            super(ctx);
            this.blocks = ctx.getBlockModelResolver();
            this.vorm = vorm;
            this.shadowRadius = schaduw;
            this.ruim = ruim;
        }

        @Override
        public BlokState createRenderState() {
            return new BlokState();
        }

        @Override
        protected AABB getBoundingBoxForCulling(T e) {
            return super.getBoundingBoxForCulling(e).inflate(ruim);
        }

        @Override
        public void extractRenderState(T e, BlokState state, float pt) {
            super.extractRenderState(e, state, pt);
            state.yaw = Mth.lerp(pt, e.yRotO, e.getYRot());
            state.delen.clear();
            vorm.vorm(e, pt, state.delen);
            while (state.modellen.size() < state.delen.size()) {
                state.modellen.add(new BlockModelRenderState());
            }
            for (int i = 0; i < state.delen.size(); i++) {
                blocks.update(state.modellen.get(i), state.delen.get(i).blok(), DISPLAY);
            }
        }

        @Override
        public void submit(BlokState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-state.yaw));
            for (int i = 0; i < state.delen.size(); i++) {
                Deel d = state.delen.get(i);
                BlockModelRenderState m = state.modellen.get(i);
                if (m.isEmpty()) {
                    continue;
                }
                pose.pushPose();
                pose.translate(d.x(), d.y(), d.z());
                if (d.draaiY() != 0) {
                    pose.mulPose(Axis.YP.rotationDegrees(d.draaiY()));
                }
                if (d.draaiX() != 0) {
                    pose.mulPose(Axis.XP.rotationDegrees(d.draaiX()));
                }
                pose.scale(d.sx(), d.sy(), d.sz());
                pose.translate(-0.5, 0, -0.5);
                m.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
                pose.popPose();
            }
            pose.popPose();
            super.submit(state, pose, collector, camera);
        }
    }

    private static final BlockState[] KLEUR = {Blocks.RED_CONCRETE.defaultBlockState(), Blocks.YELLOW_CONCRETE.defaultBlockState(),
            Blocks.BLUE_CONCRETE.defaultBlockState(), Blocks.LIME_CONCRETE.defaultBlockState()};
    private static final BlockState[] GLAS = {Blocks.RED_STAINED_GLASS.defaultBlockState(), Blocks.YELLOW_STAINED_GLASS.defaultBlockState(),
            Blocks.BLUE_STAINED_GLASS.defaultBlockState(), Blocks.LIME_STAINED_GLASS.defaultBlockState()};

    static void ding(HofDing d, float pt, List<Deel> uit) {
        float st = d.stand();
        float t = d.tickCount + pt;
        switch (d.soort()) {
            case HofDing.MAND -> {   // Hendel's Geefmandje: a wicker basket with a cookie, a sock and a flower
                uit.add(Deel.van(Blocks.STRIPPED_OAK_WOOD.defaultBlockState(), 0, 0, 0, 1.0, 0.55, 1.0));
                uit.add(Deel.van(Blocks.BROWN_WOOL.defaultBlockState(), -0.22, 0.55, -0.1, 0.32, 0.12, 0.32));
                uit.add(Deel.van(Blocks.RED_WOOL.defaultBlockState(), 0.2, 0.55, 0.15, 0.22, 0.3, 0.14));
                uit.add(Deel.van(Blocks.PINK_TULIP.defaultBlockState(), 0.05, 0.55, -0.25, 0.6, 0.6, 0.6));
            }
            case HofDing.LOKET -> {   // a sign over the booth's window in its colour, a pile of forms
                BlockState k = KLEUR[Math.floorMod(d.nr(), 4)];
                uit.add(Deel.van(Blocks.SPRUCE_PLANKS.defaultBlockState(), 0, 0, 0, 1.2, 1.0, 0.6));
                uit.add(Deel.van(Blocks.WHITE_CONCRETE.defaultBlockState(), 0, 1.0, 0, 0.5, 0.12, 0.4));
                uit.add(Deel.van(k, 0, 1.8, 0, 1.0, 0.35, 0.12));
                uit.add(Deel.van(GLAS[Math.floorMod(d.nr(), 4)], 0, 1.6, 0, 0.3, 0.3, 0.3));
            }
            case HofDing.PAAL -> {   // a stamp post: a brass post with the shape on top
                uit.add(Deel.van(Blocks.WAXED_CUT_COPPER.defaultBlockState(), 0, 0, 0, 0.35, 1.1, 0.35));
                BlockState s = Blocks.QUARTZ_BLOCK.defaultBlockState();
                switch (Math.floorMod(d.nr(), 4)) {
                    case 0 -> uit.add(new Deel(s, 0, 1.1f, 0, 0.5f, 0.18f, 0.5f, t * 2, 0));                 // round (a turning disc)
                    case 1 -> uit.add(Deel.van(s, 0, 1.1, 0, 0.55, 0.18, 0.55));                           // square
                    case 2 -> {                                                                           // triangle
                        uit.add(Deel.van(s, 0, 1.1, 0, 0.6, 0.12, 0.2));
                        uit.add(Deel.van(s, 0, 1.22, 0, 0.36, 0.12, 0.2));
                        uit.add(Deel.van(s, 0, 1.34, 0, 0.14, 0.12, 0.2));
                    }
                    default -> {                                                                          // star
                        uit.add(new Deel(s, 0, 1.1f, 0, 0.6f, 0.15f, 0.15f, 0, 0));
                        uit.add(new Deel(s, 0, 1.1f, 0, 0.6f, 0.15f, 0.15f, 60, 0));
                        uit.add(new Deel(s, 0, 1.1f, 0, 0.6f, 0.15f, 0.15f, 120, 0));
                    }
                }
            }
            case HofDing.TOETER -> {   // a brass horn on a stand: pointed at = purple ring, talking = it shakes
                float schud = st >= 1 ? Mth.sin(t * 1.3f) * 6 : 0;
                uit.add(Deel.van(Blocks.DARK_OAK_FENCE.defaultBlockState(), 0, 0, 0, 0.6, 1.4, 0.6));
                uit.add(new Deel(Blocks.WAXED_COPPER_BLOCK.defaultBlockState(), 0, 1.4f, 0, 0.5f, 0.5f, 0.5f, schud, 0));
                uit.add(new Deel(Blocks.WAXED_CUT_COPPER.defaultBlockState(), 0, 1.5f, 0.45f, 0.9f, 0.9f, 0.4f, schud, 0));
                if (st >= 0.4f && st < 1) {
                    uit.add(Deel.van(Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), 0, 2.1, 0, 0.3, 0.3, 0.3));
                } else if (st >= 1) {
                    uit.add(Deel.van(Blocks.REDSTONE_BLOCK.defaultBlockState(), 0, 2.1, 0, 0.3, 0.3, 0.3));
                }
            }
            case HofDing.KOMFOOR -> {
                uit.add(Deel.van(Blocks.BLAST_FURNACE.defaultBlockState(), 0, 0, 0, 0.9, 0.9, 0.9));
                uit.add(Deel.van(Blocks.CAMPFIRE.defaultBlockState(), 0, 0.9, 0, 0.6, 0.4, 0.6));
            }
            case HofDing.BLOEM -> {   // a flower on the floor; a safe one stands on a little moss mat
                if (st >= 1) {
                    uit.add(Deel.van(Blocks.MOSS_CARPET.defaultBlockState(), 0, 0, 0, 1.4, 1, 1.4));
                }
                uit.add(Deel.van(Blocks.PINK_TULIP.defaultBlockState(), 0, 0.05, 0, 1, 1, 1));
            }
            case HofDing.SOLDAAT -> {   // Brie's army: little stone soldiers marching (the fifth: the cheese horn)
                if (d.nr() == 4) {
                    uit.add(Deel.van(Blocks.YELLOW_CONCRETE.defaultBlockState(), 0, 0, 0, 0.5, 0.5, 0.5));
                    uit.add(new Deel(Blocks.WAXED_CUT_COPPER.defaultBlockState(), 0, 0.5f, 0, 0.3f, 0.7f, 0.3f, 0, 30));
                } else {
                    float stap = Mth.sin(t * 0.6f) * 0.08f;
                    uit.add(Deel.van(Blocks.STONE.defaultBlockState(), 0, stap + 0.4, 0, 0.45, 0.6, 0.3));
                    uit.add(Deel.van(Blocks.STONE_BRICKS.defaultBlockState(), 0, stap + 1.0, 0, 0.32, 0.32, 0.32));
                    uit.add(Deel.van(Blocks.POLISHED_ANDESITE.defaultBlockState(), 0, 0, 0.08f, 0.12, 0.42, 0.12));
                    uit.add(Deel.van(Blocks.POLISHED_ANDESITE.defaultBlockState(), 0, 0, -0.08f, 0.12, 0.42, 0.12));
                    uit.add(new Deel(Blocks.IRON_BARS.defaultBlockState(), 0.25f, stap + 0.5f, 0, 0.08f, 1.0f, 0.08f, 0, 0));
                }
            }
            case HofDing.HOLLE_GUH -> {   // a hollow guh in the queue: pale and see-through (glass), a grey scarf
                uit.add(Deel.van(Blocks.WHITE_STAINED_GLASS.defaultBlockState(), 0, 0, 0, 0.8, 0.8, 0.8));
                uit.add(Deel.van(Blocks.LIGHT_GRAY_STAINED_GLASS.defaultBlockState(), 0, 0.8, 0, 0.55, 0.4, 0.55));
                uit.add(Deel.van(Blocks.GRAY_WOOL.defaultBlockState(), 0, 0.72, 0, 0.84, 0.1, 0.84));
                if (st >= 1) {
                    uit.add(Deel.van(Blocks.PINK_WOOL.defaultBlockState(), 0, 1.2, 0, 0.15, 0.15, 0.15));
                }
            }
            case HofDing.EDAMMER -> {   // the loket of Rijbewaarder Edammer-de-Oudere: a desk, a stamp, a bell, a ticket roll
                uit.add(Deel.van(Blocks.DARK_OAK_PLANKS.defaultBlockState(), 0, 0, 0, 1.4, 1.0, 0.8));
                uit.add(Deel.van(Blocks.RED_CONCRETE.defaultBlockState(), -0.35, 1.0, 0, 0.25, 0.25, 0.25));
                uit.add(Deel.van(Blocks.GOLD_BLOCK.defaultBlockState(), 0.35, 1.0, 0, 0.2, 0.15, 0.2));
                uit.add(Deel.van(Blocks.WHITE_WOOL.defaultBlockState(), 0, 1.0, 0.25, 0.3, 0.2, 0.2));
                uit.add(Deel.van(Blocks.YELLOW_TERRACOTTA.defaultBlockState(), 0, 1.0, -0.6, 0.6, 0.9, 0.6));   // Edammer himself: a round yellow Mika
                uit.add(Deel.van(Blocks.YELLOW_TERRACOTTA.defaultBlockState(), 0, 1.9, -0.6, 0.45, 0.4, 0.45));
            }
            default -> {
            }
        }
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Z11RaidRegistry.CAMEMBERT.get(), ctx -> new Levend<Camembert>(ctx, model(new String[] {"camembert", "camembert_gesmolten"}), 1.0f, 0.7f, 1));
        e.registerEntityRenderer(Z11RaidRegistry.MASCARPONE.get(), ctx -> new Levend<Mascarpone>(ctx, model(new String[] {"mascarpone", "mascarpone_zit"}), 1.0f, 0.7f, 1));
        e.registerEntityRenderer(Z11RaidRegistry.PECORINO.get(), ctx -> new Levend<Pecorino>(ctx, model(new String[] {"pecorino", "pecorino_zit"}), 1.0f, 0.8f, 3));
        e.registerEntityRenderer(Z11RaidRegistry.GRIJPER.get(), ctx -> new Levend<Grijper>(ctx, model(new String[] {"grijper"}), 1.0f, 0.5f, 1.5f));
        e.registerEntityRenderer(Z11RaidRegistry.VINGER.get(), VingerRenderer::new);
        e.registerEntityRenderer(Z11RaidRegistry.DING.get(), ctx -> new Blokken<HofDing>(ctx, Z11RaidClient::ding, 0.4f, 1));
    }
}
