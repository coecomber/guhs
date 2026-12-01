package nl.juiced.guhs.feature.vadsrijk.zone8.leven.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.vadsrijk.geluid.client.GeluidSpeler;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud;
import nl.juiced.guhs.feature.vadsrijk.zone8.leven.Z8Leven;
import nl.juiced.guhs.feature.vadsrijk.zone8.raid.Z8RaidPlekken;
import nl.juiced.guhs.feature.verhaal.client.CutsceneSpeler;

/** Zone 8, slice leven: the client side: the music of the camera films and the gallop of the raid's first stop (GeluidSpeler.extra). */
public final class Z8LevenClient {
    public static final String GALOP = "vr.z8raid.muziek.achtervolging";
    @Nullable
    private static String nu;

    private Z8LevenClient() {
    }

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        String wil = wil();
        if (wil != null || nu != null) {   // (never takes the slot away from anybody else)
            GeluidSpeler.extra(wil, GALOP.equals(wil));
        }
        nu = wil;
    }

    @Nullable
    private static String wil() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.isPaused()) {
            return mc.isPaused() ? nu : null;
        }
        if (CutsceneSpeler.actief()) {
            return CutsceneSpeler.scene() == null ? null : Z8Leven.filmMuziek(CutsceneSpeler.scene().id());
        }
        if (Vadsrijk.in(mc.level) && p.isPassenger() && Z8RaidPlekken.halteOp(p.getX(), p.getY(), p.getZ()) == 1 && !RijkHud.baasActief()) {
            return GALOP;
        }
        return null;
    }
}
