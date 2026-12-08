package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * Zone 11 raid: the three scenes after a player's FIRST clear, one after the other (VERHAAL11 5.3): piepvel_vrij, vijf_vingers, troondeur.
 * Each is one call of the quest action {@code zone11_scene:<id>} (slice verhaal plays them); the next one starts when the previous one is done
 * (nothing plays for 2 s). Still to come is kept on the character ({@code extra("zone11raid").scenes}, the ids left joined with "+"): who logs
 * out before they are done gets the rest at the next login. No action in this build (verhaal not merged yet): done, nothing breaks.
 */
public final class Z11RaidNa {
    public static final List<String> SCENES = List.of("piepvel_vrij", "vijf_vingers", "troondeur");
    static final int WACHT = 120, TUSSEN = 40;
    private static final Map<UUID, Long> WACHTEND = new HashMap<>();
    /** Gametests: the scenes asked for. */
    public static final List<String> GESPEELD = new ArrayList<>();

    private Z11RaidNa() {
    }

    static void begin(ServerPlayer p) {
        Spelers.data(p).extra(Z11Ids.RAID_DATA).putString("scenes", String.join("+", SCENES));
        hervat(p);
    }

    /** (also at login) are scenes still to come? */
    static void hervat(ServerPlayer p) {
        if (!rest(p).isEmpty()) {
            WACHTEND.put(p.getUUID(), p.level().getGameTime() + WACHT);
        }
    }

    static List<String> rest(ServerPlayer p) {
        String s = Spelers.data(p).extra(Z11Ids.RAID_DATA).getStringOr("scenes", "");
        return s.isEmpty() ? List.of() : List.of(s.split("\\+"));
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

    /** Plays the next one now, when nothing else plays. */
    static boolean speel(ServerPlayer p) {
        List<String> rest = rest(p);
        if (rest.isEmpty()) {
            WACHTEND.remove(p.getUUID());
            return false;
        }
        if (RijkScenes.bezig(p) || !p.isAlive()) {
            WACHTEND.put(p.getUUID(), p.level().getGameTime() + TUSSEN);
            return false;
        }
        String nu = rest.get(0);
        CompoundTag x = Spelers.data(p).extra(Z11Ids.RAID_DATA);
        if (rest.size() > 1) {
            x.putString("scenes", String.join("+", rest.subList(1, rest.size())));
            WACHTEND.put(p.getUUID(), p.level().getGameTime() + TUSSEN);
        } else {
            x.remove("scenes");
            WACHTEND.remove(p.getUUID());
        }
        GESPEELD.add(nu);
        BiConsumer<ServerPlayer, String> actie = QuestMotor.ACTIES.get(Z11Ids.ACTIE_SCENE);
        if (actie != null) {
            try {
                actie.accept(p, nu);
            } catch (RuntimeException e) {
                // the scene slice failed: the reward and the flags stand
            }
        }
        return true;
    }

    static void vergeet() {
        WACHTEND.clear();
        GESPEELD.clear();
    }
}
