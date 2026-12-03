package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;

/**
 * Who sees which of the zone-10 people (per player; the world is shared, the story is not). An NPC that is not in here is seen by
 * everyone. {@link Z10Guh} / {@link Z10Figuur} ask it in {@code broadcastToPlayer}, the click asks it on the server.
 */
public final class Z10Zicht {
    private static final Map<String, Predicate<ServerPlayer>> REGELS = Map.of(
            "zone10_bikkel_rijk", p -> Questlog.vlag(p, Z10Ids.VLAG_HIEL),   // ("he is standing behind you already")
            "zone10_emmentaler", p -> !Questlog.vlag(p, Z10Ids.VLAG_HART),   // (Dieptal, then with a bucket in the cathedral)
            "zone10_emmentaler_na", p -> Questlog.vlag(p, Z10Ids.VLAG_HART),
            "zone10_kiezelbaard", p -> Questlog.vlag(p, Z10Ids.VLAG_KERKER_KLAAR),   // (in the ploughhouse after De Diepe Mijn)
            "zone10_kristalreus", p -> Questlog.klaar(p, "zone10_kk2_kristalreus"),
            "zone10_drukduim", p -> Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM),   // (on the quay after the raid)
            "zone10_drukduim_poort", p -> Questlog.vlag(p, Z10Ids.VLAG_KLAAR),   // (holding the door)
            "zone10_salamandertje", p -> !Questlog.klaar(p, "zone10_gp1_salamander"));

    private Z10Zicht() {
    }

    public static boolean ziet(ServerPlayer p, String npc) {
        Predicate<ServerPlayer> r = REGELS.get(npc);
        return r == null || r.test(p);
    }

    /** The NPCs that are not for everyone. */
    static Set<String> ids() {
        return REGELS.keySet();
    }
}
