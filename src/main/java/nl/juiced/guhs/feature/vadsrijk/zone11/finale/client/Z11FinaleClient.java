package nl.juiced.guhs.feature.vadsrijk.zone11.finale.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11FinaleDing;
import nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11FinaleKeizer;
import nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11FinaleKom;
import nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11FinaleRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11Figuur;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Zone 11, slice finale: the client side. The Keizer (GeckoLib {@code vr_zone11_finale_keizer} at 5x, the head ~17 blocks: the approved model A;
 * {@code _open} = the paw open in fase 4; his red eyes glow full bright as the telegraph: {@code _ogen}, or one eye in the world: {@code _oog}),
 * the figures (the Keizer in the scenes and his head in the world, the kitten, Vahoegje grown, Vahoegnir), the things of the Schaal drawn from
 * block models (valves, hoses, mirrors, lanterns, warm spots, the Oog, the filling, the basket, the paws), and the HUD + scene panels
 * ({@link Z11FinaleHud}). Models: tools/features/vadsrijk_zone11_finale.py.
 */
public final class Z11FinaleClient {
    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();
    private static final DataTicket<Integer> GLOED = DataTicket.create("guhs_vr_zone11finale_gloed", Integer.class);
    private static final DataTicket<Boolean> OPEN = DataTicket.create("guhs_vr_zone11finale_open", Boolean.class);
    private static final DataTicket<Float> SCHAAL = DataTicket.create("guhs_vr_zone11finale_schaal", Float.class);
    private static final DataTicket<Integer> SOORT = DataTicket.create("guhs_vr_zone11finale_soort", Integer.class);
    public static final float KEIZER_SCHAAL = 5f;

    private Z11FinaleClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z11FinaleClient::renderers);
        Z11FinaleHud.init();
        nl.juiced.guhs.feature.vadsrijk.hud.client.HudIndeling.registreer("zone11finale", "vadsrijk.uhud.deel.zone11finale",
                (w, h) -> nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud.standaardPlek("zone11finale", w, h));
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/entity/" + naam + ".png");
    }

    static Identifier model(String id) {
        return new DefaultedEntityGeoModel<Z11Figuur>(Guhs.id(id)).getModelResource(null);
    }

    static Identifier anim(String id) {
        return new DefaultedEntityGeoModel<Z11Figuur>(Guhs.id(id)).getAnimationResource(null);
    }

    // ---- the Keizer (the boss) ---------------------------------------------------------------------------------------------------

    static class KeizerRenderer extends GeoEntityRenderer<Z11FinaleKeizer, LivingEntityRenderState> {
        KeizerRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DefaultedEntityGeoModel<Z11FinaleKeizer>(Guhs.id("vr_zone11_finale_keizer")) {
                private final Identifier open = model("vr_zone11_finale_keizer_open");

                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return Boolean.TRUE.equals(state.getOrDefaultGeckolibData(OPEN, false)) ? open : super.getModelResource(state);
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return tex(Boolean.TRUE.equals(state.getOrDefaultGeckolibData(OPEN, false)) ? "vr_zone11_finale_keizer_open" : "vr_zone11_finale_keizer");
                }
            });
            withScale(KEIZER_SCHAAL);
            this.shadowRadius = 6f;
            withRenderLayer(new com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer<Z11FinaleKeizer, Void, LivingEntityRenderState>(this) {
                @Nullable
                @Override
                protected net.minecraft.client.renderer.rendertype.RenderType getRenderType(LivingEntityRenderState state) {
                    Integer g = state.getOrDefaultGeckolibData(GLOED, 0);
                    return g == null || g == 0 || Boolean.TRUE.equals(state.getOrDefaultGeckolibData(OPEN, false)) ? null
                            : nl.juiced.guhs.client.GuhRenderTypes.eyes(tex("vr_zone11_finale_keizer_ogen"));
                }
            });
        }

        @Override
        public void addRenderData(Z11FinaleKeizer k, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(GLOED, k.gloed());
            state.addGeckolibData(OPEN, "leg".equals(k.houding()));
        }

        @Override
        protected AABB getBoundingBoxForCulling(Z11FinaleKeizer e) {
            return super.getBoundingBoxForCulling(e).inflate(20);
        }
    }

    // ---- the figures ----------------------------------------------------------------------------------------------------------------

    static class FiguurRenderer extends GeoEntityRenderer<Z11Figuur, EntityRenderState> {
        FiguurRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DefaultedEntityGeoModel<Z11Figuur>(Guhs.id("vr_zone11_finale_keizer")) {
                private final Identifier[] modellen = {model("vr_zone11_finale_keizer"), model("vr_zone11_finale_keizer"), model("vr_zone11_finale_katje"),
                        model("vr_eco_vahoegje"), model("vadsrijk/wezens/draak")};
                private final Identifier[] anims = {anim("vr_zone11_finale_keizer"), anim("vr_zone11_finale_keizer"), anim("vr_zone11_finale_katje"),
                        anim("vr_eco_vahoegje"), Guhs.id("entity/vr_z3_baas_vahoegnir")};
                private final Identifier[] texturen = {tex("vr_zone11_finale_keizer"), tex("vr_zone11_finale_keizer"), tex("vr_zone11_finale_katje"),
                        tex("vr_eco_vahoegje"), Guhs.id("textures/vadsrijk/z3bazen/vahoegnir_5.png")};

                private int i(GeoRenderState state) {
                    Integer s = state == null ? null : state.getOrDefaultGeckolibData(SOORT, 0);
                    return Mth.clamp(s == null ? 0 : s, 0, modellen.length - 1);
                }

                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return modellen[i(state)];
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return texturen[i(state)];
                }

                @Override
                public Identifier getAnimationResource(Z11Figuur f) {
                    return anims[Mth.clamp(f == null ? 0 : f.soort(), 0, anims.length - 1)];
                }
            });
            this.shadowRadius = 0.4f;
            withRenderLayer(new com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer<Z11Figuur, Void, EntityRenderState>(this) {
                @Nullable
                @Override
                protected net.minecraft.client.renderer.rendertype.RenderType getRenderType(EntityRenderState state) {
                    Integer g = state.getOrDefaultGeckolibData(GLOED, 0);
                    Integer s = state.getOrDefaultGeckolibData(SOORT, 0);
                    if (g == null || g == 0 || s == null || s > Z11Figuur.KOP) {
                        return null;
                    }
                    return nl.juiced.guhs.client.GuhRenderTypes.eyes(tex(g == 2 ? "vr_zone11_finale_keizer_oog" : "vr_zone11_finale_keizer_ogen"));
                }
            });
        }

        @Override
        public void addRenderData(Z11Figuur f, @Nullable Void related, EntityRenderState state, float partialTick) {
            state.addGeckolibData(SOORT, f.soort());
            state.addGeckolibData(GLOED, f.gloed());
            float basis = switch (f.soort()) {
                case Z11Figuur.KEIZER, Z11Figuur.KOP -> KEIZER_SCHAAL;
                case Z11Figuur.KATJE -> 0.6f;
                case Z11Figuur.VAHOEGNIR -> 1.6f;
                default -> 1f;
            };
            state.addGeckolibData(SCHAAL, basis * f.schaal());
            state.addGeckolibData(com.geckolib.constant.DataTickets.ENTITY_BODY_YAW, Mth.rotLerp(partialTick, f.yRotO, f.getYRot()));
        }

        @Override
        public void scaleModelForRender(RenderPassInfo<EntityRenderState> info, float w, float h) {
            float s = info.getOrDefaultGeckolibData(SCHAAL, 1f);
            super.scaleModelForRender(info, w * s, h * s);
        }

        @Override
        protected AABB getBoundingBoxForCulling(Z11Figuur e) {
            return e.getBoundingBoxForCulling();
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
            return e instanceof Z11FinaleDing d ? d.getBoundingBoxForCulling() : super.getBoundingBoxForCulling(e).inflate(ruim);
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

    static BlockState b(net.minecraft.world.level.block.Block blok) {
        return blok.defaultBlockState();
    }

    /** A paw on the floor: grey fur, four claws; open = palm up with pink pads (fase 4). */
    static void poot(Z3Doel d, float pt, List<Deel> uit) {
        boolean open = d.stand() == 1;
        uit.add(Deel.van(b(Blocks.LIGHT_GRAY_WOOL), 0, 0, 0, 4.6, open ? 1.0 : 1.5, 3.6));
        uit.add(Deel.van(b(Blocks.GRAY_WOOL), 0, 0, 2.6, 3.6, 1.2, 2.4));
        if (open) {
            uit.add(Deel.van(b(Blocks.PINK_WOOL), 0, 1.0, -0.2, 2.8, 0.12, 2.0));
            for (int i = 0; i < 4; i++) {
                uit.add(Deel.van(b(Blocks.PINK_WOOL), -1.5 + i, 1.0, -1.6, 0.6, 0.18, 0.6));
            }
        } else {
            for (int i = 0; i < 4; i++) {
                uit.add(Deel.van(b(Blocks.WHITE_CONCRETE), -1.5 + i, 0.2, -1.95, 0.25, 0.9, 0.25));
            }
        }
    }

    static void ding(Z11FinaleDing d, float pt, List<Deel> uit) {
        float st = d.stand();
        float t = d.tickCount + pt;
        switch (d.soort()) {
            case Z11FinaleDing.KRAAN -> {
                uit.add(Deel.van(b(Blocks.WAXED_EXPOSED_COPPER), 0, 0, 0, 0.6, 1.2, 0.6));
                BlockState wiel = st >= 1 ? b(Blocks.LIME_CONCRETE) : b(Blocks.RED_CONCRETE);
                float hoek = st * 720;
                uit.add(new Deel(wiel, 0, 1.2f, 0, 1.4f, 0.16f, 0.28f, hoek, 0));
                uit.add(new Deel(wiel, 0, 1.2f, 0, 0.28f, 0.16f, 1.4f, hoek, 0));
                uit.add(Deel.van(b(Blocks.IRON_BLOCK), 0, 1.15, 0, 0.34, 0.26, 0.34));
            }
            case Z11FinaleDing.BUIS -> buis(d, t, uit);
            case Z11FinaleDing.SPIEGEL -> {
                uit.add(Deel.van(b(Blocks.POLISHED_DEEPSLATE), 0, 0, 0, 1.2, 0.3, 1.2));
                boolean om = st >= 0.5f && st < 1.5f;
                BlockState rand = st >= 1.5f ? b(Blocks.PINK_CONCRETE) : b(Blocks.GOLD_BLOCK);
                float draai = 90f - d.nr() * 45f;
                uit.add(new Deel(rand, 0, om ? 0.3f : 0.3f, 0, 1.5f, om ? 0.16f : 2.3f, om ? 2.3f : 0.18f, draai, 0));
                uit.add(new Deel(b(Blocks.LIGHT_BLUE_STAINED_GLASS), 0, om ? 0.46f : 0.45f, om ? 0 : -0.06f, 1.3f, om ? 0.04f : 2.0f, om ? 2.0f : 0.06f, draai, 0));
                if (!om) {   // a little arrow on the frame: where the mirror sends the light
                    uit.add(new Deel(b(Blocks.YELLOW_CONCRETE), 0, 2.6f, 0, 0.18f, 0.18f, 0.7f, draai, -30));
                }
            }
            case Z11FinaleDing.LANTAARN -> {
                uit.add(Deel.van(b(Blocks.STRIPPED_SPRUCE_LOG), 0, 0, 0, 0.25, 1.3, 0.25));
                uit.add(Deel.van(st >= 1 ? b(Blocks.LANTERN) : b(Blocks.TINTED_GLASS), 0, 1.3, 0, st >= 1 ? 1.1 : 0.5, st >= 1 ? 1.1 : 0.55, st >= 1 ? 1.1 : 0.5));
            }
            case Z11FinaleDing.WARMTE -> {
                double r = st > 0 ? Z11FinaleKeizer.straalWarm(st) : 1.0;
                uit.add(Deel.van(st > 0 ? b(Blocks.SHROOMLIGHT) : b(Blocks.GRAY_CONCRETE), 0, 0, 0, r * 1.6, 0.06, r * 1.6));
                switch (d.nr()) {
                    case 0 -> uit.add(Deel.van(st > 0 ? b(Blocks.LANTERN) : b(Blocks.TINTED_GLASS), 0, 0.05, 0, 0.9, 0.9, 0.9));   // Kaarsvet's lamp
                    case 1 -> {   // Pikhouweel's soup
                        uit.add(Deel.van(b(Blocks.CAULDRON), 0, 0.05, 0, 0.9, 0.9, 0.9));
                        uit.add(Deel.van(b(Blocks.ORANGE_CONCRETE), 0, 0.7, 0, 0.7, 0.08, 0.7));
                    }
                    case 2 -> {   // Moeder Kwast's pot of paint
                        uit.add(Deel.van(b(Blocks.DECORATED_POT), 0, 0.05, 0, 0.8, 0.8, 0.8));
                        uit.add(Deel.van(b(Blocks.PINK_CONCRETE), 0, 0.78, 0, 0.5, 0.06, 0.5));
                    }
                    default -> {   // the sock of Nogsteeds (Knus knitted it)
                        uit.add(Deel.van(b(Blocks.RED_WOOL), 0, 0.05, 0, 0.35, 0.8, 0.35));
                        uit.add(Deel.van(b(Blocks.RED_WOOL), 0, 0.05, -0.25, 0.35, 0.3, 0.7));
                        uit.add(Deel.van(b(Blocks.WHITE_WOOL), 0, 0.75, 0, 0.4, 0.12, 0.4));
                    }
                }
            }
            case Z11FinaleDing.OOG -> oog(d, t, uit);
            case Z11FinaleDing.VLOEISTOF -> vloeistof(d, uit);
            case Z11FinaleDing.MAND -> {
                uit.add(Deel.van(b(Blocks.BARREL), 0, 0, 0, 1.0, 0.6, 1.0));
                uit.add(Deel.van(b(Blocks.PINK_WOOL), 0, 0.6, 0, 0.85, 0.3, 0.85));
                uit.add(Deel.van(b(Blocks.WHITE_WOOL), 0.15, 0.85, -0.1, 0.4, 0.2, 0.4));
                uit.add(Deel.van(b(Blocks.YELLOW_WOOL), -0.2, 0.85, 0.15, 0.35, 0.18, 0.35));
            }
            default -> {
            }
        }
    }

    /** A living Vadsleiding: a grey hose from its spout down to its end, sagging and swaying; closed = slack and in bloom. */
    static void buis(Z11FinaleDing d, float t, List<Deel> uit) {
        Vec3 a = d.tuit(), e = d.eind();
        boolean dicht = d.stand() >= 1;
        double lengte = a.distanceTo(e);
        int n = (int) Math.min(90, Math.max(8, lengte / 1.6));
        double zwaai = dicht ? 0 : Math.sin(t * 0.06 + d.index) * 1.5;
        for (int i = 0; i <= n; i++) {
            double f = i / (double) n;
            Vec3 p = a.lerp(e, f).add(zwaai * Math.sin(f * Math.PI), -Math.sin(f * Math.PI) * lengte * (dicht ? 0.18 : 0.08), 0);
            BlockState s = dicht ? (i % 3 == 0 ? b(Blocks.FLOWERING_AZALEA_LEAVES) : b(Blocks.PINK_WOOL)) : (i % 4 == 0 ? b(Blocks.GRAY_CONCRETE) : b(Blocks.LIGHT_GRAY_CONCRETE));
            double dik = i == n && !dicht ? 1.9 : 1.4;
            uit.add(Deel.van(s, p.x, p.y - dik / 2, p.z, dik, dik, dik));
        }
    }

    /** The Oog over the Schaal: grey with a dark pupil; blinking pink; closed; pink with a little guh face for ever. */
    static void oog(Z11FinaleDing d, float t, List<Deel> uit) {
        int nr = d.nr();
        BlockState kleur = nr == 1 || nr == 3 ? b(Blocks.PINK_CONCRETE) : b(Blocks.LIGHT_GRAY_CONCRETE);
        uit.add(Deel.van(kleur, 0, -6, 0, 10, 12, 10));
        uit.add(Deel.van(kleur, 0, -4, 0, 14, 8, 14));
        uit.add(Deel.van(kleur, 0, -7, 0, 6, 14, 6));
        if (nr == 2) {   // closed: the grey lid
            uit.add(Deel.van(b(Blocks.GRAY_WOOL), 0, -8.1, 0, 14.4, 0.6, 14.4));
        } else if (nr == 3) {   // a little guh face, looking down
            uit.add(Deel.van(b(Blocks.BLACK_CONCRETE), -2.2, -7.25, -1, 1.4, 0.3, 1.4));
            uit.add(Deel.van(b(Blocks.BLACK_CONCRETE), 2.2, -7.25, -1, 1.4, 0.3, 1.4));
            uit.add(Deel.van(b(Blocks.RED_CONCRETE), 0, -7.25, 2.2, 2.6, 0.3, 0.6));
        } else {
            double kijk = Math.sin(t * 0.03) * 2;
            uit.add(Deel.van(b(Blocks.GRAY_CONCRETE), kijk, -7.2, 0, 5, 0.3, 5));
            uit.add(Deel.van(b(Blocks.BLACK_CONCRETE), kijk, -7.3, 0, 2.4, 0.3, 2.4));
        }
    }

    /** The full Schaal: a pink sheen rising over the floor (tiles of 16, inside the bowl). */
    static void vloeistof(Z11FinaleDing d, List<Deel> uit) {
        float h = d.stand();
        if (h <= 0.01f) {
            return;
        }
        double r = Z11FinaleKom.VLOER_R + 1;
        for (int i = -4; i < 4; i++) {
            for (int k = -4; k < 4; k++) {
                double x = i * 16 + 8, z = k * 16 + 8;
                if (x * x + z * z > (r + 6) * (r + 6)) {
                    continue;
                }
                uit.add(Deel.van(b(Blocks.PINK_STAINED_GLASS), x, h, z, 16, 0.08, 16));
            }
        }
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Z11FinaleRegistry.KEIZER.get(), KeizerRenderer::new);
        e.registerEntityRenderer(Z11FinaleRegistry.FIGUUR.get(), FiguurRenderer::new);
        e.registerEntityRenderer(Z11FinaleRegistry.DING.get(), ctx -> new Blokken<Z11FinaleDing>(ctx, Z11FinaleClient::ding, 0.3f, 2));
        e.registerEntityRenderer(Z11FinaleRegistry.POOT.get(), ctx -> new Blokken<Z3Doel>(ctx, Z11FinaleClient::poot, 2.5f, 3));
    }
}
