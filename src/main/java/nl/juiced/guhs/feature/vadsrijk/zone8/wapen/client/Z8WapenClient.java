package nl.juiced.guhs.feature.vadsrijk.zone8.wapen.client;

import com.geckolib.event.entity.CompileEntityRenderLayersEvent;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Wapen;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Z8WapenPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Z8WapenRegistry;

/** Zone 8, slice wapen: the client side: the pictures ({@link WapenCache}), the editor, the layer on players, the banners, the flags on mounts. */
public final class Z8WapenClient {
    private Z8WapenClient() {
    }

    public static void init(IEventBus modBus) {
        Z8WapenPayloads.lijst = p -> Minecraft.getInstance().execute(() -> WapenCache.lijst(p));
        Z8WapenPayloads.data = p -> Minecraft.getInstance().execute(() -> WapenCache.data(p));
        Z8WapenPayloads.staat = p -> Minecraft.getInstance().execute(() -> WapenCache.staat(p));
        Z8WapenPayloads.open = p -> Minecraft.getInstance().execute(() -> {
            int[] px = Wapen.pakUit(p.pixels());
            Minecraft.getInstance().setScreen(new WapenScherm(p, px == null ? new int[Wapen.N * Wapen.N] : px));
        });
        Z8WapenPayloads.antwoord = p -> Minecraft.getInstance().execute(() -> {
            if (Minecraft.getInstance().screen instanceof WapenScherm s) {
                s.antwoord(p.token(), p.ok(), p.sleutel());
            }
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                e.registerBlockEntityRenderer(Z8WapenRegistry.VAANDEL_BE.get(), WapenVaandelRenderer::new));
        modBus.addListener(Z8WapenClient::lagen);
        modBus.addListener((RegisterRenderStateModifiersEvent e) -> e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & net.minecraft.client.entity.ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                if (avatar instanceof Player p) {
                    WapenSpelerLaag.extract(p, state);
                }
            }
        }));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> WapenCache.wis());
        NeoForge.EVENT_BUS.addListener(Z8WapenClient::botten);
    }

    private static void lagen(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> r = event.getPlayerRenderer(skin);
            if (r != null) {
                r.addLayer(new WapenSpelerLaag(r));
            }
        }
    }

    /** The zone-8 GeckoLib renderers that are no mount renderer (the race soapbox): the same arms on their {@code wapen_*} bones. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void botten(CompileEntityRenderLayersEvent event) {
        if (event.getRenderer().getClass().getName().contains(".vadsrijk.zone8.")) {
            event.addLayer(new WapenBotten.Laag(event.getRenderer()));
        }
    }
}
