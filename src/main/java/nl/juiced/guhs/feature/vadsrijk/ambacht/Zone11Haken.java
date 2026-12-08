package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 11 Het Keizerrijk: its gathering spots (slice leven fills this, z11-contract; example: {@link Zone10Haken}; BOUWPLAN11 3.3).
 * Cap 80 (BESLOTEN B7): level 60-80, tier 6/7 materials, no T8, no boss core of its own (the bosses give the Raderkern); zone number 11
 * ({@code AmbachtPlekken.plek(11, id)} = Z11WereldPlekken). Never in a town or rest area, on a walking route, on a Vadsleiding, within
 * MARGE of the villages. Teachers: npc ids {@code zone11_leermeester_*} (Zone7Haken.werkplaats).
 */
public final class Zone11Haken {
    public static final int ZONE = 11;
    public static final List<Zone7Haken.Plek> PLEKKEN = List.of();

    private Zone11Haken() {
    }

    /** A spot of zone 11 by id (leven's own anchors may come first; else the world's). */
    @Nullable
    public static BlockPos plek(String id) {
        return nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken.plek(id);
    }

    /** The craft screens do not show zone 11 while the server keeps it closed. */
    static boolean verborgen(int zone) {
        return zone == ZONE && ZonePoort.open() < ZONE;
    }

    /** Once, at registration (AmbachtVerhaal). */
    static void registreer() {
    }
}
