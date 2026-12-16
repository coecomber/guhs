package nl.juiced.guhs.feature.guhscape.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.GuhscapeFeature;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;

/**
 * The client side of Guhscape's kern: the camera ({@link GsCamera}), the controls ({@link GsInvoer}), your guh walking smoothly
 * ({@link GsLoopClient}), hitsplats / HP bars / click cross / hover text ({@link GsOverlay}), the menu ({@link GsContextMenu}), the
 * login screen, and the chicken's renderer (the vanilla chicken). For the ui slice: {@link #status()}, {@link GsInvoer#zetRennen},
 * {@link #uitloggen()}, {@link GsInvoer#uiRaakt}.
 */
public final class GsKernClient {
    @Nullable
    private static GsPayloads.Status status;

    private GsKernClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> nl.juiced.guhs.feature.guhscape.mob.model.client.GsModelClient.kip(event));   // (golf 4 monsters: the kip model)
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerBelowAll(Guhs.id("guhscape_wereld"), GsOverlay::tekenWereld));
        GsKoppelingClient.init();
        GsPadZienClient.init(modBus);   // (loop fix: pad zien + frame log)
        GsPayloads.stapOntvanger = GsLoopClient::ontvang;
        GsPayloads.splatOntvanger = GsOverlay::splat;
        GsPayloads.statusOntvanger = s -> {
            status = s;
            GsInvoer.rennen(s.rennen());
        };
        GsPayloads.loginOntvanger = () -> Minecraft.getInstance().setScreen(new GsLoginScherm());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> GsInvoer.tick());
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre e) -> {
            if (e.getEntity() instanceof LocalPlayer p && p == Minecraft.getInstance().player && GsCamera.actief()) {
                GsLoopClient.tick(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof LocalPlayer p && p == Minecraft.getInstance().player && GsCamera.actief()) {
                GsLoopClient.naTick(p);   // (loop fix: undo vanilla's pushes after the tick)
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> {
            GsInvoer.frame();
            GsCamera.frame();
            if (GsCamera.actief()) {
                GsContextMenu.muis(GsInvoer.muisX(), GsInvoer.muisY());
            }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> GsCamera.fov(e));
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> GsOverlay.tekenBoven(e.getGuiGraphics()));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (InputEvent.MouseButton.Pre e) -> GsInvoer.middelKnop(e));   // (first: the camera's)
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (InputEvent.MouseButton.Pre e) -> GsInvoer.menuKlik(e));
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, (InputEvent.MouseButton.Pre e) -> GsInvoer.wereldKlik(e));
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent e) -> GsInvoer.scroll(e));
        NeoForge.EVENT_BUS.addListener((InputEvent.Key e) -> GsInvoer.toets(e));
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e) -> {
            if (GsCamera.actief()) {
                e.setSwingHand(false);
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ExtractBlockOutlineRenderStateEvent e) -> {
            if (GsCamera.actief()) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            status = null;
            GsLoopClient.reset();
            GsOverlay.reset();
            GsContextMenu.sluit();
        });
    }

    /** Your Levenspunten (now, max) and run state as the server last said, or null (not in Guhscape yet). */
    @Nullable
    public static GsPayloads.Status status() {
        return status;
    }

    /** Log out of Guhscape (e.g. a button in the ui's settings tab). */
    public static void uitloggen() {
        ClientPacketDistributor.sendToServer(new GsPayloads.Uitloggen());
    }
}
