package nl.juiced.guhs.feature.vadsrijk.zone9.wezens.client;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderTypes;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.HuisdierEntity;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.vfx.client.VfxConfig;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.AaiPayload;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.VlekPayload;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.Voorlezen;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.Z9WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.loot.Z9Loot;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.mob.Z9Wezen;

/**
 * Zone 9, slice wezens, the client: one renderer for the creatures (the look of this very one: letter, scorched paper; the happy model
 * after the plof; elite gold), the ink blot on the screen (short; off with Instellingen &gt; Effecten below "Vol"), a click at your
 * Boekenwurmpje (it reads), tooltips ("Gemaakt voor").
 */
public final class Z9WezensClient {
    static final DataTicket<String> LOOK = DataTicket.create("guhs_vr_z9_look", String.class);
    static final DataTicket<Boolean> ELITE = DataTicket.create("guhs_vr_z9_elite", Boolean.class);
    static final DataTicket<Boolean> KLEIN = DataTicket.create("guhs_vr_z9_klein", Boolean.class);
    static final DataTicket<Boolean> GEPLOFD = DataTicket.create("guhs_vr_z9_geplofd", Boolean.class);
    /** Drawn size (the sheet's). */
    private static final Map<String, Float> MAAT = Map.of("inktvlek", 0.95f, "ezelsoor", 0.9f, "zetfoutje", 0.9f, "vouwvogel", 0.95f);
    private static final Identifier VLEK = Guhs.id("textures/gui/vr_z9_vlek.png");

    private Z9WezensClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z9WezensClient::renderers);
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerBelow(VanillaGuiLayers.CROSSHAIR, Guhs.id("vr_z9_vlek"), (g, dt) -> vlek(g)));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (VlekPayload.over > 0) {
                VlekPayload.over--;
            }
        });
        NeoForge.EVENT_BUS.addListener(Z9WezensClient::klik);
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent e) -> {
            Uitrusting u = Rollen.van(e.getItemStack());
            String spec = u == null ? null : Z9Loot.SPEC.get(u.type());
            if (spec != null) {
                List<Component> t = e.getToolTip();
                t.add(Math.max(1, t.size() - 1), Component.translatable("vadsrijk.z6wezens.spec", Component.translatable("vadsrijk.z6wezens.spec." + spec)).withStyle(ChatFormatting.AQUA));
            }
        });
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/vadsrijk/zone9/wezens/" + naam + ".png");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        for (var s : Z9WezensRegistry.SOORTEN.entrySet()) {
            e.registerEntityRenderer((EntityType) s.getValue().get(), c -> new WezenRenderer(c, s.getKey()));
        }
    }

    /** A zone-9 creature. */
    public static class WezenRenderer<T extends Z9Wezen> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        private final float maat;

        public WezenRenderer(EntityRendererProvider.Context context, String naam) {
            super(context, new DefaultedEntityGeoModel<T>(Guhs.id("vadsrijk/zone9/wezens/" + naam)) {
                private String look(GeoRenderState state) {
                    String l = state.getGeckolibData(LOOK);
                    return l == null ? naam.equals("zetfoutje") ? "zetfoutje_g" : naam : l;
                }

                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return Guhs.id("entity/vadsrijk/zone9/wezens/" + look(state));
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return tex(look(state));
                }
            });
            this.maat = MAAT.getOrDefault(naam, 1f);
            this.shadowRadius = 0.5f;
            withRenderLayer(new Laag<>(this));
        }

        @Override
        public void addRenderData(T w, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(LOOK, w.look(w.geplofd()));
            state.addGeckolibData(ELITE, w.eliteZichtbaar());
            state.addGeckolibData(KLEIN, w.klein());
            state.addGeckolibData(GEPLOFD, w.geplofd());
        }

        @Override
        public int getRenderColor(T w, @Nullable Void related, float partialTick) {
            int k = super.getRenderColor(w, related, partialTick);
            return w.geplofd() ? (k & 0x00FFFFFF) | (VadsrijkMob.PLOF_ALPHA << 24) : k;
        }

        @Override
        public @Nullable net.minecraft.client.renderer.rendertype.RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
            if (Boolean.TRUE.equals(state.getGeckolibData(GEPLOFD)) && !state.isInvisible) {
                return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture);
            }
            return super.getRenderType(state, texture);
        }

        @Override
        public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> info, float widthScale, float heightScale) {
            float f = maat * (info.getOrDefaultGeckolibData(ELITE, false) ? 1.25f : 1f) * (info.getOrDefaultGeckolibData(KLEIN, false) ? 0.6f : 1f);
            super.scaleModelForRender(info, widthScale * f, heightScale * f);
        }
    }

    /** The elite gold glow, additive on top; nothing once it is cheered up. */
    static class Laag<T extends Z9Wezen> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
        Laag(com.geckolib.renderer.base.GeoRenderer<T, Void, LivingEntityRenderState> r) {
            super(r);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector collector) {
            String look = info.getOrDefaultGeckolibData(LOOK, "");
            if (!look.isEmpty() && info.getOrDefaultGeckolibData(ELITE, false) && !info.getOrDefaultGeckolibData(GEPLOFD, false) && info.willRender()) {
                getRenderer().submitRenderTasks(info, collector.order(1), GuhRenderTypes.eyes(tex(look + "_elite")));
            }
        }
    }

    // ---- the blot -----------------------------------------------------------------------------------------------------------------

    private static void vlek(GuiGraphicsExtractor g) {
        int t = VlekPayload.over;
        Minecraft mc = Minecraft.getInstance();
        if (t <= 0 || mc.options.hideGui || mc.player == null || VfxConfig.niveau() != VfxConfig.Niveau.VOL) {
            return;
        }
        float a = Math.min(1f, t / 20f) * 0.8f;
        int w = g.guiWidth(), h = g.guiHeight(), z = h * 2 / 3;
        int kleur = ARGB.white(a);
        int druip = (VlekPayload.vol - t) / 3;   // (it slides down a little)
        g.blit(RenderPipelines.GUI_TEXTURED, VLEK, w / 2 - z, h / 2 - z * 2 / 3 + druip, 0, 0, z, z, 128, 128, 128, 128, kleur);
        g.blit(RenderPipelines.GUI_TEXTURED, VLEK, w / 2 + z / 4, h / 2 - z / 5 + druip, 0, 0, z * 2 / 3, z * 2 / 3, 128, 128, 128, 128, kleur);
    }

    // ---- petting the worm ---------------------------------------------------------------------------------------------------------

    private static void klik(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!e.isUseItem() || mc.player == null || mc.level == null || !mc.player.getMainHandItem().isEmpty() || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND
                || mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) {
            return;
        }
        Vec3 oog = mc.player.getEyePosition(), eind = oog.add(mc.player.getLookAngle().scale(4));
        for (HuisdierEntity h : mc.level.getEntitiesOfClass(HuisdierEntity.class, mc.player.getBoundingBox().inflate(5), x -> Voorlezen.PET.equals(x.soortId()))) {
            AABB b = h.getBoundingBox().inflate(0.35);
            if (b.contains(oog) || b.clip(oog, eind).isPresent()) {
                ClientPacketDistributor.sendToServer(new AaiPayload());   // (the server only reads with your own one)
                e.setCanceled(true);
                e.setSwingHand(true);
                return;
            }
        }
    }
}
