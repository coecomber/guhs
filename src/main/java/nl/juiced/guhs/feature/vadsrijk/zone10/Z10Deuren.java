package nl.juiced.guhs.feature.vadsrijk.zone10;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/**
 * z10-contract: the door register of De Holle Berg (as {@code Z8Deuren} / {@code Z9Deuren}). Every wall, gate, hatch, rubble or grate that
 * closes off a space is one row: what opens it, for whom, the box it fills. A row with an {@code open} test is a PER-PLAYER door: the box
 * stays free air in the tiles, the slice draws the closed look per viewer (Z10Stand.Client), and {@link Z10Barrieres} puts back every
 * player who stands in the box while it is not open for him (back to where he was; without a known spot: to the nearest {@code uit}).
 * Nothing in the berg opens or closes for others. Register from your own slice's registry class; the contract registers its five
 * ({@link Z10Barrieres#registreer}). Ids {@code zone10_}.
 */
public final class Z10Deuren {
    /**
     * @param van/tot the box of the blocks (inclusive, world)
     * @param opent   what opens it, in words a tester can do ("zone10:puin in hq04", "in de smokkelboot")
     * @param open    null: an ordinary door (blocks, for everyone; then it must close again); else per player: may he pass?
     * @param uit     where someone who is in it without being allowed goes when nothing better is known (logged in there); nearest wins
     */
    public record Deur(String id, BlockPos van, BlockPos tot, String opent, @Nullable Predicate<ServerPlayer> open, List<BlockPos> uit) {
        public boolean bevat(double x, double y, double z) {
            return x >= van.getX() && x < tot.getX() + 1 && y >= van.getY() && y < tot.getY() + 1 && z >= van.getZ() && z < tot.getZ() + 1;
        }

        public boolean perSpeler() {
            return open != null;
        }
    }

    private static final List<Deur> LIJST = new CopyOnWriteArrayList<>();

    private Z10Deuren() {
    }

    /** (a copy) */
    public static List<Deur> alle() {
        return new ArrayList<>(LIJST);
    }

    @Nullable
    public static Deur van(String id) {
        for (Deur d : LIJST) {
            if (d.id().equals(id)) {
                return d;
            }
        }
        return null;
    }

    public static void voeg(String id, BlockPos van, BlockPos tot, String opent, @Nullable Predicate<ServerPlayer> open, List<BlockPos> uit) {
        if (!id.startsWith("zone10_")) {
            throw new IllegalArgumentException("Z10Deuren: " + id);
        }
        if (LIJST.stream().anyMatch(d -> d.id().equals(id))) {
            throw new IllegalStateException("Z10Deuren: " + id + " twice");
        }
        LIJST.add(new Deur(id, van, tot, opent, open, List.copyOf(uit)));
    }

    /** The per-player door at x/y/z that is shut for this player, or null. */
    @Nullable
    public static Deur dichtVoor(ServerPlayer p, double x, double y, double z) {
        for (Deur d : LIJST) {
            if (d.open() != null && d.bevat(x, y, z) && !d.open().test(p)) {
                return d;
            }
        }
        return null;
    }
}
