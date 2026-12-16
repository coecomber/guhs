package nl.juiced.guhs.feature.guhscape.quest.client;

import java.util.List;

import javax.annotation.Nullable;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.guhscape.client.ui.GsUiBrug;
import nl.juiced.guhs.feature.guhscape.quest.GsQT;
import nl.juiced.guhs.feature.guhscape.quest.GsQuest;
import nl.juiced.guhs.feature.guhscape.quest.GsQuestPayloads;
import nl.juiced.guhs.registry.ModEntities;

/**
 * Drawn inside the ui layer (logical pixels; one line in GsUiClient.teken):
 * <ul>
 *   <li>the <b>conversation box</b> over the chat panel: the speaker's guh as a chathead (it shakes in panic, bobs when happy,
 *   droops when sad, thinks with dots, dozes with z's), the name, the line, "Klik om verder te gaan"; or the choice 1-5;</li>
 *   <li>the <b>tracker</b> top left: the followed quest, its current step and the tick list (click = its journal in tab 3);</li>
 *   <li>the <b>minimap arrow</b>: a star on the map at the target, or an arrow on the rim pointing at it;</li>
 *   <li>the <b>"Quest voltooid!" scroll</b> in the middle (click to close).</li>
 * </ul>
 */
public final class GsQuestHud {
    static final int BRUIN = 0xFF2A1A10, BLAUW = 0xFF1F3F8F, NAAM = 0xFF8A1E3E, KEUZE_H = 0xFFFFFFFF;
    static final int TW = 156;
    private static final net.minecraft.resources.Identifier STER = nl.juiced.guhs.Guhs.id("textures/gui/guhscape/quest/ster.png");
    @Nullable
    private static GuhEntity losseGuh;

    private GsQuestHud() {
    }

    // =====================================================================================================================
    // where
    // =====================================================================================================================

    static int[] doos() {
        return GsUiBrug.chat();
    }

    static int[] tracker() {
        GsQuestPayloads.Staat s = GsQuestClient.staat;
        if (s == null || s.tracker() == null || s.gevolgd().isEmpty()) {
            return null;
        }
        Font f = GsUiBrug.font();
        int h = 16 + f.split(s.tracker().stap(), TW - 10).size() * 10 + s.tracker().lijst().size() * 10 + 4;
        return new int[] {4, 40, TW, h};
    }

    static int[] rol() {
        int w = 220, h = 150;
        return new int[] {(GsUiBrug.lw() - w) / 2, (GsUiBrug.lh() - h) / 2 - 20, w, h};
    }

    /** Is this logical point on one of our panels (no world clicks / hover through it)? */
    public static boolean raakt(double mx, double my) {
        if (GsQuestClient.gesprek != null) {
            int[] d = doos();
            if (GsUiBrug.binnen(mx, my, d[0], d[1], d[2], d[3])) {
                return true;
            }
        }
        int[] t = tracker();
        if (t != null && GsUiBrug.binnen(mx, my, t[0], t[1], t[2], t[3])) {
            return true;
        }
        if (GsQuestClient.voltooid != null) {
            int[] r = rol();
            return GsUiBrug.binnen(mx, my, r[0], r[1], r[2], r[3]);
        }
        return false;
    }

    /**
     * A mouse press in the interface (before the side panel and the others). {@code opUi}: the point is on some interface panel.
     * True = we took it. A LEFT click into the world while a conversation is open closes it (you walk away, as in the old game);
     * the right button (the menu) does not, and the middle button (the camera, GsInvoer.middelKnop) never even gets here.
     */
    public static boolean druk(double mx, double my, int knop, boolean opUi) {
        if (GsQuestClient.voltooid != null) {
            int[] r = rol();
            if (GsUiBrug.binnen(mx, my, r[0], r[1], r[2], r[3])) {
                GsQuestClient.voltooid = null;
                GsUiBrug.klikGeluid();
                return true;
            }
        }
        GsQuestPayloads.Gesprek g = GsQuestClient.gesprek;
        if (g != null) {
            int[] d = doos();
            if (GsUiBrug.binnen(mx, my, d[0], d[1], d[2], d[3])) {
                if (knop == 0) {
                    if (g.soort() == 0) {
                        GsQuestClient.antwoord(-1);
                        GsUiBrug.klikGeluid();
                    } else {
                        int k = keuzeOnder(g, mx, my);
                        if (k >= 0) {
                            GsQuestClient.antwoord(k);
                            GsUiBrug.klikGeluid();
                        }
                    }
                }
                return true;
            }
            if (!opUi && knop == 0) {
                GsQuestClient.antwoord(-2);   // (golf 5 invoer: only a LEFT click walks away; middle = camera, right = menu)
            }
        }
        int[] t = tracker();
        if (t != null && GsUiBrug.binnen(mx, my, t[0], t[1], t[2], t[3])) {
            GsQuestTab.openDagboek(GsQuestClient.staat.gevolgd());
            GsUiBrug.klikGeluid();
            return true;
        }
        return false;
    }

    // =====================================================================================================================
    // drawing
    // =====================================================================================================================

    public static void teken(GuiGraphicsExtractor g, double mx, double my, List<Component> tip) {
        if (GsQuestClient.gesprek == null) {
            tekenTracker(g, mx, my, tip);
        }
        minimap(g);
        if (GsQuestClient.gesprek != null) {
            g.nextStratum();   // (over the chat panel's text, which is drawn in the stratum before)
            gesprek(g, GsQuestClient.gesprek, mx, my);
        }
        if (GsQuestClient.voltooid != null) {
            g.nextStratum();
            voltooid(g, GsQuestClient.voltooid);
        }
    }

    private static void tekenTracker(GuiGraphicsExtractor g, double mx, double my, List<Component> tip) {
        int[] t = tracker();
        if (t == null) {
            return;
        }
        GsQuestPayloads.Staat s = GsQuestClient.staat;
        GsQuest.Tracker tr = s.tracker();
        Font f = GsUiBrug.font();
        boolean h = GsUiBrug.binnen(mx, my, t[0], t[1], t[2], t[3]);
        g.fill(t[0], t[1], t[0] + t[2], t[1] + t[3], h ? 0xE0301C24 : 0xC0241610);
        GsUiBrug.rand(g, t[0], t[1], t[2], t[3], GsUiBrug.ROZE_D);
        g.fill(t[0] + 1, t[1] + 1, t[0] + t[2] - 1, t[1] + 2, 0x40FFC8DC);
        Component naam = Component.empty();
        for (GsQuestPayloads.Rij r : s.rijen()) {
            if (r.id().equals(s.gevolgd())) {
                naam = r.naam();
            }
        }
        // a little book with a pink ribbon
        int bx = t[0] + 4, by = t[1] + 4;
        g.fill(bx, by, bx + 7, by + 9, 0xFF8A5A3A);
        g.fill(bx + 1, by + 1, bx + 6, by + 8, 0xFFF3E5C8);
        g.fill(bx + 4, by, bx + 5, by + 10, GsUiBrug.ROZE);
        g.text(f, naam, t[0] + 14, t[1] + 4, GsUiBrug.ROZE_L, true);
        int y = t[1] + 16;
        for (FormattedCharSequence r : f.split(tr.stap(), t[2] - 10)) {
            g.text(f, r, t[0] + 5, y, GsUiBrug.TEKST, true);
            y += 10;
        }
        for (GsQuest.Vink v : tr.lijst()) {
            if (v.klaar()) {
                g.text(f, "✔", t[0] + 6, y, GsUiBrug.GROEN, true);
                g.text(f, v.tekst(), t[0] + 16, y, GsUiBrug.GROEN, true);
            } else {
                g.text(f, "•", t[0] + 7, y, GsUiBrug.TEKST_DOF, true);
                g.text(f, v.tekst(), t[0] + 16, y, 0xFFFFFFFF, true);
            }
            y += 10;
        }
        if (h) {
            tip.add(GsQT.T("trk.tip", "Gevolgde quest"));
            tip.add(GsQT.T("trk.tip2", "Klik voor het dagboek van deze quest."));
        }
    }

    /** The target on the minimap: a star inside, an arrow on the rim when it is further away. */
    private static void minimap(GuiGraphicsExtractor g) {
        GsQuest.Doel d = GsQuestClient.doel();
        Minecraft mc = Minecraft.getInstance();
        if (d == null || mc.player == null || mc.level == null) {
            return;
        }
        Vec3 p = GsQuestClient.doelPunt(d, mc.level);
        float[] m = GsUiBrug.minimap();
        double dx = (p.x - (mc.player.getBlockX() + 0.5)) * m[3], dz = (p.z - (mc.player.getBlockZ() + 0.5)) * m[3];
        double c = Math.cos(m[4]), sn = Math.sin(m[4]);
        double x = dx * c - dz * sn, y = dx * sn + dz * c;
        double af = Math.hypot(x, y);
        double t = System.currentTimeMillis() / 1000.0;
        if (af <= m[2] - 3) {
            int sx = (int) Math.round(m[0] + x), sy = (int) Math.round(m[1] + y);
            int bob = (int) Math.round(Math.sin(t * 4) * 1.5);
            g.blit(RenderPipelines.GUI_TEXTURED, STER, sx - 4, sy - 8 + bob, 0f, 0f, 9, 9, 9, 9);
            return;
        }
        // on the rim, pointing outward
        double k = (m[2] - 3) / af;
        float hoek = (float) Math.atan2(y, x);
        g.pose().pushMatrix();
        g.pose().translate((float) (m[0] + x * k), (float) (m[1] + y * k));
        g.pose().rotate(hoek);
        int kleur = (int) (Math.sin(t * 5) * 30 + 200) << 24 | 0xFFE070;
        for (int i = 0; i < 5; i++) {
            g.fill(-3 + i, -4 + i, -2 + i, 5 - i, kleur);
        }
        g.fill(-5, -1, -2, 2, kleur);
        g.pose().popMatrix();
    }

    // ---- the conversation box -----------------------------------------------------------------------------------------------

    private static int keuzeOnder(GsQuestPayloads.Gesprek g, double mx, double my) {
        int[] d = doos();
        int y0 = d[1] + 24;
        int stap = Math.min(14, (d[3] - 34) / Math.max(1, g.keuzes().size()));
        for (int i = 0; i < g.keuzes().size(); i++) {
            if (my >= y0 + i * stap - 2 && my < y0 + i * stap + stap - 2 && mx >= d[0] + 8 && mx < d[0] + d[2] - 8) {
                return i;
            }
        }
        return -1;
    }

    private static void gesprek(GuiGraphicsExtractor g, GsQuestPayloads.Gesprek gs, double mx, double my) {
        int[] d = doos();
        int x = d[0], y = d[1], w = d[2], h = d[3];
        Font f = GsUiBrug.font();
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFE9D7AE);   // (the parchment is a little see-through: no chat behind it)
        GsUiBrug.kader(g, x, y, w, h, GsUiBrug.PERKAMENT);
        if (gs.soort() == 1) {
            g.centeredText(f, gs.naam().copy().withColor(NAAM), x + w / 2, y + 10, NAAM);
            int stap = Math.min(14, (h - 34) / Math.max(1, gs.keuzes().size()));
            int hover = keuzeOnder(gs, mx, my);
            for (int i = 0; i < gs.keuzes().size(); i++) {
                Component c = Component.literal((i + 1) + ". ").append(gs.keuzes().get(i));
                List<FormattedCharSequence> regels = f.split(c, w - 20);
                int ty = y + 24 + i * stap;
                if (i == hover) {
                    g.fill(x + 8, ty - 2, x + w - 8, ty + Math.min(stap, 12) - 1, 0x30F48FB1);
                }
                g.centeredText(f, regels.isEmpty() ? FormattedCharSequence.EMPTY : regels.get(0), x + w / 2, ty, i == hover ? 0xFFFFFFFF : BRUIN);
            }
            return;
        }
        boolean sys = gs.entity() == -2;
        boolean jij = gs.jij();
        int pw = 62;
        int tx0 = sys ? x + 14 : jij ? x + 12 : x + 12 + pw + 6, tx1 = sys ? x + w - 14 : jij ? x + w - 12 - pw - 6 : x + w - 12;
        int midden = (tx0 + tx1) / 2;
        if (!sys) {
            portret(g, gs, jij ? x + w - 12 - pw : x + 12, y + 14, pw, jij);
            g.centeredText(f, gs.naam(), midden, y + 12, NAAM);
        }
        List<FormattedCharSequence> regels = f.split(gs.tekst(), tx1 - tx0);
        int ty = sys ? y + 30 - Math.min(2, regels.size()) * 4 : y + 26;
        for (FormattedCharSequence r : regels) {
            g.text(f, r, midden - f.width(r) / 2, ty, BRUIN, false);
            ty += 10;
        }
        long sinds = System.currentTimeMillis() - GsQuestClient.gesprekSinds;
        if (sinds > 250) {
            Component verder = GsQT.T("gesprek.verder", "Klik om verder te gaan");
            int kleur = (sinds / 500) % 2 == 0 ? BLAUW : 0xFF3A5FB8;
            g.centeredText(f, verder, midden, y + h - 18, kleur);
        }
    }

    /** The speaker's guh, face on, with a little life according to the face hint. */
    private static void portret(GuiGraphicsExtractor g, GsQuestPayloads.Gesprek gs, int x, int y, int maat, boolean jij) {
        GsUiBrug.inzet(g, x - 2, y - 2, maat + 4, maat + 4, false);
        g.fill(x, y, x + maat, y + maat, 0x30F3E5C8);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity e = jij && mc.player != null ? nl.juiced.guhs.feature.guhscape.poppetje.client.GsPoppetjeClient.portret(mc.player)
                : gs.entity() >= 0 ? mc.level.getEntity(gs.entity()) : null;
        if (e == null) {
            if (losseGuh == null || losseGuh.level() != mc.level) {
                losseGuh = ModEntities.GUH.get().create(mc.level, EntitySpawnReason.TRIGGERED);
            }
            e = losseGuh;
        }
        if (e == null) {
            return;
        }
        double t = System.currentTimeMillis() / 1000.0;
        int gez = gs.gezicht();
        float dx = 0, dy = 0, kantelZ = 0, knik = -10;
        switch (gez) {
            case 1 -> dy = (float) (-Math.abs(Math.sin(t * 6)) * 2.5);                       // blij: hops
            case 2 -> dx = (float) (Math.sin(t * 40) * 1.6);                                 // paniek: shakes
            case 3 -> {                                                                       // verdrietig: droops
                dy = 2;
                knik = 12;
            }
            case 4 -> {                                                                       // boos: a hard little shake
                dx = (float) (Math.sin(t * 25) * 1.0);
                knik = 4;
            }
            case 5 -> kantelZ = (float) (Math.sin(t * 1.5) * 8);                              // denkt: head tilts
            case 6 -> {                                                                       // slaperig: slow nods
                knik = (float) (6 + Math.sin(t * 1.3) * 10);
                dy = 1;
            }
            default -> {
            }
        }
        var renderer = mc.getEntityRenderDispatcher().getRenderer(e);
        EntityRenderState state = renderer.createRenderState(e, 1f);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        state.nameTag = null;
        state.distanceToCameraSq = 0;
        if (state instanceof LivingEntityRenderState l) {
            l.bodyRot = 180f + (jij ? 28f : -28f);
            l.yRot = 0;
            l.xRot = 0;
            l.boundingBoxWidth /= l.scale;
            l.boundingBoxHeight /= l.scale;
            l.scale = 1f;
        }
        float s = GsUiBrug.schaal();
        float blokMaat = maat * 0.5f;   // (a chathead: head and shoulders fill the box)
        Quaternionf kantel = new Quaternionf().rotateX((float) Math.toRadians(knik));
        Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI + (float) Math.toRadians(kantelZ)).mul(kantel);
        Vector3f naar = new Vector3f(0, state.boundingBoxHeight * 0.68f, 0);
        int x0 = Math.round((x + dx) * s), y0 = Math.round((y + dy) * s), x1 = Math.round((x + maat + dx) * s), y1 = Math.round((y + maat + dy) * s);
        g.entity(state, blokMaat * s, naar, rot, kantel, x0, y0, x1, y1);
        Font f = GsUiBrug.font();
        if (gez == 5) {
            int n = (int) (t * 2.5) % 4;
            g.text(f, ".".repeat(n), x + maat - 14, y + 2, BRUIN, false);
        } else if (gez == 6) {
            g.text(f, (int) (t * 1.5) % 2 == 0 ? "z" : "Z", x + maat - 10, y + 3 + (int) (t * 1.5) % 3, 0xFF5A6AA0, false);
        } else if (gez == 2) {
            g.text(f, "!", x + maat - 8, y + 3, 0xFFC02040, false);
        }
    }

    // ---- the scroll ---------------------------------------------------------------------------------------------------------

    private static void voltooid(GuiGraphicsExtractor g, GsQuestPayloads.Voltooid v) {
        int[] r = rol();
        Font f = GsUiBrug.font();
        g.fill(r[0] + 3, r[1] + 3, r[0] + r[2] - 3, r[1] + r[3] - 3, 0xFFE9D7AE);
        GsUiBrug.kader(g, r[0], r[1], r[2], r[3], GsUiBrug.PERKAMENT);
        int cx = r[0] + r[2] / 2;
        g.pose().pushMatrix();
        g.pose().translate(cx, r[1] + 12);
        g.pose().scale(1.5f, 1.5f);
        g.centeredText(f, GsQT.T("rol.titel", "Quest voltooid!"), 0, 0, NAAM);
        g.pose().popMatrix();
        g.centeredText(f, v.naam(), cx, r[1] + 30, BRUIN);
        g.fill(r[0] + 20, r[1] + 41, r[0] + r[2] - 20, r[1] + 42, 0x60824A2A);
        g.text(f, GsQT.T("rol.krijg", "Je krijgt:"), r[0] + 18, r[1] + 47, NAAM, false);
        int y = r[1] + 59;
        for (Component c : v.beloningen()) {
            for (FormattedCharSequence l : f.split(Component.literal("• ").append(c), r[2] - 40)) {
                g.text(f, l, r[0] + 22, y, BRUIN, false);
                y += 10;
            }
        }
        g.centeredText(f, GsQT.T("rol.punten", "Questpunten: %s", v.qpTotaal()), cx, r[1] + r[3] - 28, BLAUW);
        g.centeredText(f, GsQT.T("rol.sluit", "Klik om te sluiten"), cx, r[1] + r[3] - 16, 0xFF7A6A5A);
    }

}
