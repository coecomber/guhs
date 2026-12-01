package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/** Zone 8, the race: the buttons on the server, and what the dev command needs. */
public final class ZeepkistDev {
    private ZeepkistDev() {
    }

    /** A click while riding in a race (0 left = horn, 1 right = bubble). False = not in a race. */
    public static boolean knop(ServerPlayer p, int knop) {
        if (p.getVehicle() instanceof KistEntity && Z8SpelKern.potje(p) instanceof ZeepkistPotje w) {
            w.knop(p, knop);
            return true;
        }
        return false;
    }

    public static boolean bijna(ServerPlayer p) {
        if (Z8SpelKern.potje(p) instanceof ZeepkistPotje w) {
            Deelnemer d = w.deelnemer(p);
            if (d != null) {
                w.bijna(d);
                return true;
            }
        }
        return false;
    }
}
