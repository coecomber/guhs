package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;

/**
 * Zone 9: where the story's people and things are (slice verhaal; the GENERATED part by tools/vadsrijk/zone9/verhaalplek9.py once the map
 * exists). Empty (z9-contract). Places of the world itself: {@link Z9WereldPlekken#plek}, by id.
 */
public final class Z9VerhaalPlekken {
    public static final Map<String, BlockPos> NPC = new LinkedHashMap<>(), POI = new LinkedHashMap<>(), STROOK = new LinkedHashMap<>(), BRIEF = new LinkedHashMap<>(),
            VONDST = new LinkedHashMap<>();
    /** The 3 secret treasures (npc.SchatKistjes places their chests). */
    public static final Map<String, BlockPos> SCHAT = new LinkedHashMap<>();
    public static final List<String> UITKIJK_IDS = List.of();

    private Z9VerhaalPlekken() {
    }

    /** Is this point in zone 9? (the only zone test; never an own box) */
    public static boolean zone9(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == VadsrijkZones.Zone.Z9;
    }

    /** A story place by id: the story's own, else the world's. */
    @Nullable
    public static BlockPos poi(String id) {
        BlockPos b = POI.get(id);
        return b != null ? b : Z9WereldPlekken.plek(id);
    }
}
