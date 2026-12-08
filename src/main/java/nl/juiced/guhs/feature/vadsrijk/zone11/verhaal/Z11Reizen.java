package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 11: travelling to Het Keizerrijk ("keizerrijk" on the travel map; z11-contract, the verhaal slice owns it after). The only condition:
 * you were inside once ({@link Z11Ids#VLAG_BINNEN}: hq01, the verhaal slice sets it). No quest, no level. The action {@link Z11Ids#ACTIE_REIS}
 * is the verhaal slice's ({@code zone11_reis[:kaarskelder|lekke_buis|kleurkelder|laatste_tree]}; without it the travel map lands you on the
 * square of Zuchtdorp, Z11WereldPlekken.AANKOMST).
 */
public final class Z11Reizen {
    /** The captains whose travel list gets the Keizerrijk (shown once the player may know it: QuestMotor.reisDoelen). */
    static final List<String> KAPITEINS = List.of("kapitein", "luchtschipper", "z2_kapitein", "z3_kapitein", "z5_havenmeester", "z6_zandloper");

    private Z11Reizen() {
    }

    /** Does this player know the Keizerrijk (been inside, or a quest of it taken)? Never while the server keeps it closed. */
    public static boolean magZien(ServerPlayer p) {
        return !ZonePoort.serverDicht(p, Z11Ids.ZONE)
                && (Questlog.vlag(p, Z11Ids.VLAG_BINNEN) || Z11Ids.QUESTS.stream().anyMatch(q -> Questlog.statusLees(p, q) != 0));
    }

    /** Null when he may travel there, else the lang key of why not (QuestMotor.reisSlot "keizerrijk"). */
    @Nullable
    public static String slot(ServerPlayer p) {
        return Questlog.vlag(p, Z11Ids.VLAG_BINNEN) ? null : "vadsrijk.npc.reis.slot." + Z11Ids.REISPLEK;
    }

    static void registreer() {
        for (String kapitein : KAPITEINS) {
            List<String> l = new ArrayList<>(QuestMotor.REIZEN.getOrDefault(kapitein, List.of()));
            if (!l.isEmpty() && !l.contains(Z11Ids.REISPLEK)) {
                l.add(Z11Ids.REISPLEK);
                QuestMotor.REIZEN.put(kapitein, List.copyOf(l));
            }
        }
    }
}
