package nl.juiced.guhs.feature.vadsrijk.zone9.spullen.client;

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
import nl.juiced.guhs.feature.vadsrijk.zone9.spullen.Z9KlerenPayloads;

/** Zone 9, slice spullen: the client side: the clothes on the players ({@link Z9KlerenLaag}) and what the server tells about them. */
public final class Z9SpullenClient {
    private Z9SpullenClient() {
    }

    public static void init(IEventBus modBus) {
        Z9KlerenPayloads.uiterlijk = u -> Minecraft.getInstance().execute(() -> Z9KlerenCache.zet(u.speler(), u.data()));
        Z9KlerenPayloads.kast = k -> Minecraft.getInstance().execute(() -> Z9KlerenCache.kast(k.data()));
        modBus.addListener((EntityRenderersEvent.AddLayers e) -> {
            for (PlayerModelType skin : e.getSkins()) {
                AvatarRenderer<AbstractClientPlayer> r = e.getPlayerRenderer(skin);
                if (r != null) {
                    r.addLayer(new Z9KlerenLaag(r));
                }
            }
        });
        modBus.addListener((RegisterRenderStateModifiersEvent e) -> e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & net.minecraft.client.entity.ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                if (avatar instanceof Player p) {
                    Z9KlerenLaag.extract(p, state);
                }
            }
        }));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> Z9KlerenCache.wis());
    }
}
