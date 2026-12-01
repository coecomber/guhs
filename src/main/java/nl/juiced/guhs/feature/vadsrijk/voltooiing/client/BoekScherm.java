package nl.juiced.guhs.feature.vadsrijk.voltooiing.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import nl.juiced.guhs.feature.vadsrijk.ambacht.client.PlekRij;
import nl.juiced.guhs.feature.vadsrijk.economie.client.EcoScherm;
import nl.juiced.guhs.feature.vadsrijk.menu.Paginas;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.BoekIndeling;

/**
 * I-VOLTOOIING: the Verkenningsboek. Round 3 (Ronde 19): the zones in a list on the left, grouped "De eilanden" (1-5) and
 * "Het vasteland" (6-12) (+ "Overig"), closed zones grey with a padlock and placeholders up to zone 12 ({@link BoekIndeling}), under a
 * zone its indented "Niemandsland" (NiemandslandBoek); on the
 * right the category tabs of the chosen zone (icon, name, a progress line) with the zone % top right, and the page: the header
 * (explored, the gate marker, the 100 % reward) and the chosen category: done = green tick + name, busy = yellow dot, not done =
 * grey (secrets: "???" + a small hint).
 * 1.10.3: every row is numbered ("3. ???"), the same numbers as the Geheimen page on guhs.nl (WikiExport.boek).
 * The collection tabs (Rijdieren / Huisdieren / Verkenningsboek) sit above the panel (i-ui CollectieTabs, via EcoScherm). All data comes from the server.
 */
public class BoekScherm extends EcoScherm {
    private static final int REGEL = 11;
    private static final int PAPIER = 0xFFFFF8EC, PAPIER_RAND = 0xFFF2D9C8, LINT = 0xFFFF5FAF, LINT_ZACHT = 0xFFFFD0E6, GRIJS = 0xFFA898A4;
    private int zone, categorie, scroll;
    private boolean eerste = true;

    public BoekScherm(CompoundTag data) {
        this(data, Component.translatable("vadsrijk.voltooiing.titel"));
    }

    /** U-TABS: for panels that show the same book data differently (the menu's Puzzels tab). */
    protected BoekScherm(CompoundTag data, Component titel) {
        super("voltooiing", titel, data, List.of(), 380, 232);
    }

    @Override
    protected void init() {
        super.init();
        zoekveld(left + w - 6 - 112, top + 3, 112, () -> scroll = 0);   // U-TABS: search the right page
        if (eerste) {
            eerste = false;
            String hier = data.getStringOr("hier", "");
            ListTag zl = zones();
            for (int i = 0; i < zl.size(); i++) {
                if (zl.getCompoundOrEmpty(i).getStringOr("id", "").equals(hier)) {
                    zone = i;
                }
            }
        }
    }

    /** Its tab next to Rijdieren / Huisdieren (CollectieTabs, drawn and clicked by EcoScherm). */
    @Override
    protected String collectieTab() {
        return VoltooiingClient.TAB;
    }

    public static net.minecraft.world.item.ItemStack icoon(String id) {   // (U-TABS: public)
        try {
            return new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)));
        } catch (RuntimeException e) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }
    }

    @Override
    protected void opNieuweData() {
        zone = Math.min(zone, Math.max(0, zones().size() - 1));
    }

    @Override
    protected void doe(String actie, CompoundTag args) {
        // (nothing goes back: the book only shows; EcoScherm's "dicht" is not for us)
    }

    private ListTag zones() {
        return data.getListOrEmpty("zones");
    }

    private CompoundTag z() {
        return zones().getCompoundOrEmpty(zone);
    }

    private ListTag cats() {
        return z().getListOrEmpty("c");
    }

    // ---- drawing --------------------------------------------------------------------------------------------------------------
    // Round 3 (Ronde 19): the zones in a list on the LEFT (De eilanden 1-5, Het vasteland 6-12, Overig), closed zones grey with a
    // lock, placeholders up to zone 12; on the right the category tabs of the chosen zone with its percentage top right, and the
    // open page below them (the header, the reward, the list of the chosen category).

    private static final int RIJ_H = 12, RIJ_MIN = 10;
    private int zonePagina;

    private List<BoekIndeling.Rij> rijen() {
        ListTag zl = zones();
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < zl.size(); i++) {
            ids.add(zl.getCompoundOrEmpty(i).getStringOr("id", ""));
        }
        return BoekIndeling.rijen(ids);
    }

    private static int pct(CompoundTag zt) {
        int k = zt.getIntOr("k", 0), t = zt.getIntOr("t", 0);
        return t == 0 ? 100 : (int) Math.floor(k * 100.0 / t);
    }

    @Override
    protected void inhoud(GuiGraphicsExtractor g, int mx, int my, float pt) {
        ListTag zl = zones();
        if (zl.isEmpty()) {
            return;
        }
        int y0 = top + 21, onder = top + h - 6;
        int lw = Math.max(108, Math.min(150, w * 27 / 100));
        int lx = left + 6;
        zoneLijst(g, mx, my, lx, y0, lw, onder);
        int rx = lx + lw + 5, rr = left + w - 6;
        int pctW = 48;
        int tabsH = categorieTabs(g, mx, my, rx, y0, rr - pctW - 4 - rx, rr - rx);
        procent(g, rr - pctW, y0, pctW);
        // the open page
        int bt = y0 + tabsH + 2;
        g.fill(rx - 1, bt - 1, rr + 1, onder + 1, 0xFFE7B9CF);
        g.fill(rx, bt, rr, onder, PAPIER);
        g.fill(rx, onder - 2, rr, onder, PAPIER_RAND);
        g.fill(rr - 16, bt, rr - 10, bt + 14, LINT);   // a ribbon bookmark
        g.fill(rr - 16, bt + 14, rr - 13, bt + 17, LINT);
        g.fill(rr - 13, bt + 14, rr - 10, bt + 17, LINT);
        int y = kop(g, rx + 7, bt + 5, rr - rx - 34);
        rechterPagina(g, mx, my, rx + 7, y + 3, rr - rx - 14 - 8, onder - 4);
    }

    /** The zone list on the left, with group headers, locks, placeholders and (when it doesn't fit) pages. */
    private void zoneLijst(GuiGraphicsExtractor g, int mx, int my, int x, int y, int lw, int onder) {
        g.fill(x - 1, y - 1, x + lw + 1, onder + 1, 0xFFE7B9CF);
        g.fill(x, y, x + lw, onder, 0xFFFFF0F7);
        List<BoekIndeling.Rij> rijen = rijen();
        int ruimte = onder - y - 4;
        // (the rows move a little closer together before the list splits into pages)
        final int rijH = Math.max(RIJ_MIN, Math.min(RIJ_H, ruimte / Math.max(1, rijen.size())));
        int per = Math.max(4, ruimte / rijH);
        boolean paginas = rijen.size() * rijH > ruimte;
        if (paginas) {
            per = Math.max(4, (ruimte - 14) / rijH);
        }
        int aantal = Paginas.aantal(rijen.size(), per);
        zonePagina = Paginas.klem(zonePagina, rijen.size(), per);
        int ry = y + 3;
        ListTag zl = zones();
        for (int r = Paginas.eerste(zonePagina, per); r < Paginas.eind(zonePagina, rijen.size(), per); r++) {
            BoekIndeling.Rij rij = rijen.get(r);
            if (rij.soort() == BoekIndeling.KOP) {
                klein(g, Component.translatable("vadsrijk.voltooiing.groep." + rij.groep()).withStyle(ChatFormatting.BOLD).getVisualOrderText(),
                        x + 4, ry + rijH - 9, LINT);
                g.fill(x + 4, ry + rijH - 2, x + lw - 4, ry + rijH - 1, LINT_ZACHT);
                ry += rijH;
                continue;
            }
            boolean plaats = rij.soort() == BoekIndeling.PLAATS;
            CompoundTag zt = plaats ? new CompoundTag() : zl.getCompoundOrEmpty(rij.index());
            boolean dicht = plaats || zt.getBooleanOr("dicht", false), sel = !plaats && rij.index() == zone;
            boolean hover = binnen(mx, my, x + 1, ry, lw - 2, rijH);
            if (sel || (hover && !plaats)) {
                g.fill(x + 1, ry, x + lw - 1, ry + rijH, sel ? LINT_ZACHT : 0xFFFFE2F0);
            }
            if (sel) {
                g.fill(x + 1, ry, x + 3, ry + rijH, LINT);
            }
            // the zone number, the name, then the % (or a padlock)
            boolean subRij = rij.soort() == BoekIndeling.SUB;   // (the no-man's-land of the zone above: indented, smaller, a little branch)
            if (subRij) {
                g.fill(x + 19, ry, x + 20, ry + rijH / 2 + 1, GRIJS);
                g.fill(x + 19, ry + rijH / 2, x + 24, ry + rijH / 2 + 1, GRIJS);
            } else {
                String nrTekst = rij.nr() > 0 ? String.valueOf(rij.nr()) : "•";
                klein(g, Component.literal(nrTekst).getVisualOrderText(), x + 6, ry + 3, dicht ? GRIJS : ZACHT);
            }
            int nx = x + (subRij ? 27 : 17);
            int rechts = x + lw - 4;
            if (dicht) {
                slotje(g, rechts - 6, ry + 2, plaats ? GRIJS : ZACHT);
                rechts -= 9;
            } else {
                String p = pct(zt) + "%";
                int pb = (int) (font.width(p) * 0.75f);
                klein(g, Component.literal(p).getVisualOrderText(), rechts - pb, ry + 3, pct(zt) >= 100 ? GOUD : ZACHT);
                rechts -= pb + 3;
            }
            Component naam = plaats ? Component.literal("???") : Component.translatable(zt.getStringOr("naam", ""));
            int naamKleur = plaats ? GRIJS : dicht ? 0xFF9A8094 : TEKST;
            if (subRij) {
                klein(g, nl.juiced.guhs.feature.vadsrijk.items.client.SmidTabs.kort(font, Component.translatable("vadsrijk.nlleven.categorie"),
                        (int) (Math.max(10, rechts - nx) / 0.75f)), nx, ry + 3, naamKleur);
            } else {
                g.text(font, nl.juiced.guhs.feature.vadsrijk.items.client.SmidTabs.kort(font, naam, Math.max(10, rechts - nx)), nx, ry + 2, naamKleur, false);
            }
            if (hover) {
                List<Component> tip = new ArrayList<>();
                if (plaats) {
                    tip.add(Component.translatable("vadsrijk.voltooiing.zone_nr", rij.nr()).withStyle(ChatFormatting.GRAY));
                    tip.add(Component.translatable("vadsrijk.voltooiing.onbekend.tip").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
                } else {
                    tip.add(naam.copy().withStyle(ChatFormatting.BOLD));
                    tip.add(Component.translatable("vadsrijk.voltooiing.verkend", zt.getIntOr("k", 0), zt.getIntOr("t", 0))
                            .append(" (" + pct(zt) + "%)").withStyle(ChatFormatting.GRAY));
                    if (dicht) {
                        tip.add(Component.translatable("vadsrijk.voltooiing.dicht.tip").withStyle(ChatFormatting.GOLD));
                    }
                }
                tip(mx, my, x + 1, ry, lw - 2, rijH, tip);
            }
            if (!plaats && !sel) {
                final int idx = rij.index();
                klikvlak(x + 1, ry, lw - 2, rijH, () -> {
                    zone = idx;
                    categorie = 0;
                    scroll = 0;
                });
            }
            ry += rijH;
        }
        if (paginas) {
            int py = onder - 13;
            g.centeredText(font, (zonePagina + 1) + "/" + aantal, x + lw / 2, py + 2, ZACHT);
            knop(g, mx, my, x + 3, py, 14, 11, Component.literal("<"), zonePagina > 0, () -> zonePagina--);
            knop(g, mx, my, x + lw - 17, py, 14, 11, Component.literal(">"), zonePagina < aantal - 1, () -> zonePagina++);
        }
    }

    /** A little padlock (closed zones). */
    private static void slotje(GuiGraphicsExtractor g, int x, int y, int kleur) {
        g.fill(x + 1, y, x + 5, y + 1, kleur);
        g.fill(x + 1, y, x + 2, y + 4, kleur);
        g.fill(x + 4, y, x + 5, y + 4, kleur);
        g.fill(x, y + 3, x + 6, y + 8, kleur);
        g.fill(x + 2, y + 5, x + 4, y + 6, PAPIER);
    }

    private static final int TAB_H = 17, TAB_GAT = 2;

    /**
     * Where each category tab goes: packed by its natural width (icon + full name) into the fewest rows (the first row next to the
     * percentage, {@code bw}; the rows below the full width, {@code bwOnder}), each row stretched to fill. More than 2 rows needed:
     * 2 rows with equal widths (names shortened). (User 2026-11-28: no "..." on the tabs, two rows on top are fine.)
     */
    private int[][] tabPlaatsen(ListTag cl, int x, int y, int bw, int bwOnder) {
        int n = cl.size();
        int[] nat = new int[n];
        for (int i = 0; i < n; i++) {
            nat[i] = 19 + font.width(Component.translatable(cl.getCompoundOrEmpty(i).getStringOr("naam", ""))) + 4;
        }
        List<List<Integer>> rijen = new ArrayList<>();
        List<Integer> rij = new ArrayList<>();
        int breed = 0;
        for (int i = 0; i < n; i++) {
            int max = rijen.isEmpty() ? bw : bwOnder;
            int erbij = (rij.isEmpty() ? 0 : TAB_GAT) + nat[i];
            if (!rij.isEmpty() && breed + erbij > max) {
                rijen.add(rij);
                rij = new ArrayList<>();
                breed = 0;
                erbij = nat[i];
            }
            rij.add(i);
            breed += erbij;
        }
        if (!rij.isEmpty()) {
            rijen.add(rij);
        }
        boolean gelijk = rijen.size() > 2;
        if (gelijk) {   // (too many names for two rows: split in half, equal widths)
            rijen.clear();
            int helft = (n + 1) / 2;
            List<Integer> a = new ArrayList<>(), b = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                (i < helft ? a : b).add(i);
            }
            rijen.add(a);
            if (!b.isEmpty()) {
                rijen.add(b);
            }
        }
        int[][] uit = new int[n][];
        for (int r = 0; r < rijen.size(); r++) {
            List<Integer> l = rijen.get(r);
            int max = r == 0 ? bw : bwOnder, gaten = TAB_GAT * (l.size() - 1);
            int som = 0;
            for (int i : l) {
                som += gelijk ? 0 : nat[i];
            }
            int tx = x, ty = y + r * (TAB_H + TAB_GAT), rest = max - gaten;
            for (int k = 0; k < l.size(); k++) {
                int i = l.get(k);
                int tw = gelijk || som == 0 ? rest / l.size() : nat[i] + (rest - som) / l.size();
                if (k == l.size() - 1) {
                    tw = x + max - tx;   // (the last one takes the rounding)
                }
                uit[i] = new int[] {tx, ty, Math.max(22, tw)};
                tx += tw + TAB_GAT;
            }
        }
        return uit;
    }

    /** The category tabs of the chosen zone along the top (icon, name, a progress line), in one or two rows. Returns their height. */
    private int categorieTabs(GuiGraphicsExtractor g, int mx, int my, int x, int y, int bw, int bwOnder) {
        ListTag cl = cats();
        categorie = Math.min(categorie, Math.max(0, cl.size() - 1));
        int[][] plek = tabPlaatsen(cl, x, y, bw, bwOnder);
        int hoog = TAB_H;
        for (int i = 0; i < cl.size(); i++) {
            int tx = plek[i][0], tw = plek[i][2];
            y = plek[i][1];
            hoog = Math.max(hoog, y + TAB_H - plek[0][1]);
            CompoundTag c = cl.getCompoundOrEmpty(i);
            int ck = c.getIntOr("k", 0), ct = c.getIntOr("t", 0);
            boolean sel = i == categorie, hover = binnen(mx, my, tx, y, tw, 17), vol = ck >= ct, later = c.getBooleanOr("later", false);
            g.fill(tx, y, tx + tw, y + 17, sel ? 0xFFFF7FC0 : hover ? 0xFFFFB0D8 : 0xFFFFC8E4);
            g.pose().pushMatrix();
            g.pose().translate(tx + 3, y + 3);
            g.pose().scale(0.6875f, 0.6875f);
            g.item(icoon(c.getStringOr("icoon", "")), 0, 0);
            g.pose().popMatrix();
            Component cnaam = Component.translatable(c.getStringOr("naam", ""));
            int over = tw - 19;
            if (over > 10) {
                var label = nl.juiced.guhs.feature.vadsrijk.items.client.SmidTabs.kort(font, cnaam, over);
                g.text(font, label, tx + 16, y + 3, sel ? WIT : vol ? GROEN : later ? ZACHT : TEKST, false);
            }
            // a progress line along the bottom of the tab
            int v = ct == 0 ? tw - 2 : Math.round((tw - 2) * Math.min(1f, ck / (float) ct));
            g.fill(tx + 1, y + 14, tx + tw - 1, y + 15, 0x40FFFFFF);
            if (v > 0) {
                g.fill(tx + 1, y + 14, tx + 1 + v, y + 15, vol ? 0xFFF0B800 : 0xFFD0307E);
            }
            if (hover) {
                List<Component> tip = new ArrayList<>();
                tip.add(cnaam.copy().withStyle(ChatFormatting.BOLD));
                tip.add(Component.literal(ck + "/" + ct).withStyle(vol ? ChatFormatting.GREEN : ChatFormatting.GRAY));
                if (later) {
                    tip.add(Component.translatable("vadsrijk.voltooiing.telt_niet").withStyle(ChatFormatting.GRAY));
                }
                tip(mx, my, tx, y, tw, 17, tip);
            }
            final int idx = i;
            if (!sel) {
                klikvlak(tx, y, tw, 17, () -> {
                    categorie = idx;
                    scroll = 0;
                });
            }
        }
        return hoog;
    }

    /** The zone's percentage, top right. */
    private void procent(GuiGraphicsExtractor g, int x, int y, int bw) {
        int p = pct(z());
        g.fill(x, y, x + bw, y + 17, p >= 100 ? 0xFFFFE9A8 : 0xFFFFF0F7);
        g.fill(x, y + 15, x + bw, y + 17, p >= 100 ? GOUD : LINT);
        String s = p + "%";
        g.pose().pushMatrix();
        g.pose().translate(x + bw / 2f - font.width(s) * 0.75f, y + 2);
        g.pose().scale(1.5f, 1.5f);
        g.text(font, s, 0, 0, p >= 100 ? GOUD : LINT, false);
        g.pose().popMatrix();
    }

    /** The page's header: zone name, explored count, the bar (with the gate marker), the reward line. Returns the y below it. */
    private int kop(GuiGraphicsExtractor g, int x, int y, int pw) {
        CompoundTag zt = z();
        int k = zt.getIntOr("k", 0), t = zt.getIntOr("t", 0), p = pct(zt);
        Component naam = Component.translatable(zt.getStringOr("naam", "")).withStyle(ChatFormatting.BOLD);
        g.text(font, naam, x, y, TEKST, false);
        klein(g, Component.translatable("vadsrijk.voltooiing.verkend", k, t).getVisualOrderText(), x + font.width(naam) + 6, y + 1, ZACHT);
        y += 10;
        if (zt.getBooleanOr("dicht", false)) {
            klein(g, Component.translatable("vadsrijk.voltooiing.dicht").getVisualOrderText(), x, y, GOUD);
            y += 8;
        }
        balk(g, x, y, pw, 4, t == 0 ? 1 : k / (float) t, p >= 100);
        int eis = zt.getIntOr("eis", 0);
        if (eis > 0 && eis < 100) {   // 1.10.2: the marker of the per-player zone gate ("needed for the next zone")
            int m = x + Math.round(pw * eis / 100f);
            g.fill(m - 1, y - 2, m + 1, y + 6, p >= eis ? GROEN : GOUD);
            y += 6;
            klein(g, Component.translatable("vadsrijk.voltooiing.nodig", eis).getVisualOrderText(), x, y, p >= eis ? GROEN : GOUD);
            y += 2;
        }
        y += 7;
        boolean zonderTitel = zt.getStringOr("titel", "").isEmpty();   // (no-man's-land: only Vadsmunten)
        Component beloning = zonderTitel
                ? zt.getBooleanOr("beloond", false) ? Component.translatable("vadsrijk.voltooiing.beloning.behaald_munten", munten(zt.getLongOr("beloning", 0)))
                        : Component.translatable("vadsrijk.voltooiing.beloning.nog_munten", munten(zt.getLongOr("beloning", 0)))
                : zt.getBooleanOr("beloond", false)
                ? Component.translatable("vadsrijk.voltooiing.beloning.behaald", titel(zt))
                : Component.translatable("vadsrijk.voltooiing.beloning.nog", titel(zt), munten(zt.getLongOr("beloning", 0)));
        for (FormattedCharSequence line : font.split(beloning, (int) (pw / 0.75f))) {
            klein(g, line, x, y, zt.getBooleanOr("beloond", false) ? GROEN : GOUD);
            y += 7;
        }
        g.fill(x, y + 2, x + pw, y + 3, LINT_ZACHT);
        return y + 4;
    }

    private void rechterPagina(GuiGraphicsExtractor g, int mx, int my, int x, int y, int pw, int onder) {
        ListTag cl = cats();
        if (cl.isEmpty()) {
            return;
        }
        CompoundTag c = cl.getCompoundOrEmpty(categorie);
        g.text(font, Component.translatable(c.getStringOr("naam", "")).withStyle(ChatFormatting.BOLD), x, y, TEKST, false);
        y += 11;
        g.fill(x, y, x + pw, y + 1, LINT_ZACHT);
        y += 4;
        ListTag dl0 = c.getListOrEmpty("d"), dl = new ListTag();   // U-TABS: filtered by the search box
        for (int i = 0; i < dl0.size(); i++) {
            CompoundTag d = dl0.getCompoundOrEmpty(i);
            boolean geheim0 = d.getBooleanOr("g", false) && d.getByteOr("s", (byte) 0) == 0;
            if (past((i + 1) + ". " + (geheim0 ? "???" : naam(d).getString()) + " " + (d.contains("h") ? hint(d).getString() : "")
                    + (d.contains("plek") ? PlekRij.onder(d.getCompoundOrEmpty("plek")).getString() : ""))) {
                CompoundTag dc = d.copy();   // 1.10.3: the row number in the book (= the number on guhs.nl's Geheimen page), also when filtered
                dc.putInt("nr", i + 1);
                dl.add(dc);
            }
        }
        if (dl.isEmpty() && !zoekTekst.isEmpty()) {
            g.text(font, Component.translatable("vadsrijk.menu.zoek.niks"), x, y, ZACHT, false);
        }
        // 1.11.6: the gathering spots have a second line (level, state, map point) and can be clicked
        boolean plekken = !dl.isEmpty() && dl.getCompoundOrEmpty(0).contains("plek");
        int regelH = plekken ? PlekRij.HOOG : REGEL;
        int zichtbaar = Math.max(1, (onder - y) / regelH), max = Math.max(0, dl.size() - zichtbaar);
        scroll = Math.max(0, Math.min(scroll, max));
        int lijstTop = y;
        for (int i = scroll; i < dl.size() && i < scroll + zichtbaar; i++) {
            CompoundTag d = dl.getCompoundOrEmpty(i);
            int s = d.getByteOr("s", (byte) 0);
            CompoundTag plek = d.getCompoundOrEmpty("plek");
            boolean isPlek = d.contains("plek");
            if (isPlek && (PlekRij.wijst(plek) || PlekRij.klikbaar(plek) && binnen(mx, my, x - 3, y, pw + 5, regelH))) {
                g.fill(x - 3, y, x + pw + 2, y + regelH - 1, PlekRij.wijst(plek) ? LINT_ZACHT : 0xFFFFE9F3);
            }
            boolean klaar = s == 2, bezig = s == 1, geheim = d.getBooleanOr("g", false) && !klaar && !bezig;
            // the tick box
            g.fill(x, y + 1, x + 8, y + 9, klaar ? GROEN : bezig ? 0xFFE0A020 : 0xFFD8C8D2);
            g.fill(x + 1, y + 2, x + 7, y + 8, klaar ? 0xFF7AD89A : bezig ? 0xFFFFD86A : PAPIER);
            if (klaar) {
                g.text(font, "✔", x + 1, y + 1, 0xFF14562E, false);
            } else if (bezig) {
                g.fill(x + 3, y + 4, x + 5, y + 6, 0xFF9A6A00);
            }
            int tx = x + 12;
            Component naam = geheim ? Component.literal("???") : naam(d);
            int kleur = klaar ? 0xFF1F7A44 : bezig ? 0xFF8A6000 : geheim ? GRIJS : ZACHT;
            String tekst = font.plainSubstrByWidth(d.getIntOr("nr", i + 1) + ". " + naam.getString(), pw - 12);
            g.text(font, tekst, tx, y + 1, kleur, false);
            boolean los = d.getBooleanOr("l", false);   // (shown, not counted)
            // a hint after the name for what isn't done yet (secrets: only the hint)
            if (isPlek) {
                Component punt = PlekRij.punt(plek);
                int puntB = (int) (font.width(punt) * 0.75f), ruimte = pw - 12;
                Component onderRegel = PlekRij.onder(plek);
                boolean metPunt = puntB > 0 && (int) (font.width(onderRegel) * 0.75f) + 6 + puntB <= ruimte;
                klein(g, nl.juiced.guhs.feature.vadsrijk.items.client.SmidTabs.kort(font, onderRegel, (int) (ruimte / 0.75f)), tx, y + 11, GRIJS);
                if (metPunt) {
                    klein(g, punt.getVisualOrderText(), x + pw - puntB, y + 11, GRIJS);
                }
                tip(mx, my, x, y, pw, regelH, PlekRij.tip(plek));
                if (PlekRij.klikbaar(plek)) {
                    klikvlak(x - 3, y, pw + 5, regelH, () -> PlekRij.klik(plek, "boek"));
                }
            } else if (!klaar && d.contains("h")) {
                Component hint = hint(d);
                int over = pw - 12 - font.width(tekst) - 4;
                String ht = font.plainSubstrByWidth(hint.getString(), (int) (over / 0.75f));
                if (over > 20 && !ht.isEmpty()) {
                    klein(g, Component.literal(ht).withStyle(ChatFormatting.ITALIC).getVisualOrderText(), tx + font.width(tekst) + 4, y + 2, GRIJS);
                }
                List<Component> tip = new ArrayList<>();
                tip.add(naam.copy().withStyle(geheim ? ChatFormatting.GRAY : ChatFormatting.LIGHT_PURPLE));
                tip.add(hint.copy().withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
                if (bezig) {
                    tip.add(Component.translatable("vadsrijk.voltooiing.bezig").withStyle(ChatFormatting.GOLD));
                }
                if (los) {
                    tip.add(Component.translatable("vadsrijk.voltooiing.telt_niet").withStyle(ChatFormatting.GRAY));
                }
                tip(mx, my, x, y, pw, REGEL, tip);
            } else if (los) {
                tip(mx, my, x, y, pw, REGEL, List.of(naam, Component.translatable("vadsrijk.voltooiing.telt_niet").withStyle(ChatFormatting.GRAY)));
            } else if (bezig) {
                tip(mx, my, x, y, pw, REGEL, List.of(naam, Component.translatable("vadsrijk.voltooiing.bezig").withStyle(ChatFormatting.GOLD)));
            }
            y += regelH;
        }
        if (max > 0) {
            // a little scroll bar
            int top0 = lijstTop, sh = onder - lijstTop, bh = Math.max(8, sh * zichtbaar / dl.size()), by = top0 + (sh - bh) * scroll / max;
            g.fill(x + pw + 4, top0, x + pw + 6, onder, 0xFFF0D8E4);
            g.fill(x + pw + 4, by, x + pw + 6, by + bh, LINT);
        }
    }

    private void balk(GuiGraphicsExtractor g, int x, int y, int bw, int bh, float f, boolean vol) {
        g.fill(x, y, x + bw, y + bh, 0xFFF0D8E4);
        int v = Math.round(bw * Math.max(0, Math.min(1, f)));
        if (v > 0) {
            g.fill(x, y, x + v, y + bh, vol ? 0xFFF0B800 : LINT);
            g.fill(x, y, x + v, y + 1, 0x60FFFFFF);
        }
    }

    private void klein(GuiGraphicsExtractor g, FormattedCharSequence s, int x, int y, int kleur) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(0.75f, 0.75f);
        g.text(font, s, 0, 0, kleur, false);
        g.pose().popMatrix();
    }

    private static Component titel(CompoundTag zt) {
        return Component.translatable("gui.guhs.titels.naam." + zt.getStringOr("titel", "")).withStyle(ChatFormatting.BOLD);
    }

    private static String munten(long brons) {
        return nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.muntTekst(brons);
    }

    /** The name: key + optional arg; "key#n" = a lang key and a literal number (campfires: "Kampvuur: Sporenwoud 2"). */
    public static MutableComponent naam(CompoundTag d) {   // (U-TABS: public)
        return tekst(d.getStringOr("n", ""), d.getStringOr("na", ""));
    }

    public static MutableComponent hint(CompoundTag d) {   // (U-TABS: public)
        return tekst(d.getStringOr("h", ""), d.getStringOr("ha", ""));
    }

    private static MutableComponent tekst(String key, String arg) {
        if (arg.isEmpty()) {
            return Component.translatable(key);
        }
        int h = arg.indexOf('#');
        if (h >= 0) {
            return Component.translatable(key, Component.translatable(arg.substring(0, h)), arg.substring(h + 1));
        }
        return Component.translatable(key, Component.translatable(arg));
    }

    // ---- input -------------------------------------------------------------------------------------------------------------------

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll += dy > 0 ? -2 : dy < 0 ? 2 : 0;
        if (scroll < 0) {
            scroll = 0;
        }
        return true;
    }
}
