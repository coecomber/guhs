package nl.juiced.guhs.feature.vadsrijk.zone8.bazen;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/** Where the field bosses of zone 8 live. The numbers of the world slice win ({@link Z8WereldPlekken}); y is taken from the ground. */
public final class Z8BazenPlekken {
    /** The bare round hill (36 blocks free of trees). */
    public static final BlockPos REUS = plek("z8_reus", new BlockPos(5140, 84, -770));
    /** The meadow between the Reus and the Drakenpension where Gloei sits with his sheep (asked for at the world slice). */
    public static final BlockPos DRAAK = plek("z8_draak", new BlockPos(5236, 74, -726));
    public static final BlockPos KAMER3 = plek("z8_pension_kamer3", new BlockPos(5338, 74, -766));
    public static final int REUS_STRAAL = 24, DRAAK_STRAAL = 19;

    private Z8BazenPlekken() {
    }

    private static BlockPos plek(String id, BlockPos reserve) {
        BlockPos b = Z8WereldPlekken.ALLE.get(id);
        return b != null ? b : reserve;
    }

    /** The same column on the ground (the spot's own y when the chunk is not there). */
    public static BlockPos opDeGrond(@Nullable ServerLevel sl, BlockPos b) {
        if (sl == null || !sl.isLoaded(b)) {
            return b;
        }
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ());
        return y <= sl.getMinY() + 1 || Math.abs(y - b.getY()) > 24 ? b : b.atY(y);
    }
}
