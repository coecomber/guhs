package nl.juiced.guhs.feature.vadsrijk.economie.client;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoPayloads;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort.PluimKleur;
import nl.juiced.guhs.feature.vadsrijk.economie.Stal;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;

/**
 * G-MOUNTS: the mount screen ("Rijdieren"; at the stalmeester "Stal" with buy buttons). Left: every mount (yours in colour, the
 * others greyed with a "?"); right: a turning preview of the selected mount (a dark silhouette when it isn't yours), the Pluimguh's
 * colour swatches, its level/xp/speed/jump or where to get it, and the buttons (ride this one / buy).
 */
public class RijdierScherm extends EcoScherm {
    private static final int RIJ = 20;   // (T-RIJDIER: 24 -> 20, room for 8+ mounts)
    /** Round 3: the list is paged ("Pagina x van y", menu.Paginas like the Huisdieren tab): this many mounts per page, row height 19. */
    public static final int PER_PAGINA = 9, RIJ_PAGINA = 19;
    private int pagina = -1;
    private final Map<RijdierSoort, RijdierEntity> voorbeelden = new EnumMap<>(RijdierSoort.class);
    private int gekozen = -1;
    @Nullable
    private PluimKleur kleurKeuze;
    /** T-RIJDIER: the dress-up panel (Aankleden) instead of the info column, and the look picked in it (try-on in the preview). */
    private final nl.juiced.guhs.feature.vadsrijk.rijdier.client.AankleedPaneel paneel = new nl.juiced.guhs.feature.vadsrijk.rijdier.client.AankleedPaneel();

    public RijdierScherm(CompoundTag data, List<ItemStack> items) {
        super(EcoPayloads.STAL, Component.translatable(data.getBooleanOr("stal", false) ? "vadsrijk.economie.stal.titel" : "vadsrijk.economie.rijdieren.titel"),
                data, items, 410, 256);   // (T-RIJDIER: wider/taller for the Aankleden panel; 1.10.27: 380 -> 410, the stat lines touched the edge)
    }

    /** (fix round 3) The collection tabs (Rijdieren | Huisdieren | ...) replace the old "Huisdieren" button; not at the stal. */
    @Override
    protected String collectieTab() {
        return data.getBooleanOr("stal", false) ? null : RijdierClient.TAB;
    }

    private ListTag lijst() {
        return data.getListOrEmpty("rijdieren");
    }

    private CompoundTag rij(int i) {
        return lijst().getCompoundOrEmpty(i);
    }

    @Override
    protected void init() {
        super.init();
        if (gekozen < 0) {
            gekozen = 0;
            for (int i = 0; i < lijst().size(); i++) {
                if (rij(i).getBooleanOr("actief", false)) {
                    gekozen = i;
                }
            }
        }
    }

    @Nullable
    private RijdierEntity voorbeeld(RijdierSoort s) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        return voorbeelden.computeIfAbsent(s, x -> {
            RijdierEntity e = EcoSpul.type(x).create(mc.level, EntitySpawnReason.LOAD);
            if (e != null) {
                e.voorbeeld = true;
            }
            return e;
        });
    }

    private PluimKleur toonKleur(CompoundTag t) {
        return kleurKeuze != null ? kleurKeuze : PluimKleur.van(t.getStringOr("kleur", "roze"));
    }

    private static boolean heeftKleur(CompoundTag t, PluimKleur k) {
        ListTag kl = t.getListOrEmpty("kleuren");
        for (int i = 0; i < kl.size(); i++) {
            CompoundTag c = kl.getCompoundOrEmpty(i);
            if (c.getStringOr("id", "").equals(k.id())) {
                return c.getBooleanOr("heeft", false);
            }
        }
        return false;
    }

    @Override
    protected void inhoud(GuiGraphicsExtractor g, int mx, int my, float pt) {
        ListTag l = lijst();
        // ---- the list ------------------------------------------------------------------------------------------------------
        // round 3: paged, "Vorige | Pagina x van y | Volgende" above it (the rows no longer shrink with every new mount)
        int rh = RIJ_PAGINA, lijstTop = top + 38;
        int paginas = nl.juiced.guhs.feature.vadsrijk.menu.Paginas.aantal(l.size(), PER_PAGINA);
        if (pagina < 0) {
            pagina = nl.juiced.guhs.feature.vadsrijk.menu.Paginas.van(gekozen, PER_PAGINA);
        }
        pagina = nl.juiced.guhs.feature.vadsrijk.menu.Paginas.klem(pagina, l.size(), PER_PAGINA);
        {
            int kx = left + 8, ky = top + 21, kw = 122;
            Component vorige = Component.literal("<"), volgende = Component.literal(">");
            knop(g, mx, my, kx, ky, 16, 14, vorige, pagina > 0, () -> pagina--);
            knop(g, mx, my, kx + kw - 16, ky, 16, 14, volgende, pagina < paginas - 1, () -> pagina++);
            g.centeredText(font, Component.translatable("vadsrijk.menu.pagina", pagina + 1, paginas), kx + kw / 2, ky + 3, TEKST);
        }
        for (int i = nl.juiced.guhs.feature.vadsrijk.menu.Paginas.eerste(pagina, PER_PAGINA),
                eind = nl.juiced.guhs.feature.vadsrijk.menu.Paginas.eind(pagina, l.size(), PER_PAGINA), n = 0; i < eind; i++, n++) {
            CompoundTag t = l.getCompoundOrEmpty(i);
            RijdierSoort s = RijdierSoort.van(t.getStringOr("soort", ""));
            if (s == null) {
                continue;
            }
            boolean heeft = t.getBooleanOr("heeft", false), sel = i == gekozen;
            int x = left + 8, y = lijstTop + n * (rh + 1), bw = 122;
            boolean hover = binnen(mx, my, x, y, bw, rh);
            g.fill(x, y, x + bw, y + rh, sel ? 0xFFFF5FAF : hover ? 0xFFFFB8DC : 0xFFF0B8D8);
            g.fill(x + 1, y + 1, x + bw - 1, y + rh - 1, heeft ? (sel ? 0xFFFFE0F0 : 0xFFFFF4FA) : 0xFFE6DCE4);
            ItemStack icoon = EcoSpul.icoon(s, s.kleuren() ? PluimKleur.van(t.getStringOr("kleur", "roze")) : PluimKleur.ROZE);
            g.item(icoon, x + 4, y + (rh - 16) / 2);
            if (!heeft) {
                g.fill(x + 3, y + 1, x + 21, y + rh - 1, 0xB0E6DCE4);
                g.text(font, "?", x + 10, y + rh / 2 - 4, 0xFF8A5A84, false);
            }
            // 1.10.27: a row lower than two text lines shows the name only (name and level were drawn through each other with 10+
            // mounts; the level is in the info on the right)
            boolean tweeRegels = rh >= 20;
            g.text(font, Component.translatable(s.naamKey()).withStyle(ChatFormatting.BOLD), x + 26, tweeRegels ? y + 1 : y + (rh - 8) / 2, heeft ? TEKST : ZACHT,
                    false);
            if (tweeRegels) {
                Component sub = heeft ? Component.translatable("vadsrijk.economie.stal.level", t.getIntOr("level", 1), RijdierSoort.MAX_LEVEL)
                        : Component.translatable("vadsrijk.economie.rijdieren.nog_niet");
                g.text(font, sub, x + 26, y + rh - 9, heeft ? GOUD : ZACHT, false);
            }
            if (t.getBooleanOr("actief", false)) {
                g.text(font, "★", x + bw - 12, tweeRegels ? y + 2 : y + (rh - 8) / 2, 0xFFFF5FAF, false);
            }
            final int idx = i;
            klikvlak(x, y, bw, rh, () -> {
                gekozen = idx;
                kleurKeuze = null;
                paneel.wis();
            });
        }
        if (gekozen < 0 || gekozen >= l.size()) {
            return;
        }
        CompoundTag t = rij(gekozen);
        RijdierSoort s = RijdierSoort.van(t.getStringOr("soort", ""));
        if (s == null) {
            return;
        }
        boolean heeft = t.getBooleanOr("heeft", false);
        PluimKleur kleur = toonKleur(t);
        boolean eigen = heeft && (!s.kleuren() || heeftKleur(t, kleur));
        boolean stal = data.getBooleanOr("stal", false);

        // ---- the preview ---------------------------------------------------------------------------------------------------
        int px = left + 136, py = top + 24, pw = 130, ph = 118;   // (T-RIJDIER: 112 -> 130 wide)
        g.fill(px, py, px + pw, py + ph, 0xFFF0B8D8);
        g.fill(px + 1, py + 1, px + pw - 1, py + ph - 1, eigen ? 0xFFFFF8FC : 0xFFEDE6EE);
        g.fill(px + 1, py + ph - 22, px + pw - 1, py + ph - 1, eigen ? 0xFFFFE6F3 : 0xFFE2DAE4);   // a little floor
        RijdierEntity e = voorbeeld(s);
        if (e != null) {
            e.silhouet = !eigen;
            e.zetKleur(kleur);
            e.zetUiterlijk(paneel.pasAan(s, t));   // T-RIJDIER: what it wears (+ the look you're trying on)
            teken(g, e, px + 1, py + 1, px + pw - 1, py + ph - 1);
        }
        if (!eigen) {
            g.centeredText(font, Component.literal("?").withStyle(ChatFormatting.BOLD), px + pw / 2, py + 8, 0xFF8A5A84);
        }

        // ---- the colour swatches (Pluimguh) ----------------------------------------------------------------------------------
        int sy = py + ph + 6;
        if (s.kleuren()) {
            int sx = px;
            for (PluimKleur k : PluimKleur.values()) {
                boolean hk = heeftKleur(t, k);
                if (k.verborgen() && !hk) {
                    continue;
                }
                boolean sel = k == kleur;
                g.fill(sx, sy, sx + 12, sy + 12, sel ? 0xFFFF2F8F : 0xFFB890AC);
                g.fill(sx + 1, sy + 1, sx + 11, sy + 11, hk ? k.kleur : (k.kleur & 0x00FFFFFF) | 0x50000000);
                if (!hk) {
                    g.text(font, "?", sx + 3, sy + 2, 0xFF6A4A64, false);
                }
                tip(mx, my, sx, sy, 12, 12, List.of(Component.translatable(k.naamKey()).withStyle(ChatFormatting.BOLD),
                        Component.translatable(hk ? "vadsrijk.economie.rijdieren.van_jou" : "vadsrijk.economie.pluimkleur.bron." + k.id())
                                .withStyle(ChatFormatting.GRAY)));
                klikvlak(sx, sy, 12, 12, () -> kleurKeuze = k);
                sx += 14;   // (T-RIJDIER: 12 px swatches, 9 colours)
                if (sx + 12 > px + pw) {   // U-GROTKERKER: more colours (the cave ones) wrap to a second row
                    sx = px;
                    sy += 14;
                }
            }
        }

        int gy = sy + 18;
        if (stal && s.kleuren()) {   // (the stalmeester's little fourth-wall joke)
            for (var line : font.split(Component.translatable("vadsrijk.economie.stal.grapje").withStyle(ChatFormatting.ITALIC), (int) (pw / 0.75f))) {
                g.pose().pushMatrix();
                g.pose().translate(px, gy);
                g.pose().scale(0.75f, 0.75f);
                g.text(font, line, 0, 0, ZACHT, false);
                g.pose().popMatrix();
                gy += 7;
            }
            gy += 3;
        }
        if (s.kleuren()) {
            verborgenPech(g, mx, my, t, px, gy, pw);   // 1.10.3: the hidden rare colours you're already trying for
        }

        // ---- info -----------------------------------------------------------------------------------------------------------
        int ix = px + pw + 8, iw = left + w - 8 - ix, iy = py;
        // T-RIJDIER: the Info | Aankleden switch, and the dress-up panel
        if (heeft && nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.heeftVarianten(s)) {
            int hw = Math.max(26, iw - 2 - font.width(Component.translatable("vadsrijk.rijdier.tab.aankleden")) - 8);   // (Info narrower: "Aankleden" fits)
            boolean ak = paneel.open;
            knop(g, mx, my, ix, iy - 2, hw, 12, Component.translatable("vadsrijk.rijdier.tab.info"), ak, () -> paneel.open = false);
            knop(g, mx, my, ix + hw + 2, iy - 2, iw - hw - 2, 12, Component.translatable("vadsrijk.rijdier.tab.aankleden"), !ak, () -> paneel.open = true);
            iy += 13;
            if (ak) {
                paneel.teken(this, g, mx, my, s, t, data, ix, iy, iw, top + h - 16);
                return;
            }
        } else {
            paneel.open = false;
        }
        Component naam = Component.translatable(s.naamKey());
        if (s.kleuren()) {
            naam = Component.translatable("vadsrijk.economie.rijdieren.naam_kleur", naam, Component.translatable(kleur.naamKey()));
        }
        for (var line : font.split(naam.copy().withStyle(ChatFormatting.BOLD), iw)) {
            g.text(font, line, ix, iy, eigen ? TEKST : ZACHT, false);
            iy += 10;
        }
        iy += 2;
        for (var line : font.split(Component.translatable("vadsrijk.economie.rijdier.eigen." + s.id()), iw)) {
            g.text(font, line, ix, iy, ZACHT, false);
            iy += 9;
        }
        iy += 4;
        int level = t.getIntOr("level", 1);
        if (heeft) {
            g.text(font, Component.translatable("vadsrijk.economie.stal.level", level, RijdierSoort.MAX_LEVEL), ix, iy, GOUD, false);
            iy += 11;
            long xp = t.getLongOr("xp", 0), nodig = t.getLongOr("nodig", 0);
            g.fill(ix, iy, ix + iw, iy + 5, 0xFFE8C8DC);
            if (nodig > 0) {
                g.fill(ix, iy, ix + (int) (iw * Math.min(1.0, xp / (double) nodig)), iy + 5, 0xFFFF5FAF);
                iy += 7;
                g.text(font, xp + " / " + nodig + " xp", ix, iy, ZACHT, false);
            } else {
                g.fill(ix, iy, ix + iw, iy + 5, 0xFFFFC040);
                iy += 7;
                g.text(font, Component.translatable("vadsrijk.economie.stal.max"), ix, iy, GOUD, false);
            }
            iy += 12;
        }
        double sn = t.getDoubleOr("snelheid", 0), sp = t.getDoubleOr("sprong", 0);
        balkje(g, ix, iy, iw, Component.translatable("vadsrijk.economie.stal.snelheid", Math.round(sn / 0.1 * 100)), sn / 0.45);
        iy += 16;
        if (t.getBooleanOr("getraind", false)) {   // round 3: the Pluimguh training
            g.text(font, Component.translatable("vadsrijk.rijdier.pluimtraining.scherm"), ix, iy - 3, GOUD, false);
            iy += 9;
        }
        balkje(g, ix, iy, iw, Component.translatable("vadsrijk.economie.stal.sprong", String.format(Locale.ROOT, "%.1f", RijdierSoort.springHoogte(sp))),
                sp / 1.05);
        iy += 18;
        iy = nl.juiced.guhs.feature.vadsrijk.tapijt.client.TapijtClient.statRegels(g, font, s, ix, iy, iw);   // U-TAPIJT: hover + glide
        int stop = top + h - 40;   // (above the buttons; the Gouden Veren trade moves it up)
        if (!eigen) {
            String bron = s.kleuren() ? "vadsrijk.economie.pluimkleur.bron." + kleur.id() : "vadsrijk.economie.stal.nog_niet." + s.id();
            for (var line : font.split(Component.translatable(bron), iw)) {
                g.text(font, line, ix, iy, 0xFF9A3A7A, false);
                iy += 9;
            }
            // T-RIJDIER: progress toward a secret/achievement source, and the Gouden Veren trade
            CompoundTag sb = s.kleuren() ? t.getCompoundOrEmpty("kleurBron").getCompoundOrEmpty(kleur.id()) : t.getCompoundOrEmpty("soortBron");
            if (sb.getIntOr("nodig", 0) > 0) {
                g.text(font, Component.translatable("vadsrijk.rijdier.voortgang", sb.getIntOr("heb", 0), sb.getIntOr("nodig", 0)), ix, iy, GOUD, false);
                iy += 10;
            }
            if (sb.getStringOr("bron", "").equals("veren") && (heeft || !s.kleuren())) {
                long n = sb.getLongOr("waarde", 0);
                int veren = data.getIntOr("veren", 0);
                stop = top + h - 62;
                g.text(font, Component.translatable("vadsrijk.rijdier.veren", veren), ix, top + h - 58, GOUD, false);
                knop(g, mx, my, ix, top + h - 48, iw, 14, Component.translatable("vadsrijk.rijdier.ruil_knop", n), veren >= n, () -> {
                    CompoundTag a = new CompoundTag();
                    a.putString("soort", s.id());
                    a.putString("as", s.kleuren() ? "pluimkleur" : "soort");
                    a.putString("id", kleur.id());
                    doe("ruil", a);
                });
            }
        }

        // 1.10.3 "pech zichtbaar": the drop chance + pity of every source of this mount (or the selected colour) you don't own yet
        pechRegels(g, mx, my, t, kleur, ix, iy + 2, iw, stop);

        // ---- buttons --------------------------------------------------------------------------------------------------------
        int by = top + h - 34;
        if (eigen) {
            boolean isActief = t.getBooleanOr("actief", false) && (!s.kleuren() || kleur.id().equals(t.getStringOr("kleur", "")));
            if (isActief) {
                g.centeredText(font, Component.translatable("vadsrijk.economie.stal.gekozen_label").withStyle(ChatFormatting.BOLD), ix + iw / 2, by + 5, GROEN);
            } else {
                knop(g, mx, my, ix, by, iw, 18, Component.translatable("vadsrijk.economie.rijdieren.kies"), true, () -> {
                    CompoundTag a = new CompoundTag();
                    a.putString("soort", s.id());
                    a.putString("kleur", kleur.id());
                    doe("kies", a);
                });
            }
        } else if (stal) {
            long prijs = s.kleuren() ? kleur.prijs : t.getLongOr("prijs", 0);
            if (prijs > 0) {
                boolean kan = data.getLongOr("munten", 0) >= prijs;
                knop(g, mx, my, ix, by, iw, 18, Component.translatable("vadsrijk.economie.stal.koop", Spelers.munten(prijs)), kan, () -> {
                    CompoundTag a = new CompoundTag();
                    a.putString("soort", s.id());
                    a.putString("kleur", kleur.id());
                    doe("koop", a);
                });
            }
        }
        if (stal) {
            boolean fluitje = data.getBooleanOr("fluitje", false);
            knop(g, mx, my, left + 8, by, 122, 18, Component.translatable("vadsrijk.economie.stal.koop_fluitje", Stal.FLUITJE_PRIJS), !fluitje,
                    () -> doe("fluitje"));
        } else {
            String toets = RijdierClient.RIJDEN.getTranslatedKeyMessage().getString();
            for (var line : font.split(Component.translatable("vadsrijk.economie.rijdieren.uitleg", toets), 124)) {
                g.text(font, line, left + 8, by, ZACHT, false);
                by += 9;
            }
        }
    }

    // ---- 1.10.3 "pech zichtbaar" ----------------------------------------------------------------------------------------------------

    private static final int PECH_PAARS = 0xFF7A4AB0;

    /** "Kans: 10 % per kill · zeker na nog n keer" (or "zeker bij de volgende kill!"), for one {@code pech} entry of the row. */
    static Component kansTekst(CompoundTag c) {
        Component per = Component.translatable("vadsrijk.vint.pech.per." + c.getStringOr("per", "kill"));
        int nog = Math.max(0, c.getIntOr("pity", 15) - c.getIntOr("pech", 0));
        return nog == 0 ? Component.translatable("vadsrijk.vint.pech.zeker", c.getIntOr("kans", 10), per, per)
                : Component.translatable("vadsrijk.vint.pech.kans", c.getIntOr("kans", 10), per, nog);
    }

    static Component waarTekst(CompoundTag c) {
        String arg = c.getStringOr("waarArg", "");
        Component waar = arg.isEmpty() ? Component.translatable(c.getStringOr("waar", ""))
                : Component.translatable(c.getStringOr("waar", ""), Component.translatable(arg));
        return Component.translatable("vadsrijk.vint.pech.valt_bij", waar);
    }

    /** The info column: chance, a pity bar (n/15) and where it drops. Entries for the mount itself, or for the selected colour. */
    private int pechRegels(GuiGraphicsExtractor g, int mx, int my, CompoundTag t, PluimKleur kleur, int x, int y, int bw, int stop) {
        ListTag l = t.getListOrEmpty("pech");
        for (int i = 0; i < l.size(); i++) {
            CompoundTag c = l.getCompoundOrEmpty(i);
            String k = c.getStringOr("kleur", "");
            if (!k.isEmpty() && !k.equals(kleur.id())) {
                continue;
            }
            if (y + 20 > stop) {
                break;
            }
            if (!c.getBooleanOr("mag", true)) {
                for (var line : font.split(Component.translatable("vadsrijk.vint.pech.mag_niet", c.getIntOr("kans", 10)), bw)) {
                    if (y + 9 > stop) {
                        break;
                    }
                    g.text(font, line, x, y, ZACHT, false);
                    y += 9;
                }
                y += 2;
                continue;
            }
            for (var line : font.split(kansTekst(c), bw)) {
                if (y + 9 > stop) {
                    break;
                }
                g.text(font, line, x, y, PECH_PAARS, false);
                y += 9;
            }
            // the pity bar: one notch per miss in a row, gold when the next one is sure
            int pech = c.getIntOr("pech", 0), pity = Math.max(1, c.getIntOr("pity", 15));
            g.fill(x, y + 1, x + bw, y + 5, 0xFFE8C8DC);
            g.fill(x, y + 1, x + bw * Math.min(pech, pity) / pity, y + 5, pech >= pity ? 0xFFFFC040 : 0xFFB070E0);
            tip(mx, my, x, y, bw, 6, List.of(Component.translatable("vadsrijk.vint.pech.balk", pech, pity).withStyle(ChatFormatting.LIGHT_PURPLE),
                    Component.translatable("vadsrijk.dungeon.pech.uitleg").withStyle(ChatFormatting.GRAY)));
            y += 8;
            for (var line : font.split(waarTekst(c), bw)) {
                if (y + 9 > stop) {
                    break;
                }
                g.text(font, line, x, y, ZACHT, false);
                y += 9;
            }
            y += 3;
        }
        return y;
    }

    /** Under the swatches: the hidden colours (cave colours, gold) you have tried for at least once, small, with a tooltip. */
    private void verborgenPech(GuiGraphicsExtractor g, int mx, int my, CompoundTag t, int x, int y, int bw) {
        ListTag l = t.getListOrEmpty("pech");
        boolean kop = false;
        int stop = top + h - 10;
        for (int i = 0; i < l.size(); i++) {
            CompoundTag c = l.getCompoundOrEmpty(i);
            String id = c.getStringOr("kleur", "");
            PluimKleur k = id.isEmpty() ? null : PluimKleur.vanOfNull(id);
            if (k == null || !k.verborgen() || c.getIntOr("pech", 0) <= 0 || y + 8 > stop) {
                continue;
            }
            if (!kop) {
                klein(g, Component.translatable("vadsrijk.vint.pech.verborgen").withStyle(ChatFormatting.BOLD), x, y, PECH_PAARS);
                y += 8;
                kop = true;
            }
            int nog = Math.max(0, c.getIntOr("pity", 15) - c.getIntOr("pech", 0));
            Component naam = Component.translatable(k.naamKey());
            Component r = nog == 0 ? Component.translatable("vadsrijk.vint.pech.kort.zeker", naam)
                    : Component.translatable("vadsrijk.vint.pech.kort", naam, c.getIntOr("pech", 0), c.getIntOr("pity", 15), nog);
            g.fill(x, y + 1, x + 5, y + 6, k.kleur);
            klein(g, r, x + 7, y, nog == 0 ? GOUD : ZACHT);
            tip(mx, my, x, y, bw, 7, List.of(Component.translatable(k.naamKey()).withStyle(ChatFormatting.BOLD),
                    kansTekst(c).copy().withStyle(ChatFormatting.LIGHT_PURPLE), waarTekst(c).copy().withStyle(ChatFormatting.GRAY)));
            y += 8;
        }
    }

    private void klein(GuiGraphicsExtractor g, Component c, int x, int y, int kleur) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(0.75f, 0.75f);
        g.text(font, c, 0, 0, kleur, false);
        g.pose().popMatrix();
    }

    // ---- T-RIJDIER: the dress-up panel draws through these -------------------------------------------------------------------------

    public void paneelKnop(GuiGraphicsExtractor g, int mx, int my, int x, int y, int bw, int bh, Component label, boolean actief, Runnable actie) {
        knop(g, mx, my, x, y, bw, bh, label, actief, actie);
    }

    public void paneelKlik(int x, int y, int bw, int bh, Runnable actie) {
        klikvlak(x, y, bw, bh, actie);
    }

    public void paneelTip(int mx, int my, int x, int y, int bw, int bh, List<Component> tekst) {
        tip(mx, my, x, y, bw, bh, tekst);
    }

    public void paneelDoe(String actie, CompoundTag a) {
        doe(actie, a);
    }

    public net.minecraft.client.gui.Font paneelFont() {
        return font;
    }

    private void balkje(GuiGraphicsExtractor g, int x, int y, int bw, Component label, double frac) {
        g.text(font, label, x, y, TEKST, false);
        g.fill(x, y + 10, x + bw, y + 13, 0xFFE8C8DC);
        g.fill(x, y + 10, x + (int) (bw * Mth.clamp(frac, 0.05, 1.0)), y + 13, 0xFFFF7FC0);
    }

    /** Draws the mount turning slowly, sized to fit the box. */
    private void teken(GuiGraphicsExtractor g, RijdierEntity e, int x1, int y1, int x2, int y2) {
        Minecraft mc = Minecraft.getInstance();
        g.enableScissor(x1, y1, x2, y2);
        float hoog = e.soort() == RijdierSoort.FORMULIERENVLIEGER ? 6.6f   // z11-rijden VERZOEK (integrator ok): the kite is 6.3 high above its small hitbox
                : Math.max(1.2f, e.getBbHeight() * 1.2f), breed = e.soort() == RijdierSoort.VOORLEESBOEK || e.soort() == RijdierSoort.GLIMRUPS ? 3.3f : 2.0f;   // z9-rijden VERZOEK: the book is wide (zone10-rijden VERZOEK: the Glimrups is long)
        float schaal = Math.min((y2 - y1) * 0.62f / hoog, (x2 - x1) * 0.72f / breed);
        float yaw = (System.currentTimeMillis() % 12000L) / 12000f * 360f;
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX(14 * Mth.DEG_TO_RAD);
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
        g.entity(state, schaal * ms, new Vector3f(0, hoog * 0.5f + 4f / schaal, 0), pose, camera, Math.round(x1 * ms), Math.round(y1 * ms), Math.round(x2 * ms), Math.round(y2 * ms));
        g.disableScissor();
    }

    /** Round 3: the mouse wheel over the list turns its page. */
    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0 && binnen((int) mx, (int) my, left, top, 136, h)) {
            int oud = pagina;
            pagina = nl.juiced.guhs.feature.vadsrijk.menu.Paginas.klem(pagina + (sy < 0 ? 1 : -1), lijst().size(), PER_PAGINA);
            if (pagina != oud) {
                geluid(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.2f);
            }
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
