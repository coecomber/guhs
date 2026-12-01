package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.schieten;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/** Bow ("boog", Schutsvrouw Mispoes) and falcons ("valk", Valkenier Handschoen): the two halves of the shooting in the Hert's arena. */
public final class Schieten {
    private Schieten() {
    }

    public static void init() {
        Z8SpelKern.registreer(new SpelSoort("boog", BoogPotje::new, 5, () -> SpelPlekken.baan(2), 34, () -> SpelPlekken.baan(2).add(0, 0, 4),
                new int[] {70, 100, 125}, false, 300, 150, 1));
        Z8SpelKern.registreer(new SpelSoort("valk", ValkPotje::new, 5, SpelPlekken::valkplatform, 12, () -> SpelPlekken.baan(2).add(0, 0, 4),
                new int[] {18, 28, 38}, false, 1200, 160, 1));
        Z8SpelKern.bijNpc("z8_mispoes", "boog");
        Z8SpelKern.bijNpc("z8_handschoen", "valk");
        Z8SpelKern.bijNpc("z8_mispoes", "valk");   // (the falconer is up on the cliff now and then)
    }

    /** The stars of the whole shooting event: the average of bow and falcon, rounded up. */
    public static int sterren(ServerPlayer p) {
        return (Lintjes.ster(p, "boog") + Lintjes.ster(p, "valk") + 1) / 2;
    }
}
