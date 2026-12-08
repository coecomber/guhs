package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import net.minecraft.server.level.ServerPlayer;

/** Zone 11: what others hear from the raid (add-only): {@link #KLAAR} once per group member per clear (VInt: bond xp). The raid slice calls it. */
public final class Z11RaidHaken {
    public static final List<Consumer<ServerPlayer>> KLAAR = new CopyOnWriteArrayList<>();

    private Z11RaidHaken() {
    }
}
