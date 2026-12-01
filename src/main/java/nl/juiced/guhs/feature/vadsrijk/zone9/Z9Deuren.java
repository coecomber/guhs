package nl.juiced.guhs.feature.vadsrijk.zone9;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.core.BlockPos;

/**
 * z9-contract: the door register, the same as {@code Z8Deuren}, only for zone 9. Every wall, gate, hatch or barrier that closes off a
 * space is one row: what opens it, for whom, and the box it fills (the hedge of Doornguhsje, the shop's only door, the shaft). Register
 * from your own slice's registry class. In zone 9 nothing in the world opens or closes for others: {@code perSpeler} is nearly always true.
 */
public final class Z9Deuren {
    /**
     * @param van/tot the box of the blocks (inclusive, world)
     * @param opent what opens it, in words a tester can do ("z9:heg drie keer", "klik op de deur")
     * @param perSpeler true: only open for that player (client-side / teleport); false: for everyone (then it must close again)
     */
    public record Deur(String id, BlockPos van, BlockPos tot, String opent, boolean perSpeler) {
    }

    private static final List<Deur> LIJST = new CopyOnWriteArrayList<>();

    private Z9Deuren() {
    }

    /** (a copy) */
    public static List<Deur> alle() {
        return new ArrayList<>(LIJST);
    }

    public static void voeg(String id, BlockPos van, BlockPos tot, String opent, boolean perSpeler) {
        if (!id.startsWith("z9_")) {
            throw new IllegalArgumentException("Z9Deuren: " + id);
        }
        if (LIJST.stream().anyMatch(d -> d.id().equals(id))) {
            throw new IllegalStateException("Z9Deuren: " + id + " twice");
        }
        LIJST.add(new Deur(id, van, tot, opent, perSpeler));
    }
}
