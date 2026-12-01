package nl.juiced.guhs.feature.vadsrijk.zone8.beweging.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.vadsrijk.contra.client.Z8Decor;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.DecorAnker;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Z8BewegingPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Z8BewegingRegistry;

/**
 * Zone 8, slice beweging: the client side. Keeps the client-only {@link DecorAnker} at the camera while the player is in (or near)
 * zone 8 or a film plays; its renderer draws the swans, the cables and the films' castle ({@link Z8Decor}).
 */
public final class Z8BewegingClient {
    /** West of this there is nothing of ours to see. */
    private static final double X0 = 4350;
    @Nullable
    private static DecorAnker anker;

    private Z8BewegingClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Z8BewegingRegistry.ZITJE.get(), Z8Decor.Zitje::new);
            e.registerEntityRenderer(Z8BewegingRegistry.TOESTEL.get(), Z8Decor.Toestel::new);
            e.registerEntityRenderer(Z8BewegingRegistry.DECOR.get(), Z8Decor::new);
        });
        Z8BewegingPayloads.ontvanger = s -> Z8Decor.ballet = (s.vlaggen() & Z8BewegingPayloads.BALLET) != 0;
        FilmSpeler.init();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tik());
    }

    private static void tik() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        FilmSpeler.tik();
        ClientLevel l = mc.level;
        boolean nodig = l != null && mc.player != null && Vadsrijk.in(l) && (FilmSpeler.actief() || mc.player.getX() > X0);
        if (anker != null && (!nodig || anker.isRemoved() || anker.level() != l)) {
            if (!anker.isRemoved() && anker.level() instanceof ClientLevel oud) {
                oud.removeEntity(anker.getId(), Entity.RemovalReason.DISCARDED);
            }
            anker = null;
        }
        if (!nodig) {
            return;
        }
        Entity oog = mc.getCameraEntity() == null ? mc.player : mc.getCameraEntity();
        Vec3 p = oog.getEyePosition();
        if (anker == null) {
            anker = Z8BewegingRegistry.DECOR.get().create(l, EntitySpawnReason.LOAD);
            if (anker == null) {
                return;
            }
            anker.setId(-4_700_000);
            anker.snapTo(p.x, p.y, p.z, 0, 0);
            l.addEntity(anker);
        }
        anker.setPos(p.x, p.y, p.z);
        anker.setOldPosAndRot();
    }
}
