package nl.juiced.guhs.feature.vadsrijk.zone9.bazen;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;

/**
 * Where the Wolf lives: the free field (radius 12) in front of the three houses, and the house he lies down behind. The world slice's
 * spots win (poi9 writes the builders' anchors: {@code z9_03_veldbaas}, {@code z9_03_wolf_duik}), else the anchors of sprookje_03 as
 * built by geb3; y is taken from the ground.
 */
public final class Z9BazenPlekken {
    public static final BlockPos WOLF = plek(new BlockPos(5792, 102, -1240), "z9_03_veldbaas", "z9_bigguhs_veldbaas");
    public static final BlockPos DUIK = plek(new BlockPos(5797, 102, -1260), "z9_03_wolf_duik", "z9_bigguhs_wolf_duik");
    /** (The cross of the niesbaan is 13.04 away: who plays there is not in the fight.) */
    public static final int WOLF_STRAAL = 13;

    private Z9BazenPlekken() {
    }

    private static BlockPos plek(BlockPos reserve, String... ids) {
        for (String id : ids) {
            BlockPos b = Z9WereldPlekken.plek(id);
            if (b != null) {
                return b;
            }
        }
        return reserve;
    }

    /** The same column on the ground (the spot's own y when the chunk is not there). */
    public static BlockPos opDeGrond(@Nullable ServerLevel sl, BlockPos b) {
        if (sl == null || !sl.isLoaded(b)) {
            return b;
        }
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ());
        return y <= sl.getMinY() + 1 || Math.abs(y - b.getY()) > 24 ? b : b.atY(y);
    }

    /** The floor at this column, a few blocks up or down. */
    public static Vec3 opVloer(ServerLevel sl, Vec3 v) {
        for (int dy = 4; dy >= -5; dy--) {
            BlockPos b = BlockPos.containing(v.x, v.y + dy, v.z);
            if (!sl.getBlockState(b.below()).getCollisionShape(sl, b.below()).isEmpty() && sl.getBlockState(b).getCollisionShape(sl, b).isEmpty()) {
                return new Vec3(v.x, b.getY(), v.z);
            }
        }
        return v;
    }
}
