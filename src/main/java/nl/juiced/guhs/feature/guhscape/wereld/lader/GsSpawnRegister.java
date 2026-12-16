package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

// STUB golf4
/**
 * Contract golf 4 (owner: agent lader): {@code plekken.csv} names monsters and bosses by id ({@code baas,<id>} / {@code monster,<id>});
 * the slices that own them register a factory here. This is the stub other agents keep until lader's real register is merged.
 */
public final class GsSpawnRegister {
    private static final Map<String, BiFunction<ServerLevel, BlockPos, Entity>> FABRIEKEN = new ConcurrentHashMap<>();

    private GsSpawnRegister() {
    }

    public static void registreer(String id, BiFunction<ServerLevel, BlockPos, Entity> fabriek) {
        FABRIEKEN.put(id, fabriek);
    }

    public static @Nullable Entity maak(String id, ServerLevel l, BlockPos p) {
        BiFunction<ServerLevel, BlockPos, Entity> f = FABRIEKEN.get(id);
        return f == null ? null : f.apply(l, p);
    }
}
