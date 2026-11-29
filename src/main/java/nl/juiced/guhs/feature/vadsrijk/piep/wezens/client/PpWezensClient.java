package nl.juiced.guhs.feature.vadsrijk.piep.wezens.client;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderTypes;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.client.EconomieClient;
import nl.juiced.guhs.feature.vadsrijk.piep.wezens.PpDier;
import nl.juiced.guhs.feature.vadsrijk.piep.wezens.PpSoort;
import nl.juiced.guhs.feature.vadsrijk.piep.wezens.PpWezens;
import nl.juiced.guhs.feature.vadsrijk.piep.wezens.PpZeepbel;
import nl.juiced.guhs.feature.vadsrijk.rijdier.client.UiterlijkLaag.Plek;
import nl.juiced.guhs.feature.vadsrijk.rijdier.client.UiterlijkLaag;
import nl.juiced.guhs.feature.vadsrijk.rijdier.client.UiterlijkLaag.Anker;

/**
 * Het Piep Paradijs (piep-wezens), client: one renderer for all creatures (any Guhs GeckoLib model by name, the fairy see-through with
 * a full-bright glow), the soap bubble (a plate turned to the camera), the flowers where a unicorn walks (wild or ridden: particles) and
 * the mount's tack anchors + glow.
 */
public final class PpWezensClient {
    private static final DataTicket<String> SOORT = DataTicket.create("guhs_pp_soort", String.class);
    private static final DataTicket<String> TEX = DataTicket.create("guhs_pp_tex", String.class);
    private static final DataTicket<Float> SCHAAL = DataTicket.create("guhs_pp_schaal", Float.class);
    private static final DataTicket<Float> YAW = DataTicket.create("guhs_pp_yaw", Float.class);
    /** Drawn within this many blocks (Plonsje and the fairies' lights further). */
    public static final double ZICHT = 56, ZICHT_VER = 88, ZICHT_KLEIN = 48;

    private PpWezensClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(PpWezens.BEWONER.get(), c -> new Renderer(c, 0.18f, false));
            e.registerEntityRenderer(PpWezens.PLUISEENHOORNTJE.get(), c -> new Renderer(c, 0.4f, false));
            e.registerEntityRenderer(PpWezens.BELLENDRAAKJE.get(), c -> new Renderer(c, 0.4f, false));
            e.registerEntityRenderer(PpWezens.GLIMFEETJE.get(), c -> new Renderer(c, 0f, true));
            e.registerEntityRenderer(PpWezens.PLONSJE.get(), c -> new Renderer(c, 0f, false));
            e.registerEntityRenderer(PpWezens.ZEEPBEL.get(), Bel::new);
        });
        modBus.addListener((RegisterParticleProvidersEvent e) -> e.registerSpriteSet(PpWezens.BLOEMETJE.get(),
                sprites -> (type, level, x, y, z, dx, dy, dz, random) -> new Bloemetje(level, x, y, z, sprites.get(random))));
        Map<Plek, Anker> m = new EnumMap<>(Plek.class);
        m.put(Plek.KOP, new Anker("hoofd", 0, 10.6f, -4.6f, 1.0f));
        m.put(Plek.NEK, new Anker("hoofd", 0, 0.4f, 0f, 1.1f));
        m.put(Plek.RUG, new Anker("zadel", 0, 1.3f, 0f, 1.0f));
        UiterlijkLaag.ANKERS.put(RijdierSoort.PLUISEENHOORN, m);
        EconomieClient.GLOED.put(RijdierSoort.PLUISEENHOORN, Guhs.id("textures/entity/vr_eco_pluiseenhoorn_glowmask.png"));
        RijdierEntity.CLIENT_TIK.add(r -> {
            if (r.soort() == RijdierSoort.PLUISEENHOORN && !r.voorbeeld && !r.silhouet && r.onGround() && r.tickCount % 4 == 0) {
                spoor(r.level(), r.position(), r.getX() - r.xo, r.getZ() - r.zo, 0.5);
            }
        });
        PpDier.CLIENT_TIK.add(d -> {
            if (d.soort().bloemen() && d.tickCount % 7 == 0) {
                spoor(d.level(), d.position(), d.getX() - d.xo, d.getZ() - d.zo, 0.35);
            } else if (d.soort() == PpSoort.GLIMFEETJE && d.getRandom().nextInt(16) == 0) {
                d.level().addParticle(ParticleTypes.GLOW, d.getRandomX(0.4), d.getY() + 0.5, d.getRandomZ(0.4), 0, 0.01, 0);
            }
            if ((d.soort() == PpSoort.GOUDEN_MUISJE || d.soort() == PpSoort.REGENBOOG_BLUB) && d.getRandom().nextInt(14) == 0) {
                d.level().addParticle(ParticleTypes.WAX_ON, d.getRandomX(0.7), d.getY() + 0.3, d.getRandomZ(0.7), 0, 1, 0);
            }
        });
    }

    /** A flower behind a walking unicorn. */
    private static void spoor(Level l, Vec3 p, double dx, double dz, double breed) {
        if (dx * dx + dz * dz < 0.0012) {
            return;
        }
        var r = l.getRandom();
        l.addParticle(PpWezens.BLOEMETJE.get(), p.x + (r.nextDouble() - 0.5) * 2 * breed, p.y + 0.02, p.z + (r.nextDouble() - 0.5) * 2 * breed, 0, 0, 0);
    }

    /** A little flower: grows out of the ground, stands a few seconds, shrinks away again. */
    static final class Bloemetje extends SingleQuadParticle {
        private final float vol;
        private final double grond;

        Bloemetje(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
            super(level, x, y, z, sprite);
            lifetime = 90 + random.nextInt(50);
            vol = 0.14f + random.nextFloat() * 0.07f;
            grond = y;
            quadSize = 0;
            xd = yd = zd = 0;
            gravity = 0;
            hasPhysics = false;
        }

        @Override
        public void tick() {
            super.tick();
            float in = Math.min(1f, age / 8f), uit = Math.min(1f, (lifetime - age) / 14f);
            float f = in * (in < 1 ? 1.15f : 1f) * Math.max(0, uit);
            quadSize = vol * f;
            setPos(x, grond + quadSize * 0.98, z);   // (the quad is centred: keep its foot on the ground)
        }

        @Override
        public SingleQuadParticle.Layer getLayer() {
            return SingleQuadParticle.Layer.OPAQUE;
        }
    }

    private static PpSoort soort(GeoRenderState state) {
        PpSoort s = PpSoort.van(state.getOrDefaultGeckolibData(SOORT, "muisje"));
        return s == null ? PpSoort.MUISJE : s;
    }

    static class Renderer extends GeoEntityRenderer<PpDier, EntityRenderState> {
        private final boolean fee;

        Renderer(EntityRendererProvider.Context ctx, float schaduw, boolean fee) {
            super(ctx, new DefaultedEntityGeoModel<PpDier>(Guhs.id("pieppiepmuisje")) {
                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return Guhs.id("entity/" + soort(state).look.model());
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return Guhs.id(state.getOrDefaultGeckolibData(TEX, "textures/entity/pieppiepmuisje.png"));
                }

                @Override
                public Identifier getAnimationResource(PpDier d) {
                    return Guhs.id("entity/" + d.soort().look.anim());
                }
            });
            this.fee = fee;
            this.shadowRadius = schaduw;
            withRenderLayer(new AutoGlowingGeoLayer<PpDier, Void, EntityRenderState>(this) {
                @Nullable
                @Override
                protected RenderType getRenderType(EntityRenderState state) {
                    if (!soort(state).gloeit()) {
                        return null;
                    }
                    String t = state.getOrDefaultGeckolibData(TEX, "");
                    return t.isEmpty() ? null : GuhRenderTypes.eyes(Guhs.id(t.substring(0, t.length() - 4) + "_glowmask.png"));
                }
            });
        }

        @Override
        public boolean shouldRender(PpDier d, Frustum frustum, double x, double y, double z) {
            double v = d.soort() == PpSoort.PLONSJE || fee ? ZICHT_VER : d.getBbHeight() <= 0.6f ? ZICHT_KLEIN : ZICHT;
            return d.distanceToSqr(x, y, z) < v * v && !"onder".equals(d.anim()) && super.shouldRender(d, frustum, x, y, z);
        }

        @Override
        public void addRenderData(PpDier d, @Nullable Void related, EntityRenderState state, float partialTick) {
            state.addGeckolibData(SOORT, d.soort().id());
            state.addGeckolibData(TEX, d.textuur());
            state.addGeckolibData(SCHAAL, d.schaal());
            float yaw = Mth.rotLerp(partialTick, d.yRotO, d.getYRot());
            state.addGeckolibData(YAW, yaw);
            state.addGeckolibData(DataTickets.ENTITY_BODY_YAW, yaw);
        }

        @Override
        protected void applyRotations(RenderPassInfo<EntityRenderState> info, PoseStack poseStack, float nativeScale) {
            poseStack.mulPose(Axis.YP.rotationDegrees(180f - info.getOrDefaultGeckolibData(YAW, 0f)));
        }

        @Override
        public void scaleModelForRender(RenderPassInfo<EntityRenderState> info, float w, float h) {
            float k = info.getOrDefaultGeckolibData(SCHAAL, 1f);
            super.scaleModelForRender(info, w * k, h * k);
        }

        @Override
        public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) {
            return soort(state).doorzichtig() && !state.isInvisible ? RenderTypes.entityTranslucent(texture) : super.getRenderType(state, texture);
        }

        @Override
        protected AABB getBoundingBoxForCulling(PpDier d) {
            return d.cullDoos();
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<EntityRenderState> info, BoneSnapshots bones) {
            PpSoort s = PpSoort.van(info.getOrDefaultGeckolibData(SOORT, ""));
            if (s != null) {
                for (String b : s.verborgen()) {
                    bones.ifPresent(b, sn -> sn.skipRender(true).skipChildrenRender(true));
                }
            }
        }
    }

    /** The soap bubble: one plate, always towards the camera. */
    static class Bel extends GeoEntityRenderer<PpZeepbel, EntityRenderState> {
        private static final DataTicket<Float> MAAT = DataTicket.create("guhs_pp_belmaat", Float.class);

        Bel(EntityRendererProvider.Context ctx) {
            super(ctx, new DefaultedEntityGeoModel<PpZeepbel>(Guhs.id("vadsrijk/piep/zeepbel")) {
                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return Guhs.id("entity/vadsrijk/piep/zeepbel");
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return Guhs.id("textures/vadsrijk/piep/zeepbel.png");
                }

                @Override
                public Identifier getAnimationResource(PpZeepbel b) {
                    return Guhs.id("entity/vadsrijk/piep/zeepbel");
                }
            });
            this.shadowRadius = 0;
        }

        @Override
        public boolean shouldRender(PpZeepbel b, Frustum frustum, double x, double y, double z) {
            return b.distanceToSqr(x, y, z) < 40 * 40 && super.shouldRender(b, frustum, x, y, z);
        }

        @Override
        public void addRenderData(PpZeepbel b, @Nullable Void related, EntityRenderState state, float partialTick) {
            state.addGeckolibData(MAAT, b.maat() * Math.min(1f, (b.tickCount + partialTick) / 8f));
        }

        @Override
        protected void applyRotations(RenderPassInfo<EntityRenderState> info, PoseStack poseStack, float nativeScale) {
            poseStack.translate(0, 0.3, 0);
            poseStack.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
            poseStack.translate(0, -0.3, 0);
        }

        @Override
        public void scaleModelForRender(RenderPassInfo<EntityRenderState> info, float w, float h) {
            float k = info.getOrDefaultGeckolibData(MAAT, 1f);
            super.scaleModelForRender(info, w * k, h * k);
        }

        @Override
        public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) {
            return RenderTypes.entityTranslucent(texture);
        }
    }
}
