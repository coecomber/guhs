package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Who sees which of the zone-8 people (per player; the world is shared, the story is not). An NPC that is not in here is seen by
 * everyone. The entity classes ask it in {@code broadcastToPlayer}, the click and the markers ask it on the server.
 */
public final class Z8Zicht {
    private static final Map<String, Predicate<ServerPlayer>> REGELS = Map.ofEntries(
            Map.entry("z8_trompetje_poort", p -> !Questlog.klaar(p, Z8Ids.HQ01)),
            Map.entry("z8_brie", p -> !Questlog.vlag(p, Z8Ids.VLAG_ONTHULD)),
            Map.entry("z8_brie_na", p -> Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM)),
            Map.entry("z8_streng", p -> !Questlog.vlag(p, Z8Ids.VLAG_ONTHULD)),
            Map.entry("z8_streng_na", p -> Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM)),
            // the two Das knights that come to the field for hq03 (their own spots stay at the burcht: the Babbel chain)
            Map.entry("z8_keurig_veld", p -> veld(p)), Map.entry("z8_recht_veld", p -> veld(p)),
            // Nummer Elf: behind the burcht, also after the reveal while you are still bringing him soup; else with the fourth team
            Map.entry("z8_elf", p -> !Questlog.vlag(p, Z8Ids.VLAG_ONTHULD) || Questlog.actief(p, Z8Haken.S08)),
            Map.entry("z8_elf_na", p -> Questlog.vlag(p, Z8Ids.VLAG_ONTHULD) && !Questlog.actief(p, Z8Haken.S08)),
            Map.entry("z8_knecht_1", p -> Questlog.actief(p, Z8Haken.S08)), Map.entry("z8_knecht_2", p -> Questlog.actief(p, Z8Haken.S08)),
            Map.entry("z8_knecht_3", p -> Questlog.actief(p, Z8Haken.S08)),
            Map.entry("z8_gloei", p -> Questlog.klaar(p, "z8_s03_heimwee")),
            Map.entry("z8_harnas", p -> Questlog.vlag(p, Z8Ids.VLAG_KLAAR)),
            Map.entry("z8_graafgraaf_na", Z8Zicht::molBoven));

    private Z8Zicht() {
    }

    private static boolean veld(ServerPlayer p) {
        return Questlog.klaar(p, Z8Ids.HQ01) && !Questlog.vlag(p, Z8Ids.VLAG_ONTHULD);
    }

    /** The moles are up at the lists: the scene was seen. */
    static boolean molBoven(ServerPlayer p) {
        if (Questlog.vlag(p, Z8Ids.VLAG_MOL_BOVEN)) {
            return true;
        }
        var q = nl.juiced.guhs.feature.vadsrijk.npc.Quests.van(Z8Haken.MOL3);
        return q != null && Questlog.actief(p, q.id()) && Questlog.doelKlaar(p, q, 2);
    }

    public static boolean ziet(ServerPlayer p, String npc) {
        Predicate<ServerPlayer> r = REGELS.get(npc);
        return r == null || r.test(p);
    }

    /** (tests) The NPCs that are not for everyone. */
    static java.util.Set<String> ids() {
        return REGELS.keySet();
    }
}
