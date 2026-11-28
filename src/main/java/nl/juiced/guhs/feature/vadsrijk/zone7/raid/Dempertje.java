package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Z7-RAID add of De Omroep (and of Wijsneus' last phase): a Dempertje, one of Wijsneus' little Mika's with ear muffs and a
 * muffler on a stick. It chases a player and bonks; a bonk mutes you for 2 s. Flees in a smoke puff. Never saved.
 */
public class Dempertje extends Z7RaidBaas {
    /** The floor it belongs to (2 = Omroep, 3 = Wijsneus). */
    int vloer = 2;

    public Dempertje(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "dempertje";
    }

    @Override
    public int verdieping() {
        return vloer;
    }

    @Override
    public boolean echteBaas() {
        return false;
    }

    @Override
    protected boolean isMika() {
        return true;
    }

    @Override
    protected double basisHp() {
        return 3000;
    }

    @Override
    protected double basisKlap() {
        return 90;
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
        return new String[] {"mep"};
    }

    @Nullable
    @Override
    public net.minecraft.resources.Identifier muziek() {
        return null;
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        rustT = 60;
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        anim("mep");
        zRaak(d, 1.0, "demper_mep");
        Z7Raid.demp(d, 40);
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        if (tickCount > 20 * 90) {
            rook(sl, position(), getBbWidth());
            discard();
        }
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        super.verslagen(laatste);
        if (!was && geplofd()) {
            discard();
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
