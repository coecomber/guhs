package nl.juiced.guhs.feature.vadsrijk.contra.client;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * Z8-BEWEGING: a block model of zone 8 from {@code assets/guhs/vadsrijk/z8/<naam>.vox} (made by tools/vadsrijk/zone8/beweging/
 * modellen8.py: the castles and the swans as their builders made them). Built once into six meshes, one per side of the blocks, so
 * a frame only streams the sides the camera can see (a castle is ~60.000 faces; three sides are never in view).
 */
final class Z8Vox {
    private static final Map<String, Z8Vox> ALLE = new HashMap<>();
    private static Object set;

    private final Mesh[] kant = new Mesh[6];
    private final Vector3f min = new Vector3f(Float.MAX_VALUE), max = new Vector3f(-Float.MAX_VALUE);

    /** The model (null: it could not be read; nothing is drawn then). */
    @Nullable
    static Z8Vox van(String naam) {
        Object nu = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        if (nu != set) {
            set = nu;
            ALLE.clear();
        }
        if (!ALLE.containsKey(naam)) {
            Z8Vox v = null;
            try {
                v = new Z8Vox(naam);
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger().warn("z8 model {} could not be read", naam, e);
            }
            ALLE.put(naam, v);
        }
        return ALLE.get(naam);
    }

    private Z8Vox(String naam) throws Exception {
        Voxels v = new Voxels();
        try (InputStream in = Z8Vox.class.getResourceAsStream("/assets/guhs/vadsrijk/z8/" + naam + ".vox");
                DataInputStream d = new DataInputStream(new BufferedInputStream(new GZIPInputStream(in), 1 << 16))) {
            d.readInt();
            BlockState[] pal = new BlockState[d.readInt()];
            for (int i = 0; i < pal.length; i++) {
                byte[] b = new byte[d.readUnsignedShort()];
                d.readFully(b);
                pal[i] = staat(new String(b, java.nio.charset.StandardCharsets.UTF_8));
            }
            int n = d.readInt();
            for (int i = 0; i < n; i++) {
                int x = d.readShort(), y = d.readShort(), z = d.readShort();
                BlockState s = pal[d.readShort()];
                if (s != null) {
                    v.zet(x, y, z, s);
                    min.min(new Vector3f(x, y, z));
                    max.max(new Vector3f(x + 1, y + 1, z + 1));
                }
            }
        }
        Mesh.Bouwer b = Mesh.bouwer();
        b.vulling = Blocks.BEDROCK;
        b.kanten = new Mesh.Bouwer[6];
        for (int i = 0; i < 6; i++) {
            b.kanten[i] = Mesh.bouwer();
        }
        b.voxels(v, 1f, 0, 0, 0);
        for (int i = 0; i < 6; i++) {
            kant[i] = b.kanten[i].klaar();
        }
    }

    @Nullable
    private static BlockState staat(String s) {
        if (s.equals("~")) {
            return Blocks.BEDROCK.defaultBlockState();
        }
        for (String q : new String[]{s, s.contains("[") ? s.substring(0, s.indexOf('[')) : s}) {
            try {
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, q, false).blockState();
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                // (an unknown property: the plain block)
            }
        }
        return null;
    }

    int quads() {
        int n = 0;
        for (Mesh m : kant) {
            n += m.quads();
        }
        return n;
    }

    /** Draws it at the current matrix; {@code kijk} = the camera in the drawer's own space (world minus origin). */
    void teken(Tekenaar t, Vector3f kijk, int licht) {
        Vector3f c = t.matrix().invert().transformPosition(new Vector3f(kijk));
        for (Direction d : Direction.values()) {
            boolean zichtbaar = switch (d) {
                case EAST -> c.x > min.x;
                case WEST -> c.x < max.x;
                case UP -> c.y > min.y;
                case DOWN -> c.y < max.y;
                case SOUTH -> c.z > min.z;
                case NORTH -> c.z < max.z;
            };
            if (zichtbaar) {
                t.deel(kant[d.ordinal()], licht, -1);
            }
        }
    }
}
