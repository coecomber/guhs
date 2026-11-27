package nl.juiced.guhs.feature.vadsrijk.contra;

import java.util.function.BiConsumer;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * VW-CONTRA: a little voxel drawing (block states on integer spots), used both for the frames the anchors build as real blocks
 * ({@link Bouwwerken}) and, on the client, for the moving parts (built once into a mesh, voxels possibly smaller than a block).
 * The shapes take double centres, so a shape can be centred on a voxel (x.0) or between voxels (x.5): voxel (i,j,k) has its
 * centre at (i+0.5, j+0.5, k+0.5).
 */
public final class Voxels {
    private final Long2ObjectOpenHashMap<BlockState> kaart = new Long2ObjectOpenHashMap<>();

    public Voxels zet(int x, int y, int z, BlockState s) {
        kaart.put(BlockPos.asLong(x, y, z), s);
        return this;
    }

    public BlockState get(int x, int y, int z) {
        return kaart.get(BlockPos.asLong(x, y, z));
    }

    public boolean leeg() {
        return kaart.isEmpty();
    }

    public int grootte() {
        return kaart.size();
    }

    public void wis(int x, int y, int z) {
        kaart.remove(BlockPos.asLong(x, y, z));
    }

    public void elk(BiConsumer<BlockPos, BlockState> f) {
        for (Long2ObjectMap.Entry<BlockState> e : kaart.long2ObjectEntrySet()) {
            f.accept(BlockPos.of(e.getLongKey()), e.getValue());
        }
    }

    /** A filled box, corners inclusive. */
    public Voxels blok(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    zet(x, y, z, s);
                }
            }
        }
        return this;
    }

    /** A vertical cylinder (filled when binnen &lt;= 0, else a tube with that inner radius) around (cx, cz). */
    public Voxels cilinderY(double cx, double cz, int y0, int y1, double r, double binnen, BlockState s) {
        int r0 = (int) Math.ceil(r) + 1;
        for (int x = (int) Math.floor(cx - r0); x <= cx + r0; x++) {
            for (int z = (int) Math.floor(cz - r0); z <= cz + r0; z++) {
                double dx = x + 0.5 - cx, dz = z + 0.5 - cz, d = dx * dx + dz * dz;
                if (d <= r * r && (binnen <= 0 || d > binnen * binnen)) {
                    for (int y = y0; y <= y1; y++) {
                        zet(x, y, z, s);
                    }
                }
            }
        }
        return this;
    }

    /** A ring in the plane x = const (axis along x): radius from binnen to buiten around (cy, cz), x from x0 to x1. */
    public Voxels ringX(int x0, int x1, double cy, double cz, double binnen, double buiten, BlockState s) {
        int r0 = (int) Math.ceil(buiten) + 1;
        for (int y = (int) Math.floor(cy - r0); y <= cy + r0; y++) {
            for (int z = (int) Math.floor(cz - r0); z <= cz + r0; z++) {
                double dy = y + 0.5 - cy, dz = z + 0.5 - cz, d = dy * dy + dz * dz;
                if (d <= buiten * buiten && d > binnen * binnen) {
                    for (int x = x0; x <= x1; x++) {
                        zet(x, y, z, s);
                    }
                }
            }
        }
        return this;
    }

    /** A ring in the plane z = const (axis along z). */
    public Voxels ringZ(int z0, int z1, double cx, double cy, double binnen, double buiten, BlockState s) {
        int r0 = (int) Math.ceil(buiten) + 1;
        for (int x = (int) Math.floor(cx - r0); x <= cx + r0; x++) {
            for (int y = (int) Math.floor(cy - r0); y <= cy + r0; y++) {
                double dx = x + 0.5 - cx, dy = y + 0.5 - cy, d = dx * dx + dy * dy;
                if (d <= buiten * buiten && d > binnen * binnen) {
                    for (int z = z0; z <= z1; z++) {
                        zet(x, y, z, s);
                    }
                }
            }
        }
        return this;
    }

    /** A flat ring in the plane y = const. */
    public Voxels ringY(int y0, int y1, double cx, double cz, double binnen, double buiten, BlockState s) {
        return cilinderY(cx, cz, y0, y1, buiten, binnen, s);
    }

    /** A ball (filled; binnen &gt; 0: a shell). */
    public Voxels bol(double cx, double cy, double cz, double r, double binnen, BlockState s) {
        int r0 = (int) Math.ceil(r) + 1;
        for (int x = (int) Math.floor(cx - r0); x <= cx + r0; x++) {
            for (int y = (int) Math.floor(cy - r0); y <= cy + r0; y++) {
                for (int z = (int) Math.floor(cz - r0); z <= cz + r0; z++) {
                    double dx = x + 0.5 - cx, dy = y + 0.5 - cy, dz = z + 0.5 - cz, d = dx * dx + dy * dy + dz * dz;
                    if (d <= r * r && (binnen <= 0 || d > binnen * binnen)) {
                        zet(x, y, z, s);
                    }
                }
            }
        }
        return this;
    }

    /** A line of voxels from one centre to another, {@code dik} = extra radius (0 = one voxel thick). */
    public Voxels lijn(double x0, double y0, double z0, double x1, double y1, double z1, double dik, BlockState s) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        int n = (int) Math.ceil(Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) * 2) + 1;
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n, x = x0 + dx * t, y = y0 + dy * t, z = z0 + dz * t;
            if (dik <= 0) {
                zet((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), s);
            } else {
                bol(x, y, z, dik + 0.5, 0, s);
            }
        }
        return this;
    }

    /** A pointed onion dome (round belly, narrowing to a tip), base at y0 around (cx, cz). */
    public Voxels ui(double cx, double cz, int y0, double r, int hoog, BlockState s) {
        for (int j = 0; j < hoog; j++) {
            double t = (j + 0.5) / hoog;
            // a belly (widest at a third) narrowing to a point
            double rr = r * (t < 0.35 ? 0.75 + 0.25 * Math.sin(t / 0.35 * Math.PI / 2) : Math.max(0.0, Math.cos((t - 0.35) / 0.65 * Math.PI / 2)));
            cilinderY(cx, cz, y0 + j, y0 + j, Math.max(0.5, rr), 0, s);
        }
        return this;
    }
}
