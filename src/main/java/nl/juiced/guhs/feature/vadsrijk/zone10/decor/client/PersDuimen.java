package nl.juiced.guhs.feature.vadsrijk.zone10.decor.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Wereldstand;

/**
 * Zone 10 decor (z10-afwerking), client: the three thumbs of De Grote Pers press until the raid (BOUWPLAN10 8.3: "the client may move them").
 * <p><b>How, cheaply:</b> only while the viewer is within {@link Z10Wereldstand#DUIM_BIJ} blocks (horizontally) of the Pers and his
 * {@code zone10_duim_om} is off. Then the built thumb cells (a shell of ~1000 blocks each, read once from his own level) are swapped for invisible
 * barrier cells in his copy of the chunk sections (no light update, the server's collision stays: walking into a thumb never rubber-bands), and
 * the thumb is drawn per frame from the same block models, lifted by {@link Z10Wereldstand#duimHoogte}: only the faces that look outward (found
 * once by a flood from outside), with the light of the cell in front of each face (sampled every 5 s) and vanilla's side shading. About 3 000
 * quads for all three; nothing when far, nothing after the raid (the built blocks come back: the Pers stands still). A BOEM and some dust when a
 * thumb hits the bottom, within 64.
 */
final class PersDuimen {
    private record Vlak(BlockState st, int x, int y, int z, Direction d) {
    }

    private static final class Duim {
        final Map<BlockPos, BlockState> cellen = new HashMap<>();
        final List<Vlak> vlakken = new ArrayList<>();
        int[] licht = new int[0];
    }

    private static final double WEG = 80;
    @Nullable
    private static ClientLevel level;
    @Nullable
    private static Duim[] duimen;
    private static boolean verborgen;
    private static int klok;

    private PersDuimen() {
    }

    private static Vec3 midden() {
        return new Vec3(Z10Wereldstand.DUIM_X + 0.5, 140, Z10Wereldstand.DUIM_Z[1] + 0.5);
    }

    private static double horizontaal(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Every client tick (from WereldstandClient). */
    static void tik(Minecraft mc) {
        ClientLevel l = mc.level;
        if (l != level) {
            level = l;
            duimen = null;
            verborgen = false;
        }
        if (l == null || mc.player == null) {
            return;
        }
        klok++;
        boolean in = Vadsrijk.in(l) && Z10Wereldstand.duimenBewegen(Z10Stand.Client.nu());
        double d = horizontaal(mc.gameRenderer.getMainCamera().position(), midden());
        boolean wil = in && (verborgen ? d < WEG : d < Z10Wereldstand.DUIM_BIJ);
        if (wil && duimen == null && klok % 20 == 0) {
            duimen = lees(l);
        }
        if (wil && duimen != null && !verborgen) {
            verberg(l, true);
        } else if (!wil && verborgen) {
            verberg(l, false);
        }
        if (verborgen && duimen != null) {
            if (klok % 100 == 0) {
                for (Duim du : duimen) {
                    licht(l, du);
                }
            }
            long t = l.getGameTime();
            for (int n = 0; n < 3; n++) {
                if (Z10Wereldstand.duimBoem(n, t)) {
                    boem(l, n);
                }
            }
        }
    }

    /** A chunk came again from the server: hide the thumb cells in it again (they are the server's blocks now). */
    static void geladen(LevelChunk c) {
        if (verborgen && duimen != null && c.getLevel() == level) {
            for (Duim du : duimen) {
                for (Map.Entry<BlockPos, BlockState> e : du.cellen.entrySet()) {
                    BlockPos b = e.getKey();
                    if (b.getX() >> 4 == c.getPos().x() && b.getZ() >> 4 == c.getPos().z()) {
                        zet(c, b, Blocks.BARRIER.defaultBlockState());
                    }
                }
            }
        }
    }

    /** Reads the three thumbs from his level once (null until their chunks are there). */
    @Nullable
    private static Duim[] lees(ClientLevel l) {
        Duim[] uit = new Duim[3];
        for (int n = 0; n < 3; n++) {
            int cz = Z10Wereldstand.DUIM_Z[n];
            int x0 = Z10Wereldstand.DUIM_X - 10, x1 = Z10Wereldstand.DUIM_X + 10, z0 = cz - 8, z1 = cz + 8, y0 = Z10Wereldstand.DUIM_ONDER - 2,
                    y1 = Z10Wereldstand.DUIM_BOVEN + 1;
            if (!l.hasChunk(x0 >> 4, z0 >> 4) || !l.hasChunk(x1 >> 4, z1 >> 4) || !l.hasChunk(x0 >> 4, z1 >> 4) || !l.hasChunk(x1 >> 4, z0 >> 4)) {
                return null;
            }
            Duim du = new Duim();
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) {
                        BlockState st = l.getBlockState(m.set(x, y, z));
                        if (Z10Wereldstand.duimCel(n, x, y, z, st)) {
                            du.cellen.put(m.immutable(), st);
                        }
                    }
                }
            }
            if (du.cellen.isEmpty()) {
                return null;
            }
            // the outside: a flood through the box (one wider) over every cell that is not the thumb; faces toward it are drawn
            Set<BlockPos> buiten = new HashSet<>();
            ArrayDeque<BlockPos> rij = new ArrayDeque<>();
            BlockPos start = new BlockPos(x0 - 1, y0 - 1, z0 - 1);
            buiten.add(start);
            rij.add(start);
            while (!rij.isEmpty()) {
                BlockPos b = rij.poll();
                for (Direction d : Direction.values()) {
                    BlockPos q = b.relative(d);
                    if (q.getX() < x0 - 1 || q.getX() > x1 + 1 || q.getY() < y0 - 1 || q.getY() > y1 + 1 || q.getZ() < z0 - 1 || q.getZ() > z1 + 1
                            || du.cellen.containsKey(q) || !buiten.add(q)) {
                        continue;
                    }
                    rij.add(q);
                }
            }
            for (Map.Entry<BlockPos, BlockState> e : du.cellen.entrySet()) {
                BlockPos b = e.getKey();
                for (Direction d : Direction.values()) {
                    if (buiten.contains(b.relative(d))) {
                        du.vlakken.add(new Vlak(e.getValue(), b.getX(), b.getY(), b.getZ(), d));
                    }
                }
            }
            licht(l, du);
            uit[n] = du;
        }
        return uit;
    }

    private static void licht(ClientLevel l, Duim du) {
        int[] li = new int[du.vlakken.size()];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < li.length; i++) {
            Vlak v = du.vlakken.get(i);
            li[i] = LevelRenderer.getLightCoords(l, m.set(v.x() + v.d().getStepX(), v.y() + v.d().getStepY(), v.z() + v.d().getStepZ()));
        }
        du.licht = li;
    }

    /** Built cells -> invisible barrier (aan) or back, in his chunk copy only. */
    private static void verberg(ClientLevel l, boolean aan) {
        verborgen = aan;
        if (duimen == null) {
            return;
        }
        for (Duim du : duimen) {
            for (Map.Entry<BlockPos, BlockState> e : du.cellen.entrySet()) {
                BlockPos b = e.getKey();
                if (l.hasChunk(b.getX() >> 4, b.getZ() >> 4)) {
                    zet(l.getChunk(b.getX() >> 4, b.getZ() >> 4), b, aan ? Blocks.BARRIER.defaultBlockState() : e.getValue());
                }
            }
        }
    }

    private static void zet(LevelChunk c, BlockPos b, BlockState st) {
        int idx = c.getSectionIndex(b.getY());
        if (idx < 0 || idx >= c.getSectionsCount()) {
            return;
        }
        LevelChunkSection s = c.getSection(idx);
        if (s.getBlockState(b.getX() & 15, b.getY() & 15, b.getZ() & 15) != st) {
            s.setBlockState(b.getX() & 15, b.getY() & 15, b.getZ() & 15, st, false);
            Minecraft.getInstance().levelRenderer.setSectionDirty(c.getPos().x(), c.getSectionYFromSectionIndex(idx), c.getPos().z());
        }
    }

    private static void boem(ClientLevel l, int n) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 o = new Vec3(Z10Wereldstand.DUIM_X + 0.5, 125.2, Z10Wereldstand.DUIM_Z[n] + 0.5);
        if (mc.player == null || horizontaal(mc.player.position(), o) > Z10Wereldstand.DUIM_BIJ) {
            return;
        }
        l.playLocalSound(o.x, o.y, o.z, SoundEvents.ANVIL_LAND, SoundSource.AMBIENT, 0.6f, 0.45f, false);
        var r = l.getRandom();
        for (int i = 0; i < 10; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            l.addParticle(ParticleTypes.CLOUD, o.x + Math.cos(a) * 8.5, o.y, o.z + Math.sin(a) * 5.5, Math.cos(a) * 0.08, 0.02, Math.sin(a) * 0.08);
        }
    }

    // ---- per frame ---------------------------------------------------------------------------------------------------------------
    private static final float[] SCHADUW = {0.5f, 1f, 0.8f, 0.8f, 0.6f, 0.6f};   // (down, up, north, south, west, east: vanilla's side shading)

    static void teken(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        if (!verborgen || duimen == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (l == null) {
            return;
        }
        Vec3 cam = event.getLevelRenderState().cameraRenderState.pos;
        float tijd = l.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderTypes.cutoutMovingBlock();
        VertexConsumer vc = buffers.getBuffer(type);
        Matrix4f mat = pose.last().pose();
        Vector3f v = new Vector3f(), p = new Vector3f();
        for (int n = 0; n < 3; n++) {
            Duim du = duimen[n];
            float dy = Z10Wereldstand.duimHoogte(n, tijd);
            for (int i = 0; i < du.vlakken.size(); i++) {
                Vlak f = du.vlakken.get(i);
                List<BakedQuad> qs = DecorTekenaar.quads(f.st())[f.d().ordinal()];
                int c = (int) (255 * SCHADUW[f.d().ordinal()]);
                int kleur = 0xFF000000 | c << 16 | c << 8 | c;
                float ox = (float) (f.x() - cam.x), oy = (float) (f.y() + dy - cam.y), oz = (float) (f.z() - cam.z);
                int li = i < du.licht.length ? du.licht[i] : 0xF000F0;
                for (BakedQuad q : qs) {
                    for (int k = 0; k < 4; k++) {
                        p.set(q.position(k)).add(ox, oy, oz);
                        mat.transformPosition(p, v);
                        long uv = q.packedUV(k);
                        vc.addVertex(v.x, v.y, v.z, kleur, UVPair.unpackU(uv), UVPair.unpackV(uv), OverlayTexture.NO_OVERLAY, li, f.d().getStepX(),
                                f.d().getStepY(), f.d().getStepZ());
                    }
                }
            }
        }
        buffers.endBatch(type);
    }
}
