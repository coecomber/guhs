package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsLoper;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/** The general skills-dorp action: walk to a reach tile of a plek, then do a step every N game ticks (once, or until it says stop). */
public final class DorpActies {
    private DorpActies() {
    }

    /** Walk to where {@code pl} can be used ({@link DorpPlekken.Plek#vanaf}); false = can't get there (message sent). */
    static GsBeweging.Uitkomst loop(ServerPlayer p, DorpPlekken.Plek pl) {
        GsBeweging.Uitkomst u = GsBeweging.naar(p, pl::vanaf, pl.anker, pl.id);
        if (u == GsBeweging.Uitkomst.VAST) {
            GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
        }
        return u;
    }

    /**
     * Walk next to the plek, then {@code stap} after {@code interval} ticks; {@code herhaal}: again every {@code interval} ticks while it
     * returns true (MECHANIEK 4.4: the roll timer is not reset by clicking again). Interval 0: at once, one time.
     */
    public static final class BijPlek implements GsActie {
        final DorpPlekken.Plek pl;
        final int interval;
        final boolean herhaal;
        final Predicate<ServerPlayer> stap;
        private long volgende = -1;

        public BijPlek(DorpPlekken.Plek pl, int interval, boolean herhaal, Predicate<ServerPlayer> stap) {
            this.pl = pl;
            this.interval = interval;
            this.herhaal = herhaal;
            this.stap = stap;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            GsBeweging.Uitkomst u = loop(p, pl);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                return Stand.KLAAR;
            }
            GsLoper l = GsTick.loper(p);
            l.kijkNaar(Vec3.atCenterOf(pl.anker));
            if (interval <= 0) {
                stap.test(p);
                return Stand.KLAAR;
            }
            if (volgende < 0) {
                volgende = herhaal ? Math.max(tick + interval, l.rolTimer) : tick + interval;
                l.actieBegin = tick;
            }
            if ((tick - l.actieBegin) % 2 == 1) {
                p.swing(InteractionHand.MAIN_HAND, true);
            }
            if (tick < volgende) {
                return Stand.BEZIG;
            }
            volgende = tick + interval;
            l.rolTimer = volgende;
            return herhaal && stap.test(p) ? Stand.BEZIG : afsluiten(p, herhaal);
        }

        private Stand afsluiten(ServerPlayer p, boolean al) {
            if (!al) {
                stap.test(p);
            }
            GsTick.loper(p).kijkNaar(null);
            return Stand.KLAAR;
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }

    /** A tile next to {@code water} (any water block) to stand on, the test for {@link GsBeweging#naar}. */
    static boolean naastWater(BlockPos tile, BlockPos water) {
        return GsPad.naast(tile, water.above()) || GsPad.naast(tile, water);
    }
}
