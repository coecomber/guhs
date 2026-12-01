package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;

/**
 * Who sees which of the zone-9 people (per player; the world is shared, the story is not). An NPC that is not in here is seen by
 * everyone. {@link Z9Guh} asks it in {@code broadcastToPlayer}, the click asks it on the server; the slice figuren's own figures ask it
 * through {@code Z9Figuren.ZICHT} (set by reflection, {@link #verbind}: nothing here needs that slice).
 */
public final class Z9Zicht {
    private static final Map<String, Predicate<ServerPlayer>> REGELS = Map.of(
            "z9_wolf", p -> Questlog.klaar(p, "z9_bi2_wolf"),   // (his place: the fourth house)
            "z9_nogmeer", p -> !Z9Stand.slot(p, "repel"),   // (the spinning room, then the garden)
            "z9_nogmeer_tuin", p -> Z9Stand.slot(p, "repel"),
            "z9_nogmeer_bezoek", p -> Questlog.actief(p, "z9_la2_markies"));   // (looking at the Markies' riches)

    private Z9Zicht() {
    }

    public static boolean ziet(ServerPlayer p, String npc) {
        Predicate<ServerPlayer> r = REGELS.get(npc);
        return r == null || r.test(p);
    }

    /** The NPCs that are not for everyone. */
    static Set<String> ids() {
        return REGELS.keySet();
    }

    /** Hands {@link #ziet} to the figuren slice's entities when that slice is in this tree. */
    static boolean verbind() {
        try {
            BiPredicate<ServerPlayer, String> f = Z9Zicht::ziet;
            Class.forName("nl.juiced.guhs.feature.vadsrijk.zone9.figuren.Z9Figuren").getField("ZICHT").set(null, f);
            return true;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return false;   // (not there: our own plain guhs)
        }
    }
}
