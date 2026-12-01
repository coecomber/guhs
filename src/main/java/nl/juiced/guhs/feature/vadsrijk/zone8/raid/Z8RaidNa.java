package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Z8-RAID: the four scenes after a player's FIRST clear, one after the other: medaille, brief, knabbel, troonzaal8. One call of the quest
 * action {@code z8_scene} with the whole row ({@code medaille+brief+knabbel+troonzaal8}: slice beweging plays them in order and keeps its
 * own place), a few seconds after the clear, when nothing else plays. Still to do is kept on the character
 * ({@code extra("z8raid").scenes}): who logs out before they start gets them at the next login. No action in this build: done.
 */
public final class Z8RaidNa {
    public static final List<String> SCENES = List.of("medaille", "brief", "knabbel", "troonzaal8");
    static final int WACHT = 120;
    private static final Map<UUID, Long> WACHTEND = new HashMap<>();

    private Z8RaidNa() {
    }

    static void begin(ServerPlayer p) {
        Spelers.data(p).extra("z8raid").putBoolean("scenes", true);
        hervat(p);
    }

    /** (also at login) are the scenes still to come? */
    static void hervat(ServerPlayer p) {
        if (wacht(p)) {
            WACHTEND.put(p.getUUID(), p.level().getGameTime() + WACHT);
        }
    }

    static boolean wacht(ServerPlayer p) {
        return Spelers.data(p).extra("z8raid").getBooleanOr("scenes", false);
    }

    static void tick(MinecraftServer server) {
        if (WACHTEND.isEmpty()) {
            return;
        }
        for (UUID u : List.copyOf(WACHTEND.keySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p == null) {
                WACHTEND.remove(u);
            } else if (p.level().getGameTime() >= WACHTEND.get(u)) {
                speel(p);
            }
        }
    }

    /** Plays them now, when nothing else plays. */
    static boolean speel(ServerPlayer p) {
        if (!wacht(p) || RijkScenes.bezig(p) || !p.isAlive()) {
            return false;
        }
        WACHTEND.remove(p.getUUID());
        Spelers.data(p).extra("z8raid").remove("scenes");
        BiConsumer<ServerPlayer, String> actie = QuestMotor.ACTIES.get(Z8Ids.ACTIE_SCENE);
        if (actie != null) {
            try {
                actie.accept(p, String.join("+", SCENES));
            } catch (RuntimeException e) {
                // the scene slice failed: the reward and the flags stand
            }
        }
        return true;
    }

    static void vergeet() {
        WACHTEND.clear();
    }
}
