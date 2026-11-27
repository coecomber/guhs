package nl.juiced.guhs.feature.vadsrijk.contra.schip;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Contrapties;

/**
 * VW-SCHIP: Het Vadsschip, the big vadskracht paddle steamer in the Noordhaven of Vadswatt (a preview of sailing to far lands in
 * a later update). It lies at its berth; every {@link SchipData#periode} it blows its horn, casts off, sails out to the edge of
 * the sea, turns and comes back stern-first into the berth ({@link Vaarroute}). Server and clients compute the spot from the world
 * clock, so everyone sees the same; the client ignores position packets.
 * <ul>
 *   <li>Spawned and kept by its anchor ({@link Schepen#ankerTik}); never saved; when its spot is not loaded it simply goes away
 *   and the anchor brings it back where it should be.</li>
 *   <li>While it lies still you can walk on deck and over the gangway (collision boxes {@link SchipDek}); just before it leaves,
 *   everyone on board is set on the quay.</li>
 *   <li>A click anywhere on it: a teaser line. Not rideable.</li>
 * </ul>
 */
public class Vadsschip extends Entity {
    private static final EntityDataAccessor<BlockPos> DATA_ANKER = SynchedEntityData.defineId(Vadsschip.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> DATA_RICHTING = SynchedEntityData.defineId(Vadsschip.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_START = SynchedEntityData.defineId(Vadsschip.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_PERIODE = SynchedEntityData.defineId(Vadsschip.class, EntityDataSerializers.INT);

    /** Deck height above the waterline (the quay's stand level when the anchor is the berth's top water block). */
    public static final float DEK = 1.0f;
    /**
     * The collision/click boxes in the ship's frame (+z = bow, x = side; y = their bottom): four over the hull and three for the
     * gangway to the pier on the -x side (aft of the paddle box).
     */
    private static final double[][] DELEN = {
            {0, -3, 12, 8.6, 3}, {0, -3, 4, 8.6, 3}, {0, -3, -4, 8.6, 3}, {0, -3, -12, 8.6, 3},
            {-5.6, -1, -6, 2.2, 1}, {-7.7, -1, -6, 2.2, 1}, {-9.8, -1, -6, 2.2, 1}};
    private final SchipDek[] delen;
    /** (client) a smoothed copy of the world clock. */
    private double klok = Double.NaN;
    private Vaarroute.Stand stand = new Vaarroute.Stand(0, 0, 180, true, 0);
    /** (client) the previous second of the trip, for the horn. */
    private float vorigeT = -1;
    /** (client, renderer) how far the paddle wheels have turned (degrees), and the last tick it was counted. */
    public float raderHoek, raderHoekO;

    public Vadsschip(EntityType<? extends Vadsschip> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        delen = new SchipDek[DELEN.length];
        for (int i = 0; i < DELEN.length; i++) {
            double[] d = DELEN[i];
            delen[i] = new SchipDek(this, new Vec3(d[0], d[1] + DEK, d[2]), (float) d[3], (float) d[4], i >= 4);
        }
        setId(ENTITY_COUNTER.getAndAdd(delen.length + 1) + 1);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (delen != null) {
            for (int i = 0; i < delen.length; i++) {
                delen[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public net.neoforged.neoforge.entity.PartEntity<?>[] getParts() {
        return delen;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_ANKER, BlockPos.ZERO);
        b.define(DATA_RICHTING, Direction.NORTH.get2DDataValue());
        b.define(DATA_START, 0L);
        b.define(DATA_PERIODE, SchipData.STANDAARD * 20);
    }

    void zet(BlockPos anker, Direction richting) {
        entityData.set(DATA_ANKER, anker);
        entityData.set(DATA_RICHTING, richting.get2DDataValue());
    }

    void zetKlok(long start, int periodeTicks) {
        if (entityData.get(DATA_START) != start) {
            entityData.set(DATA_START, start);
        }
        if (entityData.get(DATA_PERIODE) != periodeTicks) {
            entityData.set(DATA_PERIODE, periodeTicks);
        }
    }

    public BlockPos anker() {
        return entityData.get(DATA_ANKER);
    }

    public Direction richting() {
        return Direction.from2DDataValue(entityData.get(DATA_RICHTING));
    }

    /** Seconds since the last horn (0 .. period). */
    public float tijd(float partial) {
        double nu = level().isClientSide() && !Double.isNaN(klok) ? klok + partial : level().getGameTime() + partial;
        int p = Math.max(20, entityData.get(DATA_PERIODE));
        double f = (nu - entityData.get(DATA_START)) % p;
        return (float) ((f < 0 ? f + p : f) / 20.0);
    }

    public Vaarroute.Stand stand() {
        return stand;
    }

    public boolean aanLig() {
        return stand.aanLig() && tijd(0) >= 1.5f;
    }

    /** Where the ship is for the current time (both sides). */
    void volg() {
        Vaarroute r = Schepen.route(anker(), richting());
        stand = r.stand(tijd(0));
        BlockPos a = anker();
        setPos(a.getX() + 0.5 + stand.x(), a.getY() + 1.0, a.getZ() + 0.5 + stand.z());
        if (Math.abs(Mth.wrapDegrees(stand.yaw() - getYRot())) > 90 && tickCount < 3) {
            yRotO = stand.yaw();
        }
        setYRot(stand.yaw());
        float r2 = -getYRot() * Mth.DEG_TO_RAD;
        for (SchipDek d : delen) {
            d.setOldPosAndRot();
            d.setPos(position().add(d.plek.yRot(r2)));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            double server = level().getGameTime();
            klok = Double.isNaN(klok) || Math.abs(server - klok) > 40 ? server : klok + 1 + (server - klok) * 0.05;
        }
        if (!level().isClientSide()) {
            Vaarroute r = Schepen.route(anker(), richting());
            Vaarroute.Stand s = r.stand(tijd(0));
            BlockPos a = anker();
            if (!level().isLoaded(BlockPos.containing(a.getX() + 0.5 + s.x(), a.getY(), a.getZ() + 0.5 + s.z()))) {
                discard();   // (its spot is not loaded: the anchor brings it back where it should be)
                return;
            }
        }
        setOldPosAndRot();
        volg();
        if (level().isClientSide()) {
            effecten();
        } else {
            Schepen.schipTik(this);
        }
    }

    /** (client) steam from the funnels, splashes at the paddles, the horn. */
    private void effecten() {
        float t = tijd(0);
        raderHoekO = raderHoek;
        raderHoek += stand.vaart() * 360f / (2 * (float) Math.PI * 2.6f) / 20f;
        float r = -getYRot() * Mth.DEG_TO_RAD;
        boolean vaart = !stand.aanLig();
        if (tickCount % (vaart ? 2 : 10) == 0) {
            for (float fz : new float[]{1.5f, -3.0f}) {
                Vec3 p = position().add(new Vec3(0, DEK + 8.6, fz).yRot(r));
                level().addParticle(vaart ? ParticleTypes.CLOUD : ParticleTypes.CAMPFIRE_COSY_SMOKE, p.x, p.y, p.z, 0, vaart ? 0.12 : 0.05, 0);
            }
        }
        if (vaart && Math.abs(stand.vaart()) > 0.3f && tickCount % 2 == 0) {
            for (int kant = -1; kant <= 1; kant += 2) {
                Vec3 p = position().add(new Vec3(kant * 5.9, 0.1, (random.nextFloat() - 0.5f) * 4).yRot(r));
                level().addParticle(ParticleTypes.SPLASH, p.x, p.y, p.z, 0, 0.2, 0);
            }
        }
        // the horn: when it casts off soon and when it is back in
        float terug = Vaarroute.VERTREK + Schepen.route(anker(), richting()).duur;
        if (vorigeT >= 0 && ((vorigeT < 0.05f && t >= 0.05f) || (vorigeT < terug && t >= terug))) {
            level().playLocalSound(getX(), getY() + 8, getZ(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value(), SoundSource.AMBIENT, 6f, 0.6f, false);
        }
        vorigeT = t;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) {
            sp.sendSystemMessage(Component.translatable(Contrapties.K + "schip.teaser." + random.nextInt(3)));
        }
        return InteractionResult.SUCCESS;
    }

    /** The client ignores the server's position packets: it sails the route itself. */
    private final InterpolationHandler eigen = new InterpolationHandler(this, 0) {
        @Override
        public void interpolateTo(Vec3 position, float yRot, float xRot) {
            if (tickCount < 2) {
                setPos(position);
                setYRot(yRot);
            }
        }
    };

    @Override
    public InterpolationHandler getInterpolation() {
        return eigen;
    }

    /** Seen from far: up to 256 blocks (when the client has it loaded). */
    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 256 * 256;
    }

    @Override
    public boolean isPickable() {
        return false;   // (the deck boxes take the clicks)
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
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
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
    }
}
