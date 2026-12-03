package nl.juiced.guhs.feature.vadsrijk.zone10.hallen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10 hall 4 "Het Vergeten Rijk" (slice hal4). The hall itself is map tiles ({@code tools/vadsrijk/zone10/hal_4.py}, anchors in
 * {@code plekken/hal4.json}); this class only knows the look of the heel door. The door of Koning Ikwil III's heel
 * ({@code zone10_hiel}, the contract's per-player door in {@code Z10Barrieres}) is free air in the tiles; while it is shut for the
 * viewer ({@code Z10Ids.VLAG_HIEL} not set) {@code client.Z10Hal4Client} draws a stone door in the middle of the door box: 3 wide,
 * 3 high, across the passage (the passage runs north-south through the box).
 */
public final class Z10Hal4 {
    public static final String HIEL = "zone10_hiel";
    /** The stone door (the middle cell a carved boss). */
    public static final BlockState DEUR = Blocks.DEEPSLATE_TILES.defaultBlockState();
    public static final BlockState DEUR_MIDDEN = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
    /** Drawn only within this many blocks (horizontal) of the heel. */
    public static final int BIJ = 64;

    private Z10Hal4() {
    }

    /** The door cells and their look (empty when the anchor is missing). */
    public static Map<BlockPos, BlockState> deur() {
        BlockPos h = Z10WereldPlekken.plek(HIEL);
        Map<BlockPos, BlockState> uit = new LinkedHashMap<>();
        if (h == null) {
            return uit;
        }
        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                uit.put(h.offset(dx, dy, 0), dx == 0 && dy == 1 ? DEUR_MIDDEN : DEUR);
            }
        }
        return uit;
    }

    /** The hall-4 anchors that must lie in hall 4 (Z10Hal4GameTests). */
    public static final List<String> ANKERS = List.of("zone10_hiel", "zone10_trap_onder", "zone10_koningslaan", "zone10_eerste_koning",
            "zone10_kampvuur_koningsvuur", "zone10_keukentje", "zone10_krijtje", "zone10_voorraadkamer", "zone10_schat_voorraadkamer",
            "zone10_lege_sokkel", "zone10_wachthuisje", "zone10_lessenaar", "zone10_schaal", "zone10_echospel", "zone10_oude_poort_1",
            "zone10_oude_poort_2", "zone10_oude_poort_3", "zone10_koningsvoet_1", "zone10_koningsvoet_2", "zone10_koningsvoet_3",
            "zone10_koningsvoet_4", "zone10_koningsvoet_5", "zone10_koningsvoet_6", "zone10_steentje_10", "zone10_steentje_11",
            "zone10_steentje_12", "zone10_nogsteeds", "zone10_stoffer", "zone10_galmvijf", "zone10_bikkel_rijk");
}
