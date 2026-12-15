package nl.juiced.guhs.feature.guhscape.skill.bos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * Server side of the clicks of skills-bos. World clicks come in as kern clicks ({@code GsPayloads.Klik}) whose action starts with
 * {@code bos_} (one line in GsKlikken):
 * <ul>
 *   <li>{@code bos_vis:<n>} on a fishing spot entity: method n of that spot;</li>
 *   <li>{@code bos_kook} / {@code bos_kook:<vak>} on a fire/fornuis block: cook the first raw food / the item in that slot;</li>
 *   <li>{@code bos_val} / {@code bos_val_vrij} on a trap block: check (or take back) / let the catch go;</li>
 *   <li>{@code bos_onderzoek} on a spot entity or one of our blocks;</li>
 *   <li>{@code bos_keuze:<n>}: line n of the last question ({@link #vraag}).</li>
 * </ul>
 * Item on item ("Gebruik") comes through {@link GsInventaris#gebruikOpHaak} (chained in {@link GsBos}).
 */
public final class GsBosKlik {
    private static final Map<UUID, List<Runnable>> VRAGEN = new HashMap<>();

    private GsBosKlik() {
    }

    public static void klik(ServerPlayer p, ServerLevel level, String actie, @Nullable Entity e, BlockPos pos) {
        if (!actie.startsWith("bos_")) {
            return;
        }
        String[] d = actie.split(":", 2);
        int arg = d.length > 1 ? parse(d[1]) : -1;
        switch (d[0]) {
            case "bos_vis" -> {
                if (e instanceof GsVisplek v && !v.isRemoved()) {
                    List<GsVissen.Methode> m = v.soort().methodes;
                    GsTick.vervang(p, new GsVissen.VisActie(v, m.get(Math.max(0, Math.min(m.size() - 1, arg)))));
                }
            }
            case "bos_kook" -> {
                if (GsKoken.bron(level.getBlockState(pos)) == null) {
                    return;
                }
                Item rauw = null;
                if (arg >= 0) {
                    ItemStack s = GsInventaris.vak(p, arg);
                    if (s.isEmpty() || GsKoken.Gerecht.van(s.getItem()) == null) {
                        GsBericht.stuur(p, "gui.guhs.guhscape.bos.koken.kan_niet");
                        return;
                    }
                    rauw = s.getItem();
                }
                GsKoken.begin(p, pos, rauw);
            }
            case "bos_val", "bos_val_vrij" -> {
                if (GsBosData.van(level).valOp(pos) != null) {
                    GsTick.vervang(p, new GsJagen.Haal(pos, d[0].equals("bos_val_vrij")));
                }
            }
            case "bos_onderzoek" -> onderzoek(p, level, e, pos);
            case "bos_keuze" -> {
                List<Runnable> l = VRAGEN.remove(p.getUUID());
                if (l != null && arg >= 0 && arg < l.size()) {
                    l.get(arg).run();
                }
            }
            default -> {
            }
        }
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private static void onderzoek(ServerPlayer p, ServerLevel level, @Nullable Entity e, BlockPos pos) {
        if (e instanceof GsVisplek v) {
            GsBericht.stuur(p, "gui.guhs.guhscape.bos.onderzoek.visplek." + v.soort().id);
            return;
        }
        BlockState s = level.getBlockState(pos);
        GsKoken.Bron b = GsKoken.bron(s);
        if (b != null) {
            GsBericht.stuur(p, "gui.guhs.guhscape.bos.onderzoek." + (b == GsKoken.Bron.VUUR ? "vuur" : "fornuis"));
            return;
        }
        GsBosData.Val v = GsBosData.van(level).valOp(pos);
        if (v != null) {
            String wie = v.eigenaar.equals(p.getUUID()) ? "" : "_ander";
            GsBericht.stuur(p, "gui.guhs.guhscape.bos.onderzoek." + v.soort.name().toLowerCase() + (v.vangst != null ? "_vol" : "") + wie);
        }
    }

    /**
     * Asks the player to choose (a small menu at the mouse, the kern's right-click menu): one line per text; a click runs that
     * line's action on the server. A new question replaces the old one.
     */
    public static void vraag(ServerPlayer p, List<Component> teksten, List<Runnable> keuzes) {
        VRAGEN.put(p.getUUID(), List.copyOf(keuzes));
        GsPayloads.stuur(p, new GsBosPayloads.Keuze(List.copyOf(teksten)));
    }

    /** Use item a on item b (slots); true = skills-bos handled it. */
    public static boolean gebruikOp(ServerPlayer p, int vakA, int vakB) {
        Item a = GsInventaris.vak(p, vakA).getItem(), b = GsInventaris.vak(p, vakB).getItem();
        Item doos = GsBosItems.TONDELDOOS.get();
        Item log = a == doos ? b : b == doos ? a : null;
        if (log != null) {
            GsVuurmaken.Blok blok = GsVuurmaken.Blok.van(log);
            if (blok != null) {
                GsTick.vervang(p, new GsVuurmaken.Aansteek(blok, log));
                return true;
            }
            return false;
        }
        return GsPijlmaken.combineer(p, a, b) || GsKoken.combineer(p, a, b);
    }

    static void vergeet(UUID speler) {
        VRAGEN.remove(speler);
    }
}
