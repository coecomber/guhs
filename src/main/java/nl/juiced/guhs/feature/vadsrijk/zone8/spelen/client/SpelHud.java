package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.vadsrijk.hud.client.HudBewerker;
import nl.juiced.guhs.feature.vadsrijk.hud.client.HudIndeling;
import nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.taal.Tekst;

/** The games' HUD (movable in the HUD editor, part "z8spel"): name, time left, your score, the game's own lines; and cream on your visor. */
public final class SpelHud {
    private static final int BREED = 190;
    @Nullable
    private static CompoundTag staat;
    private static long ontvangen, slagroomTot, slagroomVan;
    private static int slagroomMaat;

    private SpelHud() {
    }

    static void init() {
        SpelPayloads.hudOntvanger = t -> {
            staat = t.isEmpty() ? null : t;
            ontvangen = System.currentTimeMillis();
        };
        SpelPayloads.slagroomOntvanger = w -> {
            slagroomMaat = w & 3;
            slagroomVan = System.currentTimeMillis();
            slagroomTot = slagroomVan + (w >> 2) * 50L;
        };
        HudIndeling.registreer("z8spel", "vadsrijk.uhud.deel.z8spel", (w, h) -> new int[] {w / 2 - BREED / 2, 4, BREED, 46});
        RijkHud.voegToe("z8spel", 142, SpelHud::teken);
    }

    static void wis() {
        staat = null;
        slagroomTot = 0;
    }

    private static boolean actief() {
        return staat != null && System.currentTimeMillis() - ontvangen < 2500;
    }

    /** Playing right now (not signing up, not counting down)? */
    static boolean bezig() {
        return actief() && "BEZIG".equals(staat.getStringOr("Fase", ""));
    }

    static void teken(GuiGraphicsExtractor g, Font f, int w, int h, float pt) {
        Minecraft mc = Minecraft.getInstance();
        slagroom(g, w, h);
        boolean bewerken = mc.screen instanceof HudBewerker;
        int[] plek = RijkHud.PLAATSER == null ? new int[] {w / 2 - BREED / 2, 4, BREED, 46}
                : RijkHud.PLAATSER.plek("z8spel", new int[] {w / 2 - BREED / 2, 4, BREED, 46}, w, h);
        CompoundTag t = staat;
        if (t == null || !actief() || mc.options.hideGui) {
            if (bewerken) {
                g.fill(plek[0], plek[1], plek[0] + BREED, plek[1] + 30, 0xA0181820);
                g.text(f, Component.translatable(Z8SpelKern.K + "hud.voorbeeld"), plek[0] + 4, plek[1] + 4, 0xFFFFE27A, true);
            }
            return;
        }
        List<Component> regels = new ArrayList<>();
        for (Tag tag : t.getListOrEmpty("Regels")) {
            if (tag instanceof CompoundTag c) {
                regels.add(Tekst.get(c, "T"));
            }
        }
        int breed = BREED;
        for (Component r : regels) {
            breed = Math.max(breed, Math.min(w - 8, f.width(r) + 10));
        }
        int x = plek[0] + (BREED - breed) / 2, y = plek[1], hoog = 22 + regels.size() * 10;
        g.fill(x, y, x + breed, y + hoog, 0xA0181820);
        g.fill(x, y, x + breed, y + 1, 0xFFFFD37A);
        g.text(f, Component.translatable(Z8SpelKern.K + "spel." + t.getStringOr("Spel", "")), x + 5, y + 4, 0xFFFFE27A, true);
        boolean klok = t.getBooleanOr("Klok", false);
        String rechts = klok ? Z8SpelKern.tijd(t.getIntOr("Tik", 0)) : String.valueOf(t.getIntOr("Score", 0));
        g.text(f, Component.literal(rechts), x + breed - 5 - f.width(rechts), y + 4, 0xFFFFFFFF, true);
        int tijd = t.getIntOr("Tijd", -1), duur = Math.max(1, t.getIntOr("Duur", 1));
        g.fill(x + 5, y + 15, x + breed - 5, y + 18, 0xFF2A2A34);
        if (tijd >= 0) {
            int vol = Math.round((breed - 10) * Math.min(1f, tijd / (float) duur));
            g.fill(x + 5, y + 15, x + 5 + vol, y + 18, tijd < 200 ? 0xFFFF6A5A : 0xFF8AE07A);
        }
        int ry = y + 21;
        for (Component r : regels) {
            g.text(f, r, x + 5, ry, 0xFFE8E8F0, true);
            ry += 10;
        }
    }

    /** Cream round the edges of the screen. */
    private static void slagroom(GuiGraphicsExtractor g, int w, int h) {
        long nu = System.currentTimeMillis();
        if (nu >= slagroomTot || slagroomMaat <= 0) {
            return;
        }
        float deel = Math.min(1f, (slagroomTot - nu) / (float) Math.max(1, Math.min(900, slagroomTot - slagroomVan)));
        int a = (int) (215 * deel) << 24, diep = (slagroomMaat == 2 ? h / 6 : h / 14);
        int stap = 14;
        for (int x = 0; x < w; x += stap) {
            int d = diep + (int) (diep * 0.5 * Math.sin(x * 0.13 + slagroomVan % 97));
            g.fill(x, 0, x + stap, d, a | 0xFFF8EC);
            int e = diep + (int) (diep * 0.5 * Math.sin(x * 0.11 + 2 + slagroomVan % 89));
            g.fill(x, h - e, x + stap, h, a | 0xFFF8EC);
        }
        for (int y = 0; y < h; y += stap) {
            int d = diep + (int) (diep * 0.5 * Math.sin(y * 0.15 + 1 + slagroomVan % 83));
            g.fill(0, y, d, y + stap, a | 0xFFF8EC);
            g.fill(w - d, y, w, y + stap, a | 0xFFF8EC);
        }
    }
}
