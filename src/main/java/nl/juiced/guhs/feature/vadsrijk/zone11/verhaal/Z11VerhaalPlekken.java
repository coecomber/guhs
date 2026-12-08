package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11: where the story's people and things are (slice verhaal). Empty (z11-contract). Places of the world itself:
 * {@link Z11WereldPlekken#plek}, by id (the treasures' anchors are there already: Z11Ids.SCHATTEN).
 */
public final class Z11VerhaalPlekken {
    public static final Map<String, BlockPos> NPC = new LinkedHashMap<>(), POI = new LinkedHashMap<>(), BRIEF = new LinkedHashMap<>(),
            VONDST = new LinkedHashMap<>();
    /** The 5 secret treasures (npc.SchatKistjes places their chests): the verhaal slice fills it (ids Z11Ids.SCHATTEN). */
    public static final Map<String, BlockPos> SCHAT = new LinkedHashMap<>();
    public static final List<String> UITKIJK_IDS = List.of();

    private Z11VerhaalPlekken() {
    }

    /** Is this point in zone 11? (the only zone test; never an own box) */
    public static boolean zone11(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == VadsrijkZones.Zone.Z11;
    }

    /** A story place by id: the story's own, else the world's. */
    @Nullable
    public static BlockPos poi(String id) {
        BlockPos b = POI.get(id);
        return b != null ? b : Z11WereldPlekken.plek(id);
    }
}
