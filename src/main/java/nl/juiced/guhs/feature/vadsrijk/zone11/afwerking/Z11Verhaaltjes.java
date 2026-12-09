package nl.juiced.guhs.feature.vadsrijk.zone11.afwerking;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11, the finishing slice: small story bits in the world that no slice built (VERHAAL11 9.5). Now: <b>Leerdammers luikje</b>: after hq10
 * (Formulier Nul) every visit to Het Grote Loket (area {@link #LOKET}) puts a stamp GOEDGEKEURD on your hand, even if you ask for nothing: one line
 * in the action bar, a stamp sound, a little green dust on your hand. Once per visit (leave the area and come back), never more than once per
 * {@link #RUST} ticks. Per player, nothing in the world changes.
 */
public final class Z11Verhaaltjes {
    public static final String LOKET = "zone11_loket";
    /** At most one stamp per 2 minutes (walking in and out of the door must not spam). */
    public static final long RUST = 2400;
    private static final Map<UUID, Long> LAATST = new HashMap<>();
    private static final Map<UUID, Boolean> BINNEN = new HashMap<>();

    private Z11Verhaaltjes() {
    }

    static void register() {
        nl.juiced.guhs.world.TikWacht.post("Z11Verhaaltjes", e -> {
            if (e.getServer().getTickCount() % 10 != 7) {
                return;
            }
            ServerLevel sl = Vadsrijk.level(e.getServer());
            if (sl == null) {
                return;
            }
            for (ServerPlayer p : sl.players()) {
                tik(sl, p);
            }
        });
    }

    /** True if this player gets the stamp now (hq10 done, just walked into Het Grote Loket, not stamped in the last {@link #RUST} ticks). */
    public static boolean magStempel(ServerPlayer p, boolean binnen, boolean wasBinnen, long nu, long laatst) {
        return binnen && !wasBinnen && nu - laatst >= RUST && Questlog.klaarLees(p, Z11Ids.HOOFD.get(9));
    }

    static void tik(ServerLevel sl, ServerPlayer p) {
        var g = Z11WereldPlekken.gebied(p.getX(), p.getY(), p.getZ());
        boolean binnen = g != null && LOKET.equals(g.id());
        boolean was = BINNEN.getOrDefault(p.getUUID(), false);
        BINNEN.put(p.getUUID(), binnen);
        long nu = sl.getGameTime();
        if (magStempel(p, binnen, was, nu, LAATST.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2))) {
            LAATST.put(p.getUUID(), nu);
            stempel(sl, p);
        }
    }

    /** The stamp itself (also the dev/test entry). */
    public static void stempel(ServerLevel sl, ServerPlayer p) {
        p.displayClientMessage(Component.translatable("vadsrijk.zone11afwerking.goedgekeurd").withStyle(ChatFormatting.GREEN), true);
        sl.playSound(null, p.blockPosition(), SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 0.8f, 1.4f);
        double hoek = Math.toRadians(p.yBodyRot);
        sl.sendParticles(p, new DustParticleOptions(0x3CB44A, 0.9f), true, false, p.getX() - Math.cos(hoek) * 0.4, p.getY() + 0.9,
                p.getZ() - Math.sin(hoek) * 0.4, 6, 0.08, 0.05, 0.08, 0);
    }
}
