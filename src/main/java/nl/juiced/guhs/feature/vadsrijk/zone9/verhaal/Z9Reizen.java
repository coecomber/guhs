package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Reiskaart;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 9: travelling to De Boekenlegger ("opengeslagen_boek" on the travel map). The only condition: you have been there once, on foot
 * (flag {@link Z9Ids#VLAG_BOEKENLEGGER}). No quest, no level. Doornguhsje is never a travel spot. Inside the book Postguh Voetnoot also
 * brings you to the noordlint once you walked there. Action {@link Z9Ids#ACTIE_REIS} ({@code z9_reis[:boekenlegger|noordlint]}).
 */
public final class Z9Reizen {
    /** The captains whose travel list gets the book (shown once the player may know it: QuestMotor.reisDoelen). */
    static final List<String> KAPITEINS = List.of("kapitein", "luchtschipper", "z2_kapitein", "z3_kapitein", "z5_havenmeester", "z6_zandloper");

    private Z9Reizen() {
    }

    /** Does this player know the book (been there, or a quest of it taken)? Never while the server keeps it closed. */
    public static boolean magZien(ServerPlayer p) {
        return !ZonePoort.serverDicht(p, Z9Ids.ZONE)
                && (Questlog.vlag(p, Z9Ids.VLAG_BOEKENLEGGER) || Z9Ids.QUESTS.stream().anyMatch(q -> Questlog.statusLees(p, q) != 0));
    }

    /** Null when he may travel there, else the lang key of why not (QuestMotor.reisSlot "opengeslagen_boek"). */
    @Nullable
    public static String slot(ServerPlayer p) {
        return Questlog.vlag(p, Z9Ids.VLAG_BOEKENLEGGER) ? null : "vadsrijk.npc.reis.slot.opengeslagen_boek";
    }

    /** Been at the north end of the ribbon? */
    static boolean noordlint(ServerPlayer p) {
        return Spelers.data(p).extra("z9verhaal").getBooleanOr("noordlint", false);
    }

    /** (every check) Standing at the north end opens it as a travel spot. */
    static void kijk(ServerPlayer p) {
        if (!noordlint(p) && Z9Haken.bij(p, "z9_noordlint", 14)) {
            Spelers.data(p).extra("z9verhaal").putBoolean("noordlint", true);
            Spelers.opgeslagen(p);
            Z9Verhaal.zeg(p, "noordlint", ChatFormatting.GOLD);
        }
    }

    static void reis(ServerPlayer p, String naar) {
        boolean noord = naar.equals("noordlint");
        if (slot(p) != null || noord && !noordlint(p)) {
            Z9Verhaal.zeg(p, "reis.dicht", ChatFormatting.GRAY);
            return;
        }
        BlockPos b = noord ? Z9VerhaalPlekken.poi("z9_noordlint") : Z9WereldPlekken.BOEKENLEGGER;
        Z9Verhaal.zet(p, b, noord ? 0f : 180f);
        Z9Verhaal.zeg(p, "reis", ChatFormatting.GOLD);
        Z9Verhaal.geluid(p, SoundEvents.BOOK_PAGE_TURN, 1f, 0.7f);
    }

    static void registreer() {
        for (String kapitein : KAPITEINS) {
            List<String> l = new ArrayList<>(QuestMotor.REIZEN.getOrDefault(kapitein, List.of()));
            if (!l.isEmpty() && !l.contains("opengeslagen_boek")) {
                l.add("opengeslagen_boek");
                QuestMotor.REIZEN.put(kapitein, List.copyOf(l));
            }
        }
        Z9VerhaalRegistry.optie("z9_voetnoot", "vadsrijk.npc.optie.reiskaart", p -> true, Reiskaart::open);
        Z9VerhaalRegistry.optie("z9_voetnoot", "vadsrijk.npc.optie.vlieg.z9_noordlint", Z9Reizen::noordlint, p -> reis(p, "noordlint"));
    }
}
