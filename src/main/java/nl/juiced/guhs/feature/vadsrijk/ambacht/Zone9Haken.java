package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;

/**
 * Zone 9 Het Opengeslagen Boek: its gathering spots (slice leven fills this, z9-contract; example: {@link Zone7Haken}; VERHAAL9 6.4).
 * Level 60-80, tier 6/7 materials, no T8, no boss core of its own, cap 80; zone number 9 ({@code AmbachtPlekken.plek(9, id)} =
 * Z9WereldPlekken). Never on a letter, never inside De Boekenlegger.
 */
public final class Zone9Haken {
    public static final List<Zone7Haken.Plek> PLEKKEN = List.of();

    private Zone9Haken() {
    }

    /** Once, at registration (AmbachtVerhaal). */
    static void registreer() {
    }
}
