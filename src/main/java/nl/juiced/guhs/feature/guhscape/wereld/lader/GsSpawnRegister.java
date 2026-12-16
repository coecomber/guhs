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
 * Contract golf 4: which entity belongs to an id of {@code plekken.csv} ({@code baas,<id>} / {@code monster,<id>}). Owner: agent
 * lader; this is the stub the other agents use until lader's real register is merged.
 */
public final class GsSpawnRegister {
    private static final Map<String, BiFunction<ServerLevel, BlockPos, Entity>> FABRIEKEN = new ConcurrentHashMap<>();

    private GsSpawnRegister() {
    }

    public static void registreer(String id, java.util.function.BiFunction<net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos, net.minecraft.world.entity.Entity> fabriek) {
        FABRIEKEN.put(id, fabriek);
    }

    public static @Nullable Entity maak(String id, ServerLevel l, BlockPos p) {
        BiFunction<ServerLevel, BlockPos, Entity> f = FABRIEKEN.get(id);
        return f == null ? null : f.apply(l, p);
    }
}
