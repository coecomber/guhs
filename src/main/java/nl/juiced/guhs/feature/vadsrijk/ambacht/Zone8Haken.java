package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;

/**
 * Zone 8 Het Ridderrijk: its gathering spots (slice leven fills this, z8-contract; example: {@link Zone7Haken}). Level 60-80, tier 6/7
 * materials, no T8, no boss core of its own, cap 80; zone number 8 ({@code AmbachtPlekken.plek(8, id)} = Z8WereldPlekken). Never
 * inside a town and never in or under the water of the moving swans.
 */
public final class Zone8Haken {
    public static final List<Zone7Haken.Plek> PLEKKEN = List.of();

    private Zone8Haken() {
    }

    /** Once, at registration (AmbachtVerhaal). */
    static void registreer() {
    }
}
