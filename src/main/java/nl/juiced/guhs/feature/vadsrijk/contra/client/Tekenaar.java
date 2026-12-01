package nl.juiced.guhs.feature.vadsrijk.contra.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import nl.juiced.guhs.Guhs;

/**
 * VW-CONTRA: collects one frame of one machine: the parts (a mesh + the matrix it is drawn with) and the glow (additive
 * coloured quads: beams, lightning, glow beads, jets, the vads in the batteries). At the end everything goes out in at most four
 * submits (solid, cutout, translucent, glow), however many parts there are. Matrices are local to the anchor (the facing is
 * already in the base matrix).
 */
final class Tekenaar {
    /** Glow: additive, depth tested, no depth write, both sides, with fog (the lightning shader). */
    static final RenderPipeline GLOED_PIJP = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Guhs.id("pipeline/vw_contra_gloed"))
            .withVertexShader("core/rendertype_lightning")
            .withFragmentShader("core/rendertype_lightning")
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(false)
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
            .build();
    static final RenderType GLOED = RenderType.create("guhs_vw_contra_gloed", RenderSetup.builder(GLOED_PIJP).sortOnUpload().createRenderSetup());

    private record Deel(Mesh mesh, Matrix4f m, int licht, int tint) {
    }

    private final ArrayDeque<Matrix4f> stapel = new ArrayDeque<>();
    private Matrix4f nu;
    private final List<Deel> delen = new ArrayList<>();
    private final FloatArrayList gloedPos = new FloatArrayList();
    private final IntArrayList gloedKleur = new IntArrayList();
    final int licht;
    /** Z7-STAD: false = the machine is silent for this player: no glow at all (beams, beads, halos). */
    boolean gloed = true;
    /** Distance from the camera to the anchor (blocks): the models leave out small things far away. */
    final float afstand;

    Tekenaar(float yaw, int licht, float afstand) {
        this(yaw, licht, afstand, true);
    }

    /** {@code blokMidden}: the origin is the bottom centre of a block (block entities); false: the pose's origin (entities). */
    Tekenaar(float yaw, int licht, float afstand, boolean blokMidden) {
        this.nu = (blokMidden ? new Matrix4f().translate(0.5f, 0, 0.5f) : new Matrix4f()).rotateY((float) Math.toRadians(yaw));
        this.licht = licht;
        this.afstand = afstand;
    }

    /** Z8-BEWEGING: the matrix the next part is drawn with (a copy). */
    Matrix4f matrix() {
        return new Matrix4f(nu);
    }

    boolean dichtbij(float grens) {
        return afstand < grens;
    }

    // ---- matrix -------------------------------------------------------------------------------------------------------------

    Tekenaar push() {
        stapel.push(new Matrix4f(nu));
        return this;
    }

    Tekenaar pop() {
        nu = stapel.pop();
        return this;
    }

    Tekenaar zet(float x, float y, float z) {
        nu.translate(x, y, z);
        return this;
    }

    Tekenaar draaiX(float graden) {
        nu.rotateX((float) Math.toRadians(graden));
        return this;
    }

    Tekenaar draaiY(float graden) {
        nu.rotateY((float) Math.toRadians(graden));
        return this;
    }

    Tekenaar draaiZ(float graden) {
        nu.rotateZ((float) Math.toRadians(graden));
        return this;
    }

    Tekenaar schaal(float x, float y, float z) {
        nu.scale(x, y, z);
        return this;
    }

    /** Turns the +y axis onto the direction (dx, dy, dz). */
    Tekenaar richt(float dx, float dy, float dz) {
        Vector3f d = new Vector3f(dx, dy, dz);
        if (d.lengthSquared() < 1e-8f) {
            return this;
        }
        d.normalize();
        nu.rotate(new org.joml.Quaternionf().rotationTo(0, 1, 0, d.x, d.y, d.z));
        return this;
    }

    // ---- parts --------------------------------------------------------------------------------------------------------------

    Tekenaar deel(Mesh m) {
        return deel(m, licht, -1);
    }

    Tekenaar deel(Mesh m, int licht, int tint) {
        if (m != null) {
            delen.add(new Deel(m, new Matrix4f(nu), licht, tint));
        }
        return this;
    }

    // ---- glow ---------------------------------------------------------------------------------------------------------------

    private final Vector3f t = new Vector3f();

    private void punt(float x, float y, float z, int c) {
        nu.transformPosition(x, y, z, t);
        gloedPos.add(t.x);
        gloedPos.add(t.y);
        gloedPos.add(t.z);
        gloedKleur.add(c);
    }

    void kwad(float[] a, float[] b, float[] c, float[] d, int ka, int kb, int kc, int kd) {
        if (!gloed) {
            return;
        }
        punt(a[0], a[1], a[2], ka);
        punt(b[0], b[1], b[2], kb);
        punt(c[0], c[1], c[2], kc);
        punt(d[0], d[1], d[2], kd);
    }

    /** A beam from a to b: two crossed strips, {@code breed} wide, colour from ka to kb. */
    void balk(float ax, float ay, float az, float bx, float by, float bz, float breed, int ka, int kb) {
        Vector3f as = new Vector3f(bx - ax, by - ay, bz - az);
        if (as.lengthSquared() < 1e-8f) {
            return;
        }
        as.normalize();
        Vector3f hulp = Math.abs(as.y) < 0.9f ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        Vector3f u = new Vector3f(as).cross(hulp).normalize().mul(breed / 2), w = new Vector3f(as).cross(u).normalize().mul(breed / 2);
        for (Vector3f o : new Vector3f[]{u, w}) {
            kwad(new float[]{ax - o.x, ay - o.y, az - o.z}, new float[]{ax + o.x, ay + o.y, az + o.z},
                    new float[]{bx + o.x, by + o.y, bz + o.z}, new float[]{bx - o.x, by - o.y, bz - o.z}, ka, ka, kb, kb);
        }
    }

    /** A glowing cube of half-size r. */
    void blokje(float x, float y, float z, float r, int k) {
        float a = x - r, b = x + r, c = y - r, d = y + r, e = z - r, f = z + r;
        kwad(new float[]{a, c, e}, new float[]{b, c, e}, new float[]{b, c, f}, new float[]{a, c, f}, k, k, k, k);
        kwad(new float[]{a, d, e}, new float[]{a, d, f}, new float[]{b, d, f}, new float[]{b, d, e}, k, k, k, k);
        kwad(new float[]{a, c, e}, new float[]{a, d, e}, new float[]{b, d, e}, new float[]{b, c, e}, k, k, k, k);
        kwad(new float[]{a, c, f}, new float[]{b, c, f}, new float[]{b, d, f}, new float[]{a, d, f}, k, k, k, k);
        kwad(new float[]{a, c, e}, new float[]{a, c, f}, new float[]{a, d, f}, new float[]{a, d, e}, k, k, k, k);
        kwad(new float[]{b, c, e}, new float[]{b, d, e}, new float[]{b, d, f}, new float[]{b, c, f}, k, k, k, k);
    }

    /** A soft glow: three crossed squares, bright in the middle fading out (4 wedges per square). */
    void halo(float x, float y, float z, float r, int k) {
        int weg = ARGB.color(0, ARGB.red(k), ARGB.green(k), ARGB.blue(k));
        float[] m = {x, y, z};
        float[][][] vlakken = {
                {{x + r, y, z}, {x, y + r, z}, {x - r, y, z}, {x, y - r, z}},
                {{x, y, z + r}, {x, y + r, z}, {x, y, z - r}, {x, y - r, z}},
                {{x + r, y, z}, {x, y, z + r}, {x - r, y, z}, {x, y, z - r}}};
        for (float[][] v : vlakken) {
            for (int i = 0; i < 4; i++) {
                kwad(m, v[i], v[(i + 1) % 4], m, k, weg, weg, k);
            }
        }
    }

    /** A vertical glowing column (jet, fluid): a round tube of n sides, colour from onder to boven. */
    void zuil(float x, float z, float y0, float y1, float r, int n, int onder, int boven) {
        for (int i = 0; i < n; i++) {
            double a0 = 2 * Math.PI * i / n, a1 = 2 * Math.PI * (i + 1) / n;
            float x0 = x + r * (float) Math.cos(a0), z0 = z + r * (float) Math.sin(a0), x1 = x + r * (float) Math.cos(a1), z1 = z + r * (float) Math.sin(a1);
            kwad(new float[]{x0, y0, z0}, new float[]{x1, y0, z1}, new float[]{x1, y1, z1}, new float[]{x0, y1, z0}, onder, onder, boven, boven);
        }
    }

    /** A jagged bolt through the given points (x,y,z triples), each segment a beam. */
    void bliksem(float[] p, float breed, int k) {
        for (int i = 0; i + 5 < p.length; i += 3) {
            balk(p[i], p[i + 1], p[i + 2], p[i + 3], p[i + 4], p[i + 5], breed, k, k);
        }
    }

    // ---- out ----------------------------------------------------------------------------------------------------------------

    private static RenderType type(int laag) {
        return switch (laag) {
            case 0 -> RenderTypes.solidMovingBlock();
            case 1 -> RenderTypes.cutoutMovingBlock();
            default -> RenderTypes.translucentMovingBlock();
        };
    }

    void verstuur(PoseStack pose, SubmitNodeCollector collector) {
        for (int laag = 0; laag < Mesh.LAGEN; laag++) {
            boolean iets = false;
            for (Deel d : delen) {
                if (d.mesh.heeft(laag)) {
                    iets = true;
                    break;
                }
            }
            if (!iets) {
                continue;
            }
            int l = laag;
            List<Deel> lijst = delen;
            collector.submitCustomGeometry(pose, type(laag), (p, vc) -> {
                Matrix4f m = new Matrix4f();
                Matrix3f n = new Matrix3f();
                for (Deel d : lijst) {
                    if (d.mesh.heeft(l)) {
                        p.pose().mul(d.m, m);
                        d.m.normal(n);
                        new Matrix3f(p.normal()).mul(n, n);
                        d.mesh.teken(m, n, vc, l, d.licht, d.tint);
                    }
                }
            });
        }
        if (!gloedKleur.isEmpty()) {
            float[] pos = gloedPos.toFloatArray();
            int[] kl = gloedKleur.toIntArray();
            collector.submitCustomGeometry(pose, GLOED, (p, vc) -> {
                org.joml.Matrix4fc m = p.pose();
                Vector3f v = new Vector3f();
                for (int i = 0; i < kl.length; i++) {
                    m.transformPosition(pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2], v);
                    vc.addVertex(v.x, v.y, v.z).setColor(kl[i]);
                }
            });
        }
    }
}
