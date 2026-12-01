package nl.juiced.guhs.feature.vadsrijk.zone8.kerker;

import java.util.Optional;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import nl.juiced.guhs.Guhs;

/**
 * De Kroonruine's rooms: normally in the zone's tiles (the world slice calls tools/vadsrijk/zone8/kroonkerker.py); when the marker block
 * is missing the game places the very same blocks itself from the template (once; also the gametests and {@code z8kerker bouw}).
 */
public final class KroonBouw {
    public static final Identifier TEMPLATE = Guhs.id("vadsrijk/zone8/kroonruine");

    private KroonBouw() {
    }

    public static boolean gebouwd(ServerLevel sl) {
        sl.getChunk(Z8KerkerPlekken.MARKER);
        return sl.getBlockState(Z8KerkerPlekken.MARKER).is(Blocks.CHISELED_TUFF_BRICKS);
    }

    /** Places the dungeon when it is not there ({@code opnieuw}: anyway). Returns true when it placed it. */
    public static boolean bouw(ServerLevel sl, boolean opnieuw) {
        if (!opnieuw && gebouwd(sl)) {
            return false;
        }
        Optional<StructureTemplate> t = sl.getStructureManager().get(TEMPLATE);
        if (t.isEmpty()) {
            com.mojang.logging.LogUtils.getLogger().warn("Z8-KERKER: template {} missing", TEMPLATE);
            return false;
        }
        var hoek = Z8KerkerPlekken.SJABLOON;
        var maat = t.get().getSize();
        for (int cx = hoek.getX() >> 4; cx <= (hoek.getX() + maat.getX()) >> 4; cx++) {
            for (int cz = hoek.getZ() >> 4; cz <= (hoek.getZ() + maat.getZ()) >> 4; cz++) {
                sl.getChunk(cx, cz);
            }
        }
        BoundingBox doos = new BoundingBox(hoek.getX(), hoek.getY(), hoek.getZ(), hoek.getX() + maat.getX() - 1, hoek.getY() + maat.getY() - 1,
                hoek.getZ() + maat.getZ() - 1);
        StructurePlaceSettings s = new StructurePlaceSettings().setBoundingBox(doos).setIgnoreEntities(true).setKnownShape(true);
        t.get().placeInWorld(sl, hoek, hoek, s, sl.getRandom(), 2);
        com.mojang.logging.LogUtils.getLogger().info("Z8-KERKER: De Kroonruine placed at {} ({})", hoek.toShortString(), maat.toShortString());
        return true;
    }
}
