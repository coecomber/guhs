package nl.juiced.guhs.feature.vadsrijk.zone7.kerker.client;

import java.util.function.Function;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.Boorkop;

/**
 * The kerker slice on the client: the GeckoLib renderers of the four bosses (Ketelsmoor, Opperdemper Sus, De Grote Demper,
 * De Ontspoorde Boorkop: hidden while it drills under the floor) and the two mechanic objects (the valve, the blanket hook), and
 * GEDEMPT: while the local player has {@code guhs:vr_z7_gedempt} every new sound is dropped and the boss bar, the action-bar hints
 * and the effect icons are not drawn (the Dempers' silence; you read the fight by the light).
 */
public final class Z7KerkerClient {
    static final DataTicket<Boolean> WEG = DataTicket.create("guhs_vr_z7kerker_weg", Boolean.class);

    private Z7KerkerClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z7KerkerClient::renderers);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderNameTagEvent.CanRender e) -> {
            if (e.getEntity() instanceof Boorkop b && b.onder()) {
                e.setCanRender(TriState.FALSE);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlaySoundEvent e) -> {
            if (gedempt()) {
                e.setSound(null);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (RenderGuiLayerEvent.Pre e) -> {
            if ((e.getName().equals(VanillaGuiLayers.BOSS_OVERLAY) || e.getName().equals(VanillaGuiLayers.OVERLAY_MESSAGE)
                    || e.getName().equals(VanillaGuiLayers.EFFECTS)) && gedempt()) {
                e.setCanceled(true);
            }
        });
    }

    static boolean gedempt() {
        var p = Minecraft.getInstance().player;
        return p != null && p.hasEffect(Z7KerkerRegistry.GEDEMPT);
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/vadsrijk/zone7/kerker/" + naam + ".png");
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Z7KerkerRegistry.KETELSMOOR.get(), c -> new Baas<>(c, "vr_z7_baas_ketelsmoor", "ketelsmoor", 1.0f, b -> false));
        e.registerEntityRenderer(Z7KerkerRegistry.OPPERDEMPER.get(), c -> new Baas<>(c, "vr_z7_baas_opperdemper", "opperdemper", 1.15f, b -> false));
        e.registerEntityRenderer(Z7KerkerRegistry.GROTE_DEMPER.get(), c -> new Baas<>(c, "vr_z7_baas_grote_demper", "grote_demper", 1.6f, b -> false));
        e.registerEntityRenderer(Z7KerkerRegistry.BOORKOP.get(), c -> new Baas<>(c, "vr_z7_baas_boorkop", "boorkop", 1.0f, Boorkop::onder));
        e.registerEntityRenderer(Z7KerkerRegistry.KLEP.get(), c -> new Doel(c, "vr_z7kerker_klep", "klep"));
        e.registerEntityRenderer(Z7KerkerRegistry.HAAK.get(), c -> new Doel(c, "vr_z7kerker_dekenhaak", "dekenhaak"));
    }

    static class Baas<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        private final Function<T, Boolean> weg;

        Baas(EntityRendererProvider.Context ctx, String model, String naam, float schaal, Function<T, Boolean> weg) {
            super(ctx, new DefaultedEntityGeoModel<T>(Guhs.id(model)) {
                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return tex(naam);
                }
            });
            this.weg = weg;
            withScale(schaal);
            withRenderLayer(new AutoGlowingGeoLayer<T, Void, LivingEntityRenderState>(this));
            this.shadowRadius = 1.0f;
        }

        @Override
        public void addRenderData(T b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(WEG, weg.apply(b));
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
            if (info.getOrDefaultGeckolibData(WEG, false)) {
                bones.ifPresent("root", s -> s.skipRender(true).skipChildrenRender(true));
            }
        }
    }

    static class Doel extends GeoEntityRenderer<Z3Doel, LivingEntityRenderState> {
        Doel(EntityRendererProvider.Context ctx, String model, String naam) {
            super(ctx, new DefaultedEntityGeoModel<Z3Doel>(Guhs.id(model)) {
                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return tex(naam);
                }
            });
            withRenderLayer(new AutoGlowingGeoLayer<Z3Doel, Void, LivingEntityRenderState>(this));
        }
    }
}
