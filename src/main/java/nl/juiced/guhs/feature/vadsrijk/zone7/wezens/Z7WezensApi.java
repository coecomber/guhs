package nl.juiced.guhs.feature.vadsrijk.zone7.wezens;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Z7Wezen;

/**
 * Hooks of the zone-7 combat slice for the other slices (strings only, guhs_vw_tools/Z7_CONTRACT.md):
 * <ul>
 *   <li>{@link #WEZEN} (player, creature) + {@code NpcApi.meld(p, "z7_wezen", <naam>)} for every zone-7 creature beaten or set right;
 *       an unruly automaton set right ("afgesteld") also melds {@code z7:opgevrolijkt};</li>
 *   <li>{@link #BAAS} (player, "stoomwals" | "vonkenkoningin") + {@code NpcApi.meld(p, "z7_baas", <id>)} and the contract's
 *       {@code z7:stoomwals} / {@code z7:vonkenkoningin}.</li>
 * </ul>
 * Story starts the other way round: {@code zone7.wezens.baas.Z7Bazen#start(ServerPlayer, String)} or the quest action
 * {@code z7_veldbaas:<id>}.
 */
public final class Z7WezensApi {
    public static final List<BiConsumer<ServerPlayer, Z7Wezen>> WEZEN = new CopyOnWriteArrayList<>();
    public static final List<BiConsumer<ServerPlayer, String>> BAAS = new CopyOnWriteArrayList<>();

    private Z7WezensApi() {
    }

    public static void verslagen(ServerPlayer p, Z7Wezen w) {
        for (BiConsumer<ServerPlayer, Z7Wezen> h : WEZEN) {
            veilig(() -> h.accept(p, w));
        }
        veilig(() -> NpcApi.meld(p, "z7_wezen", w.naam()));
        if (w.afloop() == Z7Wezen.Afloop.AFSTELLEN) {
            veilig(() -> NpcApi.meld(p, "z7", "opgevrolijkt"));
        }
    }

    public static void baas(ServerPlayer p, String id) {
        for (BiConsumer<ServerPlayer, String> h : BAAS) {
            veilig(() -> h.accept(p, id));
        }
        veilig(() -> NpcApi.meld(p, "z7_baas", id));
        veilig(() -> NpcApi.meld(p, "z7", id));
    }

    private static void veilig(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("guhs/z7wezens").warn("z7wezens hook failed", e);
        }
    }
}
