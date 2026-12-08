package nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren.client;

import java.util.Map;

import com.google.common.collect.MapMaker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren.DraisineWagen;
import nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren.Z11Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren.Z11RijdierenRegistry;

/**
 * Zone 11, slice rijden, client: the net wagon draws nothing (you see the draisine it carries), and a few sounds and puffs per mount in view:
 * the draisine's pump creak and the rail clack on the net (the Bloeidraisine rings its little bell when it sets off), the Ploegos' cow bell,
 * the kite's paper flutter while it glides; and a one-line hint for Vahoegje's rider when it sinks out of air it may not fly in.
 */
public final class Z11RijdierenClient {
    private static final class Bij {
        boolean rijdt, daalt;
        long melding;
    }

    private static final Map<RijdierEntity, Bij> BIJ = new MapMaker().weakKeys().makeMap();

    private Z11RijdierenClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(Z11RijdierenRegistry.WAGEN.get(), NoopRenderer::new));
        RijdierEntity.CLIENT_TIK.add(Z11RijdierenClient::tik);
    }

    private static void geluid(RijdierEntity r, SoundEvent s, float volume, float toon) {
        r.level().playLocalSound(r.getX(), r.getY(), r.getZ(), s, SoundSource.NEUTRAL, volume, toon, false);
    }

    private static double tempo(RijdierEntity r) {
        double dx = r.getX() - r.xo, dz = r.getZ() - r.zo;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static void tik(RijdierEntity r) {
        if (r.voorbeeld || r.silhouet) {
            return;
        }
        if (r.soort() == RijdierSoort.VAHOEGJE) {
            vahoegje(r);
            return;
        }
        if (!Z11Rijdieren.SOORTEN.contains(r.soort())) {
            return;
        }
        Bij b = BIJ.computeIfAbsent(r, x -> new Bij());
        String vacht = Uiterlijk.delen(r.uiterlijk())[0];
        double v = tempo(r);
        switch (r.soort()) {
            case POMPDRAISINE -> {
                boolean net = r.getVehicle() instanceof DraisineWagen;
                if (v > 0.05 && r.tickCount % (net ? 5 : 8) == 0) {
                    geluid(r, SoundEvents.MINECART_RIDING, (float) Math.min(net ? 0.3 : 0.15, v * 0.3), (float) (0.8 + Math.min(0.6, v * 0.5)));
                }
                if (v > 0.05 && r.tickCount % 14 == 0) {
                    geluid(r, SoundEvents.WOODEN_TRAPDOOR_CLOSE, 0.25f, 1.5f);   // (the pump lever: een, twee, hak)
                }
                if (net && v > 0.6 && r.getRandom().nextInt(10) == 0) {
                    r.level().addParticle(ParticleTypes.SMALL_FLAME, r.getX(), r.getY() + 0.05, r.getZ(), 0, 0.02, 0);
                }
                boolean rijdt = v > 0.05;
                if (rijdt && !b.rijdt && "bloeidraisine".equals(vacht)) {
                    geluid(r, SoundEvents.NOTE_BLOCK_BELL.value(), 0.5f, 1.6f);
                }
                b.rijdt = rijdt;
            }
            case PLOEGOS -> {
                if (v > 0.05 && r.tickCount % 22 == 0) {
                    geluid(r, SoundEvents.NOTE_BLOCK_COW_BELL.value(), 0.3f, 1.2f);
                }
            }
            case FORMULIERENVLIEGER -> {
                if (!r.onGround() && r.tickCount % 9 == 0) {
                    geluid(r, SoundEvents.BOOK_PAGE_TURN, 0.35f, 1.4f + r.getRandom().nextFloat() * 0.3f);
                }
                if (!r.onGround() && r.getRandom().nextInt(6) == 0) {
                    Vec3 p = r.position().add(0, 3.2, 0);
                    r.level().addParticle(ParticleTypes.CLOUD, p.x, p.y, p.z, -r.getDeltaMovement().x * 0.2, 0.01, -r.getDeltaMovement().z * 0.2);
                }
            }
            default -> {
            }
        }
    }

    /** Vahoegje sinking out of air it may not fly in: one line above the hotbar (the full line with the zones comes from the server). */
    private static void vahoegje(RijdierEntity r) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || r.getFirstPassenger() != mc.player) {
            return;
        }
        Bij b = BIJ.computeIfAbsent(r, x -> new Bij());
        long nu = r.level().getGameTime();
        if (r.daalt() && !b.daalt && nu - b.melding > 200) {
            mc.player.sendOverlayMessage(Component.translatable("vadsrijk.zone11rijden.vleugels.daalt"));
            b.melding = nu;
        }
        b.daalt = r.daalt();
    }
}
