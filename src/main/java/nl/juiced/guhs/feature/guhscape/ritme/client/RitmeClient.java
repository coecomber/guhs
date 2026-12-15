package nl.juiced.guhs.feature.guhscape.ritme.client;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingen;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeFeature;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeMika;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeNiveau;
import nl.juiced.guhs.feature.guhscape.ritme.RitmePayloads;

/**
 * Client side of the ritme arena: the Mika's renderer, the menu lines "Aanvallen Ritme-Mika" (default, top) and "Onderzoeken"
 * ({@link #regels}: one line in GsInvoer.regels) and the fight's HUD:
 * <ul>
 *   <li>top middle: the Mika's name + level, the time fought / the limit, and the 3-2-1 big in the middle while counting down;</li>
 *   <li>the <b>baasvaardigheid-teller</b> (a helper, on by default, setting {@code hulp.baasteller}): above the Mika, the game ticks
 *   until his next slam with a little bar of the interval; red while the cone is shown.</li>
 * </ul>
 */
public final class RitmeClient {
    static final int GEEL = 0xFFFFFF00, ROOD = 0xFFFF3030, WIT = 0xFFFFFFFF, HOUT = 0xD0332417, RAND = 0xFF6B4A2B, ROZE = 0xFFE58FB5;
    @Nullable
    private static RitmePayloads.Hud hud;
    private static long hudTijd;

    private RitmeClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(RitmeFeature.RITME_MIKA.get(), RitmeMikaRenderer::new));
        RitmePayloads.hudOntvanger = h -> {
            hud = h.fase() == RitmePayloads.UIT ? null : h;
            hudTijd = System.currentTimeMillis();
        };
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> teken(e.getGuiGraphics()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> hud = null);
    }

    // =====================================================================================================================
    // the menu
    // =====================================================================================================================

    /** Adds "Aanvallen" (top) and "Onderzoeken" (bottom) when the cursor is on the ritme-Mika. */
    public static void regels(List<GsMenuRegel> uit, double gx, double gy) {
        net.minecraft.core.BlockPos sifon = sifonOnder(gx, gy);
        if (sifon != null) {
            Component naam = Component.translatable("gui.guhs.guhscape.ritme.sifon").withColor(0xFF00FFFF);
            uit.add(0, new GsMenuRegel(Component.translatable("gui.guhs.guhscape.ritme.actie.omdraaien"), naam,
                    () -> ClientPacketDistributor.sendToServer(new GsPayloads.Klik("ritme_sifon", -1, sifon))));
        }
        RitmeMika m = onder(gx, gy);
        if (m == null) {
            return;
        }
        for (GsMenuRegel r : uit) {   // (the general picker already hit him: gevecht's own lines are there)
            if (r.doel() != null && r.doel().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                    && "entity.guhs.gs_ritme_mika".equals(t.getKey())) {
                return;
            }
        }
        int level = hud != null && hud.mika() == m.getId() ? RitmeNiveau.values()[hud.niveau()].level : m.gsStats().gevechtsLevel();
        MutableComponent naam = Component.translatable("entity.guhs.gs_ritme_mika").withColor(GEEL);
        naam.append(Component.translatable("gui.guhs.guhscape.level", level).withColor(ROOD));
        int id = m.getId();
        uit.add(0, new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.aanvallen"), naam,
                () -> ClientPacketDistributor.sendToServer(new GsPayloads.Klik("aanval", id, m.blockPosition()))));
        uit.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.onderzoeken"), naam,
                () -> ClientPacketDistributor.sendToServer(new GsPayloads.Klik("ritme_onderzoek", id, m.blockPosition()))));
    }

    /** A standing (charged) siphon under the cursor in a ritme arena, or null. */
    @Nullable
    static net.minecraft.core.BlockPos sifonOnder(double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return null;
        }
        Vec3[] s = GsCamera.straal(gx, gy);
        net.minecraft.world.phys.BlockHitResult b = mc.level.clip(new net.minecraft.world.level.ClipContext(s[0], s[0].add(s[1].scale(90)),
                net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
        if (b.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return null;
        }
        net.minecraft.world.level.block.state.BlockState st = mc.level.getBlockState(b.getBlockPos());
        return st.is(net.minecraft.world.level.block.Blocks.RESPAWN_ANCHOR) && st.getValue(net.minecraft.world.level.block.RespawnAnchorBlock.CHARGE) > 0
                && nl.juiced.guhs.feature.guhscape.ritme.RitmeArena.slotVan(b.getBlockPos()) >= 0 ? b.getBlockPos() : null;
    }

    /** The ritme-Mika under the cursor: its whole 5x5 body, blocks in front are ignored (open arena). */
    @Nullable
    static RitmeMika onder(double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return null;
        }
        Vec3[] s = GsCamera.straal(gx, gy);
        Vec3 van = s[0], naar = van.add(s[1].scale(90));
        AABB zoek = new AABB(van, naar).inflate(3);
        for (RitmeMika m : level.getEntitiesOfClass(RitmeMika.class, zoek, x -> !x.isRemoved() && !x.isDeadOrDying())) {
            Vec3 p = m.position();
            AABB lijf = new AABB(p.x - 2.5, p.y, p.z - 2.5, p.x + 2.5, p.y + 5.3, p.z + 2.5);
            Optional<Vec3> raak = lijf.clip(van, naar);
            if (raak.isPresent()) {
                return m;
            }
        }
        return null;
    }

    // =====================================================================================================================
    // the HUD
    // =====================================================================================================================

    static void teken(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        RitmePayloads.Hud h = hud;
        if (h == null || !GsCamera.actief() || mc.options.hideGui || mc.level == null) {
            return;
        }
        Font font = mc.font;
        int w = mc.getWindow().getGuiScaledWidth(), gh = mc.getWindow().getGuiScaledHeight();
        RitmeNiveau n = RitmeNiveau.values()[Math.max(0, Math.min(RitmeNiveau.values().length - 1, h.niveau()))];
        // top middle: name, level, time
        Component kop = Component.translatable(h.woest() ? "gui.guhs.guhscape.ritme.hud.kop_woest" : "gui.guhs.guhscape.ritme.hud.kop",
                Component.translatable("gui.guhs.guhscape.ritme.niveau." + n.id()));
        Component tijd = Component.translatable("gui.guhs.guhscape.ritme.hud.tijd", nl.juiced.guhs.feature.guhscape.ritme.RitmeArena.tijd(h.verstreken()),
                nl.juiced.guhs.feature.guhscape.ritme.RitmeArena.tijd(h.limiet()));
        int bw = Math.max(font.width(kop), font.width(tijd)) + 12, x0 = w / 2 - bw / 2, y0 = 4;
        g.fill(x0 - 1, y0 - 1, x0 + bw + 1, y0 + 25, RAND);
        g.fill(x0, y0, x0 + bw, y0 + 24, HOUT);
        g.fill(x0, y0 + 12, x0 + bw, y0 + 13, ROZE);
        g.text(font, kop, w / 2 - font.width(kop) / 2, y0 + 2, h.woest() ? ROOD : GEEL, true);
        int tijdKleur = h.limiet() - h.verstreken() <= 30 && h.fase() == RitmePayloads.VECHT ? ROOD : WIT;
        g.text(font, tijd, w / 2 - font.width(tijd) / 2, y0 + 15, tijdKleur, true);
        if (h.fase() == RitmePayloads.AFTELLEN && h.aftel() > 0) {
            String t = Integer.toString(h.aftel());
            g.pose().pushMatrix();
            g.pose().translate(w / 2f, gh / 3f);
            g.pose().scale(4f, 4f);
            g.text(font, t, -font.width(t) / 2, -4, GEEL, true);
            g.pose().popMatrix();
        }
        if (h.fase() == RitmePayloads.VECHT && GsInstellingen.aan("hulp.baasteller", true)) {
            teller(g, font, h, w);
        }
        if (h.fase() == RitmePayloads.SIFON) {
            // the siphon phase: how many are turned, ticks left (always shown: it is the task, not a helper)
            Component t = Component.translatable("gui.guhs.guhscape.ritme.hud.sifons", h.sifonsOm(), h.sifons(), h.totSlag());
            int tw = font.width(t) + 10, tx = w / 2 - tw / 2, ty = y0 + 30;
            g.fill(tx - 1, ty - 1, tx + tw + 1, ty + 13, 0xFF7A3AA0);
            g.fill(tx, ty, tx + tw, ty + 12, HOUT);
            g.text(font, t, tx + 5, ty + 2, 0xFFE0B0FF, true);
        }
    }

    /** The baasvaardigheid-teller: ticks to the next slam above the Mika (or under the top box when he is off screen). */
    private static void teller(GuiGraphicsExtractor g, Font font, RitmePayloads.Hud h, int w) {
        Minecraft mc = Minecraft.getInstance();
        Entity m = h.mika() >= 0 && mc.level != null ? mc.level.getEntity(h.mika()) : null;
        double[] s = null;
        if (m != null) {
            s = GsCamera.opScherm(m.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)).add(0, 3.5, 0));
        }
        // beside him (right of his head on screen, never over him or the top box); under the top box when he is off screen
        int cx = s != null ? (int) Math.round(s[0]) + 62 : w / 2, cy = s != null ? (int) Math.round(s[1]) + 12 : 58;
        boolean rood = h.kant() >= 0;
        String getal = Integer.toString(h.totSlag());
        int cellen = Math.max(1, h.interval()), cel = cellen > 6 ? 4 : 6;
        int bw = Math.max(cellen * (cel + 1) + 1, 22), x0 = cx - bw / 2, y0 = Math.max(32, cy - 24);   // (never over the top box)
        g.fill(x0 - 1, y0 - 1, x0 + bw + 1, y0 + 23, rood ? 0xFFB01818 : RAND);
        g.fill(x0, y0, x0 + bw, y0 + 22, HOUT);
        g.pose().pushMatrix();
        g.pose().translate(cx, y0 + 2);
        g.pose().scale(1.5f, 1.5f);
        g.text(font, getal, -font.width(getal) / 2, 0, rood ? ROOD : WIT, true);
        g.pose().popMatrix();
        // the bar: one cell per tick of the interval, filled up to now; the last ones (the warning) are red
        int gedaan = cellen - h.totSlag();
        long sinds = System.currentTimeMillis() - hudTijd;
        int bx = cx - (cellen * (cel + 1) - 1) / 2, by = y0 + 16;
        for (int i = 0; i < cellen; i++) {
            int x = bx + i * (cel + 1);
            int kleur = i < gedaan ? (i >= cellen - n(h) ? ROOD : 0xFFF2D7A0) : 0xFF4A3A2A;
            if (i == gedaan && sinds < 600) {
                kleur = 0xFF7A6A5A;   // (the tick running now)
            }
            g.fill(x, by, x + cel, by + 4, kleur);
        }
    }

    /** How many ticks of the interval are warning ticks. */
    private static int n(RitmePayloads.Hud h) {
        return RitmeNiveau.values()[Math.max(0, Math.min(RitmeNiveau.values().length - 1, h.niveau()))].waarschuwing;
    }
}
