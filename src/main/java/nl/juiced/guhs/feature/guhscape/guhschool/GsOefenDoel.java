package nl.juiced.guhs.feature.guhscape.guhschool;

import javax.annotation.Nullable;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVechter;
import nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort;

/**
 * Golf 3 afronding (round 4): the Guhschool's practice targets as real combat targets: the straw dummies of the oefenveld (melee),
 * the targets of the schietbaan (bow) and Gerrit of the toverkring (magic). An invisible {@link GsVechter} standing in the block prop:
 * "Aanvallen" from the menu goes through gevecht's real attack (walking into reach, the weapon's speed, rolls, XP), it never hits
 * back and never falls (its Levenspunten stay full). Every landed hit of the right kind reports to the tutorial
 * ({@code GsTutorial.meld}: "pop" for a melee hit on a dummy, "schot" for an arrow on a target, "spreuk" for a spell on Gerrit).
 * A {@link LivingEntity}, not a Mob, so the kern's "no strange mobs" rule leaves it alone (also on the client).
 */
public class GsOefenDoel extends LivingEntity implements GsVechter {
    public static final int POP = 0, SCHIJF = 1, GERRIT = 2;
    private static final String[] NAAM = {"gui.guhs.guhscape.guhschool.tut.ding.oefenpop", "gui.guhs.guhscape.guhschool.tut.ding.schijf",
            "gui.guhs.guhscape.guhschool.tut.ding.gerrit"};
    private static final int HP = 99;
    private static final EntityDataAccessor<Integer> SOORT = SynchedEntityData.defineId(GsOefenDoel.class, EntityDataSerializers.INT);

    public GsOefenDoel(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder attributen() {
        return LivingEntity.createLivingAttributes();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SOORT, POP);
    }

    public int soort() {
        return Math.max(0, Math.min(NAAM.length - 1, entityData.get(SOORT)));
    }

    void zetSoort(int s) {
        entityData.set(SOORT, s);
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    }

    // ---- GsVechter --------------------------------------------------------------------------------------------------------------

    @Override
    public GsMonsterStats gsStats() {
        return new GsMonsterStats(NAAM[soort()], 1, HP, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0);
    }

    @Override
    public int gsHp() {
        return HP;
    }

    @Override
    public void gsZetHp(int hp) {
        // (a practice target: never loses Levenspunten)
    }

    /**
     * The prop is a solid column of blocks (hay + target, up to 3 high), so the "ground" above it is no tile to measure from: melee
     * from a tile straight next to its foot (the entity's own block), not from a corner.
     */
    @Override
    public boolean gsMeleePlek(net.minecraft.core.BlockPos t, net.minecraft.core.BlockPos tile) {
        net.minecraft.core.BlockPos voet = blockPosition();
        int dx = Math.abs(t.getX() - voet.getX()), dz = Math.abs(t.getZ() - voet.getZ());
        return dx + dz == 1 && Math.abs(t.getY() - voet.getY()) <= 1;
    }

    /** Bows and spells measure to its foot too. */
    @Override
    public int gsAfstand(net.minecraft.core.BlockPos t, net.minecraft.core.BlockPos tile) {
        net.minecraft.core.BlockPos voet = blockPosition();
        return Math.max(Math.abs(t.getX() - voet.getX()), Math.abs(t.getZ() - voet.getZ()));
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int schade, GsWapenSoort.StijlSoort stijl) {
        boolean spreuk = stijl == GsWapenSoort.StijlSoort.SPREUK || stijl == GsWapenSoort.StijlSoort.SPREUK_VERDEDIGEND;
        boolean boog = !spreuk && GsUitrusting.wapen(door).afstand();
        switch (soort()) {
            case POP -> {
                if (!spreuk && !boog) {
                    GsTutorial.meld(door, "pop");
                }
            }
            case SCHIJF -> {
                if (boog) {
                    GsTutorial.meld(door, "schot");
                }
            }
            default -> {
                if (spreuk) {
                    GsTutorial.meld(door, "spreuk");
                }
            }
        }
    }

    // ---- a prop: no pushing, no vanilla damage, not saved --------------------------------------------------------------------------

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Nullable
    public static String naamSleutel(int soort) {
        return soort >= 0 && soort < NAAM.length ? NAAM[soort] : null;
    }
}
