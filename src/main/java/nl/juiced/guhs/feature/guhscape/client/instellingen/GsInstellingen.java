package nl.juiced.guhs.feature.guhscape.client.instellingen;

// STUB golf3: de lead verwijdert dit bij het samenvoegen (eigenaar: agent instellingen; de echte klasse vervangt deze)

/**
 * STUB of the Guhscape settings API (contract golf 3): every key gives its default back. The real class (agent instellingen)
 * keeps the player's choices.
 */
public final class GsInstellingen {
    private GsInstellingen() {
    }

    public static boolean aan(String sleutel, boolean standaard) {
        return standaard;
    }

    public static int getal(String sleutel, int standaard) {
        return standaard;
    }
}
