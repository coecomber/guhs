package nl.juiced.guhs.feature.vadsrijk.contra.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraBlokEntity;
import nl.juiced.guhs.feature.vadsrijk.contra.Contrapties;

/**
 * VW-CONTRA: the client side of the machines: the renderer, the glow pipeline, and a client tick that gives the machines near
 * the player (48 blocks) their few particles and sounds. Nothing runs for machines further away.
 */
public final class ContraClient {
    private static final double TIK_AFSTAND = 48;

    private ContraClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(Contrapties.BE.get(), ContraRenderer::new);
            e.registerEntityRenderer(nl.juiced.guhs.feature.vadsrijk.contra.schip.Schepen.SCHIP.get(), VadsschipRenderer::new);   // VW-SCHIP
            e.registerEntityRenderer(nl.juiced.guhs.feature.vadsrijk.zone7.stad.Z7Stad.CABINE.get(), TramCabineRenderer::new);   // Z7-STAD
        });
        modBus.addListener((RegisterRenderPipelinesEvent e) -> e.registerPipeline(Tekenaar.GLOED_PIJP));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tik());
    }

    private static final Model.Staat STAAT = new Model.Staat();

    private static void tik() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || ContraBlokEntity.CLIENT.isEmpty()) {
            return;
        }
        List<ContraBlokEntity> l;
        synchronized (ContraBlokEntity.CLIENT) {
            l = new ArrayList<>(ContraBlokEntity.CLIENT);
        }
        Vec3 oog = mc.player.getEyePosition();
        for (ContraBlokEntity be : l) {
            if (be.isRemoved() || be.getLevel() != mc.level || !Vec3.atCenterOf(be.getBlockPos()).closerThan(oog, TIK_AFSTAND + 32)) {
                continue;
            }
            Model m = ContraRenderer.MODELLEN.get(be.soort());
            if (m == null) {
                continue;
            }
            try {
                ContraRenderer.vul(STAAT, be, 0, oog);
                if (STAAT.stil) {
                    continue;   // Z7-STAD: a silent machine makes no steam, sparks or sounds
                }
                m.tik(STAAT, mc.level);
            } catch (RuntimeException ex) {
                // (a particle or sound that failed: never break the game tick for a showpiece)
            }
        }
    }
}
