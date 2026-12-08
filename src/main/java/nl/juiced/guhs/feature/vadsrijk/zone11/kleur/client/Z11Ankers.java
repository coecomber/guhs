package nl.juiced.guhs.feature.vadsrijk.zone11.kleur.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Kleur;

/**
 * Zone 11 kleur, client: per-viewer looks at the contract's anchors, without a decor block of their own (nothing to place for the builders):
 * <ul>
 * <li>na_2 "Welgenoeg": once {@code zone11_welgenoeg} is on, a painted plank reading WEL is nailed over the NOOIT sign of the board at
 * {@code zone11_bord} (BURCHT / WEL / GENOEG). The sign is found by its text near the anchor, so the plank follows the sign's facing.</li>
 * <li>The offering bowls of De Hongertrappen ({@code vr_zone11_offerschaal} at {@code zone11_offerschaal_<n>}): a little gift lies in a bowl
 * once its switch {@code zone11_offerschaal_<n>} is on; after ring IV is freed every bowl overflows with flowers (VERHAAL11 5.2).</li>
 * </ul>
 * Per frame and only within 48 blocks; the spots are looked up once.
 */
final class Z11Ankers {
    static final double ZICHT = 48;
    private static final Identifier PLANK = Guhs.id("textures/vadsrijk/zone11/plank_welgenoeg.png");
    private static final Map<BlockState, List<BakedQuad>> QUADS = new HashMap<>();
    /** anchor id -> the found spot (null: looked, not there). */
    private static final Map<String, BlockPos> GEVONDEN = new HashMap<>();
    private static final Map<String, Boolean> GEZOCHT = new HashMap<>();
    @Nullable
    private static ClientLevel level;

    private Z11Ankers() {
    }

    static void vergeet() {
        QUADS.clear();
        GEVONDEN.clear();
        GEZOCHT.clear();
        level = null;
    }

    static void teken(RenderLevelStageEvent.AfterTranslucentBlocks e) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (l == null || mc.player == null || !Vadsrijk.in(l)) {
            return;
        }
        if (l != level) {
            vergeet();
            level = l;
        }
        Vec3 cam = e.getLevelRenderState().cameraRenderState.pos;
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        // na_2: WEL over NOOIT
        if (Z11Stand.Client.vlag(Z11Ids.VLAG_WELGENOEG)) {
            BlockPos bord = Z11WereldPlekken.plek("zone11_bord");
            if (bord != null && Vec3.atCenterOf(bord).closerThan(cam, ZICHT)) {
                BlockPos sign = zoek("zone11_bord", l, bord);
                if (sign != null) {
                    plank(pose, buffers, cam, l, sign);
                }
            }
        }
        // the offering bowls
        boolean vol = Z11Kleur.Client.vrij(4);
        for (int n = 1; n <= 10; n++) {
            String id = "zone11_offerschaal_" + n;
            BlockPos a = Z11WereldPlekken.plek(id);
            if (a == null || !Vec3.atCenterOf(a).closerThan(cam, ZICHT)) {
                continue;
            }
            boolean gift = Z11Stand.Client.schakelaar(id);
            if (!gift && !vol) {
                continue;
            }
            BlockPos schaal = zoek(id, l, a);
            if (schaal != null) {
                schaal(pose, buffers, cam, l, schaal, gift, vol, n);
            }
        }
    }

    /** The spot near an anchor: the NOOIT sign for the board, the bowl block for a bowl. Looked up once per anchor (while its chunks are there). */
    @Nullable
    private static BlockPos zoek(String id, ClientLevel l, BlockPos a) {
        if (GEZOCHT.containsKey(id)) {
            return GEVONDEN.get(id);
        }
        if (!l.isLoaded(a)) {
            return null;
        }
        BlockPos gevonden = null;
        boolean bord = id.equals("zone11_bord");
        for (BlockPos b : BlockPos.betweenClosed(a.offset(-4, -2, -4), a.offset(4, 4, 4))) {
            BlockState st = l.getBlockState(b);
            if (bord) {
                if (st.getBlock() instanceof WallSignBlock && l.getBlockEntity(b) instanceof SignBlockEntity se && leest(se, "NOOIT")) {
                    gevonden = b.immutable();
                    break;
                }
            } else if (BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath().equals("vr_zone11_offerschaal")) {
                gevonden = b.immutable();
                break;
            }
        }
        GEZOCHT.put(id, true);
        GEVONDEN.put(id, gevonden);
        return gevonden;
    }

    private static boolean leest(SignBlockEntity se, String woord) {
        for (var regel : se.getFrontText().getMessages(false)) {
            if (regel.getString().trim().equalsIgnoreCase(woord)) {
                return true;
            }
        }
        return false;
    }

    /** The painted plank just in front of the sign's face. */
    private static void plank(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, ClientLevel l, BlockPos sign) {
        Direction f = l.getBlockState(sign).getValue(WallSignBlock.FACING);
        int licht = LevelRenderer.getLightCoords(l, sign);
        pose.pushPose();
        pose.translate(sign.getX() + 0.5 - cam.x, sign.getY() - cam.y, sign.getZ() + 0.5 - cam.z);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-f.toYRot()));
        // a wall sign's face lies 2/16 from the wall: the plank a hair in front of it (front = +z)
        Matrix4f m = pose.last().pose();
        RenderType rt = RenderTypes.entityCutout(PLANK);
        VertexConsumer vc = buffers.getBuffer(rt);
        float x0 = -0.56f, x1 = 0.56f, y0 = 0.26f, y1 = 0.80f, z = -0.5f + 2.6f / 16f;
        hoek(vc, m, pose.last(), x0, y1, z, 0, 0, licht);
        hoek(vc, m, pose.last(), x0, y0, z, 0, 1, licht);
        hoek(vc, m, pose.last(), x1, y0, z, 1, 1, licht);
        hoek(vc, m, pose.last(), x1, y1, z, 1, 0, licht);
        pose.popPose();
        buffers.endBatch(rt);
    }

    private static void hoek(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, float x, float y, float z, float u, float v, int licht) {
        vc.addVertex(m, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(last, 0, 0, 1);
    }

    /** In the bowl: a gift (a loaf and petals); after ring IV, flowers spilling over. */
    private static void schaal(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, ClientLevel l, BlockPos b, boolean gift, boolean vol,
                               int n) {
        int licht = LevelRenderer.getLightCoords(l, b);
        RenderType rt = RenderTypes.cutoutMovingBlock();
        VertexConsumer vc = buffers.getBuffer(rt);
        float bx = (float) (b.getX() - cam.x), by = (float) (b.getY() - cam.y), bz = (float) (b.getZ() - cam.z);
        if (gift) {
            blok(pose, vc, Blocks.PINK_PETALS.defaultBlockState(), bx + 0.2f, by + 0.66f, bz + 0.2f, bx + 0.8f, by + 0.72f, bz + 0.8f, licht);
            blok(pose, vc, Blocks.HAY_BLOCK.defaultBlockState(), bx + 0.36f, by + 0.66f, bz + 0.3f, bx + 0.64f, by + 0.84f, bz + 0.62f, licht);
        }
        if (vol) {
            blok(pose, vc, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState(), bx + 0.05f, by + 0.62f, bz + 0.05f, bx + 0.95f, by + 1.05f, bz + 0.95f, licht);
            BlockState[] bloem = {Blocks.PINK_TULIP.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState()};
            blok(pose, vc, bloem[n % 3], bx + 0.15f, by + 0.95f, bz + 0.15f, bx + 0.85f, by + 1.65f, bz + 0.85f, licht);
            blok(pose, vc, Blocks.PINK_PETALS.defaultBlockState(), bx - 0.25f, by, bz - 0.25f, bx + 1.25f, by + 0.06f, bz + 1.25f, licht);
        }
        buffers.endBatch(rt);
    }

    private static List<BakedQuad> quads(BlockState s) {
        return QUADS.computeIfAbsent(s, st -> {
            List<BakedQuad> uit = new ArrayList<>();
            List<BlockStateModelPart> delen = new ArrayList<>();
            Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(st).collectParts(RandomSource.create(42L), delen);
            for (BlockStateModelPart deel : delen) {
                for (Direction d : Direction.values()) {
                    uit.addAll(deel.getQuads(d));
                }
                uit.addAll(deel.getQuads(null));
            }
            return uit;
        });
    }

    /** A vanilla block's quads stretched into the box (camera-relative coordinates); tinted parts get a fixed green (leaves). */
    private static void blok(PoseStack pose, VertexConsumer vc, BlockState st, float x0, float y0, float z0, float x1, float y1, float z1, int licht) {
        pose.pushPose();
        pose.translate(x0, y0, z0);
        pose.scale(x1 - x0, y1 - y0, z1 - z0);
        Matrix4f mat = pose.last().pose();
        Vector3f v = new Vector3f();
        for (BakedQuad q : quads(st)) {
            Direction d = q.direction();
            int kleur = q.materialInfo().tintIndex() >= 0 ? 0xFF6AAE48 : 0xFFFFFFFF;
            for (int k = 0; k < 4; k++) {
                mat.transformPosition(q.position(k), v);
                long uv = q.packedUV(k);
                vc.addVertex(v.x, v.y, v.z, kleur, UVPair.unpackU(uv), UVPair.unpackV(uv), OverlayTexture.NO_OVERLAY, licht, d.getStepX(), d.getStepY(),
                        d.getStepZ());
            }
        }
        pose.popPose();
    }
}
