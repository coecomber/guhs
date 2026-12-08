package nl.juiced.guhs.feature.vadsrijk.zone11;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/**
 * z11-contract: the door register of Het Keizerrijk (as Z10Deuren). Every gate, wall, coast end, ceiling or slope that closes off a space is
 * one row: what opens it, for whom, the box it fills and (new in zone 11) an exact shape inside that box ({@link Vorm}: a turned gate, a
 * band round the Schaal, the land behind a wall). A row with an {@code open} test is a PER-PLAYER door: the blocks there stay free air or
 * the land, the slices draw the closed look per viewer (Z11Stand.Client), and {@link Z11Barrieres} puts back every player who is in it while
 * it is not open for him (back to where he was; without a known spot: to the nearest {@code uit}) with the line
 * {@code vadsrijk.indeling.barriere.<tekst>}. Nothing in the Keizerrijk opens or closes for others. Register from your own slice's registry
 * class; the contract registers its own ({@link Z11Barrieres#registreer}). Ids {@code zone11_}. FROZEN: only the integrator changes this file.
 */
public final class Z11Deuren {
    /** An exact shape inside a row's box (world coordinates). */
    public interface Vorm {
        boolean bevat(double x, double y, double z);
    }

    /**
     * @param van/tot the box (inclusive, world): a quick test first; {@code vorm} (if any) decides inside it
     * @param opent   what opens it, in words a tester can do ("zone11:ring1 in hq05", "Vahoegje's wings over the mainland")
     * @param open    per player: may he pass? (never null in zone 11: a door for everyone is a wall, build it)
     * @param uit     where someone who is in it without being allowed goes when nothing better is known (logged in there); nearest wins
     * @param tekst   its line: {@code vadsrijk.indeling.barriere.<tekst>} (rows of one wall share the wall's line)
     */
    public record Deur(String id, BlockPos van, BlockPos tot, String opent, Predicate<ServerPlayer> open, List<BlockPos> uit, @Nullable Vorm vorm,
            String tekst) {
        public boolean bevat(double x, double y, double z) {
            return x >= van.getX() && x < tot.getX() + 1 && y >= van.getY() && y < tot.getY() + 1 && z >= van.getZ() && z < tot.getZ() + 1
                    && (vorm == null || vorm.bevat(x, y, z));
        }

        public boolean perSpeler() {
            return open != null;
        }
    }

    private static final List<Deur> LIJST = new CopyOnWriteArrayList<>();

    private Z11Deuren() {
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

    /** A plain box door (its line is its own id). */
    public static void voeg(String id, BlockPos van, BlockPos tot, String opent, Predicate<ServerPlayer> open, List<BlockPos> uit) {
        voeg(id, van, tot, opent, open, uit, null, id);
    }

    public static void voeg(String id, BlockPos van, BlockPos tot, String opent, Predicate<ServerPlayer> open, List<BlockPos> uit, @Nullable Vorm vorm,
            String tekst) {
        if (!id.startsWith("zone11_") || open == null) {
            throw new IllegalArgumentException("Z11Deuren: " + id);
        }
        if (LIJST.stream().anyMatch(d -> d.id().equals(id))) {
            throw new IllegalStateException("Z11Deuren: " + id + " twice");
        }
        LIJST.add(new Deur(id, new BlockPos(Math.min(van.getX(), tot.getX()), Math.min(van.getY(), tot.getY()), Math.min(van.getZ(), tot.getZ())),
                new BlockPos(Math.max(van.getX(), tot.getX()), Math.max(van.getY(), tot.getY()), Math.max(van.getZ(), tot.getZ())), opent, open,
                List.copyOf(uit), vorm, tekst));
    }

    /** The first row at x/y/z that is shut for this player, or null (registration order: gates, the land behind the walls, the rest). */
    @Nullable
    public static Deur dichtVoor(ServerPlayer p, double x, double y, double z) {
        for (Deur d : LIJST) {
            if (d.bevat(x, y, z) && !d.open().test(p)) {
                return d;
            }
        }
        return null;
    }
}
