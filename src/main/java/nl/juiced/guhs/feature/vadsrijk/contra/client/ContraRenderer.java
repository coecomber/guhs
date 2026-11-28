package nl.juiced.guhs.feature.vadsrijk.contra.client;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraBlokEntity;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraSoort;

/**
 * VW-CONTRA: draws the moving parts of a machine from its anchor. Culled by the frustum (the box its parts can reach, turned with
 * the facing) and by distance (per kind, {@link ContraSoort#zicht}); far away the models leave out the small things. One light
 * for the whole machine (the brightest of a few spots around it, cheap), glowing parts glow by themselves.
 */
public class ContraRenderer implements BlockEntityRenderer<ContraBlokEntity, ContraRenderer.State> {
    static final Map<ContraSoort, Model> MODELLEN = new EnumMap<>(ContraSoort.class);

    static {
        MODELLEN.put(ContraSoort.RADERKADE, new RaderkadeModel());
        MODELLEN.put(ContraSoort.ZONNEKROON, new ZonnekroonModel());
        MODELLEN.put(ContraSoort.STORMVANGER, new StormvangerModel());
        MODELLEN.put(ContraSoort.WINDVLIEGER, new WindvliegerModel());
        MODELLEN.put(ContraSoort.POORTWACHTER, new PoortwachterModel());
        MODELLEN.put(ContraSoort.STOOMGEISERS, new StoomgeisersModel());
        MODELLEN.put(ContraSoort.HEMELORRERY, new HemelorreryModel());
        MODELLEN.put(ContraSoort.RADERLIFT, new RaderliftModel());
        MODELLEN.put(ContraSoort.BUBBELBATTERIJEN, new BatterijenModel());
        MODELLEN.put(ContraSoort.VADSSCHROEF, new VadsschroefModel());
        MODELLEN.put(ContraSoort.STOOMCARROUSEL, new CarrouselModel());
        MODELLEN.put(ContraSoort.GUHRAD, new GuhradModel());
        MODELLEN.put(ContraSoort.KLOKSPITS, new KlokspitsModel());   // Z7-STAD
        MODELLEN.put(ContraSoort.TRAMRING, new TramModel());   // Z7-STAD
    }

    public static class State extends BlockEntityRenderState {
        final Model.Staat staat = new Model.Staat();
    }

    public ContraRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    /** Fills the per-frame facts (also used by the client tick). */
    static void vul(Model.Staat s, ContraBlokEntity be, float partialTick, Vec3 camera) {
        Level level = be.getLevel();
        s.be = be;
        s.soort = be.soort();
        s.facing = be.facing();
        s.pos = be.getBlockPos();
        long gt = level == null ? 0 : level.getGameTime();
        s.t = ((gt % 1728000L) + partialTick) / 20f;
        s.dag = level == null ? 6000 : ((level.getDefaultClockTime() % 24000L) + partialTick);
        s.fase = Model.hash((int) (s.pos.asLong() ^ (s.pos.asLong() >>> 32))) * 97f;
        for (int i = 0; i < ContraBlokEntity.TORENS; i++) {
            s.vulling[i] = be.vulling(i);
        }
        // Z7-STAD: per player: silent (frozen, no glow) or running (eased in from where it stood), the batteries per ward
        nl.juiced.guhs.feature.vadsrijk.zone7.stad.client.StadClient.machine(be, s.t, s.vulling);
        s.stil = be.stil;
        s.t = be.tZicht;
        if (s.stil) {
            s.dag = 6000;
        }
        double dx = camera.x - (s.pos.getX() + 0.5), dy = camera.y - s.pos.getY(), dz = camera.z - (s.pos.getZ() + 0.5);
        s.afstand = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        double a = Math.toRadians(-s.yaw()), c = Math.cos(a), sn = Math.sin(a);
        s.kijk.set((float) (dx * c + dz * sn), (float) dy, (float) (-dx * sn + dz * c));
        s.licht = level == null ? 0xF000F0 : licht(level, s);
    }

    /** The brightest block and sky light of a few spots around the machine. */
    private static int licht(Level level, Model.Staat s) {
        int blok = 0, lucht = 0;
        int midden = (s.soort.y0 + s.soort.y1) / 2;
        int[][] plekken = {{0, 1, 0}, {0, midden, 0}, {0, s.soort.y1, 0}, {0, 1, s.soort.z1}, {s.soort.x1, midden, 0}, {s.soort.x0, midden, 0}};
        for (int[] p : plekken) {
            Vec3 w = s.wereld(p[0], p[1], p[2]);
            int l = LevelRenderer.getLightCoords(level, BlockPos.containing(w));
            blok = Math.max(blok, (l >> 4) & 0xF);
            lucht = Math.max(lucht, (l >> 20) & 0xF);
        }
        return (blok << 4) | (lucht << 20);
    }

    @Override
    public void extractRenderState(ContraBlokEntity be, State state, float partialTick, Vec3 camera, @Nullable ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breaking);
        vul(state.staat, be, partialTick, camera);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Model.Staat s = state.staat;
        Model m = MODELLEN.get(s.soort);
        if (m == null) {
            return;
        }
        m.zorg();
        Tekenaar t = new Tekenaar(s.yaw(), s.licht, s.afstand);
        t.gloed = !s.stil;   // Z7-STAD
        m.teken(t, s);
        t.verstuur(pose, collector);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRender(ContraBlokEntity be, Vec3 camera) {
        return Vec3.atCenterOf(be.getBlockPos()).closerThan(camera, be.soort().zicht);
    }

    @Override
    public AABB getRenderBoundingBox(ContraBlokEntity be) {
        ContraSoort s = be.soort();
        BlockPos p = be.getBlockPos();
        double a = Math.toRadians(be.facing().toYRot());
        // (turned box: take the bounding box of its 4 turned corners)
        double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (int x : new int[]{s.x0, s.x1 + 1}) {
            for (int z : new int[]{s.z0, s.z1 + 1}) {
                double lx = x - 0.5, lz = z - 0.5;
                double c = Math.cos(-a), sn = Math.sin(-a);
                double wx = lx * c + lz * sn, wz = -lx * sn + lz * c;
                minX = Math.min(minX, wx);
                maxX = Math.max(maxX, wx);
                minZ = Math.min(minZ, wz);
                maxZ = Math.max(maxZ, wz);
            }
        }
        return new AABB(p.getX() + 0.5 + minX, p.getY() + s.y0, p.getZ() + 0.5 + minZ, p.getX() + 0.5 + maxX, p.getY() + s.y1 + 1, p.getZ() + 0.5 + maxZ);
    }
}
