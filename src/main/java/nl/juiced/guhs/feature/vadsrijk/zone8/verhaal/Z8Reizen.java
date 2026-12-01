package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Zone 8: travelling to De Driesprong ("ridderrijk" on the travel map and with the Karavaanhof's wagon). The only condition: you have
 * been there once, on foot (flag {@link Z8Ids#VLAG_DRIESPRONG}; slice verhaal sets it and registers the action {@link Z8Ids#ACTIE_REIS}).
 * No quest, no level. (z8-contract: the rules are here, the trip itself is the slice's.)
 */
public final class Z8Reizen {
    private Z8Reizen() {
    }

    /** Does this player know the Ridderrijk (been there, or its story started)? */
    public static boolean magZien(ServerPlayer p) {
        return Questlog.vlag(p, Z8Ids.VLAG_DRIESPRONG) || Questlog.status(p, Z8Ids.HQ01) != 0;
    }

    /** Null when he may travel there, else the lang key of why not (QuestMotor.reisSlot "ridderrijk"). */
    @Nullable
    public static String slot(ServerPlayer p) {
        return Questlog.vlag(p, Z8Ids.VLAG_DRIESPRONG) ? null : "vadsrijk.npc.reis.slot.ridderrijk";
    }
}
