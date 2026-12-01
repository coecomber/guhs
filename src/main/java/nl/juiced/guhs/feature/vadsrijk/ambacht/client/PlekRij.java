package nl.juiced.guhs.feature.vadsrijk.ambacht.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPayloads;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PlekGids;

/**
 * 1.11.6: the texts of one gathering spot row ({@link PlekGids#rij}), shared by the Verkenningsboek and the Plekken tab: the name, the
 * small line under it (craft + level, red when you are too low; the state), the map point and the tooltip.
 */
public final class PlekRij {
    /** The height of a two-line row. */
    public static final int HOOG = 21;
    private static final int ROOD = 0xC0204E, GROEN = 0x1F7A44, AMBER = 0x8A6000, GRIJS = 0x8A7484;
    private static final String T = PlekGids.T;

    private PlekRij() {
    }

    public static boolean dicht(CompoundTag t) {
        return !t.getStringOr("dicht", "").isEmpty();
    }

    /** Is this the row the tracker points at? */
    public static boolean wijst(CompoundTag t) {
        return t.getBooleanOr("wijs", false);
    }

    public static boolean klikbaar(CompoundTag t) {
        return !dicht(t) && t.contains("pos");
    }

    public static Component naam(CompoundTag t) {
        return dicht(t) ? Component.literal("???") : Component.translatable(t.getStringOr("n", ""));
    }

    private static boolean laag(CompoundTag t) {
        return t.getIntOr("jij", 1) < t.getIntOr("lv", 1);
    }

    private static MutableComponent eis(CompoundTag t) {
        Component amb = Component.translatable(t.getStringOr("amb", ""));
        return laag(t) ? Component.translatable(T + "eis.laag", amb, t.getIntOr("lv", 1), t.getIntOr("jij", 1)).withColor(ROOD)
                : Component.translatable(T + "eis", amb, t.getIntOr("lv", 1)).withColor(GRIJS);
    }

    private static String staatKey(CompoundTag t) {
        return switch (t.getIntOr("st", 0)) {
            case PlekGids.KLAAR -> "klaar";
            case PlekGids.GEWEEST -> t.getBooleanOr("korf", false) ? "geweest.korf" : "geweest";
            default -> t.getBooleanOr("korf", false) ? "niet.korf" : "niet";
        };
    }

    private static int staatKleur(CompoundTag t) {
        return switch (t.getIntOr("st", 0)) {
            case PlekGids.KLAAR -> GROEN;
            case PlekGids.GEWEEST -> AMBER;
            default -> GRIJS;
        };
    }

    /** The small line under the name. */
    public static Component onder(CompoundTag t) {
        if (dicht(t)) {
            return Component.translatable(t.getStringOr("soort", "")).append(" · ").append(Component.translatable(T + "dicht." + t.getStringOr("dicht", "")))
                    .withColor(GRIJS);
        }
        return Component.empty().append(eis(t)).append(Component.literal(" · ").withColor(GRIJS))
                .append(Component.translatable(T + "st." + staatKey(t)).withColor(staatKleur(t)));
    }

    /** The short map point ("3890, -2075"), or "▸ arrow" while the tracker points at it; empty = none. */
    public static Component punt(CompoundTag t) {
        if (!klikbaar(t)) {
            return Component.empty();
        }
        BlockPos b = BlockPos.of(t.getLongOr("pos", 0L));
        MutableComponent c = Component.literal(b.getX() + ", " + b.getZ());
        return wijst(t) ? Component.literal("▸ ").append(c).withColor(0xE0489A) : c.withColor(GRIJS);
    }

    public static List<Component> tip(CompoundTag t) {
        List<Component> l = new ArrayList<>();
        l.add(naam(t).copy().withStyle(dicht(t) ? ChatFormatting.GRAY : ChatFormatting.LIGHT_PURPLE));
        l.add(Component.translatable(t.getStringOr("soort", "")).withStyle(ChatFormatting.GRAY));
        if (dicht(t)) {
            l.add(Component.translatable(T + "dicht." + t.getStringOr("dicht", "")).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
            return l;
        }
        l.add(Component.translatable(T + "tip.eis", Component.translatable(t.getStringOr("amb", "")), t.getIntOr("lv", 1), t.getIntOr("jij", 1))
                .withStyle(laag(t) ? ChatFormatting.RED : ChatFormatting.GREEN));
        l.add(Component.translatable(T + "tip." + staatKey(t)).withStyle(t.getIntOr("st", 0) == PlekGids.KLAAR ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        if (klikbaar(t)) {
            BlockPos b = BlockPos.of(t.getLongOr("pos", 0L));
            l.add(Component.translatable(T + "punt", b.getX(), b.getY(), b.getZ()).withStyle(ChatFormatting.GRAY));
            l.add(Component.translatable(T + (wijst(t) ? "klik.uit" : "klik")).withStyle(ChatFormatting.AQUA));
        }
        return l;
    }

    /** The click: the tracker points at this group (again = off); {@code terug}: the screen to refresh ("boek" / "plekken"). */
    public static void klik(CompoundTag t, String terug) {
        CompoundTag a = new CompoundTag();
        a.putString("groep", t.getStringOr("id", ""));
        a.putString("terug", terug);
        ClientPacketDistributor.sendToServer(new AmbachtPayloads.Doe("wijs", a));
    }
}
