package nl.juiced.guhs.feature.vadsrijk.zone9.decor;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;

import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Zone 9, slice decor: a vox file {@code assets/guhs/vadsrijk/z9/<naam>.vox} (made by tools/vadsrijk/zone9/decor_vox.py; the format is
 * described there): the parts that open. Plain data without client classes, so the gametests read the same files as the renderer.
 */
public final class Z9Vorm {
    /** {@link Deel#groep}. */
    public static final int SLOT = 0, ALLE = 1, VIERDE = 2, WIJZER = 3;

    /**
     * One part: its hinge (px, py, pz) from the block corner of the middle of the tale's circle at walking height; it turns about its own x
     * axis (the hand of the clock: z) from {@code dicht} to {@code open} degrees; {@code toon}: drawn while shut too.
     */
    public record Deel(String naam, int groep, boolean toon, float px, float py, float pz, float yaw, float dicht, float open, float schaal, float dikte,
            float spilX, float spilY, float spilZ, int wacht, short[] vox) {
        public int aantal() {
            return vox.length / 4;
        }

        /** The farthest voxel from the hinge (blocks). */
        public float straal() {
            float r = 0;
            for (int i = 0; i < vox.length; i += 4) {
                float x = Math.abs(vox[i] + 0.5f - spilX) + 0.5f, y = Math.abs(vox[i + 1] + 0.5f - spilY) + 0.5f, z = Math.abs(vox[i + 2] + 0.5f - spilZ) + 0.5f;
                r = Math.max(r, (float) Math.sqrt(x * x + y * y + z * z));
            }
            return r * schaal;
        }

        /** How many faces nobody hides = quads of its mesh. */
        public int vlakken() {
            Set<Long> s = new HashSet<>();
            for (int i = 0; i < vox.length; i += 4) {
                s.add(BlockPos.asLong(vox[i], vox[i + 1], vox[i + 2]));
            }
            int n = 0;
            for (long p : s) {
                for (Direction d : Direction.values()) {
                    if (!s.contains(BlockPos.offset(p, d))) {
                        n++;
                    }
                }
            }
            return n;
        }

        /** A flat panel: only the side that faces the camera has to be drawn. */
        public boolean plat() {
            for (int i = 2; i < vox.length; i += 4) {
                if (vox[i] != 0) {
                    return false;
                }
            }
            return true;
        }
    }

    public final String naam;
    public final List<String> palet = new ArrayList<>();
    public final List<Deel> delen = new ArrayList<>();

    public Z9Vorm(String naam) throws IOException {
        this.naam = naam;
        InputStream bron = Z9Vorm.class.getResourceAsStream("/assets/guhs/vadsrijk/z9/" + naam + ".vox");
        if (bron == null) {
            throw new IOException("no " + naam + ".vox");
        }
        try (DataInputStream d = new DataInputStream(new BufferedInputStream(new GZIPInputStream(bron), 1 << 15))) {
            if (d.readInt() != 0x5A395631) {
                throw new IOException(naam + ": not a Z9V1 file");
            }
            int n = d.readInt();
            for (int i = 0; i < n; i++) {
                palet.add(d.readUTF());
            }
            n = d.readInt();
            for (int i = 0; i < n; i++) {
                String deel = d.readUTF();
                int groep = d.readByte();
                boolean toon = d.readByte() != 0;
                float[] f = new float[11];
                for (int k = 0; k < f.length; k++) {
                    f[k] = d.readFloat();
                }
                int wacht = d.readInt();
                short[] vox = new short[d.readInt() * 4];
                for (int k = 0; k < vox.length; k++) {
                    vox[k] = d.readShort();
                }
                delen.add(new Deel(deel, groep, toon, f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9], f[10], wacht, vox));
            }
        }
    }

    public int vlakken() {
        return delen.stream().mapToInt(Deel::vlakken).sum();
    }

    /** The block state of a palette entry (stone when it does not exist: shows at once that something is wrong). */
    public static BlockState staat(String s) {
        for (String q : new String[] {s, s.contains("[") ? s.substring(0, s.indexOf('[')) : s}) {
            try {
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, q, false).blockState();
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                // (an unknown property: the plain block)
            }
        }
        return Blocks.STONE.defaultBlockState();
    }
}
