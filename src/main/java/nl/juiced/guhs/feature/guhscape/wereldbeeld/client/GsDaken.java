package nl.juiced.guhs.feature.guhscape.wereldbeeld.client;

import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.Tags;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;

/**
 * Guhscape, golf 3 wereldbeeld: <b>daken verbergen</b> (the genre's "hide roofs", client). Everything above your own storey is
 * not drawn and not clickable; the ground you walk on and the terrain (hills, rock, sand, water, plants on them) never are.
 * <p><b>The storey ("etage")</b> is a fixed grid: storeys of {@link #HOOGTE} blocks, the ground floor of Knabbelstede (floor
 * block y 63, feet 64-65, walls 64-68, roofs from 69) is storey 0. Storey e has its feet at y 62+6e .. 67+6e and hides from
 * {@code snede = 69 + 6e} up: on the street the roofs and the castle's battlements go, the walls stay; up a staircase to an upper
 * floor (feet 68+) the cut moves to 75, so that floor stays visible. A fixed grid (not "your feet + n") means the same place
 * always looks the same, and small steps (a stair onto the bridge, the courtyard one up) never change anything.
 * <b>Indoors</b> ({@link #binnen}: a ceiling over you) the cut drops to your feet + {@link #BINNEN}, so only two rows of wall
 * stay: from the slanted camera a full-height front wall would hide your guh inside the room.
 * <p><b>What is hidden</b> above the cut ({@link #verborgen}): with {@code daken.verbergen} every block that is not terrain
 * (dirt/grass/stone/sand/gravel/ores/snow/ice/clay/natural sandstone, any liquid) and not a tree, plus plants that stood on
 * something hidden; with {@code daken.boomkruinen} the leaves of trees too (trunks always stay: you chop them).
 * <p><b>How</b> (render): a mixin on {@code RenderSectionRegion.getBlockState} (the snapshot a chunk section is meshed from)
 * answers AIR for a hidden block, so the mesh simply has no roof; faces next to it are drawn (no see-through holes), ambient
 * occlusion and the cave-culling graph see the open space. The same mixin gives skylight 15 under a hidden roof (else the
 * opened-up rooms would be pitch dark). Every section remembers with which setting ({@link #sig}) it was meshed
 * ({@link #stempel}); {@link #tick} only marks sections dirty within {@link #STRAAL} chunks whose stamp differs from the current
 * setting, so a rebuild happens only when your storey (or a setting) changes, and only near you; sections further away follow
 * when you get near. Entities standing on hidden blocks are not drawn either ({@link #entityVerborgen}).
 * <p><b>Picking</b>: {@link #clip} is a ray through the world without the hidden blocks (GsPicker, the town's NPC picker).
 */
public final class GsDaken {
    /** The storey grid: feet y {@code BASIS .. BASIS + HOOGTE - 1} = storey 0; storey e hides from {@code BASIS + HOOGTE * (e + 1) + 1}. */
    public static final int BASIS = 62, HOOGTE = 6;
    /** How far (chunks, each way) sections are re-meshed when the setting changes. */
    public static final int STRAAL = 5;
    /** Indoors the cut is this far above your feet (two rows of wall stay), lower than the storey's own when that is higher. */
    public static final int BINNEN = 2;
    /** The section band re-meshed: from {@code snede - ONDER} (light and neighbour faces under the cut) to {@code snede + BOVEN}. */
    private static final int ONDER = 12, BOVEN = 64;
    private static final BlockState LUCHT = Blocks.AIR.defaultBlockState();

    /** The current setting: 0 = nothing hidden; else the cut and the two switches (see {@link #maak}). Read by the mesh threads. */
    private static volatile int sig;
    private static int teller;
    @Nullable
    private static ClientLevel stempelLevel;
    /** Per section (SectionPos.asLong): the setting it was last meshed with. */
    private static final ConcurrentHashMap<Long, Integer> STEMPEL = new ConcurrentHashMap<>();

    // kinds of block, cached per state (the mesh threads ask for millions of blocks; only those above the cut get here)
    private static final byte GEWOON = 0, TERREIN = 1, BLAD = 2, STAM = 3, PLANT = 4, LEEG = 5;
    private static final ConcurrentHashMap<BlockState, Byte> SOORT = new ConcurrentHashMap<>();

    private GsDaken() {
    }

    // =====================================================================================================================
    // the setting
    // =====================================================================================================================

    static int maak(int snede, boolean daken, boolean kruinen) {
        return ((snede + 4096) << 2) | (daken ? 1 : 0) | (kruinen ? 2 : 0);
    }

    /** The current setting (0 = nothing hidden). */
    public static int sig() {
        return sig;
    }

    /** The first hidden y of a setting. */
    public static int snede(int s) {
        return (s >> 2) - 4096;
    }

    /** The first hidden y now, or {@link Integer#MAX_VALUE} (nothing hidden). */
    public static int snede() {
        int s = sig;
        return s == 0 ? Integer.MAX_VALUE : snede(s);
    }

    /** The storey of a feet height. */
    public static int etage(int voetY) {
        return Math.floorDiv(voetY - BASIS, HOOGTE);
    }

    /** The first hidden y for a storey. */
    public static int snedeVoor(int etage) {
        return BASIS + HOOGTE * (etage + 1) + 1;
    }

    // =====================================================================================================================
    // what is hidden
    // =====================================================================================================================

    private static byte soort(BlockState st) {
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
     * Skylight for the mesh under a hidden roof: when nothing that is still drawn blocks the sky over this spot (looking up to
     * {@link #ONDER} + a few blocks above the cut), the spot is lit as if outdoors. {@code g} answers hidden blocks as air.
     */
    public static int lucht(BlockGetter g, BlockPos pos, int echt, int s) {
        return lucht(g, pos, echt, s, Integer.MAX_VALUE);
    }

    /** As above, looking up no higher than {@code maxY} (a mesh snapshot only holds the section and its neighbours). */
    public static int lucht(BlockGetter g, BlockPos pos, int echt, int s, int maxY) {
        if (s == 0 || echt >= 15 || (s & 3) == 0) {
            return echt;
        }
        int snede = snede(s);
        if (pos.getY() >= snede || pos.getY() < snede - ONDER) {
            return echt;
        }
        BlockPos.MutableBlockPos m = pos.mutable();
        boolean verborgenGezien = false;
        for (int y = pos.getY() + 1, tot = Math.min(snede + 24, maxY + 1); y < tot; y++) {
            m.setY(y);
            BlockState st = g.getBlockState(m);
            if (st.isAir()) {
                if (y >= snede) {
                    verborgenGezien = true;   // (air or a hidden block above the cut: we cannot tell, and need not)
                }
                continue;
            }
            if (st.getLightDampening() > 0 || st.canOcclude()) {
                return echt;
            }
        }
        return verborgenGezien ? 15 : echt;
    }

    /** Is this entity hidden (it stands on something hidden, above the cut)? Never your own guh. */
    public static boolean entityVerborgen(Entity e) {
        int s = sig;
        if (s == 0 || (s & 3) == 0) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (e == mc.player || e.getY() < snede(s)) {
            return false;
        }
        BlockPos onder = BlockPos.containing(e.getX(), e.getY() - 0.3, e.getZ());
        if (onder.getY() < snede(s)) {
            return false;   // (on a floor that is still drawn)
        }
        Blik b = new Blik(e.level(), s);
        return b.getBlockState(onder).isAir();
    }

    /** The world as the player sees it: hidden blocks are air (for rays and lookups). */
    public static BlockGetter blik(Level level) {
        return sig == 0 ? level : new Blik(level, sig);
    }

    /** {@code level.clip(ctx)}, but straight through hidden blocks. */
    public static BlockHitResult clip(Level level, ClipContext ctx) {
        return sig == 0 ? level.clip(ctx) : new Blik(level, sig).clip(ctx);
    }

    /** A level seen without its hidden blocks. */
    static final class Blik implements BlockGetter {
        private final Level level;
        private final int s;

        Blik(Level level, int s) {
            this.level = level;
            this.s = s;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState st = level.getBlockState(pos);
            return verborgen(this, pos, st, s) ? LUCHT : st;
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

    // =====================================================================================================================
    // keeping the meshes right
    // =====================================================================================================================

    /** A section is being meshed with setting {@code s} (the compile mixin). */
    public static void stempel(long sectie, int s) {
        STEMPEL.put(sectie, s);
    }

    /** Every client tick: work out the setting; re-mesh near sections whose stamp differs. */
    static void tick(boolean daken, boolean kruinen) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel lv = mc.level;
        LocalPlayer p = mc.player;
        if (lv != stempelLevel) {
            STEMPEL.clear();
            SOORT.clear();   // (tags may differ per server)
            stempelLevel = lv;
        }
        int nieuw = 0;
        if (p != null && lv != null && GsCamera.actief() && (daken || kruinen)) {
            int voet = Mth.floor(p.getY() + 1e-3);
            int snede = snedeVoor(etage(voet));
            if (daken && binnen(lv, p.getBlockX(), voet, p.getBlockZ())) {
                snede = Math.min(snede, voet + BINNEN);   // (indoors: walls cut low, else the near wall hides your guh)
            }
            nieuw = maak(snede, daken, kruinen);
        }
        int oud = sig;
        if (nieuw != oud) {
            sig = nieuw;
            ververs(p, oud, nieuw);
            ververs(p, nieuw, nieuw);
        } else if (++teller % 4 == 0 && nieuw != 0) {
            ververs(p, nieuw, nieuw);
        }
    }

    /**
     * Is the player indoors: a ceiling (something built, not leaves or terrain) within 10 blocks above at least 7 of the 9
     * columns round them? (A market stall's canopy is not a ceiling; a room, a gate passage or a staircase is.)
     */
    static boolean binnen(Level lv, int x, int voet, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int gedekt = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int y = voet + 2; y <= voet + 10; y++) {
                    if (soort(lv.getBlockState(m.set(x + dx, y, z + dz))) == GEWOON) {
                        gedekt++;
                        break;
                    }
                }
            }
        }
        return gedekt >= 7;
    }

    /** Marks the sections near the player in the band of {@code band}'s cut whose stamp is not {@code s}. */
    private static void ververs(@Nullable LocalPlayer p, int band, int s) {
        if (p == null || band == 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int snede = snede(band);
        int cx = SectionPos.blockToSectionCoord(p.getBlockX()), cz = SectionPos.blockToSectionCoord(p.getBlockZ());
        int sy0 = SectionPos.blockToSectionCoord(snede - ONDER), sy1 = SectionPos.blockToSectionCoord(snede + BOVEN);
        for (int x = cx - STRAAL; x <= cx + STRAAL; x++) {
            for (int z = cz - STRAAL; z <= cz + STRAAL; z++) {
                for (int y = sy0; y <= sy1; y++) {
                    long k = SectionPos.asLong(x, y, z);
                    Integer st = STEMPEL.get(k);
                    if (st != null && st != s) {
                        STEMPEL.put(k, s);
                        mc.levelRenderer.setSectionDirty(x, y, z);
                    }
                }
            }
        }
    }
}
