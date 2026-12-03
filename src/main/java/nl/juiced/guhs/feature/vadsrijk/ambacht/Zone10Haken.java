package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 10 De Holle Berg: its gathering spots (slice leven fills this, z10-contract; example: {@link Zone9Haken}; BOUWPLAN10 3.3).
 * Cap 80 (BESLOTEN B1): level 60-80, tier 6/7 materials, no T8, no boss core of its own (the bosses give the Raderkern); zone number 10
 * ({@code AmbachtPlekken.plek(10, id)} = Z10WereldPlekken). Never in a town, on the rails, on a walking route, on a statue or off a terrace;
 * the only spot outside is the beekeeping at the foot. Teachers: npc ids {@code zone10_leermeester_*} (Zone7Haken.werkplaats).
 */
public final class Zone10Haken {
    public static final int ZONE = 10;
    public static final List<Zone7Haken.Plek> PLEKKEN = List.of();

    private Zone10Haken() {
    }

    /** A spot of zone 10 by id (leven's own anchors may come first; else the world's). */
    @Nullable
    public static BlockPos plek(String id) {
        return nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken.plek(id);
    }

    /** The craft screens do not show zone 10 while the server keeps it closed. */
    static boolean verborgen(int zone) {
        return zone == ZONE && ZonePoort.open() < ZONE;
    }

    /** Once, at registration (AmbachtVerhaal). */
    static void registreer() {
    }
}
