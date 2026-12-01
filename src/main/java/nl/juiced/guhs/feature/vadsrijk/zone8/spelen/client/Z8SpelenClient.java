package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.client;

import javax.annotation.Nullable;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;

/** Zone 8, slice spelen: the client side: the props' renderer, the cake knights (the guh renderer), the game HUD, clicks during a game. */
public final class Z8SpelenClient {
    private static final DataTicket<String> MODEL = DataTicket.create("guhs_z8spel_model", String.class);
    private static final DataTicket<String> TEX = DataTicket.create("guhs_z8spel_tex", String.class);
    private static final DataTicket<Float> SCHAAL = DataTicket.create("guhs_z8spel_schaal", Float.class);
    private static final DataTicket<Float> YAW = DataTicket.create("guhs_z8spel_yaw", Float.class);
    private static final DataTicket<Float> KANTEL = DataTicket.create("guhs_z8spel_kantel", Float.class);
    private static final DataTicket<Float> ROL = DataTicket.create("guhs_z8spel_rol", Float.class);

    private Z8SpelenClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Z8SpelenRegistry.PROP.get(), PropRenderer::new);
            e.registerEntityRenderer(Z8SpelenRegistry.TAARTRIDDER.get(), GuhRenderer::new);
        });
        SpelHud.init();
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> SpelHud.wis());
        NeoForge.EVENT_BUS.addListener(Z8SpelenClient::klik);
    }

    /** A left or right click in a running game: the server hears it too (it decides what it means). */
    private static void klik(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!SpelHud.bezig() || mc.screen != null || mc.player == null || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) {
            return;
        }
        if (e.isAttack() || e.isUseItem() && mc.player.getMainHandItem().isEmpty()) {
            try {
                ClientPacketDistributor.sendToServer(new SpelPayloads.Klik(e.isAttack() ? 0 : 1));
            } catch (RuntimeException ex) {
                // (a server without this mod)
            }
        }
    }

    static class PropRenderer extends GeoEntityRenderer<SpelProp, EntityRenderState> {
        PropRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DefaultedEntityGeoModel<SpelProp>(Guhs.id("vr_z8_spel_ballon")) {
                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return Guhs.id("entity/" + state.getOrDefaultGeckolibData(MODEL, "vr_z8_spel_ballon"));
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return Guhs.id(state.getOrDefaultGeckolibData(TEX, "textures/vadsrijk/z8spelen/ballon.png"));
                }

                @Override
                public Identifier getAnimationResource(SpelProp f) {
                    return Guhs.id("entity/" + f.model());
                }
            });
            this.shadowRadius = 0.2f;
        }

        @Override
        public void addRenderData(SpelProp f, @Nullable Void related, EntityRenderState state, float partialTick) {
            state.addGeckolibData(MODEL, f.model());
            state.addGeckolibData(TEX, f.textuur());
            state.addGeckolibData(SCHAAL, f.schaal());
            float yaw = Mth.rotLerp(partialTick, f.yRotO, f.getYRot());
            state.addGeckolibData(YAW, yaw);
            state.addGeckolibData(DataTickets.ENTITY_BODY_YAW, yaw);
            state.addGeckolibData(KANTEL, Mth.lerp(partialTick, f.kantelO, f.kantel()));
            state.addGeckolibData(ROL, Mth.rotLerp(partialTick, f.rolO, f.rol()));
        }

        @Override
        protected void applyRotations(RenderPassInfo<EntityRenderState> info, PoseStack poseStack, float nativeScale) {
            float yaw = info.getOrDefaultGeckolibData(YAW, 0f);
            poseStack.mulPose(Axis.YP.rotationDegrees(180f - yaw));
            float k = info.getOrDefaultGeckolibData(KANTEL, 0f), r = info.getOrDefaultGeckolibData(ROL, 0f);
            if (k != 0f) {
                poseStack.mulPose(Axis.XP.rotationDegrees(k));
            }
            if (r != 0f) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(r));
            }
        }

        @Override
        public void scaleModelForRender(RenderPassInfo<EntityRenderState> info, float w, float h) {
            float k = info.getOrDefaultGeckolibData(SCHAAL, 1f);
            super.scaleModelForRender(info, w * k, h * k);
        }

        @Override
        protected AABB getBoundingBoxForCulling(SpelProp f) {
            return f.cullDoos();
        }
    }
}
