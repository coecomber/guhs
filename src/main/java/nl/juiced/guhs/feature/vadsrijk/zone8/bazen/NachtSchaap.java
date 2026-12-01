package nl.juiced.guhs.feature.vadsrijk.zone8.bazen;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * The sheep that sleeps over with Gloei in room three of the guest house, every night another one (there is a roster; the sheep made
 * it). PER PLAYER: only who cheered Gloei up sees it ({@link #broadcastToPlayer}). Not saved: {@link #beheer} puts it there at night
 * while such a player is near and takes it away by day.
 */
public class NachtSchaap extends Z3Doel {
    public static final String DATA = "z8bazen", VLAG = "draak_blij";
    public static final int ROOSTER = 7;
    @Nullable
    static UUID nu;

    private static final Doelhouder HOUDER = new Doelhouder() {
        @Override
        public boolean magRaken(Player p) {
            return p instanceof ServerPlayer sp && ziet(sp);
        }

        @Override
        public void kapot(Z3Doel d, @Nullable LivingEntity bron) {
        }

        @Override
        public void gebruikt(Z3Doel d, ServerPlayer p) {
            int wie = vannacht((ServerLevel) d.level());
            p.sendSystemMessage(Component.translatable("vadsrijk.z8bazen.nacht.schaap", Component.translatable("vadsrijk.z8bazen.nacht.naam." + wie))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            d.level().playSound(null, d.blockPosition(), SoundEvents.SHEEP_AMBIENT, SoundSource.NEUTRAL, 0.8f, 0.8f);
            ((ServerLevel) d.level()).sendParticles(p, ParticleTypes.HEART, false, false, d.getX(), d.getY() + 1, d.getZ(), 3, 0.3, 0.2, 0.3, 0);
        }

        @Override
        public boolean bestaat() {
            return true;
        }
    };

    public NachtSchaap(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    /** This player cheered Gloei up (kept in the player's data). */
    public static void onthoud(ServerPlayer p) {
        Spelers.data(p).extra(DATA).putBoolean(VLAG, true);
    }

    public static boolean ziet(ServerPlayer p) {
        return Spelers.data(p).extra(DATA).getBooleanOr(VLAG, false);
    }

    /** Tonight's sheep on the roster: 1..{@link #ROOSTER}. */
    public static int vannacht(ServerLevel sl) {
        return (int) Math.floorMod(sl.getOverworldClockTime() / 24000L, (long) ROOSTER) + 1;
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return ziet(player);
    }

    static void beheer(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null || sl.getGameTime() % 40 != 7) {
            return;
        }
        BlockPos k = Z8BazenPlekken.KAMER3;
        boolean iemand = false;
        if (!sl.isBrightOutside()) {
            for (ServerPlayer p : sl.players()) {
                if (ziet(p) && p.blockPosition().closerThan(k, 48)) {
                    iemand = true;
                    break;
                }
            }
        }
        beheer(sl, k, iemand);
    }

    /** One sheep there, or none (tests too). */
    static void beheer(ServerLevel sl, BlockPos k, boolean aan) {
        NachtSchaap s = nu != null && sl.getEntity(nu) instanceof NachtSchaap n && !n.isRemoved() ? n : null;
        if (!aan) {
            if (s != null) {
                s.discard();
            }
            nu = null;
            return;
        }
        if (s != null || !sl.isLoaded(k)) {
            return;
        }
        NachtSchaap n = Z8BazenRegistry.NACHTSCHAAP.get().create(sl, EntitySpawnReason.SPAWNER);
        if (n == null) {
            return;
        }
        n.koppel(HOUDER, 0, 1, 10, Vec3.atBottomCenterOf(k).add(1.2, 0, 0.6));
        n.zetRaakbaar(false);
        sl.addFreshEntity(n);
        nu = n.getUUID();
    }
}
