package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.kern.client.RijkHud;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Toeter;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8RijdierenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel.SteekPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist.KistEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist.ZeepkistRijden;

/**
 * Zone 8, slice rijden, client: the renderers (the mounts' own one, with lance and shield on a joust horse, a lean in the bends, a ghost
 * see-through), the keys that drive a ride on a line, the horn and the bubble, the sounds of your own ride, the joust's HUD.
 */
public final class Z8RijdierenClient {
    private Z8RijdierenClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Z8RijdierenRegistry.LIJNPAARD.get(), c -> new RitRenderer(c, RijdierSoort.RIDDERPAARD));
            e.registerEntityRenderer(Z8RijdierenRegistry.KIST.get(), c -> new RitRenderer(c, RijdierSoort.ZEEPKIST));
            e.registerEntityRenderer(Z8RijdierenRegistry.STEEKPAARD.get(), c -> {
                RitRenderer r = new RitRenderer(c, RijdierSoort.RIDDERPAARD);
                r.withRenderLayer(new SteekLaag(r));
                return r;
            });
            e.registerEntityRenderer(Z8RijdierenRegistry.RUITER.get(), GuhRenderer::new);
            e.registerEntityRenderer(Z8RijdierenRegistry.BAANDING.get(), c -> new DisplayRenderer.BlockDisplayRenderer(c) {
            });
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(Z8RijdierenRegistry.MANDJE.get(),
                c -> new DisplayRenderer.BlockDisplayRenderer(c) {
                }));
        LijnEntity.lokaal = () -> Minecraft.getInstance().player;
        LijnEntity.invoer = Z8RijdierenClient::toetsen;
        LijnEntity.clientTik = Z8RijdierenClient::rit;
        RijdierEntity.CLIENT_TIK.add(Z8RijdierenClient::rijdier);
        SteekPayloads.ontvanger = SteekHud::ontvang;
        RijkHud.voegToe("z8steek", 120, SteekHud::teken);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> SteekHud.wis());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, Z8RijdierenClient::klik);
    }

    /** The plain keys of the local player (nothing while a screen is open). */
    private static LijnEntity.Invoer toetsen() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p == null || Minecraft.getInstance().screen != null ? LijnEntity.Invoer.NIKS : LijnEntity.invoer(p.input.keyPresses);
    }

    /** The horn (left) and the bubble (right) of a Zeepkist: no attack, no use of what you hold. */
    private static void klik(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !(mc.player.getVehicle() instanceof RijdierEntity r) || r.soort() != RijdierSoort.ZEEPKIST) {
            return;
        }
        boolean race = r instanceof KistEntity;
        if (!e.isAttack() && !(race && e.isUseItem())) {
            return;
        }
        e.setSwingHand(false);
        e.setCanceled(true);
        if (e.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (r instanceof KistEntity k && e.isAttack() && k.eigen) {
            k.toeter();   // (the rider's game drives: it knows at once that the chickens ran off)
        }
        try {
            ClientPacketDistributor.sendToServer(new Toeter.Druk(e.isAttack() ? 0 : 1));
        } catch (RuntimeException ex) {
            // (a server without this mod)
        }
    }

    private static void geluid(RijdierEntity r, SoundEvent s, float volume, float toon) {
        r.level().playLocalSound(r.getX(), r.getY(), r.getZ(), s, SoundSource.NEUTRAL, volume, toon, false);
    }

    /** Per tick of a ride on a line in view: what its own rider hears and sees. */
    private static void rit(LijnEntity e) {
        if (!(e instanceof KistEntity k) || k.geest()) {
            return;
        }
        LijnEntity.Stand st = k.st;
        if (k.tickCount % 3 == 0 && st.v > 0.2 && st.hup <= 0) {
            Vec3 a = Vec3.directionFromRotation(0, k.getYRot()).scale(-0.9);
            k.level().addParticle(ParticleTypes.WHITE_SMOKE, k.getX() + a.x, k.getY() + 0.1, k.getZ() + a.z, 0, 0.02, 0);
        }
        if (!k.eigen || k.fase() != LijnEntity.RIJDT) {
            return;
        }
        if (k.tickCount % 7 == 0 && st.hup <= 0) {
            geluid(k, SoundEvents.MINECART_RIDING, (float) Math.min(0.25, st.v * 0.4), (float) (0.8 + st.v));
        }
        int g = st.gebeurd;
        if (g == 0) {
            return;
        }
        LocalPlayer p = Minecraft.getInstance().player;
        String tekst = null;
        if ((g & ZeepkistRijden.BONK) != 0) {
            geluid(k, SoundEvents.GRASS_BREAK, 1f, 0.7f);
            tekst = "bonk";
        }
        if ((g & ZeepkistRijden.MODDER) != 0) {
            geluid(k, SoundEvents.MUD_STEP, 1.2f, 0.8f);
            tekst = "modder";
        }
        if ((g & ZeepkistRijden.BEL) != 0) {
            geluid(k, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1f, 1.3f);
            for (int i = 0; i < 8; i++) {
                k.level().addParticle(ParticleTypes.BUBBLE_POP, k.getX() + (k.getRandom().nextDouble() - 0.5) * 1.6, k.getY() + 0.8, k.getZ() + (k.getRandom().nextDouble() - 0.5) * 1.6, 0, 0.1, 0);
            }
        }
        if ((g & ZeepkistRijden.KIP) != 0) {
            geluid(k, SoundEvents.ITEM_PICKUP, 0.8f, 0.6f);
            tekst = "kip";
        }
        if ((g & ZeepkistRijden.HUP) != 0) {
            geluid(k, SoundEvents.SLIME_JUMP_SMALL, 0.7f, 1.3f);
        }
        if ((g & ZeepkistRijden.LANDING) != 0) {
            geluid(k, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 0.5f, 1.6f);
        }
        if ((g & ZeepkistRijden.TOL) != 0) {
            geluid(k, SoundEvents.PLAYER_SPLASH, 0.8f, 1.5f);
            tekst = "glij";
        }
        if (tekst != null && p != null) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.z8spelen.zeepkist." + tekst));
        }
    }

    /** Per tick of a mount in view: the Zeepkist's dust and its rattling wheels downhill. */
    private static void rijdier(RijdierEntity r) {
        if (r.voorbeeld || r.silhouet || r instanceof LijnEntity || r.soort() != RijdierSoort.ZEEPKIST) {
            return;
        }
        double dx = r.getX() - r.xo, dz = r.getZ() - r.zo, v = dx * dx + dz * dz;
        if (v > 0.06 && r.tickCount % 3 == 0) {
            Vec3 a = Vec3.directionFromRotation(0, r.getYRot()).scale(-0.9);
            r.level().addParticle(ParticleTypes.BUBBLE_POP, r.getX() + a.x, r.getY() + 0.9, r.getZ() + a.z, 0, 0.05, 0);
            r.level().addParticle(ParticleTypes.WHITE_SMOKE, r.getX() + a.x, r.getY() + 0.1, r.getZ() + a.z, 0, 0.02, 0);
        }
        if (v > 0.02 && r.tickCount % 8 == 0) {
            geluid(r, SoundEvents.MINECART_RIDING, (float) Math.min(0.2, v), (float) (0.8 + Math.min(0.8, v)));
        }
    }
}
