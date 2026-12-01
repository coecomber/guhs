package nl.juiced.guhs.feature.vadsrijk.zone8.wezens;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob.Z8Wezen;

/** Hook of the zone-8 creatures: {@link #WEZEN} (player, creature) and {@code NpcApi.meld(p, "z8_wezen", <naam>)} for each one cheered up. */
public final class Z8WezensApi {
    public static final List<BiConsumer<ServerPlayer, Z8Wezen>> WEZEN = new CopyOnWriteArrayList<>();

    private Z8WezensApi() {
    }

    public static void verslagen(ServerPlayer p, Z8Wezen w) {
        for (BiConsumer<ServerPlayer, Z8Wezen> h : WEZEN) {
            veilig(() -> h.accept(p, w));
        }
        veilig(() -> NpcApi.meld(p, "z8_wezen", w.naam()));
    }

    private static void veilig(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("guhs/z8wezens").warn("z8wezens hook failed", e);
        }
    }
}
