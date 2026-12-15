package nl.juiced.guhs.feature.guhscape.wereld;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * The shared trees: felling one ({@link #kap}) makes it a stump for everybody (in {@link GsWereldData}, saved); every game tick
 * ({@link #tick}) a stump whose time has come grows back.
 */
public final class GsBomen {
    private GsBomen() {
    }

    public static void tick(ServerLevel level) {
        GsWereldData d = GsWereldData.van(level);
        tick(level, d, level.getGameTime());
        long nu = nl.juiced.guhs.feature.guhscape.kern.GsTick.nu();
        for (GsBoom b : d.bomen) {
            b.herstel(nu);
        }
    }

    /** Grows back every felled tree whose time ({@code nu}, game time) has come. */
    public static void tick(Level level, GsWereldData d, long nu) {
        for (GsBoom b : d.bomen) {
            if (!b.staat() && nu >= b.terugOp) {
                b.terugOp = 0;
                b.bouw(level);
                d.vuil();
            }
        }
    }

    /** Fells this tree for everybody (it grows back after its kind's time). */
    public static void kap(Level level, GsWereldData d, GsBoom b) {
        if (!b.staat()) {
            return;
        }
        b.kap(level);
        b.terugOp = level.getGameTime() + b.soort.terugTicks;
        b.resterend = -1;
        d.vuil();
        level.playSound(null, b.stam, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1f, 0.7f);
    }

    /** The tree this block belongs to (trunk, crown or stump), or null. */
    @Nullable
    public static GsBoom bij(ServerLevel level, BlockPos pos) {
        GsBoom b = GsWereldData.van(level).boomBij(pos);
        return b != null ? b : nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekkenWereld.boomOpStam(level, pos);   // (golf 4 lader: a csv tree, by its log)
    }
}
