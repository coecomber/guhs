package nl.juiced.guhs.feature.guhscape.ui;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape (1.14) POC, slice ui: skills + XP curve, the 28-slot inventory, game messages and the OSRS-like interface with an own
 * guh look. See guhscape/CONTRACT_POC.md and guhscape/rapporten/RAPPORT_ui.md. Called from Features / FeaturesClient (one line
 * each, right below kern's GuhscapeFeature lines).
 */
public final class GsUiFeature {
    private GsUiFeature() {
    }

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> GsUiCommando.register(e));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                syncAlles(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                syncAlles(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                syncAlles(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> GsOrbs.vergeet(e.getEntity().getUUID()));
    }

    public static void payloads(PayloadRegistrar registrar) {
        GsUiPayloads.register(registrar);
    }

    /** Client only (FeaturesClient). */
    public static void client(IEventBus modBus) {
        nl.juiced.guhs.feature.guhscape.client.ui.GsUiClient.init(modBus);
    }

    /** Skills, inventory and orbs to the client. */
    public static void syncAlles(ServerPlayer p) {
        GsSkills.sync(p);
        GsInventaris.sync(p);
        GsOrbs.sync(p);
    }
}
