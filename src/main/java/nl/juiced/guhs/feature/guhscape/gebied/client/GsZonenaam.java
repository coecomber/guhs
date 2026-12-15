package nl.juiced.guhs.feature.guhscape.gebied.client;

import javax.annotation.Nullable;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.ui.GsWereldbeeldUi;
import nl.juiced.guhs.feature.guhscape.gebied.GsGebieden;
import nl.juiced.guhs.feature.guhscape.gebied.GsZone;
import nl.juiced.guhs.feature.guhscape.wereldbeeld.client.GsWereldbeeldClient;

/**
 * Guhscape golf 3 (wereldbeeld): <b>where am I</b> (client, own gui layer above the interface), with {@code zonenaam.aan}
 * (default on):
 * <ul>
 *   <li>under the minimap and its orbs, two short lines: the region ("Knabbelstede") and the spot ("Kippenhof"), on a dark
 *   strip in the interface's colours;</li>
 *   <li>walking into a NEW region (also arriving in Guhscape): a short big title in the middle of the screen, the name in
 *   spaced capitals between two thin pink lines with a guh-ear diamond at each end, a small motto under it; it fades in, stays
 *   two seconds and fades out ({@link #IN_MS}, {@link #STAAN_MS}, {@link #UIT_MS}).</li>
 * </ul>
 */
public final class GsZonenaam {
    public static final long IN_MS = 450, STAAN_MS = 2300, UIT_MS = 1100;
    private static final int RAND = 0xFF5A4030, STRIP = 0xC0241610;

    @Nullable
    private static GsZone gebied, plek;
    @Nullable
    private static String laatsteGebiedId;
    @Nullable
    private static GsZone titel;
    private static long titelStart;
    private static int teller;

    private GsZonenaam() {
    }

    /** Every client tick: which region/spot the player is in; a new region starts the title. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || !GsCamera.actief()) {
            gebied = plek = null;
            laatsteGebiedId = null;
            titel = null;
            return;
        }
        if (++teller % 4 != 0 && gebied != null) {
            return;
        }
        BlockPos b = p.blockPosition();
        gebied = GsGebieden.gebied(b);
        plek = GsGebieden.plek(b);
        String id = gebied == null ? null : gebied.id();
        if (id != null && !id.equals(laatsteGebiedId)) {
            titel = gebied;
            titelStart = System.currentTimeMillis();
        }
        laatsteGebiedId = id;
    }

    /** Show the title of the current region again (test hook: /gsbeeld titel). */
    public static void toonTitel() {
        if (gebied != null) {
            titel = gebied;
            titelStart = System.currentTimeMillis();
        }
    }

    /** The region the player is in now (client), or null. */
    @Nullable
    public static GsZone gebied() {
        return gebied;
    }

    @Nullable
    public static GsZone plek() {
        return plek;
    }

    /** The gui layer. */
    public static void teken(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || !GsCamera.actief() || !GsWereldbeeldUi.actief() || !GsWereldbeeldClient.instelling("zonenaam.aan", true)) {
            return;
        }
        float s = GsWereldbeeldUi.schaal();
        g.pose().pushMatrix();
        g.pose().scale(s, s);
        onderMinimap(g, mc.font);
        titel(g, mc.font);
        g.pose().popMatrix();
    }

    private static void onderMinimap(GuiGraphicsExtractor g, Font font) {
        if (gebied == null) {
            return;
        }
        String a = I18n.get(gebied.naamSleutel());
        String b = plek == null ? null : I18n.get(plek.naamSleutel());
        int w = Math.max(font.width(a), b == null ? 0 : font.width(b)) + 10;
        int mx = GsWereldbeeldUi.minimapX(), mw = GsWereldbeeldUi.minimapW();
        int cx = mx + mw / 2;
        int x = Math.min(cx - w / 2, GsWereldbeeldUi.lw() - 3 - w);
        int y = GsWereldbeeldUi.minimapY() + mw + 14;   // (golf 3 afronding: below gevecht's spec orb, which ends at minimap + 116)
        int h = b == null ? 12 : 22;
        g.fill(x, y, x + w, y + h, STRIP);
        GsWereldbeeldUi.rand(g, x, y, w, h, RAND);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x30FFC8DC);
        g.text(font, a, x + (w - font.width(a)) / 2, y + 2, GsWereldbeeldUi.ROZE_L, true);
        if (b != null) {
            g.text(font, b, x + (w - font.width(b)) / 2, y + 12, GsWereldbeeldUi.TEKST, true);
        }
    }

    private static void titel(GuiGraphicsExtractor g, Font font) {
        if (titel == null) {
            return;
        }
        long t = System.currentTimeMillis() - titelStart;
        if (t > IN_MS + STAAN_MS + UIT_MS) {
            titel = null;
            return;
        }
        float alfa = t < IN_MS ? t / (float) IN_MS : t < IN_MS + STAAN_MS ? 1f : 1f - (t - IN_MS - STAAN_MS) / (float) UIT_MS;
        alfa = Math.max(0f, Math.min(1f, alfa));
        int a = Math.round(alfa * 255);
        if (a < 6) {
            return;
        }
        String naam = I18n.get(titel.naamSleutel());
        String motto = I18n.exists(titel.naamSleutel() + ".motto") ? I18n.get(titel.naamSleutel() + ".motto") : null;
        int lw = GsWereldbeeldUi.lw(), lh = GsWereldbeeldUi.lh();
        float groot = 2.25f;
        // (a small rise while it fades in)
        float omhoog = t < IN_MS ? (1f - alfa) * 6f : 0f;
        int cy = Math.round(lh * 0.27f + omhoog);
        int tw = Math.round(font.width(naam) * groot);
        int cx = lw / 2;
        // the name, big, with a dark under-shadow for the light worlds
        g.pose().pushMatrix();
        g.pose().translate(cx - tw / 2f, cy);
        g.pose().scale(groot, groot);
        g.text(font, naam, 1, 1, (Math.round(a * 0.6f) << 24) | 0x1A0E08, false);
        g.text(font, naam, 0, 0, (a << 24) | (GsWereldbeeldUi.TEKST & 0xFFFFFF), false);
        g.pose().popMatrix();
        // the lines left and right, with a pink diamond (a guh ear seen from the side) at the far ends
        int ly = cy + Math.round(4 * groot);
        int lijn = Math.min(70, Math.max(30, tw / 2));
        int roze = (a << 24) | (GsWereldbeeldUi.ROZE & 0xFFFFFF);
        int rozeL = (Math.round(a * 0.7f) << 24) | (GsWereldbeeldUi.ROZE_L & 0xFFFFFF);
        int l0 = cx - tw / 2 - 8 - lijn, r0 = cx + tw / 2 + 8;
        g.fill(l0, ly, l0 + lijn, ly + 1, roze);
        g.fill(l0, ly + 1, l0 + lijn, ly + 2, rozeL);
        g.fill(r0, ly, r0 + lijn, ly + 1, roze);
        g.fill(r0, ly + 1, r0 + lijn, ly + 2, rozeL);
        ruit(g, l0 - 3, ly + 1, roze);
        ruit(g, r0 + lijn + 3, ly + 1, roze);
        if (motto != null) {
            Component m = Component.literal(motto);
            int mw = font.width(m);
            g.text(font, m, cx - mw / 2, cy + Math.round(9 * groot) + 3, (a << 24) | (GsWereldbeeldUi.TEKST_DOF & 0xFFFFFF), true);
        }
    }

    /** A small diamond of radius 3 round (cx, cy). */
    private static void ruit(GuiGraphicsExtractor g, int cx, int cy, int kleur) {
        for (int d = -3; d <= 3; d++) {
            int half = 3 - Math.abs(d);
            g.fill(cx - half, cy + d, cx + half + 1, cy + d + 1, kleur);
        }
    }
}
