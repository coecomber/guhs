package nl.juiced.guhs.feature.vadsrijk.zone11.finale.client;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud;
import nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11FinalePayloads;

/**
 * Zone 11 finale, on screen:
 * <ul>
 *   <li>the fight box ({@code RijkHud} part {@code zone11finale}, movable): the phase and what it asks (valves 3/4, hits on the Oog, gifts in
 *       your basket, breathe/rest, the last paw), Vahoegje's steuntje;</li>
 *   <li>the grey: in the Oog's searchlight or while he breathes in, the picture turns pale; with the option {@code grijs} off only a grey rim
 *       (SPELEN11 6.6). Never a shake; the pink flashes follow the option {@code flits} on the server;</li>
 *   <li>the scenes' subtitle panel (drawn after the whole GUI, so it shows during a camera scene), the explanation panel of {@code vleugels} with
 *       your own feathers (the Gids page Vleugels: islands 1-5, mainland 6-11; Het Piep Paradijs does not count), the world map with the pink wave
 *       of the Bloeiwegen rolling west, and the credits.</li>
 * </ul>
 */
public final class Z11FinaleHud {
    static final String T = "vadsrijk.zone11finale.";
    static final Identifier KAART = Guhs.id("textures/gui/vadsrijk/reiskaart.png");
    static final int KW = 1930, KH = 1346;
    /** How many lines the credits have ({@code vadsrijk.zone11finale.aftiteling.<i>}; a line starting with "* " is a heading). */
    public static final int AFTITELING_REGELS = nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11FinaleScenes.AFTITELING_REGELS;
    @Nullable
    static CompoundTag staat, scene;
    static long ontvangen, sceneBegin;

    private Z11FinaleHud() {
    }

    static void init() {
        Z11FinalePayloads.ontvanger = t -> Minecraft.getInstance().execute(() -> ontvang(t));
        RijkHud.voegToe("zone11finale", 144, Z11FinaleHud::teken);
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> over(e.getGuiGraphics(), Minecraft.getInstance().font));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> muziek());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            staat = null;
            scene = null;
        });
    }

    static void ontvang(CompoundTag t) {
        String soort = t.getStringOr("t", "");
        if (soort.equals("regels")) {
            scene = t;
            sceneBegin = System.currentTimeMillis();
            return;
        }
        staat = soort.equals("hud") ? t : null;
        ontvangen = System.currentTimeMillis();
    }

    @Nullable
    private static String muziekNu;

    /**
     * The finale's own music (slice leven, {@code vr.zone11leven.finale.<stuk>}) as THE music through {@code GeluidSpeler.extra}: {@code gave}
     * over the four scenes after the koek, {@code bloeiwegen}, {@code aftiteling}, {@code na} (na_de_aftiteling). Like zone 10's films: only calls
     * extra when it wants something or wanted something last tick, so it never takes the slot from another user.
     */
    static void muziek() {
        String wil = null;
        CompoundTag s = scene;
        if (s != null && sceneTik() <= s.getIntOr("duur", 0)) {
            wil = switch (s.getStringOr("id", "")) {
                case "hapje", "wie_wil_er_nog", "het_oog", "klein_katje" -> "gave";
                case "bloeiwegen" -> "bloeiwegen";
                case "aftiteling" -> "aftiteling";
                case "na_de_aftiteling" -> "na";
                default -> null;
            };
        }
        String id = wil == null ? null : MUZIEK + wil;
        if (id != null || muziekNu != null) {
            nl.juiced.guhs.feature.vadsrijk.geluid.client.GeluidSpeler.extra(id, false);
        }
        muziekNu = id;
    }

    /** Slice leven's sound ids of the finale pieces (Z11LevenRegistry.finaleId). */
    public static final String MUZIEK = "vr.zone11leven.finale.";

    static boolean actief() {
        return staat != null && System.currentTimeMillis() - ontvangen < 2500;
    }

    static int sceneTik() {
        return (int) ((System.currentTimeMillis() - sceneBegin) / 50);
    }

    // ---- the fight box --------------------------------------------------------------------------------------------------------------

    static void teken(GuiGraphicsExtractor g, Font f, int w, int h, float pt) {
        CompoundTag t = staat;
        if (t == null || !actief() || Minecraft.getInstance().options.hideGui) {
            return;
        }
        int[] plek = RijkHud.plek("zone11finale", w, h);
        int x = plek[0], y = plek[1], breed = 150;
        String stand = t.getStringOr("stand", "");
        List<Component> regels = new java.util.ArrayList<>();
        int fase = t.getIntOr("fase", 0);
        if (fase == 0) {
            regels.add(Component.translatable(T + (stand.equals("BOUW") ? "hud.bouw" : "hud.aankomst")));
        } else {
            switch (fase) {
                case 1 -> regels.add(Component.translatable(T + "hud.kranen", t.getIntOr("kranen", 0)));
                case 2 -> regels.add(Component.translatable(T + "hud.treffers", t.getIntOr("treffers", 0)));
                case 3 -> {
                    regels.add(Component.translatable(T + (t.getBooleanOr("adem", false) ? "hud.adem" : "hud.rust")));
                    regels.add(Component.translatable(T + "hud.gaven", t.getIntOr("gaven", 0)));
                }
                default -> regels.add(Component.translatable(T + "hud.pootje"));
            }
            if (t.getBooleanOr("steun", false)) {
                regels.add(Component.translatable(T + "hud.steun"));
            } else if (t.getIntOr("plat", 0) > 0) {
                regels.add(Component.translatable(T + "hud.plat", t.getIntOr("plat", 0)));
            }
        }
        int hoog = 12 + regels.size() * 10;
        g.fill(x - 3, y - 3, x + breed + 3, y + hoog, 0xA0201A22);
        g.fill(x - 3, y - 3, x + breed + 3, y - 2, fase == 4 ? 0xFFFFB0D8 : 0xFFB0A8BC);
        String[] fasen = {"greep", "oog", "lege_maag", "laatste_pootje"};
        Component kop = fase == 0 ? Component.translatable(T + "titel") : Component.translatable(T + "fase." + fasen[Mth.clamp(fase - 1, 0, 3)]);
        g.text(f, kop, x, y, 0xFFFFD8EC, true);
        int ry = y + 11;
        for (Component c : regels) {
            g.text(f, c, x, ry, 0xFFE0D8E8, true);
            ry += 10;
        }
    }

    // ---- after the whole GUI: grey, subtitles, panels, map, credits ----------------------------------------------------------------

    static void over(GuiGraphicsExtractor g, Font f) {
        int w = g.guiWidth(), h = g.guiHeight();
        CompoundTag t = staat;
        if (t != null && actief() && (t.getBooleanOr("licht", false) || t.getBooleanOr("adem", false))) {
            if (t.getBooleanOr("opt_grijs", true)) {
                g.fill(0, 0, w, h, 0x58808088);
            } else {
                int r = 10;
                g.fill(0, 0, w, r, 0xA0808088);
                g.fill(0, h - r, w, h, 0xA0808088);
                g.fill(0, r, r, h - r, 0xA0808088);
                g.fill(w - r, r, w, h - r, 0xA0808088);
            }
        }
        CompoundTag s = scene;
        if (s == null) {
            return;
        }
        int tik = sceneTik(), duur = s.getIntOr("duur", 0);
        if (tik > duur + 20) {
            scene = null;
            return;
        }
        String id = s.getStringOr("id", "");
        if (s.getBooleanOr("aftiteling", false)) {
            aftiteling(g, f, w, h, tik, duur, s.getBooleanOr("briefjes", false));
            return;
        }
        int kaart = s.getIntOr("kaart", 0);
        if (kaart > 0 && tik >= duur - kaart) {
            bloeiwegen(g, f, w, h, (tik - (duur - kaart)) / (float) kaart);
        }
        int paneel = s.getIntOr("paneel", -1);
        if (paneel >= 0 && tik >= paneel && tik < duur && s.contains("vleugels")) {
            vleugels(g, f, w, h, s.getCompoundOrEmpty("vleugels"));
            return;
        }
        int n = s.getIntOr("n", 0), per = Math.max(1, s.getIntOr("tik", 76));
        int i = (tik - 20) / per;
        if (tik >= 20 && i >= 0 && i < n) {
            ondertitel(g, f, w, h, Component.translatable(T + "scene." + id + "." + i));
        }
    }

    static void ondertitel(GuiGraphicsExtractor g, Font f, int w, int h, Component c) {
        int breed = Math.min(w - 40, 360);
        List<FormattedCharSequence> l = f.split(c, breed - 16);
        int hoog = l.size() * 11 + 10, y = h - hoog - 14, x = (w - breed) / 2;
        g.fill(x, y, x + breed, y + hoog, 0xC0181418);
        g.fill(x, y, x + breed, y + 1, 0xFFE8A8C8);
        for (int k = 0; k < l.size(); k++) {
            int tw = f.width(l.get(k));
            g.text(f, l.get(k), x + (breed - tw) / 2, y + 6 + k * 11, 0xFFF4ECF4, true);
        }
    }

    /** The explanation of scene vleugels: three rules, then the two cards of the Gids page Vleugels with your own feathers. */
    static void vleugels(GuiGraphicsExtractor g, Font f, int w, int h, CompoundTag v) {
        int breed = Math.min(w - 30, 420), hoog = Math.min(h - 20, 280), x = (w - breed) / 2, y = (h - hoog) / 2;
        g.fill(x, y, x + breed, y + hoog, 0xE8241C28);
        g.fill(x, y, x + breed, y + 2, 0xFFFF8AD0);
        g.text(f, Component.translatable(T + "paneel.titel"), x + 10, y + 8, 0xFFFFC8E8, true);
        int ry = y + 24;
        String[] regels = {"rijden", "eilanden", "vasteland"};
        int[] kleur = {0xFFF2C25A, 0xFF8AD0FF, 0xFF8AE07A};
        for (int i = 0; i < 3; i++) {
            g.fill(x + 10, ry + 1, x + 18, ry + 9, kleur[i]);
            List<FormattedCharSequence> l = f.split(Component.translatable(T + "paneel." + regels[i]), breed - 36);
            for (FormattedCharSequence r : l) {
                g.text(f, r, x + 24, ry, 0xFFF0E8F0, true);
                ry += 10;
            }
            ry += 4;
        }
        for (FormattedCharSequence r : f.split(Component.translatable(T + "paneel.gids"), breed - 36)) {
            g.text(f, r, x + 24, ry, 0xFFB8A8C0, false);
            ry += 10;
        }
        ry += 4;
        ListTag zones = v.getListOrEmpty("zones");
        int kaartB = (breed - 30) / 2;
        kaartje(g, f, x + 10, ry, kaartB, zones, 1, 5, Component.translatable(T + "paneel.kaart.eilanden", v.getIntOr("eilanden", 0)));
        kaartje(g, f, x + 20 + kaartB, ry, kaartB, zones, 6, 11, Component.translatable(T + "paneel.kaart.vasteland", v.getIntOr("vasteland", 0), v.getIntOr("nVast", 6)));
        g.text(f, Component.translatable(T + "paneel.klik"), x + breed - 10 - f.width(Component.translatable(T + "paneel.klik")), y + hoog - 12, 0xFF9A8AA4, false);
    }

    static void kaartje(GuiGraphicsExtractor g, Font f, int x, int y, int breed, ListTag zones, int van, int tot, Component kop) {
        int n = tot - van + 1;
        boolean allesVol = true;
        g.fill(x, y, x + breed, y + 14 + n * 11 + 14, 0x80000000);
        g.text(f, kop, x + 4, y + 3, 0xFFFFE0F0, true);
        int ry = y + 15;
        for (Tag tag : zones) {
            if (!(tag instanceof CompoundTag z)) {
                continue;
            }
            int nr = z.getIntOr("nr", 0), pct = z.getIntOr("pct", 0);
            if (nr < van || nr > tot) {
                continue;
            }
            allesVol &= pct >= 100;
            int veer = pct >= 100 ? 0xFFFF8AD0 : pct > 0 ? 0xFFC8A0B8 : 0xFF707078;
            g.fill(x + 5, ry + 2, x + 9, ry + 8, veer);   // the feather
            g.fill(x + 6, ry + 1, x + 8, ry + 9, veer);
            Component naam = Component.translatable(z.getStringOr("naam", ""));
            g.text(f, naam, x + 13, ry, 0xFFE8E0EC, false);
            String p = pct + "%";
            g.text(f, Component.literal(p), x + breed - 4 - f.width(p), ry, pct >= 100 ? 0xFFFF8AD0 : 0xFFB0A8B8, false);
            ry += 11;
        }
        if (allesVol) {
            g.text(f, Component.translatable(T + "paneel.vliegt"), x + 4, ry + 2, 0xFFFF8AD0, true);
        }
    }

    /** The world map, and a pink wave rolling over it from the east (right) to the west, to Knuffelkamp. */
    static void bloeiwegen(GuiGraphicsExtractor g, Font f, int w, int h, float p) {
        p = Mth.clamp(p, 0, 1);
        float schaal = Math.min((w - 40) / (float) KW, (h - 60) / (float) KH);
        int kw = (int) (KW * schaal), kh = (int) (KH * schaal), x = (w - kw) / 2, y = (h - kh) / 2 + 8;
        g.fill(0, 0, w, h, 0xD0100C14);
        g.blit(RenderPipelines.GUI_TEXTURED, KAART, x, y, 0f, 0f, kw, kh, KW, KH, KW, KH);
        float golf = Math.min(1, p * 1.15f);
        int front = x + kw - (int) (kw * golf);
        g.fill(front, y, x + kw, y + kh, 0x60FF6AB8);
        g.fill(Math.max(x, front - 3), y, front, y + kh, 0xC0FFB0E0);
        Component titel = Component.translatable(T + "kaart.titel");
        g.text(f, titel, (w - f.width(titel)) / 2, y - 14, 0xFFFFC8E8, true);
        if (p > 0.9f) {
            Component onder = Component.translatable(T + "kaart.onder");
            g.text(f, onder, (w - f.width(onder)) / 2, y + kh + 4, 0xFFF4ECF4, true);
        }
    }

    /** The credits: scrolling up over a dark veil. */
    static void aftiteling(GuiGraphicsExtractor g, Font f, int w, int h, int tik, int duur, boolean briefjes) {
        g.fill(0, 0, w, h, 0xF0100C14);
        int regel = 14, totaal = AFTITELING_REGELS * regel + h;
        float y0 = h - (tik / (float) Math.max(1, duur)) * totaal;
        for (int i = 0; i < AFTITELING_REGELS; i++) {
            float y = y0 + i * regel;
            if (y < -regel || y > h) {
                continue;
            }
            String s = Component.translatable(T + "aftiteling." + i).getString();
            boolean kop = s.startsWith("* ");
            if (kop) {
                s = s.substring(2);
            }
            if (s.isBlank()) {
                continue;
            }
            int kleur = kop ? 0xFFFF8AD0 : 0xFFE8E0EC;
            g.text(f, Component.literal(s), (w - f.width(s)) / 2, (int) y, kleur, kop);
        }
    }
}
