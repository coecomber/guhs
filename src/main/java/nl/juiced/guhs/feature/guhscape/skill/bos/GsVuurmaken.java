package nl.juiced.guhs.feature.guhscape.skill.bos;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsLoper;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsKippen;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape Vuurmaken, level 1-40: use the tondeldoos on a log (or the log on the tondeldoos). You light it on the tile you stand on:
 * a try every 4 ticks (MECHANIEK 4.1/4.3); on success a campfire burns on that tile for 100..200 ticks (then ashes, a ground item for
 * anyone) and you take one step aside first: west, else east, south, north (4.3, as in the genre; a fire blocks its tile). Not under a roof, not on water, not where
 * something stands. Anyone may cook on the fire.
 */
public final class GsVuurmaken {
    public static final int TRY_TICKS = 4;
    public static final int MIN_BRAND = 100, MAX_BRAND = 200;

    /** Per kind of log: Vuurmaken level, base XP, chance laag/hoog (256ths). */
    public enum Blok {
        GEWOON(GsHout.GEWOON, 1, 40, 64, 512),
        EIKEN(GsHout.EIKEN, 15, 60, 48, 420),
        WILGEN(GsHout.WILGEN, 30, 90, 32, 360);

        public final GsHout hout;
        public final int level, laag, hoog;
        public final double xp;

        Blok(GsHout hout, int level, double xp, int laag, int hoog) {
            this.hout = hout;
            this.level = level;
            this.xp = xp;
            this.laag = laag;
            this.hoog = hoog;
        }

        public GsEis eis() {
            return new GsEis(GsSkill.VUURMAKEN, level);
        }

        @Nullable
        public static Blok van(Item i) {
            GsHout h = GsHout.van(i);
            if (h == null) {
                return null;
            }
            for (Blok b : values()) {
                if (b.hout == h) {
                    return b;
                }
            }
            return null;
        }
    }

    private GsVuurmaken() {
    }

    /** May a fire be lit on this tile (feet block)? Null = yes, else the lang key of why not. */
    @Nullable
    public static String magVuur(Level level, BlockPos tile) {
        if (!(level instanceof ServerLevel sl)) {
            return "gui.guhs.guhscape.bos.vuur.hier_niet";
        }
        BlockState s = level.getBlockState(tile);
        if (GsBosData.van(sl).vuurOp(tile) != null || s.getBlock() instanceof CampfireBlock) {
            return "gui.guhs.guhscape.bos.vuur.al_vuur";
        }
        if (!(s.isAir() || (s.canBeReplaced() && s.getFluidState().isEmpty())) || !level.getFluidState(tile).isEmpty()) {
            return "gui.guhs.guhscape.bos.vuur.hier_niet";
        }
        BlockPos onder = tile.below();
        if (!level.getBlockState(onder).isFaceSturdy(level, onder, Direction.UP)) {
            return "gui.guhs.guhscape.bos.vuur.hier_niet";
        }
        if (!level.canSeeSky(tile)) {
            return "gui.guhs.guhscape.bos.vuur.binnen";
        }
        return null;
    }

    /** Lights a fire on this tile for everybody (also used by the tests and the placement of fixed fires). */
    public static void steekAan(ServerLevel level, BlockPos tile, long brandTicks) {
        level.setBlock(tile, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, false), Block.UPDATE_ALL);
        GsBosData d = GsBosData.van(level);
        d.vuren.add(new GsBosData.Vuur(tile, level.getGameTime() + brandTicks * GsTick.SERVER_TICKS));
        d.setDirty();
        level.playSound(null, tile, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.6f, 1.2f);
    }

    /** A fire whose time has come goes out: the campfire goes, ashes stay on the tile (a ground item for anyone). */
    static void doof(ServerLevel level, GsBosData.Vuur v) {
        if (level.getBlockState(v.pos).getBlock() instanceof CampfireBlock) {
            level.setBlock(v.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.sendParticles(ParticleTypes.SMOKE, v.pos.getX() + 0.5, v.pos.getY() + 0.3, v.pos.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.01);
            GsKippen.leg(level, Vec3.atBottomCenterOf(v.pos), new ItemStack(GsBosItems.AS.get()));
        }
    }

    /** The step after lighting: west, else east, south, north (null: nowhere to go, you stay). */
    @Nullable
    static BlockPos stapOpzij(Level level, BlockPos tile) {
        for (int[] d : new int[][] {{-1, 0}, {1, 0}, {0, 1}, {0, -1}}) {
            BlockPos n = GsPad.stap(level, tile, d[0], d[1]);
            if (n != null) {
                return n;
            }
        }
        return null;
    }

    /** Lighting a log on your own tile. */
    public static final class Aansteek implements GsActie {
        private final Blok blok;
        private final Item log;
        private boolean begonnen;

        public Aansteek(Blok blok, Item log) {
            this.blok = blok;
            this.log = log;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            GsLoper l = GsTick.loper(p);
            BlockPos tile = l.tile;
            if (!begonnen) {
                if (!blok.eis().heeft(p)) {
                    GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.bos.vuur.te_laag", blok.level, GsBosItems.naam(log)));
                    return Stand.KLAAR;
                }
                String fout = magVuur(p.level(), tile);
                if (fout != null) {
                    GsBericht.stuur(p, fout);
                    return Stand.KLAAR;
                }
                begonnen = true;
                l.actieBegin = tick;
                l.rolTimer = Math.max(tick + 1, l.rolTimer);
                GsBericht.stuur(p, "gui.guhs.guhscape.bos.vuur.begin");
            }
            if ((tick - l.actieBegin) % 2 == 0) {
                p.swing(InteractionHand.MAIN_HAND, true);
                p.level().playSound(null, tile, SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.5f, 0.9f + p.getRandom().nextFloat() * 0.3f);
            }
            if (tick < l.rolTimer) {
                return Stand.BEZIG;
            }
            l.rolTimer = tick + TRY_TICKS;
            if (GsInventaris.aantal(p, log) <= 0 || GsInventaris.aantal(p, GsBosItems.TONDELDOOS.get()) <= 0) {
                return Stand.KLAAR;
            }
            if (p.getRandom().nextDouble() >= GsEis.kans(blok.laag, blok.hoog, nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, GsSkill.VUURMAKEN))) {
                return Stand.BEZIG;
            }
            if (!(p.level() instanceof ServerLevel sl) || magVuur(sl, tile) != null) {
                return Stand.KLAAR;
            }
            // first the step aside (from a tile with a fire on it you could not step off: the fire blocks its tile)
            BlockPos opzij = stapOpzij(sl, tile);
            if (opzij == null) {
                GsBericht.stuur(p, "gui.guhs.guhscape.bos.vuur.geen_plek");
                return Stand.KLAAR;
            }
            if (!GsInventaris.verwijder(p, log, 1)) {
                return Stand.KLAAR;
            }
            GsBeweging.naarTile(p, opzij);
            steekAan(sl, tile, MIN_BRAND + p.getRandom().nextInt(MAX_BRAND - MIN_BRAND + 1));
            GsBericht.stuur(p, "gui.guhs.guhscape.bos.vuur.brandt");
            GsSkills.geefXp(p, GsSkill.VUURMAKEN, blok.xp);
            l.kijkNaar(Vec3.atCenterOf(tile));
            return Stand.KLAAR;
        }
    }
}
