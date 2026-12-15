package nl.juiced.guhs.feature.guhguhgo;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.juiced.guhs.Guhs;

/**
 * 1.13.1 GuhGuh GO, the link with the phone game GuhGuh GO (https://go.guhs.nl; only app → Minecraft): what a player
 * achieves in the app gives titles ({@link GoTitels}) and a few cosmetic items ({@link GoLevering#ITEMS}) here.
 * <ul>
 *   <li>{@code /guhs go koppel} gives a 6-character code (10 minutes) to type in the app under Trainer → Minecraft
 *   koppelen; {@code /guhs go status}, {@code /guhs go ontkoppel} ({@link GoCommando});</li>
 *   <li>the server fetches the rewards of whoever is online every minute and right after a login, hands them out and
 *   confirms them ({@link GoKoppeling}, {@link GoLevering});</li>
 *   <li>server config {@code guhs-guhguhgo.toml} ({@link GoConfig}): off without the shared key file (default
 *   /etc/guhs/go-mc.sleutel), so dev, singleplayer and every other server never call anything.</li>
 * </ul>
 * Texts: tools/features/guhguhgo.py (+ English overlay c521). Ops: Guhguhmon_Go/server/mc-koppeling.md.
 */
public final class GuhguhgoFeature {
    private GuhguhgoFeature() {
    }

    public static void register(IEventBus modBus) {
        ModList.get().getModContainerById(Guhs.MODID).ifPresent(c -> c.registerConfig(ModConfig.Type.SERVER, GoConfig.SPEC, "guhs-guhguhgo.toml"));
        GoTitels.registreer();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> GoCommando.register(e.getDispatcher()));
        nl.juiced.guhs.world.TikWacht.post("GuhguhgoFeature", e -> GoKoppeling.tik(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.level().getServer() != null) {
                GoKoppeling.ingelogd(p.level().getServer());
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> GoKoppeling.gestopt());
    }
}
