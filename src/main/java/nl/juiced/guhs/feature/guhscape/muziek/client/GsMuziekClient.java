package nl.juiced.guhs.feature.guhscape.muziek.client;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.guhscape.client.ui.GsZijpaneelHaak;
import nl.juiced.guhs.feature.guhscape.muziek.GsMuziekNummer;
import nl.juiced.guhs.feature.guhscape.muziek.GsMuziekPayloads;

/**
 * Guhscape music (client): wires the player ({@link GsMuziekSpeler}, every client tick), the sync of the unlocked tracks, the music
 * list ({@link GsMuziekPaneel}, registered as a sub-panel of the Instellingen tab) and mutes the vanilla music inside Guhscape and
 * on the login screen (as DroomsfeerClient / the Vadsrijk music do: {@code SelectMusicEvent}).
 */
public final class GsMuziekClient {
    private GsMuziekClient() {
    }

    /** The music volume 0..100 (0 = off), for the settings slice (golf 3). */
    public static int volume() {
        GsMuziekInstellingen.laad();
        return GsMuziekInstellingen.volume;
    }

    public static void zetVolume(int v) {
        GsMuziekInstellingen.volume = Math.max(0, Math.min(100, v));
        GsMuziekInstellingen.bewaar();
    }

    public static void init(IEventBus modBus) {
        GsMuziekInstellingen.laad();
        GsZijpaneelHaak.registreer(GsMuziekPaneel.INSTANTIE);
        GsMuziekPayloads.vrijOntvanger = p -> Minecraft.getInstance().execute(() -> {
            GsMuziekSpeler.standaard();
            for (String id : p.ids()) {
                GsMuziekNummer n = GsMuziekNummer.van(id);
                if (n != null) {
                    GsMuziekSpeler.VRIJ.add(n);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> GsMuziekSpeler.tick());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (SelectMusicEvent e) -> {
            if (GsMuziekSpeler.actief()) {
                e.overrideMusic(null);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            GsMuziekSpeler.stopAlles();
            GsMuziekSpeler.standaard();
        });
    }
}
