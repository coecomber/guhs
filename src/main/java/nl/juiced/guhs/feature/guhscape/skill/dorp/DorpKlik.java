package nl.juiced.guhs.feature.guhscape.skill.dorp;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * The server side of the skills-dorp menu lines. They arrive as kern clicks whose action starts with {@code "dorp:"} (one line in
 * GsKlikken): {@code dorp:<plek id>:<option>[:<inventory slot>]}, {@code dorp:mika:<option>} / {@code dorp:guh:<option>} with the
 * entity, and {@code dorp:water:gebruik:<slot>} (an item used on any water block, the clicked block in {@code pos}).
 */
public final class DorpKlik {
    private DorpKlik() {
    }

    public static void klik(ServerPlayer p, String actie, @Nullable Entity e, BlockPos pos) {
        String[] d = actie.split(":");
        if (d.length < 3 || !(p.level() instanceof ServerLevel level)) {
            return;
        }
        String wie = d[1], optie = d[2];
        int vak = d.length > 3 ? parse(d[3]) : -1;
        if ("mika".equals(wie)) {
            if (e instanceof DorpMika m) {
                if ("zakkenrollen".equals(optie)) {
                    GsTick.vervang(p, new Dieverij.Zakkenrol(m));
                } else {
                    GsBericht.stuur(p, "gui.guhs.guhscape.dorp.onderzoek.mika." + m.soort().id);
                }
            }
            return;
        }
        if ("guh".equals(wie)) {
            if (e instanceof DorpKraamGuh g) {
                if ("praten".equals(optie)) {
                    Component naam = g.getCustomName() != null ? g.getCustomName().copy().withStyle(ChatFormatting.YELLOW) : Component.empty();
                    GsBericht.stuur(p, naam.copy().append(Component.literal(": ").withStyle(ChatFormatting.YELLOW))
                            .append(Component.translatable("gui.guhs.guhscape.dorp.eigenaar.zin" + (1 + p.getRandom().nextInt(3))).withStyle(ChatFormatting.WHITE)));
                } else {
                    GsBericht.stuur(p, "gui.guhs.guhscape.dorp.onderzoek.eigenaar");
                }
            }
            return;
        }
        if ("water".equals(wie)) {
            if (level.getFluidState(pos).isEmpty()) {
                return;
            }
            gebruikOpWater(p, vak, pos);
            return;
        }
        DorpPlekken.Plek pl = DorpPlekken.van(wie);
        if (pl == null) {
            return;
        }
        if ("onderzoek".equals(optie)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.onderzoek." + pl.type);
            return;
        }
        if ("gebruik".equals(optie)) {
            gebruik(p, pl, vak);
            return;
        }
        GsActie a = actie(p, pl, optie);
        if (a != null) {
            GsTick.vervang(p, a);
        }
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException x) {
            return -1;
        }
    }

    /** The action of a menu option on a plek (null: nothing to do). */
    @Nullable
    static GsActie actie(ServerPlayer p, DorpPlekken.Plek pl, String optie) {
        switch (pl.soort) {
            case MOESTUIN, BLOEM, KRUID -> {
                Landbouw.bij(p);
                Landbouw.Klus k;
                try {
                    k = Landbouw.Klus.valueOf(optie.toUpperCase());
                } catch (IllegalArgumentException x) {
                    return null;
                }
                return Landbouw.actie(pl, k, null);
            }
            case COMPOSTBAK -> {
                return switch (optie) {
                    case "vullen" -> new DorpActies.BijPlek(pl, 1, true, x -> Landbouw.vulStap(x, pl));
                    case "leeghalen" -> new DorpActies.BijPlek(pl, 1, true, x -> Landbouw.leegStap(x, pl));
                    default -> new DorpActies.BijPlek(pl, 0, false, x -> {
                        Landbouw.bekijkBak(x, pl);
                        return false;
                    });
                };
            }
            case GEREEDSCHAP -> {
                return new DorpActies.BijPlek(pl, 1, false, x -> {
                    Landbouw.gereedschap(x);
                    return false;
                });
            }
            case KRUIDENTAFEL -> {
                return new DorpActies.BijPlek(pl, 1, false, x -> Kruidenkunde.tafel(x, optie));
            }
            case WATERBAK -> {
                return new Kruidenkunde.Vul(pl.anker.offset(2, 0, 0));
            }
            case KIKKERDRIL -> {
                return new DorpActies.BijPlek(pl, 2, false, x -> Kruidenkunde.kikker(x, pl));
            }
            case BRANDNETEL -> {
                return new DorpActies.BijPlek(pl, 2, false, x -> Kruidenkunde.netel(x, pl));
            }
            case KRAAM -> {
                return new DorpActies.BijPlek(pl, Dieverij.STEEL_TICKS, false, x -> Dieverij.steel(x, pl));
            }
            case KIST -> {
                return new DorpActies.BijPlek(pl, Dieverij.KIST_TICKS, false, x -> Dieverij.peuter(x, pl));
            }
            case OBSTAKEL -> {
                Behendigheid.Obstakel o = Behendigheid.van(pl.type);
                return o == null ? null : new Behendigheid.Over(pl, o);
            }
        }
        return null;
    }

    /** "Gebruik X -> plek": the item decides. */
    static void gebruik(ServerPlayer p, DorpPlekken.Plek pl, int vak) {
        ItemStack s = GsInventaris.vak(p, vak);
        if (s.isEmpty()) {
            return;
        }
        GsActie a = null;
        if (pl.soort.isVak()) {
            Landbouw.bij(p);
            Landbouw.Gewas zaad = null;
            for (Landbouw.Gewas g : Landbouw.Gewas.values()) {
                if (DorpItems.is(s, g.zaadId())) {
                    zaad = g;
                }
            }
            if (zaad != null) {
                a = Landbouw.actie(pl, Landbouw.Klus.PLANTEN, zaad);
            } else if (DorpItems.is(s, "gs_compost") || DorpItems.is(s, "gs_supercompost")) {
                a = Landbouw.actie(pl, Landbouw.Klus.BEMESTEN, null);
            } else if (DorpItems.is(s, "gs_gieter")) {
                a = Landbouw.actie(pl, Landbouw.Klus.WATER, null);
            } else if (DorpItems.is(s, "gs_snoeischaar")) {
                a = Landbouw.actie(pl, Landbouw.Klus.SNOEIEN, null);
            } else if (DorpItems.is(s, "gs_hark")) {
                a = Landbouw.actie(pl, Landbouw.Klus.HARKEN, null);
            } else if (DorpItems.is(s, "gs_plantschepje")) {
                a = Landbouw.actie(pl, Landbouw.Klus.PLANTEN, null);
            }
        } else if (pl.soort == DorpPlekken.Soort.COMPOSTBAK) {
            if (Landbouw.composteerbaar(s)) {
                a = new DorpActies.BijPlek(pl, 1, true, x -> Landbouw.vulStap(x, pl));
            } else if (s.is(Landbouw.emmer())) {
                a = new DorpActies.BijPlek(pl, 1, true, x -> Landbouw.leegStap(x, pl));
            }
        } else if (pl.soort == DorpPlekken.Soort.WATERBAK && DorpItems.is(s, "gs_flesje")) {
            a = new Kruidenkunde.Vul(pl.anker.offset(2, 0, 0));
        }
        if (a != null) {
            GsTick.vervang(p, a);
        } else {
            GsBericht.stuur(p, "guhscape.bericht.gebruik_niks");
        }
    }

    static void gebruikOpWater(ServerPlayer p, int vak, BlockPos water) {
        ItemStack s = GsInventaris.vak(p, vak);
        if (DorpItems.is(s, "gs_flesje")) {
            GsTick.vervang(p, new Kruidenkunde.Vul(water));
        } else if (!s.isEmpty()) {
            GsBericht.stuur(p, "guhscape.bericht.gebruik_niks");
        }
    }
}
