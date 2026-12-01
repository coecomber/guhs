package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Z8-RAID: a Das-knecht of the raid (the Piekenier, helmet over his eyes): pokes, usually next to you. No xp, no loot; gone after 90 s. */
public class BurchtKnecht extends Z8RaidBaas {
    int halte = 2;

    public BurchtKnecht(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Nullable
    static BurchtKnecht zet(ServerLevel sl, Vec3 v, int halte, int testN) {
        if (!(Z8RaidRegistry.KNECHT.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof BurchtKnecht k)) {
            return null;
        }
        k.halte = halte;
        k.testN = testN;
        k.stelIn(LEVEL, k.standaardElement(), false, Set.of());
        k.schaal(0);
        k.snapTo(v.x, v.y, v.z, 0, 0);
        k.zetThuis(testN > 0 ? v : Vec3.atBottomCenterOf(Z8RaidPlekken.midden(halte)));
        sl.addFreshEntity(k);
        return k;
    }

    @Override
    public String baasId() {
        return "knecht";
    }

    @Override
    public int halte() {
        return halte;
    }

    @Override
    public boolean echteBaas() {
        return false;
    }

    @Override
    public int baasZone() {
        return 0;   // (a helper: not the x5 of the zone-4+ bosses)
    }

    @Override
    protected double basisHp() {
        return 4200;
    }

    @Override
    protected double basisKlap() {
        return 95;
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
        return new String[] {"prik"};
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        rustT = 60;
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        anim("prik");
        zRaak(d, 1.0, "knecht_prik");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        if (tickCount > 20 * 90) {
            rook(sl, position(), getBbWidth());
            discard();
        }
    }

    @Override
    protected boolean vechtZonderStrijders() {
        return true;
    }

    @Override
    public void intro(ServerPlayer p, boolean eersteKeer) {
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        super.verslagen(laatste);
        if (!was && geplofd()) {
            if (level() instanceof ServerLevel sl && getRandom().nextInt(3) == 0) {
                spreek("vadsrijk.z8raid.knecht.zeg." + getRandom().nextInt(3));
            }
            discard();
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
