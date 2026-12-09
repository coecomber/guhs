package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;

/** Guhscape ui (client): what the interface knows (from the server's sync) and its own little settings. */
public final class GsUiStaat {
    public record Regel(Component tekst, int soort, long tijd) {
    }

    static final long[] XP = new long[GsSkill.AANTAL];
    static final List<ItemStack> VAKKEN = new ArrayList<>();
    static final List<Regel> BERICHTEN = new ArrayList<>();
    static final int MAX_BERICHTEN = 100;

    static int hp = -1, gebed = -1, energie = 10000;
    static boolean rennen;
    /** Dev: the interface outside the dimension (F6 or /guhs guhscape uitest). */
    static boolean testModus;

    // the tabs: 0 inventaris, 1 uitrusting, 2 skills, 3 quests, 4 gebeden, 5 spreuken, 6 vrienden, 7 instellingen
    static int tab = 0;
    /** The item chosen with "Gebruik" (-1 = none). */
    static int gekozenVak = -1;
    /** Chat filter: 0 everything, 1 game, 2 public. */
    static int chatFilter = 0;
    static int chatScroll = 0;

    // Instellingen (client only, this session)
    static int grootteExtra = 0;
    static boolean xpDruppels = true;
    static boolean minimapDraait = true;

    static {
        XP[GsSkill.LEVENSPUNTEN.ordinal()] = GsXp.xpVoor(GsSkills.START_LEVENSPUNTEN) * 10;
        for (int i = 0; i < GsInventaris.VAKKEN; i++) {
            VAKKEN.add(ItemStack.EMPTY);
        }
    }

    private GsUiStaat() {
    }

    /** Is the interface shown (in Guhscape, or the dev test mode)? */
    public static boolean actief() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && (testModus || GsKern.isInGuhscape(mc.player));
    }

    public static boolean testModus() {
        return testModus;
    }

    /** The slot chosen with "Gebruik" (-1 = none), for kern's use-on-world-object later. */
    public static int gekozenVak() {
        return gekozenVak;
    }

    public static void wisGekozen() {
        gekozenVak = -1;
    }

    static int level(GsSkill s) {
        return s.beschikbaar() ? GsXp.levelTienden(XP[s.ordinal()]) : 1;
    }

    static void bericht(Component c, int soort) {
        BERICHTEN.add(new Regel(c, soort, System.currentTimeMillis()));
        while (BERICHTEN.size() > MAX_BERICHTEN) {
            BERICHTEN.remove(0);
        }
        chatScroll = 0;
    }

    static void wis() {
        java.util.Arrays.fill(XP, 0);
        XP[GsSkill.LEVENSPUNTEN.ordinal()] = GsXp.xpVoor(GsSkills.START_LEVENSPUNTEN) * 10;
        for (int i = 0; i < VAKKEN.size(); i++) {
            VAKKEN.set(i, ItemStack.EMPTY);
        }
        BERICHTEN.clear();
        hp = -1;
        gebed = -1;
        energie = 10000;
        rennen = false;
        testModus = false;
        gekozenVak = -1;
    }
}
