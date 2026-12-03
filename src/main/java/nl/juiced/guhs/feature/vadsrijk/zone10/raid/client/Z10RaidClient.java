package nl.juiced.guhs.feature.vadsrijk.zone10.raid.client;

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
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Buiskoker;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Drukduim;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Knarsbeen;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Kussen;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Kwark;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Pers;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Persknecht;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.RaidDing;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10RaidRegistry;

/**
 * Zone 10, slice raid: the client side. The bosses and the Persknechten are GeckoLib models (tools/vadsrijk/zone10/raid/modellen.py, written by
 * tools/features/vadsrijk_zone10_raid.py as {@code vr_zone10_raid_<model>}; textures in textures/vadsrijk/zone10raid/); the things of the Pers
 * (cushions, baskets, valves, crates, crystals, brakes, the presses, the capsules) are drawn with vanilla block models ({@link Blokken}); the HUD
 * is {@link Z10RaidHud}.
 */
public final class Z10RaidClient {
    private static final DataTicket<Integer> GETAL = DataTicket.create("guhs_vr_zone10raid_getal", Integer.class);
    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();

    private Z10RaidClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z10RaidClient::renderers);
        Z10RaidHud.init();
        HudIndeling.registreer("zone10raid", "vadsrijk.uhud.deel.zone10raid",
                (w, h) -> nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud.standaardPlek("zone10raid", w, h));
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/vadsrijk/zone10raid/" + naam + ".png");
    }

    /** Model + texture by number: {@code modellen[i]} (geckolib entity model vr_zone10_raid_*), {@code texturen[i]}. */
    private static <T extends Entity & GeoAnimatable> DefaultedEntityGeoModel<T> model(String anims, String[] modellen) {
        Identifier[] pad = new Identifier[modellen.length];
        for (int i = 0; i < modellen.length; i++) {
            pad[i] = new DefaultedEntityGeoModel<T>(Guhs.id("vr_zone10_raid_" + modellen[i])).getModelResource(null);
        }
        return new DefaultedEntityGeoModel<T>(Guhs.id("vr_zone10_raid_" + anims)) {
            private int i(GeoRenderState state) {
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

    private static final BlockState[] WOL = {Blocks.PINK_WOOL.defaultBlockState(), Blocks.LIME_WOOL.defaultBlockState(), Blocks.YELLOW_WOOL.defaultBlockState(),
            Blocks.MAGENTA_WOOL.defaultBlockState()};

    static void kussen(Kussen k, float pt, List<Deel> uit) {
        BlockState w = WOL[Math.floorMod(k.kleur(), WOL.length)];
        if (k.plat()) {
            uit.add(Deel.van(w, 0, 0, 0, 1.7, 0.12, 1.7));
            return;
        }
        uit.add(Deel.van(w, 0, 0, 0, 1.4, 0.42, 1.4));
        uit.add(Deel.van(w, 0, 0.36, 0, 1.15, 0.12, 1.15));
        for (int sx : new int[] {-1, 1}) {   // the four tassels
            for (int sz : new int[] {-1, 1}) {
                uit.add(Deel.van(Blocks.WHITE_WOOL.defaultBlockState(), sx * 0.72, 0.12, sz * 0.72, 0.16, 0.16, 0.16));
            }
        }
    }

    static void ding(RaidDing d, float pt, List<Deel> uit) {
        float st = d.stand();
        switch (d.soort()) {
            case RaidDing.MAND -> {
                uit.add(Deel.van(Blocks.BARREL.defaultBlockState(), 0, 0, 0, 1.1, 0.7, 1.1));
                uit.add(Deel.van(Blocks.PINK_WOOL.defaultBlockState(), 0, 0.7, 0, 0.95, 0.35, 0.95));
                uit.add(Deel.van(Blocks.LIME_WOOL.defaultBlockState(), 0.1, 1.0, -0.05, 0.8, 0.25, 0.8));
            }
            case RaidDing.VENTIEL -> {
                uit.add(Deel.van(Blocks.WAXED_EXPOSED_COPPER.defaultBlockState(), 0, 0, 0, 0.55, 1.1, 0.55));
                BlockState wiel = st >= 1 ? Blocks.LIME_CONCRETE.defaultBlockState() : Blocks.RED_CONCRETE.defaultBlockState();
                float hoek = st * 720 + (st >= 1 ? 0 : (d.tickCount + pt) * 0.5f);
                uit.add(new Deel(wiel, 0, 1.1f, 0, 1.25f, 0.14f, 0.25f, hoek, 0));
                uit.add(new Deel(wiel, 0, 1.1f, 0, 0.25f, 0.14f, 1.25f, hoek, 0));
                uit.add(Deel.van(Blocks.IRON_BLOCK.defaultBlockState(), 0, 1.05, 0, 0.3, 0.25, 0.3));
            }
            case RaidDing.KRAT -> {
                uit.add(Deel.van(Blocks.SPRUCE_PLANKS.defaultBlockState(), 0, 0, 0, 1.0, 0.8, 1.0));
                for (int i = 0; i < 4; i++) {
                    uit.add(new Deel(Blocks.PINK_GLAZED_TERRACOTTA.defaultBlockState(), (i % 2) * 0.4f - 0.2f, 0.8f, (i / 2) * 0.4f - 0.2f, 0.32f, 0.28f, 0.32f, i * 30, 0));
                }
            }
            case RaidDing.KRISTAL -> {
                if (st >= 1) {
                    uit.add(new Deel(Blocks.PINK_GLAZED_TERRACOTTA.defaultBlockState(), 0, 0, 0, 0.55f, 0.4f, 0.55f, 20, 0));
                } else {
                    float s = (d.tickCount + pt) * 2;
                    uit.add(new Deel(Blocks.TUFF.defaultBlockState(), 0, 0, 0, 0.5f, 0.75f, 0.5f, 45 + s * 0.1f, 0));
                    uit.add(new Deel(Blocks.CALCITE.defaultBlockState(), 0.15f, 0, 0.1f, 0.25f, 0.5f, 0.25f, 30, 0));
                }
            }
            case RaidDing.REM -> {
                uit.add(Deel.van(Blocks.IRON_BLOCK.defaultBlockState(), 0, 0, 0, 0.5, 1.2, 0.5));
                uit.add(new Deel(Blocks.RED_CONCRETE.defaultBlockState(), 0, 1.15f, 0, 0.2f, 0.9f, 0.2f, 0, -10 - 70 * st));
                uit.add(new Deel(Blocks.YELLOW_CONCRETE.defaultBlockState(), 0, 1.15f, 0, 0.6f, 0.08f, 0.6f, 45, 0));
            }
            default -> {
            }
        }
    }

    /** A press: iron in tiles of up to 4 blocks (no stretched texture over 50 blocks), a dark thumbprint pad underneath. */
    static void pers(Pers p, float pt, List<Deel> uit) {
        float b = p.breed(), dp = p.diep(), dk = p.dik();
        BlockState ijzer = p.look() == Pers.PLAAT ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.IRON_BLOCK.defaultBlockState();
        int nx = Math.max(1, (int) Math.ceil(b / 4f)), nz = Math.max(1, (int) Math.ceil(dp / 4f));
        float tx = b / nx, tz = dp / nz;
        for (int i = 0; i < nx; i++) {
            for (int k = 0; k < nz; k++) {
                float x = -b / 2 + tx * (i + 0.5f), z = -dp / 2 + tz * (k + 0.5f);
                uit.add(new Deel(ijzer, x, 0.3f, z, tx, dk - 0.3f, tz, 0, 0));
                uit.add(new Deel(Blocks.POLISHED_BLACKSTONE.defaultBlockState(), x, 0, z, tx * 0.96f, 0.3f, tz * 0.96f, 0, 0));
            }
        }
    }

    static void koker(Buiskoker k, float pt, List<Deel> uit) {
        uit.add(Deel.van(Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), 0, 0, 0, 1.3, 2.2, 1.3));
        uit.add(Deel.van(Blocks.WAXED_COPPER_BLOCK.defaultBlockState(), 0, -0.1, 0, 1.4, 0.2, 1.4));
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Z10RaidRegistry.DRUKDUIM.get(), ctx -> new Levend<Drukduim>(ctx, model("drukduim", new String[] {"drukduim", "drukduim_blij"}),
                1.0f, 2.2f, 4) {
            @Override
            public void addRenderData(Drukduim d, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
                state.addGeckolibData(GETAL, d.geplofd() ? 1 : 0);
            }
        });
        e.registerEntityRenderer(Z10RaidRegistry.KNARSBEEN.get(), ctx -> new Levend<Knarsbeen>(ctx, model("knarsbeen", new String[] {"knarsbeen"}), 1.0f, 0.7f, 1.5f));
        e.registerEntityRenderer(Z10RaidRegistry.KWARK.get(), ctx -> new Levend<Kwark>(ctx, model("kwark", new String[] {"kwark"}), 1.0f, 0.4f, 1));
        e.registerEntityRenderer(Z10RaidRegistry.KNECHT.get(), ctx -> new Levend<Persknecht>(ctx, model("persknecht", new String[] {"persknecht"}), 0.95f, 0.5f, 1));
        e.registerEntityRenderer(Z10RaidRegistry.KUSSEN.get(), ctx -> new Blokken<Kussen>(ctx, Z10RaidClient::kussen, 0.6f, 0.5));
        e.registerEntityRenderer(Z10RaidRegistry.DING.get(), ctx -> new Blokken<RaidDing>(ctx, Z10RaidClient::ding, 0.4f, 1));
        e.registerEntityRenderer(Z10RaidRegistry.PERS.get(), ctx -> new Blokken<Pers>(ctx, Z10RaidClient::pers, 0f, 30));
        e.registerEntityRenderer(Z10RaidRegistry.KOKER.get(), ctx -> new Blokken<Buiskoker>(ctx, Z10RaidClient::koker, 0f, 1));
    }
}
