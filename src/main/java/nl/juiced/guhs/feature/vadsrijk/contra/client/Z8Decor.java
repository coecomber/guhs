package nl.juiced.guhs.feature.vadsrijk.contra.client;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.BaanZitje;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Banen;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.DecorAnker;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Toestellen;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Z8Toestel;

/**
 * Z8-BEWEGING: draws what moves in zone 8 without being a block: the ballet of garden swans round the swan castle, the cables and
 * masts, and during a film its castle, lances, helmet or throne room ({@link Z8FilmDecor}). It hangs on the client-only
 * {@link DecorAnker} that rides along with the camera. Plus the renderers of the seats ({@link Zitje}) and the clickable things
 * ({@link Toestel}).
 */
public class Z8Decor extends EntityRenderer<DecorAnker, Z8Decor.State> {
    /** How far the swans and cables are drawn (blocks); farther than the world itself is never needed. */
    private static final double ZWAAN_ZICHT = 200, KABEL_ZICHT = 260;
    /** The ballet dances in step for this player (puzzle solved)? Set by Z8BewegingClient. */
    public static boolean ballet;
    private static final String[] ZWANEN = {"zwaan_toren", "zwaan_tuin", "zwaan_prieel"};

    public static class State extends EntityRenderState {
        double ticks;
    }

    public Z8Decor(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(DecorAnker e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DecorAnker e, State s, float partial) {
        super.extractRenderState(e, s, partial);
        s.ticks = e.level().getGameTime() + (double) partial;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        Vec3 cam = camera.pos, o = new Vec3(s.x, s.y, s.z);
        Vector3f kijk = new Vector3f((float) (cam.x - o.x), (float) (cam.y - o.y), (float) (cam.z - o.z));
        Tekenaar t = new Tekenaar(0, 15 << 20, 0, false);
        if (!Z8FilmDecor.teken(t, kijk, o, level)) {
            zwanen(t, kijk, o, cam, level, s.ticks);
            kabels(t, o, cam, level);
        }
        t.verstuur(pose, collector);
    }

    static Tekenaar naar(Tekenaar t, Vec3 plek, Vec3 o) {
        return t.zet((float) (plek.x - o.x), (float) (plek.y - o.y), (float) (plek.z - o.z));
    }

    private static int licht(ClientLevel level, Vec3 p) {
        return LevelRenderer.getLightCoords(level, BlockPos.containing(p.x, p.y + 4, p.z));
    }

    // ---- the swans -----------------------------------------------------------------------------------------------------------------

    private static void zwanen(Tekenaar t, Vector3f kijk, Vec3 o, Vec3 cam, ClientLevel level, double ticks) {
        Banen.Baan b = Banen.ALLE.get("rondvaart");
        double zicht = Math.min(ZWAAN_ZICHT, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0);
        for (int i = 0; i < Banen.ZWANEN; i++) {
            double w = Banen.zwaan(i, ticks);
            Vec3 p = b.op(w);
            double dx = p.x - cam.x, dz = p.z - cam.z;
            if (dx * dx + dz * dz > zicht * zicht || !level.hasChunk(Mth.floor(p.x) >> 4, Mth.floor(p.z) >> 4)) {
                continue;
            }
            Vec3 d = b.richting(w);
            float yaw = (float) Math.toDegrees(Math.atan2(-d.z, d.x));
            float sec = (float) (ticks % 1_728_000 / 20.0);
            if (i == Banen.VIER && !ballet) {
                yaw += sec * 26f;   // (Vier dances to another tune: he turns the other way)
            } else {
                yaw -= (float) Math.sin(sec * 0.5 + i) * (ballet ? 4f : 7f);
            }
            Z8Vox v = Z8Vox.van(ZWANEN[i % ZWANEN.length]);
            if (v == null) {
                return;
            }
            t.push();
            naar(t, p.add(0, Math.sin(sec * 0.9 + i * 2) * 0.18, 0), o).draaiY(yaw).draaiX((float) Math.sin(sec * 0.7 + i) * 0.8f);
            v.teken(t, kijk, licht(level, p));
            t.pop();
        }
    }

    // ---- the cables ----------------------------------------------------------------------------------------------------------------

    private static Object kabelSet;
    private static Mesh poot, kop;
    private static final java.util.Map<String, Mesh> KABEL = new java.util.HashMap<>();
    private static final BlockState HOUT = Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState(), DONKER = Blocks.DARK_OAK_PLANKS.defaultBlockState();

    private static void zorg() {
        Object nu = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        if (nu == kabelSet) {
            return;
        }
        kabelSet = nu;
        KABEL.clear();
        for (Banen.Baan b : Banen.ALLE.values()) {
            if (b.soort != Banen.Soort.KABEL) {
                continue;
            }
            Mesh.Bouwer m = Mesh.bouwer();
            Vec3 a = b.punten[0];
            for (int i = 0; i + 1 < b.punten.length; i++) {
                Vec3 p = b.punten[i].subtract(a), q = b.punten[i + 1].subtract(a);
                m.staaf((float) p.x, (float) p.y, (float) p.z, (float) q.x, (float) q.y, (float) q.z, 0.16f, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 0xFFB0B0B8, 0);
            }
            KABEL.put(b.id, m.klaar());
        }
        // a mast: four legs of height 1 (scaled), and a head with an arm that holds the cable (the cable at the head's origin)
        Mesh.Bouwer l = Mesh.bouwer();
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            l.staaf(c[0], 0, c[1], c[0] * 0.45f, 1, c[1] * 0.45f, 0.5f, HOUT, 0xFFFFFFFF, 0);
        }
        poot = l.klaar();
        Mesh.Bouwer h = Mesh.bouwer();
        h.staaf(-ARM - 1.4f, 0.9f, 0, 0.4f, 0.9f, 0, 0.5f, HOUT, 0xFFFFFFFF, 0);
        h.staaf(0, 0.9f, 0, 0, 0.05f, 0, 0.2f, Blocks.IRON_BLOCK.defaultBlockState(), 0xFFC0C0C8, 0);
        h.staaf(-ARM, -2.4f, 0, -1.2f, 0.8f, 0, 0.3f, HOUT, 0xFFFFFFFF, 0);
        h.staaf(-ARM, 0.6f, 0, -ARM, 4.4f, 0, 0.35f, HOUT, 0xFFFFFFFF, 0);
        h.staaf(-ARM, 4.2f, 0, -ARM, 3.0f, 1.6f, 0.1f, Blocks.GREEN_WOOL.defaultBlockState(), 0xFFFFFFFF, 0);
        kop = h.klaar();
    }

    /** The mast stands this far to the left of the cable (riders pass beside it). */
    private static final float ARM = 4f;

    private static void kabels(Tekenaar t, Vec3 o, Vec3 cam, ClientLevel level) {
        zorg();
        for (Banen.Baan b : Banen.ALLE.values()) {
            if (b.soort != Banen.Soort.KABEL || !dichtbij(b, cam)) {
                continue;
            }
            t.push();
            naar(t, b.punten[0], o);
            t.deel(KABEL.get(b.id));
            t.pop();
            for (Vec3 m : b.masten) {
                double w = b.bij(m.x, m.z);
                Vec3 d = b.richting(w);
                double len = Math.hypot(d.x, d.z);
                if (len < 1e-4) {
                    continue;
                }
                // left of the way it goes (in x/z: (dz, -dx))
                double lx = d.z / len, lz = -d.x / len;
                int gx = Mth.floor(m.x + lx * ARM), gz = Mth.floor(m.z + lz * ARM);
                if (!level.hasChunk(gx >> 4, gz >> 4)) {
                    continue;
                }
                double grond = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
                t.push();
                naar(t, new Vec3(m.x + lx * ARM, grond - 1, m.z + lz * ARM), o).schaal(1, (float) Math.max(1, m.y + 1 - grond), 1);
                t.deel(poot);
                t.pop();
                t.push();
                // the head's -x points to the left of the track
                naar(t, m, o).draaiY((float) Math.toDegrees(Math.atan2(lz, -lx)));
                t.deel(kop);
                t.pop();
            }
        }
    }

    private static boolean dichtbij(Banen.Baan b, Vec3 cam) {
        for (int i = 0; i < b.punten.length; i += 3) {
            if (b.punten[i].distanceToSqr(cam) < KABEL_ZICHT * KABEL_ZICHT) {
                return true;
            }
        }
        return false;
    }

    // ---- the seat ------------------------------------------------------------------------------------------------------------------

    /** What a rider sits in. */
    public static class Zitje extends EntityRenderer<BaanZitje, Zitje.ZState> {
        private static Object set;
        private static Mesh stoel, eikel;

        public static class ZState extends EntityRenderState {
            float yaw, pitch, t;
            Banen.Soort soort = Banen.Soort.KABEL;
        }

        public Zitje(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0;
        }

        @Override
        protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(BaanZitje e) {
            return e.getBoundingBox().inflate(9, 9, 9);
        }

        @Override
        public ZState createRenderState() {
            return new ZState();
        }

        @Override
        public void extractRenderState(BaanZitje e, ZState s, float partial) {
            super.extractRenderState(e, s, partial);
            Vec3 d = e.rit().baan().richting(e.weg(partial));
            s.yaw = (float) Math.toDegrees(Math.atan2(-d.z, d.x));
            s.pitch = (float) Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
            s.soort = e.rit().baan().soort;
            s.t = (e.level().getGameTime() % 1_728_000L + partial) / 20f;
        }

        private static void zorg() {
            Object nu = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
            if (nu == set) {
                return;
            }
            set = nu;
            BlockState tint = HOUT;
            stoel = Mesh.bouwer()
                    .staaf(-0.1f, (float) Banen.HANG, 0, -0.1f, 0.2f, 0, 0.1f, Blocks.BROWN_WOOL.defaultBlockState(), 0xFFB08A60, 0)   // the rope
                    .staaf(0, 0.1f, -0.6f, 0, 0.1f, 0.6f, 0.35f, tint, 0xFFFFFFFF, 0)                                                    // the seat board
                    .staaf(-0.35f, (float) Banen.HANG + 0.25f, 0, 0.35f, (float) Banen.HANG + 0.25f, 0, 0.35f, Blocks.IRON_BLOCK.defaultBlockState(), 0xFFB8B8C0, 0)
                    .klaar();
            Voxels e = new Voxels();   // an acorn cap (eighths)
            for (int x = -6; x <= 6; x++) {
                for (int z = -5; z <= 5; z++) {
                    double r = Math.hypot(x / 6.0, z / 5.0);
                    if (r <= 1) {
                        e.zet(x, 0, z, DONKER);
                        if (r > 0.72) {
                            e.zet(x, 1, z, DONKER).zet(x, 2, z, r > 0.85 ? HOUT : DONKER);
                        }
                    }
                }
            }
            eikel = Mesh.bouwer().voxels(e, 0.125f, 0.5f, 0, 0.5f).klaar();
        }

        @Override
        public void submit(ZState s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            zorg();
            Tekenaar t = new Tekenaar(s.yaw, s.lightCoords, (float) Math.sqrt(s.distanceToCameraSq), false);
            switch (s.soort) {
                case KABEL -> t.deel(stoel);
                case GLIJ -> t.draaiZ(s.pitch).deel(eikel);
                case ZWAAN -> {
                    Z8Vox v = Z8Vox.van("zwaan_rit");
                    if (v != null) {
                        t.zet(0, (float) Math.sin(s.t * 1.1f) * 0.1f, 0);
                        Vector3f kijk = new Vector3f((float) (camera.pos.x - s.x), (float) (camera.pos.y - s.y), (float) (camera.pos.z - s.z));
                        v.teken(t, kijk, s.lightCoords);
                    }
                }
            }
            t.verstuur(pose, collector);
            super.submit(s, pose, collector, camera);
        }
    }

    // ---- the things to click ---------------------------------------------------------------------------------------------------------

    /** The post of a track, a pulley, the counterweights, the music stand. */
    public static class Toestel extends EntityRenderer<Z8Toestel, Toestel.TState> {
        private static Object set;
        private static final java.util.EnumMap<Toestellen.Soort, Mesh> MESH = new java.util.EnumMap<>(Toestellen.Soort.class);
        private static Mesh wiel;

        public static class TState extends EntityRenderState {
            float yaw, t;
            Toestellen.Soort soort;
        }

        public Toestel(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0;
        }

        @Override
        public TState createRenderState() {
            return new TState();
        }

        @Override
        public void extractRenderState(Z8Toestel e, TState s, float partial) {
            super.extractRenderState(e, s, partial);
            Toestellen.Toestel t = Toestellen.ALLE.get(e.toestel());
            s.soort = t == null ? null : t.soort();
            s.yaw = e.getYRot();
            s.t = (e.level().getGameTime() % 1_728_000L + partial) / 20f;
        }

        private static void zorg() {
            Object nu = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
            if (nu == set) {
                return;
            }
            set = nu;
            BlockState goud = Blocks.GOLD_BLOCK.defaultBlockState(), ijzer = Blocks.IRON_BLOCK.defaultBlockState(), groen = Blocks.GREEN_WOOL.defaultBlockState(),
                    blauw = Blocks.BLUE_WOOL.defaultBlockState(), wit = Blocks.WHITE_WOOL.defaultBlockState(), oranje = Blocks.ORANGE_WOOL.defaultBlockState();
            for (Toestellen.Soort s : Toestellen.Soort.values()) {
                Voxels v = new Voxels();   // (eighths of a block; x -4..4, z -4..4)
                v.blok(-3, 0, -3, 3, 0, 3, DONKER).blok(-1, 1, -1, 0, 10, 0, HOUT);
                switch (s) {
                    case KABEL -> {   // a lever with a hanging handle and a little flag
                        v.blok(-1, 11, -4, 0, 11, 4, HOUT).blok(-1, 8, 3, 0, 10, 4, ijzer).blok(-1, 7, 2, 0, 7, 5, goud).blok(-1, 12, -1, 0, 16, 0, HOUT)
                                .blok(0, 14, 0, 4, 16, 0, groen).blok(1, 15, 0, 4, 15, 0, oranje);
                    }
                    case GLIJBAAN -> {   // a stack of acorn caps
                        v.blok(-4, 1, 1, 2, 1, 4, DONKER).blok(-3, 2, 1, 1, 2, 4, HOUT).blok(-4, 3, 1, 2, 3, 4, DONKER).blok(-3, 4, 1, 1, 4, 4, HOUT)
                                .blok(-3, 8, -1, 2, 10, -1, groen).blok(-2, 9, -1, 1, 9, -1, oranje);
                    }
                    case STEIGER -> v.blok(-4, 8, 0, 3, 13, 0, blauw).blok(-2, 9, 0, 1, 12, 0, wit).blok(-1, 14, -1, 0, 14, 0, goud);   // the swan sign
                    case KATROL -> v.blok(-1, 11, -1, 0, 13, 0, HOUT).blok(-1, 13, 0, 0, 13, 5, HOUT).blok(-1, 2, 4, 0, 9, 4, Blocks.BROWN_WOOL.defaultBlockState());
                    case GEWICHTEN -> {   // five weights on a beam, small to big
                        v.blok(-5, 11, -1, 5, 11, 0, HOUT);
                        for (int i = 0; i < 5; i++) {
                            int x = -5 + i * 2, g = 1 + i;
                            v.blok(x, 10 - g, -1, x + (i == 4 ? 1 : 0), 9, 0, i % 2 == 0 ? ijzer : goud).zet(x, 10, 0, ijzer);
                        }
                    }
                    case LESSENAAR -> v.blok(-4, 10, 0, 3, 10, 2, DONKER).blok(-4, 11, 1, 3, 13, 1, DONKER).blok(-3, 11, 0, 2, 13, 0, wit).blok(-2, 12, 0, 1, 12, 0, blauw);
                }
                MESH.put(s, Mesh.bouwer().voxels(v, 0.125f, 0, 0, 0).klaar());
            }
            Voxels w = new Voxels();
            for (int y = -3; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    double r = Math.hypot(y, z);
                    if (r <= 3.2 && (r > 2 || y == 0 || z == 0)) {
                        w.zet(0, y, z, r < 1 ? goud : DONKER);
                    }
                }
            }
            wiel = Mesh.bouwer().voxels(w, 0.125f, 0.5f, 0.5f, 0.5f).klaar();
        }

        @Override
        public void submit(TState s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            if (s.soort != null) {
                zorg();
                Tekenaar t = new Tekenaar(-s.yaw, s.lightCoords, (float) Math.sqrt(s.distanceToCameraSq), false);
                t.deel(MESH.get(s.soort));
                if (s.soort == Toestellen.Soort.KATROL) {
                    t.push().zet(-0.2f, 1.35f, 0.55f).draaiX((float) Math.sin(s.t * 0.8f) * 20f).deel(wiel).pop();
                }
                t.verstuur(pose, collector);
            }
            super.submit(s, pose, collector, camera);
        }
    }
}
