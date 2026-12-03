package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.Z10Figuren;
import nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.Z10Verhaal;

/**
 * Zone 10, slice verhaal: the client side: the renderers of the people (plain guhs that not everyone sees, the figure models), and the
 * walking memory of Nogsteeds (scene keukenkatje): a sepia veil over everything (the HUD too) while it runs.
 */
public final class Z10VerhaalClient {
    private Z10VerhaalClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Z10Figuren.GUH.get(), c -> (EntityRenderer<GuhEntity, ?>) (EntityRenderer<?, ?>) new GuhRenderer(c));
            Z10Figuren.TYPES.forEach((soort, t) -> e.registerEntityRenderer(t.get(), c -> new Z10FiguurRenderer(c, soort)));
        });
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(Guhs.id("vr_zone10_herinnering"), Z10VerhaalClient::sepia));
    }

    private static boolean herinnering() {
        return System.currentTimeMillis() < Z10Verhaal.herinneringTot;
    }

    private static void sepia(GuiGraphicsExtractor g, DeltaTracker dt) {
        if (!herinnering()) {
            return;
        }
        long rest = Z10Verhaal.herinneringTot - System.currentTimeMillis();
        int a = (int) Math.min(0xA0, Math.min(rest, 3000) * 0xA0 / 3000);   // (fades out in the last three seconds)
        Minecraft mc = Minecraft.getInstance();
        g.fill(0, 0, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), a << 24 | 0x704A20);
    }
}
