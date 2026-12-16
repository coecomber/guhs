package nl.juiced.guhs.feature.guhscape.wereldbeeld;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongToIntFunction;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.Tags;

/**
 * Guhscape wereldbeeld, daken verbergen: THE rule of what is hidden (pure, no client classes, so game tests can check it). The
 * client's {@code GsDaken} uses it for the mesh (what is drawn) and {@link Zicht} for the pickers (what is clickable): the same
 * rule, so a block that is not drawn is never hit by the mouse either (golf 5 invoer).
 * <p>A setting {@code s} ({@link #maak}) is the cut (first hidden y) and two switches: bit 1 = daken (every built block above the
 * cut), bit 2 = boomkruinen (leaves above the cut). Terrain, liquids and upright tree trunks are never hidden; a plant is hidden
 * when the block under it is.
 */
public final class GsDakRegel {
    public static final byte GEWOON = 0, TERREIN = 1, BLAD = 2, STAM = 3, PLANT = 4, LEEG = 5;
    private static final BlockState LUCHT = Blocks.AIR.defaultBlockState();
    /** Kinds of block, cached per state (the mesh threads ask for millions of blocks; only those above the cut get here). */
    private static final ConcurrentHashMap<BlockState, Byte> SOORT = new ConcurrentHashMap<>();

    private GsDakRegel() {
    }

    public static int maak(int snede, boolean daken, boolean kruinen) {
        return ((snede + 4096) << 2) | (daken ? 1 : 0) | (kruinen ? 2 : 0);
    }

    /** The first hidden y of a setting. */
    public static int snede(int s) {
        return (s >> 2) - 4096;
    }

    /** Forget the cached kinds (another level / server: tags may differ). */
    public static void wis() {
        SOORT.clear();
    }

    public static byte soort(BlockState st) {
        Byte b = SOORT.get(st);
        if (b == null) {
            b = bepaal(st);
            SOORT.put(st, b);
        }
        return b;
    }

    private static byte bepaal(BlockState st) {
        if (st.isAir()) {
            return LEEG;
        }
        if (st.getBlock() instanceof LiquidBlock) {
            return TERREIN;
        }
        if (st.is(BlockTags.LEAVES)) {
            return BLAD;
        }
        if (st.is(BlockTags.OVERWORLD_NATURAL_LOGS) && st.hasProperty(BlockStateProperties.AXIS)
                && st.getValue(BlockStateProperties.AXIS) == Direction.Axis.Y) {
            return STAM;
        }
        if (st.is(BlockTags.DIRT) || st.is(BlockTags.SAND) || st.is(BlockTags.BASE_STONE_OVERWORLD) || st.is(BlockTags.BASE_STONE_NETHER)
                || st.is(BlockTags.SUBSTRATE_OVERWORLD) || st.is(BlockTags.ICE) || st.is(BlockTags.MOSS_BLOCKS) || st.is(Tags.Blocks.ORES)
                || st.is(Tags.Blocks.GRAVELS) || st.is(Blocks.SNOW_BLOCK) || st.is(Blocks.POWDER_SNOW) || st.is(Blocks.CLAY)
                || st.is(Blocks.SANDSTONE) || st.is(Blocks.RED_SANDSTONE) || st.is(Blocks.FARMLAND) || st.is(Blocks.DIRT_PATH)
                || st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.MYCELIUM) || st.is(Blocks.PODZOL)) {
            return TERREIN;
        }
        if (st.getBlock() instanceof VegetationBlock || st.getBlock() instanceof SugarCaneBlock || st.getBlock() instanceof CactusBlock
                || st.is(Blocks.SNOW) || st.is(BlockTags.REPLACEABLE_BY_TREES)) {
            return PLANT;
        }
        return GEWOON;
    }

    /**
     * Is this block hidden with setting {@code s}? {@code g} must answer the neighbours the same way (hidden = air): a plant is
     * hidden when the block under it is.
     */
    public static boolean verborgen(BlockGetter g, BlockPos pos, BlockState st, int s) {
        if (s == 0 || pos.getY() < snede(s)) {
            return false;
        }
        return switch (soort(st)) {
            case GEWOON -> (s & 1) != 0;
            case BLAD -> (s & 2) != 0;
            case PLANT -> (s & 1) != 0 && g.getBlockState(pos.below()).isAir();
            default -> false;
        };
    }

    /**
     * The world as the player sees it, for rays and lookups (the pickers, the tooltip, entities on hidden floors): a hidden block is
     * air. {@code sigVan} gives the setting per chunk section (the client: the setting that section was last meshed with, so the
     * mouse matches what is DRAWN); everything from {@code plafond} up is air too (under a cave ceiling the camera sits in the rock,
     * see GsPicker; {@link Integer#MAX_VALUE} = no ceiling).
     */
    public static final class Zicht implements BlockGetter {
        private final BlockGetter level;
        private final LongToIntFunction sigVan;
        private final int plafond;
        private long laatsteSectie = Long.MIN_VALUE;
        private int laatsteSig;

        public Zicht(BlockGetter level, LongToIntFunction sigVan, int plafond) {
            this.level = level;
            this.sigVan = sigVan;
            this.plafond = plafond;
        }

        /** One setting everywhere. */
        public Zicht(BlockGetter level, int s, int plafond) {
            this(level, k -> s, plafond);
        }

        /** The setting of the section this block is in (the last section is remembered: a ray walks through few). */
        private int sig(BlockPos pos) {
            long k = SectionPos.asLong(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getY()),
                    SectionPos.blockToSectionCoord(pos.getZ()));
            if (k != laatsteSectie) {
                laatsteSectie = k;
                laatsteSig = sigVan.applyAsInt(k);
            }
            return laatsteSig;
        }

        /** Is this block see-through for the mouse (hidden, or above the cave ceiling)? */
        public boolean verborgen(BlockPos pos) {
            return verborgen(pos, level.getBlockState(pos));
        }

        private boolean verborgen(BlockPos pos, BlockState st) {
            if (pos.getY() >= plafond) {
                return true;
            }
            if (st.isAir()) {
                return false;
            }
            int s = sig(pos);
            return GsDakRegel.verborgen(this, pos, st, s);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState st = level.getBlockState(pos);
            return verborgen(pos, st) ? LUCHT : st;
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        @Nullable
        public BlockEntity getBlockEntity(BlockPos pos) {
            return getBlockState(pos).isAir() ? null : level.getBlockEntity(pos);
        }

        @Override
        public int getHeight() {
            return level.getHeight();
        }

        @Override
        public int getMinY() {
            return level.getMinY();
        }
    }
}
