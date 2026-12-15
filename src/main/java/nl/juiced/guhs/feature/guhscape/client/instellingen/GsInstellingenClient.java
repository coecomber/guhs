package nl.juiced.guhs.feature.guhscape.client.instellingen;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.util.TriState;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.instellingen.GsInstellingenFeature;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;

/**
 * Guhscape settings (client): loads the file, wires the hulpjes (two gui layers + the tick from the server), the volumes, the NPC
 * names. The F-keys come in through {@code mixin.client.GsToetsMixin}, the rest through one-line hooks in kern / ui (see
 * guhscape/rapporten/RAPPORT_g3_instellingen.md).
 */
public final class GsInstellingenClient {
    private GsInstellingenClient() {
    }

    public static void init(IEventBus modBus) {
        GsInstellingen.laad();
        modBus.addListener((RegisterGuiLayersEvent e) -> {
            e.registerBelowAll(Guhs.id("gs_hulpjes_wereld"), GsHulpjes::tekenWereld);
            e.registerAboveAll(Guhs.id("gs_hulpjes_boven"), GsHulpjes::tekenBoven);
        });
        GsInstellingenFeature.tikOntvanger = t -> Minecraft.getInstance().execute(() -> GsHulpjes.tik(t));
        NeoForge.EVENT_BUS.addListener(GsGeluid::speel);
        // NPC names above the townsguhs (and every other non-player) on / off
        NeoForge.EVENT_BUS.addListener((RenderNameTagEvent.CanRender e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!(e.getEntity() instanceof Player) && mc.player != null && GsKern.isInGuhscape(mc.player)
                    && !GsInstellingLijst.aan(GsInstellingLijst.NAMEN_NPC)) {
                e.setCanRender(TriState.FALSE);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> GsHulpjes.reset());
    }
}
