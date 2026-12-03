package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 10 raid, stop 3: a capsule of De Buizenpost (SPELEN10 5.3): you sit in it, FWOEP, it shoots through the glass tubes ({@link Buizen}).
 * At a switch it takes the side you look at; it picks up the postage stamps it passes (points for a star, not for loot); an AFGEKEURD stamp
 * out of the wall sends it back to the last switch. The server moves it (the client follows its position); at a way out it puts you down and is
 * gone. Never saved, never hit.
 */
public class Buiskoker extends Entity {
    String seg = Buizen.START;
    double s;
    final Set<Integer> zegels = new HashSet<>();
    int afgekeurd;
    private int leeg;

    public Buiskoker(EntityType<? extends Buiskoker> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Puts p in a capsule at the start of this segment. */
    @Nullable
    static Buiskoker stap(ServerLevel sl, ServerPlayer p, String seg) {
        Buizen.Seg sg = Buizen.seg(seg);
        if (sg == null) {
            return null;
        }
        Buiskoker k = Z10RaidRegistry.KOKER.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (k == null) {
            return null;
        }
        k.seg = seg;
        k.s = 0;
        Vec3 v = k.plek();
        k.snapTo(v.x, v.y, v.z, 0, 0);
        sl.addFreshEntity(k);
        if (p.isPassenger()) {
            p.stopRiding();
        }
        p.startRiding(k, true, true);
        sl.playSound(null, v.x, v.y, v.z, SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 1.2f, 0.7f);
        return k;
    }

    Vec3 plek() {
        Buizen.Seg sg = Buizen.seg(seg);
        return sg == null ? position() : Buizen.wereld(sg.op(s)).add(0, -0.7, 0);
    }

    @Nullable
    ServerPlayer rijder() {
        for (Entity e : getPassengers()) {
            if (e instanceof ServerPlayer p) {
                return p;
            }
        }
        return null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !(level() instanceof ServerLevel sl)) {
            return;
        }
        ServerPlayer p = rijder();
        if (p == null) {
            if (++leeg > 10) {
                discard();
            }
            return;
        }
        leeg = 0;
        rij(sl, p, Buizen.VAART);
    }

    void rij(ServerLevel sl, ServerPlayer p, double stap) {
        rij(sl, p, stap, sl.getGameTime());
    }

    /** One step of the ride at game time nu (the gametests drive it with their own clock). */
    void rij(ServerLevel sl, ServerPlayer p, double stap, long nu) {
        Buizen.Seg sg = Buizen.seg(seg);
        if (sg == null) {
            uit(sl, p, null);
            return;
        }
        double oud = s;
        s += stap;
        List<Buizen.Plek> st = Buizen.STEMPELS;
        for (int i = 0; i < st.size(); i++) {
            Buizen.Plek k = st.get(i);
            if (k.seg().equals(seg) && oud <= k.s() + 0.6 && s >= k.s() - 0.6 && Buizen.stempelUit(i, nu)) {
                afgekeurd++;
                s = 0;
                Vec3 v = Buizen.wereld(sg.op(k.s()));
                sl.playSound(null, v.x, v.y, v.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1f, 1.6f);
                sl.sendParticles(ParticleTypes.CRIT, v.x, v.y, v.z, 12, 0.4, 0.4, 0.4, 0.1);
                Z10RaidBaas.meld(p, "vadsrijk.zone10raid.buis.afgekeurd", ChatFormatting.RED);
                Z10Raid.BUIZENPOST.afgekeurd++;
                volg();
                return;
            }
        }
        List<Buizen.Plek> zg = Buizen.ZEGELS;
        for (int i = 0; i < zg.size(); i++) {
            Buizen.Plek k = zg.get(i);
            if (k.seg().equals(seg) && oud <= k.s() + 0.8 && s >= k.s() - 0.8 && zegels.add(i)) {
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.2f, 1.5f);
                Z10RaidBaas.meld(p, "vadsrijk.zone10raid.buis.zegel", ChatFormatting.YELLOW, zegels.size());
                Z10Raid.BUIZENPOST.zegel(p, i);
            }
        }
        if (s >= sg.lengte()) {
            if (sg.wissel()) {
                boolean links = Buizen.kiestLinks(sg.richting(sg.lengte()), p.getLookAngle());
                seg = links ? sg.links() : sg.rechts();
                s = 0;
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.7f, 1.4f);
                Z10RaidBaas.meld(p, links ? "vadsrijk.zone10raid.buis.links" : "vadsrijk.zone10raid.buis.rechts", ChatFormatting.AQUA);
            } else if (sg.volgende() != null) {
                seg = sg.volgende();
                s = 0;
            } else {
                uit(sl, p, sg.uit());
                return;
            }
        }
        volg();
    }

    private void volg() {
        Vec3 v = plek();
        setPos(v.x, v.y, v.z);
    }

    private void uit(ServerLevel sl, ServerPlayer p, @Nullable Vec3 uit) {
        p.stopRiding();
        discard();
        Z10Raid.BUIZENPOST.aangekomen(sl, p, seg, uit == null ? null : Buizen.wereld(uit), this);
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return getPassengers().isEmpty();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, 0.1, 0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 128 * 128;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
    }
}
