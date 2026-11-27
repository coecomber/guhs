package nl.juiced.guhs.feature.vadsrijk.piepcape.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.feature.vadsrijk.piepcape.PiepBoos;
import nl.juiced.guhs.feature.vadsrijk.piepcape.PiepcapePayloads;

/**
 * The Piepcape on the client: which animals are angry at whom (synced), angry eyebrows on those guhs (an overlay pass on the head:
 * the brows sit on the face UV that every guh texture shares, tools/features/vadsrijk_piepcape.py), and a right-click on an
 * animal that is angry at YOU goes to the server as a {@link PiepcapePayloads.Klik} (before the guh's own tap/hold handler, so no
 * petting and no menu: only the BOOS line). The cape itself is drawn by the wardrobe (kaap:piepcape) and U-ZICHTBAAR (the piece).
 */
public final class PiepcapeClient {
    static final Identifier WENKBRAUWEN = Guhs.id("textures/entity/guh_boos_wenkbrauwen.png");

    /** entity id -> {angry at player entity id, until level game time}. */
    private static final Map<Integer, long[]> BOOS = new ConcurrentHashMap<>();

    private PiepcapeClient() {
    }

    public static void init(IEventBus modBus) {
        PiepcapePayloads.ontvanger = PiepcapeClient::ontvang;
        PiepBoos.KLIENT = (e, p) -> {
            long[] b = actief(e.getId());
            return b != null && b[0] == p.getId();
        };
        GuhRenderer.hook((guh, partialTick, frame) -> {
            if (!BOOS.isEmpty() && actief(guh.getId()) != null) {
                frame.pass(WENKBRAUWEN, 0xFFFFFFFF, "head"::equals);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, PiepcapeClient::klik);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> BOOS.clear());
    }

    private static void ontvang(PiepcapePayloads.Boos b) {
        Minecraft mc = Minecraft.getInstance();
        if (b.ticks() <= 0 || mc.level == null) {
            BOOS.remove(b.dier());
        } else {
            BOOS.put(b.dier(), new long[] {b.speler(), mc.level.getGameTime() + b.ticks()});
        }
    }

    /** The synced state of this animal, or null (forgets it when it ran out). */
    static long[] actief(int id) {
        long[] b = BOOS.get(id);
        Minecraft mc = Minecraft.getInstance();
        if (b == null || mc.level == null) {
            return null;
        }
        if (b[1] < mc.level.getGameTime()) {
            BOOS.remove(id);
            return null;
        }
        return b;
    }

    private static void klik(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND || BOOS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.hitResult instanceof EntityHitResult hit)) {
            return;
        }
        Entity t = hit.getEntity();
        if (!PiepBoos.isPiepdierSoort(t) || !PiepBoos.KLIENT.test(t, mc.player)) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(true);
        ClientPacketDistributor.sendToServer(new PiepcapePayloads.Klik(t.getId()));
    }
}
