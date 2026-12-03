package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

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
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 10: travelling to Onderdak ("holle_berg" on the travel map). The only condition: you walked in once, through the gate mouth, to
 * Onderdak (flag {@link Z10Ids#VLAG_ONDERDAK}, set by {@link Z10Haken#gebied}). No quest, no level. Inside the mountain: Duister's little
 * boats over the lake (after hq02), the smuggler boat ({@link Z10Boot}), Knarretje's lorry line (after rq_mijnlorre), the cat flap (after
 * gs1). Action {@link Z10Ids#ACTIE_REIS} ({@code zone10_reis[:onderdak|uitmond|kattenluik]}).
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

    static boolean kattenluik(ServerPlayer p) {
        return Questlog.klaar(p, "zone10_gs1_kattenluik");
    }

    /** {@code zone10_reis[:onderdak|uitmond|kattenluik]} */
    static void reis(ServerPlayer p, String naar) {
        String waar = naar == null || naar.isBlank() ? "onderdak" : naar;
        BlockPos b;
        String zin;
        switch (waar) {
            case "uitmond" -> {
                if (!Z10Boot.open(p)) {
                    Z10Verhaal.zeg(p, "reis.dicht", ChatFormatting.GRAY);
                    return;
                }
                b = Z10VerhaalPlekken.poi("zone10_smokkelboot_uitmond");
                zin = "reis.uitmond";
            }
            case "kattenluik" -> {
                if (!kattenluik(p)) {
                    Z10Verhaal.zeg(p, "reis.dicht", ChatFormatting.GRAY);
                    return;
                }
                b = Z10WereldPlekken.plek(Z10Ids.REIS_KATTENLUIK);
                b = b == null ? null : b.offset(-4, 0, 0);
                zin = "reis.kattenluik";
            }
            default -> {
                if (slot(p) != null) {
                    Z10Verhaal.zeg(p, "reis.dicht", ChatFormatting.GRAY);
                    return;
                }
                b = Z10WereldPlekken.ONDERDAK;
                zin = "reis";
            }
        }
        Z10Verhaal.zet(p, b, 180f);
        Z10Verhaal.zeg(p, zin, ChatFormatting.GOLD);
        Z10Verhaal.geluid(p, SoundEvents.WOOL_PLACE, 1f, 0.8f);
    }

    private static void boot(ServerPlayer p, String poi) {
        Z10Verhaal.zet(p, Z10VerhaalPlekken.poi(poi), 0f);
        Z10Verhaal.zeg(p, "boot.glimgrot", ChatFormatting.AQUA);
        Z10Verhaal.geluid(p, SoundEvents.BOAT_PADDLE_WATER, 1f, 1f);
    }

    static void registreer() {
        for (String kapitein : KAPITEINS) {
            List<String> l = new ArrayList<>(QuestMotor.REIZEN.getOrDefault(kapitein, List.of()));
            if (!l.isEmpty() && !l.contains(Z10Ids.REISPLEK)) {
                l.add(Z10Ids.REISPLEK);
                QuestMotor.REIZEN.put(kapitein, List.copyOf(l));
            }
        }
        String Z = Z10Verhaal.Z;
        // Duister's little boats over the lake (hq02's reward) and the smuggler boat (gl6 makes it a fixed route; the flag opens it)
        java.util.function.Predicate<ServerPlayer> bootjes = p -> Questlog.klaar(p, Z10Ids.HOOFD.get(1));
        Z10VerhaalRegistry.optie("zone10_duister", Z + "optie.boot.eiland", bootjes, p -> boot(p, "zone10_vleermuiseiland"));
        Z10VerhaalRegistry.optie("zone10_duister", Z + "optie.boot.zwammen", bootjes, p -> boot(p, "zone10_zwammenwoud"));
        Z10VerhaalRegistry.optie("zone10_duister", Z + "optie.boot.waterval", bootjes, p -> boot(p, "zone10_waterval"));
        Z10VerhaalRegistry.optie("zone10_ploeter", Z + "optie.boot.steiger", bootjes, p -> boot(p, "zone10_steiger"));
        Z10VerhaalRegistry.optie("zone10_duister", Z + "boot.optie.heen", p -> Questlog.klaar(p, "zone10_gl6_meevaren"), p -> Z10Boot.start(p, "uitmond"));
        Z10VerhaalRegistry.optie("zone10_kaarsvet", Z + "boot.optie.terug", Z10Boot::open, p -> Z10Boot.start(p, "rooster"));
        // Knarretje (after its quest) and the cat flap (after gs1); the post knows the travel map
        Z10VerhaalRegistry.optie("zone10_remmeloos", Z + "optie.lorrie", p -> Questlog.klaar(p, "zone10_rq_mijnlorre"), p -> reis(p, "onderdak"));
        Z10VerhaalRegistry.optie("zone10_knus", Z + "optie.kattenluik", Z10Reizen::kattenluik, p -> reis(p, "kattenluik"));
        Z10VerhaalRegistry.optie("zone10_wisselpost", "vadsrijk.npc.optie.reiskaart", p -> true, Reiskaart::open);
    }
}
