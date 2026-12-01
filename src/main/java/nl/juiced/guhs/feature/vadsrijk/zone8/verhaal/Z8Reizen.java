package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Reiskaart;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Zone 8: travelling to De Driesprong ("ridderrijk" on the travel map and with the Karavaanhof's wagon). The only condition: you have
 * been there once, on foot (flag {@link Z8Ids#VLAG_DRIESPRONG}). No quest, no level. Action {@link Z8Ids#ACTIE_REIS}
 * ({@code z8_reis[:driesprong|tapijtrust]}).
 */
public final class Z8Reizen {
    /** The captains whose travel list gets Het Ridderrijk (shown once the player may know it: QuestMotor.reisDoelen). */
    static final List<String> KAPITEINS = List.of("kapitein", "luchtschipper", "z2_kapitein", "z3_kapitein", "z5_havenmeester", "z6_zandloper");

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

    /** The trip itself: the wagon (the Karavaanhof), else De Driesprong. Closed until you walked there. */
    static void reis(ServerPlayer p, String naar) {
        if (slot(p) != null) {
            Z8Verhaal.zeg(p, "reis.dicht", ChatFormatting.GRAY);
            return;
        }
        boolean hof = naar.equals("tapijtrust");
        BlockPos b = hof ? Z8WereldPlekken.plek("z8_nl_tapijtrust") : Z8WereldPlekken.DRIESPRONG;
        Z8Verhaal.zet(p, b, hof ? 90f : 0f);
        Z8Verhaal.zeg(p, "reis.wagen", ChatFormatting.GOLD);
        Z8Verhaal.geluid(p, SoundEvents.HORSE_GALLOP, 0.8f, 0.8f);
        if (!hof) {
            Z8Verhaal.zeg(p, "groet.veld", ChatFormatting.GOLD, net.minecraft.network.chat.Component.translatable(Z8Haken.trompet(p)));
        }
    }

    static void registreer() {
        for (String kapitein : KAPITEINS) {
            List<String> l = new ArrayList<>(QuestMotor.REIZEN.getOrDefault(kapitein, List.of()));
            if (!l.isEmpty() && !l.contains("ridderrijk")) {
                l.add("ridderrijk");
                QuestMotor.REIZEN.put(kapitein, List.copyOf(l));
            }
        }
        Z8VerhaalRegistry.optie("z8_ruiltje", "vadsrijk.npc.optie.vlieg.z8_wagen", p -> true, p -> reis(p, "driesprong"));
        Z8VerhaalRegistry.optie("z8_hinkepoot", "vadsrijk.npc.optie.vlieg.z8_hof", p -> slot(p) == null, p -> reis(p, "tapijtrust"));
        Z8VerhaalRegistry.optie("z8_hinkepoot", "vadsrijk.npc.optie.reiskaart", p -> true, Reiskaart::open);
        Z8VerhaalRegistry.optie("z8_suizebol", "vadsrijk.npc.optie.vlieg.z8_lange_baan", p -> Questlog.klaar(p, "z8_he3_lange_baan"), Z8Reizen::langeBaan);
    }

    /** The Lange Baan as a one-way trip (beweging's ride; without it: you are simply there). */
    private static void langeBaan(ServerPlayer p) {
        if (Z8Verhaal.heeft(Z8Ids.ACTIE_BAAN)) {
            Z8Verhaal.doe(p, Z8Ids.ACTIE_BAAN + ":lange_baan");
            return;
        }
        Z8Verhaal.zet(p, Z8WereldPlekken.plek("z8_lange_baan_eind"), 90f);
        Z8Verhaal.zeg(p, "vlieg", ChatFormatting.GREEN);
    }
}
