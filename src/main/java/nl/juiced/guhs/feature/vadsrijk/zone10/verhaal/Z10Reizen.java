package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 10: travelling to Onderdak ("holle_berg" on the travel map; z10-contract, the verhaal slice owns it after). The only condition: you
 * walked in once, through the gate mouth, to Onderdak (flag {@link Z10Ids#VLAG_ONDERDAK}: the verhaal slice sets it). No quest, no level.
 * The action {@link Z10Ids#ACTIE_REIS} is the verhaal slice's ({@code zone10_reis[:onderdak|uitmond|kattenluik]}).
 */
public final class Z10Reizen {
    /** The captains whose travel list gets the mountain (shown once the player may know it: QuestMotor.reisDoelen). */
    static final List<String> KAPITEINS = List.of("kapitein", "luchtschipper", "z2_kapitein", "z3_kapitein", "z5_havenmeester", "z6_zandloper");

    private Z10Reizen() {
    }

    /** Does this player know the mountain (been in Onderdak, or a quest of it taken)? Never while the server keeps it closed. */
    public static boolean magZien(ServerPlayer p) {
        return !ZonePoort.serverDicht(p, Z10Ids.ZONE)
                && (Questlog.vlag(p, Z10Ids.VLAG_ONDERDAK) || Z10Ids.QUESTS.stream().anyMatch(q -> Questlog.statusLees(p, q) != 0));
    }

    /** Null when he may travel there, else the lang key of why not (QuestMotor.reisSlot "holle_berg"). */
    @Nullable
    public static String slot(ServerPlayer p) {
        return Questlog.vlag(p, Z10Ids.VLAG_ONDERDAK) ? null : "vadsrijk.npc.reis.slot." + Z10Ids.REISPLEK;
    }

    static void registreer() {
        for (String kapitein : KAPITEINS) {
            List<String> l = new ArrayList<>(QuestMotor.REIZEN.getOrDefault(kapitein, List.of()));
            if (!l.isEmpty() && !l.contains(Z10Ids.REISPLEK)) {
                l.add(Z10Ids.REISPLEK);
                QuestMotor.REIZEN.put(kapitein, List.copyOf(l));
            }
        }
    }
}
