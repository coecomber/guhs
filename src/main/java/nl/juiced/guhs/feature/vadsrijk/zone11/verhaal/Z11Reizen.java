package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Reiskaart;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 11: travelling to Het Keizerrijk ("keizerrijk" on the travel map). The only condition: you were inside once ({@link Z11Ids#VLAG_BINNEN}:
 * hq01). No quest, no level. Action {@link Z11Ids#ACTIE_REIS} ({@code zone11_reis[:kaarskelder|lekke_buis|kleurkelder|laatste_tree]}): without an
 * argument the camp of the furthest land open for you ({@link Z11Stand#kamp}); a camp whose land is still shut for you says so. Inside: the four
 * resistance leaders send you between the camps whose wall is open for you, Ploeter takes the smuggler boat back to the rooster (zone 10's
 * action {@code zone10_boot:rooster}), Wisselpost has the travel map.
 */
public final class Z11Reizen {
    /** The captains whose travel list gets the Keizerrijk (shown once the player may know it: QuestMotor.reisDoelen). */
    static final List<String> KAPITEINS = List.of("kapitein", "luchtschipper", "z2_kapitein", "z3_kapitein", "z5_havenmeester", "z6_zandloper");
    /** The camp leaders (ring 1..4) who send you between the camps. */
    static final List<String> LEIDERS = List.of("zone11_kaarsvet", "zone11_pikhouweel", "zone11_kwast", "zone11_nogsteeds");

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

    /** {@code zone11_reis[:<kamp>]} */
    static void reis(ServerPlayer p, @Nullable String naar) {
        if (slot(p) != null) {
            Z11Verhaal.zeg(p, "reis.dicht", ChatFormatting.GRAY);
            return;
        }
        String waar = naar == null ? "" : naar.trim();
        BlockPos b;
        String zin;
        int i = Z11Ids.KAMPEN.indexOf("zone11_" + waar);
        if (i >= 0) {
            if (Z11Stand.land(p) < i + 1) {
                Z11Verhaal.zeg(p, "reis.dicht", ChatFormatting.GRAY);
                return;
            }
            b = Z11WereldPlekken.plek(Z11Ids.KAMPEN.get(i));
            zin = "reis." + waar;
        } else {
            b = Z11Stand.kamp(p);
            zin = "reis";
        }
        Z11Verhaal.zet(p, b, 180f);
        Z11Verhaal.zeg(p, zin, ChatFormatting.GOLD);
        Z11Verhaal.geluid(p, SoundEvents.WOOL_PLACE, 1f, 0.8f);
    }

    static void registreer() {
        for (String kapitein : KAPITEINS) {
            List<String> l = new ArrayList<>(QuestMotor.REIZEN.getOrDefault(kapitein, List.of()));
            if (!l.isEmpty() && !l.contains(Z11Ids.REISPLEK)) {
                l.add(Z11Ids.REISPLEK);
                QuestMotor.REIZEN.put(kapitein, List.copyOf(l));
            }
        }
        String Z = Z11Verhaal.Z;
        for (String leider : LEIDERS) {
            for (int n = 1; n <= 4; n++) {
                String kamp = Z11Ids.KAMPEN.get(n - 1).substring(7);
                int nr = n;
                if (LEIDERS.indexOf(leider) == n - 1) {
                    continue;   // (not to the camp you stand in)
                }
                optie(leider, Z + "optie.reis." + kamp, p -> Z11Stand.land(p) >= nr && Questlog.klaar(p, Z11Ids.HOOFD.get(0)), p -> reis(p, kamp));
            }
        }
        optie("zone11_ploeter", Z + "optie.boot", p -> Questlog.klaar(p, Z11Ids.NA_BOOT), p -> Z11Verhaal.doe(p, "zone10_boot:rooster"));
        optie("zone11_wisselpost", "vadsrijk.npc.optie.reiskaart", p -> true, Reiskaart::open);
        // rijden: Spaak lends a draisine for the pipes (its own action; only when that slice is in the tree)
        optie("zone11_spaak", Z + "optie.draisine", p -> Z11Verhaal.heeft(Z11Ids.ACTIE_DRAISINE), p -> Z11Verhaal.doe(p, Z11Ids.ACTIE_DRAISINE + ":lekke_buis"));
    }

    static void optie(String npc, String tekst, Predicate<ServerPlayer> zichtbaar, Consumer<ServerPlayer> doe) {
        QuestMotor.EXTRA.computeIfAbsent(npc, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(new QuestMotor.ExtraOptie(tekst, zichtbaar, doe));
    }
}
