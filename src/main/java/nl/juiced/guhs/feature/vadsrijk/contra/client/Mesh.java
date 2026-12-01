package nl.juiced.guhs.feature.vadsrijk.contra.client;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * VW-CONTRA: one moving part, built ONCE (real block models tesselated like the chunk renderer does: faces between two voxels
 * left out, ambient occlusion; or smooth geometry: balls, rods, rings) and kept as plain arrays per layer (solid, cutout,
 * translucent). Drawing a frame only streams those arrays through one matrix (the 1.5.2 FPS lesson: no model lookups, no
 * quads rebuilt per frame). The light is not baked: the renderer passes the light of the spot; glowing blocks keep their own.
 */
final class Mesh {
    static final int LAGEN = 3;
    private final float[][] pos = new float[LAGEN][], uv = new float[LAGEN][], normaal = new float[LAGEN][];
    private final int[][] kleur = new int[LAGEN][];
    private final byte[][] gloed = new byte[LAGEN][];
    private final int[] quads = new int[LAGEN];

    private Mesh(Bouwer b) {
        for (int l = 0; l < LAGEN; l++) {
            pos[l] = b.pos[l].toFloatArray();
            uv[l] = b.uv[l].toFloatArray();
            normaal[l] = b.normaal[l].toFloatArray();
            kleur[l] = b.kleur[l].toIntArray();
            int[] g = b.gloed[l].toIntArray();
            gloed[l] = new byte[g.length];
            for (int i = 0; i < g.length; i++) {
                gloed[l][i] = (byte) g[i];
            }
            quads[l] = g.length;
        }
    }

    boolean heeft(int laag) {
        return quads[laag] > 0;
    }

    int quads() {
        return quads[0] + quads[1] + quads[2];
    }

    /** Streams one layer: {@code licht} = packed light of the spot; quads of glowing blocks keep at least their own glow. */
    void teken(Matrix4f m, Matrix3f n, VertexConsumer vc, int laag, int licht, int tint) {
        int q = quads[laag];
        if (q == 0) {
            return;
        }
        float[] p = pos[laag], t = uv[laag], nr = normaal[laag];
        int[] k = kleur[laag];
        byte[] g = gloed[laag];
        int blok = (licht >> 4) & 0xF, lucht = (licht >> 20) & 0xF;
        Vector3f v = new Vector3f(), nv = new Vector3f();
        for (int i = 0; i < q; i++) {
            n.transform(nr[i * 3], nr[i * 3 + 1], nr[i * 3 + 2], nv);
            int e = g[i];
            int li = e > blok ? (e << 4) | (lucht << 20) : licht;
            for (int j = 0; j < 4; j++) {
                int w = i * 4 + j;
                m.transformPosition(p[w * 3], p[w * 3 + 1], p[w * 3 + 2], v);
                int c = tint == -1 ? k[w] : ARGB.multiply(k[w], tint);
                vc.addVertex(v.x, v.y, v.z, c, t[w * 2], t[w * 2 + 1], OverlayTexture.NO_OVERLAY, li, nv.x, nv.y, nv.z);
            }
        }
    }

    // ---- building -----------------------------------------------------------------------------------------------------------

    static Bouwer bouwer() {
        return new Bouwer();
    }

    /** The block sprite of a block (for smooth geometry). */
    static TextureAtlasSprite sprite(BlockState s) {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(s).particleMaterial().sprite();
    }

    static final class Bouwer {
        final FloatArrayList[] pos = lijsten(), uv = lijsten(), normaal = lijsten();
        final IntArrayList[] kleur = {new IntArrayList(), new IntArrayList(), new IntArrayList()};
        final IntArrayList[] gloed = {new IntArrayList(), new IntArrayList(), new IntArrayList()};

        /** Z8-BEWEGING: not null = every quad of {@link #voxels} goes to the builder of the side it faces (by Direction ordinal). */
        Bouwer[] kanten;
        /** Z8-BEWEGING: this block hides its neighbours' faces but is not drawn itself (the inside of a hollow model). */
        net.minecraft.world.level.block.Block vulling;

        private static FloatArrayList[] lijsten() {
            return new FloatArrayList[]{new FloatArrayList(), new FloatArrayList(), new FloatArrayList()};
        }

        Mesh klaar() {
            return new Mesh(this);
        }

        /**
         * The voxels as real block models: voxel (i,j,k) spans [i,i+1] etc.; the result is ((voxel corner) - spil) * schaal +
         * (dx, dy, dz). {@code eigenGloed}: every quad glows fully.
         */
        Bouwer voxels(Voxels v, float schaal, float spilX, float spilY, float spilZ, float dx, float dy, float dz, boolean eigenGloed) {
            Minecraft mc = Minecraft.getInstance();
            ModelBlockRenderer r = new ModelBlockRenderer(true, true, mc.getBlockColors());
            boolean cutoutBladeren = mc.options.cutoutLeaves().get();
            BlockStateModelSet modellen = mc.getModelManager().getBlockStateModelSet();
            NepWereld w = new NepWereld(v);
            v.elk((p, s) -> {
                if (s.getRenderShape() != RenderShape.MODEL || vulling != null && s.is(vulling)) {
                    return;
                }
                boolean opaak = ModelBlockRenderer.forceOpaque(cutoutBladeren, s);
                int eigen = eigenGloed ? 15 : s.getLightEmission();
                try {
                    r.tesselateBlock((x, y, z, q, in) -> {
                        Bouwer d = kanten == null ? this : kanten[q.direction().ordinal()];
                        int l = opaak ? 0 : q.materialInfo().layer().ordinal();
                        for (int j = 0; j < 4; j++) {
                            var qp = q.position(j);
                            d.pos[l].add((qp.x() + x - spilX) * schaal + dx);
                            d.pos[l].add((qp.y() + y - spilY) * schaal + dy);
                            d.pos[l].add((qp.z() + z - spilZ) * schaal + dz);
                            long packed = q.packedUV(j);
                            d.uv[l].add(UVPair.unpackU(packed));
                            d.uv[l].add(UVPair.unpackV(packed));
                            d.kleur[l].add(ARGB.multiply(in.getColor(j), q.bakedColors().color(j)));
                        }
                        var nn = q.direction().getUnitVec3f();
                        d.normaal[l].add(nn.x());
                        d.normaal[l].add(nn.y());
                        d.normaal[l].add(nn.z());
                        d.gloed[l].add(Math.max(eigen, q.materialInfo().lightEmission()));
                    }, p.getX(), p.getY(), p.getZ(), w, p, s, modellen.get(s), 42L);
                } catch (RuntimeException e) {
                    // (a model that can't be drawn this way stays invisible; the rest is fine)
                }
            });
            return this;
        }

        Bouwer voxels(Voxels v, float schaal, float spilX, float spilY, float spilZ) {
            return voxels(v, schaal, spilX, spilY, spilZ, 0, 0, 0, false);
        }

        /** One quad (corners counter-clockwise seen from the front), solid layer, shaded softly by its normal. */
        void quad(float[] a, float[] b, float[] c, float[] d, float[] na, float[] nb, float[] nc, float[] nd, int argb,
                TextureAtlasSprite sp, float u0, float v0, float u1, float v1, int glow) {
            float[][] h = {a, b, c, d}, nn = {na, nb, nc, nd};
            float[][] uvs = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
            float sx = 0, sy = 0, sz = 0;
            for (int j = 0; j < 4; j++) {
                pos[0].add(h[j][0]);
                pos[0].add(h[j][1]);
                pos[0].add(h[j][2]);
                uv[0].add(sp.getU(uvs[j][0]));
                uv[0].add(sp.getV(uvs[j][1]));
                float schaduw = glow > 0 ? 1f : 0.72f + 0.28f * nn[j][1] - 0.06f * Math.abs(nn[j][0]);
                kleur[0].add(ARGB.scaleRGB(argb, Math.min(1f, schaduw)));
                sx += nn[j][0];
                sy += nn[j][1];
                sz += nn[j][2];
            }
            float len = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
            normaal[0].add(len < 1e-5 ? 0 : sx / len);
            normaal[0].add(len < 1e-5 ? 1 : sy / len);
            normaal[0].add(len < 1e-5 ? 0 : sz / len);
            gloed[0].add(glow);
        }

        /** A smooth (lat/long) ball or ellipsoid; {@code kleur} picks a colour per spot on the unit sphere. */
        Bouwer bol(float cx, float cy, float cz, float rx, float ry, float rz, int lat, int lon, BlockState textuur, KleurOp kleur, int glow) {
            TextureAtlasSprite sp = sprite(textuur);
            for (int i = 0; i < lat; i++) {
                double t0 = Math.PI * i / lat, t1 = Math.PI * (i + 1) / lat;
                for (int j = 0; j < lon; j++) {
                    double p0 = 2 * Math.PI * j / lon, p1 = 2 * Math.PI * (j + 1) / lon;
                    float[] na = eenheid(t0, p0), nb = eenheid(t1, p0), nc = eenheid(t1, p1), nd = eenheid(t0, p1);
                    float mx = (na[0] + nb[0] + nc[0] + nd[0]) / 4, my = (na[1] + nb[1] + nc[1] + nd[1]) / 4, mz = (na[2] + nb[2] + nc[2] + nd[2]) / 4;
                    int c = kleur.kleur(mx, my, mz);
                    // (a, d, c, b: counter-clockwise seen from outside, so back-face culling keeps the outside)
                    quad(op(cx, cy, cz, rx, ry, rz, na), op(cx, cy, cz, rx, ry, rz, nd), op(cx, cy, cz, rx, ry, rz, nc), op(cx, cy, cz, rx, ry, rz, nb),
                            na, nd, nc, nb, c, sp, (float) j / lon, (float) i / lat, (float) (j + 1) / lon, (float) (i + 1) / lat, glow);
                }
            }
            return this;
        }

        private static float[] eenheid(double theta, double phi) {
            return new float[]{(float) (Math.sin(theta) * Math.cos(phi)), (float) Math.cos(theta), (float) (Math.sin(theta) * Math.sin(phi))};
        }

        private static float[] op(float cx, float cy, float cz, float rx, float ry, float rz, float[] n) {
            return new float[]{cx + n[0] * rx, cy + n[1] * ry, cz + n[2] * rz};
        }

        /** A square rod (box) from a to b, {@code dik} wide. */
        Bouwer staaf(float ax, float ay, float az, float bx, float by, float bz, float dik, BlockState textuur, int argb, int glow) {
            TextureAtlasSprite sp = sprite(textuur);
            Vector3f as = new Vector3f(bx - ax, by - ay, bz - az);
            float len = as.length();
            if (len < 1e-4) {
                return this;
            }
            as.div(len);
            Vector3f hulp = Math.abs(as.y) < 0.9f ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
            Vector3f u = new Vector3f(as).cross(hulp).normalize().mul(dik / 2), w = new Vector3f(as).cross(u).normalize().mul(dik / 2);
            Vector3f[] r = {new Vector3f(u).add(w), new Vector3f(u).sub(w), new Vector3f(u).negate().sub(w), new Vector3f(u).negate().add(w)};
            for (int i = 0; i < 4; i++) {
                Vector3f p = r[i], q = r[(i + 1) % 4];
                Vector3f nn = new Vector3f(p).add(q).normalize();
                float[] nf = {nn.x, nn.y, nn.z};
                quad(new float[]{ax + p.x, ay + p.y, az + p.z}, new float[]{bx + p.x, by + p.y, bz + p.z},
                        new float[]{bx + q.x, by + q.y, bz + q.z}, new float[]{ax + q.x, ay + q.y, az + q.z}, nf, nf, nf, nf, argb, sp, 0, 0, 1, 1, glow);
            }
            float[] eind = {as.x, as.y, as.z}, begin = {-as.x, -as.y, -as.z};
            quad(new float[]{bx + r[3].x, by + r[3].y, bz + r[3].z}, new float[]{bx + r[2].x, by + r[2].y, bz + r[2].z},
                    new float[]{bx + r[1].x, by + r[1].y, bz + r[1].z}, new float[]{bx + r[0].x, by + r[0].y, bz + r[0].z}, eind, eind, eind, eind, argb, sp, 0, 0, 1, 1, glow);
            quad(new float[]{ax + r[0].x, ay + r[0].y, az + r[0].z}, new float[]{ax + r[1].x, ay + r[1].y, az + r[1].z},
                    new float[]{ax + r[2].x, ay + r[2].y, az + r[2].z}, new float[]{ax + r[3].x, ay + r[3].y, az + r[3].z}, begin, begin, begin, begin, argb, sp, 0, 0, 1, 1, glow);
            return this;
        }

        /** A flat ring (annulus) in the xz plane at height y, both sides; colour per segment. */
        Bouwer ring(float y, float binnen, float buiten, int n, BlockState textuur, KleurOp kleur, int glow) {
            TextureAtlasSprite sp = sprite(textuur);
            float[] op = {0, 1, 0}, neer = {0, -1, 0};
            for (int i = 0; i < n; i++) {
                double a0 = 2 * Math.PI * i / n, a1 = 2 * Math.PI * (i + 1) / n;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                int c = kleur.kleur(c0, 0, s0);
                float[] a = {binnen * c0, y, binnen * s0}, b = {buiten * c0, y, buiten * s0}, cc = {buiten * c1, y, buiten * s1}, d = {binnen * c1, y, binnen * s1};
                quad(a, d, cc, b, op, op, op, op, c, sp, 0, 0, 1, 1, glow);
                quad(a, b, cc, d, neer, neer, neer, neer, c, sp, 0, 0, 1, 1, glow);
            }
            return this;
        }
    }

    @FunctionalInterface
    interface KleurOp {
        int kleur(float x, float y, float z);
    }

    /** A tiny world holding only the voxels (so neighbours hide faces and get ambient occlusion); no light, no tints. */
    private static final class NepWereld implements BlockAndTintGetter {
        private static final BlockState LUCHT = Blocks.AIR.defaultBlockState();
        private final Voxels v;

        NepWereld(Voxels v) {
            this.v = v;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState s = v.get(pos.getX(), pos.getY(), pos.getZ());
            return s == null ? LUCHT : s;
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public int getHeight() {
            return 4096;
        }

        @Override
        public int getMinY() {
            return -2048;
        }

        @Override
        public CardinalLighting cardinalLighting() {
            return CardinalLighting.DEFAULT;
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return LevelLightEngine.EMPTY;
        }

        @Override
        public int getBrightness(net.minecraft.world.level.LightLayer layer, BlockPos pos) {
            return layer == net.minecraft.world.level.LightLayer.SKY ? 15 : 0;
        }

        @Override
        public int getRawBrightness(BlockPos pos, int darkening) {
            return 15 - darkening;
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver color) {
            return 0xFF7BB54F;
        }
    }
}
