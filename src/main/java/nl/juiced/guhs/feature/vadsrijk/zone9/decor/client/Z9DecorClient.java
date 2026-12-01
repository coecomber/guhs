package nl.juiced.guhs.feature.vadsrijk.zone9.decor.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9StandPayload;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9DecorPayload;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9DecorRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9DecorStand;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;

/** Zone 9, slice decor: the client side: the viewer's stand, its clock and the rustling of paper. */
public final class Z9DecorClient {
    /** What this viewer sees. */
    static final Z9DecorStand STAND = new Z9DecorStand();
    /** A new closing line opens its decor when the viewer is this near. */
    private static final double DICHTBIJ = 110;

    private Z9DecorClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Z9DecorRegistry.ANKER.get(), Z9DecorRenderer::new));
        Z9Stand.Client.BIJ.add(s -> STAND.zet(s[1].slots()));
        Z9DecorPayload.ontvanger = STAND::speel;
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> STAND.begin());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            Z9Stand.Client.zet(new Z9StandPayload(0, 0));
            STAND.begin();
            Z9EzelsoorTekening.vergeet();
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tik());
    }

    private static Vec3 midden(int i) {
        Z9WereldPlekken.Sprookje s = Z9WereldPlekken.SPROOKJES.get(i);
        return new Vec3(s.x(), s.y() + 10, s.z());
    }

    private static void tik() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        Vec3 oog = mc.player.getEyePosition();
        STAND.tik(k -> midden(k).closerThan(oog, DICHTBIJ));
        // (the sounds follow what is really moving, also when the story shows it again)
        for (int k = 0; k < Z9Ids.AANTAL; k++) {
            float s = STAND.sinds(k, 0);
            if (s < 0 || s > 200) {
                continue;
            }
            Vec3 p = midden(k);
            if (!p.closerThan(oog, DICHTBIJ)) {
                continue;
            }
            int t = (int) s;
            if (t < Z9DecorStand.VLEUGEL && t % 9 == 1) {
                klink(level, p, oog, SoundEvents.BOOK_PAGE_TURN, 1.6f, 0.55f + t * 0.01f);
            } else if (t == Z9DecorStand.VLEUGEL) {
                klink(level, p, oog, SoundEvents.BOOK_PUT, 1.6f, 0.6f);
            } else if (t >= Z9DecorStand.LETTERS_NA && t < Z9DecorStand.LETTERS_NA + 70 && t % 5 == 0) {
                klink(level, p, oog, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5f, 1.1f + (t * 7 % 10) * 0.04f);
            }
        }
        float w = STAND.waaier(0, 0);
        if (w > 0 && w < 1 && mc.player.tickCount % 6 == 0) {
            klink(level, oog, oog, SoundEvents.BOOK_PAGE_TURN, 0.8f, 0.5f + w * 0.5f);
        }
        Vec3 ez = Z9EzelsoorTekening.plek();
        float o = STAND.ezelsoor(0);
        if (ez != null && ez.closerThan(oog, 160)) {
            if (o > 0 && o < 1 && mc.player.tickCount % 8 == 0) {
                klink(level, ez, oog, SoundEvents.BOOK_PAGE_TURN, 2f, 0.4f + o * 0.2f);
            }
            float wo = STAND.woord(0);
            if (wo > 0 && wo < 1 && mc.player.tickCount % 4 == 0) {
                klink(level, ez, oog, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.8f + wo * 0.8f);
            }
        }
    }

    /** At the spot, but never softer than it would be 14 blocks away (a decor is big and the viewer stands in front of its house). */
    private static void klink(ClientLevel level, Vec3 p, Vec3 oog, SoundEvent s, float volume, float toon) {
        Vec3 d = p.subtract(oog);
        double l = d.length();
        Vec3 q = l > 14 ? oog.add(d.scale(14 / l)) : p;
        level.playLocalSound(q.x, q.y, q.z, s, SoundSource.AMBIENT, volume, toon, false);
    }
}
