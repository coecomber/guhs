package nl.juiced.guhs.feature.vadsrijk.huisdieren.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.feature.vadsrijk.economie.client.EcoScherm;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.HuisdierEntity;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.HuisdierPayloads;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.menu.Paginas;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Maatjes;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Vahoegje;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.HuisdierenRegistry;

/**
 * G-PETS: the pet screen (same pink style as the mount screen). Top right "Verzameld x/y"; left every pet in a grid (yours in
 * colour, the rest as dark silhouettes with a "?"; a star on the one walking with you); hover = name, flavour text and how to get it;
 * click = select. Right: a turning preview of the selected pet, its text, how to get it, and "Meenemen" / "Thuislaten".
 * <p>1.10.27: the grid is paged, 4 x 4 pets per page ({@link Paginas}; it was one 4 x 7 grid that ran through the explanation under
 * it): "Vorige" / "Pagina x van y" / "Volgende" above the grid (the mouse wheel turns the page too), it opens on the page of the
 * pet that walks with you, and the explanation is only drawn in the room that is really left under the grid (else as a tooltip).
 */
public class HuisdierScherm extends EcoScherm {
    private static final int KOLOMMEN = 4, RIJEN = 4, PER_PAGINA = KOLOMMEN * RIJEN, VAK = 42, GAT = 3;
    /** Width (= height) of the whole grid. */
    private static final int ROOSTER = KOLOMMEN * VAK + (KOLOMMEN - 1) * GAT;
    /** 1.10.27: the page of the grid shown (0 = the first). */
    private int pagina;
    private final Map<String, HuisdierEntity> voorbeelden = new HashMap<>();
    @Nullable
    private String gekozen;

    public HuisdierScherm(CompoundTag data) {
        super("huisdieren", Component.translatable("vadsrijk.huisdieren.titel"), data, List.of(), 360, 248);   // (T-RIJDIER: + role/ability/level)
    }

    /** (fix round 3) The collection tabs (Rijdieren | Huisdieren | ...). */
    @Override
    protected String collectieTab() {
        return HuisdierClient.TAB;
    }

    private List<String> bezit() {
        List<String> l = new ArrayList<>();
        for (String s : data.getStringOr("bezit", "").split(",")) {
            if (!s.isEmpty()) {
                l.add(s);
            }
        }
        return l;
    }

    private String actief() {
        return data.getStringOr("actief", "");
    }

    @Override
    protected void init() {
        super.init();
        if (gekozen == null) {
            List<Huisdier> alle = List.copyOf(Huisdieren.alle());
            gekozen = !actief().isEmpty() ? actief() : !bezit().isEmpty() ? bezit().get(0) : alle.isEmpty() ? null : alle.get(0).id();
            for (int i = 0; i < alle.size(); i++) {   // 1.10.27: open on the page of the chosen pet
                if (alle.get(i).id().equals(gekozen)) {
                    pagina = Paginas.van(i, PER_PAGINA);
                }
            }
        }
    }

    @Override
    protected void doe(String actie, CompoundTag args) {
        if (!actie.equals("dicht")) {
            ClientPacketDistributor.sendToServer(new HuisdierPayloads.Doe(actie, args.getStringOr("id", "")));
        }
    }

    @Nullable
    private HuisdierEntity voorbeeld(Huisdier h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        return voorbeelden.computeIfAbsent(h.id(), x -> {
            HuisdierEntity e = HuisdierenRegistry.HUISDIER.get().create(mc.level, EntitySpawnReason.LOAD);
            if (e != null) {
                e.voorbeeld = true;
                e.zetSoort(h.id());
            }
            return e;
        });
    }

    /** 1.10.3: "Kans: 6 % per clear · zeker na nog n keer" for a cave pet you don't own yet (null: no pity for this pet). */
    @Nullable
    private Component pechTekst(String pet) {
        CompoundTag pp = data.getCompoundOrEmpty("petpech");
        if (!pp.contains(pet)) {
            return null;
        }
        CompoundTag c = pp.getCompoundOrEmpty(pet);
        Component per = Component.translatable("vadsrijk.vint.pech.per.clear");
        int nog = Math.max(0, c.getIntOr("pity", 25) - c.getIntOr("pech", 0));
        return nog == 0 ? Component.translatable("vadsrijk.vint.pech.zeker", c.getIntOr("kans", 6), per, per)
                : Component.translatable("vadsrijk.vint.pech.kans", c.getIntOr("kans", 6), per, nog);
    }

    @Override
    protected void inhoud(GuiGraphicsExtractor g, int mx, int my, float pt) {
        List<Huisdier> alle = List.copyOf(Huisdieren.alle());
        List<String> bezit = bezit();
        // ---- the counter in the title band -------------------------------------------------------------------------------------
        Component teller = Component.translatable("vadsrijk.huisdieren.verzameld", bezit.size(), alle.size());
        g.text(font, teller.copy().withStyle(ChatFormatting.BOLD), left + w - 8 - font.width(teller.copy().withStyle(ChatFormatting.BOLD)), top + 5, WIT, true);

        // ---- the grid: one page of 4 x 4, with Vorige | Pagina x van y | Volgende above it ------------------------------------------
        int gx = left + 8, ky = top + 21, gy = ky + 16;
        int paginas = Paginas.aantal(alle.size(), PER_PAGINA);
        pagina = Paginas.klem(pagina, alle.size(), PER_PAGINA);
        Component vorige = Component.translatable("vadsrijk.menu.pagina.vorige"), volgende = Component.translatable("vadsrijk.menu.pagina.volgende");
        Component pag = Component.translatable("vadsrijk.menu.pagina", pagina + 1, paginas);
        int vw = font.width(vorige) + 8, nw = font.width(volgende) + 8;
        int over = ROOSTER - font.width(pag) - 8;   // (what the two buttons may take together)
        if (vw + nw > over) {   // (a long translation: both buttons shrink, EcoScherm.knop cuts the label with an ellipsis)
            vw = over / 2;
            nw = over - vw;
        }
        knop(g, mx, my, gx, ky, vw, 14, vorige, pagina > 0, () -> pagina--);
        knop(g, mx, my, gx + ROOSTER - nw, ky, nw, 14, volgende, pagina < paginas - 1, () -> pagina++);
        g.centeredText(font, pag, gx + vw + (ROOSTER - vw - nw) / 2, ky + 3, TEKST);
        for (int i = Paginas.eerste(pagina, PER_PAGINA), eind = Paginas.eind(pagina, alle.size(), PER_PAGINA), n = 0; i < eind; i++, n++) {
            Huisdier h = alle.get(i);
            int x = gx + (n % KOLOMMEN) * (VAK + GAT), y = gy + (n / KOLOMMEN) * (VAK + GAT);
            boolean heeft = bezit.contains(h.id()), sel = h.id().equals(gekozen), hover = binnen(mx, my, x, y, VAK, VAK);
            g.fill(x, y, x + VAK, y + VAK, sel ? 0xFFFF2F8F : hover ? 0xFFFFB8DC : heeft ? 0xFFF0B8D8 : 0xFFC8B8C4);
            g.fill(x + 1, y + 1, x + VAK - 1, y + VAK - 1, heeft ? (sel ? 0xFFFFE0F0 : 0xFFFFF6FB) : 0xFFE2DAE2);
            HuisdierEntity e = voorbeeld(h);
            if (e != null) {
                e.silhouet = !heeft;
                teken(g, e, x + 1, y + 1, x + VAK - 1, y + VAK - 1, 0.8f);
            }
            if (!heeft) {
                g.text(font, "?", x + VAK - 8, y + 3, 0xFF6A4A64, false);
            }
            if (h.id().equals(actief())) {
                g.text(font, "★", x + 3, y + 2, 0xFFFF5FAF, false);
            }
            List<Component> tip = new ArrayList<>();
            tip.add(Component.translatable(h.naamKey()).withStyle(heeft ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY).withStyle(ChatFormatting.BOLD));
            for (var line : font.getSplitter().splitLines(Component.translatable(h.tekstKey()), 200, net.minecraft.network.chat.Style.EMPTY)) {
                tip.add(Component.literal(line.getString()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
            if (h.id().equals(actief())) {
                tip.add(Component.translatable("vadsrijk.huisdieren.loopt_mee").withStyle(ChatFormatting.GREEN));
            }
            if (nl.juiced.guhs.feature.vadsrijk.huisdieren.AltijdBonus.van(h.id()) != null) {   // ronde 19: the always-on bonus
                tip.add(Component.translatable("vadsrijk.huisdieren.altijd", Component.translatable(nl.juiced.guhs.feature.vadsrijk.huisdieren.AltijdBonus.tekstKey(h.id())))
                        .withStyle(ChatFormatting.AQUA));
            }
            tip.add(Component.translatable("vadsrijk.huisdieren.hoe").withStyle(ChatFormatting.GOLD));
            for (var line : font.getSplitter().splitLines(Component.translatable(h.bronKey()), 200, net.minecraft.network.chat.Style.EMPTY)) {
                tip.add(Component.literal(line.getString()).withStyle(heeft ? ChatFormatting.GRAY : ChatFormatting.YELLOW));
            }
            Component pech = heeft ? null : pechTekst(h.id());
            if (pech != null) {
                tip.add(pech.copy().withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            tip(mx, my, x, y, VAK, VAK, tip);
            klikvlak(x, y, VAK, VAK, () -> gekozen = h.id());
        }
        // the explanation under the grid, full-size letters, only in the room that is really left (1.10.27: it was drawn at a fixed
        // height in x0.75 letters, straight through the bottom rows): both texts when they fit, else the short one, else neither;
        // hovering there (or the counter) then tells both
        Component uitleg = Component.translatable("vadsrijk.huisdieren.uitleg"), helpt = Component.translatable("vadsrijk.huisdieren.geen_schade");
        var uitlegRegels = font.split(uitleg, ROOSTER);
        var helptRegels = font.split(helpt, ROOSTER);
        int uy = gy + ROOSTER + 3, ruimte = top + h - 3 - uy;
        boolean beide = (uitlegRegels.size() + helptRegels.size()) * 9 + 3 <= ruimte, kort = helptRegels.size() * 9 <= ruimte;
        if (beide) {
            for (var line : uitlegRegels) {
                g.text(font, line, gx, uy, ZACHT, false);
                uy += 9;
            }
            uy += 3;
        }
        if (beide || kort) {
            for (var line : helptRegels) {
                g.text(font, line, gx, uy, 0xFF2E7A5A, false);
                uy += 9;
            }
        }
        if (!beide) {
            List<Component> meer = new ArrayList<>();
            for (var line : font.getSplitter().splitLines(uitleg, 200, net.minecraft.network.chat.Style.EMPTY)) {
                meer.add(Component.literal(line.getString()).withStyle(ChatFormatting.GRAY));
            }
            for (var line : font.getSplitter().splitLines(helpt, 200, net.minecraft.network.chat.Style.EMPTY)) {
                meer.add(Component.literal(line.getString()).withStyle(ChatFormatting.GREEN));
            }
            tip(mx, my, gx, gy + ROOSTER + 2, ROOSTER, Math.max(0, top + h - gy - ROOSTER - 4), meer);
            int tw = font.width(teller.copy().withStyle(ChatFormatting.BOLD));
            tip(mx, my, left + w - 8 - tw, top, tw, 18, meer);
        }

        // ---- the selected pet ------------------------------------------------------------------------------------------------------
        Huisdier h = Huisdieren.van(gekozen);
        if (h == null) {
            return;
        }
        boolean heeft = bezit.contains(h.id()), loopt = h.id().equals(actief());
        // (the preview gets most of the extra height of a taller frame; the texts under it were made for the first 250)
        int px = gx + ROOSTER + 8, pw = left + w - 8 - px, py = top + 21, ph = Mth.clamp(62 + (this.h - 250) * 2 / 3, 62, 100);
        g.fill(px, py, px + pw, py + ph, 0xFFF0B8D8);
        g.fill(px + 1, py + 1, px + pw - 1, py + ph - 1, heeft ? 0xFFFFF8FC : 0xFFEDE6EE);
        g.fill(px + 1, py + ph - 16, px + pw - 1, py + ph - 1, heeft ? 0xFFFFE6F3 : 0xFFE2DAE4);   // a little floor
        HuisdierEntity e = voorbeeld(h);
        if (e != null) {
            e.silhouet = !heeft;
            teken(g, e, px + 1, py + 1, px + pw - 1, py + ph - 1, 1f);
        }
        if (!heeft) {
            g.centeredText(font, Component.literal("?").withStyle(ChatFormatting.BOLD), px + pw / 2, py + 6, 0xFF8A5A84);
        }
        int iy = py + ph + 5;
        // T-RIJDIER: name + level, role, ability (what it does for you), the passive, Vahoegje's stage, then flavour and source
        CompoundTag lv = data.getCompoundOrEmpty("levels").getCompoundOrEmpty(h.id());
        Maatjes.Kracht kracht = Maatjes.van(h);
        g.text(font, Component.translatable(h.naamKey()).withStyle(ChatFormatting.BOLD), px, iy, heeft ? TEKST : ZACHT, false);
        if (heeft) {
            Component lvT = Component.translatable("vadsrijk.huisdieren.level", lv.getIntOr("lv", 1), Maatjes.MAX);
            g.text(font, lvT, px + pw - font.width(lvT), iy, GOUD, false);
        }
        iy += 10;
        if (heeft) {
            long xp = lv.getLongOr("xp", 0), nodig = lv.getLongOr("nodig", 0);
            g.fill(px, iy, px + pw, iy + 3, 0xFFE8C8DC);
            g.fill(px, iy, px + (nodig > 0 ? (int) (pw * Math.min(1.0, xp / (double) nodig)) : pw), iy + 3, nodig > 0 ? 0xFFFF5FAF : 0xFFFFC040);
            iy += 6;
        }
        boolean steun = kracht.rol() == Maatjes.Rol.STEUNER;
        Component rol = Component.translatable(kracht.rol().naamKey());
        int rw = font.width(rol) + 6;
        g.fill(px, iy - 1, px + rw, iy + 9, steun ? 0xFFFF9CC8 : 0xFFFFD27A);
        g.text(font, rol, px + 3, iy, steun ? 0xFF7A1E50 : 0xFF6A4200, false);
        if (loopt || !heeft) {
            g.text(font, Component.translatable(loopt ? "vadsrijk.huisdieren.loopt_mee" : "vadsrijk.huisdieren.nog_niet"), px + rw + 4, iy, loopt ? GROEN : ROOD, false);
        }
        iy += 12;
        g.text(font, Component.translatable(kracht.naamKey()).withStyle(ChatFormatting.BOLD), px, iy, GOUD, false);
        iy += 10;
        // (never into the button; 1.10.27: nor into the "geen huisdier mee" line above it)
        boolean geenMee = actief().isEmpty();
        int stop = top + h() - (geenMee ? 45 : 34);
        for (var line : font.split(Component.translatable(kracht.tekstKey()), pw)) {
            if (iy > stop - 30) {
                break;
            }
            g.text(font, line, px, iy, ZACHT, false);
            iy += 9;
        }
        for (var line : font.split(Component.translatable("vadsrijk.huisdieren.passief", Component.translatable("vadsrijk.huisdier.kracht." + kracht.id() + ".passief")), pw)) {
            g.text(font, line, px, iy, 0xFF2E7A5A, false);
            iy += 9;
        }
        if (nl.juiced.guhs.feature.vadsrijk.huisdieren.AltijdBonus.van(h.id()) != null) {   // ronde 19: the always-on bonus of this pet
            for (var line : font.split(Component.translatable("vadsrijk.huisdieren.altijd", Component.translatable(nl.juiced.guhs.feature.vadsrijk.huisdieren.AltijdBonus.tekstKey(h.id()))), pw)) {
                g.text(font, line, px, iy, 0xFF1F6A9A, false);
                iy += 9;
            }
        }
        if (h.id().equals(Vahoegje.ID)) {
            int st = data.getIntOr("vahoegje", 0);
            g.text(font, Component.translatable("vadsrijk.huisdieren.stadium." + Math.min(1, st)), px, iy, 0xFFB0307A, false);
            iy += 9;
            g.text(font, Component.translatable("vadsrijk.vahoegje.groei.scherm", st, data.getIntOr("vahoegje_max", 6)), px, iy, 0xFFB0307A, false);   // Vahoegje groeit
            iy += 9;
        }
        iy += 3;
        if (!heeft) {
            g.text(font, Component.translatable("vadsrijk.huisdieren.hoe").withStyle(ChatFormatting.BOLD), px, iy, GOUD, false);
            iy += 10;
            Component pech = pechTekst(h.id());
            int bronStop = pech == null ? stop : stop - 24;   // (room for the pity line + bar)
            for (var line : font.split(Component.translatable(h.bronKey()), pw)) {
                if (iy > bronStop) {
                    break;
                }
                g.text(font, line, px, iy, 0xFF9A3A7A, false);
                iy += 9;
            }
            if (pech != null) {
                // 1.10.3 "pech zichtbaar": the cave pet's chance, the pity bar (n/25) and how far the sure one is
                iy += 2;
                for (var line : font.split(pech, pw)) {
                    if (iy > stop) {
                        break;
                    }
                    g.text(font, line, px, iy, 0xFF7A4AB0, false);
                    iy += 9;
                }
                CompoundTag c = data.getCompoundOrEmpty("petpech").getCompoundOrEmpty(h.id());
                int n = c.getIntOr("pech", 0), pity = Math.max(1, c.getIntOr("pity", 25));
                if (iy <= stop + 4) {
                    g.fill(px, iy + 1, px + pw, iy + 5, 0xFFE8C8DC);
                    g.fill(px, iy + 1, px + pw * Math.min(n, pity) / pity, iy + 5, n >= pity ? 0xFFFFC040 : 0xFFB070E0);
                    tip(mx, my, px, iy, pw, 6, List.of(Component.translatable("vadsrijk.vint.pech.balk", n, pity).withStyle(ChatFormatting.LIGHT_PURPLE),
                            Component.translatable("vadsrijk.dungeon.pech.uitleg").withStyle(ChatFormatting.GRAY)));
                    iy += 8;
                }
            }
        } else {
            for (var line : font.split(Component.translatable(h.tekstKey()).withStyle(ChatFormatting.ITALIC), pw)) {
                if (iy > stop) {
                    break;
                }
                g.text(font, line, px, iy, ZACHT, false);
                iy += 9;
            }
        }

        // ---- buttons -----------------------------------------------------------------------------------------------------------------
        int by = top + h() - 24;
        if (heeft && !loopt) {
            knop(g, mx, my, px, by, pw, 18, Component.translatable("vadsrijk.huisdieren.meenemen"), true, () -> {
                CompoundTag a = new CompoundTag();
                a.putString("id", h.id());
                doe("kies", a);
            });
        } else if (loopt) {
            knop(g, mx, my, px, by, pw, 18, Component.translatable("vadsrijk.huisdieren.thuislaten"), true, () -> doe("geen"));
        }
        if (geenMee) {   // 1.10.27: full-size letters on its own line (it was x0.75 through the last text line)
            Component c = Component.translatable("vadsrijk.huisdieren.geen_actief");
            g.text(font, font.width(c) <= pw ? c.getVisualOrderText() : font.split(c, pw).get(0), px, by - 11, ZACHT, false);
        }
    }

    /** 1.10.27: the mouse wheel over the panel turns the page of the grid. */
    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0 && binnen((int) mx, (int) my, left, top, w, h)) {
            int oud = pagina;
            pagina = Paginas.klem(pagina + (sy < 0 ? 1 : -1), Huisdieren.alle().size(), PER_PAGINA);
            if (pagina != oud) {
                geluid(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.2f);
            }
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    private int h() {
        return h;
    }

    /** Draws the pet turning slowly, sized to fit the box. */
    private void teken(GuiGraphicsExtractor g, HuisdierEntity e, int x1, int y1, int x2, int y2, float zoom) {
        Minecraft mc = Minecraft.getInstance();
        g.enableScissor(x1, y1, x2, y2);
        float hoog = 0.6f, breed = 0.7f;
        float schaal = Math.min((y2 - y1) * 0.72f / hoog, (x2 - x1) * 0.8f / breed) * zoom;
        float yaw = (System.currentTimeMillis() % 10000L) / 10000f * 360f;
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX(12 * Mth.DEG_TO_RAD);
        pose.mul(camera);
        e.yBodyRot = 180 + yaw;
        e.yBodyRotO = e.yBodyRot;
        e.setYRot(180 + yaw);
        e.yRotO = e.getYRot();
        e.setXRot(0);
        e.yHeadRot = e.getYRot();
        e.yHeadRotO = e.getYRot();
        var state = mc.getEntityRenderDispatcher().extractEntity(e, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        // 1.10.24: the model is a picture-in-picture in REAL screen pixels (a scaled screen's pose does not reach it)
        float ms = menuSchaal;
        g.entity(state, schaal * ms, new Vector3f(0, hoog * 0.5f + 2f / schaal, 0), pose, camera, Math.round(x1 * ms), Math.round(y1 * ms), Math.round(x2 * ms), Math.round(y2 * ms));
        g.disableScissor();
    }
}
