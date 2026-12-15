package nl.juiced.guhs.feature.guhscape.client.instellingen;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.ui.GsInstellingenUi;
import nl.juiced.guhs.feature.guhscape.inv.GsItemActie;
import org.lwjgl.glfw.GLFW;

/**
 * Guhscape settings: what a LEFT click does (the top line of the menu).
 * <ul>
 *   <li>per target (a chicken, an oak, a townsguh, an item): the player's own choice, made with <b>Shift + right click</b> on it
 *   (the menu then lists "Linksklik: Hakken Eik" lines), kept as {@code linksklik.<target key>=<action key>};</li>
 *   <li>"Aanvallen": always right click / left click when the monster's level is lower or equal to yours / always left click
 *   (a monster above your level then has "Lopen hier" on top, as in the genre);</li>
 *   <li>inventory: Shift + left click = drop (when switched on).</li>
 * </ul>
 * Hooks: kern's {@code GsInvoer.regels} ends with {@link #orden}, {@code GsContextMenu.open} starts with {@link #kiesMenu}, the
 * interface's item menu uses {@link #items}.
 */
public final class GsLinksklik {
    static final String VOOR = "linksklik.";
    private static final String AANVALLEN = "gui.guhs.guhscape.actie.aanvallen", LOPEN = "gui.guhs.guhscape.actie.lopen";
    private static final Pattern LEVEL = Pattern.compile("level-(\\d+)");

    private GsLinksklik() {
    }

    // ---- keys -----------------------------------------------------------------------------------------------------------------

    /** A stable key for a component: its lang key, else its plain text. */
    static String sleutel(Component c) {
        if (c == null) {
            return null;
        }
        if (c.getContents() instanceof TranslatableContents t) {
            return t.getKey();
        }
        if (c.getContents() instanceof PlainTextContents p && !p.text().isBlank()) {
            return p.text().trim();
        }
        String s = c.getString();
        int haak = s.indexOf("  (");
        return (haak > 0 ? s.substring(0, haak) : s).trim();
    }

    /** All stored choices (the full setting keys "linksklik.<target>"). */
    static List<String> keuzes() {
        return GsInstellingen.sleutels(VOOR);
    }

    static void wisAlles() {
        for (String s : keuzes()) {
            GsInstellingen.wis(s);
        }
    }

    static Component doelNaam(String instelling) {
        return alsTekst(instelling.substring(VOOR.length()));
    }

    static Component actieNaam(String instelling) {
        return alsTekst(GsInstellingen.tekst(instelling, ""));
    }

    private static Component alsTekst(String s) {
        return s.indexOf(' ') < 0 && s.indexOf('.') > 0 ? Component.translatable(s) : Component.literal(s);
    }

    private static boolean shift() {
        Minecraft mc = Minecraft.getInstance();
        // (the sneak key counts too: it is Shift unless rebound, and test scripts can hold it)
        return InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT) || InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT)
                || mc.options.keyShift.isDown();
    }

    // ---- the world's menu -----------------------------------------------------------------------------------------------------

    /**
     * Kern's menu lines in the order this player wants: a stored choice for the target under the cursor goes on top; else an
     * "Aanvallen" line the rule says is right-click-only goes under "Lopen hier".
     */
    public static List<GsMenuRegel> orden(List<GsMenuRegel> regels) {
        if (regels.size() < 2) {
            return regels;
        }
        List<GsMenuRegel> l = new ArrayList<>(regels);
        // 1. the player's own choice (the first target that has one)
        for (int i = 0; i < l.size(); i++) {
            GsMenuRegel r = l.get(i);
            String doel = sleutel(r.doel());
            if (doel == null) {
                continue;
            }
            String keuze = GsInstellingen.tekst(VOOR + doel, null);
            if (keuze == null) {
                continue;
            }
            for (int j = 0; j < l.size(); j++) {
                GsMenuRegel k = l.get(j);
                if (keuze.equals(sleutel(k.actie())) && doel.equals(sleutel(k.doel()))) {
                    if (j > 0) {
                        l.add(0, l.remove(j));
                    }
                    return l;
                }
            }
        }
        // 2. the rule for "Aanvallen" (only when it is the top line)
        GsMenuRegel top = l.get(0);
        if (AANVALLEN.equals(sleutel(top.actie())) && !aanvalLinks(top)) {
            int lopen = -1;
            for (int j = 1; j < l.size(); j++) {
                if (LOPEN.equals(sleutel(l.get(j).actie()))) {
                    lopen = j;
                    break;
                }
            }
            if (lopen > 0) {
                l.add(0, l.remove(lopen));
            } else {
                l.add(l.remove(0));   // (no walk line: attacking goes to the bottom, the next line is the left click)
            }
        }
        return l;
    }

    /** May this "Aanvallen" line be the left click? */
    private static boolean aanvalLinks(GsMenuRegel r) {
        int regel = GsInstellingLijst.getal(GsInstellingLijst.AANVALLEN);
        if (regel == GsInstellingLijst.AANVAL_LINKS) {
            return true;
        }
        if (regel == GsInstellingLijst.AANVAL_RECHTS) {
            return false;
        }
        if (r.doel() == null) {
            return true;
        }
        Matcher m = LEVEL.matcher(r.doel().getString());
        if (!m.find()) {
            return true;
        }
        return Integer.parseInt(m.group(1)) <= GsInstellingenUi.gevechtsLevel();
    }

    /**
     * Shift + right click (setting on): instead of the normal menu, one "Linksklik: Hakken Eik" line per action of each target,
     * plus "Linksklik: standaard" per target with a stored choice. Without Shift the lines come back unchanged.
     */
    public static List<GsMenuRegel> kiesMenu(List<GsMenuRegel> regels) {
        if (!shift() || !GsInstellingLijst.aan(GsInstellingLijst.LINKSKLIK_KIEZEN) || !GsInstellingenUi.actief()) {
            return regels;
        }
        List<GsMenuRegel> uit = new ArrayList<>();
        List<String> gezien = new ArrayList<>();
        for (GsMenuRegel r : regels) {
            String doel = sleutel(r.doel()), actie = sleutel(r.actie());
            if (doel == null || actie == null) {
                continue;
            }
            Component naam = Component.translatable(GsInstellingLijst.PREFIX + "linksklik.menu", r.actie());
            uit.add(new GsMenuRegel(naam, r.doel(), () -> {
                GsInstellingen.zetTekst(VOOR + doel, actie);
                bericht(r.doel(), r.actie());
            }));
            if (!gezien.contains(doel)) {
                gezien.add(doel);
            }
        }
        for (String doel : gezien) {
            if (GsInstellingen.gekozen(VOOR + doel)) {
                Component d = alsTekst(doel);
                uit.add(new GsMenuRegel(Component.translatable(GsInstellingLijst.PREFIX + "linksklik.standaard_menu"), d, () -> {
                    GsInstellingen.wis(VOOR + doel);
                    bericht(d, null);
                }));
            }
        }
        return uit.isEmpty() ? regels : uit;
    }

    private static void bericht(Component doel, Component actie) {
        GsInstellingenUi.bericht(actie == null ? Component.translatable(GsInstellingLijst.PREFIX + "linksklik.gewist", doel)
                : Component.translatable(GsInstellingLijst.PREFIX + "linksklik.gezet", doel, actie));
    }

    // ---- the inventory --------------------------------------------------------------------------------------------------------

    /**
     * The actions of an inventory item in this player's order: Shift held + "Shift-klik = laten vallen" on -> "Laat vallen" first;
     * else a stored choice for this item first; else the item's own order.
     */
    public static List<GsItemActie> items(ItemStack st) {
        List<GsItemActie> l = new ArrayList<>(GsItemActie.voor(st));
        if (l.size() < 2) {
            return l;
        }
        if (GsInstellingLijst.aan(GsInstellingLijst.SHIFT_VALLEN) && shift() && l.remove(GsItemActie.LAAT_VALLEN)) {
            l.add(0, GsItemActie.LAAT_VALLEN);
            return l;
        }
        String keuze = GsInstellingen.tekst(VOOR + sleutel(st.getHoverName()), null);
        if (keuze != null) {
            for (int i = 1; i < l.size(); i++) {
                if (keuze.equals(sleutel(l.get(i).naam()))) {
                    l.add(0, l.remove(i));
                    break;
                }
            }
        }
        return l;
    }
}
