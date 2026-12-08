package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;

/**
 * Who sees which of the zone-10 people (per player; the world is shared, the story is not). An NPC that is not in here is seen by
 * everyone. {@link Z10Guh} (and the wezens slice's cast figures, {@link #verbind}) ask it in {@code broadcastToPlayer}, the click asks it on the server.
 */
public final class Z10Zicht {
    private static final Map<String, Predicate<ServerPlayer>> REGELS = Map.of(
            "zone10_bikkel_rijk", p -> Questlog.vlag(p, Z10Ids.VLAG_HIEL) || Questlog.klaar(p, Z10Ids.HOOFD.get(3)),   // ("he is standing behind you already")
            "zone10_emmentaler", p -> !hart(p),   // (Dieptal, then with a bucket in the cathedral)
            "zone10_emmentaler_na", Z10Zicht::hart,
            "zone10_kiezelbaard", p -> Questlog.vlag(p, Z10Ids.VLAG_KERKER_KLAAR),   // (in the ploughhouse after De Diepe Mijn)
            "zone10_kristalreus", p -> Questlog.klaar(p, "zone10_kk2_kristalreus"),
            "zone10_drukduim", p -> Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) || Questlog.klaar(p, Z10Ids.HOOFD.get(7)),   // (on the quay after the raid)
            "zone10_drukduim_poort", p -> Questlog.vlag(p, Z10Ids.VLAG_KLAAR),   // (holding the door)
            "zone10_salamandertje", p -> !Questlog.klaar(p, "zone10_gp1_salamander"),
            // z11-verhaal VERZOEK: Kaarsvet of zone 11 stands in her cellar for who may start the Keizerrijk: one figure, one place
            "zone10_kaarsvet", p -> !nl.juiced.guhs.feature.vadsrijk.zone11.verhaal.Z11Zicht.kaarsvet(p));

    private Z10Zicht() {
    }

    /** The heart is pink again (its flag, or hq06 handed in). */
    static boolean hart(ServerPlayer p) {
        return Questlog.vlag(p, Z10Ids.VLAG_HART) || Questlog.klaar(p, Z10Ids.HOOFD.get(5));
    }

    public static boolean ziet(ServerPlayer p, String npc) {
        Predicate<ServerPlayer> r = REGELS.get(npc);
        return r == null || r.test(p);
    }

    /**
     * Hands {@link #ziet} to the wezens slice's cast figures when that slice is in this tree (its {@code Z10Figuren.ZICHT}, by reflection: nothing
     * here needs that slice; VERZOEK in NOTITIES_Z10_VERHAAL). Their figure replaces our {@link Z10Guh} for the ids of its role table.
     */
    @SuppressWarnings("unchecked")
    static boolean verbind() {
        try {
            java.util.function.BiPredicate<ServerPlayer, String> f = Z10Zicht::ziet;
            Object o = Class.forName("nl.juiced.guhs.feature.vadsrijk.zone10.wezens.figuren.Z10Figuren").getField("ZICHT").get(null);
            return ((java.util.List<java.util.function.BiPredicate<ServerPlayer, String>>) o).add(f);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return false;   // (not there, or not yet: our own plain guhs)
        }
    }

    /** The NPCs that are not for everyone. */
    static Set<String> ids() {
        return REGELS.keySet();
    }
}
