package nl.juiced.guhs.feature.vadsrijk.zone11.wezens;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Z11Wezen;

/**
 * The little states the zone-11 creatures and field bosses put on a player (server, by UUID, until a game time):
 * <ul>
 *   <li><b>PLAK</b>: a poster (Posterschim) or AFGEKEURD (Stempelaar): 3 s 10 % less damage; a friend hugs it off (right-click on him);</li>
 *   <li><b>STIL</b>: dead ground (the Posterschim's leus, the Wijsvinger, the Stempelkolos' AFGEWEZEN): no skills for a moment (their energy
 *       cost goes sky high through {@code Vaardigheden.ENERGIE_MOD}; the basic attack still works);</li>
 *   <li><b>GOED</b>: GOEDGEKEURD on the Stempelkolos' floor: 4 s more damage;</li>
 *   <li><b>GEGREPEN</b>: the Pijpslang's squeeze: very slow until you jumped three times (the jump statistic counts) or 4 s are over.</li>
 * </ul>
 */
public final class Z11Effecten {
    public static final double PLAK_FACTOR = 0.9, GOED_FACTOR = 1.25;
    public static final int PLAK_TICKS = 60, GOED_TICKS = 80, KNIJP_TICKS = 80, KNIJP_SPRONGEN = 3;
    private static final Map<UUID, Long> PLAK = new ConcurrentHashMap<>(), STIL = new ConcurrentHashMap<>(), GOED = new ConcurrentHashMap<>();
    /** Squeezed: until when, and the jump count when it started. */
    private static final Map<UUID, long[]> GEGREPEN = new ConcurrentHashMap<>();

    private Z11Effecten() {
    }

    private static boolean actief(Map<UUID, Long> m, Player p) {
        Long t = m.get(p.getUUID());
        return t != null && t > p.level().getGameTime();
    }

    public static boolean plak(Player p) {
        return actief(PLAK, p);
    }

    public static boolean stil(Player p) {
        return actief(STIL, p);
    }

    public static boolean goed(Player p) {
        return actief(GOED, p);
    }

    public static boolean gegrepen(Player p) {
        long[] g = GEGREPEN.get(p.getUUID());
        return g != null && g[0] > p.level().getGameTime();
    }

    /** A poster or AFGEKEURD (key = the overlay text under vadsrijk.zone11wezens.). */
    public static void plak(ServerPlayer p, String key) {
        PLAK.put(p.getUUID(), p.level().getGameTime() + PLAK_TICKS);
        p.sendOverlayMessage(Component.translatable(Z11Wezen.KEY + key).withStyle(ChatFormatting.RED));
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(new DustParticleOptions(0xC8C4D4, 1.4f), p.getX(), p.getY() + 1.4, p.getZ(), 10, 0.3, 0.3, 0.3, 0);
        }
    }

    public static void stil(ServerPlayer p, int ticks) {
        long tot = p.level().getGameTime() + ticks;
        Long was = STIL.get(p.getUUID());
        if (was == null || was < p.level().getGameTime()) {
            p.sendOverlayMessage(Component.translatable(Z11Wezen.KEY + "stil").withStyle(ChatFormatting.GRAY));
        }
        STIL.merge(p.getUUID(), tot, Math::max);
    }

    public static void goed(ServerPlayer p, int ticks) {
        GOED.put(p.getUUID(), p.level().getGameTime() + ticks);
        p.sendOverlayMessage(Component.translatable(Z11Wezen.KEY + "goed").withStyle(ChatFormatting.GREEN));
    }

    /** The Pijpslang squeezes: slow until three jumps. */
    public static void knijp(ServerPlayer p) {
        GEGREPEN.put(p.getUUID(), new long[] {p.level().getGameTime() + KNIJP_TICKS, p.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP))});
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, KNIJP_TICKS, 4, false, false));
        p.sendOverlayMessage(Component.translatable(Z11Wezen.KEY + "knijp").withStyle(ChatFormatting.GOLD));
    }

    /** Every tick for a squeezed player: three jumps = free. True = still squeezed. */
    public static boolean knijpTick(ServerPlayer p) {
        long[] g = GEGREPEN.get(p.getUUID());
        if (g == null) {
            return false;
        }
        long sprongen = p.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP)) - g[1];
        if (sprongen >= KNIJP_SPRONGEN || g[0] <= p.level().getGameTime()) {
            GEGREPEN.remove(p.getUUID());
            p.removeEffect(MobEffects.SLOWNESS);
            if (sprongen >= KNIJP_SPRONGEN) {
                p.sendOverlayMessage(Component.translatable(Z11Wezen.KEY + "knijp.los").withStyle(ChatFormatting.GREEN));
            }
            return false;
        }
        return true;
    }

    /** A friend hugs the poster / the stamp off. */
    public static boolean knuffel(ServerPlayer wie, ServerPlayer doel) {
        if (wie == doel || !plak(doel)) {
            return false;
        }
        PLAK.remove(doel.getUUID());
        doel.sendOverlayMessage(Component.translatable(Z11Wezen.KEY + "plak.weg", wie.getDisplayName()).withStyle(ChatFormatting.GREEN));
        if (doel.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, doel.getX(), doel.getY() + 1.9, doel.getZ(), 4, 0.4, 0.2, 0.4, 0);
        }
        return true;
    }

    public static void vergeet(UUID id) {
        PLAK.remove(id);
        STIL.remove(id);
        GOED.remove(id);
        GEGREPEN.remove(id);
    }

    /** Tests. */
    public static void wis() {
        PLAK.clear();
        STIL.clear();
        GOED.clear();
        GEGREPEN.clear();
    }

    public static Map<UUID, long[]> gegrepenNu() {
        return GEGREPEN;
    }
}
