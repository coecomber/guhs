package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Z7-RAID add of De Posterwand: a poster that peeled off the wall (a flat paper guh with a printed rule and little legs). It does
 * not fight: it shuffles to the column and pastes itself back on (+3 % for the boss). Stop it on the way. Never saved.
 */
public class Plakposter extends Z7RaidBaas {
    @Nullable
    UUID meester;

    public Plakposter(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "plakposter";
    }

    @Override
    public int verdieping() {
        return 1;
    }

    @Override
    public boolean echteBaas() {
        return false;
    }

    @Override
    protected double basisHp() {
        return 2400;
    }

    @Override
    protected double basisKlap() {
        return 60;
    }

    @Override
    protected double hpFactor(int n) {
        return 0.7 + 0.1 * n;
    }

    @Override
    protected double[] fases() {
        return new double[] {};
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"klap"};
    }

    @Nullable
    @Override
    public net.minecraft.resources.Identifier muziek() {
        return null;
    }

    @Override
    protected boolean bezig() {
        return true;   // no chasing, no biting: it walks to its column
    }

    @Override
    protected boolean vechtZonderStrijders() {
        return true;
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        rustT = 40;
    }

    @Nullable
    Posterwand meester(ServerLevel sl) {
        return meester != null && sl.getEntity(meester) instanceof Posterwand p && !p.geplofd() ? p : null;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        Posterwand m = meester(sl);
        if (m == null) {
            sl.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 1, getZ(), 12, 0.3, 0.5, 0.3, 0.05);
            discard();
            return;
        }
        if (distanceToSqr(m) < 3.2 * 3.2) {
            m.plakTerug(sl, this);
            return;
        }
        if (tickCount % 10 == 0) {
            getNavigation().moveTo(m, 0.75);
        }
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        super.verslagen(laatste);
        if (!was && geplofd() && level() instanceof ServerLevel sl) {
            Posterwand m = meester(sl);
            if (m != null) {
                m.posterWeg(getUUID());
            }
            sl.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 1, getZ(), 30, 0.4, 0.6, 0.4, 0.1);
            discard();
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
