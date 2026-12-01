package nl.juiced.guhs.feature.vadsrijk.zone8.wapen.client;

import java.util.UUID;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;

/**
 * The arms on a player, in Het Vadsrijk only: the little shield on the left forearm (item model {@code vr_z8_armschild}, made from
 * wezens/armschild.geo; on/off per account; hung so that it stays upright while the arm swings) and the pennant of a lance in the main hand
 * (any {@code guhs:vr_z8*lans*} item: the lance model has no face for arms). Nothing beyond 64 blocks. (The cloak is KledingLaag's.)
 */
public class WapenSpelerLaag extends RenderLayer<AvatarRenderState, PlayerModel> {
    static final ContextKey<Teken> TEKEN = new ContextKey<>(Guhs.id("vr_z8_wapen_teken"));
    private static final Pattern LANS = Pattern.compile("vr_z8(.*_)?lans(_.*)?");
    @Nullable
    private static ItemStack schildje;

    /** What to draw for one player this frame. */
    record Teken(@Nullable WapenCache.Beeld beeld, ItemStackRenderState schild, boolean lans) {
    }

    public WapenSpelerLaag(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    private static ItemStack schildje() {
        if (schildje == null) {
            schildje = new ItemStack(Items.PAPER);
            schildje.set(DataComponents.ITEM_MODEL, Guhs.id("vr_z8_armschild"));
        }
        return schildje;
    }

    static void extract(Player p, AvatarRenderState state) {
        UUID u = p.getUUID();
        boolean tekent = WapenCache.tekent(u);
        if (WapenCache.rij(u) == null && !tekent || p.isInvisible() || p.isSpectator() || !Vadsrijk.in(p) && !tekent) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer.getMainCamera().position().distanceToSqr(p.position()) > GuhRenderer.VER_SQ) {
            return;
        }
        boolean lans = lans(p.getMainHandItem()), schild = WapenCache.armschild(u) && (tekent || p.getOffhandItem().isEmpty());
        if (!lans && !schild) {
            return;
        }
        ItemStackRenderState r = new ItemStackRenderState();
        if (schild) {
            mc.getItemModelResolver().updateForLiving(r, schildje(), ItemDisplayContext.NONE, p);
        }
        state.setRenderData(TEKEN, new Teken(WapenCache.beeld(u), r, lans));
    }

    static boolean lans(ItemStack s) {
        if (s.isEmpty()) {
            return false;
        }
        var id = BuiltInRegistries.ITEM.getKey(s.getItem());
        return id.getNamespace().equals(Guhs.MODID) && LANS.matcher(id.getPath()).matches();
    }

    @Override
    public void submit(PoseStack ps, SubmitNodeCollector c, int licht, AvatarRenderState state, float yRot, float xRot) {
        Teken t = state.getRenderData(TEKEN);
        if (t == null) {
            return;
        }
        PlayerModel model = getParentModel();
        if (!t.schild().isEmpty() && model.leftArm.visible) {
            ps.pushPose();
            model.root().translateAndRotate(ps);
            model.leftArm.translateAndRotate(ps);
            // arm space (y down, the arm's box x -1..3, y -2..10, z -2..2): in front of the forearm, a bit outward
            ps.translate(1 / 16.0, 7 / 16.0, (state.chestEquipment.isEmpty() ? -2.9 : -3.9) / 16.0);
            ps.mulPose(Axis.XP.rotation(-model.leftArm.xRot));
            ps.mulPose(Axis.YP.rotationDegrees(-20));
            ps.mulPose(Axis.ZP.rotationDegrees(180));   // (item space: y up, its centre at the origin; the face looks to -z = forward)
            t.schild().submit(ps, c, licht, OverlayTexture.NO_OVERLAY, state.outlineColor);
            if (t.beeld() != null) {
                vlak(ps, c, t.beeld(), licht, -4 / 16f, -4 / 16f, 4 / 16f, 4 / 16f, -0.84f / 16f, -1);
            }
            ps.popPose();
        }
        if (t.lans() && t.beeld() != null && state.mainArm == HumanoidArm.RIGHT && model.rightArm.visible) {
            ps.pushPose();
            model.translateToHand(state, HumanoidArm.RIGHT, ps);
            ps.mulPose(Axis.XP.rotationDegrees(-90));
            ps.mulPose(Axis.YP.rotationDegrees(180));
            ps.translate(1 / 16.0, 2 / 16.0, -10 / 16.0);   // (as ItemInHandLayer: +y = along the lance, -z = down the arm)
            // the lance lies along +y, +z is up (the arm hanging): turn it so that x = along the lance, y = up, and hang the arms below it
            ps.translate(0, 0.9, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90));
            ps.mulPose(Axis.YP.rotationDegrees(90));
            for (int kant = -1; kant <= 1; kant += 2) {
                vlak(ps, c, t.beeld(), licht, 0, -0.5f, 0.44f, -0.06f, kant * 0.012f, kant);
            }
            ps.popPose();
        }
    }

    /** The arms on a flat square, its top at y1; {@code kant} -1 = seen from -z, 1 = from +z (never mirrored). */
    private static void vlak(PoseStack ps, SubmitNodeCollector c, WapenCache.Beeld b, int licht, float x0, float y0, float x1, float y1, float z, int kant) {
        float l = kant < 0 ? x1 : x0, r = kant < 0 ? x0 : x1;
        c.submitCustomGeometry(ps, RenderTypes.entityCutout(b.wapen()), (p, vc) -> {
            WapenVaandelRenderer.v(vc, p, l, y1, z, 0, 0, 0, 0, kant, -1, licht);
            WapenVaandelRenderer.v(vc, p, l, y0, z, 0, 1, 0, 0, kant, -1, licht);
            WapenVaandelRenderer.v(vc, p, r, y0, z, 1, 1, 0, 0, kant, -1, licht);
            WapenVaandelRenderer.v(vc, p, r, y1, z, 1, 0, 0, 0, kant, -1, licht);
        });
    }
}
