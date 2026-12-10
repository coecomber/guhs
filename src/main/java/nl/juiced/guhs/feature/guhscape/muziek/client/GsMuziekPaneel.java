package nl.juiced.guhs.feature.guhscape.muziek.client;

import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.guhscape.client.ui.GsZijpaneelHaak;
import nl.juiced.guhs.feature.guhscape.muziek.GsMuziekNummer;

/**
 * Guhscape music (client): the music list, a sub-panel of the Instellingen tab (the 8 tab slots are full; MECHANIEK 15 allows
 * "tab or Instellingen sub-panel"). Opened with the "Muzieklijst" button there (ui's {@link GsZijpaneelHaak}).
 * <ul>
 *   <li>the title and "Terug" (back to the Instellingen rows), the track playing now;</li>
 *   <li>all tracks: unlocked ones green (the playing one yellow with a note), locked ones grey "???" with a hint on hover; a click
 *   on an unlocked one plays it (and switches to Handmatig);</li>
 *   <li>the mode button (Automatisch / Handmatig / Willekeurig, a click cycles), the volume bar (a click sets it; far left = uit),
 *   and how many are unlocked.</li>
 * </ul>
 */
final class GsMuziekPaneel implements GsZijpaneelHaak.Paneel {
    static final GsMuziekPaneel INSTANTIE = new GsMuziekPaneel();
    private static final int LIJST_Y = 31, RIJ = 12, MODUS_Y = LIJST_Y + GsMuziekNummer.AANTAL * RIJ + 3, VOLUME_Y = MODUS_Y + 25;

    private GsMuziekPaneel() {
    }

    @Override
    public Component knop() {
        return Component.translatable("guhscape.muziek.knop");
    }

    private static int[] terug(int x, int y, int w) {
        return new int[] {x + w - 38, y + 2, 36, 12};
    }

    private static int[] modusKnop(int x, int y, int w) {
        return new int[] {x + 4, y + MODUS_Y, w - 8, 18};
    }

    private static int[] balk(int x, int y, int w) {
        return new int[] {x + 6, y + VOLUME_Y + 11, w - 12, 7};
    }

    private static int rijOnder(double mx, double my, int x, int y, int w) {
        if (mx < x + 2 || mx >= x + w - 2 || my < y + LIJST_Y - 1) {
            return -1;
        }
        int i = (int) Math.floor((my - (y + LIJST_Y - 1)) / RIJ);
        return i >= 0 && i < GsMuziekNummer.AANTAL ? i : -1;
    }

    @Override
    public void teken(GuiGraphicsExtractor g, int x, int y, int w, int h, double mx, double my, List<Component> tip) {
        Font f = GsZijpaneelHaak.font();
        GsZijpaneelHaak.titel(g, Component.translatable("guhscape.muziek.titel"), x, y, w);
        int[] t = terug(x, y, w);
        boolean th = GsZijpaneelHaak.binnen(mx, my, t[0], t[1], t[2], t[3]);
        GsZijpaneelHaak.knop(g, t[0], t[1], t[2], t[3], th);
        Component terugT = Component.translatable("guhscape.muziek.terug");
        GsZijpaneelHaak.tekst(g, terugT, t[0] + (t[2] - f.width(terugT)) / 2, t[1] + 2, GsZijpaneelHaak.TEKST);
        // now playing
        GsMuziekNummer nu = GsMuziekSpeler.speelt();
        Component speelt = nu == null ? Component.translatable("guhscape.muziek.stil") : Component.translatable("guhscape.muziek.speelt", nu.titel());
        GsZijpaneelHaak.tekst(g, kort(f, speelt, w - 8), x + 4, y + 19, GsZijpaneelHaak.TEKST_DOF);
        // the list
        int hover = rijOnder(mx, my, x, y, w);
        for (int i = 0; i < GsMuziekNummer.AANTAL; i++) {
            GsMuziekNummer n = GsMuziekNummer.values()[i];
            boolean vrij = GsMuziekSpeler.VRIJ.contains(n);
            int ry = y + LIJST_Y + i * RIJ;
            if (i == hover) {
                g.fill(x + 2, ry - 1, x + w - 2, ry + RIJ - 2, vrij ? 0x30F48FB1 : 0x18FFFFFF);
            }
            int kleur = !vrij ? GsZijpaneelHaak.GRIJS : n == nu ? GsZijpaneelHaak.GEEL : GsZijpaneelHaak.GROEN;
            if (n == nu) {
                GsZijpaneelHaak.tekst(g, Component.literal("♪"), x + 4, ry + 1, GsZijpaneelHaak.GEEL);
            }
            Component naam = vrij ? n.titel() : Component.translatable("guhscape.muziek.op_slot");
            GsZijpaneelHaak.tekst(g, kort(f, naam, w - 20), x + 13, ry + 1, kleur);
            if (i == hover) {
                if (vrij) {
                    tip.add(n.titel());
                    tip.add(Component.translatable(n == nu ? "guhscape.muziek.tip_speelt" : "guhscape.muziek.tip_klik"));
                } else {
                    tip.add(Component.translatable("guhscape.muziek.op_slot"));
                    tip.add(n.hint());
                }
            }
        }
        // the mode
        int[] m = modusKnop(x, y, w);
        boolean mh = GsZijpaneelHaak.binnen(mx, my, m[0], m[1], m[2], m[3]);
        GsZijpaneelHaak.knop(g, m[0], m[1], m[2], m[3], mh);
        Component modus = Component.translatable("guhscape.muziek.modus", Component.translatable(GsMuziekInstellingen.modus.sleutel()));
        GsZijpaneelHaak.tekst(g, kort(f, modus, m[2] - 8), m[0] + 4, m[1] + 5, GsZijpaneelHaak.TEKST);
        if (mh) {
            tip.add(Component.translatable(GsMuziekInstellingen.modus.sleutel()));
            tip.add(Component.translatable(GsMuziekInstellingen.modus.sleutel() + ".uitleg"));
            tip.add(Component.translatable("guhscape.muziek.modus.klik"));
        }
        // the volume
        int vol = GsMuziekInstellingen.volume;
        Component volT = vol <= 0 ? Component.translatable("guhscape.muziek.volume_uit") : Component.translatable("guhscape.muziek.volume", vol);
        GsZijpaneelHaak.tekst(g, volT, x + 4, y + VOLUME_Y, GsZijpaneelHaak.TEKST);
        int[] b = balk(x, y, w);
        boolean bh = GsZijpaneelHaak.binnen(mx, my, b[0] - 3, b[1] - 3, b[2] + 6, b[3] + 6);
        GsZijpaneelHaak.inzet(g, b[0], b[1], b[2], b[3], bh);
        int vul = Math.round((b[2] - 2) * vol / 100f);
        if (vul > 0) {
            g.fill(b[0] + 1, b[1] + 1, b[0] + 1 + vul, b[1] + b[3] - 1, GsZijpaneelHaak.ROZE_D);
            g.fill(b[0] + 1, b[1] + 1, b[0] + 1 + vul, b[1] + 2, GsZijpaneelHaak.ROZE_L);
        }
        int knopX = b[0] + 1 + vul;
        g.fill(knopX - 2, b[1] - 2, knopX + 2, b[1] + b[3] + 2, 0xFF6E5444);
        g.fill(knopX - 1, b[1] - 1, knopX + 1, b[1] + b[3] + 1, bh ? GsZijpaneelHaak.ROZE_L : GsZijpaneelHaak.TEKST);
        if (bh) {
            tip.add(Component.translatable("guhscape.muziek.volume_tip"));
            tip.add(Component.translatable("guhscape.muziek.volume_tip2"));
        }
        // how many
        int aantal = 0;
        for (GsMuziekNummer n : GsMuziekNummer.values()) {
            if (GsMuziekSpeler.VRIJ.contains(n)) {
                aantal++;
            }
        }
        GsZijpaneelHaak.tekst(g, Component.translatable("guhscape.muziek.aantal", aantal, GsMuziekNummer.AANTAL), x + 4, y + VOLUME_Y + 24,
                GsZijpaneelHaak.TEKST_DOF);
    }

    /** Cut to the width with "..." (the long titles; the tooltip shows them whole). */
    private static Component kort(Font f, Component c, int w) {
        if (f.width(c) <= w) {
            return c;
        }
        String s = c.getString();
        while (s.length() > 1 && f.width(s + "...") > w) {
            s = s.substring(0, s.length() - 1);
        }
        return Component.literal(s.stripTrailing() + "...");
    }

    @Override
    public void druk(double mx, double my, int knop, int x, int y, int w, int h) {
        if (knop != 0) {
            return;
        }
        int[] t = terug(x, y, w);
        if (GsZijpaneelHaak.binnen(mx, my, t[0], t[1], t[2], t[3])) {
            GsZijpaneelHaak.klikGeluid();
            GsZijpaneelHaak.sluit();
            return;
        }
        int r = rijOnder(mx, my, x, y, w);
        if (r >= 0) {
            GsMuziekNummer n = GsMuziekNummer.values()[r];
            if (GsMuziekSpeler.VRIJ.contains(n)) {
                GsZijpaneelHaak.klikGeluid();
                GsMuziekSpeler.kies(n);
            }
            return;
        }
        int[] m = modusKnop(x, y, w);
        if (GsZijpaneelHaak.binnen(mx, my, m[0], m[1], m[2], m[3])) {
            GsZijpaneelHaak.klikGeluid();
            GsMuziekInstellingen.modus = GsMuziekInstellingen.modus.volgende();
            GsMuziekSpeler.modusGewijzigd();
            GsMuziekInstellingen.bewaar();
            return;
        }
        int[] b = balk(x, y, w);
        if (GsZijpaneelHaak.binnen(mx, my, b[0] - 3, b[1] - 3, b[2] + 6, b[3] + 6)) {
            double deel = (mx - b[0] - 1) / (double) (b[2] - 2);
            int v = (int) Math.round(Math.max(0, Math.min(1, deel)) * 20) * 5;   // (steps of 5 %)
            GsMuziekInstellingen.volume = v;
            GsMuziekInstellingen.bewaar();
            GsZijpaneelHaak.klikGeluid();
        }
    }
}
