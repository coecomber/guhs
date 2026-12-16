package nl.juiced.guhs.feature.guhscape.stad.client;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;
import nl.juiced.guhs.feature.guhscape.stad.GsStadGuh;

/**
 * Client side of Knabbelstede: the townsguhs are drawn as guhs (GuhRenderer, with their clothes), and the kern's menu gets
 * "Praten-met &lt;naam&gt;" (the default action, top line) and "Onderzoeken &lt;naam&gt;" (bottom) when the cursor is on one
 * ({@link #regels}: one line in GsInvoer.regels). The click goes to the server as a kern click ("praat" / "stad_onderzoek").
 */
public final class GsStadClient {
    static final int GEEL = 0xFFFFFF00;

    private GsStadClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(GsStad.STAD_GUH.get(), GuhRenderer::new));
    }

    /** Adds the town's menu lines for what is under this GUI point to the kern's list (praten first, onderzoeken last). */
    public static void regels(List<GsMenuRegel> uit, double gx, double gy) {
        GsStadGuh g = onder(gx, gy);
        if (g == null) {
            return;
        }
        MutableComponent naam = g.getCustomName() != null ? g.getCustomName().copy() : Component.translatable("entity.guhs.gs_stad_guh").copy();
        Component doel = naam.withColor(GEEL);
        int id = g.getId();
        uit.add(0, new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.praten"), doel,
                () -> ClientPacketDistributor.sendToServer(new GsPayloads.Klik("praat", id, g.blockPosition()))));
        uit.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.onderzoeken"), doel,
                () -> ClientPacketDistributor.sendToServer(new GsPayloads.Klik("stad_onderzoek", id, g.blockPosition()))));
    }

    /** The townsguh the ray through the cursor hits first (not behind a block), or null. */
    @Nullable
    static GsStadGuh onder(double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return null;
        }
        Vec3[] s = GsCamera.straal(gx, gy);
        double bereik = 90;
        Vec3 van = s[0], naar = van.add(s[1].scale(bereik));
        BlockHitResult blok = nl.juiced.guhs.feature.guhscape.client.GsPicker.clip(level,   // (hidden roofs; golf 4 samenvoeg: under a ceiling)
                new ClipContext(van, naar, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player), mc.player.blockPosition());
        double blokAfstand = blok.getType() == HitResult.Type.MISS ? bereik : blok.getLocation().distanceTo(van);
        AABB zoek = new AABB(van, van.add(s[1].scale(Math.min(bereik, blokAfstand + 2)))).inflate(1.5);
        GsStadGuh best = null;
        double bestAfstand = Double.MAX_VALUE;
        for (GsStadGuh g : level.getEntitiesOfClass(GsStadGuh.class, zoek, g -> !g.isRemoved() && !nl.juiced.guhs.feature.guhscape.wereldbeeld.client.GsDaken.entityVerborgen(g))) {
            AABB doos = g.getBoundingBox().inflate(0.2);
            Optional<Vec3> raak = doos.clip(van, naar);
            if (raak.isPresent()) {
                double a = raak.get().distanceTo(van);
                if (a <= blokAfstand + 0.8 && a < bestAfstand) {
                    best = g;
                    bestAfstand = a;
                }
            }
        }
        return best;
    }
}
