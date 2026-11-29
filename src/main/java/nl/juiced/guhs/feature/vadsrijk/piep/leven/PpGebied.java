package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VastelandVorm;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.KampvuurReizen;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldReizen;

/** Het Piep Paradijs: where it is (the basin inside the mountain ring), and whether a player has found it. */
public final class PpGebied {
    /** The remembered "I found it" (Questlog flag). */
    public static final String GEVONDEN = "pp_gevonden";
    /** Above this height you only fly over it. */
    static final int PLAFOND = 190;

    private PpGebied() {
    }

    /** In the basin itself (inside the ring's inner cliffs)? */
    public static boolean kom(double x, double z) {
        if (Math.abs(x - VastelandVorm.RING_X) > VastelandVorm.RING_RI + 40 || Math.abs(z - VastelandVorm.RING_Z) > VastelandVorm.RING_RI + 40) {
            return false;
        }
        double[] r = VastelandVorm.ring(x, z);
        return r[0] <= r[1] + VastelandVorm.MARGE;
    }

    public static boolean in(ServerPlayer p) {
        return Vadsrijk.in(p) && p.getY() < PLAFOND && kom(p.getX(), p.getZ());
    }

    public static boolean gevonden(ServerPlayer p) {
        return Questlog.vlag(p, GEVONDEN);
    }

    /** The mainland (on the ground), where the way to the Paradijs is on foot. */
    static boolean vasteland(double x, double y, double z) {
        return x > 3200 && y < 150 && VastelandVorm.vrij(x, z);
    }

    /** The outside of the hidden entrance: the west tunnel's mouth. */
    static BlockPos westmond() {
        double[] u = GrauweNevel.paradijsUitgang();
        return BlockPos.containing(u[0], 66, u[1]);
    }

    /** A safe spot: next to the picnic blanket on the Muisjesplein while the Paradijs is open, else outside the west tunnel. */
    public static Vec3 veilig(ServerLevel sl) {
        if (GrauweNevel.paradijsOpen) {
            BlockPos kleed = PpLevenPlekken.KLEEDJES.get("pp_picknick_2");
            sl.getChunk(kleed.getX() >> 4, kleed.getZ() >> 4);
            BlockPos plek = KampvuurReizen.veiligePlek(sl, kleed);
            return plek != null ? Vec3.atBottomCenterOf(plek) : WereldReizen.veiligeLanding(sl, kleed);
        }
        BlockPos w = westmond();
        int y = sl.getChunk(w.getX() >> 4, w.getZ() >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, w.getX() & 15, w.getZ() & 15) + 1;
        return new Vec3(w.getX() + 0.5, y, w.getZ() + 0.5);
    }
}
