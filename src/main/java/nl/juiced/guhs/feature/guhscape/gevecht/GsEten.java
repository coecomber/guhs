package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;

// STUB golf3: de lead verwijdert dit bij het samenvoegen
/** STUB (skills-dorp) of the gevecht agent's food/drink registry, exactly the shape of CONTRACT_GOLF3.md (it only remembers). */
public final class GsEten {
    private static final Map<String, Integer> ETEN = new HashMap<>();
    private static final Map<String, Consumer<ServerPlayer>> DRANK = new HashMap<>();
    private static final Map<String, String> LEEG = new HashMap<>();

    private GsEten() {
    }

    public static void registreerEten(String itemId, int heel, boolean comboEten) {
        ETEN.put(itemId, heel);
    }

    public static void registreerDrank(String itemId, Consumer<ServerPlayer> effect, @Nullable String legeFlesId) {
        DRANK.put(itemId, effect);
        if (legeFlesId != null) {
            LEEG.put(itemId, legeFlesId);
        }
    }
}
