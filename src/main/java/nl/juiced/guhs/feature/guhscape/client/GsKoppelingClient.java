package nl.juiced.guhs.feature.guhscape.client;

import java.lang.reflect.Method;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.ui.GsUiClient;

/**
 * 1.14 Guhscape POC, integration (kern + ui), client side: the ui's panels block the world (no hover text or world click through
 * them), the compass turns the camera back to north, and Jade's "what am I looking at" box is off inside Guhscape (it follows the
 * player's own crosshair, which means nothing there). The menu: the ui opens kern's {@link GsContextMenu} (one look). Kern's play
 * mode has no Screen (the cursor is simply released), so no screen needs the ui's {@code GsUiDoorlaat} marker.
 * Called once from {@link GsKernClient#init}. The server half is {@code GsKoppeling}.
 */
public final class GsKoppelingClient {
    private static final Logger LOG = LogManager.getLogger("Guhscape");
    private static boolean binnen;
    /** Jade's own setting before we switched its box off (null: we did not touch it). */
    private static Boolean jadeVoor;

    private GsKoppelingClient() {
    }

    static void init() {
        GsInvoer.uiRaakt = GsUiClient::raaktGui;
        GsUiClient.kompasHaak = GsCamera::noord;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            boolean nu = GsCamera.actief();
            if (nu != binnen) {
                binnen = nu;
                jade(nu);
            }
        });
    }

    /** Jade's tooltip off while in Guhscape, back to what it was after (by reflection: Jade is optional). */
    private static void jade(boolean inGuhscape) {
        if (!ModList.get().isLoaded("jade")) {
            return;
        }
        try {
            Class<?> c = Class.forName("snownee.jade.api.config.IWailaConfig");
            Object general = c.getMethod("general").invoke(c.getMethod("get").invoke(null));
            Method zet = general.getClass().getMethod("setDisplayTooltip", boolean.class);
            if (inGuhscape) {
                jadeVoor = (Boolean) general.getClass().getMethod("shouldDisplayTooltip").invoke(general);
                zet.invoke(general, false);
            } else if (jadeVoor != null) {
                zet.invoke(general, jadeVoor);
                jadeVoor = null;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            LOG.debug("Guhscape: could not switch Jade's tooltip", ex);
        }
    }
}
