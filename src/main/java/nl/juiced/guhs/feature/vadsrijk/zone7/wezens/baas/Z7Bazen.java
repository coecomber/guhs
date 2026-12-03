package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry;

/**
 * The zone-7 field-boss arenas (kern {@link Arenas}: one boss per arena, the U-DUBBEL key {@code arena:<id>}, respawn, personal chests)
 * and the hook for the story:
 * <ul>
 *   <li>{@code z7wezens:stoomwals}: De Ontspoorde Stoomwals appears at its depot ({@code stoomwals_1}) only by DAY and rolls its laps;
 *       respawn 20 min;</li>
 *   <li>{@code z7wezens:vonkenkoningin}: De Vonkenkoningin at the Grote Teslatoren only at NIGHT; respawn 20 min.</li>
 * </ul>
 * {@link #start} is static so the story can find it by reflection; the quest action {@code z7_veldbaas:<id>} calls it too.
 */
public final class Z7Bazen {
    public static final String STOOMWALS = "z7wezens:stoomwals", VONKENKONINGIN = "z7wezens:vonkenkoningin";
    public static final int LV_STOOMWALS = 66, LV_VONKENKONINGIN = 69;
    public static final Map<String, Arena> ARENAS = new LinkedHashMap<>();
    public static volatile boolean forceerStoomwals, forceerVonkenkoningin;

    private Z7Bazen() {
    }

    private static void arena(Arena a, int lv, Element e, Function<ServerLevel, ? extends Z7Baas> maak) {
        ARENAS.put(a.id(), a);
        Arenas.registreer(a, sl -> {
            Z7Baas b = maak.apply(sl);
            if (b != null) {
                b.stelIn(lv, e, false, Set.of());
            }
            return b;
        });
    }

    public static boolean dag(ServerLevel sl) {
        return sl.isBrightOutside();
    }

    public static void registreer() {
        if (!ARENAS.isEmpty()) {
            return;
        }
        arena(new Arena(STOOMWALS, Z7WezensPlekken.STOOMWALS, Z7WezensPlekken.STOOMWALS_STRAAL, Z7WezensPlekken.STOOMWALS_DEUR, 1200,
                Z7WezensPlekken.STOOMWALS_BORD, "vadsrijk.z7wezens.baas.stoomwals").met(Z7WezensPlekken.STOOMWALS_STRAAL, 20, 30), LV_STOOMWALS, Element.VUUR, sl -> {
                    if (!dag(sl) && !forceerStoomwals) {
                        return null;
                    }
                    forceerStoomwals = false;
                    return Z7WezensRegistry.STOOMWALS.get().create(sl, EntitySpawnReason.SPAWNER);
                });
        arena(new Arena(VONKENKONINGIN, Z7WezensPlekken.VONKENKONINGIN, Z7WezensPlekken.VONKENKONINGIN_STRAAL, Z7WezensPlekken.VONKENKONINGIN_DEUR, 1200,
                Z7WezensPlekken.VONKENKONINGIN_BORD, "vadsrijk.z7wezens.baas.vonkenkoningin").met(Z7WezensPlekken.VONKENKONINGIN_STRAAL, 20, 34),
                LV_VONKENKONINGIN, Element.ROZE, sl -> {
                    if (dag(sl) && !forceerVonkenkoningin) {
                        return null;
                    }
                    forceerVonkenkoningin = false;
                    return Z7WezensRegistry.VONKENKONINGIN.get().create(sl, EntitySpawnReason.SPAWNER);
                });
        Arenas.wacht(STOOMWALS, sl -> dag(sl) || forceerStoomwals ? null : "vadsrijk.kern.arena.wacht.dag");   // 1.12.2
        Arenas.wacht(VONKENKONINGIN, sl -> !dag(sl) || forceerVonkenkoningin ? null : "vadsrijk.kern.arena.wacht.nacht");
    }

    /**
     * Story hook: "stoomwals" / "vonkenkoningin" = the field boss appears now (also at the wrong time of day, only when it is not
     * there) and the player (+ party within 24) is brought to the door when further than 60 away. False for an unknown id.
     */
    public static boolean start(ServerPlayer p, String fase) {
        if (!(p.level() instanceof ServerLevel sl) || !Vadsrijk.in(sl)) {
            return false;
        }
        String id;
        BlockPos naar;
        switch (fase) {
            case "stoomwals" -> {
                id = STOOMWALS;
                naar = Z7WezensPlekken.STOOMWALS_DEUR;
                if (Arenas.baas(sl, id) == null) {
                    forceerStoomwals = true;
                }
            }
            case "vonkenkoningin" -> {
                id = VONKENKONINGIN;
                naar = Z7WezensPlekken.VONKENKONINGIN_DEUR;
                if (Arenas.baas(sl, id) == null) {
                    forceerVonkenkoningin = true;
                }
            }
            default -> {
                return false;
            }
        }
        if (Arenas.baas(sl, id) == null) {
            Arenas.reset(sl.getServer(), id);
        }
        if (p.position().distanceToSqr(naar.getX(), naar.getY(), naar.getZ()) > 60 * 60) {
            for (ServerPlayer q : sl.players()) {
                if (q == p || q.distanceTo(p) < 24 && nl.juiced.guhs.feature.vadsrijk.kern.party.Partijen.zelfdeParty(p, q)) {
                    sl.getChunk(naar);
                    int y = Math.max(naar.getY(), sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, naar.getX(), naar.getZ()));
                    q.teleportTo(sl, naar.getX() + 0.5, y + 0.1, naar.getZ() + 0.5, Set.of(), q.getYRot(), 0, true);
                }
            }
        }
        return true;
    }
}
