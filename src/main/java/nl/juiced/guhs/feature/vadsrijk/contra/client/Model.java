package nl.juiced.guhs.feature.vadsrijk.contra.client;

import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraBlokEntity;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraSoort;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * VW-CONTRA: the client look of one kind of machine. {@link #bouw} makes its meshes once (again only after a resource reload);
 * {@link #teken} poses them every frame from the world clock ({@link Staat#t}); {@link #tik} (client tick, only when the player
 * is near) adds the few particles and sounds.
 */
abstract class Model {
    private Object set;

    final void zorg() {
        Object s = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        if (s != set) {
            set = s;
            bouw();
        }
    }

    abstract void bouw();

    abstract void teken(Tekenaar t, Staat s);

    void tik(Staat s, ClientLevel level) {
    }

    /** Everything the models need to know about one anchor this frame. */
    static final class Staat {
        ContraSoort soort;
        Direction facing = Direction.SOUTH;
        BlockPos pos = BlockPos.ZERO;
        /** Seconds on the world clock (shared by every player; wraps once per real day). */
        float t;
        /** Time of day 0..24000 (0 = sunrise). */
        float dag;
        /** Per-anchor offset (seconds) so twins don't move in lockstep. */
        float fase;
        int licht;
        float afstand;
        final int[] vulling = new int[ContraBlokEntity.TORENS];
        /** The camera in the machine's own (facing south) frame. */
        final Vector3f kijk = new Vector3f();
        ContraBlokEntity be;
        /** Z7-STAD: in silence for this player (frozen, no glow; zone7.stad.client.StadClient decides). */
        boolean stil;

        float yaw() {
            return -facing.toYRot();
        }

        /** Local (facing south, origin = bottom centre of the anchor) to world. */
        Vec3 wereld(float x, float y, float z) {
            double a = Math.toRadians(yaw()), c = Math.cos(a), sn = Math.sin(a);
            return new Vec3(pos.getX() + 0.5 + x * c + z * sn, pos.getY() + y, pos.getZ() + 0.5 - x * sn + z * c);
        }
    }

    // ---- helpers for the models ---------------------------------------------------------------------------------------------

    static final BlockState CU = Blocks.WAXED_CUT_COPPER.defaultBlockState();
    static final BlockState CUB = Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
    static final BlockState CUO = Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
    static final BlockState CUOB = Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState();
    static final BlockState CUW = Blocks.WAXED_WEATHERED_CUT_COPPER.defaultBlockState();
    static final BlockState ROOSTER = Blocks.WAXED_COPPER_GRATE.defaultBlockState();
    static final BlockState GOUD = Blocks.GOLD_BLOCK.defaultBlockState();
    static final BlockState GEEL = Blocks.YELLOW_CONCRETE.defaultBlockState();
    static final BlockState ROZE = Blocks.PINK_WOOL.defaultBlockState();
    static final BlockState ROZE_BETON = Blocks.PINK_CONCRETE.defaultBlockState();
    static final BlockState MAGENTA = Blocks.MAGENTA_CONCRETE.defaultBlockState();
    static final BlockState ZWART = Blocks.BLACK_CONCRETE.defaultBlockState();
    static final BlockState WIT = Blocks.WHITE_CONCRETE.defaultBlockState();
    static final BlockState WOL = Blocks.WHITE_WOOL.defaultBlockState();
    static final BlockState GLAS = Blocks.GLASS.defaultBlockState();
    static final BlockState ROZE_GLAS = Blocks.PINK_STAINED_GLASS.defaultBlockState();
    static final BlockState IJS = Blocks.PACKED_ICE.defaultBlockState();
    static final BlockState OOG = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    static final BlockState PAREL = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
    static final BlockState LANTAARN = Blocks.LANTERN.defaultBlockState();
    static final BlockState EIK = Blocks.OAK_PLANKS.defaultBlockState();
    static final BlockState DONKER = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    static final BlockState BLAUW_GLAS = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
    static final BlockState TERRA = Blocks.ORANGE_TERRACOTTA.defaultBlockState();
    static final BlockState GROEN = Blocks.LIME_CONCRETE.defaultBlockState();

    /** Vads glow colours (ARGB, alpha = strength in the additive glow). */
    static final int VADS = 0xFFFF5FC8, VADS_ZACHT = 0x90FF7AD2, VADS_WIT = 0xFFFFD8F2, VADS_SCHEMER = 0x40FF6EC8;

    static int alfa(int k, float a) {
        return ARGB.color(Math.max(0, Math.min(255, (int) (ARGB.alpha(k) * a))), ARGB.red(k), ARGB.green(k), ARGB.blue(k));
    }

    static Voxels vox() {
        return new Voxels();
    }

    /** Smooth 0..1..0 step (ease in-out). */
    static float zacht(float x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }

    /** A stable pseudo-random 0..1 from an int. */
    static float hash(int i) {
        int h = i * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA77;
        h ^= h >>> 13;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    static boolean dichtbij(Staat s, ClientLevel level, double r) {
        var p = Minecraft.getInstance().player;
        return p != null && p.level() == level && s.wereld(0, 0, 0).distanceToSqr(p.position()) < r * r;
    }
}
