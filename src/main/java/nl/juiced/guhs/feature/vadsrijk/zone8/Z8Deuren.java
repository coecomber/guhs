package nl.juiced.guhs.feature.vadsrijk.zone8;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.core.BlockPos;

/**
 * z8-contract: the door register. Every wall, gate, hatch or barrier of zone 8 that closes off a space (world, dungeon, raid) is one
 * row: what opens it, for whom, and the box it fills. The check (BOUWPLAN 6): every closed-off space of the walking flood belongs to
 * exactly one row, the event opens the box, and it closes again. Register from your own slice's registry class.
 */
public final class Z8Deuren {
    /**
     * @param van/tot the box of the blocks (inclusive, world)
     * @param opent what opens it, in words a tester can do ("z8_hq05 actief", "klik met sleutel", "baas deurwachters verslagen")
     * @param perSpeler true: only open for that player (client-side / teleport); false: for everyone (then it must close again)
     */
    public record Deur(String id, BlockPos van, BlockPos tot, String opent, boolean perSpeler) {
    }

    public static final List<Deur> ALLE = new CopyOnWriteArrayList<>();

    private Z8Deuren() {
    }

    public static void voeg(String id, BlockPos van, BlockPos tot, String opent, boolean perSpeler) {
        if (ALLE.stream().anyMatch(d -> d.id().equals(id))) {
            throw new IllegalStateException("Z8Deuren: " + id + " twice");
        }
        ALLE.add(new Deur(id, van, tot, opent, perSpeler));
    }
}
