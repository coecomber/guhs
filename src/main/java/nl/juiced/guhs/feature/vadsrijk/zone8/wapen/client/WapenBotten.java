package nl.juiced.guhs.feature.vadsrijk.zone8.wapen.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import nl.juiced.guhs.client.GuhRenderer;

/**
 * Arms on a GeckoLib model: every bone called {@code wapen_*} (wezens/wapenvlakken.json: {@code wapen_l/r} on the Ridderpaard's cloth,
 * {@code wapen_vlag_l/r} on the Zeepkist's flag) is one flat square face of its own. Its own picture (the example arms) is hidden and the
 * rider's arms are drawn on the very same square, upright and not mirrored. Whose: the FIRST PASSENGER (the client does not know the owner);
 * nobody riding or no arms = the example stays. Not beyond 64 blocks.
 */
public final class WapenBotten {
    /** The bones with a face for arms, per baked model (a model without any costs one lookup). */
    private static final Map<BakedGeoModel, List<GeoBone>> BOTTEN = new WeakHashMap<>();
    private static final float UIT = 0.003f;
    /** The editor's preview mount (its arms are yours, though nobody rides it). */
    static int voorbeeldEntity = Integer.MIN_VALUE;
    @Nullable
    static UUID voorbeeldVan;

    private WapenBotten() {
    }

    /** Whose arms this mount carries. */
    @Nullable
    public static UUID drager(Entity e) {
        if (e.getId() == voorbeeldEntity) {
            return voorbeeldVan;
        }
        return e.getFirstPassenger() instanceof Player p ? p.getUUID() : null;
    }

    private static List<GeoBone> botten(BakedGeoModel m) {
        return BOTTEN.computeIfAbsent(m, k -> {
            List<GeoBone> l = new ArrayList<>();
            for (GeoBone b : k.topLevelBones()) {
                zoek(b, l);
            }
            return List.copyOf(l);
        });
    }

    private static void zoek(GeoBone b, List<GeoBone> l) {
        if (b.name().startsWith("wapen_")) {
            l.add(b);
        }
        for (GeoBone k : b.children()) {
            zoek(k, l);
        }
    }

    /** From a layer's preRender: hide the example arms. */
    public static <R extends GeoRenderState> void verberg(RenderPassInfo<R> info, @Nullable UUID drager) {
        if (drager != null && info.willRender() && WapenCache.beeld(drager) != null) {
            List<GeoBone> l = botten(info.model());
            if (!l.isEmpty()) {
                info.addBoneUpdater((pass, snapshots) -> l.forEach(b -> snapshots.ifPresent(b.name(), s -> s.skipRender(true))));
            }
        }
    }

    /** From a layer's addPerBoneRender: the rider's arms on every {@code wapen_*} bone. */
    public static <R extends GeoRenderState> void teken(RenderPassInfo<R> info, @Nullable UUID drager, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
        if (drager == null || !info.willRender()) {
            return;
        }
        List<GeoBone> l = botten(info.model());
        WapenCache.Beeld beeld = l.isEmpty() ? null : WapenCache.beeld(drager);
        if (beeld == null) {
            return;
        }
        for (GeoBone bot : l) {
            consumer.accept(bot, (pass, bone, c) -> {
                PoseStack ps = pass.poseStack();
                bone.translateAwayFromPivotPoint(ps);   // (per-bone renders start at the pivot, the faces are in model space)
                int licht = pass.packedLight();
                if (bone instanceof CuboidGeoBone cb) {
                    for (GeoCube cube : cb.cubes) {
                        for (GeoQuad q : cube.quads()) {
                            if (q != null) {
                                c.submitCustomGeometry(ps, RenderTypes.entityCutout(beeld.wapen()), (p, vc) -> vlak(p, vc, q, licht));
                            }
                        }
                    }
                }
            });
        }
    }

    /** A face of the model with the whole picture on it (its own little square of the model's texture stretched to 0..1). */
    private static void vlak(PoseStack.Pose p, VertexConsumer vc, GeoQuad q, int licht) {
        float u0 = 9, u1 = -9, v0 = 9, v1 = -9;
        for (GeoVertex v : q.vertices()) {
            u0 = Math.min(u0, v.texU());
            u1 = Math.max(u1, v.texU());
            v0 = Math.min(v0, v.texV());
            v1 = Math.max(v1, v.texV());
        }
        if (u1 <= u0 || v1 <= v0) {
            return;
        }
        for (GeoVertex v : q.vertices()) {
            vc.addVertex(p, v.posX() + q.normalX() * UIT, v.posY() + q.normalY() * UIT, v.posZ() + q.normalZ() * UIT).setColor(-1)
                    .setUv((v.texU() - u0) / (u1 - u0), (v.texV() - v0) / (v1 - v0)).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht)
                    .setNormal(p, q.normalX(), q.normalY(), q.normalZ());
        }
    }

    /** The same as a layer of its own, for zone-8 renderers that are no RijdierRenderer (the race soapbox): added by Z8WapenClient. */
    public static final class Laag<T extends Entity & GeoAnimatable, R extends EntityRenderState & GeoRenderState> extends GeoRenderLayer<T, Void, R> {
        private static final DataTicket<UUID> DRAGER = DataTicket.create("guhs_vr_z8_wapen_drager", UUID.class);

        public Laag(GeoRenderer<T, Void, R> renderer) {
            super(renderer);
        }

        @Override
        public void addRenderData(T e, @Nullable Void related, R state, float partialTick) {
            UUID u = drager(e);
            if (u != null) {
                state.addGeckolibData(DRAGER, u);
            }
        }

        @Nullable
        private UUID van(RenderPassInfo<R> info) {
            return info.renderState().distanceToCameraSq > GuhRenderer.VER_SQ ? null : info.getGeckolibData(DRAGER);
        }

        @Override
        public void preRender(RenderPassInfo<R> info, net.minecraft.client.renderer.SubmitNodeCollector collector) {
            verberg(info, van(info));
        }

        @Override
        public void addPerBoneRender(RenderPassInfo<R> info, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
            teken(info, van(info), consumer);
        }
    }
}
