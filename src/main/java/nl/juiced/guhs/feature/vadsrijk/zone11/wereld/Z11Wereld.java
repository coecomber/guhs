package nl.juiced.guhs.feature.vadsrijk.zone11.wereld;

import java.util.List;

import javax.annotation.Nullable;

/**
 * Het Vadsrijk zone 11 "Het Keizerrijk", the land (slice land). The ground, walls, Burcht and Schaal are in the map tiles
 * (tools/vadsrijk/zone11/maak11.py), the places/areas/walls in data/guhs/vadsrijk/zone11/plekken/land.json (read by Z11WereldPlekken).
 * The areas go into kern Gebieden through {@code zone11.Z11Contract} (not here). Biomes: every area names its own (land.json: the
 * Burcht and the Schaal "keizerrijk_schaal", the rest "keizerrijk"; json's data/guhs/worldgen/biome/vadsrijk_keizerrijk*.json).
 */
public final class Z11Wereld {
    /** The zone's biome ids (without "vadsrijk_"), appended to VadsrijkBiomen.IDS; the areas name theirs (default "keizerrijk"). */
    public static final List<String> BIOMEN = List.of("keizerrijk", "keizerrijk_schaal");

    private Z11Wereld() {
    }

    /** The zone-11 biome id at block x/z, or null outside the zone / while its biomes do not exist yet (VadsrijkBiomen asks). */
    @Nullable
    public static String biome(int x, int z) {
        if (BIOMEN.isEmpty()) {
            return null;
        }
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(x + 0.5, z + 0.5);
        return g != null && BIOMEN.contains(g.biome()) ? g.biome() : null;
    }
}
