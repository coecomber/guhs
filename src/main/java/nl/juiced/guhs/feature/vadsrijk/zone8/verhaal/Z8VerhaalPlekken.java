package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Zone 8: where the story's people and things are (slice verhaal; the GENERATED part by tools/vadsrijk/zone8/verhaalplek8.py once the
 * map exists). Empty (z8-contract). Places of the world itself: {@link Z8WereldPlekken#plek}, by id.
 */
public final class Z8VerhaalPlekken {
    public static final Map<String, BlockPos> NPC = new LinkedHashMap<>(), POI = new LinkedHashMap<>(), KNUFFEL = new LinkedHashMap<>(), BRIEF = new LinkedHashMap<>(),
            VONDST = new LinkedHashMap<>();
    /** The 3 secret treasures (npc.SchatKistjes places their chests). */
    public static final Map<String, BlockPos> SCHAT = new LinkedHashMap<>();
    public static final List<String> UITKIJK_IDS = List.of();

    private Z8VerhaalPlekken() {
    }

    /** Is this point in zone 8? (the only zone test; never an own box) */
    public static boolean zone8(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == VadsrijkZones.Zone.Z8;
    }

    /** A story place by id: the story's own, else the world's. */
    @Nullable
    public static BlockPos poi(String id) {
        BlockPos b = POI.get(id);
        return b != null ? b : Z8WereldPlekken.plek(id);
    }
}
