package nl.juiced.guhs.feature.vadsrijk.zone10.wereld.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10, the world, client side (z10 land): a soft haze in the halls of De Holle Berg (BOUWPLAN10 8.1: far walls fade instead of
 * drawing sharp, and the dark has a colour per hall: warm in Onderdak, blue-violet in De Glimgrot, cold blue in Het Vergeten Rijk, rose in
 * De Kristalkathedraal, grey towards De Grenspoort). Only the atmospheric fog of the Vadsrijk, only while the camera is in a hall; it
 * eases in and out over ~2 seconds. No sun inside: the halls are closed rock (the tiles), so there is nothing to hide.
 */
public final class Z10WereldClient {
    /** Per hall 1..7: far plane (blocks) and fog colour (r, g, b). */
    private static final float[] VER = {0, 150, 190, 170, 200, 240, 150, 170};
    private static final float[][] KLEUR = {{0, 0, 0}, {.20f, .15f, .10f}, {.08f, .10f, .20f}, {.16f, .13f, .10f}, {.07f, .10f, .18f},
            {.17f, .09f, .14f}, {.14f, .14f, .15f}, {.30f, .30f, .31f}};
    private static float mist, mistO;
    private static int hal = 1;

    private Z10WereldClient() {
    }

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(Z10WereldClient::tick);
        NeoForge.EVENT_BUS.addListener(Z10WereldClient::fog);
        NeoForge.EVENT_BUS.addListener(Z10WereldClient::kleur);
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        mistO = mist;
        int h = 0;
        if (mc.level != null && Vadsrijk.in(mc.level) && mc.gameRenderer.getMainCamera().isInitialized()) {
            Vec3 c = mc.gameRenderer.getMainCamera().position();
            if (c.x > 4600 && c.x < 5900 && c.z > -3800 && c.z < -2050) {
                h = Z10WereldPlekken.hal(c.x, c.y, c.z);
            }
        }
        if (h > 0) {
            hal = h;
        }
        mist = Mth.approach(mist, h > 0 ? 1f : 0f, 0.025f);
    }

    private static void fog(ViewportEvent.RenderFog event) {
        float m = Mth.lerp((float) event.getPartialTick(), mistO, mist);
        if (m <= 0.001f || !(event.getEnvironment() instanceof net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment)
                || event.getType() != FogType.ATMOSPHERIC) {
            return;
        }
        float far = event.getFarPlaneDistance();
        float doel = Math.min(far, VER[hal]);
        float nieuw = Mth.lerp(m, far, doel);
        event.setFarPlaneDistance(nieuw);
        event.setNearPlaneDistance(Mth.lerp(m, event.getNearPlaneDistance(), nieuw * 0.3f));
    }

    private static void kleur(ViewportEvent.ComputeFogColor event) {
        float m = mist;
        if (m <= 0.001f) {
            return;
        }
        float[] k = KLEUR[hal];
        event.setRed(Mth.lerp(m, event.getRed(), k[0]));
        event.setGreen(Mth.lerp(m, event.getGreen(), k[1]));
        event.setBlue(Mth.lerp(m, event.getBlue(), k[2]));
    }
}
