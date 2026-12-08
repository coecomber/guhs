package nl.juiced.guhs.feature.vadsrijk.zone11.wereld;

import java.util.List;

import javax.annotation.Nullable;

/**
 * Het Vadsrijk zone 11 "Het Keizerrijk", the land (z11-contract STUB; the land slice owns {@code zone11.wereld} except Z11WereldPlekken:
 * take yours over this one when you merge 126-z11, keep {@link #BIOMEN} and {@link #biome}). The areas go into kern Gebieden through
 * {@code zone11.Z11Contract} (not here); the tiles come from tools/vadsrijk/zone11 (land) and the land1..4 slices.
 */
public final class Z11Wereld {
    /**
     * The zone's biome ids (without "vadsrijk_"), appended to VadsrijkBiomen.IDS. EMPTY until the land slice adds the biome json's
     * (data/guhs/worldgen/biome/vadsrijk_keizerrijk*.json; the areas name theirs, default "keizerrijk"); then {@link #biome} answers.
     */
    public static final List<String> BIOMEN = List.of();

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
