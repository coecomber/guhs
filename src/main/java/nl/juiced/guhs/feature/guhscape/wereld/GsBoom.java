package nl.juiced.guhs.feature.guhscape.wereld;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One choppable tree of Guhscape: a trunk of one block wide on {@link #stam} (its lowest log) with a round crown. Felled, it is a
 * stump (only the lowest log stays) for EVERY player until {@link #terugOp} (game time), then it grows back in one go.
 */
public final class GsBoom {
    /**
     * The kinds of tree (MECHANIEK.md 4.5, T1 axe numbers): level = Houthakken needed; laag/hoog = the success chance at level 1 /
     * 99 in 256ths (4.1); xp per log (at RATE 1); a normal tree falls with 1/8 chance per log, higher trees after
     * {@code levensduur} game ticks of chopping (4.5); {@code terug} = game ticks before it grows back.
     */
    public enum Soort {
        BOOM("boom", Blocks.OAK_LOG, Blocks.OAK_LEAVES, Items.OAK_LOG, 4, 2, 1, 64, 200, 25.0, 0, 60),
        EIK("eik", Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES, Items.DARK_OAK_LOG, 5, 3, 15, 32, 100, 37.5, 45, 14),
        WILG("wilg", Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, Items.JUNGLE_LOG, 4, 3, 30, 16, 50, 67.5, 50, 14);   // (slice stad: Knabbelstede's willows)

        public final String id;
        public final Block log, blad;
        public final Item hout;
        public final int hoogte, kroon, level, laag, hoog, levensduur;
        public final double xp;
        /** Server ticks before a felled tree grows back. */
        public final int terugTicks;

        Soort(String id, Block log, Block blad, Item hout, int hoogte, int kroon, int level, int laag, int hoog, double xp, int levensduur,
                int terugGsTicks) {
            this.id = id;
            this.log = log;
            this.blad = blad;
            this.hout = hout;
            this.hoogte = hoogte;
            this.kroon = kroon;
            this.level = level;
            this.laag = laag;
            this.hoog = hoog;
            this.xp = xp;
            this.levensduur = levensduur;
            this.terugTicks = terugGsTicks * 12;
        }

        /** The chance one roll gives a log at this Houthakken level (MECHANIEK.md 4.1). */
        public double kans(int lv) {
            int l = Math.max(1, Math.min(120, lv));
            return Math.min(1.0, (1 + Math.floor((laag * (99.0 - l) + hoog * (l - 1.0)) / 98.0 + 0.5)) / 256.0);
        }

        public String naamSleutel() {
            return "gui.guhs.guhscape.boom." + id;
        }
    }

    public final BlockPos stam;
    public final Soort soort;
    /** 0 = standing; otherwise the game time it grows back. */
    public long terugOp;
    /** Higher trees: game ticks of chopping left before the next log fells it (-1 = full); the last game tick it was chopped. */
    public int resterend = -1;
    public long laatstGehakt = -1;

    public GsBoom(BlockPos stam, Soort soort) {
        this.stam = stam.immutable();
        this.soort = soort;
    }

    /** A game tick in which somebody chops this tree (shared: counted once per tick, however many choppers). */
    public void gehakt(long tick) {
        if (laatstGehakt != tick) {
            laatstGehakt = tick;
            if (resterend < 0) {
                resterend = soort.levensduur;
            }
            if (resterend > 0) {
                resterend--;
            }
        }
    }

    /** Does the log just cut fell the tree? Normal trees: 1/8; higher trees: when their chopping time is used up. */
    public boolean valtOm(net.minecraft.util.RandomSource r) {
        return soort.levensduur <= 0 ? r.nextInt(8) == 0 : resterend == 0;
    }

    /** Not chopped this game tick: a higher tree slowly gets its time back. */
    public void herstel(long tick) {
        if (soort.levensduur > 0 && resterend >= 0 && laatstGehakt < tick - 1 && resterend < soort.levensduur) {
            resterend++;
        }
    }

    public boolean staat() {
        return terugOp == 0;
    }

    /** Is this block part of the tree (its box: trunk + crown)? */
    public boolean bevat(BlockPos p) {
        int r = soort.kroon;
        return p.getX() >= stam.getX() - r && p.getX() <= stam.getX() + r && p.getZ() >= stam.getZ() - r && p.getZ() <= stam.getZ() + r
                && p.getY() >= stam.getY() && p.getY() <= stam.getY() + soort.hoogte + r;
    }

    /** Builds the whole tree (trunk + crown). Leaves are persistent: they never decay. */
    public void bouw(Level level) {
        BlockState blad = soort.blad.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        int r = soort.kroon;
        int top = stam.getY() + soort.hoogte;
        for (int dy = -r + 1; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy * 1.4 + dz * dz);
                    if (d > r + 0.35 || (Math.abs(dx) == r && Math.abs(dz) == r)) {
                        continue;
                    }
                    BlockPos p = new BlockPos(stam.getX() + dx, top + dy - 1, stam.getZ() + dz);
                    if (level.getBlockState(p).isAir() || level.getBlockState(p).is(soort.blad)) {
                        level.setBlock(p, blad, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        for (int i = 0; i < soort.hoogte; i++) {
            level.setBlock(stam.above(i), soort.log.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Fells the tree: everything but the lowest log goes (for everybody). */
    public void kap(Level level) {
        int r = soort.kroon;
        for (int y = stam.getY() + 1; y <= stam.getY() + soort.hoogte + r; y++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos p = new BlockPos(stam.getX() + dx, y, stam.getZ() + dz);
                    BlockState s = level.getBlockState(p);
                    if (s.is(soort.blad) || s.is(soort.log)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        level.setBlock(stam, soort.log.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
