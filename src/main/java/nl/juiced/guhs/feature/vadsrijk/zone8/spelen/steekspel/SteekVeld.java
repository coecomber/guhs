package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Zone 8, the joust: the lists. Lane A starts at the west end (poi {@code z8_lijstbaan_w}), lane B at the east end ({@code z8_lijstbaan_o});
 * the tilt runs between them. The direction comes from those two spots (their lanes are {@link SteekRit#ZIJ} beside the tilt on opposite
 * sides), so the field may lie any way round.
 */
public record SteekVeld(Vec3 midden, Vec3 richting) {
    /** (tests) a field somewhere else. */
    @Nullable
    public static SteekVeld TEST;

    public static SteekVeld nu() {
        if (TEST != null) {
            return TEST;
        }
        BlockPos w = Z8WereldPlekken.plek("z8_lijstbaan_w"), o = Z8WereldPlekken.plek("z8_lijstbaan_o");
        return van(Vec3.atBottomCenterOf(w), Vec3.atBottomCenterOf(o));
    }

    /** The lists between the two lane starts. */
    public static SteekVeld van(Vec3 a, Vec3 b) {
        Vec3 m = a.add(b).scale(0.5), d = b.subtract(a);
        double hoek = Math.atan2(d.z, d.x) - Math.atan2(2 * SteekRit.ZIJ, 2 * SteekRit.HALF);
        return new SteekVeld(new Vec3(m.x, Math.min(a.y, b.y), m.z), new Vec3(Math.cos(hoek), 0, Math.sin(hoek)));
    }

    /** To the side of lane A. */
    private Vec3 zij() {
        return new Vec3(richting.z, 0, -richting.x);
    }

    /** Where a lane's run starts: lane A (b = false) or B, at the near (its own first) end or the far one (after an odd number of runs). */
    public Vec3 start(boolean b, boolean om) {
        double langs = (b ? 1 : -1) * (om ? -1 : 1) * SteekRit.HALF;
        return midden.add(richting.scale(langs)).add(zij().scale(b ? -SteekRit.ZIJ : SteekRit.ZIJ));
    }

    /** The way that run goes (a unit vector). */
    public Vec3 heen(boolean b, boolean om) {
        return richting.scale((b ? -1 : 1) * (om ? -1 : 1));
    }

    public static float yaw(Vec3 d) {
        return (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    }

    /** A spot beside the field (for who waits). */
    public Vec3 wachtplek(int i) {
        return midden.add(zij().scale(-8 - i % 2)).add(richting.scale(-6 + i * 1.6));
    }
}
