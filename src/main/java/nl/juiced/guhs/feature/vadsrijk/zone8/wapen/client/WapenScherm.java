package nl.juiced.guhs.feature.vadsrijk.zone8.wapen.client;

import javax.annotation.Nullable;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhwinter.tekenen.Doel;
import nl.juiced.guhs.feature.guhwinter.tekenen.client.TekenScherm;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Wapen;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.WapenVorm;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Z8WapenPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Z8Wapens;

/**
 * The Schildenatelier: the Guhwinter editor on 32 x 32 ({@link Doel#WAPEN}) with an extra column on the right: the five cut-outs (what falls
 * outside is dimmed on the canvas, the drawing keeps it), you turning round with the cloak and the shield you are drawing, and (when there is
 * one) the Ridderpaard with the arms on its cloth.
 */
public class WapenScherm extends TekenScherm {
    private static final int EXTRA = 92, PASPOP_H = 92, PAARD_H = 56;
    private final int beginVorm;
    private WapenVorm vorm;
    private boolean vuil = true;
    @Nullable
    private Entity paard;
    private boolean paardGezocht;

    public WapenScherm(Z8WapenPayloads.Open o, int[] px) {
        super(o.token(), Doel.WAPEN, px, Component.translatable(Z8Wapens.K + "scherm.titel"));
        this.beginVorm = o.vorm();
        this.vorm = WapenVorm.van(o.vorm());
    }

    @Override
    protected int extraBreedte() {
        return EXTRA;
    }

    @Override
    protected boolean gewijzigd() {
        return super.gewijzigd() || vorm.ordinal() != beginVorm;
    }

    @Override
    protected void pixelsVeranderd() {
        vuil = true;
    }

    @Override
    protected void verstuur(byte[] pak) {
        ClientPacketDistributor.sendToServer(new Z8WapenPayloads.Opslaan(token, vorm.ordinal(), pak));
    }

    @Override
    protected void verstuurAnnuleer() {
        ClientPacketDistributor.sendToServer(new Z8WapenPayloads.Annuleer(token));
    }

    @Override
    public void removed() {
        super.removed();
        WapenCache.stopVoorbeeld();
        WapenBotten.voorbeeldEntity = Integer.MIN_VALUE;
        WapenBotten.voorbeeldVan = null;
    }

    /** What the cut-out leaves out: dimmed. */
    @Override
    protected void overCanvas(GuiGraphicsExtractor g, int cx, int cy, int s) {
        for (int y = 0; y < Wapen.N; y++) {
            int van = -1;
            for (int x = 0; x <= Wapen.N; x++) {
                boolean buiten = x < Wapen.N && !vorm.binnen(x, y);
                if (buiten && van < 0) {
                    van = x;
                } else if (!buiten && van >= 0) {
                    g.fill(cx + van * s, cy + y * s, cx + x * s, cy + (y + 1) * s, 0xB0402030);
                    van = -1;
                }
            }
        }
    }

    @Override
    @Nullable
    protected Component extra(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        if (vuil && mc.player != null) {
            vuil = false;
            WapenCache.voorbeeld(mc.player.getUUID(), vorm, px);
        }
        Component tip = null;
        WapenVorm[] vs = WapenVorm.values();
        for (int i = 0; i < vs.length; i++) {
            int bx = x + i * 17;
            boolean over = in(mx, my, bx, y, 16, 16);
            tegel(g, bx, y, 16, 16, vorm == vs[i], over);
            for (int py = 0; py < 12; py++) {
                for (int pxx = 0; pxx < 12; pxx++) {
                    if (vs[i].binnen(Math.min(Wapen.N - 1, pxx * Wapen.N / 12 + 1), Math.min(Wapen.N - 1, py * Wapen.N / 12 + 1))) {
                        g.fill(bx + 2 + pxx, y + 2 + py, bx + 3 + pxx, y + 3 + py, 0xFFB03A75);
                    }
                }
            }
            if (over) {
                tip = Component.translatable(Z8Wapens.K + "vorm." + vs[i].id());
            }
        }
        float yaw = (System.currentTimeMillis() % 9000L) / 9000f * 360f;
        int px1 = x, py1 = y + 20;
        g.fill(px1, py1, px1 + 84, py1 + PASPOP_H, 0xFFFFE3EF);
        if (mc.player != null) {
            figuur(g, mc.player, px1, py1, px1 + 84, py1 + PASPOP_H, 38, yaw);
        }
        int qy = py1 + PASPOP_H + 4;
        Entity e = paard(mc);
        if (e != null) {
            g.fill(px1, qy, px1 + 84, qy + PAARD_H, 0xFFFFE3EF);
            figuur(g, e, px1, qy, px1 + 84, qy + PAARD_H, Math.min(22, 40 / Math.max(1f, e.getBbHeight())), yaw + 90);
        } else {
            int s = 48, bx = px1 + (84 - s) / 2;
            g.fill(px1, qy, px1 + 84, qy + PAARD_H, 0xFFFFE3EF);
            WapenCache.Beeld b = mc.player == null ? null : WapenCache.beeld(mc.player.getUUID());
            if (b != null) {
                g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, b.wapen(), bx, qy + 4, 0f, 0f, s, s, Wapen.N, Wapen.N, Wapen.N, Wapen.N);
            }
        }
        return tip;
    }

    @Override
    protected boolean klikExtra(double mx, double my, int x, int y) {
        for (int i = 0; i < WapenVorm.values().length; i++) {
            if (in(mx, my, x + i * 17, y, 16, 16)) {
                vorm = WapenVorm.van(i);
                vuil = true;
                return true;
            }
        }
        return false;
    }

    /** The Ridderpaard to look at (slice rijden's entity, when it is there). */
    @Nullable
    private Entity paard(Minecraft mc) {
        if (!paardGezocht && mc.level != null && mc.player != null) {
            paardGezocht = true;
            EntityType<?> t = BuiltInRegistries.ENTITY_TYPE.getOptional(Guhs.id("vr_eco_ridderpaard")).orElse(null);
            paard = t == null ? null : t.create(mc.level, EntitySpawnReason.LOAD);
            if (paard != null) {
                WapenBotten.voorbeeldEntity = paard.getId();
                WapenBotten.voorbeeldVan = mc.player.getUUID();
            }
        }
        return paard;
    }

    private static void figuur(GuiGraphicsExtractor g, Entity e, int x1, int y1, int x2, int y2, float schaal, float yaw) {
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI), camera = new Quaternionf().rotateX(10 * Mth.DEG_TO_RAD);
        pose.mul(camera);
        EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(e, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        state.nameTag = null;
        if (state instanceof LivingEntityRenderState l) {   // (only the picture turns, not the player)
            l.bodyRot = 180 + yaw;
            l.yRot = 0;
            l.xRot = 0;
        }
        g.enableScissor(x1, y1, x2, y2);
        g.entity(state, schaal, new Vector3f(0, e.getBbHeight() / 2 + 0.06f, 0), pose, camera, x1, y1, x2, y2);
        g.disableScissor();
    }
}
