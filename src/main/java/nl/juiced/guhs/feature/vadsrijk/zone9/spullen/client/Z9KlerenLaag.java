package nl.juiced.guhs.feature.vadsrijk.zone9.spullen.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kleding.client.KledingCache;
import nl.juiced.guhs.feature.vadsrijk.zone9.spullen.Z9Kleren;

/**
 * Zone 9: draws the pieces of {@link Z9Kleren} on a player, in every dimension: the slipper (right foot only), two left boots, the pants over
 * the clothes (band on the body, a part per leg so it walks along), the name tag on the chest, and what is on loan (swan's wings, hats).
 * Cuboid item models like KledingLaag's; pushed out over worn armour. Nothing beyond {@link #VER} blocks.
 */
public class Z9KlerenLaag extends RenderLayer<AvatarRenderState, PlayerModel> {
    public static final double VER = 48;
    static final ContextKey<Teken> TEKEN = new ContextKey<>(Guhs.id("vr_z9_kleren_teken"));
    private static final Map<String, ItemStack> STAPELS = new ConcurrentHashMap<>();

    /** What to draw for one player this frame (null = nothing). */
    record Teken(@Nullable ItemStackRenderState voetL, @Nullable ItemStackRenderState voetR, @Nullable ItemStackRenderState band,
            @Nullable ItemStackRenderState beenL, @Nullable ItemStackRenderState beenR, @Nullable ItemStackRenderState borst,
            @Nullable ItemStackRenderState rug, @Nullable ItemStackRenderState hoofd) {
    }

    public Z9KlerenLaag(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    private static ItemStackRenderState maak(Minecraft mc, Player p, String model) {
        ItemStack s = STAPELS.computeIfAbsent(model, k -> {
            ItemStack st = new ItemStack(Items.PAPER);
            st.set(DataComponents.ITEM_MODEL, Guhs.id(k));
            return st;
        });
        ItemStackRenderState r = new ItemStackRenderState();
        mc.getItemModelResolver().updateForLiving(r, s, ItemDisplayContext.NONE, p);
        return r;
    }

    /** Extract time: the player is still here. */
    static void extract(Player p, AvatarRenderState state) {
        UUID u = p.getUUID();
        if (Z9KlerenCache.van(u).isEmpty() || p.isInvisible() || p.isSpectator()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer.getMainCamera().position().distanceToSqr(p.position()) > VER * VER) {
            return;
        }
        ItemStackRenderState voetL = null, voetR = null, band = null, beenL = null, beenR = null, borst = null, rug = null, hoofd = null;
        String voeten = Z9KlerenCache.aan(u, Z9Kleren.Plek.VOETEN);
        if (voeten.equals("linkerlaarzen")) {
            voetL = maak(mc, p, "vr_z9_kleren_linkerlaars_l");
            voetR = maak(mc, p, "vr_z9_kleren_linkerlaars_r");
        } else if (voeten.equals("muiltje")) {
            voetR = maak(mc, p, "vr_z9_kleren_muiltje");
        }
        if (Z9KlerenCache.aan(u, Z9Kleren.Plek.BENEN).equals("onderbroek")) {
            band = maak(mc, p, "vr_z9_kleren_onderbroek_band");
            beenL = maak(mc, p, "vr_z9_kleren_onderbroek_l");
            beenR = maak(mc, p, "vr_z9_kleren_onderbroek_r");
        }
        if (Z9KlerenCache.aan(u, Z9Kleren.Plek.BORST).equals("naamkaartje")) {
            borst = maak(mc, p, "vr_z9_kleren_naamkaartje");
        }
        if (Z9KlerenCache.aan(u, Z9Kleren.Plek.RUG).equals(Z9Kleren.VLEUGELS) && !state.chestEquipment.has(DataComponents.GLIDER)) {
            boolean lucht = !p.onGround() && !p.isPassenger() && !p.isInWater() && !p.onClimbable();
            rug = maak(mc, p, "vr_z9_kleren_zwanenvleugels_" + (lucht ? "open" : "dicht"));
            state.showCape = false;
        }
        String hoed = Z9KlerenCache.hoed(u);
        if (!hoed.isEmpty() && KledingCache.keuze(u, "hoofd").isEmpty()) {
            hoofd = maak(mc, p, "vr_t_kleding_accessoire_z9_" + hoed);
        }
        state.setRenderData(TEKEN, new Teken(voetL, voetR, band, beenL, beenR, borst, rug, hoofd));
    }

    @Override
    public void submit(PoseStack ps, SubmitNodeCollector c, int licht, AvatarRenderState state, float yRot, float xRot) {
        Teken t = state.getRenderData(TEKEN);
        if (t == null) {
            return;
        }
        PlayerModel m = getParentModel();
        boolean jas = !state.chestEquipment.isEmpty(), broek = !state.legsEquipment.isEmpty(), laars = !state.feetEquipment.isEmpty(),
                helm = !state.headEquipment.isEmpty();
        float voet = laars ? 1.2f : 1f, been = broek ? 1.12f : 1f, romp = jas ? 1.2f : broek ? 1.1f : 1f;
        deel(ps, c, licht, state, m, m.leftLeg, t.voetL(), voet, 0);
        deel(ps, c, licht, state, m, m.rightLeg, t.voetR(), voet, 0);
        deel(ps, c, licht, state, m, m.leftLeg, t.beenL(), been, 0);
        deel(ps, c, licht, state, m, m.rightLeg, t.beenR(), been, 0);
        deel(ps, c, licht, state, m, m.body, t.band(), romp, 0);
        deel(ps, c, licht, state, m, m.body, t.borst(), 1f, jas ? -0.9f : 0);
        deel(ps, c, licht, state, m, m.body, t.rug(), 1f, 0);
        deel(ps, c, licht, state, m, m.head, t.hoofd(), helm ? 1.12f : 1f, 0);
    }

    /** One model on one part: item space is the part's own, (8, 0, 8) px = its pivot, y up; {@code dik}: wider over armour, {@code voor}: px forward. */
    private static void deel(PoseStack ps, SubmitNodeCollector c, int licht, AvatarRenderState state, PlayerModel m, ModelPart deel,
            @Nullable ItemStackRenderState s, float dik, float voor) {
        if (s == null || s.isEmpty() || !deel.visible) {
            return;
        }
        ps.pushPose();
        m.root().translateAndRotate(ps);
        deel.translateAndRotate(ps);
        ps.translate(0, 0, voor / 16.0);
        ps.scale(dik, 1f, dik);
        ps.mulPose(Axis.ZP.rotationDegrees(180));
        ps.translate(0, 0.5, 0);
        s.submit(ps, c, licht, OverlayTexture.NO_OVERLAY, state.outlineColor);
        ps.popPose();
    }
}
