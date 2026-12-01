package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;

/**
 * Zone 9: travelling to De Boekenlegger ("opengeslagen_boek" on the travel map). The only condition: you have been there once, on foot
 * (flag {@link Z9Ids#VLAG_BOEKENLEGGER}; slice verhaal sets it and registers the action {@link Z9Ids#ACTIE_REIS}). No quest, no level.
 * Doornguhsje is never a travel spot. (z9-contract: the rules are here, the trip itself is the slice's.)
 */
public final class Z9Reizen {
    private Z9Reizen() {
    }

    /** Does this player know the book (been there, or a quest of it taken)? */
    public static boolean magZien(ServerPlayer p) {
        return Questlog.vlag(p, Z9Ids.VLAG_BOEKENLEGGER) || Z9Ids.QUESTS.stream().anyMatch(q -> Questlog.statusLees(p, q) != 0);
    }

    /** Null when he may travel there, else the lang key of why not (QuestMotor.reisSlot "opengeslagen_boek"). */
    @Nullable
    public static String slot(ServerPlayer p) {
        return Questlog.vlag(p, Z9Ids.VLAG_BOEKENLEGGER) ? null : "vadsrijk.npc.reis.slot.opengeslagen_boek";
    }
}
