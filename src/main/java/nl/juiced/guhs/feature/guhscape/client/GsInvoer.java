package nl.juiced.guhs.feature.guhscape.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.mob.GsKip;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;

/**
 * The controls of Guhscape (client):
 * <ul>
 *   <li>the mouse is free (not grabbed, see {@code mixin.client.GsMuisMixin}); WASD, jumping, sneaking and mouse-look do nothing
 *   (an empty {@link ClientInput});</li>
 *   <li>left click = the default action of what is under the cursor (the top line of the menu: "Aanvallen Kip", "Hakken Boom",
 *   "Lopen hier"); right click = the menu ({@link GsContextMenu}); middle button drag / arrow keys = rotate the camera (the
 *   middle button is taken first of all, {@link #middelKnop}, and never reaches a panel, menu or conversation); scroll = zoom;
 *   R = run on/off;</li>
 *   <li>the ui slice's panels get clicks first: they listen to {@code InputEvent.MouseButton.Pre} at a HIGHER priority and cancel
 *   what they used, and set {@link #uiRaakt} so no hover text shows through them.</li>
 * </ul>
 */
public final class GsInvoer {
    /** The ui slice sets this: is this GUI point on one of its panels? (No world hover / clicks there.) */
    public static volatile BiPredicate<Double, Double> uiRaakt = (x, y) -> false;

    private static boolean binnen;
    private static CameraType vorigeCamera = CameraType.FIRST_PERSON;
    private static List<GsMenuRegel> hover = List.of();
    private static long hoverFrame = -1, frameTeller;
    private static boolean rennen;

    private GsInvoer() {
    }

    /** May the game NOT grab the mouse now? (The mouse mixin asks.) */
    public static boolean muisVrij() {
        return GsCamera.actief();
    }

    /** An input that never moves (Guhscape walks by clicking only). */
    static final class StilInput extends ClientInput {
        @Override
        public void tick() {
        }
    }

    /** Every client tick: in or out of Guhscape, keep the controls right. */
    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        boolean nu = GsCamera.actief();
        if (nu && !binnen) {
            binnen = true;
            vorigeCamera = mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK ? CameraType.FIRST_PERSON : mc.options.getCameraType();
            GsCamera.begin();
            GsLoopClient.reset();
            GsOverlay.reset();
            if (mc.screen == null) {
                mc.mouseHandler.releaseMouse();
            }
        } else if (!nu && binnen) {
            binnen = false;
            mc.options.setCameraType(vorigeCamera);
            GsContextMenu.sluit();
            GsCamera.sleep(false);
            if (p != null && p.input instanceof StilInput) {
                p.input = new KeyboardInput(mc.options);
            }
            if (mc.screen == null && p != null) {
                mc.mouseHandler.grabMouse();
            }
        }
        if (!nu || p == null) {
            return;
        }
        if (mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);   // (F5 does nothing here)
        }
        if (!(p.input instanceof StilInput)) {
            p.input = new StilInput();
        }
        if (mc.screen == null && mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.releaseMouse();
        }
        // (the keyboard's own attack/use keys and the hotbar do nothing here)
        while (mc.options.keyAttack.consumeClick() || mc.options.keyUse.consumeClick() || mc.options.keyPickItem.consumeClick()) {
            // drained
        }
    }

    /** Every frame (the hover is worked out once per frame). */
    static void frame() {
        frameTeller++;
    }

    static boolean binnen() {
        return binnen;
    }

    // =====================================================================================================================
    // mouse
    // =====================================================================================================================

    /**
     * The very first listener of all (golf 5 invoer): the middle mouse button is the camera's, always, and nothing else's. Its press
     * starts the drag (in the world, over a panel, with a menu or a conversation open) and is cancelled, so no panel, menu or
     * conversation box ever sees it (it used to close a conversation); its release ends the drag whatever is open by then. A
     * missed release is caught by GsCamera every frame (the real button state).
     */
    static void middelKnop(InputEvent.MouseButton.Pre e) {
        if (e.getButton() != GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (e.getAction() == GLFW.GLFW_RELEASE) {
            GsCamera.sleep(false);
        }
        if (!GsCamera.actief() || mc.screen != null && !(mc.screen instanceof nl.juiced.guhs.feature.guhscape.client.ui.GsUiDoorlaat)) {
            return;   // (a shop, the bank, chat: the screen's own)
        }
        if (e.getAction() == GLFW.GLFW_PRESS) {
            GsCamera.sleep(true);
        }
        e.setCanceled(true);
    }

    /** First of all clicks (highest priority, after the middle button): an open menu eats the click. */
    static void menuKlik(InputEvent.MouseButton.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (!GsCamera.actief() || mc.screen != null || !GsContextMenu.isOpen() || e.getButton() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            return;
        }
        if (e.getAction() == GLFW.GLFW_PRESS) {
            GsContextMenu.klik(muisX(), muisY());
        }
        e.setCanceled(true);
    }

    /** The world clicks (normal priority: the ui's panels had their chance first). */
    static void wereldKlik(InputEvent.MouseButton.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (!GsCamera.actief() || mc.screen != null) {
            return;
        }
        e.setCanceled(true);
        boolean druk = e.getAction() == GLFW.GLFW_PRESS;
        int knop = e.getButton();
        if (knop == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            return;   // (the camera's: middelKnop)
        }
        if (!druk || uiRaakt.test(muisX(), muisY())) {
            return;
        }
        List<GsMenuRegel> regels = regels(muisX(), muisY());
        if (knop == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (!regels.isEmpty()) {
                regels.get(0).doe().run();
            }
        } else if (knop == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            GsContextMenu.open((int) Math.round(muisX()), (int) Math.round(muisY()), regels);
        }
    }

    static void scroll(InputEvent.MouseScrollingEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (!GsCamera.actief() || mc.screen != null) {
            return;
        }
        e.setCanceled(true);
        if (!GsContextMenu.isOpen()) {
            GsCamera.zoom(e.getScrollDeltaY());
        }
    }

    static void toets(InputEvent.Key e) {
        Minecraft mc = Minecraft.getInstance();
        if (!GsCamera.actief() || mc.screen != null || e.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        if (e.getKey() == GLFW.GLFW_KEY_R) {
            zetRennen(!rennen);
        } else if (e.getKey() == GLFW.GLFW_KEY_ESCAPE && GsContextMenu.isOpen()) {
            GsContextMenu.sluit();
        }
    }

    static double muisX() {
        Minecraft mc = Minecraft.getInstance();
        return mc.mouseHandler.getScaledXPos(mc.getWindow());
    }

    static double muisY() {
        Minecraft mc = Minecraft.getInstance();
        return mc.mouseHandler.getScaledYPos(mc.getWindow());
    }

    /** The menu lines for what is under the cursor now (cached per frame; empty over the ui's panels). */
    static List<GsMenuRegel> hover() {
        Minecraft mc = Minecraft.getInstance();
        if (frameTeller != hoverFrame) {
            hoverFrame = frameTeller;
            double x = muisX(), y = muisY();
            hover = uiRaakt.test(x, y) ? List.of() : regels(x, y);
        }
        return hover;
    }

    // =====================================================================================================================
    // the lines of the menu
    // =====================================================================================================================

    static final int GEEL = 0xFFFFFF00, CYAAN = 0xFF00FFFF, ORANJE = 0xFFFF9F40, GROEN = 0xFF40FF40;

    /** Everything you can do with what is under this GUI point, the default action first. */
    static List<GsMenuRegel> regels(double gx, double gy) {
        GsPicker.Resultaat r = GsPicker.onder(gx, gy);
        List<GsMenuRegel> uit = new ArrayList<>();
        List<GsMenuRegel> onderzoek = new ArrayList<>();
        for (GsPicker.Doel d : r.doelen()) {
            Component naam = naam(d);
            switch (d.soort()) {
                case KIP -> uit.add(regel("gui.guhs.guhscape.actie.aanvallen", naam, "aanval", d, gx, gy, true));
                case ITEM -> uit.add(regel("gui.guhs.guhscape.actie.pakken", naam, "pak", d, gx, gy, true));
                case BOOM -> uit.add(regel("gui.guhs.guhscape.actie.hakken", naam, "hak", d, gx, gy, true));
                case LOKET -> uit.add(regel("gui.guhs.guhscape.actie.bankieren", naam, "bank", d, gx, gy, true));
                case STRONK -> {
                }
            }
            onderzoek.add(regel("gui.guhs.guhscape.actie.onderzoeken", naam, "onderzoek", d, gx, gy, false));
        }
        BlockPos tile = r.tile();
        if (tile != null) {
            uit.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.lopen"), null, () -> {
                stuur("loop", -1, tile);
                GsOverlay.kruis(gx, gy, false);
                GsLoopClient.doelTile = tile;
            }));
        }
        uit.addAll(onderzoek);
        nl.juiced.guhs.feature.guhscape.stad.client.GsStadClient.regels(uit, gx, gy);   // (slice stad: "Praten-met" a townsguh)
        nl.juiced.guhs.feature.guhscape.guhschool.client.GsGuhschoolClient.regels(uit, gx, gy);   // (golf 3 guhschool: guides, "Instappen" the boat)
        nl.juiced.guhs.feature.guhscape.skill.dorp.client.DorpClient.regels(uit, gx, gy);   // (golf 3, skills-dorp)
        nl.juiced.guhs.feature.guhscape.skill.bos.client.GsBosClient.regels(uit, gx, gy);   // (golf 3 skills-bos: fishing spots, fires, traps)
        nl.juiced.guhs.feature.guhscape.quest.client.GsQuestClient.regels(uit, gx, gy);   // (golf 3 quests: the farm)
        nl.juiced.guhs.feature.guhscape.skill.berg.client.GsBergClient.regels(uit, gx, gy);   // (golf 3 berg: rocks, stations, altars)
        nl.juiced.guhs.feature.guhscape.ritme.client.RitmeClient.regels(uit, gx, gy);   // (golf 3 ritme: "Aanvallen" the ritme-Mika)
        nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtClient.regels(uit, r.doelen());   // (gevecht: a chosen spell -> "Werpen")
        nl.juiced.guhs.feature.guhscape.riool.client.RioolClient.regels(uit, gx, gy);   // (riool: "Wegtrappen" / "Oppakken" a cheese chunk)
        nl.juiced.guhs.feature.guhscape.wereld.lader.client.GsLaderClient.regels(uit, gx, gy);   // (golf 4 lader: "Binnengaan" / "Klimmen" / "Instappen" of plekken.csv)
        nl.juiced.guhs.feature.guhscape.baas.client.BaasClient.regels(uit, gx, gy);   // (golf 4 bazenA: "Snoeien" a Stekje, the baron's garlic / stake)
        nl.juiced.guhs.feature.guhscape.baas2.client.Baas2Client.regels(uit, gx, gy);   // (golf 4 bazenB: "Aanporren" instead of "Aanvallen" a sleeping boss)
        nl.juiced.guhs.feature.guhscape.baas3.client.Baas3Client.regels(uit, gx, gy);   // (golf 4 bazenC: "Verbannen" a sagging Prutsel)
        return nl.juiced.guhs.feature.guhscape.client.instellingen.GsLinksklik.orden(uit);   // (golf 3: the player's left-click choices)
    }

    private static GsMenuRegel regel(String actie, Component naam, String soort, GsPicker.Doel d, double gx, double gy, boolean kruis) {
        Entity e = d.entity();
        BlockPos pos = d.pos();
        return new GsMenuRegel(Component.translatable(actie), naam, () -> {
            stuur(soort, e == null ? -1 : e.getId(), pos);
            if (kruis) {
                GsOverlay.kruis(gx, gy, true);
                GsLoopClient.doelTile = null;
            }
        });
    }

    private static Component naam(GsPicker.Doel d) {
        Minecraft mc = Minecraft.getInstance();
        return switch (d.soort()) {
            case KIP -> nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtClient.naam(d.entity());   // (gevecht: name + level in colour)
            case ITEM -> {
                ItemEntity it = (ItemEntity) d.entity();
                MutableComponent c = it.getItem().getHoverName().copy().withColor(ORANJE);
                yield it.getItem().getCount() > 1 ? c.append(Component.literal(" (" + it.getItem().getCount() + ")").withColor(ORANJE)) : c;
            }
            case BOOM -> {
                GsBoom.Soort s = mc.level == null ? null : GsPicker.boomSoort(mc.level, d.pos());
                yield Component.translatable(s == null ? "gui.guhs.guhscape.boom.boom" : s.naamSleutel()).withColor(CYAAN);
            }
            case STRONK -> Component.translatable("gui.guhs.guhscape.boom.stronk_naam").withColor(CYAAN);
            case LOKET -> Component.translatable("gui.guhs.guhscape.loket").withColor(CYAAN);
        };
    }

    private static void stuur(String actie, int entity, BlockPos pos) {
        ClientPacketDistributor.sendToServer(new GsPayloads.Klik(actie, entity, pos));
    }

    // =====================================================================================================================
    // for the ui slice
    // =====================================================================================================================

    /** Run on / off (the run orb can call this; R does the same). */
    public static void zetRennen(boolean aan) {
        rennen = aan;
        ClientPacketDistributor.sendToServer(new GsPayloads.Rennen(aan));
    }

    /** The server told us whether we run (status). */
    static void rennen(boolean aan) {
        rennen = aan;
    }

    public static boolean rent() {
        return rennen;
    }
}
