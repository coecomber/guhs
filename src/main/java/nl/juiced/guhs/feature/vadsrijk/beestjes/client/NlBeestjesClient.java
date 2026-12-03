package nl.juiced.guhs.feature.vadsrijk.beestjes.client;

import javax.annotation.Nullable;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.beestjes.BeestjesRegistry;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlBeest;
import nl.juiced.guhs.feature.vadsrijk.stadsleven.BlubLook;

/** The no-man's-land animals: any Guhs GeckoLib model by name (like the town props), small render distance, the Blub's extra bones hidden. */
public final class NlBeestjesClient {
    private static final DataTicket<String> MODEL = DataTicket.create("guhs_nl_model", String.class);
    private static final DataTicket<String> TEX = DataTicket.create("guhs_nl_tex", String.class);
    private static final DataTicket<Float> SCHAAL = DataTicket.create("guhs_nl_schaal", Float.class);
    private static final DataTicket<Float> YAW = DataTicket.create("guhs_nl_yaw", Float.class);
    /** Drawn only within this many blocks (little animals: no need further). */
    public static final double ZICHT = 48;

    private NlBeestjesClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(BeestjesRegistry.BEEST.get(), Renderer::new);
            e.registerEntityRenderer(BeestjesRegistry.FIGUUR.get(), Renderer::new);   // z10-leven: the atmosphere figures (choir, knitters)
        });
    }

    static class Renderer extends GeoEntityRenderer<NlBeest, EntityRenderState> {
        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DefaultedEntityGeoModel<NlBeest>(Guhs.id("guh_eendje")) {
                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return Guhs.id("entity/" + state.getOrDefaultGeckolibData(MODEL, "guh_eendje"));
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return Guhs.id(state.getOrDefaultGeckolibData(TEX, "textures/entity/guh_eendje.png"));
                }

                @Override
                public Identifier getAnimationResource(NlBeest b) {
                    return Guhs.id("entity/" + b.animBestand());
                }
            });
            this.shadowRadius = 0.15f;
        }

        @Override
        public boolean shouldRender(NlBeest b, Frustum frustum, double x, double y, double z) {
            return b.distanceToSqr(x, y, z) < ZICHT * ZICHT && super.shouldRender(b, frustum, x, y, z);
        }

        @Override
        public void addRenderData(NlBeest b, @Nullable Void related, EntityRenderState state, float partialTick) {
            state.addGeckolibData(MODEL, b.model());
            state.addGeckolibData(TEX, b.textuur());
            state.addGeckolibData(SCHAAL, b.schaal());
            float yaw = Mth.rotLerp(partialTick, b.yRotO, b.getYRot());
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
        protected AABB getBoundingBoxForCulling(NlBeest b) {
            return b.cullDoos();
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<EntityRenderState> info, BoneSnapshots bones) {
            if (BlubLook.MODEL.equals(info.getOrDefaultGeckolibData(MODEL, ""))) {
                for (String b : BlubLook.VERBORGEN) {
                    bones.ifPresent(b, sn -> sn.skipRender(true).skipChildrenRender(true));
                }
            }
        }
    }
}
