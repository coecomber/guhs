package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** One player in a {@link Potje}. The server counts; a client never sends a score. */
public final class Deelnemer {
    public final UUID id;
    public final String naam;
    /** Place in the match (0..): lane, seat. */
    public int baan;
    /** The score so far (or the time in ticks for a lower-is-better game; -1 = not finished). */
    public int score;
    /** True once the player did anything (a step, a throw, a click): standing still never earns ribbons. */
    public boolean invoer;
    /** Done early (races): waits for the others. */
    public boolean klaar;
    /** Left the match. */
    public boolean weg;
    /** Free state of the game. */
    @Nullable
    public Object staat;
    @Nullable
    Vec3 vorige;
    /** The game itself moved the player this tick (no "teleport" stop). */
    boolean verplaatst;
    LeenItem.Uitgeleend leen = new LeenItem.Uitgeleend();

    Deelnemer(ServerPlayer p, int baan) {
        this.id = p.getUUID();
        this.naam = p.getGameProfile().name();
        this.baan = baan;
    }

    @Nullable
    public ServerPlayer speler(MinecraftServer server) {
        return server.getPlayerList().getPlayer(id);
    }
}
