package nl.juiced.guhs.feature.guhscape.client.instellingen;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.guhscape.client.GsContextMenu;
import nl.juiced.guhs.feature.guhscape.client.ui.GsInstellingenUi;
import nl.juiced.guhs.feature.guhscape.client.ui.GsUiDoorlaat;
import nl.juiced.guhs.feature.guhscape.client.ui.GsZijpaneelHaak;

/**
 * Guhscape settings: the F-keys of the side panel, as in the genre. Defaults: F1 Inventaris, F2 Gebeden, F3 Spreuken (magie),
 * F4 Uitrusting; every tab can get F1..F12 or Esc (dialog {@link GsToetsenScherm}); a key is on one tab at most.
 * <p><b>Minecraft's own F-keys.</b> While you play Guhscape (interface shown, no screen open) a key that is on a tab is taken
 * BEFORE the game sees it ({@code mixin.client.GsToetsMixin} on {@code KeyboardHandler.keyPress}), so F1 no longer hides the HUD,
 * F3 no longer opens the debug screen, F2 no longer takes a screenshot, F4 no longer switches game mode. The vanilla functions stay
 * reachable:
 * <ul>
 *   <li><b>Shift + the F-key</b> always goes to Minecraft (Shift+F3 = the debug screen, F3 held as usual for F3+G etc. once the
 *   screen is open; Shift+F1 = hide the HUD; Shift+F2 = screenshot; Shift+Esc = the pause menu when Esc is on a tab);</li>
 *   <li>an F-key on no tab works as always (F5, F11...);</li>
 *   <li>"F-toetsen van Guhscape" off in the settings: every key is Minecraft's again;</li>
 *   <li>outside Guhscape nothing changes.</li>
 * </ul>
 * The release of a taken key is taken too (vanilla's F3 toggles the debug screen on RELEASE).
 */
public final class GsFToetsen {
    public static final int GEEN = 0, ESC = 256, F1 = 290, F12 = 301;
    /** Tabs 0..8: 0 inventaris, 1 uitrusting, 2 skills, 3 quests, 4 gebeden, 5 spreuken, 6 vrienden, 7 instellingen, 8 gevecht. */
    public static final int TABS = 9;
    private static final int[] STANDAARD = {F1, F1 + 3, 0, 0, F1 + 1, F1 + 2, 0, 0, 0};
    private static final Set<Integer> GEVANGEN = new HashSet<>();

    private GsFToetsen() {
    }

    static String sleutel(int tab) {
        return "toetsen.tab." + tab;
    }

    /** The key on this tab (GLFW code; 0 = none). */
    public static int toets(int tab) {
        return GsInstellingen.getal(sleutel(tab), tab >= 0 && tab < TABS ? STANDAARD[tab] : 0);
    }

    /** Puts this key on this tab (and takes it off any other tab). */
    static void zet(int tab, int key) {
        if (key != GEEN) {
            for (int t = 0; t < TABS; t++) {
                if (t != tab && toets(t) == key) {
                    GsInstellingen.zetGetal(sleutel(t), GEEN);
                }
            }
        }
        GsInstellingen.zetGetal(sleutel(tab), key);
    }

    static void standaard() {
        for (int t = 0; t < TABS; t++) {
            GsInstellingen.wis(sleutel(t));
        }
        GsInstellingen.wis(GsInstellingLijst.TOETSEN_AAN);
        GsInstellingen.wis(GsInstellingLijst.ESC_SLUIT);
    }

    static Component naam(int key) {
        if (key == ESC) {
            return Component.literal("Esc");
        }
        if (key >= F1 && key <= F12) {
            return Component.literal("F" + (key - F1 + 1));
        }
        return Component.translatable(GsInstellingLijst.PREFIX + "toetsen.geen");
    }

    static boolean kiesbaar(int key) {
        return key == ESC || key >= F1 && key <= F12;
    }

    private static int tabVoor(int key) {
        for (int t = 0; t < TABS; t++) {
            if (toets(t) == key) {
                return t;
            }
        }
        return -1;
    }

    /**
     * From the mixin, for every key event: true = Guhscape used it (the game must not see it).
     *
     * @param actie 0 release, 1 press, 2 repeat
     */
    public static boolean vang(int actie, KeyEvent e) {
        int key = e.key();
        if (actie == 0) {
            return GEVANGEN.remove(key);
        }
        if (actie == 2) {
            return GEVANGEN.contains(key);
        }
        if (!kiesbaar(key) || e.hasShiftDown() || !GsInstellingenUi.actief() || !GsInstellingLijst.aan(GsInstellingLijst.TOETSEN_AAN)) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || mc.screen != null && !(mc.screen instanceof GsUiDoorlaat)) {
            return false;
        }
        if (key == ESC && GsInstellingLijst.aan(GsInstellingLijst.ESC_SLUIT)) {
            // Esc first closes what is open: the right-click menu, a sub-panel of the Instellingen tab
            if (GsContextMenu.isOpen()) {
                GsContextMenu.sluit();
                GEVANGEN.add(key);
                return true;
            }
            if (GsInstellingenUi.subPaneel() >= 0) {
                GsZijpaneelHaak.sluit();
                GEVANGEN.add(key);
                return true;
            }
        }
        int tab = tabVoor(key);
        if (tab < 0) {
            return false;
        }
        GEVANGEN.add(key);
        if (tab < GsInstellingenUi.tabs()) {
            GsInstellingenUi.zetTab(tab);
        }
        return true;   // (a tab that is not there yet, e.g. Gevecht before its slice: the key is still Guhscape's)
    }
}
