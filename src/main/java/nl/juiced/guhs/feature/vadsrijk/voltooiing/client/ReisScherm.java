package nl.juiced.guhs.feature.vadsrijk.voltooiing.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.feature.vadsrijk.economie.client.EcoScherm;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.VoltooiingPayloads;

/**
 * 1.10.3 Kampvuurreizen: the small travel screen at a campfire of a fully explored zone. The pink panel of the other Vadsrijk
 * screens; on top "Je bent bij Kampvuur: Sporenwoud 2". 1.12.5 (Luc's tip): below it a row of zone tabs (arrows, a click, or the mouse
 * wheel over the row go through the zones), under it the lit campfires of that one zone, named like the Verkenningsboek. It opens on
 * the zone you stand in. The one you stand at is greyed out ("hier"); a click on another one asks the server to travel (everything is
 * checked there; a refusal comes back as the message line at the bottom). Mouse wheel over the list scrolls a long zone.
 */
public class ReisScherm extends EcoScherm {
    private static final int RIJ = 14, LIJST_Y = 36, TAB = 14, ONDER = 16, MAX_H = 216;
    private static final int LINT = 0xFFFF5FAF, LINT_ZACHT = 0xFFFFD0E6;
    private static final ItemStack VUUR = new ItemStack(Items.CAMPFIRE);
    private int scroll;
    /** The zone shown (index in "zones"; -1 = not chosen yet) and the first tab drawn. */
    private int zone = -1, tabStart;

    /** One campfire row. */
    private record Regel(Component tekst, CompoundTag vuur) {
    }

    public ReisScherm(CompoundTag data) {
        super("kampvuurreis", Component.translatable("vadsrijk.voltooiing.reis.titel"), data, List.of(), 236, hoogte(data));
    }

    private static int hoogte(CompoundTag data) {
        int meest = 0;
        ListTag zl = data.getListOrEmpty("zones");
        for (int i = 0; i < zl.size(); i++) {
            meest = Math.max(meest, zl.getCompoundOrEmpty(i).getListOrEmpty("v").size());
        }
        return Math.max(110, Math.min(MAX_H, LIJST_Y + TAB + 6 + meest * RIJ + ONDER + 2));
    }

    @Override
    protected void doe(String actie, CompoundTag args) {
        if (actie.equals("reis")) {   // (EcoScherm's "dicht" on close is not for us: the server forgets the screen by itself)
            ClientPacketDistributor.sendToServer(new VoltooiingPayloads.ReisKies(args.getStringOr("id", "")));
        }
    }

    /** The zone of the campfire you stand at, else the first. */
    private int startZone() {
        String hierId = data.getStringOr("hier", "");
        ListTag zl = data.getListOrEmpty("zones");
        for (int i = 0; i < zl.size(); i++) {
            ListTag vl = zl.getCompoundOrEmpty(i).getListOrEmpty("v");
            for (int j = 0; j < vl.size(); j++) {
                if (vl.getCompoundOrEmpty(j).getStringOr("id", "").equals(hierId)) {
                    return i;
                }
            }
        }
        return 0;
    }

    private void kies(int z) {
        int n = data.getListOrEmpty("zones").size();
        if (n > 0 && z >= 0 && z < n && z != zone) {
            zone = z;
            scroll = 0;
        }
    }

    private List<Regel> regels() {
        List<Regel> l = new ArrayList<>();
        ListTag zl = data.getListOrEmpty("zones");
        if (zone >= 0 && zone < zl.size()) {
            ListTag vl = zl.getCompoundOrEmpty(zone).getListOrEmpty("v");
            for (int j = 0; j < vl.size(); j++) {
                CompoundTag vt = vl.getCompoundOrEmpty(j);
                l.add(new Regel(BoekScherm.naam(vt), vt));
            }
        }
        return l;
    }

    private Component tabNaam(int i) {
        return Component.translatable(data.getListOrEmpty("zones").getCompoundOrEmpty(i).getStringOr("naam", ""));
    }

    private int tabBreed(int i) {
        return font.width(tabNaam(i)) + 10;
    }

    @Override
    protected void inhoud(GuiGraphicsExtractor g, int mx, int my, float pt) {
        // where you are
        CompoundTag hierTag = new CompoundTag();
        hierTag.putString("n", data.getStringOr("hn", ""));
        hierTag.putString("na", data.getStringOr("hna", ""));
        icoon(g, left + 8, top + 22);
        Component hier = Component.translatable("vadsrijk.voltooiing.reis.hier", BoekScherm.naam(hierTag).withStyle(ChatFormatting.BOLD));
        g.text(font, Component.literal(font.plainSubstrByWidth(hier.getString(), w - 30)), left + 22, top + 23, ZACHT, false);
        g.fill(left + 6, top + LIJST_Y - 4, left + w - 6, top + LIJST_Y - 3, LINT_ZACHT);

        // the zone tabs: < [tab][tab][tab] >
        ListTag zl = data.getListOrEmpty("zones");
        if (zone < 0 || zone >= zl.size()) {
            zone = zl.isEmpty() ? 0 : startZone();
        }
        int ty = top + LIJST_Y, x0 = left + 8, x1 = left + w - 8, a0 = x0 + 12, a1 = x1 - 12;
        pijl(g, mx, my, x0, ty, "<", zone > 0, zone - 1);
        pijl(g, mx, my, x1 - 10, ty, ">", zone < zl.size() - 1, zone + 1);
        tabStart = Math.max(0, Math.min(tabStart, zone));
        while (tabStart < zone) {   // (the chosen tab always fits)
            int x = a0;
            for (int i = tabStart; i <= zone; i++) {
                x += tabBreed(i) + 2;
            }
            if (x - 2 <= a1) {
                break;
            }
            tabStart++;
        }
        int x = a0;
        for (int i = tabStart; i < zl.size(); i++) {
            int tw = Math.min(tabBreed(i), a1 - a0);
            if (x + tw > a1) {
                break;
            }
            boolean gekozen = i == zone, hover = !gekozen && binnen(mx, my, x, ty, tw, TAB);
            g.fill(x, ty, x + tw, ty + TAB, gekozen ? LINT : hover ? HOVER : RIJ_A);
            String naam = font.plainSubstrByWidth(tabNaam(i).getString(), tw - 6);
            g.text(font, gekozen ? Component.literal(naam).withStyle(ChatFormatting.BOLD) : Component.literal(naam), x + 5, ty + 3, gekozen ? WIT : TEKST, false);
            if (!gekozen) {
                int z = i;
                klikvlak(x, ty, tw, TAB, () -> kies(z));
            }
            x += tw + 2;
        }
        g.fill(left + 6, ty + TAB + 2, left + w - 6, ty + TAB + 3, LINT_ZACHT);

        // the campfires of that zone (rows fully inside the area only; the wheel scrolls)
        List<Regel> rl = regels();
        int y0 = ty + TAB + 6, y1 = top + h - ONDER;
        int maxScroll = Math.max(0, rl.size() * RIJ - (y1 - y0));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        String hierId = data.getStringOr("hier", "");
        int y = y0 - scroll;
        for (int i = 0; i < rl.size(); i++) {
            if (y >= y0 && y + RIJ <= y1) {
                vuurRij(g, mx, my, rl.get(i), y, hierId, i);
            }
            y += RIJ;
        }
        if (maxScroll > 0) {   // a thin scroll bar on the right
            int bh = y1 - y0, kh = Math.max(12, bh * bh / (bh + maxScroll));
            int ky = y0 + (bh - kh) * scroll / maxScroll;
            g.fill(left + w - 4, y0, left + w - 2, y1, 0x30FF5FAF);
            g.fill(left + w - 4, ky, left + w - 2, ky + kh, LINT);
        }
        // the footer
        if (data.getStringOr("melding", "").isEmpty()) {
            g.centeredText(font, Component.translatable("vadsrijk.voltooiing.reis.onder"), left + w / 2, top + h - 12, GRIJS);
        }
    }

    private void pijl(GuiGraphicsExtractor g, int mx, int my, int x, int y, String teken, boolean kan, int naar) {
        boolean hover = kan && binnen(mx, my, x, y, 10, TAB);
        g.fill(x, y, x + 10, y + TAB, hover ? HOVER : kan ? RIJ_A : 0x20FF5FAF);
        g.centeredText(font, Component.literal(teken).withStyle(ChatFormatting.BOLD), x + 5, y + 3, kan ? LINT : GRIJS);
        if (kan) {
            klikvlak(x, y, 10, TAB, () -> kies(naar));
        }
    }

    private static final int GRIJS = 0xFFA898A4;

    private void vuurRij(GuiGraphicsExtractor g, int mx, int my, Regel r, int y, String hierId, int nr) {
        String id = r.vuur().getStringOr("id", "");
        boolean isHier = id.equals(hierId);
        int x0 = left + 8, x1 = left + w - 8;
        boolean hover = !isHier && binnen(mx, my, x0, y, x1 - x0, RIJ - 1);
        g.fill(x0, y, x1, y + RIJ - 1, hover ? HOVER : nr % 2 == 0 ? RIJ_A : RIJ_B);
        icoon(g, x0 + 2, y + 1);
        String naam = font.plainSubstrByWidth(r.tekst().getString(), x1 - x0 - 60);
        g.text(font, naam, x0 + 15, y + 3, isHier ? GRIJS : TEKST, false);
        if (isHier) {
            Component h = Component.translatable("vadsrijk.voltooiing.reis.hier.label").withStyle(ChatFormatting.ITALIC);
            g.text(font, h, x1 - 4 - font.width(h), y + 3, GRIJS, false);
            return;
        }
        Component pijl = Component.translatable("vadsrijk.voltooiing.reis.ga");
        g.text(font, pijl, x1 - 4 - font.width(pijl), y + 3, hover ? WIT : LINT, hover);
        tip(mx, my, x0, y, x1 - x0, RIJ - 1, List.of(r.tekst().copy().withStyle(ChatFormatting.BOLD),
                Component.translatable("vadsrijk.voltooiing.reis.tip").withStyle(ChatFormatting.GRAY)));
        klikvlak(x0, y, x1 - x0, RIJ - 1, () -> {
            CompoundTag a = new CompoundTag();
            a.putString("id", id);
            doe("reis", a);
        });
    }

    /** A small campfire icon (10x10). */
    private void icoon(GuiGraphicsExtractor g, int x, int y) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(0.625f, 0.625f);
        g.item(VUUR, 0, 0);
        g.pose().popMatrix();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (my >= top + LIJST_Y && my < top + LIJST_Y + TAB) {   // over the tabs: the next / previous zone
            kies(zone + (dy > 0 ? -1 : dy < 0 ? 1 : 0));
            return true;
        }
        scroll += dy > 0 ? -RIJ : dy < 0 ? RIJ : 0;
        if (scroll < 0) {
            scroll = 0;
        }
        return true;
    }
}
