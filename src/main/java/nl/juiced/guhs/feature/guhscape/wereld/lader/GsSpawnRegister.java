package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

import javax.annotation.Nullable;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * Guhscape golf 4 (agent lader, the owner; guhscape/CONTRACT_GOLF4.md): which code makes the monster or boss behind an id of
 * {@code plekken.csv} ({@code monster,<id>} / {@code baas,<id>}, the ids of GuhScape_modellen/gevechtsdata.json). The agents of the
 * models register their entity at start-up:
 * <pre>GsSpawnRegister.registreer("takkenkroon", (level, pos) -> { var e = TYPE.get().create(level, EntitySpawnReason.EVENT); ...; return e; });</pre>
 * The factory makes the entity <b>without adding it</b> to the level and may already put it on {@code pos} (the feet tile); the lader
 * (via {@link GsPlekkenWereld} / GsMonsters) places it, adds it and keeps the count.
 */
public final class GsSpawnRegister {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    private static final Map<String, BiFunction<ServerLevel, BlockPos, Entity>> FABRIEKEN = new ConcurrentHashMap<>();

    private GsSpawnRegister() {
    }

    /** Registers (or replaces) the factory of this id. */
    public static void registreer(String id, BiFunction<ServerLevel, BlockPos, Entity> fabriek) {
        FABRIEKEN.put(id, fabriek);
    }

    /** A new entity for this id (not added to the level yet), or null (unknown id, or the factory failed). */
    @Nullable
    public static Entity maak(String id, ServerLevel l, BlockPos p) {
        BiFunction<ServerLevel, BlockPos, Entity> f = FABRIEKEN.get(id);
        if (f == null) {
            return null;
        }
        try {
            return f.apply(l, p);
        } catch (RuntimeException e) {
            LOG.error("Guhscape: spawn of {} failed", id, e);
            return null;
        }
    }

    public static boolean heeft(String id) {
        return FABRIEKEN.containsKey(id);
    }

    /** The registered ids (sorted; status command). */
    public static Set<String> ids() {
        return new TreeSet<>(FABRIEKEN.keySet());
    }
}
