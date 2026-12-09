package nl.juiced.guhs.feature.vadsrijk.zone11.kleur.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11DecorBlok;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11DecorBlok.Soort;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Kleur;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11KleurRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Palet;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11TintBlok;

/**
 * Zone 11 kleur, layer B: draws {@code vr_zone11_decor} for this viewer, grey or freed (behind the wave), from vanilla block models (scaled
 * boxes) and a few own textures (posters, emblems, the glow). Local frame: origin = the block's bottom middle, +z = where its front looks.
 * Limits (BOUWPLAN11 4.2 B): drawn within {@link #ZICHT} (64), pumps, jaknikkers, sails, gates, the Schaal within {@link #VER} (160), the
 * Keizer's back within {@link #RUG}; pumps, jaknikkers and sails move only while grey and only within 64.
 */
public class Z11DecorRenderer implements BlockEntityRenderer<Z11DecorBlok.Anker, Z11DecorRenderer.State> {
    static final double ZICHT = 64, VER = 160, RUG = 400, BEWEEG = 64;
    private static final Identifier[] POSTER = {tex("poster_kind_0"), tex("poster_kind_1"), tex("poster_kind_2")};
    private static final Identifier POSTER_GRAUW = tex("poster_grauw"), GLOED = tex("gloed"), VLAK = tex("vlak");
    private static final Identifier[] EMBLEEM = {tex("embleem_1"), tex("embleem_2"), tex("embleem_3"), tex("embleem_4")};
    /** The gates' passages (BOUWPLAN11 1.2): width, height. */
    static final int[][] POORT = {{17, 15}, {17, 19}, {17, 25}, {18, 26}};
    private static final Map<BlockState, List<BlockStateModelPart>> DELEN = new HashMap<>();
    private static final int[] GEEN = new int[0];
    /** The camera's turn this frame (glow billboards face it). */
    private static org.joml.Quaternionf kijk = new org.joml.Quaternionf();

    private static Identifier tex(String n) {
        return Guhs.id("textures/vadsrijk/zone11/" + n + ".png");
    }

    public static class State extends BlockEntityRenderState {
        Soort soort = Soort.POSTER;
        int ring;
        boolean vrij, zichtbaar, beweeg;
        float yaw, tijd, afstand, open;
        long zaad;
        /** the garden's cells relative to the block: {dx, dz, 0 = bed / 1 = path} */
        int[][] bedden;
        /** Knus's fourth sock hangs here (VERHAAL11 9.5: one per ring, at an odd spot) */
        boolean sok;
    }

    /** Per garden anchor: its bed and path cells (scanned once: the bare earth / planks one below, air at its level). */
    private static final Map<Long, int[][]> BEDDEN = new HashMap<>();

    private static int[][] bedden(Level level, BlockPos p) {
        return BEDDEN.computeIfAbsent(p.asLong(), k -> {
            List<int[]> uit = new ArrayList<>();
            for (int dx = -7; dx <= 7; dx++) {
                for (int dz = -7; dz <= 7; dz++) {
                    BlockPos b = p.offset(dx, -1, dz);
                    if (!level.getBlockState(b.above()).isAir() && !(dx == 0 && dz == 0)) {
                        continue;
                    }
                    BlockState st = level.getBlockState(b);
                    if (st.is(Z11KleurRegistry.AARDE.get()) || st.is(Blocks.COARSE_DIRT) || st.is(Blocks.DIRT) || st.is(Blocks.FARMLAND)) {
                        uit.add(new int[] {dx, dz, 0});
                    } else if (st.is(Blocks.SPRUCE_PLANKS) && (dx + dz) % 2 == 0) {
                        uit.add(new int[] {dx, dz, 1});
                    }
                }
            }
            return uit.toArray(new int[0][]);
        });
    }

    public Z11DecorRenderer(BlockEntityRendererProvider.Context context) {
    }

    static void vergeet() {
        DELEN.clear();
        BEDDEN.clear();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return (int) RUG;
    }

    static double zicht(Soort s) {
        return switch (s) {
            case KEIZERRUG -> RUG;
            case POMP, JAKNIKKER, WIEK, SCHAAL_VOL, POORTDEUR_1, POORTDEUR_2, POORTDEUR_3, POORTDEUR_4, VATTING_1, VATTING_2, VATTING_3, VATTING_4,
                 TORENBAAN -> VER;
            default -> ZICHT;
        };
    }

    @Override
    public boolean shouldRender(Z11DecorBlok.Anker be, Vec3 camera) {
        return Vec3.atCenterOf(be.getBlockPos()).closerThan(camera, zicht(be.soort()));
    }

    @Override
    public AABB getRenderBoundingBox(Z11DecorBlok.Anker be) {
        BlockPos p = be.getBlockPos();
        return switch (be.soort()) {
            case SCHAAL_VOL -> new AABB(p).inflate(120, 3, 120);
            case KEIZERRUG -> new AABB(p).inflate(140, 20, 140);
            case POORTDEUR_1, POORTDEUR_2, POORTDEUR_3, POORTDEUR_4 -> new AABB(p).inflate(12, 0, 12).expandTowards(0, 27, 0);
            case WIEK -> new AABB(p).inflate(9);
            case JAKNIKKER -> new AABB(p).inflate(5, 0, 5).expandTowards(0, 6, 0);
            case TORENBAAN -> new AABB(p).inflate(2, 0, 2).expandTowards(0, 11, 0);
            case MOESTUIN -> new AABB(p).inflate(8, 1, 8);
            case VATTING_1, VATTING_2, VATTING_3, VATTING_4 -> new AABB(p).inflate(12).expandTowards(0, 4, 0);
            default -> new AABB(p).inflate(2, 0, 2).expandTowards(0, 6, 0);
        };
    }

    // ---- per frame ------------------------------------------------------------------------------------------------------------------
    @Override
    public void extractRenderState(Z11DecorBlok.Anker be, State s, float pt, Vec3 camera, @Nullable ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(be, s, pt, camera, breaking);
        BlockPos p = be.getBlockPos();
        s.soort = be.soort();
        s.ring = be.ring();
        // the gate parts face outward along the gate's real angle (gate 1 ~222, De Duimpoort ~228: not a compass direction)
        s.yaw = be.soort().poort() > 0 ? Z11DecorBlok.poortYaw(be.soort().poort()) : be.facing().toYRot();
        Level level = be.getLevel();
        s.tijd = level == null ? 0 : (level.getGameTime() % 240000L) + pt;
        s.afstand = (float) Math.sqrt(camera.distanceToSqr(Vec3.atCenterOf(p)));
        s.zaad = p.asLong();
        int bits = Z11Kleur.Client.bits();
        s.zichtbaar = Z11DecorBlok.zichtbaar(s.soort, s.ring, bits);
        s.vrij = s.soort.muur() ? Z11Kleur.Client.poortOpen(s.soort.poort() > 0 ? s.soort.poort() : s.ring)
                : Z11Kleur.Client.vrijOp(s.ring, p.getX() + 0.5, p.getZ() + 0.5);
        s.sok = s.soort == Soort.VATTING_1 || s.soort == Soort.POORTDEUR_4 || s.soort == Soort.JAKNIKKER && Z11DecorClient.sokJaknikker() == be;
        if (s.soort == Soort.MOESTUIN) {
            s.vrij = nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand.Client.schakelaar(Z11DecorBlok.moestuin(s.ring));
            s.bedden = s.vrij && level != null ? bedden(level, p) : null;
        }
        s.beweeg = !s.vrij && s.afstand < BEWEEG;
        s.open = s.soort.poort() > 0 ? Z11DecorClient.deur(s.soort.poort(), pt) : s.vrij ? 1 : 0;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector c, CameraRenderState camera) {
        if (!s.zichtbaar) {
            return;
        }
        kijk = camera.orientation;
        pose.pushPose();
        pose.translate(0.5f, 0f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(-s.yaw));
        switch (s.soort) {
            case POSTER -> poster(s, pose, c);
            case BUIS_BLOESEM -> buis(s, pose, c);
            case POMP -> pomp(s, pose, c);
            case JAKNIKKER -> jaknikker(s, pose, c);
            case WIEK -> wiek(s, pose, c);
            case LAMPJE -> lampje(s, pose, c);
            case FONTEIN -> fontein(s, pose, c);
            case TORENBAAN -> torenbaan(s, pose, c);
            case POORTDEUR_1, POORTDEUR_2, POORTDEUR_3, POORTDEUR_4 -> deur(s, pose, c);
            case VATTING_1, VATTING_2, VATTING_3, VATTING_4 -> vatting(s, pose, c);
            case BORD -> bord(s, pose, c);
            case SCHAAL_VOL -> schaal(s, pose, c);
            case KEIZERRUG -> rug(s, pose, c);
            case TOETER -> toeter(s, pose, c);
            case MOESTUIN -> moestuin(s, pose, c);
        }
        pose.popPose();
    }

    // ---- drawing helpers ------------------------------------------------------------------------------------------------------------
    static List<BlockStateModelPart> delen(BlockState st) {
        return DELEN.computeIfAbsent(st, b -> {
            List<BlockStateModelPart> l = new ArrayList<>();
            Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(b).collectParts(RandomSource.create(42L), l);
            return l;
        });
    }

    /** A vanilla block's model stretched into the box (local coordinates). */
    static void blok(PoseStack pose, SubmitNodeCollector c, BlockState st, float x0, float y0, float z0, float x1, float y1, float z1, int licht,
                     int[] tint) {
        pose.pushPose();
        pose.translate(x0, y0, z0);
        pose.scale(x1 - x0, y1 - y0, z1 - z0);
        RenderType rt = st.is(Blocks.LIGHT_BLUE_STAINED_GLASS) || st.is(Blocks.PINK_STAINED_GLASS) ? Sheets.translucentBlockSheet() : Sheets.cutoutBlockSheet();
        c.submitBlockModel(pose, rt, delen(st), tint, licht, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    static void blok(PoseStack pose, SubmitNodeCollector c, BlockState st, float x0, float y0, float z0, float x1, float y1, float z1, int licht) {
        blok(pose, c, st, x0, y0, z0, x1, y1, z1, licht, GEEN);
    }

    /** Unit blocks filling the box (big parts that should not look stretched). */
    static void tegels(PoseStack pose, SubmitNodeCollector c, BlockState st, int x0, int y0, int z0, int x1, int y1, int z1, int licht, int[] tint) {
        for (int x = x0; x < x1; x++) {
            for (int y = y0; y < y1; y++) {
                for (int z = z0; z < z1; z++) {
                    boolean rand = x == x0 || x == x1 - 1 || y == y0 || y == y1 - 1 || z == z0 || z == z1 - 1;
                    if (rand) {
                        blok(pose, c, st, x, y, z, x + 1, y + 1, z + 1, licht, tint);
                    }
                }
            }
        }
    }

    /** A textured rectangle in the x-y plane at depth z, seen from both sides. */
    static void plaat(PoseStack pose, SubmitNodeCollector c, Identifier tex, float x0, float y0, float x1, float y1, float z, int kleur, int licht,
                      boolean gloei) {
        RenderType rt = gloei ? RenderTypes.entityTranslucentEmissive(tex) : RenderTypes.entityTranslucent(tex);
        c.submitCustomGeometry(pose, rt, (last, vc) -> {
            hoek(vc, last, x0, y1, z, 0, 0, kleur, licht, 1);
            hoek(vc, last, x0, y0, z, 0, 1, kleur, licht, 1);
            hoek(vc, last, x1, y0, z, 1, 1, kleur, licht, 1);
            hoek(vc, last, x1, y1, z, 1, 0, kleur, licht, 1);
            hoek(vc, last, x1, y1, z, 1, 0, kleur, licht, -1);
            hoek(vc, last, x1, y0, z, 1, 1, kleur, licht, -1);
            hoek(vc, last, x0, y0, z, 0, 1, kleur, licht, -1);
            hoek(vc, last, x0, y1, z, 0, 0, kleur, licht, -1);
        });
    }

    private static void hoek(VertexConsumer vc, PoseStack.Pose last, float x, float y, float z, float u, float v, int kleur, int licht, float n) {
        vc.addVertex(last, x, y, z).setColor(kleur).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(last, 0, 0, n);
    }

    private static void draai(PoseStack pose, float px, float py, float pz, com.mojang.math.Axis as, float graden) {
        pose.translate(px, py, pz);
        pose.mulPose(as.rotationDegrees(graden));
        pose.translate(-px, -py, -pz);
    }

    private static BlockState bloesem() {
        return Blocks.CHERRY_LEAVES.defaultBlockState();
    }

    /** A little blossom cluster at (x, y, z) of size r. */
    private static void tros(PoseStack pose, SubmitNodeCollector c, float x, float y, float z, float r, int licht) {
        blok(pose, c, bloesem(), x - r, y - r * 0.7f, z - r, x + r, y + r * 0.7f, z + r, licht);
        blok(pose, c, Blocks.PINK_TULIP.defaultBlockState(), x - r * 0.6f, y + r * 0.4f, z - r * 0.6f, x + r * 0.6f, y + r * 1.5f, z + r * 0.6f, licht);
    }

    // ---- the kinds ------------------------------------------------------------------------------------------------------------------
    /** A poster on the wall behind (MAGER IS MOOI, grey) / a child's drawing (freed). */
    private static void poster(State s, PoseStack pose, SubmitNodeCollector c) {
        Identifier t = s.vrij ? POSTER[(int) Math.floorMod(s.zaad * 31 + (s.zaad >> 20), 3L)] : POSTER_GRAUW;
        plaat(pose, c, t, -0.55f, 0.1f, 0.55f, 1.5f, -0.47f, 0xFFFFFFFF, s.lightCoords, false);
    }

    /** A break in the Vadsleiding (3 x 3 across, 2 along +z): grey = whole pipe; freed = broken, full of blossom. */
    private static void buis(State s, PoseStack pose, SubmitNodeCollector c) {
        BlockState buis = Z11KleurRegistry.LEIDING.get().defaultBlockState().setValue(Z11TintBlok.RING, Math.max(1, s.ring));
        int ring = Math.max(1, s.ring);
        int[] tint = {Z11Palet.kleur(Z11TintBlok.Soort.LEIDING, ring, 0, 0, s.vrij), Z11Palet.kleur(Z11TintBlok.Soort.LEIDING, ring, 0, 1, s.vrij)};
        if (!s.vrij) {
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = 0; z < 2; z++) {
                        if (x != 0 || y != 0) {
                            blok(pose, c, buis, x - 0.5f, y, z - 0.5f, x + 0.5f, y + 1, z + 0.5f, s.lightCoords, tint);
                        }
                    }
                }
            }
            return;
        }
        // jagged stubs on both ends
        long z = s.zaad;
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                if (x == 0 && y == 0) {
                    continue;
                }
                float a = 0.15f + 0.35f * (((z >> ((x + 2) * 3 + (y + 2))) & 3) / 3f);
                float b = 0.15f + 0.35f * (((z >> ((x + 2) * 5 + (y + 2) + 7)) & 3) / 3f);
                blok(pose, c, buis, x - 0.5f, y, -0.5f, x + 0.5f, y + 1, -0.5f + a, s.lightCoords, tint);
                blok(pose, c, buis, x - 0.5f, y, 1.5f - b, x + 0.5f, y + 1, 1.5f, s.lightCoords, tint);
            }
        }
        // the blossom bursting out
        float adem = 1 + 0.04f * Mth.sin(s.tijd * 0.08f);
        tros(pose, c, 0, 0.5f, 0.5f, 1.15f * adem, s.lightCoords);
        tros(pose, c, -1.1f, 1.6f, 0.2f, 0.7f * adem, s.lightCoords);
        tros(pose, c, 1.0f, 1.4f, 0.9f, 0.75f * adem, s.lightCoords);
        tros(pose, c, 0.3f, -0.6f, 0.7f, 0.6f * adem, s.lightCoords);
        blok(pose, c, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState(), -0.8f, 1.9f, -0.2f, 0.6f, 2.6f, 1.1f, s.lightCoords);
    }

    /** The village pump: base, column, spout and a handle that pumps while grey; freed: still, with flowers on top. */
    private static void pomp(State s, PoseStack pose, SubmitNodeCollector c) {
        int l = s.lightCoords;
        blok(pose, c, Blocks.STONE_BRICKS.defaultBlockState(), -0.6f, 0, -0.6f, 0.6f, 0.5f, 0.6f, l);
        blok(pose, c, s.vrij ? Blocks.OXIDIZED_COPPER.defaultBlockState() : Blocks.IRON_BLOCK.defaultBlockState(), -0.28f, 0.5f, -0.28f, 0.28f, 2.4f, 0.28f, l);
        blok(pose, c, Blocks.POLISHED_ANDESITE.defaultBlockState(), -0.34f, 2.4f, -0.34f, 0.34f, 2.62f, 0.34f, l);
        blok(pose, c, Blocks.IRON_BLOCK.defaultBlockState(), -0.1f, 1.62f, 0.2f, 0.1f, 1.8f, 0.85f, l);
        blok(pose, c, Blocks.IRON_BLOCK.defaultBlockState(), -0.12f, 1.48f, 0.72f, 0.12f, 1.66f, 0.9f, l);
        // a bucket under the spout
        blok(pose, c, Blocks.CAULDRON.defaultBlockState(), -0.3f, 0.5f, 0.6f, 0.3f, 1.0f, 1.2f, l);
        pose.pushPose();
        float hoek = s.beweeg ? 28 * Mth.sin(s.tijd * 0.22f) : -12;
        draai(pose, 0, 2.45f, -0.22f, Axis.XP, hoek);
        blok(pose, c, Blocks.DARK_OAK_PLANKS.defaultBlockState(), -0.07f, 2.38f, -1.45f, 0.07f, 2.52f, -0.12f, l);
        blok(pose, c, Blocks.DARK_OAK_PLANKS.defaultBlockState(), -0.11f, 2.34f, -1.6f, 0.11f, 2.56f, -1.38f, l);
        pose.popPose();
        if (s.vrij) {
            tros(pose, c, 0, 2.95f, 0, 0.45f, l);
            tros(pose, c, 0, 1.15f, 0.9f, 0.32f, l);
        }
    }

    /** A pumpjack: legs, the walking beam nodding while grey (within 64), horse head and counterweight; freed: still, a flower pot on its head. */
    private static void jaknikker(State s, PoseStack pose, SubmitNodeCollector c) {
        int l = s.lightCoords;
        BlockState ijzer = Blocks.IRON_BLOCK.defaultBlockState(), donker = Blocks.GRAY_CONCRETE.defaultBlockState();
        blok(pose, c, Blocks.SMOOTH_STONE.defaultBlockState(), -1.2f, 0, -3.2f, 1.2f, 0.3f, 3.4f, l);
        for (float x : new float[] {-0.75f, 0.55f}) {
            blok(pose, c, donker, x, 0.3f, -0.9f, x + 0.2f, 3.6f, -0.7f, l);
            blok(pose, c, donker, x, 0.3f, 0.7f, x + 0.2f, 3.6f, 0.9f, l);
        }
        blok(pose, c, ijzer, -0.8f, 3.55f, -0.15f, 0.8f, 3.75f, 0.15f, l);
        // the crank and gearbox at the back
        blok(pose, c, donker, -0.6f, 0.3f, -3.0f, 0.6f, 1.4f, -2.1f, l);
        pose.pushPose();
        float hoek = s.beweeg ? 16 * Mth.sin(s.tijd * 0.11f) : 2;
        draai(pose, 0, 3.65f, 0, Axis.XP, hoek);
        blok(pose, c, ijzer, -0.22f, 3.5f, -2.8f, 0.22f, 3.85f, 3.0f, l);
        // horse head
        blok(pose, c, donker, -0.32f, 2.5f, 2.8f, 0.32f, 4.1f, 3.5f, l);
        blok(pose, c, donker, -0.32f, 2.5f, 3.5f, 0.32f, 3.0f, 3.75f, l);
        // counterweight
        blok(pose, c, ijzer, -0.5f, 2.6f, -3.0f, 0.5f, 3.5f, -2.3f, l);
        if (s.sok) {
            sok(pose, c, 0.34f, 3.0f, 3.62f, 1.2f, l, s.tijd);
        }
        if (!s.beweeg && s.vrij) {
            blok(pose, c, Blocks.POTTED_PINK_TULIP.defaultBlockState(), -0.4f, 4.1f, 2.75f, 0.4f, 4.9f, 3.55f, l);
            tros(pose, c, 0, 3.0f, -2.65f, 0.45f, l);
        }
        pose.popPose();
    }

    /** Four mill sails round the front axis: turning while grey (within 64), still when freed. */
    private static void wiek(State s, PoseStack pose, SubmitNodeCollector c) {
        int l = s.lightCoords;
        float hoek = s.beweeg ? s.tijd * 1.6f % 360 : 15;
        blok(pose, c, Blocks.SPRUCE_PLANKS.defaultBlockState(), -0.4f, 0.1f, -0.2f, 0.4f, 0.9f, 0.6f, l);
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            draai(pose, 0, 0.5f, 0.45f, Axis.ZP, hoek + i * 90);
            blok(pose, c, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), -0.12f, 0.6f, 0.4f, 0.12f, 8.4f, 0.6f, l);
            blok(pose, c, s.vrij ? Blocks.PINK_WOOL.defaultBlockState() : Blocks.LIGHT_GRAY_WOOL.defaultBlockState(), 0.12f, 2.2f, 0.44f, 1.7f, 8.0f, 0.52f, l);
            pose.popPose();
        }
    }

    /** A lamp on a bracket from the wall behind: dark while grey, lit (glow) when freed. */
    private static void lampje(State s, PoseStack pose, SubmitNodeCollector c) {
        int sky = LightCoordsUtil.sky(s.lightCoords);
        int l = s.vrij ? LightCoordsUtil.FULL_BRIGHT : LightCoordsUtil.pack(0, Math.min(sky, 5));
        blok(pose, c, Blocks.DARK_OAK_PLANKS.defaultBlockState(), -0.05f, 0.82f, -0.5f, 0.05f, 0.92f, 0.05f, s.lightCoords);
        blok(pose, c, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), -0.5f, -0.05f, -0.5f, 0.5f, 0.95f, 0.5f, l);
        if (s.vrij) {
            pose.pushPose();
            pose.translate(0, 0.35f, 0);
            pose.mulPose(Axis.YP.rotationDegrees(s.yaw));
            pose.mulPose(kijk);
            plaat(pose, c, GLOED, -0.9f, -0.9f, 0.9f, 0.9f, 0, 0x90FFC870, LightCoordsUtil.FULL_BRIGHT, true);
            pose.popPose();
        }
    }

    /** The fountain basin's inside (3 x 3 round the block): dry grey muck / water with blossom on it. */
    private static void fontein(State s, PoseStack pose, SubmitNodeCollector c) {
        int l = s.lightCoords;
        if (!s.vrij) {
            blok(pose, c, Blocks.GRAY_CONCRETE_POWDER.defaultBlockState(), -1.5f, 0, -1.5f, 1.5f, 0.08f, 1.5f, l);
            return;
        }
        float golf = 0.02f * Mth.sin(s.tijd * 0.2f);
        blok(pose, c, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), -1.5f, 0, -1.5f, 1.5f, 0.42f + golf, 1.5f, l);
        blok(pose, c, Blocks.PINK_PETALS.defaultBlockState(), -1.4f, 0.43f + golf, -1.4f, 0.0f, 0.5f + golf, 0.0f, l);
        blok(pose, c, Blocks.PINK_PETALS.defaultBlockState(), 0.1f, 0.43f + golf, 0.2f, 1.4f, 0.5f + golf, 1.4f, l);
        tros(pose, c, 0, 0.9f, 0, 0.35f, l);
    }

    /** A band on a wall tower (3 wide, 10 high, on the wall behind): grey / the ring's colour, glowing, once its gate is open. */
    private static void torenbaan(State s, PoseStack pose, SubmitNodeCollector c) {
        int n = Math.max(1, Math.min(4, s.ring));
        BlockState st = s.vrij ? switch (n) {
            case 1 -> Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState();
            case 2 -> Blocks.PURPLE_CONCRETE.defaultBlockState();
            case 3 -> Blocks.YELLOW_CONCRETE.defaultBlockState();
            default -> Blocks.ORANGE_CONCRETE.defaultBlockState();
        } : Blocks.GRAY_CONCRETE.defaultBlockState();
        blok(pose, c, st, -1.5f, 0, -0.5f, 1.5f, 10, -0.38f, s.vrij ? LightCoordsUtil.FULL_BRIGHT : s.lightCoords);
    }

    /** The gate's two leaves (the block at the bottom middle of the passage, front = outside): shut, or swung inwards while it opens. */
    private static void deur(State s, PoseStack pose, SubmitNodeCollector c) {
        int n = s.soort.poort();
        int w = POORT[n - 1][0], h = POORT[n - 1][1];
        float half = w / 2f, open = s.open;
        BlockState plank = Blocks.DARK_OAK_PLANKS.defaultBlockState(), band = Blocks.IRON_BLOCK.defaultBlockState();
        int l = s.lightCoords;
        boolean fijn = s.afstand < ZICHT;
        for (int kant = -1; kant <= 1; kant += 2) {
            pose.pushPose();
            float hx = kant * half;
            draai(pose, hx, 0, 0, Axis.YP, -kant * 88 * zacht(open));
            float a = kant < 0 ? -half : 0, b = kant < 0 ? 0 : half;
            if (fijn) {
                for (int x = 0; x < Math.ceil(half); x++) {
                    float x0 = a + x, x1 = Math.min(b, x0 + 1);
                    for (int y = 0; y < h; y++) {
                        blok(pose, c, plank, x0, y, -0.5f, x1, y + 1, 0.5f, l);
                    }
                }
            } else {
                blok(pose, c, plank, a, 0, -0.5f, b, h, 0.5f, l);
            }
            for (int y = 2; y < h; y += 5) {
                blok(pose, c, band, a, y, 0.5f, b, y + 0.5f, 0.6f, l);
            }
            if (n == 4) {
                // the stone thumb seal, half on each leaf
                blok(pose, c, Blocks.SMOOTH_STONE.defaultBlockState(), kant < 0 ? -3 : 0, h * 0.4f, 0.5f, kant < 0 ? 0 : 3, h * 0.4f + 5, 0.9f, l);
                if (s.sok && kant > 0) {
                    sok(pose, c, 1.6f, h * 0.4f + 5.1f, 1.05f, 1.6f, l, s.tijd);   // over the stone thumb, like on Drukduim's
                }
            }
            pose.popPose();
        }
    }

    private static float zacht(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** The ring setting over a gate: a stone ring with its emblem glowing softly; once the gate is open a golden ring in it, bright. */
    /** The setting's ring radius per gate (land.json "poorten": (vatting_straal + vatting_kern) / 2) and its inner radius. */
    static final float[] VATTING_R = {7.6f, 7.6f, 7.6f, 8.1f}, VATTING_KERN = {6.6f, 6.6f, 6.6f, 7.0f};

    private static void vatting(State s, PoseStack pose, SubmitNodeCollector c) {
        int n = s.soort.poort();
        int rk = Z11Palet.RINGKLEUR[n - 1];
        float puls = 0.75f + 0.25f * Mth.sin(s.tijd * 0.08f);
        BlockState steen = Blocks.POLISHED_BLACKSTONE.defaultBlockState(), goud = Blocks.GOLD_BLOCK.defaultBlockState();
        int l = s.lightCoords;
        float rr = VATTING_R[n - 1], kern = VATTING_KERN[n - 1];
        int stukken = 40;
        for (int i = 0; i < stukken; i++) {
            double a = Math.PI * 2 * i / stukken;
            float x = (float) Math.cos(a) * rr, y = 4 + (float) Math.sin(a) * rr;
            blok(pose, c, steen, x - 0.7f, y - 0.7f, -0.3f, x + 0.7f, y + 0.7f, 0.3f, l);
            if (s.vrij) {
                float xi = (float) Math.cos(a) * (kern - 0.2f), yi = 4 + (float) Math.sin(a) * (kern - 0.2f);
                blok(pose, c, goud, xi - 0.45f, yi - 0.45f, 0.1f, xi + 0.45f, yi + 0.45f, 0.6f, LightCoordsUtil.FULL_BRIGHT);
            }
        }
        float e = kern * 0.7f;
        int alfa = s.vrij ? 0xFF : (int) (0x60 * puls);
        int kleur = alfa << 24 | (s.vrij ? 0xFFFFFF : rk);
        plaat(pose, c, EMBLEEM[n - 1], -e, 4 - e, e, 4 + e, 0.65f, kleur, LightCoordsUtil.FULL_BRIGHT, true);
        int gloed = (int) ((s.vrij ? 0xB0 : 0x40) * puls) << 24 | rk;
        float g = rr + 3;
        plaat(pose, c, GLOED, -g, 4 - g, g, 4 + g, 0.7f, gloed, LightCoordsUtil.FULL_BRIGHT, true);
        if (s.sok) {
            sok(pose, c, 0.9f, 4 - rr - 0.6f, 0.4f, 1.4f, l, s.tijd);
        }
    }

    /** Knus's sock hanging from (x, y, z): grey wool with a red thread, a red heel and toe; it sways a little. */
    static void sok(PoseStack pose, SubmitNodeCollector c, float x, float y, float z, float m, int l, float tijd) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.ZP.rotationDegrees(5 * Mth.sin(tijd * 0.05f)));
        pose.scale(m, m, m);
        BlockState grijs = Blocks.LIGHT_GRAY_WOOL.defaultBlockState(), rood = Blocks.RED_WOOL.defaultBlockState(), wit = Blocks.WHITE_WOOL.defaultBlockState();
        blok(pose, c, wit, -0.14f, -0.12f, -0.1f, 0.14f, 0f, 0.1f, l);
        blok(pose, c, grijs, -0.13f, -0.62f, -0.09f, 0.13f, -0.12f, 0.09f, l);
        blok(pose, c, rood, -0.135f, -0.3f, -0.095f, 0.135f, -0.26f, 0.095f, l);
        blok(pose, c, rood, -0.13f, -0.82f, -0.09f, 0.13f, -0.62f, 0.09f, l);
        blok(pose, c, grijs, -0.13f, -0.82f, 0.09f, 0.13f, -0.62f, 0.34f, l);
        blok(pose, c, rood, -0.13f, -0.82f, 0.34f, 0.13f, -0.64f, 0.44f, l);
        pose.popPose();
    }

    /** The board on two posts: WELGENOEG (grey) / "Wie wil er nog?" with flowers. */
    private static void bord(State s, PoseStack pose, SubmitNodeCollector c) {
        int l = s.lightCoords;
        BlockState paal = Blocks.SPRUCE_FENCE.defaultBlockState();
        blok(pose, c, paal, -1.6f, 0, -0.5f, -0.6f, 1, 0.5f, l);
        blok(pose, c, paal, 0.6f, 0, -0.5f, 1.6f, 1, 0.5f, l);
        blok(pose, c, s.vrij ? Blocks.CHERRY_PLANKS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState(), -1.4f, 0.9f, -0.08f, 1.4f, 2.1f, 0.08f, l);
        Font font = Minecraft.getInstance().font;
        String sleutel = Z11Kleur.K + (s.vrij ? "bord.vrij" : "bord.grauw");
        var tekst = Component.translatable(sleutel).getVisualOrderText();
        pose.pushPose();
        pose.translate(0, 1.5f, 0.09f);
        float schaal = 0.022f;
        pose.scale(schaal, -schaal, schaal);
        int kleur = s.vrij ? 0xFFE0408A : 0xFF55534E;
        c.submitText(pose, -font.width(tekst) / 2f, -4, tekst, false, Font.DisplayMode.POLYGON_OFFSET, l, kleur, 0, 0);
        pose.popPose();
        if (s.vrij) {
            tros(pose, c, -1.1f, 2.25f, 0, 0.3f, l);
            tros(pose, c, 1.1f, 2.25f, 0, 0.3f, l);
        }
    }

    /** De Lege Schaal full (after the finale): one big pink plane with a slow ripple, radius 118 round the block. */
    private static void schaal(State s, PoseStack pose, SubmitNodeCollector c) {
        float t = s.tijd;
        int licht = Math.max(s.lightCoords & 0xFFFF, 0xA0) | (s.lightCoords & 0xFFFF0000);
        c.submitCustomGeometry(pose, RenderTypes.entityTranslucent(VLAK), (last, vc) -> {
            int ringen = 12, stukken = 64;
            for (int i = 0; i < ringen; i++) {
                float r0 = 118f * i / ringen, r1 = 118f * (i + 1) / ringen;
                for (int j = 0; j < stukken; j++) {
                    double a0 = Math.PI * 2 * j / stukken, a1 = Math.PI * 2 * (j + 1) / stukken;
                    float y00 = rimpel(r0, a0, t), y01 = rimpel(r0, a1, t), y10 = rimpel(r1, a0, t), y11 = rimpel(r1, a1, t);
                    int k0 = roze(i, ringen), k1 = roze(i + 1, ringen);
                    hoek3(vc, last, (float) Math.cos(a0) * r0, y00, (float) Math.sin(a0) * r0, k0, licht);
                    hoek3(vc, last, (float) Math.cos(a0) * r1, y10, (float) Math.sin(a0) * r1, k1, licht);
                    hoek3(vc, last, (float) Math.cos(a1) * r1, y11, (float) Math.sin(a1) * r1, k1, licht);
                    hoek3(vc, last, (float) Math.cos(a1) * r0, y01, (float) Math.sin(a1) * r0, k0, licht);
                }
            }
        });
    }

    private static float rimpel(float r, double a, float t) {
        return 0.9f + 0.18f * Mth.sin(r * 0.12f - t * 0.05f) + 0.08f * Mth.sin((float) (a * 5) + t * 0.03f);
    }

    private static int roze(int i, int n) {
        float f = (float) i / n;
        int r = 0xFF, g = (int) Mth.lerp(f, 0xB8, 0x86), b = (int) Mth.lerp(f, 0xDC, 0xC0);
        return 0xE8 << 24 | r << 16 | g << 8 | b;
    }

    private static void hoek3(VertexConsumer vc, PoseStack.Pose last, float x, float y, float z, int kleur, int licht) {
        vc.addVertex(last, x, y, z).setColor(kleur).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(last, 0, 1, 0);
    }

    /** The Keizer's back: a grey furry ridge round the Schaal on the inside of the burchtring (radius 128 round the block), breathing. Gone after the finale. */
    private static void rug(State s, PoseStack pose, SubmitNodeCollector c) {
        int l = s.lightCoords;
        float adem = 1 + 0.035f * Mth.sin(s.tijd * 0.045f);
        int stukken = 120;
        for (int i = 0; i < stukken; i++) {
            double a = Math.PI * 2 * i / stukken;
            float h = (6 + 3.5f * Mth.sin((float) a * 3) + 1.8f * Mth.sin((float) a * 7 + 1)) * adem;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation((float) -a));
            BlockState vacht = i % 9 == 4 ? Blocks.PINK_TERRACOTTA.defaultBlockState() : i % 2 == 0 ? Blocks.GRAY_WOOL.defaultBlockState()
                    : Blocks.LIGHT_GRAY_WOOL.defaultBlockState();
            blok(pose, c, vacht, 122, 0, -3.5f, 134, h, 3.5f, l);
            pose.popPose();
        }
    }

    /**
     * A vegetable garden (the block at the garden's middle, at bed level + 1): on its switch {@code zone11_moestuin_<ring>} crops stand on
     * every bare bed cell round it and a little water lies in the plank paths; before, nothing (the land built the empty beds).
     */
    private static void moestuin(State s, PoseStack pose, SubmitNodeCollector c) {
        if (!s.vrij || s.bedden == null) {
            return;
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(s.yaw));   // (cells are world-aligned)
        int l = s.lightCoords;
        BlockState[] gewas = {Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7),
                Blocks.CARROTS.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7),
                Blocks.BEETROOTS.defaultBlockState().setValue(net.minecraft.world.level.block.BeetrootBlock.AGE, 3),
                Blocks.POTATOES.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7)};
        for (int[] b : s.bedden) {
            float x = b[0] - 0.5f, z = b[1] - 0.5f;
            if (b[2] == 0) {
                blok(pose, c, gewas[Math.floorMod(b[0] * 3 + b[1], 4)], x, 0, z, x + 1, 1, z + 1, l);
            } else {
                blok(pose, c, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), x + 0.3f, -0.02f, z, x + 0.7f, 0.04f, z + 1, l);
            }
        }
        pose.popPose();
    }

    /** A horn on a pole: grey (it blares now and then, Z11DecorClient); freed: flowers stick out of it, silent. */
    private static void toeter(State s, PoseStack pose, SubmitNodeCollector c) {
        int l = s.lightCoords;
        blok(pose, c, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(), -0.14f, 0, -0.14f, 0.14f, 4.6f, 0.14f, l);
        BlockState metaal = s.vrij ? Blocks.EXPOSED_COPPER.defaultBlockState() : Blocks.IRON_BLOCK.defaultBlockState();
        blok(pose, c, metaal, -0.2f, 4.4f, -0.3f, 0.2f, 4.8f, 0.2f, l);
        blok(pose, c, metaal, -0.32f, 4.28f, 0.2f, 0.32f, 4.92f, 0.6f, l);
        blok(pose, c, metaal, -0.5f, 4.1f, 0.6f, 0.5f, 5.1f, 0.9f, l);
        if (s.vrij) {
            tros(pose, c, 0, 4.6f, 1.0f, 0.42f, l);
        } else {
            blok(pose, c, Blocks.BLACK_CONCRETE.defaultBlockState(), -0.42f, 4.18f, 0.9f, 0.42f, 5.02f, 0.92f, l);
        }
    }
}
