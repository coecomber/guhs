package nl.juiced.guhs.feature.vadsrijk.zone7.verhaal;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;

/**
 * What other code may ask about zone 7 "Vadswatt" (server side). The other zone-7 slices do NOT call this (no compile dependency,
 * guhs_vw_tools/Z7_CONTRACT.md): they talk to the story through strings, quest actions ({@code QuestMotor.ACTIES}) and melds
 * ({@code NpcApi.meld(p, "z7", ...)}); every id is in guhs_vw_tools/Z7_IDS.md section "verhaal". Flags readable by string:
 * {@code zone7_klaar} (the story is done, the raid is open), {@code z7_bevel_bekend}, {@code z7_luid} (after main step 4).
 */
public final class Z7VerhaalApi {
    /** Fires once per player when zone 7's main story is done (z7_hq05: Wijsneus seals himself in, the Keizer speaks). */
    public static final List<Consumer<ServerPlayer>> ZONE7_KLAAR = new CopyOnWriteArrayList<>();

    private Z7VerhaalApi() {
    }

    public static boolean zone7Klaar(ServerPlayer p) {
        return Questlog.vlag(p, Z7Verhaal.VLAG_ZONE7);
    }

    /** Has the town stopped whispering for this player (main step 4 done: the Centrale runs)? */
    public static boolean luid(ServerPlayer p) {
        return Z7Verhaal.luid(p);
    }

    /** How many ward chains this player finished (0..5; each makes its ward glow half). */
    public static int wijkenKlaar(ServerPlayer p) {
        int n = 0;
        for (List<String> keten : Z7Haken.KETENS.values()) {
            if (Questlog.klaar(p, keten.get(keten.size() - 1))) {
                n++;
            }
        }
        return n;
    }

    /** Is this ward's chain done ("ambacht", "haven", "uitvinder", "station", "platteland")? */
    public static boolean wijkKlaar(ServerPlayer p, String wijk) {
        List<String> keten = Z7Haken.KETENS.get(wijk);
        return keten != null && Questlog.klaar(p, keten.get(keten.size() - 1));
    }
}
