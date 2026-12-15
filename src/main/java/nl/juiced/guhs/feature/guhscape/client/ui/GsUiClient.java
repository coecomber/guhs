package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhKeys;
import nl.juiced.guhs.feature.guhscape.client.GsContextMenu;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.ui.GsUiPayloads;
import org.lwjgl.glfw.GLFW;

/**
 * Guhscape ui (client): the OSRS-like interface with an own guh look, drawn as ONE gui layer above everything while you are in
 * Guhscape (or in the dev test mode: key F6 or {@code /guhs guhscape uitest}):
 * <ul>
 *   <li>side panel bottom right ({@link GsZijpaneel}), minimap + orbs top right ({@link GsMinimap}), chat bottom left
 *   ({@link GsChatPaneel}), XP drops ({@link GsXpDruppels}), the mouse-over line top left, tooltips; the right-click menu is
 *   kern's {@link GsContextMenu} (one look for world and interface);</li>
 *   <li>the vanilla HUD (hotbar, hearts, hunger, armour, air, xp bar, crosshair, effects, item name, chat when not typing) and
 *   JourneyMap's minimap are hidden;</li>
 *   <li>clicks: {@code InputEvent.MouseButton.Pre} at HIGH priority takes every click that lands on the interface (and cancels
 *   it, so kern's camera never sees it); other clicks go on to kern. This works with a released cursor and no screen, and with
 *   a screen marked {@link GsUiDoorlaat}.</li>
 * </ul>
 */
public final class GsUiClient {
    public static final KeyMapping TEST = new KeyMapping("key.guhs.guhscape_uitest", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, GuhKeys.CATEGORY);
    /** Kern sets this: a click on the compass (turn the camera to the north). */
    public static Runnable kompasHaak = () -> {
    };

    private static final Set<Identifier> VERBORGEN = Set.of(VanillaGuiLayers.HOTBAR, VanillaGuiLayers.PLAYER_HEALTH, VanillaGuiLayers.ARMOR_LEVEL,
            VanillaGuiLayers.FOOD_LEVEL, VanillaGuiLayers.AIR_LEVEL, VanillaGuiLayers.EXPERIENCE_LEVEL, VanillaGuiLayers.CONTEXTUAL_INFO_BAR,
            VanillaGuiLayers.CONTEXTUAL_INFO_BAR_BACKGROUND, VanillaGuiLayers.VEHICLE_HEALTH, VanillaGuiLayers.CROSSHAIR, VanillaGuiLayers.EFFECTS,
            VanillaGuiLayers.SELECTED_ITEM_NAME, VanillaGuiLayers.SPECTATOR_TOOLTIP);
    private static final Identifier LAAG = Guhs.id("gs_ui");
    /** Mouse buttons whose press the interface took (their release is taken too). */
    private static final Set<Integer> INGEDRUKT = new HashSet<>();
    private static boolean wasActief;

    private GsUiClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(TEST));
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(LAAG, GsUiClient::teken));
        ontvangers();
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (RenderGuiLayerEvent.Pre e) -> {
            if (!GsUiStaat.actief() || e.getName().equals(LAAG)) {
                return;
            }
            if (VERBORGEN.contains(e.getName()) || "appleskin".equals(e.getName().getNamespace())
                    || (e.getName().equals(VanillaGuiLayers.CHAT) && !(Minecraft.getInstance().screen instanceof ChatScreen))) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, GsUiClient::muisKnop);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (InputEvent.MouseScrollingEvent e) -> {
            if (scroll(e.getScrollDeltaY())) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (ScreenEvent.MouseScrolled.Pre e) -> {
            if (e.getScreen() instanceof GsUiDoorlaat && scroll(e.getScrollDeltaY())) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent e) -> {
            if (!e.isCanceled() && GsUiStaat.actief() && !(e instanceof ClientChatReceivedEvent.System s && s.isOverlay())) {
                GsUiStaat.bericht(e.getMessage(), e.isSystem() ? GsBericht.SPEL : GsBericht.OPENBAAR);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            GsUiStaat.wis();
            GsContextMenu.sluit();
            GsJmStil.terug();
        });
    }

    private static void ontvangers() {
        GsUiPayloads.skillsOntvanger = p -> {
            for (int i = 0; i < Math.min(GsSkill.AANTAL, p.tienden().size()); i++) {
                GsUiStaat.XP[i] = p.tienden().get(i);
            }
        };
        GsUiPayloads.invOntvanger = p -> {
            for (int i = 0; i < GsInventaris.VAKKEN; i++) {
                GsUiStaat.VAKKEN.set(i, i < p.vakken().size() ? p.vakken().get(i) : ItemStack.EMPTY);
            }
            if (GsUiStaat.gekozenVak >= 0 && GsUiStaat.VAKKEN.get(GsUiStaat.gekozenVak).isEmpty()) {
                GsUiStaat.gekozenVak = -1;
            }
        };
        GsUiPayloads.berichtOntvanger = p -> {
            if (GsUiStaat.actief()) {
                GsUiStaat.bericht(p.tekst(), p.soort());
            } else {
                Minecraft.getInstance().gui.getChat().addClientSystemMessage(p.tekst());
            }
        };
        GsUiPayloads.orbsOntvanger = p -> {
            GsUiStaat.hp = p.hp();
            GsUiStaat.gebed = p.gebed();
            GsUiStaat.energie = p.energie();
            GsUiStaat.rennen = p.rennen();
        };
        GsUiPayloads.dropOntvanger = p -> {
            GsSkill s = GsSkill.vanIndex(p.skill());
            if (s == null) {
                return;
            }
            GsXpDruppels.voegToe(s, p.tienden());
            if (p.nieuwLevel() > 0) {
                levelOmhoog(s, p.nieuwLevel());
            }
        };
        GsUiPayloads.testOntvanger = p -> zetTest(p.aan());
    }

    private static void levelOmhoog(GsSkill s, int level) {
        GsChatPaneel.banner(s, level);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            mc.player.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.25f);
            for (int i = 0; i < 14; i++) {
                double a = i / 14.0 * Math.PI * 2;
                mc.level.addParticle(i % 2 == 0 ? ParticleTypes.HEART : ParticleTypes.NOTE, mc.player.getX() + Math.cos(a) * 0.8,
                        mc.player.getY() + 1.2 + (i % 3) * 0.3, mc.player.getZ() + Math.sin(a) * 0.8, i / 14.0, 0.05, 0);
            }
        }
    }

    static void zetTest(boolean aan) {
        Minecraft mc = Minecraft.getInstance();
        GsUiStaat.testModus = aan;
        if (aan) {
            stuur(new GsUiPayloads.VraagSync());
        } else if (mc.screen == null && !mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.grabMouse();
        }
        GsContextMenu.sluit();
    }

    public static void stuur(CustomPacketPayload p) {
        if (Minecraft.getInstance().getConnection() != null) {
            ClientPacketDistributor.sendToServer(p);
        }
    }

    static void klikGeluid() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.3f, 0.35f));
    }

    // ---- tick -----------------------------------------------------------------------------------------------------------------

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        while (TEST.consumeClick()) {
            zetTest(!GsUiStaat.testModus);
        }
        boolean actief = GsUiStaat.actief();
        if (actief && !wasActief) {
            stuur(new GsUiPayloads.VraagSync());
        }
        wasActief = actief;
        GsJmStil.tick(actief);
        if (!actief) {
            return;
        }
        GsMinimap.tick();
        // the dev test mode: a free cursor (in Guhscape itself kern's camera does this)
        if (GsUiStaat.testModus && mc.screen == null && mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.releaseMouse();
        }
    }

    // ---- drawing --------------------------------------------------------------------------------------------------------------

    private static void teken(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (!GsUiStaat.actief() || mc.options.hideGui) {
            return;
        }
        double mx = GsUiTeken.muisX(), my = GsUiTeken.muisY();
        boolean muisVrij = !mc.mouseHandler.isMouseGrabbed() && (mc.screen == null || mc.screen instanceof GsUiDoorlaat);
        if (!muisVrij || GsContextMenu.isOpen()) {
            // (no hover effects under a grabbed cursor; under an open menu only the menu reacts)
            if (!muisVrij) {
                mx = -1000;
                my = -1000;
            }
        }
        double hx = GsContextMenu.isOpen() ? -1000 : mx, hy = GsContextMenu.isOpen() ? -1000 : my;
        float s = GsUiTeken.schaal();
        g.pose().pushMatrix();
        g.pose().scale(s, s);
        List<Component> tip = new ArrayList<>();
        GsChatPaneel.teken(g, hx, hy);
        GsZijpaneel.teken(g, hx, hy, tip);
        GsMinimap.teken(g, hx, hy, tip);
        GsXpDruppels.teken(g);
        nl.juiced.guhs.feature.guhscape.quest.client.GsQuestHud.teken(g, hx, hy, tip);   // (golf 3 quests: tracker, conversation box, minimap arrow, scroll)
        Component muis = GsZijpaneel.muisTekst(hx, hy);
        if (muis != null) {
            GsUiTeken.tekst(g, muis, 4, 4, GsUiTeken.TEKST);
        }
        if (GsUiStaat.testModus) {
            GsUiTeken.tekst(g, Component.translatable("guhscape.uitest.label"), 4, 16, 0x90FFC8DC);
        }
        g.nextStratum();
        GsChatPaneel.tekenBanner(g);
        if (!tip.isEmpty()) {
            g.nextStratum();
            GsUiTeken.tooltip(g, tip, (int) hx, (int) hy);
        }
        g.pose().popMatrix();
        if (GsContextMenu.isOpen() && !GsCamera.actief()) {
            // (the dev test mode outside the dimension: kern only draws its menu inside Guhscape, so draw it here)
            double gx = mx * s, gy = my * s;
            GsContextMenu.muis(gx, gy);
            g.nextStratum();
            GsContextMenu.teken(g, gx, gy);
        }
    }

    // ---- input ----------------------------------------------------------------------------------------------------------------

    /** May the interface take mouse input now (no foreign screen above it)? */
    private static boolean invoerVrij() {
        Minecraft mc = Minecraft.getInstance();
        if (!GsUiStaat.actief() || mc.getOverlay() != null || mc.options.hideGui) {
            return false;
        }
        Screen sc = mc.screen;
        return sc == null ? !mc.mouseHandler.isMouseGrabbed() || GsUiStaat.testModus : sc instanceof GsUiDoorlaat;
    }

    static boolean raakt(double mx, double my) {
        return GsZijpaneel.raakt(mx, my) || GsMinimap.raakt(mx, my) || GsChatPaneel.raakt(mx, my) || nl.juiced.guhs.feature.guhscape.quest.client.GsQuestHud.raakt(mx, my);
    }

    /** Kern ({@code GsInvoer.uiRaakt}): is this point (GUI-scaled coordinates) on the interface? */
    public static boolean raaktGui(double guiX, double guiY) {
        if (!GsUiStaat.actief() || Minecraft.getInstance().options.hideGui) {
            return false;
        }
        float s = GsUiTeken.schaal();
        return raakt(guiX / s, guiY / s);
    }

    private static void muisKnop(InputEvent.MouseButton.Pre e) {
        int knop = e.getButton();
        if (e.getAction() == GLFW.GLFW_RELEASE) {
            if (INGEDRUKT.remove(knop)) {
                e.setCanceled(true);
                if (invoerVrij()) {
                    double mx = GsUiTeken.muisX(), my = GsUiTeken.muisY();
                    if (GsZijpaneel.raakt(mx, my) || knop == 0) {
                        GsZijpaneel.los(mx, my, knop);
                    }
                }
            }
            return;
        }
        if (e.getAction() != GLFW.GLFW_PRESS || !invoerVrij()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.mouseHandler.isMouseGrabbed()) {
            // (test mode: the cursor is released on the next tick; this click only frees it)
            mc.mouseHandler.releaseMouse();
            e.setCanceled(true);
            INGEDRUKT.add(knop);
            return;
        }
        double mx = GsUiTeken.muisX(), my = GsUiTeken.muisY();
        if (GsContextMenu.isOpen()) {
            // (inside Guhscape kern's own listener took this click first; this is the dev test mode outside it)
            float s = GsUiTeken.schaal();
            GsContextMenu.klik(mx * s, my * s);
            e.setCanceled(true);
            INGEDRUKT.add(knop);
            return;
        }
        if (nl.juiced.guhs.feature.guhscape.quest.client.GsQuestHud.druk(mx, my, knop, raakt(mx, my))) {   // (golf 3 quests: conversation box first)
            e.setCanceled(true);
            INGEDRUKT.add(knop);
            return;
        }
        if (GsZijpaneel.raakt(mx, my)) {
            GsZijpaneel.druk(mx, my, knop);
        } else if (GsMinimap.raakt(mx, my)) {
            GsMinimap.druk(mx, my, knop);
        } else if (GsChatPaneel.raakt(mx, my)) {
            GsChatPaneel.druk(mx, my, knop);
        } else {
            // a click in the world: kern's (an item chosen with "Gebruik" stays chosen for kern to read via GsUiStaat.gekozenVak);
            // in the dev test mode nothing else may happen (no vanilla attack, no grabbing the cursor)
            if (GsUiStaat.testModus && mc.screen == null) {
                GsUiStaat.gekozenVak = -1;
                e.setCanceled(true);
                INGEDRUKT.add(knop);
            }
            return;
        }
        e.setCanceled(true);
        INGEDRUKT.add(knop);
    }

    private static boolean scroll(double delta) {
        if (!invoerVrij()) {
            return false;
        }
        double mx = GsUiTeken.muisX(), my = GsUiTeken.muisY();
        if (GsChatPaneel.raakt(mx, my)) {
            GsChatPaneel.scroll(delta);
            return true;
        }
        if (GsZijpaneel.raakt(mx, my) && nl.juiced.guhs.feature.guhscape.quest.client.GsQuestTab.scroll(delta)) {
            return true;   // (golf 3 quests: the journal scrolls)
        }
        return raakt(mx, my);
    }
}
