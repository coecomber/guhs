package nl.juiced.guhs.feature.vadsrijk.contra.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9Vorm;

/**
 * Z9-DECOR: the parts of a {@link Z9Vorm} as contra meshes (built once, streamed per frame; {@link Mesh} and {@link Tekenaar} untouched) and
 * the little drawing tool the renderers of {@code zone9.decor.client} use. A flat panel is three meshes: its front, its back and its edges;
 * only the side that faces the camera is streamed (half the work of a panel).
 */
public final class Z9Vox {
    private static final Map<String, Z9Vox> ALLE = new HashMap<>();
    private static Object set;

    /** One part, as meshes. */
    public static final class Deel {
        public final Z9Vorm.Deel d;
        private final Mesh[] m = new Mesh[3];
        private final boolean plat;

        private Deel(Z9Vorm v, Z9Vorm.Deel d, BlockState[] palet) {
            this.d = d;
            this.plat = d.plat();
            Voxels x = new Voxels();
            for (int i = 0; i < d.vox().length; i += 4) {
                x.zet(d.vox()[i], d.vox()[i + 1], d.vox()[i + 2], palet[d.vox()[i + 3]]);
            }
            Mesh.Bouwer b = Mesh.bouwer();
            b.voxels(x, 1f, d.spilX(), d.spilY(), d.spilZ());
            if (!plat) {
                m[0] = b.klaar();
                return;
            }
            Mesh.Bouwer[] kant = {Mesh.bouwer(), Mesh.bouwer(), Mesh.bouwer()};
            for (int l = 0; l < Mesh.LAGEN; l++) {
                int n = b.gloed[l].size();
                for (int q = 0; q < n; q++) {
                    float nz = b.normaal[l].getFloat(q * 3 + 2);
                    Mesh.Bouwer naar = kant[nz > 0.5f ? 0 : nz < -0.5f ? 1 : 2];
                    for (int j = q * 12; j < q * 12 + 12; j++) {
                        naar.pos[l].add(b.pos[l].getFloat(j));
                    }
                    for (int j = q * 8; j < q * 8 + 8; j++) {
                        naar.uv[l].add(b.uv[l].getFloat(j));
                    }
                    for (int j = q * 4; j < q * 4 + 4; j++) {
                        naar.kleur[l].add(b.kleur[l].getInt(j));
                    }
                    for (int j = q * 3; j < q * 3 + 3; j++) {
                        naar.normaal[l].add(b.normaal[l].getFloat(j));
                    }
                    naar.gloed[l].add(b.gloed[l].getInt(q));
                }
            }
            for (int i = 0; i < 3; i++) {
                m[i] = kant[i].klaar();
            }
        }
    }

    public final List<Deel> delen = new ArrayList<>();

    private Z9Vox(String naam) throws java.io.IOException {
        Z9Vorm v = new Z9Vorm(naam);
        BlockState[] pal = v.palet.stream().map(Z9Vorm::staat).toArray(BlockState[]::new);
        for (Z9Vorm.Deel d : v.delen) {
            delen.add(new Deel(v, d, pal));
        }
    }

    /** The model (null: it could not be read; nothing is drawn then). Built again after a resource reload. */
    @Nullable
    public static Z9Vox van(String naam) {
        Object nu = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        if (nu != set) {
            set = nu;
            ALLE.clear();
        }
        if (!ALLE.containsKey(naam)) {
            Z9Vox v = null;
            try {
                v = new Z9Vox(naam);
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger().warn("z9 model {} could not be read", naam, e);
            }
            ALLE.put(naam, v);
        }
        return ALLE.get(naam);
    }

    /** Changes when the block models are reloaded (then {@link Cellen} must be built again). */
    public static Object versie() {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet();
    }

    /** Flat one-block squares with the texture of a block, lying at their own heights (the word, the unfolded page). */
    public static final class Cellen {
        private final Mesh.Bouwer b = Mesh.bouwer();
        private Mesh klaar;

        /** A square (x, z)..(x+1, z+1) at height y, seen from above; {@code glow} 0..15. */
        public void cel(float x, float y, float z, BlockState s, int glow) {
            float[] op = {0, 1, 0};
            b.quad(new float[] {x, y, z}, new float[] {x, y, z + 1}, new float[] {x + 1, y, z + 1}, new float[] {x + 1, y, z}, op, op, op, op, -1, Mesh.sprite(s), 0, 0, 1, 1, glow);
            klaar = null;
        }

        private Mesh mesh() {
            if (klaar == null) {
                klaar = b.klaar();
            }
            return klaar;
        }
    }

    /** One frame of one anchor; the origin is the corner of the anchor block. */
    public static final class Vel {
        private final Tekenaar t;
        private final int licht;

        public Vel(int licht, float afstand) {
            this.t = new Tekenaar(0, licht, afstand, false);
            this.licht = licht;
        }

        /**
         * A part of a decor whose middle lies at (mx, my, mz), turned {@code hoek} degrees; {@code kijk} = the camera, all from the anchor's
         * corner; {@code schaal} on top of its own.
         */
        public void deel(Deel p, float mx, float my, float mz, float hoek, float schaal, Vector3f kijk) {
            Z9Vorm.Deel d = p.d;
            float ox = mx + d.px(), oy = my + d.py(), oz = mz + d.pz(), s = d.schaal() * schaal;
            t.push().zet(ox, oy, oz).draaiY(d.yaw());
            if (d.groep() == Z9Vorm.WIJZER) {
                t.draaiZ(hoek);
            } else {
                t.draaiX(hoek);
            }
            t.schaal(s, s, s * d.dikte());
            if (!p.plat) {
                t.deel(p.m[0]);
            } else {
                double y = Math.toRadians(d.yaw()), a = d.groep() == Z9Vorm.WIJZER ? 0 : Math.toRadians(hoek);
                float vx = kijk.x - ox, vy = kijk.y - oy, vz = kijk.z - oz;
                double lz = vx * Math.sin(y) + vz * Math.cos(y);
                lz = -vy * Math.sin(a) + lz * Math.cos(a);
                if (lz > 0) {
                    t.deel(p.m[0]);
                } else if (lz < -s * d.dikte()) {
                    t.deel(p.m[1]);
                }
                t.deel(p.m[2]);
            }
            t.pop();
        }

        /** Something small at (x, y, z): turned round its own y, then {@code z} (180 = upside down). */
        public void los(Deel p, float x, float y, float z, float yaw, float draaiZ) {
            float s = p.d.schaal();
            t.push().zet(x, y, z).draaiY(yaw).draaiZ(draaiZ).schaal(s, s, s);
            for (Mesh m : p.m) {
                t.deel(m);
            }
            t.pop();
        }

        public void cellen(@Nullable Cellen c, float x, float y, float z) {
            if (c != null) {
                t.push().zet(x, y, z).deel(c.mesh(), licht, -1);
                t.pop();
            }
        }

        public void verstuur(PoseStack pose, SubmitNodeCollector collector) {
            t.verstuur(pose, collector);
        }
    }
}
